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
        check(smoke.update(true,5,0,1000)==0,"Idle has no smoke");
        check(smoke.update(true,7,0,2000)==0,"Heat-up has no smoke");
        check(smoke.update(true,8,0,3000)==0,"Confirmed Ready starts sparse");
        check(smoke.update(true,8,4,7000)==.5f,"Accumulation takes eight seconds");
        check(smoke.at(7033)>.5f&&smoke.at(7066)>smoke.at(7033),"Smoke front advances smoothly between telemetry samples");
        check(smoke.update(true,8,4,7100)>.5f,"Repeated telemetry does not reset accumulation");
        check(smoke.update(true,8,8,11000)==1,"Ready reaches bounded density");
        check(smoke.update(true,9,0,12000)==1,"Cooling stops emission and starts fade");
        check(smoke.update(true,9,0,13250)==.5f,"Fade lasts two and a half seconds");
        check(smoke.update(true,5,0,14500)==0&&!smoke.moving(14500),"No idle animation remains");
        check(smoke.update(true,8,12,15000)==1,"Resume follows actual elapsed time");
        check(smoke.update(false,8,12,15100)==0&&!smoke.moving(15100),"Stale data clears immediately");
        check(smoke.update(true,8,2,16000)==.25f,"Resume partway through ramp preserves timing");
        check(smoke.update(true,0,0,16000)==.25f,"Stop fades from actual density");
        check(smoke.update(true,0,0,17250)==.125f,"Short sessions dissipate without full burst");
        check(smoke.update(true,7,0,17500)==0,"A new heat-up clears the old fade");
        smoke.clear();check(!smoke.moving(17600),"Disable/background removes emitters");
        SessionVisualPolicy policy=new SessionVisualPolicy();
        check(!policy.update(true,5,false),"Idle never holds screen awake");
        check(!policy.update(false,7,false),"Cached heating cannot hold screen awake");
        check(policy.update(true,7,false),"Confirmed heat-up holds foreground screen");
        check(policy.update(true,8,false),"Confirmed Ready holds screen independently of smoke");
        check(!policy.update(true,8,true),"Stop releases screen immediately");
        check(!policy.update(true,8,false),"Late old Ready cannot undo Stop");
        check(!policy.update(true,9,false),"Cooling releases screen");
        check(policy.update(true,7,false),"Next confirmed session can hold screen");
        check(!policy.update(false,8,false),"Disconnect/stale releases screen");
        check(policy.update(true,8,false),"Fresh ongoing physical/widget session is eligible");
        check(!policy.update(true,7,true),"Failed/cancelled heat-up releases screen");
        check(!policy.update(true,7,false),"Old heating cannot undo failed Start");
        check(!policy.update(true,5,false)&&policy.update(true,8,false),"New session after idle reconciles");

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
