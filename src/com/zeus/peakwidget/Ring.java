package com.zeus.peakwidget;
import android.content.Context;import android.graphics.*;
final class Ring {
 private static final ColourFade[] fades={new ColourFade(),new ColourFade(),new ColourFade(),new ColourFade(),new ColourFade()};
 static Bitmap palette(Context c,Store.Snapshot s){int width=240;Bitmap b=Bitmap.createBitmap(width,3,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(b);Paint p=new Paint();int[] colors=Accent.resolve(c,s).colors;for(int x=0;x<width;x++){p.setColor(ColorMath.readable(Accent.sample(colors,x/(float)width),Ui.colors(c).surface));canvas.drawRect(x,0,x+1,3,p);}return b;}
 static Bitmap bitmap(Context c,Store.Snapshot s,int width){return bitmap(c,s,width,s.temp,s.readable()?ProgressModel.fraction(s.state,s.temp,s.initialTemp,s.current().temp,s.elapsed,s.total):0);}
 static Bitmap bitmap(Context c,Store.Snapshot s,int width,float temperature,float progress){return bitmap(c,s,width,temperature,progress,false);}
 static Bitmap bitmap(Context c,Store.Snapshot s,int width,float temperature,float progress,boolean compact){
  return bitmap(c,s,width,temperature,progress,compact,false);
 }
 static Bitmap bitmap(Context c,Store.Snapshot s,int width,float temperature,float progress,boolean compact,boolean vertical){
  Bitmap b=Bitmap.createBitmap(width,width,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(b);Paint p=new Paint(3);ThemeSpec.Palette ui=Ui.colors(c);float center=width/2f,radius=width*.43f;RectF oval=new RectF(center-radius,center-radius,center+radius,center+radius);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width*.005f);p.setColor(ui.line);p.setAlpha(140);canvas.drawOval(oval,p);Accent.Resolved chosen=Accent.resolve(c,s);int[] palette=chosen.colors,colors=new int[palette.length+1];for(int i=0;i<palette.length;i++){fades[i].target(palette[i],android.os.SystemClock.elapsedRealtime(),750);colors[i]=ColorMath.readable(fades[i].at(android.os.SystemClock.elapsedRealtime()),ui.surface);}colors[colors.length-1]=colors[0];SweepGradient gradient=new SweepGradient(center,center,colors,null);Matrix rotation=new Matrix();float phase=Store.prefs(c).getBoolean("reduced_motion",false)||chosen.mode.equals("Solid")?0:(android.os.SystemClock.elapsedRealtime()%12000)/12000f*360;rotation.setRotate(-90+phase,center,center);gradient.setLocalMatrix(rotation);p.setShader(gradient);p.setAlpha((int)((chosen.mode.equals("Breathing")?.62+.28*Math.sin(android.os.SystemClock.elapsedRealtime()/700d):.80)*chosen.brightness/100d*255));p.setStrokeWidth(width*(vertical?.016f:.010f));canvas.drawOval(oval,p);if(s.readable()&&Protocol.active(s.state)&&progress>0){p.setAlpha(255);p.setStrokeWidth(width*(vertical?.035f:.007f));p.setStrokeCap(Paint.Cap.ROUND);canvas.drawArc(oval,-90,ProgressModel.clamp(progress)*360,false,p);p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(ui.ink);double angle=Math.toRadians(-90+ProgressModel.clamp(progress)*360);canvas.drawCircle(center+(float)Math.cos(angle)*radius,center+(float)Math.sin(angle)*radius,width*(vertical?.027f:.009f),p);}p.setShader(null);p.setStyle(Paint.Style.FILL);p.setAlpha(255);p.setTextAlign(Paint.Align.CENTER);
  boolean live=s.readable();
  p.setColor(SessionPresentation.temperatureInk(ui,live,s.state));
  p.setTypeface(Typeface.create("sans-serif-condensed",0));
  String text=live?Store.formatTemp(temperature,Store.fahrenheit(c)):"—";
  p.setTextSize(width*(compact?.27f:.20f));
  if(vertical && p.measureText(text)>width*.76f)p.setTextSize(p.getTextSize()*width*.76f/p.measureText(text));
  Paint.FontMetrics font=p.getFontMetrics();
  canvas.drawText(text,center,center-(font.ascent+font.descent)/2,p);
  return b;
 }
 private Ring(){}
}
