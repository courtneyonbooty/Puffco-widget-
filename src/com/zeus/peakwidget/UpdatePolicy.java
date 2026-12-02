package com.zeus.peakwidget;
import java.net.URI;
import java.security.MessageDigest;
import java.util.Locale;

/** Pure validation shared by the updater and host-side tests. */
final class UpdatePolicy {
 static final String REPOSITORY="courtneyonbooty/Puffco-widget-";
 static final String BASE="https://raw.githubusercontent.com/"+REPOSITORY+"/main/";
 static final String FEED=BASE+"updates/latest.json";
 static final String PACKAGE="com.zeus.peakwidget";
 static final String CERT="c4054b83e857f2c1eccb2a43d315917ee708b2dc74aee09a46ce02cc4b9ee7bb";
 static final long MAX_APK=25L*1024*1024;
 static void url(String url,boolean apk)throws Exception {
  URI u=new URI(url);
  if(!"https".equals(u.getScheme())||!"raw.githubusercontent.com".equals(u.getHost())||u.getPort()!=-1||u.getUserInfo()!=null||u.getFragment()!=null||u.getQuery()!=null)throw new IllegalArgumentException("Untrusted update address");
  if(apk){String prefix=BASE+"downloads/";if(!url.startsWith(prefix)||!url.substring(prefix.length()).matches("PeakWidget-[A-Za-z0-9._-]+\\.apk"))throw new IllegalArgumentException("APK is outside the update repository");}
  else if(!FEED.equals(url))throw new IllegalArgumentException("Unexpected update feed");
 }
 static void metadata(String pkg,long version,long installed,int minSdk,int sdk,String sha,long size)throws Exception {
  if(!PACKAGE.equals(pkg))throw new IllegalArgumentException("Wrong update package");
  if(version<1||version>Integer.MAX_VALUE)throw new IllegalArgumentException("Invalid update version");
  if(version<=installed)throw new IllegalArgumentException("Update is not newer");
  if(minSdk<31||minSdk>sdk)throw new IllegalArgumentException("Update requires a different Android version");
  if(sha==null||!sha.matches("[a-fA-F0-9]{64}"))throw new IllegalArgumentException("Invalid update checksum");
  if(size<1||size>MAX_APK)throw new IllegalArgumentException("Invalid update size");
 }
 static String hex(byte[] bytes){StringBuilder out=new StringBuilder();for(byte b:bytes)out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();}
 static boolean hashEquals(String expected,byte[] digest){return expected!=null&&MessageDigest.isEqual(expected.toLowerCase(Locale.ROOT).getBytes(java.nio.charset.StandardCharsets.US_ASCII),hex(digest).getBytes(java.nio.charset.StandardCharsets.US_ASCII));}
 private UpdatePolicy(){}
}
