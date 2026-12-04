package com.zeus.peakwidget;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

final class MotionPainter {
    private int a;
    private int b;
    private int c;
    private Shader first;
    private Shader second;
    private Shader third;
    final Paint paint = new Paint(3);
    final Matrix matrix = new Matrix();
    final RectF rect = new RectF();
    final Path path = new Path();

    MotionPainter() {
    }

    void palette(int i, int i2, int i3) {
        if (this.first != null && this.a == i && this.b == i2 && this.c == i3) {
            return;
        }
        this.a = i;
        this.b = i2;
        this.c = i3;
        this.first = radial(i);
        this.second = radial(i2);
        this.third = radial(i3);
    }

    Shader radial(int i) {
        int i2 = i & 16777215;
        return new RadialGradient(0.0f, 0.0f, 1.0f, new int[]{(-16777216) | i2, i2}, (float[]) null, Shader.TileMode.CLAMP);
    }

    void wash(Canvas canvas, Shader shader, float f, float f2, float f3, int i) {
        this.matrix.reset();
        this.matrix.setScale(f3, f3);
        this.matrix.postTranslate(f, f2);
        shader.setLocalMatrix(this.matrix);
        this.paint.setShader(shader);
        this.paint.setAlpha(Math.max(0, Math.min(255, i)));
        canvas.drawRect(0.0f, 0.0f, canvas.getWidth(), canvas.getHeight(), this.paint);
        this.paint.setShader(null);
        this.paint.setAlpha(255);
    }

    void draw(Canvas canvas, int i, int i2, int i3, float f, float f2) {
        if (i3 < 0) {
            return;
        }
        float f3 = i;
        float f4 = i2;
        float fMax = Math.max(f3, f4) * 0.65f;
        int i4 = (int) (22.0f * f2);
        double d = 6.283185f * f;
        float fSin = (float) Math.sin(d);
        float fCos = (float) Math.cos(d);
        int iSin = 0;
        switch (i3) {
            case 0 :
                float f5 = i4;
                float f6 = fSin * 0.5f;
                wash(canvas, this.first, f3 * 0.3f, f4 * 0.3f, fMax, (int) ((f6 + 0.5f) * f5));
                wash(canvas, this.second, f3 * 0.75f, f4 * 0.7f, fMax, (int) (f5 * (0.5f - f6)));
                break;
            case 1:
                wash(canvas, this.first, f3 * ((fSin * 0.25f) + 0.3f), 0.25f * f4, fMax, i4);
                wash(canvas, this.second, f3 * (0.7f - (fCos * 0.2f)), f4 * 0.65f, fMax * 0.8f, i4);
                break;
            case 2:
                wash(canvas, this.first, f3 * f, f4 * 0.5f, f3 * 0.45f, (int) (((double) i4) * Math.sin(((double) f) * 3.141592653589793d)));
                this.paint.setColor(this.a);
                this.paint.setAlpha(i4 * 2);
                this.paint.setStyle(Paint.Style.STROKE);
                this.paint.setStrokeWidth(2.0f);
                this.rect.set(2.0f, 2.0f, f3 - 2.0f, f4 - 2.0f);
                canvas.drawRoundRect(this.rect, 18.0f, 18.0f, this.paint);
                this.paint.setStyle(Paint.Style.FILL);
                break;
            case 3 :
                wash(canvas, this.third, f3 * 0.5f, f4 * 0.38f, fMax, (int) (i4 * ((fSin * 0.25f) + 0.5f)));
                break;
            case 4:
                double d2 = i4;
                double d3 = ((double) f) * 3.141592653589793d;
                wash(canvas, this.second, f3 * ((1.6f * f) - 0.3f), f4 * 0.45f, f3 * 0.75f, (int) (Math.sin(d3) * d2));
                wash(canvas, this.first, f3 * (1.3f - f), f4 * 0.75f, f3 * 0.65f, (int) (d2 * 0.5d * Math.sin(d3)));
                break;
            case 5:
                this.paint.setColor(this.a);
                Paint paint = this.paint;
                double d4 = f;
                if (d4 < 0.35d) {
                    iSin = (int) (((double) (i4 * 3)) * Math.sin((d4 * 3.141592653589793d) / 0.35d));
                }
                paint.setAlpha(iSin);
                this.paint.setStrokeWidth(2.0f);
                float fMin = f3 * Math.min(1.0f, f / 0.35f);
                canvas.drawLine(Math.max(0.0f, fMin - (0.13f * f3)), 3.0f, fMin, 3.0f, this.paint);
                wash(canvas, this.second, f3 * 0.8f, f4 * 0.8f, fMax * 0.6f, i4 / 3);
                break;
            case 6:
                float f7 = i4;
                wash(canvas, this.first, f3 * 0.2f, f4 * 0.3f, fMax, (int) (((fSin * 0.5f) + 0.5f) * f7));
                wash(canvas, this.third, f3 * 0.7f, f4 * 0.6f, fMax, (int) (f7 * ((fCos * 0.5f) + 0.5f)));
                wash(canvas, this.second, f3 * 0.4f, f4 * 0.85f, fMax * 0.7f, i4 / 2);
                break;
            case 7:
                int i5 = 0;
                for (int i6 = 3; i5 < i6; i6 = i6) {
                    float f8 = i5;
                    wash(canvas, i5 % 2 == 0 ? this.first : this.second, f3 * ((f8 * 0.3f) + 0.2f + (0.1f * fSin)), f4 * ((f8 * 0.22f) + 0.2f), fMax * 0.6f, i4 / 3);
                    i5++;
                }
                break;
            case 8:
                float f9 = fCos * 0.22f;
                float f10 = fSin * 0.14f;
                wash(canvas, this.first, f3 * (f9 + 0.5f), f4 * (f10 + 0.35f), f3 * 0.6f, i4);
                wash(canvas, this.second, f3 * (0.5f - f9), f4 * (0.35f - f10), f3 * 0.5f, i4 / 2);
                break;
            case 9:
                float f11 = i4;
                wash(canvas, this.first, f3 * 0.25f, f4 * 0.35f, fMax * 0.65f, (int) (((fSin * 0.4f) + 0.6f) * f11));
                wash(canvas, this.second, f3 * 0.75f, f4 * 0.65f, fMax * 0.6f, (int) (f11 * ((fCos * 0.4f) + 0.6f)));
                break;
        }
        this.paint.setAlpha(255);
    }

    void smoke(Canvas canvas, float f, float f2, float f3, float f4, float f5, float f6, int i) {
        float f7 = f3;
        float f8 = f4;
        if (f6 <= 0.0f) {
            return;
        }
        palette(i, i, i);
        int iSave = canvas.save();
        canvas.translate(f, f2);
        canvas.clipRect(0.0f, 0.0f, f7, f8);
        int i2 = 0;
        while (i2 < 5) {
            float f9 = i2;
            float f10 = 0.19f * f9;
            float f11 = (f5 + f10) % 1.0f;
            wash(canvas, this.first, f7 * (f10 + 0.12f + (((float) Math.sin((6.28f * f11) + f9)) * 0.08f)), (0.8f - (0.6f * f11)) * f8, f7 * ((f9 * 0.015f) + 0.28f), (int) (((double) ((i2 + 10) * f6)) * Math.sin(((double) f11) * 3.141592653589793d)));
            i2++;
            f7 = f3;
            f8 = f4;
        }
        canvas.restoreToCount(iSave);
    }
}
