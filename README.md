# Puffco+

Independent native Android 12+ companion for a Lorax-capable Puffco Peak Pro. Version 0.8.0. Not affiliated with or endorsed by Puffco.

[Download the signed APK](https://raw.githubusercontent.com/courtneyonbooty/Puffco-widget-/main/downloads/PeakWidget-0.8.0.apk). Existing users can use Settings → App updates. Package com.zeus.peakwidget, original signing identity and preferences are preserved. Install over the existing app; do not uninstall to update.

## Connect and control

Grant Nearby devices, close Puffco Connect and choose your own Peak Pro. Check the four saved device profiles before starting. App Start asks for confirmation; widget Start and End act directly through the foreground service after setup. Selecting a favourite does not heat. One primary button shows Start, Starting…, End or Ending… from command/device state. Pending commands suppress duplicate taps. A stale connected state keeps End available.

The foreground connection survives leaving/swiping away the app. Explicit Disconnect stops it. Optional reconnect retries three times, never saves/replays heat commands and rejects callbacks from previous connections. Android may still stop a process or service. If Bluetooth fails, use the physical device control; losing the connection does not stop heating.

## Appearance and motion

Dark, Light or System base appearance. Accent source: device, selected profile, local Experience or custom colour. RGB data is read where supported; unreadable animation tables remain unknown. Device-specific last-confirmed colours are cached. Thin arcs use contrast-adjusted display colours without changing device values. Selected tiles retain neutral fill and an outline, distinct from the filled action.

The foreground ring shows actual chamber temperature. Heating fill uses a measured starting temperature toward the saved target, only where known. It does not infer session start from a full arc. Session remaining time uses reported elapsed/total data. Quiet ready state, external wisps during active states and optional reduced motion. Rendering stops when hidden/backgrounded. Active widgets ease between received readings at about four visual frames per second, without extra Bluetooth reads. Idle widgets remain static; reduced motion disables interpolation.

## Lighting

Lighting contains Colour Drift, Breathing Colours and Colour Wave local Experiences. Create/edit names, 1–5 hex colours in order, app motion, speed and app brightness. Reverse palette order, preview, duplicate, delete, and choose an Experience for app/widget accents. These are local approximate visual effects, not verified physical device effects.

Read-only RGB/Luma metadata distinguishes Solid, Breathing, Rising and Circling where the eight-byte format is recognised. Animation-table palettes and exact phase/speed are not decoded. Physical multicolour Experience apply is disabled with its reason visible. No guessed brightness paths, continuous colour-write loop or unverified animation-table writes are shipped.

## Profiles and favourites

Profiles has four device slots and a favourite section, maximum three. Add/remove/replace/reorder; a fourth choice offers replacement. Medium/large widgets show all configured favourites; the strip shows the first two; the tiniest layout prioritises readout/action. No placeholder favourites or scrolling selector.

Editable community starting points: Flavour rosin 475°F/60s (246°C), Everyday 490°F/45s (254°C), Resin balance 510°F/45s (266°C). They are suggestions, not validated optimum or safety guarantees. Source notes are included. Chamber, material and preference affect results; vapour/boost settings are unchanged.

Save local presets and deliberately apply one to a device slot while idle. Replacement requires a separate confirmation and never heats. Names/temperature/duration use known paths, preserving the duration encoding read from that slot. Each write is acknowledged/read back. On failure, previous values are restored only while still idle; a requested End interrupts further writes/rollback. Any uncertain slot is invalidated until refreshed. Device editing remains unverified on the owner's firmware; inspect readback before heating. Other profile fields are preserved. Deleting a local preset does not delete a device slot.

## Widgets and stacks

Android selects six alternate RemoteViews: tiny 140×64dp, strip 260×90dp, compact 250×160dp, medium 250×240dp, large 250×400dp and tall 250×560dp. Ring-layout thresholds account for font scale. Compact preference suppresses large/tall layouts. Favourite heights stay bounded while the large circle uses extra room. All sizes share the app appearance and selected Experience palette, with display contrast adjustments. Battery represents the device, not phone. Idle readings show their check timestamp; disconnected readings are unknown. Reconnect acts directly after Bluetooth setup, without replaying heat commands. Exact grid/stack availability belongs to the launcher. Resize compatible widgets to equal cell sizes for Samsung stacks; physical S24 testing remains outstanding.

## Updates and privacy

Automatic metadata checks on resume are rate-limited to six hours, enabled if no explicit preference exists. Opt-out is preserved. Downloads show real bytes/percentage and allow cancellation. Installation requires disconnecting and Android approval. Installed version is compared after handoff; opening the installer is not success.

Exact HTTPS GitHub repository/feed, SHA-256, size, package, version, SDK and original certificate are checked. A private provider grants read-only temporary installer access. No silent install, push service or automatic heating. See [UPDATING.md](UPDATING.md).

No Puffco account, ads, analytics, camera, microphone, location or accessibility collection. Settings, palettes and presets stay in app-private storage; backup is disabled. Internet is used for GitHub updates, exposing normal request metadata to GitHub. No device telemetry is uploaded. [Protocol notices](assets/THIRD_PARTY_NOTICES.txt).

## Build and validation

JDK17+, Android platform35/build-tools35.0.0, Python3 and zip. Supply original private PEAK_KEYSTORE and PEAK_KEYSTORE_PASS. Never commit them.

Run tests/run.sh, build.sh, tests/check_apk.py and scripts/prepare_update.py dist/PeakWidget-0.8.0.apk with ANDROID_HOME configured.

[Research decisions](RESEARCH.md), [design](DESIGN.md), [validation and dependencies](VALIDATION.md). Physical lighting tables and device-specific tests are not represented as complete.

Version 0.8.0 adds foreground temperature/progress interpolation between received samples, with no extrapolation. Cold/reconnect/stale states snap rather than animating old data. The raw Snapshot and heat-command validation are unchanged. Widgets remain static, displaying exact received temperatures. Battery glyph and label are centred together using measured font metrics at the current density/font scale.

## Idle battery saving

Observed idle/off/sleep states use checks about every two minutes. After ten minutes without observed activity or user interaction, a fresh final state read must still confirm inactivity before disconnecting. Physical device activity may take up to the idle check interval to appear. Active sessions and the short acknowledgement window after Start/End use fast checks. Start and profile commands refresh immediately and retain the strict freshness gate; cached idle display data cannot authorise heating. Android scheduling may delay checks.

[Native widget fixture screenshots](docs/previews/0.8.0/README.md).
