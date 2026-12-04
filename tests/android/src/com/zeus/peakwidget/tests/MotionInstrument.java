package com.zeus.peakwidget.tests;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.util.*;
import java.io.*;

/** Production Android views with local fixtures. No Bluetooth transport is started. */
public final class MotionInstrument extends RedesignInstrument {
    boolean smokeFixture;
    @Override Object fixture(int state) throws Exception {
        Object s=super.fixture(state);
        if(smokeFixture && state==1){set(s,"state",8);set(s,"elapsed",12f);}
        return s;
    }
    Activity current;
    SharedPreferences prefs;
    Object curve;
    String curveId;
    Object construct(String name, Class<?>[] signature, Object... args) throws Exception {
        Constructor<?> ctor = type(name).getDeclaredConstructor(signature);
        ctor.setAccessible(true);
        return ctor.newInstance(args);
    }
    View labelled(View v, String label) {
        if (label.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) return v;
        if (v instanceof TextView && label.contentEquals(((TextView)v).getText())) return v;
        if (v instanceof ViewGroup) for (int i=0; i<((ViewGroup)v).getChildCount(); i++) {
            View found=labelled(((ViewGroup)v).getChildAt(i),label); if(found!=null)return found;
        }
        return null;
    }
    void click(View root, String label) {
        View v=labelled(root,label); ok(v!=null,"Control exists: "+label); ok(v.isEnabled(),"Control enabled: "+label); v.performClick();
    }
    Dialog sheet(Object editor) throws Exception { return (Dialog)get(editor,"sheet"); }
    Object editor() throws Exception { return get(current,"favouritesDialog"); }
    ArrayList<?> draftKeys(Object editor) throws Exception { return (ArrayList<?>)get(get(editor,"draft"),"keys"); }
    String saved() { return prefs.getString("favourites_v2",""); }
    void open() { ui(()->{try { invoke(current,"editFavourites",new Class[]{}); }catch(Exception e){throw new RuntimeException(e);}}); waitForIdleSync(); }
    void captureDialog(String name) { ui(()->{try {save(sheet(editor()).getWindow().getDecorView(),name);}catch(Exception e){throw new RuntimeException(e);}}); }
    void seedFavourites(int count) {
        StringBuilder json=new StringBuilder("["); for(int i=0;i<count;i++){if(i>0)json.append(',');json.append("{\"slot\":").append(i).append(",\"curveId\":\"\"}");} json.append(']');
        prefs.edit().putString("favourites_v2",json.toString()).commit();
    }
    void dialogs() throws Exception {
        seedFavourites(2);
        String initial=saved();
        current=app("MainActivity","home");
        ui(()->{View root=current.getWindow().getDecorView();View title=labelled(root,"Favourites"),pencil=labelled(root,"Edit favourites");ok(title!=null&&pencil!=null,"Favourites label and pencil present");int[] a=new int[2],b=new int[2];title.getLocationOnScreen(a);pencil.getLocationOnScreen(b);ok(b[0]-a[0]-title.getWidth()<=UiDp(12),"Pencil is adjacent to Favourites");ok(pencil.getWidth()>=UiDp(48),"Pencil keeps a 48dp touch target");});
        open();captureDialog("dialogs-profiles");
        ui(()->{try{click(sheet(editor()).getWindow().getDecorView(),"Curves");}catch(Exception e){throw new RuntimeException(e);}});captureDialog("dialogs-curves");
        ui(()->{try{Object e=editor();invoke(get(e,"draft"),"toggle",new Class[]{String.class},"curve:"+curveId);invoke(e,"render",new Class[]{});ok(draftKeys(e).size()==3,"Draft accepts a mixed curve favourite");ok(saved().equals(initial),"Draft selection does not save");click(sheet(e).getWindow().getDecorView(),"Profiles");ok(draftKeys(e).size()==3,"Switching tabs preserves draft");}catch(Exception e){throw new RuntimeException(e);}});
        Activity old=current;ActivityMonitor monitor=addMonitor(type("MainActivity").getName(),null,false);
        ui(old::recreate);
        current=waitForMonitorWithTimeout(monitor,15000);removeMonitor(monitor);ok(current!=null&&current!=old,"Activity is actually recreated");waitForIdleSync();
        ui(()->{try{ok(sheet(editor()).isShowing(),"Editor reopens after recreation");ok(draftKeys(editor()).size()==3,"Rotation retains unsaved draft");ok(saved().equals(initial),"Rotation does not commit draft");sheet(editor()).cancel();ok(saved().equals(initial),"Cancel discards unsaved changes");}catch(Exception e){throw new RuntimeException(e);}});
        seedFavourites(3);String full=saved();open();
        ui(()->{try{Object e=editor();click(sheet(e).getWindow().getDecorView(),"Curves");invoke(get(e,"draft"),"toggle",new Class[]{String.class},"curve:"+curveId);invoke(e,"render",new Class[]{});ok(((String)get(get(e,"draft"),"adding")).equals("curve:"+curveId),"Full draft enters replacement");invoke(e,"selectReplacement",new Class[]{int.class},1);}catch(Exception e){throw new RuntimeException(e);}});captureDialog("dialogs-replacement");
        ui(()->{try{Object e=editor();click(sheet(e).getWindow().getDecorView(),"Replace slot");ok(saved().equals(full),"Replacement edits only draft");click(sheet(e).getWindow().getDecorView(),"Save favourites");ok(!saved().equals(full)&&saved().contains(curveId),"Outer Save commits mixed favourites");ok(!sheet(e).isShowing(),"Save closes editor");}catch(Exception e){throw new RuntimeException(e);}});
        // A deleted reference must be skipped, never crash or reuse the preceding item.
        open();ui(()->{try{invoke(type("CurveProgramStore"),"delete",new Class[]{android.content.Context.class,type("CurveProgram")},getTargetContext(),curve);invoke(editor(),"saveFavourites",new Class[]{});ok(!saved().contains(curveId),"Deleted curve is omitted on Save");}catch(Exception e){throw new RuntimeException(e);}});
        ui(current::finish);waitForIdleSync();
    }
    int UiDp(float dp){return Math.round(dp*getTargetContext().getResources().getDisplayMetrics().density);}
    void palettes() throws Exception {
        String[] names=(String[])getStatic(type("ThemeLibrary"),"NAMES");ok(names.length==28,"All 18 palettes plus ten new palettes");
        for(int i=18;i<28;i++) {
            final int index=i;prefs.edit().putString("theme_preset",names[i]).commit();
            current=app("MainActivity","home");open();
            ui(()->{try{Object p=invoke(type("Ui"),"colors",new Class[]{android.content.Context.class},current);for(String fg:new String[]{"ink","secondary","muted"})for(String bg:new String[]{"bg","surface","well"})ok(contrast((Integer)get(p,fg),(Integer)get(p,bg))>=4.5,"Palette normal-text contrast: "+names[index]+" "+fg+"/"+bg);ok(prefs.getInt("curve_style",-1)==9,"Palette preserves selected graph renderer");ok(prefs.getString("accent_source","").equals("white"),"Palette preserves explicit circle selection");save(sheet(editor()).getWindow().getDecorView(),"palette-"+index);sheet(editor()).dismiss();current.finish();}catch(Exception e){throw new RuntimeException(e);}});waitForIdleSync();
        }
        prefs.edit().remove("theme_preset").commit();
    }
    Object getStatic(Class<?> c,String name)throws Exception{Field f=c.getDeclaredField(name);f.setAccessible(true);return f.get(null);}
    double luminance(int color){double out=0;double[] weights={.2126,.7152,.0722};for(int i=0;i<3;i++){double c=((color>>(16-i*8))&255)/255d;out+=weights[i]*(c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4));}return out;}
    double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    void motions() throws Exception {
        prefs.edit().putBoolean("reduced_motion",false).putBoolean("motion_enabled",true).putInt("motion_amount",1).commit();
        current=app("VisualSettingsActivity",null);
        ui(()->ok(ValueAnimator.areAnimatorsEnabled(),"System animator duration is enabled for native motion captures"));
        for(int i=0;i<10;i++) {
            final int preset=i; final View[] view=new View[1];final ArrayList<Bitmap> frames=new ArrayList<>();
            ui(()->{try{view[0]=(View)construct("VisualSettingsActivity$MotionPreview",new Class[]{android.content.Context.class,int.class,boolean.class},current,preset,false);current.setContentView(view[0],new ViewGroup.LayoutParams(-1,UiDp(240)));}catch(Exception e){throw new RuntimeException(e);}});waitForIdleSync();
            // Sample production renderer over one complete loop, with system reduced motion off.
            int seconds=((int[])getStatic(type("MotionSpec"),"SECONDS"))[i];
            for(int frame=0;frame<20;frame++){final int number=frame;ui(()->{try{set(view[0],"frameOverride",(long)seconds*1000*number/20);save(view[0],"motion-"+preset+"-"+String.format(java.util.Locale.US,"%02d",number));if(number==0||number==5){Bitmap b=Bitmap.createBitmap(180,240,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.scale(180f/view[0].getWidth(),240f/view[0].getHeight());view[0].draw(c);frames.add(b);}}catch(Exception e){throw new RuntimeException(e);}});}
            ok(!frames.get(0).sameAs(frames.get(1)),"Each native motion preset changes its rendered pixels: "+i);for(Bitmap b:frames)b.recycle();
        }
        ui(current::finish);waitForIdleSync();
    }
    @Override public void onStart(){Bundle result=new Bundle();try{
        prefs=getTargetContext().getSharedPreferences("peak_widget_private",0);
        ok(prefs.getString("upgrade_fixture","").equals("keep-me"),"Signed package upgrade preserves prior preferences");
        prefs.edit().putBoolean("intro_seen",true).putBoolean("auto_updates",false).putBoolean("auto_reconnect",false).putBoolean("reduced_motion",true).putInt("curve_style",9).putString("accent_source","white").commit();
        ok(!prefs.getBoolean("smoke_enabled",false),"Smoke defaults off on an existing installation");
        service=type("PeakService");fake=service.getConstructor().newInstance();Field instance=service.getDeclaredField("instance");instance.setAccessible(true);instance.set(null,fake);fixture(1);
        curve=construct("CurveProgram",new Class[]{});set(curve,"name","Step Down");curveId=(String)get(curve,"id");invoke(type("CurveProgramStore"),"save",new Class[]{android.content.Context.class,type("CurveProgram")},getTargetContext(),curve);
        dialogs();palettes();
        for(int state=0;state<3;state++)for(int family=0;family<8;family++){final int st=state,index=family;ui(()->{try{widget(index,st);}catch(Exception e){throw new RuntimeException(e);}});}
        prefs.edit().putBoolean("smoke_enabled",true).putBoolean("smoke_widgets",true).commit();
        smokeFixture=true;
        for(int family=0;family<8;family++){final int index=family;ui(()->{try{widget(index,1);}catch(Exception e){throw new RuntimeException(e);}});}
        smokeFixture=false;motions();instance.set(null,null);
        result.putString("stream","PASS: "+checks+" native dialog/draft/rotation/palette/widget/motion checks and captures\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}}
}
