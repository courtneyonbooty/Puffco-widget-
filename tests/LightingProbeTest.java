package com.zeus.peakwidget;
public final class LightingProbeTest {
 static void check(boolean b){if(!b)throw new AssertionError("Lighting probe must fail closed");}
 public static void main(String[] args){
  check(LightingProbe.describe(null).contains("unavailable"));
  check(LightingProbe.describe(new byte[0]).contains("unavailable"));
  check(LightingProbe.describe(new byte[]{(byte)0xa1,0x64,0x6c}).startsWith("Structured"));
  check(LightingProbe.describe(DeviceLights.color(0xff0022,1)).startsWith("8-byte"));
  check(LightingProbe.describe(new byte[]{1,2,3}).startsWith("Unrecognised"));
  for(String path:new String[]{"/p/app/thc/colr","/u/app/hc/0/colr"}){boolean rejected=false;try{Protocol.write(path,DeviceLights.color(0xff0022,1));}catch(IllegalArgumentException e){rejected=true;}check(rejected);}
  System.out.println("PASS: 7 read-only lighting format and no-unverified-write checks");
 }
}
