package com.zeus.peakwidget;
import android.app.Activity;
import android.content.Context;
import android.view.View;

/** Per-connected-device user illustration choices. Never changes the device identity or sends BLE. */
final class DeviceAppearance {
    static String edition(Context c,Store.Snapshot s){String key=DeviceAppearancePolicy.key(s.connected,s.deviceAddress);return DeviceAppearancePolicy.resolve(s.connected,s.deviceAddress,s.modelCode,key.isEmpty()?"neutral":Store.prefs(c).getString(key,"neutral"));}
    static String previewDefault(Context c){String selected=DeviceArt.catalog(c).optString("previewDefaultEdition","onyx");return DeviceAppearancePolicy.valid(selected)?selected:"onyx";}
    static String previewEdition(Context c,Store.Snapshot s){String key=DeviceAppearancePolicy.key(s.connected,s.deviceAddress);return !key.isEmpty()&&Store.prefs(c).contains(key)?edition(c,s):previewDefault(c);}
    static String previewSource(Context c,Store.Snapshot s){String key=DeviceAppearancePolicy.key(s.connected,s.deviceAddress);return !s.connected?"Local preview · no device connected":!key.isEmpty()&&Store.prefs(c).contains(key)?source(c,s):"Edition not detected · "+DeviceAppearancePolicy.label(previewDefault(c))+" example";}
    static String source(Context c,Store.Snapshot s){if(!s.connected)return "Local preview · no device connected";return edition(c,s).equals("neutral")?"Edition not detected · neutral illustration":"User-selected illustration · "+DeviceAppearancePolicy.label(edition(c,s));}
    static boolean available(Store.Snapshot s){return !DeviceAppearancePolicy.key(s.connected,s.deviceAddress).isEmpty();}
    static void show(Activity activity,Runnable changed){Store.Snapshot shown=PeakService.snapshot(activity);String key=DeviceAppearancePolicy.key(shown.connected,shown.deviceAddress);if(key.isEmpty()){new AppDialog.Builder(activity).setTitle("Device appearance").setMessage("Connect a device to save an illustration for it. The lighting page also offers a separate local preview.").setNegativeButton("Close",null).show();return;}
        CharSequence[] labels={"Neutral · edition not detected","Onyx · user selected","White · user selected","Plasma · user selected","Glacier · user selected"};int selected=0;String edition=edition(activity,shown);for(int i=0;i<DeviceAppearancePolicy.IDS.length;i++)if(DeviceAppearancePolicy.IDS[i].equals(edition))selected=i;
        new AppDialog.Builder(activity).setTitle("Device appearance").setMessage("The connected device does not reliably identify its finish. This choice changes only its illustration and is saved for this device.").setSingleChoiceItems(labels,selected,(dialog,which)->{Store.Snapshot now=PeakService.snapshot(activity);if(!key.equals(DeviceAppearancePolicy.key(now.connected,now.deviceAddress))){dialog.dismiss();android.widget.Toast.makeText(activity,"Connection changed. Choose the current device again.",android.widget.Toast.LENGTH_SHORT).show();return;}Store.prefs(activity).edit().putString(key,DeviceAppearancePolicy.IDS[which]).apply();PeakWidget.updateAll(activity);dialog.dismiss();changed.run();}).setNegativeButton("Close",null).show();
    }
    private DeviceAppearance(){}
}
