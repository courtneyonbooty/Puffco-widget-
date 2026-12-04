package com.zeus.peakwidget;
final class WidgetSizing {
 static final int TINY=0,COMPACT=1,FULL=2,STRIP=3,MEDIUM=4,TALL=5;
 static int layout(float width,float height,boolean compact,float scale){float s=Math.max(1,scale);if(!compact&&width>=250*s&&height>=560*s)return TALL;if(!compact&&width>=250*s&&height>=400*s)return FULL;if(width>=250*s&&height>=300*s)return MEDIUM;if(width>=250*s&&height>=230*s)return COMPACT;if(width>=260&&height>=90)return STRIP;return TINY;}
 private WidgetSizing(){}
}
