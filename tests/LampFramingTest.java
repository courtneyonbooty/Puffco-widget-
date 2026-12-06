package com.zeus.peakwidget;
import java.util.*;

public final class LampFramingTest {
 static int checks;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  byte[] nativeProgram=LampCborTest.template(),solid=RuntimeLightProgram.solid(0x755b3e);
  byte[] attribute=Arrays.copyOf(nativeProgram,nativeProgram.length+13);System.arraycopy(solid,0,attribute,0,solid.length);
  boolean strict=false;try{LampCbor.decode(attribute);}catch(IllegalArgumentException expected){strict=true;}check(strict,"Outgoing documents still reject unframed trailing data");
  check(Arrays.equals(solid,LampCbor.document(attribute)),"A shorter offset-written Solid is framed independently of the backing buffer");
  check(LampCbor.matches(solid,attribute),"The matching active Solid is confirmed despite obsolete trailing bytes");
  check(!LampCbor.matches(RuntimeLightProgram.solid(0x123456),attribute),"Framing does not accept a wrong active colour");
  check(LampCbor.mismatch(RuntimeLightProgram.solid(0x123456),attribute).contains("#123456"),"A real mismatch identifies requested and returned colour");
  byte[] breathing=LampCbor.effect(nativeProgram,0xffb347,5,128),extra=Arrays.copyOf(breathing,breathing.length+64);Arrays.fill(extra,breathing.length,extra.length,(byte)255);check(LampCbor.matches(breathing,extra),"A native animation is also compared as one complete CBOR map");
  byte[] cut=Arrays.copyOf(solid,solid.length-1);check(!LampCbor.matches(solid,cut),"Incomplete CBOR never confirms lighting");
  byte[] wrongEngine=LampCbor.effect(nativeProgram,0x755b3e,1,255);check(LampCbor.mismatch(solid,wrongEngine).contains("engine"),"Engine disagreement remains a visible failure");
  LanternReadbackTest.Io io=new LanternReadbackTest.Io(){@Override public void program(byte[] next){programs++;int length=Math.max(current.length,next.length);byte[] backing=Arrays.copyOf(current,length);System.arraycopy(next,0,backing,0,next.length);current=backing;}};
  // Start with a long native attribute, as on the reported modern firmware.
  io.current=nativeProgram.clone();check(LanternControl.apply(io,0xffb67b,1,300,128)>0,"The actual offset-write backing-buffer transaction now confirms Solid");check(io.programs==1&&io.remaining==300,"Framing recovery activates once without duplicate program writes");
  System.out.println("PASS: "+checks+" shorter-program framing, strict output, malformed/wrong-colour rejection and diagnostic checks");
 }
}
