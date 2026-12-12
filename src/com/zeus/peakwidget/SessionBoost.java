package com.zeus.peakwidget;

/** One native session adjustment on the serial BLE worker. Never replay a write. */
final class SessionBoost {
    static final float DEGREES = 10f * 5f / 9f;
    static final int SECONDS = 15;

    static String amount(boolean fahrenheit) {
        return (fahrenheit ? "+10°F" : "+5.6°C") + " · +" + SECONDS + "s";
    }

    interface Io {
        boolean ready();
        long now();
        byte[] read(String path, long timeoutMs) throws Exception;
        void write(String path, byte[] value) throws Exception;
    }

    static final class Reading {
        final float target, total, elapsed, temperature;
        final long seen;

        Reading(float target, float total, float elapsed, float temperature, long seen) {
            this.target=target;
            this.total=total;
            this.elapsed=elapsed;
            this.temperature=temperature;
            this.seen=seen;
        }
    }

    private final Io io;
    private final int slot;
    private final long began;
    private float elapsed;

    SessionBoost(Io io, int slot, float lastElapsed) {
        this.io=io;
        this.slot=slot;
        this.began=io.now();
        this.elapsed=Float.isFinite(lastElapsed) ? lastElapsed : 0;
    }

    private long check() {
        long age=io.now()-began;
        if (!io.ready() || slot<0 || slot>=4 || age<0 || age>=SessionRead.CORE_MS) {
            throw new IllegalStateException("Boost interrupted");
        }
        return SessionRead.CORE_MS-age;
    }

    private byte[] read(String path) throws Exception {
        byte[] result=io.read(path, Math.min(1000,check()));
        check();
        return result;
    }

    private void sameSession() throws Exception {
        if (Protocol.u8(read(Protocol.PROFILE))!=slot || Protocol.u8(read(Protocol.STATE))!=8) {
            throw new IllegalStateException("Session changed");
        }
        float now=Protocol.seconds(read(Protocol.ELAPSED));
        if (now + .1f < elapsed) throw new IllegalStateException("Session restarted");
        elapsed=now;
    }

    private float offset(String path) throws Exception {
        byte[] data=read(path);
        if (!SessionWire.allowed(path,data)) throw new IllegalStateException("Unsupported Boost setting");
        return Protocol.f32(data);
    }

    private void write(String path,float value) throws Exception {
        check();
        io.write(path,DeviceLights.seconds(value));
    }

    private void restore(String path, float expected, float original) {
        try {
            // Never overwrite a subsequent change or send anything after Stop.
            if (Math.abs(offset(path)-expected)>.1f) return;
            sameSession();
            write(path,original);
        } catch (Exception ignored) {
            // A missing reply is ambiguous. Leave verification to normal polling.
        }
    }

    Reading apply() throws Exception {
        sameSession();
        float heat=offset(SessionWire.TEMP_OVERRIDE), time=offset(SessionWire.TIME_OVERRIDE);
        float target=SessionWire.target(read(SessionWire.HEATER));
        float total=Protocol.seconds(read(Protocol.TOTAL));
        float newHeat=heat+DEGREES, newTime=time+SECONDS;
        if (total<1 || elapsed>=total) throw new IllegalStateException("Session timer unavailable");
        if (target+DEGREES>HeatCurve.MAX ||
                !SessionWire.allowed(SessionWire.TEMP_OVERRIDE,DeviceLights.seconds(newHeat)) ||
                !SessionWire.allowed(SessionWire.TIME_OVERRIDE,DeviceLights.seconds(newTime))) {
            throw new IllegalStateException("Boost limit reached");
        }

        boolean timeSent=false, heatSent=false;
        try {
            sameSession();
            if (elapsed>=total) throw new IllegalStateException("Session ended");
            timeSent=true;
            write(SessionWire.TIME_OVERRIDE,newTime);
            if (Math.abs(offset(SessionWire.TIME_OVERRIDE)-newTime)>.1f)
                throw new IllegalStateException("Boost time did not confirm");
            sameSession();
            heatSent=true;
            write(SessionWire.TEMP_OVERRIDE,newHeat);

            // Some devices update the live clock and commanded target after the
            // acknowledgement. Only repeat reads, and check both actual effects.
            for (int attempt=0; attempt<3; attempt++) {
                if (attempt>0) {
                    check();
                    Thread.sleep(120);
                }
                sameSession();
                float readHeat=offset(SessionWire.TEMP_OVERRIDE);
                float readTime=offset(SessionWire.TIME_OVERRIDE);
                float readTarget=SessionWire.target(read(SessionWire.HEATER));
                float readTotal=Protocol.seconds(read(Protocol.TOTAL));
                if (Math.abs(readHeat-newHeat)>.1f || Math.abs(readTime-newTime)>.1f ||
                        Math.abs(readTarget-(target+DEGREES))>1.5f || Math.abs(readTotal-(total+SECONDS))>.5f)
                    continue;
                long seen=io.now();
                float temperature=Protocol.temperature(read(Protocol.TEMP));
                sameSession();
                if (elapsed>=readTotal) throw new IllegalStateException("Session ended");
                return new Reading(readTarget,readTotal,elapsed,temperature,seen);
            }
            throw new IllegalStateException("Device did not confirm both temperature and time");
        } catch (Exception e) {
            if (heatSent) restore(SessionWire.TEMP_OVERRIDE,newHeat,heat);
            if (timeSent) restore(SessionWire.TIME_OVERRIDE,newTime,time);
            throw e;
        }
    }
}
