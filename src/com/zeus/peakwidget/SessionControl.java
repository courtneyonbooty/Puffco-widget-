package com.zeus.peakwidget;
/** An unconfirmed or active connected state always retains the ability to abort. */
final class SessionControl {
 static boolean end(boolean connected,boolean fresh,int state){return connected&&(!fresh||!Protocol.idle(state));}
 private SessionControl(){}
}
