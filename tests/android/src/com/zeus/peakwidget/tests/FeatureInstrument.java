package com.zeus.peakwidget.tests;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.os.*;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;

/** Emulator-only acceptance tests. No real BLE object, file picker, or heat command. */
public final class FeatureInstrument extends RedesignInstrument {
    Context c;
    Activity a;
    SharedPreferences p;
    Object state;
    String logKey;
    static final String ADDRESS="AA:BB:CC:DD:EE:73";
    static final Class<?>[] NONE=new Class[0];
    private interface Check {void run()throws Exception;}
    private void onUi(Check action){ui(()->{try{action.run();}catch(Exception e){throw new RuntimeException(e);}});}
    private void log(String text){android.util.Log.i("FeatureQA",text);}
    private void open(String page){
        if(a!=null)ui(a::finish);
        a=startActivitySync(new Intent().setClassName(c.getPackageName(),c.getPackageName()+".InsightsActivity")
            .putExtra("page",page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }
    private void shot(String n)throws Exception{
        waitForIdleSync();Bitmap[] b={null};
        onUi(()->{
            View v=(View)get(a,"root");
            ok(v.getWidth()>0&&v.getHeight()>0,n+" window");
            View body=(View)get(a,"body");View scroll=(View)get(a,"scroll");
            log(n+" overflow "+(body.getHeight()-scroll.getHeight()));
            b[0]=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
            v.draw(new Canvas(b[0]));
        });
        try(OutputStream f=c.openFileOutput("features-"+n+".png",0)){b[0].compress(Bitmap.CompressFormat.PNG,100,f);}
        b[0].recycle();
    }
    private View tag(String k){return a.getWindow().getDecorView().findViewWithTag(k);}
    private void click(String k){
        onUi(()->{
            set(state,"seen",SystemClock.elapsedRealtime());
            View v=tag(k);ok(v!=null&&v.isEnabled()&&v.performClick(),"Click "+k);
        });
    }
    private View find(View v,String text){
        if(v instanceof TextView&&text.contentEquals(((TextView)v).getText())||text.equals("list")&&v instanceof ListView)return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            View out=find(((ViewGroup)v).getChildAt(i),text);if(out!=null)return out;
        }
        return null;
    }
    private void dialog(String label){
        waitForIdleSync();
        onUi(()->{
            for(View win:WindowInspector.getGlobalWindowViews())if(win!=a.getWindow().getDecorView()&&win.isShown()){
                View v=find(win,label);
                if(v instanceof ListView){
                    ListView list=(ListView)v;
                    ok(list.performItemClick(list.getChildAt(0),0,0),"Choice");return;
                }
                if(v!=null){ok(v.performClick(),"Confirm "+label);return;}
            }
            throw new AssertionError("Dialog action missing "+label);
        });
    }
    private Object call(String owner,String name,Class<?>[] types,Object...args)throws Exception{return invoke(type(owner),name,types,args);}
    private void observe(int value)throws Exception{
        set(state,"state",value);set(state,"seen",SystemClock.elapsedRealtime());
        call("AnalyticsStore","observe",new Class[]{Context.class,state.getClass(),boolean.class},c,state,true);
    }
    private Object log()throws Exception{return call("InsightStore","load",new Class[]{Context.class,String.class},c,logKey);}
    private Object part()throws Exception{return invoke(log(),"current",NONE);}
    private boolean due()throws Exception{return (boolean)invoke(log(),"cleaningDue",NONE);}
    private Notification notice(boolean lock)throws Exception{
        return (Notification)call("LiveNotice","make",new Class[]{Context.class,state.getClass(),boolean.class},c,state,lock);
    }
    private String tile(boolean locked,boolean permission,boolean saved)throws Exception{
        return (String)call("PeakTile","subtitle",new Class[]{state.getClass(),boolean.class,boolean.class,boolean.class},state,locked,permission,saved);
    }
    private void system()throws Exception{
        set(state,"noticeToken","test-session");set(state,"state",8);set(state,"temp",245.5f);set(state,"battery",76);
        set(state,"seen",SystemClock.elapsedRealtime());set(state,"total",90f);set(state,"elapsed",52f);
        Notification hidden=notice(true);
        ok(hidden.actions==null&&!hidden.extras.toString().contains("Onyx"),"Lock privacy");
        p.edit().putBoolean("lock_details",true).apply();
        set(state,"seen",SystemClock.elapsedRealtime());
        Notification live=notice(true);
        ok(live.extras.getInt(Notification.EXTRA_PROGRESS)==578&&live.actions.length==1&&"Stop".contentEquals(live.actions[0].title),"Stop and progress");
        ok(live.extras.getString(Notification.EXTRA_TITLE).contains("245.5°C")&&live.extras.getString(Notification.EXTRA_TITLE).contains("00:38"),"Temperature and clock");
        ok(tile(false,true,true).contains("76%")&&tile(false,true,true).contains("00:38"),"Tile countdown");
        ok(!tile(true,true,true).contains("76%")&&tile(false,false,true).contains("Permission"),"Tile privacy");
        Intent stop=new Intent("end").putExtra("origin","session-notice").putExtra("notice_token","test-session");
        Class<?>[] accept={state.getClass(),Intent.class};
        ok((boolean)call("LiveNotice","accepts",accept,state,stop),"Current token");
        set(state,"noticeToken","next-session");
        ok(!(boolean)call("LiveNotice","accepts",accept,state,stop),"Reject stale action");
        set(state,"pending","end");ok(notice(false).actions==null,"Debounce");
        set(state,"pending","");set(state,"stopUnconfirmed",true);
        ok("Retry stop".contentEquals(notice(false).actions[0].title),"Unconfirmed response");
        set(state,"stopUnconfirmed",false);set(state,"state",5);set(state,"connected",false);
        ok(tile(false,true,true).equals("Tap to connect")&&tile(false,true,false).equals("Set up device"),"Setup routes");
        set(state,"connected",true);log("Notification and tile passed");
    }
    private void chamber()throws Exception{
        observe(5);observe(7);observe(8);observe(5);
        JSONObject json=new JSONObject(p.getString("usage_v1_"+logKey,""));
        JSONObject active=json.getJSONArray("chambers").getJSONObject(0);
        active.put("interval",1).put("name","Onyx");active.remove("refits");active.remove("finish");active.remove("spare");
        json.getJSONArray("uses").getJSONArray(0).remove(4);
        p.edit().putString("usage_v1_"+logKey,json.toString()).apply();ok(due(),"Legacy clean due");
        open("chamber");click("part:list");click("part:add");
        Object panel=get(a,"rotation");
        onUi(()->{((EditText)get(panel,"name")).setText("Plasma");((EditText)get(panel,"limit")).setText("2");});
        click("part:icon:plasma");click("part:save");
        ok("initial".equals(get(part(),"id"))&&due(),"Adding spare keeps fitted chamber");
        String id=(String)get(panel,"selected");
        click("part:switch");dialog("Cancel");ok(due(),"Cancel");
        click("part:switch");dialog("Fitted, switch");ok(id.equals(get(part(),"id"))&&!due(),"Newly fitted spare");
        observe(7);observe(8);observe(5);
        click("part:edit");onUi(()->((EditText)get(panel,"name")).setText("Travel"));click("part:icon:glacier");click("part:save");
        ok("Travel".equals(get(part(),"name"))&&"glacier".equals(get(part(),"finish")),"Edit");
        click("part:view:initial");click("part:switch");dialog("Fitted, switch");ok(due(),"Switch retains limit");
        shot("chambers");
        click("confirmclean");click("clean");ok(!due(),"Clean");
        click("undo");ok(due(),"Undo");
        click("part:list");click("part:view:"+id);click("part:switch");dialog("Fitted, switch");
        observe(7);observe(8);
        onUi(()->invoke(a,"render",NONE));
        ok(!tag("part:add").isEnabled()&&!tag("part:edit").isEnabled(),"Busy fitting blocked");
        observe(5);ok(due(),"Travel second use reached independent limit");
        log("Chambers and v1 migration passed");
    }
    private void replay()throws Exception{
        call("AnalyticsStore","clear",new Class[]{Context.class},c);
        set(state,"deviceTarget",240f);set(state,"temp",65f);observe(5);observe(7);
        SystemClock.sleep(550);set(state,"temp",238f);observe(8);
        call("ReplayStore","boost",new Class[]{long.class},SystemClock.elapsedRealtime());
        SystemClock.sleep(550);set(state,"temp",246f);observe(8);observe(5);
        observe(7);SystemClock.sleep(600);observe(8);observe(5);
        JSONObject d=(JSONObject)call("BackupData","export",new Class[]{Context.class},c);
        call("BackupData","validate",new Class[]{JSONObject.class},d);
        JSONArray entries=d.getJSONObject("sessions").getJSONArray("sessions");
        String id=entries.getJSONObject(0).getString("id");
        ok(d.getJSONObject("replays").length()==2&&d.getJSONObject("replays").getJSONObject(id).getJSONArray("boosts").length()==1,"Replays saved");
        JSONObject t=d.getJSONObject("replays").getJSONObject(id);JSONArray pts=new JSONArray();
        for(int i=0;i<=90;i++)if(i<40||i>45)pts.put(i*1000).put(Math.min(2450,i*170)).put(2450);
        t.put("points",pts).put("boosts",new JSONArray().put(49000)).put("heat",14000);
        call("AnalyticsStore","clear",new Class[]{Context.class},c);
        call("BackupData","restore",new Class[]{Context.class,JSONObject.class,boolean[].class,boolean.class},c,d,new boolean[]{false,false,true,false},false);
        Object rec=call("ReplayStore","load",new Class[]{Context.class,String.class},c,id);
        ok(invoke(rec,"nearest",new Class[]{int.class},42000)==null,"Preserved missing observations");
        p.edit().putString("theme_preset","Cobalt").apply();open("sessions");click("entry:"+id);shot("replay");
        Object panel=get(a,"replay");
        click("replay:play");SystemClock.sleep(650);click("replay:play");
        ok((int)get(panel,"time")>30000,"Play pause");
        click("replay:boosts");dialog("list");ok((int)get(panel,"time")==49000,"Boost jump");
        click("replay:compare");dialog("list");ok(get(panel,"comparison")!=null,"Compare");
        shot("comparison");click("replay:compare");click("back");
        log("Replay, comparison, gaps and backup merge passed");
    }
    private void copies()throws Exception{
        p.edit().remove("theme_preset").putString("theme","light").apply();
        set(state,"seen",SystemClock.elapsedRealtime());
        c.getSharedPreferences("pplus_schedule",0).edit().clear().commit();
        open("backups");click("auto");click("autoToggle");click("back");click("autoContents");dialog("Done");
        // Issue a real activity result with a prefix grant, just as the system picker does.
        onUi(()->a.startActivityForResult(new Intent().setClassName("com.zeus.peakwidget.tests",
            "com.zeus.peakwidget.tests.TreeFixture$Grant"),314));
        long deadline=SystemClock.elapsedRealtime()+45000;
        while(SystemClock.elapsedRealtime()<deadline && !(boolean)call("AutoBackup","permission",new Class[]{Context.class},c))
            SystemClock.sleep(250);
        ok((boolean)call("AutoBackup","permission",new Class[]{Context.class},c),"Persisted folder access");
        waitForIdleSync();log("Persisted document tree granted");
        call("AutoBackup","frequency",new Class[]{Context.class,int.class},c,7);
        char[] password=UUID.randomUUID().toString().toCharArray();
        call("AutoBackup","enable",new Class[]{Context.class,char[].class},c,password);
        ok(password[0]==0,"Password erased");
        JobInfo job=c.getSystemService(JobScheduler.class).getPendingJob(23045);
        ok(job!=null&&job.isPersisted()&&job.getIntervalMillis()==7L*86400000,"Weekly Android job");
        Class<?>[] work={Context.class,AtomicBoolean.class};
        set(state,"state",8);
        try{call("AutoBackup","run",work,c,new AtomicBoolean());throw new AssertionError("Ran during session");}
        catch(InvocationTargetException expected){ok(expected.getCause().getClass().getName().endsWith("Deferred"),"Hot device blocked");}
        set(state,"state",5);set(state,"connected",false);set(state,"status","Disconnected");log("Schedule and lock verified");
        call("AutoBackup","run",work,c,new AtomicBoolean());
        log("Verified automatic file");
        JSONArray saved=(JSONArray)call("AutoBackup","history",new Class[]{Context.class},c);
        ok(saved.length()==1,"First automatic copy");
        JSONObject original=saved.getJSONObject(0);
        Uri uri=Uri.parse(original.getString("uri"));
        ContentResolver resolver=c.getContentResolver();
        byte[] bytes=(byte[])call("AutoBackup","read",new Class[]{ContentResolver.class,Uri.class},resolver,uri);
        // Seed four already-verified byte-for-byte copies in the disposable test tree.
        Uri parent=DocumentsContract.buildDocumentUriUsingTree(TreeFixture.TREE,"root");
        JSONArray seed=new JSONArray();
        for(int i=0;i<4;i++){
            String name="PuffcoPlus-auto-fixture-"+UUID.randomUUID()+".pplus";
            Uri file=DocumentsContract.createDocument(resolver,parent,"application/octet-stream",name);
            try(OutputStream out=resolver.openOutputStream(file,"wt")){out.write(bytes);}
            seed.put(new JSONObject(original.toString()).put("uri",file.toString()).put("name",name));
        }
        seed.put(original);
        c.getSharedPreferences("pplus_schedule",0).edit().putString("copies:"+TreeFixture.TREE,seed.toString()).commit();
        call("AutoBackup","run",work,c,new AtomicBoolean());
        saved=(JSONArray)call("AutoBackup","history",new Class[]{Context.class},c);
        ok(saved.length()==5,"Retained 5");
        try(InputStream gone=resolver.openInputStream(uri)){
            ok(gone==null,"Verified oldest file is gone");
        }catch(FileNotFoundException expected){ok(true,"Oldest removed");}
        JSONObject item=saved.getJSONObject(4);item.put("digest","changed");
        ok(!(boolean)call("AutoBackup","prune",new Class[]{ContentResolver.class,Uri.class,JSONObject.class},c.getContentResolver(),TreeFixture.TREE,item),"Foreign file retained");
        onUi(()->invoke(a,"render",NONE));shot("backups");click("autoCopies");click("copy:0");dialog("Done");click("back");
        click("autoRate");dialog("list");SystemClock.sleep(1400);waitForIdleSync();
        call("AutoBackup","disable",new Class[]{Context.class},c);
        ok(c.getSystemService(JobScheduler.class).getPendingJob(23045)==null,"Disabled schedule");
        ok(!c.getSharedPreferences("pplus_schedule",0).contains("wrapped"),"Removed password");
        log("SAF, Android Keystore, scheduling and rotation passed");
    }
    private boolean onlyFiles;
    @Override public void onCreate(Bundle args){
        onlyFiles=args!=null&&"true".equals(args.getString("onlyFiles"));super.onCreate(args);
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            ok("ranchu".equals(Build.HARDWARE)||"goldfish".equals(Build.HARDWARE),"Use a disposable emulator");
            c=getTargetContext();p=c.getSharedPreferences("peak_widget_private",0);
            service=type("PeakService");fake=service.getConstructor().newInstance();
            Field instance=service.getDeclaredField("instance");instance.setAccessible(true);instance.set(null,fake);
            state=fixture(1);set(state,"device","Peak Pro Onyx");set(state,"deviceAddress",ADDRESS);set(state,"busy",false);set(state,"state",5);
            logKey=(String)call("InsightStore","key",new Class[]{String.class},ADDRESS);
            p.edit().clear().putString("address",ADDRESS).putBoolean("intro_seen",true).putBoolean("auto_updates",false)
                .putString("device_appearance_"+logKey,"onyx").putBoolean("reduced_motion",true).commit();
            call("AnalyticsStore","invalidate",NONE);
            if(!onlyFiles){system();chamber();replay();}copies();
            ui(a::finish);instance.set(null,null);
            result.putString("stream","PASS: "+checks+" Android checks completed\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable e){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}
    }
}
