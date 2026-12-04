package com.zeus.peakwidget;
import android.content.*;import android.graphics.Color;
final class Accent {
 static final class Resolved {int[] colors;String source,mode;int speed=50,brightness=80;Resolved(int[] c,String s,String m){colors=c;source=s;mode=m;}}
 static Resolved resolve(Context c,Store.Snapshot s){String choice=Store.prefs(c).getString("accent_source","device");if(choice.equals("white"))return new Resolved(new int[]{Ui.light(c)?0xff292929:0xfff3f3f0},"Classic White","Solid");if(choice.equals("theme")){int index=ThemeLibrary.index(c);return new Resolved(index>=0?new int[]{ThemeLibrary.ACCENT[index],ThemeLibrary.ALT[index],ThemeLibrary.HOT[index]}:new int[]{ThemeLibrary.accent(c)},"Match app theme","Drift");}if(choice.equals("device")&&s.curveActive&&Store.prefs(c).getBoolean("thermal_device_experimental",false)&&s.thermalFrame!=null&&s.thermalFrame.visibleAt(android.os.SystemClock.elapsedRealtime()))return new Resolved(new int[]{s.thermalFrame.colorAt(android.os.SystemClock.elapsedRealtime())},"Curve LED colour","Solid");if((choice.equals("device")||choice.equals("profile"))&&s.connected&&Protocol.active(s.state)){int rgb=s.activeLightSlot==s.selected?s.activeColor:0;String metadata=s.activeLighting;if(rgb==0)return new Resolved(new int[]{Ui.colors(c).ink},"Active device palette unavailable","Solid");return new Resolved(new int[]{rgb},"Device heat-profile colour",mode(metadata));}if(choice.equals("experience")){Experience e=Experience.selected(c);Resolved r=new Resolved(e.colors,"App Experience (approximation)",e.mode);r.speed=e.speed;r.brightness=e.brightness;return r;}if(choice.equals("custom")){int color=Store.prefs(c).getInt("accent_custom",0xff4ba7ca);return new Resolved(new int[]{color},"Manual colour","Solid");}
  int rgb=choice.equals("profile")?s.current().color:s.lanternColor!=0&&android.os.SystemClock.elapsedRealtime()<s.lanternUntil?s.lanternColor:s.current().color;
  String source=s.fresh()?"Device-confirmed colour":"Cached device colour";
  if(rgb==0){rgb=Store.prefs(c).getInt("palette_"+Store.prefs(c).getString("address",""),0);source="Cached device colour";}
  if(rgb==0)return new Resolved(new int[]{Ui.colors(c).ink},"Neutral fallback","Solid");String metadata=s.lanternColor==rgb?s.lighting:s.current().lighting;return new Resolved(new int[]{rgb},source,mode(metadata));
 }
 private static String mode(String metadata){return metadata.contains("Breathing")?"Breathing":metadata.contains("circling")||metadata.contains("Circling")||metadata.contains("Rising")?"Wave":"Solid";}
 static int visible(int color,boolean light){return ColorMath.readable(color,light?0xfff4f3ef:0xff151515);}
 static int mix(int a,int b,float f){f=Math.max(0,Math.min(1,f));return Color.rgb((int)(Color.red(a)+(Color.red(b)-Color.red(a))*f),(int)(Color.green(a)+(Color.green(b)-Color.green(a))*f),(int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*f));}
 static int sample(int[] colors,float position){if(colors.length==1)return colors[0];float p=((position%1)+1)%1*colors.length;int i=(int)p;return mix(colors[i],colors[(i+1)%colors.length],p-i);}
 private Accent(){}
}
