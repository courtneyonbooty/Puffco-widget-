package com.zeus.peakwidget;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

final class UpdateController {
 private final Activity activity;
 private final TextView status;
 private final Button check,install;
 private final ProgressBar progress;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final AtomicBoolean busy=new AtomicBoolean();
 private volatile boolean destroyed;
 private boolean installAfterSettings;private Release available;private volatile boolean cancelled;
 private static final class Release {long version,size;int minSdk;String name,notes,url,sha,pkg;}
 UpdateController(Activity a,TextView text,Button c,Button i,ProgressBar p){activity=a;status=text;check=c;install=i;progress=p;check.setOnClickListener(v->{if(busy.get()){cancelled=true;status.setText("Cancelling download…");}else if(available!=null)download(available);else check(false);});install.setOnClickListener(v->requestInstall());install.setEnabled(ApkProvider.file(a).isFile());}
 void close(){destroyed=true;worker.shutdownNow();main.removeCallbacksAndMessages(null);}
 void resume(){try{long pending=Store.prefs(activity).getLong("install_handoff",0);if(pending>0){long current=installed();status.setText(current>=pending?"Updated successfully. Version "+activity.getPackageManager().getPackageInfo(activity.getPackageName(),0).versionName:"Installation not confirmed. You can retry the downloaded update.");if(current>=pending){Store.prefs(activity).edit().remove("install_handoff").apply();ApkProvider.file(activity).delete();install.setEnabled(false);}}}catch(Exception ignored){}long now=System.currentTimeMillis();if(Store.prefs(activity).getBoolean("intro_seen",false)&&Store.prefs(activity).getBoolean("auto_updates",true)&&now-Store.prefs(activity).getLong("update_last_check",0)>=6*60*60*1000L){Store.prefs(activity).edit().putLong("update_last_check",now).apply();check(true);}if(installAfterSettings){installAfterSettings=false;if(activity.getPackageManager().canRequestPackageInstalls())requestInstall();else status.setText("Installation permission was not enabled. You can try again when ready.");}}
 private void ui(Runnable r){main.post(()->{if(!destroyed&&!activity.isFinishing()&&!activity.isDestroyed())r.run();});}
 private void text(String value){ui(()->status.setText(value));}
 private void working(boolean yes){ui(()->{check.setEnabled(!yes);check.setText(available==null?"Check for updates":"Download "+available.name);install.setEnabled(!yes&&ApkProvider.file(activity).isFile());progress.setVisibility(yes?View.VISIBLE:View.GONE);});}
 private long installed()throws Exception{return activity.getPackageManager().getPackageInfo(activity.getPackageName(),0).getLongVersionCode();}
 private boolean connected(){return PeakService.instance!=null;}
 void check(boolean silent){
  if(!busy.compareAndSet(false,true))return;working(true);text("Checking GitHub for updates…");
  worker.execute(()->{try{
   Release r=parse(fetchManifest());long current=installed();
   if(r.version<current)throw new IllegalArgumentException("Update feed is older than this app. No downgrade will be installed.");
   if(r.version==current){text("You’re up to date • "+r.name);return;}
   UpdatePolicy.metadata(r.pkg,r.version,current,r.minSdk,Build.VERSION.SDK_INT,r.sha,r.size);UpdatePolicy.url(r.url,true);
   available=r;text("Update available • "+r.name+"\n"+r.notes);if(silent||connected())return;
   ui(()->new AlertDialog.Builder(activity).setTitle("Puffco+ "+r.name).setMessage(r.notes+"\n\nDownload: "+Math.max(1,(r.size+1023)/1024)+" KB. Android will ask you to confirm installation. End any heat cycle and disconnect before installing.").setNegativeButton("Later",null).setPositiveButton("Download",(d,w)->download(r)).show());
  }catch(Exception e){text("Could not check updates: "+PeakService.rootMessage(e));}
  finally{busy.set(false);working(false);}});
 }
 private Release parse(byte[] json)throws Exception {
  JSONObject o=new JSONObject(new String(json,java.nio.charset.StandardCharsets.UTF_8));if(o.getInt("schemaVersion")!=1)throw new IllegalArgumentException("Unsupported update feed");
  Release r=new Release();r.pkg=o.getString("packageName");r.version=o.getLong("versionCode");r.size=o.getLong("sizeBytes");r.minSdk=o.getInt("minSdk");r.name=o.getString("versionName");r.notes=o.getString("releaseNotes");r.url=o.getString("apkUrl");r.sha=o.getString("sha256");
  if(!UpdatePolicy.PACKAGE.equals(r.pkg)||r.name.length()>40||r.notes.length()>6000||r.version<1||r.version>Integer.MAX_VALUE)throw new IllegalArgumentException("Invalid update feed");return r;
 }
 private HttpURLConnection connection(String address,boolean apk)throws Exception {
  UpdatePolicy.url(address,apk);HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(15000);c.setUseCaches(false);c.setRequestProperty("Cache-Control","no-cache");c.setRequestProperty("User-Agent","PeakWidget-Updater");c.setRequestProperty("Accept-Encoding","identity");
  int code=c.getResponseCode();if(code!=200){c.disconnect();throw new IOException("Update server returned HTTP "+code);}
  return c;
 }
 private byte[] fetchManifest()throws Exception {
  HttpURLConnection c=connection(UpdatePolicy.FEED,false);
  try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()) {byte[] buffer=new byte[4096];int n;long deadline=SystemClock.elapsedRealtime()+45000;while((n=in.read(buffer))!=-1){if(destroyed||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Update check cancelled");if(SystemClock.elapsedRealtime()>deadline||out.size()+n>65536)throw new IOException("Update feed exceeds allowed size or time");out.write(buffer,0,n);}return out.toByteArray();}finally{c.disconnect();}
 }
 private void download(Release release){
  if(!busy.compareAndSet(false,true))return;cancelled=false;working(true);ui(()->{check.setText("Cancel download");check.setEnabled(true);progress.setIndeterminate(false);progress.setMax(100);progress.setProgress(0);});text("Downloading "+release.name+"…");
  worker.execute(()->{File part=new File(activity.getFilesDir(),"updates/update.part");HttpURLConnection c=null;
   try{
    UpdatePolicy.metadata(release.pkg,release.version,installed(),release.minSdk,Build.VERSION.SDK_INT,release.sha,release.size);UpdatePolicy.url(release.url,true);
    File parent=part.getParentFile();if(!parent.isDirectory()&&!parent.mkdirs())throw new IOException("Cannot prepare private update storage");
    if(parent.getUsableSpace()<release.size+1024*1024)throw new IOException("Not enough storage for this update");
    c=connection(release.url,true);long length=c.getContentLengthLong();if(length>0&&length!=release.size)throw new IOException("Update size does not match the published release");
    MessageDigest digest=MessageDigest.getInstance("SHA-256");long total=0,deadline=SystemClock.elapsedRealtime()+180000;int lastPercent=-1;
    try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(part)){
     byte[] buffer=new byte[16384];int n;while((n=in.read(buffer))!=-1){if(cancelled||destroyed||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Download cancelled");total+=n;if(total>release.size||total>UpdatePolicy.MAX_APK||SystemClock.elapsedRealtime()>deadline)throw new IOException("Update exceeds allowed size or download time");out.write(buffer,0,n);digest.update(buffer,0,n);int percent=(int)(100*total/release.size);if(percent>=lastPercent+5){lastPercent=percent;text("Downloading "+release.name+" • "+(total/1024)+" / "+(release.size/1024)+" KB ("+percent+"%)");final int amount=percent;ui(()->progress.setProgress(amount));}}
     out.getFD().sync();
    }
    if(total!=release.size||!UpdatePolicy.hashEquals(release.sha,digest.digest()))throw new SecurityException("Update checksum does not match. File rejected.");
    if(cancelled)throw new InterruptedIOException("Download cancelled");validateApk(part,release.version);
    if(cancelled||destroyed)throw new InterruptedIOException("Download cancelled");
    Files.move(part.toPath(),ApkProvider.file(activity).toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
    Store.prefs(activity).edit().putLong("update_version",release.version).putString("update_sha256",release.sha).putLong("update_size",release.size).apply();
    text("Verified "+release.name+". Tap Install downloaded update when disconnected.");
    available=null;if(!connected())ui(()->new AlertDialog.Builder(activity).setTitle("Update ready").setMessage("The download checksum and app signing certificate match. Tap Install to open Android’s installer. Your app settings will be kept.").setNegativeButton("Later",null).setPositiveButton("Install",(d,w)->requestInstall()).show());
   }catch(Exception e){text("Update download failed: "+PeakService.rootMessage(e));}
   finally{if(c!=null)c.disconnect();if(part.exists())part.delete();busy.set(false);working(false);}
  });
 }
 private void validateApk(File file,long expectedVersion)throws Exception {
  PackageManager pm=activity.getPackageManager();PackageInfo apk=pm.getPackageArchiveInfo(file.getAbsolutePath(),PackageManager.GET_SIGNING_CERTIFICATES);
  PackageInfo current=pm.getPackageInfo(activity.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
  if(apk==null||!UpdatePolicy.PACKAGE.equals(apk.packageName)||apk.getLongVersionCode()!=expectedVersion||apk.getLongVersionCode()<=current.getLongVersionCode())throw new SecurityException("APK package or version does not match the update");
  if(apk.applicationInfo==null||apk.applicationInfo.minSdkVersion>Build.VERSION.SDK_INT)throw new SecurityException("APK does not support this Android version");
  requireCertificate(current);requireCertificate(apk);
 }
 private void requireCertificate(PackageInfo p)throws Exception {
  if(p.signingInfo==null)throw new SecurityException("Cannot verify APK signing information");android.content.pm.Signature[] signers=p.signingInfo.getApkContentsSigners();
  if(signers==null||signers.length!=1||!UpdatePolicy.hashEquals(UpdatePolicy.CERT,MessageDigest.getInstance("SHA-256").digest(signers[0].toByteArray())))throw new SecurityException("APK signing certificate does not match Puffco+");
 }
 void requestInstall(){
  if(connected()){status.setText("End any heat cycle and tap Disconnect before installing an update.");return;}
  if(!busy.compareAndSet(false,true))return;working(true);text("Verifying downloaded update…");
  worker.execute(()->{try{
   File file=ApkProvider.file(activity);long version=Store.prefs(activity).getLong("update_version",0);String sha=Store.prefs(activity).getString("update_sha256","");long size=Store.prefs(activity).getLong("update_size",0);
   if(!file.isFile()||file.length()!=size||size<1||size>UpdatePolicy.MAX_APK)throw new SecurityException("Download the update again before installing");
   MessageDigest digest=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(file)){byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)digest.update(b,0,n);}
   if(!UpdatePolicy.hashEquals(sha,digest.digest()))throw new SecurityException("Downloaded file changed. Update rejected.");validateApk(file,version);
   ui(()->{
    if(connected()){status.setText("Disconnect your Peak Pro before installing.");return;}
    try{
     if(!activity.getPackageManager().canRequestPackageInstalls()){
      new AlertDialog.Builder(activity).setTitle("Allow app updates").setMessage("Android requires permission for Puffco+ to open its installer. Enable ‘Allow from this source’ for Puffco+, then return here. Each installation still asks for your confirmation.").setNegativeButton("Cancel",null).setPositiveButton("Open settings",(d,w)->{installAfterSettings=true;activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())));}).show();return;
     }
     Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(ApkProvider.URI,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);intent.setClipData(ClipData.newRawUri("Puffco+ update",ApkProvider.URI));Store.prefs(activity).edit().putLong("install_handoff",version).apply();activity.startActivity(intent);status.setText("Android installer opened. Confirm the update there.");
    }catch(Exception e){status.setText("Could not open installer: "+PeakService.rootMessage(e));}
   });
  }catch(Exception e){text("Cannot install update: "+PeakService.rootMessage(e));}
  finally{busy.set(false);working(false);}});
 }
}
