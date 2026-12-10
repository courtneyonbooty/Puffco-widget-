package com.zeus.peakwidget;

public final class FrameCadenceTest {
    static int checks;
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);checks++;}
    public static void main(String[] args){
        for(int hz:new int[]{60,120}){FrameCadence c=new FrameCadence();int frames=0;for(int i=0;i<hz;i++)if(c.advance(i*1_000_000_000L/hz,FrameCadence.SIXTY_HZ))frames++;check(frames==60,"60 draws per second on "+hz+"Hz display");}
        FrameCadence c=new FrameCadence();check(c.advance(0,FrameCadence.SIXTY_HZ),"First frame is immediate");check(!c.advance(4_000_000,FrameCadence.SIXTY_HZ),"Unrelated invalidations do not add frames");check(c.advance(16_666_667,FrameCadence.SIXTY_HZ),"Work time is not appended to deadline");check(c.advance(200_000_000,FrameCadence.SIXTY_HZ),"Late frame skips missed deadlines");check(!c.advance(201_000_000,FrameCadence.SIXTY_HZ),"No catch-up burst");c.reset();check(c.advance(201_000_000,FrameCadence.SIXTY_HZ),"Resume is immediate");
        System.out.println("PASS: "+checks+" display cadence, work-time and missed-frame checks");
    }
}
