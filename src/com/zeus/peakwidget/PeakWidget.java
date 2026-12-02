package com.zeus.peakwidget;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;
import java.util.*;

public final class PeakWidget extends AppWidgetProvider {
 static PendingIntent open(Context c,String page,int request){return PendingIntent.getActivity(c,request,new Intent(c,MainActivity.class).setAction("com.zeus.peakwidget.OPEN_"+page).putExtra("page",page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static PendingIntent command(Context c,String action,int slot,int request){return PendingIntent.getForegroundService(c,request,new Intent(c,PeakService.class).setAction(action).putExtra("slot",slot),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void applyMode(Context c){try{AppWidgetManager.getInstance(c).updateAppWidgetProviderInfo(new ComponentName(c,PeakWidget.class),Store.prefs(c).getBoolean("compact_widget",false)?"compact_info":"android.appwidget.provider");}catch(IllegalArgumentException ignored){}}
 static void updateAll(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);int[] ids=m.getAppWidgetIds(new ComponentName(c,PeakWidget.class));if(ids.length>0)render(c,m,ids);}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){render(c,m,ids);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){render(c,m,new int[]{id});}
 static void render(Context c,AppWidgetManager m,int[] ids){
  Store.Snapshot s=PeakService.snapshot(c);boolean compact=Store.prefs(c).getBoolean("compact_widget",false);float scale=Math.max(1,c.getResources().getConfiguration().fontScale);
  // Android selects the best fitting layout locally during resize/rotation/stack changes.
  // Never derive a portrait layout from MIN_HEIGHT, which can describe landscape instead.
  Map<SizeF,RemoteViews> layouts=new LinkedHashMap<>();
  layouts.put(new SizeF(140,64),create(c,s,WidgetSizing.layout(140,64,compact,scale)));
  layouts.put(new SizeF(260,64),create(c,s,WidgetSizing.STRIP));
  layouts.put(new SizeF(250*scale,150*scale),create(c,s,WidgetSizing.layout(250*scale,150*scale,compact,scale)));
  if(!compact)layouts.put(new SizeF(250*scale,400*scale),create(c,s,WidgetSizing.layout(250*scale,400*scale,compact,scale)));
  RemoteViews responsive=new RemoteViews(layouts);for(int id:ids)m.updateAppWidget(id,responsive);
 }
 private static RemoteViews create(Context c,Store.Snapshot s,int type){
  boolean strip=type==WidgetSizing.STRIP,tiny=type==WidgetSizing.TINY,minimal=tiny||strip,full=type==WidgetSizing.FULL,live=s.fresh(),f=Store.fahrenheit(c);
  RemoteViews v=new RemoteViews(c.getPackageName(),strip?R.layout.widget_strip:tiny?R.layout.widget_tiny:full?R.layout.widget:R.layout.widget_compact);
  Store.Profile p=s.current();String timer="";
  if(live&&Float.isFinite(s.elapsed)){if(s.state==7)timer=" • "+Protocol.clock(s.elapsed)+" heat-up";else if(Protocol.active(s.state)&&Float.isFinite(s.total))timer=" • "+Protocol.clock(Math.max(0,s.total-s.elapsed))+" left";}
  String reading=live?Store.formatTemp(s.temp,f)+" • "+Protocol.stateName(s.state)+timer+"\n"+(s.selected>=0?p.name:""):"Disconnected • tap to connect";
  if(strip&&live){String detail=Protocol.stateName(s.state);if(s.state==7&&Float.isFinite(s.elapsed))detail="Heat "+Protocol.clock(s.elapsed);else if(Protocol.active(s.state)&&Float.isFinite(s.elapsed)&&Float.isFinite(s.total))detail="Left "+Protocol.clock(Math.max(0,s.total-s.elapsed));reading=Store.formatTemp(s.temp,f)+"\n"+detail;}
  v.setTextViewText(R.id.status,full?(live?"Bluetooth connected":s.connected?"Readings stale • open app":"Disconnected • tap to connect"):reading);
  v.setOnClickPendingIntent(R.id.status,open(c,"home",10));
  if(!minimal){
   v.setTextViewText(R.id.title,"PEAK PRO");v.setTextViewText(R.id.battery,live&&s.battery>=0?s.battery+"%":"—");v.setOnClickPendingIntent(R.id.title,open(c,"home",10));v.setOnClickPendingIntent(R.id.edit,open(c,"favourites",11));
  }
  if(!tiny){
   int[] fav=Store.favourites(c),views={R.id.fav0,R.id.fav1,R.id.fav2,R.id.fav3};
   for(int j=0;j<(strip?2:4);j++){int id=views[j];if(j<fav.length&&(!strip||live)){int slot=fav[j];Store.Profile x=s.profiles[slot];v.setViewVisibility(id,View.VISIBLE);v.setTextViewText(id,(s.selected==slot?"● ":"")+x.name);v.setTextColor(id,s.selected==slot?0xffdbaaff:0xffddd1e8);v.setContentDescription(id,"Select "+x.name+", "+x.details(f));v.setOnClickPendingIntent(id,live&&Protocol.idle(s.state)&&!s.busy?command(c,PeakService.SELECT,slot,110+slot):open(c,"profiles",20));}else v.setViewVisibility(id,View.GONE);}
  }
  if(full){v.setImageViewBitmap(R.id.ring,Ring.bitmap(s,f,400));v.setContentDescription(R.id.ring,live?Protocol.stateName(s.state)+", "+Store.formatTemp(s.temp,f):"Disconnected");v.setTextViewText(R.id.profile,s.selected>=0?p.name+" • "+p.details(f):"Saved profiles appear after connecting");v.setOnClickPendingIntent(R.id.ring,open(c,"home",10));v.setOnClickPendingIntent(R.id.open,open(c,"profiles",20));}
  v.setOnClickPendingIntent(R.id.start,open(c,"start",12));v.setTextColor(R.id.start,live&&Protocol.idle(s.state)&&!s.busy?0xffdfc2ff:0xff81728d);v.setOnClickPendingIntent(R.id.end,s.connected?command(c,PeakService.END,-1,30):open(c,"home",10));
  if(live)v.setChronometer(R.id.age,s.seen,minimal?"%s ago":"Last reading %s ago",true);
  else{v.setChronometer(R.id.age,SystemClock.elapsedRealtime(),null,false);v.setTextViewText(R.id.age,minimal?"Offline":"Open app to reconnect • chamber may still be hot");}
  return v;
 }
}
