package com.zeus.peakwidget;
/** Structured lantern transaction, independent of heating. */
final class LanternControl {
 interface Io {
  boolean idle()throws Exception;byte[] readAll(String path)throws Exception;byte[] read(String path)throws Exception;void program(byte[] data)throws Exception;void write(String path,byte[] value)throws Exception;
  default int selected(){return 0;}default byte[] cachedTemplate(){return null;}default void rememberTemplate(byte[] template){}
  default boolean fullLights(){return false;}
  default void settle(long millis)throws Exception{Thread.sleep(millis);}
 }
 static final class Applied {final float remaining;final int effect;final boolean fallback;Applied(float remaining,int effect,boolean fallback){this.remaining=remaining;this.effect=effect;this.fallback=fallback;}}
 private static byte[] template(Io io,byte[] original)throws Exception{
  if(LampCbor.nativeTemplate(original))return original;
  byte[] cached=io.cachedTemplate();if(LampCbor.nativeTemplate(cached))return cached;
  if(!io.idle())throw new IllegalStateException("Lantern requires an idle device");
  byte[] runtime=io.readAll(RuntimeLightProgram.PATH);if(LampCbor.nativeTemplate(runtime))return runtime;
  int first=Math.max(0,Math.min(3,io.selected()));
  for(int i=0;i<4;i++){
   if(!io.idle())throw new IllegalStateException("Lighting read interrupted by device activity");
   byte[] profile=io.readAll("/u/app/hc/"+((first+i)%4)+"/colr");if(LampCbor.nativeTemplate(profile))return profile;
  }
  return null;
 }
 static float apply(Io io,int rgb,int mode,int timer,int cap)throws Exception{return apply(io,rgb,mode,timer,cap,false).remaining;}
 private static void confirm(Io io,byte[] wanted)throws Exception{
  String mismatch="lighting response could not be decoded";
  for(int attempt=0;attempt<4;attempt++){
   if(!io.idle())throw new IllegalStateException("Lantern confirmation interrupted by device activity");
   byte[] actual=io.readAll(DeviceLights.COLOR);
   if(!io.idle())throw new IllegalStateException("Lantern confirmation interrupted by device activity");
   mismatch=LampCbor.mismatch(wanted,actual);if(mismatch==null)return;
   if(attempt<3){io.settle(80L<<attempt);if(!io.idle())throw new IllegalStateException("Lantern confirmation interrupted by device activity");}
  }
  throw new IllegalStateException("Lantern colour/effect readback mismatch after confirmation checks: "+mismatch);
 }
 static Applied apply(Io io,int rgb,int mode,int timer,int cap,boolean allowSolidFallback)throws Exception{
  if(timer<60||timer>3600||(mode!=1&&mode!=5&&mode!=7&&mode!=101&&!DeviceEffects.custom(mode)))throw new IllegalArgumentException("Invalid lantern effect/timer");
  byte[] original=io.readAll(DeviceLights.COLOR),time=io.read(DeviceLights.TIME);if(!DeviceLights.allowed(DeviceLights.TIME,time))throw new IllegalStateException("Unsupported lantern timer");LampCbor.decode(original);
  byte[] priorBrightness=io.fullLights()?LightingPolicy.brightness(io.read(LightingPolicy.BRIGHTNESS)):null;
  if(!io.idle())throw new IllegalStateException("Lantern requires an idle device");
  byte[] nativeProgram=LampCbor.nativeTemplate(original)?original:io.cachedTemplate();
  boolean driven=DeviceEffects.custom(mode)||mode==101;
  if(mode!=1&&!driven&&!LampCbor.nativeTemplate(nativeProgram))nativeProgram=template(io,original);
  if(LampCbor.nativeTemplate(nativeProgram))io.rememberTemplate(nativeProgram.clone());
  boolean fallback=mode!=1&&!driven&&!LampCbor.nativeTemplate(nativeProgram);
  if(fallback&&!allowSolidFallback)throw new IllegalStateException("No readable native animation template. Solid lantern is available; choose Solid in Device lighting.");
  int effect=fallback?1:mode;
  DeviceEffects.Frame initial=driven?DeviceEffects.frame(effect,0,rgb,0):new DeviceEffects.Frame(rgb,1);
  byte[] next=effect==1||driven?RuntimeLightProgram.solid(ThermalPalette.scale(initial.rgb,initial.intensity*Math.max(0,Math.min(255,cap))/255d)):LampCbor.effect(nativeProgram,rgb,effect,cap);
  if(!io.idle())throw new IllegalStateException("Lantern requires an idle device");boolean changed=false;
  try{changed=true;io.program(next);confirm(io,next);
   if(priorBrightness!=null){byte[] full={(byte)255,(byte)255,(byte)255,(byte)255};if(!java.util.Arrays.equals(priorBrightness,full))io.write(LightingPolicy.BRIGHTNESS,full);if(!java.util.Arrays.equals(io.read(LightingPolicy.BRIGHTNESS),full))throw new IllegalStateException("Full-device lighting brightness was not confirmed");}
   if(!io.idle())throw new IllegalStateException("Device activity changed");io.write(DeviceLights.TIME,DeviceLights.seconds(timer));io.write(DeviceLights.COMMAND,new byte[]{1});float remaining=DeviceLights.remaining(io.read(DeviceLights.REMAINING));if(remaining<=0||remaining>timer+10)throw new IllegalStateException("Lantern activation not confirmed");return new Applied(remaining,effect,fallback);
  }catch(Exception e){if(changed&&io.idle())try{io.write(DeviceLights.COMMAND,new byte[]{0});io.program(original);io.write(DeviceLights.TIME,time);if(priorBrightness!=null)io.write(LightingPolicy.BRIGHTNESS,priorBrightness);}catch(Exception ignored){}throw e;}
 }
}
