package com.zeus.peakwidget;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import java.util.concurrent.*;

public final class PeakService extends Service {
 static final String CONNECT="connect",DISCONNECT="disconnect",SELECT="select",START="start",END="end",REFRESH="refresh";
 static volatile PeakService instance;
 private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
 private final Handler main=new Handler(Looper.getMainLooper());
 private volatile Store.Snapshot published=new Store.Snapshot();
 private Store.Snapshot state;
 private BleClient ble;
 private ScheduledFuture<?> polling;
 private long nextSlow,lastStartAttempt; private volatile boolean stopping;
 static Store.Snapshot snapshot(Context c){PeakService i=instance;return i==null?Store.cached(c):i.published;}
 static void request(Context c,String action,int slot){Intent i=new Intent(c,PeakService.class).setAction(action).putExtra("slot",slot);try{c.startForegroundService(i);}catch(Exception e){android.widget.Toast.makeText(c,"Open Peak Widget to reconnect first",android.widget.Toast.LENGTH_LONG).show();}}
 @Override public void onCreate(){super.onCreate();instance=this;state=Store.cached(this);publish();NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("connection","Peak Pro connection",NotificationManager.IMPORTANCE_LOW));}
 @Override public int onStartCommand(Intent intent,int flags,int id){
  if(checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){stopSelf();return START_NOT_STICKY;}
  startForeground(41,notification());
  if(intent==null){stopSelf();return START_NOT_STICKY;}
  String action=intent.getAction();int slot=intent.getIntExtra("slot",-1);
  if(END.equals(action)&&polling!=null)polling.cancel(false);
  worker.execute(()->handle(action,slot));return START_NOT_STICKY;
 }
 private void handle(String action,int slot){
  if(stopping)return;
  try {
   if(CONNECT.equals(action)){if(!state.connected)connect();}
   else if(DISCONNECT.equals(action)){shutdown("Disconnected");return;}
   else if(SELECT.equals(action))select(slot);
   else if(START.equals(action))start(slot);
   else if(END.equals(action))end();
   else if(REFRESH.equals(action)){requireConnection();readProfiles();poll();}
  } catch(Exception e){String message=rootMessage(e);if(START.equals(action)||END.equals(action))message="Command not confirmed. Check the device and use its button to stop if needed. "+message;shutdown(message);}
 }
 private void connect()throws Exception {
  String address=Store.prefs(this).getString("address","");if(address.isEmpty())throw new IllegalStateException("Choose your Peak Pro in the app first");
  state=Store.cached(this);state.status="Connecting…";state.busy=true;publish();
  ble=new BleClient(this,()->{if(!stopping)worker.execute(()->shutdown("Bluetooth disconnected. Use the device button if you need to stop heating."));});
  ble.connect(address);
  // A zero status unlock AND valid readable state are required. Never assume authentication succeeded.
  int firstState=Protocol.u8(ble.read(Protocol.STATE));
  state.state=firstState;state.connected=true;state.status="Connected";state.device=Store.prefs(this).getString("device_name","Peak Pro");
  readProfiles();poll();state.busy=false;state.message="Connected. Profiles read from your device.";publish();
  schedulePoll();
 }
 private void schedulePoll(){if(polling!=null)polling.cancel(false);polling=worker.scheduleWithFixedDelay(()->{if(stopping||!state.connected)return;try{poll();}catch(Exception e){shutdown("Live readings stopped: "+rootMessage(e)+". Use the device button if needed.");}},500,700,TimeUnit.MILLISECONDS);}
 private void requireConnection(){if(ble==null||!state.connected)throw new IllegalStateException("Reconnect in the app first");}
 private void readProfiles()throws Exception {
  state.busy=true;publish();
  for(int slot=0;slot<4;slot++){
   Store.Profile p=new Store.Profile(slot);String base="/u/app/hc/"+slot;
   p.name=Protocol.name(ble.read(base+"/name"));if(p.name.isEmpty())p.name="Profile "+(slot+1);
   p.temp=Protocol.temperature(ble.read(base+"/temp"));p.duration=Protocol.duration(ble.read(base+"/time"));
   p.valid=p.temp>=100&&p.temp<=350&&p.duration>=1&&p.duration<=3600;
   state.profiles[slot]=p;
  }
  state.busy=false;Store.saveProfiles(this,state);
 }
 private void poll()throws Exception {
  requireConnection();
  long sampleStarted=SystemClock.elapsedRealtime();
  int st=Protocol.u8(ble.read(Protocol.STATE));float temp=Protocol.temperature(ble.read(Protocol.TEMP));int selected=Protocol.u8(ble.read(Protocol.PROFILE));
  if(selected<0||selected>3)throw new IllegalStateException("Unsupported profile index");
  float elapsed=Float.NaN,total=Float.NaN;
  if(Protocol.active(st)){
   try{elapsed=Protocol.seconds(ble.read(Protocol.ELAPSED));total=Protocol.seconds(ble.read(Protocol.TOTAL));if(total<1||elapsed>total+10){elapsed=Float.NaN;total=Float.NaN;}}catch(IllegalArgumentException e){elapsed=Float.NaN;total=Float.NaN;}
  }
  if(SystemClock.elapsedRealtime()>nextSlow){state.battery=Protocol.battery(ble.read(Protocol.BATTERY));nextSlow=SystemClock.elapsedRealtime()+30000;}
  if(Protocol.active(state.state)&&!Protocol.active(st))state.message="Heat cycle ended. Chamber may still be hot.";
  state.state=st;state.temp=temp;state.selected=selected;state.elapsed=elapsed;state.total=total;if(SystemClock.elapsedRealtime()-sampleStarted>7000)throw new IllegalStateException("Device readings are too slow to validate");state.seen=sampleStarted;state.status="Connected";publish();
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
  requireConnection();if(lastStartAttempt>0&&SystemClock.elapsedRealtime()-lastStartAttempt<5000)throw new IllegalStateException("Wait before starting again");if(!state.fresh()||state.busy)throw new IllegalStateException("Wait for fresh readings before starting");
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
  Store.Snapshot copy=new Store.Snapshot();copy.connected=state.connected;copy.busy=state.busy;copy.status=state.status;copy.message=state.message;copy.device=state.device;copy.state=state.state;copy.battery=state.battery;copy.selected=state.selected;copy.temp=state.temp;copy.elapsed=state.elapsed;copy.total=state.total;copy.seen=state.seen;
  for(int i=0;i<4;i++){Store.Profile a=state.profiles[i],b=new Store.Profile(i);b.name=a.name;b.temp=a.temp;b.duration=a.duration;b.valid=a.valid;copy.profiles[i]=b;}
  published=copy;
  main.post(()->{PeakWidget.updateAll(this);if(!stopping)getSystemService(NotificationManager.class).notify(41,notification());});
 }
 private Notification notification(){
  Store.Snapshot s=published;Intent open=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,1,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  PendingIntent end=PendingIntent.getForegroundService(this,2,new Intent(this,PeakService.class).setAction(END),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  PendingIntent disconnect=PendingIntent.getForegroundService(this,3,new Intent(this,PeakService.class).setAction(DISCONNECT),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String text=s.connected?Protocol.stateName(s.state)+" • "+Store.formatTemp(s.temp,Store.fahrenheit(this))+" • "+(s.battery>=0?s.battery+"%":"Battery —"):s.status;
  return new Notification.Builder(this,"connection").setSmallIcon(R.drawable.ic_peak).setContentTitle("Peak Widget").setContentText(text).setContentIntent(pi).setOnlyAlertOnce(true).setOngoing(true).addAction(new Notification.Action.Builder(null,"End",end).build()).addAction(new Notification.Action.Builder(null,"Disconnect",disconnect).build()).build();
 }
 private void shutdown(String why){
  if(stopping)return;stopping=true;if(polling!=null)polling.cancel(false);if(ble!=null){ble.close();ble=null;}
  state.connected=false;state.busy=false;state.status="Disconnected";state.message=why;state.seen=0;state.temp=Float.NaN;state.elapsed=Float.NaN;state.total=Float.NaN;
  Store.prefs(this).edit().putString("last_message",why).apply();publish();
  main.post(()->{stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();});
 }
 static String rootMessage(Throwable e){while(e.getCause()!=null)e=e.getCause();return e instanceof TimeoutException?"Bluetooth reply timed out":(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}
 @Override public void onTaskRemoved(Intent root){worker.execute(()->shutdown("Disconnected after closing the app. Reconnect to use the widget."));}
 @Override public void onDestroy(){stopping=true;if(instance==this)instance=null;if(polling!=null)polling.cancel(false);if(ble!=null)ble.close();worker.shutdownNow();PeakWidget.updateAll(this);super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
