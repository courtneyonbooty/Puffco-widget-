package com.zeus.peakwidget;
final class ProgressModel {
 static float fraction(int state,float temp,float initial,float target,float elapsed,float total){
  if(state==7){if(!Float.isFinite(initial)||!Float.isFinite(temp)||!Float.isFinite(target)||target<=initial)return 0;return clamp((temp-initial)/(target-initial));}
  if(state==8||state==9){if(!Float.isFinite(elapsed)||!Float.isFinite(total)||total<=0)return 0;return clamp(1-elapsed/total);}return 0;
 }
 static float clamp(float x){return Math.max(0,Math.min(1,x));}
 private ProgressModel(){}
}
