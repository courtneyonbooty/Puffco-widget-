package com.zeus.peakwidget;
import android.content.Context;
import android.graphics.*;

/** Approved physical artwork plus conservative glass/base emission. No opaque-body tint. */
final class DeviceLightModel {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF destination=new RectF(0,0,512,1024);
    private final Context context;
    private final Path standardGlass,sculptedGlass,base;
    private final int[] colours=new int[33];
    private Shader glassShader,baseShader;private int glassRgb=-1,baseHash;
    DeviceLightModel(Context c){context=c.getApplicationContext();standardGlass=DeviceArt.path(c,"standardGlass");sculptedGlass=DeviceArt.path(c,"sculptedGlass");base=DeviceArt.path(c,"baseIllumination");}
    void draw(Canvas canvas,float width,float height,String edition,int mode,int colour,long millis,double audio,int speed,int cap,boolean stealth){
        Bitmap artwork=DeviceArt.bitmap(context,edition,false);Path glass=edition.equals("glacier")?sculptedGlass:standardGlass;
        float scale=Math.min(width/512f,height/1024f);int all=canvas.save();canvas.translate((width-512*scale)/2,(height-1024*scale)/2);canvas.scale(scale,scale);
        paint.setShader(null);paint.setAlpha(255);paint.setColorFilter(null);
        // Body/chamber and glass/reflections are independently clipped physical layers.
        int bodyLayer=canvas.save();canvas.clipOutPath(glass);canvas.drawBitmap(artwork,null,destination,paint);canvas.restoreToCount(bodyLayer);
        int glassLayer=canvas.save();canvas.clipPath(glass);canvas.drawBitmap(artwork,null,destination,paint);canvas.restoreToCount(glassLayer);
        if(!stealth&&cap>0){
            int rgb=DevicePreviewFrame.sample(mode,colour,millis,audio,.25,speed,cap,false);
            if(rgb!=0){
                // Transmission is confined inside the glass. The original reflections
                // are composited above it; body, chamber and materials stay unchanged.
                if(glassShader==null||glassRgb!=rgb){glassRgb=rgb;glassShader=new LinearGradient(0,96,0,612,new int[]{rgb&0xffffff,0x55000000|rgb,0xa6000000|rgb},new float[]{0,.48f,1},Shader.TileMode.CLAMP);}paint.setShader(glassShader);
                int transmit=canvas.save();canvas.clipPath(glass);canvas.drawRect(destination,paint);paint.setShader(null);paint.setAlpha(158);canvas.drawBitmap(artwork,null,destination,paint);paint.setAlpha(255);canvas.restoreToCount(transmit);
            }
            // Spatial palette is a native Circling illustration, not individual LED controls.
            boolean any=false;int hash=1;for(int i=0;i<colours.length;i++){int sample=DevicePreviewFrame.sample(mode,colour,millis,audio,i/32d,speed,cap,false);any|=sample!=0;colours[i]=0xcc000000|sample;hash=31*hash+colours[i];}
            if(any){if(baseShader==null||hash!=baseHash){baseHash=hash;baseShader=new LinearGradient(103,0,425,0,colours,null,Shader.TileMode.CLAMP);}paint.setShader(baseShader);canvas.drawPath(base,paint);paint.setShader(null);}
        }
        canvas.restoreToCount(all);
    }
}
