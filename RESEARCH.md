# Puffco+ implementation research — 2 December 2026

Inspected existing 0.6.0 Java/RemoteViews app, BLE Lorax worker, bounded write whitelist, private preferences and signed GitHub updater before changes.

## Evidence and implementation decisions

- Puffco Mood Lights: https://www.puffco.com/pages/mood-lights and https://www.puffco.com/pages/app-experience confirm palettes, animations and profile assignment in the official app. They publish no independent BLE animation-table encoder. Native multicolour Experience writes remain unavailable until a payload schema and device readback are verified.
- https://github.com/magikh0e/puffco-peak-control (js/device.js, js/fields.js) documents eight-byte RgbtColor: RGB, a kind tag and Luma animation byte. Read-only inspection distinguishes RGB, table and unsupported kinds; table references are not treated as RGB palettes. Its brightness path differs from puffco-py, so this update does not guess brightness writes. No source code copied from this GPL repository.
- https://github.com/SoyMilkIsOk/puffco-py (constants.py, client.py) independently confirms profile temperature float32 Celsius, profile name paths and charge state. Its duration writer uses uint32, while peak-control uses float32; preserve the existing device-read duration encoding rather than selecting one by assumption. No effects are sent at a frame rate from the phone.
- Android widgets overview: https://developer.android.com/develop/ui/views/appwidgets/overview — use bounded alternate layouts and direct immutable service intents. Widgets remain static, with one connection/worker and no continuous smoke rendering.
- Apple widgets HIG: https://developer.apple.com/design/human-interface-guidelines/widgets.md — glanceable essentials, limited interactions and increasing detail as space allows. Apply those principles to Android sizing, not Apple grid dimensions.
- PackageInstaller: https://developer.android.com/reference/android/content/pm/PackageInstaller — opening the Android installer is a handoff, not installation success. Reconcile installed version after resume and retain required user approval.
- https://github.com/felipebasurto/unslop-ui and https://github.com/mocasus/unprompted — reviewed native-app-relevant copy/surface rules. Keep neutral surfaces, a distinct filled action, outlined selection and real state; remove Idle and repeated labels. Gradients/smoke are confined to the requested ring. Their web scanner does not test Java/XML.

## Heat-preset starting points

Puffco's guidance describes lower heat as flavour focused, medium as a flavour/vapour balance: https://puffco.zendesk.com/hc/en-us/articles/360057955373-What-heat-setting-is-appropriate-for-my-usage . Chamber generation matters; do not copy Proxy numbers as Peak Pro evidence.

Read community reports at https://www.reddit.com/r/puffco/comments/1xaskze/recommended_temp_settings/ , https://www.reddit.com/r/puffco/comments/18ccj9x/ , https://www.reddit.com/r/puffco/comments/1fmzoir/ and https://www.reddit.com/r/puffco/comments/t8x95y/ via indexed Reddit content. Reports commonly place rosin around 475–495°F and resin around 510°F, with varying duration, chamber and vapour settings. These are anecdotes, not validated optimal or health-safe settings.

Puffco+ proposed editable starting points: Flavour rosin 475°F/60s; Everyday 490°F/45s; Resin balance 510°F/45s. They are app suggestions, not automatic device settings; review before replacing any saved slot. Do not change vapour control or boost fields. Preserve full source links in the in-app preset details.

## Reference assets

Inspected supplied Control/Profiles/Edit, Lighting/Devices/Settings/Updates boards and dark/light widget board. Inspected the supplied 11.67-second Puffco recording: a fine advancing lit arc, bright tip and slowly changing external wisps. Reference numbers are illustrative, not telemetry. App ring uses actual device state and temperature; moving smoke stays outside the centre. No frame-accurate device Experience sync is claimed.

## Source revisions inspected

- puffco-py: 573b4b43eaa421eb7790c013a3cd0ec5aad25c6e
- peak-control: 76c26556cfaa41f334aebab3e0e896bb15b7b48d
- unslop-ui: 78cf65d311da128c7f0a9ea25f62731056834251
- unprompted: 10cd9540403f389b618d216432f633f147726147

