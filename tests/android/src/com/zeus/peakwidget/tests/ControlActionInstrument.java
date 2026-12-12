package com.zeus.peakwidget.tests;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.nio.*;
import java.util.concurrent.*;

/** Tap the real Control button and dispatch through the foreground service.
 *  Only the device boundary is simulated. Run on a dedicated emulator. */
public final class ControlActionInstrument extends RedesignInstrument {
    private final CountDownLatch entered=new CountDownLatch(1), release=new CountDownLatch(1);
    private final CountDownLatch published=new CountDownLatch(1), close=new CountDownLatch(1);
    private Activity activity;
    private Object sample;
    private Button action, boost;
    private int writes;
    private float extraTime, extraHeat;
    private static final int WAIT=30;

    private byte[] number(float value) {
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(value).array();
    }

    private Object exchange(Object proxy,Method method,Object[] args)throws Exception {
        switch(method.getName()) {
            case "ready": return true;
            case "now": return SystemClock.elapsedRealtime();
            case "read":
                if(entered.getCount()!=0) {
                    entered.countDown();
                    if(!release.await(WAIT,TimeUnit.SECONDS)) throw new TimeoutException("Test driver");
                }
                switch((String)args[0]) {
                    case "/p/app/stat/id": return new byte[]{8};
                    case "/p/app/hcs": return new byte[]{1};
                    case "/p/app/htr/temp": return number(245);
                    case "/p/app/stat/elap": return number(36);
                    case "/p/app/stat/tott": return number(60+extraTime);
                    case "/p/app/htr/tcmd": return number(245+extraHeat);
                    case "/p/app/tmpo": return number(extraHeat);
                    case "/p/app/timo": return number(extraTime);
                    default: throw new IllegalArgumentException("Invalid session read");
                }
            case "write":
                float value=ByteBuffer.wrap((byte[])args[1]).order(ByteOrder.LITTLE_ENDIAN).getFloat();
                if("/p/app/timo".equals(args[0])) extraTime=value;
                else if("/p/app/tmpo".equals(args[0])) extraHeat=value;
                else throw new IllegalArgumentException("Unexpected write");
                ++writes;
                return null;
            default: throw new UnsupportedOperationException(method.getName());
        }
    }

    private void render(Object state)throws Exception {
        set(state,"seen",SystemClock.elapsedRealtime());
        invoke(activity,"renderSnapshot",new Class[]{state.getClass()},state);
    }

    private void swatch(int fill,int text) {
        int width=action.getWidth(),height=action.getHeight();
        Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        action.jumpDrawablesToCurrentState();
        action.getBackground().draw(new Canvas(b));
        int color=b.getPixel(width/3,height/2);
        b.recycle();
        ok(color==fill && action.getCurrentTextColor()==text,
                "Requested action colours "+Integer.toHexString(fill)+" got "+Integer.toHexString(color));
    }

    private void visibility(SharedPreferences prefs)throws Exception {
        for(int phase:new int[]{5,6,7,9,3}) {
            set(sample,"state",phase);
            render(sample);
            ok(boost.getVisibility()==View.GONE&&!boost.isEnabled(),"No Boost in state "+phase);
            if(phase==5) {
                ok(action.getText().toString().equals("Start session"),"Ready label");
                swatch(0xff265fc8,Color.WHITE);
            }
        }
        set(sample,"state",8);
        set(sample,"curveActive",true);
        render(sample);
        ok(boost.getVisibility()==View.GONE,"No competing curve control");
        set(sample,"curveActive",false);
        set(sample,"connected",false);
        render(sample);
        ok(!action.isEnabled()&&boost.getVisibility()==View.GONE,"Disconnected controls");
        set(sample,"connected",true);
        set(sample,"seen",SystemClock.elapsedRealtime()-9000);
        invoke(activity,"renderSnapshot",new Class[]{sample.getClass()},sample);
        ok(!boost.isEnabled()&&boost.getVisibility()==View.GONE,"No stale activation");
        set(sample,"pending","end");
        render(sample);
        ok(boost.getVisibility()==View.GONE,"Boost disappears on Stop");
        set(sample,"pending","");
        prefs.edit().putBoolean("fahrenheit",true).apply();
        render(sample);
        ok(boost.getText().toString().equals("Boost +10°F · +15s"),"Fahrenheit label");
        prefs.edit().putBoolean("fahrenheit",false).apply();
        render(sample);
        ok(boost.getText().toString().equals("Boost +5.6°C · +15s"),"Celsius label");
        ok(action.getText().toString().equals("Stop"),"Running label");
        swatch(0xff60a5fa,Color.BLACK);
    }

