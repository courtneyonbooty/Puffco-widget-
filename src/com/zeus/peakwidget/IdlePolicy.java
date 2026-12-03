package com.zeus.peakwidget;
/** Observed device inactivity; automatic reads do not reset the idle deadline. */
final class IdlePolicy {
 static final long IDLE_CHECK=120000,DISCONNECT=600000,ACTIVE_CHECK=700,DISPLAY_AGE=130000;
 private long quietSince=-1;private int lastSlot=-1;
 static boolean quiet(int state){return Protocol.idle(state)||state==3||state==4;}
 void observe(int state,int slot,long now){if(!quiet(state))quietSince=-1;else if(quietSince<0||slot!=lastSlot)quietSince=now;lastSlot=slot;}
 boolean disconnect(int state,long now,long interaction,boolean pending){return !pending&&quiet(state)&&quietSince>=0&&now-Math.max(quietSince,interaction)>=DISCONNECT;}
 long nextDelay(int state,long now,long interaction){if(!quiet(state))return ACTIVE_CHECK;long remaining=quietSince<0?DISCONNECT:DISCONNECT-(now-Math.max(quietSince,interaction));return Math.max(1,Math.min(IDLE_CHECK,remaining));}
 void reset(){quietSince=-1;lastSlot=-1;}
}
