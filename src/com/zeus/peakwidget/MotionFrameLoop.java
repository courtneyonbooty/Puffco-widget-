package com.zeus.peakwidget;

import android.view.Choreographer;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** One display callback per visible animation host. All methods run on UI. */
final class MotionFrameLoop implements Choreographer.FrameCallback {
    private final BooleanSupplier active;
    private final Runnable invalidate;
    private final LongSupplier period;
    private final FrameCadence cadence=new FrameCadence();
    private Choreographer display;
    private boolean posted;
    MotionFrameLoop(BooleanSupplier active,Runnable invalidate,LongSupplier period){this.active=active;this.invalidate=invalidate;this.period=period;}
    void request(){if(!posted&&active.getAsBoolean()){if(display==null)display=Choreographer.getInstance();posted=true;display.postFrameCallback(this);}}
    void stop(){if(posted){display.removeFrameCallback(this);posted=false;}cadence.reset();}
    @Override public void doFrame(long time){posted=false;if(!active.getAsBoolean()){cadence.reset();return;}if(cadence.advance(time,period.getAsLong()))invalidate.run();request();}
}
