package com.zeus.peakwidget;

import java.util.*;

/** Patches only validated RGB bytes and brightness in the captured native lantern document. */
final class DeviceEffectProgram {
    static final class Patch {
        final int offset; final byte[] bytes;
        Patch(int offset,byte[] bytes){this.offset=offset;this.bytes=bytes.clone();}
    }
    interface Io { boolean allowed() throws Exception; void write(Patch patch) throws Exception; }
    private final int rgbOffset,rgbLength,brightOffset,cap,min;
    private final boolean solid;
    private int priorRgb=-1,priorBrightness=-1;
    DeviceEffectProgram(byte[] program){
        solid=LampCbor.solidTemplate(program);
        if(solid){rgbOffset=0;rgbLength=0;brightOffset=-1;cap=255;min=0;return;}
        if(!LampCbor.nativeTemplate(program))throw new IllegalArgumentException("This firmware does not expose a supported native lantern template");
        int[] color=LampCbor.colorValue(program);rgbOffset=color[0];rgbLength=color[1];brightOffset=LampCbor.brightnessValue(program);
        cap=program[brightOffset]&255;min=brightOffset>0&&(program[brightOffset-1]&255)==24?Math.min(24,cap):0;
    }
    List<Patch> frame(DeviceEffects.Frame frame,int limit){
        int bound=Math.min(cap,Math.max(0,Math.min(255,limit)));
        int brightness=Math.min(bound,Math.max(Math.min(min,bound),(int)Math.round(bound*frame.intensity)));
        ArrayList<Patch> out=new ArrayList<>();
        if(solid){int rgb=ThermalPalette.scale(frame.rgb,bound/255d*frame.intensity);if(rgb!=priorRgb){out.add(new Patch(0,RuntimeLightProgram.solid(rgb)));priorRgb=rgb;}return out;}
        if(frame.rgb!=priorRgb){byte[] colors=new byte[rgbLength];for(int i=0;i<colors.length;i+=3){colors[i]=(byte)(frame.rgb>>16);colors[i+1]=(byte)(frame.rgb>>8);colors[i+2]=(byte)frame.rgb;}out.add(new Patch(rgbOffset,colors));priorRgb=frame.rgb;}
        if(brightness!=priorBrightness){out.add(new Patch(brightOffset,new byte[]{(byte)brightness}));priorBrightness=brightness;}
        return out;
    }
    static void send(Io io,List<Patch> patches)throws Exception{for(Patch patch:patches){if(!io.allowed())throw new IllegalStateException("Lighting interrupted");io.write(patch);}}
}
