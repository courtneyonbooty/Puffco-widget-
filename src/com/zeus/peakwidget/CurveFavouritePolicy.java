package com.zeus.peakwidget;
/** Shared admission rule for a saved curve favourite; never prepares hardware implicitly. */
final class CurveFavouritePolicy {
 static boolean prepared(boolean readable,boolean busy,boolean pending,boolean running,boolean idle,boolean valid,float target,int seconds,CurveProgram curve){
  if(curve==null||!readable||busy||pending||running||!idle||!valid||!Float.isFinite(target)||seconds>120)return false;
  try{curve.validate();return Math.abs(target-curve.first())<=.2&&seconds*1000L>=curve.durationMs();}catch(IllegalArgumentException e){return false;}
 }
 private CurveFavouritePolicy(){}
}
