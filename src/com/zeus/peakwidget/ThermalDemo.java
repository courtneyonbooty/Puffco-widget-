package com.zeus.peakwidget;
/** Explicitly simulated, accelerated telemetry; not a device temperature prediction. */
final class ThermalDemo {
 static final long END=27000,DURATION=37000;
 static HeatCurve curve(){HeatCurve c=new HeatCurve();c.name="Thermal Flow simulation";c.time=new float[]{0,23,43,61,68,90};c.temp=new float[]{295,295,205,272,272,220};return c;}
 static double elapsed(long ms){return Math.max(0,Math.min(90,(ms-3000)/24000d*90));}
 static double measured(long ms){long[] t={0,3000,9200,14500,19300,21300,27000,37000};double[] c={25,295,295,205,272,272,220,205};if(ms<=0)return c[0];for(int i=1;i<t.length;i++)if(ms<=t[i]){double u=(ms-t[i-1])/(double)(t[i]-t[i-1]);u=u*u*(3-2*u);return c[i-1]+(c[i]-c[i-1])*u;}return 205;}
 private ThermalDemo(){}
}
