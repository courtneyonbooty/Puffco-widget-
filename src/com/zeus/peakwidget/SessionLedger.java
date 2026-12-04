package com.zeus.peakwidget;
import java.util.*;
/** Observed heat-session accounting, independent of commands or display animations. */
final class SessionLedger {
 static final int LIMIT=2000;
 static final class Entry {String id=UUID.randomUUID().toString(),device="",profile="",curveId="",curveName="",outcome="Observed heating";long started,ready,ended,observedMs;float peak=Float.NaN;boolean counted;String label(){return curveName.isEmpty()?profile:curveName;}Entry copy(){Entry e=new Entry();e.id=id;e.device=device;e.profile=profile;e.curveId=curveId;e.curveName=curveName;e.outcome=outcome;e.started=started;e.ready=ready;e.ended=ended;e.observedMs=observedMs;e.peak=peak;e.counted=counted;return e;}}
 final ArrayList<Entry> entries=new ArrayList<>();Entry open;private boolean idleSeen;private long lastMono=-1;private String peer="";
 synchronized boolean observe(String address,String device,String profile,int state,float temp,long wall,long mono){boolean important=false;if(!peer.equals(address)){important=finish(wall,"Device changed");peer=address;idleSeen=false;lastMono=-1;}
 if(Protocol.idle(state)||state==3||state==4){important|=finish(wall,open!=null&&open.counted?"Ended":"Ready not observed · not counted");idleSeen=true;lastMono=mono;return important;}
 if(!Protocol.active(state)){lastMono=mono;return false;}
 if(open==null&&idleSeen){open=new Entry();open.started=wall;open.device=device;open.profile=profile;entries.add(open);while(entries.size()>LIMIT)entries.remove(0);important=true;lastMono=mono;}
 if(open!=null){if(lastMono>=0&&mono>=lastMono&&mono-lastMono<=5000)open.observedMs+=mono-lastMono;if(Float.isFinite(temp)&&temp>=0&&temp<=450)open.peak=Float.isFinite(open.peak)?Math.max(open.peak,temp):temp;if(state==8&&!open.counted){open.counted=true;open.ready=wall;open.outcome="In progress";important=true;}if(state==9)open.outcome=open.counted?"Finishing":"Partial observation · not counted";}
 idleSeen=false;lastMono=mono;return important;}
 synchronized boolean attachCurve(String id,String name){if(open==null||!open.curveId.isEmpty()||id==null||id.isEmpty()||id.length()>80||name==null||name.isEmpty()||name.length()>64)return false;open.curveId=id;open.curveName=name;return true;}
 synchronized boolean finish(long wall,String reason){if(open==null)return false;open.ended=Math.max(open.started,wall);open.outcome=reason;open=null;lastMono=-1;return true;}
 synchronized void disconnected(long wall){finish(wall,"Interrupted connection");idleSeen=false;lastMono=-1;peer="";}
 synchronized ArrayList<Entry> copy(){ArrayList<Entry> out=new ArrayList<>();for(Entry e:entries)out.add(e.copy());return out;}
 synchronized void clear(){entries.clear();open=null;idleSeen=false;lastMono=-1;peer="";}
}
