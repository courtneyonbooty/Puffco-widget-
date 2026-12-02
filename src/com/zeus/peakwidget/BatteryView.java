package com.zeus.peakwidget;
import android.content.Context;import android.graphics.*;import android.view.View;
final class BatteryView extends View {
 private final Paint p=new Paint(3);private int level=-1,charging=-1;
 BatteryView(Context c){super(c);}
 void update(Store.Snapshot s){level=s.fresh()?s.battery:-1;charging=s.fresh()?s.charging:-1;setContentDescription(level<0?"Device battery unknown":"Device battery "+level+" percent"+(charging==1?", charging":""));invalidate();}
 static Bitmap bitmap(Context c,Store.Snapshot s){BatteryView view=new BatteryView(c);view.update(s);int w=Ui.dp(c,88),h=Ui.dp(c,28);view.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));view.layout(0,0,w,h);Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);view.draw(new Canvas(image));return image;}
 @Override protected void onDraw(Canvas c){ThemeSpec.Palette ui=Ui.colors(getContext());float d=getResources().getDisplayMetrics().density;c.save();c.scale(d,d);p.setColor(ui.ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f);c.drawRoundRect(1,8,24,20,2,2,p);p.setStyle(Paint.Style.FILL);c.drawRect(25,11,27,17,p);if(level>=0)c.drawRect(3,10,3+19*level/100f,18,p);p.setTextSize(12);p.setTypeface(Typeface.create("sans-serif-medium",0));c.drawText(level<0?"—":level+"%"+(charging==1?" +":""),32,18,p);c.restore();}
}
