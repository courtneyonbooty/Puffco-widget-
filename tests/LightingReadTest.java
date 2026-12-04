package com.zeus.peakwidget;
import java.util.*;import java.nio.*;
public final class LightingReadTest {
 static int checks;static void ok(boolean b){checks++;if(!b)throw new AssertionError("Read-only lighting transfer");}
 static class Io implements LightingRead.Io{byte[] data=new byte[799];int reads,stopAfter=100;boolean endless,oversize;public boolean idle(){return reads<stopAfter;}public byte[] read(int at,int count){ok(at==reads*64&&count==64);reads++;if(oversize)return new byte[65];return endless?new byte[64]:Arrays.copyOfRange(data,at,Math.min(data.length,at+count));}}
 public static void main(String[] args)throws Exception{
  Io io=new Io();for(int i=0;i<io.data.length;i++)io.data[i]=(byte)i;ok(Arrays.equals(LightingRead.collect(io),io.data));ok(io.reads==13);
  io=new Io();io.stopAfter=2;boolean failed=false;try{LightingRead.collect(io);}catch(IllegalStateException e){failed=true;}ok(failed&&io.reads==2);
  io=new Io();io.oversize=true;failed=false;try{LightingRead.collect(io);}catch(IllegalStateException e){failed=true;}ok(failed);
  io=new Io();io.endless=true;failed=false;try{LightingRead.collect(io);}catch(IllegalStateException e){failed=true;}ok(failed&&io.reads==64);
  ByteBuffer b=ByteBuffer.wrap(Protocol.readAt(LightingRead.PATH,768,64)).order(ByteOrder.LITTLE_ENDIAN);ok(b.getShort()==768&&b.getShort()==64);
  ok(LightingRead.hex(new byte[]{0,(byte)255,16}).equals("00ff10"));
  System.out.println("PASS: "+checks+" bounded program assembly, offset and activity interruption checks");
 }
}
