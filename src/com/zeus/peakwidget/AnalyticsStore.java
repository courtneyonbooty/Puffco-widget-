package com.zeus.peakwidget;
import android.content.Context;import android.os.SystemClock;import org.json.*;import java.util.*;
final class AnalyticsStore {
 private static SessionLedger ledger;private static long lastSave,revision;
 static synchronized long revision(){return revision;}
 private static synchronized SessionLedger get(Context c){if(ledger!=null)return ledger;ledger=new SessionLedger();try{String raw=Store.prefs(c).getString("dab_analytics_v1","");if(raw.length()>1048576)return ledger;JSONObject o=new JSONObject(raw);if(o.getInt("version")!=1||!"puffco-plus-sessions".equals(o.getString("schema")))return ledger;JSONArray rows=o.getJSONArray("sessions");if(rows.length()>SessionLedger.LIMIT)return ledger;for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);SessionLedger.Entry e=new SessionLedger.Entry();e.id=row.getString("id");e.device=row.optString("device","");e.profile=row.optString("profile","");e.curveId=row.optString("curveId","");e.curveName=row.optString("curveName","");e.outcome=row.optString("outcome","");e.started=row.getLong("started");e.ready=row.optLong("ready",0);e.ended=row.optLong("ended",0);e.observedMs=row.optLong("observedMs",0);e.counted=row.optBoolean("counted",false);e.peak=row.isNull("peakC")?Float.NaN:(float)row.getDouble("peakC");if(e.id.length()>80||e.device.length()>64||e.profile.length()>64||e.curveId.length()>80||e.curveName.length()>64||e.started<0||e.ready<0||e.ended<0||e.observedMs<0||Float.isFinite(e.peak)&&(e.peak<0||e.peak>450))continue;if(e.ended==0){e.ended=Math.max(e.started,System.currentTimeMillis());e.outcome="Interrupted app process";}ledger.entries.add(e);}}catch(Exception ignored){}return ledger;}
 static synchronized void observe(Context c,Store.Snapshot s){observe(c,s,false);}
 static synchronized void observe(Context c,Store.Snapshot s,boolean sampled){
    long now=SystemClock.elapsedRealtime();
    SessionLedger log=get(c);
    SessionLedger.Entry before=log.open;
    boolean already=before!=null&&before.counted;
    boolean changed=log.observe(s.deviceAddress,ConnectionIndicator.cleanName(s.device),s.current().name,s.state,s.temp,System.currentTimeMillis(),now);
    if(s.curveActive)changed|=log.attachCurve(s.curveId,s.curveName);
    SessionLedger.Entry counted=log.open!=null&&log.open.counted&&!already?log.open:null;
    SessionLedger.Entry finished=already&&log.open==null&&"Ended".equals(before.outcome)?before:null;
    InsightStore.observe(c,s,sampled,counted,finished);
    ReplayStore.observe(c,log,s,sampled,now);
    if(changed||before!=null||log.open!=null)revision++;
    if(changed||now-lastSave>=10000){save(c);lastSave=now;}
 }
 static synchronized void invalidate(){revision++;ReplayStore.reset();ledger=null;lastSave=0;InsightStore.reset();}
 static synchronized void disconnected(Context c){revision++;ReplayStore.finish(c,get(c));ReplayStore.reset();InsightStore.reset();get(c).disconnected(System.currentTimeMillis());save(c);}
 static synchronized ArrayList<SessionLedger.Entry> copy(Context c){return get(c).copy();}
 static synchronized String document(Context c)throws JSONException{JSONObject o=new JSONObject();o.put("schema","puffco-plus-sessions");o.put("version",1);o.put("temperatureUnit","C");o.put("timeZone",java.time.ZoneId.systemDefault().getId());JSONArray rows=new JSONArray();for(SessionLedger.Entry e:get(c).copy()){JSONObject row=new JSONObject();row.put("id",e.id);row.put("device",e.device);row.put("profile",e.profile);row.put("curveId",e.curveId);row.put("curveName",e.curveName);row.put("sessionType",e.curveId.isEmpty()?"profile":"curve");row.put("outcome",e.outcome);row.put("started",e.started);row.put("ready",e.ready);row.put("ended",e.ended);row.put("observedMs",e.observedMs);row.put("counted",e.counted);row.put("peakC",Float.isFinite(e.peak)?e.peak:JSONObject.NULL);rows.put(row);}o.put("sessions",rows);return o.toString();}
 private static void save(Context c){try{Store.prefs(c).edit().putString("dab_analytics_v1",document(c)).apply();}catch(Exception ignored){}}
 static synchronized void clear(Context c){revision++;ReplayStore.clear(c);get(c).clear();save(c);}
 private AnalyticsStore(){}
}
