package com.zeus.peakwidget;
/** Presentation policy only: no polling or commands. */
final class ConnectionIndicator {
 static final int DISCONNECTED=0,CONNECTED=1,IDLE=2,CONNECTING=3,STALE=4;
 static int state(boolean connected,boolean readable,boolean busy,String status,int deviceState){if(!connected)return busy||status.startsWith("Connecting")||status.startsWith("Reconnecting")?CONNECTING:DISCONNECTED;if(!readable)return STALE;return Protocol.idle(deviceState)||deviceState==3||deviceState==4?IDLE:CONNECTED;}
 static String label(int state,String status){switch(state){case CONNECTED:return "Connected";case IDLE:return "Idle";case CONNECTING:return status.startsWith("Reconnecting")?"Reconnecting":"Connecting";case STALE:return "Connected · readings unavailable";default:return "Disconnected";}}
 static String cleanName(String name){if(name==null)return "";String value=name.replaceAll("[\\p{Cntrl}]","").trim();return value.substring(0,Math.min(64,value.length()));}
 private ConnectionIndicator(){}
}
