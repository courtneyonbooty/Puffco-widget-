package com.zeus.peakwidget;
public final class WidgetSizingTest {
 static int checks;static void check(float w,float h,int expected){checks++;if(WidgetPlan.of(w,h,1).type!=expected)throw new AssertionError(w+"x"+h+" got "+WidgetPlan.name(WidgetPlan.of(w,h,1).type));}
 public static void main(String[] args){
        for(int h:new int[]{96,240,420,700})if(WidgetPlan.quick(350,h,1).type!=WidgetPlan.STRIP)throw new AssertionError("Quick start must remain a strip when resized vertically");
        if(WidgetPlan.quick(140,240,1).type!=WidgetPlan.MINI)throw new AssertionError("Narrow quick widget must retain a usable Start");
check(180,190,WidgetPlan.SMALL);check(350,96,WidgetPlan.STRIP);check(320,240,WidgetPlan.COMPACT);check(340,320,WidgetPlan.MEDIUM);check(340,420,WidgetPlan.SQUARE);check(340,560,WidgetPlan.PORTRAIT);check(340,700,WidgetPlan.TALL);check(600,330,WidgetPlan.WIDE);check(140,64,WidgetPlan.MINI);check(700,700,WidgetPlan.SQUARE);check(600,200,WidgetPlan.STRIP);check(320,221,WidgetPlan.SMALL);check(320,222,WidgetPlan.COMPACT);for(float scale:new float[]{1,1.3f,1.6f})for(int w=130;w<=800;w+=17)for(int h=64;h<=850;h+=19){WidgetPlan a=WidgetPlan.of(w,h,scale),b=WidgetPlan.of(w,h,scale);if(a.type!=b.type||a.ring<44||a.ring>280||a.button<48||a.tiles<48)throw new AssertionError("bounds");checks++;}System.out.println("PASS: "+checks+" eight-family, aspect-ratio, intermediate-resize and font policy checks");}
}
