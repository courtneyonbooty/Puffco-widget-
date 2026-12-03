package com.zeus.peakwidget;
public final class ProfileSyncPolicyTest {
 static int n;static void check(boolean x){n++;if(!x)throw new AssertionError("Profile sync "+n);}
 public static void main(String[] a){ProfileSyncPolicy p=new ProfileSyncPolicy();check(p.due(0,5,0,false));p.refreshed(0,0);check(!p.due(119999,5,0,false));check(p.due(120000,5,0,false));check(p.due(1,5,1,false));for(int s:new int[]{3,4,7,8,9,13})check(!p.due(999999,s,0,false));check(!p.due(120000,5,0,true));p.refreshed(120000,1);check(!p.due(120001,6,1,false));check(p.due(240000,6,1,false));p.reset();check(p.due(240001,5,1,false));System.out.println("PASS: "+n+" automatic profile refresh cadence, selection, active/busy and reset checks");}
}
