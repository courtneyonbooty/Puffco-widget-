#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to an Android SDK with platform android-35 and build-tools 35.0.0}"
SDK_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
PEAK_VERSION=$(python3 -c 'import xml.etree.ElementTree as E; print(E.parse("AndroidManifest.xml").getroot().get("{http://schemas.android.com/apk/res/android}versionName"))')
mkdir -p build/classes build/dex dist
rm -rf build/classes/* build/dex/*
"$SDK_TOOLS/aapt2" compile --dir res -o build/resources.zip
rm -rf build/app-assets
mkdir -p build/app-assets
cp -R assets/. build/app-assets/
cp -R shared/DeviceAppearanceKit/Sources/DeviceAppearanceKit/Resources/device-appearance build/app-assets/
"$SDK_TOOLS/aapt2" link -o build/base.apk -I "$ANDROID_JAR" --manifest AndroidManifest.xml --java build/generated --min-sdk-version 31 --target-sdk-version 35 -A build/app-assets build/resources.zip
find src build/generated -name '*.java' -print > build/sources.txt
sha256sum -c vendor/SHA256SUMS
javac --release 8 -cp "$ANDROID_JAR:vendor/zxing-core-3.5.4.jar" -d build/classes @build/sources.txt
find build/classes -name '*.class' -print > build/classes.txt
"$SDK_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 31 --output build/dex @build/classes.txt vendor/zxing-core-3.5.4.jar
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$SDK_TOOLS/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
# Keep the signing key private. Reuse it for every update of this package.
: "${PEAK_KEYSTORE:?Set PEAK_KEYSTORE to a private signing keystore}"
: "${PEAK_KEYSTORE_PASS:?Set PEAK_KEYSTORE_PASS in your environment}"
"$SDK_TOOLS/apksigner" sign --ks "$PEAK_KEYSTORE" --ks-pass env:PEAK_KEYSTORE_PASS --out "dist/PeakWidget-${PEAK_VERSION}.apk" build/aligned.apk
"$SDK_TOOLS/apksigner" verify --verbose "dist/PeakWidget-${PEAK_VERSION}.apk"
sha256sum "dist/PeakWidget-${PEAK_VERSION}.apk" > dist/SHA256SUMS.txt
