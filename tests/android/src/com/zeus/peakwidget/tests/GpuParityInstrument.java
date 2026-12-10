package com.zeus.peakwidget.tests;

import android.app.Activity;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.media.Image;
import android.media.ImageReader;
import android.os.*;
import java.io.*;
import org.json.*;

/** Fixed-phase software reference versus an actual hardware-rendered surface. */
public final class GpuParityInstrument extends VividMotionInstrument {
    @Override public void onStart(){Bundle result=new Bundle();try{
        final JSONArray stats=new JSONArray();
        for(int index=0;index<10;index++){
            final int preset=index;final Object[] painter={null};ui(()->{try{painter[0]=create("VividMotionPainter");}catch(Exception e){throw new RuntimeException(e);}});
            if(index==3||index==7){
                // The live path is deliberately asynchronous even at a frozen phase.
                for(int attempt=0;attempt<200;attempt++){
                    final boolean[] ready={false};ui(()->{try{RenderNode prime=new RenderNode("prime");prime.setPosition(0,0,320,650);Canvas c=prime.beginRecording();invoke(painter[0],"drawLive",new Class[]{Canvas.class,int.class,int.class,int.class,double.class,float.class,boolean.class},c,320,650,preset,4d,1f,false);prime.endRecording();Object source=get(painter[0],"smokeSource");ready[0]=(Long)get(source,"revision")>0;prime.discardDisplayList();}catch(Exception e){throw new RuntimeException(e);}});if(ready[0])break;delay(50);
                }
                Object source=get(painter[0],"smokeSource");status("PARITY_SMOKE "+preset+" jobs="+get(source,"completedJobs")+" revision="+get(source,"revision")+" active="+get(source,"active")+" running="+get(source,"running"));ok((Long)get(source,"revision")>0,"Smoke texture is present before GPU comparison "+preset);
            }
            ui(()->{try{
                ImageReader reader=ImageReader.newInstance(320,650,PixelFormat.RGBA_8888,2,HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE|HardwareBuffer.USAGE_GPU_COLOR_OUTPUT);HardwareRenderer renderer=new HardwareRenderer();RenderNode root=new RenderNode("parity surface");root.setPosition(0,0,320,650);renderer.setSurface(reader.getSurface());renderer.setContentRoot(root);
                Canvas c=root.beginRecording();invoke(painter[0],"drawLive",new Class[]{Canvas.class,int.class,int.class,int.class,double.class,float.class,boolean.class},c,320,650,preset,4d,1f,false);root.endRecording();renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw();
                Image image=reader.acquireNextImage();ok(image!=null,"GPU surface presented theme "+preset);HardwareBuffer buffer=image.getHardwareBuffer();Bitmap hw=Bitmap.wrapHardwareBuffer(buffer,ColorSpace.get(ColorSpace.Named.SRGB));Bitmap gpu=hw.copy(Bitmap.Config.ARGB_8888,false);hw.recycle();buffer.close();image.close();renderer.destroy();reader.close();root.discardDisplayList();
                Bitmap cpu=Bitmap.createBitmap(320,650,Bitmap.Config.ARGB_8888);Object reference=create("VividMotionPainter");invoke(reference,"draw",new Class[]{Canvas.class,int.class,int.class,int.class,double.class,float.class,boolean.class},new Canvas(cpu),320,650,preset,4d,1f,false);
                int[] a=new int[320*650],b=new int[a.length];gpu.getPixels(a,0,320,0,0,320,650);cpu.getPixels(b,0,320,0,0,320,650);long difference=0;for(int j=0;j<a.length;j++)for(int shift:new int[]{0,8,16})difference+=Math.abs(((a[j]>>shift)&255)-((b[j]>>shift)&255));double mean=difference/(a.length*3d);ok(mean<4,"GPU preserves theme colours and geometry "+preset+"; mean RGB error="+mean);JSONObject metric=new JSONObject();metric.put("preset",preset);metric.put("meanRgbError",mean);stats.put(metric);status("PARITY "+metric);
                File folder=new File(getTargetContext().getFilesDir(),"redesign-qa");folder.mkdirs();try(FileOutputStream out=new FileOutputStream(new File(folder,"gpu-fixed-"+preset+".png"))){gpu.compress(Bitmap.CompressFormat.PNG,100,out);}try(FileOutputStream out=new FileOutputStream(new File(folder,"cpu-fixed-"+preset+".png"))){cpu.compress(Bitmap.CompressFormat.PNG,100,out);}gpu.recycle();cpu.recycle();invoke(painter[0],"suspend",new Class[]{});
            }catch(Exception e){throw new RuntimeException(e);}});
        }
        File report=new File(getTargetContext().getFilesDir(),"redesign-qa/gpu-parity.json");try(FileOutputStream out=new FileOutputStream(report)){out.write(stats.toString(2).getBytes("UTF-8"));}exportCaptures();result.putString("stream","PASS: "+checks+" GPU surface and fixed-phase reference comparisons across all ten themes\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){try{exportCaptures();}catch(Exception ignored){}result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}}
}
