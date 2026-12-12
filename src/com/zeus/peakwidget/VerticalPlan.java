package com.zeus.peakwidget;

/** One column. Launchers give us available dp, not row counts. */
final class VerticalPlan {
    final int rows, ring, controlWidth;

    VerticalPlan(float width, float height, int cellHeight) {
        if (!Float.isFinite(width) || !Float.isFinite(height) || width <= 0 || height <= 0)
            throw new IllegalArgumentException("Vertical widget dimensions");

        // Allow for launcher padding between rows. Use the one-cell measurement
        // from placement when available, or a phone-sized grid after a restore.
        float pitch = cellHeight > 0 ? cellHeight + 16f : 86f;
        int requested = Math.max(1, Math.min(5, Math.round((height + 16) / pitch)));
        // Always leave room for 48dp tap targets, even in landscape.
        int fits = height >= 334 ? 5 : height >= 184 ? 4 : height >= 142 ? 3 : height >= 112 ? 2 : 1;
        rows = Math.min(requested, fits);
        int reserve = (rows >= 2 ? 62 : 0) + (rows >= 3 ? 27 : 0)
                + (rows >= 4 ? 32 : 0) + (rows >= 5 ? 156 : 0);
        ring = Math.max(1, (int) Math.min(Math.min(width - 6, 82), height - reserve));
        controlWidth = (int) Math.min(width, Math.max(48, Math.min(80, width - 16)));
    }

    static final class Clock {
        final float seconds;
        final int progress;

        Clock(boolean readable, int state, boolean startedCurve, float curveDuration, float curveElapsed,
              float total, float elapsed, float planned) {
            if (state == 8) {
                seconds = SessionPresentation.remaining(readable, state, startedCurve, curveDuration,
                        curveElapsed, total, elapsed);
                float duration = startedCurve ? curveDuration : total;
                progress = Float.isFinite(seconds) ? Math.round(1000 * (1 - seconds / duration)) : 0;
            } else {
                seconds = readable && (Protocol.idle(state) || state == 7) && planned > 0 ? planned : Float.NaN;
                progress = 0;
            }
        }

        String text() {
            return Float.isFinite(seconds) ? Protocol.clock(seconds) : "—";
        }
    }
}
