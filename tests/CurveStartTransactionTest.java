package com.zeus.peakwidget;
public final class CurveStartTransactionTest {
 static int checks;static void ok(boolean b){checks++;if(!b)throw new AssertionError("Curve startup ordering");}
 static class Io implements CurveStartTransaction.Io {int starts,selections,checksMade,cancelAt=99;float live=246,boost,extra;int time=40;boolean reload=true;public boolean ready(){return ++checksMade<cancelAt;}public void select(int slot){selections++;if(reload){live=204.5f;time=30;}}public float target(){return live;}public int duration(){return time;}public float temperatureOverride(){return boost;}public float timeOverride(){return extra;}public void start(){starts++;}}
 public static void main(String[] args)throws Exception{
  Io io=new Io();CurveStartTransaction.start(io,0,204.5f,30);ok(io.starts==1&&io.selections==1&&io.live==204.5f);
  io=new Io();io.reload=false;boolean failed=false;try{CurveStartTransaction.start(io,0,204.5f,30);}catch(IllegalStateException e){failed=true;}ok(failed&&io.starts==0);
  for(int at=1;at<=6;at++){io=new Io();io.cancelAt=at;failed=false;try{CurveStartTransaction.start(io,0,204.5f,30);}catch(IllegalStateException e){failed=true;}ok(failed&&io.starts==0);}
  io=new Io();io.boost=5.6f;failed=false;try{CurveStartTransaction.start(io,0,204.5f,30);}catch(IllegalStateException e){failed=true;}ok(failed&&io.starts==0);
  io=new Io();io.extra=15;failed=false;try{CurveStartTransaction.start(io,0,204.5f,30);}catch(IllegalStateException e){failed=true;}ok(failed&&io.starts==0);
  System.out.println("PASS: "+checks+" selected-profile reload, cancelled-start and stale-override checks");
 }
}
