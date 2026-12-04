package com.zeus.peakwidget;

import java.util.Arrays;

/** Pure state boundaries for cancellation/replacement, reconnect and display timing. */
public final class VisualStateTest {
    private static int checks;
    private static void check(boolean value, String why) {
        checks++;
        if (!value) throw new AssertionError(why);
    }
    public static void main(String[] args) {
        FavouriteDraft draft = new FavouriteDraft(Arrays.asList("profile:0", "profile:0", "profile:4", "curve:custom", "profile:2", "profile:3"));
        check(draft.keys.equals(Arrays.asList("profile:0", "curve:custom", "profile:2")), "Initial selection is ordered, valid, distinct and capped");
        check(!draft.toggle("profile:3") && draft.adding.equals("profile:3"), "Full slots require a replacement");
        check(draft.keys.get(2).equals("profile:2"), "Opening replacement leaves the draft intact");
        boolean rejected = false;
        try { draft.replace(); } catch (IllegalStateException expected) { rejected = true; }
        check(rejected, "Replacement needs an explicitly selected slot");
        draft.replacement = 1;
        draft.replace();
        check(draft.keys.equals(Arrays.asList("profile:0", "profile:3", "profile:2")), "Only the chosen draft slot changes");
        check(draft.adding.isEmpty() && draft.replacement == -1, "Replacement state clears");
        check(draft.toggle("profile:0"), "An existing favourite can be removed at capacity");
        check(draft.toggle("curve:another") && draft.keys.get(2).equals("curve:another"), "New selection appends without reordering");
        check(!draft.toggle(null) && !draft.toggle("profile:-1"), "Invalid identities cannot mutate the draft");

        SmokeModel smoke = new SmokeModel();
        check(smoke.update(true, 5, 0, 1000) == 0, "Idle never starts smoke");
        check(smoke.update(true, 7, 0, 2000) == 0, "Heating does not imply confirmed session");
        check(smoke.update(true, 8, 0, 3000) == 0, "Confirmed session begins a gentle fade");
        check(smoke.update(true, 8, 1, 3750) == .5f, "Repeated session events do not restart the fade");
        check(smoke.update(true, 8, 2, 4500) == 1, "Session reaches its bounded intensity");
        check(smoke.update(true, 9, 0, 5000) == 1, "Cooling starts dissipation");
        check(smoke.update(true, 9, 0, 6250) == .5f, "Cooling fades without fresh emission");
        check(smoke.update(true, 5, 0, 7500) == 0 && !smoke.moving(7500), "No idle animation remains after dissipation");
        check(smoke.update(true, 8, 12, 8000) == 1, "Reconnect to an ongoing session does not replay a start burst");
        check(smoke.update(false, 8, 12, 8100) == 0 && !smoke.moving(8100), "Stale or disconnected telemetry clears smoke promptly");
        smoke.update(true, 8, 0, 9000);
        smoke.clear();
        check(!smoke.moving(9100), "Reduced motion and disable clear active emitters");
        check(smoke.update(true, 8, 0, 10000) == 0, "A later session starts independently");
        check(smoke.update(true, 5, 0, 10750) == .5f, "A short cancelled session fades from its actual level");

        check(MotionSpec.NAMES.length == 10 && MotionSpec.SECONDS.length == 10, "Exactly ten motion presets");
        for (int i = 0; i < MotionSpec.NAMES.length; i++) {
            long period = MotionSpec.SECONDS[i] * 1000L;
            check(MotionSpec.phase(0, i, 1) == 0 && MotionSpec.phase(period, i, 1) == 0, "Each normal loop wraps continuously");
            check(Math.abs(MotionSpec.phase(period / 2, i, 1) - .5f) < .001f, "Preset duration is respected");
        }
        check(MotionSpec.amount(0) < MotionSpec.amount(1) && MotionSpec.amount(1) < MotionSpec.amount(2), "Intensity remains bounded and ordered");
        System.out.println("PASS: " + checks + " draft, smoke lifecycle and motion timing checks");
    }
}
