#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/test
javac --release 8 -d build/test src/com/zeus/peakwidget/SessionTiming.java tests/SessionTimingTest.java src/com/zeus/peakwidget/LightingPolicy.java src/com/zeus/peakwidget/StealthRecovery.java tests/LightingPolicyTest.java src/com/zeus/peakwidget/DeviceEffects.java src/com/zeus/peakwidget/DeviceEffectProgram.java src/com/zeus/peakwidget/AudioEnvelope.java src/com/zeus/peakwidget/CandleProgram.java src/com/zeus/peakwidget/LampCbor.java src/com/zeus/peakwidget/LanternControl.java src/com/zeus/peakwidget/LanternTemplateCache.java tests/LanternTemplateTest.java tests/LanternReadbackTest.java tests/LampFramingTest.java src/com/zeus/peakwidget/ColourFade.java tests/LampCborTest.java tests/DeviceEffectsTest.java src/com/zeus/peakwidget/RuntimeLightProgram.java tests/RuntimeLightProgramTest.java src/com/zeus/peakwidget/CurveStartTransaction.java tests/CurveStartTransactionTest.java src/com/zeus/peakwidget/LightingRead.java tests/LightingReadTest.java src/com/zeus/peakwidget/LightingProbe.java tests/LightingProbeTest.java src/com/zeus/peakwidget/ThermalPalette.java src/com/zeus/peakwidget/ThermalFlow.java src/com/zeus/peakwidget/ThermalDemo.java tests/ThermalFlowTest.java src/com/zeus/peakwidget/DeviceLabel.java tests/DeviceLabelTest.java src/com/zeus/peakwidget/DailyCounts.java tests/DailyCountsTest.java src/com/zeus/peakwidget/SessionLedger.java src/com/zeus/peakwidget/ConnectionIndicator.java tests/SessionLedgerTest.java src/com/zeus/peakwidget/CurveProgram.java src/com/zeus/peakwidget/HeatCurve.java src/com/zeus/peakwidget/SessionWire.java src/com/zeus/peakwidget/CurveRunner.java src/com/zeus/peakwidget/SessionTrace.java tests/CurveTest.java tests/CurveProgramTest.java src/com/zeus/peakwidget/CurveFavouritePolicy.java tests/CurveFavouritePolicyTest.java src/com/zeus/peakwidget/ProfileSyncPolicy.java tests/ProfileSyncPolicyTest.java src/com/zeus/peakwidget/DeviceLights.java tests/DeviceLightsTest.java src/com/zeus/peakwidget/Protocol.java src/com/zeus/peakwidget/SessionGate.java src/com/zeus/peakwidget/UpdatePolicy.java src/com/zeus/peakwidget/WidgetPlan.java src/com/zeus/peakwidget/WidgetSizing.java src/com/zeus/peakwidget/ThemeSpec.java tests/ProtocolTest.java tests/SessionGateTest.java tests/UpdatePolicyTest.java tests/WidgetSizingTest.java tests/ThemeSpecTest.java src/com/zeus/peakwidget/Favourites.java src/com/zeus/peakwidget/SessionControl.java tests/FavouritesTest.java src/com/zeus/peakwidget/ColorMath.java src/com/zeus/peakwidget/LightCodec.java src/com/zeus/peakwidget/ProgressModel.java tests/ProgressLightingTest.java src/com/zeus/peakwidget/ProfileTransaction.java tests/ProfileTransactionTest.java src/com/zeus/peakwidget/ReadingMotion.java tests/ReadingMotionTest.java src/com/zeus/peakwidget/IdlePolicy.java tests/IdlePolicyTest.java
javac --release 8 -d build/test src/com/zeus/peakwidget/FavouriteDraft.java src/com/zeus/peakwidget/SmokeModel.java src/com/zeus/peakwidget/SessionVisualPolicy.java src/com/zeus/peakwidget/MotionSpec.java tests/VisualStateTest.java
javac --release 8 -d build/test src/com/zeus/peakwidget/AppMotionClock.java src/com/zeus/peakwidget/SmokeNoise.java tests/AppMotionTest.java src/com/zeus/peakwidget/FrameCadence.java tests/FrameCadenceTest.java tests/SmokeSeedTool.java
java -cp build/test com.zeus.peakwidget.SmokeSeedTool --check
java -cp build/test com.zeus.peakwidget.FrameCadenceTest
java -cp build/test com.zeus.peakwidget.AppMotionTest
java -cp build/test com.zeus.peakwidget.VisualStateTest
fixture=$(python3 - <<'PY'
import hashlib
print(hashlib.sha256(bytes.fromhex('64c6456256f26f5b1ca12737a5dd71fb')+bytes(range(16))).digest()[:16].hex())
PY
)
java -cp build/test com.zeus.peakwidget.SessionTimingTest
java -cp build/test com.zeus.peakwidget.LightingPolicyTest
java -cp build/test com.zeus.peakwidget.CurveStartTransactionTest
java -cp build/test com.zeus.peakwidget.LightingReadTest
java -cp build/test com.zeus.peakwidget.LightingProbeTest
java -cp build/test com.zeus.peakwidget.ThermalFlowTest
java -cp build/test com.zeus.peakwidget.RuntimeLightProgramTest
java -cp build/test com.zeus.peakwidget.DeviceEffectsTest
java -cp build/test com.zeus.peakwidget.LampFramingTest
java -cp build/test com.zeus.peakwidget.LanternReadbackTest
java -cp build/test com.zeus.peakwidget.LanternTemplateTest
java -cp build/test com.zeus.peakwidget.LampCborTest
java -cp build/test com.zeus.peakwidget.DeviceLabelTest
java -cp build/test com.zeus.peakwidget.ProtocolTest "$fixture"
java -cp build/test com.zeus.peakwidget.SessionGateTest
java -cp build/test com.zeus.peakwidget.UpdatePolicyTest
java -cp build/test com.zeus.peakwidget.WidgetSizingTest
java -cp build/test com.zeus.peakwidget.ThemeSpecTest
java -cp build/test com.zeus.peakwidget.FavouritesTest
java -cp build/test com.zeus.peakwidget.ProgressLightingTest
java -cp build/test com.zeus.peakwidget.ProfileTransactionTest
java -cp build/test com.zeus.peakwidget.ReadingMotionTest
java -cp build/test com.zeus.peakwidget.IdlePolicyTest
java -cp build/test com.zeus.peakwidget.DeviceLightsTest
java -cp build/test com.zeus.peakwidget.ProfileSyncPolicyTest
java -cp build/test com.zeus.peakwidget.CurveTest
java -cp build/test com.zeus.peakwidget.CurveFavouritePolicyTest
java -cp build/test com.zeus.peakwidget.CurveProgramTest
java -cp build/test com.zeus.peakwidget.SessionLedgerTest
java -cp build/test com.zeus.peakwidget.DailyCountsTest
javac --release 8 -d build/test src/com/zeus/peakwidget/WidgetIds.java tests/WidgetIdsTest.java
java -cp build/test com.zeus.peakwidget.WidgetIdsTest
javac --release 8 -d build/test src/com/zeus/peakwidget/HapticLevel.java tests/HapticLevelTest.java
java -cp build/test com.zeus.peakwidget.HapticLevelTest
javac --release 8 -d build/test src/com/zeus/peakwidget/StartArm.java tests/StartArmTest.java
java -cp build/test com.zeus.peakwidget.StartArmTest
python3 tests/check_manifest.py
javac --release 8 -d build/test src/com/zeus/peakwidget/AppIconSwitch.java tests/AppIconSwitchTest.java
java -cp build/test com.zeus.peakwidget.AppIconSwitchTest
python3 tests/check_design.py

