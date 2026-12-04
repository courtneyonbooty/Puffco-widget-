package com.zeus.peakwidget;
import android.content.Context;import android.graphics.*;import android.os.SystemClock;
/** Small connection-status shapes remain distinct without colour or motion. */
final class ConnectionGlyph {
 static Bitmap bitmap(Context c,Store.Snapshot s){
  int size=Ui.dp(c,18);Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);Canvas v=new Canvas(b);v.scale(size/24f,size/24f);
  Paint p=new Paint(3);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
  int kind=ConnectionIndicator.state(s.connected,s.readable(),s.busy,s.status,s.state);boolean off=kind==ConnectionIndicator.DISCONNECTED,waiting=kind==ConnectionIndicator.CONNECTING,retry=waiting&&s.status.startsWith("Reconnecting");
  p.setColor(off?Ui.colors(c).muted:Ui.colors(c).ink);
  v.save();if(waiting){v.scale(.66f,.66f,12,12);}
  Path rune=new Path();rune.moveTo(10,3);rune.lineTo(17,8);rune.lineTo(5,17);rune.moveTo(10,3);rune.lineTo(10,21);rune.lineTo(17,16);rune.lineTo(5,7);v.drawPath(rune,p);v.restore();
  if(waiting){boolean reduced=Store.prefs(c).getBoolean("reduced_motion",false);float angle=reduced?-90:(SystemClock.elapsedRealtime()%1600)*360f/1600;v.save();v.rotate(angle,12,12);v.drawArc(2,2,22,22,0,retry?120:255,false,p);if(retry){v.drawArc(2,2,22,22,180,120,false,p);v.drawLine(7,21,10,21,p);v.drawLine(7,21,8,18,p);v.drawLine(17,3,14,3,p);v.drawLine(17,3,16,6,p);}v.restore();}
  else if(off){p.setColor(Ui.colors(c).surface);p.setStrokeWidth(4);v.drawLine(3,3,21,21,p);p.setColor(Ui.colors(c).muted);p.setStrokeWidth(1.6f);v.drawLine(3,3,21,21,p);}
  else{p.setStyle(Paint.Style.FILL);p.setColor(Ui.colors(c).surface);v.drawCircle(18,18,5.6f,p);p.setStyle(Paint.Style.STROKE);p.setColor(Ui.colors(c).ink);v.drawCircle(18,18,4.5f,p);if(kind==ConnectionIndicator.STALE){v.drawLine(18,15.5f,18,18,p);v.drawPoint(18,20,p);}else{v.drawLine(15.8f,18,17.4f,19.5f,p);v.drawLine(17.4f,19.5f,20.5f,16.2f,p);}}
  return b;
 }
}
