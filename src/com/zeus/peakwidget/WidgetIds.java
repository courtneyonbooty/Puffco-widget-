package com.zeus.peakwidget;

/** Joins the instance ids of several widget providers without duplicates. */
final class WidgetIds {
 static int[] merge(int[] first,int[] second){
  int[] a=first==null?new int[0]:first,b=second==null?new int[0]:second;
  int[] out=new int[a.length+b.length];int n=0;
  for(int id:a)if(!has(out,n,id))out[n++]=id;
  for(int id:b)if(!has(out,n,id))out[n++]=id;
  return java.util.Arrays.copyOf(out,n);
 }
 private static boolean has(int[] ids,int n,int id){for(int i=0;i<n;i++)if(ids[i]==id)return true;return false;}
 private WidgetIds(){}
}
