package com.zeus.peakwidget;
import android.graphics.*;import android.graphics.drawable.Drawable;
/** Small functional icons for native action rows. */
final class ActionGlyph extends Drawable {
 final Paint p=new Paint(3);final int kind,color;
 ActionGlyph(int kind,int color){this.kind=kind;this.color=color;}
 static int kind(String text){String s=text.toLowerCase(java.util.Locale.ROOT);return s.contains("delete")||s.contains("remove")?2:s.contains("rename")||s.startsWith("edit")?1:s.contains("share")||s.contains("export")?0:-1;}
 @Override public void draw(Canvas c){Rect b=getBounds();int save=c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/24f);p.setColor(color);p.setStrokeWidth(1.7f);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);if(kind==0){c.drawCircle(5,12,3,p);c.drawCircle(18,5,3,p);c.drawCircle(18,19,3,p);c.drawLine(8,10,15,6,p);c.drawLine(8,14,15,18,p);}else if(kind==1){Path path=new Path();path.moveTo(4,16);path.lineTo(16,4);path.lineTo(21,9);path.lineTo(9,21);path.lineTo(3,22);path.close();c.drawPath(path,p);c.drawLine(13,7,18,12,p);}else if(kind==3){c.drawLine(6,6,18,18,p);c.drawLine(18,6,6,18,p);}else{c.drawLine(4,6,20,6,p);c.drawRect(9,3,15,6,p);Path path=new Path();path.moveTo(6,7);path.lineTo(7,21);path.lineTo(17,21);path.lineTo(18,7);c.drawPath(path,p);c.drawLine(10,10,10,17,p);c.drawLine(14,10,14,17,p);}c.restoreToCount(save);}
 @Override public void setAlpha(int a){p.setAlpha(a);}@Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}@Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
