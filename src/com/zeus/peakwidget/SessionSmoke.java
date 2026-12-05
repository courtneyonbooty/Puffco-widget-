package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;

final class SessionSmoke {
    static boolean enabled(Context context, boolean z) {
        if (Store.prefs(context).getBoolean("smoke_enabled", false)) {
            return Store.prefs(context).getBoolean(z ? "smoke_widgets" : "smoke_app", true);
        }
        return false;
    }

    static float strength(Context context) {
        int i = Store.prefs(context).getInt("smoke_intensity", 0);
        if (i == 0) {
            return 0.35f;
        }
        return i == 2 ? 0.85f : 0.6f;
    }

    static int color(Context context) {
        if (Store.prefs(context).getInt("smoke_colour", 0) == 1) {
            return ThemeLibrary.accent(context);
        }
        return Ui.light(context) ? -13290187 : -1118482;
    }

    private static int cachedPalette,cachedColor;
    private static float cachedLimit=-1;
    static synchronized float opacityLimit(Context context){
        ThemeSpec.Palette p=Ui.colors(context);int color=color(context),key=p.bg*31+p.surface*17+p.well*13+p.ink*7+p.secondary;
        if(key==cachedPalette&&color==cachedColor&&cachedLimit>=0)return cachedLimit;
        float limit=.3f;
        for(int background:new int[]{p.bg,p.surface,p.well})for(int text:new int[]{p.ink,p.secondary}){
            double required=Math.min(4.5,ColorMath.contrast(text,background));
            for(int n=1;n<=30;n++)if(ColorMath.contrast(text,Accent.mix(background,color,n/100f))+.001<required){limit=Math.min(limit,(n-1)/100f);break;}
        }
        cachedPalette=key;cachedColor=color;cachedLimit=limit;return limit;
    }

    static Bitmap widget(Context context, Store.Snapshot snapshot, int size) {
        if (!enabled(context, true) || !snapshot.fresh() || snapshot.state != 8 || PeakService.visualsCancelled() || PeakService.END.equals(snapshot.pending)) return null;
        float elapsed = snapshot.curveActive && snapshot.curveStarted ? snapshot.curveElapsed : snapshot.elapsed;
        float level = Float.isFinite(elapsed) ? Math.max(0,Math.min(1,elapsed / 8f)) : 0;
        Bitmap bitmap = Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        // A single bounded static frame, reused by all layouts on an existing session refresh.
        new FullSmokeRenderer().draw(new Canvas(bitmap),size,size,level,strength(context)*.65f,color(context),0,opacityLimit(context));
        return bitmap;
    }

    private SessionSmoke() {
    }
}
