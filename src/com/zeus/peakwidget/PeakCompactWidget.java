package com.zeus.peakwidget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

/** A separate two-column provider. The existing Control compact default is independent. */
public final class PeakCompactWidget extends ColumnWidget {
    private static final int DP = TypedValue.COMPLEX_UNIT_DIP;

    static RemoteViews views(Context c, Store.Snapshot s, float width, float height, int widget,
                             Bitmap ring, Bitmap battery) {
        CompactPlan plan = new CompactPlan(width, height, cellHeight(c, widget, width, height, 2));
        ThemeSpec.Palette palette = Ui.colors(c);
        boolean shortRow = plan.rows == 1;
        RemoteViews v = new RemoteViews(c.getPackageName(), shortRow ? R.layout.widget_pair_short : R.layout.widget_pair);
        v.setColorStateList(R.id.widget_root, "setBackgroundTintList", ColorStateList.valueOf(palette.surface));
        v.setViewPadding(R.id.widget_root, 0, Ui.dp(c, plan.top), 0, Ui.dp(c, plan.bottom));
        bindRing(v, c, s, ring);
        v.setViewLayoutWidth(R.id.start, plan.buttonWidth, DP);
        bindPrimary(v, c, s, widget, "", palette, true);
        if (shortRow) {
            v.setViewLayoutHeight(R.id.ring, plan.ring, DP);
            return v;
        }

        int w = (int)width;
        v.setViewLayoutWidth(R.id.device_header, w - (w < 144 ? 12 : 20), DP);
        v.setImageViewBitmap(R.id.device_badge, s.connected ? DeviceGlyph.bitmap(c, s) : ConnectionGlyph.bitmap(c, s));
        String name = DeviceLabel.live(s.connected, s.device);
        String title = name.replaceFirst("^Puffco (?=Peak|Proxy|Pivot)", "");
        v.setTextViewText(R.id.title, title);
        v.setTextColor(R.id.title, palette.ink);
        v.setContentDescription(R.id.title, name);
        int status = ConnectionIndicator.state(s.connected, s.readable(), s.busy, s.status, s.state);
        v.setContentDescription(R.id.device_badge, ConnectionIndicator.label(status, s.status));
        v.setViewLayoutWidth(R.id.battery_icon, w < 144 ? 50 : 58, DP);
        bindBattery(v, s, battery);

        boolean clock = plan.rows >= 3, favourites = plan.rows >= 4;
        v.setViewVisibility(R.id.vertical_clock, clock ? View.VISIBLE : View.GONE);
        if (clock) {
            bindClock(v, c, s, palette, w - 20, w - 34);
            v.setViewLayoutMargin(R.id.vertical_clock, RemoteViews.MARGIN_BOTTOM, plan.gap, DP);
        }
        v.setViewVisibility(R.id.compact_favourites, favourites ? View.VISIBLE : View.GONE);
        if (favourites) {
            v.setViewLayoutWidth(R.id.compact_favourites, w - 12, DP);
            v.setViewLayoutMargin(R.id.compact_favourites, RemoteViews.MARGIN_BOTTOM, Math.min(12, plan.gap), DP);
            favouriteTiles(v, c, s, 3, widget, palette, true);
        }

        CompactGraph graph = plan.rows == 5 ? CompactGraph.forSession(c, s, palette) : null;
        v.setViewVisibility(R.id.curve_panel, graph == null ? View.GONE : View.VISIBLE);
        if (graph != null) {
            v.setImageViewBitmap(R.id.curve_panel, graph.image);
            v.setContentDescription(R.id.curve_panel, graph.description);
            v.setViewLayoutWidth(R.id.curve_panel, w - 22, DP);
            v.setViewLayoutHeight(R.id.curve_panel, plan.chartHeight, DP);
            v.setViewLayoutMargin(R.id.curve_panel, RemoteViews.MARGIN_BOTTOM, plan.gap, DP);
        }
        // Return the graph space to the ring as soon as a session or selection clears.
        int diameter = plan.rows == 5 && graph == null ? w - 14 : plan.ring;
        v.setViewLayoutWidth(R.id.ring, diameter, DP);
        return v;
    }
}
