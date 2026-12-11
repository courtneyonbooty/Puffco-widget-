package com.zeus.peakwidget;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class AppIconSwitchTest {
    private static final class Fake implements AppIconSwitch.Components {
        final boolean[] active = new boolean[6];
        final List<String> writes = new ArrayList<>();
        int failEnable = -1, failDisable = -1;
        boolean failRestore;
        int original;

        Fake(int selected) { active[selected] = true; original = selected; }
        public boolean enabled(int index) { return active[index]; }
        public void setEnabled(int index, boolean on) {
            writes.add(index + ":" + on);
            if (on && index == failEnable) throw new IllegalStateException("Enable rejected");
            if (!on && index == failDisable) {
                failDisable = -1;
                if (failRestore) failEnable = original;
                throw new IllegalStateException("Disable rejected");
            }
            active[index] = on;
            check(count() > 0, "An icon must remain launchable after every write");
        }
        int count() { int n = 0; for (boolean value : active) if (value) n++; return n; }
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        for (int from = 0; from < 6; from++) {
            for (int to = 0; to < 6; to++) {
                Fake fake = new Fake(from);
                check(AppIconSwitch.apply(fake, 6, to), "Icon switch succeeds");
                check(fake.count() == 1 && fake.active[to], "Exactly the requested icon is enabled");
                if (from == to) check(fake.writes.isEmpty(), "Selecting the current icon makes no writes");
                else check(fake.writes.get(0).equals(to + ":true"), "The new icon is enabled first");

                if (from != to) {
                    Fake enableFailure = new Fake(from);
                    enableFailure.failEnable = to;
                    check(!AppIconSwitch.apply(enableFailure, 6, to), "Report rejected enable");
                    check(enableFailure.count() == 1 && enableFailure.active[from], "Failed enable retains the old icon");

                    Fake disableFailure = new Fake(from);
                    disableFailure.failDisable = from;
                    check(!AppIconSwitch.apply(disableFailure, 6, to), "Report rejected disable");
                    check(disableFailure.count() == 1 && disableFailure.active[from], "Failed disable rolls back");

                    Fake rollbackFailure = new Fake(from);
                    rollbackFailure.failDisable = from;
                    rollbackFailure.failRestore = true;
                    check(!AppIconSwitch.apply(rollbackFailure, 6, to), "Report rollback failure");
                    check(rollbackFailure.active[to], "Keep the new launcher if restoring the old one is rejected");
                }
            }
        }
        Fake duplicates = new Fake(4);
        duplicates.active[0] = true;
        check(AppIconSwitch.apply(duplicates, 6, 2), "Recover duplicate aliases");
        check(duplicates.count() == 1 && duplicates.active[2], "Recovery leaves one launcher");

        Fake invalid = new Fake(4);
        boolean[] before = invalid.active.clone();
        try {
            AppIconSwitch.apply(invalid, 6, -1);
            throw new AssertionError("Reject invalid icon index");
        } catch (IllegalArgumentException expected) { }
        check(Arrays.equals(before, invalid.active) && invalid.writes.isEmpty(), "Bad input cannot alter launchers");
        System.out.println("PASS: all 36 icon transitions, idempotence, failure rollback and launcher availability");
    }
}
