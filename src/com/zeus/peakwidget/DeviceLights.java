package com.zeus.peakwidget;
import java.nio.*;import java.util.Arrays;
/** Native single-colour lantern commands only. No heat/profile/table writes. */
final class DeviceLights {
 static final String COLOR="/p/app/ltrn/colr",COMMAND="/p/app/ltrn/cmd",TIME="/p/app/ltrn/time",REMAINING="/p/app/ltrn/remt";
 static byte[] color(int rgb,int mode){if(mode!=1&&mode!=5&&mode!=7)throw new IllegalArgumentException("Unsupported light effect");return new byte[]{(byte)(rgb>>16),(byte)(rgb>>8),(byte)rgb,0,(byte)mode,0,0,0};}
 static boolean supported(byte[] b){return b!=null&&b.length==8&&b[3]==0&&(b[4]==0||b[4]==1||b[4]==5||b[4]==6||b[4]==7||b[4]==21)&&b[5]==0&&b[6]==0&&b[7]==0;}
 static boolean allowed(String path,byte[] b){if(COMMAND.equals(path))return b.length==1&&(b[0]==0||b[0]==1);if(COLOR.equals(path))return supported(b);if(TIME.equals(path)){try{float f=Protocol.f32(b);return f>=0&&f<=7200;}catch(Exception e){return false;}}return false;}
 static byte[] seconds(float n){return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(n).array();}
 interface Io {byte[] read(String path)throws Exception;void write(String path,byte[] value)throws Exception;boolean mayWrite()throws Exception;}
 private static void write(Io io,String path,byte[] value,boolean readback)throws Exception{if(!io.mayWrite())throw new IllegalStateException("Lighting interrupted by device activity");io.write(path,value);if(readback&&!Arrays.equals(value,io.read(path)))throw new IllegalStateException("Light setting was not confirmed");}
 static float remaining(byte[] value){float f=Protocol.f32(value);if(!Float.isFinite(f)||f<0||f>7200)throw new IllegalArgumentException("Unsupported timer");return f;}
 static float apply(Io io,int rgb,int mode)throws Exception{return apply(io,rgb,mode,600);}
 static float apply(Io io,int rgb,int mode,int timer)throws Exception {
 if(timer<60||timer>3600)throw new IllegalArgumentException("Timer must be 1–60 minutes");
  byte[] changed=color(rgb,mode),originalColor=io.read(COLOR),originalTime=io.read(TIME);
  if(!supported(originalColor)||!allowed(TIME,originalTime))throw new IllegalStateException("This device lighting format is unsupported. Use Puffco Connect for this effect.");
  boolean attempted=false;try{if(!io.mayWrite())throw new IllegalStateException("Device must be idle");attempted=true;write(io,COLOR,changed,true);write(io,COMMAND,new byte[]{1},false);write(io,TIME,seconds(timer),true);float remaining=remaining(io.read(REMAINING));if(remaining<=0||remaining>timer+10)throw new IllegalStateException("Device did not confirm lantern activation");return remaining;
  }catch(Exception failure){boolean restored=!attempted;if(attempted)try{write(io,COMMAND,new byte[]{0},false);write(io,TIME,originalTime,true);write(io,COLOR,originalColor,true);write(io,COMMAND,new byte[]{0},false);if(remaining(io.read(REMAINING))>1)throw new IllegalStateException("Lantern still active");restored=true;}catch(Exception ignored){}throw new IllegalStateException(!attempted?"Lighting cancelled before changes":restored?"Lighting failed; lantern stopped and previous settings restored":"Lighting not confirmed. Check the device; lights may still be on.",failure);}
 }
 static void off(Io io)throws Exception{write(io,COMMAND,new byte[]{0},false);if(remaining(io.read(REMAINING))>1)throw new IllegalStateException("Light off was not confirmed by the device");}
 private DeviceLights(){}
}
