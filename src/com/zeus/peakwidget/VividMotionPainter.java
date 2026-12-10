package com.zeus.peakwidget;

import android.graphics.*;
import java.util.HashMap;

/** Native port of docs/reference/vivid-motion-renderer.js. No device commands. */
final class VividMotionPainter {
    static final int[] ACCENTS={0xff76a5ff,0xff4ee1b8,0xffce87f6,0xffef9952,0xff51d3e7,0xff6bdbef,0xfff5a085,0xffbdb0da,0xffb09df9,0xffd281c1};
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix=new Matrix();
    private final Path path=new Path();
    private final RectF rect=new RectF();
    private final HashMap<Integer,Shader> radial=new HashMap<>(), bands=new HashMap<>();
    private final BlurMaskFilter[] blur=new BlurMaskFilter[14];
    private final float[] hsv=new float[]{0,.86f,.5f};
    private final int[] rainbow=new int[9], smokePixels;
    private final int renderWidth,smokeWidth,smokeHeight;
    private final float[] rainbowStops=new float[]{0,.125f,.25f,.375f,.5f,.625f,.75f,.875f,1};
    private final int[][] aurora={{41,248,182},{43,190,231},{162,90,250}}, prism={{72,228,247},{205,94,250},{245,131,184},{245,194,99}}, sunset={{245,92,89},{235,138,53},{170,68,146},{100,62,182}}, orbit={{83,207,249},{192,119,247},{250,128,191},{119,239,210}}, bloom={{140,60,184},{192,68,138},{77,72,184},{141,56,136}};
    private Bitmap image, smoke;
    private int[] smokeFirst,smokeSecond;
    private Canvas c, rasterCanvas;
    private int imageHeight;
    private boolean hardware;
    private final RenderNode sceneNode=new RenderNode("Puffco motion");
    private final RenderNode[] softNodes=new RenderNode[12];
    private final RenderEffect[] effects=new RenderEffect[14];
    private int softIndex,gpuHeight,gpuPreset=-1;
    private double gpuTime=Double.NaN;
    private float gpuAmount;
    private boolean gpuLight,lastHardware;
    private long gpuRevision=-1,lastRecording;
    private Runnable invalidator=()->{};
    private SmokeTexture smokeSource;
    private boolean paused;
    long hardwareDraws,gpuRecordings,softwareLiveDraws;
    private int height;
    private float alpha=1;
    long drawnFrames;
    private Shader shade, vertical, ocean;
    private int cachedPreset=-1;private double cachedTime=Double.NaN;private float cachedAmount;private boolean cachedLight;
    private long lastLiveRender,liveInterval=33;
    VividMotionPainter(){this(false);}
    VividMotionPainter(boolean thumbnail){renderWidth=thumbnail?160:320;smokeWidth=thumbnail?48:96;smokeHeight=thumbnail?88:176;smokePixels=new int[smokeWidth*smokeHeight];}
    private static int rgb(int r,int g,int b){return Color.rgb(r,g,b);}
    private static int rgb(int[] color){return rgb(color[0],color[1],color[2]);}
    private int opacity(double a){return Math.max(0,Math.min(255,(int)Math.round(a*alpha*255)));}
    private void fill(Shader shader,double a){paint.setShader(shader);paint.setAlpha(opacity(a));paint.setStyle(Paint.Style.FILL);c.drawRect(0,0,320,height,paint);paint.setShader(null);}
    private BlurMaskFilter blur(int radius){if(blur[radius]==null)blur[radius]=new BlurMaskFilter(radius,BlurMaskFilter.Blur.NORMAL);return blur[radius];}
    private Shader radial(int color){Shader s=radial.get(color);if(s==null){s=new RadialGradient(0,0,1,new int[]{color,(color&0xffffff)|0x8c000000,color&0xffffff},new float[]{0,.42f,1},Shader.TileMode.CLAMP);radial.put(color,s);}return s;}
    private void glow(double x,double y,double radius,int color,double a){Shader s=radial(color);float r=(float)(radius*Math.max(320,height));matrix.reset();matrix.setScale(r,r);matrix.postTranslate((float)(x*320),(float)(y*height));s.setLocalMatrix(matrix);fill(s,a);}
    private void stroke(int color,double a,float width,int soft){paint.setShader(null);paint.setColor(color);paint.setAlpha(opacity(a));paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(width);paint.setStrokeCap(Paint.Cap.BUTT);if(hardware&&soft>0){path.computeBounds(rect,true);float pad=width/2;rect.inset(-pad,-pad);softShape(soft,false);}else{paint.setMaskFilter(soft>0?blur(soft):null);c.drawPath(path,paint);}paint.setMaskFilter(null);paint.setStyle(Paint.Style.FILL);}
    private void softShape(int radius,boolean rectangle){
        float sigma=radius*.57735f+.5f,pad=sigma*3+2;
        int left=(int)Math.floor((rect.left-pad)/32)*32,top=(int)Math.floor((rect.top-pad)/32)*32;
        int right=(int)Math.ceil((rect.right+pad)/32)*32,bottom=(int)Math.ceil((rect.bottom+pad)/32)*32;
        int slot=softIndex++;RenderNode node=softNodes[slot];
        if(node==null){node=new RenderNode("Motion blur "+slot);node.setClipToBounds(false);softNodes[slot]=node;}
        if(effects[radius]==null)effects[radius]=RenderEffect.createBlurEffect(sigma,sigma,Shader.TileMode.DECAL);
        node.setRenderEffect(effects[radius]);node.setPosition(left,top,right,bottom);
        Canvas layer=node.beginRecording(right-left,bottom-top);layer.translate(-left,-top);
        paint.setMaskFilter(null);if(rectangle)layer.drawRect(rect,paint);else layer.drawPath(path,paint);
        node.endRecording();c.drawRenderNode(node);
    }
    private void geometry(int h){if(height==h&&shade!=null)return;height=h;
        shade=new RadialGradient(160,h*.42f,h*.72f,new int[]{0x0003040a,0x0003040a,0x4703040a},new float[]{0,Math.min(.99f,48/(h*.72f)),1},Shader.TileMode.CLAMP);
        vertical=new LinearGradient(0,0,0,h,new int[]{0x2608090e,0x0508090e,0x2608090e,0x6608090e},new float[]{0,.22f,.54f,1},Shader.TileMode.CLAMP);
        ocean=new LinearGradient(0,0,320,h,new int[]{0xff102e53,0xff083c4c,0xff101e38},new float[]{0,.5f,1},Shader.TileMode.CLAMP);
    }
    private void scene(Canvas surface,int preset,double t,float amount,boolean light,boolean gpu){
        c=surface;hardware=gpu;softIndex=0;c.drawColor(0xff0d0e14,PorterDuff.Mode.SRC);alpha=.18f+.82f*amount;paint.setPathEffect(null);paint.setMaskFilter(null);
        switch(preset){case 0:rainbow(t);break;case 1:aurora(t);break;case 2:prism(t);break;case 3:ember(t);break;case 4:ocean(t);break;case 5:circuit(t);break;case 6:sunset(t);break;case 7:mist(t);break;case 8:orbit(t);break;case 9:bloom(t);break;}
        alpha=1;fill(shade,1);fill(vertical,1);
        if(light){paint.setShader(null);paint.setColor(0xdff4f3ef);c.drawRect(0,0,320,height,paint);}
        hardware=false;
    }
    void draw(Canvas target,int width,int realHeight,int preset,double t,float amount,boolean light){
        if(width<=0||realHeight<=0||preset<0||preset>=10)return;
        drawnFrames++;int h=Math.max(1,Math.round(realHeight/(float)width*320));
        if(image!=null&&imageHeight==h&&cachedPreset==preset&&cachedTime==t&&cachedAmount==amount&&cachedLight==light){blit(target,width,realHeight);return;}
        geometry(h);
        if(image==null||imageHeight!=h){if(image!=null)image.recycle();imageHeight=h;image=Bitmap.createBitmap(renderWidth,Math.max(1,Math.round(h*renderWidth/320f)),Bitmap.Config.ARGB_8888);rasterCanvas=new Canvas(image);rasterCanvas.scale(renderWidth/320f,renderWidth/320f);}
        scene(rasterCanvas,preset,t,amount,light,false);
        cachedPreset=preset;cachedTime=t;cachedAmount=amount;cachedLight=light;blit(target,width,realHeight);
    }
    private void blit(Canvas target,int width,int height){paint.setShader(null);paint.setAlpha(255);paint.setColor(Color.WHITE);paint.setMaskFilter(null);paint.setStyle(Paint.Style.FILL);rect.set(0,0,width,height);target.drawBitmap(image,null,rect,paint);}
    void setInvalidator(Runnable invalidate){invalidator=invalidate;}
    void resume(){paused=false;}
    void suspend(){paused=true;if(smokeSource!=null)smokeSource.suspend();}
    void drawLive(Canvas target,int width,int realHeight,int preset,double t,float amount,boolean light){drawLive(target,width,realHeight,preset,t,amount,light,1);}
    void drawLive(Canvas target,int width,int realHeight,int preset,double t,float amount,boolean light,int visibleHosts){
        if(width<=0||realHeight<=0||preset<0||preset>=10)return;
        long now=android.os.SystemClock.uptimeMillis();int h=Math.max(1,Math.round(realHeight/(float)width*320));lastHardware=target.isHardwareAccelerated();
        if(lastHardware){
            hardwareDraws++;drawnFrames++;geometry(h);
            if(preset==3||preset==7){if(smokeSource==null)smokeSource=new SmokeTexture(smokeWidth,smokeHeight);liveSmoke=paused?smokeSource.current(preset==3):smokeSource.frame(t,preset==3,invalidator);}else suspend();
            long revision=smokeSource==null?0:smokeSource.revision;
            if(!sceneNode.hasDisplayList()||gpuHeight!=h||gpuPreset!=preset||gpuAmount!=amount||gpuLight!=light||gpuRevision!=revision||(gpuTime!=t&&now-lastRecording>=16)){
                sceneNode.setPosition(0,0,320,h);Canvas node=sceneNode.beginRecording(320,h);scene(node,preset,t,amount,light,true);sceneNode.endRecording();
                gpuHeight=h;gpuPreset=preset;gpuTime=t;gpuAmount=amount;gpuLight=light;gpuRevision=revision;lastRecording=now;gpuRecordings++;
            }
            int saved=target.save();target.scale(width/320f,realHeight/(float)h);target.drawRenderNode(sceneNode);target.restoreToCount(saved);return;
        }
        softwareLiveDraws++;
        if(image!=null&&imageHeight==h&&cachedPreset==preset&&cachedAmount==amount&&cachedLight==light&&now-lastLiveRender<liveInterval){blit(target,width,realHeight);return;}
        draw(target,width,realHeight,preset,t,amount,light);liveInterval=Math.max(33,android.os.SystemClock.uptimeMillis()-now);lastLiveRender=now;
    }
    private Bitmap liveSmoke;
    long framePeriodNanos(){return lastHardware?FrameCadence.SIXTY_HZ:liveInterval*1_000_000L;}
    long nextFrameDelay(){return Math.max(1,framePeriodNanos()/1_000_000L);}
    double sceneTime(){return lastHardware?gpuTime:cachedTime;}
    private void rainbow(double t){
        // HSL(86%,25%) converted to HSV: S=.924731..., V=.465.
        hsv[1]=.9247312f;hsv[2]=.465f;
        for(int i=0;i<9;i++){hsv[0]=(float)((t*11+i*48)%360);rainbow[i]=Color.HSVToColor(hsv);}
        fill(new LinearGradient((float)(-128+Math.sin(t*.24)*112),height*.05f,480,height*.9f,rainbow,rainbowStops,Shader.TileMode.CLAMP),1);
        glow(.5+Math.sin(t*.26)*.38,.29+Math.cos(t*.19)*.17,.43,rgb(120,140,255),.43);glow(.2+Math.cos(t*.18)*.18,.72,.42,rgb(255,100,179),.32);
    }
    private void aurora(double t){
        glow(.18,.25,.6,rgb(0,111,109),.52);glow(.8,.74,.6,rgb(91,38,173),.54);
        for(int k=0;k<3;k++){path.reset();for(int n=-2;n<=24;n++){float y=n/22f*height,x=(float)(320*(.2+k*.28+Math.sin(n*.29-t*.43+k*.7)*.16+Math.sin(n*.13+t*.3)*.08));if(n==-2)path.moveTo(x,y);else path.lineTo(x,y);}stroke(rgb(aurora[k]),.38,(float)(320*(.12+k*.02)),13);}
    }
    private void prism(double t){
        glow(.7,.4,.6,rgb(38,70,165),.65);int saved=c.save();c.translate(160,height*.5f);c.rotate((float)((-.45+Math.sin(t*.18)*.13)*180/Math.PI));
        for(int k=-3;k<5;k++){float x=(float)(Math.sin(t*.27)*320*.28+k*320*.28);int color=rgb(prism[(k+4)%4]);Shader s=bands.get(color);if(s==null){s=new LinearGradient(0,0,1,0,new int[]{color&0xffffff,color,(color&0xffffff)},new float[]{0,.45f,1},Shader.TileMode.CLAMP);bands.put(color,s);}matrix.reset();matrix.setScale(320*.27f,1);matrix.postTranslate(x,0);s.setLocalMatrix(matrix);paint.setShader(s);paint.setAlpha(opacity(.42));if(hardware){rect.set(x,-height,x+320*.29f,height);softShape(8,true);}else{paint.setMaskFilter(blur(8));c.drawRect(x,-height,x+320*.29f,height,paint);paint.setMaskFilter(null);}paint.setShader(null);}
        c.restoreToCount(saved);
    }
    private void smoke(double t,boolean warm){
        if(hardware){if(liveSmoke!=null){paint.setShader(null);paint.setAlpha(opacity(1));rect.set(0,0,320,height);c.drawBitmap(liveSmoke,null,rect,paint);}return;}
        if(smoke==null){smoke=Bitmap.createBitmap(smokeWidth,smokeHeight,Bitmap.Config.ARGB_8888);smokeFirst=new int[smokeWidth*smokeHeight*4];smokeSecond=new int[smokeWidth*smokeHeight*4];}SmokeNoise.frame(smokePixels,t,warm,smokeWidth,smokeHeight);SmokeNoise.soften(smokePixels,smokeFirst,smokeSecond,smokeWidth,smokeHeight);smoke.setPixels(smokePixels,0,smokeWidth,0,0,smokeWidth,smokeHeight);paint.setShader(null);paint.setAlpha(opacity(1));rect.set(0,0,320,height);c.drawBitmap(smoke,null,rect,paint);
    }
    private void ember(double t){glow(.5+Math.sin(t*.24)*.2,.86,.65,rgb(213,57,13),.48+Math.sin(t*.6)*.09);smoke(t,true);glow(.26+Math.sin(t*.3)*.15,.6,.36,rgb(244,135,35),.34);}
    private void ocean(double t){
        fill(ocean,1);for(int k=0;k<7;k++){path.reset();for(int i=-1;i<=30;i++){float x=i/29f*320,y=(float)(height*(.06+k*.16)+Math.sin(i*.21+t*.55+k*.7)*height*.064+Math.sin(i*.13-t*.3)*height*.027);if(i==-1)path.moveTo(x,y);else path.lineTo(x,y);}stroke(k%2==1?rgb(54,167,219):rgb(38,223,196),.14,18+(k%3)*8,10);stroke(rgb(109,227,235),.13,1.5f,0);}
    }
    private void circuit(double t){
        glow(.22+Math.sin(t*.24)*.13,.33,.5,rgb(27,121,188),.56);glow(.8,.76+Math.cos(t*.25)*.12,.48,rgb(167,46,169),.5);
        for(int i=0;i<9;i++){float x=320*(i+.5f)/9;path.reset();path.moveTo(x,0);path.lineTo(x,height*.26f);path.lineTo(x+320*.09f,height*.3f);path.lineTo(x+320*.09f,height*.73f);path.lineTo(x-320*.06f,height*.79f);path.lineTo(x-320*.06f,height);stroke(rgb(111,171,207),.11,1,0);}
        paint.setPathEffect(new DashPathEffect(new float[]{40,140},(float)(-t*28%180)));
        for(int k=0;k<4;k++){float x=320*(.08f+k*.28f);path.reset();path.moveTo(x,0);path.lineTo(x,height*.23f);path.lineTo(x+32,height*.29f);path.lineTo(x+32,height*.76f);path.lineTo(x-320*.04f,height*.82f);path.lineTo(x-320*.04f,height);stroke(k%2==1?rgb(243,98,228):rgb(72,223,252),k%2==1?.68:.72,2.2f,0);}paint.setPathEffect(null);
    }
    private void sunset(double t){for(int k=0;k<6;k++){double a=t*.17+k*2.1;glow(.5+Math.cos(a)*.46,.49+Math.sin(a*.79+k)*.4,.47,rgb(sunset[k%4]),.61);}}
    private void mist(double t){glow(.3,.45,.6,rgb(73,60,112),.4);smoke(t,false);glow(.7+Math.sin(t*.18)*.2,.35+Math.cos(t*.12)*.1,.38,rgb(117,99,170),.23);}
    private void orbit(double t){
        glow(.5,.35,.58,rgb(50,37,137),.44);int saved=c.save();c.translate(160,height*.32f);c.scale(1,1.25f);
        for(int k=0;k<4;k++){float r=320*(.25f+k*.055f);double a=t*(.3+k*.035)+k*Math.PI/2;rect.set(-r,-r,r,r);path.reset();path.addArc(rect,(float)(a*180/Math.PI),198);stroke(rgb(orbit[k]),.43,12+k*2,11);stroke(rgb(orbit[k]),.3,2,0);}c.restoreToCount(saved);glow(.5+Math.cos(t*.35)*.38,.44+Math.sin(t*.35)*.24,.33,rgb(178,109,240),.44);
    }
    private void bloom(double t){for(int k=0;k<7;k++){double a=t*.16+k*2.4;glow(.5+Math.sin(a)*.42,.48+Math.cos(a*.83+k)*.39,.24+(.5+.5*Math.sin(t*.5+k))*.18,rgb(bloom[k%4]),.64);}}
}
