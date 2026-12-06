# Native vivid-theme previews — 0.15.0

These captures use the signed production Android APK on a 540 × 1200, 360dp-wide API 31 software emulator. Device readings are synthetic and no Bluetooth client is attached. Videos record normal native playback in real time; they are not sampled frames assembled into an animation. The slow software emulator does not establish Samsung S24 frame rate or battery use.

## Ten moving backgrounds

| Theme | Real-time app recording |
| --- | --- |
| Chromatic Fade | [Real-time recording](motion-0.mp4) |
| Aurora Drift | [Real-time recording](motion-1.mp4) |
| Prism Flow | [Real-time recording](motion-2.mp4) |
| Ember Breathing | [Real-time recording](motion-3.mp4) |
| Ocean Current | [Real-time recording](motion-4.mp4) |
| Neon Circuit | [Real-time recording](motion-5.mp4) |
| Sunset Melt | [Real-time recording](motion-6.mp4) |
| Lunar Mist | [Real-time recording](motion-7.mp4) |
| Spectrum Orbit | [Real-time recording](motion-8.mp4) |
| Velvet Bloom | [Real-time recording](motion-9.mp4) |

[All ten real-time native recordings](all-ten-native-motion.mp4) · [Rainbow and Lunar on the app](rainbow-and-lunar-native.png) · [Light-palette app capture](native-light.png) · [Native app overview](native-app-themes.png) · [Reference/native background comparison](reference-native-backgrounds.png) · [Sampled RGB differences](reference-native-differences.json)

The comparison uses 320 × 650 backgrounds at active time 4 seconds and Vivid amount, including the reference vertical scrim. It compares the actual Android painter with the retained approved JavaScript renderer. Rasterisation and blur differ slightly between Skia implementations. The full app uses the same formulas at 320px; gallery tiles use a lighter 160px buffer and proportionate smoke sampling. The comparison checks appearance; separate native callback and viewport tests check live scheduling and resume.

[All dialog and curve previews](../0.15.0/README.md) include preparation, three curve palettes, shared dialog styling, the counting disclosure and smoke/widget recordings. They show the existing approved design included in this release.

App-owned confirmations, editors, menus and pickers share the new dialog shell. Android permissions, file pickers and the package installer use system UI. Physical LED behaviour is not certified by app screenshots or synthetic telemetry.
