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
        stateListDrawable.addState(new int[]{android.R.attr.state_selected}, new LayerDrawable(new Drawable[]{shape(context, paletteColors.well, 8, 0), AppVisuals.background(context, 0, true), shape(context, 0, 8, paletteColors.ink)}));
        stateListDrawable.addState(new int[]{-16842910}, shape(context, paletteColors.well, 8, paletteColors.line));
        stateListDrawable.addState(new int[]{android.R.attr.state_focused}, shape(context, i, 8, z ? paletteColors.actionInk : paletteColors.ink));
        stateListDrawable.addState(new int[]{android.R.attr.state_selected}, new LayerDrawable(new Drawable[]{shape(context, paletteColors.well, 8, 0), AppVisuals.background(context, 0, true), shape(context, 0, 8, paletteColors.ink)}));
        stateListDrawable.addState(new int[0], shape(context, i, 8, z ? 0 : paletteColors.line));
        return new RippleDrawable(ColorStateList.valueOf(0x33000000|((z?paletteColors.actionInk:paletteColors.action)&0xffffff)), stateListDrawable, shape(context, -1, 8, 0));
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

    /** Bind once. The same view switches to Stop via state_activated. */
    static void sessionAction(Button button, ThemeSpec.Palette p) {
        Context c = button.getContext();
        int start = ButtonColors.session(p, false), stop = ButtonColors.session(p, true);
        int startInk = ButtonColors.on(start), stopInk = ButtonColors.on(stop);
        int[] disabled = {-android.R.attr.state_enabled}, active = {android.R.attr.state_activated};
        int[] normal = {};
        StateListDrawable fill = new StateListDrawable();
        fill.addState(disabled, shape(c, p.well, 8, p.line));
        fill.addState(new int[]{android.R.attr.state_activated, android.R.attr.state_focused}, shape(c, stop, 8, stopInk));
        fill.addState(active, shape(c, stop, 8, 0));
        fill.addState(new int[]{android.R.attr.state_focused}, shape(c, start, 8, startInk));
        fill.addState(normal, shape(c, start, 8, 0));
        ColorStateList ripple = new ColorStateList(new int[][]{active, normal}, new int[]{0x33000000,0x33ffffff});
        button.setBackground(new RippleDrawable(ripple, fill, shape(c, -1, 8, 0)));
        button.setTextColor(new ColorStateList(new int[][]{disabled, active, normal},
                new int[]{p.disabled, stopInk, startInk}));
    }

    static android.widget.Switch switchControl(Context context){
        ThemeSpec.Palette p=colors(context);android.widget.Switch toggle=new android.widget.Switch(context);toggle.setTextColor(p.ink);toggle.setShowText(false);toggle.setThumbTextPadding(0);toggle.setSwitchPadding(dp(context,12));toggle.setGravity(android.view.Gravity.CENTER_VERTICAL);toggle.setMinHeight(dp(context,48));
        GradientDrawable track=shape(context,0xffffffff,14,0);track.setSize(dp(context,52),dp(context,28));track.setPadding(dp(context,2),dp(context,2),dp(context,2),dp(context,2));
        GradientDrawable thumb=new GradientDrawable();thumb.setShape(GradientDrawable.OVAL);thumb.setColor(0xffffffff);thumb.setSize(dp(context,24),dp(context,24));
        // Switch stretches its thumb drawable to the track height. Insets retain
        // a round 24dp thumb and the same 2dp clearance at both endpoints.
        toggle.setTrackDrawable(track);toggle.setThumbDrawable(new android.graphics.drawable.InsetDrawable(thumb,0,dp(context,2),0,dp(context,2)));toggle.setSplitTrack(false);toggle.setSwitchMinWidth(dp(context,52));
        toggle.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[0]},new int[]{p.action,p.line}));
        toggle.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[0]},new int[]{p.actionInk,p.secondary}));return toggle;
    }

    static void syncSwitch(android.widget.Switch toggle,boolean checked){
        if(toggle.isChecked()!=checked)toggle.setChecked(checked);
        toggle.jumpDrawablesToCurrentState();
    }

    static android.widget.Spinner spinner(Context context,String title,String[] items) {
        android.widget.Spinner spinner=new android.widget.Spinner(context){
            @Override public boolean performClick(){
                CharSequence[] labels=new CharSequence[getAdapter().getCount()];
                for(int i=0;i<labels.length;i++)labels[i]=String.valueOf(getAdapter().getItem(i));
                new AppDialog.Builder(context).setTitle(title).setSingleChoiceItems(labels,getSelectedItemPosition(),(dialog,position)->{setSelection(position);dialog.dismiss();}).setNegativeButton("Close",null).show();
                return true;
            }
        };
        spinner.setContentDescription(title);spinner.setMinimumHeight(dp(context,48));
        spinner.setPadding(dp(context,10),0,dp(context,8),0);spinner.setBackground(shape(context,colors(context).input,8,colors(context).line));
        spinner.setAdapter(new android.widget.ArrayAdapter<String>(context,android.R.layout.simple_spinner_item,items){
            @Override public View getView(int position,View recycled,android.view.ViewGroup parent){
                LinearLayout row=Ui.row(context);row.setMinimumHeight(dp(context,48));
                TextView label=Ui.text(context,getItem(position),15,colors(context).ink);row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
                android.widget.ImageView arrow=new android.widget.ImageView(context);arrow.setImageDrawable(new UiChevron(colors(context).secondary,false,false));row.addView(arrow,new LinearLayout.LayoutParams(dp(context,18),dp(context,18)));return row;
            }
        });
        return spinner;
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
        if(AppVisuals.motion(context))linearLayout.setBackground(new android.graphics.drawable.ColorDrawable(0xf2000000|(colors(context).surface&0xffffff)));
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
        return new RippleDrawable(ColorStateList.valueOf(0x33000000|(paletteColors.action&0xffffff)), stateListDrawable, shape(context, -1, 8, 0));
    }

    static LinearLayout row(Context context) {
        LinearLayout linearLayout = new AppVisuals.Column(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        return linearLayout;
    }

    static GradientDrawable shape(Context context, int i, int i2, int i3) {
        i=AppVisuals.surface(context,i);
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

    static void chevron(Button button,boolean expanded,boolean beneath){
        UiChevron icon=new UiChevron(colors(button.getContext()).secondary,expanded,!beneath&&!expanded);int size=dp(button.getContext(),18);icon.setBounds(0,0,size,size);
        button.setCompoundDrawablesRelative(null,null,beneath?null:icon,beneath?icon:null);button.setCompoundDrawablePadding(dp(button.getContext(),6));button.setStateDescription(expanded?"Expanded":"Collapsed");
    }
    static LinearLayout disclosure(Context context,LinearLayout parent,String label){
        line(parent,10);Button header=button(context,label,false);header.setGravity(android.view.Gravity.START|android.view.Gravity.CENTER_VERTICAL);header.setBackground(new RippleDrawable(ColorStateList.valueOf(light(context)?0x11000000:0x11ffffff),new android.graphics.drawable.ColorDrawable(0),null));header.setPadding(dp(context,2),dp(context,10),dp(context,2),dp(context,10));header.setTextSize(14);chevron(header,false,false);add(parent,header,0);
        LinearLayout details=column(context);details.setVisibility(View.GONE);add(parent,details,0);header.setOnClickListener(v->{boolean expanded=details.getVisibility()!=View.VISIBLE;details.setVisibility(expanded?View.VISIBLE:View.GONE);chevron(header,expanded,false);});return details;
    }

}
