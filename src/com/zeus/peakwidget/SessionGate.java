package com.zeus.peakwidget;
/** Shared eligibility gate for the app, widget and command worker. */
final class SessionGate {
 static boolean fresh(boolean connected,long ageMillis){return connected&&ageMillis>=0&&ageMillis<8000;}
 static boolean canStart(boolean connected,boolean busy,long ageMillis,int state,int selected,int expected,boolean profileValid){return fresh(connected,ageMillis)&&!busy&&Protocol.idle(state)&&selected>=0&&selected<4&&selected==expected&&profileValid;}
 private SessionGate(){}
}
