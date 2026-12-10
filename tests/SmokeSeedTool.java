package com.zeus.peakwidget;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Repeatable first-frame assets from the same live smoke field. --check verifies every pixel. */
public final class SmokeSeedTool {
    public static void main(String[] args)throws Exception{
        boolean check=args.length>0&&args[0].equals("--check");
        for(int width:new int[]{96,48})for(boolean warm:new boolean[]{false,true}){
            int height=width==96?176:88;int[] pixels=new int[width*height];SmokeNoise.frame(pixels,4,warm,width,height);SmokeNoise.soften(pixels,new int[pixels.length*4],new int[pixels.length*4],width,height);
            File file=new File("assets/motion/"+(warm?"ember":"mist")+"-"+width+".png");
            if(check){BufferedImage read=ImageIO.read(file);if(read.getWidth()!=width||read.getHeight()!=height||!Arrays.equals(pixels,read.getRGB(0,0,width,height,null,0,width)))throw new AssertionError("Initial texture differs from live field: "+file);}
            else{BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);image.setRGB(0,0,width,height,pixels,0,width);ImageIO.write(image,"png",file);}
        }
        System.out.println(check?"PASS: all four first-frame smoke textures exactly match the live field":"Generated four exact first-frame smoke textures");
    }
}
