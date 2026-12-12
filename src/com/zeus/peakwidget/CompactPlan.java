package com.zeus.peakwidget;

/** Height estimates come from the host. Always reserve the bottom action first. */
final class CompactPlan {
    final int rows, buttonWidth, ring, chartHeight, gap, top, bottom;

    CompactPlan(float width, float height, int cellHeight) {
        if (!Float.isFinite(width) || !Float.isFinite(height) || width <= 0 || height <= 0)
            throw new IllegalArgumentException("Compact widget dimensions");
        int w = (int)width, h = (int)height;
        float pitch = cellHeight > 0 ? cellHeight + 16f : 86f;
        int requested = Math.max(1, Math.min(5, Math.round((height + 16) / pitch)));
        int fits = h >= 306 ? 5 : h >= 232 ? 4 : h >= 174 ? 3 : h >= 122 ? 2 : 1;
        rows = Math.min(fits, requested);
        if (rows == 1) {
            top = bottom = gap = chartHeight = 0;
            buttonWidth = Math.min(100, Math.max(48, Math.round(w * .46f)));
            ring = Math.max(1, Math.min(Math.min(h - 4, w - buttonWidth - 8), 80));
            return;
        }
        buttonWidth = w - 16;
        top = h < 128 ? 1 : h < 146 ? 2 : 4;
        bottom = h < 128 ? 3 : h < 146 ? 5 : 8;
        gap = Math.max(6, Math.min(16, (h - rows * 60) / 4));
        chartHeight = rows == 5 ? Math.max(46, Math.min(76, h - 352)) : 0;
        ring = Math.min(w - 14, rows == 2 ? 100 : rows == 3 ? 108 : 124);
    }
}
