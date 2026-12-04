package com.zeus.peakwidget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.zeus.peakwidget.ThemeSpec;

final class Ui {
    private Ui() {
    }

    static Drawable action(Context context, boolean z) {
        ThemeSpec.Palette paletteColors = colors(context);
        int i = z ? paletteColors.action : paletteColors.well;
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(new int[]{android.R.attr.state_selected}, shape(context, paletteColors.well, 12, paletteColors.ink));
        stateListDrawable.addState(new int[]{-16842910}, shape(context, paletteColors.well, 12, paletteColors.line));
        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, shape(context, i, 12, z ? paletteColors.actionInk : paletteColors.ink));
        stateListDrawable.addState(new int[]{android.R.attr.state_selected}, shape(context, paletteColors.well, 12, paletteColors.ink));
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
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        return linearLayout;
    }

    static int dp(Context context, float f) {
        return Math.round(f * context.getResources().getDisplayMetrics().density);
    }

    static boolean light(Context context) {
        int iIndex = ThemeLibrary.index(context);
        if (iIndex >= 0) {
            return iIndex >= 14;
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

    /** Shared tab chrome: selected fill only, matching the Control screen. */
    static void navigationRow(LinearLayout row) {
        Context c=row.getContext();row.setPadding(dp(c,8),dp(c,8),dp(c,8),dp(c,8));
        for(int i=0;i<row.getChildCount();i++){
            Button b=(Button)row.getChildAt(i);b.setBackground(navigation(c));
            b.setTextSize(10);b.setPadding(dp(c,3),dp(c,2),dp(c,3),dp(c,2));b.setMaxLines(1);
            Drawable icon=new TabGlyph(i);icon.setBounds(0,0,dp(c,18),dp(c,18));b.setCompoundDrawables(null,icon,null,null);b.setCompoundDrawablePadding(dp(c,3));b.setCompoundDrawableTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_selected},new int[0]},new int[]{colors(c).ink,colors(c).secondary}));
            b.setTextColor(b.isSelected()?colors(c).ink:colors(c).secondary);
            b.setContentDescription(b.getText()+" tab"+(b.isSelected()?", selected":""));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(c,48),1);
            lp.setMargins(dp(c,4),0,dp(c,4),0);b.setLayoutParams(lp);
        }
    }

    static Drawable navigation(Context context) {
        ThemeSpec.Palette paletteColors = colors(context);
        StateListDrawable stateListDrawable = new StateListDrawable();
        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, shape(context, paletteColors.well, 8, paletteColors.ink));
        stateListDrawable.addState(new int[]{android.R.attr.state_selected}, shape(context, paletteColors.well, 8, 0));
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
 static LinearLayout disclosure(android.content.Context c,LinearLayout parent,String title){Button toggle=button(c,title+"  ⌄",false);toggle.setGravity(android.view.Gravity.START|android.view.Gravity.CENTER_VERTICAL);add(parent,toggle,10);LinearLayout content=column(c);content.setVisibility(android.view.View.GONE);add(parent,content,4);toggle.setOnClickListener(v->{boolean open=content.getVisibility()==android.view.View.VISIBLE;content.setVisibility(open?android.view.View.GONE:android.view.View.VISIBLE);toggle.setText(title+(open?"  ⌄":"  ⌃"));});return content;}
}
