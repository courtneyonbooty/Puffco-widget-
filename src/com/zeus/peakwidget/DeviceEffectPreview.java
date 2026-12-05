package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** A labelled local colour/intensity preview, driven by the same timeline as device patches. */
final class DeviceEffectPreview extends View {
    private final Paint paint=new Paint(3);
    private final RectF shape=new RectF();
    private int mode=1,color=0xffb347;
    DeviceEffectPreview(Context c){super(c);setContentDescription("Local device-lighting preview");}
    void select(int mode,int color){this.mode=mode;this.color=color;invalidate();}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);long t=SystemClock.elapsedRealtime();boolean reduced=AppVisuals.reduced(getContext());
        DeviceEffects.Frame frame=DeviceEffects.custom(mode)?DeviceEffects.frame(mode,reduced?1800:t,color,MusicCaptureService.level()):new DeviceEffects.Frame(color,mode==5&&!reduced?.6+.35*Math.sin(t/1000d):1);
        ThemeSpec.Palette ui=Ui.colors(getContext());paint.setColor(ui.well);shape.set(0,0,getWidth(),getHeight());canvas.drawRoundRect(shape,Ui.dp(getContext(),14),Ui.dp(getContext(),14),paint);
        float x=getWidth()/2f,y=getHeight()*.42f,r=Math.min(getWidth(),getHeight())*.24f;
        paint.setColor(0xff000000|frame.rgb);paint.setAlpha((int)(35+180*frame.intensity));canvas.drawCircle(x,y,r*1.5f,paint);paint.setAlpha(255);canvas.drawCircle(x,y,r,paint);
        paint.setColor(ui.ink);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(Ui.dp(getContext(),12));canvas.drawText(mode==DeviceEffects.MUSIC?(MusicCaptureService.capturing()?"Phone playback level":"Music preview · allow playback capture") : "Local preview · "+DeviceEffects.name(mode),x,getHeight()-Ui.dp(getContext(),12),paint);
        if(!reduced&&AppVisuals.active(getContext())&&isShown()&&hasWindowFocus())postInvalidateDelayed(50);
    }
}
