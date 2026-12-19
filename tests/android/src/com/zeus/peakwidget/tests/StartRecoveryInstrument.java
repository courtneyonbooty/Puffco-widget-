package com.zeus.peakwidget.tests;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.BitmapDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.nio.*;
import java.util.concurrent.*;

/** Drive the real Start button, worker, delayed polls and widgets without using a radio. */
public final class StartRecoveryInstrument extends RedesignInstrument {
    private static final int WAIT=45;
    private static final String NAME="Puffco Peak Pro Onyx";
    private final CountDownLatch sent=new CountDownLatch(1), releaseAck=new CountDownLatch(1),
            postMisses=new CountDownLatch(1), allowHeating=new CountDownLatch(1),
            secondSent=new CountDownLatch(1), allowStop=new CountDownLatch(1);
    private volatile int starts,ends,phase=5,reads;
    private volatile boolean connected=true;
    private Activity activity;
    private SharedPreferences prefs;
    private Intent launch;
    private Context c;

    private static byte[] number(float value){
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(value).array();
    }
    private static void waitFor(CountDownLatch latch)throws Exception{
        if(!latch.await(WAIT,TimeUnit.SECONDS))throw new TimeoutException("Test driver");
    }
    private Object exchange(Object proxy,Method method,Object[] args)throws Exception{
        switch(method.getName()){
            case "connected": return connected;
            case "now": return SystemClock.elapsedRealtime();
            case "start":
                if(++starts==1){
                    sent.countDown();waitFor(releaseAck);
                    throw new TimeoutException("Dropped acknowledgement");
                }
                if(starts==2){secondSent.countDown();waitFor(allowStop);return null;}
                throw new AssertionError("Replayed Start");
            case "end": ends++;phase=5;return null;
            case "read":
                String path=(String)args[0];
                switch(path){
                    case "/p/app/stat/id":
                        if(starts==1 && ends==0){
                            ++reads;
                            if(reads==1)return new byte[]{5}; // Still reporting idle.
                            if(reads==2)throw new TimeoutException("Missed state");
                            if(reads==5){postMisses.countDown();waitFor(allowHeating);}
                            if(reads<=5)phase=7;
                        }
                        return new byte[]{(byte)phase};
                    case "/p/app/hcs":
                        if(reads==4)throw new TimeoutException("Missed slot");
                        return new byte[]{0};
                    case "/p/app/htr/temp":
                        if(reads==3) return number(Float.NaN);
                        return number(phase==5?30:phase==7?85:205);
                    case "/p/app/stat/elap": return number(6);
                    case "/p/app/stat/tott":
                    case "/u/app/hc/0/time": return number(30);
                    case "/p/app/htr/tcmd":
                    case "/u/app/hc/0/temp": return number(205);
                    case "/u/app/hc/0/colr": return new byte[]{70,100,(byte)230};
                    case "/p/bat/soc": return new byte[]{64};
                    case "/p/bat/chg/stat": return new byte[]{4};
                    default: throw new IllegalArgumentException("Unexpected read "+path);
                }
            default: throw new UnsupportedOperationException(method.getName());
        }
    }

