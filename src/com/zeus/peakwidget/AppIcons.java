package com.zeus.peakwidget;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;

/** Launcher aliases change only the home-screen entry; MainActivity stays enabled. */
final class AppIcons {
    static final String PREFERENCE = "app_icon";

    enum Icon {
        PURE("pure", "Pure", "LauncherPure", R.mipmap.ic_launcher_pure),
        SPECTRUM("spectrum", "Spectrum", "LauncherSpectrum", R.mipmap.ic_launcher_spectrum),
        THERMAL("thermal", "Thermal", "LauncherThermal", R.mipmap.ic_launcher_thermal),
        SMOKED_GLASS("smoked_glass", "Smoked Glass", "LauncherSmokedGlass", R.mipmap.ic_launcher_smoked_glass),
        SPLIT("split", "Geometric P", "LauncherSplit", R.mipmap.ic_launcher_split),
        CHRISTMAS("christmas", "Christmas", "LauncherChristmas", R.mipmap.ic_launcher_christmas);

        final String id;
        final String label;
        final String alias;
        final int drawable;

        Icon(String id, String label, String alias, int drawable) {
            this.id = id;
            this.label = label;
            this.alias = alias;
            this.drawable = drawable;
        }

        String title() { return (ordinal() + 1) + " · " + label; }
    }

    static final Icon DEFAULT = Icon.SPLIT;
    private static final Icon[] ICONS = Icon.values();

    private static ComponentName component(Context context, Icon icon) {
        return new ComponentName(context.getPackageName(), context.getPackageName() + "." + icon.alias);
    }

    private static Icon saved(Context context) {
        String id = Store.prefs(context).getString(PREFERENCE, DEFAULT.id);
        for (Icon icon : ICONS) if (icon.id.equals(id)) return icon;
        return DEFAULT;
    }

    private static boolean enabled(Context context, Icon icon) {
        int state = context.getPackageManager().getComponentEnabledSetting(component(context, icon));
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            || (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon == DEFAULT);
    }

    static Icon current(Context context) {
        Icon preferred = saved(context);
        if (enabled(context, preferred)) return preferred;
        for (Icon icon : ICONS) if (enabled(context, icon)) return icon;
        return DEFAULT;
    }

    static boolean select(Context context, Icon selected) {
        if (selected == null) return false;
        PackageManager manager = context.getPackageManager();
        try {
            int active = 0;
            for (Icon icon : ICONS) if (enabled(context, icon)) active++;
            if (active != 1 || !enabled(context, selected)) {
                if (Build.VERSION.SDK_INT >= 33) {
                    List<PackageManager.ComponentEnabledSetting> changes = new ArrayList<>();
                    for (Icon icon : ICONS) {
                        changes.add(new PackageManager.ComponentEnabledSetting(component(context, icon),
                            icon == selected ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP));
                    }
                    manager.setComponentEnabledSettings(changes);
                } else if (!AppIconSwitch.apply(new AppIconSwitch.Components() {
                    public boolean enabled(int index) { return AppIcons.enabled(context, ICONS[index]); }
                    public void setEnabled(int index, boolean on) {
                        manager.setComponentEnabledSetting(component(context, ICONS[index]),
                            on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP);
                    }
                }, ICONS.length, selected.ordinal())) {
                    return false;
                }
            }
            Store.prefs(context).edit().putString(PREFERENCE, selected.id).apply();
            return true;
        } catch (RuntimeException failure) {
            Log.w("PuffcoAppIcons", "Could not change the launcher icon", failure);
            return false;
        }
    }

    static void restore(Context context) {
        // Component settings normally survive app updates. Reconcile a missing
        // or duplicate launcher with the saved choice; unknown choices use Split.
        select(context, saved(context));
    }

    private AppIcons() { }
}
