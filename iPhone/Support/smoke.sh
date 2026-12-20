#!/bin/bash
set -euo pipefail
udid="$(xcrun simctl list devices available --json |python3 -c '
import json,sys
devices=json.load(sys.stdin)["devices"]
versions=sorted((k for k in devices if ".iOS-" in k),key=lambda k:tuple(map(int,k.split("iOS-")[1].split("-"))),reverse=True)
print(next(d["udid"] for v in versions for d in devices[v] if d["name"].startswith("iPhone") and d["isAvailable"]))')"
id=com.zeus.puffcoplus.phone
echo "Launching $id in iOS Simulator"
xcrun simctl bootstatus "$udid" -b
xcrun simctl install "$udid" build/Xcode/Build/Products/Release-iphonesimulator/PuffcoPlus.app
xcrun simctl launch "$udid" "$id" --interface-test
folder="$(xcrun simctl get_app_container "$udid" "$id" data)/Documents"
for i in {1..60}; do
 if test -f "$folder/Interface.txt";then break; fi
 sleep 1
done
xcrun simctl io "$udid" screenshot out/Control.png
cat "$folder/Interface.txt"
grep -q '^PASS' "$folder/Interface.txt"
xcrun simctl openurl "$udid" puffcoplus://settings
sleep 2
xcrun simctl io "$udid" screenshot out/Settings.png
xcrun simctl terminate "$udid" "$id"
xcrun simctl shutdown "$udid"
