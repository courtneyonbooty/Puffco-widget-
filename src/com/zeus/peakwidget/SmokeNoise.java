package com.zeus.peakwidget;

/** The deterministic domain-warped field in the approved motion reference. */
final class SmokeNoise {
    private static final float[] GRID = new float[256 * 256];
    static {
        int seed = 30419;
        for (int i = 0; i < GRID.length; i++) {
            seed = seed * 1664525 + 1013904223;
            GRID[i] = (float) ((seed & 0xffffffffL) / 4294967296d);
        }
    }
    static double noise(double x, double y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double u = x - xi, v = y - yi;
        u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
        int x0 = xi & 255, x1 = (xi + 1) & 255, y0 = (yi & 255) * 256, y1 = ((yi + 1) & 255) * 256;
        return (GRID[y0 + x0] + (GRID[y0 + x1] - GRID[y0 + x0]) * u) * (1 - v)
            + (GRID[y1 + x0] + (GRID[y1 + x1] - GRID[y1 + x0]) * u) * v;
    }
    static double fbm(double x, double y) {
        return noise(x,y)*.58 + noise(x*2.03+31,y*2.03+17)*.28 + noise(x*4.07+53,y*4.07+71)*.14;
    }
    static void frame(int[] pixels, double t, boolean warm) {
        frame(pixels,t,warm,96,176);
    }
    static void frame(int[] pixels, double t, boolean warm,int width,int height) {
        double time = t * (warm ? .18 : .12);
        for (int y=0;y<height;y++) for(int x=0;x<width;x++) {
            double nx=x/(double)width, ny=y/(double)height;
            double warp=fbm(nx*2.8+time*.22,ny*3.5-time*.48);
            double curl=fbm(nx*3.3+warp*2.9+time*.16,ny*4.2-time*.8+warp*1.7);
            double detail=fbm(nx*6+curl*2.4-time*.12,ny*7.5-time*.9);
            double crest=Math.pow(Math.max(0,1-Math.abs(curl-.51)*3.3),2.1);
            double opacity=Math.min(.82,Math.max(0,crest*.83+detail*.25-.25));
            int r=warm?230:byteValue(170+detail*51),g=warm?byteValue(75+detail*70):byteValue(168+detail*46),b=warm?byteValue(35+warp*35):byteValue(193+detail*47);
            int a=(int)Math.floor(opacity*255*(warm?.76:.7));
            pixels[y*width+x]=(a<<24)|(r<<16)|(g<<8)|b;
        }
    }
    // Canvas bitmap mask filters soften the alpha outline, not the internal
    // colour field. Blur premultiplied channels before scaling, matching the
    // reference's filtered 96 x 176 smoke texture without dark fringes.
    static void soften(int[] pixels,int[] first,int[] second) {
        soften(pixels,first,second,96,176);
    }
    static void soften(int[] pixels,int[] first,int[] second,int width,int height) {
        for(int i=0;i<pixels.length;i++) {
            int p=pixels[i],a=p>>>24,j=i*4;
            first[j]=a;first[j+1]=((p>>16)&255)*a;first[j+2]=((p>>8)&255)*a;first[j+3]=(p&255)*a;
        }
        for(int pass=0;pass<3;pass++) {
            int radius=Math.max(1,(pass==2?5:4)*width/96);
            box(first,second,width,height,radius,true);
            box(second,first,width,height,radius,false);
        }
        for(int i=0;i<pixels.length;i++) {
            int j=i*4,a=first[j];
            pixels[i]=a==0?0:(a<<24)|(Math.min(255,first[j+1]/a)<<16)|(Math.min(255,first[j+2]/a)<<8)|Math.min(255,first[j+3]/a);
        }
    }
    private static void box(int[] source,int[] target,int w,int h,int radius,boolean horizontal) {
        int lines=horizontal?h:w,length=horizontal?w:h,step=horizontal?4:w*4,n=radius*2+1;
        for(int line=0;line<lines;line++)for(int channel=0;channel<4;channel++) {
            int start=(horizontal?line*w:line)*4+channel,sum=0;
            for(int k=-radius;k<=radius;k++)sum+=source[start+Math.max(0,Math.min(length-1,k))*step];
            for(int i=0;i<length;i++) {
                target[start+i*step]=(sum+n/2)/n;
                sum+=source[start+Math.min(length-1,i+radius+1)*step]-source[start+Math.max(0,i-radius)*step];
            }
        }
    }
    private static int byteValue(double n){return Math.max(0,Math.min(255,(int)Math.rint(n)));}
    private SmokeNoise() {}
}
