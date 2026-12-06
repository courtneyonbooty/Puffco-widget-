package com.zeus.peakwidget;
import android.graphics.*;import android.graphics.drawable.Drawable;import android.content.res.ColorStateList;
/** Small native navigation symbols; no bitmap assets or font-dependent emoji. */
final class TabGlyph extends Drawable {
 private final int tab;private final Paint paint=new Paint(3);private ColorStateList tint;private int opacity=255;
 TabGlyph(int tab){this.tab=tab;}
 public void draw(Canvas canvas){int save=canvas.save();canvas.translate(getBounds().left,getBounds().top);canvas.scale(getBounds().width()/24f,getBounds().height()/24f);int color=tint==null?Color.WHITE:tint.getColorForState(getState(),tint.getDefaultColor());paint.setColor(color);paint.setAlpha(Color.alpha(color)*opacity/255);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.7f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);Path p=new Path();
 if(tab==0){p.moveTo(3,11);p.lineTo(12,3);p.lineTo(21,11);p.moveTo(6,10);p.lineTo(6,21);p.lineTo(10,21);p.lineTo(10,15);p.lineTo(14,15);p.lineTo(14,21);p.lineTo(18,21);p.lineTo(18,10);}
 else if(tab==1){p.moveTo(2,17);p.cubicTo(6,17,5,6,9,6);p.cubicTo(13,6,12,17,16,17);p.cubicTo(19,17,19,8,22,8);}
 else if(tab==2){for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;float r=i%2==0?10:4.5f;float x=12+(float)Math.cos(a)*r,y=12+(float)Math.sin(a)*r;if(i==0)p.moveTo(x,y);else p.lineTo(x,y);}p.close();}
 else if(tab==3){for(int i=0;i<3;i++){float x=4+i*7;p.moveTo(x,21);p.lineTo(x,15-i*6);p.lineTo(x+3,15-i*6);p.lineTo(x+3,21);}}
 else {canvas.drawCircle(12,12,7,paint);canvas.drawCircle(12,12,2.5f,paint);for(int i=0;i<8;i++){double a=i*Math.PI/4;canvas.drawLine(12+(float)Math.cos(a)*7,12+(float)Math.sin(a)*7,12+(float)Math.cos(a)*10,12+(float)Math.sin(a)*10,paint);}}
 canvas.drawPath(p,paint);canvas.restoreToCount(save);}
 @Override public void setTintList(ColorStateList colors){tint=colors;invalidateSelf();}
 @Override public void setTint(int color){setTintList(ColorStateList.valueOf(color));}
 @Override public boolean isStateful(){return tint!=null&&tint.isStateful();}
 @Override protected boolean onStateChange(int[] state){invalidateSelf();return tint!=null;}
 public void setAlpha(int alpha){opacity=alpha;invalidateSelf();}public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
