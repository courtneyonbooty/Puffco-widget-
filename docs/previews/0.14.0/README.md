# Native Android previews for 0.14.0

These are production views rendered on Android 12/API 31 at 540×1200, with sample device readings and reduced motion for deterministic still images. They are not physical-device verification.

- [Curve preparation, needed and ready](curve-preparation-preview.png): the existing Curve options action is moved above Save/Delete. The ready state removes it.
- [Control, device lighting and unified themes](app-pages-preview.png): the settled Lightning selection matches its local preview.
- [Compact favourite widget, dark and light](compact-favourites-preview.png): same strip footprint, three name-only favourites, outlined selection and separate Start.
- [Light themes at the bottom of All](light-themes-bottom.png): same normal App themes gallery.

807 native assertions passed (793 release UI/widget checks, 11 preparation/header checks, 3 settled-preview checks). Fixtures are in `tests/android/src/com/zeus/peakwidget/tests/LightingReleaseInstrument.java`, `CurvePreviewInstrument.java` and `PagePreviewInstrument.java`. Physical Peak Pro LED output, real audio timing and Stealth disconnect recovery remain unverified.

These native previews accompany the 0.14.0 release in PR #3. The signed 0.13.0 → 0.14.0 update preserves favourites, animation choices and saved settings.
