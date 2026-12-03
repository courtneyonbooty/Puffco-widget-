# Puffco+ 0.7.0 verification

Build date: 2 December 2026.

## Host checks

- Native Java/resources compile against API35, minimum API31; original package and signing identity retained.
- 40 protocol framing/auth/decoder/write-whitelist checks.
- 24 Start eligibility checks: freshness, connection, busy state, device state, selected/expected slot and profile validity.
- 28 updater policy checks: pinned HTTPS repository, package/version/SDK, certificate, size/checksum and invalid paths.
- 21 widget size/font-scale checks and theme resolution checks.
- Favourite limit, legacy four-to-three migration and ordering checks.
- 35 measured heating/session-progress, RGB versus animation-table metadata, duration encoding preservation and accent contrast checks.
- Profile transaction fixtures cover successful readback, a device write with lost acknowledgement, restoring original values and End preempting rollback. These are simulated transport fixtures, not physical firmware tests.
- 44 neutral body-contrast, tile and single-control layout checks; direct immutable widget Start/End intent checks.
- Manifest/compiled APK checks: exact existing seven permissions, private service/lighting activity/widget receiver/APK provider, no runtime libraries, no cleartext traffic or backup.
- Original certificate and signed update metadata are verified again after the final build.

## Android checks

The first API31 native run passed 346 layout/signing checks with the redesign: real RemoteViews inflation/measurement in ten size cases, two font scales, dark/light and offline/idle/heating fixtures, favourite tile presence and installed/archive signing/provider checks. App screenshots were inspected from that running build. These fixtures do not establish live Bluetooth compatibility.

An actual signed 0.6.0 → 0.7.0 Android package upgrade passed: favourites/order, theme, units, pairing record, automatic-check opt-out and a local preset survived. Final candidate rebuilds were also installed in place. This is package upgrade evidence, not an assertion that the in-app installer approval journey has been exercised.

## Hardware and unsupported features

No physical Peak Pro or S24 is attached. BLE connection, RGB/charging metadata reads, profile configuration acknowledgement/readback, reconnect, action haptics, Samsung stack behaviour and physical timing remain device acceptance checks. Profile-write formats are grounded in inspected community code, preserve the readable duration encoding and use guarded readback/rollback, but firmware compatibility is not certified.

Physical multicolour Experience generation/apply/readback is blocked: the available code exposes table references but does not establish a verified encoder with palette/effect/timing limits. Brightness paths also conflict across clients. Those writes are absent from the whitelist and physical apply is disabled. Local Experiences are functional app-only approximations, not native device effects or frame-synchronised reproductions.

The updater's network/parser/package/certificate/integrity code is implemented. A signed Android package upgrade/prefs-preservation test is distinct from the app's complete download → permission → installer user approval → relaunch journey; physical S24 installer approval remains unverified. Android user action is always required. No silent installation or device-command replay.

## Research provenance

See RESEARCH.md for inspected repositories, official widget/installer guidance, Puffco support pages, Reddit starting-point reports, source conflicts and resulting design decisions. The referenced web CLI does not scan Java/XML, so no zero-file web score is reported as a native UI pass.

## Final native candidate

Final native fixture run passed 346 Android layout/signing checks again. Dark/light Control, Profiles and Settings were refreshed and inspected, and a 24-frame Android View ring capture was encoded as a short fixture clip. There were no app AndroidRuntime errors in that capture log. The software emulator displayed a System UI ANR during a later continuously animated Lighting preview; performance on representative hardware remains unverified. A reduced-motion static Lighting capture succeeded and was visually inspected. UI Automator returned a null root for that capture, so no interaction-automation success is inferred from it. No emulator result establishes physical BLE compatibility.

Six additional native Experience data checks passed: persistence, palette ordering, edit, selection, duplicate identity and deletion, using the actual Android JSON/preferences implementation. Fixture preferences were restored afterwards. Final release APK metadata/signature checks passed after placing the original launcher raster in drawable-nodpi to avoid density upscaling and clearing unavailable connected-profile click handlers.

## Version 0.7.1 — 3 December 2026

141 targeted motion assertions passed, verifying bounded monotonic heating/cooling, continuous retargeting on reversal, no restart on repeated readings, no extrapolation, stale/reset snapping and large clock values. Glow timing now uses a local elapsed origin instead of float seconds since device boot. Fractional arc ends avoid stepping in 1.5-degree increments. Foreground redraw follows display frames; static widget readings remain exact. Battery centring uses measured text width and font metrics rather than hard-coded coordinates. Build, signing, compiled APK and existing host suites are rerun. No new physical S24 performance or visual-alignment test is claimed for this patch. Earlier 0.7.0 emulator/upgrade results above remain scoped to that version.
