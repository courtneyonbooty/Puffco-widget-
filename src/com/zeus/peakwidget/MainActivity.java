package com.zeus.peakwidget;
import android.Manifest;
import android.app.*;
import android.appwidget.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class MainActivity extends Activity {
 private final Handler handler=new Handler(Looper.getMainLooper());
 private TextView connection,battery,profile,message,footer;
 private ImageView ring;
 private Button connect,start,end,refresh;
 private LinearLayout profiles;
 private Switch units;
 private UpdateController updater;
 private boolean resumed,scanAfterPermission;
 private BluetoothLeScanner scanner;private ScanCallback scanCallback;
 private AlertDialog scanDialog,startDialog;
 private Runnable scanTimeout;
 private ArrayAdapter<String> scanAdapter;
 private final ArrayList<BluetoothDevice> devices=new ArrayList<>();
 private final HashSet<String> found=new HashSet<>();
 private long lastRendered=-1;private String lastSignature="";
 private final Runnable ticker=new Runnable(){public void run(){if(!resumed)return;render();handler.postDelayed(this,500);}};
 @Override public void onCreate(Bundle state){super.onCreate(state);build();render();
  if(!Store.prefs(this).getBoolean("intro_seen",false))new AlertDialog.Builder(this).setTitle("Your Peak, one glance away")
   .setMessage("Independent Peak Pro companion • first device-test build.\n\nPairs locally over Bluetooth. Reads your four on-device heat profiles, live temperature and timer. No account required. Internet is used only for GitHub app updates.\n\nLive hardware behaviour has not been verified on your Peak Pro yet. Start always asks you to confirm; End sends an abort. If Bluetooth drops, use the device button. Pause is not supported.\n\nClose Puffco Connect before connecting here.")
   .setPositiveButton("Got it",(d,w)->{Store.prefs(this).edit().putBoolean("intro_seen",true).apply();handlePage(getIntent());}).show();
  else handler.post(()->handlePage(getIntent()));
 }
 @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handlePage(i);}
 @Override public void onResume(){super.onResume();resumed=true;ticker.run();if(updater!=null)updater.resume();}
 @Override public void onPause(){resumed=false;handler.removeCallbacks(ticker);stopScan();super.onPause();}
 @Override public void onDestroy(){if(updater!=null)updater.close();handler.removeCallbacksAndMessages(null);stopScan();super.onDestroy();}
 private void handlePage(Intent i){String page=i.getStringExtra("page");i.removeExtra("page");if("favourites".equals(page))editFavourites();else if("profiles".equals(page))profiles.requestFocus();else if("start".equals(page))confirmStart();}
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView text(String value,int sp,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(sp);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(4));return t;}
 private GradientDrawable bg(int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(22));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 private Button button(String label){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(0xffead8ff);b.setTextSize(14);b.setBackground(bg(0xff30223e,0xff66417f));b.setMinHeight(dp(48));b.setPadding(dp(12),dp(8),dp(12),dp(8));return b;}
 private void add(LinearLayout parent,View v){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);parent.addView(v,lp);}
 private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
 private void rowButton(LinearLayout r,Button b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(50),1);p.setMargins(dp(3),0,dp(3),0);r.addView(b,p);}
 private void build(){
  LinearLayout outer=new LinearLayout(this);outer.setOrientation(1);outer.setBackgroundColor(0xff101018);
  outer.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets bars=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return in;});setContentView(outer);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);outer.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
  LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(20),dp(14),dp(20),dp(28));scroll.addView(content);
  TextView brand=text("PEAK WIDGET",28,0xfff7eeff);brand.setTypeface(null,Typeface.BOLD);add(content,brand);
  add(content,text("Your session. One glance away.",14,0xffbcaecb));
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(18),dp(16),dp(18),dp(16));card.setBackground(bg(0xff1d1827,0xff473450));add(content,card);
  LinearLayout header=row();connection=text("Disconnected",14,0xffcc9bff);battery=text("—",14,0xffe6d8f5);header.addView(connection,new LinearLayout.LayoutParams(0,-2,1));header.addView(battery);add(card,header);
  ring=new ImageView(this);ring.setAdjustViewBounds(true);ring.setScaleType(ImageView.ScaleType.FIT_CENTER);card.addView(ring,new LinearLayout.LayoutParams(-1,dp(280)));
  profile=text("Connect to read saved profiles",14,0xffe4c9ff);profile.setGravity(Gravity.CENTER);add(card,profile);
  LinearLayout controls=row();start=button("▶ Start");end=button("■ End");end.setTextColor(0xffffbdcf);rowButton(controls,start);rowButton(controls,end);add(card,controls);start.setOnClickListener(v->confirmStart());end.setOnClickListener(v->PeakService.request(this,PeakService.END,-1));
  message=text("",13,0xffc7b8d4);add(card,message);
  LinearLayout connectRow=row();connect=button("Connect");Button widget=button("Add widget");rowButton(connectRow,connect);rowButton(connectRow,widget);add(content,connectRow);
  connect.setOnClickListener(v->{Store.Snapshot s=PeakService.snapshot(this);if(s.connected)PeakService.request(this,PeakService.DISCONNECT,-1);else connectSaved();});
  widget.setOnClickListener(v->{AppWidgetManager m=getSystemService(AppWidgetManager.class);if(m.isRequestPinAppWidgetSupported())m.requestPinAppWidget(new ComponentName(this,PeakWidget.class),null,null);else new AlertDialog.Builder(this).setTitle("Add to home screen").setMessage("Long-press an empty area on your home screen, choose Widgets, then Peak Widget. Drag it onto the screen and resize it if needed.").setPositiveButton("OK",null).show();});
  Button choose=button("Choose / change device");add(content,choose);choose.setOnClickListener(v->{if(PeakService.instance!=null){toast("Disconnect before choosing another device");return;}beginScan();});
  add(content,text("SAVED DEVICE PROFILES",13,0xffc8b6d8));
  add(content,text("Reads the four profiles stored on your Peak Pro. Cloud-only profiles must first be synced with Puffco Connect.",12,0xffaa9cb7));
  profiles=new LinearLayout(this);profiles.setOrientation(1);profiles.setFocusableInTouchMode(true);add(content,profiles);
  LinearLayout profileActions=row();Button fav=button("★ Favourites");refresh=button("Refresh profiles");rowButton(profileActions,fav);rowButton(profileActions,refresh);add(content,profileActions);fav.setOnClickListener(v->editFavourites());refresh.setOnClickListener(v->PeakService.request(this,PeakService.REFRESH,-1));
  Switch compact=new Switch(this);compact.setText("Compact home-screen widget");compact.setTextColor(0xffd4c4df);compact.setChecked(Store.prefs(this).getBoolean("compact_widget",false));add(content,compact);
  add(content,text("Resize freely: tiny controls, compact favourites, or the full ring. At the smallest size, tap the reading to open profiles. For a Samsung stack, resize both widgets to the same cell size, then long-press and choose Create stack / Edit stack.",12,0xffaa9cb7));
  compact.setOnCheckedChangeListener((b,on)->{Store.prefs(this).edit().putBoolean("compact_widget",on).apply();PeakWidget.applyMode(this);PeakWidget.updateAll(this);toast(on?"Compact layout selected. Resize the widget on your home screen.":"Large layout selected. Enlarge the widget on your home screen.");});
  units=new Switch(this);units.setText("Display in Fahrenheit");units.setTextColor(0xffd4c4df);units.setChecked(Store.fahrenheit(this));add(content,units);units.setOnCheckedChangeListener((b,on)->{Store.prefs(this).edit().putBoolean("fahrenheit",on).apply();lastSignature="";render();PeakWidget.updateAll(this);});
  add(content,text("APP UPDATES • 0.3.0",13,0xffc8b6d8));
  TextView updateStatus=text("Updates from GitHub. No device readings are uploaded.",12,0xffaa9cb7);add(content,updateStatus);
  ProgressBar updateProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);updateProgress.setIndeterminate(true);updateProgress.setVisibility(View.GONE);add(content,updateProgress);
  Button checkUpdates=button("Check for updates");add(content,checkUpdates);Button installUpdate=button("Install downloaded update");add(content,installUpdate);
  updater=new UpdateController(this,updateStatus,checkUpdates,installUpdate,updateProgress);
  Switch autoUpdates=new Switch(this);autoUpdates.setText("Check for updates when I open the app");autoUpdates.setTextColor(0xffd4c4df);autoUpdates.setChecked(Store.prefs(this).getBoolean("auto_updates",false));add(content,autoUpdates);
  autoUpdates.setOnCheckedChangeListener((b,on)->Store.prefs(this).edit().putBoolean("auto_updates",on).apply());
  if(Store.prefs(this).getBoolean("auto_updates",false)&&Store.prefs(this).getBoolean("intro_seen",false))handler.postDelayed(()->{if(resumed)updater.check(true);},800);
  Button help=button("Connection help & privacy");add(content,help);help.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Connection & privacy").setMessage("1. Close Puffco Connect so it releases Bluetooth.\n2. Turn on your Peak Pro and enable pairing mode if needed (hold its button until it flashes blue).\n3. Choose your device and connect.\n4. Check the displayed profiles against the official app before the first heat cycle.\n\nAndroid Nearby devices permission is required. Notifications show an End control while connected. The widget updates while the connection service is running; disconnect when you are finished. Swiping this app away disconnects it.\n\nNo account, advertising, analytics or location collection. Internet is used to check and download app updates from our public GitHub repository. GitHub receives normal network request information such as your IP address; no device telemetry or profile data is uploaded. Android installation permission is requested only when you choose to install an update. The chosen Bluetooth address, cached profile names, units and favourites stay in app-private storage. Uninstalling deletes them.\n\nThis build supports modern Lorax firmware. Other firmware may fail to connect. No firmware flashing or changes to saved heat settings. The four stored profiles are read from the device, not your Puffco account. Pause is not supported.\n\nIf End cannot be confirmed, use your Peak Pro button. Disconnecting Bluetooth does not stop heating. Chamber temperature is a device reading, not confirmation it is safe to touch or clean.\n\nVersion 0.3.0 • Independent device-test build").setPositiveButton("OK",null).setNeutralButton("Licences",(d,w)->showLicences()).show());
  footer=text("Device-test build • 0.3.0\nLive hardware validation pending",11,0xff93859f);add(content,footer);
 }
 private void render(){
  Store.Snapshot s=PeakService.snapshot(this);boolean live=s.fresh(),f=Store.fahrenheit(this);
  connection.setText(live?"● Bluetooth connected":s.connected?"Readings stale":s.status);battery.setText(live&&s.battery>=0?s.battery+"%":"—");
  ring.setImageBitmap(Ring.bitmap(s,f,640));ring.setContentDescription(live?Protocol.stateName(s.state)+", "+Store.formatTemp(s.temp,f):"Disconnected");
  Store.Profile p=s.current();profile.setText(s.selected>=0?p.name+" • "+p.details(f):"Connect to read saved profiles");
  String msg=s.message;if(msg.isEmpty())msg=Store.prefs(this).getString("last_message","Choose your device to get started.");message.setText(msg);
  connect.setText(s.connected?"Disconnect":(s.busy?"Connecting…":"Connect"));connect.setEnabled(!s.busy||s.connected);
  start.setEnabled(s.seen>0&&SessionGate.canStart(s.connected,s.busy,SystemClock.elapsedRealtime()-s.seen,s.state,s.selected,s.selected,p.valid));end.setEnabled(s.connected);refresh.setEnabled(live&&!s.busy);
  if(startDialog!=null&&startDialog.isShowing()&&(!live||s.busy||!Protocol.idle(s.state)))startDialog.dismiss();
  StringBuilder sig=new StringBuilder(s.selected+":"+live+":"+s.busy+":"+f+":"+Arrays.toString(Store.favourites(this)));
  for(Store.Profile x:s.profiles)sig.append(x.name).append(x.temp).append(x.duration).append(x.valid);
  if(!sig.toString().equals(lastSignature)){lastSignature=sig.toString();profiles.removeAllViews();int[] favourites=Store.favourites(this);
   for(Store.Profile x:s.profiles){boolean starred=false;for(int z:favourites)if(z==x.slot)starred=true;
    Button b=button((s.selected==x.slot?"● ":"")+x.name+(starred?" ★":"")+"\n"+x.details(f));b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setTextSize(14);b.setEnabled(live&&!s.busy&&Protocol.idle(s.state)&&x.valid);add(profiles,b);b.setOnClickListener(v->PeakService.request(this,PeakService.SELECT,x.slot));
   }
  }
 }
 private void confirmStart(){
  Store.Snapshot s=PeakService.snapshot(this);
  if(s.seen<=0||!SessionGate.canStart(s.connected,s.busy,SystemClock.elapsedRealtime()-s.seen,s.state,s.selected,s.selected,s.current().valid)){toast("Connect and select a profile while your Peak Pro is idle first");return;}
  int selected=s.selected;Store.Profile p=s.current();if(startDialog!=null&&startDialog.isShowing())return;
  startDialog=new AlertDialog.Builder(this).setTitle("Start "+p.name+"?").setMessage(p.details(Store.fahrenheit(this))+"\n\nThis will start heating your Peak Pro. Make sure it is upright and ready.").setNegativeButton("Cancel",null).setPositiveButton("Start heating",(d,w)->PeakService.request(this,PeakService.START,selected)).create();startDialog.show();
 }
 private boolean permissions(){return checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
 private void requestBluetooth(boolean scan){scanAfterPermission=scan;requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT},10);}
 @Override public void onRequestPermissionsResult(int request,String[] names,int[] grants){super.onRequestPermissionsResult(request,names,grants);if(request==10){if(permissions()){if(scanAfterPermission)beginScan();else connectSaved();}else toast("Nearby devices permission is required to connect");}}
 private void connectSaved(){
  if(!permissions()){requestBluetooth(false);return;}
  if(Store.prefs(this).getString("address","").isEmpty()){beginScan();return;}
  BluetoothAdapter a=getSystemService(BluetoothManager.class).getAdapter();if(a==null||!a.isEnabled()){toast("Turn Bluetooth on, then tap Connect");return;}
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!Store.prefs(this).getBoolean("notification_asked",false)){Store.prefs(this).edit().putBoolean("notification_asked",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},11);}
  PeakService.request(this,PeakService.CONNECT,-1);
 }
 private void beginScan(){
  if(!permissions()){requestBluetooth(true);return;}
  BluetoothAdapter a=getSystemService(BluetoothManager.class).getAdapter();if(a==null||!a.isEnabled()){toast("Turn Bluetooth on first");return;}
  stopScan();devices.clear();found.clear();scanAdapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1);
  scanDialog=new AlertDialog.Builder(this).setTitle("Scanning for Peak Pro…")
   .setAdapter(scanAdapter,(dialog,index)->{if(index<0||index>=devices.size())return;BluetoothDevice d=devices.get(index);stopScan();String old=Store.prefs(this).getString("address","");String name=d.getName();android.content.SharedPreferences.Editor e=Store.prefs(this).edit().putString("address",d.getAddress()).putString("device_name",name==null?"Peak Pro":name).putString("last_message","");if(!old.equals(d.getAddress()))e.remove("profiles");e.apply();connectSaved();})
   .setNegativeButton("Cancel",null).create();scanDialog.setOnDismissListener(d->stopScan());scanDialog.show();
  scanCallback=new ScanCallback(){@Override public void onScanResult(int callbackType,ScanResult result){runOnUiThread(()->{if(scanCallback==null)return;BluetoothDevice d=result.getDevice();ScanRecord record=result.getScanRecord();String name=record!=null?record.getDeviceName():null;if(name==null)name=d.getName();boolean known=name!=null&&(name.toLowerCase(Locale.UK).contains("peak")||name.toLowerCase(Locale.UK).contains("puffco"));boolean lorax=record!=null&&record.getServiceUuids()!=null&&record.getServiceUuids().contains(new ParcelUuid(UUID.fromString(Protocol.SERVICE)));if((known||lorax)&&found.add(d.getAddress())){devices.add(d);scanAdapter.add((name==null?"Peak Pro / Lorax device":name)+"\n"+d.getAddress());}});}
   @Override public void onScanFailed(int code){runOnUiThread(()->{toast("Bluetooth scan failed ("+code+"). Wait a moment and retry.");stopScan();});}};
  scanner=a.getBluetoothLeScanner();try{scanner.startScan(null,new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scanCallback);}catch(Exception e){stopScan();toast("Cannot scan: "+PeakService.rootMessage(e));}
  scanTimeout=()->{stopScan();if(scanDialog!=null&&scanDialog.isShowing()){scanDialog.setTitle(devices.isEmpty()?"No devices found":"Choose your Peak Pro");if(devices.isEmpty())toast("Close Puffco Connect, enable device pairing, then scan again.");}};handler.postDelayed(scanTimeout,12000);
 }
 private void stopScan(){if(scanTimeout!=null){handler.removeCallbacks(scanTimeout);scanTimeout=null;}if(scanner!=null&&scanCallback!=null){try{scanner.stopScan(scanCallback);}catch(Exception ignored){}}scanCallback=null;scanner=null;}
 private void editFavourites(){
  Store.Snapshot s=PeakService.snapshot(this);String[] labels=new String[4];boolean[] checked=new boolean[4];List<Integer> order=new ArrayList<>();for(int i:Store.favourites(this)){checked[i]=true;order.add(i);}for(int i=0;i<4;i++)labels[i]=s.profiles[i].name;
  new AlertDialog.Builder(this).setTitle("Widget favourites").setMultiChoiceItems(labels,checked,(d,which,on)->{checked[which]=on;})
   .setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{order.removeIf(i->!checked[i]);for(int i=0;i<4;i++)if(checked[i]&&!order.contains(i))order.add(i);Store.favourites(this,order);lastSignature="";render();PeakWidget.updateAll(this);})
   .setNeutralButton("Reorder saved",(d,w)->reorder()).show();
 }
 private void reorder(){int[] slots=Store.favourites(this);if(slots.length<2){toast("Save at least two favourites to reorder");return;}Store.Snapshot s=PeakService.snapshot(this);String[] names=new String[slots.length];for(int i=0;i<slots.length;i++)names[i]=s.profiles[slots[i]].name;
  new AlertDialog.Builder(this).setTitle("Move a favourite to first").setItems(names,(d,index)->{List<Integer> order=new ArrayList<>();order.add(slots[index]);for(int slot:slots)if(slot!=slots[index])order.add(slot);Store.favourites(this,order);lastSignature="";render();PeakWidget.updateAll(this);}).setNegativeButton("Cancel",null).show();
 }
 private void showLicences(){try{java.io.InputStream in=getAssets().open("THIRD_PARTY_NOTICES.txt");java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);in.close();new AlertDialog.Builder(this).setTitle("Open-source notices").setMessage(out.toString("UTF-8")).setPositiveButton("OK",null).show();}catch(Exception e){toast("See notices in the source bundle");}}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
}
