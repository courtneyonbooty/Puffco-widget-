package com.zeus.peakwidget;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.*;
import java.io.OutputStream;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Sessions content and export state, owned by the same screen as Battery and Chamber. */
final class SessionsPanel {
 private final InsightsActivity owner;
 private LinearLayout list;
 private TextView totals;
 private TextView[] statValues;
 private Bars chart;
 private String rendered="";
 int days=7,visibleRecords=20;
 String exported="";
 SessionsPanel(InsightsActivity owner){this.owner=owner;}
 void build(LinearLayout body){
  rendered="";
  totals=Ui.text(owner,"",12,Ui.colors(owner).secondary);totals.setVisibility(View.GONE);
  LinearLayout stats=Ui.row(owner);statValues=new TextView[3];String[] labels={"Today","7 days","Daily average"};
  for(int i=0;i<3;i++){
   LinearLayout card=Ui.column(owner);card.setPadding(dp(10),dp(10),dp(10),dp(10));card.setBackground(Ui.shape(owner,Ui.colors(owner).well,10,Ui.colors(owner).line));
   card.addView(Ui.text(owner,labels[i],12,Ui.colors(owner).secondary));statValues[i]=Ui.text(owner,"—",22,Ui.colors(owner).ink);Ui.add(card,statValues[i],5);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMarginEnd(dp(i<2?6:0));stats.addView(card,lp);
  }
  Ui.add(body,stats,12);Ui.add(body,totals,4);
  LinearLayout ranges=Ui.row(owner);for(int value:new int[]{7,30,90}){Button b=Ui.button(owner,value==7?"Week":value==30?"Month":"90 days",false);b.setSelected(value==days);ranges.addView(b,new LinearLayout.LayoutParams(0,-1,1));b.setOnClickListener(v->{if(days!=value){days=value;owner.render();}});}Ui.add(body,ranges,12);
  chart=new Bars();Ui.add(body,chart,12);chart.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(190)));
  LinearLayout chartActions=Ui.row(owner);Button breakdown=Ui.button(owner,"Daily breakdown",false),graph=Ui.button(owner,"Session graph",false);
  for(Button action:new Button[]{breakdown,graph}){action.setTextSize(13);action.setPadding(dp(8),dp(8),dp(8),dp(8));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);if(action==breakdown)lp.setMarginEnd(dp(8));chartActions.addView(action,lp);}Ui.add(body,chartActions,8);
  breakdown.setOnClickListener(v->{String[] items=new String[chart.counts.length];for(int i=0;i<items.length;i++)items[i]=LocalDate.now().minusDays(items.length-1-i).format(DateTimeFormatter.ofPattern("EEE d MMM"))+" · "+chart.counts[i]+" sessions";new AppDialog.Builder(owner).setTitle("Confirmed sessions per day").setItems(items,(d,i)->{}).setPositiveButton("Close",null).show();});
  graph.setOnClickListener(v->owner.startActivity(new Intent(owner,CurvesActivity.class).putExtra("page","graph")));
  LinearLayout historyHeader=Ui.row(owner);historyHeader.addView(Ui.text(owner,"Recent history",20,Ui.colors(owner).ink),new LinearLayout.LayoutParams(0,-2,1));
  Button more=Ui.button(owner,"More",false);more.setContentDescription("Session history actions");historyHeader.addView(more,new LinearLayout.LayoutParams(-2,-2));more.setOnClickListener(v->historyActions());Ui.add(body,historyHeader,16);
  list=Ui.column(owner);Ui.add(body,list,8);
  refresh();
 }
 void release(){list=null;totals=null;statValues=null;chart=null;}
 private void historyActions(){
  NativeSheet sheet=new NativeSheet(owner,"Session history",false);LinearLayout rows=Ui.column(owner);Ui.add(sheet.body,rows,0);
  NativeRows.add(owner,rows,"Export history","Save a JSON copy",0,false,true,false,()->{sheet.dismiss();exportHistory();});
  NativeRows.add(owner,rows,"Clear history","Delete local records",2,true,true,false,()->{sheet.dismiss();clearHistory();});
  Button close=Ui.button(owner,"Close",false);sheet.actions.addView(close,new LinearLayout.LayoutParams(-1,-2));close.setOnClickListener(v->sheet.dismiss());sheet.show();
 }
 private void exportHistory(){try{exported=AnalyticsStore.document(owner);owner.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"PuffcoPlus-session-history.json"),1);}catch(Exception e){Toast.makeText(owner,e.getMessage(),Toast.LENGTH_LONG).show();}}
 private void clearHistory(){new AppDialog.Builder(owner).setTitle("Clear stored session history?").setMessage("This removes the local counts and observations. Your profiles and device settings are unchanged.").setNegativeButton("Cancel",null).setPositiveButton("Clear history",(d,w)->{AnalyticsStore.clear(owner);refresh();}).show();}
 private int dp(int n){return Ui.dp(owner,n);}
 void refresh(){
  if(totals==null)return;
  LocalDate today=LocalDate.now();ZoneId zone=ZoneId.systemDefault();
  String signature=today+":"+zone+":"+days+":"+visibleRecords+":"+Store.fahrenheit(owner)+":"+AnalyticsStore.revision();
  if(signature.equals(rendered))return;
  rendered=signature;
  ArrayList<SessionLedger.Entry> entries=AnalyticsStore.copy(owner);
  int[] counts=DailyCounts.count(entries,days,zone,today);int total=0;for(SessionLedger.Entry e:entries)if(e.counted&&e.ready>0)total++;int period=0;for(int n:counts)period+=n;int seven=0;for(int n:DailyCounts.count(entries,7,zone,today))seven+=n;totals.setText("Today  "+counts[days-1]+"     7 days  "+seven+"\nDaily average  "+String.format(Locale.UK,"%.1f",seven/7d)+"     Recorded total  "+total);statValues[0].setText(String.valueOf(counts[days-1]));statValues[1].setText(String.valueOf(seven));statValues[2].setText(String.format(Locale.UK,"%.1f",seven/7d));totals.setVisibility(View.VISIBLE);totals.setText("Recorded total · "+total);chart.counts=counts;chart.invalidate();chart.setContentDescription(days+" day session chart: "+period+" confirmed sessions, "+counts[days-1]+" today");list.removeAllViews();DateTimeFormatter date=DateTimeFormatter.ofPattern("EEE d MMM · HH:mm");if(entries.isEmpty())Ui.add(list,Ui.text(owner,"Your confirmed sessions will appear here after you use the connected device. Earlier dabs are not imported or estimated.",14,Ui.colors(owner).secondary),4);for(int i=entries.size()-1,shown=0;i>=0&&shown<visibleRecords;i--,shown++){SessionLedger.Entry e=entries.get(i);LinearLayout row=Ui.column(owner);row.setPadding(dp(12),dp(10),dp(12),dp(10));if(list.getChildCount()>0)Ui.line(list,0);Ui.add(row,Ui.text(owner,Instant.ofEpochMilli(e.ready>0?e.ready:e.started).atZone(zone).format(date),14,Ui.colors(owner).ink),0);Ui.add(row,Ui.text(owner,e.label()+" · "+(e.curveId.isEmpty()?"Profile":"Curve")+" · "+e.device,14,Ui.colors(owner).ink),4);String label=(e.counted?"Counted session":"Not counted")+" · "+e.outcome.replaceAll("(?i)\\s*(?:[·:]\\s*)?not counted(?:[·:]\\s*)?","").trim()+"\nObserved "+Protocol.clock(e.observedMs/1000f)+" · Peak "+Store.formatTemp(e.peak,Store.fahrenheit(owner));Ui.add(row,Ui.text(owner,label,12,Ui.colors(owner).secondary),4);
   boolean recorded=ReplayStore.has(owner,e.id);
   Ui.add(row,Ui.text(owner,recorded?"View replay  ›":"View summary  ›",14,owner.accent),6);
   row.setTag("entry:"+e.id);row.setFocusable(true);row.setOnClickListener(v->owner.replay.open(e));Ui.add(list,row,8);
  }
  if(entries.size()>visibleRecords){
   Button older=Ui.button(owner,"Show older sessions",false);
   older.setOnClickListener(v->{visibleRecords+=20;refresh();});Ui.add(list,older,12);
  }
 }
 void onActivityResult(int request,int result,Intent data){if(request==1&&result==Activity.RESULT_OK&&data!=null)try(OutputStream out=owner.getContentResolver().openOutputStream(data.getData())){out.write(exported.getBytes(java.nio.charset.StandardCharsets.UTF_8));Toast.makeText(owner,"History exported",0).show();}catch(Exception e){Toast.makeText(owner,e.getMessage(),1).show();}}
 private final class Bars extends View {int[] counts=new int[7];final Paint p=new Paint(3);Bars(){super(SessionsPanel.this.owner);}@Override protected void onDraw(Canvas c){super.onDraw(c);ThemeSpec.Palette colors=Ui.colors(getContext());float left=dp(32),right=getWidth()-dp(12),top=dp(16),bottom=getHeight()-dp(38);int max=1;for(int n:counts)max=Math.max(max,n);max=Math.max(3,((max+2)/3)*3);p.setStrokeWidth(dp(1));p.setColor(colors.line);for(int i=0;i<4;i++){float y=bottom-(bottom-top)*i/3;c.drawLine(left,y,right,y,p);p.setColor(colors.secondary);p.setTextSize(dp(10));p.setTextAlign(Paint.Align.RIGHT);c.drawText(String.valueOf(max*i/3),left-dp(5),y+dp(3),p);p.setTextAlign(Paint.Align.LEFT);p.setColor(colors.line);}float width=(right-left)/counts.length;for(int i=0;i<counts.length;i++){float h=(bottom-top)*counts[i]/max;p.setColor(ThemeLibrary.accent(getContext()));c.drawRoundRect(left+i*width+1,bottom-h,left+(i+1)*width-1,bottom,dp(2),dp(2),p);}p.setColor(colors.secondary);p.setTextSize(dp(11));c.drawText(LocalDate.now().minusDays(days-1).format(DateTimeFormatter.ofPattern("d MMM")),left,getHeight()-dp(12),p);p.setTextAlign(Paint.Align.RIGHT);c.drawText("Today",right,getHeight()-dp(12),p);p.setTextAlign(Paint.Align.LEFT);if(Arrays.stream(counts).sum()==0){p.setTextAlign(Paint.Align.CENTER);c.drawText("No confirmed sessions in this period",getWidth()/2f,(top+bottom)/2,p);p.setTextAlign(Paint.Align.LEFT);}}}
}
