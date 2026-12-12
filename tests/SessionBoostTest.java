package com.zeus.peakwidget;

import java.util.*;
import java.util.concurrent.TimeoutException;

public final class SessionBoostTest {
    static int checks;
    static void check(boolean ok,String reason) {
        checks++;
        if (!ok) throw new AssertionError(reason);
    }
    static void close(float actual,float expected) {
        check(Math.abs(actual-expected)<.001f,actual+" != "+expected);
    }
    static final class Device implements SessionBoost.Io {
        long now=10, latency=8;
        float base=240, duration=60, elapsed=16, heat, time;
        int state=8, profile=1, late, writes, endAt=-1, operations;
        boolean connected=true, ignoreTime, ignoreHeat, clamp, rejectTime, rejectHeat, changed;
        boolean timeout, afterFirst, stop, reset, external, badFloat;
        String failRead="";
        List<String> sent=new ArrayList<>();
        public long now(){return now;}
        public boolean ready(){return connected&&!stop;}
        public byte[] read(String path,long ms) throws Exception {
            check(ms>0 && ms<=1000,"Read budget");
            now+=latency;
            if (++operations==endAt) stop=true;
            if (path.equals(failRead)) throw new TimeoutException();
            if (path.equals(Protocol.PROFILE)) return new byte[]{(byte)profile};
            if (path.equals(Protocol.STATE)) return new byte[]{(byte)state};
            float x;
            if (path.equals(Protocol.TEMP)) x=236.5f;
            else if (path.equals(Protocol.ELAPSED)) x=elapsed;
            else if (path.equals(Protocol.TOTAL)) x=duration+(ignoreTime?0:time);
            else if (path.equals(SessionWire.HEATER)) x=base+((ignoreHeat || heat>0 && late-->0)?0:heat);
            else if (path.equals(SessionWire.TEMP_OVERRIDE)) x=badFloat?Float.NaN:heat;
            else if (path.equals(SessionWire.TIME_OVERRIDE)) x=time;
            else throw new AssertionError("Unexpected read "+path);
            return DeviceLights.seconds(x);
        }
        public void write(String path,byte[] bytes) throws Exception {
            check(ready() && state==8 && profile==1 && elapsed>=16,"No late or foreign writes");
            Protocol.write(path,bytes);
            float value=Protocol.f32(bytes);
            sent.add(path);
            writes++;
            if (path.equals(SessionWire.TIME_OVERRIDE)) {
                if (!rejectTime) time=value;
                if (writes==1) {
                    if (changed) profile=0;
                    if (reset) elapsed=0;
                    if (afterFirst) state=9;
                }
            } else if (path.equals(SessionWire.TEMP_OVERRIDE)) {
                if (!rejectHeat) heat=clamp?2:value;
                if (external) time=23;
                if (timeout && value>0) throw new TimeoutException();
            } else throw new AssertionError("Unexpected write "+path);
        }
        SessionBoost.Reading apply()throws Exception{return new SessionBoost(this,1,16).apply();}
    }
    static void refused(Device d,int count)throws Exception {
        try {d.apply();throw new AssertionError("Unconfirmed success");}
        catch (IllegalStateException | IllegalArgumentException | TimeoutException expected) {
            check(d.writes==count,d.sent+" expected "+count+" writes");
        }
    }
    public static void main(String[] args)throws Exception {
        Device d=new Device();
        SessionBoost.Reading r=d.apply();
        close(r.total,75);close(r.target,245.55556f);close(r.elapsed,16);close(r.temperature,236.5f);
        check(r.seen>0 && d.writes==2,"Paired update");
        check(d.sent.equals(Arrays.asList(SessionWire.TIME_OVERRIDE,SessionWire.TEMP_OVERRIDE)),"Only session overrides are written");
        d.elapsed=23;
        r=d.apply();
        close(r.total,90);close(r.target,251.11111f);close(r.elapsed,23);
        d=new Device();d.late=2;r=d.apply();check(d.writes==2,"Read retries never resend a boost");
        d=new Device();d.ignoreTime=true;refused(d,4);close(d.time,0);close(d.heat,0);
        d=new Device();d.ignoreHeat=true;refused(d,4);close(d.time,0);close(d.heat,0);
        d=new Device();d.rejectTime=true;refused(d,1);close(d.heat,0);
        d=new Device();d.rejectHeat=true;refused(d,3);close(d.time,0);
        d=new Device();d.timeout=true;refused(d,4);close(d.time,0);close(d.heat,0);
        d=new Device();d.clamp=true;refused(d,3);close(d.heat,2);
        d=new Device();d.external=true;refused(d,3);close(d.time,23);
        d=new Device();d.changed=true;refused(d,1);
        d=new Device();d.reset=true;refused(d,1);
        d=new Device();d.afterFirst=true;refused(d,1);
        d=new Device();d.profile=2;refused(d,0);
        d=new Device();d.connected=false;refused(d,0);
        d=new Device();d.base=306;refused(d,0);
        d=new Device();d.time=50;refused(d,0);
        d=new Device();d.heat=16;refused(d,0);
        d=new Device();d.badFloat=true;refused(d,0);
        d=new Device();d.elapsed=60;refused(d,0);
        d=new Device();d.latency=950;refused(d,0);
        for (int state:new int[]{-1,0,3,4,5,6,7,9,13}) { d=new Device();d.state=state;refused(d,0); }
        for(String path:new String[]{Protocol.TOTAL,Protocol.STATE,Protocol.PROFILE,Protocol.ELAPSED,
                SessionWire.HEATER,SessionWire.TEMP_OVERRIDE,SessionWire.TIME_OVERRIDE}) {
            d=new Device();d.failRead=path;refused(d,0);
        }
        Device good=new Device();good.apply();
        for(int i=1;i<=good.operations;i++) {
            d=new Device();d.endAt=i;
            try { d.apply();throw new AssertionError("Stop ignored at "+i); }
            catch(IllegalStateException expected) { check(d.stop && d.writes<=2,"No replay after Stop"); }
        }
        check(SessionBoost.amount(false).equals("+5.6°C · +15s"),"Celsius label");
        check(SessionBoost.amount(true).equals("+10°F · +15s"),"Fahrenheit label");
        System.out.println("PASS: "+checks+" session Boost confirmation, limits, cancellation and partial failure checks");
    }
}
