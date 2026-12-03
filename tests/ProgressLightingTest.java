package com.zeus.peakwidget;
import java.nio.*;
public final class ProgressLightingTest {
 static int checks;static void ok(boolean value){checks++;if(!value)throw new AssertionError("Check "+checks);}static byte[] f(float x){return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(x).array();}static byte[] i(int x){return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(x).array();}
 public static void main(String[] args){ok(ProgressModel.fraction(7,150,50,250,40,45)==.5f);ok(ProgressModel.fraction(7,250,250,250,0,45)==0);ok(ProgressModel.fraction(7,100,Float.NaN,250,0,45)==0);ok(ProgressModel.fraction(5,200,50,250,0,45)==0);ok(ProgressModel.fraction(8,250,50,250,15,60)==.75f);ok(ProgressModel.fraction(8,250,50,250,Float.NaN,60)==0);ok(ProgressModel.fraction(7,400,50,250,0,45)==1);
 byte[] rgb={12,34,56,0,5,0,0,0};ok(LightCodec.rgb(rgb)==0xff0c2238);ok(LightCodec.description(rgb).equals("Breathing"));rgb[3]=1;ok(LightCodec.rgb(rgb)==0);ok(LightCodec.description(rgb).contains("table"));ok(LightCodec.rgb(new byte[]{1,2,3})==0);
 ok(java.util.Arrays.equals(Protocol.durationLike(f(30),45),f(45)));ok(java.util.Arrays.equals(Protocol.durationLike(i(30),45),i(45)));
 for(int background:new int[]{0xff151515,0xfff4f3ef,0xff222222,0xffffffff})for(int accent:new int[]{0xff0000ff,0xffff0000,0xff00ff00,0xff800080,0xffffff00,0xffffffff,0xff050505,0xff20bdd1})ok(ColorMath.contrast(ColorMath.readable(accent,background),background)>=3);
 ok(Protocol.profileSetting("/u/app/hc/3/temp",f(246)));ok(!Protocol.profileSetting("/u/app/hc/4/temp",f(246)));ok(!Protocol.profileSetting("/u/app/hc/0/colr",rgb));ok(!Protocol.profileSetting("/u/app/hc/0/temp",f(Float.NaN)));ok(!Protocol.profileSetting("/u/app/hc/0/name",new byte[]{65,0}));
 System.out.println("PASS: "+checks+" measured progress, light metadata, encoding and accent-contrast checks");}
}
