package com.zeus.peakwidget;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** The document picker only receives sealed bytes. Slot review is a separate user action. */
final class BackupScreen {
    private final InsightsActivity a;
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    private static final int OPEN=310,CREATE=311;
    private EditText password,confirm;
    private byte[] file;
    byte[] pending;
    boolean busy;
    String progress;
    private JSONObject incoming;
    private final boolean[] chosen={true,true,true,true};
    private int added,slots;
    private String fileName="",slotKey;
    private JSONObject currentCopy;
    private boolean saved;
    private static final int FOLDER=314;
    private void folderRow(){
        String label=AutoBackup.prefs(a).getString("label","Choose");
        TextView value=a.single(label,14,a.p.secondary,false);value.setMaxWidth(a.dp(160));
        LinearLayout row=a.row();a.grow(row,a.txt("Folder",15,a.p.ink,false));row.addView(value);row.addView(a.chevron(),a.lp(18,18));
        a.add(row,0,52);a.mark(row,"autoFolder");
    }
    private void schedulePage(String page)throws Exception{
        boolean enabled=AutoBackup.enabled(a),access=AutoBackup.permission(a);
        SharedPreferences settings=AutoBackup.prefs(a);
        JSONArray records=AutoBackup.history(a);
        if(page.equals("autoCopies")){
            a.head("Backup history");
            a.stamp(records.length()+" of 5 copies",settings.getString("label","No folder selected"),0);
            if(records.length()==0)a.note("No automatic backups have been verified here yet.",16);
            for(int i=0;i<records.length();i++){
                JSONObject item=records.getJSONObject(i);
                a.item(a.when(item.getLong("time")),(i==0?"Latest verified":"Verified")+" · Encrypted file","copy:"+i,false);
                a.line(0);
            }
            a.note("Only automatic copies made by this installation in this folder are rotated.",16);return;
        }
        if(page.equals("autoSetup")){
            a.head(enabled?"Change password":"Set up backups");
            a.note("You’ll need the same password to restore these files on another phone. Puffco+ can’t reset it.",15);
            if(enabled)a.note("Older files still need their original password.",10);
            if(!access){
                a.labelValue("Frequency",AutoBackup.interval(a),52,"autoRate");a.line(0);
                a.note("Choose a folder for the encrypted files, then set a recovery password.",16);
                a.action("Choose folder",true,"autoFolder",15);
            }else{
                a.labelValue("Frequency",AutoBackup.interval(a),52,null);a.line(0);
                a.labelValue("Folder",settings.getString("label","Selected"),52,null);a.line(0);
                a.section("Recovery password",18);
                password=secret("Password");confirm=secret("Confirm password");
                a.note("Use at least 8 characters. Android Keystore protects the saved password on this phone.",12);
                a.action(enabled?"Save password":"Enable backups",true,"autoSave",15);
            }
            a.action("Cancel",false,"back",8);
            return;
        }
        a.head("Automatic backups");
        String error=settings.getString("error","");
        boolean missing=!access&&!AutoBackup.tree(a).isEmpty();
        a.stamp(missing?"Folder unavailable":records.length()==0?"No automatic copies yet":"Last backup",
            missing?"Choose a folder to resume":records.length()==0?"Use a folder and recovery password":a.when(records.getJSONObject(0).getLong("time"))+" · Encrypted file",records.length()>0&&!missing?1:0);
        if(!error.isEmpty())a.note(error,12);
        LinearLayout row=a.row(),labels=a.col();
        labels.addView(a.txt("Back up automatically",16,a.p.ink,true));
        a.add(labels,a.secondary(enabled?(missing?"Paused":AutoBackup.interval(a)+" · When idle"):"Off"),3,-2);
        a.grow(row,labels);
        Switch toggle=Ui.switchControl(a);toggle.setChecked(enabled);toggle.setClickable(false);toggle.setFocusable(false);
        toggle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(toggle,a.lp(-2,48));a.add(row,12,62);a.mark(row,"autoToggle");
        row.setContentDescription("Automatic backups, "+(enabled?"on":"off"));
        a.section("Schedule",12);
        a.labelValue("Frequency",AutoBackup.interval(a),51,"autoRate");a.line(0);
        folderRow();a.line(0);
        a.labelValue("Recovery password",enabled?"Set":"Set up",51,"autoSetup");
        a.section("Saved copies",16);
        a.labelValue("Backup history",records.length()+" of 5",51,"autoCopies");a.line(0);
        a.jumpRow("What’s included?","autoContents",51);
        a.note("Keep the last five verified backups. Manual copies stay untouched.",12);
        a.action(!enabled?"Set up backups":missing?"Choose folder":"Back up now",true,!enabled?"autoSetup":missing?"autoFolder":"autoNow",15);
    }
    private void automatic(String id)throws Exception{
        if(id.startsWith("copy:")){
            JSONObject item=AutoBackup.history(a).getJSONObject(Integer.parseInt(id.substring(5)));
            new AppDialog.Builder(a).setTitle("Backup details").setMessage(item.getString("name")+"\n"+a.when(item.getLong("time"))+
                "\nVerified after saving · "+Math.max(1,item.getLong("size")/1024)+" KB\n\nTo restore, use Restore from file and enter the original recovery password.")
                .setPositiveButton("Done",null).show();return;
        }
        switch(id){
            case "auto":case "autoSetup":case "autoCopies":a.go(id);break;
            case "autoToggle":
                if(!AutoBackup.enabled(a)){a.go("autoSetup");break;}
                new AppDialog.Builder(a).setTitle("Turn off automatic backups?")
                    .setMessage("The schedule and saved password will be removed. Existing files stay in your folder.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Turn off",(dialog,which)->
                        async("Stopping backups…",()->AutoBackup.disable(a),a::render)).show();break;
            case "autoRate":
                new AppDialog.Builder(a).setTitle("Backup frequency").setSingleChoiceItems(new String[]{"Daily","Weekly"},AutoBackup.days(a)==7?1:0,(d,i)->{
                    d.dismiss();async("Updating schedule…",()->AutoBackup.frequency(a,i==0?1:7),a::render);
                }).setNegativeButton("Cancel",null).show();break;
            case "autoFolder":
                a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION|
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION),FOLDER);break;
            case "autoSave":{
                if(password.length()<8){password.setError("Use at least 8 characters.");password.requestFocus();break;}
                if(!TextUtils.equals(password.getText(),confirm.getText())){confirm.setError("Passwords don’t match.");confirm.requestFocus();break;}
                char[] pass=chars(password);password.setText("");confirm.setText("");
                async("Protecting your password…",()->AutoBackup.enable(a,pass),()->{a.onBackPressed();a.toast("Automatic backups enabled");});
                break;
            }
            case "autoContents":
                new AppDialog.Builder(a).setTitle("What’s included?").setMessage(
                    "Settings and appearance\nCurves and favourites\nHistory, saved replays, battery and chamber records\nComplete device profile copies\n\nPairing, passwords, folder access and live commands stay out of the file. Android may defer a run until the device is idle.")
                    .setPositiveButton("Done",null).show();break;
            case "autoNow":
                if(!PeakService.canManage(a)){a.toast("Finish the session or disconnect first.");break;}
                async("Creating and verifying backup…",()->{
                    try{AutoBackup.run(a,new java.util.concurrent.atomic.AtomicBoolean());}
                    catch(AutoBackup.Deferred wait){throw new IllegalStateException("Backup deferred. Wait for the device to be idle.");}
                },()->{a.render();a.toast("Automatic copy verified");});break;
        }
    }

    BackupScreen(InsightsActivity activity){a=activity;}
    boolean handles(String page){return Arrays.asList("backups","auto","autoCopies","autoSetup","slots","export","unlock","review","restored").contains(page);}
    void recoverPending(Object retained){if(retained instanceof byte[])pending=(byte[])retained;}
    void clearDraft(){
        if(password!=null)password.getText().clear();
        if(confirm!=null)confirm.getText().clear();
        file=null;incoming=null;pending=null;password=confirm=null;Arrays.fill(chosen,true);}
    private JSONObject profiles()throws JSONException{
        JSONObject profiles=new JSONObject();
        for(Map.Entry<String,?> e:a.prefs.getAll().entrySet())if(BackupData.slotKey(e.getKey()))profiles.put(e.getKey(),new JSONObject(e.getValue().toString()));
        return profiles;
    }
    void draw(String page)throws Exception{
        switch(page){
            case "backups":home();break;
            case "auto":case "autoCopies":case "autoSetup":schedulePage(page);break;
            case "slots":deviceProfiles();break;
            case "export":form(true);break;
            case "unlock":form(false);break;
            case "review":review();break;
            case "restored":restored();break;
        }
    }
    private void home()throws Exception{
        a.head("Backups & restore");
        long last=a.prefs.getLong("full_backup_time",0);
        a.stamp(saved?"Backup saved":"Last backup",last>0?a.when(last)+"  ·  Encrypted file":"No full backup yet",saved?1:0);
        a.labelValue("Automatic backups",AutoBackup.enabled(a)?AutoBackup.permission(a)?AutoBackup.interval(a):"Paused":"Off",54,"auto");a.line(0);
        a.section("Full backup",15);
        a.item(BackupData.CATEGORIES[0],"Theme, icon, units and widget settings",null,false);a.line(0);
        int curves=CurveProgramStore.custom(a).size(),favs=FavouriteItems.list(a).size();
        a.item(BackupData.CATEGORIES[1],curves+" custom curve"+(curves==1?"":"s")+" and "+favs+" favourite"+(favs==1?"":"s"),null,false);a.line(0);
        a.item(BackupData.CATEGORIES[2],"Sessions, battery and chamber logs",null,false);a.line(0);
        int n=BackupData.slotCount(profiles());
        a.item(BackupData.CATEGORIES[3],n==0?"No complete slot copy saved":n+" slots with names, targets and times","slots",false);
        a.action("Create full backup",true,"export",19);a.action("Restore from file",false,"open",10);
        a.note("Choose where to save the encrypted file. You’ll need your password to restore it.",14);
        if(BackupData.recoveryFile(a).getBaseFile().exists())a.action("Undo last restore",false,"undoRestore",12);
    }
    private EditText secret(String label){
        a.add(a.secondary(label),10,-2);
        EditText input=new EditText(a);input.setTextSize(15);input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setContentDescription(label);input.setTextColor(a.p.ink);input.setHintTextColor(a.p.secondary);
        input.setSaveEnabled(false);input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(256)});
        input.setBackground(Ui.shape(a,a.p.well,9,a.p.line));a.inset(input,13,0,12,0);a.add(input,4,48);
        return input;
    }
    private void form(boolean create)throws Exception{
        a.head(create?"Create full backup":"Open backup");
        if(create){
            fileName="PuffcoPlus-"+a.date(System.currentTimeMillis(),"dd-MMM")+".pplus";
            a.stamp("Password protection","Encrypted file",0);
            a.section("File details",17);
            a.labelValue("Name",fileName,54,null);a.line(0);
            a.labelValue("Includes",profiles().length()==0?"App data only":"All 4 categories",54,null);
            a.section("Choose a password",12);
            password=secret("Password");confirm=secret("Confirm password");
            a.note("Use at least 8 characters. Keep the password somewhere safe. You’ll need it to restore.",15);
            a.action("Choose where to save",true,"seal",16);
        }else{
            a.stamp("Puffco+ backup","Password-protected file",0);
            password=secret("Backup password");
            a.note("Check what’s in the file before deciding what to restore.",16);
            a.action("Review backup",true,"decrypt",24);
        }
        a.action("Cancel",false,"back",10);
    }
    private void review()throws Exception{
        a.head("Review restore");
        a.stamp("Puffco+ backup",a.when(incoming.getLong("created"))+"  ·  File verified",1);
        a.section("Restore to this phone",18);
        int count=incoming.getJSONArray("curves").length();
        String[] detail={"Replace current preferences",count==0?"Replace favourites":added==0?"Keep existing curves and replace favourites":"Add "+added+(added==1?" curve":" curves")+" and replace favourites","Merge logs and skip duplicates",slots==0?"No device slots in file":"Keep a local copy of "+slots+" slots"};
        boolean any=false;
        for(int i=0;i<4;i++){
            boolean allowed=i!=3||slots>0;
            a.item(BackupData.CATEGORIES[i],detail[i],allowed?"select"+i:null,chosen[i]);
            View row=a.body.getChildAt(a.body.getChildCount()-1);
            row.setSelected(chosen[i]);row.setContentDescription(BackupData.CATEGORIES[i]+", "+detail[i]+(allowed?chosen[i]?", selected":", unselected":""));
            if(i<3)a.line(0);any|=chosen[i];
        }
        a.note("Your Peak Pro stays unchanged. A recovery copy will be saved on this phone first.",14);
        a.action("Restore to phone",true,"restore",17).setEnabled(any);a.action("Cancel",false,"cancel",10);
    }
    private void restored(){
        a.head("Restore complete");
        a.stamp("Restored to this phone","Your recovery copy is available",1);
        a.section("Restored items",20);
        String[] values={"Restored",added+" added","Merged",slots+" saved locally"};
        for(int i=0;i<4;i++){
            a.labelValue(i==1?"Custom curves":BackupData.CATEGORIES[i],chosen[i]?values[i]:"Skipped",54,null);
            if(i<3)a.line(0);
        }
        a.note("Your device profiles are unchanged."+(chosen[3]?" Connect the matching idle device to review a slot.":""),20);
        if(chosen[3])a.action("Review device profiles",false,"slots",20);
        a.action("Done",true,"cancel",10);
    }
    private boolean idle(Store.Snapshot s){return s.readable()&&Protocol.idle(s.state)&&!s.busy&&s.pending.isEmpty()&&!s.curveActive;}
    private void deviceProfiles()throws Exception{
        a.head("Device profiles");
        Store.Snapshot s=PeakService.snapshot(a);
        JSONObject all=profiles();String peer=InsightStore.address(a,s);
        ArrayList<String> keys=new ArrayList<>();
        for(Iterator<String> it=all.keys();it.hasNext();)keys.add(it.next());
        Collections.sort(keys);
        if(slotKey==null||!all.has(slotKey)){
            slotKey=keys.isEmpty()?null:keys.get(0);
            for(String prefix:new String[]{BackupData.ORIGINAL,BackupData.CURRENT,BackupData.COPIES})if(all.has(prefix+peer))slotKey=prefix+peer;
        }
        if(slotKey!=null){
            currentCopy=all.getJSONObject(slotKey);
            String device=currentCopy.getString("device");
            boolean same=s.connected&&s.deviceAddress.equals(device);
            a.stamp(same?DeviceLabel.readable(s.device):"Saved device",copyName(slotKey),1);
            if(keys.size()>1){
                Button b=a.action("Choose saved copy",false,null,8);
                b.setOnClickListener(v->new AppDialog.Builder(a).setTitle("Saved copies").setItems(keys.stream().map(this::copyName).toArray(String[]::new),(dialog,i)->{
                    slotKey=keys.get(i);a.render();
                }).setNegativeButton("Cancel",null).show());
            }
            a.section("Saved profiles",15);
            for(int i=0;i<4;i++){
                Store.Profile p=BackupData.slot(currentCopy,i);
                a.pair(p.name,Store.formatTemp(p.temp,Store.fahrenheit(a))+" · "+p.duration+"s","Slot "+(i+1),58);
                if(same&&idle(s))a.body.getChildAt(a.body.getChildCount()-1).setOnClickListener(new SlotClick(i,currentCopy));
                a.line(0);
            }
            a.note(same&&idle(s)?"Tap one slot to compare it with the device. Applying changes requires confirmation.":"Connect the matching idle Peak Pro to review a slot.",12);
        }else a.note("Connect your Peak Pro to read its four profiles. You can also import a saved profile file.",20);
        if(!s.message.isEmpty()&&s.connected)a.note(s.message,10);
        a.action("Profile backup tools",false,"legacy",16);
        a.action("Back to backups",true,"cancel",10);
    }
    private String copyName(String k){
        return (k.startsWith(BackupData.COPIES)?"Imported":k.startsWith(BackupData.CURRENT)?"Last sync":"Profile backup")+" · "+k.substring(k.length()-5);
    }
    private final class SlotClick implements View.OnClickListener{
        final int index;final JSONObject copy;
        SlotClick(int index,JSONObject copy){this.index=index;this.copy=copy;}
        public void onClick(View v){
            try{
                String peer=copy.getString("device");
                Store.Snapshot s=PeakService.snapshot(a);
                if(!idle(s)||!peer.equals(s.deviceAddress)){a.toast("Reconnect the matching idle device first.");return;}
                Store.Profile target=BackupData.slot(copy,index),before=s.profiles[index];
                boolean f=Store.fahrenheit(a);
                new AppDialog.Builder(a).setTitle("Restore slot "+(index+1)+"?")
                    .setMessage("Current · "+before.name+" · "+before.details(f)+"\nSaved · "+target.name+" · "+target.details(f)+"\n\nOnly this slot will change. No heating starts.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Restore slot",(dialog,which)->{
                        Store.Snapshot now=PeakService.snapshot(a);
                        if(!idle(now)||!peer.equals(now.deviceAddress)){a.toast("Device changed. Review this slot again.");return;}
                        try{a.startForegroundService(new Intent(a,PeakService.class).setAction(PeakService.RESTORE)
                            .putExtra("slot",index).putExtra("peer",peer).putExtra("reviewed",copy.toString()));}
                        catch(Exception e){a.toast("Unable to request a slot restore.");}
                    }).show();
            }catch(Exception e){a.toast("This slot is unavailable.");}
        }
    }
    interface Work{void run()throws Exception;}
    private void async(String label,Work job,Runnable success){
        busy=true;progress=label;a.render();
        WORK.execute(()->{
            String failure=null;
            try{job.run();}
            catch(GeneralSecurityException e){failure="Unable to verify the password or backup. Check both and try again.";}
            catch(IllegalArgumentException|IllegalStateException e){failure=InsightsActivity.message(e);}
            catch(Exception e){failure="Unable to complete the operation. Check the file and available storage.";}
            final String error=failure;
            a.runOnUiThread(()->{
                busy=false;if(a.isFinishing()||a.isDestroyed())return;
                if(error!=null){a.render();a.toast(error);}
                else try{success.run();}catch(Exception e){a.render();a.toast("The Android file picker is unavailable.");}
            });
        });
    }
    private char[] chars(EditText view){
        char[] out=new char[view.length()];view.getText().getChars(0,out.length,out,0);return out;
    }
    void click(String id)throws Exception{
        if(id.startsWith("auto")||id.startsWith("copy:")){automatic(id);return;}
        if(id.startsWith("select")){int i=Integer.parseInt(id.substring(6));chosen[i]=!chosen[i];a.render();return;}
        switch(id){
            case "legacy":a.startActivity(new Intent(a,CurvesActivity.class).putExtra("page","backups"));break;
            case "cancel":clearDraft();a.go("backups");break;
            case "slots":slotKey=null;a.go("slots");break;
            case "export":a.go("export");break;
            case "open":a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),OPEN);break;
            case "seal":{
                if(password.length()<8){a.toast("Use at least 8 characters.");break;}
                if(!TextUtils.equals(password.getText(),confirm.getText())){a.toast("Passwords don’t match.");break;}
                char[] pass=chars(password);password.setText("");confirm.setText("");
                async("Encrypting backup…",()->{
                    try{
                        JSONObject data=BackupData.export(a);BackupData.validate(data);
                        pending=BackupCipher.seal(data.toString().getBytes(StandardCharsets.UTF_8),pass);
                    }finally{Arrays.fill(pass,'\0');}
                },()->a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,fileName),CREATE));break;
            }
            case "decrypt":{
                if(password.length()==0){a.toast("Enter your backup password.");break;}
                char[] pass=chars(password);password.setText("");
                async("Verifying backup…",()->{
                    try{
                        JSONObject data=new JSONObject(new String(BackupCipher.open(file,pass),StandardCharsets.UTF_8));
                        BackupData.validate(data);incoming=data;added=BackupData.additions(a,data);slots=BackupData.slotCount(data.getJSONObject("profiles"));
                        Arrays.fill(chosen,true);chosen[3]=slots!=0;
                    }finally{Arrays.fill(pass,'\0');}
                },()->a.go("review"));break;
            }
            case "restore":
                async("Saving recovery copy and restoring…",()->BackupData.restore(a,incoming,chosen.clone(),false),()->{
                    file=null;incoming=null;a.parentPage("restored");
                });break;
            case "undoRestore":
                new AppDialog.Builder(a).setTitle("Undo the last restore?")
                    .setMessage("Return the categories you restored to their previous state. Any later changes to those categories will be lost.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Undo restore",(d,w)->async("Restoring recovery copy…",()->BackupData.undo(a),()->{a.render();a.toast("Recovery copy restored");})).show();
                break;
        }
    }
    void result(int request,int result,Intent data){
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null){pending=null;a.render();return;}
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme())){a.toast("Choose an Android document provider.");a.render();return;}
        if(request==FOLDER){
            async("Checking folder…",()->AutoBackup.folder(a,uri,data.getFlags()),()->{
                if(a.page.equals("backups"))a.go("auto");else a.render();
            });return;
        }
        if(request==CREATE){
            byte[] bytes=pending;pending=null;
            if(bytes==null){a.render();a.toast("Create the backup again.");return;}
            async("Saving encrypted file…",()->{
                try(OutputStream out=a.getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new IOException();out.write(bytes);out.flush();
                }
            },()->{a.prefs.edit().putLong("full_backup_time",System.currentTimeMillis()).apply();saved=true;a.go("backups");});
        }else if(request==OPEN){
            async("Opening backup…",()->{
                try(InputStream in=a.getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    if(in==null)throw new IOException();byte[] buffer=new byte[16384];int n;
                    while((n=in.read(buffer))!=-1){if(out.size()+n>BackupCipher.LIMIT)throw new IllegalArgumentException("File exceeds 16 MB");out.write(buffer,0,n);}
                    file=out.toByteArray();
                }
            },()->a.go("unlock"));
        }
    }
}
