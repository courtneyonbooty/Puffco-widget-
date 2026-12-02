package com.zeus.peakwidget;
/** Bounds used by the Android 12 responsive RemoteViews map and tests. */
final class WidgetSizing {
 static final int TINY=0,COMPACT=1,FULL=2;
 static int layout(float width,float height,boolean compact,float scale){float s=Math.max(1,scale);if(width>=250*s&&height>=400*s&&!compact)return FULL;if(width>=250*s&&height>=150*s)return COMPACT;return TINY;}
 private WidgetSizing(){}
}
