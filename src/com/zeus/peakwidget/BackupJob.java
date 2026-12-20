package com.zeus.peakwidget;

import android.app.job.*;
import android.os.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** No exact alarm, foreground session service, or unsolicited device connection. */
public final class BackupJob extends JobService {
    private final Handler main=new Handler(Looper.getMainLooper());
    private AtomicBoolean current;
    @Override public boolean onStartJob(JobParameters params){
        if(!AutoBackup.enabled(this))return false;
        AtomicBoolean stop=new AtomicBoolean();current=stop;
        new Thread(()->{
            boolean retry=false;
            try{AutoBackup.run(getApplicationContext(),stop);}
            catch(AutoBackup.Deferred e){retry=true;}
            catch(Exception ignored){/* The schedule page shows the error. Retry next period. */}
            boolean reschedule=retry;
            main.post(()->{
                if(current==stop&&!stop.get()){current=null;jobFinished(params,reschedule);}
            });
        },"Puffco+ scheduled backup").start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){
        if(current!=null)current.set(true);
        current=null;
        return AutoBackup.enabled(this);
    }
}
