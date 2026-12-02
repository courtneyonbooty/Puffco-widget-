package com.zeus.peakwidget;
import java.util.*;
public final class FavouritesTest {
 public static void main(String[] args){
 check(Favourites.parse("0,1,2,3"),new int[]{0,1,2});check(Favourites.parse("3,3,2,1,0"),new int[]{3,2,1});check(Favourites.parse("-1,4,foo,2,0"),new int[]{2,0});check(Favourites.parse(""),new int[]{});
 if(!Favourites.encode(Arrays.asList(3,3,1,0,2)).equals("3,1,0"))throw new AssertionError("limit/order");if(!Favourites.encode(Arrays.asList(null,-1,4,2)).equals("2"))throw new AssertionError("invalid");
 for(int state:new int[]{5,6})if(SessionControl.end(true,true,state))throw new AssertionError("idle must show Start");for(int state:new int[]{7,8,9,-1})if(!SessionControl.end(true,true,state))throw new AssertionError("active/unknown must retain End");if(!SessionControl.end(true,false,5)||SessionControl.end(false,false,7))throw new AssertionError("stale/disconnected");
 System.out.println("PASS: favourite cap, legacy migration, order and single-control state transitions");
 }
 static void check(int[] a,int[] b){if(!Arrays.equals(a,b))throw new AssertionError(Arrays.toString(a));}
}
