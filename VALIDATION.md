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

## Version 0.8.0 — 3 December 2026

Six responsive native layouts replace stretched profile tiles with bounded-height favourites and circles that use the remaining space. Header battery alignment, labelled duration, unknown offline telemetry and direct reconnect are shared across layouts. App appearance and the selected Experience palette drive every widget; widget colours are contrast-adjusted against the actual surface. Continuous local Experience animation remains app-only.

Active widgets interpolate bounded received values at about four visual frames per second, without additional BLE reads or predicted temperature. The foreground app retains frame-aligned drawing. Reduced motion disables interpolation.

Idle checks use a two-minute cadence and ten-minute inactivity deadline. Automatic reads do not reset the deadline; interaction and observed activity do. A final fresh state read and pending-command check precede disconnect. Active checks and a fifteen-second command acknowledgement window remain fast. Cached quiet-state readings are display-only; strict Start freshness and immediate preflight reads remain required. Physical starts may have up to two-minute detection latency during idle polling. Android scheduling is not an exact timing guarantee.

Host checks include 27 size/font cases, 51 progress/lighting/contrast assertions, 141 motion checks, 18 idle-policy cases and 56 contrast/tile checks, alongside existing protocol, action, updater and transaction suites. API31 native fixtures cover 910 layout/signing checks across fifteen sizes, two fonts, two themes and three connection/session states, including shared palette and bounded tiles. Screenshots are simulated fixtures, not a physical Peak Pro session. Final signed package retains package/certificate identity. No physical S24/BLE power, launcher stack or full installer journey verification is claimed.

## Version 0.9.0 — 3 December 2026

67 new native-lantern transport-fixture assertions cover exact RGB mode bytes, the bounded write whitelist, activation confirmation, lost acknowledgements, readback mismatch, activation refusal, restoration followed by confirmed Off, unsupported animation tables, non-idle rejection and End preemption. Existing host suites and compiled package/signature checks also pass. These are simulated I/O tests; physical LED behaviour, firmware support and battery use are not certified. The device UI distinguishes native lantern controls from local Circle effects, with disabled physical controls while disconnected.

The native candidate passed 916 layout/signing and lighting-screen fixture checks. A software-emulator System UI/Quickstep ANR affected the later full-screen capture; clean app View captures were inspected, but no hardware performance success is inferred. After the final palette-strip removal, resource/host/package checks were rerun; that final cosmetic change is not claimed as another full emulator run. Preview screenshots use fixtures, not a connected physical Peak Pro.

Fourteen profile-sync policy checks cover the two-minute deadline, selected-slot changes, active/busy suppression and reconnect reset. Automatic sync shares idle wakeups without resetting the idle timer. The connected Checked label and timestamp are removed from all widget sizes and the app.

Active-session colour resolution now takes precedence over local appearance effects, reading the confirmed selected profile colour at session entry/slot changes. Unknown tables remain neutral. No per-frame lighting reads or guessed table decoding are added.

## Version 0.10.0 — candidate verification

The workspace failed during the first upgrade attempt. The saved signed APK preserved the implementation; source was recovered from it, with chart drawing and command dispatch reconstructed as readable Java. The release must be built from this recovered source, not the earlier binary-only candidate. No missing decompiler methods or placeholder stubs remain.

Host suites pass, including 2,960 curve/wire/trace assertions: dense preset interpolation, exact point boundaries, invalid geometry, copy isolation, no writes before confirmed session, cadence/coalescing, cancellation, state/slot/freshness failures, heater rejection, completion/End, strict runtime write formats and graph gap statistics. Existing protocol, session gate, updater, size/font, theme, profile transaction, motion, idle, lighting and automatic profile-sync suites also pass. Compile/signature and compiled manifest checks pass with the original package/certificate and nine explicit permissions. Camera is only requested for explicit scan; Wake Lock is bounded to active playback.

An emulator package-service failure before installing the candidate is not counted as a pass. Native results are recorded below only after the final candidate succeeds. Physical Peak Pro/S24 behaviour, Samsung stacks, actual thermal curves, brightness/Stealth/Boost and camera optics remain unverified. Readback validates reported values, not physical outcomes. Supported-field restore is explicit/manual; full lighting-table or zone encodings remain unavailable.

Final 0.10.0 candidate: 1,108 native API31 Android layout/signing checks passed. Coverage includes 180 widget size/theme/font/state combinations, app screens, the new curve library/editor/preview/run/graph/device/appearance/target screens, persistent action footers, all eighteen palettes' text contrast, actual Android JSON curve persistence/deletion/schema rejection, local QR encode/decode round trip, and saved graph gap/average statistics. Dark/light Control, curve editor/library, Appearance and disconnected/heating widget View captures were visually inspected. The fixtures are simulated telemetry, not physical device sessions.

