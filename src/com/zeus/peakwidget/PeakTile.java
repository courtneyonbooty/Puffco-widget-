package com.zeus.peakwidget;

import android.Manifest;
import android.app.PendingIntent;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.*;
import android.service.quicksettings.*;

/** Observe published snapshots only while the shade is listening. Never issue a heat command. */
public final class PeakTile extends TileService {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean listening;
    private String last="";
    private long tapped;
    private final Runnable tick=new Runnable(){
        public void run(){if(listening){update();handler.postDelayed(this,1000);}}
    };
    @Override public void onStartListening(){super.onStartListening();listening=true;last="";handler.removeCallbacks(tick);tick.run();}
    @Override public void onStopListening(){listening=false;handler.removeCallbacks(tick);super.onStopListening();}
    @Override public void onDestroy(){handler.removeCallbacks(tick);super.onDestroy();}
    private boolean saved(){return BluetoothAdapter.checkBluetoothAddress(Store.prefs(this).getString("address",""));}
    private boolean permitted(){return checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
    static String subtitle(Store.Snapshot s,boolean locked,boolean permission,boolean saved){
        if(locked)return "Unlock for details";
        if(!permission)return "Permission needed";
        if(!s.connected){
            if(PeakService.CONNECT.equals(s.pending)||s.status.startsWith("Connecting")||s.status.startsWith("Reconnecting"))return s.status.startsWith("Reconnecting")?"Reconnecting…":"Connecting…";
            return saved?"Tap to connect":"Set up device";
        }
        if(s.stopUnconfirmed)return "Check device";
        if(s.awaitingStart)return "Checking start…";
        String level=s.readable()&&s.battery>=0?" · "+LiveNotice.battery(s):"";
        if(Protocol.active(s.state)){
            float left=LiveNotice.left(s);
            return (Float.isFinite(left)?Protocol.clock(left)+" left":s.fresh()?"In session":"Checking session")+level;
        }
        return "Connected"+level;
    }
    private void update(){
        Tile t=getQsTile();if(t==null)return;
        Store.Snapshot s=PeakService.snapshot(this);
        boolean locked=isLocked()||LiveNotice.locked(this);
        boolean active=s.connected&&permitted()&&!locked;
        String value=subtitle(s,locked,permitted(),saved());
        if(!active&&"Tap to connect".equals(value)&&tapped>0&&SystemClock.elapsedRealtime()-tapped<2500)value="Connecting…";
        String key=active+value;if(key.equals(last))return;
        t.setState(active?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);
        t.setLabel("Puffco+");t.setSubtitle(value);t.setContentDescription("Puffco+, "+value);
        t.setStateDescription(value);t.updateTile();last=key;
    }
    @Override public void onClick(){
        super.onClick();
        if(isLocked()){unlockAndRun(this::unlocked);return;}
        unlocked();
    }
    private void unlocked(){
        if(isLocked()||LiveNotice.locked(this))return;
        Store.Snapshot s=PeakService.snapshot(this);
        if(s.connected||!permitted()||!saved()){openControl();return;}
        if(s.busy||!s.pending.isEmpty()||s.status.startsWith("Reconnecting")||
            tapped>0&&SystemClock.elapsedRealtime()-tapped<2500)return;
        try{
            startForegroundService(new Intent(this,PeakService.class).setAction(PeakService.CONNECT).putExtra("origin","tile"));
            tapped=SystemClock.elapsedRealtime();update();
        }catch(RuntimeException backgroundRestricted){openControl();}
    }
    @SuppressWarnings("deprecation") private void openControl(){
        Intent i=LiveNotice.control(this);
        if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,302,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        else startActivityAndCollapse(i);
    }
}
