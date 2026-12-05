package com.zeus.peakwidget;

import android.graphics.*;

/** Small reusable bitmap backgrounds let RemoteViews retain exact semantic theme colours. */
final class WidgetTile {
    static Bitmap bitmap(ThemeSpec.Palette colors,boolean selected){
        Bitmap bitmap=Bitmap.createBitmap(160,96,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);Paint paint=new Paint(3);RectF rect=new RectF(2,2,158,94);
        paint.setColor(colors.well);canvas.drawRoundRect(rect,16,16,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(selected?3:2);paint.setColor(selected?colors.ink:colors.line);canvas.drawRoundRect(rect,16,16,paint);return bitmap;
    }
    private WidgetTile(){}
}
