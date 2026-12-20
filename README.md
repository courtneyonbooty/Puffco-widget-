# Puffco+

Independent native Android 12+ companion for a Lorax-capable Puffco Peak Pro. Version 0.23.0. Not affiliated with or endorsed by Puffco.

[Download the signed APK](https://raw.githubusercontent.com/courtneyonbooty/Puffco-widget-/main/downloads/PeakWidget-0.23.0.apk). Existing users can use Settings → App updates. Package com.zeus.peakwidget, original signing identity and preferences are preserved. Install over the existing app to keep your data.

## Sessions, chambers and automatic backups (0.23.0)

In **Analytics → Sessions**, tap a recent entry to replay its measured temperature and compare it with a second recording. Switch fitted chambers in **Analytics → Chamber → My chambers**. Each keeps its own cleaning limit and history.

In **Settings → Backups & restore → Automatic backups**, choose a folder, schedule and recovery password. In **Settings → App preferences**, enable lock-screen session details if you want the live countdown and Stop while locked. Add **Puffco+** in the Android Quick Settings editor for a connection shortcut. [Setup, limitations and verification](docs/0.23.0.md).

## Session start and temperature (0.22.2)

Control and all widget sizes show the measured temperature in grey while idle. The number switches to the theme’s main text colour when the device reports heating and stays bright through the session and finishing phase. A tap alone never lights up the reading. Saved profile targets keep their usual colours.

For a device profile, Puffco+ sends Start once. While the device confirms the change, Control keeps the device name and menu in place and offers Stop. A missing acknowledgement or a short run of missed readings triggers read-only checks on the same live connection. If the device still reports idle after five seconds, the app reports that Start was unconfirmed. A dropped Bluetooth connection still clears the live readings and follows your reconnect preference. Custom curves retain their separate timing and heater checks.

## Analytics and chamber cleaning (0.22.1)

The **Sessions**, **Battery** and **Chamber** tabs stay in place while the content slides between them. Reduced motion switches instantly. The chamber name and custom interval editors open the Android keyboard and support **Done**.

Once a chamber reaches its cleaning interval, Puffco+ lets the current session finish and blocks the next app or widget start. **Control** and **Curves** show **Mark as cleaned**. After cleaning, tap it and confirm to reset the count. This keeps the history and restores the normal Start controls without starting a session. Use **Analytics → Chamber → Reminder** to adjust the interval or choose **Off**. This limit applies to Puffco+ commands. Other apps and the physical device button remain independent.

## Battery, Chamber and backups (0.22.0)

**Analytics → Battery** shows measured battery levels, charging history and the median drop across sessions with complete readings. **Analytics → Chamber** counts confirmed sessions, logs cleanings and keeps the record of each replaced chamber. The first reminder is set to 40 sessions. You can change it or turn it off.

In **Settings → Device information**, choose your Peak Pro finish. The chamber icon can match your device or show a separate Plasma, Onyx or Glacier chamber. Tap the artwork in Chamber to open the same picker.

**Settings → Backups & restore** saves a password-protected `.pplus` file. Restore all categories or just the ones you select. Applying a saved slot to hardware requires a separate confirmation. [Screens, backup contents and verification](docs/0.22.0-insights.md).

## Control colours and Boost (0.21.1)

On Control, Start uses a deeper shade of the current theme. Stop uses a brighter shade in the same spot. The button stays muted when unavailable.

Boost appears directly under Stop during a confirmed regular session. It stays hidden while idle, warming up, finishing, disconnected, waiting for fresh readings or running a custom curve. During a request, the button reads **Boosting…** and Stop stays available. Puffco+ checks the reported target and total duration before confirming the change. [Implementation and verification](docs/0.21.1-control.md).

## Puffco+ Compact (0.21.0)

Choose **Settings → Widgets → Add home-screen widget → Puffco+ Compact** or find it under Puffco+ in the Android widget picker. It starts two columns wide. Long-press the widget and drag the bottom edge down to reveal more controls.

| Size | What appears |
| --- | --- |
| 2×1 | Temperature ring beside Start or Stop |
| 2×2 | Device icon, name and battery above the ring, with a full-width action below |
| 2×3 | Duration while idle, then a countdown and progress during the session |
| 2×4 | Up to three profile or curve favourites in a single row |
| 2×5 | A graph of the selected custom curve, with a live position marker during playback, or measured temperatures during a regular session |

Available space varies by launcher. Compact uses the same theme, units, favourites and optional two-tap Start setting as the other widgets. The older **Start Control at 4×1** setting only adjusts the default size for Control. [Android captures and checks](docs/0.21.0-compact-widget.md).

## Puffco+ Vertical (0.20.0)

Open **Settings → Widgets → Add home-screen widget → Puffco+ Vertical**, or find it under Puffco+ in the Android widget picker. Place it in a single cell, then long-press and drag the bottom edge down. Existing Control and Quick start widgets keep their layouts.

| Size | What appears |
| --- | --- |
| 1×1 | Temperature ring. Tap to open Puffco+ or reconnect. |
| 1×2 | Adds Start or Stop at the bottom. |
| 1×3 | Adds the device battery. |
| 1×4 | Adds duration while idle and a countdown with progress during a timed session. |
| 1×5 | Adds up to three favourites in your saved order, including custom curves. |

The launcher reports available space. On tight grids the widget keeps a smaller layout until the next set of controls fits. The widget uses the current theme, units, favourites and optional two-tap Start setting. [Android previews and checks](docs/0.20.0-vertical-widget.md).

## Bluetooth read recovery (0.19.2)

Optional timer, battery and appearance read failures no longer close a healthy Bluetooth transport. An idle read failure gets one retry. As of 0.22.2, a starting or active native cycle allows up to four read-only retries on the same live link. Repeated failures and actual GATT disconnects still trigger recovery. Correlated Lorax replies confirm requests without waiting for an unrelated Android write callback. Profile refreshes retain the live device name. Custom curves still require their device clock and heater-target readings and stop on a failed control cycle. Settings → Diagnostics → Export local status includes a bounded local connection journal. [Implementation and validation](docs/0.19.2-connection-recovery.md).

## Control stability and page fitting (0.19.1)

Control updates its views in place, keeps only the temperature in the ring and places the countdown below it. Curves and history use compact layouts with no empty overscroll. The geometric P default is directly selectable, Christmas is the sixth icon, and device headers reuse the approved illustrations. [Implementation and validation](docs/0.19.1-control-stability.md).

## App icon picker (0.19.0)

All five approved P+ icons are available under Settings → Appearance → App icon: Pure, Spectrum, Thermal, Smoked Glass and Split. **5 · Split** is the default. Tap a preview to change the home-screen icon; the selected choice is retained across app restarts and updates. Each icon includes adaptive and monochrome layers for supported launchers. Home-screen refresh timing depends on the launcher.

[Implementation and validation](docs/0.19.0-app-icons.md).

## Cleaner curves and selected-theme labels (0.18.1)

Curves drops the Details disclosure, while notes remain editable under Curve options. Settings now shows the selected App theme beside its label. Onyx is the default local lighting illustration; saved device choices override it, and unknown hardware headers remain neutral.

[Implementation notes](docs/0.18.1-curve-settings.md).

## Approved Peak Pro editions (0.18.0)

Lighting uses the supplied Onyx, White, Plasma and Glacier originals, with matching small icons and a neutral fallback. Device appearance choices are explicitly user-selected and bound to the current device identifier. The inspected metadata does not reliably distinguish finishes, so automatic edition detection is disabled. Disconnected headers show no device identity.

Physical finish, glass reflections and emitted glass/base lighting are separate. Stealth removes emitted layers; preview adjustments remain local until Apply. Android and the included Swift component share the identical resource catalog and effect fixtures. This repository still has no complete iOS app.

[Implementation, actual Android screenshots and verification limits](docs/0.18.0-device-illustrations.md) · [shared iOS integration](shared/DeviceAppearanceKit/README.md).

## Lighting, connected controls and smoke (0.17.0)

The smoke preview is visible in blue/purple themes and the live build-up moves between telemetry samples. Connected curves keep Prepare visible while their profile loads. Switch thumbs are round and reach both track ends. Control has larger centred temperature text without Idle; the five tabs, optional readout boxes and graph shortcut remain.

Lighting replaces the blob preview with a Peak Pro illustration that follows effect, colour and brightness. Candle and the twelve app effects use the owner-confirmed Solid schema, avoiding native-template dependency. Native Circling has a changing spatial palette; structured Lantern applies all four light regions with readback. Physical animated LEDs still need on-device acceptance.

See [implementation, validation and limits](docs/0.17.0-lighting-controls-and-smoke.md).

## Aligned theme gallery (0.16.1)

Theme titles and descriptions share aligned slots, and every card in a row has the same height. Narrow screens and larger text use fewer columns. The same layout applies to static, animated and curve themes. Close and filter controls retain complete tap targets.

See [implementation and native validation](docs/0.16.1-gallery-alignment.md).

## Cleaner Control and themed actions (0.16.0)

Control keeps all five tabs and uses a larger circle, compact device menu, profile tiles and switch rows. Session graph follows Lighting. Target/Duration boxes are optional under Settings → App preferences → Show target and duration; the initial value is Off.

Primary and secondary actions, switches and dialogs adopt the chosen static or animated theme. Neutral Dark/Light remain neutral. Ring and graph selections stay independent. Vibration levels and a separate Quick start widget are included; optional widget two-tap Start stays Off by default, and Stop remains direct.

See [implementation, native previews and validation](docs/0.16.0-control-and-buttons.md).

## Smoother app themes (0.15.1)

Live backgrounds and theme previews use hardware drawing and display-synchronised scheduling. Smoke noise is prepared off the UI thread, with exact first-frame textures bundled for immediate display. The normal theme gallery now lists Dark, Light, then Animated. Reduced motion and hidden-page suspension remain in place.

See [implementation and emulator validation](docs/0.15.1-motion-smoothing.md). Physical-phone frame pacing still needs on-device confirmation.

## Vivid motion, dialogs and session smoke (0.15.0)

All ten app motion themes now use the stronger approved renderer, including a flowing rainbow, soft Lunar Mist and separate moving colour effects. The gallery and app share the native renderer. Amount and speed remain adjustable; reduced motion, background suspension and scroll/resume are respected. The selected White ring and graph style stay independent.

The approved dialog design is used throughout app-owned confirmations, pickers and editors, including favourites, replacement, keyframes, preparation, imports and updates. The curve plot shows the complete range in a smaller panel. Preparation appears above Save/Delete when required and hides once ready. Screen smoke gradually fills after confirmed session readiness; its Preview/Stop control works locally on the current screen. Trustworthy active sessions keep the foreground app awake. Widgets retain bounded static mist and all eight responsive layouts.

Includes the separately published 0.14.3 Lantern fix: Solid uses a dedicated program, confirmation reads allow bounded settling, and structured responses accept a complete leading CBOR document even when an older longer program leaves trailing buffer bytes. Actual colour, engine, animation and brightness mismatches still fail with a more specific message. The owner confirmed Solid Lantern working on 0.14.3; other effects remain hardware-unverified.

[Implementation and validation](docs/0.15.0-vivid-motion.md) · [native previews](docs/previews/0.15.0-vivid/README.md) · [dialog and session evidence](docs/refined-design-acceptance.md).

## Lantern template recovery (0.14.1)

Version 0.14.1 added checks across all four device profiles and retained a validated native animation template for the active connection. If the device exposes none, the Control/widget Lantern switch uses Solid with a clear status message while keeping the saved effect choice. Explicit animation selection reports unavailability before writing. Version 0.14.2 subsequently gave explicit Solid its own minimal program; 0.14.3 corrected framed readback. No profile or heating setting is changed by template recovery.

## Themes, lighting and compact favourites (0.14.0)

The normal App theme gallery now includes all 10 animated themes alongside the 28 palettes, ordered dark first and light last. The Control Lighting label stays on one line; app scrollbars are hidden while touch scrolling remains available.

Lighting adds 12 app-driven whole-lamp animations, including Lightning, Confetti and Music reactive. Music uses user-approved phone playback capture, with a Stop notification and no microphone source, saved audio or upload. Source apps can block capture, and Android may end sharing on lock. These timelines require a supported native lamp template and an active app connection; actual LEDs remain hardware-unverified.

The approved short, wide widget adds three name-only favourites beside the temperature ring and separate Start button, with a picker when space is limited. Stealth transitions now skip redundant writes, retain pairing and require an explicit retry after failure; reconnect does not replay a failed exit.

Details, primary references and device-testing limits: [0.14.0 implementation](docs/0.14.0-implementation.md).

## Full app, widget and master Stealth update (0.12.0)

Control has one connection action in its compact device header. Session Start remains disabled offline; no main-screen Device & tools shortcut remains. Settings groups the full appearance catalogs, preferences, updates, device information, Backups & restore and Diagnostics. Main tabs have no generic page heading; curve names remain content headings. Keyframes/options/details are expandable, and saved curve styles and measured-trace preferences remain independent of the app/circle theme.

Widgets remove disconnected text except on the compact square (2×2) layout. Compact-wide drops the duplicate target/duration subtitle; tall/portrait use dedicated metric cards. Progress captions show elapsed/total. Disconnected/connecting widgets never display a stale custom curve. A custom curve preview requires a fresh connected active curve controller and valid program data; an idle ordinary profile never borrows a saved editor curve. The eight layouts continue to use launcher dp dimensions and bounded active updates.

Stealth now persists the requested master state, reconciles on connect and suppresses every app-controlled lamp output. Enabling cancels app loops and native Lantern, requests the native Stealth flag and zeroes the four supported global brightness fields with readback. Turning it off restores the captured brightness (in 0.14.0, actual brightness is preserved if no capture exists) without replaying old Lantern/Candle timers or curve effects. Device LEDs remain hardware-unverified: charging/status LEDs that ignore these exposed firmware fields cannot be claimed suppressed. No heat, haptic or temperature setting changes are used for lighting suppression. Candle continues using the native Breathing engine plus bounded brightness variation; physical flicker needs confirmation.

Implementation/acceptance status: [0.12.0 checklist](docs/0.12.0-implementation.md).

## Compact widget alignment (0.11.8)

The 4×2 widget profile/disconnection and target/duration labels now align to the whole widget centre. Symmetric space protects the temperature ring on the left; long labels scale or ellipsize inside their central column. Larger layouts retain their existing arrangement.

## Responsive widgets and candle update (0.11.7)

Widgets now choose compact square, strip, compact wide, medium, square, portrait, tall or wide layouts from the actual launcher dp dimensions. Three favourite presets remain on layouts with enough space, with centred text, larger rings/controls as space grows, and no Profiles/Open app footer. Portrait/tall widgets add target/duration cards and state-gated Boost, Stealth and Lantern; tall/wide layouts show a genuine selected/running custom curve when available. Resizing sends no device commands. Session progress increases with elapsed time while the countdown decreases; custom playback uses the same curve clock in the app and widget.

Candle now retains the native Breathing program confirmed working by the owner and modulates only its encoded brightness byte, instead of repeatedly switching to Solid. Brightness is bounded to the selected cap. Physical candle behaviour still needs the owner's confirmation; emulation cannot verify device LEDs.

Curves has no redundant top back arrow. Start runs directly after the existing readiness checks. New observed custom sessions snapshot their curve ID/name for history and export while retaining the underlying device profile. Older entries keep their recorded labels.

## Curve editor, named widgets and analytics (0.11.2)

The curve library now contains the five exact reference-demo templates: Step Down, Decay, Linear, Dwell and Temp Burst. Built-ins are protected; Save creates a named custom copy or explicitly offers replacement of a custom curve. Restore Original, duplicate, rename/notes, deletion with Undo, versioned JSON and local QR sharing are available. The source uses original UI/code and treats reference values as examples, not recommendations.

Drag nodes in both axes, select a node/table row, edit numeric seconds/targets inline, tap empty plot space to add, double-tap to remove, or use the visible remove controls. Undo restores edits. Gestures default to 5 seconds / 5°F (2.78°C); off-grid numeric entries and original defaults are preserved. Point IDs are stable, time is stored in milliseconds and temperature in double-precision Celsius. Display/unit changes do not rewrite canonical values. Temporary empty/invalid entries disable Start. Existing version-one curves migrate into custom storage; the original preference data is retained. Up to ten points, duration 15–120 seconds, targets 204.5–310°C. Dragging leaves a one-second neighbour gap; precise numeric entries may be closer but must have distinct millisecond times.

Active playback groups elapsed time, planned target and actual bowl/heater readings with the session controls. Stop remains reachable while scrolling. The curve clock starts at reported device readiness, excluding warm-up. Completion requires confirmed idle state; unconfirmed End is not called Completed. Local preview is separate from real playback. The service owns an immutable program snapshot and blocks competing target, Boost, profile and lighting writes. Physical operation remains unverified; see the hardware limitations below.

App and widget headings show Disconnected while offline. When connected, they show the peer’s readable reported name/type with trailing serial identifiers removed. Edition names are retained only when actually reported. Widgets also show, a connected/idle/disconnected indicator beside the battery, and a rotating connecting/reconnecting indicator. Rotation uses local visual frames, never extra Bluetooth reads, and respects Reduced motion. The tiniest widget puts a smaller status glyph beside its readout. The verbose idle-disconnect message and timer-policy text are removed from the widgets. Unknown readings remain unknown. A firmware-specific nickname that is not advertised by Android Bluetooth cannot be inferred.

The Analytics tab shows confirmed observed sessions per day, week/month/90-day views, an exact daily breakdown, recent profile/device history, observed peak temperature and local export/clear controls. A session is counted only when activity observed from idle reaches device state 8; Start taps and retries do not count. Sessions already running when first connected, short sessions between idle checks and activity while offline can be missed. No old totals are invented or imported from QuartzCore. Up to 2,000 local observations are retained; Recorded total refers to that stored history. Calendar grouping uses the phone's current time zone, including daylight-saving changes. No history is uploaded.

## Phone-driven playback and device tools

Curves send live target commands to compatible Lorax firmware. They are phone-driven, not autonomous firmware programs. Create/duplicate an example, edit two to ten keyframes numerically or by dragging, use Linear interpolation (legacy Hold imports remain supported), and preview locally without device commands. Targets are bounded to 204.5–310°C and duration to 15–120 seconds. All stored/imported values are Celsius; display units are independent.

Connect an idle device and choose a profile. **Back up & prepare selected profile** explicitly backs up supported fields and changes that selected slot's start target/duration. Start curve is a separate action. **Restore manually in Settings → Backups & restore → Restore one profile slot** after the session. Only names, targets and durations are backed up/restored; this is not a full device backup.

Playback writes the documented volatile target as float32 Celsius, reads it back, and checks the actual reported heater target. It never rewrites saved profiles on every tick. The program starts its monotonic clock at confirmed session state. Targets are coalesced to at most one per 1.5 seconds with a 0.5°C change threshold. Heater confirmation has a three-second deadline; stale readings, a scheduler gap over five seconds, slot/state changes or connection loss stop playback. End remains available in app and widgets. Interrupted curves never replay/resume. The prepared native profile duration remains at most 120 seconds and the partial wake lock is capped at four minutes.

No physical Peak Pro or Samsung S24 is attached for acceptance testing. Readback confirms reported setpoints, not exact bowl temperature or thermal performance. Firmware formats may differ; unsupported values fail closed. Keep Bluetooth connected for the first attended test. Losing Bluetooth cannot guarantee that End reaches the heater; use the physical control if necessary.

The session graph plots actual measured chamber and reported heater-target samples, leaves gaps where readings are absent, and persists the last trace privately. Peak and time-weighted average use samples, not predictions. Export graph JSON or curve JSON/QR. Import/scan validates the typed local schema, saves a new curve only after confirmation, and never starts heating. Other apps' QR schemas are not advertised as compatible.

Control adds target editing, graph/device shortcuts, guarded native-session Boost (+10°F and 15 seconds), Stealth, and optional hold-to-start. Widget Start/End stay direct. Device tools includes global brightness, lantern timers, reported hardware metrics, supported-field backups and sanitized status export. Target/Boost/lighting/profile changes are blocked during curve ownership. Unknown metrics remain unknown. Physical support for these documented fields still needs confirmation on your firmware.

Appearance has eighteen app palettes and twelve independent chart styles (nine animated, three static). Reduced motion freezes decorative chart movement; offscreen charts stop drawing. Widget surfaces follow the app palette. Reported device profile colour takes priority during heating. Unreadable multicolour tables remain neutral; exact device-effect palette/phase matching is not available.

## Connect and control

Grant Nearby devices, close Puffco Connect and choose your own Peak Pro. Check the four saved device profiles before starting. App and widget Start act directly through the foreground service after readiness checks; optional hold-to-start remains available in the app. Selecting a favourite does not heat. One primary button shows Start, Starting…, End or Ending… from command/device state. Pending commands suppress duplicate taps. A stale connected state keeps End available.

The foreground connection survives leaving/swiping away the app. Explicit Disconnect stops it. Optional reconnect retries three times, never saves/replays heat commands and rejects callbacks from previous connections. Android may still stop a process or service. If Bluetooth fails, use the physical device control; losing the connection does not stop heating.

## Appearance and motion

Dark, Light or System base appearance. Accent source: device, selected profile, local Experience or custom colour. RGB data is read where supported; unreadable animation tables remain unknown. Device-specific last-confirmed colours are cached. Thin arcs use contrast-adjusted display colours without changing device values. Selected tiles retain neutral fill and an outline, distinct from the filled action.

The foreground ring shows actual chamber temperature. Heating fill uses a measured starting temperature toward the saved target, only where known. It does not infer session start from a full arc. Session remaining time uses reported elapsed/total data. Quiet ready state, external wisps during active states and optional reduced motion. Rendering stops when hidden/backgrounded. Active widgets refresh at most once per second while the screen is on, without extra Bluetooth reads. Idle widgets update on state changes.

## Device lighting and circle effects

Control → Device lighting operates the physical lantern, with a colour picker, Solid, Breathing and Circling, and a separate Off button. Apply requests the chosen one-to-sixty-minute lantern interval; it never starts heating or changes a saved heat profile. The connected device must be idle. Commands run on the existing BLE worker, with fresh state checks, colour/time readback and a positive remaining-time check before success is shown. End preempts further lighting writes. Duplicate requests are suppressed and lighting commands are never replayed after reconnect.

Recognised structured lamp documents and the supported legacy eight-byte layout are handled separately. Unknown layouts are refused before changes. Native animated choices require a validated animation template; explicit Solid has a minimal structured program. On failure, the app attempts to restore the prior colour/time and stop the lantern while still idle. If activity, End or a lost connection prevents that, the device state is uncertain. A successful readback is not a visual test. Individual-zone brightness remains unavailable; global brightness uses the documented four-byte field with readback. Firmware support and physical behaviour still require confirmation on the owner's Peak Pro.

Settings → Appearance → Circle effects contains Colour Drift, Breathing Colours and Colour Wave, plus the existing editor for palettes, speed and app brightness. These affect the app circle and widget palette only. Appearance preferences and existing local Experiences are preserved. Choosing a circle effect never sends a device lighting command.

The Control screen has favourite tiles, display editing in Settings and a ring sized from the available viewport. Larger text or smaller windows retain scrolling rather than clipping controls. Device lighting and connection shortcuts stay below the primary Start/End button.

## Profiles and favourites

Profiles has four device slots and a favourite section, maximum three. Add/remove/replace/reorder; a fourth choice offers replacement. Medium/large widgets show all configured favourites; the strip shows the first two; the tiniest layout prioritises readout/action. No placeholder favourites or scrolling selector.

Editable community starting points: Flavour rosin 475°F/60s (246°C), Everyday 490°F/45s (254°C), Resin balance 510°F/45s (266°C). They are suggestions, not validated optimum or safety guarantees. Source notes are included. Chamber, material and preference affect results; vapour/boost settings are unchanged.

Save local presets and deliberately apply one to a device slot while idle. Replacement requires a separate confirmation and never heats. Names/temperature/duration use known paths, preserving the duration encoding read from that slot. Each write is acknowledged/read back. On failure, previous values are restored only while still idle; a requested End interrupts further writes/rollback. Any uncertain slot is invalidated until refreshed. Device editing remains unverified on the owner's firmware; inspect readback before heating. Other profile fields are preserved. Deleting a local preset does not delete a device slot.

## Widgets and stacks

Android selects six alternate RemoteViews: tiny 140×64dp, strip 260×90dp, compact 250×160dp, medium 250×240dp, large 250×400dp and tall 250×560dp. Ring-layout thresholds account for font scale. Compact preference suppresses large/tall layouts. Favourite heights stay bounded while the large circle uses extra room. All sizes share the app appearance and selected Experience palette, with display contrast adjustments. Battery represents the device, not phone. Idle readings stay visible during the two-minute check interval; disconnected readings are unknown. Reconnect acts directly after Bluetooth setup, without replaying heat commands. Exact grid/stack availability belongs to the launcher. Resize compatible widgets to equal cell sizes for Samsung stacks; physical S24 testing remains outstanding.

## Updates and privacy

Automatic metadata checks on resume are rate-limited to six hours, enabled if no explicit preference exists. Opt-out is preserved. Downloads show real bytes/percentage and allow cancellation. Installation requires disconnecting and Android approval. Installed version is compared after handoff; opening the installer is not success.

Exact HTTPS GitHub repository/feed, SHA-256, size, package, version, SDK and original certificate are checked. A private provider grants read-only temporary installer access. No silent install, push service or automatic heating. See [UPDATING.md](UPDATING.md).

No Puffco account, ads, analytics, microphone, location or accessibility collection. Camera permission is requested only for explicit local QR scanning; images are never uploaded. Active curves use a bounded wake lock. Settings, palettes and presets stay in app-private storage; backup is disabled. Internet is used for GitHub updates, exposing normal request metadata to GitHub. No device telemetry is uploaded. [Protocol notices](assets/THIRD_PARTY_NOTICES.txt).

## Build and validation

JDK17+, Android platform35/build-tools35.0.0, Python3 and zip. Supply original private PEAK_KEYSTORE and PEAK_KEYSTORE_PASS. Never commit them.

Run tests/run.sh, build.sh, tests/check_apk.py and scripts/prepare_update.py dist/PeakWidget-0.19.0.apk with ANDROID_HOME configured.

[Research decisions](RESEARCH.md), [design](DESIGN.md), [validation and dependencies](VALIDATION.md). Physical lighting tables and device-specific tests are not represented as complete.

Version 0.9.0 adds foreground temperature/progress interpolation between received samples, with no extrapolation. Cold/reconnect/stale states snap rather than animating old data. The raw Snapshot and heat-command validation are unchanged. Active widgets interpolate bounded received readings; idle widgets remain static. Battery glyph and label are centred together using measured font metrics at the current density/font scale.

## Idle battery saving

Observed idle/off/sleep states use checks about every two minutes. After ten minutes without observed activity or user interaction, a fresh final state read must still confirm inactivity before disconnecting. Physical device activity may take up to the idle check interval to appear. Active sessions and the short acknowledgement window after Start/End use fast checks. Start and profile commands refresh immediately and retain the strict freshness gate; cached idle display data cannot authorise heating. Android scheduling may delay checks.

[Native widget fixture screenshots](docs/previews/0.8.0/README.md).

Profile sync: saved device profiles refresh automatically on idle checks (about every two minutes) and after a detected selection change. Manual Refresh updates target, duration, names, favourites and widgets from the same newly published snapshot. Profile reads do not reset the idle disconnect timer. Connected screens no longer show a “Checked” label or timestamp.

During a connected heating/session state, the app and widget override local decorative accents with the selected device profile’s freshly read RGB colour and recognised mode. An unreadable animation table uses neutral styling, never an unrelated local rainbow. Exact multicolour palette/phase matching remains unavailable. The decorative widget palette strip is removed.

The Curves page includes a native theme gallery with 18 reference colour palettes and 12 distinct curve skins (9 animated, 3 static), grouped filters, persistent selection and previews rendered by the same engine as the live chart. The five original curves and saved custom curves remain in Library. Decorative styles never alter curve values or send device commands.

Curve Library places recently opened, started or saved curves first. The separate recent-ID list is capped at 40, and does not modify template values or custom curve documents. The default Curves layout uses the familiar neutral surfaces and smaller amber points; all optional app palettes and chart styles remain available.

## Device and connection icons (0.11.3)
Peak Pro and Proxy outline badges appear in titled widgets and the Control header. Unknown/disconnected devices use a neutral badge. Bluetooth status shapes distinguish connected, disconnected, connecting and reconnecting; stale readings retain a warning. Proxy artwork does not imply newly verified Proxy hardware compatibility.

## 0.11.5 integration
Compact and tall widgets use the approved profile/progress layout, centred temperature text and no Profiles/Open app footer. Tap a non-control background area to open Control. Very small allocations retain their smaller fallback. Target-entry decimal and device badge fixes remain.

Thermal Flow uses measured temperature, fixed blue/red scale, peak handling and a ten-second app breathing finish. Settings include an optional experimental transient device LED output. Enable before starting a curve. This reads/backups the current /p/app/thc/colr program, sends bounded solid CBOR colours during active curve states, and attempts restoration. It does not stream writes to saved profile flash or change heater safety limits. Device writes/restore are not physically verified; post-session blue breathing remains app-only. Experimental output defaults OFF. Acknowledgement is not a visual compatibility test. The measured graph overlay is now optional and defaults OFF; the planned curve and moving indicator remain.

## 0.11.6 lighting, style and navigation corrections
Structured lantern programs are supported separately from the curve LED path. Device lighting includes colour selection, native breathing/circling, timer/readback and warm-yellow shortcuts. Candle flicker uses app-driven transient solid colours while connected and stops its updates when heating begins or the connection is lost. Its device timer still bounds the lamp duration. Legacy 8-byte lamps keep their original controls; candle is unavailable there.

Curve graph skins and axis ranges no longer switch when Thermal Flow becomes active. Device LED output is sent by a bounded worker stage rather than inside snapshot publication, with continuous retargeted colour fades. The one-off curve stop reported by the owner has not been reproduced; timing/temperature checks remain intact and End origins are recorded.

Displayed profiles can be edited under Settings → Main page · displayed profiles. Circle effects include Match app theme and Classic White. Explicit custom/theme/white choices apply consistently to app and widget rather than being overwritten by an active device profile. App/widget theme selection does not command device LEDs. Tab transitions use tab-order direction in both directions and respect Reduced motion.

The owner confirmed curve-matched device colours on 0.11.5. New lantern appearances, smoother physical fades and native navigation layouts still need on-device visual verification for this release. Host tests and readback logic are not visual confirmation.
