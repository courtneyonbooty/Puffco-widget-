package com.zeus.peakwidget.tests;
import android.app.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;import java.io.*;import java.lang.reflect.*;import java.util.concurrent.*;

/** Clicks the real Settings smoke preview and compares committed screen pixels. */
public final class SmokePreviewInstrument extends VividMotionInstrument {
    HandlerThread copies;Handler copy;
    Bitmap capture(String name)throws Exception {
        CountDownLatch frame=new CountDownLatch(1);ui(()->{View v=current.getWindow().getDecorView();v.getViewTreeObserver().registerFrameCommitCallback(frame::countDown);v.invalidate();});ok(frame.await(8,TimeUnit.SECONDS),"Smoke screen frame committed");
        View root=current.getWindow().getDecorView();Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);CountDownLatch latch=new CountDownLatch(1);int[] code={-1};ui(()->PixelCopy.request(current.getWindow(),b,r->{code[0]=r;latch.countDown();},copy));ok(latch.await(8,TimeUnit.SECONDS)&&code[0]==0,"Smoke screen copied from real window");
        File dir=new File(getTargetContext().getFilesDir(),"redesign-qa");dir.mkdirs();try(FileOutputStream out=new FileOutputStream(new File(dir,"smoke-0170-"+name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}return b;
    }
    Object field(String name)throws Exception {Field f=type("SessionScene").getDeclaredField(name);f.setAccessible(true);return f.get(null);}
    void stop()throws Exception {ui(()->{try{invoke(type("SessionScene"),"stopPreview",new Class[]{});invoke(type("SessionScene"),"updatePreview",new Class[]{Activity.class,long.class},current,SystemClock.elapsedRealtime()+2600);}catch(Exception e){throw new RuntimeException(e);}});}
    @Override public void onStart(){Bundle result=new Bundle();try{
        copies=new HandlerThread("Smoke copies");copies.start();copy=new Handler(copies.getLooper());prefs=getTargetContext().getSharedPreferences("peak_widget_private",0);
        prefs.edit().putBoolean("intro_seen",true).putBoolean("auto_updates",false).putBoolean("auto_reconnect",false).putBoolean("smoke_enabled",false).putBoolean("smoke_app",false).putBoolean("motion_enabled",false).putBoolean("reduced_motion",false).putInt("smoke_intensity",1).putInt("smoke_colour",0).commit();
        for(String palette:new String[]{"dark","Cobalt","Lilac","Frosted Peach"}){
            status("SMOKE_SETTINGS "+palette);SharedPreferences.Editor e=prefs.edit().putString("theme","dark");if(palette.equals("dark"))e.remove("theme_preset");else e.putString("theme_preset",palette);e.commit();current=app("VisualSettingsActivity",null);delay(500);ensureFocused(current.getWindow().getDecorView());Bitmap before=capture(palette+"-before");String saved=prefs.getAll().toString();
            final float[] limit={0};ui(()->{try{Object paletteObject=invoke(type("Ui"),"colors",new Class[]{Context.class},current);int bg=(Integer)get(paletteObject,"bg");limit[0]=(Float)invoke(type("SessionSmoke"),"opacityLimit",new Class[]{Context.class,int.class},current,bg);ok(limit[0]>=.08f,"App background has visible smoke headroom: "+limit[0]);Button button=namedButton(current.getWindow().getDecorView(),"Preview full-screen");ok(button!=null,"Real Settings preview button exists");button.performClick();}catch(Exception err){throw new RuntimeException(err);}});delay(750);
            ok((Boolean)invoke(type("SessionScene"),"previewing",new Class[]{}),"Click starts a preview even when smoke is disabled");ok(((Number)field("level")).floatValue()>0,"Preview timeline actually advances");status("SMOKE_LIMIT "+palette+"="+limit[0]);
            ui(()->{try{Field began=type("SessionScene").getDeclaredField("previewBegan");began.setAccessible(true);began.setLong(null,SystemClock.elapsedRealtime()-8000);invoke(type("SessionScene"),"updatePreview",new Class[]{Activity.class,long.class},current,SystemClock.elapsedRealtime());}catch(Exception err){throw new RuntimeException(err);}});delay(100);Bitmap after=capture(palette+"-full");
            int top=0,bottom=0;for(int y=30;y<after.getHeight()*3/4;y++)for(int x=8;x<after.getWidth()-8;x++)if(Math.abs(Color.red(before.getPixel(x,y))-Color.red(after.getPixel(x,y)))+Math.abs(Color.green(before.getPixel(x,y))-Color.green(after.getPixel(x,y)))+Math.abs(Color.blue(before.getPixel(x,y))-Color.blue(after.getPixel(x,y)))>=9){if(y<after.getHeight()/3)top++;else bottom++;}
            ok(top>1000&&bottom>1000,"Visible smoke reaches top and middle of Settings: "+palette+" changed="+top+"/"+bottom+" limit="+limit[0]);ok(saved.equals(prefs.getAll().toString()),"Preview does not change saved enable flags or device settings");
            stop();ok(!(Boolean)invoke(type("SessionScene"),"previewing",new Class[]{}),"Stop removes the preview");before.recycle();after.recycle();ui(current::finish);
        }
        exportCaptures();result.putString("stream","PASS: "+checks+" real Settings preview clicks, visible full-window pixels, disabled preference independence and Stop checks; no BLE\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable err){try{exportCaptures();}catch(Exception ignored){}result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(err));finish(Activity.RESULT_CANCELED,result);}finally{if(copies!=null)copies.quitSafely();}}
}
