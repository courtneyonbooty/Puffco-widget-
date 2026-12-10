package com.zeus.peakwidget;
import java.nio.file.*;import java.util.*;import java.util.regex.*;
public final class ButtonColorsTest {
    static int checks;
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    public static void main(String[] args)throws Exception{
        String source=new String(Files.readAllBytes(Paths.get("src/com/zeus/peakwidget/ThemeLibrary.java")),"UTF-8");Matcher matcher=Pattern.compile("int\\[\\] ACCENT = \\{([^}]+)").matcher(source);check(matcher.find(),"All static palette accents are included");ArrayList<Integer> colors=new ArrayList<>();for(String token:matcher.group(1).split(","))colors.add(Integer.parseInt(token.trim()));for(int color:MotionSpec.ACCENTS)colors.add(color);
        for(ThemeSpec.Palette base:new ThemeSpec.Palette[]{ThemeSpec.DARK,ThemeSpec.LIGHT})for(int accent:colors){ThemeSpec.Palette themed=ButtonColors.apply(base,accent);check(themed.action==accent,"Primary action adopts its theme accent");check(themed.well!=base.well,"Secondary buttons adopt a tint");check(ColorMath.contrast(themed.action,themed.actionInk)>=4.5,"Primary text keeps AA contrast");check(ColorMath.contrast(themed.ink,themed.well)>=4.5,"Selected and secondary text keep AA contrast");check(ColorMath.contrast(ButtonColors.text(themed.action,themed.bg),themed.bg)>=4.5,"Quiet row actions remain readable");}
        System.out.println("PASS: "+checks+" static/animated button colour, role and text contrast checks");
    }
}
