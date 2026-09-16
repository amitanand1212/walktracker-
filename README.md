# Walk Tracker

A simple Expo (React Native) walk/step tracker. **Expo SDK 57** / React Native 0.86.

## Features
- **Auto step tracking** — on Android builds a foreground service reads the
  hardware step counter and keeps counting with the app closed or the screen off
- Today's steps on an animated dial with progress toward your daily goal
- Distance & calorie estimates
- Quick-add buttons (+100, +500, +1k, +2k) for manual logging
- Weekly bar chart and a 7-day breakdown
- Adjustable daily goal
- Data persists locally via AsyncStorage (zustand store) — nothing is uploaded

## How step counting works
There are two paths, picked once per launch:

| | Native service | Accelerometer fallback |
|---|---|---|
| When | Android dev/prod build **and** the phone has a step-counter sensor | Expo Go, iOS, emulators without the sensor |
| Runs in background | Yes (foreground service + ongoing notification) | No — foreground only |
| Survives reboot | Yes, if the toggle was left on | No |

- iOS asks for **Motion** permission; Android asks for **Activity Recognition**
  (plus notifications for the ongoing service notification).
- The two step sources are stored separately (`sensor` vs `manual`) and **added
  together**, so quick-adds are never overwritten by a sensor reading.

## Run
```bash
npm install
npm start          # then press a / i / w
npm run typecheck  # tsc --noEmit
```

Native changes (anything under `modules/step-counter/android`) need a dev build,
not Expo Go:
```bash
npx expo run:android          # local, needs Android SDK + JDK
eas build -p android --profile development
```

## Structure
- `app/_layout.tsx` — root layout, fonts, splash gating, store hydration, ad init
- `app/index.tsx` — the single home page + tab switching
- `components/` — `StepDial`, `Sparkline`, `HistoryScreen`, `SettingsScreen`, `AdBanner`
- `hooks/usePedometer.ts` — picks the native service or the accelerometer fallback
- `hooks/useToday.ts` — day key that rolls over at midnight
- `store/useWalkStore.ts` — zustand state + debounced AsyncStorage persistence
- `modules/step-counter/` — local Expo native module (Android foreground service)
- `ads/` — AdMob unit IDs, UMP consent, Expo Go guard
- `legal/` — in-app About/Privacy copy + the hosted privacy policy page
