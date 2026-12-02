# Puffco+

Independent native Android companion for a modern Lorax-capable Puffco Peak Pro. Android 12+, including Samsung S24. Version 0.6.0 redesigns the app and widgets in neutral dark and light themes. Medium and large widgets have up to three favourite tiles. In-app updates and responsive small strips are included. This remains a device-test build; live Bluetooth behaviour needs verification on the owner's Peak Pro.

[Download the updater-enabled APK](https://raw.githubusercontent.com/courtneyonbooty/Puffco-widget-/main/downloads/PeakWidget-0.6.0.apk)

## Setup

Already on 0.3.0 or newer? Open **App updates → Check for updates**, download the new version, then confirm installation.

For an initial installation or manual fallback, install this APK over your existing Puffco+ installation. The package and signing key are unchanged, so Android can preserve your settings. This one manual installation adds the updater; later builds can be downloaded inside the app.

Open Puffco+, grant Nearby devices, close Puffco Connect, and choose your own Peak Pro. Readings and four on-device profiles appear after authentication. Check their names, temperatures and durations before the first heat cycle. Tap a profile to select it; tap Start in the app to confirm heating (the widget starts directly). End sends an abort. No heating command is automatically replayed.

Leave with Home to keep the Bluetooth connection running. Disconnect when finished. Swiping the app away disconnects the service. Bluetooth disconnection does not end a heating cycle: use the Peak Pro's physical control if the connection or End confirmation fails. A temperature reading does not certify that the chamber is safe to touch or clean.

## App and appearance

Control, Profiles and Settings are separate screens with fixed bottom navigation. Choose Dark, Light or Phone in Settings. The app and widgets use the same choice; Dark is the default. Temperature remains the main readout. Device pairing, units, widget preferences, privacy and updates are available in Settings.

Start requires a fresh idle device and a validated selected profile. Widget Start/End trigger directly through the connected service; app Start retains a confirmation. Theme changes and page navigation do not issue heat commands or reset saved profiles.

## Resize and Samsung stacks

Tap Add widget, or use your launcher's Widgets picker. Long-press and drag the resize handles. Android chooses a layout that fits the available width and height:

| Layout | Minimum content size | Contents |
| --- | --- | --- |
| Tiny | 140 × 64 dp | Temperature/state/timer text, Start/End button, reading age; tap text to open profiles |
| Short strip | 260 × 64 dp | Live temperature/timer, first two favourites, Start/End button; favourites appear when connected |
| Medium | 250 × 160 dp | Battery, temperature/timer, three favourite tiles, Connect or Start/End button |
| Large | 250 × 400 dp | Large temperature instrument, three favourite tiles and one Start/End button |

The short strip uses your first two favourite profiles in their saved order. Pick and reorder favourites in the app. With fewer than two favourites selected, only those selected are shown. Tap a profile to select it; selecting it does not heat. Tap Start on the widget to heat immediately; that same button changes to End during a session. There is no Pause button.

Larger accessibility fonts raise the large-widget threshold. At short or narrow sizes the widget uses the tiny layout; it does not squeeze a full panel into the space. Exact grid cell counts depend on your launcher and home-screen grid. The Compact widget toggle suppresses the large instrument even when extra space is available. Medium and large widgets use up to three individual favourite tiles that expand into the available height. Choose them in Profiles → Favourites, with Add / edit favourites and Reorder saved. The limit is three, including when migrating older four-favourite selections (the first three are retained). Only saved device profiles can be favourites. The short strip displays the first two, and the tiny layout prioritises its readout and Start/End control. Selecting a tile changes the profile without heating. During a session the existing service blocks profile changes.

The widget Start control sends a command directly with the selected slot; the service rechecks connection, fresh telemetry, idle state and selected profile settings immediately before sending heat. No app page or confirmation opens. End is also direct, and remains available with stale telemetry while connected. If disconnected, Connect opens the app for pairing/reconnection. No command is saved for replay after reconnecting.

On Samsung One UI, resize Puffco+ and the other widget to the same cell size, then long-press and choose Create stack / Edit stack, or add it to a matching stack. The app uses a normal resizable Android widget with a 140 × 64 dp resize minimum. Stack availability is controlled by Samsung's launcher; it has not been verified on the owner's physical S24.

## In-app updates

In Settings → App updates, tap Check for updates. A newer release shows its notes and download size. Download it, then tap Install downloaded update. End any heat cycle and disconnect first. Android may ask you to allow Puffco+ as an installation source, and still asks you to approve installation. Nothing installs silently.

Optional checks on app open are off by default. There is no background push service. Published builds are discovered through this repository's `updates/latest.json`. The app checks the exact repository address, file size, SHA-256, package/version, Android compatibility and original signing certificate. It rechecks the file before giving Android's installer temporary read access. If a check fails, installation is not offered.

See [UPDATING.md](UPDATING.md) for the publishing procedure used for future updates from ChatGPT. Source changes alone do not publish an APK; source, signed download and feed must be released together.

## Privacy and scope

No Puffco account, advertising, analytics, location collection, camera, microphone or accessibility access. Bluetooth stays local. Internet is used only for update metadata and APK downloads from GitHub; GitHub receives normal request information such as the phone's IP address. No device readings, profile data or Bluetooth identifiers are sent to GitHub.

Nearby devices, connected-device foreground service, notifications, internet and Android's request-to-install-packages permission are declared. The chosen Bluetooth address/name, cached profiles, favourites, units, update preferences and verification metadata remain in app-private storage. Backup is disabled; uninstalling clears them. Downloaded updates are also private until a read-only grant is given to Android's installer.

The app reads/selects the four saved device slots; it does not fetch cloud-only profiles, change saved temperatures/durations, flash firmware, or implement heat curves. Sync cloud-only profiles to the device with Puffco Connect first. Legacy flat-GATT firmware and Pause are not supported. Unknown timer formats show unavailable rather than invented countdowns.

## Build and validation

Requires JDK 17+ (tested with JDK 21), Python 3, zip, Android SDK platform android-35 and build-tools 35.0.0. No Gradle or third-party runtime dependencies.

Set `ANDROID_HOME`, `PEAK_KEYSTORE` and `PEAK_KEYSTORE_PASS` in your environment. Keep the original signing identity private; never commit it. Then run:

```bash
./tests/run.sh
./build.sh
python3 tests/check_apk.py
python3 scripts/prepare_update.py dist/PeakWidget-0.6.0.apk
```

See [VALIDATION.md](VALIDATION.md) for completed checks and remaining device tests. Protocol attribution and MIT notices are in `assets/THIRD_PARTY_NOTICES.txt` and inside the app. Puffco+ is not affiliated with or endorsed by Puffco.
