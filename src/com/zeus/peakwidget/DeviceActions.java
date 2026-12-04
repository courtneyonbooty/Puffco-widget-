package com.zeus.peakwidget;
import android.content.*;import android.graphics.Color;import android.os.SystemClock;
final class DeviceActions {
 static Intent lantern(Context c,Store.Snapshot s){if(s.lanternUntil>SystemClock.elapsedRealtime())return new Intent(c,PeakService.class).setAction(PeakService.LIGHT_OFF);int color;try{color=Color.parseColor(Store.prefs(c).getString("device_light_color","#FFB347"));}catch(Exception e){color=0xffffb347;}int effect=new int[]{1,5,7,101}[Math.max(0,Math.min(3,Store.prefs(c).getInt("device_light_effect",1)))],timer=new int[]{60,300,600,1800,3600}[Math.max(0,Math.min(4,Store.prefs(c).getInt("device_light_timer",2)))];return new Intent(c,PeakService.class).setAction(PeakService.LIGHT_APPLY).putExtra("color",color).putExtra("effect",effect).putExtra("sleep_seconds",timer);}
 private DeviceActions(){}
}
