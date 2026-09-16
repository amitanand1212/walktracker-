import { useEffect, useState } from "react";
import { AppState } from "react-native";
import { todayKey } from "@/store/useWalkStore";

/**
 * The current "yyyy-MM-dd" key, kept fresh across midnight.
 *
 * Reading todayKey() during render isn't enough: an app left open overnight
 * would keep showing yesterday's total until something else forced a re-render.
 * This re-checks just after midnight, and again whenever the app is
 * foregrounded (timers don't fire reliably while the device is asleep).
 */
export function useToday(): string {
  const [today, setToday] = useState(todayKey);

  useEffect(() => {
    let timer: ReturnType<typeof setTimeout>;

    const scheduleMidnight = () => {
      const now = new Date();
      const midnight = new Date(now);
      midnight.setHours(24, 0, 0, 500); // a beat past midnight, to be safe
      timer = setTimeout(() => {
        setToday(todayKey());
        scheduleMidnight();
      }, midnight.getTime() - now.getTime());
    };

    scheduleMidnight();
    const sub = AppState.addEventListener("change", (state) => {
      if (state === "active") setToday(todayKey());
    });

    return () => {
      clearTimeout(timer);
      sub.remove();
    };
  }, []);

  return today;
}
