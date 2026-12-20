#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
swift test
rm -rf out build/Payload
mkdir -p out build/Payload
for platform in "iOS Simulator" "iOS";do
 xcodebuild -project PuffcoPlus.xcodeproj -scheme PuffcoPlus -configuration Release -destination "generic/platform=$platform" -derivedDataPath build/Xcode CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO build
done
bash Support/smoke.sh
APP=build/Xcode/Build/Products/Release-iphoneos/PuffcoPlus.app
test -x "$APP/PuffcoPlus"
test -x "$APP/PlugIns/PuffcoWidgets.appex/PuffcoWidgets"
for f in index.html app.css app.js control.js link.js archive.js catalog.js actions.js;do cmp "Web/$f" "$APP/Web/$f"; done
plutil -lint "$APP/Info.plist"
plutil -lint "$APP/PlugIns/PuffcoWidgets.appex/Info.plist"
xcrun lipo "$APP/PuffcoPlus" -verify_arch arm64
ditto "$APP" build/Payload/PuffcoPlus.app
(cd build && ditto -c -k --keepParent Payload ../out/PuffcoPlus-0.23.0-unsigned.ipa)
(cd out && shasum -a 256 *.ipa > SHA256.txt)
echo 'Unsigned device package verified'
