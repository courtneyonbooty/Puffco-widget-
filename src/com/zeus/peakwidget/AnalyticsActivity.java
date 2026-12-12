package com.zeus.peakwidget;
import android.app.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;import java.time.*;import java.time.format.DateTimeFormatter;import java.util.*;import java.io.*;
public final class AnalyticsActivity extends Activity {
 @Override public void finish(){super.finish();TabMotion.transition(this,3,getIntent().getIntExtra("_tab_from",0));}
 private LinearLayout body,list;private TextView totals;private TextView[] statValues;private Bars chart;private int days=7;private final Handler timer=new Handler(Looper.getMainLooper());private boolean resumed;private String exported="";private final Runnable tick=new Runnable(){public void run(){if(!resumed)return;refresh();timer.postDelayed(this,2000);}};
 @Override public void onCreate(Bundle state){setTheme(Ui.light(this)?R.style.AppThemeLight:R.style.AppTheme);super.onCreate(state);if(state!=null){days=state.getInt("days",7);exported=state.getString("export","");}build();}
 @Override public void onResume(){super.onResume();resumed=true;tick.run();}@Override public void onPause(){resumed=false;timer.removeCallbacks(tick);super.onPause();}@Override public void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("days",days);out.putString("export",exported);}
 private void build(){
  LinearLayout outer=Ui.column(this);outer.setBackgroundColor(Ui.colors(this).bg);
  outer.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets b=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);return in;});
  ScrollView scroll=Ui.scroll(this);scroll.setFillViewport(true);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
  body=Ui.column(this);body.setPadding(dp(20),dp(16),dp(20),dp(16));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout sections=Ui.row(this);
  for(String name:new String[]{"Sessions","Battery","Chamber"}){
   Button tab=Ui.button(this,name,false);tab.setTextSize(14);tab.setPadding(dp(4),0,dp(4),0);tab.setSelected(name.equals("Sessions"));
   LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(0,dp(48),1);
   if(sections.getChildCount()!=0)layout.leftMargin=dp(6);
   sections.addView(tab,layout);
   if(!tab.isSelected())tab.setOnClickListener(v->startActivity(new Intent(this,InsightsActivity.class).putExtra("page",name.toLowerCase(Locale.ROOT)).putExtra("fromSessions",true)));
  }
  Ui.add(body,sections,0);
  totals=Ui.text(this,"",12,Ui.colors(this).secondary);totals.setVisibility(View.GONE);
  LinearLayout stats=Ui.row(this);statValues=new TextView[3];String[] labels={"Today","7 days","Daily average"};
  for(int i=0;i<3;i++){
   LinearLayout card=Ui.column(this);card.setPadding(dp(10),dp(10),dp(10),dp(10));card.setBackground(Ui.shape(this,Ui.colors(this).well,10,Ui.colors(this).line));
   card.addView(Ui.text(this,labels[i],12,Ui.colors(this).secondary));statValues[i]=Ui.text(this,"—",22,Ui.colors(this).ink);Ui.add(card,statValues[i],5);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMarginEnd(dp(i<2?6:0));stats.addView(card,lp);
  }
  Ui.add(body,stats,12);Ui.add(body,totals,4);
  LinearLayout ranges=Ui.row(this);for(int value:new int[]{7,30,90}){Button b=Ui.button(this,value==7?"Week":value==30?"Month":"90 days",false);b.setSelected(value==days);ranges.addView(b,new LinearLayout.LayoutParams(0,-1,1));b.setOnClickListener(v->{days=value;build();refresh();});}Ui.add(body,ranges,12);
  chart=new Bars();Ui.add(body,chart,12);chart.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(190)));
  LinearLayout chartActions=Ui.row(this);Button breakdown=Ui.button(this,"Daily breakdown",false),graph=Ui.button(this,"Session graph",false);
  for(Button action:new Button[]{breakdown,graph}){action.setTextSize(13);action.setPadding(dp(8),dp(8),dp(8),dp(8));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);if(action==breakdown)lp.setMarginEnd(dp(8));chartActions.addView(action,lp);}Ui.add(body,chartActions,8);
  breakdown.setOnClickListener(v->{String[] items=new String[chart.counts.length];for(int i=0;i<items.length;i++)items[i]=LocalDate.now().minusDays(items.length-1-i).format(DateTimeFormatter.ofPattern("EEE d MMM"))+" · "+chart.counts[i]+" sessions";new AppDialog.Builder(this).setTitle("Confirmed sessions per day").setItems(items,(d,i)->{}).setPositiveButton("Close",null).show();});
  graph.setOnClickListener(v->startActivity(new Intent(this,CurvesActivity.class).putExtra("page","graph")));
  LinearLayout historyHeader=Ui.row(this);historyHeader.addView(Ui.text(this,"Recent history",20,Ui.colors(this).ink),new LinearLayout.LayoutParams(0,-2,1));
  Button more=Ui.button(this,"More",false);more.setContentDescription("Session history actions");historyHeader.addView(more,new LinearLayout.LayoutParams(-2,-2));more.setOnClickListener(v->historyActions());Ui.add(body,historyHeader,16);
  list=Ui.column(this);Ui.add(body,list,8);
  LinearLayout nav=Ui.row(this);String[] names={"Control","Curves","Profiles","Analytics","Settings"},pages={"home","curves","profiles","analytics","settings"};
  for(int i=0;i<5;i++){String target=pages[i];Button b=Ui.button(this,names[i],false);b.setTextSize(11);b.setPadding(dp(3),0,dp(3),0);b.setSelected(i==3);nav.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));b.setOnClickListener(v->{if(!target.equals("analytics")){TabMotion.open(this,new Intent(this,MainActivity.class).putExtra("page",target).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),3,TabMotion.index(target),true);}});}
  Ui.line(outer,0);Ui.navigationRow(nav);outer.addView(nav);setContentView(outer);
 }
 private void historyActions(){
  NativeSheet sheet=new NativeSheet(this,"Session history",false);LinearLayout rows=Ui.column(this);Ui.add(sheet.body,rows,0);
  NativeRows.add(this,rows,"Export history","Save a JSON copy",0,false,true,false,()->{sheet.dismiss();exportHistory();});
  NativeRows.add(this,rows,"Clear history","Delete local records",2,true,true,false,()->{sheet.dismiss();clearHistory();});
  Button close=Ui.button(this,"Close",false);sheet.actions.addView(close,new LinearLayout.LayoutParams(-1,-2));close.setOnClickListener(v->sheet.dismiss());sheet.show();
 }
 private void exportHistory(){try{exported=AnalyticsStore.document(this);startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"PuffcoPlus-session-history.json"),1);}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}}
 private void clearHistory(){new AppDialog.Builder(this).setTitle("Clear stored session history?").setMessage("This removes the local counts and observations. Your profiles and device settings are unchanged.").setNegativeButton("Cancel",null).setPositiveButton("Clear history",(d,w)->{AnalyticsStore.clear(this);refresh();}).show();}
 private int dp(int n){return Ui.dp(this,n);}
 private void refresh(){if(totals==null)return;ArrayList<SessionLedger.Entry> entries=AnalyticsStore.copy(this);LocalDate today=LocalDate.now();ZoneId zone=ZoneId.systemDefault();int[] counts=DailyCounts.count(entries,days,zone,today);int total=0;for(SessionLedger.Entry e:entries)if(e.counted&&e.ready>0)total++;int period=0;for(int n:counts)period+=n;int seven=0;for(int n:DailyCounts.count(entries,7,zone,today))seven+=n;totals.setText("Today  "+counts[days-1]+"     7 days  "+seven+"\nDaily average  "+String.format(Locale.UK,"%.1f",seven/7d)+"     Recorded total  "+total);statValues[0].setText(String.valueOf(counts[days-1]));statValues[1].setText(String.valueOf(seven));statValues[2].setText(String.format(Locale.UK,"%.1f",seven/7d));totals.setVisibility(View.VISIBLE);totals.setText("Recorded total · "+total);chart.counts=counts;chart.invalidate();chart.setContentDescription(days+" day session chart: "+period+" confirmed sessions, "+counts[days-1]+" today");list.removeAllViews();DateTimeFormatter date=DateTimeFormatter.ofPattern("EEE d MMM · HH:mm");if(entries.isEmpty())Ui.add(list,Ui.text(this,"Your confirmed sessions will appear here after you use the connected device. Earlier dabs are not imported or estimated.",14,Ui.colors(this).secondary),4);for(int i=entries.size()-1,shown=0;i>=0&&shown<20;i--,shown++){SessionLedger.Entry e=entries.get(i);LinearLayout row=Ui.column(this);row.setPadding(dp(12),dp(10),dp(12),dp(10));if(list.getChildCount()>0)Ui.line(list,0);Ui.add(row,Ui.text(this,Instant.ofEpochMilli(e.ready>0?e.ready:e.started).atZone(zone).format(date),14,Ui.colors(this).ink),0);Ui.add(row,Ui.text(this,e.label()+" · "+(e.curveId.isEmpty()?"Profile":"Curve")+" · "+e.device,14,Ui.colors(this).ink),4);String label=(e.counted?"Counted session":"Not counted")+" · "+e.outcome.replaceAll("(?i)\\s*(?:[·:]\\s*)?not counted(?:[·:]\\s*)?","").trim()+"\nObserved "+Protocol.clock(e.observedMs/1000f)+" · Peak "+Store.formatTemp(e.peak,Store.fahrenheit(this));Ui.add(row,Ui.text(this,label,12,Ui.colors(this).secondary),4);Ui.add(list,row,8);}}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==1&&result==RESULT_OK&&data!=null)try(OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(exported.getBytes(java.nio.charset.StandardCharsets.UTF_8));Toast.makeText(this,"History exported",0).show();}catch(Exception e){Toast.makeText(this,e.getMessage(),1).show();}}
 private final class Bars extends View {int[] counts=new int[7];final Paint p=new Paint(3);Bars(){super(AnalyticsActivity.this);}@Override protected void onDraw(Canvas c){super.onDraw(c);ThemeSpec.Palette colors=Ui.colors(getContext());float left=dp(32),right=getWidth()-dp(12),top=dp(16),bottom=getHeight()-dp(38);int max=1;for(int n:counts)max=Math.max(max,n);max=Math.max(3,((max+2)/3)*3);p.setStrokeWidth(dp(1));p.setColor(colors.line);for(int i=0;i<4;i++){float y=bottom-(bottom-top)*i/3;c.drawLine(left,y,right,y,p);p.setColor(colors.secondary);p.setTextSize(dp(10));p.setTextAlign(Paint.Align.RIGHT);c.drawText(String.valueOf(max*i/3),left-dp(5),y+dp(3),p);p.setTextAlign(Paint.Align.LEFT);p.setColor(colors.line);}float width=(right-left)/counts.length;for(int i=0;i<counts.length;i++){float h=(bottom-top)*counts[i]/max;p.setColor(ThemeLibrary.accent(getContext()));c.drawRoundRect(left+i*width+1,bottom-h,left+(i+1)*width-1,bottom,dp(2),dp(2),p);}p.setColor(colors.secondary);p.setTextSize(dp(11));c.drawText(LocalDate.now().minusDays(days-1).format(DateTimeFormatter.ofPattern("d MMM")),left,getHeight()-dp(12),p);p.setTextAlign(Paint.Align.RIGHT);c.drawText("Today",right,getHeight()-dp(12),p);p.setTextAlign(Paint.Align.LEFT);if(Arrays.stream(counts).sum()==0){p.setTextAlign(Paint.Align.CENTER);c.drawText("No confirmed sessions in this period",getWidth()/2f,(top+bottom)/2,p);p.setTextAlign(Paint.Align.LEFT);}}}
}
