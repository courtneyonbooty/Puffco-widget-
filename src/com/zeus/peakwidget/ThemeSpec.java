package com.zeus.peakwidget;

final class ThemeSpec {
    static final Palette DARK=new Palette(0xff141414,0xff242424,0xff333333,0xfff3f3f0,0xffc3c3c0,0xffaaaaa7,0xff606060,0xfff3f3f0,0xff202020,0xff888888);
    static final Palette LIGHT=new Palette(0xfff4f3ef,0xffffffff,0xffe8e7e3,0xff202020,0xff505050,0xff606060,0xff858585,0xff202020,0xffffffff,0xff757575);

    static final class Palette {
        final int action;
        final int actionInk;
        final int bg;
        final int disabled;
        final int elevated;
        final int error;
        final int focus;
        final int ink;
        final int input;
        final int line;
        final int muted;
        final int secondary;
        final int selected;
        final int success;
        final int surface;
        final int well;

        Palette(int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8, int i9, int i10) {
            this.bg = i;
            this.surface = i2;
            this.well = i3;
            this.ink = i4;
            this.secondary = i5;
            this.muted = i6;
            this.line = i7;
            this.action = i8;
            this.actionInk = i9;
            this.disabled = i10;
            this.elevated = i3;
            this.input = i3;
            this.selected = i4;
            this.focus = i4;
            this.success = ColorMath.readable(-10172008, i2);
            this.error = ColorMath.readable(-1279594, i2);
        }
    }

    static boolean light(String str, boolean z) {
        return "light".equals(str) || ("system".equals(str) && !z);
    }

    private ThemeSpec() {
    }
}
