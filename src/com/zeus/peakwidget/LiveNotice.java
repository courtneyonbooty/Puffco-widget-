package com.zeus.peakwidget;

import android.app.*;
import android.content.*;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.PowerManager;
import android.os.SystemClock;

/** A standard ongoing notification. A command belongs to one observed cycle only. */
final class LiveNotice {
    static final String ORIGIN="session-notice";
    static Intent control(Context c){
        return new Intent(c,MainActivity.class).putExtra("page","home")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }
    static boolean locked(Context c){
        return c.getSystemService(KeyguardManager.class).isKeyguardLocked()
            || !c.getSystemService(PowerManager.class).isInteractive();
    }
    static boolean details(Context c){
        return Store.prefs(c).getBoolean("lock_details",false);
    }
    static float left(Store.Snapshot s){
        return SessionPresentation.remaining(s.fresh(),s.state,s.curveStarted,s.curveDuration,s.curveElapsed,s.total,s.elapsed);
    }
    static String battery(Store.Snapshot s){return s.battery>=0&&s.battery<=100?s.battery+"%":"—";}
    static boolean running(Store.Snapshot s){return s.connected&&Protocol.active(s.state);}
    static boolean accepts(Store.Snapshot s,Intent i){
        if(i==null||!ORIGIN.equals(i.getStringExtra("origin")))return true;
        if(!s.connected||s.noticeToken.isEmpty()||!s.noticeToken.equals(i.getStringExtra("notice_token")))return false;
        if(PeakService.END.equals(i.getAction()))return running(s);
        return PeakService.DISCONNECT.equals(i.getAction())&&ChamberCare.idle(s)&&!s.awaitingStart;
    }
    private static Notification.Action action(Context c,Store.Snapshot s,String cmd,String label){
        Intent i=new Intent(c,PeakService.class).setAction(cmd).putExtra("origin",ORIGIN)
            .setData(Uri.parse("puffcoplus://notice/"+s.noticeToken)).putExtra("notice_token",s.noticeToken);
        PendingIntent pi=PendingIntent.getForegroundService(c,301,i,PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder((Icon)null,label,pi)
            .setAuthenticationRequired(!cmd.equals(PeakService.END)||!details(c)).build();
    }
    static Notification make(Context c,Store.Snapshot s,boolean isLocked){
        boolean live=running(s),reveal=live&&details(c);
        PendingIntent open=PendingIntent.getActivity(c,1,control(c),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification hidden=new Notification.Builder(c,"connection").setSmallIcon(R.drawable.ic_puffco_mono)
            .setContentTitle("Puffco+").setContentText("Unlock to see device details")
            .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setContentIntent(open).build();
        if(isLocked&&!reveal)return hidden;
        Notification.Builder n=new Notification.Builder(c,"connection").setSmallIcon(R.drawable.ic_puffco_mono)
            .setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true).setShowWhen(false)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setVisibility(reveal?Notification.VISIBILITY_PUBLIC:Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden);
        if(!s.connected)return n.setContentTitle("Puffco+").setContentText(s.status).build();
        String device=DeviceLabel.readable(s.device);
        if(!live){
            if(ChamberCare.idle(s)&&!s.awaitingStart&&!s.noticeToken.isEmpty())
                n.addAction(action(c,s,PeakService.DISCONNECT,"Disconnect"));
            return n.setContentTitle(device).setContentText((s.awaitingStart?"Checking start…":Protocol.stateName(s.state))+
                (s.readable()?"  ·  "+battery(s)+" battery":"")).build();
        }
        boolean stopping=PeakService.END.equals(s.pending);
        float remaining=left(s),total=s.curveStarted?s.curveDuration:s.total;
        String title=s.fresh()?Store.measuredTemp(s.temp,Store.fahrenheit(c)):"Waiting for a reading";
        if(Float.isFinite(remaining)){
            title+="  ·  "+Protocol.clock(remaining)+" left";
            n.setProgress(1000,Math.min(1000,Math.max(0,Math.round((total-remaining)*1000/total))),false);
        }
        String sub=device+(s.fresh()&&s.battery>=0?"  ·  "+battery(s)+" battery":"");
        if(stopping){title="Stopping…";sub="Waiting for the device";}
        else if(s.stopUnconfirmed){title="Stop unconfirmed";sub="Check the device. It may still be running.";}
        if(!stopping&&!s.noticeToken.isEmpty())n.addAction(action(c,s,PeakService.END,s.stopUnconfirmed?"Retry stop":"Stop"));
        return n.setContentTitle(title).setContentText(sub).build();
    }

    static void refresh(Context c){
        PeakService service=PeakService.instance;if(service!=null)service.refreshNotice(true);
    }
    private LiveNotice(){}
}
