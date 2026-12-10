package com.zeus.peakwidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/** App-wide vibration strength. Off by default, matching the old on/off switch. */
final class Haptics {
 private static final String KEY="haptic_level";
 static int level(Context c){SharedPreferences p=Store.prefs(c);return HapticLevel.resolve(p.getBoolean("haptics",false),p.getInt(KEY,-1));}
 static void setLevel(Context c,int level){Store.prefs(c).edit().putInt(KEY,level).putBoolean("haptics",level!=HapticLevel.OFF).apply();}
 static void confirm(Context c){
  int level=level(c);if(level==HapticLevel.OFF)return;
  VibratorManager manager=c.getSystemService(VibratorManager.class);if(manager==null)return;
  Vibrator vibrator=manager.getDefaultVibrator();if(!vibrator.hasVibrator())return;
  VibrationEffect effect=vibrator.hasAmplitudeControl()?VibrationEffect.createOneShot(HapticLevel.millis(level),HapticLevel.amplitude(level)):VibrationEffect.createPredefined(level==HapticLevel.LOW?VibrationEffect.EFFECT_TICK:level==HapticLevel.MEDIUM?VibrationEffect.EFFECT_CLICK:VibrationEffect.EFFECT_HEAVY_CLICK);
  android.media.AudioAttributes attributes=new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build();vibrator.vibrate(effect,attributes);
 }
 private Haptics(){}
}
