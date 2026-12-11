package com.zeus.peakwidget.tests;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.View;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Real PackageManager transitions and picker state; never connects to hardware. */
public final class AppIconPickerInstrument extends Instrumentation {
    private int checks;
    private Class<?> icons, choice;
    private Object[] choices;

    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }

    private void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private Object call(String name, Class<?>[] signature, Object... args) throws Exception {
        Method method = icons.getDeclaredMethod(name, signature);
        method.setAccessible(true);
        return method.invoke(null, args);
    }

    private String field(Object object, String name) throws Exception {
        Field field = choice.getDeclaredField(name);
        field.setAccessible(true);
        return (String) field.get(object);
    }

    private Activity picker() {
        return startActivitySync(new Intent().setClassName(getTargetContext(),
            "com.zeus.peakwidget.AppIconPickerActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void assertLauncher(Object expected) throws Exception {
        Context context = getTargetContext();
        PackageManager manager = context.getPackageManager();
        Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(context.getPackageName());
        List<ResolveInfo> available = manager.queryIntentActivities(launch, 0);
        check(available.size() == 1, "Exactly one launcher is available");
        check(available.get(0).activityInfo.name.endsWith("." + field(expected, "alias")), "The selected alias is launchable");
        check(manager.getComponentEnabledSetting(new ComponentName(context,
            "com.zeus.peakwidget.MainActivity")) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            "The real activity remains enabled for widgets and internal navigation");
        check(call("current", new Class<?>[]{Context.class}, context) == expected, "Picker reads the real selected icon");
        check(context.getSharedPreferences("peak_widget_private", 0).getString("app_icon", "").equals(field(expected, "id")),
            "The icon preference matches PackageManager");
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        Activity activity = null;
        try {
            Context context = getTargetContext();
            SharedPreferences prefs = context.getSharedPreferences("peak_widget_private", 0);
            prefs.edit().putBoolean("intro_seen", true).putBoolean("auto_updates", false)
                .putBoolean("auto_reconnect", false).putBoolean("reduced_motion", true).commit();
            icons = Class.forName("com.zeus.peakwidget.AppIcons");
            choice = Class.forName("com.zeus.peakwidget.AppIcons$Icon");
            Method values = choice.getDeclaredMethod("values");
            values.setAccessible(true);
            choices = (Object[]) values.invoke(null);
            check(choices.length == 6, "All six icons are available");
            check(field(choices[4], "id").equals("split"), "Preview five is Split");
            activity = picker();
            Field cardsField = activity.getClass().getDeclaredField("cards");
            cardsField.setAccessible(true);
            @SuppressWarnings("unchecked") List<View> cards = (List<View>) cardsField.get(activity);
            check(cards.size() == 6, "Picker displays every icon");
            for (int i = 0; i < choices.length; i++) {
                final View card = cards.get(i);
                runOnMainSync(card::performClick);
                waitForIdleSync();
                assertLauncher(choices[i]);
                check(card.isSelected(), "The tapped card is selected");
                for (View other : cards) check(other == card || !other.isSelected(), "Only one card is selected");
                call("restore", new Class<?>[]{Context.class}, context);
                assertLauncher(choices[i]);
            }
            Activity first = activity;
            runOnMainSync(first::finish);
            waitForIdleSync();
            activity = picker();
            @SuppressWarnings("unchecked") List<View> reopened = (List<View>) cardsField.get(activity);
            check(reopened.get(choices.length-1).isSelected(), "Reopened picker retains the selected icon");
            Field defaultButton=activity.getClass().getDeclaredField("defaultButton");defaultButton.setAccessible(true);View restoreDefault=(View)defaultButton.get(activity);runOnMainSync(restoreDefault::performClick);waitForIdleSync();assertLauncher(choices[4]);check(reopened.get(4).isSelected(),"Geometric P default is selectable after choosing another icon");
            prefs.edit().putString("app_icon", "unknown_future_icon").commit();
            call("restore", new Class<?>[]{Context.class}, context);
            assertLauncher(choices[4]);
            result.putString("stream", "PASS: " + checks + " real launcher, persistence, picker and invalid-choice checks\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putString("stream", "FAIL: " + android.util.Log.getStackTraceString(failure));
            finish(Activity.RESULT_CANCELED, result);
        } finally {
            if (activity != null) {
                Activity last = activity;
                runOnMainSync(last::finish);
            }
        }
    }
}
