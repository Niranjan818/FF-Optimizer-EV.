# HEAVEN SOCIETY — Free Fire Booster

A compact, lightweight, no-root Android booster that gets a phone ready
for Free Fire. Version **2.0** (versionCode 20), package
`com.ev.ffoptimizer`, Android 7.0+ (minSdk 24, targetSdk 34).

> Note the trailing dot in the repository name: `FF-Optimizer-EV.` —
> without it, GitHub returns 404. The app itself is branded
> **HEAVEN SOCIETY** with a gold crown + HS shield logo.

## Design

Three tabs only — **Home, Games, Settings** — with a calm navy/gold
professional UI, no ads, and no clutter:

- **Home:** Ready Check, phone status, Boost, Boost & Play Free Fire,
  Gaming Mode, and Restore.
- **Games:** Free Fire pinned first, app manager with Protect buttons,
  and the bloatware list. This heavier page is built lazily on first
  open, so startup stays light.
- **Settings:** device mode, lag tips, FPS test, sensitivity helper,
  Free Fire graphics advice, permissions, Protected apps, Samsung GOS
  info, theme, Trust & privacy, and About.

## Features that help gameplay

- **Ready Check:** Free Fire found, free RAM, battery, temperature,
  refresh rate, network type/link estimate, free storage, protected
  count, warnings, and last boost — in a few lines, not a dashboard.
- **Boost & Play:** two-pass background-app close, own-cache clear,
  own-resource trim, DND + longer screen timeout if permitted, then
  Free Fire launches last. No overlay runs over the game.
- **Protected apps allowlist:** boost never closes apps you protect
  (recorder, messaging, banking, or anything that must keep running).
  Default SMS, browser, home, keyboard, phone, Settings, and Free
  Fire are always protected.
- **Restore:** your previous DND filter and screen timeout are saved
  before the app changes them and can be restored anytime.
- **Gaming Mode:** DND + screen timeout + boost in one tap.
- **Quick actions:** Free Fire storage settings (clear cache safely),
  display settings (refresh rate), Virtual RAM / Game Mode OEM
  settings shortcuts, and Free Fire battery-setting check.
- **Warnings that matter:** Battery Saver, thermal throttling, heat,
  low storage, network type, and long uptime.
- **Tuning advice:** Free Fire graphics by RAM, sensitivity by DPI and
  play style, Low/Mid/High device modes, and an honest in-app FPS
  test that measures this app's display frames, not game FPS.
- **App manager + bloatware list:** sizes with Usage Access, search,
  sort, Protect toggle, and uninstall only through Android's own
  confirmation screens.

## Honest limits

- No root, no overlay, no accessibility service, no game-file or
  memory modification, and no gameplay automation.
- Android does not let one app overclock the CPU or raise another
  app's CPU priority without root. The boost frees RAM/CPU by closing
  background apps and stopping interruptions; closed apps can restart,
  and "free RAM gained" is an estimate.
- Closing messaging apps can delay notifications until they are
  opened again. Protect any app that must keep running.
- No third-party app can guarantee another company's ban decisions.
  This app only uses public Android APIs outside the game, but use it
  at your own judgement.

## Trust & privacy

**No INTERNET permission**, no ads, no account, no tracking, and no
network/analytics code. App lists, sizes, settings, and boost history
stay on the device.

| Permission / access | Why |
| --- | --- |
| `KILL_BACKGROUND_PROCESSES` | Ask Android to close background apps during boost |
| `ACCESS_NETWORK_STATE` | Show Wi-Fi / mobile-data type and link estimate |
| `QUERY_ALL_PACKAGES` | List installed apps in Games / App manager / Bloatware |
| `PACKAGE_USAGE_STATS` (Usage Access, granted by you in Settings) | Show app sizes |
| Do Not Disturb access (granted by you in Settings) | Silence interruptions while gaming |
| Write system settings (granted by you in Settings) | Lengthen, then restore, screen timeout |

## Build

No Gradle: plain Java built with the Android SDK tools. You need
JDK 17+ and Android SDK platform 34 + build-tools 34.0.0:

```bash
sdkmanager "platforms;android-34" "build-tools;34.0.0"
JAVA_HOME=/path/to/jdk ANDROID_SDK_ROOT=/path/to/android-sdk ./build.sh
```

Or place them at `toolchain/jdk` and `toolchain/sdk` (gitignored).
The default build signs with a local **debug** keystore for personal
testing only. For release, use your own keystore kept outside git:

```bash
KEYSTORE=/path/to/release.keystore KEY_ALIAS=your-alias \
KEYSTORE_PASSWORD=... KEY_PASSWORD=... ./build.sh
```

Output is `./Heaven-Society-FF.apk` unless `OUTPUT_APK` is set. APKs
and keystores are gitignored and should not be committed; build from
source instead of trusting a prebuilt APK.

## Tests

```bash
python3 -m unittest discover -s tests -v
```

## Project layout

```text
AndroidManifest.xml
build.sh
res/drawable/ic_launcher.xml        (Heaven Society logo)
src/com/ev/ffoptimizer/MainActivity.java
src/com/ev/ffoptimizer/DeviceMode.java
tests/test_static.py
```

## License

No license file is included yet, so reuse and redistribution rights
for this code are not granted by this repository. The in-app Open
Source Licenses page covers the Android SDK / Apache License 2.0
summary only.
