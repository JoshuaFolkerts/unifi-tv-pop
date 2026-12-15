# Development

## Build

Requirements: JDK 17 and the Android SDK (platform 35). Android Studio provides both.

```powershell
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

Without Android Studio, set `sdk.dir` in `local.properties` (not committed) or the `ANDROID_HOME` environment variable.

## Test

```powershell
./gradlew testDebugUnitTest
```

Unit tests run on the JVM, with no device needed:

| Test | Covers |
|---|---|
| `NotifyServerTest` | The HTTP API over a real socket: routing, status codes, JSON validation, callbacks |
| `UnifiUrlTest` | UniFi `rtsps://…:7441` → `rtsp://…:7447` rewrite and the URLs it must leave alone |
| `GravityTest` | PiPup `position` values → screen corner |

Overlay drawing and video playback need a real TV. After installing, send a test pop-up (see the README) and check
`adb logcat -s UnifiTvPop`.

## Layout

```
app/src/main/java/dev/unifitvpop/
  NotifyServer.kt    HTTP API (NanoHTTPD); validates requests and hands JSON to callbacks
  OverlayService.kt  Foreground service; owns the server and draws the overlay (text, ExoPlayer, image, WebView)
  UnifiUrl.kt        Rewrites UniFi Protect RTSPS links to plain RTSP
  MainActivity.kt    Status screen: listening address and overlay permission
  BootReceiver.kt    Starts the service after boot
```

## Dependencies

| Library | Why |
|---|---|
| `androidx.media3` (exoplayer, rtsp, hls, ui) | Playback of RTSP, HLS and files |
| `org.nanohttpd:nanohttpd` | Embedded HTTP server, the same one PiPup uses |
| `androidx.core` | `ServiceCompat.startForeground` across API levels |

## Design notes

- **Foreground service type `specialUse`**: it has no time limit on Android 15, and it may start from `BOOT_COMPLETED`,
  which `dataSync` and `mediaPlayback` can't.
- **Not focusable**: the overlay never takes remote input, so the app underneath stays in control.
- **No `FLAG_NOT_TOUCHABLE`**: Android 12+ would force the overlay to 80% opacity.
- **Audio disabled by track selection**, not by volume, so UniFi's Opus track is never set up.
