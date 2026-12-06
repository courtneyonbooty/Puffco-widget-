package com.zeus.peakwidget;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;

final class AppVisuals {
    static final Set<MotionBackground> backgrounds = Collections.newSetFromMap(new WeakHashMap());
    static final WeakHashMap<Activity, Boolean> resumed = new WeakHashMap<>();
    static final WeakHashMap<Activity, Integer> modals = new WeakHashMap<>();
    static final Set<View> previews = Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
    private static final AppMotionClock clock = new AppMotionClock();
    private static Context applicationContext;

    AppVisuals() {
    }

    static Activity activity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    static boolean reduced(Context context) {
        return Store.prefs(context).getBoolean("reduced_motion", false) || !ValueAnimator.areAnimatorsEnabled();
    }

    static boolean active(Context context) {
        Activity activity = activity(context);
        return activity != null && Boolean.TRUE.equals(resumed.get(activity)) && modals.getOrDefault(activity, 0).intValue() == 0 && ((PowerManager) context.getSystemService(PowerManager.class)).isInteractive();
    }

    static void modal(Activity activity, boolean z) {
        modals.put(activity, Integer.valueOf(Math.max(0, modals.getOrDefault(activity, 0).intValue() + (z ? 1 : -1))));
        refresh();
    }

    static void refresh() {
        if(applicationContext!=null) seconds(applicationContext);
        SessionScene.refresh();
        Iterator it = new ArrayList(backgrounds).iterator();
        while (it.hasNext()) {
            ((MotionBackground) it.next()).restart();
        }
        for(View preview:new ArrayList<View>(previews)) if(preview.isAttachedToWindow()) preview.invalidate();
    }

    static double seconds(Context context) {
        applicationContext=context.getApplicationContext();
        boolean running=false;
        for(Activity a:resumed.keySet()) if(Boolean.TRUE.equals(resumed.get(a))) {
            if(modals.getOrDefault(a,0)==0){running=true;break;}
            // The focused gallery is itself a modal. Its visible previews need
            // time even though active() correctly suspends the page behind it.
            for(View preview:previews) if(activity(preview.getContext())==a&&preview.isAttachedToWindow()&&preview.isShown()&&preview.hasWindowFocus()&&preview.getWindowVisibility()==View.VISIBLE&&preview.getGlobalVisibleRect(new Rect())){running=true;break;}
            if(running)break;
        }
        running=running&&!reduced(context)&&((PowerManager)context.getSystemService(PowerManager.class)).isInteractive();
        return clock.update(SystemClock.uptimeMillis(),running,Store.prefs(context).getInt("motion_speed",1));
    }

    static boolean motion(Context context) {
        int preset=Store.prefs(context).getInt("motion_preset",-1);
        return preset>=0&&preset<MotionSpec.NAMES.length&&Store.prefs(context).getBoolean("motion_enabled",false);
    }
    static int visiblePreviews(){int count=0;Rect bounds=new Rect();for(View preview:previews)if(preview.isAttachedToWindow()&&preview.isShown()&&preview.hasWindowFocus()&&preview.getGlobalVisibleRect(bounds))count++;return Math.max(1,count);}

    static int surface(Context context,int color) {
        if(!motion(context)||color!=Ui.colors(context).well||Ui.light(context))return color;
        int rgb=ThemeLibrary.index(context)<0?0x22232a:color&0xffffff;
        return 0xf2000000|rgb;
    }

    static final class MotionBackground extends Drawable {
        final Context c;
        final int color;
        final boolean edge;
        VividMotionPainter painter;
        double heldTime=4;
        volatile long frameCallbacks;
        final Paint fill = new Paint(3);
        final Path clip = new Path();
        final RectF rect = new RectF();
        final Runnable next = new Runnable() {
            @Override
            public final void run() {
                if(!MotionBackground.this.animating()){MotionBackground.this.stop();return;}
                MotionBackground.this.frameCallbacks++;
                MotionBackground.this.invalidateSelf();
                MotionBackground.this.scheduleSelf(this,SystemClock.uptimeMillis()+MotionBackground.this.frameDelay());
            }
        };

        MotionBackground(Context context, int i, boolean z) {
            this.c = context;
            this.color = i;
            this.edge = z;
        }

