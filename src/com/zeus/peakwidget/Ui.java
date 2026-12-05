package com.zeus.peakwidget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    private Ui() {
    }

    static Drawable action(Context context, boolean z) {
        ThemeSpec.Palette paletteColors = colors(context);
        int i = z ? paletteColors.action : paletteColors.well;
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(new int[]{android.R.attr.state_selected}, new LayerDrawable(new Drawable[]{shape(context, paletteColors.well, 12, 0), AppVisuals.background(context, 0, true), shape(context, 0, 12, paletteColors.ink)}));
        stateListDrawable.addState(new int[]{-16842910}, shape(context, paletteColors.well, 12, paletteColors.line));
        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, shape(context, i, 12, z ? paletteColors.actionInk : paletteColors.ink));
        stateListDrawable.addState(new int[]{android.R.attr.state_selected}, new LayerDrawable(new Drawable[]{shape(context, paletteColors.well, 12, 0), AppVisuals.background(context, 0, true), shape(context, 0, 12, paletteColors.ink)}));
        stateListDrawable.addState(new int[0], shape(context, i, 12, z ? 0 : paletteColors.line));
        return new RippleDrawable(ColorStateList.valueOf(light(context) ? 570425344 : 872415231), stateListDrawable, shape(context, -1, 12, 0));
    }

    static void add(LinearLayout linearLayout, View view, int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(linearLayout.getContext(), i);
        linearLayout.addView(view, layoutParams);
    }

    static Button button(Context context, String str, boolean z) {
        ThemeSpec.Palette paletteColors = colors(context);
        Button button = new Button(context);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextSize(15.0f);
        button.setTypeface(Typeface.create("sans-serif-medium", 0));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(context, 48.0f));
        button.setMinimumHeight(dp(context, 48.0f));
        button.setPadding(dp(context, 12.0f), dp(context, 12.0f), dp(context, 12.0f), dp(context, 12.0f));
        button.setBackground(action(context, z));
        button.setTextColor(new ColorStateList(new int[][]{new int[]{-16842910}, new int[0]}, new int[]{paletteColors.disabled, z ? paletteColors.actionInk : paletteColors.ink}));
        return button;
    }

    static ThemeSpec.Palette colors(Context context) {
        return ThemeLibrary.palette(context);
    }

    static LinearLayout column(Context context) {
        AppVisuals.Column column = new AppVisuals.Column(context);
        column.setOrientation(1);
        return column;
    }

    static android.widget.ScrollView scroll(Context context) {
        android.widget.ScrollView scroll = new android.widget.ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setScrollIndicators(0);
        return scroll;
    }

    static int dp(Context context, float f) {
        return Math.round(f * context.getResources().getDisplayMetrics().density);
    }

    static boolean light(Context context) {
        int iIndex = ThemeLibrary.index(context);
        if (iIndex >= 0) {
            return ThemeLibrary.lightIndex(iIndex);
        }
        return ThemeSpec.light(Store.prefs(context).getString("theme", "dark"), (context.getResources().getConfiguration().uiMode & 48) == 32);
    }

    static void line(LinearLayout linearLayout, int i) {
        View view = new View(linearLayout.getContext());
        view.setBackgroundColor(colors(linearLayout.getContext()).line);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(linearLayout.getContext(), 1.0f));
        layoutParams.topMargin = dp(linearLayout.getContext(), i);
        linearLayout.addView(view, layoutParams);
    }

    static void navigationRow(LinearLayout linearLayout) {
        Context context = linearLayout.getContext();
        linearLayout.setPadding(dp(context, 8.0f), dp(context, 8.0f), dp(context, 8.0f), dp(context, 8.0f));
        for (int i = 0; i < linearLayout.getChildCount(); i++) {
            Button button = (Button) linearLayout.getChildAt(i);
            button.setBackground(navigation(context));
            button.setTextSize(10.0f);
            button.setPadding(dp(context, 3.0f), dp(context, 2.0f), dp(context, 3.0f), dp(context, 2.0f));
            button.setMaxLines(1);
            TabGlyph tabGlyph = new TabGlyph(i);
            tabGlyph.setBounds(0, 0, dp(context, 18.0f), dp(context, 18.0f));
            button.setCompoundDrawables(null, tabGlyph, null, null);
            button.setCompoundDrawablePadding(dp(context, 3.0f));
            button.setCompoundDrawableTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_selected}, new int[0]}, new int[]{colors(context).ink, colors(context).secondary}));
            button.setTextColor(button.isSelected() ? colors(context).ink : colors(context).secondary);
            button.setContentDescription(((Object) button.getText()) + " tab" + (button.isSelected() ? ", selected" : ""));
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(context, 48.0f), 1.0f);
            layoutParams.setMargins(dp(context, 4.0f), 0, dp(context, 4.0f), 0);
            button.setLayoutParams(layoutParams);
        }
    }

    static Drawable navigation(Context context) {
        ThemeSpec.Palette paletteColors = colors(context);
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, shape(context, paletteColors.well, 8, paletteColors.ink));
        stateListDrawable.addState(new int[]{android.R.attr.state_selected}, AppVisuals.background(context, paletteColors.well, true));
        stateListDrawable.addState(new int[0], shape(context, 0, 8, 0));
        return new RippleDrawable(ColorStateList.valueOf(light(context) ? 570425344 : 872415231), stateListDrawable, shape(context, -1, 8, 0));
    }

    static LinearLayout row(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        return linearLayout;
    }

    static GradientDrawable shape(Context context, int i, int i2, int i3) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(context, i2));
        if (i3 != 0) {
            gradientDrawable.setStroke(dp(context, 1.0f), i3);
        }
        return gradientDrawable;
    }

    static TextView text(Context context, String str, int i, int i2) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextSize(i);
        textView.setTextColor(i2);
        textView.setFontFeatureSettings("tnum");
        textView.setIncludeFontPadding(false);
        return textView;
    }

    static LinearLayout disclosure(Context context, LinearLayout linearLayout, final String str) {
        final Button button = button(context, str + "  ⌄", false);
        button.setGravity(8388627);
        add(linearLayout, button, 10);
        final LinearLayout linearLayoutColumn = column(context);
        linearLayoutColumn.setVisibility(8);
        add(linearLayout, linearLayoutColumn, 4);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                Ui.lambda$disclosure$0(linearLayoutColumn, button, str, view);
            }
        });
        return linearLayoutColumn;
    }

    static  void lambda$disclosure$0(LinearLayout linearLayout, Button button, String str, View view) {
        boolean z = linearLayout.getVisibility() == 0;
        linearLayout.setVisibility(z ? 8 : 0);
        button.setText(str + (z ? "  ⌄" : "  ⌃"));
    }
}
