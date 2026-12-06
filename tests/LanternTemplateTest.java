package com.zeus.peakwidget;
import java.util.*;
public final class LanternTemplateTest {
 static int checks;static void ok(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static final class Io implements LanternControl.Io {
  final Map<String,byte[]> programs=new HashMap<>();final ArrayList<String> reads=new ArrayList<>(),writes=new ArrayList<>();final LanternTemplateCache cache=new LanternTemplateCache();int selected,generation=1,programWrites;float remaining;byte[] time=DeviceLights.seconds(600);boolean idle=true;
  Io(){programs.put(DeviceLights.COLOR,RuntimeLightProgram.solid(0xabcdef));programs.put(RuntimeLightProgram.PATH,RuntimeLightProgram.solid(0xabcdef));for(int n=0;n<4;n++)programs.put("/u/app/hc/"+n+"/colr",RuntimeLightProgram.solid(0xabcdef));}
  public boolean idle(){return idle;}public int selected(){return selected;}public byte[] cachedTemplate(){return cache.at(generation);}public void rememberTemplate(byte[] value){cache.put(generation,value);}
  public byte[] readAll(String path){reads.add(path);byte[] value=programs.get(path);if(value==null)throw new IllegalArgumentException("Unexpected read");return value.clone();}
  public byte[] read(String path){return path.equals(DeviceLights.TIME)?time.clone():DeviceLights.seconds(remaining);}
  public void program(byte[] value){programWrites++;programs.put(DeviceLights.COLOR,value.clone());}
  public void write(String path,byte[] value){ok(path.equals(DeviceLights.TIME)||path.equals(DeviceLights.COMMAND),"Only lantern timer and command are writable");writes.add(path);if(path.equals(DeviceLights.TIME))time=value.clone();else remaining=value[0]==1?Protocol.f32(time):0;}
 }
 @SuppressWarnings("unchecked") public static void main(String[] args)throws Exception{
  for(int selected=0;selected<4;selected++)for(int source=0;source<4;source++){
   Io io=new Io();io.selected=selected;io.programs.put("/u/app/hc/"+source+"/colr",LampCborTest.template());
   LanternControl.Applied result=LanternControl.apply(io,0xffb347,101,600,128,true);ok(result.effect==101&&!result.fallback&&result.remaining==600,"Find a native template in any saved profile");ok(io.reads.contains("/u/app/hc/"+source+"/colr"),"Native source actually read");ok(io.programWrites==1,"Only the transient lantern program is written");
   Map<String,Object> root=LampCbor.decode(io.programs.get(DeviceLights.COLOR)),param=(Map<String,Object>)((Map<String,Object>)root.get("lamp")).get("param");ok(param.get("anim").equals(5L),"Candle keeps the supported Breathing engine");ok(root.get("meta").equals(LampCbor.decode(LampCborTest.template()).get("meta")),"Captured metadata retained");
  }
  Io io=new Io();LanternControl.Applied result=LanternControl.apply(io,0x112233,101,300,128,true);ok(result.effect==1&&result.fallback&&io.remaining==300,"Quick lantern falls back honestly to Solid");ok(RuntimeLightProgram.generated(io.programs.get(DeviceLights.COLOR)),"Fallback uses the existing supported Solid document");ok(io.reads.contains("/u/app/hc/3/colr"),"All profiles checked before fallback");
  io=new Io();boolean rejected=false;try{LanternControl.apply(io,0x112233,101,300,128,false);}catch(IllegalStateException expected){rejected=expected.getMessage().contains("Solid lantern is available");}ok(rejected&&io.programWrites==0&&io.writes.isEmpty(),"Explicit animation selection does not silently change or write");
  io=new Io();byte[] original=LampCborTest.template();io.programs.put(DeviceLights.COLOR,original);result=LanternControl.apply(io,0x112233,1,300,128,false);ok(RuntimeLightProgram.generated(io.programs.get(DeviceLights.COLOR)),"Explicit Solid uses the dedicated supported solid-colour program");ok(io.cache.at(1)!=null,"Original native template is retained in the connection cache before changing Solid");ok(Arrays.equals(io.programs.get(DeviceLights.COLOR),RuntimeLightProgram.solid(ThermalPalette.scale(0x112233,128/255d))),"Dedicated Solid retains the selected brightness cap");
  io.programs.put(DeviceLights.COLOR,RuntimeLightProgram.solid(0xabcdef));io.reads.clear();LanternControl.apply(io,0x445566,7,300,128,false);ok(io.reads.size()==2&&io.reads.get(0).equals(DeviceLights.COLOR),"Same-connection cache avoids unnecessary profile reads");
  io.generation++;io.programs.put(DeviceLights.COLOR,RuntimeLightProgram.solid(0xabcdef));io.programWrites=0;rejected=false;try{LanternControl.apply(io,0x445566,7,300,128,false);}catch(IllegalStateException expected){rejected=true;}ok(rejected&&io.programWrites==0,"A reconnect or another device cannot reuse the old template");
  LanternTemplateCache cache=new LanternTemplateCache();cache.put(1,original);byte[] copy=cache.at(1);copy[0]=0;ok(LampCbor.nativeTemplate(cache.at(1)),"Returned cache values are isolated copies");ok(cache.at(2)==null,"Different connection generation rejected");cache.put(2,RuntimeLightProgram.solid(0));ok(cache.at(2)==null,"Unsupported programs cannot populate the native cache");
  io=new Io();io.idle=false;rejected=false;try{LanternControl.apply(io,0,101,300,128,true);}catch(IllegalStateException expected){rejected=true;}ok(rejected&&io.programWrites==0&&io.writes.isEmpty(),"Busy/active device never falls back into writes");
  System.out.println("PASS: "+checks+" missing-template recovery, four-profile search, Solid fallback and connection-scoped cache checks");
 }
}
