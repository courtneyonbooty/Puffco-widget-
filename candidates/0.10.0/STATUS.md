# Puffco+ 0.10.0 candidate — NOT RELEASED

The signed build is preserved here after the execution environment became unavailable during Android upgrade testing on 3 December 2026. Main and the automatic update feed remain on 0.9.0.

This branch preserves the APK only. The source tree outside this candidate folder is the 0.9.0 baseline and does NOT reproduce this APK. The modified 0.10.0 source was in the unavailable workspace at /workspace/scratch/d4d604dee5ed/PeakWidget and must be recovered and committed before release. Do not merge this branch as a completed release.

Completed checks: native Java/resources compile, original signing certificate verification, compiled APK metadata/permissions checks, and host suites including 2,954 curve assertions. The in-place Android 0.9.0 to 0.10.0 upgrade and new native UI tests did not complete. No physical Peak Pro or Samsung S24 was attached.

Implemented candidate scope: bounded phone-driven Linear/Hold curves using live float32 Celsius target writes and heater-target checks; explicit selected-profile backup/prepare and manual restore; actual session graph; local JSON/QR import/export; 18 app themes and 12 chart styles; target editing, guarded Boost/Stealth/brightness/lantern timers and hardware tools. Hardware compatibility and physical thermal behaviour are unverified. No claim is made that all reference-site features or effect formats are supported.

Resume: recover workspace, inspect toolchain/native010-result.txt and emulator runtime/captures if available, finish native checks and inspect screenshots, commit matching source, verify signed feed/checksum and then publish. Preserve package com.zeus.peakwidget and original signing identity. Signing material must never be uploaded.
