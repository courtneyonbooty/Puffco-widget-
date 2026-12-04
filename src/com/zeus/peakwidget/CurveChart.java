package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

class CurveChart extends View {
    boolean thermalLive;boolean showTrace=true;
    Changed changed;
    float cursor;
    HeatCurve curve;
    private float dragDuration;
    boolean editable;
    private final Paint p;
    private int selected;
    int styleOverride;
    private boolean touching;
    SessionTrace trace;

    interface Changed {
        void changed();
    }

    CurveChart(Context context) {
        super(context);
        this.cursor = -1.0f;
        this.styleOverride = -1;
        this.p = new Paint(3);
        this.selected = -1;
        setMinimumHeight(Ui.dp(context, 200.0f));
        setContentDescription("Temperature chart. Numeric keyframe controls are available below.");
    }

    protected float bottom() {
        return getHeight() - Ui.dp(getContext(), 36.0f);
    }

    protected float duration() {
        if (this.curve != null) {
            return this.curve.duration();
        }
        if (this.trace == null || this.trace.copy().isEmpty()) {
            return 60.0f;
        }
        return Math.max(15.0f, this.trace.copy().get(this.trace.copy().size() - 1).t);
    }

    protected float left() {
        return Ui.dp(getContext(), 42.0f);
    }

    protected float maximum() {
        if (this.trace == null) {
            return 310.0f;
        }
        return Math.max(310.0f, Float.isFinite(this.trace.peak()) ? this.trace.peak() + 10.0f : 310.0f);
    }

    protected float minimum() {
        return this.trace == null ? 204.5f : 0.0f;
    }

    protected float right() {
        return getWidth() - Ui.dp(getContext(), 16.0f);
    }

    protected float top() {
        return Ui.dp(getContext(), 20.0f);
    }

    protected float x(float f) {
        return left() + ((f / duration()) * (right() - left()));
    }

    protected float y(float f) {
        return bottom() - (((f - minimum()) / (maximum() - minimum())) * (bottom() - top()));
    }

