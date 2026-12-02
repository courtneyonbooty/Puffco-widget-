package com.zeus.peakwidget;
public class SessionGateTest {
 static int count;
 static void check(boolean value,String label){count++;if(!value)throw new AssertionError(label);}
 public static void main(String[] args){
  check(SessionGate.canStart(true,false,500,5,1,1,true),"fresh idle selection allowed");
  check(SessionGate.canStart(true,false,500,6,1,1,true),"fresh profile selection allowed");
  check(!SessionGate.canStart(false,false,500,5,1,1,true),"disconnected cannot start");
  check(!SessionGate.canStart(true,true,500,5,1,1,true),"in-flight operation cannot start");
  check(!SessionGate.canStart(true,false,8000,5,1,1,true),"stale readings cannot start");
  check(!SessionGate.canStart(true,false,-1,5,1,1,true),"invalid time base cannot start");
  check(!SessionGate.canStart(true,false,500,5,1,2,true),"changed profile cannot start");
  check(!SessionGate.canStart(true,false,500,5,1,1,false),"unvalidated profile cannot start");
  check(!SessionGate.canStart(true,false,500,5,-1,-1,true),"unknown slot cannot start");
  check(!SessionGate.canStart(true,false,500,5,4,4,true),"unsupported slot cannot start");
  for(int state:new int[]{-1,0,1,2,3,4,7,8,9,10,11,12,13,255})check(!SessionGate.canStart(true,false,500,state,1,1,true),"non-idle state blocked: "+state);
  System.out.println("PASS: "+count+" session safety gate checks");
 }
}
