package com.zeus.peakwidget;
/** Share idle wakeups; profile reads never count as user activity. */
final class ProfileSyncPolicy {
 private long last=-1;private int slot=-1;
 boolean due(long now,int state,int selected,boolean busy){return !busy&&Protocol.idle(state)&&(last<0||now-last>=IdlePolicy.IDLE_CHECK||slot!=selected);}
 void refreshed(long now,int selected){last=now;slot=selected;}
 void reset(){last=-1;slot=-1;}
}
