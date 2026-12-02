package com.zeus.peakwidget;
import android.content.Context;import android.graphics.*;
final class Ring {
 static Bitmap bitmap(Context context,Store.Snapshot s,int width){Bitmap image=Bitmap.createBitmap(width,width,Bitmap.Config.ARGB_8888);float progress=s.fresh()?ProgressModel.fraction(s.state,s.temp,s.initialTemp,s.current().temp,s.elapsed,s.total):0;SessionRing.draw(new Canvas(image),width,width,s,Accent.resolve(context,s),null,progress,0,false,new Paint(3),new RectF(),new Path(),context);return image;}
 private Ring(){}
}
