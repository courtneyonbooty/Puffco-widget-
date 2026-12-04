package com.zeus.peakwidget;
public final class RuntimeLightProgramTest {
 public static void main(String[] args){int n=0;for(int color:new int[]{0,0xff0000,0x0044ff,0xffffff}){byte[] b=RuntimeLightProgram.solid(color);if(!RuntimeLightProgram.generated(b)||b[b.length-3]!=(byte)(color>>16)||b[b.length-2]!=(byte)(color>>8)||b[b.length-1]!=(byte)color)throw new AssertionError();n++;b[1]=0;if(RuntimeLightProgram.generated(b))throw new AssertionError();n++;}if(RuntimeLightProgram.generated(new byte[0])||RuntimeLightProgram.structured(new byte[]{1,2,3}))throw new AssertionError();System.out.println("PASS: "+n+" bounded runtime CBOR lighting fixtures");}
}
