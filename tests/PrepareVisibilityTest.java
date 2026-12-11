package com.zeus.peakwidget;
public final class PrepareVisibilityTest {
    static int checks;
    static void expect(boolean expected,boolean connected,boolean draft,boolean running,boolean pending,boolean readable,boolean profile,boolean idle,boolean needed){checks++;if(PrepareVisibility.show(connected,draft,running,pending,readable,profile,idle,needed)!=expected)throw new AssertionError("Prepare visibility "+checks);}
    public static void main(String[] args){
        expect(true,true,true,false,false,false,false,false,false);
        expect(true,true,true,false,false,false,true,true,false);
        expect(true,true,true,false,false,true,false,true,false);
        expect(true,true,true,false,false,true,true,true,true);
        expect(true,true,true,false,true,true,true,true,false);
        expect(true,true,true,false,false,true,true,false,false);
        expect(false,true,true,false,false,true,true,true,false);
        expect(false,false,true,false,false,false,false,false,true);
        expect(false,true,false,false,false,true,true,true,true);
        expect(false,true,true,true,false,true,true,false,true);
        System.out.println("PASS: "+checks+" connected/stale/loading/pending/prepared curve action checks");
    }
}
