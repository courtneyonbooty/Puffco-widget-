package com.zeus.peakwidget;
final class WidgetSizing {
 static final int TINY=0,COMPACT=1,FULL=2,STRIP=3,MEDIUM=4,TALL=5,PORTRAIT=6,WIDE=7,SMALL=8;
 static int layout(float w,float h,boolean compact,float scale){return WidgetPlan.of(w,h,scale).type;}
 private WidgetSizing(){}
}
