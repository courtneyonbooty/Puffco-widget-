package com.zeus.peakwidget.tests;

import android.app.Activity;
import android.app.Instrumentation;
import android.appwidget.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.*;
import android.util.SizeF;
import android.view.*;
import android.widget.*;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.*;
import java.util.ArrayList;

/** Real RemoteViews with synthetic device data. No control PendingIntent is sent. */
public final class VerticalWidgetInstrument extends Instrumentation {
    private final int[] heights = {76,162,248,334,420};
    private int checks;
    private Throwable failure;
    private boolean host, compact;
    private Context app;
    private Class<?> snapshotClass, assetsClass;
    private Method render;
    private Constructor<?> assets, snapshot;
    private AppWidgetHostView hostView;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        host = args != null && "true".equals(args.getString("host"));
        compact = args != null && "true".equals(args.getString("compact"));
        start();
    }

    private void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
        checks++;
    }

    private Field field(Object o, String name) throws Exception {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private void set(Object o, String name, Object value) throws Exception {
        field(o,name).set(o,value);
    }

    private Object sample(int state) throws Exception {
        Object s = snapshot.newInstance();
        set(s,"connected",state>=0);
        set(s,"status",state>=0?"Connected":"Disconnected");
        set(s,"selected",1);
        set(s,"device","Peak Pro");
        set(s,"state",state);
        set(s,"battery",78);
        set(s,"activeLightSlot",1);
        set(s,"activeColor",0xff9fc8ff);
        set(s,"temp",state==8?245f:28f);
        set(s,"deviceTarget",245f);
        set(s,"elapsed",36f);
        set(s,"total",60f);
        set(s,"seen",SystemClock.elapsedRealtime());
        Object[] profiles=(Object[])field(s,"profiles").get(s);
        for (int i=0;i<4;i++) {
            set(profiles[i],"valid",true);
            set(profiles[i],"name",new String[]{"Low","Daily","Custom","Other"}[i]);
            set(profiles[i],"temp",245f);
            set(profiles[i],"duration",60);
            set(profiles[i],"color",0);
        }
        return s;
    }

    private View find(View root, String id) {
        return root.findViewById(app.getResources().getIdentifier(id,"id",app.getPackageName()));
    }

    private String text(View root, String id) {
        return ((TextView)find(root,id)).getText().toString();
    }

    private void bounds(View v) {
        if (!(v instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup)v;
        for (int i=0;i<group.getChildCount();i++) {
            View child=group.getChildAt(i);
            if (child.getVisibility()!=View.VISIBLE) continue;
            check(child.getLeft()>=-1 && child.getRight()<=group.getWidth()+1 && child.getTop()>=-1
                    && child.getBottom()<=group.getHeight()+1,"Clipped "+child+" in "+group);
            bounds(child);
        }
    }

    private void save(View root,String label) throws Exception {
        Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        File folder=new File(app.getFilesDir(),"vertical-qa");
        folder.mkdirs();
        try (FileOutputStream out=new FileOutputStream(new File(folder,label+".png"))) {
            b.compress(Bitmap.CompressFormat.PNG,100,out);
        }
        b.recycle();
    }

    private View draw(Context c, View root, Object s, int width, int height, int row) throws Exception {
        Object a=assets.newInstance(c,s,true);
        RemoteViews remote=(RemoteViews)render.invoke(null,c,s,(float)width,(float)height,8137,a);
        if (root==null) root=remote.apply(c,new FrameLayout(c));
        else remote.reapply(c,root);
        float d=c.getResources().getDisplayMetrics().density;
        root.measure(View.MeasureSpec.makeMeasureSpec(Math.round(width*d),View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(Math.round(height*d),View.MeasureSpec.EXACTLY));
        root.layout(0,0,root.getMeasuredWidth(),root.getMeasuredHeight());
        bounds(root);
        int range=1;
        for (String id:new String[]{"ring","start","battery_icon","vertical_clock","vertical_favourites"}) {
            check((find(root,id).getVisibility()==View.VISIBLE)==(row>=range),id+" at row "+row);
            range++;
        }
        if (row>=2) {
            View button=find(root,"start");
            check(button.getHeight()>=Math.round(d*48)-1 && button.getWidth()>=Math.round(d*48)-1,
                    "Start touch area "+button);
            TextView label=(TextView)button;
            check(label.getLineCount()==1 && label.getLayout().getEllipsisCount(0)==0,"Action clipped: "+label.getText());
            check(root.getHeight()-button.getBottom()<=Math.round(9*d),"Start not anchored");
        }
        if (row>=3) {
            View battery=find(root,"battery_icon");
            check(battery.getLeft()>=Math.round(4*d),"Battery too close to edge");
        }
        return root;
    }

    private void fixtures() throws Exception {
        for (int width : new int[]{76,52}) {
            Configuration cfg=new Configuration(app.getResources().getConfiguration());
            cfg.fontScale=width==76?1:1.6f;
            Context c=app.createConfigurationContext(cfg);
            prefs.edit().putString("theme",width==76?"dark":"light").remove("theme_preset")
                    .putBoolean("motion_enabled",false).putString("accent_source","profile").putBoolean("fahrenheit",width==52)
                    .putBoolean("widget_confirm_start",false).putBoolean("reduced_motion",true)
                    .putString("favourites_v2","[{\"slot\":0},{\"slot\":1},{\"slot\":2}]").apply();
            View root=null;
            for (int row:new int[]{1,2,3,4,5,4,3,2,1}) {
                boolean active = row>=4;
                Object s=sample(active?8:5);
                int h=width==76?heights[row-1]:54+70*(row-1);
                root=draw(c,root,s,width,h,row);
                if (row>=2) check(text(root,"start").equals(active?"Stop":"Start"),"Start / Stop");
                if (row>=4) {
                    check(text(root,"timer").equals("00:24"),"live countdown");
                    check(((ProgressBar)find(root,"session_progress")).getProgress()==600,"live progress");
                }
                if (row==5) check(text(root,"fav1").equals("Daily"),"favourite order");
                save(root,width+"-"+row);
            }
            root=draw(c,root,sample(-1),width,heights[4],5);
            check(text(root,"timer").equals("—") && text(root,"start").equals("Connect"),"offline");
            check(find(root,"battery_icon").getContentDescription().toString().contains("unavailable"),"cached battery");
            save(root,width+"-offline");
            Object running=sample(8);
            set(running,"curveActive",true);
            set(running,"curveStarted",true);
            set(running,"curveDuration",90f);
            set(running,"curveElapsed",25f);
            root=draw(c,root,running,width,heights[4],5);
            check(text(root,"timer").equals("01:05"),"curve countdown");
            prefs.edit().putString("favourites_v2","[]").apply();
            root=draw(c,root,sample(5),width,heights[4],5);
            check(find(root,"favourite_row").getVisibility()==View.GONE && text(root,"favourite_picker").equals("Add"),"empty favourites");
            check(text(root,"timer").equals("01:00"),"idle duration");
            prefs.edit().putString("favourites_v2","[{\"slot\":0}]").apply();
            Object pending=sample(5);
            set(pending,"busy",true);
            root=draw(c,root,pending,width,heights[4],5);
            check(text(root,"start").equals("…"),"pending");
            check(find(root,"strip_box1").getVisibility()==View.GONE,"removed favourite");
        }
    }

    private View drawCompact(Context c, View root, Object s, int width, int height, int row) throws Exception {
        Object a=assets.newInstance(c,s,true);
        Method compact=Class.forName("com.zeus.peakwidget.PeakCompactWidget").getDeclaredMethod("views",
                Context.class,snapshotClass,float.class,float.class,int.class,Bitmap.class,Bitmap.class);
        compact.setAccessible(true);
        RemoteViews remote=(RemoteViews)compact.invoke(null,c,s,(float)width,(float)height,8138,
                field(a,"ring").get(a),field(a,"battery").get(a));
        if (root==null || (find(root,"device_header")==null)!=(row==1))
            root=remote.apply(c,new FrameLayout(c));
        else remote.reapply(c,root);
        float d=c.getResources().getDisplayMetrics().density;
        root.measure(View.MeasureSpec.makeMeasureSpec(Math.round(width*d),View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(Math.round(height*d),View.MeasureSpec.EXACTLY));
        root.layout(0,0,root.getMeasuredWidth(),root.getMeasuredHeight());
        bounds(root);
        TextView action=(TextView)find(root,"start");
        check(action.getWidth()>=Math.round(48*d)-1 && action.getHeight()>=Math.round(48*d)-1,"Action too small");
        check(action.getLineCount()==1 && action.getLayout().getEllipsisCount(0)==0,"Clipped action "+action.getText());
        check(find(root,"ring").getHeight()>=Math.round(43*d),"Ring height");
        if (row==1) {
            check(find(root,"ring").getRight()<=action.getLeft(),"Overlapping short layout");
            check(find(root,"battery_icon")==null,"Header on 2×1");
        } else {
            check(root.getHeight()-action.getBottom()<=Math.round(9*d),"Action moved");
            check(find(root,"battery_icon").getVisibility()==View.VISIBLE,"Missing battery");
            check((find(root,"vertical_clock").getVisibility()==View.VISIBLE)==(row>=3),"Clock at "+row);
            check((find(root,"compact_favourites").getVisibility()==View.VISIBLE)==(row>=4),"Tiles at "+row);
        }
        return root;
    }

    private void compactFixtures() throws Exception {
        String program="{\"schema\":\"puffco-plus-curve\",\"unit\":\"C\",\"version\":2,\"timeUnit\":\"ms\","
                +"\"id\":\"fixture\",\"name\":\"Custom\",\"interpolation\":\"Linear\",\"points\":["
                +"{\"id\":\"a\",\"timeMs\":0,\"temperature\":221},"
                +"{\"id\":\"b\",\"timeMs\":12000,\"temperature\":259},"
                +"{\"id\":\"c\",\"timeMs\":21000,\"temperature\":259},"
                +"{\"id\":\"d\",\"timeMs\":35000,\"temperature\":245},"
                +"{\"id\":\"e\",\"timeMs\":46000,\"temperature\":245},"
                +"{\"id\":\"f\",\"timeMs\":60000,\"temperature\":225}]}";
        String address="02:00:00:00:00:01";
        Method deviceKey=Class.forName("com.zeus.peakwidget.DeviceAppearancePolicy")
                .getDeclaredMethod("key",boolean.class,String.class);
        deviceKey.setAccessible(true);
        for(int width:new int[]{162,124}) {
            Configuration cfg=new Configuration(app.getResources().getConfiguration());
            cfg.fontScale=width==162?1:1.6f;
            Context c=app.createConfigurationContext(cfg);
            prefs.edit().putString("theme",width==162?"dark":"light").remove("theme_preset")
                    .putBoolean("motion_enabled",false).putString("accent_source","profile")
                    .putBoolean("fahrenheit",width==124).putBoolean("widget_confirm_start",false)
                    .putString("active_curve_program",program).putBoolean("reduced_motion",true)
                    .putString("curve_programs_v2",new org.json.JSONArray().put(program).toString())
                    .putString((String)deviceKey.invoke(null,true,address),"onyx")
                    .putString("favourites_v2","[{\"slot\":0},{\"slot\":1},{\"curveId\":\"fixture\"}]").apply();
            View root=null;
            for (int row:new int[]{1,2,3,4,5,4,3,2,1}) {
                boolean active = row==3 || row==5;
                prefs.edit().putString("selected_favourite_curve",row==5?"fixture":"").apply();
                Object s=sample(active?8:5);
                set(s,"deviceAddress",address);
                set(s,"hardwareFamily","peak_pro");
                if(row==5) {
                    set(s,"curveId","fixture");
                    set(s,"curveActive",true);
                    set(s,"curveStarted",true);
                    set(s,"curveDuration",60f);
                    set(s,"curveElapsed",36f);
                    set(s,"elapsed",2f);
                }
                int h=width==162?heights[row-1]:54+70*(row-1);
                root=drawCompact(c,root,s,width,h,row);
                check(text(root,"start").equals(active?"Stop":"Start"),"Session button");
                if(row>=2) check(text(root,"title").equals("Peak Pro"),"Device title");
                if(row>=3) {
                    check(text(root,"timer").equals(active?"00:24":"01:00"),"Wrong timer");
                    check(((ProgressBar)find(root,"session_progress")).getProgress()==(active?600:0),"Wrong bar");
                }
                if(row>=4) {
                    check(text(root,"fav2").equals("Custom"),"Curve favourite");
                    check(find(root,"strip_box0").getRight()<find(root,"strip_box1").getLeft(),"Overlapping tiles");
                }
                if(row==5) check(find(root,"curve_panel").getVisibility()==View.VISIBLE,"Missing curve");
                save(root,"compact-"+width+"-"+row);
            }
            root=drawCompact(c,root,sample(-1),width,420,5);
            check(text(root,"title").isEmpty() && text(root,"timer").equals("—"),"Offline readings");
            check(text(root,"start").equals("Connect") && find(root,"curve_panel").getVisibility()==View.GONE,"Offline graph");
            save(root,"compact-"+width+"-offline");
            Field traceField=Class.forName("com.zeus.peakwidget.PeakService").getDeclaredField("trace");
            traceField.setAccessible(true);
            Object trace=traceField.get(null);
            Method clear=trace.getClass().getDeclaredMethod("clear");
            Method add=trace.getClass().getDeclaredMethod("add",float.class,float.class,float.class);
            add.setAccessible(true);
            clear.setAccessible(true);
            clear.invoke(trace);
            for(int i=0;i<=36;i++) add.invoke(trace,(float)i,Math.min(245f,28+i*15f),245f);
            root=drawCompact(c,root,sample(8),width,420,5);
            check(find(root,"curve_panel").getContentDescription().toString().contains("Measured"),"No live observations");
            Object stale=sample(8);
            set(stale,"seen",SystemClock.elapsedRealtime()-30000);
            root=drawCompact(c,root,stale,width,420,5);
            check(find(root,"curve_panel").getVisibility()==View.GONE && text(root,"timer").equals("—"),"Stale graph");
            clear.invoke(trace);
            prefs.edit().putString("favourites_v2","[]").apply();
            root=drawCompact(c,root,sample(5),width,420,5);
            check(find(root,"favourite_row").getVisibility()==View.GONE && text(root,"favourite_picker").equals("Add"),"Empty favourites");
        }
    }

    private Bundle dimensions(int w, int h) {
        Bundle options=new Bundle();
        ArrayList<SizeF> sizes=new ArrayList<>();
        sizes.add(new SizeF(w,h));
        options.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES,sizes);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,h);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,h);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,w);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,w);
        return options;
    }

    // Optional emulator-only end-to-end check after granting this fixture appwidget binding access.
    private void exerciseHost(AppWidgetManager manager, ComponentName provider) {
        AppWidgetHost launcher=new AppWidgetHost(app,8137);
        int id=launcher.allocateAppWidgetId();
        int control=launcher.allocateAppWidgetId();
        int quick=launcher.allocateAppWidgetId();
        int sibling=launcher.allocateAppWidgetId();
        int width=compact?162:76;
        AppWidgetHostView[] existing=new AppWidgetHostView[3];
        try {
            check(manager.bindAppWidgetIdIfAllowed(id,provider,dimensions(width,heights[0])),"Bind failed");
            AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
            check(info.targetCellWidth==(compact?2:1) && info.targetCellHeight==1 && info.resizeMode==AppWidgetProviderInfo.RESIZE_VERTICAL,
                    "Picker dimensions");
            check(manager.bindAppWidgetIdIfAllowed(control,new ComponentName(app,"com.zeus.peakwidget.PeakWidget"),
                    dimensions(180,190)),"Control bind failed");
            check(manager.bindAppWidgetIdIfAllowed(quick,new ComponentName(app,"com.zeus.peakwidget.PeakQuickWidget"),
                    dimensions(350,96)),"Quick start bind failed");
            String other=compact?"PeakVerticalWidget":"PeakCompactWidget";
            check(manager.bindAppWidgetIdIfAllowed(sibling,new ComponentName(app,app.getPackageName()+"."+other),
                    dimensions(compact?76:162,76)),"Sibling bind failed");
            launcher.startListening();
            runOnMainSync(()->{
                existing[0]=launcher.createView(app,control,manager.getAppWidgetInfo(control));
                existing[1]=launcher.createView(app,quick,manager.getAppWidgetInfo(quick));
                existing[2]=launcher.createView(app,sibling,manager.getAppWidgetInfo(sibling));
            });
            runOnMainSync(()->hostView=launcher.createView(app,id,info));
            for (int row : new int[]{1,2,3,4,5,1}) {
                Bundle size=dimensions(width,heights[row-1]);
                if (compact && row==3) size.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES,new ArrayList<SizeF>());
                manager.updateAppWidgetOptions(id,size);
                long deadline=SystemClock.elapsedRealtime()+20000;
                boolean[] matched={false};
                do {
                    SystemClock.sleep(150);
                    runOnMainSync(()->{
                        View root=find(hostView,"widget_root");
                        if (root==null || find(root,"ring")==null || !root.hasOnClickListeners()) return;
                        if (compact) {
                            if (find(root,"start")==null || (find(root,"device_header")!=null)!=(row>=2)) return;
                            if (row>=2) {
                                if ((find(root,"vertical_clock").getVisibility()==View.VISIBLE)!=(row>=3)) return;
                                if ((find(root,"compact_favourites").getVisibility()==View.VISIBLE)!=(row>=4)) return;
                                if(row==5 && find(root,"ring").getLayoutParams().width!=
                                        Math.round((width-14)*app.getResources().getDisplayMetrics().density))return;
                            }
                            matched[0]=true;
                            return;
                        }
                        int i=1;
                        for (String name:new String[]{"ring","start","battery_icon","vertical_clock","vertical_favourites"}) {
                            if ((find(root,name).getVisibility()==View.VISIBLE)!=(row>=i++)) return;
                        }
                        matched[0]=true;
                    });
                } while (!matched[0] && SystemClock.elapsedRealtime()<deadline);
                check(matched[0],"Widget host missed row "+row);
                if (row==5) {
                    boolean[] ok=new boolean[3];
                    runOnMainSync(()->{
                        for (int index=0;index<2;index++) {
                            View v=find(existing[index],"widget_root");
                            ok[index]=v!=null && v.hasOnClickListeners() && find(v,"start")!=null
                                    && find(v,"vertical_clock")==null && find(v,"device_header")!=null
                                    && (find(v,"strip_box0")!=null)==(index==1);
                        }
                        View siblingRoot=find(existing[2],"widget_root");
                        ok[2]=siblingRoot!=null && siblingRoot.hasOnClickListeners()
                                && (find(siblingRoot,"start").getVisibility()==View.GONE)==compact;
                    });
                    check(ok[2],"Sibling layout changed");
                    check(ok[0],"Control changed layout");
                    check(ok[1],"Quick start changed layout");
                }
            }
        } finally {
            launcher.stopListening();
            launcher.deleteAppWidgetId(id);
            launcher.deleteAppWidgetId(control);
            launcher.deleteAppWidgetId(quick);
            launcher.deleteAppWidgetId(sibling);
            launcher.deleteHost();
        }
    }

    @Override public void onStart() {
        Bundle result=new Bundle();
        try {
            app=getTargetContext();
            prefs=app.getSharedPreferences("peak_widget_private",0);
            snapshotClass=Class.forName("com.zeus.peakwidget.Store$Snapshot");
            assetsClass=Class.forName("com.zeus.peakwidget.PeakWidget$Assets");
            snapshot=snapshotClass.getDeclaredConstructor();
            snapshot.setAccessible(true);
            assets=assetsClass.getDeclaredConstructor(Context.class,snapshotClass,boolean.class);
            assets.setAccessible(true);
            render=Class.forName("com.zeus.peakwidget.PeakWidget").getDeclaredMethod("atSize",
                    Context.class,snapshotClass,float.class,float.class,int.class,assetsClass);
            render.setAccessible(true);
            if (host) exerciseHost(AppWidgetManager.getInstance(app),
                    new ComponentName(app,app.getPackageName()+(compact?".PeakCompactWidget":".PeakVerticalWidget")));
            else runOnMainSync(()->{try{if(compact) compactFixtures(); else fixtures();}catch(Throwable e){failure=e;}});
            if (failure!=null) throw new RuntimeException(failure);
            result.putString("stream","PASS: "+checks+(host?" bound widget host checks":compact?" compact RemoteViews checks":" vertical RemoteViews checks")+"\n");
            finish(Activity.RESULT_OK,result);
        } catch (Throwable e) {
            result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}
