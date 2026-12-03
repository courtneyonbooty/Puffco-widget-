package com.zeus.peakwidget;

import android.content.Context;
import com.zeus.peakwidget.ThemeSpec;

final class ThemeLibrary {
    static final String[] NAMES = {"Obsidian", "Solar", "Cobalt", "Timber", "Terracotta", "Vapor", "Tesla", "Horizon", "Thunder", "Sage", "Lilac", "Cyber", "Chroma", "Volt", "Frost", "Dune", "Prism", "Matcha"};
    static final int[] BG = {0xff08090d, 0xff0f0a03, 0xff040a1a, 0xff04100a, 0xff140a06, 0xff0c0f16, 0xff0b0414, 0xff13060e, 0xff0a0d12, 0xff0c0f09, 0xff110616, 0xff08090b, 0xff08051a, 0xff050805, 0xffeef3f8, 0xfff5ecdc, 0xfff6f2f8, 0xfff2f6ee};
    static final int[] ACCENT = {0xff00f2fe, 0xfffbbf24, 0xff60a5fa, 0xff34d399, 0xfffdba74, 0xffa5b4fc, 0xffc084fc, 0xfffbbf24, 0xff7dd3fc, 0xffbef264, 0xfff0abfc, 0xffd1d5db, 0xff22d3ee, 0xffa3e635, 0xff0277b6, 0xff9a5b06, 0xffb5179e, 0xff15803d};
    static final String[] STYLES = {"System Default", "Astral Comet", "Cyber Synthwave", "Cryo to Pyro", "Hydro Percolator", "Tesla Arc", "Molten Magma", "Terp Vine", "Star Constellation", "Ember & Haze", "CAD Blueprint", "Neon Prism"};


    static final int[] HOT = {0xffff7a00, 0xfff97316, 0xff2563eb, 0xff16a34a, 0xffea580c, 0xff818cf8, 0xffa855f7, 0xfff43f5e, 0xff0ea5e9, 0xff84cc16, 0xffd946ef, 0xff06b6d4, 0xff8b5cf6, 0xffa855f7, 0xff2563eb, 0xffc2410c, 0xffdb2777, 0xffb45309};
    static final int[] ALT = {0xff9d4edd, 0xfff43f5e, 0xff818cf8, 0xff2dd4bf, 0xff2dd4bf, 0xffc4b5fd, 0xff22d3ee, 0xfff472b6, 0xfffacc15, 0xffd4a373, 0xffc4b5fd, 0xff22d3ee, 0xfff472b6, 0xfffacc15, 0xff6d28d9, 0xff0f766e, 0xff0e7490, 0xff047857};
    static final int[] SURFACE = {0xff10141e, 0xff1f160a, 0xff0b1631, 0xff0a1f14, 0xff26140c, 0xff161b27, 0xff1a0d2e, 0xff260d1c, 0xff161b23, 0xff191f14, 0xff221029, 0xff15171b, 0xff140d30, 0xff0d160b, 0xffffffff, 0xfffffaf0, 0xffffffff, 0xffffffff};
    static final int[] FIELD = {0xff11141d, 0xff1c1409, 0xff0c1834, 0xff0b1d13, 0xff22120b, 0xff151a26, 0xff170b29, 0xff220b19, 0xff151a22, 0xff171c12, 0xff1f0e26, 0xff131519, 0xff120b2a, 0xff0c140a, 0xffe6eef6, 0xffefe3cd, 0xffefe8f3, 0xffe8f1e5};
    static final int[] TEXT = {0xffffffff, 0xfffffaf0, 0xffffffff, 0xfff0fdf4, 0xfffff7f0, 0xfff8faff, 0xfffdf8ff, 0xfffff8fa, 0xffffffff, 0xfffafdf5, 0xfffff9ff, 0xffffffff, 0xffffffff, 0xfffbfff5, 0xff0b1726, 0xff2a1c0b, 0xff1f1029, 0xff0d2315};
    static final int[] SECONDARY = {0xff94a3b8, 0xffc9a86a, 0xff8197c4, 0xff74a587, 0xffb88a6c, 0xff8891aa, 0xff9b82bd, 0xffb98399, 0xff85909e, 0xff8f9a7a, 0xffa986b3, 0xff8f959c, 0xff9286bd, 0xff8fa673, 0xff4f6882, 0xff7a6142, 0xff6e5a79, 0xff466e51};
    static final int[] ON_HOT = {0xffffffff, 0xff1a0a02, 0xffffffff, 0xffffffff, 0xffffffff, 0xff0e1024, 0xffffffff, 0xffffffff, 0xff03111c, 0xff10160a, 0xffffffff, 0xff031417, 0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff};
    static final String[] DESCRIPTIONS = {"Black & amber glow", "Gold & warm orange", "Deep blue & sapphire", "Forest green & emerald", "Warm clay & copper", "Slate & soft blue", "Purple & electric cyan", "Sunset red & gold", "Storm gray & electric blue", "Olive & lime green", "Plum & soft purple", "Silver & cyan", "Purple & cyan glow", "Neon green & purple", "Clean white & ice blue", "Warm sand & copper", "Bright white & rainbow", "Earthy green & cream"};

    private ThemeLibrary() {
    }

    static int accent(Context context) {
        int iIndex = index(context);
        return iIndex < 0 ? Ui.light(context) ? -7182791 : -1394820 : ACCENT[iIndex];
    }

    static int index(Context context) {
        String string = Store.prefs(context).getString("theme_preset", "");
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(string)) {
                return i;
            }
        }
        return -1;
    }

    static ThemeSpec.Palette palette(Context context) {
        int iIndex = index(context);
        if (iIndex < 0) {
            return Ui.light(context) ? ThemeSpec.LIGHT : ThemeSpec.DARK;
        }
        boolean z = iIndex >= 14;
        int i = BG[iIndex];
        int iMix = Accent.mix(i, z ? -1 : -12303292, 0.12f);
        int iMix2 = Accent.mix(i, z ? -3355444 : -11184811, 0.2f);
        ThemeSpec.Palette palette = z ? ThemeSpec.LIGHT : ThemeSpec.DARK;
        return new ThemeSpec.Palette(i, iMix, iMix2, TEXT[iIndex], SECONDARY[iIndex], palette.muted, palette.line, palette.action, palette.actionInk, palette.disabled);
    }

    static int style(Context context) {
        return Math.max(0, Math.min(STYLES.length - 1, Store.prefs(context).getInt("curve_style", 0)));
    }
}
