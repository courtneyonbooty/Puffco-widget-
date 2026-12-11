package com.zeus.peakwidget;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Shared foreground scene. Reads published telemetry; never starts services or writes device state. */
final class SessionScene {
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final SmokeModel smoke = new SmokeModel();
    private static final SessionVisualPolicy policy = new SessionVisualPolicy();
    private static final FullSmokeRenderer renderer = new FullSmokeRenderer();
    private static final Set<AppVisuals.Column> surfaces = Collections.newSetFromMap(new WeakHashMap<AppVisuals.Column,Boolean>());
    private static final WeakHashMap<Window, Activity> dialogs = new WeakHashMap<>();
    private static WeakReference<Activity> current = new WeakReference<>(null);
    private static LinearLayout previewBar;
    private static long previewBegan = -1, previewEnded = -1, lastSample;
    private static float previewEndingLevel, level;
    private static boolean awake, moving, reduced;
    private static int stopsSeen;
    private static final int[] location = new int[2];
    private static final RectF bounds = new RectF();
    private static final Path clip = new Path();
    private static final Runnable frame = new Runnable() {
        @Override public void run() {
            Activity activity = current.get();
            if (activity == null || !Boolean.TRUE.equals(AppVisuals.resumed.get(activity)) || !interactive(activity)) { clearForeground(activity); return; }
            long now = SystemClock.elapsedRealtime();
            float previousLevel = level;
            if (now - lastSample >= 250) { sample(activity, now); lastSample = now; }
            if (previewBegan >= 0) updatePreview(activity, now);
            else { level=smoke.at(now); moving=smoke.moving(now); }
            if (level > 0 || previousLevel > 0) for (AppVisuals.Column view : surfaces) if (view != null && AppVisuals.activity(view.getContext()) == activity && view.isShown() && view.getBackground() != null) view.invalidate();
            main.postDelayed(this, moving && !reduced ? 33 : 250);
        }
    };

    static void attach(AppVisuals.Column view) { surfaces.add(view); }
    static void detach(AppVisuals.Column view) { surfaces.remove(view); }
    static void resumed(Activity activity) {
        current = new WeakReference<>(activity); lastSample = 0;
        main.removeCallbacks(frame); sample(activity, SystemClock.elapsedRealtime()); main.post(frame);
    }
    static void paused(Activity activity) { if (current.get() == activity) clearForeground(activity); else flag(activity.getWindow(), false); }
    static void destroyed(Activity activity) { paused(activity); java.util.Iterator<java.util.Map.Entry<Window,Activity>> it=dialogs.entrySet().iterator();while(it.hasNext()){java.util.Map.Entry<Window,Activity> entry=it.next();if(entry.getValue()==activity){flag(entry.getKey(),false);it.remove();}} }
    static void screenOff() { clearForeground(current.get()); }
    static void refresh() { Activity activity = current.get(); if (activity != null) { lastSample = 0; main.removeCallbacks(frame); main.post(frame); } }
    static void modal(Activity owner, Window window, boolean shown) {
        if (shown) dialogs.put(window, owner); else dialogs.remove(window);
        flag(window, shown && owner == current.get() && awake && interactive(owner));
    }
    static boolean previewing() { return previewBegan >= 0; }

