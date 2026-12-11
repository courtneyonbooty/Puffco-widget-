package com.zeus.peakwidget;

/** Android 12 fallback: always establish a launchable icon before removing another. */
final class AppIconSwitch {
    interface Components {
        boolean enabled(int index);
        void setEnabled(int index, boolean enabled);
    }

    static boolean apply(Components components, int count, int target) {
        if (target < 0 || target >= count) throw new IllegalArgumentException("Unknown app icon");
        boolean[] before = new boolean[count];
        for (int i = 0; i < count; i++) before[i] = components.enabled(i);
        try {
            if (!before[target]) components.setEnabled(target, true);
            for (int i = 0; i < count; i++) {
                if (i != target && before[i]) components.setEnabled(i, false);
            }
            return true;
        } catch (RuntimeException failure) {
            // Restore old launchers first. If restoration fails, keep the new one
            // enabled rather than risk leaving the user without a launchable app.
            boolean restored = false;
            for (int i = 0; i < count; i++) {
                if (before[i]) {
                    try {
                        components.setEnabled(i, true);
                        restored = true;
                    } catch (RuntimeException ignored) { }
                }
            }
            if (restored) {
                for (int i = 0; i < count; i++) {
                    if (!before[i]) {
                        try { components.setEnabled(i, false); }
                        catch (RuntimeException ignored) { }
                    }
                }
            }
            return false;
        }
    }

    private AppIconSwitch() { }
}
