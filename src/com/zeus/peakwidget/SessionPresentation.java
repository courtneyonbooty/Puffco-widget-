package com.zeus.peakwidget;

/** Bounded display of a last observation. Never grants command eligibility. */
final class SessionPresentation {
    static final long LAST_READING_MS=15000;
    static boolean reading(boolean connected,boolean readable,float temperature,long age){
        return connected&&age>=0&&Float.isFinite(temperature)&&(readable||age<LAST_READING_MS);
    }
    /** A tap, pending write or saved target never lights up the measured temperature. */
    static int temperatureInk(ThemeSpec.Palette palette,boolean live,int phase){
        return live && Protocol.active(phase) ? palette.ink : palette.muted;
    }
    static float remaining(boolean readable,int state,boolean curveStarted,float curveDuration,float curveElapsed,float total,float elapsed){
        if(!readable||state!=8)return Float.NaN;
        float duration=curveStarted?curveDuration:total,observed=curveStarted?curveElapsed:elapsed;
        return Float.isFinite(duration)&&duration>0&&Float.isFinite(observed)&&observed>=0&&observed<=duration+10?Math.max(0,duration-observed):Float.NaN;
    }
    private SessionPresentation(){}
}
