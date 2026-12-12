package com.zeus.peakwidget;

import android.app.*;
import android.content.*;
import android.util.Log;
import org.json.JSONObject;

/** Only confirmed observations reach here. UI edits and imports share the analytics lock. */
final class InsightStore {
    static final String LOG="usage_v1_",ICON="chamber_icon_";
    private static long run;
    private static String samplePeer="";
    static String key(String address){
        String k=DeviceAppearancePolicy.key(true,address);
        return k.isEmpty()?"":k.substring("device_appearance_".length());
    }
    static String address(Context c,Store.Snapshot s){
        return s.connected?s.deviceAddress:Store.prefs(c).getString("address","");
    }
    static UsageLog load(Context c,String key){
        String raw=Store.prefs(c).getString(LOG+key,"");
        if(raw.isEmpty())return new UsageLog();
        try{return UsageLog.read(new JSONObject(raw));}
        catch(Exception e){throw new IllegalStateException("Tracking history could not be read",e);}
    }
    interface Change {void apply(UsageLog log);}
    static void edit(Context c,String key,Change change){
        synchronized(AnalyticsStore.class){
            if(key.isEmpty())throw new IllegalStateException("Connect a device first");
            UsageLog log=load(c,key);
            change.apply(log);
            try{Store.prefs(c).edit().putString(LOG+key,log.json().toString()).apply();}
            catch(Exception e){throw new IllegalStateException("Unable to save tracking history",e);}
        }
    }
    static void connected(Context c,String address,int type){
        synchronized(AnalyticsStore.class){
            reset();
            type(c,address,type);
        }
    }
    static void type(Context c,String address,int type){
        String key=key(address);
        if(key.isEmpty())return;
        try{edit(c,key,l->{l.type=type>=0&&type<=3?type:-1;l.typeAt=System.currentTimeMillis();});}
        catch(Exception e){Log.w("Puffco+","Chamber metadata unavailable");}
    }
    static void reset(){run=0;samplePeer="";}
    static void observe(Context c,Store.Snapshot s,boolean attempted,SessionLedger.Entry counted,SessionLedger.Entry finished){
        if(!attempted&&counted==null&&finished==null)return;
        String key=key(s.deviceAddress);if(key.isEmpty())return;
        long now=System.currentTimeMillis();
        if(!key.equals(samplePeer)){run=now;samplePeer=key;}
        if(attempted&&s.battery<0)run=now;
        boolean[] notify={false};
        try{
            edit(c,key,l->{
                if(attempted&&s.battery>=0)l.record(new UsageLog.Reading(now,s.battery,s.charging,run));
                if(counted!=null&&l.addUse(counted.id,counted.started,counted.ready)){
                    UsageLog.Chamber part=l.current();
                    notify[0]=part.interval>0&&l.count(part.since())==part.interval;
                }
                if(finished!=null){
                    UsageLog.Use u=l.uses.get(finished.id);
                    if(u!=null&&finished.ended>=u.ready)u.end=finished.ended;
                }
            });
            if(notify[0])remind(c,key);
        }catch(Exception e){Log.w("Puffco+","Tracking update unavailable");}
    }
    static void remind(Context c,String key){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(!nm.areNotificationsEnabled())return;
        nm.createNotificationChannel(new NotificationChannel("chamber","Cleaning reminders",NotificationManager.IMPORTANCE_DEFAULT));
        Intent open=new Intent(c,InsightsActivity.class).putExtra("page","chamber").putExtra("reminderKey",key);
        PendingIntent tap=PendingIntent.getActivity(c,key.hashCode(),open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        nm.notify(key,77,new Notification.Builder(c,"chamber").setSmallIcon(R.drawable.ic_puffco_mono)
            .setContentTitle("Chamber cleaning reminder").setContentText("You’ve reached your chosen session count.")
            .setContentIntent(tap).setAutoCancel(true).build());
    }
    private InsightStore(){}
}
