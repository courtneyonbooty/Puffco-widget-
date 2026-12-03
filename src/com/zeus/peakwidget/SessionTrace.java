package com.zeus.peakwidget;

import java.util.ArrayList;

final class SessionTrace {
    private double area;
    private double weight;
    private final ArrayList<Point> points = new ArrayList<>();
    private float peak = Float.NaN;

    static final class Point {
        final float measured;
        final float t;
        final float target;

        Point(float f, float f2, float f3) {
            this.t = f;
            this.measured = f2;
            this.target = f3;
        }
    }

    SessionTrace() {
    }

    synchronized void add(float f, float f2, float f3) {
        if (Float.isFinite(f) && f >= 0.0f && (this.points.isEmpty() || f > this.points.get(this.points.size() - 1).t)) {
            if (Float.isFinite(f2)) {
                this.peak = Float.isFinite(this.peak) ? Math.max(this.peak, f2) : f2;
                if (!this.points.isEmpty()) {
                    Point point = this.points.get(this.points.size() - 1);
                    float f4 = f - point.t;
                    if (f4 <= 3.0f && Float.isFinite(point.measured)) {
                        this.area += ((point.measured + f2) * f4) / 2.0f;
                        this.weight += f4;
                    }
                }
            }
            this.points.add(new Point(f, f2, f3));
            if (this.points.size() > 1200) {
                ArrayList arrayList = new ArrayList();
                for (int i = 0; i < this.points.size(); i += 2) {
                    Point point2 = this.points.get(i);
                    int i2 = i + 1;
                    if (i2 < this.points.size() && !Float.isFinite(this.points.get(i2).measured)) {
                        point2 = new Point(point2.t, Float.NaN, point2.target);
                    }
                    arrayList.add(point2);
                }
                this.points.clear();
                this.points.addAll(arrayList);
            }
        }
    }

    synchronized float average() {
        return this.weight > 0.0d ? (float) (this.area / this.weight) : Float.NaN;
    }

    synchronized void clear() {
        this.points.clear();
        this.weight = 0.0d;
        this.area = 0.0d;
        this.peak = Float.NaN;
    }

    synchronized ArrayList<Point> copy() {
        return new ArrayList<>(this.points);
    }

    synchronized double integral() {
        return this.area;
    }

    synchronized float peak() {
        return this.peak;
    }

    synchronized double seconds() {
        return this.weight;
    }

    synchronized void summary(double d, double d2, float f) {
        if (Double.isFinite(d) && Double.isFinite(d2) && d2 >= 0.0d && d2 <= 7200.0d && d >= 0.0d && d <= 450.0d * d2 && Float.isFinite(f) && f >= 0.0f && f <= 450.0f) {
            this.area = d;
            this.weight = d2;
            this.peak = f;
        }
    }
}
