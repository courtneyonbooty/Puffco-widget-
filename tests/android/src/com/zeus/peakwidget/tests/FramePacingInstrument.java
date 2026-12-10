package com.zeus.peakwidget.tests;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Measures actual production-window frames; screenshots use PixelCopy, never software View.draw. */
public final class FramePacingInstrument extends VividMotionInstrument {
    String label="candidate";HandlerThread metricsThread;Handler metricsHandler;final JSONArray measurements=new JSONArray();
    @Override public void onCreate(Bundle args){if(args!=null)label=args.getString("label","candidate");super.onCreate(args);}
    double percentile(ArrayList<Long> data,double q){Collections.sort(data);return data.get(Math.max(0,(int)Math.ceil(data.size()*q)-1))/1_000_000d;}
    void measure(Window window,String scene)throws Exception{
        ArrayList<Long> draw=new ArrayList<>(),total=new ArrayList<>();int[] drops={0};
        ui(()->{try{status("FRAME_STATE "+scene+" hardware="+window.getDecorView().isHardwareAccelerated()+" active="+invoke(type("AppVisuals"),"active",new Class[]{Context.class},current)+" reduced="+invoke(type("AppVisuals"),"reduced",new Class[]{Context.class},current)+" callbacks="+callbacks(background(current)));}catch(Exception e){throw new RuntimeException(e);}});
        Window.OnFrameMetricsAvailableListener listener=(w,m,d)->{synchronized(draw){draw.add(m.getMetric(FrameMetrics.DRAW_DURATION));total.add(m.getMetric(FrameMetrics.TOTAL_DURATION));drops[0]+=d;}};
        ui(()->window.addOnFrameMetricsAvailableListener(listener,metricsHandler));delay(8000);ui(()->window.removeOnFrameMetricsAvailableListener(listener));
        synchronized(draw){ok(draw.size()>=1,"Actual window delivered frame metrics: "+scene+"; count="+draw.size());JSONObject stats=new JSONObject();stats.put("scene",scene);stats.put("frames",draw.size());stats.put("drawMedianMs",percentile(draw,.5));stats.put("drawP95Ms",percentile(draw,.95));stats.put("totalMedianMs",percentile(total,.5));stats.put("totalP95Ms",percentile(total,.95));stats.put("listenerDrops",drops[0]);measurements.put(stats);status(label+" "+stats);}
    }
    void capture(Window window,String name)throws Exception{
        final Bitmap[] bitmap={null};ui(()->bitmap[0]=Bitmap.createBitmap(window.getDecorView().getWidth(),window.getDecorView().getHeight(),Bitmap.Config.ARGB_8888));
        CountDownLatch latch=new CountDownLatch(1);int[] result={-1};ui(()->PixelCopy.request(window,bitmap[0],r->{result[0]=r;latch.countDown();},metricsHandler));ok(latch.await(5,TimeUnit.SECONDS)&&result[0]==PixelCopy.SUCCESS,"Real GPU window capture: "+name);
        File folder=new File(getTargetContext().getFilesDir(),"redesign-qa");folder.mkdirs();try(FileOutputStream out=new FileOutputStream(new File(folder,label+"-"+name+".png"))){bitmap[0].compress(Bitmap.CompressFormat.PNG,100,out);}bitmap[0].recycle();
    }
    @Override public void onStart(){Bundle result=new Bundle();Field instance=null;Dialog gallery=null;try{
        metricsThread=new HandlerThread("Native frame metrics");metricsThread.start();metricsHandler=new Handler(metricsThread.getLooper());
        prefs=getTargetContext().getSharedPreferences("peak_widget_private",0);prefs.edit().putBoolean("intro_seen",true).putBoolean("auto_updates",false).putBoolean("auto_reconnect",false).putBoolean("reduced_motion",false).putBoolean("motion_enabled",true).putInt("motion_preset",0).putInt("motion_amount",2).putInt("motion_speed",1).putBoolean("smoke_enabled",false).putString("theme","dark").remove("theme_preset").putString("accent_source","white").putInt("curve_style",9).commit();
        service=type("PeakService");fake=service.getConstructor().newInstance();instance=service.getDeclaredField("instance");instance.setAccessible(true);instance.set(null,fake);sample=fixture(1);set(sample,"state",5);set(sample,"temp",30f);set(sample,"curveActive",false);set(sample,"pending","");
        heartbeat=new Handler(Looper.getMainLooper());keepFresh=()->{if(!alive)return;try{set(sample,"seen",SystemClock.elapsedRealtime());}catch(Exception e){throw new RuntimeException(e);}heartbeat.postDelayed(keepFresh,500);};heartbeat.post(keepFresh);
        current=app("MainActivity","home");delay(1000);ensureFocused(current.getWindow().getDecorView());
        for(int preset:new int[]{0,7}){select(preset);if(label.equals("candidate")&&preset==7){long until=SystemClock.elapsedRealtime()+20000;while(SystemClock.elapsedRealtime()<until){Object source=get(get(background(current),"painter"),"smokeSource");if(source!=null&&(Long)get(source,"completedJobs")>0)break;delay(200);}Object source=get(get(background(current),"painter"),"smokeSource");if((Long)get(source,"completedJobs")==0)for(java.util.Map.Entry<Thread,StackTraceElement[]> thread:Thread.getAllStackTraces().entrySet())if(thread.getKey().getName().equals("Puffco-smoke"))status("SMOKE_STACK "+java.util.Arrays.toString(thread.getValue()));status("SMOKE_STATE jobs="+get(source,"completedJobs")+" running="+get(source,"running")+" active="+get(source,"active")+" generation="+get(source,"generation"));}measure(current.getWindow(),"main-"+preset);capture(current.getWindow(),"main-"+preset);if(label.equals("candidate")){Object painter=get(background(current),"painter");ok((Long)get(painter,"hardwareDraws")>1,"Production background uses hardware display list");if(preset==7){Object source=get(painter,"smokeSource");ok(!(Boolean)get(source,"computedOnMain"),"Smoke calculations stay off the main thread");ok((Long)get(source,"completedJobs")>0,"Worker produced actual smoke textures");}}}
        if(label.equals("candidate")){
            for(int i=0;i<10;i++){select(i);Object p=get(background(current),"painter");final int preset=i;ui(()->{try{ok((Integer)get(p,"gpuPreset")==preset,"Every theme records its own GPU scene: "+preset);}catch(Exception e){throw new RuntimeException(e);}});}
            prefs.edit().putBoolean("reduced_motion",true).commit();ui(()->{try{refresh();}catch(Exception e){throw new RuntimeException(e);}});delay(400);long stopped=callbacks(background(current));delay(700);ok(callbacks(background(current))-stopped<=1,"Reduced motion suspends display callbacks");prefs.edit().putBoolean("reduced_motion",false).commit();
        }
        final Dialog[] dialog={null};ui(()->{try{dialog[0]=(Dialog)invoke(type("AppearanceGallery"),"show",new Class[]{Activity.class,boolean.class,Runnable.class},current,false,(Runnable)()->{});}catch(Exception e){throw new RuntimeException(e);}});gallery=dialog[0];delay(700);View root=gallery.getWindow().getDecorView();ensureFocused(root);
        if(label.equals("candidate")){ui(()->{ArrayList<String> labels=texts(root);ok(labels.indexOf("Dark themes")<labels.indexOf("Light themes")&&labels.indexOf("Light themes")<labels.indexOf("Animated app themes"),"Theme order is Dark, Light, Animated");});}
        Button animated=namedButton(root,"Animated (10)");ok(animated!=null,"Gallery animated filter is present");ui(animated::performClick);delay(400);ScrollView list=scroll(root);ui(()->list.scrollTo(0,list.getChildAt(0).getHeight()));delay(700);measure(gallery.getWindow(),"gallery-bottom");capture(gallery.getWindow(),"gallery-bottom");
        Object held=background(current);long behind=callbacks(held);delay(500);ok(callbacks(held)-behind<=1,"Covered page does not animate behind theme dialog");View last=findPreview(root,9);ok(last!=null,"Last preview exists");long count=(Long)get(last,"animationCallbacks");awaitPreview(last,count,"Visible gallery tiles continue on their own");
        JSONObject report=new JSONObject();report.put("label",label);report.put("syntheticDevice",true);report.put("physicalDeviceTested",false);report.put("metrics",measurements);File reportFile=new File(getTargetContext().getFilesDir(),"redesign-qa/"+label+"-frame-metrics.json");try(FileOutputStream out=new FileOutputStream(reportFile)){out.write(report.toString(2).getBytes("UTF-8"));}
        final Dialog close=gallery;ui(close::dismiss);gallery=null;alive=false;heartbeat.removeCallbacks(keepFresh);ui(current::finish);instance.set(null,null);exportCaptures();result.putString("stream","PASS: "+checks+" actual-window frame metrics, GPU path, smoke worker, lifecycle and theme ordering checks; synthetic device, no BLE\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){alive=false;if(heartbeat!=null&&keepFresh!=null)heartbeat.removeCallbacks(keepFresh);try{if(instance!=null)instance.set(null,null);if(gallery!=null){final Dialog close=gallery;ui(close::dismiss);}exportCaptures();}catch(Exception ignored){}result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}finally{if(metricsThread!=null)metricsThread.quitSafely();}}
}
