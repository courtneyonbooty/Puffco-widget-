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
    /** Only the session action uses two tones. Keep the rest of the palette intact. */
    static int session(ThemeSpec.Palette palette, boolean stop) {
        int accent = palette.action;
        double background = ColorMath.luminance(palette.bg);
        boolean light = background > .5;
        if (!light) {
            // Approved swatches on the dark palettes.
            switch (accent) {
                case 0xff60a5fa: return stop ? 0xff60a5fa : 0xff265fc8;
                case 0xffc084fc: return stop ? 0xffcb93ff : 0xff7e43bf;
                case 0xff00f2fe: return stop ? 0xff43f5ff : 0xff007989;
                case 0xfffbbf24: return stop ? 0xffffca3c : 0xff9a5c00;
                case 0xfff3f3f0: return stop ? accent : 0xff696969;
            }
        } else if (accent == 0xff0277b6) {
            return stop ? 0xff008aca : 0xff005487;
        }
        // Preserve the hue, with room for white Start text and black Stop text.
        if (stop) {
            if (light) return tone(accent, Math.min(.21, (background + .05) / 3.1 - .05));
            int vivid = mix(accent, 0xffffffff, .10f);
            return ColorMath.luminance(vivid) >= .36 ? vivid : tone(accent, .36);
        }
        if (light && ColorMath.luminance(accent) <= .075) return accent;
        return tone(accent, light ? .075 : Math.max(.14, (background + .05) * 3.2 - .05));
    }

    private static int tone(int color, double target) {
        boolean lighter = ColorMath.luminance(color) < target;
        int end = lighter ? 0xffffffff : 0xff000000;
        float lo = 0, hi = 1;
        for (int i=0; i<10; i++) {
            float mid = (lo + hi) * .5f;
            if ((ColorMath.luminance(mix(color, end, mid)) < target) == lighter) lo = mid;
            else hi = mid;
        }
        return mix(color, end, hi);
    }

    private ButtonColors(){}
}
