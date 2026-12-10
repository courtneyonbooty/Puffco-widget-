package com.zeus.peakwidget;

public final class HapticLevelTest {
 static int checks;
 static void eq(int a,int b){checks++;if(a!=b)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  eq(HapticLevel.resolve(false,-1),HapticLevel.OFF);eq(HapticLevel.resolve(true,-1),HapticLevel.MEDIUM);
  eq(HapticLevel.resolve(true,HapticLevel.LOW),HapticLevel.LOW);eq(HapticLevel.resolve(true,HapticLevel.OFF),HapticLevel.OFF);
  eq(HapticLevel.resolve(false,9),HapticLevel.OFF);eq(HapticLevel.resolve(true,-5),HapticLevel.MEDIUM);
  eq(HapticLevel.amplitude(HapticLevel.OFF),0);eq(HapticLevel.millis(HapticLevel.OFF),0);
  for(int l=HapticLevel.LOW;l<HapticLevel.HIGH;l++){checks++;if(HapticLevel.amplitude(l)>=HapticLevel.amplitude(l+1))throw new AssertionError("amplitude not increasing");checks++;if(HapticLevel.millis(l)>=HapticLevel.millis(l+1))throw new AssertionError("duration not increasing");}
  for(int l=HapticLevel.LOW;l<=HapticLevel.HIGH;l++){checks++;if(HapticLevel.amplitude(l)<1||HapticLevel.amplitude(l)>255)throw new AssertionError("amplitude range");}
  eq(HapticLevel.LABELS.length,4);
  System.out.println("PASS: "+checks+" vibration level migration, ordering and range checks");
 }
}
