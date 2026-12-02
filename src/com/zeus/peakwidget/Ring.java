package com.zeus.peakwidget;
import android.graphics.*;
final class Ring {
 static Bitmap bitmap(Store.Snapshot s,boolean f,int width,boolean light){
  ThemeSpec.Palette t=light?ThemeSpec.LIGHT:ThemeSpec.DARK;Bitmap b=Bitmap.createBitmap(width,width/2,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(width/400f,width/400f);Paint p=new Paint(3);boolean live=s.fresh();Store.Profile profile=s.current();
  p.setTypeface(Typeface.create("sans-serif-condensed",0));p.setColor(t.ink);p.setTextSize(82);c.drawText(live?Store.formatTemp(s.temp,f):"—",0,94,p);
  p.setTypeface(Typeface.create("sans-serif",0));p.setTextSize(16);p.setColor(t.secondary);p.setTextAlign(Paint.Align.RIGHT);c.drawText("Target",400,48,p);p.setColor(t.ink);p.setTextSize(25);c.drawText(profile.valid?Store.formatTemp(profile.temp,f):"—",400,80,p);
  p.setTextAlign(Paint.Align.LEFT);p.setTextSize(19);c.drawText(live?Protocol.stateName(s.state):"Not connected",0,140,p);p.setTextAlign(Paint.Align.RIGHT);p.setTypeface(Typeface.MONOSPACE);String time="—";if(live&&s.state==7&&Float.isFinite(s.elapsed))time=Protocol.clock(s.elapsed);else if(live&&Protocol.active(s.state)&&Float.isFinite(s.elapsed)&&Float.isFinite(s.total))time=Protocol.clock(Math.max(0,s.total-s.elapsed));else if(live&&profile.valid)time=Protocol.clock(profile.duration);c.drawText(time,400,140,p);
  p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(5);p.setColor(t.line);c.drawLine(3,180,397,180,p);float ratio=0;if(live&&s.state==7&&profile.valid&&Float.isFinite(s.temp))ratio=s.temp/profile.temp;else if(live&&Protocol.active(s.state)&&s.total>0&&Float.isFinite(s.elapsed))ratio=(s.total-s.elapsed)/s.total;if(ratio>0){p.setColor(t.ink);c.drawLine(3,180,3+394*Math.max(0,Math.min(1,ratio)),180,p);}return b;
 }
 private Ring(){}
}
