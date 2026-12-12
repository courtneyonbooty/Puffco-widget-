package com.zeus.peakwidget;

import java.nio.file.*;
import java.util.regex.*;

public final class ControlPaletteTest {
    static int cases;
    static int[] read(String source,String field) {
        Matcher m=Pattern.compile("int\\[\\] "+field+" = \\{([^}]+)").matcher(source);
        if (!m.find()) throw new AssertionError(field);
        String[] parts=m.group(1).split(",");
        int[] values=new int[parts.length];
        for(int i=0;i<parts.length;i++) values[i]=Integer.parseInt(parts[i].trim());
        return values;
    }
    static void check(boolean ok, int bg,int color){
        if(!ok) throw new AssertionError(Integer.toHexString(color)+" against "+Integer.toHexString(bg));
    }
    static void colors(ThemeSpec.Palette p){
        int start=ButtonColors.session(p,false), stop=ButtonColors.session(p,true);
        for (int color:new int[]{start,stop}) {
            check(ColorMath.contrast(color,p.bg)>=3,p.bg,color);
            check(ColorMath.contrast(color,ButtonColors.on(color))>=4.5,p.bg,color);
        }
        check(ButtonColors.on(start)==0xffffffff,p.bg,start);
        check(ButtonColors.on(stop)==0xff000000,p.bg,stop);
        check(ColorMath.luminance(stop)>ColorMath.luminance(start),start,stop);
        cases++;
    }
    static void preview(ThemeSpec.Palette p,int start,int stop){
        check(ButtonColors.session(p,false)==start,p.bg,start);
        check(ButtonColors.session(p,true)==stop,p.bg,stop);
    }
    public static void main(String[] args)throws Exception{
        String src=new String(Files.readAllBytes(Paths.get("src/com/zeus/peakwidget/ThemeLibrary.java")),"UTF-8");
        int[] bg=read(src,"BG"),accent=read(src,"ACCENT");
        for (int i=0;i<bg.length;i++) {
            ThemeSpec.Palette p=new ThemeSpec.Palette(bg[i],0,0,0,0,0,0,accent[i],0,0);
            colors(p);
            for(int motion:MotionSpec.ACCENTS) colors(ButtonColors.apply(p,motion));
        }
        for (ThemeSpec.Palette p:new ThemeSpec.Palette[]{ThemeSpec.DARK,ThemeSpec.LIGHT}){
            colors(p);
            for (int motion:MotionSpec.ACCENTS) colors(ButtonColors.apply(p,motion));
        }
        preview(ThemeSpec.DARK,0xff696969,0xfff3f3f0);
        preview(ButtonColors.apply(ThemeSpec.DARK,0xff60a5fa),0xff265fc8,0xff60a5fa);
        preview(ButtonColors.apply(ThemeSpec.DARK,0xffc084fc),0xff7e43bf,0xffcb93ff);
        preview(ButtonColors.apply(ThemeSpec.DARK,0xff00f2fe),0xff007989,0xff43f5ff);
        preview(ButtonColors.apply(ThemeSpec.DARK,0xfffbbf24),0xff9a5c00,0xffffca3c);
        preview(ButtonColors.apply(ThemeSpec.LIGHT,0xff0277b6),0xff005487,0xff008aca);
        System.out.println("PASS: "+cases+" combinations of Control backgrounds and accents plus all six preview pairs");
    }
}
