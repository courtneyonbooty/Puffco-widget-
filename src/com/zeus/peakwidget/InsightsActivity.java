package com.zeus.peakwidget;

import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.util.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import android.text.InputType;

/** Companion pages share the native tab bar, appearance palette and device artwork. */
public final class InsightsActivity extends Activity {
    ThemeSpec.Palette p;
    int accent;
    LinearLayout root, body, nav;
    ScrollView scroll;
    final ReplayPanel replay=new ReplayPanel(this);
    private final ChamberPanel rotation=new ChamberPanel(this);
    private final SessionsPanel sessions=new SessionsPanel(this);
    private LinearLayout sections;
    private AnalyticsPager pager;
    private int displayed=-1;
    private final int[] positions=new int[3];
    private boolean weekly;
    private boolean fromMain;
    int dp(float x){return Ui.dp(this,x);}
    LinearLayout col(){return Ui.column(this);}
    LinearLayout row(){return Ui.row(this);}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h);}
    void add(LinearLayout box,View v,int gap,int h){LinearLayout.LayoutParams layout=lp(-1,adaptive(h));layout.topMargin=dp(gap);box.addView(v,layout);}
    void add(View v,int gap,int height){add(body,v,gap,height);}
    void grow(LinearLayout r,View v){r.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    void inset(View v,int l,int t,int r,int b){v.setPadding(dp(l),dp(t),dp(r),dp(b));}
    TextView txt(String s,int size,int color,boolean bold){
        TextView t=Ui.text(this,s,size,color);t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));t.setFontFeatureSettings("tnum");t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }
    TextView single(String s,int size,int color,boolean bold){
        TextView t=txt(s,size,color,bold);
        t.setMaxLines(1);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }
    TextView metric(String s,int size){
        TextView t=txt(s,size,p.ink,false);t.setTypeface(Typeface.create("sans-serif-condensed",0));t.setLetterSpacing(-.02f);return t;
    }
    TextView secondary(String s){return txt(s,14,p.secondary,false);}
    Button button(String label,boolean primary,String jump){
        Button b=Ui.button(this,label,primary);b.setPadding(dp(9),dp(6),dp(9),dp(6));b.setTextSize(15);mark(b,jump);return b;
    }
    Button action(String label,boolean primary,String jump,int gap){Button b=button(label,primary,jump);add(b,gap,50);return b;}
    ImageView chevron(){
        ImageView v=new ImageView(this);v.setImageDrawable(new UiChevron(p.muted,false,true));return v;
    }
    void line(int gap){Ui.line(body,gap);}
    void head(String title){
        LinearLayout r=row();Button b=button("‹",false,"back");
        b.setTextSize(25);b.setPadding(0,0,0,dp(3));b.setContentDescription("Back");r.addView(b,lp(48,48));
        TextView t=txt(title,22,p.ink,true);inset(t,12,0,0,0);grow(r,t);
        add(r,0,48);
    }
    void section(String title,int gap){add(txt(title,18,p.ink,true),gap,30);}
    private static int sectionIndex(String page){
        switch(page){
            case "sessions":return 0;
            case "battery":case "week":return 1;
            case "chamber":return 2;
            default:return -1;
        }
    }
    private void tabs(){
        sections=row();
        inset(sections,20,16,20,0);
        String[] names={"Sessions","Battery","Chamber"};
        String[] links={"sessions","battery","chamber"};
        for(int i=0;i<names.length;i++){
            final int index=i;
            Button b=button(names[i],false,null);
            b.setTag(links[i]);b.setTextSize(14);b.setPadding(dp(4),0,dp(4),0);
            b.setOnClickListener(v->{
                if(displayed!=index)go(index==1&&weekly?"week":links[index]);
            });
            LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,dp(adaptive(48)),1);
            if(i>0)a.leftMargin=dp(6);
            sections.addView(b,a);
        }
        root.addView(sections,lp(-1,-2));
    }
    void nav(int index){
        LinearLayout n=row();
        String[] names={"Control","Curves","Profiles","Analytics","Settings"};
        for(int i=0;i<names.length;i++){
            Button b=button(names[i],false,"tab"+i);
            b.setSelected(i==index);n.addView(b);
        }
        Ui.line(root,0);Ui.navigationRow(n);root.addView(n);nav=n;
    }
    void labelValue(String key,String value,int h,String jump){
        LinearLayout r=row();grow(r,txt(key,15,p.ink,false));
        TextView v=txt(value,15,p.secondary,false);if(value.matches("[0-9]{1,3}%?")){v.setTypeface(Typeface.MONOSPACE);}r.addView(v);
        if(jump!=null){ImageView iv=chevron();LinearLayout.LayoutParams la=lp(18,18);la.leftMargin=dp(5);r.addView(iv,la);mark(r,jump);}
        add(r,0,h);
    }
    void jumpRow(String key,String jump,int h){
        LinearLayout r=row();grow(r,txt(key,15,p.ink,false));r.addView(chevron(),lp(18,18));add(r,0,h);mark(r,jump);
    }
    void pair(String title,String value,String sub,int h){
        LinearLayout r=row(), l=col();
        l.addView(txt(title,15,p.ink,false));add(l,txt(sub,13,p.muted,false),4,-2);grow(r,l);
        TextView val=txt(value,16,p.ink,true); if (value.matches("[0-9]{1,3}%.*")) {val.setTextSize(15);val.setTypeface(Typeface.MONOSPACE);} r.addView(val);add(r,0,h);
    }
    String housing="neutral",finish="neutral";
    final HashMap<String,Bitmap> heads=new HashMap<>();
    String titleOf(String s){return s.equals("match")?"Match device":s.equals("neutral")?"Unspecified":Character.toUpperCase(s.charAt(0))+s.substring(1);}
    Bitmap chamberBitmap(String k){
        if(heads.containsKey(k))return heads.get(k);
        try(InputStream f=getAssets().open("chambers/chamber_"+k+".png")){
            Bitmap a=BitmapFactory.decodeStream(f);heads.put(k,a);return a;
        }catch(Exception e){throw new IllegalStateException(e);}
    }
    final class Glyph extends View {
        final boolean link;
        Glyph(boolean linked){super(InsightsActivity.this);link=linked;}
        protected void onDraw(Canvas c){
            c.scale(getWidth()/48f,getHeight()/48f);
            Paint pen=new Paint(3);pen.setColor(p.secondary);pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeWidth(1.7f);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
            if(link){
                c.rotate(-45,24,24);c.drawRoundRect(8,18,24,30,6,6,pen);c.drawRoundRect(24,18,40,30,6,6,pen);
                pen.setColor(p.bg);pen.setStrokeWidth(8);c.drawLine(19,24,29,24,pen);pen.setStrokeWidth(2);pen.setColor(p.ink);c.drawLine(18,24,30,24,pen);
            }else{
                c.drawRoundRect(17,6,31,9,1.5f,1.5f,pen);c.drawLine(21,10,21,13,pen);c.drawLine(27,10,27,13,pen);
                c.drawRoundRect(14,13,34,25,2,2,pen);
                for(int i=0;i<3;i++)c.drawLine(15,28+i*3,33,28+i*3,pen);
                c.drawRoundRect(17,34,31,40,2,2,pen);c.drawLine(20,42,28,42,pen);
            }
        }
    }
    View illustration(String kind,boolean chamber,boolean circle){
        View icon;
        if(chamber&&(kind.equals("match")||kind.equals("neutral"))){
            icon=new Glyph(kind.equals("match"));
        }else{
            ImageView art=new ImageView(this);
            art.setImageBitmap(chamber?chamberBitmap(kind):DeviceArt.bitmap(this,kind,false));
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if(circle)inset(art,4,4,4,4);
            icon=art;
        }
        if(circle)icon.setBackground(Ui.shape(this,p.surface,28,p.line));
        return icon;
    }
    String chamberLabel(UsageLog.Chamber c,String finish){
        String label=log.label(c);
        if("neutral".equals(finish))return label;
        String colour=titleOf(finish);
        if(label.equalsIgnoreCase(colour)){
            if(c!=part)return label;
            String type=log.type==2?"3DXL":log.type==3?"3D":log.type==1?"Classic":"";
            return type.isEmpty()?label:type+" · "+label;
        }
        return label+" · "+colour;
    }
    void chamberHeader(){
        LinearLayout r=row(),l=col();
        View art=illustration(finish,true,true);
        r.addView(art,lp(56,56));if(!key.isEmpty())mark(art,"pickicon");
        art.setContentDescription("Choose chamber icon");
        String label=chamberLabel(part,finish);
        l.addView(single(label,18,p.ink,true));
        add(l,single(deviceTitle(),14,p.secondary,false),4,-2);
        inset(l,12,0,0,0);grow(r,l);
        TextView edit=txt("Replace",14,ButtonColors.text(p.action,p.bg),true);edit.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);r.addView(edit,lp(66,48));if(key.isEmpty())edit.setVisibility(View.GONE);else mark(edit,"replace");
        add(r,14,56);
    }
    void appearance(boolean chamber){
        head(chamber?"Chamber icon":"Device appearance");
        TextView note=secondary(chamber?"Match your Peak Pro or choose the finish of the chamber you fitted.":"Choose the finish of this Peak Pro. Puffco+ will remember it when you reconnect.");
        note.setLineSpacing(dp(2),1);add(note,20,-2);
        String[] choices=chamber?new String[]{"match","plasma","onyx","glacier"}:new String[]{"neutral","onyx","white","plasma","glacier"};
        for(int i=0;i<choices.length;i++){
            String k=choices[i];boolean selected=k.equals(draftFinish);
            LinearLayout r=row();View a=illustration(k,chamber,false);
            r.addView(a,lp(60,chamber?56:54));
            TextView title=txt(k.equals("match")?"Match device":titleOf(k),16,p.ink,selected);inset(title,12,0,0,0);grow(r,title);
            TextView check=txt(selected?"✓":"",21,p.ink,true);check.setGravity(Gravity.CENTER);r.addView(check,lp(28,48));
            add(r,i==0?16:0,chamber?78:69);r.setSelected(selected);mark(r,"pick"+k);line(0);
        }
        add(secondary(chamber?"Changing the icon keeps your session count and cleaning history intact.":"This only changes the illustrations for this device."),16,-2);
        action("Save",true,"savepick",20);
    }

    final class Meter extends View{
        Meter(Context c){super(c);}
        @Override protected void onDraw(Canvas c){
            c.scale(dp(1),dp(1));Paint a=new Paint(3);a.setStyle(Paint.Style.STROKE);a.setStrokeWidth(1.5f);a.setColor(p.ink);
            c.drawRoundRect(1,3,28,17,3,3,a);a.setStyle(Paint.Style.FILL);c.drawRoundRect(30,6.5f,32,13.5f,1,1,a);
            c.drawRoundRect(3.7f,5.6f,3.7f+21.6f*level/100f,14.4f,1,1,a);
        }
    }
    void plotHeader(boolean week){
        LinearLayout r=row();
        grow(r,txt(week?"Last reading each day":"Battery level",17,p.ink,true));
        for(int i=0;i<2;i++){
            boolean active=i==(week?1:0);
            TextView t=txt(i==0?"Today":"7 days",14,active?p.ink:p.secondary,active);
            t.setGravity(Gravity.CENTER);
            if(active) t.setBackground(Ui.shape(this,p.well,8,p.line));
            LinearLayout area=col();area.setGravity(Gravity.CENTER);area.addView(t,lp(-1,33));mark(area,i==0?"battery":"week");r.addView(area,lp(61,48));
        }
        add(r,12,48);
    }
    class Sign extends View{
        int type;
        Sign(int kind){super(InsightsActivity.this);type=kind;}
        protected void onDraw(Canvas c){
            int save=c.save();c.scale(getWidth()/24f,getHeight()/24f);
            Paint a=new Paint(3);a.setColor(p.ink);a.setStrokeWidth(1.7f);a.setStyle(Paint.Style.STROKE);
            a.setStrokeJoin(Paint.Join.ROUND);a.setStrokeCap(Paint.Cap.ROUND);
            if(type==0){c.drawRoundRect(5,10,19,21,2,2,a);
                Path h=new Path();h.moveTo(8,10);h.lineTo(8,7);h.arcTo(8,3,16,11,180,180,false);h.lineTo(16,10);c.drawPath(h,a);c.drawLine(12,14,12,17,a);}
            if(type==1){c.drawCircle(12,12,9,a);c.drawLine(7.75f,12,10.65f,15,a);c.drawLine(10.65f,15,16.75f,9,a);}
            if(type==3)c.drawRoundRect(3,3,21,21,4,4,a);
            if(type==2){c.drawRoundRect(3,3,21,21,4,4,a);c.drawLine(7.5f,12,10.4f,15,a);c.drawLine(10.4f,15,16.8f,9,a);}
            c.restoreToCount(save);
        }
    }
    void stamp(String title,String sub,int symbol){
        LinearLayout r=row(), l=col();
        Sign icon=new Sign(symbol);r.addView(icon,lp(32,32));inset(l,13,0,0,0);
        l.addView(txt(title,17,p.ink,true));add(l,txt(sub,14,p.secondary,false),4,-2);grow(r,l);add(r,19,58);
    }
    void item(String title,String detail,String action,boolean checked){
        LinearLayout r=row(),l=col();
        l.addView(txt(title,15,p.ink,true));add(l,txt(detail,13,p.secondary,false),4,-2);grow(r,l);
        if(checked||action!=null&&action.startsWith("select"))r.addView(new Sign(checked?2:3),lp(23,23));
        else if(action!=null)r.addView(chevron(),lp(18,18));
        add(r,0,getResources().getConfiguration().fontScale>1.05f?82:65);
        mark(r,action);
    }

    private final Handler timer=new Handler(Looper.getMainLooper());
    private final ArrayDeque<String> stack=new ArrayDeque<>();
    private final BackupScreen backups=new BackupScreen(this);
    private Store.Snapshot state;
    SharedPreferences prefs;
    String page,key="",address="",choice,draftFinish;
    private String undo="",undoId="",recordId,signature="";
    private long fitted,undoTime;
    private String newName;
    private int period,draftPeriod,level;
    UsageLog log;
    UsageLog.Chamber part;
    private boolean settings;
    private final Runnable refresh=new Runnable(){
        public void run(){
            if(page.equals("sessions")){
                if(!pager.sliding())sessions.refresh();
            }else if(!backups.busy&&(pager==null||!pager.sliding())&&Arrays.asList("battery","week","chamber","info","slots","history","charging","rotation","partDetails").contains(page)){
                Store.Snapshot live=PeakService.snapshot(InsightsActivity.this);
                if(!signature.equals(signature(live))){
                    int offset=scroll.getScrollY();render();if(displayed<0)restoreScroll(offset);
                }
            }
            timer.postDelayed(this,1600);
        }
    };
    private int adaptive(int h){
        if(h<25||h>100)return h;
        float scale=getResources().getConfiguration().fontScale;
        int size=screenWidth();
        return Math.round(h*Math.max(1f,scale)*(size<345&&h>=48?1.16f:1f));
    }
    private int screenWidth(){return getResources().getConfiguration().screenWidthDp;}
    private String signature(Store.Snapshot s){
        String id=InsightStore.address(this,s),k=InsightStore.key(id);
        return id+":"+s.connected+":"+s.device+":"+s.busy+":"+s.pending+":"+s.metrics+":"+s.message+":"+s.readable()+":"+Protocol.idle(s.state)+":"+
            prefs.getString("device_appearance_"+k,"neutral")+":"+prefs.getString(InsightStore.ICON+k,"match")+":"+
            prefs.getString(InsightStore.LOG+k,"").hashCode()+":"+prefs.getString(BackupData.CURRENT+id,"").hashCode()+":"+LocalDate.now();
    }
    @Override public void onCreate(Bundle saved){
        setTheme(Ui.light(this)?R.style.AppThemeLight:R.style.AppTheme);super.onCreate(saved);
        prefs=Store.prefs(this);page=getIntent().getStringExtra("page");
        if(!Arrays.asList("battery","chamber","info","backups").contains(page))page="sessions";
        fromMain=page.equals("sessions");
        settings=page.equals("info")||page.equals("backups");
        if(saved!=null){
            if(!settings){
                page=saved.getString("section",page);
                sessions.days=saved.getInt("days",7);
                sessions.exported=saved.getString("export","");
                weekly=saved.getBoolean("weekly");
                int[] offsets=saved.getIntArray("positions");
                if(offsets!=null&&offsets.length==positions.length)System.arraycopy(offsets,0,positions,0,positions.length);
            }
            undo=saved.getString("undo","");undoId=saved.getString("undoId","");undoTime=saved.getLong("undoTime");
        }
        backups.recoverPending(getLastNonConfigurationInstance());
        if(backups.pending!=null)page="export";
        render();
        if(getIntent().hasExtra("reminderKey")&&!key.equals(getIntent().getStringExtra("reminderKey")))toast("This reminder was for a different device.");
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);
        if(!settings){
            if(displayed>=0&&scroll.isLaidOut())positions[displayed]=scroll.getScrollY();
            b.putIntArray("positions",positions);
            b.putString("section",displayed>=0?page:page.equals("replay")?"sessions":page.equals("charging")?(weekly?"week":"battery"):"chamber");
            b.putBoolean("weekly",weekly);b.putInt("days",sessions.days);b.putString("export",sessions.exported);
        }
        b.putString("undo",undo);b.putString("undoId",undoId);b.putLong("undoTime",undoTime);
    }
    @Override public Object onRetainNonConfigurationInstance(){return backups.pending;}
    @Override protected void onResume(){super.onResume();timer.post(refresh);}
    @Override protected void onPause(){replay.pause();timer.removeCallbacks(refresh);if(pager!=null)pager.settle();super.onPause();}
    @Override protected void onActivityResult(int req,int code,Intent data){super.onActivityResult(req,code,data);if(req==1)sessions.onActivityResult(req,code,data);else backups.result(req,code,data);}
    @Override public void finish(){
        super.finish();
        if(fromMain)TabMotion.transition(this,3,getIntent().getIntExtra("_tab_from",0));
    }
    @Override public void onBackPressed(){
        if(backups.busy){toast("Please wait for the operation to finish");return;}
        if(stack.isEmpty()){if(fromMain&&displayed>0)go("sessions");else finish();return;}
        String next=stack.pop();
        if(next.equals("backups")||page.equals("autoSetup"))backups.clearDraft();
        page=next;render();
    }
    void go(String next){
        if(page.equals(next))return;
        if(sectionIndex(next)>=0||next.equals("backups"))stack.clear();
        else stack.push(page);
        page=next;render();
    }
    void parentPage(String to){stack.clear();stack.push("backups");page=to;render();}
    void render(){
        state=PeakService.snapshot(this);signature=signature(state);
        String next=InsightStore.address(this,state);
        if(!address.equals(next)){undo="";if(!address.isEmpty()&&recordId!=null)recordId="";}
        address=next;key=InsightStore.key(address);
        p=Ui.colors(this);accent=ButtonColors.text(p.action,p.bg);
        int index=sectionIndex(page);
        if(displayed>=0&&scroll.isLaidOut())positions[displayed]=scroll.getScrollY();
        if(index==1)weekly=page.equals("week");
        if(index!=0)sessions.release();
        if(!page.equals("replay"))replay.pause();
        boolean install=root==null||settings;
        if(install){
            root=col();root.setBackgroundColor(p.bg);
            root.setOnApplyWindowInsetsListener((v,in)->{
                Insets x=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(x.left,x.top,x.right,x.bottom);return in;
            });
            if(!settings){
                tabs();
                pager=new AnalyticsPager(this);
                root.addView(pager,new LinearLayout.LayoutParams(-1,0,1));
            }
        }
        scroll=Ui.scroll(this);scroll.setFillViewport(true);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        body=col();inset(body,20,index>=0?0:16,20,16);scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(settings)root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        try{
            if(backups.busy){head("Backups & restore");note(backups.progress,24);add(new ProgressBar(this),20,48);}
            else if(index==0)sessions.build(body);
            else if(page.equals("replay"))replay.draw();
            else if(backups.handles(page))backups.draw(page);
            else{
                log=InsightStore.load(this,key);part=log.current();
                housing=prefs.getString("device_appearance_"+key,"neutral");
                if(!DeviceAppearancePolicy.valid(housing))housing="neutral";
                choice=part.finish.isEmpty()?prefs.getString(InsightStore.ICON+key,"match"):part.finish;
                finish=choice.equals("match")?housing:choice;
                if(!Arrays.asList("plasma","onyx","glacier").contains(finish))finish="neutral";
                switch(page){
                    case "battery":case "week":battery(page.equals("week"));break;
                    case "charging":charging();break;
                    case "chamber":chamber();break;
                    case "history":history();break;
                    case "rotation":case "partDetails":case "partEditor":rotation.draw();break;
                    case "confirmclean":confirmClean();break;
                    case "replace":replace();break;
                    case "reminder":reminder();break;
                    case "info":hardware();break;
                    case "pickicon":case "pickbase":appearance(page.equals("pickicon"));break;
                }
            }
        }catch(Exception e){body.removeAllViews();head("Puffco+");note(message(e),20);}
        if(!settings){
            sections.setVisibility(index<0?View.GONE:View.VISIBLE);
            for(int i=0;i<sections.getChildCount();i++)sections.getChildAt(i).setSelected(i==index);
            if(index>=0)restoreScroll(positions[index]);
            pager.show(scroll,displayed,index);
            displayed=index;
        }
        if(install){nav(settings?4:3);setContentView(root);}
    }
    private void restoreScroll(int offset){
        if(offset<=0)return;
        scroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
            public void onLayoutChange(View v,int l,int t,int r,int b,int l0,int t0,int r0,int b0){
                v.removeOnLayoutChangeListener(this);
                v.scrollTo(0,offset);
            }
        });
    }
    static String message(Exception e){return e.getMessage()==null?"Unable to open this page":e.getMessage();}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void note(String s,int gap){TextView v=secondary(s);v.setLineSpacing(dp(2),1);add(v,gap,-2);}
    String date(long ms,String fmt){return DateTimeFormatter.ofPattern(fmt,Locale.UK).format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()));}
    String day(long ms){
        if(ms<=0)return "—";
        LocalDate d=Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate(),today=LocalDate.now();
        return d.equals(today)?"Today":d.equals(today.minusDays(1))?"Yesterday":date(ms,d.getYear()==today.getYear()?"d MMM":"d MMM yyyy");
    }
    String when(long t){return day(t)+", "+date(t,"HH:mm");}
    String deviceTitle(){return state.connected?DeviceLabel.readable(state.device):key.isEmpty()?"No device connected":"Saved device · Offline";}
    void mark(View v,String action){
        if(action==null||action.isEmpty())return;
        v.setTag(action);v.setFocusable(true);
        if(!(v instanceof Button)){
            TypedValue attr=new TypedValue();
            if(getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true))v.setForeground(getDrawable(attr.resourceId));
        }
        v.setOnClickListener(view->{try{click(action);}catch(Exception e){toast(message(e));}});
    }
    private void openTab(int i){
        if(i==3&&!settings){if(displayed<0)go("sessions");return;}
        String tab=new String[]{"home","curves","profiles","analytics","settings"}[i];
        TabMotion.open(this,new Intent(this,MainActivity.class).putExtra("page",tab).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),settings?4:3,i,true);
    }
    private void requireSameDevice(){
        Store.Snapshot live=PeakService.snapshot(this);
        if(key.isEmpty()||!key.equals(InsightStore.key(InsightStore.address(this,live)))||settings&&!live.connected)
            throw new IllegalStateException("Connect this device and try again.");
    }
    void change(InsightStore.Change edit){
        requireSameDevice();
        if(!PeakService.canManage(this))throw new IllegalStateException("Wait for the device to be idle before editing a chamber.");
        InsightStore.edit(this,key,l->{
            if(!l.current().id.equals(part.id))throw new IllegalStateException("Chamber changed. Open it again.");
            edit.apply(l);l.current().modified=System.currentTimeMillis();
        });
        ChamberCare.changed(this,key);
    }
    void selectedPart(){
        undo="";stack.clear();stack.push("chamber");page="rotation";render();
    }
    private void click(String id)throws Exception{
        if(backups.busy)return;
        if(id.startsWith("tab")){openTab(Integer.parseInt(id.substring(3)));return;}
        if(id.equals("back")){onBackPressed();return;}
        if(backups.handles(page)){backups.click(id);return;}
        if(id.startsWith("replay:")){replay.click(id.substring(7));return;}
        if(id.startsWith("part:")){rotation.click(id.substring(5));return;}
        if(id.startsWith("pick")){
            requireSameDevice();
            if(id.equals("pickicon")||id.equals("pickbase")){
                draftFinish=id.equals("pickicon")?choice:housing;recordId=key;go(id);
            }else{draftFinish=id.substring(4);render();}
            return;
        }
        if(id.startsWith("choose")){
            String n=id.substring(6);
            if(n.equals("Custom"))customInterval();
            else{draftPeriod=n.equals("Off")?0:Integer.parseInt(n);render();}
            return;
        }
        switch(id){
            case "allmetrics":new AppDialog.Builder(this).setTitle("Hardware metrics").setMessage(state.metrics).setNegativeButton("Close",null).show();break;
            case "savepick":
                requireSameDevice();if(!key.equals(recordId))throw new IllegalStateException("Device changed. Open the picker again.");
                if(page.equals("pickicon"))change(l->l.current().finish=draftFinish);
                prefs.edit().putString((page.equals("pickicon")?InsightStore.ICON:"device_appearance_")+key,draftFinish).apply();
                PeakWidget.updateAll(this);onBackPressed();break;
            case "refresh":
                requireSameDevice();PeakService.request(this,PeakService.METRICS,-1);break;
            case "confirmclean":requireSameDevice();recordId=key;go(id);break;
            case "clean":
                if(!key.equals(recordId))throw new IllegalStateException("Device changed. Open the chamber again.");
                undoTime=System.currentTimeMillis();undoId=part.id;
                change(l->l.current().cleans.add(undoTime));undo="clean";go("chamber");break;
            case "undo":
                change(l->{
                    if(!l.current().id.equals(undoId))throw new IllegalStateException("This record has changed.");
                    if(undo.equals("clean")&&!l.current().cleans.isEmpty()&&l.current().since()==undoTime)l.current().undo();
                    else if(undo.equals("replace")&&l.chambers.size()>1&&l.current().cleans.isEmpty()&&l.current().refits.isEmpty()&&l.lifetime(l.current())==0){
                        l.removed.add(l.current().id);l.chambers.remove(l.current());
                    }
                    else throw new IllegalStateException("This record has changed.");
                });undo="";render();break;
            case "reminder":requireSameDevice();if(!page.equals("replace"))recordId=key;draftPeriod=page.equals("replace")?period:part.interval;go(id);break;
            case "apply":
                requireSameDevice();if(!key.equals(recordId))throw new IllegalStateException("Device changed.");
                if("replace".equals(stack.peek()))period=draftPeriod;else change(l->{
                    if(l.cleaningDue()&&draftPeriod!=l.current().interval)throw new IllegalStateException("Clean this chamber before changing its interval.");
                    l.current().interval=draftPeriod;
                });
                onBackPressed();break;
            case "replace":
                requireSameDevice();recordId=key;period=part.interval;newName=log.label(part);fitted=0;go(id);break;
            case "fitted":pickDate(false);break;
            case "date":pickDate(true);break;
            case "name":editName();break;
            case "newrecord":
                if(!key.equals(recordId))throw new IllegalStateException("Device changed.");
                UsageLog.Chamber next=new UsageLog.Chamber();next.name=newName.trim();next.interval=period;
                next.fitted=fitted==0?System.currentTimeMillis():fitted;
                change(l->{
                    if(next.fitted<=Math.max(l.current().since(),l.current().lastFit())||l.chambers.size()>=1000)throw new IllegalArgumentException("Choose a date after the previous fitting and clean.");
                    if(l.current().finish.isEmpty())l.current().finish=choice;
                    next.finish=choice;
                    for(UsageLog.Use u:l.uses.values())if(u.ready>=next.fitted&&u.part.equals(l.current().id))u.part=next.id;
                    l.chambers.add(next);
                });
                undo="replace";undoId=next.id;go("chamber");break;
            default:go(id);
        }
    }
    private void hardware(){
        head("Device information");
        LinearLayout h=row(),l=col();h.addView(illustration(housing,false,true),lp(56,56));
        l.addView(single(state.connected?DeviceLabel.readable(state.device):key.isEmpty()?"No device connected":"Saved device",18,p.ink,true));
        add(l,secondary(state.connected?"Connected":"Disconnected"),4,-2);inset(l,12,0,0,0);grow(h,l);add(h,14,56);
        section("Appearance",18);
        labelValue("Device appearance",titleOf(housing),54,state.connected?"pickbase":null);line(0);
        LinearLayout r=row();grow(r,txt("Chamber icon",15,p.ink,false));
        r.addView(illustration(finish,true,false),lp(28,36));
        TextView v=txt(titleOf(choice),15,p.secondary,false);inset(v,6,0,5,0);r.addView(v);if(state.connected){r.addView(chevron(),lp(18,18));mark(r,"pickicon");}add(r,0,54);
        if(state.connected&&!state.metrics.isEmpty()&&!state.metrics.equals("Not read")){
            LinearLayout metrics=row();grow(metrics,txt("Hardware metrics",18,p.ink,true));
            metrics.addView(txt("View all",14,p.secondary,false));metrics.addView(chevron(),lp(18,18));
            mark(metrics,"allmetrics");add(metrics,10,48);
        }else section("Hardware metrics",20);
        labelValue("Firmware build",state.connected&&!state.firmware.isEmpty()?state.firmware:"—",49,null);line(0);
        String total="—";if(state.connected)for(String row:state.metrics.split("\n"))if(row.startsWith("Lifetime sessions: "))total=row.substring(19);
        labelValue("Lifetime sessions",total,49,null);line(0);
        String type=log.type==2?"3DXL":log.type==3?"3D":log.type==1?"Classic":log.type==0?"None":"—";
        labelValue("Chamber type",type,49,null);line(0);
        labelValue("Device identifier",!state.connected||state.serial.isEmpty()?"—":"•••• "+state.serial.substring(Math.max(0,state.serial.length()-4)),49,null);
        action("Refresh hardware metrics",false,"refresh",16).setEnabled(state.connected&&state.readable()&&Protocol.idle(state.state)&&!state.busy&&state.pending.isEmpty());
        String status="Readings are saved until you refresh them.";
        if(!state.connected)status="Connect your device to change its appearance or refresh readings.";
        else if(!Protocol.idle(state.state))status="Refresh is available when your device is idle.";
        else if(PeakService.METRICS.equals(state.pending))status="Refreshing hardware metrics…";
        else if(state.metrics.equals("Not read"))status="Refresh to check firmware and lifetime sessions.";
        note(status,10);
    }
    private void deviceReading(){
        UsageLog.Reading latest=log.readings.isEmpty()?null:log.readings.lastEntry().getValue();
        level=latest==null?-1:latest.level;
        LinearLayout r=row(),l=col();
        r.addView(illustration(housing,false,true),lp(42,42));
        String title=state.connected?DeviceLabel.readable(state.device):key.isEmpty()?"Connect a device":"Saved readings";
        l.addView(single(title,17,p.ink,true));
        String last=latest==null?"No readings yet":day(latest.time).equals("Today")?"Last reading at "+date(latest.time,"HH:mm"):when(latest.time);
        add(l,txt(last,13,p.secondary,false),3,-2);inset(l,10,0,0,0);grow(r,l);
        if(level>=0)r.addView(new Meter(this),lp(32,20));
        TextView val=metric(level<0?"—":level+"%",32);inset(val,8,0,0,0);r.addView(val);add(r,16,56);
    }
    private void battery(boolean week){
        deviceReading();plotHeader(week);
        BatteryPlot plot=new BatteryPlot(this,log,week,p,accent);
        add(plot,4,getResources().getConfiguration().screenHeightDp<770?132:160);
        section("Since the last full charge",16);
        long full=log.full();
        labelValue("Charged to 100%",full==0?"—":when(full),48,null);line(0);
        labelValue("Recorded sessions",full==0?"—":""+log.count(full),48,null);line(0);
        labelValue(log.rechargedSince(full)?"Below full charge":"Battery used",full==0||level<0?"—":(100-level)+"%",48,null);line(0);
        ArrayList<Integer> drop=log.drops(System.currentTimeMillis()-7*UsageLog.DAY);
        int n=drop.size();
        String median=n==0?"—":String.format(Locale.UK,"%.1f",(drop.get(n/2)+drop.get((n-1)/2))/2d).replace(".0","")+"%";
        pair("Typical drop per session",median,n==0?"Waiting for complete readings":"Median of "+n+(n==1?" session":" sessions")+" in 7 days",65);
        action("Charging history",false,"charging",16);
    }
    private void charging(){
        head("Charging history");deviceReading();section("Last 7 days",20);
        int n=0;
        for(UsageLog.Charge c:log.charges()){
            if(c.last.time<System.currentTimeMillis()-7*UsageLog.DAY)continue;
            String end=c.first.time==c.last.time?"":" – "+(day(c.first.time).equals(day(c.last.time))?date(c.last.time,"HH:mm"):when(c.last.time));
            pair(day(c.first.time),c.first.level+"%"+(end.isEmpty()?"":" → "+c.last.level+"%"),date(c.first.time,"HH:mm")+end+(c.complete?"":" · Partial"),68);line(0);n++;
        }
        note(n==0?"No charging recorded yet. Connect your device while it charges to collect readings.":"Only charges observed by Puffco+ appear here. Gaps in readings stay blank.",20);
    }
    String interval(int n){return n==0?"Off":"Every "+n+(n==1?" session":" sessions");}
    private void chamber(){
        chamberHeader();
        int count=log.sinceClean(part),limit=part.interval;
        boolean empty=key.isEmpty(),cleaned=undo.equals("clean"),fresh=undo.equals("replace");
        String since=part.cleans.isEmpty()?(part.fitted==0?"Sessions tracked":"Sessions since fitting"):"Sessions since cleaning";
        add(txt(since,17,p.ink,true),16,28);
        LinearLayout n=row();n.addView(metric(empty?"—":""+count,55));
        if(limit>0&&!empty){TextView max=txt("of "+limit,20,p.secondary,false);inset(max,9,15,0,0);n.addView(max);}
        add(n,2,65);
        FrameLayout rail=new FrameLayout(this){
            protected void onSizeChanged(int w,int h,int oldW,int oldH){
                super.onSizeChanged(w,h,oldW,oldH);
                if(getChildCount()>0)getChildAt(0).getLayoutParams().width=Math.round(w*Math.min(1f,count/(float)Math.max(1,limit)));
            }
        };
        rail.setBackground(Ui.shape(this,p.well,4,0));
        if(count>0&&limit>0){
            View fill=new View(this);fill.setBackground(Ui.shape(this,accent,4,0));
            rail.addView(fill,new FrameLayout.LayoutParams(Math.round(dp(Math.max(0,screenWidth()-40))*Math.min(1f,count/(float)limit)),-1));
        }
        add(rail,8,8);
        int left=limit-count;
        String reminder=empty?"Connect a device to begin tracking":limit==0?"Reminders off":left<=0?"Clean your chamber before starting again":"Reminder in "+left+(left==1?" session":" sessions");
        if(cleaned&&count==0)reminder="Cleaning logged "+when(part.since());
        add(secondary(reminder),8,22);
        action(cleaned?"Undo cleaning":fresh?"Undo replacement":"Mark as cleaned",undo.isEmpty(),undo.isEmpty()?"confirmclean":"undo",16).setEnabled(!empty);
        if(!empty){labelValue("My chambers",""+log.chambers.size(),52,"part:list");line(0);}
        section("This chamber",12);
        labelValue("Fitted",part.lastFit()==0?"Set date":date(part.lastFit(),"d MMM yyyy"),50,empty||!part.refits.isEmpty()?null:"fitted");line(0);
        labelValue("Recorded sessions",empty?"—":""+log.lifetime(part),50,null);line(0);
        labelValue("Last cleaned",part.cleans.isEmpty()?"—":date(part.since(),"d MMM yyyy"),50,null);line(0);
        labelValue("Reminder",empty?"—":interval(part.interval),52,empty?null:"reminder");line(0);
        jumpRow("Chamber history","history",52);
    }
    private void history(){
        head("Chamber history");chamberHeader();
        for(int i=log.chambers.size()-1;i>=0;i--){
            UsageLog.Chamber c=log.chambers.get(i);

            if(c.spare)continue;
            section(c==part?"Cleaning log":"Previous chamber",16);
            if(c!=part){pair(log.label(c),log.lifetime(c)+" sessions","Last fitted · "+day(c.lastFit()),64);line(0);}
            for(long at:c.refits.descendingSet()){pair("Fitted again",day(at),log.label(c),60);line(0);}
            for(long t:c.cleans.descendingSet()){
                Long prev=c.cleans.lower(t);
                int n=log.forPart(c,prev==null?c.fitted:prev,t);
                pair("Cleaned",day(t),n+(n==1?" session":" sessions")+(prev==null?" since fitting":" since previous clean"),65);line(0);
            }
            if(c.fitted!=0){pair("Fitted",day(c.fitted),"Tracking started",65);line(0);}
            else if(c.cleans.isEmpty())note("No cleaning logged yet.",8);
        }
    }
    private void confirmClean(){
        head("Record cleaning");chamberHeader();section("Mark this chamber as cleaned?",22);
        note("Puffco+ will log today’s clean and restart the reminder. Your session history stays intact.",7);
        labelValue(part.cleans.isEmpty()?"Tracked sessions":"Since cleaning",log.sinceClean(part)+" → 0",57,null);line(0);
        labelValue("Total sessions",""+log.lifetime(part),54,null);line(0);
        labelValue("Next reminder",part.interval==0?"Off":"In "+part.interval+" sessions",54,null);
        action("Mark as cleaned",true,"clean",24);action("Cancel",false,"back",10);
    }
    private void replace(){
        head("Replace chamber");note("The current chamber and its "+log.lifetime(part)+" recorded sessions will stay in Chamber history.",21);
        section("New chamber",24);
        labelValue("Name",newName,56,"name");line(0);
        labelValue("Fitted",fitted==0?"Today":day(fitted),56,"date");line(0);
        labelValue("Reminder",interval(period),56,"reminder");line(0);
        action("Start tracking",true,"newrecord",24);action("Cancel",false,"back",10);
    }
    private void pickDate(boolean replacement){
        Calendar now=Calendar.getInstance();
        if(!replacement&&part.fitted>0)now.setTimeInMillis(part.fitted);
        String shown=key;
        DatePickerDialog d=new DatePickerDialog(this,(v,y,m,day)->{
            if(!shown.equals(key))return;
            long at=LocalDate.of(y,m+1,day).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
            try{
                if(replacement)fitted=at;
                else change(l->{
                    UsageLog.Chamber c=l.current();
                    if(!c.refits.isEmpty()||l.due(c))throw new IllegalStateException("Fitting date locked for this chamber.");
                    if(!c.cleans.isEmpty()&&at>c.cleans.first()||l.chambers.size()>1&&at<=l.chambers.get(l.chambers.size()-2).since())
                        throw new IllegalArgumentException("Choose a date between the previous record and first clean.");
                    c.fitted=at;
                });
                render();
            }catch(Exception e){toast(message(e));}
        },now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMaxDate(System.currentTimeMillis());d.show();
    }
    private void editName(){
        EditText name=new EditText(this);
        name.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setSingleLine(true);name.setText(newName);name.setSelectAllOnFocus(true);
        editField("Chamber name",name,value->{
            if(value.isEmpty()||value.length()>24)return "Enter 1 to 24 characters";
            newName=value;return null;
        });
    }
    private void editField(String title,EditText input,java.util.function.Function<String,String> save){
        input.setContentDescription(title);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        AppDialog dialog=new AppDialog.Builder(this).setTitle(title).setView(input)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(d->{
            Button confirm=dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            confirm.setOnClickListener(v->{
                String error=save.apply(input.getText().toString().trim());
                if(error!=null){input.setError(error);return;}
                dialog.dismiss();render();
            });
            input.setOnEditorActionListener((v,id,event)->{
                if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE)return false;
                confirm.performClick();return true;
            });
            input.requestFocus();
            input.post(()->{
                if(dialog.isShowing()&&input.hasFocus()&&input.getWindowInsetsController()!=null)
                    input.getWindowInsetsController().show(WindowInsets.Type.ime());
            });
        });
        dialog.show();
    }
    private void reminder(){
        head("Cleaning reminder");note("Set how many sessions you can start before Puffco+ requires a clean. Choose Off for no limit.",21);section("Remind me after",21);
        for(String t:new String[]{"20","30","40","50","Custom","Off"}){
            boolean custom=t.equals("Custom"),off=t.equals("Off");
            boolean on=custom?!Arrays.asList(0,20,30,40,50).contains(draftPeriod):off?draftPeriod==0:draftPeriod==Integer.parseInt(t);
            LinearLayout r=row();grow(r,txt(custom?(on?"Custom · "+draftPeriod:"Custom"):off?t:t+" sessions",15,p.ink,false));
            r.addView(txt(on?"✓":"",18,p.secondary,false));r.setSelected(on);add(r,0,53);mark(r,"choose"+t);line(0);
        }
        note(getSystemService(NotificationManager.class).areNotificationsEnabled()?"The current session can finish. Mark your chamber as cleaned to start another.":"Phone notifications are off. The cleaning limit still applies in Puffco+.",18);
        action("Done",true,"apply",18);
    }
    private void customInterval(){
        EditText input=new EditText(this);
        input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_NUMBER);input.setHint("1–999");
        editField("Sessions between reminders",input,value->{
            try{
                int count=Integer.parseInt(value);
                if(count>=1&&count<=999){draftPeriod=count;return null;}
            }catch(NumberFormatException ignored){}
            return "Enter 1 to 999 sessions";
        });
    }
}
