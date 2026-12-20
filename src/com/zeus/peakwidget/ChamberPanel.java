package com.zeus.peakwidget;

import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;

/** Rotation is a history of physical fittings, never a hardware identification guess. */
final class ChamberPanel {
    private final InsightsActivity a;
    private String key="",selected="",original="",choice;
    private long revision;
    private EditText name,limit;
    private final String[] finishes={"match","onyx","plasma","glacier"};
    private final ArrayList<LinearLayout> icons=new ArrayList<>();
    ChamberPanel(InsightsActivity activity){a=activity;}
    private UsageLog.Chamber chosen(){return a.log.find(selected);}
    private String finish(UsageLog.Chamber c){
        String k=c.finish;
        if(k.isEmpty())k=c==a.part?a.choice:"match";
        if(k.equals("match"))k=a.housing;
        return Arrays.asList("onyx","plasma","glacier").contains(k)?k:"neutral";
    }
    private String caption(UsageLog.Chamber c){
        return a.chamberLabel(c,finish(c));
    }
    private String remaining(UsageLog.Chamber c){
        int left=c.interval-a.log.sinceClean(c);
        return c.interval==0?"Reminders off":left<=0?"Cleaning due":left==1?"1 session left":left+" sessions left";
    }
    private void partRow(UsageLog.Chamber c,boolean large){
        LinearLayout r=a.row(),labels=a.col();
        r.addView(a.illustration(finish(c),true,false),a.lp(large?64:44,large?84:58));
        labels.addView(a.single(caption(c),large?18:16,a.p.ink,true));
        String sub=c==a.part?"Fitted · "+a.deviceTitle():a.log.sinceClean(c)+(c.interval==0?" sessions":" of "+c.interval)+" · "+remaining(c);
        a.add(labels,a.single(sub,13,a.p.secondary,false),4,-2);
        a.inset(labels,12,0,4,0);a.grow(r,labels);
        if(!large){
            r.addView(a.txt(a.log.lifetime(c)+" total",13,a.p.secondary,false));r.addView(a.chevron(),a.lp(18,18));
            a.mark(r,"part:view:"+c.id);
        }else if(a.page.equals("rotation")){
            Button b=a.button("Edit",false,"part:edit");b.setEnabled(PeakService.canManage(a));r.addView(b);
        }
        a.add(r,large?14:0,large?90:78);
    }
    void draw(){
        if(a.key.isEmpty()||!key.equals(a.key))throw new IllegalStateException("Device changed. Open My chambers again.");
        boolean idle=PeakService.canManage(a);
        if(a.page.equals("partEditor")){editor();return;}
        if(a.page.equals("partDetails")){
            UsageLog.Chamber c=chosen();a.head("Chamber history");partRow(c,true);
            a.labelValue("Since cleaning",""+a.log.sinceClean(c),50,null);a.line(0);
            a.labelValue("Lifetime sessions",""+a.log.lifetime(c),50,null);a.line(0);
            a.labelValue("Reminder",a.interval(c.interval),50,null);
            if(c!=a.part){
                if(a.log.due(c))a.note("Clean this chamber before starting another session with it.",8);
                a.action("Switch chamber",true,"part:switch",15).setEnabled(idle);
            }
            a.action("Edit chamber",false,"part:edit",10).setEnabled(idle);
            if(!idle)a.note("Wait for the device to be idle to edit or switch chambers.",8);
            a.section("Activity",20);
            TreeMap<Long,String> events=new TreeMap<>();
            if(c.fitted>0)events.put(c.fitted,"First fitted");
            for(long t:c.refits)events.put(t,"Fitted again");
            for(long t:c.cleans)events.put(t,"Cleaned");
            if(events.isEmpty())a.note("No dates recorded yet.",8);
            for(Map.Entry<Long,String> e:events.descendingMap().entrySet()){
                a.labelValue(e.getValue(),a.when(e.getKey()),50,null);a.line(0);
            }
            return;
        }
        UsageLog.Chamber c=a.part;
        a.head("My chambers");
        LinearLayout title=(LinearLayout)a.body.getChildAt(0);
        Button add=a.button("+",false,"part:add");add.setTextSize(24);add.setContentDescription("Add chamber");
        add.setEnabled(idle);title.addView(add,a.lp(48,48));
        partRow(c,true);
        a.section("Sessions since cleaning",13);
        int n=a.log.sinceClean(c);
        LinearLayout numbers=a.row();numbers.addView(a.metric(""+n,52));
        if(c.interval>0){TextView of=a.txt("of "+c.interval,19,a.p.secondary,false);a.inset(of,9,12,0,0);numbers.addView(of);}
        a.add(numbers,2,63);
        if(c.interval>0){
            FrameLayout rail=new FrameLayout(a);rail.setBackground(Ui.shape(a,a.p.well,4,0));
            View bar=new View(a);bar.setBackground(Ui.shape(a,a.accent,4,0));rail.addView(bar,new FrameLayout.LayoutParams(0,-1));
            rail.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                int width=Math.round((r-l)*Math.min(1f,(float)n/c.interval));
                if(bar.getLayoutParams().width!=width)bar.setLayoutParams(new FrameLayout.LayoutParams(width,-1));
            });
            a.add(rail,6,7);
        }
        a.note(remaining(c)+" · "+a.log.lifetime(c)+(a.log.lifetime(c)==1?" lifetime session":" lifetime sessions"),9);
        if(!idle)a.note("Wait for the device to be idle before switching or cleaning.",10);
        else a.action("Mark as cleaned",true,"confirmclean",14).setEnabled(n>0);
        a.labelValue("Last cleaned",c.cleans.isEmpty()?"—":a.day(c.since()),54,"part:view:"+c.id);a.line(0);
        a.section("Other chambers",16);
        for(UsageLog.Chamber other:a.log.chambers)if(other!=c){partRow(other,false);a.line(0);}
        a.note(a.log.chambers.size()>1?"Tap a chamber to switch or view its history.":"Use + to add a chamber. Each chamber keeps its own history.",12);
    }
    private EditText field(String label,String initial,boolean numeric){
        a.add(a.secondary(label),14,-2);
        EditText input=new EditText(a);input.setContentDescription(label);input.setSingleLine(true);
        input.setInputType(numeric?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(numeric?3:24)});
        input.setTextSize(16);input.setTextColor(a.p.ink);input.setHintTextColor(a.p.secondary);
        input.setBackground(Ui.shape(a,a.p.well,12,a.p.line));a.inset(input,12,0,12,0);
        input.setText(initial);input.setSelectAllOnFocus(true);a.add(input,6,52);return input;
    }
    private void highlight(){
        for(int i=0;i<icons.size();i++){
            boolean on=choice.equals(finishes[i]);LinearLayout v=icons.get(i);v.setSelected(on);
            v.setBackground(Ui.shape(a,a.p.well,12,on?a.p.ink:a.p.line));
            ((TextView)v.getChildAt(1)).setText((on?"✓ ":"")+(i==0?"Match":a.titleOf(finishes[i])));
        }
    }
    private void editor(){
        UsageLog.Chamber c=selected.isEmpty()?null:chosen();
        a.head(c==null?"Add chamber":"Edit chamber");
        name=field("Chamber name",c==null?"":c.name,false);
        name.setHint("e.g. Travel");name.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        a.section("Chamber icon",14);LinearLayout grid=a.row();icons.clear();
        for(int i=0;i<finishes.length;i++){
            String k=finishes[i];
            LinearLayout item=a.col();item.setGravity(Gravity.CENTER);
            item.addView(a.illustration(k,true,false),a.lp(39,58));
            item.addView(a.txt("",12,a.p.ink,false));icons.add(item);
            item.setContentDescription(i==0?"Match device":a.titleOf(k));
            a.mark(item,"part:icon:"+k);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);if(i>0)lp.leftMargin=a.dp(5);grid.addView(item,lp);
        }
        highlight();a.add(grid,8,94);
        limit=field("Cleaning interval in sessions",c==null?"40":String.valueOf(c.interval),true);
        limit.setImeOptions(EditorInfo.IME_ACTION_DONE);
        boolean due=c!=null&&a.log.due(c);
        limit.setEnabled(!due);
        a.note(due?"Mark this chamber as cleaned before changing its limit.":"Choose 1–999 sessions, or enter 0 to turn reminders off.",8);
        Button save=a.action(c==null?"Add chamber":"Save",true,"part:save",18);
        limit.setOnEditorActionListener((v,id,e)->{if(id!=EditorInfo.IME_ACTION_DONE)return false;save.performClick();return true;});
        a.action("Cancel",false,"back",10);
        if(c==null)name.post(()->{if(name.isAttachedToWindow()&&name.requestFocus()&&name.getWindowInsetsController()!=null)name.getWindowInsetsController().show(WindowInsets.Type.ime());});
    }
    private void check(){
        if(!key.equals(a.key)||!original.equals(a.part.id)||!PeakService.canManage(a))
            throw new IllegalStateException("Device or session changed. Open My chambers again.");
    }
    void click(String id){
        if(id.equals("list")){key=a.key;selected="";a.go("rotation");return;}
        if(!key.equals(a.key))throw new IllegalStateException("Open the chamber list again.");
        if(id.startsWith("view:")){selected=id.substring(5);a.go("partDetails");return;}
        if(id.startsWith("icon:")){choice=id.substring(5);highlight();return;}
        if(id.equals("edit")||id.equals("add")){
            original=a.part.id;check();
            UsageLog.Chamber c=id.equals("add")?null:a.page.equals("rotation")?a.part:chosen();
            selected=c==null?"":c.id;revision=c==null?0:c.modified;
            choice=c==null?"match":c.finish.isEmpty()?c==a.part?a.choice:"match":c.finish;
            a.go("partEditor");return;
        }
        if(id.equals("save")){
            check();String label=name.getText().toString().trim();
            if(label.isEmpty()){name.setError("Enter a name");name.requestFocus();return;}
            if(!limit.getText().toString().matches("[0-9]{1,3}")){limit.setError("Enter 0 to 999");limit.requestFocus();return;}
            int every=Integer.parseInt(limit.getText().toString());
            String[] saved={selected};
            a.change(l->{
                for(UsageLog.Chamber other:l.chambers)if(!other.id.equals(selected)&&label.equalsIgnoreCase(other.name))
                    throw new IllegalArgumentException("Use a different name for this chamber.");
                UsageLog.Chamber c;
                if(selected.isEmpty()){
                    if(l.chambers.size()>=1000)throw new IllegalStateException("Chamber history is full.");
                    c=new UsageLog.Chamber();
                    // An unfitted spare has no fitting window. It must never become current by being added.
                    c.id=UUID.randomUUID().toString();c.spare=true;l.chambers.add(0,c);saved[0]=c.id;
                }else{
                    c=l.find(selected);
                    if(c.modified!=revision||l.due(c)&&every!=c.interval)throw new IllegalStateException("Record changed. Review the chamber again.");
                }
                c.name=label;c.finish=choice;c.interval=every;c.modified=System.currentTimeMillis();
            });
            selected=saved[0];
            if(name.getWindowInsetsController()!=null)name.getWindowInsetsController().hide(WindowInsets.Type.ime());
            a.onBackPressed();
            if(a.page.equals("rotation")&&!selected.equals(a.part.id))a.go("partDetails");
            return;
        }
        if(id.equals("switch")){
            original=a.part.id;check();UsageLog.Chamber d=chosen();
            String target=d.id,peer=key,current=original;long stamp=d.modified;
            new AppDialog.Builder(a).setTitle("Switch to "+caption(d)+"?")
                .setMessage("Confirm you’ve fitted this chamber. Its "+a.log.sinceClean(d)+" sessions since cleaning will carry over."+
                    (a.log.due(d)?" Starts will stay locked until you clean it.":""))
                .setNegativeButton("Cancel",null).setPositiveButton("Fitted, switch",(dialog,which)->{
                    try{
                        if(!peer.equals(a.key)||!current.equals(a.part.id))throw new IllegalStateException("Device changed.");
                        a.change(l->{
                            if(l.find(target).modified!=stamp)throw new IllegalStateException("Chamber changed. Review it again.");
                            if(l.current().finish.isEmpty())l.current().finish=a.choice;
                            l.fit(target,System.currentTimeMillis());
                        });
                        a.selectedPart();
                    }catch(Exception e){a.toast(InsightsActivity.message(e));}
                }).show();
        }
    }
}
