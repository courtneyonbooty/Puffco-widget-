package com.zeus.peakwidget.tests;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;

/** New Control layouts and settings on production views. Synthetic telemetry; no commands sent. */
public final class ControlRedesignInstrument extends VividMotionInstrument {
    HandlerThread copies;Handler copyHandler;
    void capture(String name)throws Exception{
        Bitmap b=Bitmap.createBitmap(current.getWindow().getDecorView().getWidth(),current.getWindow().getDecorView().getHeight(),Bitmap.Config.ARGB_8888);CountDownLatch done=new CountDownLatch(1);int[] code={-1};ui(()->PixelCopy.request(current.getWindow(),b,r->{code[0]=r;done.countDown();},copyHandler));ok(done.await(5,TimeUnit.SECONDS)&&code[0]==PixelCopy.SUCCESS,"Native window captured: "+name);File folder=new File(getTargetContext().getFilesDir(),"redesign-qa");folder.mkdirs();try(FileOutputStream out=new FileOutputStream(new File(folder,"control-0160-"+name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}b.recycle();
    }
    View text(View root,String label){if(root instanceof TextView&&((TextView)root).getText().toString().equals(label))return root;if(root instanceof ViewGroup)for(int i=0;i<((ViewGroup)root).getChildCount();i++){View found=text(((ViewGroup)root).getChildAt(i),label);if(found!=null)return found;}return null;}
    View dialog(){for(View root:WindowInspector.getGlobalWindowViews())if(root.hasWindowFocus()&&root!=current.getWindow().getDecorView())return root;return null;}
    void render()throws Exception{ui(()->{try{set(sample,"seen",SystemClock.elapsedRealtime());invoke(current,"renderSnapshot",new Class[]{sample.getClass()},sample);}catch(Exception e){throw new RuntimeException(e);}});}
    void layout(String theme)throws Exception{
        prefs.edit().putString("theme",theme).putBoolean("show_control_details",false).commit();current=app("MainActivity","home");delay(700);ensureFocused(current.getWindow().getDecorView());render();
        ui(()->{try{
            Button[] nav=(Button[])get(current,"nav");String[] labels={"Control","Curves","Profiles","Analytics","Settings"};ok(nav.length==5,"All five tabs retained");for(int i=0;i<5;i++)ok(nav[i].getText().toString().equals(labels[i]),"Tab retained: "+labels[i]);
            View details=(View)get(current,"controlDetails"),ring=(View)get(current,"sessionRing");ok(details.getVisibility()==View.GONE,"Target/duration boxes are hidden by default");ok((Boolean)get(ring,"control"),"Control uses its larger ring geometry");ok(ring.getHeight()/current.getResources().getDisplayMetrics().density>=259,"Circle has a larger minimum drawing area");
            Switch stealth=(Switch)get(current,"stealthSwitch"),lantern=(Switch)get(current,"lanternSwitch");ok(!stealth.isChecked()&&stealth.isEnabled(),"Stealth switch reflects confirmed Off");ok(lantern.isChecked()&&lantern.isEnabled(),"Lantern switch reflects confirmed On");ok(((TextView)get(current,"lightingValue")).getText().toString().equals("Candle"),"Lighting value is separately aligned");
            View light=(View)get(current,"lightShortcut"),graph=(View)get(current,"graphShortcut");int[] lightAt=new int[2],graphAt=new int[2];light.getLocationInWindow(lightAt);graph.getLocationInWindow(graphAt);ok(graphAt[1]>=lightAt[1]+light.getHeight(),"Session graph sits directly below Lighting");ok(((Button)get(current,"connectionButton")).getText().toString().equals("⋮"),"Compact header retains device options");
            ok(((String)get(sample,"pending")).isEmpty(),"Rendering switches sends no command");
        }catch(Exception e){throw new RuntimeException(e);}});
        capture(theme+"-boxes-off");
        ui(()->{try{((Button[])get(current,"nav"))[4].performClick();invoke(current,"section",new Class[]{String.class},"App preferences");View setting=text(current.getWindow().getDecorView(),"Show target and duration");ok(setting instanceof Switch,"Target/duration option exists in App preferences");setting.performClick();ok(prefs.getBoolean("show_control_details",false),"Settings toggle saves immediately");((Button[])get(current,"nav"))[0].performClick();}catch(Exception e){throw new RuntimeException(e);}});delay(300);render();
        ui(()->{try{ok(((View)get(current,"controlDetails")).getVisibility()==View.VISIBLE,"Saved option reveals the existing boxes");ok(((TextView)get(current,"target")).getText().toString().contains("205"),"Target box retains the live target");ok(((TextView)get(current,"duration")).getText().toString().contains("00:30"),"Duration box retains the selected total");}catch(Exception e){throw new RuntimeException(e);}});capture(theme+"-boxes-on");
        ui(current::finish);current=app("MainActivity","home");delay(400);ui(()->{try{ok(((View)get(current,"controlDetails")).getVisibility()==View.VISIBLE,"Layout option survives Activity recreation");}catch(Exception e){throw new RuntimeException(e);}});
        if(theme.equals("dark")){
            set(sample,"stealth",1);render();ui(()->{try{ok(((Switch)get(current,"stealthSwitch")).isChecked(),"Stealth reflects later device readback");ok(!((Switch)get(current,"lanternSwitch")).isEnabled(),"Stealth blocks Lantern");}catch(Exception e){throw new RuntimeException(e);}});set(sample,"stealth",0);set(sample,"state",7);render();ui(()->{try{ok(((Button)get(current,"start")).getText().toString().equals("Stop")&&((Button)get(current,"start")).isEnabled(),"Active heat exposes direct Stop");ok(!((Switch)get(current,"lanternSwitch")).isEnabled(),"Active heat blocks Lantern writes");}catch(Exception e){throw new RuntimeException(e);}});set(sample,"state",5);render();
            ui(()->{try{((Button)get(current,"connectionButton")).performClick();}catch(Exception e){throw new RuntimeException(e);}});delay(200);ui(()->{try{View modal=dialog();ok(modal!=null&&text(modal,"Disconnect")!=null&&text(modal,"Device information")!=null,"Shared device menu retains both actions");save(modal,"control-device-menu");text(modal,"Close").performClick();}catch(Exception e){throw new RuntimeException(e);}});
            ActivityMonitor monitor=addMonitor("com.zeus.peakwidget.CurvesActivity",null,false);ui(()->{try{((View)get(current,"graphShortcut")).performClick();}catch(Exception e){throw new RuntimeException(e);}});Activity graph=waitForMonitorWithTimeout(monitor,5000);ok(graph!=null,"Session graph button opens the real graph page");if(graph!=null)ui(graph::finish);removeMonitor(monitor);delay(200);
        }
        ui(current::finish);current=null;
    }
    void widgets()throws Exception{
        Context c=getTargetContext();for(String receiver:new String[]{"PeakWidget","PeakQuickWidget"}){ActivityInfo info=c.getPackageManager().getReceiverInfo(new ComponentName(c,c.getPackageName()+"."+receiver),PackageManager.GET_META_DATA);ok(!info.exported,"Widget receiver remains private: "+receiver);ok(info.metaData.getInt("android.appwidget.provider")!=0,"Widget provider is registered: "+receiver);}
        prefs.edit().remove("widget_confirm_start").commit();PendingIntent direct=(PendingIntent)invoke(type("PeakWidget"),"command",new Class[]{Context.class,String.class,int.class,int.class},c,"start",0,981);
        PendingIntent normal=(PendingIntent)invoke(type("PeakWidget"),"guardStart",new Class[]{Context.class,int.class,sample.getClass(),PendingIntent.class},c,101,sample,direct);ok(direct.equals(normal),"Default widget Start remains the original direct action");prefs.edit().putBoolean("widget_confirm_start",true).commit();PendingIntent first=(PendingIntent)invoke(type("PeakWidget"),"guardStart",new Class[]{Context.class,int.class,sample.getClass(),PendingIntent.class},c,101,sample,direct),second=(PendingIntent)invoke(type("PeakWidget"),"guardStart",new Class[]{Context.class,int.class,sample.getClass(),PendingIntent.class},c,102,sample,direct);ok(first.isBroadcast()&&second.isBroadcast()&&!first.equals(second),"Opt-in two-tap intents remain scoped to each widget");prefs.edit().putBoolean("widget_confirm_start",false).commit();ok(((Integer)invoke(type("Haptics"),"level",new Class[]{Context.class},c))==0,"Vibration stays Off by default");
    }
    @Override public void onStart(){Bundle result=new Bundle();Field instance=null;try{
        copies=new HandlerThread("Control capture");copies.start();copyHandler=new Handler(copies.getLooper());prefs=getTargetContext().getSharedPreferences("peak_widget_private",0);prefs.edit().putBoolean("intro_seen",true).putBoolean("auto_updates",false).putBoolean("auto_reconnect",false).putBoolean("reduced_motion",true).putBoolean("motion_enabled",false).putBoolean("smoke_enabled",false).putBoolean("haptics",false).putInt("haptic_level",0).putString("accent_source","white").remove("theme_preset").putInt("curve_style",9).putString("favourites_v2","[{\"slot\":0},{\"slot\":1},{\"slot\":2}]").remove("selected_favourite_curve").commit();
        service=type("PeakService");fake=service.getConstructor().newInstance();instance=service.getDeclaredField("instance");instance.setAccessible(true);instance.set(null,fake);sample=fixture(1);set(sample,"state",5);set(sample,"temp",30f);set(sample,"curveActive",false);set(sample,"pending","");set(sample,"lighting","Candle flicker");set(sample,"lanternUntil",SystemClock.elapsedRealtime()+600000);
        heartbeat=new Handler(Looper.getMainLooper());keepFresh=()->{if(!alive)return;try{set(sample,"seen",SystemClock.elapsedRealtime());}catch(Exception e){throw new RuntimeException(e);}heartbeat.postDelayed(keepFresh,500);};heartbeat.post(keepFresh);
        layout("dark");layout("light");widgets();alive=false;heartbeat.removeCallbacks(keepFresh);instance.set(null,null);exportCaptures();result.putString("stream","PASS: "+checks+" native Control layout, optional boxes, persisted settings, mode gating, graph navigation, shared dialog and widget checks; no device commands sent\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){alive=false;if(heartbeat!=null&&keepFresh!=null)heartbeat.removeCallbacks(keepFresh);try{if(instance!=null)instance.set(null,null);exportCaptures();}catch(Exception ignored){}result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}finally{if(copies!=null)copies.quitSafely();}}
}
