#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK}"
: "${PEAK_KEYSTORE:?Use the existing private signing keystore}"
: "${PEAK_KEYSTORE_PASS:?Set the private signing password in the environment}"
PEAK_TEST_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
PEAK_TEST_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
PEAK_TEST_DIR="$PWD/build/android-tests"
mkdir -p "$PEAK_TEST_DIR/classes" "$PEAK_TEST_DIR/dex"
"$PEAK_TEST_TOOLS/aapt2" link -o "$PEAK_TEST_DIR/base.apk" -I "$PEAK_TEST_JAR" --manifest tests/android/AndroidManifest.xml --min-sdk-version 31 --target-sdk-version 35
find tests/android/src -name '*.java' -print > "$PEAK_TEST_DIR/sources.txt"
javac --release 8 -cp "$PEAK_TEST_JAR" -d "$PEAK_TEST_DIR/classes" @"$PEAK_TEST_DIR/sources.txt"
find "$PEAK_TEST_DIR/classes" -name '*.class' -print > "$PEAK_TEST_DIR/classes.txt"
"$PEAK_TEST_TOOLS/d8" --lib "$PEAK_TEST_JAR" --min-api 31 --output "$PEAK_TEST_DIR/dex" @"$PEAK_TEST_DIR/classes.txt"
cp "$PEAK_TEST_DIR/base.apk" "$PEAK_TEST_DIR/unsigned.apk"
(cd "$PEAK_TEST_DIR/dex" && zip -q ../unsigned.apk classes.dex)
"$PEAK_TEST_TOOLS/zipalign" -f 4 "$PEAK_TEST_DIR/unsigned.apk" "$PEAK_TEST_DIR/aligned.apk"
"$PEAK_TEST_TOOLS/apksigner" sign --ks "$PEAK_KEYSTORE" --ks-pass env:PEAK_KEYSTORE_PASS --out "$PEAK_TEST_DIR/tests.apk" "$PEAK_TEST_DIR/aligned.apk"
echo "Native test APK: $PEAK_TEST_DIR/tests.apk"
