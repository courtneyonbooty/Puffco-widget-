package com.zeus.peakwidget;

/** Deadlines follow display time, so rendering work never adds another delay. */
final class FrameCadence {
    static final long SIXTY_HZ = 16_666_667L;
    private long due, period;
    boolean advance(long now, long interval) {
        interval=Math.max(1,interval);
        if(period!=interval){period=interval;due=0;}
        if(due!=0&&now+250_000L<due)return false;
        if(due==0||now-due>interval*4)due=now+interval;
        else due+=Math.max(1,(now-due)/interval+1)*interval;
        return true;
    }
    void reset(){due=0;}
}
