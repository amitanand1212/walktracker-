# Walk Tracker: native Android (Kotlin + Jetpack Compose)

Native rebuild of **Step Counter: Walk Pedometer** (`com.lushapp.walktracker`).
It replaces the Expo / React Native build that is live on Play as versionCode 4 (1.0.1).

| | |
|---|---|
| applicationId | `com.lushapp.walktracker` (do not change) |
| versionCode / versionName | 5 / 2.0.0 (bump both for every upload) |
| minSdk / targetSdk | 24 / 36 |
| Release build | R8 minify + shrinkResources, English-only resources |

## Build

```
./gradlew assembleDebug      # debug APK, installs as com.lushapp.walktracker.debug next to the Play app
./gradlew bundleRelease      # app/build/outputs/bundle/release/app-release.aab, for Play
```

Debug builds always use Google's **test** banner unit. Release builds use the real one.

## Signing (required before uploading)

Play App Signing is on, so the `.aab` must be signed with the **existing upload key**:

1. Get the keystore. If the old app was built with EAS, run `eas credentials` → Android → production → download.
2. Check it: `keytool -list -v -keystore upload.jks`. Its SHA-1 must be
   `4F:A4:F8:B6:B3:4E:ED:E4:A6:AB:DC:18:3E:51:11:3A:E5:90:50:15`.
3. Put `upload.jks` in this folder, copy `keystore.properties.example` to `keystore.properties` and fill it in.
   Both files are gitignored.
4. Run `./gradlew bundleRelease`. Without `keystore.properties` the bundle is built **unsigned**.

If the key is lost: Play Console → App integrity → App signing → *Request upload key reset*.

## How it works

- `service/StepCounterService`: foreground service (type `health`) that reads `TYPE_STEP_COUNTER` and shows today's steps in an ongoing notification.
- `service/BootReceiver`: restarts tracking after a reboot or an app update, if the user left it on.
- `data/StepStore`: per-day sensor steps (handles midnight, reboots and reset). Uses the **same prefs file and keys as the old build**, so today's count and the tracking toggle carry over on update.
- `data/LegacyMigration`: one-time import of goal, history and toggle from the old app's AsyncStorage database (`RKStorage`).
- `data/WalkRepository`: goal, tracking toggle, manually added steps.
- `ads/`: UMP consent first, then the AdMob SDK, then an anchored adaptive banner.
- `ui/`: Home, History and Settings screens in Compose.

## Before you upload

- [ ] Sign with the upload key (above)
- [ ] Test on a real phone: permission prompt, notification, counting with the app closed, reboot, midnight rollover
- [ ] Install over the live 1.0.1 build and check that history and today's steps carry over
- [ ] Record the foreground-service demo video and add the link in Play Console → App content → Foreground service permissions
- [ ] Data safety: set "Data is encrypted in transit" to **Yes**
- [ ] Re-publish `legal/privacy-policy.html` (GitHub Pages). It was updated for 18+, encryption and boot restart
