package com.zeus.peakwidget;
import android.content.*;
import android.os.SystemClock;
import org.json.*;
import java.util.*;

final class Store {
 static final class Profile {
  int slot,duration; String name; float temp; boolean valid;
  Profile(int s){slot=s;name="Profile "+(s+1);temp=Float.NaN;}
  String details(boolean fahrenheit){return valid?formatTemp(temp,fahrenheit)+" • "+duration+" sec":"Not read yet";}
 }
 static final class Snapshot {
  boolean connected,busy; String status="Disconnected",message="",device="Peak Pro"; int state=-1,battery=-1,selected=-1;
  float temp=Float.NaN,elapsed=Float.NaN,total=Float.NaN; long seen;
  Profile[] profiles={new Profile(0),new Profile(1),new Profile(2),new Profile(3)};
  boolean fresh(){return seen>0&&SessionGate.fresh(connected,SystemClock.elapsedRealtime()-seen);}
  Profile current(){return selected>=0&&selected<4?profiles[selected]:new Profile(0);}
 }
 static String formatTemp(float c,boolean f){if(!Float.isFinite(c))return "—";return Math.round(f?c*1.8f+32:c)+(f?"°F":"°C");}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("peak_widget_private",Context.MODE_PRIVATE);}
 static boolean fahrenheit(Context c){return prefs(c).getBoolean("fahrenheit",false);}
 static int[] favourites(Context c){String[] parts=prefs(c).getString("favourites","0,1,2").split(",");LinkedHashSet<Integer> items=new LinkedHashSet<>();for(String p:parts){try{int i=Integer.parseInt(p);if(i>=0&&i<4)items.add(i);}catch(Exception ignored){}}int[] out=new int[items.size()];int j=0;for(int i:items)out[j++]=i;return out;}
 static void favourites(Context c,List<Integer> slots){StringBuilder b=new StringBuilder();for(int i:slots){if(i<0||i>3)continue;if(b.length()>0)b.append(',');b.append(i);}prefs(c).edit().putString("favourites",b.toString()).apply();}
 static void saveProfiles(Context c,Snapshot s){try{JSONArray a=new JSONArray();for(Profile p:s.profiles){JSONObject o=new JSONObject();o.put("slot",p.slot);o.put("name",p.name);o.put("valid",p.valid);if(p.valid){o.put("temp",p.temp);o.put("duration",p.duration);}a.put(o);}prefs(c).edit().putString("profiles",a.toString()).apply();}catch(Exception ignored){}}
 static Snapshot cached(Context c){Snapshot s=new Snapshot();try{JSONArray a=new JSONArray(prefs(c).getString("profiles","[]"));for(int i=0;i<Math.min(4,a.length());i++){JSONObject o=a.getJSONObject(i);Profile p=s.profiles[i];p.name=o.optString("name",p.name);p.temp=(float)o.optDouble("temp",Double.NaN);p.duration=o.optInt("duration",0);p.valid=o.optBoolean("valid",false)&&Float.isFinite(p.temp)&&p.duration>0;}}catch(Exception ignored){}return s;}
 private Store(){}
}
