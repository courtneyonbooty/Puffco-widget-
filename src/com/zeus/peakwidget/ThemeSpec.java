package com.zeus.peakwidget;
final class ThemeSpec {
 static final class Palette {
  final int bg,surface,well,ink,secondary,muted,line,action,actionInk,disabled;
  Palette(int b,int s,int w,int i,int se,int m,int l,int a,int ai,int d){bg=b;surface=s;well=w;ink=i;secondary=se;muted=m;line=l;action=a;actionInk=ai;disabled=d;}
 }
 static final Palette DARK=new Palette(0xff151515,0xff222222,0xff303030,0xfff3f3f0,0xffc3c3c0,0xffaaaaa7,0xff606060,0xfff3f3f0,0xff202020,0xff888888);
 static final Palette LIGHT=new Palette(0xfff4f3ef,0xffffffff,0xffe8e7e3,0xff202020,0xff505050,0xff606060,0xff858585,0xff202020,0xffffffff,0xff757575);
 static boolean light(String choice,boolean systemDark){return "light".equals(choice)||("system".equals(choice)&&!systemDark);}
 private ThemeSpec(){}
}
