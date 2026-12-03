package com.zeus.peakwidget;
import android.content.Context;import android.bluetooth.*;
final class DeviceNames {
 static String cached(Context c){String key=Store.prefs(c).getString("address","");String name=ConnectionIndicator.cleanName(Store.prefs(c).getString("device_name_"+key,Store.prefs(c).getString("device_name","")));return name.isEmpty()?"Puffco device":name;}
 static String connected(Context c,String address){try{BluetoothManager manager=c.getSystemService(BluetoothManager.class);BluetoothDevice peer=manager.getAdapter().getRemoteDevice(address);String name=ConnectionIndicator.cleanName(peer.getName());if(!name.isEmpty()){Store.prefs(c).edit().putString("device_name",name).putString("device_name_"+address,name).apply();return name;}}catch(SecurityException|IllegalArgumentException|NullPointerException ignored){}return cached(c);}
 private DeviceNames(){}
}
