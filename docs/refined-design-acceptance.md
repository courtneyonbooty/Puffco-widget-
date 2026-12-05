# Refined design, screen smoke and foreground session work

Baseline: main 0.14.1, including the Lantern hotfix. Native preview review precedes this release.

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
- [ ] Actual AOSP launcher smoke recording: first pin attempt was blocked by a System UI ANR; retry in progress.
- [x] Existing theme/favourite/device-gating checks and host history/protocol/Stealth regressions.
- [ ] Final navigation and actual launcher follow-up.
- [x] Original-key signed candidate and updated native design screenshots.
- [ ] Final smoke recordings from the contrast-capped candidate and preview review.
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
- RefinementInstrument: 72 native checks passed for three palettes, compact plot/hit testing, dialogs, safe discard and the counting disclosure; a final capture pass adds full viewport images.
- DialogResilienceInstrument: 9 checks passed for production preset validation, Cancel, keyboard-visible actions and 1.4× font action labels.
- SessionSceneInstrument: 558 checks passed on the final scene model, all eight widget layouts and dense-smoke pixel contrast in neutral dark, Lilac and light palettes. Lifecycle flag checks invoke foreground/background/screen-off controller callbacks with synthetic telemetry; they are not physical-device lock or battery tests.
- LightingReleaseInstrument: 825 checks passed for the retained unified Themes page, playback permission cancellation, lighting/Stealth state gating and compact favourite widget cases.
- The main update feed and exact public 0.14.1 APK have been rechecked against their byte count, SHA-256 and original certificate while this design remains separate.

No native linter score is claimed. No physical-device LED, audio synchronisation or pairing recovery is claimed. Screenshots and recordings are production Android views with explicit fixture data; the emulator has no Bluetooth client connected.
