package com.zeus.peakwidget;

public final class WidgetIdsTest {
 static int checks;
 static void eq(int[] a,int[] b){checks++;if(!java.util.Arrays.equals(a,b))throw new AssertionError(java.util.Arrays.toString(a)+" != "+java.util.Arrays.toString(b));}
 public static void main(String[] args){
  eq(WidgetIds.merge(new int[]{1,2},new int[]{3}),new int[]{1,2,3});
  eq(WidgetIds.merge(new int[]{},new int[]{4,5}),new int[]{4,5});
  eq(WidgetIds.merge(new int[]{7},new int[]{}),new int[]{7});
  eq(WidgetIds.merge(new int[]{1,2},new int[]{2,3,1}),new int[]{1,2,3});
  eq(WidgetIds.merge(null,null),new int[]{});
  eq(WidgetIds.merge(null,null,new int[]{6}),new int[]{6});
  eq(WidgetIds.merge(new int[]{1},new int[]{2},new int[]{3,1}),new int[]{1,2,3});
  eq(WidgetIds.merge(null,null,null,new int[]{12}),new int[]{12});
  eq(WidgetIds.merge(new int[]{10},new int[]{11},new int[]{12},new int[]{13,10}),new int[]{10,11,12,13});
  if(!WidgetIds.contains(new int[]{2,3},3)||WidgetIds.contains(new int[]{2,3},4))throw new AssertionError("provider dispatch");
  System.out.println("PASS: "+checks+" widget id merge checks");
 }
}
