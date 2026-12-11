package com.zeus.peakwidget;
import android.content.Context;
import android.graphics.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;

/** Single edition catalog/resource set consumed by Android and the Swift package. */
final class DeviceArt {
    static final String ROOT="device-appearance/";
    private static JSONObject catalog;
    private static final Map<String,Bitmap> detailed=new HashMap<>(),icons=new HashMap<>();
    static synchronized JSONObject catalog(Context c){if(catalog==null)try(InputStream in=c.getAssets().open(ROOT+"catalog.json")){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>32768)throw new IOException("Asset catalog too large");}catalog=new JSONObject(out.toString("UTF-8"));if(catalog.getInt("schema")!=1||catalog.getJSONArray("hardwareEditionRules").length()!=0)throw new IOException("Edition mapping requires verification");}catch(Exception e){throw new IllegalStateException("Device illustrations could not load",e);}return catalog;}
    static synchronized Bitmap bitmap(Context c,String edition,boolean icon){if(!DeviceAppearancePolicy.valid(edition))edition="neutral";Map<String,Bitmap> cache=icon?icons:detailed;if(cache.containsKey(edition))return cache.get(edition);try{String file=icon?"icon_"+edition+".png":edition.equals("neutral")?"neutral.png":"peak_pro_"+edition+".png";BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;Bitmap b;try(InputStream in=c.getAssets().open(ROOT+file)){b=BitmapFactory.decodeStream(in,null,options);}if(b==null)throw new IOException(file);cache.put(edition,b);return b;}catch(IOException e){throw new IllegalStateException("Device illustration unavailable",e);}}
    static Path path(Context c,String name){try{return parsePath(catalog(c).getJSONObject("layers").getString(name));}catch(JSONException e){throw new IllegalStateException(e);}}
    private static Path parsePath(String source){ArrayList<String> tokens=new ArrayList<>();Matcher m=Pattern.compile("[MLCZ]|-?[0-9]+(?:\\.[0-9]+)?").matcher(source);while(m.find())tokens.add(m.group());if(tokens.size()>256)throw new IllegalArgumentException("Mask path limits");Path p=new Path();for(int i=0;i<tokens.size();){String op=tokens.get(i++);if(op.equals("Z")){p.close();continue;}int count=op.equals("C")?6:op.equals("M")||op.equals("L")?2:0;if(count==0||i+count>tokens.size())throw new IllegalArgumentException("Mask path");float[] v=new float[count];for(int j=0;j<count;j++){v[j]=Float.parseFloat(tokens.get(i++));if(!Float.isFinite(v[j])||v[j]<0||v[j]>1024)throw new IllegalArgumentException("Mask bounds");}if(op.equals("M"))p.moveTo(v[0],v[1]);else if(op.equals("L"))p.lineTo(v[0],v[1]);else p.cubicTo(v[0],v[1],v[2],v[3],v[4],v[5]);}return p;}
    private DeviceArt(){}
}
