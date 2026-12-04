package com.zeus.peakwidget;
import java.util.Arrays;
/** Master device LED override. Never changes heat, haptics, profiles or saved effect preferences. */
final class LightingPolicy {
 static final String STEALTH="/u/app/ui/stlm",BRIGHTNESS="/u/app/ui/lbrt";
 interface Io {byte[] read(String path)throws Exception;void write(String path,byte[] value)throws Exception;}
 private volatile boolean requested;private volatile int revision;
 LightingPolicy(boolean desired){requested=desired;}
 synchronized void request(boolean desired){requested=desired;revision++;}
 boolean requested(){return requested;}int revision(){return revision;}
 boolean allows(int token){return !requested&&token==revision;}
 static byte[] brightness(byte[] raw){if(raw==null||raw.length!=4)throw new IllegalStateException("Unsupported global LED brightness format");return raw.clone();}
 static void write(Io io,String path,byte[] data)throws Exception{io.write(path,data);if(!Arrays.equals(data,io.read(path)))throw new IllegalStateException("Device LED setting was not confirmed");}
 void reconcile(Io io,byte[] normal)throws Exception{
  boolean desired=requested;int token=revision;
  byte[] flag=io.read(STEALTH);if(flag.length!=1||(flag[0]!=0&&flag[0]!=1))throw new IllegalStateException("Unsupported native Stealth state");
  byte[] current=brightness(io.read(BRIGHTNESS));
  if(desired){if(flag[0]!=1)write(io,STEALTH,new byte[]{1});if(token!=revision)return;
   io.write(DeviceLights.COMMAND,new byte[]{0});if(DeviceLights.remaining(io.read(DeviceLights.REMAINING))>1)throw new IllegalStateException("Lantern off was not confirmed");
   if(token!=revision)return;if(!Arrays.equals(current,new byte[4]))write(io,BRIGHTNESS,new byte[4]);
  }else{if(normal==null)throw new IllegalStateException("Normal LED brightness is unknown");if(token!=revision)return;
   io.write(DeviceLights.COMMAND,new byte[]{0});if(DeviceLights.remaining(io.read(DeviceLights.REMAINING))>1)throw new IllegalStateException("Lantern off was not confirmed");
   if(token!=revision)return;write(io,BRIGHTNESS,brightness(normal));if(token!=revision)return;if(flag[0]!=0)write(io,STEALTH,new byte[]{0});
  }
 }
}
