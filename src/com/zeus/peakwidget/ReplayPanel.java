package com.zeus.peakwidget;

import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.*;

/** A local history reader. No service requests, command dispatch, or active-session writes. */
final class ReplayPanel {
    private final InsightsActivity a;
    private SessionLedger.Entry entry,other;
    private ReplayStore.Trace trace,comparison;
    private TextView first,second,clock;
    private Button play;
    private Plot plot;
    private int time,duration;
    private long start;
    private boolean playing;
    private final Runnable advance=new Runnable(){
        public void run(){
            if(!playing||plot==null||!plot.isAttachedToWindow()){pause();return;}
            seek((int)Math.min(duration,SystemClock.elapsedRealtime()-start));
            if(time>=duration)pause();else plot.postDelayed(this,AppVisuals.reduced(a)?500:100);
        }
    };
    ReplayPanel(InsightsActivity activity){a=activity;}
    void open(SessionLedger.Entry e){
        entry=e;other=null;comparison=null;trace=ReplayStore.load(a,e.id);
        time=trace==null?0:Math.min(30000,trace.duration()/3);
        a.go("replay");
    }
    void pause(){
        playing=false;
        if(plot!=null)plot.removeCallbacks(advance);
        if(play!=null){play.setText(time>=duration?"↻":"▶");play.setContentDescription(time>=duration?"Replay from beginning":"Play replay");}
    }
    private String title(SessionLedger.Entry e){return e.label().isEmpty()?"Session":e.label();}
    private String temp(float v){
        return Store.measuredTemp(v,Store.fahrenheit(a));
    }
    private String elapsed(int ms){return Protocol.clock(ms/1000f);}
    private String heat(ReplayStore.Trace rec){return rec.heat<0?"—":String.format(Locale.UK,"%.1f s",rec.heat/1000f);}
    private String battery(ReplayStore.Trace rec){
        return rec.startBattery<0||rec.endBattery<0?"—":rec.startBattery+"% → "+rec.endBattery+"%";
    }
    private void compareRow(String label,String one,String two){
        LinearLayout row=a.row();a.grow(row,a.single(label,13,a.p.secondary,false));
        for(String s:new String[]{one,two}){TextView value=a.single(s,13,a.p.ink,true);value.setGravity(Gravity.END);a.grow(row,value);}
        a.add(row,0,42);a.line(0);
    }
    void draw(){
        pause();
        a.head("Session replay");
        a.add(a.single(title(entry),18,a.p.ink,true),11,27);
        a.add(a.single(a.when(entry.started)+" · "+entry.device,14,a.p.secondary,false),1,23);
        if(trace==null||!trace.valid()){
            a.note(entry.ended==0?"Replay becomes available after the session ends.":"Only a summary was saved. No temperature trace is available for this session.",22);
            a.labelValue("Observed time",elapsed((int)Math.min(3600000,entry.observedMs)),52,null);a.line(0);
            a.labelValue("Peak temperature",temp(entry.peak),52,null);a.note(entry.outcome,8);
            a.action("Back to history",true,"back",20);return;
        }
        duration=Math.max(trace.duration(),comparison==null?0:comparison.duration());
        LinearLayout legend=a.row();
        first=a.single("",13,a.p.ink,true);second=a.single("",13,a.p.ink,true);second.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        a.grow(legend,first);a.grow(legend,second);a.add(legend,8,33);
        plot=new Plot();plot.setTag("replay:plot");int chartHeight=a.getResources().getConfiguration().screenHeightDp<800?(other==null?165:150):181;
        a.add(plot,0,chartHeight);
        LinearLayout actions=a.row();
        play=a.button("▶",true,"replay:play");play.setTextSize(17);
        actions.addView(play,a.lp(50,50));
        clock=a.txt("",14,a.p.ink,true);a.inset(clock,9,0,5,0);a.grow(actions,clock);
        Button compare=a.button(other==null?"⇄  Compare":"End comparison",false,"replay:compare");
        compare.setTextSize(13);compare.setMaxWidth(a.dp(122));actions.addView(compare,a.lp(-2,50));
        a.add(actions,8,53);seek(time);pause();
        if(other==null){
            a.section("Session details",14);
            a.labelValue("Heat-up time",heat(trace),49,null);a.line(0);
            a.labelValue("Peak temperature",temp(entry.peak),49,null);a.line(0);
            a.labelValue("Boosts",trace.boosts.isEmpty()?"None":trace.boosts.size()+" · "+elapsed(trace.boosts.get(0)),49,trace.boosts.isEmpty()?null:"replay:boosts");a.line(0);
            a.labelValue("Battery",battery(trace),49,null);
        }else{
            compareRow("Comparison","A · "+title(entry),"B · "+title(other));
            compareRow("Heat-up",heat(trace),heat(comparison));
            compareRow("Peak",temp(entry.peak),temp(other.peak));
            compareRow("Boosts",""+trace.boosts.size(),""+comparison.boosts.size());
            compareRow("Battery",battery(trace),battery(comparison));
            a.note("B · "+a.when(other.started)+" · "+other.device,6);
        }
        a.note((trace.gap||comparison!=null&&comparison.gap?"Gaps show missing readings. ":"")+"Replay can’t start a session.",12);
    }
    private void seek(int ms){
        time=Math.min(duration,Math.max(0,ms));
        ReplayStore.Point p=trace.nearest(time),q=comparison==null?p:comparison.nearest(time);
        String one=temp(p==null?Float.NaN:p.actual),two=temp(q==null?Float.NaN:comparison==null?q.target:q.actual);
        first.setText((comparison==null?"━ Recorded  ":"━ A  ")+one);
        second.setText((comparison==null?"┄ Target  ":"┄ B  ")+two);
        first.setTextColor(a.accent);
        clock.setText(elapsed(time)+" / "+elapsed(duration));
        plot.setContentDescription("Session replay at "+elapsed(time)+". "+first.getText()+". "+second.getText());
        plot.invalidate();
    }
    void click(String cmd){
        if(cmd.equals("play")){
            if(playing){pause();return;}
            if(time>=duration)seek(0);
            playing=true;play.setText("Ⅱ");play.setContentDescription("Pause replay");
            start=SystemClock.elapsedRealtime()-time;advance.run();return;
        }
        pause();
        if(cmd.equals("boosts")){
            String[] items=new String[trace.boosts.size()];
            for(int i=0;i<items.length;i++)items[i]=elapsed(trace.boosts.get(i))+" · "+SessionBoost.amount(Store.fahrenheit(a));
            new AppDialog.Builder(a).setTitle("Recorded boosts").setItems(items,(d,i)->{seek(trace.boosts.get(i));a.scroll.smoothScrollTo(0,0);})
                .setNegativeButton("Close",null).show();return;
        }
        if(other!=null){other=null;comparison=null;a.render();return;}
        ArrayList<SessionLedger.Entry> choices=new ArrayList<>();
        ArrayList<String> names=new ArrayList<>();
        ArrayList<SessionLedger.Entry> sessions=AnalyticsStore.copy(a);Collections.reverse(sessions);
        for(SessionLedger.Entry e:sessions)if(!e.id.equals(entry.id)&&ReplayStore.has(a,e.id)){
            choices.add(e);names.add(title(e)+" · "+a.when(e.started));
        }
        if(names.isEmpty()){a.toast("Record another session to compare temperatures.");return;}
        new AppDialog.Builder(a).setTitle("Compare sessions").setItems(names.toArray(new String[0]),(d,i)->{
            ReplayStore.Trace rec=ReplayStore.load(a,choices.get(i).id);
            if(rec==null||!rec.valid()){a.toast("Recording unavailable.");return;}
            other=choices.get(i);comparison=rec;a.render();
        }).setNegativeButton("Cancel",null).show();
    }
    final class Plot extends View {
        final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        final DashPathEffect dashed=new DashPathEffect(new float[]{a.dp(4),a.dp(4)},0);
        final float left=a.dp(36);
        float max=300;
        Plot(){
            super(a);setFocusable(true);setClickable(true);
            for(ReplayStore.Trace r:new ReplayStore.Trace[]{trace,comparison})if(r!=null)for(ReplayStore.Point p:r.points){
                if(Float.isFinite(p.actual))max=Math.max(max,p.actual+5);
                if(Float.isFinite(p.target))max=Math.max(max,p.target+5);
            }
            max=(float)Math.ceil(max/20)*20;
        }
        float x(int t){return left+(getWidth()-left-a.dp(6))*t/(float)Math.max(1,duration);}
        float y(float v){return a.dp(11)+(getHeight()-a.dp(39))*(1-v/max);}
        void line(Canvas canvas,ReplayStore.Trace rec,boolean secondLine){
            boolean down=false;int last=-1;path.rewind();
            for(ReplayStore.Point p:rec.points){
                float val=secondLine&&comparison==null?p.target:p.actual;
                if(!Float.isFinite(val)){down=false;continue;}
                if(!down||p.ms-last>ReplayStore.GAP)path.moveTo(x(p.ms),y(val));else path.lineTo(x(p.ms),y(val));
                last=p.ms;down=true;
            }
            brush.setStyle(Paint.Style.STROKE);brush.setColor(secondLine?ButtonColors.text(a.p.secondary,a.p.bg):a.accent);
            brush.setStrokeWidth(a.dp(2));brush.setPathEffect(secondLine?dashed:null);canvas.drawPath(path,brush);
            brush.setPathEffect(null);brush.setStyle(Paint.Style.FILL);
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            brush.setTextSize(a.dp(11));brush.setStrokeWidth(a.dp(1));
            for(int i=0;i<5;i++){
                float v=i*max/4f;
                brush.setColor(a.p.line);c.drawLine(left,y(v),x(duration),y(v),brush);
                brush.setColor(a.p.secondary);brush.setTextAlign(Paint.Align.RIGHT);
                c.drawText(Math.round(Store.fahrenheit(a)?v*1.8f+32:v)+"°",left-a.dp(5),y(v)+a.dp(4),brush);
            }
            for(int i=0;i<4;i++){
                brush.setTextAlign(i==0?Paint.Align.LEFT:i==3?Paint.Align.RIGHT:Paint.Align.CENTER);
                int ms=i*duration/3;c.drawText(elapsed(ms),x(ms),getHeight()-a.dp(6),brush);
            }
            line(c,trace,false);line(c,comparison==null?trace:comparison,true);
            brush.setColor(a.p.ink);brush.setStrokeWidth(a.dp(1));c.drawLine(x(time),y(0),x(time),y(max),brush);
            ReplayStore.Point p=trace.nearest(time);
            if(p!=null&&Float.isFinite(p.actual)){
                brush.setColor(a.p.bg);c.drawCircle(x(time),y(p.actual),a.dp(6),brush);
                brush.setColor(a.accent);c.drawCircle(x(time),y(p.actual),a.dp(4),brush);
            }
            for(int t:trace.boosts){
                float cx=x(Math.min(t,duration));brush.setColor(a.p.ink);
                c.drawLine(cx-a.dp(4),a.dp(12),cx+a.dp(4),a.dp(12),brush);
                c.drawLine(cx,a.dp(8),cx,a.dp(16),brush);
            }
        }
        @Override public boolean performClick(){super.performClick();click("play");return true;}
        @Override public boolean onKeyDown(int code,KeyEvent e){
            if(code==KeyEvent.KEYCODE_DPAD_LEFT||code==KeyEvent.KEYCODE_DPAD_RIGHT){
                pause();seek(time+(code==KeyEvent.KEYCODE_DPAD_LEFT?-1000:1000));return true;
            }
            return super.onKeyDown(code,e);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){pause();getParent().requestDisallowInterceptTouchEvent(true);}
            if(action!=MotionEvent.ACTION_CANCEL)seek(Math.round((e.getX()-left)*duration/Math.max(1,x(duration)-left)));
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        @Override protected void onDetachedFromWindow(){if(plot==this)pause();super.onDetachedFromWindow();}
    }
}
