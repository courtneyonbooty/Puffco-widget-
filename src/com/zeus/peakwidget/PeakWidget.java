package com.zeus.peakwidget;
import android.Manifest;import android.app.*;import android.appwidget.*;import android.content.*;import android.content.pm.PackageManager;import android.net.Uri;import android.os.*;import android.util.SizeF;import android.util.TypedValue;import android.view.View;import android.widget.RemoteViews;import java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.AtomicInteger;
public class PeakWidget extends AppWidgetProvider {
 private static final ScheduledExecutorService painter=Executors.newSingleThreadScheduledExecutor();private static final AtomicInteger generation=new AtomicInteger();private static long lastFrame;
 private static final StartArm arms=new StartArm();
 static void clearStartArms(){arms.clear();}
 private static final String ARM_START="com.zeus.peakwidget.ARM_START";
 private static boolean confirmOn(Context c){return Store.prefs(c).getBoolean("widget_confirm_start",false);}
 private static String selection(Context c,Store.Snapshot s){CurveProgram curve=FavouriteItems.selected(c);Store.Profile p=s.current();return Store.prefs(c).getString("address","")+"|"+s.device+"|"+s.selected+"|"+p.temp+"|"+p.duration+"|"+(curve==null?"":curve.id);}
 private static String confirmLabel(Context c,Store.Snapshot s,int widget,String label){return confirmOn(c)&&arms.active(widget,selection(c,s),SystemClock.elapsedRealtime())?"Tap again":label;}
 private static PendingIntent guardStart(Context c,int widget,Store.Snapshot s,PendingIntent direct){if(!confirmOn(c))return direct;Intent arm=new Intent(c,PeakWidget.class).setAction(ARM_START).putExtra("widget",widget).putExtra("selection",selection(c,s)).putExtra("direct",direct).setData(Uri.parse("puffcoplus://widget/"+widget+"/arm"));return PendingIntent.getBroadcast(c,300+widget,arm,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 private static boolean quick(Context c,int widget){AppWidgetProviderInfo info=AppWidgetManager.getInstance(c).getAppWidgetInfo(widget);return info!=null&&info.provider.getClassName().equals(PeakQuickWidget.class.getName());}
 static PendingIntent open(Context c,String page,int request){return PendingIntent.getActivity(c,request,new Intent(c,MainActivity.class).setAction("com.zeus.peakwidget.OPEN_"+page).putExtra("page",page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static PendingIntent command(Context c,String action,int slot,int request){return command(c,action,slot,request,0);}
 private static PendingIntent command(Context c,String action,int slot,int request,int widget){return service(c,new Intent(c,PeakService.class).setAction(action).putExtra("slot",slot),request,widget);}
 private static PendingIntent service(Context c,Intent intent,int request,int widget){if(PeakService.LIGHT_APPLY.equals(intent.getAction())&&intent.getIntExtra("effect",1)==DeviceEffects.MUSIC&&!MusicCaptureService.capturing())return PendingIntent.getActivity(c,request,new Intent(c,LightingActivity.class).putExtra("request_music",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);intent.putExtra("origin","Widget "+widget);intent.setData(Uri.parse("puffcoplus://widget/"+widget+"/"+intent.getAction()+"/"+request));return PendingIntent.getForegroundService(c,request,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void applyMode(Context c){try{AppWidgetManager.getInstance(c).updateAppWidgetProviderInfo(new ComponentName(c,PeakWidget.class),Store.prefs(c).getBoolean("compact_widget",false)?"compact_info":"android.appwidget.provider");}catch(IllegalArgumentException ignored){}}
 static void updateAll(Context c){Context app=c.getApplicationContext();int token=generation.incrementAndGet();painter.execute(()->frame(app,token));}
 private static void frame(Context c, int token) {
  if (token != generation.get()) return;
  long now = SystemClock.elapsedRealtime();
  if (now - lastFrame < 1000) {
   painter.schedule(() -> frame(c, token), 1000 - (now - lastFrame), TimeUnit.MILLISECONDS);
   return;
  }
  AppWidgetManager manager = AppWidgetManager.getInstance(c);
  int[] verticalIds = manager.getAppWidgetIds(new ComponentName(c, PeakVerticalWidget.class));
  int[] compactIds = manager.getAppWidgetIds(new ComponentName(c, PeakCompactWidget.class));
  int[] ids = WidgetIds.merge(manager.getAppWidgetIds(new ComponentName(c, PeakWidget.class)),
          manager.getAppWidgetIds(new ComponentName(c, PeakQuickWidget.class)), verticalIds, compactIds);
  if (ids.length == 0) return;
  Store.Snapshot s = PeakService.snapshot(c);
  if (!s.readable() || s.busy || !s.pending.isEmpty() || s.curveActive || !Protocol.idle(s.state)) arms.clear();
  Assets normal = null, vertical = null;
  for (int id : ids) {
   try {
    boolean compact = WidgetIds.contains(compactIds, id);
    if (compact || WidgetIds.contains(verticalIds, id)) {
     if (vertical == null) vertical = new Assets(c, s, true);
     render(c, manager, id, s, vertical, compact);
    } else {
     if (normal == null) normal = new Assets(c, s);
     render(c, manager, id, s, normal, false);
    }
   } catch (RuntimeException e) {
    android.util.Log.w("PuffcoWidget", "Widget " + id + " render failed", e);
   }
  }
  lastFrame = now;
  boolean screen = c.getSystemService(PowerManager.class).isInteractive();
  boolean active = s.fresh() && Protocol.active(s.state);
  boolean connecting = ConnectionIndicator.state(s.connected, s.readable(), s.busy, s.status, s.state)
          == ConnectionIndicator.CONNECTING;
  if (screen && (active || connecting) && token == generation.get())
   painter.schedule(() -> frame(c, token), 1000, TimeUnit.MILLISECONDS);
 }
 private static void render(Context c, AppWidgetManager manager, int id, Store.Snapshot s, Assets assets,
                            boolean compact) {
  Bundle options = manager.getAppWidgetOptions(id);
  ArrayList<SizeF> reported = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
  LinkedHashSet<SizeF> sizes = new LinkedHashSet<>();
  if (reported != null) for (SizeF size : reported) {
   if (sizes.size() >= 16) break;
   if (size != null && size.getWidth() > 0 && size.getHeight() > 0
           && size.getWidth() < 2000 && size.getHeight() < 2000) sizes.add(size);
  }
  if (sizes.isEmpty()) {
   // Preserve a single cell on launchers that only supply min/max dimensions.
   int minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, compact ? 110 : assets.vertical ? 40 : 300);
   int minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, compact ? 48 : assets.vertical ? 40 : 240);
   int maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, minW);
   int maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, minH);
   int w = compact ? 110 : assets.vertical ? 40 : 100, h = compact ? 48 : assets.vertical ? 40 : 64;
   sizes.add(new SizeF(Math.max(w, minW), Math.max(h, maxH)));
   sizes.add(new SizeF(Math.max(w, maxW), Math.max(h, minH)));
  }
  LinkedHashMap<SizeF, RemoteViews> views = new LinkedHashMap<>();
  for (SizeF size : sizes)
   views.put(size, compact
           ? PeakCompactWidget.views(c, s, size.getWidth(), size.getHeight(), id, assets.ring, assets.battery)
           : atSize(c, s, size.getWidth(), size.getHeight(), id, assets));
  manager.updateAppWidget(id, new RemoteViews(views));
 }
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids)arms.clear(id);super.onDeleted(c,ids);}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){updateAll(c);}@Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){updateAll(c);}@Override public void onReceive(Context c,Intent i){super.onReceive(c,i);if(ARM_START.equals(i.getAction())){int widget=i.getIntExtra("widget",-1);Store.Snapshot s=PeakService.snapshot(c);AppWidgetProviderInfo info=AppWidgetManager.getInstance(c).getAppWidgetInfo(widget);CurveProgram curve=FavouriteItems.selected(c);boolean valid=ChamberCare.due(c,s)==null&&info!=null&&info.provider.getPackageName().equals(c.getPackageName())&&s.readable()&&!s.busy&&s.pending.isEmpty()&&!s.curveActive&&Protocol.idle(s.state)&&(curve==null?s.current().valid:FavouriteItems.prepared(s,curve));String expected=i.getStringExtra("selection");if(!valid||!selection(c,s).equals(expected)){arms.clear(widget);updateAll(c);return;}if(!confirmOn(c)||arms.tap(widget,expected,SystemClock.elapsedRealtime())){arms.clear(widget);PendingIntent action=i.getParcelableExtra("direct");try{if(action!=null)action.send();}catch(PendingIntent.CanceledException ignored){}}else{Context app=c.getApplicationContext();painter.schedule(()->updateAll(app),StartArm.WINDOW_MS+150,TimeUnit.MILLISECONDS);}updateAll(c);return;}if("com.zeus.peakwidget.CHOOSE_CURVE".equals(i.getAction())){Store.Snapshot s=PeakService.snapshot(c);if(s.readable()&&!s.busy&&!s.curveActive&&s.pending.isEmpty()&&Protocol.idle(s.state))FavouriteItems.selectCurve(c,i.getStringExtra("curve_id"));return;}if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())||Intent.ACTION_CONFIGURATION_CHANGED.equals(i.getAction()))updateAll(c);}
 private static final class Assets {
  final android.graphics.Bitmap ring, battery, curve, mist;
  final CurveProgram program;
  final boolean vertical;

  Assets(Context c, Store.Snapshot s) { this(c, s, false); }
  Assets(Context c, Store.Snapshot s, boolean vertical) {
   this.vertical = vertical;
   float fraction = s.readable() ? ProgressModel.fraction(s.state, s.temp, s.initialTemp,
           s.deviceTarget, s.elapsed, s.total) : 0;
   if (s.curveActive && s.curveStarted && s.state == 8 && s.curveDuration > 0)
    fraction = ProgressModel.clamp(s.curveElapsed / s.curveDuration);
   ring = Ring.bitmap(c, s, vertical ? 240 : 320, s.temp, fraction, true, vertical);
   battery = BatteryView.bitmap(c, s, vertical ? 64 : 88);
   program = vertical ? null : WidgetCurve.selected(c, s);
   curve = vertical ? null : WidgetCurve.image(c, s, program);
   mist = vertical ? null : SessionSmoke.widget(c, s, 240);
  }
 }
 private static PendingIntent chooseCurve(Context c,String id,int widget){Intent i=new Intent(c,PeakWidget.class).setAction("com.zeus.peakwidget.CHOOSE_CURVE").putExtra("curve_id",id).setData(Uri.parse("puffcoplus://widget/"+widget+"/curve/"+id));return PendingIntent.getBroadcast(c,widget,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 private static PendingIntent startCurve(Context c,Store.Snapshot s,int widget){try{return service(c,FavouriteItems.start(c,s),800,widget);}catch(Exception e){CurveProgram p=FavouriteItems.selected(c);return PendingIntent.getActivity(c,810+widget,FavouriteItems.editor(c,p==null?"":p.id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}}
 static PendingIntent reconnect(Context c){if(!Store.prefs(c).getString("address","").isEmpty()&&c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED&&c.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED){android.bluetooth.BluetoothManager m=c.getSystemService(android.bluetooth.BluetoothManager.class);if(m!=null&&m.getAdapter()!=null&&m.getAdapter().isEnabled())return command(c,PeakService.CONNECT,-1,401);}return open(c,"connect",12);}
 // Kept for existing native instrumentation. Production always uses actual launcher dimensions.
 private static RemoteViews create(Context c,Store.Snapshot s,int type){float[][] sizes={{140,64},{320,240},{340,420},{350,96},{340,320},{340,700},{340,560},{600,330},{180,190}};float[] size=sizes[Math.max(0,Math.min(sizes.length-1,type))];return atSize(c,s,size[0],size[1],0,new Assets(c,s));}
 static RemoteViews atSize(Context c,Store.Snapshot s,float width,float height,int widget){return atSize(c,s,width,height,widget,new Assets(c,s));}
 private static RemoteViews atSize(Context c,Store.Snapshot s,float width,float height,int widget,Assets assets){
  if (assets.vertical) return PeakVerticalWidget.views(c, s, width, height, widget, assets.ring, assets.battery);
  WidgetPlan plan=quick(c,widget)?WidgetPlan.quick(width,height,c.getResources().getConfiguration().fontScale):WidgetPlan.of(width,height,c.getResources().getConfiguration().fontScale);int type=plan.type;boolean mini=type==WidgetPlan.MINI,strip=type==WidgetPlan.STRIP,small=type==WidgetPlan.SMALL,offlineLabel=small&&width<240&&width/height<1.35f,full=type==WidgetPlan.SQUARE||type==WidgetPlan.TALL,rich=type==WidgetPlan.PORTRAIT||type==WidgetPlan.TALL||type==WidgetPlan.WIDE,readable=s.readable(),fahrenheit=Store.fahrenheit(c),light=Ui.light(c);ThemeSpec.Palette p=Ui.colors(c);Store.Profile profile=s.current();float displayDuration=SessionTiming.total(s.curveActive,s.curveDuration,s.state,s.total,profile.valid?profile.duration:0);
  int layout=mini?R.layout.widget_tiny:strip?R.layout.widget_strip:small?R.layout.widget_small_square:type==WidgetPlan.COMPACT?R.layout.widget_compact:type==WidgetPlan.MEDIUM?R.layout.widget_medium:type==WidgetPlan.PORTRAIT?R.layout.widget_portrait:type==WidgetPlan.TALL?R.layout.widget_tall:type==WidgetPlan.WIDE?R.layout.widget_wide:R.layout.widget;
  RemoteViews v=new RemoteViews(c.getPackageName(),layout);v.setInt(R.id.widget_root,"setBackgroundResource",light?R.drawable.widget_bg_light:R.drawable.widget_bg);v.setColorStateList(R.id.widget_root,"setBackgroundTintList",android.content.res.ColorStateList.valueOf(p.surface));v.setViewPadding(R.id.widget_root,0,0,0,0);v.setViewPadding(R.id.widget_content,Ui.dp(c,8),Ui.dp(c,strip?4:8),Ui.dp(c,8),Ui.dp(c,strip?4:8));v.setOnClickPendingIntent(R.id.widget_root,open(c,"home",23));
  int connection=ConnectionIndicator.state(s.connected,readable,s.busy,s.status,s.state);v.setImageViewBitmap(R.id.connection_icon,ConnectionGlyph.bitmap(c,s));v.setContentDescription(R.id.connection_icon,ConnectionIndicator.label(connection,s.status));v.setOnClickPendingIntent(R.id.connection_icon,s.connected?open(c,"home",24):reconnect(c));
  String name=offlineLabel?ConnectionIndicator.label(connection,s.status):"";
  v.setTextViewText(R.id.status,mini?(readable?Store.formatTemp(s.temp,fahrenheit):"—"):name);v.setTextColor(R.id.status,mini?SessionPresentation.temperatureInk(p,readable,s.state):p.ink);v.setViewVisibility(R.id.status,mini||(!s.connected&&offlineLabel)?View.VISIBLE:View.GONE);v.setContentDescription(R.id.status,offlineLabel?name:"Measured temperature");v.setOnClickPendingIntent(R.id.status,s.connected?open(c,"home",10):reconnect(c));
  if(!mini){int headerHeight=Math.max(24,Math.round(20*c.getResources().getConfiguration().fontScale));height(v,R.id.device_header,headerHeight);height(v,R.id.title,headerHeight);v.setImageViewBitmap(R.id.device_badge,DeviceGlyph.bitmap(c,s));v.setTextViewText(R.id.title,DeviceLabel.live(s.connected,s.device));v.setViewVisibility(R.id.title,DeviceLabel.identified(s.connected,s.device)?View.VISIBLE:View.INVISIBLE);v.setViewVisibility(R.id.device_badge,s.connected?View.VISIBLE:View.GONE);v.setContentDescription(R.id.device_badge,s.connected?DeviceAppearance.source(c,s):"No device connected");v.setTextColor(R.id.title,p.ink);v.setContentDescription(R.id.title,s.connected?DeviceLabel.live(true,s.device)+". Open app":"No device connected");v.setOnClickPendingIntent(R.id.title,open(c,"home",25));v.setImageViewBitmap(R.id.battery_icon,assets.battery);v.setContentDescription(R.id.battery_icon,readable&&s.battery>=0?s.battery+" percent battery":"Battery unavailable");v.setImageViewBitmap(R.id.ring,assets.ring);v.setContentDescription(R.id.ring,readable?Store.formatTemp(s.temp,fahrenheit):"Measured temperature unavailable");int ringSize=type==WidgetPlan.TALL&&assets.curve==null?Math.min((int)width-40,Math.max(plan.ring,(int)Math.min(280,height-370))):plan.ring;if(type==WidgetPlan.PORTRAIT&&assets.curve!=null)ringSize=Math.max(60,ringSize-80);size(v,R.id.ring,strip?44:ringSize,strip?44:ringSize);if(type==WidgetPlan.COMPACT)v.setViewPadding(R.id.profile_details,0,0,0,0);float target=Float.isFinite(s.deviceTarget)?s.deviceTarget:profile.temp;String duration=Float.isFinite(displayDuration)?Math.round(displayDuration)+"s":"—";v.setTextViewText(R.id.target,s.connected&&profile.valid?"Target "+Store.formatTemp(target,fahrenheit)+" · "+duration:s.connected?"Target — · Duration —":"Not connected");v.setTextColor(R.id.target,p.secondary);v.setViewVisibility(R.id.target,View.GONE);if(small){v.setViewVisibility(R.id.target,View.GONE);if(height<195&&readable&&s.state==8)v.setTextViewText(R.id.status,String.format(java.util.Locale.UK,"%d:%02d remaining",remaining(s)/60,remaining(s)%60));}}
  if(!mini&&!strip&&!small){boolean timed=readable&&s.state==8,curve=timed&&s.curveActive&&s.curveStarted;float total=displayDuration,elapsed=curve?s.curveElapsed:timed?s.elapsed:0;boolean known=readable&&Float.isFinite(total)&&total>0&&Float.isFinite(elapsed);elapsed=known?Math.max(0,Math.min(total,elapsed)):0;v.setProgressBar(R.id.session_progress,1000,known&&timed?Math.round(elapsed/total*1000):0,false);v.setColorStateList(R.id.session_progress,"setProgressTintList",android.content.res.ColorStateList.valueOf(p.ink));v.setColorStateList(R.id.session_progress,"setProgressBackgroundTintList",android.content.res.ColorStateList.valueOf(p.line));height(v,R.id.session_progress,plan.bar);String phase=!readable?"—":s.state==7?"Heating":s.state==9?"Cooling":known?Math.round(elapsed)+"s elapsed":"—";v.setTextViewText(R.id.elapsed_label,phase);v.setTextViewText(R.id.timer,known&&s.state!=9?(Math.round(total)+"s total"):"—");v.setTextColor(R.id.elapsed_label,p.secondary);v.setTextColor(R.id.timer,p.secondary);v.setContentDescription(R.id.session_progress,timed&&known?Math.round(elapsed/total*100)+" percent session elapsed":phase);
   ArrayList<FavouriteItems.Item> favourites=FavouriteItems.list(c);int[] ids={R.id.fav0,R.id.fav1,R.id.fav2};v.setViewVisibility(R.id.favourite_row,favourites.isEmpty()?View.GONE:View.VISIBLE);height(v,R.id.favourite_row,plan.tiles);
   for(int j=0;j<3;j++){boolean exists=j<favourites.size();v.setViewVisibility(ids[j],exists?View.VISIBLE:View.GONE);if(!exists)continue;FavouriteItems.Item item=favourites.get(j);boolean available=readable&&!s.busy&&s.pending.isEmpty()&&!s.curveActive&&Protocol.idle(s.state);String text;PendingIntent action=null;boolean selected=false;
    if(item.curve()){CurveProgram savedCurve=FavouriteItems.find(c,item.curveId);text="∿ "+savedCurve.name+(s.connected?"\n"+Math.round(savedCurve.durationMs()/1000f)+"s · Curve":"");selected=s.connected&&item.curveId.equals(Store.prefs(c).getString("selected_favourite_curve",""));if(available)action=chooseCurve(c,item.curveId,widget);}
    else {Store.Profile fav=s.profiles[item.slot];text=fav.name+(s.connected?"\n"+(fav.valid?Store.formatTemp(fav.temp,fahrenheit)+" · "+fav.duration+"s":"Not read"):"");selected=s.connected&&FavouriteItems.selected(c)==null&&s.selected==item.slot;if(available&&fav.valid)action=command(c,PeakService.SELECT,item.slot,110+item.slot,widget);}
    v.setTextViewText(ids[j],text);v.setTextColor(ids[j],available?p.ink:p.disabled);v.setInt(ids[j],"setBackgroundResource",selected?(light?R.drawable.profile_selected_light:R.drawable.profile_selected):(light?R.drawable.chip_light:R.drawable.chip));height(v,ids[j],plan.tiles);v.setOnClickPendingIntent(ids[j],action);v.setContentDescription(ids[j],text+(selected?", selected":"")+(available?"":". Unavailable; connect to use"));}

  }
  if(strip)favouriteTiles(v,c,s,WidgetPlan.stripCapacity(width,c.getResources().getConfiguration().fontScale),widget,p,false);
  if(type==WidgetPlan.TALL||type==WidgetPlan.PORTRAIT||type==WidgetPlan.WIDE){boolean show=assets.curve!=null;v.setViewVisibility(R.id.curve_panel,show?View.VISIBLE:View.GONE);if(show){v.setImageViewBitmap(R.id.curve_panel,assets.curve);v.setContentDescription(R.id.curve_panel,(s.curveActive?"Running curve ":"Selected curve ")+assets.program.name);}}
  if(type==WidgetPlan.TALL||type==WidgetPlan.PORTRAIT){v.setTextViewText(R.id.target_card,"Target\n"+(s.connected&&profile.valid?Store.formatTemp(Float.isFinite(s.deviceTarget)?s.deviceTarget:profile.temp,fahrenheit):"—"));v.setTextViewText(R.id.duration_card,"Duration\n"+(readable&&Float.isFinite(displayDuration)?Math.round(displayDuration)+"s":"—"));v.setTextColor(R.id.target_card,p.ink);v.setTextColor(R.id.duration_card,p.ink);}
  v.setViewVisibility(R.id.session_mist,assets.mist==null?View.GONE:View.VISIBLE);if(assets.mist!=null)v.setImageViewBitmap(R.id.session_mist,assets.mist);
  if(rich){v.setViewVisibility(R.id.secondary_controls,plan.extras?View.VISIBLE:View.GONE);boolean idle=readable&&!s.busy&&s.pending.isEmpty()&&!s.curveActive&&Protocol.idle(s.state);boolean boost=s.canBoost();extra(v,c,R.id.boost_action,"Boost",boost?command(c,PeakService.BOOST,s.selected,610,widget):null,boost,p);boolean stealth=readable&&!s.busy&&s.pending.isEmpty();extra(v,c,R.id.stealth_action,"Stealth "+(!readable?(s.stealthRequested?"requested":"—"):s.stealthRequested?s.stealthConfirmed&&s.stealth==1?"on":"requested":s.stealth==1?"on":s.stealth==0?"off":"—"),stealth?service(c,new Intent(c,PeakService.class).setAction(PeakService.STEALTH).putExtra("enabled",!(s.stealthRequested||s.stealth==1)),611,widget):null,stealth,p);extra(v,c,R.id.lantern_action,"Lantern "+(!readable?"—":s.lanternUntil>SystemClock.elapsedRealtime()?"on":"off"),idle&&!s.stealthRequested&&s.stealth==0?service(c,DeviceActions.lantern(c,s),612,widget):null,idle&&!s.stealthRequested&&s.stealth==0,p);}
  bindPrimary(v, c, s, widget, name, p, false);
  if (!mini && !strip) height(v, R.id.start, plan.button);
  return v;
 }

 // Every provider uses the same command eligibility, pending intents and optional two-tap guard.
 static void bindPrimary(RemoteViews v, Context c, Store.Snapshot s, int widget, String name,
                         ThemeSpec.Palette p, boolean narrow) {
  boolean readable = s.readable(), light = Ui.light(c);
  boolean ending = s.connected && (s.awaitingStart || s.curveActive || Protocol.active(s.state));
  boolean pending = (s.busy || !s.pending.isEmpty()) && (!ending || (!s.awaitingStart && s.pending.equals(PeakService.START))
          || s.pending.equals(PeakService.CURVE_START) || s.pending.equals(PeakService.END));
  boolean idle = readable && !s.busy && s.pending.isEmpty() && Protocol.idle(s.state);
  CurveProgram chosen = FavouriteItems.selected(c);
  boolean curveReady = FavouriteItems.prepared(s, chosen);
  boolean canStart = chosen == null ? idle && s.current().valid : curveReady;
  boolean clean=!ending&&ChamberCare.due(c,s)!=null;
  String label;
  PendingIntent action = null;
  if (pending) {
   label = !s.connected ? "Connecting…" : s.pending.equals(PeakService.END) ? "Stopping…" : "Starting…";
  } else if (!s.connected) {
   label = "Reconnect";
   action = reconnect(c);
  } else if (ending) {
   label = "Stop";
   action = command(c,PeakService.END,-1,31,widget);
  } else if (clean) {
   label = "Clean chamber";
   action = open(c,"home",32);
  } else if (chosen != null && !curveReady) {
   label = "Prepare curve";
   if (idle) action = startCurve(c, s, widget);
  } else {
   label = confirmLabel(c, s, widget, chosen != null ? "Start curve" : "Start");
   if (chosen != null && idle) action = guardStart(c,widget,s,startCurve(c,s,widget));
   else if (canStart) action = guardStart(c,widget,s,command(c,PeakService.START,s.selected,200+s.selected,widget));
  }
  String display = label;
  if (narrow) {
   if (pending) display = "…";
   else if (!s.connected) display = "Connect";
   else if (clean) display = "Clean";
   else if (label.equals("Start curve")) display = "Start";
   else if (label.equals("Prepare curve")) display = "Prepare";
   else if (label.equals("Tap again")) display = "Again";
  }
  v.setTextViewText(R.id.start, display);
  v.setTextColor(R.id.start, pending || s.connected && !ending && !clean && !canStart && chosen == null ? p.disabled : p.actionInk);
  v.setInt(R.id.start, "setBackgroundResource", pending ? (light ? R.drawable.chip_light : R.drawable.chip)
          : (light ? R.drawable.selected_light : R.drawable.selected));
  v.setColorStateList(R.id.start, "setBackgroundTintList", android.content.res.ColorStateList.valueOf(pending ? p.well : p.action));
  v.setOnClickPendingIntent(R.id.start, action);
  v.setContentDescription(R.id.start, (label + " " + name).trim());
 }

 static void favouriteTiles(RemoteViews views, Context context, Store.Snapshot state, int capacity,
                            int widget, ThemeSpec.Palette palette, boolean narrow) {
  ArrayList<FavouriteItems.Item> items=FavouriteItems.list(context);
  boolean show=!items.isEmpty()&&capacity>=items.size();
  views.setViewVisibility(R.id.favourite_row,show?View.VISIBLE:View.GONE);
  views.setViewVisibility(R.id.favourite_picker,show?View.GONE:View.VISIBLE);
  if(!show){views.setTextViewText(R.id.favourite_picker,items.isEmpty()?(narrow?"Add":"Add favourite"):"Favourites");views.setTextColor(R.id.favourite_picker,palette.ink);views.setInt(R.id.favourite_picker,"setBackgroundResource",Ui.light(context)?R.drawable.chip_light:R.drawable.chip);views.setContentDescription(R.id.favourite_picker,items.isEmpty()?"Add favourites in the app":"Open favourites to choose a profile or curve");views.setOnClickPendingIntent(R.id.favourite_picker,open(context,items.isEmpty()?"favourites":"profiles",702));return;}
  int[] labels={R.id.fav0,R.id.fav1,R.id.fav2},boxes={R.id.strip_box0,R.id.strip_box1,R.id.strip_box2},backgrounds={R.id.strip_bg0,R.id.strip_bg1,R.id.strip_bg2};
  android.graphics.Bitmap selected=WidgetTile.bitmap(palette,true),normal=WidgetTile.bitmap(palette,false);
  for(int i=0;i<3;i++){
   boolean exists=i<items.size();views.setViewVisibility(boxes[i],exists?View.VISIBLE:View.GONE);if(!exists)continue;
   FavouriteItems.Item item=items.get(i);boolean available=state.readable()&&!state.busy&&state.pending.isEmpty()&&!state.curveActive&&Protocol.idle(state.state);boolean active=false;String name;PendingIntent action=null;
   if(item.curve()){CurveProgram program=FavouriteItems.find(context,item.curveId);name=program==null?"Unavailable curve":program.name;active=state.readable()&&item.curveId.equals(Store.prefs(context).getString("selected_favourite_curve",""));if(available&&program!=null)action=chooseCurve(context,item.curveId,widget);}
   else{Store.Profile profile=state.profiles[item.slot];name=profile.name;active=state.readable()&&FavouriteItems.selected(context)==null&&state.selected==item.slot;available&=profile.valid;if(available)action=command(context,PeakService.SELECT,item.slot,110+item.slot,widget);}
   views.setTextViewText(labels[i],name);views.setTextColor(labels[i],available?palette.ink:narrow?palette.secondary:palette.disabled);views.setImageViewBitmap(backgrounds[i],active?selected:normal);views.setOnClickPendingIntent(labels[i],action);views.setContentDescription(labels[i],name+(item.curve()?", custom curve":"")+(active?", selected":"")+(available?". Select favourite":". Unavailable until connected and idle"));
  }
 }
 private static int remaining(Store.Snapshot s){float total=s.curveActive&&s.curveStarted?s.curveDuration:s.total,elapsed=s.curveActive&&s.curveStarted?s.curveElapsed:s.elapsed;return Float.isFinite(total)&&Float.isFinite(elapsed)?Math.round(Math.max(0,total-elapsed)):0;}
 private static void extra(RemoteViews v,Context c,int id,String label,PendingIntent intent,boolean enabled,ThemeSpec.Palette p){v.setTextViewText(id,label);v.setTextColor(id,enabled?p.ink:p.disabled);v.setInt(id,"setBackgroundResource",Ui.light(c)?R.drawable.chip_light:R.drawable.chip);v.setOnClickPendingIntent(id,intent);v.setContentDescription(id,label+(enabled?"":". Unavailable in the current device state; open the app for details"));}
 private static void size(RemoteViews v,int id,int w,int h){v.setViewLayoutWidth(id,w,TypedValue.COMPLEX_UNIT_DIP);height(v,id,h);}private static void height(RemoteViews v,int id,int h){v.setViewLayoutHeight(id,h,TypedValue.COMPLEX_UNIT_DIP);}
}
