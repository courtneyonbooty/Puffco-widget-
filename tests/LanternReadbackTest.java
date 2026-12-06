package com.zeus.peakwidget;
import java.util.*;

public final class LanternReadbackTest {
 static int checks;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static final class Io implements LanternControl.Io {
  final byte[] original=LampCborTest.template();byte[] current=original.clone(),time=DeviceLights.seconds(300);int programs,stale,reads,pauses;boolean active,wrong,stopOnPause;float remaining;final List<Integer> commands=new ArrayList<>();
  public boolean idle(){return !active;}
  public byte[] readAll(String path){check(DeviceLights.COLOR.equals(path),"Only lantern is read after available native source");reads++;if(programs==1){if(stale-->0)return original.clone();if(wrong)return LampCbor.effect(current,0xabcdef,5,128);}return current.clone();}
  public byte[] read(String path){return DeviceLights.TIME.equals(path)?time.clone():DeviceLights.seconds(remaining);}
  public void program(byte[] value){programs++;current=value.clone();}
  public void write(String path,byte[] value){if(DeviceLights.TIME.equals(path))time=value.clone();else if(DeviceLights.COMMAND.equals(path)){commands.add((int)value[0]);remaining=value[0]==1?Protocol.f32(time):0;}else throw new AssertionError("Unexpected write");}
  public void settle(long millis){check(millis>=80&&millis<=320,"Retry delay remains bounded");pauses++;if(stopOnPause)active=true;}
 }
 @SuppressWarnings("unchecked") static Map<String,Object> params(Map<String,Object> doc){return (Map<String,Object>)((Map<String,Object>)doc.get("lamp")).get("param");}
 public static void main(String[] args)throws Exception{
  for(int stale=0;stale<=3;stale++){Io io=new Io();io.stale=stale;LanternControl.apply(io,0xffb347,5,300,128);check(io.programs==1,"Settling retries never resend lighting writes");check(io.pauses==stale&&io.reads==stale+2,"Only necessary bounded confirmation reads occur");check(io.commands.equals(Arrays.asList(1))&&io.remaining==300,"Activation follows successful colour/effect confirmation");}
  for(int cap:new int[]{0,128,255}){Io solid=new Io();LanternControl.Applied applied=LanternControl.apply(solid,0xffb347,1,300,cap,false);check(applied.effect==1&&!applied.fallback,"Explicit Solid remains the requested mode");check(Arrays.equals(solid.current,RuntimeLightProgram.solid(ThermalPalette.scale(0xffb347,cap/255d))),"Solid does not borrow a pikaled2 animation opcode");check(solid.programs==1&&solid.commands.equals(Arrays.asList(1)),"Dedicated Solid is confirmed before one activation");}
  Io io=new Io();io.wrong=true;boolean failed=false;try{LanternControl.apply(io,0xffb347,5,300,128);}catch(IllegalStateException expected){failed=expected.getMessage().contains("readback mismatch");}check(failed&&io.pauses==3&&io.reads==5,"Persistent mismatch is rejected after bounded reads");check(!io.commands.contains(1)&&Arrays.equals(io.current,io.original),"Wrong colour never activates and rolls back");
  io=new Io();io.stale=1;io.stopOnPause=true;failed=false;try{LanternControl.apply(io,0xffb347,5,300,128);}catch(IllegalStateException expected){failed=expected.getMessage().contains("interrupted");}check(failed&&io.programs==1&&io.commands.isEmpty(),"End/activity preempts settling and suppresses stale rollback writes");
  byte[] expected=LampCbor.effect(LampCborTest.template(),0xffb347,5,128);Map<String,Object> normalized=LampCbor.decode(expected);Map<String,Object> p=params(normalized);p.put("color",new byte[]{(byte)255,(byte)179,71});p.put("colorLen",1L);check(LampCbor.matches(expected,LampCbor.encode(normalized)),"An equivalent compact uniform RGB palette is accepted");
  p.put("color",new byte[]{(byte)255,(byte)179,71,1,2,3});check(LampCbor.matches(expected,LampCbor.encode(normalized)),"Unused backing colours outside colorLen do not cause a false mismatch");
  p.put("colorLen",2L);check(!LampCbor.matches(expected,LampCbor.encode(normalized)),"An active wrong colour is still rejected");
  p.put("colorLen",1L);p.put("anim",7L);check(!LampCbor.matches(expected,LampCbor.encode(normalized)),"A genuinely different effect is rejected");p.put("anim",5L);p.put("bright",129L);check(!LampCbor.matches(expected,LampCbor.encode(normalized)),"A different brightness cap is rejected");p.put("bright",128d);check(LampCbor.matches(expected,LampCbor.encode(normalized)),"Equivalent CBOR numeric encodings preserve the same value");p.put("colorLen",3L);check(!LampCbor.matches(expected,LampCbor.encode(normalized)),"Out-of-bounds palette counts are rejected");
  System.out.println("PASS: "+checks+" bounded Lantern readback, real mismatch, preemption and effective-palette checks");
 }
}
