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

    static Bitmap widget(Context context, Store.Snapshot snapshot, int i) {
        if (!enabled(context, true) || !snapshot.readable() || snapshot.state != 8) {
            return null;
        }
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(i, i, Bitmap.Config.ARGB_8888);
        float f = i;
        new MotionPainter().smoke(new Canvas(bitmapCreateBitmap), 0.0f, 0.0f, f, f, 0.3f, strength(context), color(context));
        return bitmapCreateBitmap;
    }

    private SessionSmoke() {
    }
}
