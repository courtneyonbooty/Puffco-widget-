package com.zeus.peakwidget;
import java.util.Arrays;

public final class AppMotionTest {
    static int checks;
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    static void near(double actual,double expected,String m){check(Math.abs(actual-expected)<.00001,m);}
    public static void main(String[] args){
        AppMotionClock clock=new AppMotionClock();
        near(clock.update(1000,true,1),4,"Reference starts at four seconds");
        near(clock.update(2000,true,1),5,"Normal advances actual elapsed time");
        near(clock.update(3000,false,1),6,"Pause accounts for final foreground interval");
        near(clock.update(13000,false,1),6,"Hidden time does not advance");
        near(clock.update(14000,true,1),6,"Resume preserves phase");
        near(clock.update(15000,true,2),7,"Speed change preserves existing phase");
        near(clock.update(17000,true,2),10,"Fast changes subsequent advancement");
        near(clock.update(18000,true,0),11.5,"Slow selection does not rescale elapsed time");
        near(clock.update(19000,true,0),12.1,"Slow advances proportionally");
        int[] first=new int[96*176],later=new int[first.length],repeat=new int[first.length],warm=new int[first.length];
        SmokeNoise.frame(first,4,false);SmokeNoise.frame(later,6,false);SmokeNoise.frame(repeat,4,false);SmokeNoise.frame(warm,4,true);
        check(Arrays.equals(first,repeat),"Smoke has repeatable visual comparison frames");
        check(!Arrays.equals(first,later),"Cool smoke changes shape over time");
        check(!Arrays.equals(first,warm),"Ember and Lunar retain distinct colours");
        int min=255,max=0,moving=0;
        for(int i=0;i<first.length;i++){int alpha=first[i]>>>24;min=Math.min(min,alpha);max=Math.max(max,alpha);if(first[i]!=later[i])moving++;}
        check(max<=147,"Smoke remains translucent across every pixel");
        check(max-min>40,"Smoke contains real wisps and clear gaps");
        check(moving>first.length/2,"Movement covers the background rather than one tiny spot");
        int[] thumbnail=new int[48*88];SmokeNoise.frame(thumbnail,4,false,48,88);boolean sameGeometry=true;
        for(int y=0;y<88;y++)for(int x=0;x<48;x++)sameGeometry&=thumbnail[y*48+x]==first[y*2*96+x*2];
        check(sameGeometry,"Thumbnail sampling preserves the same normalised smoke field");
        int[] unblurred=thumbnail.clone();SmokeNoise.soften(thumbnail,new int[thumbnail.length*4],new int[thumbnail.length*4],48,88);
        check(!Arrays.equals(unblurred,thumbnail),"Reduced-resolution texture still receives a real premultiplied blur");
        System.out.println("PASS: "+checks+" motion phase, lifecycle, speed and organic smoke checks");
    }
}
