package com.zeus.peakwidget;
/** Documented Peak Pro float32-Celsius runtime fields. */
final class SessionWire {
 static final String TARGET="/p/app/thc/temp",HEATER="/p/app/htr/tcmd",TEMP_OVERRIDE="/p/app/tmpo",TIME_OVERRIDE="/p/app/timo",BRIGHTNESS="/u/app/ui/lbrt",STEALTH="/u/app/ui/stlm";
 static boolean allowed(String path,byte[] b){if(b==null)return false;if(BRIGHTNESS.equals(path))return b.length==4;if(STEALTH.equals(path))return b.length==1&&(b[0]==0||b[0]==1);try{float f=Protocol.f32(b);if(TARGET.equals(path))return f>=HeatCurve.MIN&&f<=HeatCurve.MAX;if(TEMP_OVERRIDE.equals(path))return f>=0&&f<=20;if(TIME_OVERRIDE.equals(path))return f>=0&&f<=60;}catch(Exception ignored){}return false;}
 static float target(byte[] bytes){float c=Protocol.temperature(bytes);if(c<HeatCurve.MIN||c>HeatCurve.MAX)throw new IllegalArgumentException("Unsupported runtime target");return c;}
 private SessionWire(){}
}
