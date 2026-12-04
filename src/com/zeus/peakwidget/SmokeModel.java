package com.zeus.peakwidget;

final class SmokeModel {
    private boolean active;
    private long began = -1;
    private long ended = -1;
    private float endingLevel;

    SmokeModel() {
    }

    float update(boolean z, int i, float f, long j) {
        if (!z) {
            this.active = false;
            this.ended = -1L;
            this.began = -1L;
            return 0.0f;
        }
        if (i == 8) {
            if (!this.active) {
                this.began = f > 3.0f ? j - 1500 : j;
                this.ended = -1L;
            }
            this.active = true;
            return Math.min(1.0f, Math.max(0.0f, (j - this.began) / 1500.0f));
        }
        if (this.active) {
            this.endingLevel = Math.min(1.0f, Math.max(0.0f, (j - this.began) / 1500.0f));
            this.ended = j;
            this.active = false;
        }
        if (this.ended < 0) {
            return 0.0f;
        }
        return this.endingLevel * Math.max(0.0f, 1.0f - ((j - this.ended) / 2500.0f));
    }

    boolean moving(long j) {
        return this.active || (this.ended >= 0 && j - this.ended < 2500);
    }

    void clear() {
        this.active = false;
        this.ended = -1L;
        this.began = -1L;
    }
}
