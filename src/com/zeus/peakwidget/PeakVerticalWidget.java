package com.zeus.peakwidget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

public final class PeakVerticalWidget extends ColumnWidget {
    static RemoteViews views(Context c, Store.Snapshot s, float width, float height, int widget,
                             Bitmap ring, Bitmap battery) {
        VerticalPlan plan = new VerticalPlan(width, height, cellHeight(c, widget, width, height, 1));
        ThemeSpec.Palette palette = Ui.colors(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_vertical);
        boolean button = plan.rows >= 2;
        v.setColorStateList(R.id.widget_root, "setBackgroundTintList", ColorStateList.valueOf(palette.surface));
        v.setViewPadding(R.id.widget_root, 0, 0, 0, button ? Ui.dp(c, 8) : 0);
        bindRing(v, c, s, ring);
        v.setViewLayoutWidth(R.id.ring, plan.ring, TypedValue.COMPLEX_UNIT_DIP);
        v.setViewLayoutHeight(R.id.ring, plan.ring, TypedValue.COMPLEX_UNIT_DIP);

        v.setViewVisibility(R.id.battery_icon, plan.rows >= 3 ? View.VISIBLE : View.GONE);
        if (plan.rows >= 3) {
            v.setViewLayoutWidth(R.id.battery_icon, Math.max(1, Math.min(width - 10, 64)), TypedValue.COMPLEX_UNIT_DIP);
            bindBattery(v, s, battery);
        }

        v.setViewVisibility(R.id.vertical_clock, plan.rows >= 4 ? View.VISIBLE : View.GONE);
        if (plan.rows >= 4) {
            bindClock(v, c, s, palette, plan.controlWidth, Math.min(52, plan.controlWidth));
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
