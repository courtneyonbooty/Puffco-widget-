# Native design preview evidence

These images were rendered by production Android views in an API 31 emulator, with seeded telemetry and no Bluetooth client. They are design/behaviour samples, not physical-device validation or a generated mockup. The selected graph style is the same in all three palette samples. These base-design captures predate the final vivid renderer and navigation icon tint correction; [current motion and light-palette captures](../0.15.0-vivid/README.md) show those updates.

| File | What it shows |
| --- | --- |
| [curves-three-palettes.png](curves-three-palettes.png) | Complete 190dp graph, endpoint margins, flat metrics and disclosure rows in Lilac, neutral dark and light. This is the full scroll content; the five-tab navigation is retained. |
| [dialogs-and-counting.png](dialogs-and-counting.png) | Flat preset and action rows, safe discard, centred chevron above the counting explanation, and large-text confirmation. |
| [curve-preparation.png](curve-preparation.png) | Same six-point curve with Prepare above Save/Delete when mismatched, then hidden when the selected slot matches. |
| [app-pages.png](app-pages.png) | Control connection spacing, device effect chooser and both palette/animation sections of the normal Themes page. |
| [compact-widget.png](compact-widget.png) | Three favourite names and a separate Start action in the existing short-wide widget. This does not relabel the separate square 2×2 layout. |
| [smoke-states.png](smoke-states.png) | Heating without smoke, fresh Ready mist and a clearly labelled local preview. System reduced motion is respected in these static captures. |

Dialog and graph samples use existing theme/graph choices. Disabled controls reflect their seeded connection/session state. Native app and RemoteViews screenshots do not establish launcher refresh behaviour; launcher evidence is listed separately in the acceptance checklist.

## Recordings

- [Session smoke](session-smoke.mp4): native app with seeded heating → confirmed Ready → eight-second model ramp → cooling/fade.
- [Local smoke preview](local-smoke-preview.mp4): disconnected current-screen renderer and visible Stop preview control; no BLE instance or device commands.
- [AOSP launcher widget](launcher-widget.mp4): an actual bound widget while the app is backgrounded, including heating, Ready and disconnect. This is one native launcher/size; the eight layout families also have RemoteViews state/bounds checks.

The software emulator can skip recording frames. These files show native rendering and bounds, while exact ramp/fade timing is checked by the monotonic model tests. They do not claim device hardware or Samsung launcher validation.
