package com.zeus.peakwidget;

import java.util.*;

public final class DeviceEffectsTest {
    static String lampName(byte[] data){return (String)((Map<?,?>)LampCbor.decode(data).get("lamp")).get("name");}
    static int checks;
    static void ok(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    @SuppressWarnings("unchecked") public static void main(String[] args)throws Exception{
        ok(DeviceEffects.NAMES.length==12&&DeviceEffects.IDS.length==16,"Twelve new effects alongside the original four");
        ok(Arrays.equals(Arrays.copyOf(DeviceEffects.IDS,4),new int[]{1,5,7,101}),"Saved original selections retain their meaning");
        HashSet<String> timelines=new HashSet<>();
        for(int mode=DeviceEffects.FIRST;mode<=DeviceEffects.MUSIC;mode++){
            Set<String> frames=new HashSet<>();StringBuilder signature=new StringBuilder();
            for(long ms=0;ms<36000;ms+=600){
                DeviceEffects.Frame frame=DeviceEffects.frame(mode,ms,0xffb347,ms%1800/1800d);
                ok(frame.rgb>=0&&frame.rgb<=0xffffff&&Double.isFinite(frame.intensity)&&frame.intensity>=0&&frame.intensity<=1,"Bounded colour and intensity");
                String key=frame.rgb+":"+Math.round(frame.intensity*100);frames.add(key);signature.append(key).append(';');
            }
            ok(frames.size()>=3,"Each effect has a changing timeline: "+mode);ok(timelines.add(signature.toString()),"Effects are not duplicated under different names");
        }
        DeviceEffects.Frame quiet=DeviceEffects.frame(DeviceEffects.MUSIC,0,0,0),loud=DeviceEffects.frame(DeviceEffects.MUSIC,0,0,1);
        ok(quiet.intensity<loud.intensity,"Music brightness responds to the captured playback level");
        for(int id:new int[]{-1,0,102,199,212,Integer.MAX_VALUE}){boolean rejected=false;try{DeviceEffects.frame(id,0,0,0);}catch(IllegalArgumentException expected){rejected=true;}ok(rejected,"Unknown app IDs are rejected");}

        byte[] source=LampCbor.effect(LampCborTest.template(),0xffb347,1,128),changed=source.clone();
        Object metadata=LampCbor.decode(source).get("meta");
        DeviceEffectProgram program=new DeviceEffectProgram(source);
        List<DeviceEffectProgram.Patch> patches=program.frame(new DeviceEffects.Frame(0x35e6ce,.6),128);
        for(DeviceEffectProgram.Patch patch:patches){ok(patch.offset>=0&&patch.offset+patch.bytes.length<=source.length,"Patches stay inside the validated document");System.arraycopy(patch.bytes,0,changed,patch.offset,patch.bytes.length);}
        Map<String,Object> root=LampCbor.decode(changed),lamp=(Map<String,Object>)root.get("lamp"),param=(Map<String,Object>)lamp.get("param");
        ok(metadata.equals(root.get("meta")),"Metadata is retained");ok(param.get("anim").equals(1L),"Only the supported native engine is used");
        ok(param.get("offset").equals(Arrays.asList(123L,456L)),"Unrelated fields and layout are retained");
        byte[] colors=(byte[])param.get("color");for(int i=0;i<colors.length;i+=3)ok((colors[i]&255)==0x35&&(colors[i+1]&255)==0xe6&&(colors[i+2]&255)==0xce,"Correct RGB palette bytes");
        ok(((Long)param.get("bright"))<=128,"Brightness cannot exceed the chosen cap");
        ok(program.frame(new DeviceEffects.Frame(0x35e6ce,.6),128).isEmpty(),"Identical frames are coalesced");
        patches=program.frame(new DeviceEffects.Frame(0x35e6ce,1),16);changed=source.clone();for(DeviceEffectProgram.Patch patch:patches)System.arraycopy(patch.bytes,0,changed,patch.offset,patch.bytes.length);
        param=(Map<String,Object>)((Map<String,Object>)LampCbor.decode(changed).get("lamp")).get("param");ok(((Long)param.get("bright"))<=16,"A lowered brightness limit takes effect");
        final int[] writes={0};boolean interrupted=false;try{DeviceEffectProgram.send(new DeviceEffectProgram.Io(){public boolean allowed(){return writes[0]==0;}public void write(DeviceEffectProgram.Patch patch){writes[0]++;}},Arrays.asList(new DeviceEffectProgram.Patch(1,new byte[]{1}),new DeviceEffectProgram.Patch(2,new byte[]{2})));}catch(IllegalStateException expected){interrupted=true;}
        ok(interrupted&&writes[0]==1,"An interruption prevents all later patches");
        for(byte[] bad:new byte[][]{new byte[0],new byte[]{(byte)0xa0}}){boolean rejected=false;try{new DeviceEffectProgram(bad);}catch(IllegalArgumentException expected){rejected=true;}ok(rejected,"Unsupported documents cannot produce patches");}
        LampCborTest.Io io=new LampCborTest.Io();ok(LanternControl.apply(io,0xabcdef,200,600,128)==600,"Custom app IDs select a supported native transaction");
        param=(Map<String,Object>)((Map<String,Object>)LampCbor.decode(io.light).get("lamp")).get("param");ok(lampName(io.light).equals("solid"),"App IDs use the owner-confirmed Solid engine without native templates");

        AudioEnvelope audio=new AudioEnvelope();short[] samples=new short[2205];ok(audio.accept(samples,samples.length)==0,"Silence is silent");Arrays.fill(samples,(short)16000);double level=0;for(int i=0;i<20;i++)level=audio.accept(samples,samples.length);ok(level>.8&&level<=1,"Playback energy produces a bounded level");Arrays.fill(samples,(short)0);for(int i=0;i<60;i++)level=audio.accept(samples,samples.length);ok(level<.001,"Silence releases the prior peak");ok(audio.accept(samples,-1)==0&&audio.accept(samples,samples.length+1)==0,"Invalid reads cannot reach the lighting engine");
        System.out.println("PASS: "+checks+" device timelines, bounded CBOR patches, preemption and playback-envelope checks");
    }
}
