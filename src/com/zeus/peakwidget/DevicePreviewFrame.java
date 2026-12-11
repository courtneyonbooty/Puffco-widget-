package com.zeus.peakwidget;

/** Same custom timeline and 250ms update granularity as the device worker. */
final class DevicePreviewFrame {
    static int sample(int mode,int base,long millis,double audio,double position,int speed,int cap,boolean stealth){
        if(stealth)return 0;
        long t=Math.max(0,millis);double f=1;int rgb=base;
        if(mode==7){double phase=position-t/5200d;f=.08+.92*Math.pow((1+Math.cos(phase*2*Math.PI))/2,3);}
        else if(mode==5)f=.55+.45*(Math.sin(t*Math.PI/2600d)+1)/2;
        else if(DeviceEffects.custom(mode)||mode==101){t=t/250*250;double multiplier=new double[]{.6,1,1.5}[Math.max(0,Math.min(2,speed))];DeviceEffects.Frame frame=DeviceEffects.frame(mode,(long)(t*multiplier),base,audio);rgb=frame.rgb;f=frame.intensity;}
        return ThermalPalette.scale(rgb,f*Math.max(0,Math.min(255,cap))/255d)&0xffffff;
    }
    private DevicePreviewFrame(){}
}
