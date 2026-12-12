package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.*;
import java.util.List;

/** A selected program has a planned future. An ordinary session only has observations. */
final class CompactGraph {
    final Bitmap image = Bitmap.createBitmap(420, 198, Bitmap.Config.ARGB_8888);
    final String description;
    private final Canvas canvas = new Canvas(image);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int accent, ink;

    static CompactGraph forSession(Context c, Store.Snapshot s, ThemeSpec.Palette palette) {
        if (!s.readable() || PeakService.CONNECT.equals(s.pending)) return null;
        int color = ColorMath.readable(Accent.resolve(c, s).colors[0], palette.surface);
        if (s.curveActive || Protocol.idle(s.state)) {
            CurveProgram curve = s.curveActive ? WidgetCurve.selected(c, s) : FavouriteItems.selected(c);
            if (curve != null && (!s.curveActive || curve.id.equals(s.curveId))) {
                CompactGraph graph = new CompactGraph(palette.ink, color,
                        (s.curveActive ? "Running curve " : "Selected curve ") + curve.name);
                boolean timed = s.curveActive && s.curveStarted && s.state == 8 && s.fresh();
                graph.program(curve, timed ? s.curveElapsed : Float.NaN);
                return graph;
            }
        }
        if (!s.fresh() || !Protocol.active(s.state)) return null;
        List<SessionTrace.Point> points = PeakService.trace.copy();
        if (points.size() < 2) return null;
        CompactGraph graph = new CompactGraph(palette.ink, color, "Measured session temperature over time");
        return graph.measured(points, s) ? graph : null;
    }

    private CompactGraph(int ink, int accent, String description) {
        this.description = description;
        this.ink = ink;
        this.accent = accent;
        canvas.scale(3, 3);
        paint.setColor(ink);
        paint.setAlpha(42);
        paint.setStrokeWidth(.7f);
        paint.setPathEffect(new DashPathEffect(new float[]{2.5f,3},0));
        for (int y=10; y<=54; y+=22) canvas.drawLine(4,y,136,y,paint);
        paint.setPathEffect(null);
        paint.setColor(accent);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(2);
    }

    private static float y(double value, double low, double high) {
        return (float)(32 - (value - (low + high) * .5) * 42 / Math.max(15, high - low));
    }

    private void program(CurveProgram curve, float elapsed) {
        double low = curve.first(), high = low;
        for (CurveProgram.Point point : curve.points) {
            low = Math.min(low, point.c);
            high = Math.max(high, point.c);
        }
        float scale = 132f / curve.durationMs();
        float previous = y(curve.first(), low, high);
        Path line = new Path();
        line.moveTo(4, previous);
        for (int i=1; i<curve.points.size(); i++) {
            CurveProgram.Point point = curve.points.get(i);
            float x = 4 + point.ms * scale;
            if ("Hold".equals(curve.interpolation)) line.lineTo(x, previous);
            previous = y(point.c, low, high);
            line.lineTo(x, previous);
        }
        boolean running = Float.isFinite(elapsed) && elapsed >= 0;
        long ms = running ? Math.min(curve.durationMs(), Math.round(elapsed * 1000)) : curve.durationMs();
        float x = 4 + scale * ms;
        if (running) {
            paint.setAlpha(116);
            canvas.drawPath(line, paint);
        }
        canvas.save();
        canvas.clipRect(0, 0, running ? x : 140, 66);
        Path fill = new Path(line);
        fill.lineTo(136,60);
        fill.lineTo(4,60);
        fill.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        paint.setShader(new LinearGradient(0,10,0,60,Color.argb(60,Color.red(accent),Color.green(accent),Color.blue(accent)),
                accent & 0x00ffffff, Shader.TileMode.CLAMP));
        canvas.drawPath(fill, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawPath(line, paint);
        canvas.restore();
        if (running) marker(x, y(curve.at(ms),low,high));
    }

    private boolean measured(List<SessionTrace.Point> points, Store.Snapshot s) {
        float low = Float.POSITIVE_INFINITY, high = Float.NEGATIVE_INFINITY;
        for (SessionTrace.Point point : points) {
            if (!Float.isFinite(point.measured)) continue;
            low = Math.min(low, point.measured);
            high = Math.max(high, point.measured);
        }
        SessionTrace.Point last = points.get(points.size()-1);
        if (!Float.isFinite(last.measured) || last.t <= 0) return false;
        float remaining = SessionPresentation.remaining(true, s.state, false, 0, 0, s.total, s.elapsed);
        float span = last.t + (Float.isFinite(remaining) ? remaining : 0);
        Path line = new Path();
        float previous = Float.NaN;
        for (SessionTrace.Point point : points) {
            if (!Float.isFinite(point.measured)) {
                previous = Float.NaN;
                continue;
            }
            float x = 4 + 132 * point.t / span;
            float y = y(point.measured, low, high);
            if (point.t - previous <= 3) line.lineTo(x, y);
            else line.moveTo(x, y);
            previous = point.t;
        }
        canvas.drawPath(line, paint);
        marker(4 + 132 * last.t / span, y(last.measured, low, high));
        return true;
    }

    private void marker(float x, float y) {
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(60);
        canvas.drawCircle(x, y, 5, paint);
        paint.setColor(ink);
        canvas.drawCircle(x, y, 3, paint);
    }
}
