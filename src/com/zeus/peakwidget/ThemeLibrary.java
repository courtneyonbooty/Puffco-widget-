package com.zeus.peakwidget;

import android.content.Context;
import com.zeus.peakwidget.ThemeSpec;

final class ThemeLibrary {
    static final String[] NAMES = {"Obsidian", "Solar", "Cobalt", "Timber", "Terracotta", "Vapor", "Tesla", "Horizon", "Thunder", "Sage", "Lilac", "Cyber", "Chroma", "Volt", "Frost", "Dune", "Prism", "Matcha"};
    static final int[] BG = {-15658735, -14936304, -15722715, -15721705, -14608877, -15262172, -15264990, -14609640, -15394012, -15131630, -14674139, -15525091, -15002585, -15657197, -722692, -330518, -329476, -657684};
    static final int[] ACCENT = {-1394820, -16555, -9263617, -8795740, -1139585, -6306599, -4351745, -742783, -7817473, -4601734, -3100441, -8136225, -3627521, -5187192, -13075285, -6726597, -8956502, -10718916};
    static final String[] STYLES = {"System Default", "Astral Comet", "Cyber Synthwave", "Cryo to Pyro", "Hydro Percolator", "Tesla Arc", "Molten Magma", "Terp Vine", "Star Constellation", "Ember & Haze", "CAD Blueprint", "Neon Prism"};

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
        return new ThemeSpec.Palette(i, iMix, iMix2, palette.ink, palette.secondary, palette.muted, palette.line, palette.action, palette.actionInk, palette.disabled);
    }

    static int style(Context context) {
        return Math.max(0, Math.min(STYLES.length - 1, Store.prefs(context).getInt("curve_style", 0)));
    }
}
