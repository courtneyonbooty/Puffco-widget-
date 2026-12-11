package com.zeus.peakwidget;
import java.util.ArrayList;
import java.util.concurrent.TimeoutException;

/** Read-only acquisition. Optional metadata cannot invalidate a confirmed core observation. */
final class SessionRead {
    static final long CORE_MS=7000,OPTIONAL_MS=2500;
    interface Io {byte[] read(String path,long timeoutMs)throws Exception;long now();boolean connected();}
    static final class Failure extends Exception {
        final String field;
        Failure(String path,Exception cause){super("Device observation unavailable",cause);field=Protocol.STATE.equals(path)?"state":Protocol.TEMP.equals(path)?"temperature":Protocol.PROFILE.equals(path)?"profile":Protocol.ELAPSED.equals(path)?"elapsed":Protocol.TOTAL.equals(path)?"duration":Protocol.BATTERY.equals(path)?"battery":SessionWire.HEATER.equals(path)?"heater-target":path.endsWith("/colr")?"color":"charging";}
    }
    static final class Core {
        int state,slot;float temperature,elapsed=Float.NaN,total=Float.NaN,target=Float.NaN;
        long seen;boolean controlled;
    }
    static final class Extras {
        float elapsed=Float.NaN,total=Float.NaN,target=Float.NaN;
        byte[] color;int battery=-1,charging=-1;boolean slowAttempted;
        final ArrayList<String> unavailable=new ArrayList<>();
    }
    private static byte[] read(Io io,String path,long deadline,long cap)throws Exception{
        long remaining=deadline-io.now();
        if(!io.connected())throw new IllegalStateException("Bluetooth transport disconnected");
        if(remaining<=0)throw new TimeoutException("Observation budget expired");
        try{return io.read(path,Math.max(1,Math.min(cap,remaining)));}
        catch(Exception failure){throw new Failure(path,failure);}
    }
    static Core core(Io io,boolean controlled)throws Exception{
        Core result=new Core();result.seen=io.now();result.controlled=controlled;long deadline=result.seen+CORE_MS;
        result.state=Protocol.u8(read(io,Protocol.STATE,deadline,4000));
        result.temperature=Protocol.temperature(read(io,Protocol.TEMP,deadline,4000));
        result.slot=Protocol.u8(read(io,Protocol.PROFILE,deadline,4000));
        if(result.slot<0||result.slot>3)throw new IllegalArgumentException("Unsupported profile index");
        // Warm-up can report an unavailable heater target/clock. The controller
        // needs all three once the device actually enters its timed session.
        if(controlled&&result.state==8){
            result.elapsed=Protocol.seconds(read(io,Protocol.ELAPSED,deadline,4000));
            result.total=Protocol.seconds(read(io,Protocol.TOTAL,deadline,4000));
            if(result.total<1||result.elapsed>result.total+10)throw new IllegalArgumentException("Invalid controller session clock");
            result.target=SessionWire.target(read(io,"/p/app/htr/tcmd",deadline,4000));
        }
        if(!io.connected()||io.now()<result.seen||io.now()-result.seen>=CORE_MS)throw new IllegalStateException("Device readings are too slow to validate");
        return result;
    }
    static Extras extras(Io io,Core core,boolean slow,boolean color)throws Exception{
        Extras result=new Extras();result.elapsed=core.elapsed;result.total=core.total;result.target=core.target;
        // The controller needs its next tick promptly. Defer metadata until it ends.
        if(core.controlled){if(!io.connected())throw new IllegalStateException("Bluetooth transport disconnected");return result;}
        long deadline=io.now()+OPTIONAL_MS;
        if(!core.controlled&&Protocol.active(core.state))try{
            result.elapsed=Protocol.seconds(read(io,Protocol.ELAPSED,deadline,1000));
            result.total=Protocol.seconds(read(io,Protocol.TOTAL,deadline,1000));
            if(result.total<1||result.elapsed>result.total+10)throw new IllegalArgumentException("Invalid session clock");
        }catch(Exception failure){result.elapsed=result.total=Float.NaN;unavailable(io,result,"timer",failure);}
        if(!core.controlled)try{result.target=SessionWire.target(read(io,"/p/app/htr/tcmd",deadline,1000));}
        catch(Exception failure){unavailable(io,result,"target",failure);}
        if(slow&&io.now()<deadline){
            result.slowAttempted=true;
            try{result.battery=Protocol.battery(read(io,Protocol.BATTERY,deadline,1000));}
            catch(Exception failure){unavailable(io,result,"battery",failure);}
            if(io.now()<deadline)try{int value=Protocol.u8(read(io,"/p/bat/chg/stat",deadline,1000));result.charging=value<=2?1:0;}
            catch(Exception failure){unavailable(io,result,"charging",failure);}
        }
        if(color&&io.now()<deadline)try{result.color=read(io,"/u/app/hc/"+core.slot+"/colr",deadline,1000);}
        catch(Exception failure){unavailable(io,result,"color",failure);}
        if(!io.connected())throw new IllegalStateException("Bluetooth transport disconnected");
        return result;
    }
    private static void unavailable(Io io,Extras result,String field,Exception failure)throws Exception{
        if(!io.connected())throw failure;
        Throwable root=failure;while(root.getCause()!=null)root=root.getCause();
        result.unavailable.add(field+":"+root.getClass().getSimpleName());
    }
    private SessionRead(){}
}
