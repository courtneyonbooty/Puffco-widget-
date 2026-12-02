package com.zeus.peakwidget.tests;
import android.app.*;import android.content.*;import android.content.res.Configuration;import android.content.pm.*;import android.os.*;import android.view.*;import android.widget.*;import java.lang.reflect.*;
public final class WidgetInstrument extends Instrumentation {
 private int checks;private Throwable failure;
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){Bundle result=new Bundle();try{
  runOnMainSync(()->{try{layouts();}catch(Throwable e){failure=e;}});if(failure!=null)throw new RuntimeException(failure);
  Context c=getTargetContext();Class<?> updater=Class.forName("com.zeus.peakwidget.UpdateController");Method cert=updater.getDeclaredMethod("requireCertificate",PackageInfo.class);cert.setAccessible(true);

  PackageInfo info=c.getPackageManager().getPackageInfo(c.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
  if(info.signingInfo==null||info.signingInfo.getApkContentsSigners().length!=1)throw new AssertionError("Installed signing details unavailable");checks++;
  PackageInfo archive=c.getPackageManager().getPackageArchiveInfo(info.applicationInfo.sourceDir,PackageManager.GET_SIGNING_CERTIFICATES);
  if(archive==null||archive.signingInfo==null||!archive.packageName.equals(c.getPackageName()))throw new AssertionError("Archive signing information unavailable");checks++;
  Class<?> policy=Class.forName("com.zeus.peakwidget.UpdatePolicy");Field pinned=policy.getDeclaredField("CERT");pinned.setAccessible(true);String expected=(String)pinned.get(null);
  byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(archive.signingInfo.getApkContentsSigners()[0].toByteArray());StringBuilder hex=new StringBuilder();for(byte b:digest)hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
  if(!expected.equals(hex.toString()))throw new AssertionError("Signing pin mismatch");checks++;
  ProviderInfo[] providers=c.getPackageManager().getPackageInfo(c.getPackageName(),PackageManager.GET_PROVIDERS).providers;boolean safe=false;for(ProviderInfo p:providers)if("com.zeus.peakwidget.updates".equals(p.authority))safe=!p.exported&&p.grantUriPermissions;
  if(!safe)throw new AssertionError("Unsafe APK provider");checks++;
  result.putString("stream","PASS: "+checks+" Android layout/signing checks\n");finish(Activity.RESULT_OK,result);
 }catch(Throwable e){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}}
 private void layouts()throws Exception {
  Context original=getTargetContext();Class<?> snapshot=Class.forName("com.zeus.peakwidget.Store$Snapshot");Constructor<?> ctor=snapshot.getDeclaredConstructor();ctor.setAccessible(true);Object s=ctor.newInstance();
  Class<?> provider=Class.forName("com.zeus.peakwidget.PeakWidget");Method create=provider.getDeclaredMethod("create",Context.class,snapshot,int.class);create.setAccessible(true);
  int[][] cases={{140,64,0},{250,64,0},{350,100,0},{140,400,0},{250,150,1},{350,250,1},{250,400,2},{350,500,2}};
  for(float font:new float[]{1f,1.3f})for(int[] test:cases){
   Configuration cfg=new Configuration(original.getResources().getConfiguration());cfg.fontScale=font;Context context=original.createConfigurationContext(cfg);
   int w=Math.round(test[0]*context.getResources().getDisplayMetrics().density),h=Math.round((test[2]==0?test[1]:test[1]*font)*context.getResources().getDisplayMetrics().density);
   if(test[2]!=0)w=Math.round(w*font);
   RemoteViews rv=(RemoteViews)create.invoke(null,context,s,test[2]);FrameLayout parent=new FrameLayout(context);View root=rv.apply(context,parent);parent.addView(root,new FrameLayout.LayoutParams(-1,-1));parent.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));parent.layout(0,0,w,h);
   for(String id:new String[]{"start","end"}){View v=root.findViewById(context.getResources().getIdentifier(id,"id",context.getPackageName()));if(v==null)throw new AssertionError("Missing "+id);int left=v.getLeft(),top=v.getTop();ViewParent p=v.getParent();while(p instanceof View&&p!=root){left+=((View)p).getLeft();top+=((View)p).getTop();p=p.getParent();}if(left<0||top<0||left+v.getMeasuredWidth()>w||top+v.getMeasuredHeight()>h)throw new AssertionError("Clipped "+id+" at "+test[0]+"x"+test[1]+" font="+font+" bottom="+(top+v.getMeasuredHeight())+"/"+h);checks++;}
  }
 }
}
