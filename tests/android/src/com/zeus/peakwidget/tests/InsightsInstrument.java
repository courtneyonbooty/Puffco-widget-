package com.zeus.peakwidget.tests;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.nio.*;
import org.json.*;

/** Isolated emulator only. Real Android screens and persistence with simulated observations. */
public final class InsightsInstrument extends RedesignInstrument {
    private static final String PEER="AA:BB:CC:DD:EE:31";
    Activity activity;
    Context c;
    SharedPreferences p;
    Object snapshot;
    String key,logKey;
    Class<?> data;
    void click(String id){
        ui(()->{
            View view=activity.getWindow().getDecorView().findViewWithTag(id);
            ok(view!=null&&view.isEnabled(),"Action missing or unavailable "+id);
            ok(view.performClick(),"Action failed "+id);
        });
    }
    void open(String page){
        if(activity!=null)ui(activity::finish);
        activity=startActivitySync(new Intent().setClassName(c.getPackageName(),c.getPackageName()+".InsightsActivity")
            .putExtra("page",page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }
    void shot(String name)throws Exception{
        SystemClock.sleep(350);waitForIdleSync();
        final Bitmap[] image={null};
        ui(()->{
            try{
                View root=(View)get(activity,"root");
                View body=(View)get(activity,"body");
                View scroll=(View)get(activity,"scroll");
                ok(root.getHeight()>0,"Laid out "+name);
                android.util.Log.i("InsightQA",name+" overflow="+(body.getHeight()-scroll.getHeight())+" width="+root.getWidth());
                Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
                root.draw(new Canvas(b));image[0]=b;
            }catch(Exception e){throw new RuntimeException(e);}
        });
        try(OutputStream f=c.openFileOutput("qa-"+name+".png",0)){image[0].compress(Bitmap.CompressFormat.PNG,100,f);}
        image[0].recycle();
    }
    Object backup(String method,Class<?>[] signature,Object... args)throws Exception{return invoke(data,method,signature,args);}
    void observe(int state,boolean sample)throws Exception{
        set(snapshot,"state",state);set(snapshot,"seen",SystemClock.elapsedRealtime());set(snapshot,"charging",0);
        invoke(type("AnalyticsStore"),"observe",new Class[]{Context.class,snapshot.getClass(),boolean.class},c,snapshot,sample);
    }
    void importDoc(JSONObject d,boolean... mask)throws Exception{
        set(snapshot,"seen",SystemClock.elapsedRealtime());
        backup("restore",new Class[]{Context.class,JSONObject.class,boolean[].class,boolean.class},c,d,mask,false);
    }
    JSONObject log()throws Exception{return new JSONObject(p.getString(logKey,"{}"));}
    void fixtureData()throws Exception{
        long now=System.currentTimeMillis(),day=86400000;
        JSONObject log=log();JSONArray readings=new JSONArray();
        for(int i=0;i<=180;i++){
            long t=now-(180-i)*120000L;
            int level=i<60?42+i*58/60:100-(i>73?6:0)-(i>95?5:0)-(i>140?5:0)-(i>164?6:0);
            readings.put(new JSONArray().put(t).put(level).put(i<60?1:0).put(1));
        }
        JSONArray uses=new JSONArray();
        for(int i=0;i<146;i++){
            long time=i<114?now-(23L-i*18L/114)*day:i<142?now-(1+(141-i)/7)*day:now-new long[]{12800000,10000000,4700000,1800000}[i-142];
            uses.put(new JSONArray().put("session"+i).put(time-5000).put(time).put(time+60000));
        }
        JSONObject part=log.getJSONArray("chambers").getJSONObject(0);
        part.put("fitted",now-24*day).put("cleans",new JSONArray().put(now-17*day).put(now-11*day).put(now-5*day));
        log.put("uses",uses).put("type",2).put("typeAt",now).put("samples",readings);
        JSONObject profile=new JSONObject().put("schema",1).put("device",PEER);
        JSONArray rows=new JSONArray();
        for(int i=0;i<4;i++){
            JSONArray row=new JSONArray();
            for(byte[] b:new byte[][]{("Slot "+(i+1)).getBytes("UTF-8"),ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(230f+i).array(),ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(60).array()})
                row.put(android.util.Base64.encodeToString(b,2));
            rows.put(row);
        }
        profile.put("slots",rows);
        p.edit().putString(logKey,log.toString()).putString("slot_copy_"+PEER,profile.toString()).commit();
    }
    void awaitAction(String tag)throws Exception{
        long until=SystemClock.elapsedRealtime()+480000;
        boolean[] found={false};
        while(SystemClock.elapsedRealtime()<until){
            ui(()->found[0]=activity.getWindow().getDecorView().findViewWithTag(tag)!=null);
            if(found[0]){android.util.Log.i("InsightsQA","Found "+tag+" on "+get(activity,"page"));return;}
            SystemClock.sleep(250);
        }
        throw new AssertionError("Timed out waiting for "+tag+" on "+get(activity,"page"));
    }
    void secret(String id,String value)throws Exception{
        EditText field=(EditText)get(get(activity,"backups"),id);
        ui(()->field.setText(value));
    }
    // The picker selection is simulated. All I/O goes through Android's real content provider.
    void fileRoundTrip()throws Exception{
        ContentResolver resolver=c.getContentResolver();
        ContentValues values=new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME,"qa-"+UUID.randomUUID()+".pplus");
        values.put(MediaStore.MediaColumns.MIME_TYPE,"application/octet-stream");
        // Create the test file at picker completion. The post-boot media scan may
        // discard an empty row if encryption is still running on a slow emulator.
        values.put(MediaStore.MediaColumns.IS_PENDING,1);
        final Uri[] selected=new Uri[1];
        ActivityMonitor picker=new ActivityMonitor(){
            @Override public ActivityResult onStartActivity(Intent intent){
                if(!Intent.ACTION_CREATE_DOCUMENT.equals(intent.getAction())&&!Intent.ACTION_OPEN_DOCUMENT.equals(intent.getAction()))return null;
                if(Intent.ACTION_CREATE_DOCUMENT.equals(intent.getAction())){
                    selected[0]=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
                    ok(selected[0]!=null,"Create isolated test document");
                }
                return new ActivityResult(Activity.RESULT_OK,new Intent().setData(selected[0]));
            }
        };
        addMonitor(picker);
        try{
            String pass=UUID.randomUUID().toString();
            click("export");secret("password",pass);secret("confirm",pass);
            click("seal");awaitAction("open");ok(p.getLong("full_backup_time",0)>0,"Backup saved");
            try(InputStream in=resolver.openInputStream(selected[0])){
                byte[] header=new byte[5];
                ok(in!=null&&in.read(header)==5&&"PPLUS".equals(new String(header,"UTF-8")),"Encrypted envelope");
            }
            click("open");awaitAction("decrypt");
            String initial=log().toString();
            secret("password","incorrect");click("decrypt");awaitAction("decrypt");
            ok(log().toString().equals(initial),"Wrong password left local data intact");
            secret("password",pass);click("decrypt");awaitAction("restore");
            // The slow software emulator can spend minutes in the three password checks.
            // First exercise the stale-reading guard, then simulate a new idle observation.
            set(snapshot,"seen",SystemClock.elapsedRealtime()-150000L);
            click("restore");awaitAction("restore");
            ok("review".equals(get(activity,"page")),"Stale readings cannot authorise restore");
            set(snapshot,"seen",SystemClock.elapsedRealtime());
            click("restore");awaitAction("cancel");
            ok("restored".equals(get(activity,"page")),"Restore success page");
            shot("restored");click("cancel");
            set(snapshot,"seen",SystemClock.elapsedRealtime());
            ok(log().getJSONArray("uses").length()==146,"Encrypted round trip preserved counts");
            backup("undo",new Class[]{Context.class},c);
        }finally{removeMonitor(picker);if(selected[0]!=null)resolver.delete(selected[0],null,null);}
    }
    void sampling()throws Exception{
        Class<?> logType=type("UsageLog");
        long t=System.currentTimeMillis()-600000;
        JSONObject fixture=log();
        JSONArray samples=new JSONArray();
        for(int i=0;i<5;i++)samples.put(new JSONArray().put(t+i*60000).put(86-i).put(0).put(1));
        JSONArray uses=new JSONArray().put(new JSONArray().put("a").put(t+2000).put(t+4000).put(t+110000));
        fixture.put("samples",samples).put("uses",uses);
        for(int i=0;i<5;i++){
            samples.getJSONArray(1).put(2,i==1?1:i==2?-1:0).put(3,i==3?2:1);
            if(i==4)uses.put(new JSONArray().put("b").put(t+111000).put(t+112000).put(t+130000));
            Object log=invoke(logType,"read",new Class[]{JSONObject.class},fixture);
            List<?> drops=(List<?>)invoke(log,"drops",new Class[]{long.class},0L);
            ok(i==0?drops.equals(Collections.singletonList(2)):drops.isEmpty(),"Whole session sample boundaries "+i);
        }
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            ok("ranchu".equals(Build.HARDWARE)||"goldfish".equals(Build.HARDWARE),"Use a disposable Android emulator only");
            c=getTargetContext();p=c.getSharedPreferences("peak_widget_private",0);
            data=type("BackupData");service=type("PeakService");fake=service.getConstructor().newInstance();
            Field instance=service.getDeclaredField("instance");instance.setAccessible(true);instance.set(null,fake);
            snapshot=fixture(1);set(snapshot,"deviceAddress",PEER);set(snapshot,"device","Puffco Peak Pro");set(snapshot,"modelCode",13L);
            set(snapshot,"state",5);set(snapshot,"busy",false);set(snapshot,"metrics","Lifetime sessions: 426");set(snapshot,"firmware","AX");
            set(fake,"published",snapshot);
            key=(String)invoke(type("InsightStore"),"key",new Class[]{String.class},PEER);logKey="usage_v1_"+key;
            p.edit().clear().putString("address",PEER).putBoolean("intro_seen",true).putBoolean("auto_updates",false)
                .putBoolean("auto_reconnect",false).putBoolean("motion_enabled",false).putBoolean("reduced_motion",true)
                .putString("device_appearance_"+key,"onyx").putString("theme","dark").commit();
            invoke(type("AnalyticsStore"),"invalidate",new Class[0]);
            observe(5,true);observe(7,false);observe(5,false);observe(7,false);observe(8,false);observe(8,false);observe(9,false);observe(5,false);
            ok(log().getJSONArray("uses").length()==1,"Only one confirmed use");
            ok(log().getJSONArray("samples").length()==1,"No cached samples");
            sampling();fixtureData();
            open("chamber");shot("chamber");
            click("pickicon");shot("picker");click("pickplasma");click("savepick");shot("plasma");
            ok(p.getString("chamber_icon_"+key,"").equals("plasma")&&p.getString("device_appearance_"+key,"").equals("onyx"),"Independent choices");
            click("confirmclean");click("clean");shot("cleaned");
            ok(log().getJSONArray("chambers").getJSONObject(0).getJSONArray("cleans").length()==4,"Clean recorded");
            click("undo");click("reminder");click("choose50");click("apply");
            ok(log().getJSONArray("chambers").getJSONObject(0).getInt("interval")==50,"Reminder saved");
            click("replace");click("newrecord");ok(log().getJSONArray("chambers").length()==2,"Archived last chamber");
            click("undo");ok(log().getJSONArray("chambers").length()==1&&log().getJSONArray("uses").length()==146,"Undo preserved history");
            click("battery");shot("battery");click("week");shot("week");click("charging");click("back");
            open("info");shot("info");click("pickbase");click("pickglacier");click("savepick");
            ok(p.getString("device_appearance_"+key,"").equals("glacier"),"Device appearance saved");
            click("pickicon");click("pickmatch");click("savepick");
            open("chamber");ok("glacier".equals(get(activity,"finish")),"Match device");
            open("backups");shot("backups");click("export");shot("export");click("back");
            click("slots");shot("slots");click("back");
            JSONObject doc=(JSONObject)backup("export",new Class[]{Context.class},c);
            backup("validate",new Class[]{JSONObject.class},doc);
            ok(!doc.getJSONObject("settings").has("address"),"No connection state in settings");
            JSONObject bad=new JSONObject(doc.toString());bad.getJSONObject("settings").put("address",PEER);
            try{backup("validate",new Class[]{JSONObject.class},bad);throw new AssertionError("Address injection accepted");}catch(InvocationTargetException expected){}
            bad=new JSONObject(doc.toString());bad.getJSONObject("profiles").getJSONObject("slot_copy_"+PEER).getJSONArray("slots").getJSONArray(0).put(1,"Invalid!");
            try{backup("validate",new Class[]{JSONObject.class},bad);throw new AssertionError("Malformed profile accepted");}catch(InvocationTargetException expected){}
            set(snapshot,"state",8);
            try{importDoc(doc,true,true,true,true);throw new AssertionError("Restore during active session accepted");}catch(InvocationTargetException expected){}
            set(snapshot,"state",5);
            Object screen=get(activity,"backups");set(screen,"incoming",doc);set(screen,"slots",4);
            ui(()->{try{invoke(activity,"go",new Class[]{String.class},"review");}catch(Exception e){throw new RuntimeException(e);}});
            shot("review");click("select3");click("select2");click("select1");click("select0");
            ok(!activity.getWindow().getDecorView().findViewWithTag("restore").isEnabled(),"No empty restores");
            p.edit().putString("theme","light").commit();
            importDoc(doc,false,false,true,true);
            ok(log().getJSONArray("uses").length()==146&&p.getString("theme","").equals("light"),"Selective merge preserves local preferences");
            ok(p.contains("import_slots_"+PEER)&&!p.contains("profile_backup_"+PEER),"Independent local profile copy");
            importDoc(doc,true,true,true,true);
            ok(p.getString("theme","").equals("dark")&&log().getJSONArray("uses").length()==146,"Full restore with deduplication");
            backup("undo",new Class[]{Context.class},c);
            ok(p.getString("theme","").equals("light"),"Recovery copy");
            open("chamber");shot("light");
            open("backups");fileRoundTrip();
            observe(7,false);observe(8,false);observe(5,false);
            ok(log().getJSONArray("uses").length()==147,"First session following restore counted");
            p.edit().putString("theme","dark").putString("theme_preset","Cobalt").apply();open("info");shot("cobalt");
            ui(activity::finish);instance.set(null,null);
            result.putString("stream","PASS: "+checks+" native tracking, selective restore, recovery and screen checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable t){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,result);}
    }
}
