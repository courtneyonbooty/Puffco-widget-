package com.zeus.peakwidget;
import java.util.Arrays;
/** Master device LED override. Never changes heat, haptics, profiles or saved effect preferences. */
final class LightingPolicy {
 static final String STEALTH="/u/app/ui/stlm",BRIGHTNESS="/u/app/ui/lbrt";
 interface Io {byte[] read(String path)throws Exception;void write(String path,byte[] value)throws Exception;default boolean active(){return true;}}
 private volatile boolean requested;private volatile int revision;
 LightingPolicy(boolean desired){requested=desired;}
 synchronized void request(boolean desired){requested=desired;revision++;}
 boolean requested(){return requested;}int revision(){return revision;}
 boolean allows(int token){return !requested&&token==revision;}
 static byte[] brightness(byte[] raw){if(raw==null||raw.length!=4)throw new IllegalStateException("Unsupported global LED brightness format");return raw.clone();}
 private boolean active(Io io,int token){return token==revision&&io.active();}
 private boolean write(Io io,int token,String path,byte[] data)throws Exception{
  if(!active(io,token))return false;io.write(path,data);if(!active(io,token))return false;
  byte[] actual=io.read(path);if(!active(io,token))return false;
  if(!Arrays.equals(data,actual))throw new IllegalStateException("Device LED setting was not confirmed");return true;
 }
 void reconcile(Io io,byte[] normal)throws Exception{
  boolean desired=requested;int token=revision;if(!active(io,token))return;
  byte[] flag=io.read(STEALTH);if(!active(io,token))return;
  if(flag==null||flag.length!=1||(flag[0]!=0&&flag[0]!=1))throw new IllegalStateException("Unsupported native Stealth state");
  byte[] current=brightness(io.read(BRIGHTNESS));if(!active(io,token))return;
  float remaining=DeviceLights.remaining(io.read(DeviceLights.REMAINING));if(!active(io,token))return;
  // Preserve the actual value if no per-device backup exists; never invent a restore level.
  byte[] restore=normal==null?current:brightness(normal);
  if(desired&&flag[0]!=1&&!write(io,token,STEALTH,new byte[]{1}))return;
  if(remaining>1){
   if(!active(io,token))return;io.write(DeviceLights.COMMAND,new byte[]{0});if(!active(io,token))return;
   float stopped=DeviceLights.remaining(io.read(DeviceLights.REMAINING));if(!active(io,token))return;
   if(stopped>1)throw new IllegalStateException("Lantern off was not confirmed");
  }
  byte[] target=desired?new byte[4]:restore;
  if(!Arrays.equals(current,target)&&!write(io,token,BRIGHTNESS,target))return;
  if(!desired&&flag[0]!=0)write(io,token,STEALTH,new byte[]{0});
 }
}
