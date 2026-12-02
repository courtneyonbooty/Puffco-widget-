# Validation — Puffco+ 0.6.0

Build date: 2 December 2026.

## Completed host checks

- Native Java/resources compiled against API 35, minimum API 31; universal signed APK.
- APK signature verified using Android SDK apksigner. Same original RSA signing certificate as versions 0.1.0 and 0.2.0.
- 38 protocol checks: auth fixture, packet framing, response status/sequence, write whitelist, telemetry decoders, invalid numeric data and state semantics.
- 24 Start eligibility checks: freshness, connection, in-flight operations, device state, valid profile and expected slot.
- 28 update policy checks: pinned HTTPS repository, forbidden hosts/redirect targets/query/path traversal, package/version/SDK, maximum size and checksum rejection.
- 21 layout selection checks: short/narrow, compact/full, compact preference and accessibility font scale.
- Manifest and compiled APK checks: exact seven declared permissions, private service/widget receiver, private read-only APK provider with URI grants, backup disabled, widget component and dex/assets.
- Prepared update feed checked against the signed APK's actual version, byte count, checksum and certificate.

## Android and device validation

The prior version 0.3.0 installed successfully in an Android 35 software emulator. All 36 Android layout/signing checks passed: Start/End bounds in tiny, compact and full layouts at eight size cases with 1.0 and 1.3 font scales; installed/archive signing information; pinned certificate; private APK provider URI-grant configuration. This tests real RemoteViews inflation and measurement, not just XML parsing. No physical Peak Pro or S24 is attached here.

The 0.4.0 connected strip adds two favourite shortcuts at 260 × 64 dp. All 160 Android layout/signing checks passed for 0.4.0, including offline, connected-idle and connected-heating fixtures across ten widget sizes and two font scales. The strip checks verify that temperature text, both quick-profile buttons, Start and End are visible and remain inside the bounds at widths of 260, 300 and 350 dp. Fixtures simulate data and do not establish physical device connectivity.

Remaining hardware checks: pair/read-only telemetry and imported profiles; one attended Start/End with physical control available; widget updates/backgrounding; resize across the actual One UI grid and stack with a same-size widget; unknown-source permission and Android installer confirmation on the S24. No test count or emulator result establishes live Bluetooth compatibility or a security certification.

The updater is designed to reject invalid metadata/files and require Android approval. A real future-version installation on the S24 remains an acceptance test. The app never reconnects and replays a heating command, and updating requires the Bluetooth service to be disconnected.

## Version 0.5.0 redesign checks

Host checks pass for the existing Bluetooth protocol, Start eligibility and update validation. The 21 size-selection checks, theme resolution checks and 42 neutral-palette contrast/flexible-list checks pass. Both themes retain >=4.5:1 for body text on their actual neutral surfaces.

The referenced web audit CLI does not scan Android Java/XML, so its zero-file numeric score is not used as evidence. The expanded native harness is included for collection inflation, list item counts, scrolling, scroll retention, bounds and both palettes. The 0.5.0 native run is incomplete: the API 35 emulator lost system services before app installation; an API 31 run exposed an invalid ordinary FrameLayout in the test harness, now replaced by AppWidgetHostView. These runs are not counted as passing native tests. The host tests and signed APK checks above passed; the physical S24/Peak Pro checks remain outstanding.

## Puffco+ branding

The launcher/app label, update dialogs and connection notification now say Puffco+. The launcher artwork is the supplied P+ symbol with its wordmark removed using the built-in image editor. The prompt preserved the P/plus silhouette and spectral accent on black, with no text. Package ID, original signing certificate, stored preferences, update URL and Bluetooth command rules remain unchanged. Build and signature checks were repeated after adding the final symbol-only icon.

## Version 0.6.0 checks

All host suites pass after the favourite tile and single-control change: 38 protocol, 24 Start eligibility, 28 update-policy, 21 size-selection, theme checks, favourite limit/migration/order and Start/End state transitions, manifest and 44 contrast/tile/control checks. Widget Start and End are bound to immutable direct foreground-service intents; Start carries the expected selected slot into the existing worker validation. Ineligible connected Start has its click handler cleared. Stale connected states retain End. The signing identity and package remain unchanged.

The Android instrumentation source was updated for fixed favourite tiles and one control; no new passing native/emulator result is claimed. Physical Bluetooth, launcher resizing and One UI stacks remain unverified on an attached device. The supplied symbol-only launcher icon and neutral themes are retained.