        @Override
        public void draw(Canvas canvas) {
            unscheduleSelf(this.next);
            int iSave = canvas.save();
            if (this.edge) {
                this.rect.set(getBounds());
                this.clip.reset();
                this.clip.addRoundRect(this.rect, Ui.dp(this.c, 8.0f), Ui.dp(this.c, 8.0f), Path.Direction.CW);
                canvas.clipPath(this.clip);
            }
            this.fill.setStyle(Paint.Style.FILL);
            this.fill.setColor(AppVisuals.surface(this.c,this.color));
            canvas.drawRect(getBounds(), this.fill);
            SharedPreferences sharedPreferencesPrefs = Store.prefs(this.c);
            int i = sharedPreferencesPrefs.getInt("motion_preset", -1);
            if (i < 0 || i >= MotionSpec.NAMES.length || !sharedPreferencesPrefs.getBoolean("motion_enabled", false)) {
                canvas.restoreToCount(iSave);
                return;
            }
            boolean z = !edge && AppVisuals.active(this.c) && !AppVisuals.reduced(this.c) && visible();
            if(!edge&&!AppVisuals.reduced(c)&&(z||painter==null))heldTime=AppVisuals.seconds(c);
            double time = AppVisuals.reduced(this.c) ? 4 : heldTime;
            int iSave2 = canvas.save();
            canvas.translate(getBounds().left, getBounds().top);
            if(!edge){
                if(painter==null)painter=new VividMotionPainter();
                painter.drawLive(canvas,getBounds().width(),getBounds().height(),i,time,MotionSpec.amount(sharedPreferencesPrefs.getInt("motion_amount",0)),Ui.light(c));
            }else{
                fill.setColor((VividMotionPainter.ACCENTS[i]&0xffffff)|0x77000000);
                fill.setStyle(Paint.Style.STROKE);fill.setStrokeWidth(Ui.dp(c,1));
                rect.set(1,1,getBounds().width()-1,getBounds().height()-1);canvas.drawRoundRect(rect,Ui.dp(c,8),Ui.dp(c,8),fill);fill.setStyle(Paint.Style.FILL);
            }
            canvas.restoreToCount(iSave2);
            canvas.restoreToCount(iSave);
            unscheduleSelf(this.next);
            if (z) {
                scheduleSelf(this.next, SystemClock.uptimeMillis() + frameDelay());
            }
        }

        @Override
        public int getOpacity() {
            return -3;
        }

        @Override
        public void setAlpha(int i) {
            this.fill.setAlpha(i);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            this.fill.setColorFilter(colorFilter);
        }

        void stop() {
            unscheduleSelf(this.next);
        }

        boolean animating(){return !edge&&AppVisuals.motion(c)&&AppVisuals.active(c)&&!AppVisuals.reduced(c)&&visible();}
        long frameDelay(){return painter==null?33:painter.nextFrameDelay();}
        void restart(){stop();invalidateSelf();if(animating())scheduleSelf(next,SystemClock.uptimeMillis()+frameDelay());}

        boolean visible() {
            Object callback = getCallback();
            for (int i = 0; i < 8 && (callback instanceof Drawable); i++) {
                callback = ((Drawable) callback).getCallback();
            }
            return (callback instanceof View) && ((View) callback).isShown() && ((View)callback).getWindowVisibility()==View.VISIBLE && ((View)callback).hasWindowFocus();
        }
    }

    static MotionBackground background(Context context, int i, boolean z) {
        applicationContext=context.getApplicationContext();
        MotionBackground motionBackground = new MotionBackground(context, i, z);
        backgrounds.add(motionBackground);
        return motionBackground;
    }

    static class Column extends LinearLayout {
        Column(Context context) {
            super(context);
        }

        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); SessionScene.attach(this); }
        @Override protected void onDetachedFromWindow() { SessionScene.detach(this); super.onDetachedFromWindow(); }
        @Override protected void dispatchDraw(Canvas canvas) { SessionScene.paint(this,canvas); super.dispatchDraw(canvas); }
        @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(getBackground() instanceof MotionBackground){MotionBackground background=(MotionBackground)getBackground();if(focused)background.restart();else background.stop();}}
        @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(getBackground() instanceof MotionBackground){MotionBackground background=(MotionBackground)getBackground();if(visibility==VISIBLE)background.restart();else background.stop();}}

        @Override
        public void setBackgroundColor(int i) {
            if (i == 0) {
                super.setBackgroundColor(i);
            } else {
                setBackground(AppVisuals.background(getContext(), i, false));
            }
        }
    }
}
