package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Bounded, reusable CPU noise work. Android bitmap changes stay on the UI thread. */
final class SmokeTexture {
    private static final ExecutorService WORKER=Executors.newSingleThreadExecutor(task->new Thread(()->{Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);task.run();},"Puffco-smoke"));
    private static final Bitmap[][] SEEDS=new Bitmap[2][2];
    static void load(Context context){
        for(int size=0;size<2;size++)for(int warm=0;warm<2;warm++)try(java.io.InputStream stream=context.getAssets().open("motion/"+(warm==1?"ember":"mist")+"-"+(size==0?96:48)+".png")){SEEDS[size][warm]=BitmapFactory.decodeStream(stream);}catch(java.io.IOException e){android.util.Log.w("PuffcoMotion","Initial smoke texture could not load",e);}
    }
    private final Handler main=new Handler(Looper.getMainLooper());
    private final int width,height;
    private final int[] pixels,first,second;
    private Bitmap bitmap;
    private boolean running,ready,active,resultWarm,bitmapWarm;
    private double resultTime,bitmapTime=Double.NaN;
    private volatile int generation;
    volatile boolean computedOnMain;
    long revision,completedJobs;
    SmokeTexture(int width,int height){this.width=width;this.height=height;pixels=new int[width*height];first=new int[pixels.length*4];second=new int[pixels.length*4];}
    Bitmap frame(double time,boolean warm,Runnable invalidate){
        active=true;
        if(bitmap==null||bitmapWarm!=warm){Bitmap seed=SEEDS[width==48?1:0][warm?1:0];if(seed!=null){bitmap=seed.copy(Bitmap.Config.ARGB_8888,true);bitmapWarm=warm;bitmapTime=4;revision++;}}
        if(ready){ready=false;if(resultWarm==warm){if(bitmap==null)bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);bitmap.setPixels(pixels,0,width,0,0,width,height);bitmapWarm=warm;bitmapTime=resultTime;revision++;}}
        if(!running&&(bitmap==null||bitmapWarm!=warm||Math.abs(time-bitmapTime)>=1d/60)){
            running=true;final int token=generation;
            WORKER.execute(()->{
                boolean computed=token==generation;
                if(computed){computedOnMain|=Looper.myLooper()==Looper.getMainLooper();SmokeNoise.frame(pixels,time,warm,width,height);SmokeNoise.soften(pixels,first,second,width,height);}
                main.post(()->{running=false;if(computed&&active&&token==generation){resultTime=time;resultWarm=warm;ready=true;completedJobs++;invalidate.run();}else if(active)invalidate.run();});
            });
        }
        return bitmap!=null&&bitmapWarm==warm?bitmap:null;
    }
    Bitmap current(boolean warm){return bitmap!=null&&bitmapWarm==warm?bitmap:null;}
    void suspend(){if(active){active=false;generation++;ready=false;}}
}
