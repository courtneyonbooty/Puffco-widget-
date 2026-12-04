package com.zeus.peakwidget;

final class CurveRunner {
    final long armed;
    final HeatCurve curve;
    float elapsed;
    long lastTick;
    long lastWrite;
    long pendingSince;
    long runningAt;
    final int slot;
    boolean started;
    float initialMeasured=Float.NaN;
    long readySince=-1;
    float commanded = Float.NaN;
    float confirmed = Float.NaN;
    String status = "Waiting for device";
    String failure = "";
    boolean active = true;

    interface Io {
        boolean cancelled();
        default float measured(){return Float.NaN;}
        default boolean stopped(){return false;}

        void end() throws Exception;

        float setTarget(float f) throws Exception;
    }

    CurveRunner(HeatCurve heatCurve, int i, long j) {
        heatCurve.validate();
        this.curve = heatCurve.copy();
        this.slot = i;
        this.lastTick = j;
        this.armed = j;
    }

    void fail(String str, Io io) throws Exception {
        this.active = false;
        this.failure = str;
        this.status = "Failed";
        io.end();
    }

    void interrupted(String str) {
        this.active = false;
        this.failure = str;
        this.status = "Interrupted · check device";
    }

    void tick(long j, int i, int i2, float f, boolean z, float f2, Io io) throws Exception {
        if (this.active) {
            if (io.cancelled()) {
                this.active = false;
                this.status = "Aborted";
                return;
            }
            if (j < this.lastTick || j - this.lastTick > 5000 || !z || i2 != this.slot) {
                fail("Curve interrupted: readings or timing changed", io);
                return;
            }
            this.lastTick = j;
            if (!this.started) {
                if (j - this.armed > 65000) {
                    fail("Warm-up was not confirmed", io);
                    return;
                }
                float measured=io.measured();
                if(Float.isFinite(initialMeasured)&&Float.isFinite(measured)&&initialMeasured<curve.temp[0]-15&&j-armed>15000&&measured<initialMeasured+2&&measured<curve.temp[0]-15){fail("Heating was not detected: bowl temperature did not rise",io);return;}
                if(i==8&&(!Float.isFinite(f2)||Math.abs(f2-curve.temp[0])>1.5f)){
                    if(readySince<0)readySince=j;
                    if(j-readySince>3000){fail("Initial heater target was not confirmed",io);return;}
                    status="Waiting for initial heater target";return;
                }

                if (i != 8) {
                    if (Protocol.active(i) || j - this.armed <= 7000) {
                        this.status = "Preheating";
                        return;
                    } else {
                        fail("Device did not confirm heating", io);
                        return;
                    }
                }
                if(Float.isFinite(initialMeasured)&&(!Float.isFinite(measured)||measured<curve.temp[0]-15)){
                    status="Waiting for measured bowl heating";return;
                }
                if (!Float.isFinite(f) || f < 0.0f || f > 3600.0f) {
                    fail("Cannot align curve with device session clock", io);
                    return;
                } else {
                    this.started = true;
                    this.runningAt = j;
                    this.status = "Running";
                }
            }
            if (i != 8) {
                if ((i == 9 || Protocol.idle(i)) && this.elapsed >= this.curve.duration() - 1.5f) {
                    this.active = false;
                    this.status = "Device ended near curve boundary";
                    try { io.end(); this.status+=io.stopped()?" · idle confirmed":" · End unconfirmed"; } catch(Exception failure){this.status="End unconfirmed · check device";throw failure;}
                    return;
                } else if (i == 9 || Protocol.idle(i)) {
                    fail("Device ended the curve early", io);
                    return;
                } else {
                    fail("Device state changed", io);
                    return;
                }
            }
            if (!Float.isFinite(f) || f < 0.0f) {
                fail("Device session clock unavailable", io);
                return;
            }
            this.elapsed = (j - this.runningAt) / 1000.0f;
            if (this.elapsed >= this.curve.duration()) {
                this.active = false;
                this.status = (Float.isFinite(this.commanded) && Float.isFinite(f2) && Math.abs(f2 - this.commanded) <= 1.5f) ? "Completed · End sent" : "Ended · last heater target unconfirmed";
                try {
                    io.end();
                    this.status=io.stopped()?(Float.isFinite(this.commanded)&&Float.isFinite(f2)&&Math.abs(f2-this.commanded)<=1.5f?"Completed · device idle confirmed":"Ended · last heater target unconfirmed"):"Stopping · End unconfirmed; check device";
                    return;
                } catch (Exception e) {
                    this.status = "End unconfirmed · check device";
                    throw e;
                }
            }
            if (this.pendingSince > 0) {
                if (!Float.isFinite(f2) || Math.abs(f2 - this.commanded) > 1.5f) {
                    if (j - this.pendingSince > 3000) {
                        fail("Heater did not follow the requested target", io);
                        return;
                    } else {
                        this.status = "Waiting for heater target";
                        return;
                    }
                }
                this.confirmed = f2;
                this.pendingSince = 0L;
                this.status = "Running";
            }
            if (Float.isFinite(this.confirmed) && Float.isFinite(f2) && Math.abs(f2 - this.confirmed) > 3.0f) {
                fail("Heater target changed outside the curve", io);
                return;
            }
            float fAt = this.curve.at(this.elapsed);
            if (j - this.lastWrite >= 1500 || !Float.isFinite(this.commanded)) {
                if (!Float.isFinite(this.commanded) || Math.abs(fAt - this.commanded) >= 0.5f) {
                    if (io.cancelled()) {
                        this.active = false;
                        this.status = "Aborted";
                        return;
                    }
                    this.lastWrite = j;
                    this.commanded = fAt;
                    try {
                        float target = io.setTarget(fAt);
                        if (!Float.isFinite(target) || Math.abs(target - fAt) > 1.5f) {
                            throw new IllegalStateException("Target readback did not match");
                        }
                        this.pendingSince = j;
                        this.status = "Waiting for heater target";
                    } catch (Exception e2) {
                        fail("Curve target was not confirmed", io);
                        throw e2;
                    }
                }
            }
        }
    }
}
