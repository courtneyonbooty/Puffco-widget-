package com.zeus.peakwidget;
/** Retarget from the currently visible colour; never jump or restart for identical targets. */
final class ColourFade {
 private boolean ready;private int from,to;private long since,duration;
 void target(int rgb,long now,long ms){if(!ready){ready=true;from=to=rgb;since=now;duration=0;}else if(rgb!=to){from=at(now);to=rgb;since=now;duration=Math.max(1,ms);}}
 int at(long now){if(!ready)return 0;double f=duration==0?1:ThermalPalette.clamp((now-since)/(double)duration);f=f*f*(3-2*f);return ThermalPalette.blend(from,to,f);}
 void clear(){ready=false;}
}
