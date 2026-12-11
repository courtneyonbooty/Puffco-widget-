package com.zeus.peakwidget;

/** One read-only retry on a live native session; never retries a phone-driven controller. */
final class PollHealth {
    static final long RETRY_MS=500,WINDOW_MS=12000;
    private int failures;private long firstFailure=-1;
    boolean retry(long now,boolean transportConnected,boolean controlledCurve){
        if(now<0||!transportConnected||controlledCurve)return false;
        if(firstFailure<0)firstFailure=now;
        failures++;
        return failures<2&&now>=firstFailure&&now-firstFailure<WINDOW_MS;
    }
    void success(){failures=0;firstFailure=-1;}
    int failures(){return failures;}
}
