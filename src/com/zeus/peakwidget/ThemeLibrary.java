package com.zeus.peakwidget;

import android.content.Context;

final class ThemeLibrary {
    static final String[] NAMES = {"Obsidian", "Solar", "Cobalt", "Timber", "Terracotta", "Vapor", "Tesla", "Horizon", "Thunder", "Sage", "Lilac", "Cyber", "Chroma", "Volt", "Frost", "Dune", "Prism", "Matcha", "Electric Citrus", "Bubblegum Sky", "Tropical Punch", "Arctic Pop", "Solar Bloom", "Ultraviolet Candy", "Mint Sorbet", "Cherry Volt", "Frosted Peach", "Daybreak Aqua"};
    static final int[] BG = {-16250611, -15791613, -16512486, -16510966, -15463930, -15986922, -16055276, -15530482, -16118510, -15986935, -15661546, -16250613, -16251622, -16447483, -1117192, -660260, -593160, -854290, -15723248, -15265254, -15133937, -15788773, -15133426, -15396580, -15722733, -15068907, -2578, -1181190};
    static final int[] ACCENT = {-16715010, -278748, -10443270, -13315175, -148876, -5917444, -4160260, -278748, -8530948, -4263324, -1004548, -3025445, -14494738, -6035915, -16615498, -6661370, -4909154, -15368131, -2752705, -35384, -28568, -10887681, -14249, -3897345, -9244232, -38006, -21881, -14244171};
    static final String[] STYLES = {"System Default", "Astral Comet", "Cyber Synthwave", "Cryo to Pyro", "Hydro Percolator", "Tesla Arc", "Molten Magma", "Terp Vine", "Star Constellation", "Ember & Haze", "CAD Blueprint", "Neon Prism"};
    static final int[] HOT = {-34304, -429290, -14326805, -15293622, -1419252, -8286984, -5745161, -770210, -15817239, -8074218, -2537745, -16337196, -7643914, -5745161, -14326805, -4046580, -2414729, -4959479, -3722, -3758081, -12392250, -2032641, -3413, -9178395, -8855809, -1245319, -9745760, -947359};
    static final int[] ALT = {-6467875, -770210, -8286984, -13773633, -13773633, -3885571, -14494738, -757066, -340971, -2841741, -3885571, -14494738, -757066, -340971, -9623335, -15763858, -15829872, -16484265, -13244722, -9249025, -11930, -7230721, -31847, -32547, -4195470, -20880, -2578, -10259242};
    static final int[] SURFACE = {-15723490, -14739958, -16050639, -16113900, -14281716, -15328473, -15069906, -14283492, -15328477, -15130860, -14544855, -15395045, -15463120, -15919605, -1, -1296, -1, -1, -14669792, -14081748, -13950178, -14669775, -13817827, -14212560, -14668507, -13754329, -1, -1};
    static final int[] FIELD = {-15657955, -14937079, -15984588, -16048877, -14544373, -15394266, -15267031, -14546151, -15394270, -15262702, -14741978, -15526631, -15594710, -15985654, -1642762, -1055795, -1054477, -1510939, -15064806, -14542043, -14410472, -15130326, -14343913, -14673368, -15063778, -14280160, -923936, -2232335};
    static final int[] TEXT = {-1, -1296, -1, -983564, -2064, -460033, -132865, -1798, -1, -328203, -1537, -1, -1, -262155, -16050394, -14017525, -14741463, -15916267, -458764, -458764, -458764, -458764, -458764, -458764, -458764, -458764, -14147792, -15455439};
    static final int[] SECONDARY = {-7035976, -3561366, -8284220, -9132665, -4683156, -7827030, -6585667, -4619367, -8023906, -7366022, -5667149, -7367268, -7174467, -7362957, -11573118, -8756926, -9545095, -12161455, -3946048, -3946048, -3946048, -3946048, -3946048, -3946048, -3946048, -3946048, -10332313, -11902102};
    static final int[] ON_HOT = {-1, -15070718, -1, -1, -1, -15855580, -1, -1, -16576228, -15722998, -1, -16575465, -1, -1, -1, -1, -1, -1, -14671840, -14671840, -14671840, -14671840, -14671840, -14671840, -14671840, -14671840, -1, -14671840};
    static final String[] DESCRIPTIONS = {"Black & amber glow", "Gold & warm orange", "Deep blue & sapphire", "Forest green & emerald", "Warm clay & copper", "Slate & soft blue", "Purple & electric cyan", "Sunset red & gold", "Storm gray & electric blue", "Olive & lime green", "Plum & soft purple", "Silver & cyan", "Purple & cyan glow", "Neon green & purple", "Clean white & ice blue", "Warm sand & copper", "Bright white & rainbow", "Earthy green & cream", "Lime and mint on graphite", "Pink, sky and lilac", "Coral, gold and turquoise", "Ice blue and periwinkle", "Amber and rose glow", "Lavender, candy and mint", "Fresh mint and lime", "Cherry, peach and citrus", "Light peach and violet", "Light aqua and blue"};

