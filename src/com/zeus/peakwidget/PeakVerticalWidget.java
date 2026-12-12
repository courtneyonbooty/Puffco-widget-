package com.zeus.peakwidget;

import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

/** A separate picker entry that shares the existing state, commands and update cadence. */
public final class PeakVerticalWidget extends PeakWidget {
    private static String grid(int widget) { return "vertical_grid_" + widget; }

    @Override public void onDeleted(Context context, int[] ids) {
        for (int id : ids) context.deleteSharedPreferences(grid(id));
        super.onDeleted(context, ids);
    }

    private static int cellHeight(Context context, int id, float width, float height) {
        // Keep each orientation's measurement separate. Never persist a guessed fallback size.
        SharedPreferences sizes = context.getSharedPreferences(grid(id), Context.MODE_PRIVATE);
        String key = Integer.toString(Math.round(width));
        int stored = sizes.getInt(key, 0);
        // A roomy four-column grid may give even the initial 1×1 over 110dp.
        boolean firstTallCell = stored == 0 && height <= 136 && height <= width * 1.65f;
        if (height > 40 && (height < 112 || firstTallCell) && stored != Math.round(height)) {
            stored = Math.round(height);
            sizes.edit().putInt(key, stored).apply();
        }
        return stored;
    }

    static RemoteViews views(Context c, Store.Snapshot s, float width, float height, int widget,
                             Bitmap ring, Bitmap battery) {
        VerticalPlan plan = new VerticalPlan(width, height, cellHeight(c, widget, width, height));
        ThemeSpec.Palette palette = Ui.colors(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_vertical);
        boolean readable = s.readable();
        boolean button = plan.rows >= 2;
        v.setColorStateList(R.id.widget_root, "setBackgroundTintList", ColorStateList.valueOf(palette.surface));
        v.setViewPadding(R.id.widget_root, 0, 0, 0, button ? Ui.dp(c, 8) : 0);
        boolean connecting = !s.connected && (s.busy || PeakService.CONNECT.equals(s.pending));
        PendingIntent tap = s.connected || connecting ? open(c, "home", 23) : reconnect(c);
        v.setOnClickPendingIntent(R.id.widget_root, tap);
        v.setImageViewBitmap(R.id.ring, ring);
        v.setViewLayoutWidth(R.id.ring, plan.ring, TypedValue.COMPLEX_UNIT_DIP);
        v.setViewLayoutHeight(R.id.ring, plan.ring, TypedValue.COMPLEX_UNIT_DIP);
        String temperature = readable ? Store.formatTemp(s.temp, Store.fahrenheit(c)) : "Temperature unavailable";
        v.setContentDescription(R.id.ring, s.connected ? temperature + ". Open Puffco+"
                : connecting ? "Connecting" : "Disconnected. Tap to reconnect");

        v.setViewVisibility(R.id.battery_icon, plan.rows >= 3 ? View.VISIBLE : View.GONE);
        if (plan.rows >= 3) {
            v.setViewLayoutWidth(R.id.battery_icon, Math.max(1, Math.min(width - 10, 64)), TypedValue.COMPLEX_UNIT_DIP);
            v.setImageViewBitmap(R.id.battery_icon, battery);
            v.setContentDescription(R.id.battery_icon, readable && s.battery >= 0
                    ? s.battery + " percent battery" + (s.charging == 1 ? ", charging" : "") : "Battery unavailable");
        }

        v.setViewVisibility(R.id.vertical_clock, plan.rows >= 4 ? View.VISIBLE : View.GONE);
        if (plan.rows >= 4) {
            CurveProgram selected = FavouriteItems.selected(c);
            float planned = s.curveActive ? s.curveDuration : selected != null && Protocol.idle(s.state)
                    ? selected.durationMs() / 1000f : s.current().valid ? s.current().duration : Float.NaN;
            VerticalPlan.Clock clock = new VerticalPlan.Clock(readable, s.state, s.curveActive && s.curveStarted,
                    s.curveDuration, s.curveElapsed, s.total, s.elapsed, planned);
            v.setViewLayoutWidth(R.id.vertical_clock, plan.controlWidth, TypedValue.COMPLEX_UNIT_DIP);
            v.setTextViewText(R.id.timer, clock.text());
            v.setTextColor(R.id.timer, palette.ink);
            v.setContentDescription(R.id.timer, Float.isFinite(clock.seconds)
                    ? clock.text() + (s.state == 8 ? " remaining" : " duration") : "Time unavailable");
            v.setViewLayoutWidth(R.id.session_progress, Math.min(52, plan.controlWidth), TypedValue.COMPLEX_UNIT_DIP);
            v.setProgressBar(R.id.session_progress, 1000, clock.progress, false);
            int accent = ColorMath.readable(Accent.resolve(c, s).colors[0], palette.surface);
            v.setColorStateList(R.id.session_progress, "setProgressTintList", ColorStateList.valueOf(accent));
            v.setColorStateList(R.id.session_progress, "setProgressBackgroundTintList", ColorStateList.valueOf(palette.line));
        }

        v.setViewVisibility(R.id.vertical_favourites, plan.rows == 5 ? View.VISIBLE : View.GONE);
        if (plan.rows == 5) {
            v.setViewLayoutWidth(R.id.vertical_favourites, plan.controlWidth, TypedValue.COMPLEX_UNIT_DIP);
            favouriteTiles(v, c, s, 3, widget, palette, true);
        }
        v.setViewVisibility(R.id.start, button ? View.VISIBLE : View.GONE);
        if (button) {
            v.setViewLayoutWidth(R.id.start, plan.controlWidth, TypedValue.COMPLEX_UNIT_DIP);
            int inset = Ui.dp(c, plan.controlWidth < 48 ? 1 : 4);
            v.setViewPadding(R.id.start, inset, 0, inset, 0);
            bindPrimary(v, c, s, widget, "", palette, true);
        } else {
            v.setOnClickPendingIntent(R.id.start, null);
        }
        return v;
    }
}
