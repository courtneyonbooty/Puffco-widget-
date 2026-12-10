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

/** Actual native scheduling plus controlled renderer comparisons. No BLE client. */
public class VividMotionInstrument extends RedesignInstrument {
    String mode="check";int requestedPreset;
    Activity current;Object sample;SharedPreferences prefs;
    Handler heartbeat;Runnable keepFresh;boolean alive=true;
    @Override public void onCreate(Bundle args){if(args!=null){mode=args.getString("mode","check");requestedPreset=Integer.parseInt(args.getString("preset","0"));}super.onCreate(args);}
    Object create(String name)throws Exception{Constructor<?> ctor=type(name).getDeclaredConstructor();ctor.setAccessible(true);return ctor.newInstance();}
    Object background(Activity a){return ((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0).getBackground();}
    long callbacks(Object background)throws Exception{return (Long)get(background,"frameCallbacks");}
    void awaitCallbacks(Object background,long before,String message)throws Exception{
        long until=SystemClock.elapsedRealtime()+6000;
        while(SystemClock.elapsedRealtime()<until){final long[] value={0};ui(()->{try{value[0]=callbacks(background);}catch(Exception e){throw new RuntimeException(e);}});if(value[0]>before+1){ok(true,message);return;}delay(100);}
        final String[] state={""};ui(()->{try{state[0]=" callbacks="+callbacks(background)+" from="+before+" active="+invoke(type("AppVisuals"),"active",new Class[]{Context.class},current)+" reduced="+invoke(type("AppVisuals"),"reduced",new Class[]{Context.class},current)+" visible="+invoke(background,"visible",new Class[]{})+" currentBackground="+(background(current)==background);}catch(Exception e){state[0]=e.toString();}});ok(false,message+state[0]);
    }
    void awaitPreview(View preview,long before,String message)throws Exception{
        long until=SystemClock.elapsedRealtime()+6000;
        while(SystemClock.elapsedRealtime()<until){final long[] value={0};ui(()->{try{value[0]=(Long)get(preview,"animationCallbacks");}catch(Exception e){throw new RuntimeException(e);}});if(value[0]>before){ok(true,message);return;}delay(100);}
        final String[] state={""};ui(()->{try{state[0]=" callbacks="+get(preview,"animationCallbacks")+" from="+before+" visible="+preview.getGlobalVisibleRect(new Rect())+" focus="+preview.hasWindowFocus()+" attached="+preview.isAttachedToWindow()+" renders="+get(preview,"renderedFrames");}catch(Exception e){state[0]=e.toString();}});ok(false,message+state[0]);
    }
    void refresh()throws Exception{invoke(type("AppVisuals"),"refresh",new Class[]{});}
    void delay(long millis){SystemClock.sleep(millis);}
    void status(String text){Bundle progress=new Bundle();progress.putString("stream",text+"\n");sendStatus(0,progress);}
    String windowFocus()throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(getUiAutomation().executeShellCommand("dumpsys window"))){byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1)bytes.write(buffer,0,n);}
        String focus="No window focus reported";for(String line:bytes.toString("UTF-8").split("\n"))if(line.contains("mCurrentFocus="))focus=line.trim();return focus;
    }
    void ensureFocused(View target)throws Exception{
        android.accessibilityservice.AccessibilityServiceInfo info=getUiAutomation().getServiceInfo();info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;getUiAutomation().setServiceInfo(info);
        for(int attempt=0;attempt<8;attempt++){
            final boolean[] focused={false};ui(()->focused[0]=target.hasWindowFocus()&&target.isShown());if(focused[0])return;
            String focus=windowFocus();
            if(focus.contains("Application Not Responding:")){
                if(!focus.contains("com.android.systemui")&&!focus.contains("com.android.launcher3"))throw new AssertionError("App ANR is never dismissed: "+focus);
                android.view.accessibility.AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();
                if(root!=null){java.util.List<android.view.accessibility.AccessibilityNodeInfo> close=root.findAccessibilityNodeInfosByViewId("android:id/aerr_close");if(!close.isEmpty()){status("DISMISSED_EMULATOR_SYSTEM_ANR: "+focus);close.get(0).performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK);}}
            }
            delay(1000);
        }
        throw new AssertionError("Native window never obtained focus: "+windowFocus());
    }
    void sample(int index)throws Exception{
        final int preset=index;
        ui(()->{try{
            Object painter=create("VividMotionPainter");Bitmap first=Bitmap.createBitmap(320,650,Bitmap.Config.ARGB_8888);Bitmap later=Bitmap.createBitmap(320,650,Bitmap.Config.ARGB_8888);
            Class[] sig={Canvas.class,int.class,int.class,int.class,double.class,float.class,boolean.class};
            invoke(painter,"draw",sig,new Canvas(first),320,650,preset,4d,1f,false);invoke(painter,"draw",sig,new Canvas(later),320,650,preset,6d,1f,false);
            ok(!first.sameAs(later),"Native background moves across real seconds: "+preset);
            File folder=new File(getTargetContext().getFilesDir(),"redesign-qa");folder.mkdirs();
            try(FileOutputStream out=new FileOutputStream(new File(folder,"after-vivid-reference-"+preset+".png"))){first.compress(Bitmap.CompressFormat.PNG,100,out);}
            first.recycle();later.recycle();
        }catch(Exception e){throw new RuntimeException(e);}});
    }
    View findPreview(View v,int preset)throws Exception{
        if(v.getClass().getName().endsWith("VisualSettingsActivity$MotionPreview")&&(Integer)get(v,"preset")==preset)return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View found=findPreview(((ViewGroup)v).getChildAt(i),preset);if(found!=null)return found;}return null;
    }
    ScrollView scroll(View v){if(v instanceof ScrollView)return (ScrollView)v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){ScrollView found=scroll(((ViewGroup)v).getChildAt(i));if(found!=null)return found;}return null;}
    Button namedButton(View v,String label){if(v instanceof Button&&((Button)v).getText().toString().equals(label))return (Button)v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){Button found=namedButton(((ViewGroup)v).getChildAt(i),label);if(found!=null)return found;}return null;}
    void select(int index)throws Exception{prefs.edit().putInt("motion_preset",index).commit();ui(()->{try{refresh();}catch(Exception e){throw new RuntimeException(e);}});delay(400);}
    @Override public void onStart(){Bundle result=new Bundle();Field instance=null;try{
        prefs=getTargetContext().getSharedPreferences("peak_widget_private",0);
        prefs.edit().putBoolean("intro_seen",true).putBoolean("auto_updates",false).putBoolean("auto_reconnect",false).putBoolean("reduced_motion",false).putBoolean("motion_enabled",true).putInt("motion_preset",requestedPreset).putInt("motion_amount",2).putInt("motion_speed",1).putBoolean("smoke_enabled",false).putString("theme","dark").remove("theme_preset").putString("accent_source","white").putInt("curve_style",9).commit();
        service=type("PeakService");fake=service.getConstructor().newInstance();instance=service.getDeclaredField("instance");instance.setAccessible(true);instance.set(null,fake);sample=fixture(1);set(sample,"state",5);set(sample,"temp",30f);set(sample,"curveActive",false);set(sample,"pending","");
        heartbeat=new Handler(Looper.getMainLooper());keepFresh=()->{if(!alive)return;try{set(sample,"seen",SystemClock.elapsedRealtime());}catch(Exception e){throw new RuntimeException(e);}heartbeat.postDelayed(keepFresh,500);};heartbeat.post(keepFresh);
        if(mode.equals("light"))prefs.edit().putString("theme_preset","Frosted Peach").commit();
        current=app("MainActivity","home");delay(1200);ensureFocused(current.getWindow().getDecorView());
        if(mode.equals("light")){
            ui(()->{try{save(current.getWindow().getDecorView(),"vivid-light");}catch(Exception e){throw new RuntimeException(e);}});
        }else if(mode.equals("record")){
            ui(()->{try{save(current.getWindow().getDecorView(),"vivid-app-"+requestedPreset);}catch(Exception e){throw new RuntimeException(e);}});
            Bundle status=new Bundle();status.putString("stream","VIVID_READY:"+requestedPreset+"\n");sendStatus(0,status);delay(19000);
        }else{
            Object background=background(current);
            for(int i=0;i<10;i++){
                select(i);long before=callbacks(background);
                awaitCallbacks(background,before,"Production background has autonomous native frame callbacks: "+i);
                sample(i);
                final int preset=i;ui(()->{try{save(current.getWindow().getDecorView(),"vivid-app-"+preset);}catch(Exception e){throw new RuntimeException(e);}});
                status("CHECKED_PRESET "+i);
            }
            prefs.edit().putBoolean("reduced_motion",true).commit();ui(()->{try{refresh();}catch(Exception e){throw new RuntimeException(e);}});delay(500);long stopped=callbacks(background);delay(900);ok(callbacks(background)-stopped<=1,"Reduced motion stops decorative callbacks");
            prefs.edit().putBoolean("reduced_motion",false).commit();ui(()->{try{refresh();}catch(Exception e){throw new RuntimeException(e);}});long resumed=callbacks(background);awaitCallbacks(background,resumed,"Preference change restarts actual native playback");
            ok(prefs.getString("accent_source","").equals("white")&&prefs.getInt("curve_style",-1)==9,"App motion preserves explicit white ring and graph selection");
            prefs.edit().putBoolean("motion_enabled",false).commit();ui(()->{try{refresh();}catch(Exception e){throw new RuntimeException(e);}});delay(500);long disabled=callbacks(background);delay(800);ok(callbacks(background)-disabled<=1,"Master Off suspends decorative scheduling");ok(prefs.getInt("motion_preset",-1)==9,"Off retains selected preset");
            prefs.edit().putBoolean("motion_enabled",true).putString("theme_preset","Frosted Peach").commit();ui(current::finish);current=app("MainActivity","home");delay(1000);ui(()->{try{save(current.getWindow().getDecorView(),"vivid-light");current.finish();}catch(Exception e){throw new RuntimeException(e);}});
            prefs.edit().remove("theme_preset").commit();current=app("MainActivity","home");final Dialog[] dialog={null};ui(()->{try{dialog[0]=(Dialog)invoke(type("AppearanceGallery"),"show",new Class[]{Activity.class,boolean.class,Runnable.class},current,false,(Runnable)()->{});}catch(Exception e){throw new RuntimeException(e);}});delay(1000);
            View gallery=dialog[0].getWindow().getDecorView();ensureFocused(gallery);Button animated=namedButton(gallery,"Animated (10)");ok(animated!=null,"Normal theme picker exposes animated section");ui(animated::performClick);delay(1000);ScrollView list=scroll(gallery);ok(list!=null,"Actual gallery scroll view exists");
            ui(()->list.scrollTo(0,list.getChildAt(0).getHeight()));delay(1000);View last=findPreview(gallery,9);final boolean[] visible={false};ui(()->visible[0]=last!=null&&last.getGlobalVisibleRect(new Rect()));ok(visible[0],"Last animated tile enters viewport; scroll="+list.getScrollY()+" viewport="+list.getHeight()+" content="+list.getChildAt(0).getHeight());long before=(Long)get(last,"animationCallbacks");awaitPreview(last,before,"Scrolled-in gallery tile autonomously resumes");
            ui(()->list.scrollTo(0,0));delay(700);ui(()->list.scrollTo(0,list.getChildAt(0).getHeight()));delay(700);long returned=(Long)get(last,"animationCallbacks");awaitPreview(last,returned,"Tile resumes after scrolling away and back");
            final Object heldPainter=get(background(current),"painter");final double[] heldFrame={0,0};final double[] clockBefore={0},clockAfter={0};ui(()->{try{ok(!(Boolean)invoke(type("AppVisuals"),"active",new Class[]{Context.class},current),"Theme dialog suspends the page behind it");clockBefore[0]=(Double)invoke(type("AppVisuals"),"seconds",new Class[]{Context.class},current);heldFrame[0]=(Double)invoke(heldPainter,"sceneTime",new Class[]{});}catch(Exception e){throw new RuntimeException(e);}});delay(1000);ui(()->{try{clockAfter[0]=(Double)invoke(type("AppVisuals"),"seconds",new Class[]{Context.class},current);heldFrame[1]=(Double)invoke(heldPainter,"sceneTime",new Class[]{});}catch(Exception e){throw new RuntimeException(e);}});ok(clockAfter[0]-clockBefore[0]>.3,"Actual modal gallery keeps the shared animation clock moving");ok(Double.isFinite(heldFrame[0])&&heldFrame[0]==heldFrame[1],"Underlying background retains its cached frame while gallery time advances");ui(dialog[0]::dismiss);
        }
        alive=false;if(heartbeat!=null)heartbeat.removeCallbacks(keepFresh);if(current!=null)ui(current::finish);instance.set(null,null);exportCaptures();result.putString("stream","PASS: "+checks+" native vivid-theme playback, sampled parity, setting/lifecycle and gallery checks; no BLE client\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){alive=false;if(heartbeat!=null&&keepFresh!=null)heartbeat.removeCallbacks(keepFresh);try{if(instance!=null)instance.set(null,null);exportCaptures();}catch(Exception ignored){}result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}}
}
