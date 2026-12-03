package com.zeus.peakwidget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

/** Native rendering of the supplied full-page curve reference. */
final class CurvePageUi {
 static int ink(Context c){return Ui.light(c)?0xff162a35:0xffeef9fc;}
 static int muted(Context c){return Ui.light(c)?0xff586b79:0xff9395a8;}
 static int cyan(Context c){return Ui.light(c)?0xff007780:0xff52e6ee;}
 static int orange(Context c){return Ui.light(c)?0xffb34600:0xffff8a14;}
 static int line(Context c){return Ui.light(c)?0xffc9d7df:0xff2a2b3c;}
 static GradientDrawable panel(Context c,boolean inset){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,Ui.light(c)?new int[]{0xfff7fbfd,0xffedf3fa}:inset?new int[]{0xff0b0c15,0xff111421}:new int[]{0xff17131c,0xff111628});d.setCornerRadius(Ui.dp(c,inset?14:20));d.setStroke(Ui.dp(c,1),line(c));return d;}
 static TextView text(Context c,String text,float size,int color,boolean mono){TextView v=Ui.text(c,text,Math.round(size),color);v.setTypeface(Typeface.create(mono?"monospace":"sans-serif",Typeface.NORMAL));v.setIncludeFontPadding(false);return v;}
 static TextView caps(Context c,String text){TextView v=text(c,text,10,muted(c),false);v.setTypeface(Typeface.create("sans-serif-medium",0));v.setLetterSpacing(.07f);return v;}
 static TextView chip(Context c,String text){TextView v=text(c,text,11,cyan(c),true);v.setGravity(Gravity.CENTER);v.setPadding(Ui.dp(c,10),Ui.dp(c,5),Ui.dp(c,10),Ui.dp(c,5));v.setBackground(Ui.shape(c,Ui.light(c)?0xffddf2f4:0xff163139,20,Ui.light(c)?0xff9fcdd1:0xff2a6269));return v;}
 static Button action(Context c,String label,int kind){Button b=Ui.button(c,label,false);b.setTextSize(13);b.setTypeface(Typeface.create("sans-serif-medium",0));b.setPadding(Ui.dp(c,8),Ui.dp(c,8),Ui.dp(c,8),Ui.dp(c,8));int foreground=kind==1?Color.WHITE:kind==2?(Ui.light(c)?0xffb33245:0xffff7388):ink(c);b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[0]},new int[]{Ui.light(c)?0xff7b8491:0xff746879,foreground}));StateListDrawable states=new StateListDrawable();states.addState(new int[]{-android.R.attr.state_enabled},Ui.shape(c,Ui.light(c)?0xffe6e8ee:0xff211822,14,line(c)));GradientDrawable enabled=kind==1?new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xffff9000,0xffff4c00}):panel(c,true);enabled.setCornerRadius(Ui.dp(c,14));if(kind==2)enabled.setStroke(Ui.dp(c,1),Ui.light(c)?0xffd897a2:0xff693441);states.addState(new int[0],enabled);b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),states,null));return b;}
 static void icon(Button button,int kind){Drawable icon=new Drawable(){final Paint p=new Paint(3);public void draw(Canvas canvas){Rect b=getBounds();int save=canvas.save();canvas.translate(b.left,b.top);canvas.scale(b.width()/24f,b.height()/24f);p.setColor(button.getCurrentTextColor());p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);if(kind==0){Path line=new Path();line.moveTo(4,3);line.lineTo(17,3);line.lineTo(21,7);line.lineTo(21,21);line.lineTo(3,21);line.lineTo(3,3);canvas.drawPath(line,p);canvas.drawRect(7,3,16,9,p);canvas.drawRect(7,14,17,21,p);}else{canvas.drawLine(4,6,20,6,p);canvas.drawRect(9,3,15,6,p);Path line=new Path();line.moveTo(6,7);line.lineTo(7,21);line.lineTo(17,21);line.lineTo(18,7);canvas.drawPath(line,p);canvas.drawLine(10,10,10,17,p);canvas.drawLine(14,10,14,17,p);}canvas.restoreToCount(save);}public void setAlpha(int value){}public void setColorFilter(ColorFilter filter){}public int getOpacity(){return PixelFormat.TRANSLUCENT;}};icon.setBounds(0,0,Ui.dp(button.getContext(),16),Ui.dp(button.getContext(),16));button.setCompoundDrawablesRelative(icon,null,null,null);button.setCompoundDrawablePadding(Ui.dp(button.getContext(),6));}
 static void pair(LinearLayout row,View a,View b,float first,int height){LinearLayout.LayoutParams one=new LinearLayout.LayoutParams(0,Ui.dp(row.getContext(),height),first),two=new LinearLayout.LayoutParams(0,Ui.dp(row.getContext(),height),1);one.setMarginEnd(Ui.dp(row.getContext(),7));row.addView(a,one);row.addView(b,two);}
 private CurvePageUi(){}
}