    static void preview(Activity activity) {
        if (previewing()) { stopPreview(); return; }
        Store.Snapshot snapshot = PeakService.snapshot(activity);
        if (SessionSmoke.enabled(activity, false) && snapshot.fresh() && snapshot.state == 8) {
            Toast.makeText(activity, "Session smoke is already running", Toast.LENGTH_SHORT).show(); return;
        }
        previewBegan = SystemClock.elapsedRealtime(); previewEnded = -1; level = 0;
        FrameLayout host = activity.findViewById(android.R.id.content);
        previewBar = Ui.row(activity);
        previewBar.setPadding(Ui.dp(activity,12), Ui.dp(activity,4), Ui.dp(activity,4), Ui.dp(activity,4));
        previewBar.setBackground(Ui.shape(activity, Ui.colors(activity).surface,12,Ui.colors(activity).line));
        TextView label = Ui.text(activity, AppVisuals.reduced(activity) ? "Smoke preview · static" : "Smoke preview",13,Ui.colors(activity).ink);
        previewBar.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        Button stop = Ui.button(activity,"Stop preview",false); stop.setTextSize(13); stop.setOnClickListener(view -> stopPreview());
        previewBar.addView(stop,new LinearLayout.LayoutParams(-2,-2));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        android.graphics.Insets insets = host.getRootWindowInsets() == null ? android.graphics.Insets.NONE : host.getRootWindowInsets().getInsets(android.view.WindowInsets.Type.systemBars());
        params.setMargins(Ui.dp(activity,12),0,Ui.dp(activity,12),insets.bottom + Ui.dp(activity,12));
        host.addView(previewBar,params); label.announceForAccessibility(label.getText()); refresh();
    }
    static void stopPreview() {
        if (previewBegan < 0 || previewEnded >= 0) return;
        previewEndingLevel = level; previewEnded = SystemClock.elapsedRealtime(); refresh();
    }
    private static void removePreview() {
        previewBegan = previewEnded = -1;
        if (previewBar != null && previewBar.getParent() instanceof ViewGroup) ((ViewGroup)previewBar.getParent()).removeView(previewBar);
        previewBar = null;
    }
    private static void updatePreview(Activity activity,long now) {
        float elapsed = (now-previewBegan)/1000f;
        if (previewEnded < 0 && elapsed >= 11) { previewEndingLevel = 1; previewEnded = now; }
        level = previewEnded >= 0 ? previewEndingLevel * Math.max(0,1-(now-previewEnded)/2500f) : Math.min(1,elapsed/8f);
        if (reduced && previewEnded < 0) level = .6f;
        moving = true;
        if (previewEnded >= 0 && now-previewEnded >= 2500) { removePreview(); sample(activity,now); }
    }
    private static void sample(Activity activity,long now) {
        Store.Snapshot snapshot = PeakService.snapshot(activity);
        int stops = PeakService.visualStops.get(); boolean stopped = stops != stopsSeen || PeakService.visualsCancelled() || PeakService.END.equals(snapshot.pending);
        stopsSeen = stops;
        boolean active = policy.update(snapshot.fresh(), snapshot.state, stopped);
        awake = active; reduced = AppVisuals.reduced(activity);
        flag(activity.getWindow(),awake);
        for (Window window : dialogs.keySet()) flag(window,awake && dialogs.get(window) == activity);
        boolean live = SessionSmoke.enabled(activity,false);
        if (!live) smoke.clear();
        float elapsed = snapshot.curveActive && snapshot.curveStarted ? snapshot.curveElapsed : snapshot.elapsed;
        float liveLevel = live ? smoke.update(snapshot.fresh(),active ? snapshot.state : 0,elapsed,now) : 0;
        if (live && active && snapshot.state == 8 && previewing()) removePreview();
        if (!previewing()) { level = liveLevel; moving = live && smoke.moving(now); }
    }
    private static boolean interactive(Context context) { return context != null && context.getSystemService(PowerManager.class).isInteractive(); }
    private static void flag(Window window,boolean on) {
        if (window == null) return;
        boolean prior = (window.getAttributes().flags & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0;
        if (on != prior) { if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }
    }
    private static void clearForeground(Activity activity) {
        main.removeCallbacks(frame); flag(activity == null ? null : activity.getWindow(),false);
        for (Window window : dialogs.keySet()) flag(window,false);
        removePreview(); smoke.clear(); level = 0; awake = moving = false;
        for (AppVisuals.Column view : surfaces) if (view != null) view.invalidate();
        if (current.get() == activity) current.clear();
    }
    static void paint(AppVisuals.Column view,Canvas canvas) {
        Activity activity = current.get();
        if (level <= 0 || activity == null || AppVisuals.activity(view.getContext()) != activity || view.getBackground() == null || view.getRootView() != activity.getWindow().getDecorView()) return;
        int save = canvas.save();
        if (view.getBackground() instanceof GradientDrawable) {
            float radius = ((GradientDrawable)view.getBackground()).getCornerRadius();
            bounds.set(0,0,view.getWidth(),view.getHeight()); clip.reset(); clip.addRoundRect(bounds,radius,radius,Path.Direction.CW); canvas.clipPath(clip);
        }
        view.getLocationInWindow(location); canvas.translate(-location[0],-location[1]);
        View decor = activity.getWindow().getDecorView();
        int background=Ui.colors(activity).bg;
        android.graphics.drawable.Drawable drawable=view.getBackground();
        if(drawable instanceof AppVisuals.MotionBackground)background=((AppVisuals.MotionBackground)drawable).color;
        else if(drawable instanceof GradientDrawable&&((GradientDrawable)drawable).getColor()!=null)background=((GradientDrawable)drawable).getColor().getDefaultColor();
        // The text above this particular surface determines its limit. A dim
        // secondary label on another card must not hide smoke across the page.
        if(android.graphics.Color.alpha(background)<255)background=Accent.mix(Ui.colors(activity).bg,background,android.graphics.Color.alpha(background)/255f);
        renderer.draw(canvas,decor.getWidth(),decor.getHeight(),level,SessionSmoke.strength(activity),SessionSmoke.color(activity),reduced ? 0 : SystemClock.elapsedRealtime()/1000f,SessionSmoke.opacityLimit(activity,background));
        canvas.restoreToCount(save);
    }
    private SessionScene() {}
}
