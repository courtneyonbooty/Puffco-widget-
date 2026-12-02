package com.zeus.peakwidget;
public class ThemeSpecTest {
 public static void main(String[] args){if(!ThemeSpec.light("light",true)||ThemeSpec.light("dark",false)||ThemeSpec.light("system",true)||!ThemeSpec.light("system",false)||ThemeSpec.light("unknown",false))throw new AssertionError("Theme resolution");for(ThemeSpec.Palette p:new ThemeSpec.Palette[]{ThemeSpec.DARK,ThemeSpec.LIGHT}){if(p.ink==p.bg||p.action==p.actionInk)throw new AssertionError("Theme roles");}System.out.println("PASS: theme choices and palette roles");}
}
