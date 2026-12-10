package com.zeus.peakwidget;

/** Vibration strength choices and their motor settings, free of Android types so they can be tested. */
final class HapticLevel {
 static final int OFF=0,LOW=1,MEDIUM=2,HIGH=3;
 static final String[] LABELS={"Off","Low","Medium","High"};
 /** stored is the saved level or -1 when unset; an old "on" switch becomes Medium. */
 static int resolve(boolean legacyOn,int stored){return stored>=OFF&&stored<=HIGH?stored:legacyOn?MEDIUM:OFF;}
 static int amplitude(int level){switch(level){case LOW:return 60;case MEDIUM:return 140;case HIGH:return 255;default:return 0;}}
 static int millis(int level){switch(level){case LOW:return 20;case MEDIUM:return 30;case HIGH:return 45;default:return 0;}}
 private HapticLevel(){}
}
