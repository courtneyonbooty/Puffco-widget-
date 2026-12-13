package com.zeus.peakwidget.tests;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.os.*;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import org.json.*;

/** Runs only on a disposable emulator. Uses real views, IME, preferences and session accounting. */
public final class AnalyticsFlowInstrument extends RedesignInstrument {
    private static final String ADDRESS="AA:BB:CC:DD:EE:43";
    private SharedPreferences prefs;
    private String key;
    private Context context;
    private Activity a;
    private Object state;
    private View root,nav,sections;
    private FrameLayout pager;
    private interface Check {void run()throws Exception;}
    private void check(Check work){ui(()->{try{work.run();}catch(Exception e){throw new RuntimeException(e);}});}
    private void waitUi(){SystemClock.sleep(450);waitForIdleSync();}
    private void shot(String name)throws Exception{
        Bitmap image=getUiAutomation().takeScreenshot();
        if(image==null)return;
        try(OutputStream file=context.openFileOutput("flow-"+name+".png",0)){
            image.compress(Bitmap.CompressFormat.PNG,100,file);
        }
        image.recycle();
    }
    private void log(String msg){android.util.Log.i("FlowQA",msg);}
    private View find(View v,String title){
        if(v instanceof TextView&&title.contentEquals(((TextView)v).getText()))return v;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                View child=find(group.getChildAt(i),title);
                if(child!=null)return child;
            }
        }
        return null;
    }
    private View dialogView(String text){
        for(View view:WindowInspector.getGlobalWindowViews()){
            if(view==a.getWindow().getDecorView()||!view.isShown())continue;
            View match=find(view,text);
            if(match!=null)return match;
        }
        return null;
    }
    private void click(String tag){check(()->{
        View v=root.findViewWithTag(tag);
        ok(v!=null&&v.isEnabled()&&v.performClick(),"Click "+tag);
    });}
    private void slide(String tag,int direction)throws Exception{
        check(()->{
            View before=pager.getChildAt(0);
            int top=sections.getTop(),bottom=nav.getTop();
            sections.findViewWithTag(tag).performClick();
            ok(pager.getChildCount()==2,"Two sliding panels "+tag);
            View after=pager.getChildAt(1);
            ok(after.getTranslationX()==direction*pager.getWidth(),"Incoming side "+tag);
            ValueAnimator motion=(ValueAnimator)get(pager,"slide");
            motion.setCurrentFraction(.4f);
            ok(before.getTranslationX()*direction<0&&after.getTranslationX()*direction>0,"Opposing positions "+tag);
            ok(Math.abs(before.getTranslationX()-after.getTranslationX())==pager.getWidth(),"No seam "+tag);
            ok(get(a,"root")==root&&get(a,"nav")==nav&&get(a,"sections")==sections,"Same chrome");
            ok(root.getTranslationX()==0&&sections.getTranslationX()==0&&nav.getTranslationX()==0,"Fixed tabs");
            ok(top==sections.getTop()&&bottom==nav.getTop(),"No vertical motion");
        });
        awaitSettle();
        check(()->{
            ok(sections.findViewWithTag(tag).isSelected(),"Active tab "+tag);
            ok(pager.getChildCount()==1&&pager.getChildAt(0).getTranslationX()==0,"Settled "+tag);
        });
    }
    private void awaitSettle()throws Exception{
        long timeout=SystemClock.elapsedRealtime()+14000;
        boolean[] done={false};
        while(SystemClock.elapsedRealtime()<timeout){
            waitUi();check(()->done[0]=get(pager,"slide")==null);
            if(done[0])return;
        }
        throw new AssertionError("Tab failed to settle");
    }
    private void paging()throws Exception{
        a=app("InsightsActivity",null);waitUi();
        root=(View)get(a,"root");nav=(View)get(a,"nav");sections=(View)get(a,"sections");pager=(FrameLayout)get(a,"pager");
        check(()->{
            ok(pager.getTop()==sections.getBottom()&&pager.getBottom()<=nav.getTop(),"Clipped panel viewport");
            find(root,"Month").performClick();
        });
        waitUi();slide("battery",1);click("week");waitUi();
        slide("chamber",1);slide("battery",-1);
        ok("week".equals(get(a,"page")),"Battery range retained");
        slide("sessions",-1);ok(find(root,"Month").isSelected(),"Session range retained");
        slide("chamber",1);slide("sessions",-1);
        check(()->{
            for(String name:new String[]{"chamber","sessions","battery","chamber","chamber"})
                sections.findViewWithTag(name).performClick();
            ok(pager.getChildCount()<=2,"No stale panels");
        });
        awaitSettle();
        prefs.edit().putBoolean("reduced_motion",true).commit();
        click("sessions");click("chamber");
        check(()->ok(get(pager,"slide")==null&&pager.getChildCount()==1&&sections.findViewWithTag("chamber").isSelected(),"Reduced motion"));
        log("All six directions, interruption and reduced motion passed");
    }
    private void edit()throws Exception{
        click("replace");click("name");
        EditText[] box={null};
        long timeout=SystemClock.elapsedRealtime()+17000;
        boolean[] keyboard={false};
        while(!keyboard[0]&&SystemClock.elapsedRealtime()<timeout){
            waitUi();
            check(()->{
                for(View view:WindowInspector.getGlobalWindowViews()){
                    if(!(view.findFocus() instanceof EditText))continue;
                    box[0]=(EditText)view.findFocus();
                    WindowInsets insets=view.getRootWindowInsets();
                    if(insets!=null&&insets.isVisible(WindowInsets.Type.ime()))keyboard[0]=true;
                }
            });
        }
        shot("name");
        ok(box[0]!=null&&box[0].hasWindowFocus(),"Chamber name editor focused");
        ok(keyboard[0],"Android IME opened");
        check(()->{
            box[0].setText("  ");dialogView("Save").performClick();
            ok(box[0].getError()!=null,"Blank name remains editable");
            box[0].setText("My Onyx");
            box[0].onEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        });
        waitUi();ok("My Onyx".equals(get(a,"newName")),"Done saved name");
        click("name");waitUi();check(()->dialogView("Cancel").performClick());
        ok("My Onyx".equals(get(a,"newName")),"Cancel kept name");
        click("back");log("Keyboard, Done, validation and Cancel passed");
    }
    private void changeState(int phase)throws Exception{
        set(state,"state",phase);set(state,"seen",SystemClock.elapsedRealtime());
        invoke(type("AnalyticsStore"),"observe",new Class[]{Context.class,state.getClass(),boolean.class},context,state,false);
    }
    private boolean due()throws Exception{
        return invoke(type("ChamberCare"),"due",new Class[]{Context.class,state.getClass()},context,state)!=null;
    }
    private JSONObject data()throws Exception{return new JSONObject(prefs.getString(key,"{}"));}
    private void redraw()throws Exception{
        set(state,"seen",SystemClock.elapsedRealtime());
        check(()->invoke(a,"renderSnapshot",new Class[]{state.getClass()},state));
    }
    private void widget(String expected)throws Exception{
        check(()->{
            set(state,"seen",SystemClock.elapsedRealtime());
            RemoteViews v=(RemoteViews)invoke(type("PeakWidget"),"create",new Class[]{Context.class,state.getClass(),int.class},context,state,1);
            View view=v.apply(context,new android.appwidget.AppWidgetHostView(context));
            TextView action=view.findViewById(context.getResources().getIdentifier("start","id",context.getPackageName()));
            ok(expected.contentEquals(action.getText()),"Widget "+expected+" got "+action.getText());
        });
    }
    private void cleaning()throws Exception{
        ui(a::finish);
        changeState(5);changeState(7);changeState(8);changeState(8);changeState(5);
        JSONObject log=data();log.getJSONArray("chambers").getJSONObject(0).put("interval",2);
        prefs.edit().putString(key,log.toString()).putBoolean("hold_start",true).commit();
        ok(!due(),"One of two");
        changeState(7);changeState(5);ok(!due(),"Aborted warmup");
        changeState(7);changeState(8);changeState(8);
        ok(due()&&data().getJSONArray("uses").length()==2,"Exactly at threshold");
        a=app("MainActivity","home");redraw();
        Button control=(Button)get(a,"start");
        ok("Stop".contentEquals(control.getText())&&control.isEnabled(),"Stop remains available at threshold");
        widget("Stop");changeState(9);changeState(5);redraw();waitUi();widget("Clean chamber");
        ok("Mark as cleaned".contentEquals(control.getText())&&control.isEnabled(),"Control offers cleaning");
        ok(((TextView)get(a,"sessionTime")).getText().toString().contains("Chamber cleaning due"),"Control notice");
        try{invoke(type("ChamberCare"),"checkStart",new Class[]{Context.class,state.getClass()},context,state);throw new AssertionError("Start accepted");}
        catch(InvocationTargetException e){ok(e.getCause().getClass().getName().endsWith("Required"),"Service check");}
        shot("control");
        ui(control::performClick);waitUi();check(()->dialogView("Cancel").performClick());ok(due(),"Cancel stays blocked");
        ui(control::performClick);waitUi();
        set(state,"deviceAddress","AA:BB:CC:DD:EE:44");ok(!due(),"Other device independent");
        check(()->dialogView("Mark as cleaned").performClick());
        set(state,"deviceAddress",ADDRESS);ok(due(),"Stale confirmation rejected");redraw();
        ui(control::performClick);waitUi();check(()->dialogView("Mark as cleaned").performClick());
        ok(!due()&&"Hold to start".contentEquals(control.getText()),"Control restored hold setting");
        ok(data().getJSONArray("uses").length()==2,"History kept");
        widget("Start");
        prefs.edit().putString(key,log.toString()).commit();
        changeState(7);changeState(8);changeState(5);
        ok(due(),"Reached limit a second time");
        ui(a::finish);
        a=app("CurveHubActivity",null);redraw();waitUi();
        Button curve=(Button)get(a,"start");
        ok("Mark as cleaned".contentEquals(curve.getText())&&curve.isEnabled(),"Unprepared curve can log cleaning");
        ok(((TextView)get(a,"notice")).getText().toString().contains("Clean your chamber"),"Curve notice");
        shot("curve");ui(curve::performClick);waitUi();check(()->dialogView("Mark as cleaned").performClick());
        ok(!due()&&!"Mark as cleaned".contentEquals(curve.getText()),"Curve controls restored");
        Object draft=get(a,"draft");
        Object profile=((Object[])get(state,"profiles"))[0];
        set(profile,"temp",((Number)invoke(draft,"first",new Class[0])).floatValue());set(profile,"duration",120);
        redraw();ok(curve.isEnabled(),"Prepared curve unlocked");
        JSONObject old=data();old.getJSONArray("chambers").getJSONObject(0).put("interval",0);
        prefs.edit().putString(key,old.toString()).commit();changeState(7);changeState(8);changeState(5);ok(!due(),"Off stays off");
        log("Control, Curves, hold, device isolation, threshold and reset passed");
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            ok("ranchu".equals(Build.HARDWARE)||"goldfish".equals(Build.HARDWARE),"Disposable emulator required");
            context=getTargetContext();prefs=context.getSharedPreferences("peak_widget_private",0);
            service=type("PeakService");fake=service.getConstructor().newInstance();
            Field instance=service.getDeclaredField("instance");instance.setAccessible(true);instance.set(null,fake);
            state=fixture(1);set(state,"deviceAddress",ADDRESS);set(state,"hardwareFamily","peak_pro");
            key="usage_v1_"+invoke(type("InsightStore"),"key",new Class[]{String.class},ADDRESS);
            prefs.edit().clear().putString("address",ADDRESS).putBoolean("motion_enabled",false).putBoolean("intro_seen",true)
                .putBoolean("auto_reconnect",false).putBoolean("auto_updates",false).putBoolean("reduced_motion",false).commit();
            invoke(type("AnalyticsStore"),"invalidate",new Class[0]);
            paging();edit();cleaning();
            ui(a::finish);instance.set(null,null);
            result.putString("stream","PASS: "+checks+" Analytics slide, keyboard and chamber lock checks\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable t){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,result);}
    }
}
