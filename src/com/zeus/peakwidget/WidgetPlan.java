package com.zeus.peakwidget;
/** Layout selection in actual launcher dp, never screenshot pixels or assumed grid cells. */
final class WidgetPlan {
 static final int MINI=0,COMPACT=1,SQUARE=2,STRIP=3,MEDIUM=4,TALL=5,PORTRAIT=6,WIDE=7,SMALL=8;
 final int type,ring,button,tiles,bar;final float width,height;final boolean extras,chart;
 private WidgetPlan(int t,float w,float h){type=t;width=w;height=h;extras=t==PORTRAIT||t==TALL||t==WIDE&&h>=390;chart=t==TALL||t==WIDE;button=t==SMALL||t==COMPACT||t==STRIP?48:t==TALL&&h>=720?72:t==PORTRAIT||t==TALL?60:56;tiles=t==COMPACT?48:t==MEDIUM?56:t==TALL&&h>=720?72:60;bar=t==COMPACT||t==SMALL?4:t==TALL||t==PORTRAIT?10:8;float reserve=t==SMALL?(h>=195?130:114):t==COMPACT?177:t==MEDIUM?193:t==SQUARE?242:t==PORTRAIT?399:t==TALL?440+(button-60)+(tiles-60):136;float preferred=t==STRIP?48:t==SMALL?w*.5f:t==WIDE?w*.29f:t==COMPACT?w*.26f:t==MEDIUM?w*.36f:w*.60f;ring=(int)Math.max(44,Math.min(t==TALL?280:t==SQUARE||t==PORTRAIT?220:180,Math.min(preferred,h-reserve)));}
 static WidgetPlan of(float w,float h,float font){if(!Float.isFinite(w)||!Float.isFinite(h)||w<=0||h<=0)throw new IllegalArgumentException("Widget dimensions");float scale=Math.max(1,Math.min(1.6f,font)),x=w/scale,y=h/scale;int t=MINI;if(x>=480&&y>=260&&x/y>=1.45)t=WIDE;else if(x>=240&&y>=80&&y<210&&x/y>=2.4)t=STRIP;else if(x>=230&&y>=640&&y/x>=1.35)t=TALL;else if(x>=230&&y>=510&&y/x>=1.25)t=PORTRAIT;else if(x>=230&&y>=380&&y/x>=.9)t=SQUARE;else if(x>=230&&y>=285)t=MEDIUM;else if(x>=230&&y>=222)t=COMPACT;else if(x>=130&&y>=165)t=SMALL;return new WidgetPlan(t,w,h);}
 static WidgetPlan quick(float width,float height,float font){WidgetPlan base=of(width,height,font);float scale=Math.max(1,Math.min(1.6f,font));return new WidgetPlan(width/scale>=240&&height/scale>=64?STRIP:MINI,width,height);}
 static int stripCapacity(float width,float font){float minimum=48*Math.max(1,Math.min(1.6f,font));return Math.max(0,Math.min(3,(int)((width-148)/(minimum+4))));}
 static String name(int t){return new String[]{"Minimal","Compact wide","Square","Strip","Medium","Tall","Portrait","Wide / tablet","Compact square"}[t];}
}
