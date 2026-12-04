package com.zeus.peakwidget;
/** Reload and verify the selected saved profile before one app-initiated start. */
final class CurveStartTransaction {
 interface Io {boolean ready()throws Exception;void select(int slot)throws Exception;float target()throws Exception;int duration()throws Exception;float temperatureOverride()throws Exception;float timeOverride()throws Exception;void start()throws Exception;}
 private static void ready(Io io)throws Exception{if(!io.ready())throw new IllegalStateException("Start cancelled: device or profile changed");}
 static void start(Io io,int slot,float first,int duration)throws Exception {
  ready(io);io.select(slot);ready(io);
  float target=io.target();ready(io);int seconds=io.duration();ready(io);
  float boost=io.temperatureOverride();ready(io);float extra=io.timeOverride();ready(io);
  if(!Float.isFinite(target)||Math.abs(target-first)>.2f||seconds<duration||seconds>120)throw new IllegalStateException("Device live profile did not reload; no Start sent");
  if(!Float.isFinite(boost)||Math.abs(boost)>.1f||!Float.isFinite(extra)||Math.abs(extra)>.1f)throw new IllegalStateException("Previous session overrides remain; no Start sent. Reselect the profile on the device.");
  io.start();
 }
 private CurveStartTransaction(){}
}