    private Object state()throws Exception{return get(fake,"published");}
    private Object until(int expected)throws Exception{
        long until=SystemClock.elapsedRealtime()+WAIT*1000;
        while(SystemClock.elapsedRealtime()<until){
            Object s=state();
            if(!(Boolean)get(s,"connected")){
                if(expected<0)return s;
                throw new AssertionError("False disconnect "+get(s,"message"));
            }
            if((int)get(s,"state")==expected&&!(boolean)get(s,"busy")&&get(s,"pending").equals(""))return s;
            SystemClock.sleep(40);
        }
        throw new AssertionError("Waiting for phase "+expected+" got "+get(state(),"state")+" "+get(state(),"message"));
    }
    private TextView control(String name)throws Exception {return (TextView)get(activity,name);}
    private View part(View v,String id){
        return v.findViewById(c.getResources().getIdentifier(id,"id",c.getPackageName()));
    }
    private void pixels(Bitmap bitmap,int expected,String label){
        int w=bitmap.getWidth(),h=bitmap.getHeight(),n=0;
        for(int y=h*43/100;y<h*57/100;y++)for(int x=w*32/100;x<w*68/100;x++)
            if(bitmap.getPixel(x,y)==expected)n++;
        ok(n>6,label+" missing centre text colour "+Integer.toHexString(expected));
    }
    private void widget(Object s,int provider,float w,float h,int expected,boolean stop)throws Exception{
        RemoteViews rv;
        if(provider==0){
            rv=(RemoteViews)invoke(type("PeakWidget"),"atSize",
                    new Class[]{Context.class,s.getClass(),float.class,float.class,int.class},c,s,w,h,802);
        }else{
            Class<?> assets=type("PeakWidget$Assets");
            Constructor<?> ctor=assets.getDeclaredConstructor(Context.class,s.getClass(),boolean.class);
            ctor.setAccessible(true);
            Object a=ctor.newInstance(c,s,true);
            rv=(RemoteViews)invoke(type(provider==1?"PeakVerticalWidget":"PeakCompactWidget"),"views",
                    new Class[]{Context.class,s.getClass(),float.class,float.class,int.class,Bitmap.class,Bitmap.class},
                    c,s,w,h,810+provider,get(a,"ring"),get(a,"battery"));
        }
        View root=rv.apply(c,new FrameLayout(c));
        ImageView image=(ImageView)part(root,"ring");
        if(image!=null)pixels(((BitmapDrawable)image.getDrawable()).getBitmap(),expected,"Widget "+provider+" "+w+" x "+h);
        else{
            TextView label=(TextView)part(root,"status");
            ok(label.getCurrentTextColor()==expected&&label.getText().toString().contains("°"),"Minimal widget colour and units");
        }
        if(stop){
            TextView b=(TextView)part(root,"start");
            ok("Stop".contentEquals(b.getText()),"Pending start offers Stop in widget "+provider+" "+b.getText());
        }
    }
    private void inspect(Object s,boolean waiting,boolean bright,String shot,boolean click){
        ui(()->{try{
            invoke(activity,"renderSnapshot",new Class[]{s.getClass()},s);
            ok(NAME.contentEquals(control("deviceTitle").getText()),"Keep device name");
            ok("⋮".contentEquals(control("connectionButton").getText()),"Keep device menu");
            ok(control("connection").getText().toString().startsWith("Connected"),"Keep status");
            ok((boolean)get(s,"awaitingStart")==waiting,"Confirmation state");
            ok(control("start").isEnabled()&&(waiting||bright?"Stop":"Start session").contentEquals(control("start").getText()),
                    "Primary action "+control("start").getText());
            if(waiting)ok("Checking start…".contentEquals(control("sessionTime").getText()),"Checking chip");
            Object palette=get(activity,"palette");
            int expected=(int)get(palette,bright?"ink":"muted");
            View ring=(View)get(activity,"sessionRing");
            Bitmap b=Bitmap.createBitmap(ring.getWidth(),ring.getHeight(),Bitmap.Config.ARGB_8888);
            ring.draw(new Canvas(b));pixels(b,expected,"Control");b.recycle();
            if(!shot.isEmpty())save(activity.getWindow().getDecorView(),shot);
            if(waiting){
                widget(s,0,140,64,expected,true);
                widget(s,1,74,162,expected,true);
                widget(s,2,154,162,expected,true);
            }
            if(click)ok(control("start").performClick(),"Tap primary action");
        }catch(Exception e){throw new RuntimeException(e);}});
    }
    private void widgets()throws Exception{
        // Both base themes, text-only, standard/quick rings, and both column providers.
        for(String theme:new String[]{"dark","light"}){
            prefs.edit().putString("theme",theme).commit();
            for(int phase:new int[]{5,7,8,9,6}){
                Object s=fixture(1);
                set(s,"state",phase);
                set(s,"temp",phase==5?30f:205f);
                int colour="dark".equals(theme)?phase<7?0xffaaaaa7:0xfff3f3f0:phase<7?0xff606060:0xff202020;
                ui(()->{try{
                    for(int[] size:new int[][]{{140,64},{350,96},{180,190},{320,240},{340,320},
                            {340,420},{340,560},{340,700},{600,330}}){
                        set(s,"seen",SystemClock.elapsedRealtime());
                        widget(s,0,size[0],size[1],colour,false);
                    }
                    for(int rows=1;rows<=5;rows++){
                        set(s,"seen",SystemClock.elapsedRealtime());
                        widget(s,1,74,86*rows-10,colour,false);
                        widget(s,2,154,86*rows-10,colour,false);
                    }
                }catch(Exception e){throw new RuntimeException(e);}});
            }
        }
        prefs.edit().putString("theme","dark").commit();
    }

