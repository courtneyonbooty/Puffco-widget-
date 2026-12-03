package com.zeus.peakwidget;
/** Cosmetic interpolation between received samples only; never predicts a device reading. */
final class ReadingMotion {
 private float from=Float.NaN,to=Float.NaN;private long began;private int duration;
 float at(long now){if(!Float.isFinite(to))return to;if(duration<=0)return to;float t=Math.max(0,Math.min(1,(now-began)/(float)duration));float ease=t*t*(3-2*t);return from+(to-from)*ease;}
 void target(float value,long now,int millis,boolean snap){if(!Float.isFinite(value)){from=to=Float.NaN;duration=0;return;}if(snap||!Float.isFinite(to)){from=to=value;duration=0;return;}if(value==to)return;from=at(now);to=value;began=now;duration=Math.max(1,millis);}
 boolean moving(long now){return Float.isFinite(to)&&duration>0&&now-began<duration&&Math.abs(to-from)>.00001f;}
}
