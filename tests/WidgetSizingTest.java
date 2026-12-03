package com.zeus.peakwidget;
public class WidgetSizingTest {
 static int count;
 static void check(int w,int h,boolean compact,float font,int expected){count++;if(WidgetSizing.layout(w,h,compact,font)!=expected)throw new AssertionError(w+"x"+h+" font="+font+" compact="+compact);}
 public static void main(String[] args){
  check(140,64,false,1,WidgetSizing.TINY);check(250,64,false,1,WidgetSizing.TINY);check(350,100,false,1,WidgetSizing.STRIP);check(140,400,false,1,WidgetSizing.TINY);
  check(250,149,false,1,WidgetSizing.TINY);check(249,400,false,1,WidgetSizing.TINY);check(250,150,false,1,WidgetSizing.TINY);check(350,300,false,1,WidgetSizing.MEDIUM);
  check(250,399,false,1,WidgetSizing.MEDIUM);check(250,400,false,1,WidgetSizing.FULL);check(350,500,false,1,WidgetSizing.FULL);check(350,500,true,1,WidgetSizing.MEDIUM);
  check(250,150,false,1.3f,WidgetSizing.TINY);check(325,208,false,1.3f,WidgetSizing.COMPACT);check(325,520,false,1.3f,WidgetSizing.FULL);
  check(259,64,false,1,WidgetSizing.TINY);check(260,64,false,1,WidgetSizing.TINY);check(260,63,false,1,WidgetSizing.TINY);check(350,100,true,1.3f,WidgetSizing.STRIP);
  check(250,160,false,1,WidgetSizing.COMPACT);check(300,180,false,1.3f,WidgetSizing.STRIP);
  check(260,90,false,1,WidgetSizing.STRIP);check(300,240,false,1,WidgetSizing.MEDIUM);check(300,560,false,1,WidgetSizing.TALL);check(350,700,false,1.3f,WidgetSizing.FULL);check(350,730,false,1.3f,WidgetSizing.TALL);check(250,800,false,2,WidgetSizing.TINY);
  System.out.println("PASS: "+count+" widget size and font-scale checks");
 }
}
