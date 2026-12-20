# Puffco+ 0.23.0 for iPhone

This one-off iOS 17+ build is separate from the Android updater. The Swift app contains its whole interface, a Core Bluetooth transport and a WidgetKit extension. It can open without a server or a website login. It targets Lorax-capable Peak Pro devices.

## Installation

The device package is unsigned. iOS requires an Apple-issued signing identity. Saving the IPA in Files does not install it. For a private build, sign the containing app and its widget together using the same development team, corresponding identifiers and the appropriate provisioning profiles. Do not put any keys, passwords, device IDs or provisioning profiles into this repository.

- [Apple platform security and app signing](https://support.apple.com/guide/security/app-code-signing-process-sec7c917bf14/web)
- [Apple registered-device distribution](https://developer.apple.com/help/account/provisioning-profiles/create-an-ad-hoc-provisioning-profile/)

The verified build was produced by [the macOS runner](https://github.com/courtneyonbooty/Puffco-widget-/actions/runs/50625690611). Its IPA SHA-256 is `8c0ae94c112c917e90cb0cba59174f188559aa6fd10476e52511ea5a87213ffb`. Rebuilding later can produce a different hash.

## Controls

1. Close other Bluetooth connections to the Peak Pro. Open Control and tap Connect. Choose the device and check its readings and four profiles. Never start a session to check pairing.
2. Choose a profile or open Curves. Preparing a curve backs up the original profile fields and requires a separate Start. Edit the temperature points, save a copy, and add favourites from Curves and Profiles.
3. Use Analytics for session replay, comparisons, battery readings and chambers. Set the device colour in Settings. Add each physical chamber separately and confirm when you fit it. The cleaning lock governs starts sent through this app. It has no control over the hardware button or other clients.
4. Settings includes appearance, hold to start, device controls, encrypted backups, and optional Live Activity details. A manual backup is portable between the iPhone companion and this build. Android backups have a different data model. Connections and live commands are never restored.

## Differences and verification

- The small and medium widgets and Lock Screen shortcuts open controls. The Control Centre shortcut requires iOS 18. Live Activities show confirmed readings, time and Stop while supported by the current app session. They can go stale. A shortcut never starts heating.
- Keep Control in the foreground during curves. If readings stop or a Stop is unconfirmed, check the device directly. A disconnected phone cannot guarantee a stop. A curve is never automatically resumed.
- The installed app can save encrypted copies in Files while open and idle, keeping up to five verified automatic files. Keep a separate copy and its recovery password before removing the app. The browser edition supports manual files. Pairing identities can differ between the native app and a browser.
- Profile changes are limited to supported names, target temperatures and durations. Stealth and a subset of lantern formats are supported. The Android lighting engine, continuous home-widget updates and background job scheduler have no direct equivalent in this build.
- `node Support/test.cjs` checks the actual control scripts with an in-memory GATT device and encrypted backup fixtures. `swift test` checks protocol guards. On a Mac with Xcode and an iOS simulator installed, `bash build.sh` builds both targets, launches the simulator and checks the unsigned device bundle.
- Simulator and fixture checks do not test a physical radio, heating, device firmware, lock-screen delivery or signing. Physical verification is outstanding.