## 0.9.0 native lantern commands — 3 December 2026

Rechecked the local primary-source snapshots: peak-control js/device.js encodeColor/decodeColor and LUMA; js/fields.js pikachoid lanternStart, lanternTime, lanternRemainingTime and lanternColorApi2; its app.js lantern activation flow. The Lorax paths use an eight-byte RGB payload with kind=0 and Luma animation at byte 4, uint8 lantern command, and float32 duration/remaining seconds. puffco-py client.py/constants.py independently confirms the one-byte on/off command. The earlier legacy writeup https://github.com/Fr0st3h/Puffco-Reverse-Engineering-Writeup describes Breathing=5 and Circling=7 for the RGB layout; it is corroborating format evidence, not proof of Lorax compatibility on current hardware. No proprietary app bundle was used.

Implement only Solid=1, Breathing=5 and Circling=7 as selectable effects. Write a single RGB setting and bounded 600-second interval, with no per-frame BLE colour writes. Preserve the current canonical RGB colour/time for rollback; refuse animation-table/unknown/reserved-byte originals. Check fresh idle state before each mutation and verify colour/time/remaining interval. No physical firmware acceptance or exact animation appearance has been verified. This supersedes the blanket no-lighting-writes statement above only for these bounded native lantern operations; custom multicolour tables and brightness writes remain blocked.

## 0.10.0 curve protocol

Reviewed the reference site https://puffsn0w.terpscoops.com/ public `puffco-ble.js`, `curve-governor.js` and `curves-data.js`, independent Peak Control field registry and puffco_py client. Used protocol facts, not copied reference-site implementation. `/p/app/thc/temp` is the volatile float32°C session target; `/p/app/htr/tcmd` is read-only heater target; `/p/app/tmpo` and `/p/app/timo` are bounded overrides. Stealth uses `/u/app/ui/stlm`, global brightness the four-byte `/u/app/ui/lbrt`. No guessed integer fallback, repeated flash writes, unverified zone mapping or arbitrary firmware writes are shipped. Physical response remains unverified.

ZXing Core 3.5.4 supplies local typed QR decoding/encoding; source/hash and full Apache 2.0 license are bundled. QR payloads cannot execute URLs or start heating.

## 0.11.0 focused parity and status work

Exact reference tables and gesture observations were supplied in PuffcoPlus_Heating_Curves_1to1_Implementation_Prompt.md, describing the inspected demo at https://puffsn0w.terpscoops.com/demo. The five template tables are implemented as canonical double-Celsius data, with independent interpolation checks at 16.5/25/40 seconds. No third-party editor source/assets were copied. Local v2 QR format is not advertised as cross-app compatible.

Physical stop guidance is grounded in Puffco's primary Peak Pro support article: https://puffco.zendesk.com/hc/en-us/articles/360056110534-How-do-I-use-my-Puffco-Peak-Pro (press and hold the device button to exit a heat cycle). No unsupported hold duration is invented.

Device naming reads Android's Bluetooth peer name after connection and during existing profile refreshes. This is metadata access, not a new Lorax command or promise to decode firmware-only nicknames. Connection indicators and spinner drawing are local presentation. Analytics reuses observed state transitions in the existing owner service and never infers a dab from a Start request or decorative animation. The two-minute quiet polling policy limits detection of short physical-button sessions; this is disclosed in the UI.

## 0.11.1 theme gallery reference

On 3 December 2026 reviewed https://puffsn0w.terpscoops.com/ and its published services/theme-engine.js, services/curve-theme-engine.js and curves-data.js. Confirmed 18 palette entries, 12 curve skin names/categories and five original preset programs. Palette tokens/descriptions were mapped by stable existing name. Rendering and Android gallery code are original native implementations; the website's JavaScript runtime is not embedded. No additional BLE opcodes or firmware curve encoder were inferred from visual themes.
