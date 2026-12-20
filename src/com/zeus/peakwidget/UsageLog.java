package com.zeus.peakwidget;

import java.util.*;
import org.json.*;

/** One physical device. All times are UTC epoch millis. No connection names or commands. */
final class UsageLog {
    static final long DAY=86400000L, GAP=155000L;
    static final int MAX_SAMPLES=26000;
    static final class Reading {
        final long time,run;
        final int level,charging;
        Reading(long t,int l,int ch,long id){time=t;level=l;charging=ch;run=id;}
        boolean follows(Reading prev){
            return prev!=null&&run==prev.run&&time>prev.time&&time-prev.time<=GAP;
        }
    }
    static final class Use {
        String id,part="";
        long start,ready,end;
        Use(String key,long start,long ready,long end){id=key;this.start=start;this.ready=ready;this.end=end;}
    }
    static final class Chamber {
        String id=UUID.randomUUID().toString(),name="";
        long fitted,modified;
        String finish="";
        boolean spare;
        final TreeSet<Long> refits=new TreeSet<>();
        long lastFit(){return refits.isEmpty()?fitted:Math.max(fitted,refits.last());}
        int interval=40;
        final TreeSet<Long> cleans=new TreeSet<>();
        final TreeSet<Long> undone=new TreeSet<>();
        long since(){return cleans.isEmpty()?fitted:cleans.last();}
        void undo(){if(!cleans.isEmpty())undone.add(cleans.pollLast());}
    }
    static final class Charge {
        Reading first,last;
        boolean complete;
        Charge(Reading sample){first=last=sample;}
    }
    final TreeMap<Long,Reading> readings=new TreeMap<>();
    final Map<String,Use> uses=new LinkedHashMap<>();
    final ArrayList<Chamber> chambers=new ArrayList<>();
    final HashSet<String> removed=new HashSet<>();
    int type=-1;
    long typeAt;
    UsageLog(){chambers.add(initial());}
    private Chamber initial(){Chamber c=new Chamber();c.id="initial";return c;}
    Chamber find(String key){
        for(Chamber c:chambers)if(c.id.equals(key))return c;
        throw new IllegalStateException("Chamber changed. Open the list again.");
    }
    Chamber current(){
        Chamber latest=null;
        for(Chamber c:chambers)if(!c.spare&&(latest==null||c.lastFit()>=latest.lastFit()))latest=c;
        check(latest!=null);
        return latest;
    }
    // A v1 record without a chamber ID belongs to its original fitting window.
    // Fitting a saved chamber never changes those windows.
    int forPart(Chamber c,long from,long until){
        if(c.spare)return 0;
        int index=chambers.indexOf(c);
        long end=index+1<chambers.size()?chambers.get(index+1).fitted:Long.MAX_VALUE;
        int n=0;
        for(Use u:uses.values())if(u.ready>=from&&u.ready<until&&
            (u.part.isEmpty()?u.ready>=c.fitted&&u.ready<end:c.id.equals(u.part)))n++;
        return n;
    }
    int sinceClean(Chamber c){return forPart(c,c.since(),Long.MAX_VALUE);}
    int lifetime(Chamber c){return forPart(c,0,Long.MAX_VALUE);}
    boolean due(Chamber c){return c.interval>0&&sinceClean(c)>=c.interval;}
    void fit(String id,long now){
        Chamber target=find(id);
        if(target==current())return;
        check(now>current().lastFit()&&now>target.since()&&target.refits.size()<10000);
        if(target.spare){
            chambers.remove(target);target.spare=false;target.fitted=now;chambers.add(target);
        }else target.refits.add(now);
        target.modified=now;
    }
    String label(Chamber c){
        if(!c.name.isEmpty())return c.name;
        if(c!=current())return "Chamber";
        return type==2?"3DXL":type==3?"3D":type==1?"Classic":"Chamber";
    }
    int count(long from,long until){
        int n=0;
        for(Use u:uses.values())if(u.ready>=from&&u.ready<until)n++;
        return n;
    }
    int count(long from){return count(from,Long.MAX_VALUE);}
    boolean cleaningDue(){
        Chamber c=current();
        return due(c);
    }
    boolean addUse(String id,long start,long ready){
        if(uses.containsKey(id))return false;
        Use use=new Use(id,start,ready,0);use.part=current().id;uses.put(id,use);
        return true;
    }
    void record(Reading r){
        if(r.level<0||r.level>100)return;
        readings.put(r.time,r);
        while(readings.size()>MAX_SAMPLES||(!readings.isEmpty()&&readings.firstKey()<r.time-8*DAY))readings.pollFirstEntry();
    }
    // Full charge is an observed event. Missing readings cannot start or complete a charge.
    long full(){
        long full=0;Reading prev=null;
        for(Reading r:readings.values()){
            if(r.level==100&&(prev==null||prev.level<100||!r.follows(prev)))full=r.time;
            prev=r;
        }
        return full;
    }
    boolean rechargedSince(long full){
        if(full==0)return false;
        int last=100;
        for(Reading r:readings.tailMap(full,false).values()){
            if(r.level>last)return true;
            last=r.level;
        }
        return false;
    }
    List<Charge> charges(){
        ArrayList<Charge> out=new ArrayList<>();Charge active=null;
        for(Reading r:readings.values()){
            if(active!=null&&(!r.follows(active.last)||r.charging<0||r.level<active.last.level))active=null;
            if(active!=null){
                active.last=r;
                if(r.charging==0||r.level==100){active.complete=true;active=null;}
            }else if(r.charging==1&&r.level<100){active=new Charge(r);out.add(active);}
        }
        Collections.reverse(out);
        return out;
    }
    // Pair the nearest readings bracketing each complete session. Never share a discharge
    // interval across two sessions, a missing sample, a reconnection or a charging period.
    ArrayList<Integer> drops(long since){
        ArrayList<Integer> drops=new ArrayList<>();
        TreeMap<Long,Long> starts=new TreeMap<>();
        for(Use u:uses.values())starts.put(u.start,u.end);
        for(Use u:uses.values()){
            if(u.start<since||u.end<=u.start)continue;
            Map.Entry<Long,Reading> a=readings.floorEntry(u.start),b=readings.ceilingEntry(u.end);
            if(a==null||b==null||u.start-a.getKey()>GAP||b.getKey()-u.end>GAP)continue;
            Map.Entry<Long,Long> previous=starts.lowerEntry(u.start);
            if(previous!=null&&(previous.getValue()>a.getKey()||previous.getKey()>=a.getKey()))continue;
            Long next=starts.higherKey(u.start);
            if(next!=null&&next<b.getKey())continue;
            Reading prev=null;boolean ok=true;
            for(Reading r:readings.subMap(a.getKey(),true,b.getKey(),true).values()){
                if(r.charging!=0||prev!=null&&(!r.follows(prev)||r.level>prev.level)){ok=false;break;}
                prev=r;
            }
            if(ok)drops.add(a.getValue().level-b.getValue().level);
        }
        Collections.sort(drops);
        return drops;
    }
    JSONObject json() throws JSONException{
        JSONObject o=new JSONObject().put("type",type).put("typeAt",typeAt);
        JSONArray samples=new JSONArray(),records=new JSONArray(),parts=new JSONArray();
        for(Reading r:readings.values())samples.put(new JSONArray().put(r.time).put(r.level).put(r.charging).put(r.run));
        for(Use u:uses.values())records.put(new JSONArray().put(u.id).put(u.start).put(u.ready).put(u.end).put(u.part));
        for(Chamber c:chambers)parts.put(new JSONObject().put("id",c.id).put("name",c.name)
            .put("spare",c.spare).put("finish",c.finish).put("refits",new JSONArray(c.refits))
            .put("fitted",c.fitted).put("modified",c.modified).put("interval",c.interval)
            .put("cleans",new JSONArray(c.cleans)).put("undone",new JSONArray(c.undone)));
        return o.put("samples",samples).put("uses",records).put("chambers",parts).put("removed",new JSONArray(removed));
    }
    static void check(boolean ok){if(!ok)throw new IllegalArgumentException("Invalid tracking record");}
    static long time(long t){check(t>=0&&t<=32503680000000L);return t;}
    static String id(String s){check(s.matches("[a-zA-Z0-9_-]{1,80}"));return s;}
    static UsageLog read(JSONObject o)throws JSONException{
        UsageLog log=new UsageLog();log.chambers.clear();
        log.type=o.getInt("type");check(log.type>=-1&&log.type<=3);log.typeAt=time(o.getLong("typeAt"));
        JSONArray samples=o.getJSONArray("samples"),uses=o.getJSONArray("uses"),parts=o.getJSONArray("chambers"),deleted=o.getJSONArray("removed");
        check(samples.length()<=MAX_SAMPLES&&uses.length()<=100000&&parts.length()>0&&parts.length()<=1000);
        for(int i=0;i<samples.length();i++){
            JSONArray a=samples.getJSONArray(i);
            Reading r=new Reading(time(a.getLong(0)),a.getInt(1),a.getInt(2),time(a.getLong(3)));
            check(r.level>=0&&r.level<=100&&r.charging>=-1&&r.charging<=1);
            log.readings.put(r.time,r);
        }
        for(int i=0;i<uses.length();i++){
            JSONArray a=uses.getJSONArray(i);
            Use u=new Use(id(a.getString(0)),time(a.getLong(1)),time(a.getLong(2)),time(a.getLong(3)));
            check(u.ready>=u.start&&(u.end==0||u.end>=u.ready));
            if(a.length()>4&&!a.getString(4).isEmpty())u.part=id(a.getString(4));
            log.uses.put(u.id,u);
        }
        for(int i=0;i<deleted.length();i++)log.removed.add(id(deleted.getString(i)));
        HashSet<String> ids=new HashSet<>();long previous=0;
        for(int i=0;i<parts.length();i++){
            JSONObject a=parts.getJSONObject(i);
            Chamber c=new Chamber();c.id=id(a.getString("id"));c.name=a.getString("name");
            c.fitted=time(a.getLong("fitted"));c.modified=time(a.getLong("modified"));c.interval=a.getInt("interval");
            check(c.fitted>=previous&&ids.add(c.id)&&!log.removed.contains(c.id)&&c.name.length()<=32&&c.interval>=0&&c.interval<=999);
            c.spare=a.optBoolean("spare",false);check(!c.spare||c.fitted==0);
            c.finish=a.optString("finish","");
            check(Arrays.asList("","match","plasma","onyx","glacier").contains(c.finish));
            if(a.has("refits")){
                JSONArray fits=a.getJSONArray("refits");check(fits.length()<=10000);
                for(int j=0;j<fits.length();j++){
                    long t=time(fits.getLong(j));check(t>=c.fitted);c.refits.add(t);
                }
            }
            previous=c.fitted;
            JSONArray clean=a.getJSONArray("cleans"),undo=a.getJSONArray("undone");
            for(int j=0;j<clean.length();j++)c.cleans.add(time(clean.getLong(j)));
            for(int j=0;j<undo.length();j++)c.undone.add(time(undo.getLong(j)));
            c.cleans.removeAll(c.undone);
            if(c.spare)check(c.refits.isEmpty()&&c.cleans.isEmpty());
            log.chambers.add(c);
        }
        log.current();
        for(Use use:log.uses.values())check(use.part.isEmpty()||ids.contains(use.part));
        return log;
    }
    void merge(UsageLog other){
        for(Reading r:other.readings.values())readings.putIfAbsent(r.time,r);
        if(!readings.isEmpty())record(readings.lastEntry().getValue());
        for(Use u:other.uses.values()){
            Use old=uses.get(u.id);
            if(old==null||old.end==0)uses.put(u.id,u);
        }
        if(other.typeAt>typeAt){type=other.type;typeAt=other.typeAt;}
        removed.addAll(other.removed);
        HashMap<String,Chamber> all=new HashMap<>();
        for(Chamber c:chambers)all.put(c.id,c);
        for(Chamber c:other.chambers){
            Chamber mine=all.get(c.id);
            if(mine==null){all.put(c.id,c);continue;}
            if(mine.spare&&!c.spare){mine.spare=false;mine.fitted=c.fitted;}
            mine.refits.addAll(c.refits);check(mine.refits.size()<=10000);
            mine.cleans.addAll(c.cleans);mine.undone.addAll(c.undone);mine.cleans.removeAll(mine.undone);
            if(c.modified>mine.modified){mine.interval=c.interval;mine.name=c.name;mine.finish=c.finish;if(!c.spare)mine.fitted=c.fitted;mine.modified=c.modified;}
        }
        chambers.clear();for(Chamber c:all.values())if(!removed.contains(c.id))chambers.add(c);
        chambers.sort(Comparator.comparingLong((Chamber c)->c.spare?-1:c.fitted).thenComparingLong(c->c.modified));
        check(!chambers.isEmpty()&&uses.size()<=100000&&chambers.size()<=1000);
        for(Use use:uses.values())if(removed.contains(use.part))use.part="";
    }
}
