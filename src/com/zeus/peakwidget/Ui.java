package com.zeus.peakwidget;
import android.content.*;import android.content.res.*;import android.graphics.Typeface;import android.graphics.drawable.*;import android.view.*;import android.widget.*;
final class Ui {
 static boolean light(Context c){return ThemeSpec.light(Store.prefs(c).getString("theme","dark"),(c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES);}
 static ThemeSpec.Palette colors(Context c){return light(c)?ThemeSpec.LIGHT:ThemeSpec.DARK;}
 static int dp(Context c,float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
 static GradientDrawable shape(Context c,int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));if(stroke!=0)d.setStroke(dp(c,1),stroke);return d;}
 static android.graphics.drawable.Drawable action(Context c,boolean primary){ThemeSpec.Palette p=colors(c);int fill=primary?p.action:p.well;StateListDrawable states=new StateListDrawable();states.addState(new int[]{-android.R.attr.state_enabled},shape(c,p.well,12,p.line));states.addState(new int[]{android.R.attr.state_focused},shape(c,fill,12,primary?p.actionInk:p.ink));states.addState(new int[]{android.R.attr.state_selected},shape(c,p.well,12,p.ink));states.addState(new int[]{},shape(c,fill,12,primary?0:p.line));return new RippleDrawable(ColorStateList.valueOf(light(c)?0x22000000:0x33ffffff),states,shape(c,0xffffffff,12,0));}
 static TextView text(Context c,String value,int sp,int color){TextView t=new TextView(c);t.setText(value);t.setTextSize(sp);t.setTextColor(color);t.setFontFeatureSettings("tnum");t.setIncludeFontPadding(false);return t;}
 static Button button(Context c,String label,boolean primary){ThemeSpec.Palette p=colors(c);Button b=new Button(c);b.setText(label);b.setAllCaps(false);b.setTextSize(15);b.setTypeface(Typeface.create("sans-serif-medium",0));b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(c,48));b.setMinimumHeight(dp(c,48));b.setPadding(dp(c,12),dp(c,12),dp(c,12),dp(c,12));b.setBackground(action(c,primary));b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{p.disabled,primary?p.actionInk:p.ink}));return b;}
 static LinearLayout column(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(1);return l;}
 static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 static void add(LinearLayout parent,View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(parent.getContext(),top);parent.addView(v,p);}
 static void line(LinearLayout parent,int top){View v=new View(parent.getContext());v.setBackgroundColor(colors(parent.getContext()).line);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(parent.getContext(),1));p.topMargin=dp(parent.getContext(),top);parent.addView(v,p);}
 private Ui(){}
}
