package com.zeus.peakwidget;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import java.util.concurrent.*;

public final class PeakService extends Service {
 static final String CONNECT="connect",DISCONNECT="disconnect",SELECT="select",START="start",END="end",REFRESH="refresh",SAVE_PROFILE="save_profile",LIGHT_APPLY="light_apply",LIGHT_OFF="light_off";
 static volatile PeakService instance;
 private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
 private final Handler main=new Handler(Looper.getMainLooper());
 private volatile Store.Snapshot published=new Store.Snapshot();
 private Store.Snapshot state;
 private BleClient ble;
 private ScheduledFuture<?> polling;
 private final java.util.concurrent.atomic.AtomicBoolean startQueued=new java.util.concurrent.atomic.AtomicBoolean(),endQueued=new java.util.concurrent.atomic.AtomicBoolean(),lightQueued=new java.util.concurrent.atomic.AtomicBoolean();
 private int connectionGeneration,retries;private boolean retryScheduled;private ScheduledFuture<?> reconnectTask;
 private final IdlePolicy idlePolicy=new IdlePolicy();private final ProfileSyncPolicy profileSync=new ProfileSyncPolicy();private volatile long lastInteraction,fastUntil;
 private long nextSlow,lastStartAttempt; private volatile boolean stopping;
 static Store.Snapshot snapshot(Context c){PeakService i=instance;return i==null?Store.cached(c):i.published;}
 static void request(Context c,String action,int slot){Intent i=new Intent(c,PeakService.class).setAction(action).putExtra("slot",slot);try{c.startForegroundService(i);}catch(Exception e){android.widget.Toast.makeText(c,"Open Puffco+ to reconnect first",android.widget.Toast.LENGTH_LONG).show();}}
 @Override public void onCreate(){super.onCreate();instance=this;state=Store.cached(this);publish();NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("connection","Peak Pro connection",NotificationManager.IMPORTANCE_LOW));}
 @Override public int onStartCommand(Intent intent,int flags,int id){
  if(checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){stopSelf();return START_NOT_STICKY;}
  startForeground(41,notification());
  if(intent==null){stopSelf();return START_NOT_STICKY;}
  String action=intent.getAction();int slot=intent.getIntExtra("slot",-1);
  lastInteraction=SystemClock.elapsedRealtime();if(START.equals(action)||END.equals(action))fastUntil=lastInteraction+15000;if(polling!=null)polling.cancel(false);
  if(START.equals(action)&&!startQueued.compareAndSet(false,true))return START_NOT_STICKY;if(END.equals(action)&&!endQueued.compareAndSet(false,true))return START_NOT_STICKY;
  if((LIGHT_APPLY.equals(action)||LIGHT_OFF.equals(action))&&!lightQueued.compareAndSet(false,true))return START_NOT_STICKY;
  worker.execute(()->{try{if(START.equals(action)||END.equals(action)||LIGHT_APPLY.equals(action)||LIGHT_OFF.equals(action)){state.pending=action;publish();}if(LIGHT_APPLY.equals(action)||LIGHT_OFF.equals(action)){try{lighting(LIGHT_OFF.equals(action),intent.getIntExtra("color",0xffeab87c),intent.getIntExtra("effect",1));}catch(Exception failure){state.busy=false;state.lanternUntil=0;state.lanternColor=0;state.lighting="Lighting status unavailable";state.message="Device lighting: "+rootMessage(failure);try{poll();}catch(Exception ignored){}publish();}}else if(SAVE_PROFILE.equals(action)){try{saveProfile(slot,intent.getStringExtra("name"),intent.getFloatExtra("temp",Float.NaN),intent.getIntExtra("duration",0));}catch(Exception failure){state.busy=false;state.message="Profile save failed: "+rootMessage(failure)+". Refresh profiles before heating.";publish();}}else handle(action,slot);}finally{state.pending="";if(START.equals(action))startQueued.set(false);if(END.equals(action))endQueued.set(false);if(LIGHT_APPLY.equals(action)||LIGHT_OFF.equals(action))lightQueued.set(false);publish();if(state.connected&&!stopping)schedulePoll();}});return START_NOT_STICKY;
 }
 private void handle(String action,int slot){
  if(stopping)return;
  try {
   if(CONNECT.equals(action)){if(reconnectTask!=null)reconnectTask.cancel(false);retryScheduled=false;retries=0;if(!state.connected)connect();}
   else if(DISCONNECT.equals(action)){shutdown("Disconnected");return;}
   else if(SELECT.equals(action))select(slot);
   else if(START.equals(action))start(slot);
   else if(END.equals(action))end();
   else if(REFRESH.equals(action)){requireConnection();poll();if(!Protocol.idle(state.state)){state.message="Refresh profiles when the device is idle";publish();return;}readProfiles();poll();}
  } catch(Exception e){String message=rootMessage(e);if(START.equals(action)||END.equals(action))message="Command not confirmed. Check the device and use its button to stop if needed. "+message;shutdown(message);}
 }
 private void connect()throws Exception {
  String address=Store.prefs(this).getString("address","");if(address.isEmpty())throw new IllegalStateException("Choose your Peak Pro in the app first");
  if(ble!=null){connectionGeneration++;ble.close();ble=null;}
  idlePolicy.reset();profileSync.reset();nextSlow=0;state=Store.cached(this);state.status="Connecting…";state.busy=true;publish();
  final int generation=++connectionGeneration;ble=new BleClient(this,()->{if(!stopping)worker.execute(()->{if(generation==connectionGeneration)recover("Bluetooth disconnected. Use the device button if heating.");});});
  ble.connect(address);
  // A zero status unlock AND valid readable state are required. Never assume authentication succeeded.
  int firstState=Protocol.u8(ble.read(Protocol.STATE));
  state.state=firstState;state.connected=true;state.status="Connected";state.device=Store.prefs(this).getString("device_name","Peak Pro");
  readProfiles();poll();if(!endQueued.get())profileSync.refreshed(SystemClock.elapsedRealtime(),state.selected);state.busy=false;state.message="Connected. Profiles read from your device.";publish();
  retries=0;retryScheduled=false;schedulePoll();
 }
 private void schedulePoll(){if(polling!=null)polling.cancel(false);if(stopping||!state.connected)return;long delay=(SystemClock.elapsedRealtime()<fastUntil||profileSync.due(SystemClock.elapsedRealtime(),state.state,state.selected,state.busy||startQueued.get()||endQueued.get()||lightQueued.get()))?IdlePolicy.ACTIVE_CHECK:idlePolicy.nextDelay(state.state,SystemClock.elapsedRealtime(),lastInteraction);polling=worker.schedule(()->{if(stopping||!state.connected)return;try{poll();long now=SystemClock.elapsedRealtime();if(profileSync.due(now,state.state,state.selected,state.busy||startQueued.get()||endQueued.get()||lightQueued.get())){readProfiles();poll();now=SystemClock.elapsedRealtime();}if(idlePolicy.disconnect(state.state,now,lastInteraction,state.busy||startQueued.get()||endQueued.get())){int finalState=Protocol.u8(ble.read(Protocol.STATE));if(idlePolicy.disconnect(finalState,SystemClock.elapsedRealtime(),lastInteraction,state.busy||startQueued.get()||endQueued.get())){shutdown("Disconnected after 10 min idle");return;}poll();}schedulePoll();}catch(Exception failure){recover("Device check failed: "+rootMessage(failure)+". Use the device button if heating.");}},delay,TimeUnit.MILLISECONDS);}
 private void recover(String reason){if(stopping||retryScheduled)return;if(!Store.prefs(this).getBoolean("auto_reconnect",true)||retries>=3){shutdown(reason+" Tap Reconnect in the app.");return;}retryScheduled=true;connectionGeneration++;if(polling!=null)polling.cancel(false);if(ble!=null){ble.close();ble=null;}state.connected=false;state.busy=false;state.seen=0;state.temp=Float.NaN;state.status="Reconnecting…";state.message=reason;publish();int delay=new int[]{3,8,15}[retries++];reconnectTask=worker.schedule(()->{retryScheduled=false;if(stopping||state.connected)return;try{connect();}catch(Exception failure){recover("Reconnect failed: "+rootMessage(failure));}},delay,TimeUnit.SECONDS);}
 private void requireConnection(){if(ble==null||!state.connected)throw new IllegalStateException("Reconnect in the app first");}
 private void readProfiles()throws Exception {
  state.busy=true;publish();
  for(int slot=0;slot<4;slot++){
   if(endQueued.get())break;
   Store.Profile p=new Store.Profile(slot);String base="/u/app/hc/"+slot;
   p.name=Protocol.name(ble.read(base+"/name"));if(p.name.isEmpty())p.name="Profile "+(slot+1);
   p.temp=Protocol.temperature(ble.read(base+"/temp"));p.duration=Protocol.duration(ble.read(base+"/time"));
   p.valid=p.temp>=100&&p.temp<=350&&p.duration>=1&&p.duration<=3600;
   if(Protocol.idle(state.state)&&!endQueued.get())try{byte[] raw=ble.read(base+"/colr");p.color=LightCodec.rgb(raw);p.lighting=LightCodec.description(raw);}catch(Exception ignored){}
   state.profiles[slot]=p;
  }
  if(Protocol.idle(state.state)&&!endQueued.get())try{float remaining=Protocol.seconds(ble.read("/p/app/ltrn/remt"));if(remaining>0){state.lanternUntil=SystemClock.elapsedRealtime()+(long)(remaining*1000);byte[] raw=ble.read("/p/app/ltrn/colr");state.lanternColor=LightCodec.rgb(raw);state.lighting=LightCodec.description(raw);}else{state.lanternColor=0;state.lighting="No active lantern reported";}}catch(Exception ignored){state.lanternColor=0;state.lighting="Experience metadata unavailable";}
  state.busy=false;if(!endQueued.get())profileSync.refreshed(SystemClock.elapsedRealtime(),state.selected);Store.saveProfiles(this,state);publish();int color=state.current().color;if(color!=0)Store.prefs(this).edit().putInt("palette_"+Store.prefs(this).getString("address",""),color).apply();
 }
 private void poll()throws Exception {
  requireConnection();
  long sampleStarted=SystemClock.elapsedRealtime();
  int st=Protocol.u8(ble.read(Protocol.STATE));float temp=Protocol.temperature(ble.read(Protocol.TEMP));int selected=Protocol.u8(ble.read(Protocol.PROFILE));
  if(selected<0||selected>3)throw new IllegalStateException("Unsupported profile index");
  if(Protocol.active(st)&&(!Protocol.active(state.state)||state.selected!=selected||state.activeLightSlot!=selected)){state.activeColor=0;state.activeLighting="Lighting data unavailable";state.activeLightSlot=selected;try{byte[] color=ble.read("/u/app/hc/"+selected+"/colr");state.activeColor=LightCodec.rgb(color);state.activeLighting=LightCodec.description(color);}catch(Exception ignored){}}
  float elapsed=Float.NaN,total=Float.NaN;
  if(Protocol.active(st)){
   try{elapsed=Protocol.seconds(ble.read(Protocol.ELAPSED));total=Protocol.seconds(ble.read(Protocol.TOTAL));if(total<1||elapsed>total+10){elapsed=Float.NaN;total=Float.NaN;}}catch(IllegalArgumentException e){elapsed=Float.NaN;total=Float.NaN;}
  }
  if(SystemClock.elapsedRealtime()>nextSlow){state.battery=Protocol.battery(ble.read(Protocol.BATTERY));try{int charging=Protocol.u8(ble.read("/p/bat/chg/stat"));state.charging=charging<=2?1:0;}catch(Exception ignored){state.charging=-1;}nextSlow=SystemClock.elapsedRealtime()+30000;}
  if(Protocol.active(state.state)&&!Protocol.active(st))state.message="Heat cycle ended. Chamber may still be hot.";
  if(st==7&&state.state!=7)state.initialTemp=state.fresh()&&Float.isFinite(state.temp)?state.temp:Float.NaN;
  if(st!=7)state.initialTemp=Float.NaN;
  state.state=st;state.temp=temp;state.selected=selected;state.elapsed=elapsed;state.total=total;if(SystemClock.elapsedRealtime()-sampleStarted>7000)throw new IllegalStateException("Device readings are too slow to validate");state.seen=sampleStarted;idlePolicy.observe(st,selected,SystemClock.elapsedRealtime());state.status="Connected";int cachedColor=state.current().color;if(cachedColor!=0){String key="palette_"+Store.prefs(this).getString("address","");if(Store.prefs(this).getInt(key,0)!=cachedColor)Store.prefs(this).edit().putInt(key,cachedColor).apply();}publish();
 }
 private void lighting(boolean off,int color,int effect)throws Exception {
  requireConnection();poll();if(state.busy||!state.fresh()||!Protocol.idle(state.state))throw new IllegalStateException("End the current session before changing lights");state.busy=true;state.message="Updating device lights…";publish();
  DeviceLights.Io io=new DeviceLights.Io(){public byte[] read(String path)throws Exception{return ble.read(path);}public void write(String path,byte[] value)throws Exception{ble.write(path,value);}public boolean mayWrite()throws Exception{return !stopping&&!endQueued.get()&&Protocol.idle(Protocol.u8(ble.read(Protocol.STATE)));}};
  if(off){DeviceLights.off(io);state.lanternUntil=0;state.lanternColor=0;state.lighting="Lantern off";}else{float remaining=DeviceLights.apply(io,color,effect);state.lanternUntil=SystemClock.elapsedRealtime()+(long)(remaining*1000);state.lanternColor=0xff000000|(color&0xffffff);state.lighting=LightCodec.description(DeviceLights.color(color,effect));}
  state.busy=false;poll();state.message=off?"Device confirmed lantern off":"Device confirmed "+state.lighting.toLowerCase(java.util.Locale.UK)+" lighting · 10 min";publish();
 }
 private void saveProfile(int slot,String name,float temp,int seconds)throws Exception {
  requireConnection();if(slot<0||slot>3||name==null||name.trim().isEmpty()||name.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>31||!Float.isFinite(temp)||temp<204.4f||temp>340||seconds<15||seconds>120)throw new IllegalArgumentException("Invalid profile values");poll();if(!state.fresh()||!Protocol.idle(state.state)||state.busy)throw new IllegalStateException("Device must be idle");
  String base="/u/app/hc/"+slot;String[] paths={base+"/name",base+"/temp",base+"/time"};byte[][] original={ble.read(paths[0]),ble.read(paths[1]),ble.read(paths[2])};Protocol.temperature(original[1]);Protocol.duration(original[2]);byte[][] changed={name.getBytes(java.nio.charset.StandardCharsets.UTF_8),java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putFloat(temp).array(),Protocol.durationLike(original[2],seconds)};state.busy=true;state.message="Saving profile…";publish();
  try{ProfileTransaction.apply(new ProfileTransaction.Io(){public byte[] read(String path)throws Exception{return ble.read(path);}public void write(String path,byte[] bytes)throws Exception{ble.write(path,bytes);}public boolean mayWrite()throws Exception{return !endQueued.get()&&Protocol.idle(Protocol.u8(ble.read(Protocol.STATE)));}},paths,original,changed);}catch(Exception failure){state.profiles[slot].valid=false;Store.saveProfiles(this,state);throw failure;}
  state.busy=false;readProfiles();poll();state.message="Profile saved and read back from the device.";publish();
 }
 private void select(int slot)throws Exception {
  requireConnection();if(slot<0||slot>3)throw new IllegalStateException("Invalid profile");
  poll();if(!Protocol.idle(state.state)){state.message="End the current session before changing profiles.";publish();return;}
  if(!state.profiles[slot].valid)throw new IllegalStateException("Profile could not be validated");
  state.busy=true;publish();ble.write(Protocol.PROFILE,new byte[]{(byte)slot});poll();
  if(state.selected!=slot)throw new IllegalStateException("Device did not confirm profile selection");
  state.busy=false;state.message="Selected "+state.current().name+". Tap Start when ready.";publish();
 }
 private void start(int expectedSlot)throws Exception {
  requireConnection();if(lastStartAttempt>0&&SystemClock.elapsedRealtime()-lastStartAttempt<5000){state.message="Wait before starting again";publish();return;}if(state.busy)throw new IllegalStateException("Wait for the current command before starting");
  poll();
  if(!Protocol.idle(state.state)){state.message="Start is available while the device is idle.";publish();return;}
  if(!SessionGate.canStart(state.connected,state.busy,SystemClock.elapsedRealtime()-state.seen,state.state,state.selected,expectedSlot,state.current().valid))throw new IllegalStateException("Profile or connection changed. Check it and tap Start again");
  // Re-read the selected profile immediately before heating; never trust cached settings.
  Store.Profile p=state.current();String base="/u/app/hc/"+state.selected;
  float latest=Protocol.temperature(ble.read(base+"/temp"));int duration=Protocol.duration(ble.read(base+"/time"));
  if(!p.valid||Math.abs(latest-p.temp)>0.1f||duration!=p.duration)throw new IllegalStateException("Profile settings changed. Refresh profiles and review before starting");
  if(!state.fresh()||!Protocol.idle(Protocol.u8(ble.read(Protocol.STATE))))throw new IllegalStateException("Device state changed before Start");
  lastStartAttempt=SystemClock.elapsedRealtime();
  state.busy=true;state.message="Sending Start…";publish();ble.write(Protocol.MODE,new byte[]{7});
  poll();state.busy=false;state.message=Protocol.active(state.state)?"Device reports an active heat cycle.":"Start acknowledged. Waiting for device state.";publish();
 }
 private void end()throws Exception {
  requireConnection();state.busy=true;state.message="Sending End…";publish();
  // Abort is allowed even when telemetry is stale. No retries or reconnect-and-replay.
  ble.write(Protocol.MODE,new byte[]{8});poll();state.busy=false;state.message=Protocol.active(state.state)?"End acknowledged; device still reports an active cycle. Check the device.":"Device no longer reports an active heat cycle. Chamber may still be hot.";publish();schedulePoll();
 }
 private void publish(){
  Store.Snapshot copy=new Store.Snapshot();copy.activeColor=state.activeColor;copy.activeLightSlot=state.activeLightSlot;copy.activeLighting=state.activeLighting;copy.lanternUntil=state.lanternUntil;copy.initialTemp=state.initialTemp;copy.pending=state.pending;copy.charging=state.charging;copy.lanternColor=state.lanternColor;copy.lighting=state.lighting;copy.connected=state.connected;copy.busy=state.busy;copy.status=state.status;copy.message=state.message;copy.device=state.device;copy.state=state.state;copy.battery=state.battery;copy.selected=state.selected;copy.temp=state.temp;copy.elapsed=state.elapsed;copy.total=state.total;copy.seen=state.seen;
  for(int i=0;i<4;i++){Store.Profile a=state.profiles[i],b=new Store.Profile(i);b.name=a.name;b.temp=a.temp;b.duration=a.duration;b.valid=a.valid;b.color=a.color;b.lighting=a.lighting;copy.profiles[i]=b;}
  published=copy;
  main.post(()->{PeakWidget.updateAll(this);if(!stopping)getSystemService(NotificationManager.class).notify(41,notification());});
 }
 private Notification notification(){
  Store.Snapshot s=published;Intent open=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,1,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  PendingIntent end=PendingIntent.getForegroundService(this,2,new Intent(this,PeakService.class).setAction(END),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  PendingIntent disconnect=PendingIntent.getForegroundService(this,3,new Intent(this,PeakService.class).setAction(DISCONNECT),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String text=s.connected?Protocol.stateName(s.state)+" • "+Store.formatTemp(s.temp,Store.fahrenheit(this))+" • "+(s.battery>=0?s.battery+"%":"Battery —"):s.status;
  return new Notification.Builder(this,"connection").setSmallIcon(R.drawable.ic_puffco_mono).setContentTitle("Puffco+").setContentText(text).setContentIntent(pi).setOnlyAlertOnce(true).setOngoing(true).addAction(new Notification.Action.Builder(null,"End",end).build()).addAction(new Notification.Action.Builder(null,"Disconnect",disconnect).build()).build();
 }
 private void shutdown(String why){
  if(stopping)return;stopping=true;connectionGeneration++;if(reconnectTask!=null)reconnectTask.cancel(false);if(polling!=null)polling.cancel(false);if(ble!=null){ble.close();ble=null;}
  state.connected=false;state.busy=false;state.status="Disconnected";state.message=why;state.seen=0;state.temp=Float.NaN;state.elapsed=Float.NaN;state.total=Float.NaN;
  Store.prefs(this).edit().putString("last_message",why).apply();publish();
  main.post(()->{stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();});
 }
 static String rootMessage(Throwable e){while(e.getCause()!=null)e=e.getCause();return e instanceof TimeoutException?"Bluetooth reply timed out":(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}
 @Override public void onTaskRemoved(Intent root){/* Foreground connection remains available to the home-screen widget. */}
 @Override public void onDestroy(){stopping=true;if(instance==this)instance=null;if(polling!=null)polling.cancel(false);if(ble!=null)ble.close();worker.shutdownNow();PeakWidget.updateAll(this);super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
