package com.zeus.peakwidget;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** Broad, soft layers in window coordinates. No bitmap allocation or touch surface per frame. */
final class FullSmokeRenderer {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private Shader cloud;
    private int colour;

    void draw(Canvas canvas, float width, float height, float level, float strength, int color, float seconds, float opacityLimit) {
        if (width <= 0 || height <= 0 || level <= 0) return;
        if (cloud == null || colour != color) {
            colour = color;
            cloud = new RadialGradient(0, 0, 1, new int[]{color, Color.argb(110, Color.red(color), Color.green(color), Color.blue(color)), color & 0xffffff}, new float[]{0, .42f, 1}, Shader.TileMode.CLAMP);
            paint.setShader(cloud);
        }
        int layer=canvas.saveLayerAlpha(0,0,width,height,Math.round(255*Math.max(0,Math.min(.3f,opacityLimit))));
        float t = seconds * .16f;
        // Early wisps are near the bottom. The cloud front reaches the top by eight seconds.
        float front = height * (1.12f - level * 1.2f);
        for (int band = 0; band < 5; band++) {
            float y = front + band * height * .24f;
            for (int n = 0; n < 4; n++) {
                float seed = band * 2.31f + n * 1.73f;
                float x = width * ((n - .1f) / 3.2f + .1f * (float)Math.sin(t + seed));
                float drift = height * .055f * (float)Math.sin(t * .8f + seed);
                float rx = width * (.4f + .07f * (float)Math.sin(seed + t * .6f));
                float ry = height * (.19f + .035f * (float)Math.cos(seed - t * .55f));
                matrix.reset(); matrix.setScale(rx, ry); matrix.postTranslate(x, y + drift); cloud.setLocalMatrix(matrix);
                paint.setAlpha(Math.round(160 * Math.max(0, Math.min(.85f, strength)) * level));
                canvas.drawRect(x - rx, y + drift - ry, x + rx, y + drift + ry, paint);
            }
        }
        canvas.restoreToCount(layer);
    }
}
