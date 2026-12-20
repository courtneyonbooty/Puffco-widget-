package com.zeus.peakwidget;

import android.content.*;
import android.util.AtomicFile;
import android.util.Base64;
import android.security.keystore.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;

/** Versioned, explicitly allowlisted app data. An import cannot supply a pending command,
 * connection, caller identity, updater state or permission. Never writes to Bluetooth. */
final class BackupData {
    static final String SESSIONS="dab_analytics_v1", COPIES="import_slots_", CURRENT="slot_copy_", ORIGINAL="profile_backup_";
    private static final String MAC="(?i)([0-9a-f]{2}:){5}[0-9a-f]{2}";
    private static final String HASH="[a-f0-9]{64}";
    private static final String KEY="puffcoplus.pre.restore.v1";
    static final String[] CATEGORIES={"Settings & appearance","Curves & favourites","History & tracking","Device profiles"};
    private static final Set<String> BOOL=set("auto_reconnect auto_updates compact_widget curve_measured_trace curve_snap fahrenheit haptics hold_start motion_enabled reduced_motion show_control_details smoke_enabled smoke_app smoke_widgets thermal_flow thermal_finish widget_confirm_start");
    private static final Set<String> INT=set("accent_custom curve_style device_brightness_cap device_light_effect device_light_timer device_party_speed motion_amount motion_preset motion_speed smoke_colour smoke_intensity haptic_level");
    private static final Set<String> TEXT=set("accent_source button_theme_source device_light_color experience experiences local_presets theme theme_preset app_icon");
    static Set<String> set(String names){return new HashSet<>(Arrays.asList(names.split(" ")));}
    static boolean setting(String k){
        return BOOL.contains(k)||INT.contains(k)||TEXT.contains(k)||k.matches("(device_appearance_|chamber_icon_)"+HASH);
    }
    static boolean slotKey(String k){return k.matches("("+CURRENT+"|"+ORIGINAL+"|"+COPIES+")"+MAC);}
    static boolean logKey(String k){return k.matches(InsightStore.LOG+HASH);}
    static void require(boolean ok){if(!ok)throw new IllegalArgumentException("Invalid or unsupported backup data");}
    private static void checkSetting(String k,Object v)throws Exception{
        require(setting(k));
        if(BOOL.contains(k))require(v instanceof Boolean);
        else if(INT.contains(k)){
            require(v instanceof Integer);
            int n=(Integer)v;
            if(k.equals("motion_preset"))require(n>=-1&&n<MotionSpec.NAMES.length);
            if(k.equals("curve_style"))require(n>=0&&n<ThemeLibrary.STYLES.length);
            if(k.equals("haptic_level"))require(n>=0&&n<=3);
            if(k.equals("smoke_colour"))require(n>=0&&n<=1);
            if(k.equals("smoke_intensity")||k.equals("motion_speed")||k.equals("motion_amount")||k.equals("device_party_speed"))require(n>=0&&n<=2);
            if(k.equals("device_brightness_cap"))require(n>=0&&n<=255);
            if(k.equals("device_light_timer"))require(n>=0&&n<=4);
            if(k.equals("device_light_effect"))require(n>=0&&n<DeviceEffects.IDS.length);
        }else{
            require(v instanceof String);
            String text=(String)v;require(text.length()<=262144);
            if(k.startsWith("device_appearance_"))require(DeviceAppearancePolicy.valid(text));
            if(k.startsWith(InsightStore.ICON))require(Arrays.asList("match","plasma","glacier","onyx").contains(text));
            if(k.equals("app_icon"))icon(text);
            if(k.equals("experiences")&&!text.isEmpty()){
                JSONArray rows=new JSONArray(text);require(rows.length()<=500);
                for(int i=0;i<rows.length();i++)Experience.from(rows.getJSONObject(i));
            }
        }
    }
    static AppIcons.Icon icon(String s){
        for(AppIcons.Icon icon:AppIcons.Icon.values())if(icon.id.equals(s))return icon;
        throw new IllegalArgumentException("Unknown app icon");
    }
    static JSONObject export(Context c)throws Exception{
        synchronized(AnalyticsStore.class){
            JSONObject root=new JSONObject().put("schema","puffco-plus-full").put("version",1).put("created",System.currentTimeMillis());
            JSONObject settings=new JSONObject(),tracking=new JSONObject(),profiles=new JSONObject();
            for(Map.Entry<String,?> item:Store.prefs(c).getAll().entrySet()){
                String k=item.getKey();Object v=item.getValue();
                if(setting(k))settings.put(k,v);
                if(logKey(k))tracking.put(k,new JSONObject((String)v));
                if(slotKey(k))profiles.put(k,new JSONObject((String)v));
            }
            settings.put("app_icon",AppIcons.current(c).id);
            JSONArray curves=new JSONArray(),favourites=new JSONArray();
            for(CurveProgram p:CurveProgramStore.custom(c))curves.put(CurveProgramStore.json(p));
            for(FavouriteItems.Item f:FavouriteItems.list(c))favourites.put(new JSONObject().put("slot",f.slot).put("curveId",f.curveId));
            JSONArray recent=new JSONArray(Store.prefs(c).getString("curve_recent_ids","[]"));
            root.put("settings",settings).put("curves",curves).put("favourites",favourites).put("recent",recent)
                .put("sessions",new JSONObject(AnalyticsStore.document(c))).put("replays",ReplayStore.export(c)).put("tracking",tracking).put("profiles",profiles);
            return root;
        }
    }
    static Store.Profile slot(JSONObject copy,int i)throws Exception{
        JSONArray fields=copy.getJSONArray("slots").getJSONArray(i);require(fields.length()==3);
        String[] names={"name","temp","time"};byte[][] decoded=new byte[3][];
        for(int n=0;n<3;n++){
            String raw=fields.getString(n);require(raw.length()<=128);
            decoded[n]=Base64.decode(raw,Base64.NO_WRAP);
            require(Protocol.profileSetting("/u/app/hc/"+i+"/"+names[n],decoded[n]));
        }
        Store.Profile p=new Store.Profile(i);
        p.name=Protocol.name(decoded[0]);p.temp=Protocol.temperature(decoded[1]);p.duration=Protocol.duration(decoded[2]);p.valid=true;
        return p;
    }
    static void validateProfiles(JSONObject obj)throws Exception{
        require(obj.length()<=300);
        for(Iterator<String> it=obj.keys();it.hasNext();){
            String k=it.next();require(slotKey(k));JSONObject copy=obj.getJSONObject(k);
            require(copy.getInt("schema")==1&&k.endsWith(copy.getString("device"))&&copy.getString("device").matches(MAC));
            require(copy.getJSONArray("slots").length()==4&&copy.toString().length()<=16384);
            for(int i=0;i<4;i++)slot(copy,i);
        }
    }
    private static void validateSession(JSONObject o)throws JSONException{
        UsageLog.id(o.getString("id"));
        for(String k:new String[]{"profile","curveName","device","outcome"})require(o.getString(k).length()<=64);
        require(o.getString("curveId").length()<=80);
        long t=UsageLog.time(o.getLong("started")),ready=UsageLog.time(o.getLong("ready")),end=UsageLog.time(o.getLong("ended"));
        require(t>0&&(!o.getBoolean("counted")||ready>=t)&&(end==0||end>=t)&&o.getLong("observedMs")>=0);
        if(!o.isNull("peakC"))require(o.getDouble("peakC")>=0&&o.getDouble("peakC")<=450);
    }
    static void validate(JSONObject data)throws Exception{
        require("puffco-plus-full".equals(data.getString("schema"))&&data.getInt("version")==1);
        UsageLog.time(data.getLong("created"));
        JSONObject settings=data.getJSONObject("settings"),tracking=data.getJSONObject("tracking");
        for(Iterator<String> it=settings.keys();it.hasNext();){String k=it.next();checkSetting(k,settings.get(k));}
        require(tracking.length()<=100);
        for(Iterator<String> it=tracking.keys();it.hasNext();){String k=it.next();require(logKey(k));UsageLog.read(tracking.getJSONObject(k));}
        validateProfiles(data.getJSONObject("profiles"));
        JSONArray curves=data.getJSONArray("curves"),fav=data.getJSONArray("favourites");
        require(curves.length()<=100&&fav.length()<=3&&data.getJSONArray("recent").length()<=40);
        HashSet<String> ids=new HashSet<>(),seen=new HashSet<>();
        for(CurveProgram p:CurveProgram.presets())ids.add(p.id);
        for(int i=0;i<curves.length();i++){
            CurveProgram p=CurveProgramStore.parse(curves.getJSONObject(i).toString());require(!p.builtin()&&ids.add(p.id));
        }
        for(int i=0;i<fav.length();i++){
            JSONObject f=fav.getJSONObject(i);String id=f.getString("curveId");int slot=f.getInt("slot");
            require(id.isEmpty()?slot>=0&&slot<4&&seen.add("p"+slot):ids.contains(id)&&seen.add("c"+id));
        }
        JSONObject doc=data.getJSONObject("sessions");
        require("puffco-plus-sessions".equals(doc.getString("schema"))&&doc.getInt("version")==1);
        JSONArray sessions=doc.getJSONArray("sessions");require(sessions.length()<=SessionLedger.LIMIT);
        for(int i=0;i<sessions.length();i++)validateSession(sessions.getJSONObject(i));
        ReplayStore.validate(data,sessions);
    }
    static int additions(Context c,JSONObject data)throws Exception{
        HashSet<String> ids=new HashSet<>();for(CurveProgram p:CurveProgramStore.custom(c))ids.add(p.id);
        int n=0;JSONArray incoming=data.getJSONArray("curves");
        for(int i=0;i<incoming.length();i++)if(!ids.contains(incoming.getJSONObject(i).getString("id")))n++;
        return n;
    }
    static int slotCount(JSONObject profiles)throws JSONException{
        HashSet<String> devices=new HashSet<>();
        for(Iterator<String> it=profiles.keys();it.hasNext();)devices.add(profiles.getJSONObject(it.next()).getString("device"));
        return devices.size()*4;
    }
    private static int category(String k){
        if(setting(k))return 0;
        if(Arrays.asList("curve_programs_v2","curve_recent_ids","favourites_v2","favourites","selected_favourite_curve").contains(k))return 1;
        if(k.equals(SESSIONS)||logKey(k))return 2;
        if(slotKey(k))return 3;
        return -1;
    }
    private static void mergeCurves(Context c,SharedPreferences.Editor edit,JSONObject d,boolean recovery)throws Exception{
        LinkedHashMap<String,String> values=new LinkedHashMap<>();
        if(!recovery)for(CurveProgram p:CurveProgramStore.custom(c))values.put(p.id,CurveProgramStore.json(p).toString());
        JSONArray incoming=d.getJSONArray("curves"),fav=d.getJSONArray("favourites");
        for(int i=0;i<incoming.length();i++){
            CurveProgram p=CurveProgramStore.parse(incoming.getJSONObject(i).toString());
            values.putIfAbsent(p.id,CurveProgramStore.json(p).toString());
        }
        if(values.size()>100)throw new IllegalArgumentException("More than 100 curves after merging. Deselect Curves or free space first.");
        ArrayList<Integer> slots=new ArrayList<>();
        for(int i=0;i<fav.length();i++)if(fav.getJSONObject(i).getString("curveId").isEmpty())slots.add(fav.getJSONObject(i).getInt("slot"));
        edit.putString("curve_programs_v2",new JSONArray(values.values()).toString()).putString("favourites_v2",fav.toString())
            .putString("favourites",Favourites.encode(slots)).remove("selected_favourite_curve")
            .putString("curve_recent_ids",d.getJSONArray("recent").toString());
    }
    private static void history(Context c,SharedPreferences.Editor edit,JSONObject d,boolean recovery)throws Exception{
        JSONObject document=d.getJSONObject("sessions");
        HashMap<String,JSONObject> unique=new HashMap<>();
        for(JSONArray rows:new JSONArray[]{document.getJSONArray("sessions"),recovery?new JSONArray():new JSONObject(AnalyticsStore.document(c)).getJSONArray("sessions")}){
            for(int i=0;i<rows.length();i++){
                JSONObject row=rows.getJSONObject(i);unique.put(row.getString("id"),row);
            }
        }
        ArrayList<JSONObject> all=new ArrayList<>(unique.values());
        all.sort(Comparator.comparingLong(o->o.optLong("started")));
        if(all.size()>SessionLedger.LIMIT)throw new IllegalArgumentException("Session history exceeds 2,000 records. Deselect History before continuing.");
        String result=new JSONObject(document.toString()).put("sessions",new JSONArray(all)).toString();
        if(result.length()>1048576)throw new IllegalArgumentException("Session history is too large to merge.");
        edit.putString(SESSIONS,result);
        JSONObject tracking=d.getJSONObject("tracking");
        for(Iterator<String> it=tracking.keys();it.hasNext();){
            String k=it.next();UsageLog log=UsageLog.read(tracking.getJSONObject(k));
            if(!recovery&&Store.prefs(c).contains(k)){
                UsageLog local=InsightStore.load(c,k.substring(InsightStore.LOG.length()));local.merge(log);log=local;
            }
            edit.putString(k,log.json().toString());
        }
    }
    static void restore(Context c,JSONObject d,boolean[] selected,boolean recovery)throws Exception{
        validate(d);
        require(selected.length==4&&(selected[0]||selected[1]||selected[2]||selected[3]));
        synchronized(AnalyticsStore.class){
            checkIdle(c);
            SharedPreferences prefs=Store.prefs(c);SharedPreferences.Editor edit=prefs.edit();
            for(String k:prefs.getAll().keySet()){
                int cat=category(k);
                if(cat>=0&&selected[cat]&&(recovery||cat==0))edit.remove(k);
            }
            AppIcons.Icon icon=null;
            if(selected[0]){
                JSONObject settings=d.getJSONObject("settings");
                icon=icon(settings.optString("app_icon","split"));
                for(Iterator<String> it=settings.keys();it.hasNext();){
                    String k=it.next();Object v=settings.get(k);
                    if(v instanceof String)edit.putString(k,(String)v);
                    else if(v instanceof Boolean)edit.putBoolean(k,(Boolean)v);
                    else edit.putInt(k,(Integer)v);
                }
            }
            if(selected[1])mergeCurves(c,edit,d,recovery);
            if(selected[2])history(c,edit,d,recovery);
            if(selected[3]){
                JSONObject profiles=d.getJSONObject("profiles");
                for(Iterator<String> it=profiles.keys();it.hasNext();){
                    String k=it.next();JSONObject copy=profiles.getJSONObject(k);
                    String id=copy.getString("device");
                    if(recovery)edit.putString(k,copy.toString());
                    else if(k.startsWith(CURRENT)||!profiles.has(CURRENT+id)&&
                        (k.startsWith(COPIES)||!profiles.has(COPIES+id)))edit.putString(COPIES+id,copy.toString());
                    if(!recovery&&k.startsWith(ORIGINAL)&&!prefs.contains(k))edit.putString(k,copy.toString());
                }
            }
            JSONObject prior=export(c);
            if(!recovery){
                validate(prior);JSONArray mask=new JSONArray();for(boolean b:selected)mask.put(b);
                saveRecovery(c,prior.put("selection",mask));
            }
            checkIdle(c);
            if(!edit.commit()){AnalyticsStore.invalidate();throw new IOException("Unable to commit preferences. Use the recovery copy.");}
            if(selected[2]){
                AnalyticsStore.invalidate();
                ReplayStore.restore(c,d,recovery);
                Store.Snapshot now=PeakService.snapshot(c);
                if(now.readable()&&Protocol.idle(now.state))AnalyticsStore.observe(c,now);
            }
            if(icon!=null&&!AppIcons.select(c,icon))throw new IOException("Data restored. Choose the launcher icon again in Settings.");
            PeakWidget.clearStartArms();PeakWidget.updateAll(c);
        }
    }
    private static void checkIdle(Context c){
        Store.Snapshot s=PeakService.snapshot(c);
        if(s.busy||s.curveActive||!s.pending.isEmpty()||s.connected&&(!s.readable()||!Protocol.idle(s.state)))
            throw new IllegalStateException("Wait for the device to be idle or disconnect before restoring.");
    }
    static AtomicFile recoveryFile(Context c){return new AtomicFile(new File(c.getNoBackupFilesDir(),"last-restore.bin"));}
    static SecretKey key(boolean create)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(KEY))return (SecretKey)ks.getKey(KEY,null);
        if(!create)throw new IOException("Recovery key unavailable");
        KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(KEY,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return gen.generateKey();
    }
    private static void saveRecovery(Context c,JSONObject doc)throws Exception{
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key(true));require(cipher.getIV().length==12);
        byte[] sealed=cipher.doFinal(doc.toString().getBytes(StandardCharsets.UTF_8));
        AtomicFile f=recoveryFile(c);FileOutputStream out=f.startWrite();
        try{out.write(cipher.getIV());out.write(sealed);f.finishWrite(out);}
        catch(Exception e){f.failWrite(out);throw e;}
    }
    static void undo(Context c)throws Exception{
        byte[] raw=recoveryFile(c).readFully();require(raw.length>28);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,raw,0,12));
        JSONObject d=new JSONObject(new String(cipher.doFinal(raw,12,raw.length-12),StandardCharsets.UTF_8));
        JSONArray mask=d.getJSONArray("selection");boolean[] selected=new boolean[4];
        for(int i=0;i<4;i++)selected[i]=mask.getBoolean(i);
        restore(c,d,selected,true);recoveryFile(c).delete();
    }
    private BackupData(){}
}
