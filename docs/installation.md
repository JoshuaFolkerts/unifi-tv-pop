# Installation

## 1. Turn on developer options on the TV

1. Settings > System > About, select **Android TV OS build** seven times.
2. Settings > System > Developer options:
   - **USB debugging** on (on many Google TV devices this also enables network adb on port 5555), or
   - **Wireless debugging** on (newer devices; pair first with `adb pair <ip>:<pairing-port>` and the code on screen).

You need adb from the [Android platform tools](https://developer.android.com/tools/releases/platform-tools).

## 2. Connect and install

```powershell
adb connect <tv-ip>:5555
adb install -r app-debug.apk
```

With Wireless debugging, connect to the IP:port shown on the Wireless debugging screen instead of 5555.

The first connection shows an **Allow USB debugging?** prompt on the TV. Choose **Always allow from this computer**.

## 3. Grant the overlay permission

Google TV does not show the "Display over other apps" setting for sideloaded apps, so grant it with adb:

```powershell
adb shell appops set dev.unifitvpop SYSTEM_ALERT_WINDOW allow
```

Check it with `adb shell appops get dev.unifitvpop SYSTEM_ALERT_WINDOW`; it should say `allow`.

## 4. Start it

Open **UniFi TV Pop** from the apps row once. The screen shows:

- the address it listens on, for example `http://192.168.20.70:7979`
- whether the overlay permission is granted

The app runs a small foreground service. It starts again on its own after a reboot (`BOOT_COMPLETED`).

## Replacing PiPup

UniFi TV Pop uses PiPup's port (7979) and API, so only one of them can run. Disable PiPup:

```powershell
adb shell pm disable-user --user 0 nyc.savin.pipup
```

To go back: `adb shell pm enable nyc.savin.pipup`.

If PiPup still holds the port, UniFi TV Pop logs `Port 7979 is in use by another app` and stops instead of crashing.

## Several TVs

Repeat steps 2–4 for every TV, then add a firewall rule for each TV's IP if your TVs and cameras are on different
networks (see [UniFi Protect setup](unifi-setup.md)). Each TV listens on its own IP, so send the notification to every TV
you want it on.

## Updating

Install a new APK over the old one with `adb install -r`. Settings and the overlay permission are kept.
