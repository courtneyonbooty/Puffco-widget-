package com.zeus.peakwidget;

public final class StartArmTest {
 static int checks;
 static void is(boolean actual,boolean expected,String what){checks++;if(actual!=expected)throw new AssertionError(what);}
 public static void main(String[] args){
  long t=10_000;long until=StartArm.until(t);
  is(StartArm.active(t,0),false,"never armed");
  is(StartArm.active(t,until),true,"just armed");
  is(StartArm.active(t+2999,until),true,"inside window");
  is(StartArm.active(t+3000,until),false,"expired at window end");
  is(StartArm.active(t+60_000,until),false,"long after");
  is(StartArm.active(t,t+StartArm.WINDOW_MS+1),false,"implausible future deadline is rejected");
  is(StartArm.active(t,-1),false,"negative deadline");
  StartArm arms=new StartArm();
  is(arms.tap(1,"device/profile0",t),false,"first tap only arms");
  is(arms.tap(2,"device/profile0",t+50),false,"another widget has its own first tap");
  is(arms.tap(1,"device/profile0",t+80),true,"fast second tap works before a UI refresh");
  is(arms.active(1,"device/profile0",t+90),false,"successful second tap consumes the arm");
  is(arms.tap(2,"device/profile1",t+100),false,"selection change requires a new first tap");
  is(arms.tap(2,"other-device/profile1",t+110),false,"device change cannot reuse an arm");
  is(arms.tap(2,"other-device/profile1",t+4000),false,"expired arm cannot start");
  arms.clear();is(arms.active(2,"other-device/profile1",t+4010),false,"clearing removes all arms");
  System.out.println("PASS: "+checks+" widget two-tap Start window checks");
 }
}
