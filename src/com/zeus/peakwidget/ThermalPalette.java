package com.zeus.peakwidget;
/** Fixed visual scale only; never a heater limit or a safe-to-touch indicator. */
final class ThermalPalette {
 static final double LOW_C=150,HIGH_C=310;
 static final double[] STOPS={0,.22,.40,.53,.66,.82,1};
 static final int[] COLORS={0xff147dff,0xff0e40e1,0xff301b9a,0xff641470,0xff980938,0xffd7091d,0xffff2a26};
 static double normal(double c){if(!Double.isFinite(c))throw new IllegalArgumentException("Measured temperature unavailable");return clamp((c-LOW_C)/(HIGH_C-LOW_C));}
 static int color(double c){double t=normal(c);int i=0;while(i<STOPS.length-2&&t>STOPS[i+1])i++;return blend(COLORS[i],COLORS[i+1],(t-STOPS[i])/(STOPS[i+1]-STOPS[i]));}
 static double intensity(double c){double t=normal(c);return .30+.65*t+.18*Math.pow(1-t,3);}
 static double clamp(double n){return Math.max(0,Math.min(1,n));}
 static int scale(int color,double brightness){double b=clamp(brightness);return 0xff000000|((int)Math.round(((color>>16)&255)*b)<<16)|((int)Math.round(((color>>8)&255)*b)<<8)|(int)Math.round((color&255)*b);}
 static double[] lab(int rgb){double r=linear((rgb>>16)&255),g=linear((rgb>>8)&255),b=linear(rgb&255);double l=Math.cbrt(.4122214708*r+.5363325363*g+.0514459929*b),m=Math.cbrt(.2119034982*r+.6806995451*g+.1073969566*b),s=Math.cbrt(.0883024619*r+.2817188376*g+.6299787005*b);return new double[]{.2104542553*l+.793617785*m-.0040720468*s,1.9779984951*l-2.428592205*m+.4505937099*s,.0259040371*l+.7827717662*m-.808675766*s};}
 static double linear(int v){double s=v/255d;return s<=.04045?s/12.92:Math.pow((s+.055)/1.055,2.4);}
 static int channel(double v){v=clamp(v);return(int)Math.round(255*(v<=.0031308?12.92*v:1.055*Math.pow(v,1/2.4)-.055));}
 static int blend(int a,int b,double f){f=clamp(f);double[] x=lab(a),y=lab(b);double l=x[0]+(y[0]-x[0])*f,u=x[1]+(y[1]-x[1])*f,v=x[2]+(y[2]-x[2])*f;double ll=Math.pow(l+.3963377774*u+.2158037573*v,3),mm=Math.pow(l-.1055613458*u-.0638541728*v,3),ss=Math.pow(l-.0894841775*u-1.291485548*v,3);return 0xff000000|channel(4.0767416621*ll-3.3077115913*mm+.2309699292*ss)<<16|channel(-1.2684380046*ll+2.6097574011*mm-.3413193965*ss)<<8|channel(-.0041960863*ll-.7034186147*mm+1.707614701*ss);}
 private ThermalPalette(){}
}
