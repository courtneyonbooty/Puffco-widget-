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
        SessionScene.refresh();
        Iterator it = new ArrayList(backgrounds).iterator();
        while (it.hasNext()) {
            ((MotionBackground) it.next()).invalidateSelf();
        }
    }

    static final class MotionBackground extends Drawable {
        final Context c;
        final int color;
        final boolean edge;
        final MotionPainter painter = new MotionPainter();
        final Paint fill = new Paint(3);
        final Path clip = new Path();
        final RectF rect = new RectF();
        final Runnable next = new Runnable() {
            @Override
            public final void run() {
                MotionBackground.this.invalidateSelf();
            }
        };

        MotionBackground(Context context, int i, boolean z) {
            this.c = context;
            this.color = i;
            this.edge = z;
        }

        @Override
        public void draw(Canvas canvas) {
            int iSave = canvas.save();
            if (this.edge) {
                this.rect.set(getBounds());
                this.clip.reset();
                this.clip.addRoundRect(this.rect, Ui.dp(this.c, 8.0f), Ui.dp(this.c, 8.0f), Path.Direction.CW);
                canvas.clipPath(this.clip);
            }
            this.fill.setColor(this.color);
            canvas.drawRect(getBounds(), this.fill);
            SharedPreferences sharedPreferencesPrefs = Store.prefs(this.c);
            int i = sharedPreferencesPrefs.getInt("motion_preset", -1);
            if (i < 0 || !sharedPreferencesPrefs.getBoolean("motion_enabled", false)) {
                canvas.restoreToCount(iSave);
                return;
            }
            ThemeSpec.Palette paletteColors = Ui.colors(this.c);
            int iIndex = ThemeLibrary.index(this.c);
            this.painter.palette(ThemeLibrary.accent(this.c), iIndex < 0 ? paletteColors.secondary : ThemeLibrary.ALT[iIndex], iIndex < 0 ? paletteColors.ink : ThemeLibrary.HOT[iIndex]);
            boolean z = AppVisuals.active(this.c) && !AppVisuals.reduced(this.c) && visible();
            float fPhase = AppVisuals.reduced(this.c) ? 0.25f : MotionSpec.phase(SystemClock.uptimeMillis(), i, sharedPreferencesPrefs.getInt("motion_speed", 1));
            int iSave2 = canvas.save();
            canvas.translate(getBounds().left, getBounds().top);
            this.painter.draw(canvas, getBounds().width(), getBounds().height(), i, fPhase, MotionSpec.amount(sharedPreferencesPrefs.getInt("motion_amount", 0)) * (this.edge ? 0.65f : 1.0f));
            canvas.restoreToCount(iSave2);
            canvas.restoreToCount(iSave);
            unscheduleSelf(this.next);
            if (z) {
                scheduleSelf(this.next, SystemClock.uptimeMillis() + 33);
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

        boolean visible() {
            Object callback = getCallback();
            for (int i = 0; i < 8 && (callback instanceof Drawable); i++) {
                callback = ((Drawable) callback).getCallback();
            }
            return (callback instanceof View) && ((View) callback).isShown();
        }
    }

    static MotionBackground background(Context context, int i, boolean z) {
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
