package com.zeus.peakwidget;
/** Bounds automatic retries. Unconfirmed transitions need an explicit retry, including after reconnect. */
final class StealthRecovery {
 private boolean retry;private int generation=-1,revision=-1,state=-1,slot=-1;
 StealthRecovery(boolean retryRequired){retry=retryRequired;}
 boolean retryRequired(){return retry;}
 boolean begin(boolean desired,boolean explicit,int gen,int rev,int deviceState,int selected){
  if(!explicit&&(!desired||retry||gen==generation&&rev==revision&&state==deviceState&&slot==selected))return false;
  generation=gen;revision=rev;state=deviceState;slot=selected;if(explicit)retry=false;return true;
 }
 void failed(){retry=true;}
 void confirmed(){retry=false;}
}
