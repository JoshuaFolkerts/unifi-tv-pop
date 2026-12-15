# Troubleshooting

Most problems are visible in the TV's log:

```powershell
adb logcat -s UnifiTvPop
```

## Nothing appears

| Check | How |
|---|---|
| The request reaches the TV | The sender gets `ok` back. A timeout means a firewall or the wrong IP |
| The service is running | Open the app on the TV; it shows the listening address |
| The overlay permission | `adb shell appops get dev.unifitvpop SYSTEM_ALERT_WINDOW` must say `allow`. The log says `Overlay permission not granted` otherwise |
| Port 7979 is free | Log says `Port 7979 is in use by another app`, usually PiPup. Disable it (see [Installation](installation.md#replacing-pipup)) |
| The JSON | A 400 response explains what's wrong. Send `Content-Type: application/json` |

## The pop-up shows but the video is black

1. **The TV can't reach the NVR.** Run `adb shell "ss -tn | grep 7447"` while the pop-up is open.
   `SYN-SENT` means a firewall is blocking it. See [UniFi Protect setup](unifi-setup.md#firewall-and-vlans);
   the usual culprit is a policy whose **source port** isn't *Any*.
2. **Playback error.** The log shows `Playback failed for <url>` with the reason.
3. **Wrong link.** Test it from a PC: `ffprobe -rtsp_transport tcp rtsp://<nvr>:7447/<token>`.
   If that fails too, re-copy the link from Protect.

Screenshots taken with `adb exec-out screencap` can show hardware-decoded video as black, depending on the device.
Look at the TV itself, or check the log for `c2.*.hevc.decoder` / `avc.decoder` lines, which show the decoder started.

## "ID Header missing"

Seen with older builds. UniFi streams include an Opus audio track that Media3 1.5's RTSP Opus reader rejects, and
that stopped the whole stream. Current builds disable audio tracks, so update.

## The pop-up looks see-through

Seen with older builds. Android 12+ caps untouchable overlays at 80% opacity. Current builds don't use that flag.

## adb says `unauthorized`

Accept the **Allow USB debugging?** prompt on the TV. If it never appears, run
`adb disconnect <tv-ip>:5555` then `adb connect <tv-ip>:5555` again.
