# unifi-tv-pop

Android TV app (Kotlin, Media3 ExoPlayer, NanoHTTPD) that shows PiPup-compatible pop-up overlays on port 7979,
built for UniFi Protect camera streams. User docs are in `README.md` and `docs/`.

## Commands

- Tests: `./gradlew testDebugUnitTest` (JVM only, no device)
- APK: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
- CI (`.github/workflows/build.yml`) runs both on every push and uploads the APK as an artifact.
- Needs JDK 17 and Android SDK platform 35. If they aren't on PATH, set `JAVA_HOME` and `sdk.dir` in `local.properties`.

## Deploying to the TV

```
adb connect <tv-ip>:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell appops set dev.unifitvpop SYSTEM_ALERT_WINDOW allow   # only needed on first install
adb shell am start -n dev.unifitvpop/.MainActivity               # starts the service
```

The service isn't exported, so `am start-foreground-service` fails; launch the activity instead.
Test with a POST to `http://<tv-ip>:7979/notify`. Logs: `adb logcat -s UnifiTvPop`.
Screenshots: `adb exec-out screencap -p > shot.png`. Overlays are hidden while the TV shows a Settings screen.

## Things learned the hard way

- PiPup (`nyc.savin.pipup`) holds port 7979; it must be disabled (`pm disable-user --user 0`).
- `Color.parseColor("")` throws `StringIndexOutOfBoundsException`, not `IllegalArgumentException`.
- UniFi streams carry an Opus audio track that Media3 1.5's `RtpOpusReader` rejects ("ID Header missing"),
  which kills the whole stream. Audio tracks are disabled through track selection for this reason.
- `FLAG_NOT_TOUCHABLE` makes Android 12+ cap the overlay at 80% opacity; it is deliberately not set.
- Black video plus `SYN-SENT` to NVR:7447 in `adb shell "ss -tn"` means a firewall block, not an app bug.
  UniFi policies need **source port Any**.

## Code style

- Always wrap `if` / `else if` / `else` bodies in braces, even one-liners.
- Comments explain why, not what. Keep the HTTP layer (`NotifyServer`) free of Android classes so it stays JVM-testable.
