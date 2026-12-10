package com.zeus.peakwidget;

/** Semantic button colours shared by native pages, dialogs and widget actions. */
final class ButtonColors {
    static int mix(int a,int b,float f){int r=Math.round(((a>>16)&255)*(1-f)+((b>>16)&255)*f),g=Math.round(((a>>8)&255)*(1-f)+((b>>8)&255)*f),blue=Math.round((a&255)*(1-f)+(b&255)*f);return 0xff000000|(r<<16)|(g<<8)|blue;}
    static int on(int background){return ColorMath.contrast(0xff000000,background)>=ColorMath.contrast(0xffffffff,background)?0xff000000:0xffffffff;}
    static int text(int preferred,int background){if(ColorMath.contrast(preferred,background)>=4.5)return preferred;int goal=on(background);for(int step=1;step<=20;step++){int color=mix(preferred,goal,step/20f);if(ColorMath.contrast(color,background)>=4.5)return color;}return goal;}
    static ThemeSpec.Palette apply(ThemeSpec.Palette base,int accent){
        int surface=mix(base.surface,accent,.045f),well=mix(base.well,accent,.16f),line=mix(well,accent,.5f);
        int ink=text(base.ink,well),secondary=text(base.secondary,surface),muted=text(base.muted,well),disabled=mix(well,ink,.42f);
        return new ThemeSpec.Palette(base.bg,surface,well,ink,secondary,muted,line,accent,on(accent),disabled);
    }
    private ButtonColors(){}
}
