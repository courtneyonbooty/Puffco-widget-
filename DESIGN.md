# DESIGN.md — Peak Widget

## 1. Aesthetic Point of View
- Reference world: a compact audio/hardware controller. Temperature is the main instrument; configuration stays out of the control surface.
- Surface polarity: architectural dark, solid neutral charcoal or warm off-white. No coloured accents, wallpaper blur or tinted-purple surfaces.
- Density: balanced product. A working control screen, a separate profile list, a separate settings screen.
- Research: https://github.com/felipebasurto/unslop-ui and https://github.com/mocasus/unprompted. Apply their restraint, real-state, hierarchy and accessibility guidance to native Android, not a web template.

## 2. Color Tokens (Neutral only)
| Role | Dark | Light |
| --- | --- | --- |
| Canvas | #151515 | #F4F3EF |
| Surface | #222222 | #FFFFFF |
| Control well | #303030 | #E8E7E3 |
| Primary ink | #F3F3F0 | #202020 |
| Secondary ink | #C3C3C0 | #505050 |
| Muted ink | #AAAAA7 | #606060 |
| Border | #606060 | #858585 |
| Primary action | #F3F3F0 | #202020 |
| Action ink | #202020 | #FFFFFF |

Theme choices: Dark, Light, Phone. Default Dark. ThemeSpec.java is the source for runtime tokens; styles.xml supplies matching native dialogs. Labels, current state, checks and contrast distinguish selection. No green, coloured device-light syncing or arbitrary status hues.

## 3. Typography & Optical Rules
- Display: system sans-serif-condensed, regular; tight tracking for the temperature figure, no all-caps slogans.
- UI: system sans-serif, regular/medium, 14–16sp; headings 22–26sp.
- Metrics/time: system monospace with tabular numbers.
- Controls use sentence case and an explicit action name. Accessible names stay on icon-only widget controls.

## 4. Spatial Grid & Geometry
- Phone gutter: 20dp. Internal grouping: 8/12/16/24/32dp. Content is width-constrained and vertically scrollable within each screen.
- Main motif: one temperature instrument, one changing Start/End action, open specification/profile rows with dividers. No nested card stacks.
- Radii: 12dp controls, 20dp panels, 24dp widget shell. No shadows or glows.
- Bottom navigation stays outside the scroll container. Insets include status/navigation bars and display cutouts.
- Touch targets: 48dp where space permits; widget profile chips >=44dp. Tiny widget still fits a 140 × 64dp content area. Every responsive layout remains independently measured.

## 5. Motion & Affordances
- Native bounded ripple and visible focus/selected treatment. No entrances, pulsing dots, counting numbers, bounce or automatic animation.
- Temperature and time render from device data. A monochrome progress rail encodes a known temperature/target or remaining session fraction; no invented progress.
- Offline, connecting, stale, busy and active heating have explicit text. Offline primary action connects; it never also starts heating.

## 6. Anti-Patterns Specific to This Brand
- No purple/orange gradient ring, decorative star badges, uppercase eyebrow labels or promotional subtitle.
- No fake connected state, default temperature, estimated timer or unverified pause action.
- No update, privacy and developer notes on the control page. Safety constraints and private-data details stay available in Settings.
- Native app/widgets, not a WebView. Existing Bluetooth command gates and updater validation remain authoritative.

## Verification notes
The referenced web scanner does not support Android Java/XML (zero UI files scanned); its numeric score is not evidence for this app. Native layout/collection tests, explicit contrast math and screenshots are the delivery checks. Body text is >=4.5:1 in both palettes. Large and medium widgets use three individual favourite tiles with equal widths and flexible height. One Start/End control remains beneath them. Favourite selection is capped at three in both stored data and the app picker. Widget commands trigger directly without opening a confirmation screen; the existing service validates Start before heating.

## Version 0.7 direction

The supplied boards supersede the earlier monochrome-only ring. Neutral Dark/Light/System surfaces remain; confirmed device/profile colours, explicit custom colours and ordered local Experience palettes may accent the thin ring and external wisps. No coloured page gradients or heading gradients. A thin track, measured progress and a bright leading point follow the supplied motion recording. Static widgets share the renderer without smoke.

Control hierarchy: compact mark/device header and corner battery; bounded ring with large temperature; up to three outlined neutral favourite tiles; one filled Start/End control; Device/Lighting shortcuts; plain labelled bottom navigation. Idle is omitted. Profile selection never uses the filled primary-action style.

Known RGB colours receive a restrained palette indicator. Display accents are adjusted to >=3:1 against the actual base; text remains neutral at >=4.5:1. Adjustment does not modify saved/device colours. Palette order and app-only motion are explicit. Unknown animation tables do not become fabricated palettes.

Local Experiences support palette order, mode, speed and app brightness. Their previews are explicitly approximate, physical apply is visibly unavailable pending schema/hardware evidence. Foreground drawing is bounded to the ring; hidden screens/reduced motion stop continuous redraw. Widgets have no continuous animation.

Web-specific automatic audit scores remain inapplicable to this native project. Use native measurements, screenshots, data/encoding tests and contrast checks as evidence.

## Version 0.8.0 — 3 December 2026

Six responsive native layouts replace stretched profile tiles with bounded-height favourites and circles that use the remaining space. Header battery alignment, labelled duration, unknown offline telemetry and direct reconnect are shared across layouts. App appearance and the selected Experience palette drive every widget; widget colours are contrast-adjusted against the actual surface. Continuous local Experience animation remains app-only.

Active widgets interpolate bounded received values at about four visual frames per second, without additional BLE reads or predicted temperature. The foreground app retains frame-aligned drawing. Reduced motion disables interpolation.

Idle checks use a two-minute cadence and ten-minute inactivity deadline. Automatic reads do not reset the deadline; interaction and observed activity do. A final fresh state read and pending-command check precede disconnect. Active checks and a fifteen-second command acknowledgement window remain fast. Cached quiet-state readings are display-only; strict Start freshness and immediate preflight reads remain required. Physical starts may have up to two-minute detection latency during idle polling. Android scheduling is not an exact timing guarantee.

## 0.9.0 Control and lighting

The Control ring uses available viewport height, with labelled target/duration underneath, a compact three-favourite row and Edit shortcut. Scrolling remains available for large text and small windows. Device lighting is a dedicated physical lantern screen; app circle effects move to Settings → Appearance. Native single-colour Solid, Breathing and Circling use a bounded ten-minute interval, with an explicit Off action and device readback. Offline controls are disabled. Existing appearance palettes remain local and preserve their identity/order. No simulated app effect is presented as a physical device Experience.

Profile sync: saved device profiles refresh automatically on idle checks (about every two minutes) and after a detected selection change. Manual Refresh updates target, duration, names, favourites and widgets from the same newly published snapshot. Profile reads do not reset the idle disconnect timer. Connected screens no longer show a “Checked” label or timestamp.

## 0.10.0 curves and tools

Control, Curves, Profiles and Settings navigation. The curve editor has matching drag/numeric controls and a persistent Preview/Start footer; Run/Graph retain End. Large text and secondary settings can scroll. Preview is visibly separate from device playback. Draft/page/export state survives recreation. Target editing keeps canonical Celsius separate from formatted units.

Chart styles and local circle effects are separate from physical lighting. Widget surfaces inherit the selected app palette. Reported device RGB takes priority during heating; unknown multicolour tables never become a decorative rainbow.
