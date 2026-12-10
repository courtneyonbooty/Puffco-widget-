package com.zeus.peakwidget;

final class MotionSpec {
    static final String[] NAMES = {"Chromatic Fade", "Aurora Drift", "Prism Flow", "Ember Breathing", "Ocean Current", "Neon Circuit", "Sunset Melt", "Lunar Mist", "Spectrum Orbit", "Velvet Bloom"};
    static final int[] ACCENTS={0xff76a5ff,0xff4ee1b8,0xffce87f6,0xffef9952,0xff51d3e7,0xff6bdbef,0xfff5a085,0xffbdb0da,0xffb09df9,0xffd281c1};
    static final int[] SECONDS = {16, 24, 18, 8, 20, 12, 30, 26, 18, 22};

    MotionSpec() {
    }

    static float phase(long j, int i, int i2) {
        double d;
        if (i2 == 0) {
            d = 0.6d;
        } else {
            d = i2 == 2 ? 1.5d : 1.0d;
        }
        return (float) (((j * d) / (((double) SECONDS[Math.max(0, Math.min(9, i))]) * 1000.0d)) % 1.0d);
    }

    static float amount(int i) {
        if (i == 0) {
            return 0.40f;
        }
        return i == 2 ? 1.0f : 0.7f;
    }
}
