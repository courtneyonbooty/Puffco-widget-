package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** Local illustration only: selecting this view sends no device command. */
final class DeviceEffectPreview extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF shape=new RectF();
    private final DeviceLightModel model=new DeviceLightModel();
    private int mode=1,color=0xffb347,cap=128;
    private long began=SystemClock.elapsedRealtime();
    DeviceEffectPreview(Context c){super(c);setContentDescription("Peak Pro lighting model, local preview");}
    void select(int mode,int color){if(this.mode!=mode)began=SystemClock.elapsedRealtime();this.mode=mode;this.color=color;setContentDescription("Peak Pro local preview: "+DeviceEffects.name(mode));invalidate();}
    void brightness(int value){cap=Math.max(0,Math.min(255,value));invalidate();}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);boolean reduced=AppVisuals.reduced(getContext());double speed=new double[]{.6,1,1.5}[Math.max(0,Math.min(2,Store.prefs(getContext()).getInt("device_party_speed",1)))];
        long time=reduced?1800:(long)((SystemClock.elapsedRealtime()-began)*(DeviceEffects.custom(mode)||mode==101?speed:1));
        ThemeSpec.Palette ui=Ui.colors(getContext());paint.setColor(ui.well);shape.set(0,0,getWidth(),getHeight());canvas.drawRoundRect(shape,Ui.dp(getContext(),14),Ui.dp(getContext(),14),paint);
        float footer=Ui.dp(getContext(),36);model.draw(canvas,getWidth(),getHeight()-footer,mode,color,time,MusicCaptureService.level(),cap);
        paint.setColor(ui.ink);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(Ui.dp(getContext(),12));canvas.drawText("Peak Pro · "+DeviceEffects.name(mode),getWidth()/2f,getHeight()-Ui.dp(getContext(),20),paint);
        paint.setColor(ui.secondary);paint.setTextSize(Ui.dp(getContext(),10));canvas.drawText(mode==DeviceEffects.MUSIC&&!MusicCaptureService.capturing()?"Local preview · allow playback capture for music":"Local preview",getWidth()/2f,getHeight()-Ui.dp(getContext(),6),paint);
        if(!reduced&&mode!=1&&AppVisuals.active(getContext())&&isShown()&&hasWindowFocus())postInvalidateDelayed(33);
    }
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)invalidate();}
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)invalidate();}
}
