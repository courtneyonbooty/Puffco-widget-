package com.zeus.peakwidget;

/** One emission timeline. Device elapsed time determines the point reached on resume. */
final class SmokeModel {
    static final long RAMP_MS = 8000, FADE_MS = 2500;
    private boolean active;
    private long began = -1, ended = -1;
    private float endingLevel;

    float update(boolean trustworthy, int phase, float elapsedSeconds, long now) {
        if (!trustworthy || phase == 7) { clear(); return 0; }
        if (phase == 8) {
            long elapsed = Float.isFinite(elapsedSeconds) ? (long)(Math.max(0, elapsedSeconds) * 1000) : 0;
            if (!active) began = now - Math.min(elapsed, RAMP_MS);
            else if (elapsed > 0) began = Math.min(began, now - Math.min(elapsed, RAMP_MS));
            active = true; ended = -1;
            return level(now);
        }
        if (active) { endingLevel = level(now); ended = now; active = false; }
        return at(now);
    }
    // Render between telemetry samples rather than advancing the front in 250ms steps.
    float at(long now) { return active ? level(now) : ended < 0 ? 0 : endingLevel * Math.max(0,1-(now-ended)/(float)FADE_MS); }
    private float level(long now) { return Math.max(0, Math.min(1, (now - began)/(float)RAMP_MS)); }
    boolean moving(long now) { return active || ended >= 0 && now - ended < FADE_MS; }
    void clear() { active = false; ended = began = -1; endingLevel = 0; }
}