    private void runChecks()throws Exception{
        if(!Build.HARDWARE.contains("ranchu")&&!Build.HARDWARE.contains("goldfish"))
            throw new IllegalStateException("Dedicated emulator required");
        c=getTargetContext();
        prefs=c.getSharedPreferences("peak_widget_private",0);
        prefs.edit().putBoolean("intro_seen",true).putBoolean("hold_start",false)
                .putBoolean("auto_updates",false).putBoolean("auto_reconnect",false)
                .putBoolean("motion_enabled",false).putBoolean("reduced_motion",true)
                .putBoolean("smoke_enabled",false).putBoolean("stealth_requested",false)
                .putBoolean("show_control_details",false).putBoolean("fahrenheit",false)
                .putString("theme","dark").remove("theme_preset").remove("selected_favourite_curve")
                .remove("connection_events").remove("favourites_v2").commit();
        service=type("PeakService");
        fake=service.getConstructor().newInstance();
        widgets();
        activity=app("MainActivity","home");
        launch=new Intent(c,service);
        c.startForegroundService(launch);
        Field instance=service.getDeclaredField("instance");instance.setAccessible(true);
        long deadline=SystemClock.elapsedRealtime()+WAIT*1000;
        while((fake=instance.get(null))==null&&SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(40);
        waitForIdleSync();
        ok(fake!=null&&get(fake,"ble")==null,"Emulator service has no live hardware");
        Object initial=fixture(1);
        set(initial,"device",NAME);set(initial,"deviceAddress","AA:BB:CC:DD:EC:12");
        set(initial,"hardwareFamily","peak_pro");set(initial,"seen",SystemClock.elapsedRealtime());
        set(fake,"state",initial);set(fake,"initialized",true);
        Class<?> link=type("PeakService$SessionLink");
        set(fake,"sessionLink",Proxy.newProxyInstance(link.getClassLoader(),new Class[]{link},this::exchange));
        invoke(get(fake,"profileSync"),"refreshed",new Class[]{long.class,int.class},SystemClock.elapsedRealtime(),0);
        inspect(initial,false,false,"start-idle",true);
        waitFor(sent);
        inspect(state(),true,false,"",false);
        releaseAck.countDown();
        waitFor(postMisses);
        inspect(state(),true,false,"start-checking",false);
        ok(starts==1&&ends==0,"No duplicate Start or compensating End");
        allowHeating.countDown();
        inspect(until(7),false,true,"start-heating",false);
        phase=8;
        inspect(until(8),false,true,"start-timed",true);
        Object idle=until(5);
        ok(starts==1&&ends==1,"Exactly one Start and one manual Stop");
        String trace=prefs.getString("connection_events","");
        ok(trace.contains("read-retry")&&trace.contains("start-observed")&&!trace.contains("recover")
                &&!trace.contains("shutdown"),"Live link retained through injected failures "+trace);
        set(fake,"lastStartAttempt",0L);
        inspect(idle,false,false,"",true);
        waitFor(secondSent);
        inspect(state(),true,false,"",true);
        allowStop.countDown();
        until(5);
        ok(starts==2&&ends==2,"Immediate Stop reaches the worker while confirmation is outstanding");
        connected=false;
        Object lost=until(-1);
        ok(get(lost,"device").equals("")&&!(boolean)get(lost,"awaitingStart"),"A real loss clears identity");
        ok(Float.isNaN((float)get(lost,"temp"))&&starts==2,"A real loss clears temperature and cannot replay a command");
    }
    @Override public void onStart(){
        Bundle out=new Bundle();int result=Activity.RESULT_CANCELED;
        try{
            runChecks();
            out.putString("stream","PASS: "+checks+" Start, live link, Stop, disconnect and rendered temperature checks with simulated BLE\n");
            result=Activity.RESULT_OK;
        }catch(Throwable failure){out.putString("stream","FAIL: "+android.util.Log.getStackTraceString(failure));}
        finally{
            releaseAck.countDown();allowHeating.countDown();allowStop.countDown();
            if(launch!=null)c.stopService(launch);
            if(activity!=null)ui(activity::finish);
        }
        finish(result,out);
    }
}
