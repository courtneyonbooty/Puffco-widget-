package com.zeus.peakwidget;
import java.util.*;

/** New effects use the confirmed Solid schema; malformed readback still cannot activate. */
public final class LanternAnimationTest {
    static int checks;static void ok(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static final class Io implements LanternControl.Io {
        byte[] program=RuntimeLightProgram.solid(0x123456),original=program.clone(),brightness={0,23,0,12},prior=brightness.clone(),time=DeviceLights.seconds(300);
        int sourceReads,activations;boolean failBrightness;float remaining;
        public boolean idle(){return true;}public boolean fullLights(){return true;}
        public byte[] readAll(String path){if(!path.equals(DeviceLights.COLOR)){sourceReads++;throw new AssertionError("App effect must not require native template");}return program.clone();}
        public byte[] read(String path){if(path.equals(LightingPolicy.BRIGHTNESS))return brightness.clone();return path.equals(DeviceLights.TIME)?time.clone():DeviceLights.seconds(remaining);}
        public void program(byte[] value){program=value.clone();}
        public void write(String path,byte[] value){if(path.equals(LightingPolicy.BRIGHTNESS)){if(failBrightness&&value[0]==(byte)255)return;brightness=value.clone();}else if(path.equals(DeviceLights.TIME))time=value.clone();else if(path.equals(DeviceLights.COMMAND)){if(value[0]==1){activations++;remaining=Protocol.f32(time);}else remaining=0;}else throw new AssertionError(path);}
    }
    @SuppressWarnings("unchecked") public static void main(String[] args)throws Exception{
        for(int mode:new int[]{101,200,201,202,203,204,205,206,207,208,209,210,211}){
            Io io=new Io();LanternControl.Applied applied=LanternControl.apply(io,0xffb347,mode,300,128,false);
            ok(applied.effect==mode&&!applied.fallback&&io.sourceReads==0,"Custom mode uses Solid without fallback or template reads");
            ok(LampCbor.solidTemplate(io.program)&&io.activations==1,"Requested effect activates after Solid confirmation");
            ok(Arrays.equals(io.brightness,new byte[]{-1,-1,-1,-1}),"All four physical regions are enabled");
            DeviceEffectProgram engine=new DeviceEffectProgram(io.program);Set<String> frames=new HashSet<>();
            for(long t=0;t<10000;t+=250){DeviceEffects.Frame frame=DeviceEffects.frame(mode,t,0xffb347,t%1800/1800d);for(DeviceEffectProgram.Patch patch:engine.frame(frame,128)){
                ok(patch.offset==0&&patch.bytes.length<=64,"Each update is one complete bounded program");
                Map<String,Object> lamp=(Map<String,Object>)LampCbor.decode(patch.bytes).get("lamp"),param=(Map<String,Object>)lamp.get("param");byte[] rgb=(byte[])param.get("color");
                ok(lamp.get("name").equals("solid")&&rgb.length==3,"No app effect IDs or firmware offsets are guessed");for(byte value:rgb)ok((value&255)<=128,"Every channel respects the cap");frames.add(Arrays.toString(rgb));
            }}ok(frames.size()>=3,"Applied timeline has visible changing frames: "+mode);
            ok(engine.frame(new DeviceEffects.Frame(0xffffff,1),0).get(0).bytes[RuntimeLightProgram.solid(0).length-1]==0,"Zero cap outputs black");
        }
        Io io=new Io();io.failBrightness=true;boolean failed=false;try{LanternControl.apply(io,0xffb347,206,300,128,false);}catch(IllegalStateException e){failed=e.getMessage().contains("brightness");}ok(failed&&io.activations==0,"Unconfirmed full-device brightness never activates");ok(Arrays.equals(io.program,io.original)&&Arrays.equals(io.brightness,io.prior),"Failure restores program and all four original brightness values");
        Map<String,Object> root=LampCbor.decode(LampCborTest.template());Map<String,Object> lamp=(Map<String,Object>)root.get("lamp"),param=(Map<String,Object>)lamp.get("param");param.put("speedDi0",4L);byte[] encoded=LampCbor.encode(root);int marker=0;byte[] needle="speedDi0".getBytes("UTF-8");outer:for(int i=0;i<encoded.length-needle.length;i++){for(int j=0;j<needle.length;j++)if(encoded[i+j]!=needle[j])continue outer;marker=i+needle.length;break;}ok(marker>0,"Half-float fixture finds its metadata field");byte[] half=new byte[encoded.length+2];System.arraycopy(encoded,0,half,0,marker);half[marker]=(byte)0xf9;half[marker+1]=0x44;half[marker+2]=0;System.arraycopy(encoded,marker+1,half,marker+3,encoded.length-marker-1);
        ok(LampCbor.nativeTemplate(half),"Firmware binary16 metadata no longer prevents animation decoding");ok(LampCbor.matches(encoded,half),"Equivalent half-float metadata retains effective colour checks");
        byte[] circling=LampCbor.effect(half,0x69abdc,7,128);param=(Map<String,Object>)((Map<String,Object>)LampCbor.decode(circling).get("lamp")).get("param");byte[] colors=(byte[])param.get("color");ok(colors.length==96&&param.get("colorLen").equals(32L),"Circling uses the documented 32-colour palette count");ok(!Arrays.equals(Arrays.copyOfRange(colors,0,3),Arrays.copyOfRange(colors,48,51)),"Circling has a bright head and dim tail rather than a uniform static palette");
        String mismatch=LampCbor.mismatch(encoded,new byte[]{(byte)0xa1,0x64});ok(mismatch!=null&&(mismatch.contains("Truncated")||mismatch.contains("bounds")),"Decode failures identify the actual parser reason");
        System.out.println("PASS: "+checks+" Solid-based animation, four-region brightness, rollback, half-float and circling checks");
    }
}
