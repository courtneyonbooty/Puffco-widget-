# Refined design, screen smoke and foreground session work

Design baseline: main 0.14.1. The final 0.15.0 release also includes the separately published 0.14.2 and 0.14.3 Lantern fixes. The owner authorised the approved preview implementation and publication, including all dialog boxes.

## Progress

- [x] Latest refined-dialog and three-palette curve reference images retrieved and inspected.
- [x] 0.14.0 and the urgent 0.14.1 Lantern fix published; public binaries verified.
- [x] Existing components inventoried before editing (below).
- [x] Current design-review references read and translated to native Android components.
- [x] Compact full-range graph, endpoint drawing/hit testing and three-palette captures.
- [x] Shared custom dialogs, menus, confirmations and editors; cancellation and keyboard checks.
- [x] Counting disclosure with title above a real chevron, collapsed and expanded.
- [x] Shared full-screen smoke, local current-screen preview, lifecycle and reduced-motion behaviour.
- [x] Foreground window stays awake only for trustworthy heating/active sessions.
- [x] Widget-bound static smoke in all eight native RemoteViews layouts, reusing existing refreshes.
- [x] Actual AOSP launcher recording of a bound widget: heating, Ready, bounded mist and disconnected cleanup. The other seven layouts have native RemoteViews bounds/state checks.
- [x] Existing theme/favourite/device-gating checks and host history/protocol/Stealth regressions.
- [x] Final native Back history, subpage return and five-tab navigation checks.
- [x] Original-key signed candidate and updated native design screenshots.
- [x] App session, local Preview/Stop and AOSP launcher recordings from the contrast-capped candidate.
- [x] Owner approval to implement the preview design and push the complete update, including every app-owned dialog flow.
- [ ] User's Peak Pro confirmation of LED/Stealth behaviour (hardware unavailable here).

## Component inventory

Counts are construction sites, not an invented completeness score. OS-owned permission, file-picker and installer surfaces remain OS-owned.

| Source | AlertDialog sites | Existing custom sheets | Disclosures |
| --- | ---: | ---: | ---: |
| AnalyticsActivity.java | 2 | 0 | 1 |
| CurveHubActivity.java | 11 | 0 | 2 |
| CurvesActivity.java | 12 | 1 | 1 |
| FavouritesDialog.java | 0 | 1 | 0 |
| LightingActivity.java | 2 | 0 | 1 |
| MainActivity.java | 13 | 0 | 0 |
| NativeSheet.java | 0 | 1 | 0 |
| PresetLibrary.java | 5 | 0 | 0 |
| UpdateController.java | 3 | 0 | 0 |
| VisualSettingsActivity.java | 0 | 1 | 0 |

## Evidence so far

- Full host regression suite passes, including the revised eight-second smoke/fade/Stop policy cases, Stealth failure/rollback guards, Lantern template recovery, history and curve data.
- RefinementInstrument: 75 native checks passed for three palettes, compact plot/hit testing, dialogs, safe discard and the counting disclosure; captures include full viewport images.
- DialogResilienceInstrument: 9 checks passed for production preset validation, Cancel, keyboard-visible actions and 1.4× font action labels.
- SessionSceneInstrument: 531 checks passed on the current scene model, all eight widget layouts and dense-smoke pixel contrast in neutral dark, Lilac and light palettes. Lifecycle flag checks invoke foreground/background/screen-off controller callbacks with synthetic telemetry; they are not physical-device lock or battery tests.
- LightingReleaseInstrument: 825 checks passed for the retained unified Themes page, playback permission cancellation, lighting/Stealth state gating and compact favourite widget cases.
- The urgent 0.14.2 and 0.14.3 fixes were published first, each with public APK byte-count, SHA-256 and original-certificate verification.

No native linter score is claimed. No physical-device LED, audio synchronisation or pairing recovery is claimed. Screenshots and recordings are production Android views with explicit fixture data; the emulator has no Bluetooth client connected.

## Final checkpoint

- CurvePreviewInstrument: 11 checks passed for Prepare above Save/Delete, disappearance after preparation, offline/busy handling and the Bluetooth gap.
- NavigationInstrument: 36 native Back history, tool-return and shared five-tab navigation checks passed.
- SceneRecordingInstrument: the production app renderer, disconnected local preview and an actual pinned AOSP launcher widget were recorded with fixture data and no BLE instance. Smoke is visible only inside the app/widget bounds. The software emulator can drop capture frames; monotonic eight-second ramp and 2.5-second fade timing are verified by the pure model checks rather than inferred from capture frame rate.
- The current signed release is version 0.15.0 / code 29; codes 27 and 28 were used by the urgent fixes. The original certificate remains `c4054b83e857f2c1eccb2a43d315917ee708b2dc74aee09a46ce02cc4b9ee7bb`. Exact APK bytes and SHA-256 are recorded in `updates/latest.json`. A native signed upgrade from 0.14.3 retained the seeded favourites, animation and saved preferences.

The app/RemoteViews and launcher rendering checks do not establish behaviour on the owner's Samsung launcher, real LED firmware, protected phone playback audio or the physical Stealth disconnect incident. Those checks remain explicitly open rather than claimed complete.
