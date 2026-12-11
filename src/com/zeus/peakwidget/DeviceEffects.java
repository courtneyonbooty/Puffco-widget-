package com.zeus.peakwidget;

/** Whole-lamp colour/intensity timelines. These IDs are app effects, never firmware opcodes. */
final class DeviceEffects {
    static final int FIRST = 200, MUSIC = 211;
    static final String[] NAMES = {"Lightning", "Rainbow Flow", "Aurora Drift", "Neon Pulse", "Ocean Tide", "Ember Glow", "Lava Lamp", "Heartbeat", "Confetti", "Candy Flip", "Twilight", "Music reactive"};
    static final String[] DETAILS = {"Blue dusk with paired white flashes", "A smooth journey through the spectrum", "Green, cyan and violet washes", "Pink and blue party pulses", "Slow blue and mint swells", "Warm ember shimmer", "Orange and purple colour melts", "A double red pulse", "Changing jewel-colour pops", "Pink and cyan crossfades", "A calm indigo glow", "Colour and brightness follow phone playback audio"};
    static final int[] IDS = {1, 5, 7, 101, 200, 201, 202, 203, 204, 205, 206, 207, 208, 209, 210, 211};
    static boolean custom(int id) { return id >= FIRST && id <= MUSIC; }
    static String name(int id) { if (custom(id)) return NAMES[id-FIRST]; return id==101?"Candle flicker":id==5?"Breathing":id==7?"Circling":"Solid"; }
    static String[] choices() { String[] names=new String[IDS.length]; for(int i=0;i<names.length;i++)names[i]=name(IDS[i]);return names; }
    static int idAt(int index) { return IDS[Math.max(0,Math.min(IDS.length-1,index))]; }
    static final class Frame {
        final int rgb; final double intensity;
        Frame(int rgb,double intensity){this.rgb=rgb&0xffffff;this.intensity=Math.max(0,Math.min(1,intensity));}
    }
    static Frame frame(int id,long millis,int base,double audio) {
        if(id==101){double t=Math.max(0,millis)/1000d;return new Frame(base,.74+.16*Math.sin(t*3.1)+.08*Math.sin(t*7.7+.4));}
        if(!custom(id))throw new IllegalArgumentException("Unknown app lighting effect");
        double t=Math.max(0,millis)/1000d, wave=(Math.sin(t*Math.PI/3)+1)/2;
        switch(id-FIRST){
            case 0:{double phase=t%6;return phase<.6?new Frame(0xdfefff,1):phase>=1.2&&phase<1.8?new Frame(0xc9e9ff,.8):new Frame(0x284782,.16);}
            case 1:return new Frame(hue(t/12),.85);
            case 2:return new Frame(blend(0x42e8ad,blend(0x48bfff,0xa252ff,(Math.sin(t/4)+1)/2),wave),.55+.35*wave);
            case 3:return new Frame(blend(0xff39d6,0x398bff,(Math.sin(t/2)+1)/2),.2+.75*Math.pow((Math.sin(t*Math.PI)+1)/2,2));
            case 4:return new Frame(blend(0x1458dc,0x58f7d1,(Math.sin(t/6)+1)/2),.4+.5*(Math.sin(t/3)+1)/2);
            case 5:return new Frame(blend(0xff3c10,0xffb347,(Math.sin(t*2.3)+1)/2),.6+.22*Math.sin(t*3.1)+.1*Math.sin(t*7.7));
            case 6:return new Frame(blend(0xff721c,0xab3bff,(Math.sin(t/4.5)+1)/2),.8);
            case 7:{double p=t%4;return new Frame(blend(0xed244e,0xffa0ad,p<.6?.35:0),p<.6?1:p>=1.2&&p<1.8?.8:.18);}
            case 8:{long k=(long)(t/1.2);long hash=(k*1103515245L+12345L)&0x7fffffff;return new Frame(hue((hash%360)/360d),.65+.25*wave);}
            case 9:return new Frame(blend(0xff53cb,0x39e4ff,(Math.sin(t*Math.PI/2)+1)/2),.8);
            case 10:return new Frame(blend(0x3b35a5,0x8d7fff,(Math.sin(t/8)+1)/2),.35+.3*wave);
            default:{double level=Double.isFinite(audio)?Math.max(0,Math.min(1,audio)):0;return new Frame(hue(t/18+level*.22),.1+.9*level);}
        }
    }
    private static int blend(int a,int b,double f){f=Math.max(0,Math.min(1,f));int c=0;for(int shift=16;shift>=0;shift-=8)c|=(int)Math.round(((a>>shift)&255)*(1-f)+((b>>shift)&255)*f)<<shift;return c;}
    private static int hue(double h){h=(h%1+1)%1;double x=h*6;int region=(int)x;double f=x-region;int a=(int)Math.round(255*(1-f)),b=(int)Math.round(255*f);switch(region){case 0:return 0xff0000|b<<8;case 1:return a<<16|0xff00;case 2:return 0xff00|b;case 3:return a<<8|0xff;case 4:return b<<16|0xff;default:return 0xff0000|a;}}
    private DeviceEffects(){}
}
