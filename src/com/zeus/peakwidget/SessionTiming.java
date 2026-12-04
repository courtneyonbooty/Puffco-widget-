package com.zeus.peakwidget;
/** One duration definition for app summaries and widget cards/progress. */
final class SessionTiming {
 static float total(boolean curve,float planned,int state,float reported,int configured){
  if(curve)return valid(planned)?planned:Float.NaN;
  if(state==8||state==9)return valid(reported)?reported:Float.NaN;
  return configured>0?configured:Float.NaN;
 }
 private static boolean valid(float value){return Float.isFinite(value)&&value>0;}
 private SessionTiming(){}
}
