package com.zeus.peakwidget.tests;
import android.app.*;import android.content.*;import android.content.res.Configuration;import android.content.pm.*;import android.os.*;import android.view.*;import android.widget.*;import java.lang.reflect.*;
public final class WidgetInstrument extends Instrumentation {
 private int checks;private Throwable failure;
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 @Override public void onStart(){Bundle result=new Bundle();try{
  runOnMainSync(()->{try{layouts();}catch(Throwable e){failure=e;}});if(failure!=null)throw new RuntimeException(failure);appScreens();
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
  int[][] cases={{140,64,0},{250,64,0},{140,400,0},{260,64,3},{300,64,3},{350,100,3},{250,160,1},{350,250,1},{250,400,2},{350,500,2}};
  for(String theme:new String[]{"dark","light"}){original.getSharedPreferences("peak_widget_private",Context.MODE_PRIVATE).edit().putString("theme",theme).commit();
  for(int phase=0;phase<3;phase++){
   set(s,"connected",phase>0);set(s,"seen",SystemClock.elapsedRealtime());set(s,"state",phase==2?7:5);set(s,"temp",186f);set(s,"selected",0);set(s,"elapsed",18f);set(s,"total",45f);
   Field pf=snapshot.getDeclaredField("profiles");pf.setAccessible(true);Object[] ps=(Object[])pf.get(s);for(int i=0;i<ps.length;i++){set(ps[i],"valid",true);set(ps[i],"temp",220f);set(ps[i],"duration",45);set(ps[i],"name",i==0?"Flavour":"Evening "+i);}
   for(float font:new float[]{1f,1.3f})for(int[] test:cases){
   Configuration cfg=new Configuration(original.getResources().getConfiguration());cfg.fontScale=font;Context context=original.createConfigurationContext(cfg);
   int w=Math.round(test[0]*context.getResources().getDisplayMetrics().density),h=Math.round((test[2]==0||test[2]==3?test[1]:test[1]*font)*context.getResources().getDisplayMetrics().density);
   if(test[2]==1||test[2]==2)w=Math.round(w*font);
   set(s,"seen",SystemClock.elapsedRealtime());RemoteViews rv=(RemoteViews)create.invoke(null,context,s,test[2]);android.appwidget.AppWidgetHostView parent=new android.appwidget.AppWidgetHostView(context);View root=rv.apply(context,parent);parent.addView(root,new FrameLayout.LayoutParams(-1,-1));parent.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));parent.layout(0,0,w,h);
   for(String id:test[2]==3&&phase>0?new String[]{"status","start","end","fav0","fav1"}:new String[]{"start","end"}){View v=root.findViewById(context.getResources().getIdentifier(id,"id",context.getPackageName()));if(v==null||v.getVisibility()!=View.VISIBLE)throw new AssertionError("Missing "+id);int left=v.getLeft(),top=v.getTop();ViewParent p=v.getParent();while(p instanceof View&&p!=root){left+=((View)p).getLeft();top+=((View)p).getTop();p=p.getParent();}if(left<0||top<0||left+v.getMeasuredWidth()>w||top+v.getMeasuredHeight()>h)throw new AssertionError("Clipped "+id+" at "+test[0]+"x"+test[1]+" font="+font+" bottom="+(top+v.getMeasuredHeight())+"/"+h);checks++;}
   if(test[2]==1||test[2]==2){ListView list=root.findViewById(context.getResources().getIdentifier("profile_list","id",context.getPackageName()));if(list==null||list.getAdapter()==null||list.getAdapter().getCount()!=4||list.getMeasuredHeight()<=0)throw new AssertionError("Profile list missing at "+test[0]+"x"+test[1]+" height="+(list==null?-1:list.getMeasuredHeight())+" adapter="+(list==null?null:list.getAdapter()));checks++;
    if(list.getMeasuredHeight()<4*Math.round(44*context.getResources().getDisplayMetrics().density)){list.setSelection(3);list.requestLayout();parent.forceLayout();parent.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));parent.layout(0,0,w,h);if(list.getFirstVisiblePosition()==0)throw new AssertionError("List did not scroll");checks++;set(s,"seen",SystemClock.elapsedRealtime());RemoteViews newer=(RemoteViews)create.invoke(null,context,s,test[2]);newer.reapply(context,root);list.requestLayout();parent.forceLayout();parent.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));parent.layout(0,0,w,h);if(list.getFirstVisiblePosition()==0)throw new AssertionError("Profile refresh reset scroll position");checks++;}
   }
   }
  }
  }
 }

 private void appScreens()throws Exception {
  Context c=getTargetContext();c.getSharedPreferences("peak_widget_private",Context.MODE_PRIVATE).edit().putBoolean("intro_seen",true).commit();
  Class<?> snapshot=Class.forName("com.zeus.peakwidget.Store$Snapshot");Constructor<?> ctor=snapshot.getDeclaredConstructor();ctor.setAccessible(true);Object sample=ctor.newInstance();set(sample,"connected",true);set(sample,"state",5);set(sample,"selected",0);set(sample,"temp",32f);set(sample,"battery",82);Field pf=snapshot.getDeclaredField("profiles");pf.setAccessible(true);Object[] pp=(Object[])pf.get(sample);String[] names={"Flavour","Evening","Heavy","Low"};for(int i=0;i<4;i++){set(pp[i],"valid",true);set(pp[i],"name",names[i]);set(pp[i],"temp",220f+i*10);set(pp[i],"duration",45+i*5);}
  for(String theme:new String[]{"dark","light"}){
   c.getSharedPreferences("peak_widget_private",Context.MODE_PRIVATE).edit().putString("theme",theme).commit();Intent launch=c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);Activity a=startActivitySync(launch);waitForIdleSync();
   Method page=a.getClass().getDeclaredMethod("showPage",int.class);page.setAccessible(true);Method render=a.getClass().getDeclaredMethod("renderSnapshot",snapshot);render.setAccessible(true);
   for(int index=0;index<3;index++){final int tab=index;runOnMainSync(()->{try{set(sample,"seen",SystemClock.elapsedRealtime());page.invoke(a,tab);render.invoke(a,sample);View decor=a.getWindow().getDecorView();decor.measure(View.MeasureSpec.makeMeasureSpec(decor.getWidth(),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(decor.getHeight(),View.MeasureSpec.EXACTLY));decor.layout(0,0,decor.getMeasuredWidth(),decor.getMeasuredHeight());android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(decor.getWidth(),decor.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);decor.draw(new android.graphics.Canvas(image));java.io.File dir=new java.io.File(c.getFilesDir(),"qa");dir.mkdirs();try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(dir,theme+"-"+tab+".png"))){image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}image.recycle();checks++;}catch(Throwable e){failure=e;}});if(failure!=null)throw new RuntimeException(failure);}
   runOnMainSync(a::finish);waitForIdleSync();
  }
  c.getSharedPreferences("peak_widget_private",Context.MODE_PRIVATE).edit().putString("theme","dark").commit();
 }
 private static void set(Object target,String name,Object value)throws Exception{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
}
