package com.zeus.peakwidget;

import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

final class HoldAction {
    private boolean armed;
    private int expected;
    private final Runnable fire = new Runnable() {
        @Override
        public final void run() {
            HoldAction.this.m68lambda$new$0$comzeuspeakwidgetHoldAction();
        }
    };
    private final BooleanSupplier gate;
    private boolean gesture;
    private final IntSupplier slot;
    private final IntConsumer start;
    private final Button view;

    HoldAction(Button button, BooleanSupplier booleanSupplier, IntSupplier intSupplier, IntConsumer intConsumer) {
        this.view = button;
        this.gate = booleanSupplier;
        this.slot = intSupplier;
        this.start = intConsumer;
        this.view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return HoldAction.this.m69lambda$new$1$comzeuspeakwidgetHoldAction(view, motionEvent);
            }
        });
        this.view.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public final boolean onLongClick(View view) {
                return HoldAction.this.m70lambda$new$2$comzeuspeakwidgetHoldAction(view);
            }
        });
    }

    private boolean touch(MotionEvent motionEvent) {
        if (motionEvent.getAction() == 0) {
            if (!this.gate.getAsBoolean()) {
                return false;
            }
            cancel();
            this.armed = true;
            this.gesture = true;
            this.expected = this.slot.getAsInt();
            this.view.setPressed(true);
            this.view.postDelayed(this.fire, 800L);
            return true;
        }
        if (!this.gesture) {
            return false;
        }
        if (motionEvent.getAction() == 2 && (motionEvent.getX() < 0.0f || motionEvent.getY() < 0.0f || motionEvent.getX() > this.view.getWidth() || motionEvent.getY() > this.view.getHeight())) {
            this.armed = false;
            this.view.removeCallbacks(this.fire);
            this.view.setPressed(false);
        }
        if (motionEvent.getAction() != 1 && motionEvent.getAction() != 3) {
            return true;
        }
        cancel();
        return true;
    }

    void cancel() {
        this.view.removeCallbacks(this.fire);
        this.view.setPressed(false);
        this.armed = false;
        this.gesture = false;
    }

    void m68lambda$new$0$comzeuspeakwidgetHoldAction() {
        if (!this.armed || !this.view.hasWindowFocus() || !this.gate.getAsBoolean() || this.slot.getAsInt() != this.expected) {
            cancel();
            return;
        }
        this.armed = false;
        this.view.setPressed(false);
        this.start.accept(this.expected);
    }

    boolean m69lambda$new$1$comzeuspeakwidgetHoldAction(View view, MotionEvent motionEvent) {
        return touch(motionEvent);
    }

    boolean m70lambda$new$2$comzeuspeakwidgetHoldAction(View view) {
        if (!this.view.hasWindowFocus() || !this.gate.getAsBoolean()) {
            return false;
        }
        cancel();
        this.start.accept(this.slot.getAsInt());
        return true;
    }
}
