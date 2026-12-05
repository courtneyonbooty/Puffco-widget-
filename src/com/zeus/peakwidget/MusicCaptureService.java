package com.zeus.peakwidget;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import java.util.Arrays;

/** User-approved playback capture only. No microphone source, screen frames, saved PCM or network I/O. */
public final class MusicCaptureService extends Service {
    static final String STOP="music_lights_stop";
    private static volatile MusicCaptureService instance;
    private static volatile double level;
    private static volatile long levelAt;
    static volatile String status="Playback capture is off";
    private final Handler main=new Handler(Looper.getMainLooper());
    private volatile boolean closing;
    private volatile AudioRecord recorder;
    private MediaProjection projection;
    private Thread audioThread;
    private final MediaProjection.Callback revoked=new MediaProjection.Callback(){@Override public void onStop(){finishCapture(true,"Playback permission ended");}};

    static boolean capturing(){MusicCaptureService s=instance;return s!=null&&!s.closing&&s.recorder!=null;}
    static double level(){return capturing()&&SystemClock.elapsedRealtime()-levelAt<1000?level:0;}
    static void stop(Context context,boolean stopLamp){MusicCaptureService s=instance;if(s!=null)s.main.post(()->s.finishCapture(stopLamp,"Playback capture stopped"));}
    @Override public void onCreate(){super.onCreate();getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("music_lights","Music reactive lighting",NotificationManager.IMPORTANCE_LOW));}
    private Notification notification(){
        PendingIntent open=PendingIntent.getActivity(this,430,new Intent(this,LightingActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,431,new Intent(this,MusicCaptureService.class).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"music_lights").setSmallIcon(R.drawable.ic_puffco_mono).setContentTitle("Music reactive lighting").setContentText("Analysing phone playback audio").setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true).addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"Stop",stop).build()).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null||STOP.equals(intent.getAction())){finishCapture(true,"Playback capture stopped");return START_NOT_STICKY;}
        if(instance!=null&&instance!=this){stopSelf();return START_NOT_STICKY;}
        if(closing||recorder!=null)return START_NOT_STICKY;
        try{
            if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)throw new SecurityException("Allow playback recording first");
            Intent consent=intent.getParcelableExtra("projection_data");int result=intent.getIntExtra("projection_result",Activity.RESULT_CANCELED);
            if(consent==null||result!=Activity.RESULT_OK)throw new SecurityException("Playback permission was not approved");
            Store.Snapshot s=PeakService.snapshot(this);
            if(!s.readable()||s.busy||!s.pending.isEmpty()||!Protocol.idle(s.state)||s.stealthRequested||s.stealth!=0)throw new IllegalStateException("Connect an idle device with Stealth off first");
            startForeground(43,notification(),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            projection=getSystemService(MediaProjectionManager.class).getMediaProjection(result,consent);
            if(projection==null)throw new IllegalStateException("Playback capture is unavailable");
            projection.registerCallback(revoked,main);
            AudioPlaybackCaptureConfiguration capture=new AudioPlaybackCaptureConfiguration.Builder(projection).addMatchingUsage(AudioAttributes.USAGE_MEDIA).addMatchingUsage(AudioAttributes.USAGE_GAME).addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build();
            int size=AudioRecord.getMinBufferSize(44100,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(size<=0)throw new IllegalStateException("Audio format is unavailable");
            recorder=new AudioRecord.Builder().setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(44100).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()).setBufferSizeInBytes(Math.max(size,17640)).setAudioPlaybackCaptureConfig(capture).build();
            if(recorder.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException("Playback capture could not initialise");
            recorder.startRecording();if(recorder.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException("Playback capture did not start");
            instance=this;status="Listening to phone playback";
            startForegroundService(new Intent(this,PeakService.class).setAction(PeakService.LIGHT_APPLY).putExtra("effect",DeviceEffects.MUSIC).putExtra("color",intent.getIntExtra("color",0xffa252ff)).putExtra("sleep_seconds",intent.getIntExtra("sleep_seconds",600)));
            audioThread=new Thread(this::analyse,"PuffcoPlaybackLevel");audioThread.setDaemon(true);audioThread.start();
        }catch(Exception failure){finishCapture(false,"Playback capture unavailable: "+failure.getMessage());}
        return START_NOT_STICKY;
    }
    private void analyse(){
        short[] samples=new short[2205];AudioEnvelope envelope=new AudioEnvelope();long started=SystemClock.elapsedRealtime();
        try{
            while(!closing){
                AudioRecord active=recorder;if(active==null)break;
                int n=active.read(samples,0,samples.length,AudioRecord.READ_BLOCKING);if(n<0)throw new IllegalStateException("Audio stream ended");if(n==0){Thread.sleep(20);continue;}
                level=envelope.accept(samples,n);levelAt=SystemClock.elapsedRealtime();status=level>.01?"Listening to phone playback":"No capturable audio yet · some apps protect playback";
                Store.Snapshot s=PeakService.snapshot(this);long now=SystemClock.elapsedRealtime();
                if(!s.connected||s.stealthRequested||s.stealth==1||Store.prefs(this).getBoolean("stealth_requested",false)||!Protocol.idle(s.state)){finishCapture(true,"Music lighting stopped by device state");break;}
                if(now-started>15000&&(!PeakService.musicEffectActive()||now>=s.lanternUntil)){finishCapture(false,"Music lighting is no longer active");break;}
            }
        }catch(Exception failure){if(!closing)finishCapture(true,"Playback capture ended");}
        finally{Arrays.fill(samples,(short)0);}
    }
    private void finishCapture(boolean stopLamp,String message){
        if(Looper.myLooper()!=Looper.getMainLooper()){main.post(()->finishCapture(stopLamp,message));return;}
        if(closing)return;closing=true;status=message;level=0;levelAt=0;
        if(instance==this)instance=null;
        AudioRecord active=recorder;recorder=null;if(active!=null){try{active.stop();}catch(Exception ignored){}active.release();}
        if(audioThread!=null)audioThread.interrupt();
        if(projection!=null){projection.unregisterCallback(revoked);projection.stop();projection=null;}
        if(stopLamp)PeakService.stopMusicLamp();
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onDestroy(){finishCapture(false,status);super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
