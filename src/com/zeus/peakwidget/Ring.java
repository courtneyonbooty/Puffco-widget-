package com.zeus.peakwidget;
import android.graphics.*;
import java.util.Locale;
final class Ring {
 static Bitmap bitmap(Store.Snapshot s,boolean fahrenheit,int size){
  Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(size/400f,size/400f);
  Paint p=new Paint(3);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(12);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(Color.rgb(56,45,70));RectF r=new RectF(44,24,356,336);c.drawArc(r,0,360,false,p);
  boolean live=s.fresh();float progress=0;Store.Profile prof=s.current();
  if(live&&s.state==7&&prof.valid&&Float.isFinite(s.temp))progress=Math.max(0,Math.min(1,s.temp/prof.temp));
  else if(live&&s.state==8&&Float.isFinite(s.total)&&s.total>0&&Float.isFinite(s.elapsed))progress=Math.max(0,Math.min(1,(s.total-s.elapsed)/s.total));
  else if(live&&Protocol.active(s.state))progress=0.05f;
  if(progress>0){p.setShader(new LinearGradient(44,336,356,24,new int[]{0xffffad71,0xffd484ff,0xffa35cf5},null,Shader.TileMode.CLAMP));c.drawArc(r,-90,progress*360,false,p);p.setShader(null);}
  p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setColor(0xffcc9bff);p.setTextSize(18);
  c.drawText(live?Protocol.stateName(s.state).toUpperCase(Locale.UK):"DISCONNECTED",200,119,p);
  p.setColor(0xfffaf5ff);p.setTextSize(62);c.drawText(live?Store.formatTemp(s.temp,fahrenheit):"—",200,192,p);
  p.setTextSize(18);p.setColor(0xffc3b7cc);c.drawText(prof.valid?"Target "+Store.formatTemp(prof.temp,fahrenheit):"Connect to read profiles",200,229,p);
  p.setTextSize(19);
  String timer="";
  if(live&&s.state==7)timer=Float.isFinite(s.elapsed)?"Heat-up • "+Protocol.clock(s.elapsed):"Heating to target";
  else if(live&&Protocol.active(s.state))timer=Float.isFinite(s.elapsed)&&Float.isFinite(s.total)?Protocol.clock(Math.max(0,s.total-s.elapsed))+" remaining":"Timer unavailable";
  else if(live)timer="Ready to select a profile";
  else timer="Open app to connect";
  c.drawText(timer,200,379,p);return b;
 }
}
