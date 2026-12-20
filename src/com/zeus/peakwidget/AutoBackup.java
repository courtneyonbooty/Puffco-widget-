package com.zeus.peakwidget;

import android.app.job.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.security.keystore.*;
import android.util.Base64;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;

/** User-selected SAF tree and a device-bound wrapped recovery password.
 * These private settings are never included in exported app preferences. */
final class AutoBackup {
    static final int ID=23045, KEEP=5;
    static final String KEY="puffcoplus.scheduled.v1";
    private static final int RW=Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("pplus_schedule",Context.MODE_PRIVATE);}
    static String tree(Context c){return prefs(c).getString("tree","");}
    static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false);}
    static int days(Context c){return prefs(c).getInt("days",1)==7?7:1;}
    static String interval(Context c){return days(c)==7?"Weekly":"Daily";}
    static boolean permission(Context c){
        String folder=tree(c);
        if(folder.isEmpty())return false;
        for(UriPermission p:c.getContentResolver().getPersistedUriPermissions())
            if(folder.equals(p.getUri().toString())&&p.isReadPermission()&&p.isWritePermission())return true;
        return false;
    }
    private static SecretKey key(boolean create)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(KEY))return (SecretKey)ks.getKey(KEY,null);
        if(!create)throw new GeneralSecurityException("Missing local key");
        KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(KEY,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build());return gen.generateKey();
    }
    private static String wrap(char[] pass)throws Exception{
        if(pass.length<8||pass.length>256)throw new IllegalArgumentException("Use 8 to 256 characters.");
        ByteBuffer bytes=ByteBuffer.allocate(2*pass.length);
        try{
            bytes.asCharBuffer().put(pass);
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(true));
            byte[] iv=cipher.getIV(),data=cipher.doFinal(bytes.array());
            if(iv.length!=12)throw new GeneralSecurityException();
            return Base64.encodeToString(ByteBuffer.allocate(12+data.length).put(iv).put(data).array(),Base64.NO_WRAP);
        }finally{Arrays.fill(bytes.array(),(byte)0);}
    }
    private static char[] unwrap(Context c)throws Exception{
        byte[] v=Base64.decode(prefs(c).getString("wrapped",""),Base64.NO_WRAP);
        if(v.length<44||v.length>540||v.length%2!=0)throw new GeneralSecurityException();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,v,0,12));
        byte[] bytes=cipher.doFinal(v,12,v.length-12);
        try{char[] pass=new char[bytes.length/2];ByteBuffer.wrap(bytes).asCharBuffer().get(pass);return pass;}
        finally{Arrays.fill(bytes,(byte)0);}
    }
    static synchronized void folder(Context c,Uri tree,int flags)throws Exception{
        if(!ContentResolver.SCHEME_CONTENT.equals(tree.getScheme())||!DocumentsContract.isTreeUri(tree)||(flags&RW)!=RW)
            throw new IllegalArgumentException("Choose a folder with read and write access.");
        ContentResolver resolver=c.getContentResolver();
        Uri parent=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
        String label;
        try(Cursor cursor=resolver.query(parent,new String[]{Document.COLUMN_DISPLAY_NAME,Document.COLUMN_FLAGS},null,null,null)){
            if(cursor==null||!cursor.moveToFirst()||(cursor.getInt(1)&Document.FLAG_DIR_SUPPORTS_CREATE)==0)
                throw new IOException("Read-only folder");
            label=cursor.getString(0);
        }
        String old=tree(c);resolver.takePersistableUriPermission(tree,RW);
        if(!prefs(c).edit().putString("tree",tree.toString()).putString("label",label).remove("error").commit())
            throw new IOException();
        if(!old.isEmpty()&&!old.equals(tree.toString())){
            try{resolver.releasePersistableUriPermission(Uri.parse(old),RW);}catch(SecurityException ignored){}
        }
    }
    private static void schedule(Context c,int days){
        long period=days*UsageLog.DAY;
        JobInfo spec=new JobInfo.Builder(ID,new ComponentName(c,BackupJob.class))
            .setPersisted(true).setRequiresStorageNotLow(true).setPeriodic(period,3600000L).build();
        if(c.getSystemService(JobScheduler.class).schedule(spec)!=JobScheduler.RESULT_SUCCESS)
            throw new IllegalStateException("Scheduling failed. Try again.");
    }
    static synchronized void enable(Context c,char[] password)throws Exception{
        try{
            if(!permission(c))throw new IllegalStateException("Choose a writable folder first.");
            String sealed=wrap(password);
            schedule(c,days(c));
            if(!prefs(c).edit().putString("wrapped",sealed).putBoolean("enabled",true).remove("error")
                .putLong("scheduled",System.currentTimeMillis()).commit()){
                disable(c);throw new IOException();
            }
        }finally{Arrays.fill(password,'\0');}
    }
    static synchronized void frequency(Context c,int days){
        if(days!=1&&days!=7)throw new IllegalArgumentException();
        if(enabled(c))schedule(c,days);
        prefs(c).edit().putInt("days",days).putLong("scheduled",System.currentTimeMillis()).apply();
    }
    static synchronized void disable(Context c){
        prefs(c).edit().putBoolean("enabled",false).remove("wrapped").remove("error").commit();
        c.getSystemService(JobScheduler.class).cancel(ID);
    }
    static JSONArray history(Context c)throws JSONException{
        return new JSONArray(prefs(c).getString("copies:"+tree(c),"[]"));
    }
    static byte[] read(ContentResolver resolver,Uri doc)throws IOException{
        try(InputStream in=resolver.openInputStream(doc);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            if(in==null)throw new IOException();int size;byte[] buf=new byte[16384];
            while((size=in.read(buf))!=-1){
                if(size>BackupCipher.LIMIT-out.size())throw new IOException("File size");
                out.write(buf,0,size);
            }
            return out.toByteArray();
        }
    }
    private static String fingerprint(byte[] bytes)throws Exception{
        return Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes),Base64.NO_WRAP);
    }
    private static String name(ContentResolver r,Uri doc)throws IOException{
        try(Cursor cursor=r.query(doc,new String[]{Document.COLUMN_DISPLAY_NAME},null,null,null)){
            if(cursor==null||!cursor.moveToFirst())throw new IOException();
            return cursor.getString(0);
        }
    }
    // Only a URI we created in this tree, with its original name and exact sealed bytes, is eligible.
    static boolean prune(ContentResolver resolver,Uri tree,JSONObject entry)throws Exception{
        Uri doc=Uri.parse(entry.getString("uri"));
        if(!DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getDocumentId(doc)).equals(doc))return false;
        String label=entry.getString("name");
        if(!label.startsWith("PuffcoPlus-auto-")||!label.equals(name(resolver,doc)))return false;
        if(!entry.getString("digest").equals(fingerprint(read(resolver,doc))))return false;
        return DocumentsContract.deleteDocument(resolver,doc);
    }
    static final class Deferred extends IOException {}
    private static void check(Context c,AtomicBoolean stopped)throws Deferred{
        if(stopped.get()||!enabled(c)||!PeakService.canManage(c))throw new Deferred();
    }
    static synchronized void run(Context c,AtomicBoolean stopped)throws Exception{
        check(c,stopped);
        try{
            if(!permission(c))throw new SecurityException();
            JSONArray copies=history(c);
            char[] password=unwrap(c);
            try{
                JSONObject data=BackupData.export(c);BackupData.validate(data);
                byte[] plain=data.toString().getBytes(StandardCharsets.UTF_8);
                try{
                    byte[] sealed=BackupCipher.seal(plain,password);
                    check(c,stopped);
                    save(c,stopped,copies,sealed,plain,password);
                }finally{Arrays.fill(plain,(byte)0);}
            }finally{Arrays.fill(password,'\0');}
        }catch(Deferred wait){throw wait;}
        catch(Exception failure){
            String error=failure instanceof SecurityException?"Folder access lost. Choose a folder again.":
                failure instanceof GeneralSecurityException?"Check the recovery password settings and try again.":
                "Couldn’t verify a new copy. Previous backups were kept.";
            prefs(c).edit().putString("error",error).apply();
            throw new IllegalStateException(error,failure);
        }
    }
    private static void save(Context c,AtomicBoolean stopped,JSONArray prior,byte[] sealed,byte[] plain,char[] password)throws Exception{
        ContentResolver r=c.getContentResolver();Uri folder=Uri.parse(tree(c));
        Uri parent=DocumentsContract.buildDocumentUriUsingTree(folder,DocumentsContract.getTreeDocumentId(folder));
        long now=System.currentTimeMillis();
        String label="PuffcoPlus-auto-"+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.UK).format(new Date(now))+"-"+UUID.randomUUID().toString().substring(0,8)+".pplus";
        Uri doc=DocumentsContract.createDocument(r,parent,"application/octet-stream",label);
        if(doc==null||!doc.equals(DocumentsContract.buildDocumentUriUsingTree(folder,DocumentsContract.getDocumentId(doc))))throw new IOException();
        for(int i=0;i<prior.length();i++)if(doc.toString().equals(prior.getJSONObject(i).getString("uri")))throw new IOException();
        boolean committed=false;
        try{
            try(OutputStream out=r.openOutputStream(doc,"wt")){
                if(out==null)throw new IOException();out.write(sealed);out.flush();
            }
            byte[] bytes=read(r,doc);
            if(!MessageDigest.isEqual(bytes,sealed))throw new IOException();
            byte[] verified=BackupCipher.open(bytes,password);
            try{if(!MessageDigest.isEqual(verified,plain))throw new IOException();}
            finally{Arrays.fill(verified,(byte)0);}
            check(c,stopped);
            JSONObject item=new JSONObject().put("uri",doc.toString()).put("name",name(r,doc))
                .put("time",now).put("size",bytes.length).put("digest",fingerprint(bytes));
            JSONArray next=new JSONArray().put(item);
            for(int i=0;i<Math.min(KEEP-1,prior.length());i++)next.put(prior.getJSONObject(i));
            if(!prefs(c).edit().putString("copies:"+folder,next.toString()).remove("error").commit())throw new IOException();
            committed=true;
            Store.prefs(c).edit().putLong("full_backup_time",now).apply();
            if(prior.length()>=KEEP&&!stopped.get()){
                boolean removed=false;
                try{removed=prune(r,folder,prior.getJSONObject(KEEP-1));}catch(Exception ignored){}
                if(!removed)prefs(c).edit().putString("error","New copy verified. An older file couldn’t be safely removed.").apply();
            }
        }finally{
            if(!committed)try{DocumentsContract.deleteDocument(r,doc);}catch(Exception ignored){}
        }
    }
    private AutoBackup(){}
}
