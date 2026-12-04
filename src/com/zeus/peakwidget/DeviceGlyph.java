package com.zeus.peakwidget;
import android.content.Context;
import android.graphics.*;
import java.util.Locale;
/** Scalable, theme-aware device silhouettes; no guessed model while disconnected. */
final class DeviceGlyph {
 static Bitmap bitmap(Context c, Store.Snapshot s) {
  int size=Ui.dp(c,32); Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
  if(!DeviceLabel.identified(s.connected,s.device))return b;
  Canvas canvas=new Canvas(b); canvas.scale(size/48f,size/48f);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
  p.setColor(s.connected?Ui.colors(c).ink:Ui.colors(c).muted);canvas.drawCircle(24,24,22,p);
  String name=s.connected&&s.device!=null?s.device.toLowerCase(Locale.ROOT):"";
  Path path=new Path();
  if(name.contains("proxy")) {
   path.moveTo(28,23);path.lineTo(38,23);path.lineTo(38,33);path.cubicTo(38,41,27,41,27,33);path.lineTo(27,24);path.lineTo(28,23);
   path.moveTo(27,32);path.cubicTo(20,33,17,21,8,23);path.quadTo(6,24,8,25);path.cubicTo(17,25,19,38,30,38);
   path.moveTo(29,23);path.lineTo(29,20);path.lineTo(36,20);path.lineTo(36,23);
   path.moveTo(32,20);path.lineTo(32,17);path.lineTo(35,17);path.lineTo(35,20);
   path.moveTo(28,26);path.lineTo(37,26);
  } else if(name.contains("peak")) {
   path.moveTo(13,32);path.lineTo(21,8);path.lineTo(25,9);path.lineTo(28,28);
   path.moveTo(13,32);path.quadTo(23,27,35,28);path.lineTo(33,39);path.quadTo(24,41,13,39);path.close();
   path.moveTo(14,35);path.lineTo(34,30);
   path.moveTo(29,28);path.lineTo(29,23);path.lineTo(35,23);path.lineTo(35,28);
   path.moveTo(31,23);path.lineTo(31,20);path.lineTo(34,20);path.lineTo(34,23);
   canvas.drawCircle(28,35,1.6f,p);
  } else if(name.contains("pivot")) {
   path.addRoundRect(19,8,29,40,3,3,Path.Direction.CW);path.moveTo(20,15);path.lineTo(28,15);
  } else { return b; }
  canvas.drawPath(path,p);return b;
 }
}
