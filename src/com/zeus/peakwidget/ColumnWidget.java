package com.zeus.peakwidget;

import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.util.TypedValue;
import android.widget.RemoteViews;

/** Shared launcher measurements and readings for the one- and two-column providers. */
abstract class ColumnWidget extends PeakWidget {
    private static String grid(int widget) { return "vertical_grid_" + widget; }

    @Override public void onDeleted(Context context, int[] ids) {
        for (int id : ids) context.deleteSharedPreferences(grid(id));
        super.onDeleted(context, ids);
    }

    static int cellHeight(Context context, int id, float width, float height, int columns) {
        // Keep each orientation's measurement separate. Never persist a guessed fallback size.
        SharedPreferences sizes = context.getSharedPreferences(grid(id), Context.MODE_PRIVATE);
        String key = Integer.toString(Math.round(width));
        int stored = sizes.getInt(key, 0);
        // A roomy four-column grid may give even the initial row over 110dp.
        boolean firstTallCell = stored == 0 && height <= 136 && height <= width * 1.65f / columns;
        if (height > (columns == 1 ? 40 : 48) && (height < 112 || firstTallCell) && stored != Math.round(height)) {
            stored = Math.round(height);
            sizes.edit().putInt(key, stored).apply();
        }
        return stored;
    }


    static void bindRing(RemoteViews v, Context c, Store.Snapshot s, Bitmap ring) {
        boolean connecting = !s.connected && (s.busy || PeakService.CONNECT.equals(s.pending));
        PendingIntent tap = s.connected || connecting ? open(c, "home", 23) : reconnect(c);
        v.setOnClickPendingIntent(R.id.widget_root, tap);
        v.setImageViewBitmap(R.id.ring, ring);
        String temperature = s.readable() ? Store.formatTemp(s.temp, Store.fahrenheit(c)) : "Temperature unavailable";
        v.setContentDescription(R.id.ring, s.connected ? temperature + ". Open Puffco+"
                : connecting ? "Connecting" : "Disconnected. Tap to reconnect");
    }

    static void bindBattery(RemoteViews v, Store.Snapshot s, Bitmap battery) {
        v.setImageViewBitmap(R.id.battery_icon, battery);
        v.setContentDescription(R.id.battery_icon, s.readable() && s.battery >= 0
                ? s.battery + " percent battery" + (s.charging == 1 ? ", charging" : "") : "Battery unavailable");
    }

    static void bindClock(RemoteViews v, Context c, Store.Snapshot s, ThemeSpec.Palette palette,
                          int width, int barWidth) {
        CurveProgram selected = FavouriteItems.selected(c);
        float planned = s.curveActive ? s.curveDuration : selected != null && Protocol.idle(s.state)
                ? selected.durationMs() / 1000f : s.current().valid ? s.current().duration : Float.NaN;
        VerticalPlan.Clock clock = new VerticalPlan.Clock(s.readable(), s.state, s.curveActive && s.curveStarted,
                s.curveDuration, s.curveElapsed, s.total, s.elapsed, planned);
        v.setViewLayoutWidth(R.id.vertical_clock, width, TypedValue.COMPLEX_UNIT_DIP);
        v.setTextViewText(R.id.timer, clock.text());
        v.setTextColor(R.id.timer, palette.ink);
        v.setContentDescription(R.id.timer, Float.isFinite(clock.seconds)
                ? clock.text() + (s.state == 8 ? " remaining" : " duration") : "Time unavailable");
        v.setViewLayoutWidth(R.id.session_progress, barWidth, TypedValue.COMPLEX_UNIT_DIP);
        v.setProgressBar(R.id.session_progress, 1000, clock.progress, false);
        int accent = ColorMath.readable(Accent.resolve(c, s).colors[0], palette.surface);
        v.setColorStateList(R.id.session_progress, "setProgressTintList", ColorStateList.valueOf(accent));
        v.setColorStateList(R.id.session_progress, "setProgressBackgroundTintList", ColorStateList.valueOf(palette.line));
    }

}
