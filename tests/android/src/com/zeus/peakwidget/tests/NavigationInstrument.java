package com.zeus.peakwidget.tests;
import android.app.*;import android.content.*;import android.os.*;import android.view.*;import android.widget.*;import java.lang.reflect.*;
/** Exercises actual activity Back handling without a device or heat commands. */
public final class NavigationInstrument extends Instrumentation {
 int checks;Throwable failure;
 Method method(Class<?> c,String name,Class<?>... args)throws Exception{Method m=c.getDeclaredMethod(name,args);m.setAccessible(true);return m;}
 int selected(Activity a)throws Exception{Field f=a.getClass().getDeclaredField("selectedPage");f.setAccessible(true);return f.getInt(a);}
 void ok(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 void ui(Runnable r){runOnMainSync(()->{try{r.run();}catch(Throwable e){failure=e;}});if(failure!=null)throw new RuntimeException(failure);}
 Activity launch(String name,String page){return startActivitySync(new Intent().setClassName(getTargetContext().getPackageName(),"com.zeus.peakwidget."+name).putExtra("page",page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
 void back(Activity a){ui(a::onBackPressed);}
 @Override public void onCreate(Bundle b){super.onCreate(b);start();}
 @Override public void onStart(){Bundle result=new Bundle();try{
  getTargetContext().getSharedPreferences("peak_widget_private",0).edit().putBoolean("intro_seen",true).putBoolean("auto_reconnect",false).putBoolean("auto_updates",false).putBoolean("reduced_motion",true).commit();
  Activity main=launch("MainActivity","home");Method show=method(main.getClass(),"showPage",int.class);
  ui(()->{try{show.invoke(main,1);show.invoke(main,2);}catch(Exception e){throw new RuntimeException(e);}});
  back(main);ok(selected(main)==1,"Settings Back must return to Profiles");back(main);ok(selected(main)==0,"Profiles Back must return to Control");
  ui(()->{try{show.invoke(main,2);}catch(Exception e){throw new RuntimeException(e);}});
  for(String page:new String[]{"appearance","styles","device","graph","target"}){
   Activity tool=launch("CurvesActivity",page);back(tool);ok(tool.isFinishing(),page+" Back must close the tool rather than open Curves");ok(selected(main)==2,"Tool Back preserves the underlying Settings tab");
  }
  for(String name:new String[]{"CurveHubActivity","AnalyticsActivity"}){
   Activity a=launch(name,"curves");LinearLayout nav=findNav(a.getWindow().getDecorView());ok(nav!=null,name+" has five tabs");ok(nav.getPaddingLeft()>0,"Tabs have Control-screen outer padding");
   for(int i=0;i<5;i++){Button b=(Button)nav.getChildAt(i);ok(((LinearLayout.LayoutParams)b.getLayoutParams()).leftMargin>0,"Tab margins match Control");ok(b.getContentDescription().toString().contains(" tab"),"Tab accessibility state provided");}
   ui(a::finish);
  }
  ui(main::finish);result.putString("stream","PASS: "+checks+" native Back history, tool return and shared navigation checks\n");finish(Activity.RESULT_OK,result);
 }catch(Throwable t){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,result);}}
 LinearLayout findNav(View v){if(v instanceof LinearLayout){LinearLayout row=(LinearLayout)v;if(row.getChildCount()==5&&row.getChildAt(0) instanceof Button&&((Button)row.getChildAt(0)).getText().toString().equals("Control"))return row;}if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){LinearLayout found=findNav(g.getChildAt(i));if(found!=null)return found;}}return null;}
}
