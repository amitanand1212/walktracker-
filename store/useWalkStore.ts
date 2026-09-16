import AsyncStorage from "@react-native-async-storage/async-storage";
import { format, subDays } from "date-fns";
import { create } from "zustand";
import { StepCounter } from "@/modules/step-counter";

const STORAGE_KEY = "walk-tracker:data:v2";
const LEGACY_STORAGE_KEY = "walk-tracker:data:v1";
const DEFAULT_GOAL = 8000;

// Steps arrive one at a time while walking. Coalesce the writes so a brisk walk
// isn't re-serialising the whole history to disk several times a second.
const PERSIST_DEBOUNCE_MS = 1500;

export type DayLog = Record<string, number>; // "yyyy-MM-dd" -> steps

type Persisted = {
  goal: number;
  /** Steps added by hand (quick-add buttons, accelerometer fallback). */
  manual: DayLog;
  /** Absolute "steps today" as reported by the native step-counter service. */
  sensor: DayLog;
  /** Live step counter on/off (persisted, default on). */
  tracking: boolean;
};

type WalkState = Persisted & {
  hydrated: boolean;
  hydrate: () => Promise<void>;
  addSteps: (amount: number) => void;
  setSensorSteps: (amount: number) => void;
  setGoal: (goal: number) => void;
  setTracking: (v: boolean) => void;
  reset: () => void;
  /** Write any debounced changes immediately (e.g. when backgrounding). */
  flush: () => void;
};

export const todayKey = () => format(new Date(), "yyyy-MM-dd");

/** Day totals are the hand-entered steps plus whatever the sensor reported. */
export function mergeDays(manual: DayLog, sensor: DayLog): DayLog {
  const out: DayLog = { ...manual };
  for (const [key, value] of Object.entries(sensor)) {
    out[key] = (out[key] ?? 0) + value;
  }
  return out;
}

/* ------------------------------ persistence ------------------------------ */

let persistTimer: ReturnType<typeof setTimeout> | null = null;
let pending: Persisted | null = null;

function writeNow() {
  if (persistTimer) {
    clearTimeout(persistTimer);
    persistTimer = null;
  }
  const data = pending;
  pending = null;
  if (!data) return;
  AsyncStorage.setItem(STORAGE_KEY, JSON.stringify(data)).catch(() => {});
}

function persist(data: Persisted) {
  pending = data;
  // A write is already scheduled; it will pick up the latest snapshot.
  if (persistTimer) return;
  persistTimer = setTimeout(writeNow, PERSIST_DEBOUNCE_MS);
}

/* -------------------------------- store ---------------------------------- */

export const useWalkStore = create<WalkState>((set, get) => {
  const snapshot = (patch: Partial<Persisted> = {}): Persisted => {
    const s = get();
    return {
      goal: s.goal,
      manual: s.manual,
      sensor: s.sensor,
      tracking: s.tracking,
      ...patch,
    };
  };

  const commit = (patch: Partial<Persisted>) => {
    const next = snapshot(patch);
    set(patch);
    persist(next);
  };

  return {
    goal: DEFAULT_GOAL,
    manual: {},
    sensor: {},
    tracking: true, // live counter is on by default
    hydrated: false,

    hydrate: async () => {
      try {
        const raw = await AsyncStorage.getItem(STORAGE_KEY);
        if (raw) {
          const p = JSON.parse(raw) as Partial<Persisted>;
          set({
            goal: p.goal ?? DEFAULT_GOAL,
            manual: p.manual ?? {},
            sensor: p.sensor ?? {},
            tracking: p.tracking ?? true,
            hydrated: true,
          });
          return;
        }

        const legacy = await AsyncStorage.getItem(LEGACY_STORAGE_KEY);
        if (legacy) {
          const p = JSON.parse(legacy) as {
            goal?: number;
            logs?: DayLog;
            tracking?: boolean;
          };
          const manual: DayLog = { ...(p.logs ?? {}) };
          // v1 kept a single number per day. On devices with the native service
          // that number was last written by the service (it overwrote manual
          // adds), so dropping today's entry stops the service's first reading
          // from double-counting it. Everywhere else it was accumulated by
          // hand and is worth keeping.
          if (StepCounter.isAvailable()) delete manual[todayKey()];

          const migrated: Persisted = {
            goal: p.goal ?? DEFAULT_GOAL,
            manual,
            sensor: {},
            tracking: p.tracking ?? true,
          };
          set({ ...migrated, hydrated: true });
          persist(migrated);
          AsyncStorage.removeItem(LEGACY_STORAGE_KEY).catch(() => {});
          return;
        }
      } catch {
        // ignore corrupt data
      }
      set({ hydrated: true });
    },

    addSteps: (amount) => {
      const key = todayKey();
      const manual = { ...get().manual };
      manual[key] = Math.max(0, (manual[key] ?? 0) + amount);
      commit({ manual });
    },

    setSensorSteps: (amount) => {
      const key = todayKey();
      const value = Math.max(0, Math.round(amount));
      // The service re-broadcasts on every sensor event; skip the no-op
      // renders and writes when the count hasn't actually moved.
      if (get().sensor[key] === value) return;
      commit({ sensor: { ...get().sensor, [key]: value } });
    },

    setGoal: (goal) => commit({ goal: Math.max(1000, Math.round(goal)) }),

    setTracking: (v) => commit({ tracking: v }),

    reset: () => {
      commit({ manual: {}, sensor: {} });
      // The service keeps its own running total, so clear that too — otherwise
      // its next reading would immediately restore today's count.
      StepCounter.resetToday().catch(() => {});
    },

    flush: writeNow,
  };
});

export function lastSevenDays(logs: DayLog) {
  const out: { key: string; label: string; steps: number }[] = [];
  for (let i = 6; i >= 0; i--) {
    const d = subDays(new Date(), i);
    const key = format(d, "yyyy-MM-dd");
    out.push({ key, label: format(d, "EEEEE"), steps: logs[key] ?? 0 });
  }
  return out;
}
