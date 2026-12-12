package com.zeus.peakwidget;

/** Joins the instance ids of several widget providers without duplicates. */
final class WidgetIds {
 static int[] merge(int[]... providers){
  int length=0;
  for(int[] ids:providers)if(ids!=null)length+=ids.length;
  int[] out=new int[length];int n=0;
  for(int[] ids:providers)if(ids!=null)for(int id:ids)if(!has(out,n,id))out[n++]=id;
  return java.util.Arrays.copyOf(out,n);
 }
 static boolean contains(int[] ids,int id){return ids!=null&&has(ids,ids.length,id);}
 private static boolean has(int[] ids,int n,int id){for(int i=0;i<n;i++)if(ids[i]==id)return true;return false;}
 private WidgetIds(){}
}
