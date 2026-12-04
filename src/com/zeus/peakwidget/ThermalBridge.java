package com.zeus.peakwidget;
import android.content.*;import android.os.SystemClock;import java.util.concurrent.*;
/** Service-owned observer; never performs BLE I/O, never owns an independent polling loop. */
final class ThermalBridge {
 private final Context context;private final ScheduledExecutorService worker;private final Runnable publish;private final ThermalFlow flow=new ThermalFlow();private CurveRunner observed;private boolean terminal,previousEnabled;private long cleanupAt=-1;private ScheduledFuture<?> cleanup;private int revision;private String manual="";private ThermalFlow.Io output;private boolean runtimeAvailable,wasOutput;
 void output(ThermalFlow.Io io,boolean available){output=io;runtimeAvailable=available;}
 ThermalBridge(Context c,ScheduledExecutorService queue,Runnable notify){context=c;worker=queue;publish=notify;}
 static ThermalFlow.Capability capability(Store.Snapshot s){return ThermalFlow.Capability.unknown(DeviceLabel.readable(s.device),s.firmware);}
 static String capabilityStatus(Store.Snapshot s){return "Device LEDs: experimental output available in Thermal Flow settings; physical verification pending\n"+(s.connected?DeviceLabel.readable(s.device):"Disconnected")+" · firmware "+(s.firmware.isEmpty()?"not read":s.firmware)+"\n"+(s.connected?s.thermalLighting:"Connect your device to check its lighting format.")+"\nEnable experimental output before a curve to try session LEDs. Device output and post-session effects are not yet visually verified.";}
 synchronized ThermalFlow.Frame update(Store.Snapshot s,CurveRunner curve,boolean ending){long now=SystemClock.elapsedRealtime();android.content.SharedPreferences prefs=Store.prefs(context);flow.configure(prefs.getBoolean("thermal_flow",false),prefs.getBoolean("thermal_finish",true),prefs.getInt("device_brightness_cap",128)/255d);flow.capability=capability(s);flow.experimental=runtimeAvailable&&prefs.getBoolean("thermal_device_experimental",false);if(wasOutput&&!flow.experimental)flow.cancel("Device LED sync disabled");wasOutput=flow.experimental;boolean nowEnabled=prefs.getBoolean("thermal_flow",false);if(nowEnabled&&!previousEnabled&&curve!=null&&curve.active)flow.begin(curve.curve,now,revision);previousEnabled=nowEnabled;
  String key=prefs.getString("device_light_color","")+":"+prefs.getInt("device_light_effect",0);if(!manual.isEmpty()&&!manual.equals(key)){revision++;flow.manual();}manual=key;
  if(curve!=observed){observed=curve;terminal=false;if(curve!=null&&curve.active)flow.begin(curve.curve,now,revision);else flow.cancel("No active curve");}
  if(curve==null||ending||!curve.active&&Protocol.active(s.state)){flow.cancel(ending?"Curve stopped":"No active curve");cancelCleanup();return flow.last();}
  if(!curve.active&&!terminal&&!curve.status.equals("Completed · End sent")){terminal=true;flow.complete(now,curve.status.startsWith("Completed · device idle confirmed")&&curve.failure.isEmpty());}
  ThermalFlow.Sample sample=new ThermalFlow.Sample(s.seen,s.temp);sample.connected=s.connected;sample.fresh=s.fresh();sample.stealth=s.stealth==1;sample.warning=s.charging==1||s.temp>=350||!(Protocol.idle(s.state)||Protocol.active(s.state));sample.revision=revision;
  ThermalFlow.Frame frame=flow.tick(now,curve.elapsed,sample);flow.flush(now,sample,output);
  if(frame.state==ThermalFlow.State.COMPLETION&&cleanupAt!=frame.finishAt){cancelCleanup();cleanupAt=frame.finishAt;cleanup=worker.schedule(()->{cleanup=null;publish.run();},10050,TimeUnit.MILLISECONDS);}else if(frame.state!=ThermalFlow.State.COMPLETION)cancelCleanup();return frame;
 }
 synchronized void manual(){revision++;flow.manual();cancelCleanup();}synchronized void close(){flow.cancel("Disconnected");cancelCleanup();}
 private void cancelCleanup(){if(cleanup!=null)cleanup.cancel(false);cleanup=null;cleanupAt=-1;}
}
