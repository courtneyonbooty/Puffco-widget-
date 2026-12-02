package com.zeus.peakwidget;
final class ColorMath {
 static double luminance(int c){double r=linear((c>>16)&255),g=linear((c>>8)&255),b=linear(c&255);return .2126*r+.7152*g+.0722*b;}
 static double linear(int v){double s=v/255.0;return s<=.04045?s/12.92:Math.pow((s+.055)/1.055,2.4);}
 static double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
 static int readable(int color,int background){if(contrast(color,background)>=3)return color;int goal=luminance(background)>.5?0xff000000:0xffffffff;for(int step=1;step<=10;step++){float f=step/10f;int r=(int)(((color>>16)&255)*(1-f)+((goal>>16)&255)*f),g=(int)(((color>>8)&255)*(1-f)+((goal>>8)&255)*f),b=(int)((color&255)*(1-f)+(goal&255)*f);int result=0xff000000|(r<<16)|(g<<8)|b;if(contrast(result,background)>=3)return result;}return goal;}
 private ColorMath(){}
}
