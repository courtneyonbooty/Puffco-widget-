package com.zeus.peakwidget;
import android.graphics.*;import android.graphics.drawable.Drawable;
final class UiChevron extends Drawable {
 private final Paint paint=new Paint(3);private final boolean up,right;private final int color;
 UiChevron(int color,boolean up,boolean right){this.color=color;this.up=up;this.right=right;}
 @Override public void draw(Canvas canvas){Rect b=getBounds();int save=canvas.save();canvas.translate(b.left,b.top);canvas.scale(b.width()/24f,b.height()/24f);paint.setColor(color);paint.setStrokeWidth(1.8f);paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);Path p=new Path();if(right){p.moveTo(9,5);p.lineTo(16,12);p.lineTo(9,19);}else if(up){p.moveTo(5,15);p.lineTo(12,8);p.lineTo(19,15);}else{p.moveTo(5,9);p.lineTo(12,16);p.lineTo(19,9);}canvas.drawPath(p,paint);canvas.restoreToCount(save);}
 @Override public void setAlpha(int a){paint.setAlpha(a);}@Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
