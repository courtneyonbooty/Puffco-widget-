package com.zeus.peakwidget;
public final class CurveTest {
 static int checks;static void ok(boolean value){checks++;if(!value)throw new AssertionError("Curve check "+checks);}static void bad(Runnable r){boolean failed=false;try{r.run();}catch(IllegalArgumentException e){failed=true;}ok(failed);}
 static final class Io implements CurveRunner.Io{int writes,ends;float target=260;float bowl=Float.NaN;public float measured(){return bowl;}boolean cancel,reject,freeze,confirmStop=true;public boolean cancelled(){return cancel;}public boolean stopped(){return ends>0&&confirmStop;}public float setTarget(float value){writes++;if(!freeze)target=value;return reject?Float.NaN:value;}public void end(){ends++;}}
 public static void main(String[] args)throws Exception{
 for(HeatCurve c:HeatCurve.presets()){c.validate();for(float t=0;t<=c.duration();t+=.1f){float value=c.at(t);ok(value>=HeatCurve.MIN&&value<=HeatCurve.MAX);}for(int i=0;i<c.time.length;i++)ok(c.at(c.time[i])==c.temp[i]);}
 HeatCurve c=new HeatCurve();c.time=new float[]{0,18,60};c.temp=new float[]{260,245,230};ok(Math.abs(c.at(9)-252.5f)<.001f);c.mode="Hold";ok(c.at(17)==260&&c.at(18)==245);c.mode="Linear";HeatCurve copy=c.copy();copy.temp[0]=240;ok(c.temp[0]==260);HeatCurve draft=c.copy();draft.name="";bad(draft::validate);ok(draft.at(18)==245);
 for(int which=0;which<5;which++){HeatCurve invalid=c.copy();if(which==0)invalid.time[1]=0;if(which==1)invalid.temp[0]=Float.NaN;if(which==2)invalid.time[2]=121;if(which==3)invalid.temp[0]=350;if(which==4)invalid.time[0]=1;bad(invalid::validate);}
 Io io=new Io();CurveRunner r=new CurveRunner(c,0,0);r.tick(700,7,0,0,true,260,io);ok(io.writes==0);r.tick(1400,8,0,0,true,260,io);ok(io.writes==1);r.tick(2100,8,0,.7f,true,io.target,io);ok(io.writes==1);r.tick(3500,8,0,2.1f,true,io.target,io);ok(io.writes==2);
 io=new Io();r=new CurveRunner(c,0,0);r.tick(700,8,1,0,true,260,io);ok(io.ends==1&&io.writes==0);
 io=new Io();r=new CurveRunner(c,0,0);r.tick(700,8,0,0,false,260,io);ok(io.ends==1&&io.writes==0);
 io=new Io();r=new CurveRunner(c,0,0);r.tick(6000,8,0,0,true,260,io);ok(io.ends==1&&io.writes==0);
 io=new Io();r=new CurveRunner(c,0,0);io.cancel=true;r.tick(700,8,0,0,true,260,io);ok(io.writes==0&&!r.active);
 io=new Io();io.reject=true;r=new CurveRunner(c,0,0);try{r.tick(700,8,0,0,true,260,io);}catch(Exception expected){}ok(io.ends==1&&!r.active);
 io=new Io();r=new CurveRunner(c,0,0);r.tick(700,8,0,Float.NaN,true,260,io);ok(io.ends==1&&io.writes==0);
 io=new Io();r=new CurveRunner(c,0,0);for(int i=1;i<100&&r.active;i++)r.tick(i*700,8,0,(i-1)*.7f,true,io.target,io);ok(!r.active&&io.ends==1&&r.status.startsWith("Completed"));
 io=new Io();r=new CurveRunner(c,0,0);r.tick(700,8,0,0,true,260,io);r.tick(1400,8,0,.7f,true,200,io);r.tick(3500,8,0,2.8f,true,200,io);r.tick(4200,8,0,3.5f,true,200,io);ok(!r.active&&io.ends==1&&io.writes==1);
 ok(SessionWire.allowed(SessionWire.TARGET,DeviceLights.seconds(246)));ok(!SessionWire.allowed(SessionWire.TARGET,DeviceLights.seconds(350)));ok(!SessionWire.allowed(SessionWire.TARGET,DeviceLights.seconds(Float.NaN)));ok(!SessionWire.allowed(SessionWire.HEATER,DeviceLights.seconds(246)));ok(!SessionWire.allowed(SessionWire.STEALTH,new byte[]{2}));ok(!SessionWire.allowed(SessionWire.TIME_OVERRIDE,DeviceLights.seconds(61)));ok(Protocol.write(SessionWire.TARGET,DeviceLights.seconds(246)).length>0);bad(()->Protocol.write(SessionWire.HEATER,DeviceLights.seconds(246)));bad(()->SessionWire.target(new byte[]{(byte)246,0,0,0}));
 SessionTrace trace=new SessionTrace();trace.add(0,220,246);trace.add(1,240,246);ok(trace.average()==230&&trace.peak()==240);trace.add(8,300,246);ok(trace.average()==230);trace.add(9,Float.NaN,246);trace.add(10,250,246);ok(trace.average()==230);trace.add(10,300,246);ok(trace.copy().size()==5);trace.clear();ok(Float.isNaN(trace.peak()));
 ok(Protocol.duration(Protocol.restoreDurationLike(DeviceLights.seconds(60),130))==130);byte[] integer={60,0,0,0};ok(Protocol.duration(Protocol.restoreDurationLike(integer,130))==130);
 io=new Io();io.confirmStop=false;r=new CurveRunner(c,0,0);for(int i=1;i<100&&r.active;i++)r.tick(i*700,8,0,(i-1)*.7f,true,io.target,io);ok(!r.active&&r.status.startsWith("Stopping"));
 io=new Io();r=new CurveRunner(c,0,0);r.tick(700,7,0,0,true,260,io);r.tick(1400,7,0,0,true,260,io);ok(r.elapsed==0&&io.writes==0);r.tick(2100,8,0,0,true,260,io);ok(r.elapsed==0&&r.started);
 io=new Io();r=new CurveRunner(c,0,0);r.tick(700,5,0,0,true,Float.NaN,io);ok(r.active&&!r.started&&io.ends==0);r.tick(1400,7,0,0,true,Float.NaN,io);ok(r.active&&!r.started);r.tick(2100,7,0,0,true,260,io);ok(r.active);r.tick(2800,8,0,0,true,260,io);ok(r.started);
 io=new Io();r=new CurveRunner(c,0,0);r.initialMeasured=25;io.bowl=25;for(int at=700;at<17000&&r.active;at+=700)r.tick(at,7,0,0,true,260,io);ok(!r.active&&io.ends==1&&r.failure.contains("did not rise")&&io.writes==0);
 io=new Io();r=new CurveRunner(c,0,0);r.initialMeasured=25;io.bowl=25;r.tick(700,8,0,0,true,260,io);ok(!r.started&&io.writes==0);io.bowl=250;r.tick(1400,8,0,0,true,260,io);ok(r.started);
 io=new Io();r=new CurveRunner(c,0,0);r.tick(700,8,0,0,true,Float.NaN,io);r.tick(1400,8,0,0,true,Float.NaN,io);ok(r.active&&!r.started&&io.writes==0);r.tick(2100,8,0,0,true,260,io);ok(r.started&&io.ends==0);
 io=new Io();r=new CurveRunner(c,0,0);for(int at=700;at<=4900&&r.active;at+=700)r.tick(at,8,0,0,true,Float.NaN,io);ok(!r.active&&io.ends==1&&io.writes==0);
 io=new Io();r=new CurveRunner(c,0,0);r.lastTick=65000;r.tick(65700,8,0,0,true,Float.NaN,io);ok(!r.active&&io.ends==1&&r.failure.contains("Warm-up"));
 System.out.println("PASS: "+checks+" curve, wire and actual-trace checks");
 }
}
