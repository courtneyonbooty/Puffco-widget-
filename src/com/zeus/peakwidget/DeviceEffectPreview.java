package com.zeus.peakwidget;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** Local-only preview. Artwork/appearance and emitted light have separate state. */
final class DeviceEffectPreview extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF shape=new RectF();
    private final Rect visible=new Rect();
    private final DeviceLightModel model;
    private int mode=1,color=0xffb347,cap=128,speed=1;
    private long began=SystemClock.elapsedRealtime();
    private String edition,identity="";
    private boolean connected,forcedStealth,localStealth;
    long renderedFrames;
    DeviceEffectPreview(Context c){super(c);model=new DeviceLightModel(c);edition=DeviceAppearance.previewDefault(c);setContentDescription(DeviceAppearancePolicy.label(edition)+" illustration, local preview");}
    void select(int mode,int color){if(this.mode!=mode)began=SystemClock.elapsedRealtime();this.mode=mode;this.color=color;invalidate();}
    void speed(int value){speed=Math.max(0,Math.min(2,value));invalidate();}
    void brightness(int value){cap=Math.max(0,Math.min(255,value));invalidate();}
    void localEdition(String value){if(!DeviceAppearancePolicy.valid(value))return;edition=value;invalidate();}
    void stealth(boolean on){localStealth=on;invalidate();}
    void sync(Store.Snapshot snapshot){String key=DeviceAppearancePolicy.key(snapshot.connected,snapshot.deviceAddress);if(snapshot.connected){String selected=DeviceAppearance.previewEdition(getContext(),snapshot);if(!connected||!identity.equals(key)||!edition.equals(selected))edition=selected;identity=key;}else if(connected){identity="";}connected=snapshot.connected;forcedStealth=connected&&(snapshot.stealthRequested||snapshot.stealth==1);setContentDescription(DeviceAppearancePolicy.label(edition)+", "+DeviceEffects.name(mode)+", local preview"+(localStealth||forcedStealth?", Stealth on":""));invalidate();}
    boolean animating(){return mode!=1&&!localStealth&&!forcedStealth&&!AppVisuals.reduced(getContext())&&AppVisuals.active(getContext())&&isShown()&&hasWindowFocus()&&getWindowVisibility()==VISIBLE&&getGlobalVisibleRect(visible);}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);renderedFrames++;boolean reduced=AppVisuals.reduced(getContext());long time=reduced?1800:SystemClock.elapsedRealtime()-began;ThemeSpec.Palette theme=Ui.colors(getContext());paint.setColor(theme.well);shape.set(0,0,getWidth(),getHeight());canvas.drawRoundRect(shape,Ui.dp(getContext(),14),Ui.dp(getContext(),14),paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Ui.dp(getContext(),1));paint.setColor(theme.line);canvas.drawRoundRect(shape,Ui.dp(getContext(),14),Ui.dp(getContext(),14),paint);paint.setStyle(Paint.Style.FILL);float footer=Ui.dp(getContext(),45);model.draw(canvas,getWidth(),getHeight()-footer,edition,mode,color,time,MusicCaptureService.level(),speed,cap,localStealth||forcedStealth);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(Ui.dp(getContext(),12));paint.setColor(theme.ink);canvas.drawText(DeviceAppearancePolicy.label(edition)+" · "+DeviceEffects.name(mode),getWidth()/2f,getHeight()-Ui.dp(getContext(),27),paint);paint.setTextSize(Ui.dp(getContext(),11));paint.setColor(theme.secondary);canvas.drawText(localStealth||forcedStealth?"Stealth · emitted light off":connected?"Local preview · appearance illustration":"Local preview · no device connected",getWidth()/2f,getHeight()-Ui.dp(getContext(),10),paint);if(animating())postInvalidateDelayed(33);}
    private final android.view.ViewTreeObserver.OnScrollChangedListener viewportChanged=()->{if(isShown()&&getGlobalVisibleRect(visible))invalidate();};
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();getViewTreeObserver().addOnScrollChangedListener(viewportChanged);invalidate();}
    @Override protected void onDetachedFromWindow(){if(getViewTreeObserver().isAlive())getViewTreeObserver().removeOnScrollChangedListener(viewportChanged);super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)invalidate();}
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)invalidate();}
}
