package com.zeus.peakwidget;

/** Continuous active seconds. A pause or speed change never resets the phase. */
final class AppMotionClock {
    private double seconds = 4;
    private long previous = -1;
    private boolean running;
    private double speed = 1;

    double update(long now, boolean active, int speedIndex) {
        if (previous >= 0 && running && now >= previous) seconds += (now - previous) * speed / 1000d;
        previous = now;
        running = active;
        speed = speedIndex == 0 ? .6 : speedIndex == 2 ? 1.5 : 1;
        return seconds;
    }
}
