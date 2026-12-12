package com.zeus.peakwidget;

public final class VerticalPlanTest {
    private static int checks;
    private static void check(boolean valid, String what) {
        if (!valid) throw new AssertionError(what);
        checks++;
    }

    private static void time(int state, boolean readable, boolean curve, float duration, float elapsed,
                             String label, int progress) {
        VerticalPlan.Clock clock = new VerticalPlan.Clock(readable, state, curve, 90, 45, duration, elapsed, 60);
        check(clock.text().equals(label) && clock.progress == progress, clock.text() + " " + clock.progress);
    }

    public static void main(String[] args) {
        for (int[] grid : new int[][]{{76,86},{56,72},{68,84},{98,114},{110,126},{124,140}}) {
            for (int row = 1; row <= 5; row++) {
                int height = grid[0] + grid[1] * (row - 1);
                check(new VerticalPlan(76,height,grid[0]).rows == row, "row " + row + " at " + height);
            }
        }
        for (int i=0;i<5;i++)
            check(new VerticalPlan(76,76+86*i,0).rows == i+1, "unmeasured grid");
        for (int width : new int[]{40,48,54,64,76,94,120}) {
            int last = 0;
            for (int h=40;h<=720;h++) {
                VerticalPlan p = new VerticalPlan(width,h,64);
                int fixed = new int[]{0,0,62,89,121,277}[p.rows];
                check(p.rows>=last && p.rows<=5 && p.ring+fixed<=h && p.ring<=width
                         && p.controlWidth<=width && p.controlWidth>=Math.min(48,width), width+"x"+h);
                last = p.rows;
            }
        }
        time(5,true,false,Float.NaN,Float.NaN,"01:00",0);
        time(7,true,false,0,0,"01:00",0);
        time(8,true,false,60,36,"00:24",600);
        time(8,true,true,60,36,"00:45",500);
        time(8,true,false,60,61,"00:00",1000);
        time(8,false,true,60,36,"—",0);
        time(8,true,false,60,Float.NaN,"—",0);
        time(9,true,false,60,60,"—",0);
        time(5,false,false,60,60,"—",0);
        System.out.println("PASS: "+checks+" vertical widget sizing and countdown checks");
    }
}
