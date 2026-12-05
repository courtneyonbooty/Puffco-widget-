package com.zeus.peakwidget;
import java.util.*;
public final class LightingPolicyTest {
 static int checks;static void ok(boolean value){checks++;if(!value)throw new AssertionError("Master lighting "+checks);}
 static final byte[] NORMAL={90,100,110,120};
 static final class Fake implements LightingPolicy.Io {
  Map<String,byte[]> values=new HashMap<>();ArrayList<String> writes=new ArrayList<>();boolean reject,active=true;int failAt=-1,expireAt=-1;LightingPolicy race;
  Fake(boolean on,boolean lantern){values.put(LightingPolicy.STEALTH,new byte[]{(byte)(on?1:0)});values.put(LightingPolicy.BRIGHTNESS,on?new byte[4]:NORMAL.clone());values.put(DeviceLights.REMAINING,DeviceLights.seconds(lantern?600:0));}
  public boolean active(){return active;}
  public byte[] read(String p){return values.get(p).clone();}
  public void write(String p,byte[] b){ok(p.equals(LightingPolicy.STEALTH)||p.equals(LightingPolicy.BRIGHTNESS)||p.equals(DeviceLights.COMMAND));writes.add(p);if(writes.size()==failAt)throw new IllegalStateException("transport failure");if(!reject){values.put(p,b.clone());if(p.equals(DeviceLights.COMMAND))values.put(DeviceLights.REMAINING,DeviceLights.seconds(0));}if(race!=null){race.request(false);race=null;}if(writes.size()==expireAt)active=false;}
 }
 static boolean fails(LightingPolicy p,Fake io,byte[] restore){try{p.reconcile(io,restore);return false;}catch(Exception expected){return true;}}
 public static void main(String[] args)throws Exception{
  for(int state:new int[]{0,5,7,8,9,10,11}){
   LightingPolicy p=new LightingPolicy(false);Fake io=new Fake(false,true);int old=p.revision();p.request(true);ok(!p.allows(old));p.reconcile(io,NORMAL);
   ok(io.values.get(LightingPolicy.STEALTH)[0]==1);ok(Arrays.equals(io.values.get(LightingPolicy.BRIGHTNESS),new byte[4]));ok(io.writes.equals(Arrays.asList(LightingPolicy.STEALTH,DeviceLights.COMMAND,LightingPolicy.BRIGHTNESS)));
   io.writes.clear();p.reconcile(io,NORMAL);ok(io.writes.isEmpty());int token=p.revision();p.request(false);ok(!p.allows(token));p.reconcile(io,NORMAL);ok(io.values.get(LightingPolicy.STEALTH)[0]==0);ok(Arrays.equals(io.values.get(LightingPolicy.BRIGHTNESS),NORMAL));ok(io.writes.equals(Arrays.asList(LightingPolicy.BRIGHTNESS,LightingPolicy.STEALTH)));
   io.writes.clear();p.reconcile(io,NORMAL);ok(io.writes.isEmpty());
  }
  for(boolean desired:new boolean[]{false,true})for(int at=1;at<=(desired?3:2);at++){
   LightingPolicy p=new LightingPolicy(desired);Fake io=new Fake(!desired,desired);io.failAt=at;ok(fails(p,io,NORMAL));ok(io.writes.size()==at);ok(p.requested()==desired);
   io=new Fake(!desired,desired);io.expireAt=at;p.reconcile(io,NORMAL);ok(io.writes.size()==at);
  }
  LightingPolicy p=new LightingPolicy(true);Fake io=new Fake(false,false);io.reject=true;ok(fails(p,io,NORMAL));ok(!p.allows(p.revision()));
  io=new Fake(false,false);io.values.put(LightingPolicy.BRIGHTNESS,new byte[]{1});ok(fails(p,io,NORMAL)&&io.writes.isEmpty());
  io=new Fake(false,false);io.values.put(DeviceLights.REMAINING,DeviceLights.seconds(Float.NaN));ok(fails(p,io,NORMAL)&&io.writes.isEmpty());
  io=new Fake(false,false);io.race=p;p.reconcile(io,NORMAL);ok(io.writes.size()==1&&!p.requested());
  p=new LightingPolicy(false);io=new Fake(true,false);p.reconcile(io,null);ok(io.writes.equals(Arrays.asList(LightingPolicy.STEALTH)));ok(Arrays.equals(io.values.get(LightingPolicy.BRIGHTNESS),new byte[4]));
  io=new Fake(true,false);io.active=false;p.reconcile(io,NORMAL);ok(io.writes.isEmpty());
  StealthRecovery recovery=new StealthRecovery(false);ok(!recovery.begin(false,false,1,1,5,0));ok(recovery.begin(true,false,1,1,5,0));ok(!recovery.begin(true,false,1,1,5,0));ok(recovery.begin(true,false,1,1,7,0));recovery.failed();
  ok(recovery.retryRequired());ok(!recovery.begin(true,false,2,1,5,0));ok(!recovery.begin(false,false,2,1,5,0));ok(recovery.begin(false,true,2,2,5,0));recovery.confirmed();ok(!recovery.retryRequired());
  recovery=new StealthRecovery(true);ok(!recovery.begin(true,false,99,0,5,3));ok(recovery.begin(true,true,99,1,5,3));
  System.out.println("PASS: "+checks+" Stealth precedence, bounded reconnect recovery, failure-at-each-write, stale session, missing backup and no redundant write checks");
 }
}
