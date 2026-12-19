package com.zeus.peakwidget;

/** Worker-only state. Never replays a command or defers a real disconnect. */
final class PollHealth {
    static final long RETRY_MS=500, WINDOW_MS=12000, START_SETTLE_MS=300, START_CONFIRM_MS=5000;
    private int failures;
    private long firstFailure=-1, sentAt=-1;

    void startSent(long now) {
        success();
        sentAt=now;
    }
    boolean awaitingStart() { return sentAt>=0; }

    // Only a successful, current device reading may release the Start guard.
    // An idle sample immediately after the write can still describe the old state.
    boolean resolveStart(long sampleAt,int phase) {
        if(!awaitingStart() || sampleAt<sentAt) return false;
        if(!Protocol.active(phase) && sampleAt-sentAt<START_CONFIRM_MS) return false;
        sentAt=-1;
        return true;
    }
    void reset(){success();sentAt=-1;}

    boolean retry(long now,boolean transportConnected,boolean controlledCurve,boolean active){
        if(now<0||!transportConnected||controlledCurve)return false;
        if(firstFailure<0)firstFailure=now;
        failures++;
        // Rapidly rejected reads can cluster as the heater changes phase. Keep the
        // same live link for up to four read-only retries, bounded by wall time too.
        int limit=awaitingStart()||active?4:1;
        return failures<=limit&&now>=firstFailure&&now-firstFailure<WINDOW_MS;
    }
    void success(){failures=0;firstFailure=-1;}
    int failures(){return failures;}
}
