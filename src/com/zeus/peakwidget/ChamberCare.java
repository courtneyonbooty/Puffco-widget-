package com.zeus.peakwidget;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.widget.Toast;
import org.json.JSONObject;

/** One source for the cleaning state shown by the app and enforced by the service. */
final class ChamberCare {
    static final String ACTION="Mark as cleaned";
    static final String NOTICE="Clean your chamber before the next session.";

    private final String key,part;
    private final long since;
    private final int count;
    private ChamberCare(String key,UsageLog log){
        this.key=key;
        part=log.current().id;
        since=log.current().since();
        count=log.sinceClean(log.current());
    }

    // The whole record is replaced by a clean, undo, replacement, restore or session.
    // Avoid parsing the battery trace on every redraw of Control and every widget size.
    private static String cachedAddress="",cachedKey="",cachedRaw;
    private static ChamberCare cachedDue;
    static synchronized ChamberCare due(Context c,Store.Snapshot s){
        if(!s.connected||s.deviceAddress==null||s.deviceAddress.isEmpty())return null;
        if(!s.deviceAddress.equals(cachedAddress)){
            cachedAddress=s.deviceAddress;
            cachedKey=InsightStore.key(cachedAddress);
            cachedRaw=null;
        }
        if(cachedKey.isEmpty())return null;
        String raw=Store.prefs(c).getString(InsightStore.LOG+cachedKey,"");
        if(raw.equals(cachedRaw))return cachedDue;
        cachedRaw=raw;cachedDue=null;
        if(!raw.isEmpty())try{
            UsageLog log=UsageLog.read(new JSONObject(raw));
            if(log.cleaningDue())cachedDue=new ChamberCare(cachedKey,log);
        }catch(Exception e){
            android.util.Log.w("Puffco+","Cleaning history could not be read");
        }
        return cachedDue;
    }

    static boolean idle(Store.Snapshot s){
        return s.connected&&s.readable()&&Protocol.idle(s.state)&&!s.curveActive&&!s.busy&&s.pending.isEmpty();
    }

    static boolean prompt(Activity owner,Store.Snapshot snapshot,Runnable refresh){
        ChamberCare shown=due(owner,snapshot);
        if(shown==null)return false;
        if(!idle(snapshot)){
            Toast.makeText(owner,"Wait for the device to be idle.",Toast.LENGTH_SHORT).show();
            return true;
        }
        new AppDialog.Builder(owner).setTitle("Chamber cleaning due")
            .setMessage(shown.count+(shown.count==1?" session recorded. ":" sessions recorded. ")+
                "After cleaning your chamber, confirm to reset the counter. Your session history stays intact.")
            .setNegativeButton("Cancel",null).setPositiveButton(ACTION,(dialog,which)->{
                try{
                    Store.Snapshot now=PeakService.snapshot(owner);
                    if(!idle(now)||!shown.key.equals(InsightStore.key(now.deviceAddress)))
                        throw new IllegalStateException("Device changed. Check the connection and try again.");
                    InsightStore.edit(owner,shown.key,log->{
                        UsageLog.Chamber current=log.current();
                        if(!current.id.equals(shown.part)||current.since()!=shown.since||!log.cleaningDue()||
                                log.sinceClean(current)!=shown.count)
                            throw new IllegalStateException("Chamber record changed. Check it and try again.");
                        current.modified=System.currentTimeMillis();
                        current.cleans.add(current.modified);
                    });
                    changed(owner,shown.key);
                    Toast.makeText(owner,"Cleaning saved. Counter reset.",Toast.LENGTH_SHORT).show();
                }catch(IllegalStateException e){
                    Toast.makeText(owner,e.getMessage(),Toast.LENGTH_LONG).show();
                }
                refresh.run();
            }).show();
        return true;
    }

    static void changed(Context c,String key){
        c.getSystemService(NotificationManager.class).cancel(key,77);
        PeakWidget.clearStartArms();
        PeakWidget.updateAll(c);
    }

    static final class Required extends IllegalStateException {
        Required(){super(NOTICE);}
    }
    static void checkStart(Context c,Store.Snapshot s){
        if(due(c,s)!=null)throw new Required();
    }
}
