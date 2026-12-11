package com.zeus.peakwidget;

import android.graphics.*;

/** Original scalable Peak Pro illustration, showing the four exposed light regions. */
final class DeviceLightModel {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body=new Path(),glass=new Path(),foot=new Path();
    private final RectF oval=new RectF();
    DeviceLightModel(){
        glass.moveTo(56,134);glass.cubicTo(40,128,44,108,52,81);glass.cubicTo(58,59,59,31,60,15);glass.cubicTo(60,5,78,5,79,15);glass.cubicTo(78,39,78,60,86,82);glass.cubicTo(98,112,99,128,83,134);glass.close();
        body.moveTo(53,132);body.cubicTo(57,125,89,125,96,136);body.lineTo(123,195);body.cubicTo(129,219,27,219,32,195);body.lineTo(48,143);body.close();
        foot.moveTo(33,198);foot.cubicTo(50,210,107,211,123,198);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    private void fill(Canvas c,Path path,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawPath(path,p);}
    private void stroke(Canvas c,Path path,int color,float width){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(color);c.drawPath(path,p);}
    static int sample(int mode,int base,long millis,double audio,double position){
        if(mode==7){double phase=position-millis/5200d;double glow=.08+.92*Math.pow((1+Math.cos(phase*2*Math.PI))/2,3);return ThermalPalette.scale(base,glow);}
        if(mode==5)return ThermalPalette.scale(base,.55+.45*(Math.sin(millis*Math.PI/2600d)+1)/2);
        DeviceEffects.Frame f=DeviceEffects.custom(mode)||mode==101?DeviceEffects.frame(mode,millis,base,audio):new DeviceEffects.Frame(base,1);
        return ThermalPalette.scale(f.rgb,f.intensity);
    }
    void draw(Canvas c,float width,float height,int mode,int base,long millis,double audio,int cap){
        cap=Math.max(0,Math.min(255,cap));float scale=Math.min(width/188f,height/228f);int save=c.save();c.translate((width-160*scale)/2,(height-220*scale)/2);c.scale(scale,scale);
        int rgb=sample(mode,base,millis,audio,.18),lit=0xff000000|ThermalPalette.scale(rgb,cap/255d);
        fill(c,glass,0xff19232a);int clip=c.save();c.clipPath(glass);
        p.setStyle(Paint.Style.FILL);p.setColor(lit);p.setAlpha(35);c.drawRect(35,8,104,140,p);p.setAlpha(85);oval.set(39,84,101,152);c.drawOval(oval,p);p.setAlpha(255);c.restoreToCount(clip);
        stroke(c,glass,0xff73828a,1.2f);p.setColor(0xffacb7bb);p.setAlpha(85);p.setStrokeWidth(1);c.drawLine(63,22,61,73,p);c.drawLine(71,83,63,123,p);c.drawLine(76,85,83,122,p);p.setAlpha(255);
        fill(c,body,0xff242629);stroke(c,body,0xff565a5e,1.2f);
        clip=c.save();c.clipPath(body);p.setStyle(Paint.Style.FILL);p.setColor(lit);p.setAlpha(48);c.drawRect(26,138,129,215,p);p.setAlpha(255);
        for(int i=0;i<32;i++){
            int color=0xff000000|ThermalPalette.scale(mode==7?sample(mode,base,millis,audio,i/32d):rgb,cap/255d);
            p.setColor(color);p.setAlpha(95);c.drawRect(29+i*3,161,33+i*3,185,p);
            p.setAlpha(255);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);oval.set(32,190,124,213);c.drawArc(oval,i*11.25f,12,false,p);p.setStyle(Paint.Style.FILL);
        }
        c.restoreToCount(clip);stroke(c,foot,0xff72767b,.8f);
        p.setStyle(Paint.Style.FILL);p.setColor(0xff111417);c.drawCircle(77,177,8,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor(lit);c.drawCircle(77,177,5,p);
        // The chamber stays unlit; illumination is confined to the supported regions.
        p.setStyle(Paint.Style.FILL);p.setColor(0xff454b50);oval.set(103,129,139,164);c.drawRoundRect(oval,8,8,p);p.setColor(0xff14191e);oval.set(101,125,140,139);c.drawOval(oval,p);p.setColor(0xff656f77);oval.set(114,116,126,132);c.drawRoundRect(oval,4,4,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0xff818b92);oval.set(103,129,139,164);c.drawRoundRect(oval,8,8,p);
        c.restoreToCount(save);p.setStyle(Paint.Style.FILL);p.setAlpha(255);
    }
}
