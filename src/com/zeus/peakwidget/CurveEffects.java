package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.*;

/** Native procedural curve skins. Decoration never changes the canonical curve or device I/O. */
final class CurveEffects {
 static final int[] COOL={0xff00f2fe,0xff38bdf8,0xffff2a6d,0xff7dd3fc,0xff22d3ee,0xffc084fc,0xffff5500,0xff4ade80,0xffa78bfa,0xfffb923c,0xff38bdf8,0xffa855f7};
 static final int[] HOT ={0xffff7a00,0xfff472b6,0xff05d9e8,0xffff4500,0xff38bdf8,0xff38bdf8,0xffffbe0b,0xfffacc15,0xff60a5fa,0xffef4444,0xff60a5fa,0xffec4899};
 static boolean animated(int style){return style>0&&style<10;}
 static int accent(int style,Context c){return style==0?ThemeLibrary.accent(c):COOL[Math.max(0,Math.min(11,style))];}
 static int hot(int style,Context c){int i=ThemeLibrary.index(c);return style==0?(i>=0?ThemeLibrary.HOT[i]:0xffff8817):HOT[Math.max(0,Math.min(11,style))];}
 static void backdrop(Canvas c,Context context,int style,RectF box,float phase){
  if(style==0)return;Paint p=new Paint(3);float d=context.getResources().getDisplayMetrics().density,w=box.width(),h=box.height(),t=phase*6.283185f;int cool=accent(style,context),hot=hot(style,context);boolean light=Ui.light(context);int save=c.save();c.clipRect(box);
  p.setColor((cool&0xffffff)|(light?0x14000000:0x25000000));
  if(style==2){
   float horizon=box.top+h*.56f;p.setShader(new LinearGradient(0,box.top,0,horizon,new int[]{0xff371046,0xffbe296c,0xffffa240},null,Shader.TileMode.CLAMP));c.drawCircle(box.centerX()+w*.08f,horizon,w*.13f,p);p.setShader(null);p.setColor(0xcc05d9e8);p.setStrokeWidth(d*.6f);for(int i=-5;i<=5;i++)c.drawLine(box.centerX()+i*w*.04f,horizon,box.centerX()+i*w*.25f,box.bottom,p);for(int i=0;i<9;i++){float y=horizon+(h-h*.56f)*(float)Math.pow((i+phase*.6f)/9f,2);c.drawLine(box.left,y,box.right,y,p);}
  }else if(style==10){p.setColor(light?0x5573a6bf:0x4040aaff);p.setStrokeWidth(.6f*d);for(float x=box.left;x<box.right;x+=12*d)c.drawLine(x,box.top,x,box.bottom,p);for(float y=box.top;y<box.bottom;y+=12*d)c.drawLine(box.left,y,box.right,y,p);
  }else if(style==5){p.setColor(cool);p.setStrokeWidth(d);p.setStyle(Paint.Style.STROKE);for(int j=0;j<3;j++){Path bolt=new Path();float bx=box.left+w*(j+.45f)/3;bolt.moveTo(bx,box.top);for(int k=1;k<=9;k++)bolt.lineTo(bx+(float)Math.sin(k*7+j*3+t*3)*9*d,box.top+h*k/10);c.drawPath(bolt,p);}p.setStyle(Paint.Style.FILL);
  }else if(style==4){p.setColor((cool&0xffffff)|0x24000000);for(int j=0;j<4;j++){Path ray=new Path();ray.moveTo(box.left+w*(j+.3f)/4,box.top);ray.lineTo(box.left+w*(j-.5f)/4,box.bottom);ray.lineTo(box.left+w*(j+.6f)/4,box.bottom);ray.close();c.drawPath(ray,p);}p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d);p.setColor((cool&0xffffff)|0x99000000);for(int i=0;i<16;i++){float f=(i*.173f+phase)%1,x=box.left+w*((i*.317f)%1),y=box.bottom-h*f;c.drawCircle(x,y,(2+(i%4)*1.5f)*d,p);}p.setStyle(Paint.Style.FILL);
  }else if(style==6||style==9){for(int i=0;i<14;i++){float f=(i*.137f+phase)%1,x=box.left+w*((i*.367f)%1),y=box.bottom-h*f;p.setColor(((i%2==0?hot:cool)&0xffffff)|0x60000000);if(style==6){p.setShader(new RadialGradient(x,y,(6+i%4*3)*d,new int[]{0xaaff8a00,0x00ff3300},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,(6+i%4*3)*d,p);p.setShader(null);}else c.drawCircle(x,y,(1+i%3)*d,p);}if(style==9){p.setColor(0x187d93a6);for(int i=0;i<3;i++)c.drawOval(box.left-w*.2f,box.top+h*(.1f+i*.25f)+(float)Math.sin(t+i)*10*d,box.right+w*.1f,box.top+h*(.45f+i*.25f),p);}
  }else if(style==3){for(int i=0;i<13;i++){float x=box.left+w*i/12,y=box.bottom-h*((i*.17f+phase)%1);p.setColor(x<box.centerX()?0x997dd3fc:0x99ff6700);if(x<box.centerX()){star(c,p,x,y,3*d);c.drawLine(x-4*d,y,x+4*d,y,p);}else{Path flame=new Path();flame.moveTo(x,y-9*d);flame.cubicTo(x+8*d,y,x+5*d,y+7*d,x,y+7*d);flame.cubicTo(x-5*d,y+7*d,x-6*d,y+2*d,x,y-9*d);c.drawPath(flame,p);}}}
  else if(style==1||style==8){for(int i=0;i<23;i++){float x=box.left+w*((i*.618f)%1),y=box.top+h*((i*.317f)%1);p.setColor((i%2==0?cool:hot)&0xffffff|0x99000000);float r=(.7f+(float)Math.abs(Math.sin(t+i)))*d;if(style==8&&i%4==0)star(c,p,x,y,r*2);else c.drawCircle(x,y,r,p);}if(style==1){float x=box.left+w*phase,y=box.top+h*.35f;p.setShader(new LinearGradient(x-35*d,y,x,y,new int[]{0x0038bdf8,0xbb38bdf8},null,Shader.TileMode.CLAMP));c.drawOval(x-35*d,y-2*d,x,y+2*d,p);p.setShader(null);p.setColor(Color.WHITE);star(c,p,x,y,5*d);}}
  c.restoreToCount(save);
 }
 static void node(Canvas c,Context context,int style,float x,float y,float radius,float phase,boolean selected){
  Paint p=new Paint(3);float d=context.getResources().getDisplayMetrics().density,t=phase*6.283185f;int cool=accent(style,context),hot=hot(style,context);p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x,y,radius*2.6f,new int[]{(hot&0xffffff)|0x65000000,hot&0xffffff},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,radius*2.6f,p);p.setShader(null);
  if(style==10){p.setStyle(Paint.Style.STROKE);p.setColor(cool);p.setStrokeWidth(d*1.4f);c.drawRect(x-radius*.65f,y-radius*.65f,x+radius*.65f,y+radius*.65f,p);c.drawLine(x-radius,y,x+radius,y,p);c.drawLine(x,y-radius,x,y+radius,p);return;}
  if(style==11){p.setColor(cool);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d*1.7f);Path diamond=new Path();diamond.moveTo(x,y-radius);diamond.lineTo(x+radius,y);diamond.lineTo(x,y+radius);diamond.lineTo(x-radius,y);diamond.close();c.drawPath(diamond,p);p.setStyle(Paint.Style.FILL);p.setColor(hot);c.drawCircle(x,y,radius*.24f,p);return;}
  if(style==7){p.setColor(cool);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d*1.4f);c.drawOval(x-radius*1.8f,y-radius*.3f,x-radius*.3f,y+radius*.3f,p);p.setStyle(Paint.Style.FILL);for(int i=0;i<5;i++){float a=t*.2f+i*1.2566f;p.setColor(i%2==0?0xfffacc15:0xff7dd3fc);c.drawCircle(x+(float)Math.cos(a)*radius*.55f,y+(float)Math.sin(a)*radius*.55f,radius*.43f,p);}p.setColor(0xffffa522);c.drawCircle(x,y,radius*.32f,p);return;}
  if(style==8){p.setColor(Color.WHITE);star(c,p,x,y,radius);p.setColor(hot);c.drawCircle(x,y,radius*.3f,p);return;}
  p.setColor(Ui.light(context)?0xfff7fbfd:0xff0c111b);c.drawCircle(x,y,radius,p);p.setShader(new LinearGradient(x,y-radius,x,y+radius,cool,hot,Shader.TileMode.CLAMP));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d*(selected?2.8f:1.8f));c.drawCircle(x,y,radius,p);p.setShader(null);p.setStyle(Paint.Style.FILL);
  if(style==4){p.setColor(0x88a5f3fc);c.drawCircle(x-radius*.25f,y-radius*.28f,radius*.24f,p);p.setColor(0x5505d9e8);c.drawCircle(x+radius*.15f,y+radius*.2f,radius*.45f,p);}
  else if(style==1){p.setColor(0xffeefaff);c.drawOval(x-radius*.6f,y-radius*.2f,x+radius*.6f,y+radius*.2f,p);p.setColor(hot);c.drawCircle(x,y,radius*.35f,p);}
  else if(style==2){p.setShader(new LinearGradient(x,y-radius,x,y+radius,0xffffb830,0xffff2a6d,Shader.TileMode.CLAMP));c.drawCircle(x,y,radius*.7f,p);p.setShader(null);p.setColor(0xff05d9e8);for(int i=0;i<3;i++)c.drawRect(x-radius*.65f,y+i*radius*.2f,x+radius*.65f,y+i*radius*.2f+d*.5f,p);}
  else if(style==3){p.setColor(0xffb8ecff);Path drop=new Path();drop.moveTo(x,y-radius*.75f);drop.cubicTo(x+radius,y+radius*.4f,x,y+radius,x-radius*.5f,y+radius*.35f);drop.close();c.drawPath(drop,p);}
  else if(style==5){p.setColor(cool);Path bolt=new Path();bolt.moveTo(x+radius*.2f,y-radius*.8f);bolt.lineTo(x-radius*.4f,y);bolt.lineTo(x+radius*.2f,y);bolt.lineTo(x-radius*.2f,y+radius*.8f);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d*1.3f);c.drawPath(bolt,p);p.setStyle(Paint.Style.FILL);}
  else {p.setColor(hot);c.drawCircle(x,y,radius*.45f,p);p.setColor(0xfffff2be);c.drawCircle(x-radius*.12f,y-radius*.12f,radius*.2f,p);}
 }
 private static void star(Canvas c,Paint p,float x,float y,float radius){Path path=new Path();for(int i=0;i<8;i++){double a=i*Math.PI/4;float r=i%2==0?radius:radius*.22f,px=x+(float)Math.cos(a)*r,py=y+(float)Math.sin(a)*r;if(i==0)path.moveTo(px,py);else path.lineTo(px,py);}path.close();c.drawPath(path,p);}
 private CurveEffects(){}
}