    private ThemeLibrary() {
    }

    static boolean lightIndex(int i) {
        return (i >= 14 && i < 18) || i >= 26;
    }

    /** Presentation order only; saved palette names and renderer indices stay stable. */
    static int[] displayOrder() {
        int[] order = new int[NAMES.length];
        int next = 0;
        for (int group = 0; group < 2; group++) {
            for (int index = 0; index < NAMES.length; index++) {
                if (lightIndex(index) == (group == 1)) order[next++] = index;
            }
        }
        return order;
    }

    static int accent(Context context) {
        int iIndex = index(context);
        if (iIndex < 0) {
            return Ui.light(context) ? -7182791 : -1394820;
        }
        return ACCENT[iIndex];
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

    private static final class PaletteCache {
        final int index,motion;final boolean light;final ThemeSpec.Palette palette;
        PaletteCache(int index,int motion,boolean light,ThemeSpec.Palette palette){this.index=index;this.motion=motion;this.light=light;this.palette=palette;}
    }
    private static volatile PaletteCache cached;
    static ThemeSpec.Palette palette(Context context) {
        int index=index(context),motion=Store.prefs(context).getInt("motion_preset",-1);boolean light=Ui.light(context);
        if(!Store.prefs(context).getBoolean("motion_enabled",false)||motion<0||motion>=MotionSpec.ACCENTS.length||index>=0&&Store.prefs(context).getString("button_theme_source","motion").equals("palette"))motion=-1;
        PaletteCache old=cached;if(old!=null&&old.index==index&&old.motion==motion&&old.light==light)return old.palette;
        ThemeSpec.Palette base=basePalette(context),palette=motion>=0?ButtonColors.apply(base,MotionSpec.ACCENTS[motion]):index>=0?ButtonColors.apply(base,ACCENT[index]):base;
        cached=new PaletteCache(index,motion,light,palette);return palette;
    }
    private static ThemeSpec.Palette basePalette(Context context) {
        int iMix;
        int iMix2;
        int iIndex = index(context);
        if (iIndex < 0) {
            return Ui.light(context) ? ThemeSpec.LIGHT : ThemeSpec.DARK;
        }
        boolean zLightIndex = lightIndex(iIndex);
        int i = BG[iIndex];
        if (iIndex >= 18) {
            iMix = SURFACE[iIndex];
        } else {
            iMix = Accent.mix(i, zLightIndex ? -1 : -12303292, 0.12f);
        }
        int i2 = iMix;
        if (iIndex >= 18) {
            iMix2 = FIELD[iIndex];
        } else {
            iMix2 = Accent.mix(i, zLightIndex ? -3355444 : -11184811, 0.2f);
        }
        int i3 = iMix2;
        ThemeSpec.Palette palette = zLightIndex ? ThemeSpec.LIGHT : ThemeSpec.DARK;
        return new ThemeSpec.Palette(i, i2, i3, TEXT[iIndex], ColorMath.readable(SECONDARY[iIndex], i2), ColorMath.readable(palette.muted, i3), palette.line, palette.action, palette.actionInk, palette.disabled);
    }

    static String currentName(Context context) {
        int motion=Store.prefs(context).getInt("motion_preset",-1);
        if(Store.prefs(context).getBoolean("motion_enabled",false)&&motion>=0&&motion<MotionSpec.NAMES.length)return MotionSpec.NAMES[motion];
        int selected=index(context);if(selected>=0)return NAMES[selected];
        String base=Store.prefs(context).getString("theme","dark");
        return base.equals("system")?"System ("+(Ui.light(context)?"Light":"Dark")+")":Ui.light(context)?"Light":"Dark";
    }

    static int style(Context context) {
        return Math.max(0, Math.min(STYLES.length - 1, Store.prefs(context).getInt("curve_style", 0)));
    }
}
