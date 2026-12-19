package com.zeus.peakwidget;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;
import java.util.concurrent.*;

/** Fault injection through the production reply, observation and retry policies. No hardware. */
public final class ConnectionRecoveryTest {
    static int checks;
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    interface Action {void run()throws Exception;}
    static void rejects(Action action,String why)throws Exception{
        boolean rejected=false;try{action.run();}catch(Exception expected){rejected=true;}check(rejected,why);
    }
    static byte[] number(float value){return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(value).array();}
    static byte[] reply(int sequence,int status,byte... data){byte[] out=new byte[3+data.length];out[0]=(byte)sequence;out[1]=(byte)(sequence>>8);out[2]=(byte)status;System.arraycopy(data,0,out,3,data.length);return out;}
    static final class Device implements SessionRead.Io {
        long time=1000;boolean connected=true;
        final Map<String,byte[]> values=new HashMap<>();
        final Map<String,Long> delay=new HashMap<>();
        final Set<String> failures=new HashSet<>(),drops=new HashSet<>();
        final List<String> requests=new ArrayList<>();
        long maxTimeout;
        Device(){values.put(Protocol.STATE,new byte[]{8});values.put(Protocol.TEMP,number(245.5f));values.put(Protocol.PROFILE,new byte[]{1});values.put(Protocol.ELAPSED,number(15));values.put(Protocol.TOTAL,number(60));values.put(SessionWire.HEATER,number(245));values.put(Protocol.BATTERY,new byte[]{70});values.put("/p/bat/chg/stat",new byte[]{4});values.put("/u/app/hc/1/colr",new byte[]{1,2,3});}
        public long now(){return time;}
        public boolean connected(){return connected;}
        public byte[] read(String path,long timeout)throws Exception{
            requests.add(path);check(timeout>0&&timeout<=4000,"Every device request has a bounded positive timeout");maxTimeout=Math.max(maxTimeout,timeout);
            long wait=delay.containsKey(path)?delay.get(path):10;
            time+=Math.min(wait,timeout);
            if(drops.contains(path)){connected=false;throw new IllegalStateException("Disconnected");}
            if(wait>timeout||failures.contains(path))throw new TimeoutException("Injected read timeout");
            byte[] value=values.get(path);if(value==null)throw new IllegalArgumentException("Missing field");return value;
        }
    }
    static void replies()throws Exception{
        LoraxReplies replies=new LoraxReplies();LoraxReplies.Pending first=replies.begin(1);
        replies.receive(null);replies.receive(new byte[]{1,0});replies.receive(reply(2,0,(byte)8));
        check(!first.future.isDone(),"Absent, truncated and wrong-sequence replies cannot acknowledge a request");
        replies.receive(reply(1,0,(byte)42));
        check(first.future.get(50,TimeUnit.MILLISECONDS)[0]==42,"A valid device reply succeeds with no Android write callback");
        replies.clear(first);LoraxReplies.Pending next=replies.begin(2);
        replies.receive(reply(1,0,(byte)99));replies.clear(first);
        check(!next.future.isDone(),"Late replies and an old cleanup cannot acknowledge or clear the new request");
        replies.receive(reply(2,7));rejects(()->next.future.get(),"Device rejection remains an error");replies.clear(next);
        LoraxReplies.Pending oversized=replies.begin(3);byte[] malformed=new byte[513];malformed[0]=3;replies.receive(malformed);
        rejects(()->oversized.future.get(),"Malformed matching replies remain errors");replies.clear(oversized);
        LoraxReplies.Pending missing=replies.begin(4);
        rejects(()->missing.future.get(5,TimeUnit.MILLISECONDS),"A missing reply times out rather than fabricating success");
        replies.clear(missing);LoraxReplies.Pending afterTimeout=replies.begin(5);replies.receive(reply(4,0));
        check(!afterTimeout.future.isDone(),"A reply to an expired request cannot satisfy a later request");
        replies.fail(new IllegalStateException("Disconnected"));rejects(()->afterTimeout.future.get(),"Real disconnect fails the pending request");replies.clear(afterTimeout);
        LoraxReplies.Pending edge=replies.begin(65535);replies.receive(reply(65535,0));check(edge.future.get().length==0,"Unsigned 16-bit sequence matching is preserved");replies.clear(edge);
        LoraxReplies.Pending wrapped=replies.begin(1);replies.receive(reply(65535,0));check(!wrapped.future.isDone(),"Previous sequence at wraparound cannot confirm the next request");replies.clear(wrapped);
        rejects(()->replies.begin(0),"Zero sequence is forbidden");rejects(()->replies.begin(65536),"Out-of-range sequence is forbidden");
        LoraxReplies.Pending busy=replies.begin(6);rejects(()->replies.begin(7),"Concurrent pending requests are forbidden");replies.clear(busy);
    }
    static void observations()throws Exception{
        Device device=new Device();SessionRead.Core core=SessionRead.core(device,false);
        check(core.state==8&&core.slot==1&&core.temperature==245.5f,"Core commits validated state, temperature and slot");
        check(device.requests.size()==3,"Native core has no optional metadata dependency");
        device.failures.add(Protocol.BATTERY);device.failures.add(Protocol.ELAPSED);device.failures.add(SessionWire.HEATER);
        SessionRead.Extras extras=SessionRead.extras(device,core,true,true);
        check(device.connected&&core.temperature==245.5f,"Timer, battery and target failures cannot invalidate core or close transport");
        check(!Float.isFinite(extras.elapsed)&&!Float.isFinite(extras.total)&&!Float.isFinite(extras.target)&&extras.battery==-1,"Failed optional values become unknown");
        check(extras.unavailable.size()==3&&extras.color!=null,"Other optional readings can still succeed within budget");
        for(String path:new String[]{Protocol.STATE,Protocol.TEMP,Protocol.PROFILE}){
            Device missing=new Device();missing.failures.add(path);rejects(()->SessionRead.core(missing,false),"A failed essential read rejects the core: "+path);
        }
        Device invalidSlot=new Device();invalidSlot.values.put(Protocol.PROFILE,new byte[]{4});rejects(()->SessionRead.core(invalidSlot,false),"Unsupported profile is not published");
        Device invalidTemp=new Device();invalidTemp.values.put(Protocol.TEMP,number(Float.NaN));rejects(()->SessionRead.core(invalidTemp,false),"Invalid temperature is not published");
        Device missingState=new Device();missingState.values.put(Protocol.STATE,new byte[0]);rejects(()->SessionRead.core(missingState,false),"Invalid state encoding is not published");
        Device slow=new Device();slow.delay.put(Protocol.STATE,3900L);slow.delay.put(Protocol.TEMP,3000L);slow.delay.put(Protocol.PROFILE,200L);
        rejects(()->SessionRead.core(slow,false),"The aggregate core deadline bounds multiple slow reads");check(slow.time<=1000+SessionRead.CORE_MS,"Core timeout is not multiplied by number of reads");
        Device budget=new Device();SessionRead.Core confirmed=SessionRead.core(budget,false);long began=budget.time;
        for(String path:budget.values.keySet())budget.delay.put(path,1500L);
        SessionRead.Extras bounded=SessionRead.extras(budget,confirmed,true,true);
        check(budget.time-began<=SessionRead.OPTIONAL_MS,"All optional reads share a short aggregate budget");
        check(bounded.battery==-1&&budget.connected,"Exhausted metadata budget does not reconnect or invent battery");
        Device drop=new Device();SessionRead.Core beforeDrop=SessionRead.core(drop,false);drop.drops.add(Protocol.BATTERY);
        rejects(()->SessionRead.extras(drop,beforeDrop,true,false),"Actual link loss is never swallowed as an optional failure");check(!drop.connected,"Real drop remains visible to recovery policy");
        Device clock=new Device();clock.values.put(Protocol.ELAPSED,number(100));SessionRead.Extras invalidClock=SessionRead.extras(clock,SessionRead.core(clock,false),false,false);
        check(!Float.isFinite(invalidClock.elapsed)&&!Float.isFinite(invalidClock.total),"Invalid native session clocks become unknown");
        for(String path:new String[]{Protocol.ELAPSED,Protocol.TOTAL,SessionWire.HEATER}){
            Device controlled=new Device();controlled.failures.add(path);rejects(()->SessionRead.core(controlled,true),"A custom curve requires its device clock and heater confirmation: "+path);
        }
        Device controlled=new Device();SessionRead.Core strict=SessionRead.core(controlled,true);
        check(strict.elapsed==15&&strict.total==60&&strict.target==245,"Custom curve core includes validated controller inputs");
        int before=controlled.requests.size();SessionRead.Extras deferred=SessionRead.extras(controlled,strict,true,true);
        check(controlled.requests.size()==before&&!deferred.slowAttempted,"Optional metadata cannot delay an active custom controller");
        check(deferred.elapsed==15&&deferred.target==245,"Custom controller does not replace required readings with optional values");
        Device badControlled=new Device();badControlled.values.put(Protocol.TOTAL,number(0));rejects(()->SessionRead.core(badControlled,true),"An invalid controller clock fails closed");
        Device warmup=new Device();warmup.values.put(Protocol.STATE,new byte[]{7});warmup.failures.add(SessionWire.HEATER);warmup.failures.add(Protocol.ELAPSED);
        SessionRead.Core heating=SessionRead.core(warmup,true);check(heating.state==7&&!Float.isFinite(heating.elapsed)&&!Float.isFinite(heating.target),"Warm-up can await the timed session without inventing a controller clock or target");
        check(!SessionGate.canStart(true,false,8000,5,1,1,true),"The eight-second command freshness gate remains strict");
    }
    static void recovery(){
        PollHealth health=new PollHealth();check(health.retry(1000,true,false,false),"First native read failure retries on the current live connection");
        check(!health.retry(1500,true,false,false),"Consecutive failure requests existing recovery");
        health.success();check(health.retry(2000,true,false,false),"A healthy observation resets the streak");
        health.success();check(!health.retry(3000,false,false,false),"Genuine transport drop never waits for a read retry");
        health.success();check(!health.retry(3000,true,true,false),"A custom controller never retries a failed control cycle");
        health.success();check(!health.retry(-1,true,false,false),"Invalid clocks fail closed");
        health.success();check(health.retry(5000,true,false,false),"A new native failure has one retry");check(!health.retry(4999,true,false,false),"Backwards time cannot extend retry lifetime");
        health.success();check(health.retry(10000,true,false,false),"Retry remains available after success");check(!health.retry(10000+PollHealth.WINDOW_MS,true,false,false),"The retry window is bounded");
        check(PollHealth.RETRY_MS==500,"Read retry is queued promptly without a blocking sleep");
    }
    static void startTransition() {
        PollHealth health=new PollHealth();
        long t=9000;
        health.startSent(t);
        check(!health.resolveStart(t-1,7),"An old sample cannot confirm this request");
        check(!health.resolveStart(t+300,5)&&health.awaitingStart(),"An initial idle reply cannot rearm Start");
        for(int n=0;n<4;n++){
            check(health.retry(t+400+n*500,true,false,false),"Read-only retry on a live link");
            check(health.awaitingStart(),"Failure never invents active heating");
        }
        check(!health.retry(t+2400,true,false,false),"Bound consecutive misses");
        health.success();
        check(health.awaitingStart(),"Only an observed result can release the guard");
        check(health.resolveStart(t+2600,7)&&!health.awaitingStart(),"Warm-up confirms Start");
        check(!health.resolveStart(t+3200,8),"Clock transition does not acknowledge a new command");
        for(int phase:new int[]{7,8,9}){
            health.startSent(t);
            check(health.resolveStart(t+100,phase),"All observed cycle phases are recognised");
            check(health.retry(t+300,true,false,true)&&health.retry(t+800,true,false,true),
                "A short burst of read failures does not tear down a live session");
            check(!health.retry(t+900,false,false,true),"A dropped transport bypasses the retry window");
            check(!health.retry(t+1000,true,true,true),"Curve control stays strict");
        }
        health.startSent(t);
        check(!health.retry(t+100,false,false,false),"A drop during Start is immediate");
        check(!health.resolveStart(t+4999,6),"Observe the existing repeat-Start guard period");
        check(health.resolveStart(t+5000,6)&&!health.awaitingStart(),"Confirmed idle can be retried manually");
        health.startSent(t);
        check(health.retry(t,true,false,false)&&!health.retry(t+PollHealth.WINDOW_MS,true,false,false),
            "Slow retries have a deadline");
        health.reset();
        check(!health.awaitingStart()&&health.failures()==0,"Reset on Stop, disconnect or link replacement");
    }
    public static void main(String[] args)throws Exception{replies();observations();recovery();startTransition();System.out.println("PASS: "+checks+" Bluetooth reply, timeout, optional-read and connection-recovery fault checks; no hardware");}
}
