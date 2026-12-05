package com.zeus.peakwidget;
/** A captured template belongs only to the live connection that supplied it. */
final class LanternTemplateCache {
 private int generation=-1;private byte[] value;
 void put(int current,byte[] program){if(!LampCbor.nativeTemplate(program))return;generation=current;value=program.clone();}
 byte[] at(int current){return generation==current&&value!=null?value.clone():null;}
}