    private void runChecks(Context context,Intent launch)throws Exception {
        SharedPreferences prefs=context.getSharedPreferences("peak_widget_private",0);
        prefs.edit().putBoolean("intro_seen",true).putBoolean("hold_start",false)
                .putBoolean("auto_updates",false).putBoolean("auto_reconnect",false)
                .putBoolean("motion_enabled",false).putBoolean("reduced_motion",true)
                .putBoolean("show_control_details",false).putBoolean("fahrenheit",false)
                .putString("theme_preset","Cobalt").putString("theme","dark")
                .remove("selected_favourite_curve").commit();
        activity=app("MainActivity","home");
        action=(Button)get(activity,"start");
        boost=(Button)get(activity,"boostButton");
        context.startForegroundService(launch);
        Field instance=service.getDeclaredField("instance");
        instance.setAccessible(true);
        long until=SystemClock.elapsedRealtime()+WAIT*1000;
        while((fake=instance.get(null))==null && SystemClock.elapsedRealtime()<until) SystemClock.sleep(50);
        ok(fake!=null,"Foreground service available");
        waitForIdleSync();
        ok(get(fake,"ble")==null,"No connected hardware");
        Class<?> io=type("SessionBoost$Io");
        Object transport=Proxy.newProxyInstance(io.getClassLoader(),new Class[]{io},this::exchange);
        set(fake,"boostIo",transport);
        ok(get(fake,"boostIo")==transport,"In-memory session transport installed");
        sample=fixture(1);
        set(sample,"selected",1);
        set(sample,"elapsed",36f);
        set(sample,"total",60f);
        set(sample,"deviceTarget",245f);
        set(sample,"temp",245f);
        set(sample,"battery",78);
        set(sample,"device","Puffco Peak Pro");
        set(sample,"hardwareFamily","peak_pro");
        set(sample,"message","A status message must stay below both controls");
        set(fake,"initialized",true);
        set(fake,"state",sample);
        ui(()->{try{visibility(prefs);}catch(Exception e){throw new RuntimeException(e);}});
        waitForIdleSync();
        ui(()->{try{
            render(sample);
            Rect area=new Rect();
            ok(boost.isEnabled()&&boost.getGlobalVisibleRect(area)&&area.height()==boost.getHeight(),"Fully visible Boost");
            ok(boost.getTop()>=action.getBottom() && ((View)get(activity,"message")).getTop()>=boost.getBottom(),"Button order");
            ok(boost.performClick()&&!boost.isEnabled(),"Dispatch Boost and prevent a second tap");
        }catch(Exception e){throw new RuntimeException(e);}});
        ok(entered.await(WAIT,TimeUnit.SECONDS),"Button reached the device worker");
        // Pause the next poll until the confirmed view is inspected. The emulator has no BLE client.
        ScheduledExecutorService worker=(ScheduledExecutorService)get(fake,"worker");
        worker.execute(()->{
            published.countDown();
            try{close.await(WAIT,TimeUnit.SECONDS);}catch(InterruptedException ignored){Thread.currentThread().interrupt();}
        });
        ui(()->{try{
            render(get(fake,"published"));
            ok(boost.getText().toString().equals("Boosting…")&&!boost.isEnabled(),"In-flight feedback");
            ok(action.isEnabled()&&action.getText().toString().equals("Stop"),"Stop stays available");
        }catch(Exception e){throw new RuntimeException(e);}});
        release.countDown();
        ok(published.await(WAIT,TimeUnit.SECONDS),"Worker completed");
        Object result=get(fake,"published");
        ok(((String)get(result,"message")).contains("Boost confirmed"),"Service result "+get(result,"message"));
        ok(writes==2 && extraTime==15 && Math.abs(extraHeat-5.555556f)<.001,"One pair of session adjustments");
        ok((Float)get(result,"total")==75f && Math.abs((Float)get(result,"deviceTarget")-250.55556f)<.01f,"Confirmed target and timer");
        ui(()->{try{
            render(result);
            String time=((TextView)get(activity,"sessionTime")).getText().toString();
            ok(time.equals("00:39"),"Countdown reflects changed total: "+time);
            ok(boost.isEnabled(),"Boost usable again after confirmation");
            set(result,"state",9);
            render(result);
            ok(boost.getVisibility()==View.GONE,"Finishing removes Boost");
        }catch(Exception e){throw new RuntimeException(e);}});
    }

    @Override public void onStart(){
        Bundle out=new Bundle();Intent launch=null;int code=Activity.RESULT_CANCELED;
        try{
            if(!Build.HARDWARE.contains("ranchu")&&!Build.HARDWARE.contains("goldfish"))
                throw new IllegalStateException("Dedicated Android emulator required");
            service=type("PeakService");
            launch=new Intent(getTargetContext(),service);
            runChecks(getTargetContext(),launch);
            out.putString("stream","PASS: "+checks+" native Control colours, visibility and Boost dispatch checks with simulated BLE\n");
            code=Activity.RESULT_OK;
        }catch(Throwable t){out.putString("stream","FAIL: "+android.util.Log.getStackTraceString(t));}
        finally{
            release.countDown();
            try{if(fake!=null)set(fake,"stopping",true);}catch(Exception ignored){}
            close.countDown();
            if(launch!=null)getTargetContext().stopService(launch);
            if(activity!=null)ui(activity::finish);
        }
        finish(code,out);
    }
}
