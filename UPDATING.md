# Publishing an app update

The app checks this public repository's `updates/latest.json` over HTTPS. APKs are versioned under `downloads/`. Checking is manual unless the user enables checks on app open. There is no always-on push service and no silent installation.

To publish from a future ChatGPT session:

1. Fetch the repository's current main branch and preserve unrelated changes. Read its current instructions and validation notes.
2. Implement the requested changes and increment both `versionCode` and `versionName` in `AndroidManifest.xml` and update the visible version labels in `MainActivity.java`. Never reuse or decrease a published version code.
3. Obtain the original private signing backup from the owner's private files if the signing key is no longer available locally. The backup is `PeakWidget-PRIVATE-signing-backup.zip`. Never put its contents, any keystore or password into this repository or an APK.
4. Run `./tests/run.sh`, build with `./build.sh`, and run `python3 tests/check_apk.py` with `ANDROID_HOME` set. Run the Android widget instrumentation for layout changes when an emulator/device is available.
5. Update `updates/release-notes.txt`. Run `python3 scripts/prepare_update.py dist/PeakWidget-VERSION.apk`. This verifies the signing certificate and source version, copies the APK into `downloads/` and generates the checksum/size/version feed.
6. Commit the source, versioned APK and `updates/latest.json` together. Preserve older versioned APKs. Never publish a feed pointing to a missing or unverified APK.
7. Fetch the public feed and download URL without authentication. Verify their version, size, SHA-256 and signing certificate against the local artifact before reporting success.

A source commit alone does not publish a signed app update. Building requires the original signing key, provided privately as `PEAK_KEYSTORE` and `PEAK_KEYSTORE_PASS`. No signing credentials are stored in GitHub. Do not introduce a new key for an existing installation.

## Feed schema

`schemaVersion`, `packageName`, `versionCode`, `versionName`, `minSdk`, `apkUrl`, `sha256`, `sizeBytes`, `releaseNotes`, `publishedAt`.

The client pins the repository path, HTTPS, package name and SHA-256 signing certificate. Downloads are capped at 25 MiB with timeouts. Checksum, exact length, package ID, increasing version, Android compatibility and signing certificate are checked. The downloaded file is rechecked before installation. A private, read-only content provider grants Android's installer access to the APK; it does not expose other files.

The user must finish heating and disconnect the Bluetooth service before opening the installer. Android requires user approval and may require the user to allow Peak Widget as an installation source. There is no root or accessibility automation.
