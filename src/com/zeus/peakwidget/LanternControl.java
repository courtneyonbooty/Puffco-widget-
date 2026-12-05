package com.zeus.peakwidget;
import java.util.Arrays;
/** Structured lantern transaction, independent of heating. */
final class LanternControl {
 interface Io {boolean idle()throws Exception;byte[] readAll(String path)throws Exception;byte[] read(String path)throws Exception;void program(byte[] data)throws Exception;void write(String path,byte[] value)throws Exception;}
 static float apply(Io io,int rgb,int mode,int timer,int cap)throws Exception{
  if(timer<60||timer>3600||(mode!=1&&mode!=5&&mode!=7&&mode!=101&&!DeviceEffects.custom(mode)))throw new IllegalArgumentException("Invalid lantern effect/timer");
  byte[] original=io.readAll(DeviceLights.COLOR),time=io.read(DeviceLights.TIME);if(!DeviceLights.allowed(DeviceLights.TIME,time))throw new IllegalStateException("Unsupported lantern timer");LampCbor.decode(original);
  byte[] next;if(mode==1)next=RuntimeLightProgram.solid(ThermalPalette.scale(rgb,cap/255d));else{byte[] template=LampCbor.nativeTemplate(original)?original:io.readAll(RuntimeLightProgram.PATH);next=LampCbor.effect(template,rgb,DeviceEffects.custom(mode)?1:mode==101?5:mode,cap);}
  if(!io.idle())throw new IllegalStateException("Lantern requires an idle device");boolean changed=false;
  try{changed=true;io.program(next);if(!LampCbor.matches(next,io.readAll(DeviceLights.COLOR)))throw new IllegalStateException("Lantern colour/effect readback mismatch");
   if(!io.idle())throw new IllegalStateException("Device activity changed");io.write(DeviceLights.TIME,DeviceLights.seconds(timer));io.write(DeviceLights.COMMAND,new byte[]{1});float remaining=DeviceLights.remaining(io.read(DeviceLights.REMAINING));if(remaining<=0||remaining>timer+10)throw new IllegalStateException("Lantern activation not confirmed");return remaining;
  }catch(Exception e){if(changed&&io.idle())try{io.write(DeviceLights.COMMAND,new byte[]{0});io.program(original);io.write(DeviceLights.TIME,time);}catch(Exception ignored){}throw e;}
 }
}
