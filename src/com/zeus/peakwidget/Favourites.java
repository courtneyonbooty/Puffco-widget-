package com.zeus.peakwidget;
import java.util.*;
final class Favourites {
 static int[] parse(String value){LinkedHashSet<Integer> slots=new LinkedHashSet<>();for(String part:value.split(",")){try{int slot=Integer.parseInt(part);if(slot>=0&&slot<4&&slots.size()<3)slots.add(slot);}catch(NumberFormatException ignored){}}int[] result=new int[slots.size()];int index=0;for(int slot:slots)result[index++]=slot;return result;}
 static String encode(List<Integer> values){StringBuilder raw=new StringBuilder();for(Integer value:values){if(value==null)continue;if(raw.length()>0)raw.append(',');raw.append(value);}StringBuilder result=new StringBuilder();for(int value:parse(raw.toString())){if(result.length()>0)result.append(',');result.append(value);}return result.toString();}
 private Favourites(){}
}
