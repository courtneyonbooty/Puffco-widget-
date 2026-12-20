package com.zeus.peakwidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.util.*;
import org.json.*;

/** Read-only observations attached to ledger IDs. Called under the analytics lock.
 * Keep traces out of the frequently updated live preferences. */
final class ReplayStore {
    static final int LIMIT=200, POINTS=1200, GAP=3000;
    static final class Point {
        final int ms;
        final float actual,target;
        Point(int t,float measured,float wanted){ms=t;actual=measured;target=wanted;}
    }
    static final class Trace {
        final ArrayList<Point> points=new ArrayList<>();
        final ArrayList<Integer> boosts=new ArrayList<>();
        int startBattery=-1,endBattery=-1,heat=-1;
        boolean gap,warming;
        String id;
        long origin;
        int duration(){return points.isEmpty()?0:points.get(points.size()-1).ms;}
        boolean valid(){return points.size()>=2&&duration()>0;}
        Point nearest(int ms){
            if(ms<0||ms>duration()||points.isEmpty())return null;
            Point before=points.get(0);
            for(Point p:points){
                if(p.ms==ms)return p;
                if(p.ms>ms)return p.ms-before.ms>GAP?null:ms-before.ms<=p.ms-ms?before:p;
                before=p;
            }
            return before;
        }
        void add(int t,float temp,float target){
            if(points.size()>=POINTS||t<0||t>3600000||!points.isEmpty()&&t<=duration())return;
            if(!points.isEmpty()&&t-duration()>GAP)gap=true;
            if(!Float.isFinite(temp)||temp<0||temp>450){temp=Float.NaN;gap=true;}
            if(!Float.isFinite(target)||target<=0||target>450)target=Float.NaN;
            points.add(new Point(t,temp,target));
        }
        JSONObject json()throws JSONException{
            JSONArray data=new JSONArray();
            for(Point p:points)data.put(p.ms).put(tenths(p.actual)).put(tenths(p.target));
            return new JSONObject().put("points",data).put("boosts",new JSONArray(boosts)).put("heat",heat)
                .put("from",startBattery).put("to",endBattery);
        }
    }
    private static int tenths(float n){return Float.isFinite(n)?Math.round(n*10):-1;}
    private static float degree(int n){UsageLog.check(n>=-1&&n<=4500);return n<0?Float.NaN:n/10f;}
    static Trace parse(JSONObject o)throws JSONException{
        Trace t=new Trace();
        JSONArray data=o.getJSONArray("points"),boosts=o.getJSONArray("boosts");
        UsageLog.check(data.length()%3==0&&data.length()<=POINTS*3&&boosts.length()<=120);
        for(int i=0;i<data.length();i+=3){
            int ms=data.getInt(i);
            UsageLog.check((i==0?ms==0:ms>t.duration())&&ms<=3600000);
            t.add(ms,degree(data.getInt(i+1)),degree(data.getInt(i+2)));
        }
        t.heat=o.getInt("heat");t.startBattery=o.getInt("from");t.endBattery=o.getInt("to");
        UsageLog.check(t.heat>=-1&&t.heat<=3600000&&t.startBattery>=-1&&t.startBattery<=100&&t.endBattery>=-1&&t.endBattery<=100);
        for(int i=0;i<boosts.length();i++){
            int time=boosts.getInt(i);
            UsageLog.check(time>=0&&time<=3600000&&(i==0||time>=t.boosts.get(i-1)));t.boosts.add(time);
        }
        return t;
    }
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("session_traces_v1",Context.MODE_PRIVATE);}
    private static Trace open;
    private static int recent=-1;
    private static long sampledAt;
    private static String peer="";
    static void observe(Context c,SessionLedger log,Store.Snapshot s,boolean sampled,long now){
        if(!peer.equals(s.deviceAddress)){reset();peer=s.deviceAddress;}
        if(sampled){sampledAt=now;recent=s.battery;}
        if(open!=null&&(log.open==null||!open.id.equals(log.open.id))){
            if(sampled&&log.open==null)open.endBattery=s.battery;
            finish(c,log);
        }
        if(log.open==null||!Protocol.active(s.state))return;
        if(open==null){
            open=new Trace();open.id=log.open.id;open.origin=now;
            if(now>=sampledAt&&now-sampledAt<=UsageLog.GAP)open.startBattery=recent;
        }
        int t=(int)Math.min(3600001L,Math.max(0,now-open.origin));
        if(s.state==7)open.warming=true;
        boolean ready=s.state==8&&open.warming&&open.heat<0;
        if(ready)open.heat=t;
        if(open.points.isEmpty()||ready||t-open.duration()>=500)open.add(t,s.temp,s.deviceTarget);
    }
    static void boost(long now){
        synchronized(AnalyticsStore.class){
            if(open!=null&&now>=open.origin&&now-open.origin<=3600000&&open.boosts.size()<120)
                open.boosts.add((int)(now-open.origin));
        }
    }
    static void finish(Context c,SessionLedger ledger){
        Trace done=open;open=null;
        if(done==null||!done.valid())return;
        try{
            SharedPreferences db=prefs(c);SharedPreferences.Editor edit=db.edit();
            Set<String> old=new HashSet<>(db.getAll().keySet());
            int kept=0;
            for(int i=ledger.entries.size()-1;i>=0&&kept<LIMIT;i--){
                String key=ledger.entries.get(i).id;
                if(old.remove(key)||done.id.equals(key))kept++;
            }
            for(String key:old)edit.remove(key);
            edit.putString(done.id,done.json().toString()).apply();
        }catch(Exception e){Log.w("Puffco+","Could not store this replay");}
    }
    static void reset(){open=null;recent=-1;sampledAt=0;peer="";}
    static void clear(Context c){reset();prefs(c).edit().clear().apply();}
    static boolean has(Context c,String id){return prefs(c).contains(id);}
    static Trace load(Context c,String id){
        String raw=prefs(c).getString(id,null);
        if(raw!=null)try{return parse(new JSONObject(raw));}catch(Exception ignored){}
        return null;
    }
    static JSONObject export(Context c)throws Exception{
        JSONObject out=new JSONObject();
        Set<String> ids=new HashSet<>();
        for(SessionLedger.Entry row:AnalyticsStore.copy(c))ids.add(row.id);
        for(Map.Entry<String,?> e:prefs(c).getAll().entrySet())if(ids.contains(e.getKey()))out.put(e.getKey(),new JSONObject((String)e.getValue()));
        return out;
    }
    static void validate(JSONObject doc,JSONArray entries)throws Exception{
        if(!doc.has("replays"))return;
        JSONObject data=doc.getJSONObject("replays");
        HashSet<String> ids=new HashSet<>();
        for(int i=0;i<entries.length();i++)ids.add(entries.getJSONObject(i).getString("id"));
        UsageLog.check(data.length()<=LIMIT);
        for(Iterator<String> it=data.keys();it.hasNext();){
            String key=it.next();UsageLog.check(ids.contains(key)&&parse(data.getJSONObject(key)).valid());
        }
    }
    static void restore(Context c,JSONObject doc,boolean recovery)throws Exception{
        JSONObject incoming=doc.optJSONObject("replays");
        SharedPreferences db=prefs(c);
        SharedPreferences.Editor edit=db.edit().clear();
        JSONArray entries=new JSONObject(Store.prefs(c).getString(BackupData.SESSIONS,"")).getJSONArray("sessions");
        int kept=0;
        for(int i=entries.length()-1;i>=0&&kept<LIMIT;i--){
            String key=entries.getJSONObject(i).getString("id");
            String raw=recovery?null:db.getString(key,null);
            if(raw==null&&incoming!=null&&incoming.has(key))raw=parse(incoming.getJSONObject(key)).json().toString();
            if(raw!=null){edit.putString(key,raw);kept++;}
        }
        if(!edit.commit())throw new java.io.IOException("Could not save replays");
    }
    private ReplayStore(){}
}
