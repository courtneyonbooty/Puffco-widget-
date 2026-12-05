package com.zeus.peakwidget.tests;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Native foreground-window and renderer checks with published telemetry fixtures; no BLE instance. */
public final class SessionSceneInstrument extends RedesignInstrument {
    Activity activity;
    Object state;
    @Override Object invoke(Object object,String name,Class<?>[] signature,Object... args)throws Exception {
        Class<?> cls=object instanceof Class?(Class<?>)object:object.getClass();
        while(cls!=null){try{Method method=cls.getDeclaredMethod(name,signature);method.setAccessible(true);return method.invoke(object instanceof Class?null:object,args);}catch(NoSuchMethodException e){cls=cls.getSuperclass();}}
        throw new NoSuchMethodException(name);
    }
    void sync(int phase,float elapsed,boolean connected)throws Exception {
        ui(()->{try{set(state,"state",phase);set(state,"elapsed",elapsed);set(state,"curveActive",false);set(state,"seen",SystemClock.elapsedRealtime());set(state,"connected",connected);set(state,"pending","");set(fake,"published",state);invoke(type("SessionScene"),"resumed",new Class[]{Activity.class},activity);if(activity.getClass().getSimpleName().equals("MainActivity"))invoke(activity,"renderSnapshot",new Class[]{state.getClass()},state);}catch(Exception e){throw new RuntimeException(e);}});
        waitForIdleSync();
    }
    boolean awake(Activity a){return (a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)!=0;}
    float level()throws Exception{return ((Number)getStatic(type("SessionScene"),"level")).floatValue();}
    Object getStatic(Class<?> cls,String name)throws Exception{Field field=cls.getDeclaredField(name);field.setAccessible(true);return field.get(null);}
    void capture(String name)throws Exception {ui(()->{try{save(activity.getWindow().getDecorView(),"scene-"+name);}catch(Exception e){throw new RuntimeException(e);}});}
    void controls()throws Exception {
        sync(5,0,true);ok(!awake(activity)&&level()==0,"Idle neither emits smoke nor holds screen");
        sync(7,0,true);ok(awake(activity)&&level()==0,"Heating holds screen with no smoke");capture("heating-no-smoke");
        sync(8,0,true);ok(awake(activity)&&level()<.1f,"Ready begins sparse");
        sync(8,4,true);ok(level()>=.5f&&level()<.7f,"Ready uses actual elapsed ramp");capture("ready-four-seconds");
        sync(8,12,true);ok(awake(activity)&&level()==1,"Ongoing Ready resumes full density");capture("ready-full-screen");
        // Dialog windows inherit the same foreground session flag.
        final AlertDialog[] dialog=new AlertDialog[1];ui(()->{try{Constructor<?> ctor=type("AppDialog$Builder").getDeclaredConstructor(Context.class);ctor.setAccessible(true);Object builder=ctor.newInstance(activity);invoke(builder,"setTitle",new Class[]{CharSequence.class},"Session controls");invoke(builder,"setMessage",new Class[]{CharSequence.class},"The active session continues while this dialog is open.");invoke(builder,"setNegativeButton",new Class[]{CharSequence.class,DialogInterface.OnClickListener.class},"Close",null);dialog[0]=(AlertDialog)invoke(builder,"show",new Class[]{});ok((dialog[0].getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)!=0,"Foreground dialog stays awake");dialog[0].dismiss();}catch(Exception e){throw new RuntimeException(e);}});
        set(fake,"sessionVisualsCancelled",true);((AtomicInteger)getStatic(service,"visualStops")).incrementAndGet();sync(8,12,true);ok(!awake(activity),"Stop immediately releases screen");
        sync(8,13,true);ok(!awake(activity),"Late Ready sample cannot undo Stop");
        set(fake,"sessionVisualsCancelled",false);sync(9,0,true);ok(!awake(activity),"Cooling uses normal timeout");
        sync(7,0,true);ok(awake(activity)&&level()==0,"Next heating reconciles without smoke");
        sync(8,12,false);ok(!awake(activity)&&level()==0,"Disconnect clears smoke and screen flag");
        sync(8,12,true);ui(()->{try{set(state,"seen",SystemClock.elapsedRealtime()-9000);invoke(type("SessionScene"),"resumed",new Class[]{Activity.class},activity);}catch(Exception e){throw new RuntimeException(e);}});ok(!awake(activity)&&level()==0,"Stale telemetry cannot hold display awake");
        sync(8,12,true);ui(()->{try{invoke(type("SessionScene"),"paused",new Class[]{Activity.class},activity);}catch(Exception e){throw new RuntimeException(e);}});ok(!awake(activity)&&level()==0,"Background releases flag and rendering");
        sync(8,12,true);ok(awake(activity)&&level()==1,"Foreground resume uses current elapsed");
        ui(()->{try{invoke(type("SessionScene"),"screenOff",new Class[]{});}catch(Exception e){throw new RuntimeException(e);}});ok(!awake(activity)&&level()==0,"Manual screen-off clears foreground effects");
        sync(5,0,false);
    }
    void preview()throws Exception {
        SharedPreferences p=getTargetContext().getSharedPreferences("peak_widget_private",0);String before=p.getAll().toString();int commands=((AtomicInteger)getStatic(service,"visualStops")).get();
        ui(()->{try{invoke(type("SessionScene"),"preview",new Class[]{Activity.class},activity);}catch(Exception e){throw new RuntimeException(e);}});waitForIdleSync();
        ok(!awake(activity),"A local preview never holds the display awake");
        ui(()->{try{Field field=type("SessionScene").getDeclaredField("previewBegan");field.setAccessible(true);field.setLong(null,SystemClock.elapsedRealtime()-8000);invoke(type("SessionScene"),"updatePreview",new Class[]{Activity.class,long.class},activity,SystemClock.elapsedRealtime());}catch(Exception e){throw new RuntimeException(e);}});capture("local-preview-current-screen");
        ok(texts(activity.getWindow().getDecorView()).contains("Stop preview"),"Stop preview remains visible and accessible");
        ok(p.getAll().toString().equals(before)&&commands==((AtomicInteger)getStatic(service,"visualStops")).get(),"Preview changes no persisted settings or device command counter");
        ui(()->{try{invoke(type("SessionScene"),"stopPreview",new Class[]{});invoke(type("SessionScene"),"updatePreview",new Class[]{Activity.class,long.class},activity,SystemClock.elapsedRealtime()+2600);}catch(Exception e){throw new RuntimeException(e);}});
        ok(!(Boolean)invoke(type("SessionScene"),"previewing",new Class[]{}),"Stop preview removes overlay and timer");
    }
    void widgets()throws Exception {
        SharedPreferences p=getTargetContext().getSharedPreferences("peak_widget_private",0);p.edit().putBoolean("smoke_widgets",true).commit();
        for(int phase:new int[]{7,8,9})for(int family=0;family<families.length;family++) {
            final int f=family;Object snapshot=fixture(1);set(snapshot,"state",phase);set(snapshot,"elapsed",12f);set(snapshot,"seen",SystemClock.elapsedRealtime());
            ui(()->{try{RemoteViews rv=(RemoteViews)invoke(type("PeakWidget"),"atSize",new Class[]{Context.class,snapshot.getClass(),float.class,float.class,int.class},getTargetContext(),snapshot,(float)sizes[f][0],(float)sizes[f][1],100+f);View root=rv.apply(getTargetContext(),new FrameLayout(getTargetContext()));float d=getTargetContext().getResources().getDisplayMetrics().density;root.measure(View.MeasureSpec.makeMeasureSpec(Math.round(sizes[f][0]*d),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(Math.round(sizes[f][1]*d),View.MeasureSpec.EXACTLY));root.layout(0,0,root.getMeasuredWidth(),root.getMeasuredHeight());View mist=root.findViewById(getTargetContext().getResources().getIdentifier("session_mist","id",getTargetContext().getPackageName()));ok(mist.getVisibility()==(phase==8?View.VISIBLE:View.GONE),"Widget mist only after confirmed Ready");ok(root.getClipToOutline(),"Widget smoke clips to rounded bounds");bounds(root);if(phase==8)save(root,"scene-widget-"+families[f]);}catch(Exception e){throw new RuntimeException(e);}});
        }
    }
    double luminance(int color){double[] linear=new double[3];for(int i=0;i<3;i++){double value=((color>>(16-i*8))&255)/255d;linear[i]=value<=.04045?value/12.92:Math.pow((value+.055)/1.055,2.4);}return linear[0]*.2126+linear[1]*.7152+linear[2]*.0722;}
    double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    void smokeContrast()throws Exception {
        Context context=getTargetContext();SharedPreferences prefs=context.getSharedPreferences("peak_widget_private",0);
        for(String palette:new String[]{"dark","Lilac","light"}){
            SharedPreferences.Editor editor=prefs.edit().putString("theme",palette.equals("light")?"light":"dark");if(palette.equals("Lilac"))editor.putString("theme_preset",palette);else editor.remove("theme_preset");editor.commit();
            Object colors=invoke(type("Ui"),"colors",new Class[]{Context.class},context);int color=(Integer)invoke(type("SessionSmoke"),"color",new Class[]{Context.class},context);float limit=(Float)invoke(type("SessionSmoke"),"opacityLimit",new Class[]{Context.class},context);
            ok(limit>=0&&limit<=.3f,"Palette readability cap is bounded");
            Constructor<?> ctor=type("FullSmokeRenderer").getDeclaredConstructor();ctor.setAccessible(true);Object renderer=ctor.newInstance();
            for(String role:new String[]{"bg","surface","well"}){int base=(Integer)get(colors,role);Bitmap bitmap=Bitmap.createBitmap(30,60,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);canvas.drawColor(base);invoke(renderer,"draw",new Class[]{Canvas.class,float.class,float.class,float.class,float.class,int.class,float.class,float.class},canvas,30f,60f,1f,.85f,color,5f,limit);
                for(String textRole:new String[]{"ink","secondary"}){int ink=(Integer)get(colors,textRole);double required=Math.min(4.5,contrast(ink,base));double minimum=100;for(int y=0;y<60;y++)for(int x=0;x<30;x++)minimum=Math.min(minimum,contrast(ink,bitmap.getPixel(x,y)));ok(minimum+.04>=required,"Dense smoke preserves "+palette+" "+textRole+" contrast on "+role);}
                bitmap.recycle();
            }
        }
        prefs.edit().putString("theme","dark").remove("theme_preset").commit();
    }
    @Override public void onStart(){Bundle result=new Bundle();try {
        SharedPreferences p=getTargetContext().getSharedPreferences("peak_widget_private",0);p.edit().putBoolean("intro_seen",true).putBoolean("auto_updates",false).putBoolean("auto_reconnect",false).putBoolean("reduced_motion",true).putBoolean("smoke_enabled",true).putBoolean("smoke_app",true).putString("theme","dark").remove("theme_preset").commit();
        service=type("PeakService");fake=service.getConstructor().newInstance();Field instance=service.getDeclaredField("instance");instance.setAccessible(true);instance.set(null,fake);state=fixture(1);activity=app("MainActivity","home");controls();preview();widgets();smokeContrast();
        ui(activity::finish);instance.set(null,null);exportCaptures();result.putString("stream","PASS: "+checks+" native session flags, shared full-screen smoke, local preview, stale/Stop/background cleanup and all eight widget bounds checks; fixture data, no BLE\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));try{exportCaptures();}catch(Exception ignored){}finish(Activity.RESULT_CANCELED,result);}}
}
