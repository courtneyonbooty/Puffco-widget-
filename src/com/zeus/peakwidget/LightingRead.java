package com.zeus.peakwidget;
import java.io.ByteArrayOutputStream;
/** Bounded read-only program assembly. No write method exists in this interface. */
final class LightingRead {
 static final String PATH="/p/app/thc/colr";
 interface Io {boolean idle()throws Exception;byte[] read(int offset,int count)throws Exception;}
 static byte[] collect(Io io)throws Exception {
  ByteArrayOutputStream all=new ByteArrayOutputStream();
  while(all.size()<4096){
   if(!io.idle())throw new IllegalStateException("Lighting read cancelled by device activity");
   byte[] part=io.read(all.size(),64);
   if(part==null||part.length>64)throw new IllegalStateException("Invalid lighting response");
   all.write(part);
   if(part.length<64){if(!io.idle())throw new IllegalStateException("Device activity changed during read");return all.toByteArray();}
  }
  throw new IllegalStateException("Lighting program exceeds diagnostic limit");
 }
 static String hex(byte[] bytes){StringBuilder out=new StringBuilder(bytes.length*2);for(byte b:bytes)out.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return out.toString();}
 private LightingRead(){}
}
