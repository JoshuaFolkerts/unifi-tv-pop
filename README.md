# unifi-tv-pop

Pop-up camera overlays for Google TV and Android TV, triggered over HTTP.
Built for UniFi Protect cameras, and a drop-in replacement for [PiPup](https://github.com/rogro82/PiPup).

When someone rings the doorbell, Home Assistant (or anything that can send an HTTP request) tells the TV to show
a small live camera window over whatever you are watching, then it disappears on its own.

## Differences from PiPup

PiPup plays video with Android's `VideoView`, which can't open the `rtsps://` links UniFi Protect gives you.
UniFi TV Pop uses [Media3 ExoPlayer](https://developer.android.com/media/media3/exoplayer). It:

- plays UniFi Protect streams. Paste the `rtsps://…:7441/…?enableSrtp` link from Protect and it is converted to
  the equivalent plain RTSP stream on port 7447 automatically
- forces RTSP over TCP, because RTP over UDP is often dropped by firewalls between VLANs
- plays H.265/HEVC (newer UniFi cameras) and H.264 with the TV's hardware decoder
- also plays HLS (for example Home Assistant's camera proxy), MP4, images and web pages
- keeps PiPup's API and port (7979), so existing automations work unchanged

## Quick start

1. **Install** the APK on the TV ([build it](docs/development.md) first):

   ```powershell
   adb connect <tv-ip>
   adb install app-debug.apk
   ```

2. **Allow the overlay.** Google TV hides the "Display over other apps" screen, so grant it with adb:

   ```powershell
   adb shell appops set dev.unifitvpop SYSTEM_ALERT_WINDOW allow
   ```

3. **Open UniFi TV Pop once** on the TV. It shows the address it listens on and whether the permission is granted.
   From then on it starts by itself when the TV boots.

4. **Send a test:**

   ```powershell
   Invoke-RestMethod -Method Post -Uri http://<tv-ip>:7979/notify -ContentType application/json `
     -Body '{"title":"Front door","message":"Motion","duration":20,"media":{"video":{"uri":"rtsps://<nvr-ip>:7441/<token>?enableSrtp","width":480}}}'
   ```

If PiPup is installed on the TV, disable it first. Only one app can use port 7979:
`adb shell pm disable-user --user 0 nyc.savin.pipup` (undo with `pm enable`).

## Documentation

| Guide | What's in it |
|---|---|
| [Installation](docs/installation.md) | Developer options, adb, permissions, replacing PiPup, several TVs |
| [UniFi Protect setup](docs/unifi-setup.md) | Getting the stream link, VLAN/firewall rules |
| [Home Assistant](docs/home-assistant.md) | `rest_command`, doorbell and motion automations |
| [HTTP API](docs/api.md) | `/notify` and `/cancel` reference, every field |
| [Troubleshooting](docs/troubleshooting.md) | Black video, no pop-up, debugging with `adb logcat` |
| [Development](docs/development.md) | Building, tests, project layout |

## Requirements

- Android TV / Google TV running Android 8.0 or newer (tested on an onn 4K Pro, Android 14)
- The TV must be able to reach the NVR on TCP 7447, and whatever sends notifications must reach the TV on TCP 7979

## Limitations

- Camera audio is always off.
- One pop-up at a time: a new `/notify` replaces the one on screen.
- The API has no authentication, the same as PiPup. Keep port 7979 reachable only from your own network.
