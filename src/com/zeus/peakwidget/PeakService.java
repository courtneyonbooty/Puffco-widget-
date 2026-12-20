package com.zeus.peakwidget;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Base64;
import android.widget.Toast;
import com.zeus.peakwidget.CurveRunner;
import com.zeus.peakwidget.DeviceLights;
import com.zeus.peakwidget.ProfileTransaction;
import com.zeus.peakwidget.Store;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class PeakService extends Service {
    static final String BACKUP = "backup";
    static final String BOOST = "boost";
    static final String BRIGHTNESS = "brightness";
    static final String CONNECT = "connect";
    static final String CURVE_PREPARE = "curve_prepare";
    static final String CURVE_START = "curve_start";
    static final String DISCONNECT = "disconnect";
    static final String END = "end";
    static final String LIGHT_APPLY = "light_apply";
    static final String LIGHT_OFF = "light_off";
    static final String METRICS = "metrics";
    static final String REFRESH = "refresh";
    static final String RESTORE = "restore";
    static final String SAVE_PROFILE = "save_profile";
    static final String SELECT = "select";
    static final String START = "start";
    static final String STEALTH = "stealth";
    static final String TARGET_SET = "target_set";
    static volatile PeakService instance;
    static final java.util.concurrent.atomic.AtomicInteger visualStops = new java.util.concurrent.atomic.AtomicInteger();
    static final SessionTrace trace = new SessionTrace();
    private ThermalBridge thermal;private byte[] thermalOriginal;private java.util.concurrent.ScheduledFuture<?> candleTask;private int candleRgb,candleCap;private CandleProgram candleProgram;private long candleStarted;private boolean thermalOutputFailed,runtimeLightingOwned;
    private ScheduledFuture<?> partyTask;
    private volatile DeviceEffectProgram partyProgram;
    private volatile int partyMode=-1;private int partyRevision;
    private long partyStarted;
    private android.content.SharedPreferences.OnSharedPreferenceChangeListener thermalPreferences;
    private BleClient ble;
    private interface SessionLink extends SessionRead.Io {
        void start() throws Exception;
        void end() throws Exception;
    }
    private SessionLink sessionLink;

    // Bind observations and single-shot mode writes to the same GATT client.
    private SessionLink linkFor(final BleClient client) {
        return new SessionLink() {
            public byte[] read(String path,long timeoutMs)throws Exception{return client.read(path,timeoutMs);}
            public long now(){return SystemClock.elapsedRealtime();}
            public boolean connected(){return client==ble&&client.connected()&&state.connected&&!stopping;}
            public void start()throws Exception{client.write(Protocol.MODE,new byte[]{7});}
            public void end()throws Exception{client.write(Protocol.MODE,new byte[]{8});}
        };
    }

    private boolean liveLink() { return sessionLink!=null && sessionLink.connected(); }
    private SessionLink requireSessionLink() {
        if(!liveLink()) throw new IllegalStateException("Reconnect in the app first");
        return sessionLink;
    }
    private volatile int connectionGeneration;
    private final LanternTemplateCache lanternTemplateCache=new LanternTemplateCache();
    private CurveRunner curve;
    private boolean curveStartAttempted;
    private PowerManager.WakeLock curveWake;
    private volatile long fastUntil;
    private volatile long lastInteraction;
    private long lastStartAttempt;
    private long nextSlow;
    private ScheduledFuture<?> polling;
    private ScheduledFuture<?> reconnectTask;
    private int retries;
    private boolean retryScheduled;
    private Store.Snapshot state;
    private volatile boolean stopping;
    private volatile boolean sessionVisualsCancelled;
    static boolean visualsCancelled(){PeakService service=instance;return service!=null&&service.sessionVisualsCancelled;}
    private long traceOrigin;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile Store.Snapshot published = new Store.Snapshot();
    private StealthRecovery stealthRecovery;private volatile boolean stealthTransition;
    private LightingPolicy lightingPolicy;private volatile boolean captureNormalOnEnable;private boolean initialized;private long stealthChecked;private final AtomicBoolean connectionQueued=new AtomicBoolean();
    private final AtomicBoolean startQueued = new AtomicBoolean();
    private final AtomicBoolean endQueued = new AtomicBoolean();
    private final AtomicBoolean lightQueued = new AtomicBoolean();
    private final AtomicBoolean configQueued = new AtomicBoolean();
    private final IdlePolicy idlePolicy = new IdlePolicy();
    private final ProfileSyncPolicy profileSync = new ProfileSyncPolicy();
    private final PollHealth pollHealth = new PollHealth();
    private final java.util.LinkedHashMap<String,Long> connectionEventTimes=new java.util.LinkedHashMap<>();
    private int traceState = -1;

    private void connectionEvent(String event,String stage,Throwable failure){
        try{
            String error="";if(failure!=null){Throwable root=failure;for(int i=0;i<8;i++){if(root instanceof SessionRead.Failure)stage=((SessionRead.Failure)root).field;if(root.getCause()==null)break;root=root.getCause();}error=root.getClass().getSimpleName();}
            int status=ble==null?-1:ble.lastGattStatus();String key=event+":"+stage+":"+error+":"+status;long now=SystemClock.elapsedRealtime();
            Long last=connectionEventTimes.get(key);if(last!=null&&now>=last&&now-last<5000)return;
            if(connectionEventTimes.size()>=64)connectionEventTimes.remove(connectionEventTimes.keySet().iterator().next());connectionEventTimes.put(key,now);
            JSONObject entry=new JSONObject();entry.put("at",System.currentTimeMillis());entry.put("event",event);entry.put("stage",stage);entry.put("error",error);entry.put("gattStatus",status);entry.put("state",state.state);entry.put("curveActive",curve!=null&&curve.active);
            JSONArray old=new JSONArray(Store.prefs(this).getString("connection_events","[]")),events=new JSONArray();
            for(int i=Math.max(0,old.length()-59);i<old.length();i++)events.put(old.get(i));events.put(entry);
            Store.prefs(this).edit().putString("connection_events",events.toString()).apply();
        }catch(Exception ignored){}
    }

    private String backupKey() {
        return "profile_backup_" + Store.prefs(this).getString("address", "");
    }

    private void backupProfiles() throws Exception {
        if (Store.prefs(this).contains(backupKey())) {
            return;
        }
        writeBackup();
    }

    private static boolean configAction(String str) {
        return SELECT.equals(str) || REFRESH.equals(str) || SAVE_PROFILE.equals(str) || LIGHT_APPLY.equals(str) || LIGHT_OFF.equals(str) || CURVE_PREPARE.equals(str) || BOOST.equals(str) || BACKUP.equals(str) || RESTORE.equals(str) || METRICS.equals(str) || "lighting_diagnostic".equals(str) || TARGET_SET.equals(str) || BRIGHTNESS.equals(str);
    }

    private void connect() throws Exception {
        String string = Store.prefs(this).getString("address", "");
        if (string.isEmpty()) {
            throw new IllegalStateException("Choose your Peak Pro in the app first");
        }
        if (this.ble != null) {
            this.connectionGeneration++;
            this.ble.close();
            this.ble = null;
            sessionLink = null;
        }
        this.idlePolicy.reset();
        this.profileSync.reset();
        this.pollHealth.reset();
        this.nextSlow = 0L;
        this.state = Store.cached(this);
        thermal=new ThermalBridge(this,worker,this::publish);thermalPreferences=(prefs,key)->{if(key!=null&&(key.startsWith("thermal_")||key.equals("device_brightness_cap")))try{worker.execute(this::publish);}catch(java.util.concurrent.RejectedExecutionException ignored){}};Store.prefs(this).registerOnSharedPreferenceChangeListener(thermalPreferences);
        initialized=false;
        this.state.status = "Connecting…";
        this.state.busy = true;
        publish();
        final int i = this.connectionGeneration + 1;
        this.connectionGeneration = i;
        this.ble = new BleClient(this, new Runnable() {
            @Override
            public final void run() {
                PeakService.this.m136lambda$connect$2$comzeuspeakwidgetPeakService(i);
            }
        });
        this.ble.lightingAllowed(()->!lightsBlocked());
        this.ble.connect(string);
        sessionLink=linkFor(this.ble);
        this.state.state = Protocol.u8(this.ble.read(Protocol.STATE));
        this.state.connected = true;
        this.state.status = "Connected";
        this.state.device = this.ble.liveDeviceName();
        this.state.deviceAddress=this.ble.liveAddress();
        if(this.state.device.isEmpty())this.state.device=DeviceNames.connected(this,this.state.deviceAddress);
        try{this.state.modelCode=DeviceAppearancePolicy.modelCode(this.ble.read("/p/sys/hw/mdcd"));}catch(Exception unsupported){this.state.modelCode=-1;}
        this.state.hardwareFamily=DeviceAppearancePolicy.family(this.state.modelCode);
        this.state.metrics="Not read";this.state.serial="";this.state.firmware="";
        int chamberType=-1;
        if(Protocol.idle(this.state.state)&&!endQueued.get())try{
            chamberType=Protocol.u8(this.ble.read("/p/htr/chmt",1000));
        }catch(Exception unavailable){/* Optional identification, never a connection requirement. */}
        InsightStore.connected(this,this.state.deviceAddress,chamberType);
        readProfiles();
        poll();
        if (!this.endQueued.get()) {
            this.profileSync.refreshed(SystemClock.elapsedRealtime(), this.state.selected);
        }
        String lightingWarning="";try{reconcileStealth(true);if(!state.stealthConfirmed)lightingWarning=" Stealth change needs a retry in Control.";}catch(Exception e){state.stealth=-1;state.stealthConfirmed=false;lightingWarning=" Stealth change needs a retry in Control.";}
        initialized=true;
        this.state.busy = false;
        this.state.message = lightingWarning.isEmpty()?"Connected. Profiles read from your device.":"Connected."+lightingWarning;
        publish();
        this.retries = 0;
        this.retryScheduled = false;
        connectionEvent("connected","setup",null);
        schedulePoll();
    }

    private synchronized LightingPolicy policy(){if(lightingPolicy==null)lightingPolicy=new LightingPolicy(Store.prefs(this).getBoolean("stealth_requested",false));return lightingPolicy;}
    private boolean lightsBlocked(){return policy().requested()||state.stealth!=0||stealthTransition;}
    private String brightnessKey(){return "normal_led_brightness_"+Store.prefs(this).getString("address","");}
    private byte[] normalBrightness(){String raw=Store.prefs(this).getString(brightnessKey(),"");if(raw.length()!=8)return null;try{byte[] value=new byte[4];for(int j=0;j<4;j++)value[j]=(byte)Integer.parseInt(raw.substring(j*2,j*2+2),16);return value;}catch(Exception e){return null;}}
    private void rememberBrightness(byte[] value){StringBuilder text=new StringBuilder();for(byte b:value)text.append(String.format(java.util.Locale.US,"%02x",b&255));Store.prefs(this).edit().putString(brightnessKey(),text.toString()).apply();}
    private StealthRecovery recovery(){if(stealthRecovery==null)stealthRecovery=new StealthRecovery(Store.prefs(this).getBoolean("stealth_retry_required",false));return stealthRecovery;}
    private void stealthTrace(String stage,String outcome,int generation,int revision,long started){
      try{JSONObject event=new JSONObject();event.put("appVersion",getPackageManager().getPackageInfo(getPackageName(),0).versionName);
       event.put("firmware",state.firmware.replaceAll("[^A-Za-z0-9._ -]","").substring(0,Math.min(64,state.firmware.replaceAll("[^A-Za-z0-9._ -]","").length())));
       event.put("desired",policy().requested());event.put("generation",generation);event.put("revision",revision);event.put("state",state.state);event.put("slot",state.selected);event.put("stage",stage);event.put("outcome",outcome);event.put("elapsedMs",Math.max(0,SystemClock.elapsedRealtime()-started));
       JSONArray old=new JSONArray(Store.prefs(this).getString("stealth_transitions","[]")),events=new JSONArray();for(int j=Math.max(0,old.length()-7);j<old.length();j++)events.put(old.get(j));events.put(event);Store.prefs(this).edit().putString("stealth_transitions",events.toString()).apply();
      }catch(Exception ignored){}
    }
    private void reconcileStealth(boolean force)throws Exception{reconcileStealth(force,false);}
    private void reconcileStealth(boolean force,boolean explicit)throws Exception{
      if(!state.connected||ble==null)return;long now=SystemClock.elapsedRealtime();if(!force&&(!policy().requested()||now-stealthChecked<2000))return;stealthChecked=now;
      final BleClient client=ble;final int generation=connectionGeneration;final String[] stage={"read-state"};int revision=policy().revision();boolean attempted=false;
      try{
       byte[] flag=client.read(LightingPolicy.STEALTH);if(flag.length!=1||(flag[0]!=0&&flag[0]!=1))throw new IllegalStateException("Native Stealth unavailable");
       if(generation!=connectionGeneration||client!=ble||!state.connected)return;
       if(!Store.prefs(this).contains("stealth_requested")){policy().request(flag[0]==1);Store.prefs(this).edit().putBoolean("stealth_requested",policy().requested()).apply();}
       revision=policy().revision();final int token=revision;final boolean desired=policy().requested();
       byte[] brightness=LightingPolicy.brightness(client.read(LightingPolicy.BRIGHTNESS));
       if(generation!=connectionGeneration||client!=ble||token!=policy().revision()||!state.connected)return;
       state.stealth=flag[0];state.stealthConfirmed=state.stealth==(desired?1:0)&&(!desired||Arrays.equals(brightness,new byte[4]));
       // Reconnect observes an Off request; it never replays a failed brightness/Stealth exit.
       boolean needsChange=explicit||!state.stealthConfirmed;
       if(needsChange&&recovery().begin(desired,explicit,generation,token,state.state,state.selected)){
        attempted=true;stealthTransition=true;cancelCandle();if(thermal!=null)thermal.manual();runtimeLightingOwned=false;thermalOriginal=null;
        if(desired&&(captureNormalOnEnable||normalBrightness()==null)&&flag[0]==0)rememberBrightness(brightness);captureNormalOnEnable=false;
        final boolean missingBackup=!desired&&normalBrightness()==null;
        policy().reconcile(new LightingPolicy.Io(){
         public boolean active(){return client==ble&&generation==connectionGeneration&&token==policy().revision()&&state.connected&&!stopping;}
         public byte[] read(String path)throws Exception{if(!active())throw new IllegalStateException("Stealth transition superseded");stage[0]=LightingPolicy.STEALTH.equals(path)?"read-native":LightingPolicy.BRIGHTNESS.equals(path)?"read-brightness":"read-lantern";return client.read(path);}
         public void write(String path,byte[] value)throws Exception{if(!active())throw new IllegalStateException("Stealth transition superseded");stage[0]=LightingPolicy.STEALTH.equals(path)?"write-native":LightingPolicy.BRIGHTNESS.equals(path)?"write-brightness":"stop-lantern";client.write(path,value);}
        },normalBrightness());
        if(generation!=connectionGeneration||client!=ble||token!=policy().revision()||!state.connected){stealthTrace(stage[0],"superseded",generation,token,now);return;}
        stage[0]="verify";state.stealth=Protocol.u8(client.read(LightingPolicy.STEALTH));byte[] actual=LightingPolicy.brightness(client.read(LightingPolicy.BRIGHTNESS));
        if(generation!=connectionGeneration||client!=ble||token!=policy().revision()||!state.connected)return;
        state.stealthConfirmed=state.stealth==(desired?1:0)&&(!desired||Arrays.equals(actual,new byte[4]));if(!state.stealthConfirmed)throw new IllegalStateException("Stealth output unconfirmed");
        recovery().confirmed();Store.prefs(this).edit().putBoolean("stealth_retry_required",false).apply();state.lanternUntil=0;state.lanternColor=0;
        state.lighting=desired?"Stealth On · device settings confirmed":"Stealth Off"+(missingBackup?" · brightness unchanged; no saved restore level":" · no previous effect restarted");stealthTrace("verify","confirmed",generation,token,now);
       }else if(!state.stealthConfirmed){cancelCandle();state.lighting="Stealth change unconfirmed · reconnect is ready. Tap Stealth in Control to retry.";}
      }catch(Exception failure){
       if(generation!=connectionGeneration||client!=ble||revision!=policy().revision()){stealthTrace(stage[0],"superseded",generation,revision,now);return;}
       state.stealthConfirmed=false;if(attempted){recovery().failed();Store.prefs(this).edit().putBoolean("stealth_retry_required",true).apply();}
       state.lighting="Stealth change unconfirmed · tap Stealth in Control to retry. Pairing has been kept.";stealthTrace(stage[0],"unconfirmed",generation,revision,now);throw new IllegalStateException("Stealth change unconfirmed. Try the Stealth button again; reconnect if needed.");
      }finally{stealthTransition=false;}
    }
    private final SessionBoost.Io boostIo = new SessionBoost.Io() {
        public boolean ready() {
            return !stopping && !endQueued.get() && !connectionQueued.get() && initialized
                    && state.connected && (curve==null || !curve.active) && ble!=null && ble.connected();
        }
        public long now() { return SystemClock.elapsedRealtime(); }
        public byte[] read(String path,long timeoutMs) throws Exception { return ble.read(path,timeoutMs); }
        public void write(String path,byte[] value) throws Exception { ble.write(path,value); }
    };

    private void boost(int slot) throws Exception {
        if (!state.fresh() || state.state!=8 || state.curveActive || state.busy ||
                state.selected!=slot || endQueued.get() || connectionQueued.get()) {
            throw new IllegalStateException("Boost needs an active session");
        }
        state.busy=true;
        state.message="";
        publish();
        try {
            SessionBoost.Reading confirmed = new SessionBoost(boostIo,slot,state.elapsed).apply();
            ReplayStore.boost(SystemClock.elapsedRealtime());
            state.deviceTarget=confirmed.target;
            state.total=confirmed.total;
            state.elapsed=confirmed.elapsed;
            state.temp=confirmed.temperature;
            state.seen=confirmed.seen;
            state.message="Boost confirmed · " + SessionBoost.amount(Store.fahrenheit(this));
        } finally {
            state.busy=false;
        }
    }

    private void deviceAction(String str, boolean z, int i, float f) throws Exception {
        Store.Snapshot snapshot;
        String str2;
        Store.Snapshot snapshot2;
        String str3;
        requireConnection();
        if(STEALTH.equals(str)){reconcileStealth(true,true);state.message=state.lighting;publish();return;}
        poll();
        if(BRIGHTNESS.equals(str)&&lightsBlocked())throw new IllegalStateException("Turn Stealth off before changing device brightness");
        if (!TARGET_SET.equals(str)) {
            if (!Protocol.idle(this.state.state) || this.endQueued.get()) {
                throw new IllegalStateException("Use device tools while idle");
            }
            if (BRIGHTNESS.equals(str)) {
                if(thermal!=null)thermal.manual();runtimeLightingOwned=false;
                int iRound = Math.round(f);
                if (!Float.isFinite(f) || iRound < 0 || iRound > 255) {
                    throw new IllegalArgumentException("Brightness must be 0–255");
                }
                if (this.ble.read("/u/app/ui/lbrt").length != 4) {
                    throw new IllegalStateException("Unsupported brightness layout");
                }
                byte b = (byte) iRound;
                byte[] bArr = {b, b, b, b};
                if (this.endQueued.get()) {
                    return;
                }
                if(lightsBlocked()||Protocol.u8(ble.read(LightingPolicy.STEALTH))==1)throw new IllegalStateException("Turn Stealth off before applying brightness");
                this.ble.write("/u/app/ui/lbrt", bArr);
                if (!Arrays.equals(this.ble.read("/u/app/ui/lbrt"), bArr)) {
                    throw new IllegalStateException("Brightness readback failed");
                }
                snapshot = this.state;
                str2 = "Global LED brightness saved and read back";
            } else {
                if (!BACKUP.equals(str)) {
                    if (RESTORE.equals(str)) {
                        restoreProfile(i);
                    } else if ("lighting_diagnostic".equals(str)) {
                        Store.prefs(this).edit().remove("lighting_diagnostic").apply();
                        final String firmware=Protocol.name(this.ble.read("/p/sys/fw/gith"));
                        byte[] program=LightingRead.collect(new LightingRead.Io(){
                            public boolean idle()throws Exception{return !endQueued.get()&&Protocol.idle(Protocol.u8(ble.read(Protocol.STATE)));}
                            public byte[] read(int offset,int count)throws Exception{return ble.readAt(LightingRead.PATH,offset,count);}
                        });
                        if(program.length==0)throw new IllegalStateException("Device returned no lighting program");
                        org.json.JSONObject report=new org.json.JSONObject();report.put("schema",1);report.put("firmware",firmware);report.put("path",LightingRead.PATH);report.put("bytes",program.length);report.put("hex",LightingRead.hex(program));report.put("readOnly",true);
                        Store.prefs(this).edit().putString("lighting_diagnostic",report.toString(2)).apply();
                        snapshot=this.state;str2="Read-only lighting diagnostic ready · "+program.length+" bytes. Use Export lighting diagnostic.";
                    } else if (METRICS.equals(str)) {
                        StringBuilder sb = new StringBuilder();
                        try {
                            this.state.serial = Protocol.name(this.ble.read("/p/sys/hw/ser"));
                        } catch (Exception e) {
                            this.state.serial = "";
                        }
                        try {
                            this.state.firmware = Protocol.name(this.ble.read("/p/sys/fw/gith"));
                        } catch (Exception e2) {
                            this.state.firmware = "";
                        }
                        sb.append("Firmware build: ").append(this.state.firmware.isEmpty() ? "—" : this.state.firmware).append("\nLifetime sessions: ");
                        try {
                            float fF32 = Protocol.f32(this.ble.read("/p/app/odom/0/nc"));
                            sb.append((fF32 < 0.0f || fF32 >= 1.0E7f) ? "—" : Integer.valueOf(Math.round(fF32)));
                        } catch (Exception e3) {
                            sb.append("—");
                        }
                        sb.append("\nChamber code: ");
                        try {
                            int type=Protocol.u8(this.ble.read("/p/htr/chmt"));sb.append(type);
                            InsightStore.type(this,this.state.deviceAddress,type);
                        } catch (Exception e4) {
                            sb.append("—");
                        }
                        sb.append("\nDevice identifier: ").append(this.state.serial.isEmpty() ? "—" : this.state.serial);
                        this.state.thermalLighting = "Lighting format unavailable";
                        if (!this.endQueued.get() && Protocol.idle(Protocol.u8(this.ble.read(Protocol.STATE)))) {
                            try {
                                byte[] lightingPrefix = this.ble.read("/p/app/thc/colr");
                                this.state.thermalLighting = LightingProbe.describe(lightingPrefix);
                            } catch (Exception unavailable) {
                                this.state.thermalLighting = "Device did not return its lighting format";
                            }
                        }
                        sb.append("\nHeat-cycle lighting: ").append(this.state.thermalLighting);
                        this.state.metrics = sb.toString();
                        snapshot = this.state;
                        str2 = "Device metrics refreshed";
                    }
                    publish();
                    return;
                }
                writeBackup();
                snapshot = this.state;
                str2 = "Supported profile fields backed up locally";
            }
            snapshot.message = str2;
        } else {
            if (!Float.isFinite(f) || f < 204.5f || f > 310.0f) {
                throw new IllegalArgumentException("Target out of range");
            }
            if (Protocol.idle(this.state.state)) {
                if (i != this.state.selected) {
                    throw new IllegalStateException("Selected slot changed");
                }
                backupProfiles();
                saveProfile(i, this.state.current().name, f, this.state.current().duration);
                snapshot2 = this.state;
                str3 = "Selected profile target saved and read back";
            } else {
                if (this.state.state != 8) {
                    throw new IllegalStateException("Apply targets while idle or in a confirmed session");
                }
                if (this.endQueued.get()) {
                    return;
                }
                this.ble.write("/p/app/thc/temp", DeviceLights.seconds(f));
                if (Math.abs(SessionWire.target(this.ble.read("/p/app/thc/temp")) - f) > 1.5f) {
                    throw new IllegalStateException("Live target readback failed");
                }
                poll();
                snapshot2 = this.state;
                str3 = "Live target accepted; heater target is " + Store.formatTemp(this.state.deviceTarget, Store.fahrenheit(this));
            }
            snapshot2.message = str3;
        }
        publish();
    }

    private void end() throws Exception {
        if (this.curve != null && this.curve.active) {
            this.curve.active = false;
            this.curve.status = "Stopped · End requested";
            releaseCurve();
        }
        SessionLink link=requireSessionLink();
        pollHealth.reset();
        this.state.busy = true;
        this.state.message = "Sending End…";
        publish();
        link.end();
        poll();
        this.state.busy = false;
        this.state.stopUnconfirmed=Protocol.active(this.state.state);
        this.state.message = Protocol.active(this.state.state) ? "End acknowledged; device still reports an active cycle. Check the device." : "Device no longer reports an active heat cycle. Chamber may still be hot.";
        publish();
        schedulePoll();
    }

    public void m137lambda$onStartCommand$0$comzeuspeakwidgetPeakService(Intent intent,String action,int slot){
        if(!LiveNotice.accepts(published,intent)){
            if(END.equals(action))endQueued.set(false);
            if(DISCONNECT.equals(action))connectionQueued.set(false);
            if(state.connected&&!stopping)schedulePoll();
            return;
        }
        state.pending=action;publish();
        try {
            if(pollHealth.awaitingStart()&&!END.equals(action)&&!DISCONNECT.equals(action))return;
            if(START.equals(action)||CURVE_START.equals(action))ChamberCare.checkStart(this,state);
            if((START.equals(action)||CURVE_START.equals(action))&&policy().requested())try{reconcileStealth(true);}catch(Exception e){state.stealthConfirmed=false;state.lighting="Stealth requested; blackout unconfirmed: "+rootMessage(e);}
            if(curve!=null&&curve.active&&!END.equals(action)&&!DISCONNECT.equals(action)&&!STEALTH.equals(action)){state.message="End the current curve before changing settings";return;}
            if(CURVE_START.equals(action)){String program=intent.getStringExtra("curve_program");if(program!=null){CurveProgram parsed=CurveProgramStore.parse(program);String hardware=CurveStore.json(parsed.hardware()).toString();if(!hardware.equals(intent.getStringExtra("curve")))throw new IllegalArgumentException("Curve program mismatch");Store.prefs(this).edit().putString("active_curve_program",program).apply();CurveProgramStore.used(this,parsed.id);}startCurve(CurveStore.parse(intent.getStringExtra("curve")),slot);}
            else if(CURVE_PREPARE.equals(action))prepareCurve(CurveStore.parse(intent.getStringExtra("curve")),slot);
            else if(BOOST.equals(action)) boost(slot);
            else if(RESTORE.equals(action)&&intent.hasExtra("reviewed")){
                if(!state.deviceAddress.equals(intent.getStringExtra("peer")))throw new IllegalStateException("Device changed. Review the slot again.");
                restoreProfile(slot,intent.getStringExtra("reviewed"));
            }
            else if(STEALTH.equals(action)||BACKUP.equals(action)||RESTORE.equals(action)||METRICS.equals(action)||"lighting_diagnostic".equals(action)||TARGET_SET.equals(action)||BRIGHTNESS.equals(action))deviceAction(action,intent.getBooleanExtra("enabled",false),slot,intent.getFloatExtra("target",Float.NaN));
            else if(LIGHT_APPLY.equals(action)||LIGHT_OFF.equals(action))lighting(LIGHT_OFF.equals(action),intent.getIntExtra("color",0xffeab87c),intent.getIntExtra("effect",1),intent.getIntExtra("sleep_seconds",600),intent.getBooleanExtra("allow_solid_fallback",false));
            else if(SAVE_PROFILE.equals(action))saveProfile(slot,intent.getStringExtra("name"),intent.getFloatExtra("temp",Float.NaN),intent.getIntExtra("duration",0));
            else handle(action,slot);
        } catch(ChamberCare.Required due) {
            // No start was sent. Preserve the connection and never issue a compensating Stop.
            state.message=ChamberCare.NOTICE;
        } catch(Exception failure) {
            if(START.equals(action)||CURVE_START.equals(action)||END.equals(action)){sessionVisualsCancelled=true;visualStops.incrementAndGet();}
            state.busy=false;String reason=rootMessage(failure);
            if(CURVE_START.equals(action)){
                boolean attempted=curveStartAttempted||(curve!=null&&curve.active);
                if(curve!=null){curve.active=false;curve.status="Failed";curve.failure=reason;}releaseCurve();
                if(attempted&&state.connected&&!endQueued.get())try{ble.write(Protocol.MODE,new byte[]{8});poll();}catch(Exception cannotEnd){shutdown("Curve start failed; End unconfirmed. Check the physical device. "+reason);return;}
                state.message="Curve could not start: "+reason;
            } else if(LIGHT_APPLY.equals(action)||LIGHT_OFF.equals(action)){
                cancelCandle();
                state.lanternUntil=0;state.lanternColor=0;state.stealth=-1;state.lighting="Lighting status unavailable";state.message="Device lighting: "+reason;try{poll();}catch(Exception ignored){}
            } else if(BOOST.equals(action)) {
                state.message="Boost not confirmed. "+reason;
            } else state.message="Device action not confirmed: "+reason;
        } finally {
            if(CONNECT.equals(action)||DISCONNECT.equals(action))connectionQueued.set(false);
            state.pending="";if(configAction(action))configQueued.set(false);if(CURVE_START.equals(action))curveStartAttempted=false;
            if(START.equals(action)||CURVE_START.equals(action))startQueued.set(false);if(END.equals(action))endQueued.set(false);if(LIGHT_APPLY.equals(action)||LIGHT_OFF.equals(action))lightQueued.set(false);
            publish();if(state.connected&&!stopping)schedulePoll();
        }
    }

    private void handle(String str, int i) {
        if (this.stopping) {
            return;
        }
        try {
            if (CONNECT.equals(str)) {
                if (this.reconnectTask != null) {
                    this.reconnectTask.cancel(false);
                }
                this.retryScheduled = false;
                this.retries = 0;
                if (this.state.connected) {
                    return;
                }
                connect();
                return;
            }
            if (DISCONNECT.equals(str)) {
                String str2 = "Disconnected";
                if (this.curve != null && this.curve.active) {
                    try {
                        stopCurve("Aborted on disconnect");
                        str2 = Protocol.active(this.state.state) ? "Disconnected; device still reports active. Use its button." : "Disconnected after curve End";
                    } catch (Exception e) {
                        str2 = "Disconnected; curve End was not confirmed. Check the physical device.";
                    }
                }
                shutdown(str2);
                return;
            }
            if (SELECT.equals(str)) {
                Store.prefs(this).edit().remove("selected_favourite_curve").apply();
                select(i);
                return;
            }
            if (START.equals(str)) {
                start(i,false);
                return;
            }
            if (END.equals(str)) {
                end();
                return;
            }
            if (REFRESH.equals(str)) {
                requireConnection();
                poll();
                if (Protocol.idle(this.state.state)) {
                    readProfiles();
                    poll();
                } else {
                    this.state.message = "Refresh profiles when the device is idle";
                    publish();
                }
            }
        } catch (ChamberCare.Required due) {
            state.message=ChamberCare.NOTICE;
        } catch (Exception e2) {
            if(START.equals(str)&&state.connected&&initialized){
                state.busy=false;
                if(!liveLink()){
                    recover("Bluetooth disconnected during Start. Check the device.");
                    return;
                }
                // Validation can reject a Start before any write. A missing acknowledgement
                // after a write is ambiguous. Check the device, never resend the command.
                connectionEvent("start-unconfirmed",pollHealth.awaitingStart()?"ack":"validation",e2);
                if(!pollHealth.awaitingStart()) state.message="Start cancelled. "+rootMessage(e2);
                return;
            }
            String strRootMessage = rootMessage(e2);
            if (END.equals(str)) {
                if(state.connected&&liveLink()){
                    state.busy=false;
                    state.stopUnconfirmed=true;
                    state.message="Stop unconfirmed. Check the device and use its button if needed.";
                    return;
                }
                main.post(()->Toast.makeText(this,"Stop unconfirmed. Check the device.",Toast.LENGTH_LONG).show());
                strRootMessage = "Command not confirmed. Check the device and use its button to stop if needed. " + strRootMessage;
            }
            shutdown(strRootMessage);
        }
    }

    private byte[] readLamp(final String path)throws Exception{byte[] document=LightingRead.collect(new LightingRead.Io(){public boolean idle()throws Exception{return state.connected&&!endQueued.get()&&Protocol.idle(Protocol.u8(ble.read(Protocol.STATE)));}public byte[] read(int offset,int count)throws Exception{return ble.readAt(path,offset,count);}});return RuntimeLightProgram.structured(document)?LampCbor.document(document):document;}
    private void cancelCandle(){cancelCandle(false);}
    private void cancelCandle(boolean keepAudio){
        if(candleTask!=null)candleTask.cancel(false);candleTask=null;
        if(partyTask!=null)partyTask.cancel(false);partyTask=null;partyProgram=null;partyMode=-1;
        if(!keepAudio)MusicCaptureService.stop(this,false);
    }
    static boolean musicEffectActive(){PeakService current=instance;return current!=null&&current.partyProgram!=null&&current.partyMode==DeviceEffects.MUSIC;}
    static void stopMusicLamp(){
        PeakService current=instance;if(current==null||current.worker.isShutdown())return;
        try{current.worker.execute(()->{
            if(current.partyMode!=DeviceEffects.MUSIC)return;
            current.cancelCandle();
            if(current.state.connected&&!current.stopping&&Protocol.idle(current.state.state))try{current.lighting(true,0,1,600);}catch(Exception failure){current.state.message="Music capture stopped; check Lantern off in Lighting";current.state.busy=false;current.publish();}
        });}catch(java.util.concurrent.RejectedExecutionException ignored){}
    }
    private boolean partyAllowed(){return partyProgram!=null&&!stopping&&state.connected&&!endQueued.get()&&!startQueued.get()&&!lightQueued.get()&&!configQueued.get()&&!lightsBlocked()&&policy().allows(partyRevision)&&SystemClock.elapsedRealtime()<state.lanternUntil;}
    private void partyFrame(){
        partyTask=null;
        if(partyProgram==null)return;
        if(stopping||!state.connected||endQueued.get()||startQueued.get()||lightsBlocked()||!policy().allows(partyRevision)||SystemClock.elapsedRealtime()>=state.lanternUntil){cancelCandle();return;}
        if(lightQueued.get()||configQueued.get()||state.busy){partyTask=worker.schedule(this::partyFrame,250,TimeUnit.MILLISECONDS);return;}
        try{
            if(!Protocol.idle(Protocol.u8(ble.read(Protocol.STATE)))){cancelCandle();return;}
            if(partyMode==DeviceEffects.MUSIC&&!MusicCaptureService.capturing()){stopMusicLamp();return;}
            double speed=new double[]{.6,1,1.5}[Math.max(0,Math.min(2,Store.prefs(this).getInt("device_party_speed",1)))];
            DeviceEffects.Frame frame=DeviceEffects.frame(partyMode,(long)((SystemClock.elapsedRealtime()-partyStarted)*speed),state.lanternColor,MusicCaptureService.level());
            java.util.List<DeviceEffectProgram.Patch> patches=partyProgram.frame(frame,Store.prefs(this).getInt("device_brightness_cap",128));
            DeviceEffectProgram.send(new DeviceEffectProgram.Io(){public boolean allowed(){return partyAllowed();}public void write(DeviceEffectProgram.Patch patch)throws Exception{ble.lanternPatch(patch,()->partyAllowed());}},patches);
            if(partyAllowed())partyTask=worker.schedule(this::partyFrame,250,TimeUnit.MILLISECONDS);
        }catch(Exception failure){String name=DeviceEffects.name(partyMode);cancelCandle();state.lighting=name+" paused";state.message="Device lighting: "+name+" paused · "+rootMessage(failure);publish();}
    }
    private void candleFrame(){candleTask=null;if(stopping||!state.connected||endQueued.get()||startQueued.get()||lightsBlocked()||SystemClock.elapsedRealtime()>=state.lanternUntil)return;
      try{if(!Protocol.idle(Protocol.u8(ble.read(Protocol.STATE))))return;if(candleProgram==null)return;CandleProgram.Patch patch=candleProgram.at(SystemClock.elapsedRealtime()-candleStarted);if(patch!=null)ble.lanternBrightness(patch);candleTask=worker.schedule(this::candleFrame,350,java.util.concurrent.TimeUnit.MILLISECONDS);}catch(Exception e){state.lighting="Candle variation paused; native breathing retained · "+rootMessage(e);publish();}}
    private void lighting(boolean z,int i,int i2,int i3)throws Exception{lighting(z,i,i2,i3,false);}
    private void lighting(boolean z, int i, int i2, int i3, boolean allowSolidFallback) throws Exception {
        boolean usedSolidFallback=false;
        cancelCandle(!z&&i2==DeviceEffects.MUSIC);if(thermal!=null)thermal.manual();runtimeLightingOwned=false;
        requireConnection();
        if(!z&&i2==DeviceEffects.MUSIC&&!MusicCaptureService.capturing())throw new IllegalStateException("Open Device lighting and allow phone playback capture first");
        poll();
        if (this.state.busy || !this.state.fresh() || !Protocol.idle(this.state.state)) {
            throw new IllegalStateException("End the current session before changing lights");
        }
        this.state.busy = true;
        this.state.message = "Updating device lights…";
        publish();
        DeviceLights.Io io = new DeviceLights.Io() {
            @Override
            public boolean mayWrite() throws Exception {
                return ((!z&&lightsBlocked()) || PeakService.this.stopping || PeakService.this.endQueued.get() || !Protocol.idle(Protocol.u8(PeakService.this.ble.read(Protocol.STATE)))) ? false : true;
            }

            @Override
            public byte[] read(String str) throws Exception {
                return PeakService.this.ble.read(str);
            }

            @Override
            public void write(String str, byte[] bArr) throws Exception {
                PeakService.this.ble.write(str, bArr);
            }
        };
        if (z) {
            DeviceLights.off(io);
            this.state.lanternUntil = 0L;
            this.state.lanternColor = 0;
            this.state.lighting = "Lantern off";
        } else {
            if(lightsBlocked())throw new IllegalStateException("Turn Stealth off before applying device lighting");
            final int lightingRevision=policy().revision();
            int iU8 = Protocol.u8(this.ble.read("/u/app/ui/stlm"));
            if (iU8 > 1) {throw new IllegalStateException("Unsupported stealth state");}
            if(iU8==1){state.stealth=1;throw new IllegalStateException("Turn Stealth off before applying device lighting");}
            try {
                byte[] lanternHeader=ble.read(DeviceLights.COLOR);
                float fApply;
                if(lanternHeader.length==8&&DeviceLights.supported(lanternHeader)){if(i2==101||DeviceEffects.custom(i2)){if(!allowSolidFallback)throw new IllegalStateException("This effect needs the supported native lantern format; use Solid or Breathing on this firmware");i2=1;usedSolidFallback=true;MusicCaptureService.stop(this,false);}fApply=DeviceLights.apply(io,i,i2,i3);}
                else {
                    final int templateGeneration=connectionGeneration;
                    LanternControl.Applied applied=LanternControl.apply(new LanternControl.Io(){
                        public boolean idle()throws Exception{return templateGeneration==connectionGeneration&&policy().allows(lightingRevision)&&!endQueued.get()&&state.connected&&Protocol.idle(Protocol.u8(ble.read(Protocol.STATE)));}
                        public int selected(){return state.selected;}
                        public boolean fullLights(){return true;}
                        public byte[] cachedTemplate(){return lanternTemplateCache.at(templateGeneration);}
                        public void rememberTemplate(byte[] value){if(templateGeneration==connectionGeneration){lanternTemplateCache.put(templateGeneration,value);}}
                        public byte[] readAll(String path)throws Exception{if(!idle())throw new IllegalStateException("Lantern interrupted");return readLamp(path);}
                        public byte[] read(String path)throws Exception{return ble.read(path);}
                        public void program(byte[] data)throws Exception{ble.lanternProgram(data,()->templateGeneration==connectionGeneration&&policy().allows(lightingRevision)&&state.connected&&!endQueued.get()&&!stopping);}
                        public void write(String path,byte[] data)throws Exception{if(!idle())throw new IllegalStateException("Lantern interrupted");ble.write(path,data);}
                    },i,i2,i3,Store.prefs(this).getInt("device_brightness_cap",128),allowSolidFallback);
                    fApply=applied.remaining;i2=applied.effect;usedSolidFallback=applied.fallback;if(usedSolidFallback)MusicCaptureService.stop(this,false);
                }
                this.state.stealth = 0;
                this.state.lanternUntil = SystemClock.elapsedRealtime() + ((long) (fApply * 1000.0f));
                this.state.lanternColor = (16777215 & i) | (-16777216);
                this.state.lighting = DeviceEffects.name(i2);if(DeviceEffects.custom(i2)||i2==101){
                    partyProgram=new DeviceEffectProgram(RuntimeLightProgram.solid(0));partyMode=i2;partyRevision=lightingRevision;partyStarted=SystemClock.elapsedRealtime();
                    partyTask=worker.schedule(this::partyFrame,250,TimeUnit.MILLISECONDS);
                }
            } catch (Exception e) {
                throw e;
            }
        }
        this.state.busy = false;
        poll();
        this.state.message = z ? "Device confirmed lantern off" : "Device confirmed " + this.state.lighting.toLowerCase(Locale.UK) + " lighting · " + (i3 / 60) + " min"+(usedSolidFallback?" · selected animation unavailable; using Solid":"");
        publish();
    }

    private long lastNotice;
    private String lastMode="";
    private final Runnable refreshLater=()->refreshNotice(false);

    private Notification notification(){
        return LiveNotice.make(this,published,LiveNotice.locked(this));
    }
    void refreshNotice(boolean force){
        if(stopping||instance!=this||getBaseContext()==null)return;
        Store.Snapshot snap=published;
        String mode=snap.noticeToken+snap.pending+snap.status+snap.state+snap.stopUnconfirmed+snap.awaitingStart;
        long now=SystemClock.elapsedRealtime();
        main.removeCallbacks(refreshLater);
        if(!force&&mode.equals(lastMode)&&now-lastNotice<900){
            main.postDelayed(refreshLater,900-(now-lastNotice));return;
        }
        lastMode=mode;lastNotice=now;
        getSystemService(NotificationManager.class).notify(41,notification());
        if(LiveNotice.running(snap)&&snap.fresh())main.postDelayed(refreshLater,4500);
    }

    public void poll() throws Exception {
        SessionLink io=requireSessionLink();
        SessionRead.Core observation=SessionRead.core(io,this.curve!=null&&this.curve.active);
        if(pollHealth.resolveStart(observation.seen,observation.state)){
            state.message=Protocol.active(observation.state)?"":"Start not confirmed. Check the device.";
            connectionEvent(Protocol.active(observation.state)?"start-observed":"start-unconfirmed","observation",null);
        }
        int previousState=this.state.state,previousSlot=this.state.selected;
        if(!Protocol.active(observation.state)||!Protocol.active(previousState))state.stopUnconfirmed=false;
        boolean color=Protocol.active(observation.state)&&(!Protocol.active(previousState)||previousSlot!=observation.slot||this.state.activeLightSlot!=observation.slot);
        if(color){this.state.activeColor=0;this.state.activeLighting="Lighting data unavailable";this.state.activeLightSlot=observation.slot;}
        if(Protocol.active(previousState)&&!Protocol.active(observation.state))this.state.message="Heat cycle ended. Chamber may still be hot.";
        if(observation.state==7&&previousState!=7)this.state.initialTemp=this.state.fresh()&&Float.isFinite(this.state.temp)?this.state.temp:Float.NaN;
        if(observation.state!=7)this.state.initialTemp=Float.NaN;
        if(!Protocol.active(observation.state)||observation.state==7&&previousState!=7)sessionVisualsCancelled=false;
        this.state.state=observation.state;this.state.temp=observation.temperature;
        if(previousSlot!=observation.slot)Store.prefs(this).edit().putInt("last_profile",observation.slot).apply();
        this.state.selected=observation.slot;this.state.seen=observation.seen;this.state.status="Connected";
        if(observation.controlled||previousState!=observation.state||previousSlot!=observation.slot){
            this.state.elapsed=observation.elapsed;this.state.total=observation.total;this.state.deviceTarget=observation.target;
        }
        // A battery/timer/appearance read cannot withhold an already validated temperature.
        // Preserve the last observed clock during this short batch; never extrapolate it.
        publish();
        SessionRead.Extras extras=SessionRead.extras(io,observation,SystemClock.elapsedRealtime()>this.nextSlow||Protocol.active(previousState)&&Protocol.idle(observation.state),color);
        this.state.elapsed=extras.elapsed;this.state.total=extras.total;this.state.deviceTarget=extras.target;
        if(extras.slowAttempted){this.state.battery=extras.battery;this.state.charging=extras.charging;this.nextSlow=SystemClock.elapsedRealtime()+30000;}
        if(extras.color!=null)try{this.state.activeColor=LightCodec.rgb(extras.color);this.state.activeLighting=LightCodec.description(extras.color);}catch(IllegalArgumentException unavailable){connectionEvent("optional-unavailable","color",unavailable);}
        for(String unavailable:extras.unavailable)connectionEvent("optional-unavailable",unavailable,null);
        if(Protocol.active(observation.state)&&!Protocol.active(this.traceState)){trace.clear();this.traceOrigin=observation.seen;}
        if(Protocol.active(observation.state))trace.add((observation.seen-this.traceOrigin)/1000.0f,observation.temperature,this.state.deviceTarget);
        if(Protocol.active(this.traceState)&&!Protocol.active(observation.state))TraceStore.save(this,trace);
        this.traceState=observation.state;
        if(policy().requested())try{reconcileStealth(false);}catch(Exception e){state.stealth=-1;state.stealthConfirmed=false;state.lighting="Stealth change unconfirmed · tap Stealth in Control to retry.";}
        if(!io.connected())throw new IllegalStateException("Bluetooth transport disconnected");
        AnalyticsStore.observe(this,this.state,extras.slowAttempted);
        this.idlePolicy.observe(observation.state,observation.slot,SystemClock.elapsedRealtime());
        int colorNow=this.state.current().color;
        if(colorNow!=0){String key="palette_"+Store.prefs(this).getString("address","");if(Store.prefs(this).getInt(key,0)!=colorNow)Store.prefs(this).edit().putInt(key,colorNow).apply();}
        publish();
    }

    private void prepareCurve(HeatCurve heatCurve, int i) throws Exception {
        heatCurve.validate();
        requireConnection();
        poll();
        if (i != this.state.selected || !Protocol.idle(this.state.state)) {
            throw new IllegalStateException("Select an idle profile first");
        }
        backupProfiles();
        saveProfile(i, this.state.current().name, heatCurve.temp[0], (int) Math.ceil(heatCurve.duration()));
        this.state.message = "Selected profile prepared. Original supported fields are backed up; restore is available in Device tools.";
        publish();
    }

    private void publish() {
        if(thermal!=null)thermal.output(new ThermalFlow.Io(){
            public byte[] capture(){return thermalOriginal==null?null:thermalOriginal.clone();}
            public boolean stillOwned(int revision){return state.connected&&!endQueued.get()&&!stopping&&!lightsBlocked()&&curve!=null&&state.selected==curve.slot;}
            public void write(ThermalFlow.Frame frame,boolean nativeEffect)throws Exception{
                if(!stillOwned(0)||!state.fresh()||!(state.state==7||state.state==8||state.state==9))throw new IllegalStateException("Session lights paused");
                try{byte[] payload=RuntimeLightProgram.solid(ThermalPalette.scale(frame.color,frame.brightness));ble.runtimeLight(payload);runtimeLightingOwned=true;state.thermalLighting="Experimental curve LED write acknowledged · visual check pending";}
                catch(Exception failure){thermalOutputFailed=true;state.thermalLighting="Device LED output failed; app preview continues";throw failure;}
            }
            public void restore(byte[] original)throws Exception{if(!state.connected||endQueued.get()||stopping||lightsBlocked())return;ble.restoreRuntimeLight(original,()->state.connected&&!endQueued.get()&&!stopping&&!lightsBlocked());thermalOriginal=null;runtimeLightingOwned=false;state.thermalLighting="Previous runtime lighting restored";}
        },thermalOriginal!=null&&!thermalOutputFailed);
        if(thermal!=null)try{this.state.thermalFrame=thermal.update(this.state,this.curve,this.endQueued.get()||this.stopping);}catch(RuntimeException lightingFailure){this.state.thermalFrame=null;thermal.close();android.util.Log.w("ThermalFlow","Lighting preview paused; heat control unchanged",lightingFailure);}
        this.state.curveActive = this.curve != null && this.curve.active;
        this.state.curveStarted = this.state.curveActive && this.curve.started;
        if (this.curve != null) {
            this.state.curveStatus = this.curve.status + (this.curve.failure.isEmpty() ? "" : " · " + this.curve.failure);
            this.state.curveName = this.curve.curve.name;this.state.curveId=this.curve.curve.id;
            this.state.curveElapsed = this.curve.elapsed;
            this.state.curveDuration = this.curve.curve.duration();
            this.state.curveTarget = this.curve.confirmed;
        }
        Store.Snapshot snapshot = new Store.Snapshot();
        snapshot.thermalFrame=this.state.thermalFrame;
        snapshot.stealth = this.state.stealth; snapshot.stealthRequested=policy().requested();snapshot.stealthConfirmed=state.stealthConfirmed;
        snapshot.curveActive = this.state.curveActive;
        snapshot.curveStarted = this.state.curveStarted;
        snapshot.curveStatus = this.state.curveStatus;
        snapshot.curveName = this.state.curveName;snapshot.curveId=this.state.curveId;
        snapshot.curveElapsed = this.state.curveElapsed;
        snapshot.curveDuration = this.state.curveDuration;
        snapshot.curveTarget = this.state.curveTarget;
        snapshot.deviceTarget = this.state.deviceTarget;
        snapshot.metrics = this.state.metrics;
        snapshot.firmware = this.state.firmware;
        snapshot.thermalLighting = this.state.thermalLighting;
        snapshot.serial = this.state.serial;
        snapshot.activeColor = this.state.activeColor;
        snapshot.activeLightSlot = this.state.activeLightSlot;
        snapshot.activeLighting = this.state.activeLighting;
        snapshot.lanternUntil = this.state.lanternUntil;
        snapshot.initialTemp = this.state.initialTemp;
        snapshot.pending = this.state.pending;
        snapshot.charging = this.state.charging;
        snapshot.lanternColor = this.state.lanternColor;
        snapshot.lighting = this.state.lighting;
        snapshot.connected = this.state.connected&&initialized;
        snapshot.awaitingStart=snapshot.connected&&pollHealth.awaitingStart();
        snapshot.busy = snapshot.awaitingStart || this.state.busy || !initialized&&CONNECT.equals(state.pending);
        snapshot.status = !initialized&&CONNECT.equals(state.pending)?"Connecting…":this.state.status;
        snapshot.message = this.state.message;
        snapshot.device = snapshot.connected?this.state.device:"";
        snapshot.deviceAddress=snapshot.connected?this.state.deviceAddress:"";snapshot.modelCode=snapshot.connected?this.state.modelCode:-1;snapshot.hardwareFamily=snapshot.connected?this.state.hardwareFamily:"unknown";
        snapshot.state = this.state.state;
        snapshot.battery = this.state.battery;
        snapshot.selected = this.state.selected;
        snapshot.temp = this.state.temp;
        snapshot.elapsed = this.state.elapsed;
        snapshot.total = this.state.total;
        snapshot.seen = this.state.seen;
        for (int i = 0; i < 4; i++) {
            Store.Profile profile = this.state.profiles[i];
            Store.Profile profile2 = new Store.Profile(i);
            profile2.name = profile.name;
            profile2.temp = profile.temp;
            profile2.duration = profile.duration;
            profile2.valid = profile.valid;
            profile2.color = profile.color;
            profile2.lighting = profile.lighting;
            snapshot.profiles[i] = profile2;
        }
        snapshot.stopUnconfirmed=state.stopUnconfirmed&&LiveNotice.running(snapshot);
        if(snapshot.connected){
            Store.Snapshot prev=published;
            boolean newCycle=prev.state!=7&&snapshot.state==7;
            snapshot.noticeToken=prev.connected&&prev.deviceAddress.equals(snapshot.deviceAddress)
                &&LiveNotice.running(prev)==LiveNotice.running(snapshot)&&!newCycle
                ?prev.noticeToken:java.util.UUID.randomUUID().toString();
        }
        this.published = snapshot;
        this.main.post(new Runnable() {
            @Override
            public final void run() {
                PeakService.this.m138lambda$publish$5$comzeuspeakwidgetPeakService();
            }
        });
    }

    private void readProfiles() throws Exception {
        this.state.busy = true;
        publish();
        try {
        JSONArray supported=new JSONArray();
        for (int i = 0; i < 4 && !this.endQueued.get(); i++) {
            Store.Profile profile = new Store.Profile(i);
            String str = "/u/app/hc/" + i;
            byte[] nameBytes=this.ble.read(str+"/name");
            profile.name=Protocol.name(nameBytes);
            if (profile.name.isEmpty()) {
                profile.name = "Profile " + (i + 1);
            }
            byte[] tempBytes=this.ble.read(str+"/temp"),timeBytes=this.ble.read(str+"/time");
            profile.temp=Protocol.temperature(tempBytes);profile.duration=Protocol.duration(timeBytes);
            if(Protocol.profileSetting(str+"/name",nameBytes)&&Protocol.profileSetting(str+"/temp",tempBytes)&&Protocol.profileSetting(str+"/time",timeBytes))
                supported.put(new JSONArray().put(Base64.encodeToString(nameBytes,2)).put(Base64.encodeToString(tempBytes,2)).put(Base64.encodeToString(timeBytes,2)));
            profile.valid = profile.temp >= 100.0f && profile.temp <= 350.0f && profile.duration >= 1 && profile.duration <= 3600;
            if (Protocol.idle(this.state.state) && !this.endQueued.get()) {
                try {
                    byte[] bArr = this.ble.read(str + "/colr");
                    profile.color = LightCodec.rgb(bArr);
                    profile.lighting = LightCodec.description(bArr);
                } catch (Exception e) {
                }
            }
            this.state.profiles[i] = profile;
        }
        if(supported.length()==4&&!InsightStore.key(state.deviceAddress).isEmpty()&&!endQueued.get()){
            String key="slot_copy_"+state.deviceAddress;
            JSONObject copy=new JSONObject().put("schema",1).put("device",state.deviceAddress).put("firmware",state.firmware).put("slots",supported);
            if(!copy.toString().equals(Store.prefs(this).getString(key,"")))Store.prefs(this).edit().putString(key,copy.toString()).apply();
        }
        if (Protocol.idle(this.state.state) && !this.endQueued.get()) {
            try {
                float fRemaining = DeviceLights.remaining(this.ble.read("/p/app/ltrn/remt"));
                if (fRemaining > 0.0f) {
                    this.state.lanternUntil = SystemClock.elapsedRealtime() + ((long) (fRemaining * 1000.0f));
                    if(partyProgram!=null)this.state.lighting=DeviceEffects.name(partyMode);
                    else if(candleTask!=null)this.state.lighting="Candle flicker";
                    else {byte[] bArr2 = this.ble.read("/p/app/ltrn/colr");this.state.lanternColor = LightCodec.rgb(bArr2);this.state.lighting = LightCodec.description(bArr2);}
                } else {
                    cancelCandle();this.state.lanternUntil=0;
                    this.state.lanternColor = 0;
                    this.state.lighting = "No active lantern reported";
                }
            } catch (Exception e2) {
                this.state.lanternColor = 0;
                this.state.lighting = "Experience metadata unavailable";
            }
        }
        if (Protocol.idle(this.state.state) && !this.endQueued.get()) {
            try {
                int iU8 = Protocol.u8(this.ble.read("/u/app/ui/stlm"));
                Store.Snapshot snapshot = this.state;
                if (iU8 > 1) {
                    iU8 = -1;
                }
                snapshot.stealth = iU8;
            } catch (Exception e3) {
                this.state.stealth = -1;
            }
        }
        this.state.busy = false;
        if (!this.endQueued.get()) {
            this.profileSync.refreshed(SystemClock.elapsedRealtime(), this.state.selected);
        }
        Store.saveProfiles(this, this.state);
        publish();
        int i2 = this.state.current().color;
        if (i2 != 0) {
            Store.prefs(this).edit().putInt("palette_" + Store.prefs(this).getString("address", ""), i2).apply();
        }
        } finally {this.state.busy=false;}
    }

    private void recover(String str) {
        connectionEvent("recover","connection",null);
        this.pollHealth.reset();
        if (this.curve != null && this.curve.active) {
            this.curve.interrupted(str);
            releaseCurve();
            shutdown("Curve interrupted. Check device; no targets will be replayed. " + str);
            return;
        }
        if (this.stopping || this.retryScheduled) {
            return;
        }
        if (!Store.prefs(this).getBoolean("auto_reconnect", true) || this.retries >= 3) {
            shutdown(str + " Tap Reconnect in the app.");
            return;
        }
        AnalyticsStore.disconnected(this);
        traceState=-1;
        this.retryScheduled = true;
        this.connectionGeneration++;
        if (this.polling != null) {
            this.polling.cancel(false);
        }
        if (this.ble != null) {
            this.ble.close();
            this.ble = null;
            sessionLink = null;
        }
        this.state.connected = false;this.state.device="";this.state.deviceAddress="";this.state.modelCode=-1;this.state.hardwareFamily="unknown";
        this.state.busy = false;
        this.state.seen = 0L;
        this.state.temp = Float.NaN;
        this.state.status = "Reconnecting…";
        this.state.message = str;
        publish();
        this.retries = this.retries + 1;
        this.reconnectTask = this.worker.schedule(new Runnable() {
            @Override
            public final void run() {
                PeakService.this.m139lambda$recover$4$comzeuspeakwidgetPeakService();
            }
        }, new int[]{3, 8, 15}[this.retries-1], TimeUnit.SECONDS);
    }

    private void releaseCurve() {
        if (this.curveWake != null && this.curveWake.isHeld()) {
            this.curveWake.release();
        }
        Store.prefs(this).edit().putBoolean("curve_journal", false).apply();
    }

    static void request(Context context, String str, int i) {
        try {
            context.startForegroundService(new Intent(context, (Class<?>) PeakService.class).setAction(str).putExtra("origin",context.getClass().getSimpleName()).putExtra("slot", i));
        } catch (Exception e) {
            Toast.makeText(context, "Open Puffco+ to reconnect first", 1).show();
        }
    }

    private void requireConnection() {
        if (this.ble == null || !this.state.connected) {
            throw new IllegalStateException("Reconnect in the app first");
        }
    }

    private void restoreProfile(int i) throws Exception {restoreProfile(i,Store.prefs(this).getString(backupKey(),""));}
    private void restoreProfile(int i,String reviewed) throws Exception {
        requireConnection();
        poll();
        if (i < 0 || i > 3 || !Protocol.idle(this.state.state)) {
            throw new IllegalStateException("Restore one selected slot while idle");
        }
        JSONObject jSONObject = new JSONObject(reviewed);
        if (!this.state.deviceAddress.equals(jSONObject.getString("device")) || jSONObject.getInt("schema") != 1 || !jSONObject.getString("device").equals(Store.prefs(this).getString("address", "")) || (!this.state.firmware.isEmpty() && !jSONObject.optString("firmware", "").isEmpty() && !this.state.firmware.equals(jSONObject.getString("firmware")))) {
            throw new IllegalStateException("Backup belongs to another device or firmware");
        }
        JSONArray jSONArray = jSONObject.getJSONArray("slots").getJSONArray(i);
        String[] strArr = {"/u/app/hc/" + i + "/name", "/u/app/hc/" + i + "/temp", "/u/app/hc/" + i + "/time"};
        byte[][] bArr = new byte[3][];
        byte[][] bArr2 = new byte[3][];
        for (int i2 = 0; i2 < 3; i2++) {
            bArr[i2] = this.ble.read(strArr[i2]);
            bArr2[i2] = Base64.decode(jSONArray.getString(i2), 2);
            if (!Protocol.profileSetting(strArr[i2], bArr2[i2]) || !Protocol.profileSetting(strArr[i2], bArr[i2])) {
                throw new IllegalStateException("Backup or current slot contains unsupported values");
            }
            if (i2 == 2) {
                bArr2[i2] = Protocol.restoreDurationLike(bArr[i2], Protocol.duration(bArr2[i2]));
            }
        }
        this.state.busy = true;
        publish();
        ProfileTransaction.apply(new ProfileTransaction.Io() {
            @Override
            public boolean mayWrite() throws Exception {
                return !PeakService.this.endQueued.get() && Protocol.idle(Protocol.u8(PeakService.this.ble.read(Protocol.STATE)));
            }

            @Override
            public byte[] read(String str) throws Exception {
                return PeakService.this.ble.read(str);
            }

            @Override
            public void write(String str, byte[] bArr3) throws Exception {
                PeakService.this.ble.write(str, bArr3);
            }
        }, strArr, bArr, bArr2);
        this.state.busy = false;
        readProfiles();
        poll();
        this.state.message = "Slot " + (i + 1) + " restored and read back";
        publish();
    }

    static String rootMessage(Throwable th) {
        while (th.getCause() != null) {
            th = th.getCause();
        }
        return th instanceof TimeoutException ? "Bluetooth reply timed out" : th.getMessage() == null ? th.getClass().getSimpleName() : th.getMessage();
    }

    private void saveProfile(int i, String str, float f, int i2) throws Exception {
        requireConnection();
        if (i < 0 || i > 3 || str == null || str.trim().isEmpty() || str.getBytes(StandardCharsets.UTF_8).length > 31 || !Float.isFinite(f) || f < 204.4f || f > 340.0f || i2 < 15 || i2 > 120) {
            throw new IllegalArgumentException("Invalid profile values");
        }
        poll();
        if (!this.state.fresh() || !Protocol.idle(this.state.state) || this.state.busy) {
            throw new IllegalStateException("Device must be idle");
        }
        String str2 = "/u/app/hc/" + i;
        String[] strArr = {str2 + "/name", str2 + "/temp", str2 + "/time"};
        byte[][] bArr = {this.ble.read(strArr[0]), this.ble.read(strArr[1]), this.ble.read(strArr[2])};
        Protocol.temperature(bArr[1]);
        Protocol.duration(bArr[2]);
        byte[][] bArr2 = {str.getBytes(StandardCharsets.UTF_8), ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putFloat(f).array(), Protocol.durationLike(bArr[2], i2)};
        this.state.busy = true;
        this.state.message = "Saving profile…";
        publish();
        try {
            ProfileTransaction.apply(new ProfileTransaction.Io() {
                @Override
                public boolean mayWrite() throws Exception {
                    return !PeakService.this.endQueued.get() && Protocol.idle(Protocol.u8(PeakService.this.ble.read(Protocol.STATE)));
                }

                @Override
                public byte[] read(String str3) throws Exception {
                    return PeakService.this.ble.read(str3);
                }

                @Override
                public void write(String str3, byte[] bArr3) throws Exception {
                    PeakService.this.ble.write(str3, bArr3);
                }
            }, strArr, bArr, bArr2);
            this.state.busy = false;
            readProfiles();
            poll();
            this.state.message = "Profile saved and read back from the device.";
            publish();
        } catch (Exception e) {
            this.state.profiles[i].valid = false;
            Store.saveProfiles(this, this.state);
            throw e;
        }
    }

    private void schedulePoll() {
        if(pollHealth.awaitingStart()){
            schedulePollAfter(PollHealth.START_SETTLE_MS);
            return;
        }
        schedulePollAfter(((this.curve == null || !this.curve.active) && SystemClock.elapsedRealtime() >= this.fastUntil && !this.profileSync.due(SystemClock.elapsedRealtime(), this.state.state, this.state.selected, this.state.busy || this.startQueued.get() || this.endQueued.get() || this.lightQueued.get())) ? this.idlePolicy.nextDelay(this.state.state, SystemClock.elapsedRealtime(), this.lastInteraction) : 700L);
    }

    private void schedulePollAfter(long delayMs) {
        if (this.polling != null) {
            this.polling.cancel(false);
        }
        if (this.stopping || !this.state.connected) {
            return;
        }
        this.polling = this.worker.schedule(new Runnable() {
            @Override
            public final void run() {
                PeakService.this.m140lambda$schedulePoll$3$comzeuspeakwidgetPeakService();
            }
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    private void select(int i) throws Exception {
        requireConnection();
        if (i < 0 || i > 3) {
            throw new IllegalStateException("Invalid profile");
        }
        poll();
        if (!Protocol.idle(this.state.state)) {
            this.state.message = "End the current session before changing profiles.";
            publish();
            return;
        }
        if (!this.state.profiles[i].valid) {
            throw new IllegalStateException("Profile could not be validated");
        }
        this.state.busy = true;
        publish();
        this.ble.write(Protocol.PROFILE, new byte[]{(byte) i});
        poll();
        if (this.state.selected != i) {
            throw new IllegalStateException("Device did not confirm profile selection");
        }
        this.state.busy = false;
        this.state.message = "Selected " + this.state.current().name + ". Tap Start when ready.";
        publish();
    }

    private void shutdown(String str) {
        connectionEvent("shutdown","connection",null);
        this.pollHealth.reset();
        cancelCandle();
        if(thermal!=null)thermal.close();
        AnalyticsStore.disconnected(this);
        TraceStore.save(this, trace);
        if (this.stopping) {
            return;
        }
        if (this.curve != null && this.curve.active) {
            str = "Curve interrupted. Check the physical device. " + str;
            this.curve.interrupted(str);
        }
        releaseCurve();
        this.stopping = true;
        this.connectionGeneration++;
        if (this.reconnectTask != null) {
            this.reconnectTask.cancel(false);
        }
        if (this.polling != null) {
            this.polling.cancel(false);
        }
        if (this.ble != null) {
            this.ble.close();
            this.ble = null;
            sessionLink = null;
        }
        this.state.connected = false;this.state.device="";this.state.deviceAddress="";this.state.modelCode=-1;this.state.hardwareFamily="unknown";
        this.state.busy = false;
        this.state.status = "Disconnected";
        this.state.message = str;
        this.state.seen = 0L;
        this.state.temp = Float.NaN;
        this.state.elapsed = Float.NaN;
        this.state.total = Float.NaN;
        Store.prefs(this).edit().putString("last_message", str).apply();
        publish();
        this.main.post(new Runnable() {
            @Override
            public final void run() {
                PeakService.this.m141lambda$shutdown$6$comzeuspeakwidgetPeakService();
            }
        });
    }

    static boolean canManage(Context c){
        PeakService service=instance;
        if(service==null)return true;
        Store.Snapshot s=service.published;
        return !service.startQueued.get()&&!service.endQueued.get()&&!service.connectionQueued.get()
            &&!s.awaitingStart&&!s.busy&&s.pending.isEmpty()&&!s.curveActive
            &&(s.connected?ChamberCare.idle(s):!service.retryScheduled&&"Disconnected".equals(s.status));
    }

    static Store.Snapshot snapshot(Context context) {
        PeakService peakService = instance;
        return peakService == null ? Store.cached(context) : peakService.published;
    }

    private void start(int i,boolean controlled) throws Exception {
        SessionLink link=requireSessionLink();
        if (this.lastStartAttempt > 0 && SystemClock.elapsedRealtime() - this.lastStartAttempt < PollHealth.START_CONFIRM_MS) {
            this.state.message = "Wait before starting again";
            publish();
            return;
        }
        if (this.state.busy) {
            throw new IllegalStateException("Wait for the current command before starting");
        }
        poll();
        if (!Protocol.idle(this.state.state)) {
            this.state.message = "Start is available while the device is idle.";
            publish();
            return;
        }
        if (!SessionGate.canStart(this.state.connected, this.state.busy, SystemClock.elapsedRealtime() - this.state.seen, this.state.state, this.state.selected, i, this.state.current().valid)) {
            throw new IllegalStateException("Profile or connection changed. Check it and tap Start again");
        }
        Store.Profile profileCurrent = this.state.current();
        String str = "/u/app/hc/" + this.state.selected;
        float fTemperature = Protocol.temperature(link.read(str + "/temp",4000));
        int iDuration = Protocol.duration(link.read(str + "/time",4000));
        if (!profileCurrent.valid || Math.abs(fTemperature - profileCurrent.temp) > 0.1f || iDuration != profileCurrent.duration) {
            throw new IllegalStateException("Profile settings changed. Refresh profiles and review before starting");
        }
        if (!this.state.fresh() || !Protocol.idle(Protocol.u8(link.read(Protocol.STATE,4000)))) {
            throw new IllegalStateException("Device state changed before Start");
        }
        // A fresh poll can close the session that reached the cleaning limit.
        ChamberCare.checkStart(this,state);
        if (this.endQueued.get() || !link.connected()) {
            throw new IllegalStateException("Device or command changed before Start");
        }
        this.lastStartAttempt = SystemClock.elapsedRealtime();
        this.state.busy = true;
        if(!controlled){
            // The heater can change state before the next sensor sample is readable.
            // Leave Stop available and hand confirmation to the serial read-only poll.
            pollHealth.startSent(lastStartAttempt);
            state.message="";
            publish();
            try {
                if(endQueued.get()){
                    pollHealth.reset();
                    return;
                }
                link.start();
            } finally {
                state.busy=false;
            }
            return;
        }
        this.state.message = "Sending Start…";
        publish();
        if (this.endQueued.get()) throw new IllegalStateException("End requested before Start");
        link.start();
        poll();
        this.state.busy = false;
        this.state.stopUnconfirmed=false;
        this.state.message = Protocol.active(this.state.state) ? "Device reports an active heat cycle." : "Start acknowledged. Waiting for device state.";
        publish();
    }

    private void startCurve(HeatCurve heatCurve, int i) throws Exception {
        requireConnection();
        heatCurve.validate();
        poll();
        ChamberCare.checkStart(this,state);
        if (i != this.state.selected || !Protocol.idle(this.state.state) || this.endQueued.get()) {
            throw new IllegalStateException("Select an idle device profile first");
        }
        Store.Profile profileCurrent = this.state.current();
        if (!profileCurrent.valid || Math.abs(profileCurrent.temp - heatCurve.temp[0]) > 0.2f || profileCurrent.duration < heatCurve.duration() || profileCurrent.duration > 120) {
            throw new IllegalStateException("Back up and prepare the selected profile before starting");
        }
        if(runtimeLightingOwned&&thermalOriginal!=null&&state.connected&&!endQueued.get()&&!lightsBlocked())try{ble.restoreRuntimeLight(thermalOriginal,()->state.connected&&!endQueued.get()&&!stopping&&!lightsBlocked());}catch(Exception lightingRestore){state.thermalLighting="Prior LED restore unconfirmed; heating remains available";}
        cancelCandle();runtimeLightingOwned=false;thermalOriginal=null;thermalOutputFailed=false;
        if(Store.prefs(this).getBoolean("thermal_device_experimental",false)&&Store.prefs(this).getBoolean("thermal_flow",false))try{
            thermalOriginal=LightingRead.collect(new LightingRead.Io(){public boolean idle()throws Exception{return !lightsBlocked()&&!endQueued.get()&&state.connected&&Protocol.idle(Protocol.u8(ble.read(Protocol.STATE)));}public byte[] read(int offset,int count)throws Exception{return ble.readAt(RuntimeLightProgram.PATH,offset,count);}});
            if(!RuntimeLightProgram.structured(thermalOriginal))thermalOriginal=null;
            if(thermalOriginal!=null)lanternTemplateCache.put(connectionGeneration,thermalOriginal);
        }catch(Exception lightUnavailable){state.thermalLighting="Lighting backup unavailable; app preview only";}
        final int slot=i;
        CurveStartTransaction.start(new CurveStartTransaction.Io(){
            public boolean ready()throws Exception{return !endQueued.get()&&state.connected&&Protocol.idle(Protocol.u8(ble.read(Protocol.STATE)))&&Protocol.u8(ble.read(Protocol.PROFILE))==slot;}
            public void select(int selected)throws Exception{ble.write(Protocol.PROFILE,new byte[]{(byte)selected});}
            public float target()throws Exception{return SessionWire.target(ble.read(SessionWire.TARGET));}
            public int duration()throws Exception{return Protocol.duration(ble.read("/p/app/thc/time"));}
            public float temperatureOverride()throws Exception{return Protocol.f32(ble.read(SessionWire.TEMP_OVERRIDE));}
            public float timeOverride()throws Exception{return Protocol.f32(ble.read(SessionWire.TIME_OVERRIDE));}
            public void start()throws Exception{curveStartAttempted=true;PeakService.this.start(slot,true);}
        },slot,heatCurve.temp[0],(int)Math.ceil(heatCurve.duration()));
        if(endQueued.get())throw new IllegalStateException("End requested during Start");
        this.curve = new CurveRunner(heatCurve, i, SystemClock.elapsedRealtime());
        this.curve.initialMeasured=this.state.temp;
        this.curveStartAttempted = false;
        Store.prefs(this).edit().putBoolean("curve_journal", true).apply();
        this.curveWake = ((PowerManager) getSystemService(PowerManager.class)).newWakeLock(1, "PuffcoPlus:curve");
        this.curveWake.acquire(240000L);
        this.state.message = "Start sent · waiting for device heating confirmation. Keep Bluetooth connected.";
        publish();
    }

    private void stopCurve(String str) throws Exception {
        boolean z = this.curve != null && this.curve.active;
        if (this.curve != null) {
            this.curve.active = false;
            this.curve.status = str;
        }
        releaseCurve();
        if (this.state.connected && z) {
            this.ble.write(Protocol.MODE, new byte[]{8});
            poll();
            if (Protocol.active(this.state.state)) {
                this.state.message = "End sent; device still reports active. Check the device.";
            }
        }
        publish();
    }

    private void tickCurve() throws Exception {
        final CurveRunner curveRunner = this.curve;
        curveRunner.tick(SystemClock.elapsedRealtime(), this.state.state, this.state.selected, this.state.elapsed, this.state.fresh(), this.state.deviceTarget, new CurveRunner.Io() {
            @Override public float measured(){return PeakService.this.state.temp;}
            @Override public boolean stopped(){return PeakService.this.state.connected&&PeakService.this.state.fresh()&&Protocol.idle(PeakService.this.state.state);}

            @Override
            public boolean cancelled() {
                return PeakService.this.endQueued.get() || PeakService.this.stopping || PeakService.this.curve != curveRunner;
            }

            @Override
            public void end() throws Exception {
                if (PeakService.this.endQueued.get() || !PeakService.this.state.connected) {
                    return;
                }
                PeakService.this.ble.write(Protocol.MODE, new byte[]{8});
                PeakService.this.poll();
            }

            @Override
            public float setTarget(float f) throws Exception {
                if (cancelled() || !PeakService.this.state.fresh() || PeakService.this.state.state != 8 || PeakService.this.state.selected != curveRunner.slot) {
                    throw new IllegalStateException("Curve cancelled");
                }
                if (Protocol.u8(PeakService.this.ble.read(Protocol.STATE)) != 8 || cancelled()) {
                    throw new IllegalStateException("Device state changed");
                }
                SessionWire.target(PeakService.this.ble.read("/p/app/thc/temp"));
                if (cancelled()) {
                    throw new IllegalStateException("End requested");
                }
                PeakService.this.ble.write("/p/app/thc/temp", DeviceLights.seconds(f));
                if (cancelled()) {
                    throw new IllegalStateException("End requested");
                }
                float fTarget = SessionWire.target(PeakService.this.ble.read("/p/app/thc/temp"));
                if (Math.abs(fTarget - f) > 1.5f) {
                    throw new IllegalStateException("Live target rejected");
                }
                if (cancelled()) {
                    throw new IllegalStateException("End requested");
                }
                PeakService.this.state.deviceTarget = SessionWire.target(PeakService.this.ble.read("/p/app/htr/tcmd"));
                return fTarget;
            }
        });
        if (!curveRunner.active) {
            releaseCurve();
            if (Protocol.active(this.state.state)) {
                curveRunner.status += " · check device";
            }
        }
        publish();
    }

    private void writeBackup() throws Exception {
        requireConnection();
        poll();
        if (!Protocol.idle(this.state.state) || this.endQueued.get()) {
            throw new IllegalStateException("Back up while idle");
        }
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("schema", 1);
        jSONObject.put("device", Store.prefs(this).getString("address", ""));
        jSONObject.put("firmware", this.state.firmware);
        jSONObject.put("created", System.currentTimeMillis());
        JSONArray jSONArray = new JSONArray();
        for (int i = 0; i < 4; i++) {
            if (this.endQueued.get() || !Protocol.idle(Protocol.u8(this.ble.read(Protocol.STATE)))) {
                throw new IllegalStateException("Backup interrupted");
            }
            JSONArray jSONArray2 = new JSONArray();
            String[] strArr = {"name", "temp", "time"};
            for (int i2 = 0; i2 < 3; i2++) {
                String str = strArr[i2];
                if (this.endQueued.get()) {
                    throw new IllegalStateException("Backup interrupted by End");
                }
                String str2 = "/u/app/hc/" + i + "/" + str;
                byte[] bArr = this.ble.read(str2);
                if (!Protocol.profileSetting(str2, bArr)) {
                    throw new IllegalStateException("A profile field cannot be restored safely");
                }
                jSONArray2.put(Base64.encodeToString(bArr, 2));
            }
            jSONArray.put(jSONArray2);
        }
        jSONObject.put("slots", jSONArray);
        Store.prefs(this).edit().putString(backupKey(), jSONObject.toString()).apply();
    }

    void m135lambda$connect$1$comzeuspeakwidgetPeakService(int i) {
        if (i == this.connectionGeneration) {
            connectionEvent("gatt-disconnected","callback",null);
            recover("Bluetooth disconnected. Use the device button if heating.");
        }
    }

    void m136lambda$connect$2$comzeuspeakwidgetPeakService(final int i) {
        if (this.stopping) {
            return;
        }
        this.worker.execute(new Runnable() {
            @Override
            public final void run() {
                PeakService.this.m135lambda$connect$1$comzeuspeakwidgetPeakService(i);
            }
        });
    }

    void m138lambda$publish$5$comzeuspeakwidgetPeakService() {
        PeakWidget.updateAll(this);
        if (this.stopping) {
            return;
        }
        refreshNotice(false);
    }

    void m139lambda$recover$4$comzeuspeakwidgetPeakService() {
        this.retryScheduled = false;
        if (this.stopping || this.state.connected) {
            return;
        }
        try {
            connect();
        } catch (Exception e) {
            recover("Reconnect failed: " + rootMessage(e));
        }
    }

    void m140lambda$schedulePoll$3$comzeuspeakwidgetPeakService() {
        if (this.stopping || !this.state.connected) {
            return;
        }
        final boolean controlled=this.curve!=null&&this.curve.active;
        String stage="session-read";
        try {
            poll();
            if (this.curve != null && this.curve.active) {
                stage="curve-tick";
                tickCurve();
            }
            long jElapsedRealtime = SystemClock.elapsedRealtime();
            boolean z = this.curve != null && this.curve.active;
            if (!z && !pollHealth.awaitingStart()) {
                if (this.profileSync.due(jElapsedRealtime, this.state.state, this.state.selected, this.state.busy || this.startQueued.get() || this.endQueued.get() || this.lightQueued.get())) {
                    stage="profile-read";
                    readProfiles();
                    poll();
                    jElapsedRealtime = SystemClock.elapsedRealtime();
                }
            }
            long j = jElapsedRealtime;
            if (!z && !pollHealth.awaitingStart()) {
                if (this.idlePolicy.disconnect(this.state.state, j, this.lastInteraction, this.state.busy || this.startQueued.get() || this.endQueued.get() || this.partyProgram!=null)) {
                    stage="idle-check";
                    if (this.idlePolicy.disconnect(Protocol.u8(this.ble.read(Protocol.STATE)), SystemClock.elapsedRealtime(), this.lastInteraction, this.state.busy || this.startQueued.get() || this.endQueued.get() || this.partyProgram!=null)) {
                        shutdown("Disconnected after 10 min idle");
                        return;
                    }
                    poll();
                }
            }
            this.pollHealth.success();
            schedulePoll();
        } catch (Exception e) {
            boolean transport=liveLink();
            if(this.pollHealth.retry(SystemClock.elapsedRealtime(),transport,controlled,Protocol.active(state.state))){
                connectionEvent("read-retry",stage,e);
                publish();
                schedulePollAfter(PollHealth.RETRY_MS);
                return;
            }
            connectionEvent("read-failed",stage,e);
            if (!controlled) {
                recover("Device check failed: " + rootMessage(e) + ". Use the device button if heating.");
            } else {
                try {
                    stopCurve("Failed");
                } catch (Exception e2) {
                }
                shutdown("Curve interrupted. Check the device and use its button to stop. " + rootMessage(e));
            }
        }
    }

    void m141lambda$shutdown$6$comzeuspeakwidgetPeakService() {
        stopForeground(1);
        stopSelf();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        TraceStore.restore(this, trace);
        this.state = Store.cached(this);
        if (Store.prefs(this).getBoolean("curve_journal", false)) {
            this.state.curveStatus = "Interrupted · check device";
            this.state.message = "A curve was interrupted. Check the device; it has not been resumed.";
            Store.prefs(this).edit().putBoolean("curve_journal", false).apply();
        }
        ((NotificationManager) getSystemService(NotificationManager.class)).createNotificationChannel(new NotificationChannel("connection", "Peak Pro connection", 2));
        publish();
    }

    @Override
    public void onDestroy() {
        AnalyticsStore.disconnected(this);
        boolean z = this.curve != null && this.curve.active;
        if (z) {
            this.curve.interrupted("Service stopped");
        }
        releaseCurve();
        if (z) {
            Store.prefs(this).edit().putBoolean("curve_journal", true).apply();
        }
        this.stopping = true;
        main.removeCallbacks(refreshLater);
        if (instance == this) {
            instance = null;
        }
        if (this.polling != null) {
            this.polling.cancel(false);
        }
        if (this.ble != null) {
            this.ble.close();
        }
        cancelCandle();this.worker.shutdownNow();
        PeakWidget.updateAll(this);
        if(thermal!=null)thermal.close();if(thermalPreferences!=null)Store.prefs(this).unregisterOnSharedPreferenceChangeListener(thermalPreferences);
        super.onDestroy();
    }

    @Override
    public int onStartCommand(final Intent intent, int i, int i2) {
        if (checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != 0) {
            stopSelf();
            return 2;
        }
        if(intent!=null&&!LiveNotice.accepts(published,intent)){
            if(!published.connected&&ble==null&&!connectionQueued.get())stopSelf(i2);
            return START_NOT_STICKY;
        }
        startForeground(41, notification());
        if (intent == null) {
            stopSelf();
            return 2;
        }
        final String action = intent.getAction();
        if(END.equals(action))Store.prefs(this).edit().putString("last_curve_stop","End requested at "+System.currentTimeMillis()+" · "+intent.getStringExtra("origin")).apply();
        final int intExtra = intent.getIntExtra("slot", -1);
        if (action == null) {
            return 2;
        }
        if(published.awaitingStart&&!END.equals(action)&&!DISCONNECT.equals(action))return START_NOT_STICKY;
        if(STEALTH.equals(action)){state.stealthConfirmed=false;boolean desired=intent.getBooleanExtra("enabled",false);captureNormalOnEnable=desired&&!policy().requested();policy().request(desired);Store.prefs(this).edit().putBoolean("stealth_requested",desired).apply();}
        if((CONNECT.equals(action)||DISCONNECT.equals(action))&&!connectionQueued.compareAndSet(false,true))return 2;
        boolean z = START.equals(action) || CURVE_START.equals(action);
        boolean zConfigAction = configAction(action);
        if(z&&ChamberCare.due(this,published)!=null){
            Toast.makeText(this,ChamberCare.NOTICE,Toast.LENGTH_LONG).show();
            PeakWidget.clearStartArms();
            PeakWidget.updateAll(this);
            return START_NOT_STICKY;
        }
        if (BOOST.equals(action)) {
            Store.Snapshot now=published;
            if (!now.canBoost() || now.selected!=intExtra || endQueued.get() || connectionQueued.get()) {
                if (!BOOST.equals(now.pending)) Toast.makeText(this,"Boost needs an active session",Toast.LENGTH_SHORT).show();
                return START_NOT_STICKY;
            }
        }
        if (z && (this.configQueued.get() || this.published.busy || !this.published.pending.isEmpty() || this.published.curveActive)) {
            Toast.makeText(this, "Wait for the current command to finish", 0).show();
            return 2;
        }
        if (zConfigAction && (this.startQueued.get() || this.published.curveActive)) {
            Toast.makeText(this, "End the curve or wait for Start first", 0).show();
            return 2;
        }
        if (zConfigAction && !this.configQueued.compareAndSet(false, true)) {
            return 2;
        }
        if (z && !this.startQueued.compareAndSet(false, true)) {
            return 2;
        }
        if (END.equals(action) && !this.endQueued.compareAndSet(false, true)) {
            return 2;
        }
        if ((LIGHT_APPLY.equals(action) || LIGHT_OFF.equals(action)) && !this.lightQueued.compareAndSet(false, true)) {
            this.configQueued.set(false);
            return 2;
        }
        if(END.equals(action)){sessionVisualsCancelled=true;visualStops.incrementAndGet();SessionScene.refresh();}
        this.lastInteraction = SystemClock.elapsedRealtime();
        if (z || END.equals(action)) {
            this.fastUntil = this.lastInteraction + 15000;
        }
        if (this.polling != null) {
            this.polling.cancel(false);
        }
        this.worker.execute(new Runnable() {
            @Override
            public final void run() {
                PeakService.this.m137lambda$onStartCommand$0$comzeuspeakwidgetPeakService(intent, action, intExtra);
            }
        });
        return 2;
    }

    @Override
    public void onTaskRemoved(Intent intent) {
    }
}