javac --release 8 -d build/test src/com/zeus/peakwidget/ColorMath.java src/com/zeus/peakwidget/ThemeSpec.java src/com/zeus/peakwidget/MotionSpec.java src/com/zeus/peakwidget/ButtonColors.java tests/ButtonColorsTest.java
java -cp build/test com.zeus.peakwidget.ButtonColorsTest

javac --release 8 -d build/test src/com/zeus/peakwidget/PrepareVisibility.java tests/PrepareVisibilityTest.java
java -cp build/test com.zeus.peakwidget.PrepareVisibilityTest

javac --release 8 -cp build/test -d build/test tests/LanternAnimationTest.java
java -cp build/test com.zeus.peakwidget.LanternAnimationTest

javac --release 8 -cp build/test -d build/test src/com/zeus/peakwidget/DeviceAppearancePolicy.java src/com/zeus/peakwidget/DevicePreviewFrame.java tests/DeviceAppearanceTest.java
java -cp build/test com.zeus.peakwidget.DeviceAppearanceTest
python3 scripts/check_device_assets.py
javac --release 8 -cp build/test -d build/test tests/DeviceEffectFixtureTool.java
java -cp build/test com.zeus.peakwidget.DeviceEffectFixtureTool > build/test/device-effect-fixtures.json
cmp build/test/device-effect-fixtures.json shared/DeviceAppearanceKit/Sources/DeviceAppearanceKit/Resources/device-appearance/effect-fixtures.json

javac --release 8 -cp build/test -d build/test src/com/zeus/peakwidget/SessionPresentation.java tests/SessionPresentationTest.java
java -cp build/test com.zeus.peakwidget.SessionPresentationTest
javac --release 8 -cp build/test -d build/test src/com/zeus/peakwidget/VerticalPlan.java tests/VerticalPlanTest.java
java -cp build/test com.zeus.peakwidget.VerticalPlanTest
javac --release 8 -cp build/test -d build/test src/com/zeus/peakwidget/CompactPlan.java tests/CompactPlanTest.java
java -cp build/test com.zeus.peakwidget.CompactPlanTest

javac --release 8 -cp build/test -d build/test src/com/zeus/peakwidget/LoraxReplies.java src/com/zeus/peakwidget/PollHealth.java src/com/zeus/peakwidget/SessionRead.java tests/ConnectionRecoveryTest.java
java -cp build/test com.zeus.peakwidget.ConnectionRecoveryTest

javac --release 8 -cp build/test -d build/test src/com/zeus/peakwidget/SessionBoost.java tests/SessionBoostTest.java
java -cp build/test com.zeus.peakwidget.SessionBoostTest
javac --release 8 -cp build/test -d build/test tests/ControlPaletteTest.java
java -cp build/test com.zeus.peakwidget.ControlPaletteTest

javac --release 8 -d build/test src/com/zeus/peakwidget/BackupCipher.java tests/BackupCipherTest.java
java -cp build/test com.zeus.peakwidget.BackupCipherTest
