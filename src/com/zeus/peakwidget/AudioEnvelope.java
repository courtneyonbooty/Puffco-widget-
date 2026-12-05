package com.zeus.peakwidget;

/** PCM is consumed in memory; only a bounded, smoothed level leaves this analyser. */
final class AudioEnvelope {
    private double level,peak=.08;
    double accept(short[] samples,int count){
        if(count<=0||count>samples.length)return 0;
        double sum=0;for(int i=0;i<count;i++){double x=samples[i]/32768d;sum+=x*x;}
        double rms=Math.sqrt(sum/count);peak=Math.max(.025,Math.max(rms,peak*.992));
        double target=rms<.0015?0:Math.min(1,rms/peak);
        level+=(target-level)*(target>level?.65:.15);
        return Math.max(0,Math.min(1,level));
    }
}
