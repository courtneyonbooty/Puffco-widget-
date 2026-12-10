package com.zeus.peakwidget.tests;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Real theme-picker measurement at phone widths and larger font sizes. No BLE. */
public final class GalleryAlignmentInstrument extends VividMotionInstrument {
    Dialog picker;HandlerThread copies;Handler copyHandler;
    ArrayList<View> all(View root){ArrayList<View> out=new ArrayList<>();out.add(root);if(root instanceof ViewGroup)for(int i=0;i<((ViewGroup)root).getChildCount();i++)out.addAll(all(((ViewGroup)root).getChildAt(i)));return out;}
    View text(View root,String label){for(View view:all(root))if(view instanceof TextView&&((TextView)view).getText().toString().equals(label))return view;return null;}
    View slot(View card,String role){for(int i=0;i<((ViewGroup)card).getChildCount();i++){View child=((ViewGroup)card).getChildAt(i);if(role.equals(child.getTag()))return child;}return null;}
    int verify(View root,int expected)throws Exception{
        int cards=0,rows=0;
        for(View view:all(root))if("gallery-row".equals(view.getTag())){
            rows++;ViewGroup row=(ViewGroup)view;int height=-1,top=-1,titleTop=-1,detailTop=-1;
            for(int i=0;i<row.getChildCount();i++){
                View card=row.getChildAt(i);if(!"gallery-card".equals(card.getTag()))continue;cards++;
                if(height<0){height=card.getHeight();top=card.getTop();}else{ok(card.getHeight()==height,"Equal tile bottoms in row "+rows);ok(card.getTop()==top,"Equal tile tops in row "+rows);}
                ok(card.getHeight()>0&&card.getWidth()>0,"Card is measured");ok(card.getLeft()>=0&&card.getRight()<=row.getWidth(),"Card stays inside its column");
                View title=slot(card,"gallery-title"),detail=slot(card,"gallery-detail");
                ok(title!=null,"Card has an aligned title slot");if(title instanceof TextView){float density=root.getResources().getDisplayMetrics().density,scale=root.getResources().getConfiguration().fontScale;ok(Math.abs(((TextView)title).getTextSize()/density-(title instanceof Button?13:12)*scale)<.5f,"Actual text size follows the tested font scale");}if(titleTop<0)titleTop=title.getTop();else ok(title.getTop()==titleTop,"Titles share the same vertical alignment");
                if(detail!=null){if(detailTop<0)detailTop=detail.getTop();else ok(detail.getTop()==detailTop,"Descriptions start at the same height");}
                for(View label:all(card))if(label instanceof TextView){TextView tv=(TextView)label;android.text.Layout layout=tv.getLayout();if(layout!=null&&layout.getLineCount()>0){ok(layout.getHeight()<=tv.getHeight()-tv.getCompoundPaddingTop()-tv.getCompoundPaddingBottom()+2,"Theme text fits its tile: "+tv.getText());for(int line=0;line<layout.getLineCount();line++)ok(layout.getEllipsisCount(line)==0,"Theme name/description is not truncated");}}
            }
        }
        ok(cards==expected,"Exact card count "+cards+", expected "+expected);return rows;
    }
    void capture(String name)throws Exception{
        CountDownLatch frame=new CountDownLatch(1);ui(()->{View root=picker.getWindow().getDecorView();root.getViewTreeObserver().registerFrameCommitCallback(frame::countDown);root.invalidate();});ok(frame.await(6,TimeUnit.SECONDS),"Gallery frame committed");
        View root=picker.getWindow().getDecorView();Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);CountDownLatch copy=new CountDownLatch(1);int[] result={-1};ui(()->PixelCopy.request(picker.getWindow(),b,r->{result[0]=r;copy.countDown();},copyHandler));ok(copy.await(6,TimeUnit.SECONDS)&&result[0]==PixelCopy.SUCCESS,"Actual gallery window captured");File dir=new File(getTargetContext().getFilesDir(),"redesign-qa");dir.mkdirs();try(FileOutputStream out=new FileOutputStream(new File(dir,"gallery-0161-"+name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}b.recycle();
    }
    void open(int width,float font)throws Exception{
        final float scale=font;ui(()->{Configuration config=new Configuration(current.getResources().getConfiguration());config.fontScale=scale;current.getResources().updateConfiguration(config,current.getResources().getDisplayMetrics());try{picker=(Dialog)invoke(type("AppearanceGallery"),"show",new Class[]{Activity.class,boolean.class,Runnable.class},current,false,(Runnable)()->{});picker.getWindow().setLayout(Math.round(width*current.getResources().getDisplayMetrics().density),Math.round(680*current.getResources().getDisplayMetrics().density));}catch(Exception e){throw new RuntimeException(e);}});delay(500);ensureFocused(picker.getWindow().getDecorView());waitForIdleSync();ui(()->{Button close=namedButton(picker.getWindow().getDecorView(),"×");ok(close!=null&&close.getHeight()/current.getResources().getDisplayMetrics().density>=48,"Close control keeps a complete tap target");ok(close.getLayout()!=null&&close.getLayout().getHeight()<=close.getHeight()-close.getCompoundPaddingTop()-close.getCompoundPaddingBottom()+2,"Close icon is not cropped by larger text");});
    }
    void close(){ui(picker::dismiss);picker=null;}
    @Override public void onStart(){Bundle result=new Bundle();try{
        prefs=getTargetContext().getSharedPreferences("peak_widget_private",0);prefs.edit().putBoolean("intro_seen",true).putBoolean("auto_updates",false).putBoolean("auto_reconnect",false).putBoolean("motion_enabled",false).putBoolean("reduced_motion",true).putBoolean("smoke_enabled",false).putString("theme_preset","Terracotta").commit();
        copies=new HandlerThread("Gallery captures");copies.start();copyHandler=new Handler(copies.getLooper());current=app("MainActivity","home");delay(600);ensureFocused(current.getWindow().getDecorView());
        for(float font:new float[]{1f,1.3f,1.6f})for(int width:new int[]{320,360}){
            open(width,font);View root=picker.getWindow().getDecorView();final int[] rows={0};ui(()->{try{rows[0]=verify(root,38);}catch(Exception e){throw new RuntimeException(e);}});status("GALLERY width="+width+" font="+font+" rows="+rows[0]);
            if(width==360){ScrollView list=scroll(root);ui(()->{View light=text(root,"Light themes");list.scrollTo(0,Math.max(0,light.getTop()-8));});capture("light-"+font);}
            if(width==360&&font==1f){
                ui(()->{View card=null;for(View view:all(root))if("gallery-card".equals(view.getTag())&&view.getContentDescription()!=null&&view.getContentDescription().toString().startsWith("Frosted Peach,")){card=view;break;}ok(card!=null,"Long-name light theme is selectable");card.performClick();});delay(300);ui(()->{try{verify(root,38);ok(prefs.getString("theme_preset","").equals("Frosted Peach"),"Selecting a tile preserves its exact theme identity");namedButton(root,"Animated (10)").performClick();}catch(Exception e){throw new RuntimeException(e);}});delay(300);ui(()->{try{verify(root,10);}catch(Exception e){throw new RuntimeException(e);}});ScrollView list=scroll(root);ui(()->list.scrollTo(0,list.getChildAt(0).getHeight()));capture("animated");
                ui(()->namedButton(root,"Curve").performClick());delay(300);ui(()->{try{verify(root,12);}catch(Exception e){throw new RuntimeException(e);}});capture("curves");
            }
            close();
        }
        ui(()->{Configuration config=new Configuration(current.getResources().getConfiguration());config.fontScale=1;current.getResources().updateConfiguration(config,current.getResources().getDisplayMetrics());current.finish();});exportCaptures();result.putString("stream","PASS: "+checks+" native gallery row, title, description, clipping, selection and width/font checks\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){try{if(picker!=null)close();exportCaptures();}catch(Exception ignored){}result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}finally{if(copies!=null)copies.quitSafely();}}
}
