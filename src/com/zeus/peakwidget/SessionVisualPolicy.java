package com.zeus.peakwidget;

/** A Stop/failure acknowledgement cannot re-enable effects from the old active sample. */
final class SessionVisualPolicy {
    private boolean blocked;
    private int previousPhase = -1;
    boolean update(boolean fresh, int phase, boolean stopped) {
        if (stopped) blocked = true;
        if (fresh && phase != 7 && phase != 8) blocked = false;
        if (fresh && phase == 7 && previousPhase == 8 && !stopped) blocked = false;
        previousPhase = fresh ? phase : previousPhase;
        return fresh && !blocked && (phase == 7 || phase == 8);
    }
}
