package com.zeus.peakwidget;
/** Modulates the native lantern brightness field, retaining its working animation engine. */
final class CandleProgram {
 static final class Patch {final int offset;final byte value;Patch(int o,int v){offset=o;value=(byte)v;}}
 private final int offset,cap,min;private int previous=-1;
 CandleProgram(byte[] program){if(!LampCbor.nativeTemplate(program))throw new IllegalArgumentException("Native candle program unavailable");offset=LampCbor.brightnessValue(program);cap=program[offset]&255;min=offset>0&&(program[offset-1]&255)==24?Math.min(24,cap):0;}
 Patch at(long ms){double t=Math.max(0,ms)/1000d;int value=Math.max(min,Math.min(cap,(int)Math.round(cap*(.74+.16*Math.sin(t*3.1)+.08*Math.sin(t*7.7+.4)))));if(value==previous)return null;previous=value;return new Patch(offset,value);}
}
