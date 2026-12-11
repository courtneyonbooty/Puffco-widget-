package com.zeus.peakwidget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

/** Native rendering of the supplied full-page curve reference. */
final class CurvePageUi {
 static int ink(Context c){int i=ThemeLibrary.index(c);return i>=0?ThemeLibrary.TEXT[i]:Ui.colors(c).ink;}
 static int muted(Context c){int i=ThemeLibrary.index(c);return i>=0?ThemeLibrary.SECONDARY[i]:Ui.colors(c).secondary;}
 static int cyan(Context c){int i=ThemeLibrary.index(c);return i>=0?ThemeLibrary.ACCENT[i]:ThemeLibrary.accent(c);}
 static int orange(Context c){int i=ThemeLibrary.index(c);return i>=0?ThemeLibrary.HOT[i]:ThemeLibrary.accent(c);}
 static int line(Context c){int i=ThemeLibrary.index(c);return i>=0?Accent.mix(ThemeLibrary.BG[i],ThemeLibrary.TEXT[i],.18f):Ui.light(c)?0xffc9d7df:0xff2a2b3c;}
 static int background(Context c){int i=ThemeLibrary.index(c);return i>=0?ThemeLibrary.BG[i]:Ui.colors(c).bg;}
 static GradientDrawable panel(Context c,boolean inset){ThemeSpec.Palette colors=Ui.colors(c);return Ui.shape(c,inset?colors.well:colors.surface,inset?10:18,colors.line);}
 static TextView text(Context c,String text,float size,int color,boolean mono){TextView v=Ui.text(c,text,Math.round(size),color);v.setTypeface(Typeface.create(mono?"monospace":"sans-serif",Typeface.NORMAL));v.setIncludeFontPadding(false);return v;}
 static TextView caps(Context c,String text){TextView v=text(c,text,12,muted(c),false);v.setTypeface(Typeface.create("sans-serif-medium",0));return v;}
 static TextView chip(Context c,String text){if(ThemeLibrary.index(c)<0){TextView plain=CurvePageUi.text(c,text,11,Ui.colors(c).secondary,false);plain.setPadding(Ui.dp(c,9),Ui.dp(c,5),Ui.dp(c,9),Ui.dp(c,5));plain.setBackground(Ui.shape(c,Ui.colors(c).well,10,Ui.colors(c).line));return plain;}TextView v=text(c,text,11,cyan(c),true);v.setGravity(Gravity.CENTER);v.setPadding(Ui.dp(c,10),Ui.dp(c,5),Ui.dp(c,10),Ui.dp(c,5));v.setBackground(Ui.shape(c,ThemeLibrary.index(c)>=0?Accent.mix(background(c),cyan(c),.16f):Ui.light(c)?0xffddf2f4:0xff163139,20,ThemeLibrary.index(c)>=0?cyan(c):Ui.light(c)?0xff9fcdd1:0xff2a6269));return v;}
 static Button action(Context c,String label,int kind){Button button=Ui.button(c,label,kind==1);button.setTextSize(13);button.setPadding(Ui.dp(c,10),Ui.dp(c,8),Ui.dp(c,10),Ui.dp(c,8));if(kind==2){ThemeSpec.Palette p=Ui.colors(c);int fill=Accent.mix(p.well,p.error,.06f),red=ColorMath.readable(p.error,fill);button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22cc7777),Ui.shape(c,fill,8,Accent.mix(p.line,red,.4f)),null));button.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[0]},new int[]{p.disabled,red}));}return button;}
 static void icon(Button button,int kind){Drawable icon=new Drawable(){final Paint p=new Paint(3);public void draw(Canvas canvas){Rect b=getBounds();int save=canvas.save();canvas.translate(b.left,b.top);canvas.scale(b.width()/24f,b.height()/24f);p.setColor(button.getCurrentTextColor());p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);if(kind==0){Path line=new Path();line.moveTo(4,3);line.lineTo(17,3);line.lineTo(21,7);line.lineTo(21,21);line.lineTo(3,21);line.lineTo(3,3);canvas.drawPath(line,p);canvas.drawRect(7,3,16,9,p);canvas.drawRect(7,14,17,21,p);}else{canvas.drawLine(4,6,20,6,p);canvas.drawRect(9,3,15,6,p);Path line=new Path();line.moveTo(6,7);line.lineTo(7,21);line.lineTo(17,21);line.lineTo(18,7);canvas.drawPath(line,p);canvas.drawLine(10,10,10,17,p);canvas.drawLine(14,10,14,17,p);}canvas.restoreToCount(save);}public void setAlpha(int value){}public void setColorFilter(ColorFilter filter){}public int getOpacity(){return PixelFormat.TRANSLUCENT;}};icon.setBounds(0,0,Ui.dp(button.getContext(),16),Ui.dp(button.getContext(),16));button.setCompoundDrawablesRelative(icon,null,null,null);button.setCompoundDrawablePadding(Ui.dp(button.getContext(),6));}
 static void pair(LinearLayout row,View a,View b,float first,int height){for(View view:new View[]{a,b}){view.setMinimumHeight(Ui.dp(row.getContext(),height));if(view instanceof TextView)((TextView)view).setMinHeight(Ui.dp(row.getContext(),height));}LinearLayout.LayoutParams one=new LinearLayout.LayoutParams(0,-1,first),two=new LinearLayout.LayoutParams(0,-1,1);one.setMarginEnd(Ui.dp(row.getContext(),7));row.addView(a,one);row.addView(b,two);}
 private CurvePageUi(){}
}
