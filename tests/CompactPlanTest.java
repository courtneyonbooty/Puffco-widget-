package com.zeus.peakwidget;

public final class CompactPlanTest {
    static int checks;
    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        for (int[] grid : new int[][]{{162,76,86},{124,54,70},{140,68,84},{190,98,114},{200,124,140}}) {
            for (int row=1;row<=5;row++) {
                CompactPlan p = new CompactPlan(grid[0], grid[1]+(row-1)*grid[2], grid[1]);
                check(p.rows==row, "Grid "+grid[0]+" row "+row);
            }
        }
        for (int w : new int[]{110,124,136,152,162,180,212,310}) {
            for (int cell : new int[]{0,54,76,100,128}) {
                int previous=0;
                for (int h=48;h<=712;h++) {
                    CompactPlan p = new CompactPlan(w,h,cell);
                    int available = h - 26 - p.top - p.bottom - 48
                            - (p.rows>=3 ? 32+p.gap : 0) - (p.rows>=4 ? 48+Math.min(12,p.gap) : 0)
                            - (p.rows==5 ? p.chartHeight+p.gap : 0);
                    boolean fits = p.rows==1 ? p.ring<=h && p.ring+8+p.buttonWidth<=w
                            : available>=44 && p.ring<=w;
                    check(fits && p.rows>=previous && p.rows<=5 && p.buttonWidth>=48, w+"x"+h);
                    previous=p.rows;
                }
            }
        }
        for(int i=1;i<=5;i++)check(new CompactPlan(162,86*i-10,0).rows==i,"Unmeasured row "+i);
        System.out.println("PASS: "+checks+" two-column layout checks");
    }
}
