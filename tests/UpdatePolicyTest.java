package com.zeus.peakwidget;
import java.security.MessageDigest;
public class UpdatePolicyTest {
 interface Checked {void run()throws Exception;}
 static int count;
 static void check(boolean value,String label){count++;if(!value)throw new AssertionError(label);}
 static void reject(Checked r,String label)throws Exception{boolean failed=false;try{r.run();}catch(IllegalArgumentException e){failed=true;}check(failed,label);}
 public static void main(String[] args)throws Exception {
  String valid=UpdatePolicy.BASE+"downloads/PeakWidget-0.3.0.apk",sha=new String(new char[64]).replace('\0','a');
  UpdatePolicy.url(valid,true);UpdatePolicy.url(UpdatePolicy.FEED,false);count+=2;
  for(String u:new String[]{valid.replace("https:","http:"),valid.replace("raw.githubusercontent.com","evil.example"),valid.replace("raw.githubusercontent.com","raw.githubusercontent.com.evil.example"),valid+"?x=1",valid+"#x",valid.replace("/downloads/","/../downloads/"),valid.replace("/downloads/","/other/"),valid.replace("githubusercontent.com/","githubusercontent.com:444/"),valid.replace("https://","https://user@"),valid.replace("PeakWidget-0.3.0.apk","../../payload.apk"),valid.replace("PeakWidget-0.3.0.apk","%2e%2e.apk"),valid.replace("/Puffco-widget-/","/different/")})reject(()->UpdatePolicy.url(u,true),"unsafe URL: "+u);
  reject(()->UpdatePolicy.url(UpdatePolicy.FEED+"/other",false),"feed pinned");
  UpdatePolicy.metadata(UpdatePolicy.PACKAGE,4,3,31,36,sha,64000);count++;
  reject(()->UpdatePolicy.metadata("other.app",4,3,31,36,sha,64000),"wrong package");
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,3,3,31,36,sha,64000),"same version");
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,2,3,31,36,sha,64000),"downgrade");
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,4,3,37,36,sha,64000),"unsupported SDK");
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,4,3,31,36,"bad",64000),"bad hash");
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,4,3,31,36,sha,UpdatePolicy.MAX_APK+1),"oversized APK");
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,4,3,31,36,sha,0),"empty APK");
  reject(()->UpdatePolicy.metadata(UpdatePolicy.PACKAGE,Long.MAX_VALUE,3,31,36,sha,64000),"version overflow");
  byte[] digest=MessageDigest.getInstance("SHA-256").digest("fixture".getBytes("UTF-8"));String hash=UpdatePolicy.hex(digest);
  check(UpdatePolicy.hashEquals(hash,digest),"valid hash");check(UpdatePolicy.hashEquals(hash.toUpperCase(java.util.Locale.ROOT),digest),"hash case");check(!UpdatePolicy.hashEquals(sha,digest),"tampered hash");check(!UpdatePolicy.hashEquals(null,digest),"missing hash");
  System.out.println("PASS: "+count+" update policy checks");
 }
}
