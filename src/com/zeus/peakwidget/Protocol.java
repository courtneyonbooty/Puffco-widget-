package com.zeus.peakwidget;

import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

/** Lorax short-file protocol. See THIRD_PARTY_NOTICES.txt for sources. */
public final class Protocol {
 public static final String SERVICE="e276967f-ea8a-478a-a92e-d78f5dd15dd5", CMD="60133d5c-5727-4f2c-9697-d842c5292a3c", REPLY="8dc5ec05-8f7d-45ad-99db-3fbde65dbd9c";
 public static final String STATE="/p/app/stat/id", TEMP="/p/app/htr/temp", ELAPSED="/p/app/stat/elap", TOTAL="/p/app/stat/tott", BATTERY="/p/bat/soc", PROFILE="/p/app/hcs", MODE="/p/app/mc";
 public static byte[] packet(int seq,int op,byte[] body) {
  if(seq<1||seq>65535)throw new IllegalArgumentException("Sequence");
  return ByteBuffer.allocate(body.length+3).order(ByteOrder.LITTLE_ENDIAN).putShort((short)seq).put((byte)op).put(body).array();
 }
 public static byte[] read(String path) {return readAt(path,0,64);}
 static byte[] readAt(String path,int offset,int count) {
  if(offset<0||offset>4096||count<1||count>64||offset+count>4096)throw new IllegalArgumentException("Read bounds");
  byte[] p=path.getBytes(StandardCharsets.UTF_8);
  return ByteBuffer.allocate(p.length+4).order(ByteOrder.LITTLE_ENDIAN).putShort((short)offset).putShort((short)count).put(p).array();
 }
 public static byte[] write(String path,byte[] value) {
  // Explicit profile, heat and bounded native lantern commands; no tables or firmware writes.
  boolean mode=MODE.equals(path)&&value.length==1&&(value[0]==7||value[0]==8);
  boolean profile=PROFILE.equals(path)&&value.length==1&&value[0]>=0&&value[0]<4;
  if(!mode&&!profile&&!profileSetting(path,value)&&!DeviceLights.allowed(path,value)&&!SessionWire.allowed(path,value))throw new IllegalArgumentException("Write is not allowed");
  byte[] p=path.getBytes(StandardCharsets.UTF_8);
  return ByteBuffer.allocate(p.length+value.length+4).order(ByteOrder.LITTLE_ENDIAN).putShort((short)0).put((byte)0).put(p).put((byte)0).put(value).array();
 }
 static boolean profileSetting(String path,byte[] value){if(!path.matches("/u/app/hc/[0-3]/(name|temp|time)"))return false;try{if(path.endsWith("/name")){String name=new String(value,StandardCharsets.UTF_8);return value.length>0&&value.length<=31&&name.equals(name(value));}if(path.endsWith("/temp")){float t=temperature(value);return t>=100&&t<=350;}int duration=duration(value);return duration>=1&&duration<=3600;}catch(Exception e){return false;}}
 static byte[] durationLike(byte[] original,int seconds){if(seconds<15||seconds>120)throw new IllegalArgumentException("Duration must be 15–120 seconds");duration(original);ByteBuffer out=ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);float f=ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN).getFloat();return Float.isFinite(f)&&f>=1&&f<=3600?out.putFloat(seconds).array():out.putInt(seconds).array();}
 public static byte[] auth(byte[] seed) throws Exception {
  if(seed.length!=16)throw new IllegalArgumentException("Invalid challenge length");
  byte[] key={(byte)0x64,(byte)0xc6,0x45,0x62,0x56,(byte)0xf2,0x6f,0x5b,0x1c,(byte)0xa1,0x27,0x37,(byte)0xa5,(byte)0xdd,0x71,(byte)0xfb};
  MessageDigest h=MessageDigest.getInstance("SHA-256"); h.update(key);return Arrays.copyOf(h.digest(seed),16);
 }
 public static byte[] reply(byte[] packet,int expected) {
  if(packet.length<3||packet.length>512)throw new IllegalArgumentException("Malformed reply");
  int seq=(packet[0]&255)|((packet[1]&255)<<8);
  if(seq!=expected)throw new IllegalArgumentException("Wrong sequence");
  if(packet[2]!=0)throw new IllegalArgumentException("Device rejected command ("+(packet[2]&255)+")");
  return Arrays.copyOfRange(packet,3,packet.length);
 }
 public static int u8(byte[] data) {if(data.length!=1)throw new IllegalArgumentException("Expected byte");return data[0]&255;}
 public static float f32(byte[] data) {if(data.length!=4)throw new IllegalArgumentException("Expected float");float v=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getFloat();if(!Float.isFinite(v))throw new IllegalArgumentException("Invalid number");return v;}
 public static float temperature(byte[] data) {float v=f32(data);if(v<0||v>450||(v>0&&v<0.01f))throw new IllegalArgumentException("Unsupported temperature encoding");return v;}
 public static int duration(byte[] data) {float v=f32(data);if(v>=1&&v<=3600)return Math.round(v);long n=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt()&0xffffffffL;if(n>=1&&n<=3600)return (int)n;throw new IllegalArgumentException("Unsupported duration");}
 public static float seconds(byte[] data) {float v=f32(data);if(v<0||v>3600||(v>0&&v<0.0001f))throw new IllegalArgumentException("Unsupported time encoding");return v;}
 public static int battery(byte[] data) {
  if(data.length==1){int v=u8(data);if(v<=100)return v;}
  if(data.length==4){long n=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt()&0xffffffffL;if(n<=100)return (int)n;float v=f32(data);if((v==0||v>=0.01f)&&v<=100)return Math.round(v);}
  throw new IllegalArgumentException("Unsupported battery encoding");
 }
 public static String name(byte[] bytes) {String s=new String(bytes,StandardCharsets.UTF_8).replace("\u0000","").replaceAll("[\\p{Cntrl}]","").trim();return s.length()>32?s.substring(0,32):s;}
 public static boolean active(int state){return state==7||state==8||state==9;}
 public static boolean idle(int state){return state==5||state==6;}
 public static String stateName(int state){switch(state){case 3:return "Off";case 4:return "Sleeping";case 5:return "Idle";case 6:return "Profile selected";case 7:return "Heating";case 8:return "Session";case 9:return "Finishing";case 13:return "Pairing";default:return "Device state "+state;}}
 public static String clock(float seconds){int s=Math.max(0,Math.round(seconds));return String.format(java.util.Locale.UK,"%02d:%02d",s/60,s%60);}
 static byte[] restoreDurationLike(byte[] current,int seconds){if(seconds<1||seconds>3600)throw new IllegalArgumentException("Invalid backup duration");duration(current);float f=f32(current);ByteBuffer b=ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);return (f>=1&&f<=3600?b.putFloat(seconds):b.putInt(seconds)).array();}
 private Protocol(){}
}