    @Override protected void onDraw(android.graphics.Canvas canvas){
        super.onDraw(canvas);
        ThemeSpec.Palette palette=Ui.colors(getContext());
        int style=thermalLive?0:styleOverride>=0?styleOverride:ThemeLibrary.style(getContext());
        int accent=Accent.visible(CurveEffects.accent(style,getContext()),Ui.light(getContext()));
        float stroke=Ui.dp(getContext(),1);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(stroke);p.setPathEffect(null);p.setShader(null);
        p.setColor(palette.line);
        for(int i=0;i<=4;i++){float xx=left()+(right()-left())*i/4f, yy=top()+(bottom()-top())*i/4f;canvas.drawLine(xx,top(),xx,bottom(),p);canvas.drawLine(left(),yy,right(),yy,p);}
        p.setStyle(Paint.Style.FILL);p.setTextSize(Ui.dp(getContext(),10));p.setColor(palette.secondary);
        boolean fahrenheit=Store.fahrenheit(getContext());
        for(int i=0;i<=4;i++){float t=duration()*i/4f;p.setTextAlign(Paint.Align.CENTER);canvas.drawText(Math.round(t)+"s",x(t),getHeight()-Ui.dp(getContext(),12),p);}
        for(int i=0;i<=2;i++){float value=minimum()+(maximum()-minimum())*i/2f;p.setTextAlign(Paint.Align.RIGHT);canvas.drawText(String.valueOf(Math.round(fahrenheit?value*1.8f+32:value)),left()-Ui.dp(getContext(),6),y(value)+Ui.dp(getContext(),3),p);}
        p.setTextAlign(Paint.Align.LEFT);canvas.drawText(fahrenheit?"°F":"°C",Ui.dp(getContext(),3),Ui.dp(getContext(),12),p);
        boolean animate=style>0&&style<10&&!Store.prefs(getContext()).getBoolean("reduced_motion",false)&&isShown()&&hasWindowFocus()&&getGlobalVisibleRect(new android.graphics.Rect());
        float phase=animate?(android.os.SystemClock.elapsedRealtime()%12000)/12000f:0;
        int saved=canvas.save();canvas.clipRect(left(),top(),right(),bottom());
        CurveEffects.backdrop(canvas,getContext(),style,new android.graphics.RectF(left(),top(),right(),bottom()),phase);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Ui.dp(getContext(),2));p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(accent);
        if(style==3||style==6||style==11)p.setShader(new android.graphics.LinearGradient(left(),top(),right(),bottom(),new int[]{accent,Ui.light(getContext())?0xffb63d31:0xffffa45e},null,android.graphics.Shader.TileMode.CLAMP));
        if(thermalLive){p.setColor(palette.secondary);p.setAlpha(110);p.setPathEffect(new android.graphics.DashPathEffect(new float[]{Ui.dp(getContext(),5),Ui.dp(getContext(),4)},0));}if(curve!=null){try{curve.validateGeometry();android.graphics.Path line=new android.graphics.Path();line.moveTo(x(curve.time[0]),y(curve.temp[0]));for(int i=1;i<curve.time.length;i++){if("Hold".equals(curve.mode))line.lineTo(x(curve.time[i]),y(curve.temp[i-1]));line.lineTo(x(curve.time[i]),y(curve.temp[i]));}canvas.drawPath(line,p);p.setShader(null);p.setStyle(Paint.Style.FILL);for(int i=0;i<curve.time.length;i++){if(style>0)CurveEffects.node(canvas,getContext(),style,x(curve.time[i]),y(curve.temp[i]),Ui.dp(getContext(),editable?6:4),phase,false);else canvas.drawCircle(x(curve.time[i]),y(curve.temp[i]),Ui.dp(getContext(),editable?5:3),p);}}catch(IllegalArgumentException ignored){}}
        p.setPathEffect(null);p.setAlpha(255);if(trace!=null&&showTrace){java.util.ArrayList<SessionTrace.Point> samples=trace.copy();for(int channel=0;channel<2;channel++){p.setStyle(Paint.Style.STROKE);p.setShader(null);p.setColor(channel==0?accent:palette.ink);p.setPathEffect(channel==1?new android.graphics.DashPathEffect(new float[]{Ui.dp(getContext(),5),Ui.dp(getContext(),4)},0):null);SessionTrace.Point previous=null;for(SessionTrace.Point point:samples){float value=channel==0?point.target:point.measured;float before=previous==null?Float.NaN:channel==0?previous.target:previous.measured;if(previous!=null&&point.t-previous.t<=3&&Float.isFinite(before)&&Float.isFinite(value)){if(thermalLive){p.setColor(channel==1?ThermalPalette.color((before+value)/2):palette.secondary);p.setPathEffect(channel==0?new android.graphics.DashPathEffect(new float[]{5,4},0):null);}canvas.drawLine(x(previous.t),y(before),x(point.t),y(value),p);}previous=point;}}}
        p.setShader(null);p.setPathEffect(null);p.setColor(palette.ink);p.setStrokeWidth(stroke);if(cursor>=0&&cursor<=duration())canvas.drawLine(x(cursor),top(),x(cursor),bottom(),p);
        canvas.restoreToCount(saved);p.setStyle(Paint.Style.FILL);p.setAlpha(255);if(animate)postInvalidateDelayed(50);

    }

    @Override
    public boolean onTouchEvent(MotionEvent motionEvent) {
        if (!this.editable || this.curve == null) {
            return super.onTouchEvent(motionEvent);
        }
        if (motionEvent.getAction() == 0) {
            this.dragDuration = duration();
            this.selected = -1;
            float fDp = Ui.dp(getContext(), 28.0f);
            for (int i = 0; i < this.curve.time.length; i++) {
                float fHypot = (float) Math.hypot(x(this.curve.time[i]) - motionEvent.getX(), y(this.curve.temp[i]) - motionEvent.getY());
                if (fHypot < fDp) {
                    this.selected = i;
                    fDp = fHypot;
                }
            }
            this.touching = this.selected >= 0;
            if (this.touching) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            return true;
        }
        if (motionEvent.getAction() == 2 && this.touching) {
            float fMax = Math.max(0.0f, Math.min(120.0f, ((motionEvent.getX() - left()) / (right() - left())) * this.dragDuration));
            float fBottom = (((bottom() - motionEvent.getY()) / (bottom() - top())) * 105.5f) + 204.5f;
            if (Store.prefs(getContext()).getBoolean("curve_snap", false)) {
                fMax = Math.round(fMax / 5.0f) * 5;
                fBottom = ((Math.round(((fBottom * 1.8f) + 32.0f) / 5.0f) * 5) - 32) / 1.8f;
            }
            if (this.selected > 0) {
                this.curve.time[this.selected] = Math.max(this.selected == this.curve.time.length - 1 ? Math.max(15.0f, this.curve.time[this.selected - 1] + 0.1f) : this.curve.time[this.selected - 1] + 0.1f, Math.min(this.selected != this.curve.time.length - 1 ? this.curve.time[this.selected + 1] - 0.1f : 120.0f, fMax));
            }
            this.curve.temp[this.selected] = Math.max(204.5f, Math.min(310.0f, fBottom));
            invalidate();
            return true;
        }
        if (motionEvent.getAction() != 1 && motionEvent.getAction() != 3) {
            return true;
        }
        if (motionEvent.getAction() == 1 && this.selected < 0 && motionEvent.getX() > left() && motionEvent.getX() < right() && motionEvent.getY() > top() && motionEvent.getY() < bottom() && this.curve.time.length < 10) {
            float x = ((motionEvent.getX() - left()) / (right() - left())) * duration();
            float fBottom2 = (((bottom() - motionEvent.getY()) / (bottom() - top())) * 105.5f) + 204.5f;
            boolean z = false;
            for (float f : this.curve.time) {
                if (Math.abs(f - x) < 0.2f) {
                    z = true;
                }
            }
            if (!z) {
                int length = this.curve.time.length + 1;
                float[] fArr = new float[length];
                float[] fArr2 = new float[length];
                int i2 = 0;
                while (i2 < this.curve.time.length && this.curve.time[i2] < x) {
                    i2++;
                }
                int i3 = 0;
                for (int i4 = 0; i4 < length; i4++) {
                    if (i4 == i2) {
                        fArr[i4] = x;
                        fArr2[i4] = Math.max(204.5f, Math.min(310.0f, fBottom2));
                    } else {
                        fArr[i4] = this.curve.time[i3];
                        fArr2[i4] = this.curve.temp[i3];
                        i3++;
                    }
                }
                this.curve.time = fArr;
                this.curve.temp = fArr2;
                this.selected = i2;
            }
        }
        this.touching = false;
        getParent().requestDisallowInterceptTouchEvent(false);
        if (this.changed != null) {
            this.changed.changed();
        }
        performClick();
        return true;
    }

    @Override
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (z) {
            invalidate();
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }
}