The signed 0.9.0 → 0.10.0 package upgrade succeeded, installed versionName was confirmed, and seeded preference bytes survived unchanged. This verifies package upgrade/preservation, not the full interactive in-app download/installer approval journey. Runtime logs contained emulator Messaging/SystemUI telephony crashes; no Puffco+ AndroidRuntime crash was recorded. No hardware performance claim follows from these emulator results.

## 0.11.0

Signed 0.10.0 → 0.11.0 upgrade preserves seeded preferences and legacy curve bytes. Host checks and scoped native suites passed; see [detailed verification](docs/0.11.0-verification.md) for counts, fixtures and physical hardware limits. Analytics uses observed ready transitions and phone-local calendar days. Device names and compact widget state indicators are covered by native RemoteViews checks. No physical Peak Pro/S24 was attached.

## 0.11.1

Full Curves page and appearance/library completion: host suites passed, including 15,883 canonical model and 2,966 runner/wire/trace checks. Scoped native checks passed 49 page and 26 gallery/render/selection assertions. All 18 palette mappings, 12 distinct skins, 9 animated/3 static categories, filters and saved selections verified. See [release verification](docs/0.11.1-curve-page.md). Firmware/heating acceptance remains unverified without the physical Peak Pro.

## 0.11.2

Approved hybrid preview released unchanged. Host suites passed, including 15 device-label cases. Scoped native suites passed 35 hybrid/device-title/recent-order assertions and 49 full-page regression assertions. Original signing certificate and approved APK SHA-256 verified before release. Physical device heating acceptance remains outstanding. See [0.11.2 verification](docs/0.11.2-preview.md).

## 0.11.3 — device and connection badges

Added scalable theme-aware Peak Pro and Proxy outlines to Control and every widget layout that has a device title. Disconnected/unrecognised models use a neutral Bluetooth badge. Connection status now uses Bluetooth/check, slash, progress arc and retry arrows; connected idle remains visually connected and stale telemetry retains a warning. Existing reduced-motion handling is preserved.

Validation: existing JVM/policy/layout-source checks passed; signed APK build, compiled APK metadata and pinned certificate/update-feed preparation passed. No physical Bluetooth device was used for this visual change.

Android emulator startup did not become usable in this session, so native runtime/layout instrumentation was not completed for 0.11.3. Host layout checks and APK compilation passed; on-device visual verification remains outstanding.

## 0.11.4 — target input precision
Temperature table fields fill their weighted columns with 44dp height and zero minimum width. Temperature entry allows a maximum of one decimal digit, including replacement/paste; comma input normalises to a decimal point. All curves share the rounded display function. Time precision and canonical curve values are unchanged to prevent unit-conversion drift. Legacy temperature editors use the same rule. Host suites and signed APK compilation/metadata checks run for this release. Native runtime layout verification remains unavailable in this environment.

## 0.11.5 combined integration
Integrated the startup/navigation candidate into current production source without dropping badge or decimal fixes. Added bounded generated-CBOR runtime session lighting behind explicit experimental opt-in (OFF by default), current-program backup and restoration path. Lighting writes are limited to the transient /p/app/thc/colr path; no per-frame profile/flash writes. Post-session device output is not enabled. Solid payload structure is based on the upstream PuffcoBLE example and the owner's structured runtime diagnostic; physical writes and restoration remain unverified. Widget layouts, centring, progress/captions and footer removal implemented; actual Android layout capture unavailable in this session. Existing host suites, runtime payload fixtures, experimental cadence/restore tests, compilation and signed-APK checks are used; they do not prove physical compatibility.

## 0.11.6
Existing suites and structured lantern transaction/fade tests pass. Tested the owner's 413-byte runtime program offline: decoding, native breathing edits and metadata retention pass; no personal/device IDs were committed as a fixture. Native Android compilation/signing and APK metadata are checked. No physical lamp operation or native navigation animation was performed in this session. Keep new effects visually unverified until device feedback. Intermittent early termination was not reproduced and safety thresholds were not weakened.

## 0.13.0

See [the full verification record](docs/0.13.0-verification.md). The restored source compiles and retains the original signing identity. Existing host suites plus 44 new visual state/lifecycle checks pass. The signed 0.12.2 to 0.13.0 package upgrade and 1,023 API31 native dialog, actual recreation, palette, eight-family widget and motion checks pass. Native previews are committed with the source. No physical BLE/optical/launcher validation is claimed.
