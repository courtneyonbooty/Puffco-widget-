package com.zeus.peakwidget;

import java.util.ArrayList;
import java.util.UUID;

final class HeatCurve {
    static final float MAX = 310.0f;
    static final int MAX_POINTS = 10;
    static final float MIN = 204.5f;
    String id = UUID.randomUUID().toString();
    String name = "New curve";
    String notes = "";
    String mode = "Linear";
    float[] time = {0.0f, 60.0f};
    float[] temp = {246.0f, 230.0f};

    HeatCurve() {
    }

    static ArrayList<HeatCurve> presets() {
        ArrayList<HeatCurve> arrayList = new ArrayList<>();
        String[] strArr = {"Step Down", "Decay", "Linear", "Dwell", "Temp Burst"};
        float[][] fArr = {new float[]{0.0f, 18.0f, 60.0f}, new float[]{0.0f, 15.0f, 35.0f, 55.0f}, new float[]{0.0f, 60.0f}, new float[]{0.0f, 15.0f, 45.0f, 60.0f}, new float[]{0.0f, 15.0f, 25.0f, 55.0f}};
        float[][] fArr2 = {new float[]{260.0f, 245.0f, 230.0f}, new float[]{260.0f, 248.0f, 236.0f, 225.0f}, new float[]{230.0f, 260.0f}, new float[]{230.0f, 246.0f, 246.0f, 230.0f}, new float[]{230.0f, 260.0f, 246.0f, 230.0f}};
        for (int i = 0; i < 5; i++) {
            HeatCurve heatCurve = new HeatCurve();
            heatCurve.id = "preset-" + i;
            heatCurve.name = strArr[i];
            heatCurve.time = fArr[i];
            heatCurve.temp = fArr2[i];
            heatCurve.notes = "Editable example, not a validated optimal setting.";
            arrayList.add(heatCurve);
        }
        return arrayList;
    }

    float at(float f) {
        validateGeometry();
        if (!Float.isFinite(f)) {
            throw new IllegalArgumentException("Invalid time");
        }
        if (f <= 0.0f) {
            return this.temp[0];
        }
        for (int i = 1; i < this.time.length; i++) {
            if (f < this.time[i]) {
                if (this.mode.equals("Hold")) {
                    return this.temp[i - 1];
                }
                int i2 = i - 1;
                return this.temp[i2] + (((this.temp[i] - this.temp[i2]) * (f - this.time[i2])) / (this.time[i] - this.time[i2]));
            }
        }
        return this.temp[this.temp.length - 1];
    }

    HeatCurve copy() {
        HeatCurve heatCurve = new HeatCurve();
        heatCurve.id = this.id;
        heatCurve.name = this.name;
        heatCurve.notes = this.notes;
        heatCurve.mode = this.mode;
        heatCurve.time = (float[]) this.time.clone();
        heatCurve.temp = (float[]) this.temp.clone();
        return heatCurve;
    }

    float duration() {
        return this.time[this.time.length - 1];
    }

    void validate() {
        if (this.id == null || this.id.length() > 80 || this.name == null || this.name.trim().isEmpty() || this.name.length() > 40 || this.notes == null || this.notes.length() > 400 || !(this.mode.equals("Linear") || this.mode.equals("Hold"))) {
            throw new IllegalArgumentException("Invalid curve details");
        }
        validateGeometry();
    }

    void validateGeometry() {
        if (this.time.length >= 2 && this.time.length <= MAX_POINTS && this.time.length == this.temp.length) {
            if (this.time[0] == 0.0f) {
                for (int i = 0; i < this.time.length; i++) {
                    if (!Float.isFinite(this.time[i]) || !Float.isFinite(this.temp[i]) || this.temp[i] < MIN || this.temp[i] > MAX || this.time[i] < 0.0f || this.time[i] > 120.0f || (i > 0 && this.time[i] <= this.time[i - 1])) {
                        throw new IllegalArgumentException("Points must have increasing times and targets 204.5–310°C");
                    }
                }
                if (duration() < 15.0f) {
                    throw new IllegalArgumentException("Duration must be 15–120 seconds");
                }
                return;
            }
        }
        throw new IllegalArgumentException("Use 2–10 points, starting at zero");
    }
}
