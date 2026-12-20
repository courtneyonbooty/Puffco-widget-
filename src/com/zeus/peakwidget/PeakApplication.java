package com.zeus.peakwidget;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import java.util.Iterator;

public final class PeakApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppIcons.restore(this);
        SmokeTexture.load(this);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(Intent.ACTION_USER_PRESENT);
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                LiveNotice.refresh(context);
                if (!"android.intent.action.SCREEN_OFF".equals(intent.getAction())) {
                    AppVisuals.refresh();
                    return;
                }
                SessionScene.screenOff();
                Iterator<AppVisuals.MotionBackground> it = AppVisuals.backgrounds.iterator();
                while (it.hasNext()) {
                    it.next().stop();
                }
                AppVisuals.refresh();
            }
        }, intentFilter);
        registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle bundle) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
                SessionScene.destroyed(activity);
                AppVisuals.resumed.remove(activity);
                AppVisuals.modals.remove(activity);
            }

            @Override
            public void onActivityPaused(Activity activity) {
                AppVisuals.resumed.put(activity, false);
                SessionScene.paused(activity);
                for (AppVisuals.MotionBackground motionBackground : AppVisuals.backgrounds) {
                    if (AppVisuals.activity(motionBackground.c) == activity) {
                        motionBackground.stop();
                    }
                }
                AppVisuals.refresh();
            }

            @Override
            public void onActivityResumed(Activity activity) {
                AppVisuals.resumed.put(activity, true);
                SessionScene.resumed(activity);
                AppVisuals.refresh();
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle bundle) {
            }

            @Override
            public void onActivityStarted(Activity activity) {
            }

            @Override
            public void onActivityStopped(Activity activity) {
            }
        });
    }
}
