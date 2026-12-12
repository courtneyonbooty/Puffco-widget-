package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** A timestamped trace or seven distinct daily last observations. Gaps stay empty. */
final class BatteryPlot extends View {
    final boolean weekly;
    final UsageLog log;
    final ThemeSpec.Palette palette;
    final int accent;
    final ZoneId zone=ZoneId.systemDefault();
    final LocalDate today=LocalDate.now();
    final int[] days=new int[7];
    final long now=System.currentTimeMillis();
    final long midnight=today.atStartOfDay(zone).toInstant().toEpochMilli();

    BatteryPlot(Context context,UsageLog data,boolean week,ThemeSpec.Palette colors,int ink){
        super(context);log=data;weekly=week;palette=colors;accent=ink;
        Arrays.fill(days,-1);
        for(UsageLog.Reading r:data.readings.values()){
            long i=6+Instant.ofEpochMilli(r.time).atZone(zone).toLocalDate().toEpochDay()-today.toEpochDay();
            if(i>=0&&i<7)days[(int)i]=r.level;
        }
        StringBuilder summary=new StringBuilder();
        for(int i=week?0:6;i<7;i++)if(days[i]>=0)summary.append(today.minusDays(6-i).getDayOfWeek()).append(" ").append(days[i]).append("% ");
        setContentDescription(summary.length()==0?"No readings in this period":summary.toString());
    }
    @Override protected void onDraw(Canvas canvas){
        float density=getResources().getDisplayMetrics().density;canvas.scale(density,density);
        float w=getWidth()/density,h=getHeight()/density;
        float left=42,right=w-9,top=12,bottom=h-29;
        Paint a=new Paint(Paint.ANTI_ALIAS_FLAG);a.setTextSize(12);
        for(int i=0;i<5;i++){
            float y=top+(bottom-top)*i/4;
            a.setColor(palette.line);a.setAlpha(165);a.setStrokeWidth(.65f);canvas.drawLine(left,y,right,y,a);
            if(i%2==0){a.setTextAlign(Paint.Align.RIGHT);a.setColor(palette.secondary);canvas.drawText((100-i*25)+"%",left-9,y+4,a);}
        }
        a.setTextAlign(Paint.Align.CENTER);boolean empty=true;
        if(weekly){
            float dx=(right-left)/7;
            for(int i=0;i<7;i++){
                float x=left+(i+.5f)*dx;
                a.setColor(palette.secondary);
                canvas.drawText(today.minusDays(6-i).format(DateTimeFormatter.ofPattern("EEE",Locale.UK)),x,h-5,a);
                if(days[i]<0)continue;
                empty=false;a.setColor(accent);a.setAlpha(i==6?255:180);
                canvas.drawRoundRect(x-dx*.26f,bottom-Math.max(1,(bottom-top)*days[i]/100),x+dx*.26f,bottom,3,3,a);
            }
        }else{
            NavigableMap<Long,UsageLog.Reading> todayReadings=log.readings.subMap(midnight,true,now,true);
            long start=todayReadings.isEmpty()?midnight:todayReadings.firstKey();
            long width=Math.max(180000,now-start);
            for(int j=0;j<4;j++){
                a.setColor(palette.secondary);
                a.setTextAlign(j==0?Paint.Align.LEFT:j==3?Paint.Align.RIGHT:Paint.Align.CENTER);
                long t=start+width*j/3;
                canvas.drawText(DateTimeFormatter.ofPattern("HH:mm",Locale.UK).format(Instant.ofEpochMilli(t).atZone(zone)),left+(right-left)*j/3,h-5,a);
            }
            float prevX=0,prevY=0;
            UsageLog.Reading prev=null;
            for(UsageLog.Reading r:todayReadings.values()){
                float x=left+(right-left)*(r.time-start)/width,y=bottom-(bottom-top)*r.level/100;
                empty=false;a.setColor(accent);
                if(r.follows(prev)){
                    Path fill=new Path();fill.moveTo(prevX,prevY);fill.lineTo(x,y);fill.lineTo(x,bottom);fill.lineTo(prevX,bottom);fill.close();
                    a.setAlpha(19);canvas.drawPath(fill,a);a.setColor(accent);
                    a.setStrokeWidth(2.2f);a.setStrokeCap(Paint.Cap.ROUND);canvas.drawLine(prevX,prevY,x,y,a);
                }else canvas.drawCircle(x,y,2.4f,a);
                prev=r;prevX=x;prevY=y;
            }
            if(prev!=null){a.setColor(palette.bg);canvas.drawCircle(prevX,prevY,6,a);a.setColor(accent);canvas.drawCircle(prevX,prevY,3.8f,a);}
        }
        if(empty){
            a.setTextAlign(Paint.Align.CENTER);a.setColor(palette.secondary);a.setTextSize(14);
            canvas.drawText("No readings yet",(left+right)/2,(top+bottom)/2-10,a);
        }
    }
}
