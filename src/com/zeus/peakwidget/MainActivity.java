package com.zeus.peakwidget;

import android.app.Activity;
import android.view.*;
import java.util.*;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.os.SystemClock;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.zeus.peakwidget.Store;
import com.zeus.peakwidget.ThemeSpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

public final class MainActivity extends Activity {
    private TextView deviceTitle;private ImageView appearanceBadge;
    private TextView activeProfile;
    private TextView battery;
    private Button boostButton;
    private TextView connection;
    private Button deviceAction;
    private TextView duration;
    private LinearLayout favouriteProfiles;
    private FavouritesDialog favouritesDialog;
    private ProgressBar heatProgress;
    private HoldAction hold;
    private Button lightShortcut;
    private TextView message;
    private Button[] nav;
    private FrameLayout pageHost;
    private ScrollView[] pages;
    private ThemeSpec.Palette palette;
    private LinearLayout profiles;
    private LinearLayout quickProfiles;
    private Button refresh;
    private boolean resumed;
    private ArrayAdapter<String> scanAdapter;
    private boolean scanAfterPermission;
    private ScanCallback scanCallback;
    private AlertDialog scanDialog;
    private Runnable scanTimeout;
    private BluetoothLeScanner scanner;
    private int selectedPage;
    private final java.util.ArrayDeque<Integer> pageHistory=new java.util.ArrayDeque<>();
    private boolean returningBack;
    @Override public void onBackPressed(){
        if(selectedPage==2&&!settingsSection.isEmpty()){section("");return;}
        if(!pageHistory.isEmpty()){returningBack=true;showPage(pageHistory.pop());returningBack=false;return;}
        if(selectedPage!=0){returningBack=true;showPage(0);returningBack=false;return;}
        super.onBackPressed();
    }

    private SessionRing sessionRing;
    private TextView sessionState;
    private TextView sessionTime;
    private Button start;
    private AlertDialog startDialog;
    private TextView target;
    private TextView temperature;
    private UpdateController updater;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int lastHapticState = -1;
    private int lastHapticSlot = -1;
    private String lastDeviceArtKey = "";
    private String lastSignature = "";
    private final ArrayList<ProfileBinding> profileBindings=new ArrayList<>();
    private static final class ProfileBinding {
        final Button view;final int slot;final String curveId;
        ProfileBinding(Button view,int slot,String curveId){this.view=view;this.slot=slot;this.curveId=curveId;}
    }
    private void refreshProfileBindings(Store.Snapshot s){
        String selectedCurve=Store.prefs(this).getString("selected_favourite_curve","");
        for(ProfileBinding binding:profileBindings){
            boolean curve=!binding.curveId.isEmpty();
            binding.view.setSelected(s.connected&&(curve?binding.curveId.equals(selectedCurve):s.selected==binding.slot));
            binding.view.setEnabled(s.connected&&!s.busy&&s.pending.isEmpty()&&!s.curveActive&&Protocol.idle(s.state)&&(curve||s.profiles[binding.slot].valid));
        }
    }

    private String appearanceSignature = "";
    private final ArrayList<BluetoothDevice> devices = new ArrayList<>();
    private final HashSet<String> found = new HashSet<>();
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (MainActivity.this.resumed) {
                MainActivity.this.render();
                MainActivity.this.handler.postDelayed(this, 700L);
            }
        }
    };

    class AnonymousClass2 extends ScanCallback {
        AnonymousClass2() {
        }

        void m133lambda$onScanFailed$1$comzeuspeakwidgetMainActivity$2(int i) {
            MainActivity.this.toast("Bluetooth scan failed (" + i + "). Wait a moment and retry.");
            MainActivity.this.stopScan();
        }

        void m134lambda$onScanResult$0$comzeuspeakwidgetMainActivity$2(ScanResult scanResult) {
            if (MainActivity.this.scanCallback == null) {
                return;
            }
            BluetoothDevice device = scanResult.getDevice();
            ScanRecord scanRecord = scanResult.getScanRecord();
            String deviceName = scanRecord != null ? scanRecord.getDeviceName() : null;
            if (deviceName == null) {
                deviceName = device.getName();
            }
            boolean z = deviceName != null && (deviceName.toLowerCase(Locale.UK).contains("peak") || deviceName.toLowerCase(Locale.UK).contains("puffco"));
            boolean z2 = (scanRecord == null || scanRecord.getServiceUuids() == null || !scanRecord.getServiceUuids().contains(new ParcelUuid(UUID.fromString(Protocol.SERVICE)))) ? false : true;
            if ((z || z2) && MainActivity.this.found.add(device.getAddress())) {
                MainActivity.this.devices.add(device);
                ArrayAdapter arrayAdapter = MainActivity.this.scanAdapter;
                StringBuilder sb = new StringBuilder();
                if (deviceName == null) {
                    deviceName = "Peak Pro / Lorax device";
                }
                arrayAdapter.add(sb.append(deviceName).append("\n").append(device.getAddress()).toString());
            }
        }

        @Override
        public void onScanFailed(final int i) {
            MainActivity.this.runOnUiThread(new Runnable() {
                @Override
                public final void run() {
                    AnonymousClass2.this.m133lambda$onScanFailed$1$comzeuspeakwidgetMainActivity$2(i);
                }
            });
        }

        @Override
        public void onScanResult(int i, final ScanResult scanResult) {
            MainActivity.this.runOnUiThread(new Runnable() {
                @Override
                public final void run() {
                    AnonymousClass2.this.m134lambda$onScanResult$0$comzeuspeakwidgetMainActivity$2(scanResult);
                }
            });
        }
    }

    private void add(LinearLayout linearLayout, View view, int i) {
        Ui.add(linearLayout, view, i);
    }

    private void addProfile(LinearLayout linearLayout, final Store.Profile profile, Store.Snapshot snapshot) {
        boolean favourite=false;for(int slot:Store.favourites(this))if(slot==profile.slot)favourite=true;Button button = button((favourite?"★ ":"☆ ")+profile.name + "\n" + profile.details(Store.fahrenheit(this)));
        button.setGravity(8388627);button.setTextSize(14);button.setPadding(dp(12),dp(6),dp(12),dp(6));
        button.setSelected(snapshot.connected&&snapshot.selected == profile.slot);
        button.setContentDescription("Select " + profile.name + ", " + profile.details(Store.fahrenheit(this)));
        button.setEnabled(snapshot.connected && !snapshot.busy && Protocol.idle(snapshot.state) && profile.valid);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m84lambda$addProfile$43$comzeuspeakwidgetMainActivity(profile, view);
            }
        });
        profileBindings.add(new ProfileBinding(button,profile.slot,""));
        add(linearLayout, button, 4);
    }

    private void addTile(LinearLayout linearLayout, final Store.Profile profile, Store.Snapshot snapshot) {
        Button button = button(profile.name + (snapshot.connected ? "\n" + Store.formatTemp(profile.temp, Store.fahrenheit(this)) + " · " + profile.duration + "s" : "\nSaved on phone"));
        if (profile.color != 0) {
            SpannableString spannableString = new SpannableString("● " + ((Object) button.getText()));
            spannableString.setSpan(new ForegroundColorSpan(Accent.visible(profile.color, Ui.light(this))), 0, 1, 0);
            button.setText(spannableString);
        }
        button.setTextSize(12.0f);
        button.setMaxLines(4);
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setSelected(snapshot.connected && snapshot.selected == profile.slot);
        button.setContentDescription("Select " + profile.name + ", " + profile.details(Store.fahrenheit(this)) + (snapshot.selected == profile.slot ? ", selected" : ""));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m85lambda$addTile$40$comzeuspeakwidgetMainActivity(profile, view);
            }
        });
        button.setEnabled(snapshot.connected && !snapshot.busy && Protocol.idle(snapshot.state) && profile.valid);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(68.0f), 1.0f);
        layoutParams.setMarginEnd(dp(4.0f));
        profileBindings.add(new ProfileBinding(button,profile.slot,""));
        linearLayout.addView(button, layoutParams);
    }

    private void addWidget() {
        AppWidgetManager appWidgetManager = (AppWidgetManager) getSystemService(AppWidgetManager.class);
        if (appWidgetManager.isRequestPinAppWidgetSupported()) {
            Class<?>[] providers = {PeakWidget.class, PeakQuickWidget.class, PeakVerticalWidget.class,
                    PeakCompactWidget.class};
            String[] labels = {getString(R.string.widget_control_label), getString(R.string.widget_quick_label),
                    getString(R.string.widget_vertical_label), getString(R.string.widget_pair_label)};
            new AppDialog.Builder(this).setTitle("Add a widget")
                    .setItems(labels, (dialog, index) -> appWidgetManager.requestPinAppWidget(
                            new ComponentName(this, providers[index]), null, null))
                    .setNegativeButton("Cancel", null).show();
        } else {
            new AppDialog.Builder(this).setTitle("Add a widget").setMessage("Long-press your home screen, open Widgets and select Puffco+.").setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
        }
    }

    private String appearanceSignature() {
        return Store.prefs(this).getString("theme", "dark") + ":" + Store.prefs(this).getString("theme_preset", "") + ":" + (getResources().getConfiguration().uiMode & 48) + ":" + Store.prefs(this).getBoolean("motion_enabled",false) + ":" + Store.prefs(this).getInt("motion_preset",-1)+":"+Store.prefs(this).getString("button_theme_source","motion");
    }

    private void beginScan() {
        if (!permissions()) {
            requestBluetooth(true);
            return;
        }
        BluetoothAdapter adapter = ((BluetoothManager) getSystemService(BluetoothManager.class)).getAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            toast("Turn Bluetooth on first");
            return;
        }
        stopScan();
        this.devices.clear();
        this.found.clear();
        this.scanAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        this.scanDialog = new AppDialog.Builder(this).setTitle("Scanning for Peak Pro…").setAdapter(this.scanAdapter, new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m86lambda$beginScan$45$comzeuspeakwidgetMainActivity(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).create();
        this.scanDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public final void onDismiss(DialogInterface dialogInterface) {
                MainActivity.this.m87lambda$beginScan$46$comzeuspeakwidgetMainActivity(dialogInterface);
            }
        });
        this.scanDialog.show();
        this.scanCallback = new AnonymousClass2();
        this.scanner = adapter.getBluetoothLeScanner();
        try {
            this.scanner.startScan((List<ScanFilter>) null, new ScanSettings.Builder().setScanMode(2).build(), this.scanCallback);
        } catch (Exception e) {
            stopScan();
            toast("Cannot scan: " + PeakService.rootMessage(e));
        }
        this.scanTimeout = new Runnable() {
            @Override
            public final void run() {
                MainActivity.this.m88lambda$beginScan$47$comzeuspeakwidgetMainActivity();
            }
        };
        this.handler.postDelayed(this.scanTimeout, 12000L);
    }

    private void build() {
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(this.palette.bg);
        linearLayoutColumn.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                return MainActivity.lambda$build$2(view, windowInsets);
            }
        });
        setContentView(linearLayoutColumn);
        this.pageHost = new FrameLayout(this);
        linearLayoutColumn.addView(this.pageHost, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.pages = new ScrollView[3];
        buildControl(page(0));
        buildProfiles(page(1));
        buildSettings(page(2));ensureUpdater();
        Ui.line(linearLayoutColumn, 0);
        LinearLayout linearLayoutRow = row();
        linearLayoutRow.setPadding(dp(8.0f), dp(8.0f), dp(8.0f), dp(8.0f));
        this.nav = new Button[5];
        String[] strArr = {"Control", "Curves", "Profiles", "Analytics", "Settings"};
        for (int navIndex = 0; navIndex < 5; navIndex++) { final int i=navIndex;
            this.nav[i] = button(strArr[i]);
            this.nav[i].setBackground(Ui.navigation(this));
            this.nav[i].setTextSize(11);this.nav[i].setPadding(dp(3),0,dp(3),0);this.nav[i].setMaxLines(1);
            this.nav[i].setId(View.generateViewId());
            this.nav[i].setContentDescription(strArr[i] + " tab");
            this.nav[i].setTextSize(12.0f);
            this.nav[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    MainActivity.this.m89lambda$build$3$comzeuspeakwidgetMainActivity(i, view);
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(48.0f), 1.0f);
            layoutParams.setMargins(dp(4.0f), 0, dp(4.0f), 0);
            linearLayoutRow.addView(this.nav[i], layoutParams);
        }
        Ui.navigationRow(linearLayoutRow);linearLayoutColumn.addView(linearLayoutRow);
    }

    private Switch stealthSwitch,lanternSwitch;
    private TextView stealthState,lanternState,lightingValue;
    private boolean updatingModes;
    private Button graphShortcut;
    private android.app.Dialog deviceDialog;
    private LinearLayout controlDetails;

    private Button controlAction(String title){
        Button action=button(title);action.setTextSize(15);action.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);action.setPadding(0,dp(6),0,dp(6));action.setMinHeight(dp(52));
        action.setTextColor(ButtonColors.text(palette.action,palette.bg));action.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x22000000|(palette.action&0xffffff)),new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT),null));return action;
    }
    private Switch modeRow(LinearLayout root,String title,boolean stealth){
        LinearLayout row=row(),words=Ui.column(this);TextView label=text(title,16,palette.ink),state=text("",11,palette.secondary);state.setVisibility(View.GONE);words.addView(label);words.addView(state);row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        Switch toggle=Ui.switchControl(this);toggle.setShowText(false);toggle.setContentDescription(title);toggle.setMinHeight(dp(48));
        toggle.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[0]},new int[]{palette.action,palette.line}));
        toggle.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[0]},new int[]{palette.actionInk,palette.secondary}));
        row.addView(toggle,new LinearLayout.LayoutParams(-2,dp(48)));root.addView(row,new LinearLayout.LayoutParams(-1,dp(48)));Ui.line(root,0);
        row.setOnClickListener(v->{if(toggle.isEnabled())toggle.performClick();});
        if(stealth)stealthState=state;else lanternState=state;
        toggle.setOnCheckedChangeListener((view,on)->{if(updatingModes)return;toggle.setEnabled(false);if(stealth)m90lambda$buildControl$10$comzeuspeakwidgetMainActivity(view);else m91lambda$buildControl$11$comzeuspeakwidgetMainActivity(view);});return toggle;
    }
    private void deviceMenu(){
        if(deviceDialog!=null&&deviceDialog.isShowing())return;
        Store.Snapshot s=PeakService.snapshot(this);
        if(!s.connected){if(!s.busy&&s.pending.isEmpty())connectSaved();return;}
        deviceDialog=new AppDialog.Builder(this).setTitle(DeviceLabel.readable(s.device)).setItems(new String[]{"Disconnect","Device information","Device appearance"},(dialog,index)->{
            if(index==0){Store.Snapshot live=PeakService.snapshot(this);if(live.connected&&!live.busy&&live.pending.isEmpty())PeakService.request(this,PeakService.DISCONNECT,-1);}
            else if(index==1)m95lambda$buildControl$15$comzeuspeakwidgetMainActivity(null);else DeviceAppearance.show(this,()->renderSnapshot(PeakService.snapshot(this)));
        }).setNegativeButton("Close",null).show();
    }
    private void buildControl(final LinearLayout root){
        root.setPadding(dp(20),dp(8),dp(20),dp(8));
        LinearLayout header=row(),identity=Ui.column(this);appearanceBadge=new ImageView(this);appearanceBadge.setContentDescription("Device illustration");LinearLayout.LayoutParams badgeLayout=new LinearLayout.LayoutParams(dp(36),dp(44));badgeLayout.rightMargin=dp(8);header.addView(appearanceBadge,badgeLayout);appearanceBadge.setVisibility(View.GONE);deviceTitle=text("Puffco+",17,palette.ink);deviceTitle.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));deviceTitle.setSingleLine(true);deviceTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        connection=text("Disconnected",13,palette.secondary);connection.setSingleLine(true);connection.setEllipsize(android.text.TextUtils.TruncateAt.END);identity.addView(deviceTitle);identity.addView(connection);header.addView(identity,new LinearLayout.LayoutParams(0,-2,1));
        connectionButton=button("Connect");connectionButton.setBackground(Ui.shape(this,palette.surface,12,palette.line));connectionButton.setTextSize(14);connectionButton.setPadding(dp(8),0,dp(8),0);LinearLayout.LayoutParams menuLp=new LinearLayout.LayoutParams(dp(88),dp(48));menuLp.setMarginStart(dp(12));header.addView(connectionButton,menuLp);connectionButton.setOnClickListener(v->deviceMenu());add(root,header,0);
        sessionRing=new SessionRing(this);sessionRing.control=true;root.addView(sessionRing,new LinearLayout.LayoutParams(-1,dp(300)));
        LinearLayout countdown=row();countdown.setGravity(Gravity.CENTER);sessionTime=text("",14,palette.secondary);sessionTime.setGravity(Gravity.CENTER);sessionTime.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));sessionTime.setFontFeatureSettings("tnum");sessionTime.setPadding(dp(12),dp(2),dp(12),dp(2));sessionTime.setBackground(Ui.shape(this,palette.well,16,palette.line));sessionTime.setVisibility(View.INVISIBLE);countdown.addView(sessionTime,new LinearLayout.LayoutParams(-2,dp(32)));root.addView(countdown,new LinearLayout.LayoutParams(-1,dp(32)));

        controlDetails=row();target=text("Target\n—",14,palette.secondary);duration=text("Duration\n—",14,palette.secondary);for(TextView field:new TextView[]{target,duration}){field.setGravity(Gravity.CENTER);field.setBackground(Ui.shape(this,palette.well,10,palette.line));}target.setContentDescription("Target temperature. Tap to edit.");target.setOnClickListener(v->m97lambda$buildControl$4$comzeuspeakwidgetMainActivity(v));pair(controlDetails,target,duration,54);add(root,controlDetails,0);controlDetails.setVisibility(Store.prefs(this).getBoolean("show_control_details",false)?View.VISIBLE:View.GONE);
        LinearLayout profileHeader=row();profileHeader.addView(text("Profile",14,palette.secondary),new LinearLayout.LayoutParams(0,-2,1));Button edit=controlAction("Edit favourites");edit.setTextSize(14);edit.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);edit.setContentDescription("Edit favourites");profileHeader.addView(edit,new LinearLayout.LayoutParams(-2,dp(48)));edit.setOnClickListener(v->editFavourites());add(root,profileHeader,0);
        quickProfiles=Ui.row(this);add(root,quickProfiles,0);start=Ui.button(this,"Start session",true);Ui.sessionAction(start,palette);add(root,start,12);start.setOnClickListener(v->m99lambda$buildControl$6$comzeuspeakwidgetMainActivity(v));
        hold=new HoldAction(start,()->m100lambda$buildControl$7$comzeuspeakwidgetMainActivity(),()->m101lambda$buildControl$8$comzeuspeakwidgetMainActivity(),i->m102lambda$buildControl$9$comzeuspeakwidgetMainActivity(i));
        boostButton=button("Boost");
        boostButton.setVisibility(View.GONE);
        boostButton.setEnabled(false);
        boostButton.setOnClickListener(v -> requestBoost());
        add(root,boostButton,8);
        message=text("",13,palette.secondary);message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);add(root,message,8);
        Ui.line(root,8);stealthSwitch=modeRow(root,"Stealth",true);lanternSwitch=modeRow(root,"Lantern",false);
        LinearLayout lighting=row();lightShortcut=controlAction("Lighting");lightShortcut.setSingleLine(true);lightShortcut.setOnClickListener(v->m92lambda$buildControl$12$comzeuspeakwidgetMainActivity(v));lighting.addView(lightShortcut,new LinearLayout.LayoutParams(0,dp(48),1));
        lightingValue=text("Choose",14,palette.secondary);lightingValue.setSingleLine(true);lightingValue.setEllipsize(android.text.TextUtils.TruncateAt.END);lightingValue.setMaxWidth(dp(160));lighting.addView(lightingValue,new LinearLayout.LayoutParams(-2,-2));lighting.setOnClickListener(v->lightShortcut.performClick());add(root,lighting,0);Ui.line(root,0);
        graphShortcut=controlAction("Session graph  ›");graphShortcut.setContentDescription("Session graph");graphShortcut.setOnClickListener(v->m93lambda$buildControl$13$comzeuspeakwidgetMainActivity(v));root.addView(graphShortcut,new LinearLayout.LayoutParams(-1,dp(48)));Ui.line(root,0);
        pages[0].addOnLayoutChangeListener((v,l,t,r,b,oldL,oldT,oldR,oldB)->m96lambda$buildControl$16$comzeuspeakwidgetMainActivity(root,v,l,t,r,b,oldL,oldT,oldR,oldB));
        root.addOnLayoutChangeListener((v,l,t,r,b,oldL,oldT,oldR,oldB)->{if(pages[0].getHeight()>0)m96lambda$buildControl$16$comzeuspeakwidgetMainActivity(root,v,l,t,r,b,oldL,oldT,oldR,oldB);});
    }

    private void buildProfiles(LinearLayout linearLayout) {

        add(linearLayout, text("Favourites · up to 3", 17, this.palette.ink), 0);
        cachedProfiles=text("",13,palette.secondary);add(linearLayout,cachedProfiles,6);
        this.favouriteProfiles = Ui.column(this);
        add(linearLayout, this.favouriteProfiles, 8);
        Button button = button("Add / edit favourites");
        add(linearLayout, button, 12);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m103lambda$buildProfiles$19$comzeuspeakwidgetMainActivity(view);
            }
        });
        add(linearLayout, text("On your device", 17, this.palette.ink), 16);
        this.profiles = Ui.column(this);
        add(linearLayout, this.profiles, 12);
        this.refresh = button("Refresh profiles");
        add(linearLayout, this.refresh, 8);
        this.refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m104lambda$buildProfiles$20$comzeuspeakwidgetMainActivity(view);
            }
        });
        Button button2 = button("Preset library");
        add(linearLayout, button2, 20);
        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m105lambda$buildProfiles$21$comzeuspeakwidgetMainActivity(view);
            }
        });
    }

    private TextView updateStatus;private Button updateCheck,updateInstall;private ProgressBar updateProgress;
    private void ensureUpdater(){if(updater!=null)return;updateStatus=text("",13,palette.secondary);updateCheck=button("Check for updates");updateInstall=button("Install downloaded update");updateProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);updateProgress.setIndeterminate(true);updateProgress.setVisibility(View.GONE);updater=new UpdateController(this,updateStatus,updateCheck,updateInstall,updateProgress);}
    private String settingsSection="";private Button connectionButton;private TextView cachedProfiles;
    private LinearLayout settingsCard;
    private Button appIconSetting;
    private Button settingsRow(LinearLayout root,String label,Runnable action){LinearLayout host=settingsCard!=null&&settingsCard.getParent()==root?settingsCard:root;Button b=button(label+"  ›");b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setTextSize(14);b.setPadding(dp(12),0,dp(12),0);b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x22555555),new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT),null));if(host.getChildCount()>0)Ui.line(host,0);host.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));b.setOnClickListener(v->action.run());return b;}
    private void section(String page){settingsSection=page;LinearLayout body=(LinearLayout)pages[2].getChildAt(0);body.removeAllViews();buildSettings(body);pages[2].scrollTo(0,0);}
    private void settingsGroup(LinearLayout root,String name){add(root,text(name,16,palette.ink),14);settingsCard=Ui.column(this);settingsCard.setBackground(Ui.shape(this,palette.well,12,palette.line));settingsCard.setPadding(dp(2),dp(2),dp(2),dp(2));add(root,settingsCard,6);}
    private void buildSettings(LinearLayout linearLayout) {
      if(!settingsSection.isEmpty()){LinearLayout top=row();Button back=button("‹");back.setContentDescription("Back to Settings");top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));back.setOnClickListener(v->section(""));top.addView(text(settingsSection,20,palette.ink),new LinearLayout.LayoutParams(0,-2,1));add(linearLayout,top,0);}
      if(settingsSection.equals("App preferences")){
      settingsRow(linearLayout,"Base appearance · Dark / Light / System",()->new AppDialog.Builder(this).setTitle("Base appearance").setSingleChoiceItems(new String[]{"Dark","Light","System"},java.util.Arrays.asList("dark","light","system").indexOf(Store.prefs(this).getString("theme","dark")),(d,i)->{Store.prefs(this).edit().remove("theme_preset").putString("theme",new String[]{"dark","light","system"}[i]).apply();PeakWidget.updateAll(this);d.dismiss();recreate();}).setNegativeButton("Cancel",null).show());
      settingsRow(linearLayout,"Accent source",()->m110lambda$buildSettings$26$comzeuspeakwidgetMainActivity(null));
      settingsRow(linearLayout,"Help & privacy",this::showHelp);settingsRow(linearLayout,"Open-source notices",this::showLicences);
        toggle(linearLayout, "Reduced motion", Store.prefs(this).getBoolean("reduced_motion", false), 12).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m111lambda$buildSettings$27$comzeuspeakwidgetMainActivity(compoundButton, z);
            }
        });
        add(linearLayout, text("Idle checks every 2 min. Disconnect after 10 min idle. Heating uses frequent updates.", 13, this.palette.secondary), 12);
        toggle(linearLayout, "Reconnect automatically", Store.prefs(this).getBoolean("auto_reconnect", true), 12).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m112lambda$buildSettings$28$comzeuspeakwidgetMainActivity(compoundButton, z);
            }
        });
        toggle(linearLayout, "Hold to start in Control · 0.8s", Store.prefs(this).getBoolean("hold_start", false), 12).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m113lambda$buildSettings$29$comzeuspeakwidgetMainActivity(compoundButton, z);
            }
        });
        toggle(linearLayout,"Show session on lock screen",Store.prefs(this).getBoolean("lock_details",false),12)
          .setOnCheckedChangeListener((view,on)->{
              Store.prefs(this).edit().putBoolean("lock_details",on).apply();
              LiveNotice.refresh(this);
          });
        add(linearLayout,text("Shows temperature, remaining time, battery and Stop. Your phone’s notification settings still apply.",13,palette.secondary),6);
        toggle(linearLayout,"Show target and duration",Store.prefs(this).getBoolean("show_control_details",false),12).setOnCheckedChangeListener((view,on)->{Store.prefs(this).edit().putBoolean("show_control_details",on).apply();renderSnapshot(PeakService.snapshot(this));});
        settingsRow(linearLayout,"Vibration · "+HapticLevel.LABELS[Haptics.level(this)],()->new AppDialog.Builder(this).setTitle("Vibration").setSingleChoiceItems(HapticLevel.LABELS,Haptics.level(this),(d,i)->{Haptics.setLevel(this,i);Haptics.confirm(this);lastSignature="";d.dismiss();section("");render();}).setNegativeButton("Cancel",null).show());
        return;
      }
      if(settingsSection.equals("Widgets")){Button edit=button("Main page · displayed profiles");add(linearLayout,edit,12);edit.setOnClickListener(v->editFavourites());toggle(linearLayout,"Start Control at 4×1",Store.prefs(this).getBoolean("compact_widget",false),12).setOnCheckedChangeListener((v,on)->m115lambda$buildSettings$31$comzeuspeakwidgetMainActivity(v,on));toggle(linearLayout,"Tap twice to start from widget",Store.prefs(this).getBoolean("widget_confirm_start",false),12).setOnCheckedChangeListener((v,on)->{Store.prefs(this).edit().putBoolean("widget_confirm_start",on).apply();PeakWidget.clearStartArms();PeakWidget.updateAll(this);});settingsRow(linearLayout,"Add home-screen widget",this::addWidget);return;}
      if(settingsSection.equals("App updates")){ensureUpdater();for(View view:new View[]{updateStatus,updateProgress,updateCheck,updateInstall}){if(view.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)view.getParent()).removeView(view);add(linearLayout,view,10);}add(linearLayout,text("Version "+version(),13,palette.secondary),8);toggle(linearLayout,"Check updates on open",Store.prefs(this).getBoolean("auto_updates",true),12).setOnCheckedChangeListener((v,on)->Store.prefs(this).edit().putBoolean("auto_updates",on).apply());updater.resume();return;}
      settingsGroup(linearLayout,"Appearance");
      settingsRow(linearLayout,"App theme · "+ThemeLibrary.currentName(this),()->AppearanceGallery.show(this,false,()->{if(!appearanceSignature.equals(appearanceSignature()))recreate();}));
      appIconSetting=settingsRow(linearLayout,"App icon · "+AppIcons.current(this).label,()->startActivity(new Intent(this,AppIconPickerActivity.class)));
      settingsRow(linearLayout,"Session effects",()->startActivity(new Intent(this,VisualSettingsActivity.class).putExtra("visual_page","effects")));
      settingsRow(linearLayout,"Circle style",()->startActivity(new Intent(this,LightingActivity.class).putExtra("circle_effects",true)));
      settingsRow(linearLayout,"Curve style · "+ThemeLibrary.STYLES[ThemeLibrary.style(this)],()->AppearanceGallery.show(this,true,()->section("")));
      settingsGroup(linearLayout,"App preferences");
      settingsRow(linearLayout,"Units · "+(Store.fahrenheit(this)?"°F":"°C"),()->new AppDialog.Builder(this).setTitle("Temperature units").setSingleChoiceItems(new String[]{"Celsius","Fahrenheit"},Store.fahrenheit(this)?1:0,(d,i)->{Store.prefs(this).edit().putBoolean("fahrenheit",i==1).apply();lastSignature="";PeakWidget.updateAll(this);d.dismiss();section("");render();}).setNegativeButton("Cancel",null).show());
      settingsRow(linearLayout,"Widgets",()->section("Widgets"));settingsRow(linearLayout,"App updates",()->section("App updates"));settingsRow(linearLayout,"App preferences",()->section("App preferences"));
      settingsGroup(linearLayout,"Device");settingsRow(linearLayout,"Device information",()->startActivity(new Intent(this,InsightsActivity.class).putExtra("page","info")));settingsRow(linearLayout,"Backups & restore",()->startActivity(new Intent(this,InsightsActivity.class).putExtra("page","backups")));
      settingsGroup(linearLayout,"Advanced");settingsRow(linearLayout,"Diagnostics",()->startActivity(new Intent(this,CurvesActivity.class).putExtra("page","diagnostics")));
    }

    private Button button(String str) {
        return Ui.button(this, str, false);
    }

    private void chooseDevice() {
        if (PeakService.instance != null) {
            toast("Disconnect before choosing another device");
        } else {
            beginScan();
        }
    }

    private void confirmStart() {
        if(ChamberCare.prompt(this,PeakService.snapshot(this),this::render))return;
        CurveProgram favourite=FavouriteItems.selected(this);if(favourite!=null){try{startForegroundService(FavouriteItems.start(this,PeakService.snapshot(this)));}catch(Exception e){toast(e.getMessage());startActivity(FavouriteItems.editor(this,favourite.id));}return;}
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if (!snapshot.readable() || snapshot.busy || !snapshot.pending.isEmpty() || snapshot.curveActive || !Protocol.idle(snapshot.state) || snapshot.selected < 0 || !snapshot.current().valid) {
            toast("Connect and select a profile while your Peak Pro is idle first");
            return;
        }
        PeakService.request(this, PeakService.START, snapshot.selected);
    }

    private void connectSaved() {
        if (!permissions()) {
            requestBluetooth(false);
            return;
        }
        if (Store.prefs(this).getString("address", "").isEmpty()) {
            beginScan();
            return;
        }
        BluetoothAdapter adapter = ((BluetoothManager) getSystemService(BluetoothManager.class)).getAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            try{startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),12);}catch(Exception e){toast("Enable Bluetooth, then tap Connect");}
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0 && !Store.prefs(this).getBoolean("notification_asked", false)) {
            Store.prefs(this).edit().putBoolean("notification_asked", true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 11);
        }
        PeakService.request(this, "connect", -1);
    }

    private void customAccent() {
        final EditText editText = new EditText(this);
        editText.setSingleLine(true);
        editText.setText(String.format("#%06X", Integer.valueOf(Store.prefs(this).getInt("accent_custom", -11819062) & 16777215)));
        new AppDialog.Builder(this).setTitle("Custom accent · #RRGGBB").setView(editText).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Save", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m124lambda$customAccent$39$comzeuspeakwidgetMainActivity(editText, dialogInterface, i);
            }
        }).show();
    }

    private void deviceDetails() {
        final Store.Snapshot snapshot = PeakService.snapshot(this);
        new AppDialog.Builder(this).setTitle("Devices").setMessage(snapshot.device + "\n" + (snapshot.fresh() ? "Connected" : snapshot.status) + ((!snapshot.fresh() || snapshot.battery < 0) ? "" : "\nDevice battery " + snapshot.battery + "%")).setPositiveButton(snapshot.connected ? "Disconnect" : "Reconnect", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m125lambda$deviceDetails$17$comzeuspeakwidgetMainActivity(snapshot, dialogInterface, i);
            }
        }).setNeutralButton("Scan for devices", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m126lambda$deviceDetails$18$comzeuspeakwidgetMainActivity(dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private int dp(float f) {
        return Ui.dp(this, f);
    }

    private void editFavourites() {
        if (favouritesDialog == null || !favouritesDialog.sheet.isShowing()) {
            favouritesDialog = new FavouritesDialog(this, null, () -> { lastSignature = ""; render(); });
            favouritesDialog.show();
        }
    }

    private void addCurveFavourite(LinearLayout parent, FavouriteItems.Item item, Store.Snapshot s, boolean tile) {
        CurveProgram curve=FavouriteItems.find(this,item.curveId);if(curve==null)return;
        Button b=button("∿ "+curve.name+"\n"+(s.connected?"Custom curve · "+Math.round(curve.durationMs()/1000f)+"s":"Saved on phone"));
        b.setTextSize(tile?12:14);b.setSelected(s.connected&&curve.id.equals(Store.prefs(this).getString("selected_favourite_curve","")));
        b.setEnabled(s.connected&&!s.busy&&s.pending.isEmpty()&&!s.curveActive&&Protocol.idle(s.state));
        b.setOnClickListener(v->{FavouriteItems.selectCurve(this,curve.id);lastSignature="";render();if(!FavouriteItems.prepared(PeakService.snapshot(this),curve))startActivity(FavouriteItems.editor(this,curve.id));});
        b.setOnLongClickListener(v->{startActivity(FavouriteItems.editor(this,curve.id));return true;});
        b.setContentDescription(curve.name+", custom curve"+(s.connected?"":". Saved on phone; connect to run"));
        profileBindings.add(new ProfileBinding(b,-1,curve.id));
        if(tile){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(60),1);lp.setMarginEnd(dp(4));parent.addView(b,lp);}else add(parent,b,6);
    }

    private void handlePage(Intent intent) {
        if(android.service.quicksettings.TileService.ACTION_QS_TILE_PREFERENCES.equals(intent.getAction())){
            intent.removeExtra("page");showPage(0);return;
        }
        incomingTab=intent.getIntExtra("_tab_from",-1);intent.removeExtra("_tab_from");
        String requested=intent.getStringExtra("page");if("analytics".equals(requested)||"curves".equals(requested)){intent.removeExtra("page");TabMotion.open(this,new Intent(this,"analytics".equals(requested)?InsightsActivity.class:CurveHubActivity.class),incomingTab>=0?incomingTab:(selectedPage==0?0:selectedPage==1?2:4),TabMotion.index(requested),false);incomingTab=-1;return;}
        String stringExtra = intent.getStringExtra("page");
        intent.removeExtra("page");
        int i = 1;
        if ("favourites".equals(stringExtra)) {
            showPage(1);
            editFavourites();
            return;
        }
        if (!"profiles".equals(stringExtra)) {
            if ("settings".equals(stringExtra)) {
                showPage(2);
                return;
            }
            i = 0;
            if (!"home".equals(stringExtra)) {
                if ("start".equals(stringExtra)) {
                    showPage(0);
                    confirmStart();
                    return;
                } else {
                    if ("connect".equals(stringExtra)) {
                        showPage(0);
                        connectSaved();
                        return;
                    }
                    return;
                }
            }
        }
        showPage(i);
    }

    private void heading(LinearLayout linearLayout, String str) {
        TextView textViewText = text(str, 26, this.palette.ink);
        textViewText.setTypeface(Typeface.create("sans-serif-medium", 0));
        add(linearLayout, textViewText, 0);
    }

    static WindowInsets lambda$build$2(View view, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
        return windowInsets;
    }

    static void lambda$editFavourites$48(List list, boolean[] zArr, DialogInterface dialogInterface, int i, DialogInterface dialogInterface2, int i2) {
        int iIntValue = ((Integer) list.remove(i2)).intValue();
        zArr[iIntValue] = false;
        AlertDialog alertDialog = (AlertDialog) dialogInterface;
        alertDialog.getListView().setItemChecked(iIntValue, false);
        zArr[i] = true;
        alertDialog.getListView().setItemChecked(i, true);
        list.add(i2, Integer.valueOf(i));
    }

    static boolean lambda$editFavourites$50(boolean[] zArr, Integer num) {
        return !zArr[num.intValue()];
    }

    private LinearLayout page(int i) {
        ScrollView scrollView = Ui.scroll(this);
        scrollView.setFillViewport(true);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setPadding(dp(20.0f), dp(20.0f), dp(20.0f), dp(28.0f));
        scrollView.addView(linearLayoutColumn);
        this.pages[i] = scrollView;
        this.pageHost.addView(scrollView, new FrameLayout.LayoutParams(-1, -1));
        return linearLayoutColumn;
    }

    private String lightingShortcutLabel(Store.Snapshot snapshot) {
        if (!snapshot.connected || snapshot.lanternUntil <= SystemClock.elapsedRealtime()) return "Lighting";
        for(String name:DeviceEffects.NAMES)if(name.equals(snapshot.lighting))return "Lighting · "+(name.equals("Music reactive")?"Music":name.split(" ")[0]);
        String mode;
        switch (snapshot.lighting) {
            case "Candle flicker": mode = "Candle"; break;
            case "Breathing": mode = "Breathing"; break;
            case "Circling": mode = "Circling"; break;
            case "Solid": mode = "Solid"; break;
            default: return "Lighting";
        }
        return "Lighting · " + mode;
    }

    private void pair(LinearLayout linearLayout, View view, View view2, int i) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, i < 0 ? i : dp(i), 1.0f);
        layoutParams.setMarginEnd(dp(8.0f));
        linearLayout.addView(view, layoutParams);
        if (i >= 0) {
            i = dp(i);
        }
        linearLayout.addView(view2, new LinearLayout.LayoutParams(0, i, 1.0f));
    }

    private boolean permissions() {
        return checkSelfPermission("android.permission.BLUETOOTH_SCAN") == 0 && checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == 0;
    }

    public void render() {
        renderSnapshot(PeakService.snapshot(this));
    }

    private void renderSnapshot(com.zeus.peakwidget.Store.Snapshot s) {
         if(cachedProfiles!=null)cachedProfiles.setText(s.connected?"Synced with "+DeviceLabel.readable(s.device):"Saved profiles · cached, not live device readings");
        boolean live=s.readable();
        boolean connecting=!s.connected&&(s.busy||s.pending.equals(PeakService.CONNECT)||s.status.startsWith("Reconnecting"));
        String linkStatus=s.status.startsWith("Reconnecting")?"Reconnecting…":"Connecting…";
        appearanceBadge.setVisibility(s.connected?View.VISIBLE:View.GONE);if(s.connected){String artKey=s.deviceAddress+":"+DeviceAppearance.edition(this,s)+":"+s.hardwareFamily+":"+palette.bg+":"+palette.ink+":"+palette.line;if(!artKey.equals(lastDeviceArtKey)){lastDeviceArtKey=artKey;appearanceBadge.setImageBitmap(DeviceGlyph.bitmap(this,s));}appearanceBadge.setContentDescription(DeviceAppearance.source(this,s));}else if(!lastDeviceArtKey.isEmpty()){lastDeviceArtKey="";appearanceBadge.setImageDrawable(null);}deviceTitle.setText(s.connected?DeviceLabel.readable(s.device):"Puffco+");deviceTitle.setVisibility(View.VISIBLE);
        connection.setText(live?"Connected"+(s.battery>=0?", "+s.battery+"% battery":""):s.connected?"Connected · updating readings":connecting?linkStatus:"Disconnected");
        connectionButton.setText(s.connected?"⋮":connecting?"…":"Connect");connectionButton.setTextSize(s.connected?24:14);connectionButton.setContentDescription(s.connected?"Device options":connecting?linkStatus:"Connect device");connectionButton.setEnabled(!connecting&&!s.busy&&s.pending.isEmpty());
        LinearLayout.LayoutParams menuLp=(LinearLayout.LayoutParams)connectionButton.getLayoutParams();int menuWidth=dp(s.connected?48:88);if(menuLp.width!=menuWidth){menuLp.width=menuWidth;connectionButton.setLayoutParams(menuLp);}
        boolean modesEnabled=s.connected&&!s.busy&&!s.curveActive&&s.pending.isEmpty()&&Protocol.idle(s.state);
        updatingModes=true;Ui.syncSwitch(stealthSwitch,s.stealthRequested||s.stealth==1);stealthSwitch.setEnabled(live&&!s.busy&&s.pending.isEmpty());
        String stealthDetail=s.stealthRequested&&!s.stealthConfirmed?"Requested":!live||s.stealth<0?"Unavailable":"";stealthState.setText(stealthDetail);stealthState.setVisibility(stealthDetail.isEmpty()?View.GONE:View.VISIBLE);stealthSwitch.setContentDescription("Stealth"+(stealthDetail.isEmpty()?"":", "+stealthDetail));
        Ui.syncSwitch(lanternSwitch,s.connected&&s.lanternUntil>SystemClock.elapsedRealtime());lanternSwitch.setEnabled(modesEnabled&&!s.stealthRequested&&s.stealth==0);String lanternDetail=!live?"Unavailable":s.stealthRequested||s.stealth!=0?"Blocked by Stealth":"";lanternState.setText(lanternDetail);lanternState.setVisibility(lanternDetail.isEmpty()?View.GONE:View.VISIBLE);lanternSwitch.setContentDescription("Lantern"+(lanternDetail.isEmpty()?"":", "+lanternDetail));updatingModes=false;
        boolean boosting=PeakService.BOOST.equals(s.pending);
        boostButton.setVisibility(s.boostVisible()?View.VISIBLE:View.GONE);
        boostButton.setEnabled(s.canBoost());
        boostButton.setText(boosting?"Boosting…":"Boost "+SessionBoost.amount(Store.fahrenheit(this)));
        String lightLabel=lightingShortcutLabel(s);lightingValue.setText(lightLabel.startsWith("Lighting · ")?lightLabel.substring(11):"Choose");lightShortcut.setContentDescription("Lighting settings"+(lightLabel.startsWith("Lighting · ")?". "+lightingValue.getText():""));
        if(live){if(resumed&&lastHapticState>=0&&(lastHapticState!=s.state||lastHapticSlot!=s.selected))Haptics.confirm(this);lastHapticState=s.state;lastHapticSlot=s.selected;}
        Store.Profile p=s.current();target.setText("Target\n"+(s.connected&&Float.isFinite(s.deviceTarget)?Store.formatTemp(s.deviceTarget,Store.fahrenheit(this)):s.connected&&p.valid?Store.formatTemp(p.temp,Store.fahrenheit(this)):"—"));float displayTotal=SessionTiming.total(s.curveActive,s.curveDuration,s.state,s.total,p.valid?p.duration:0);duration.setText("Duration\n"+(live&&Float.isFinite(displayTotal)?Protocol.clock(displayTotal):"—"));controlDetails.setVisibility(Store.prefs(this).getBoolean("show_control_details",false)?View.VISIBLE:View.GONE);sessionRing.update(s);
        float remaining=SessionPresentation.remaining(live,s.state,s.curveActive&&s.curveStarted,s.curveDuration,s.curveElapsed,s.total,s.elapsed);
        boolean pending=!s.pending.isEmpty();
        boolean ending=s.awaitingStart||s.curveActive||SessionControl.end(s.connected,live,s.state);
        boolean stopping=PeakService.END.equals(s.pending);
        boolean heatPending=stopping||PeakService.CURVE_START.equals(s.pending)||(!s.awaitingStart&&PeakService.START.equals(s.pending));
        String action=stopping?"Stopping…":heatPending?"Starting…":ending?"Stop":"Start session";
        boolean enabled=ending?!heatPending:!pending&&s.connected&&live&&!s.busy&&Protocol.idle(s.state)&&p.valid;
        CurveProgram chosenCurve=FavouriteItems.selected(this);
        if(!ending&&!pending&&chosenCurve!=null){
            action="Start curve";
            enabled=FavouriteItems.prepared(s,chosenCurve);
        }else if(action.equals("Start session")&&Store.prefs(this).getBoolean("hold_start",false)){
            action="Hold to start";
        }
        boolean clean=!ending&&!heatPending&&ChamberCare.due(this,s)!=null;
        if(clean){action=ChamberCare.ACTION;enabled=ChamberCare.idle(s);}
        String timeLabel=clean?"Chamber cleaning due":s.awaitingStart&&!stopping?"Checking start…":Float.isFinite(remaining)?Protocol.clock(remaining):s.connected&&!live?"Updating readings…":"";
        sessionTime.setText(timeLabel);
        sessionTime.setVisibility(timeLabel.isEmpty()?View.INVISIBLE:View.VISIBLE);
        sessionTime.setContentDescription(clean?ChamberCare.NOTICE:Float.isFinite(remaining)?"Session time remaining "+timeLabel:timeLabel);
        start.setActivated(ending);
        start.setEnabled(enabled);
        start.setText(action);
        start.setContentDescription(action);
        refresh.setEnabled(live&&!s.busy);
  if(startDialog!=null&&startDialog.isShowing()&&(!live||s.busy||!Protocol.idle(s.state)))startDialog.dismiss();
  String msg=s.curveActive?s.curveName+" · "+s.curveStatus:s.message;if(msg.isEmpty()&&!s.connected)msg=Store.prefs(this).getString("last_message","");if(msg.equals("Disconnected")||msg.startsWith("Connected.")||msg.startsWith("Selected ")||msg.contains("Chamber may still be hot")||msg.startsWith("Heat cycle ended")||msg.startsWith("Device reports an active"))msg="";if(!s.connected&&msg.isEmpty())msg="Not connected.";if(s.connected&&s.stealthRequested&&!s.stealthConfirmed)msg+=(msg.isEmpty()?"":"\n")+"Stealth requested · device blackout unconfirmed. Check Lighting for details.";if(msg.equals(ChamberCare.NOTICE))msg="";
  message.setText(msg);message.setVisibility(msg.isEmpty()?View.GONE:View.VISIBLE);
  boolean f=Store.fahrenheit(this);StringBuilder signature=new StringBuilder(s.connected+":"+s.deviceAddress+":"+f+Store.prefs(this).getString("favourites_v2",Arrays.toString(Store.favourites(this)))+Store.prefs(this).getString("selected_favourite_curve","")+Store.prefs(this).getString("curve_programs_v2",""));for(Store.Profile x:s.profiles)signature.append(x.name).append(x.temp).append(x.duration).append(x.valid).append(x.color);if(!signature.toString().equals(lastSignature)){lastSignature=signature.toString();profileBindings.clear();profiles.removeAllViews();quickProfiles.removeAllViews();favouriteProfiles.removeAllViews();for(Store.Profile x:s.profiles)addProfile(profiles,x,s);ArrayList<FavouriteItems.Item> favourites=FavouriteItems.list(this);for(FavouriteItems.Item item:favourites){if(item.curve()){addCurveFavourite(quickProfiles,item,s,true);addCurveFavourite(favouriteProfiles,item,s,false);}else{addTile(quickProfiles,s.profiles[item.slot],s);addProfile(favouriteProfiles,s.profiles[item.slot],s);}}if(favourites.isEmpty())add(favouriteProfiles,text("Add up to three saved profiles.",14,palette.secondary),8);if(favourites.isEmpty())add(quickProfiles,text("Choose displayed profiles in Settings.",14,palette.secondary),8);}
  refreshProfileBindings(s);
 }

    private void reorder() {
        final int[] iArrFavourites = Store.favourites(this);
        if (iArrFavourites.length < 2) {
            toast("Save at least two favourites to reorder");
            return;
        }
        Store.Snapshot snapshot = PeakService.snapshot(this);
        String[] strArr = new String[iArrFavourites.length];
        for (int i = 0; i < iArrFavourites.length; i++) {
            strArr[i] = snapshot.profiles[iArrFavourites[i]].name;
        }
        new AppDialog.Builder(this).setTitle("Move a favourite to first").setItems(strArr, new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i2) {
                MainActivity.this.m132lambda$reorder$53$comzeuspeakwidgetMainActivity(iArrFavourites, dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    private void requestBluetooth(boolean z) {
        this.scanAfterPermission = z;
        requestPermissions(new String[]{"android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT"}, 10);
    }

    private LinearLayout row() {
        return Ui.row(this);
    }

    private void showHelp() {
        new AppDialog.Builder(this).setTitle("Help & privacy").setMessage("Close Puffco Connect before pairing. Enable pairing mode on your Peak Pro if it does not appear. Nearby devices permission is required.\n\nEnd stops heating when the Bluetooth command succeeds. If the connection drops, use the device button. Disconnecting Bluetooth does not stop a heat cycle. Pause is not supported. Temperature is not a guarantee that the chamber is safe to touch or clean.\n\nOnly the four device profiles are read. Sync cloud-only profiles with Puffco Connect first. Firmware writes are never made. Deliberate profile edits and device lantern changes are acknowledged and checked before confirmation.\n\nDevice information and preferences stay in app-private storage. No analytics, advertising or location collection. Internet is used only for GitHub app updates; no device readings are uploaded. GitHub receives normal request data such as IP address. Android asks before installing an update.\n\nUninstalling clears local data. Encrypted file backups are available under Backups & restore. Automatic backups and lock-screen details are off by default. Files saved to a synced folder follow that provider’s settings. Keep your recovery password safe.").setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private void showLicences() {
        try {
            InputStream inputStreamOpen = getAssets().open("THIRD_PARTY_NOTICES.txt");
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[4096];
            while (true) {
                int i = inputStreamOpen.read(bArr);
                if (i == -1) {
                    inputStreamOpen.close();
                    new AppDialog.Builder(this).setTitle("Open-source notices").setMessage(byteArrayOutputStream.toString("UTF-8")).setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
                    return;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            }
        } catch (Exception e) {
            toast("See notices in the source bundle");
        }
    }

    private int incomingTab=-1;
    private void showPage(int i) {
        int previousTab=incomingTab>=0?incomingTab:(selectedPage==0?0:selectedPage==1?2:4);incomingTab=-1;
        int next=Math.max(0,Math.min(2,i));
        if(!returningBack && next!=selectedPage){pageHistory.push(selectedPage);while(pageHistory.size()>30)pageHistory.removeLast();}

        if (i != 0 && this.hold != null) {
            this.hold.cancel();
        }
        if (this.sessionRing != null) {
            this.sessionRing.running(this.resumed && i == 0);
        }
        this.selectedPage = Math.max(0, Math.min(2, i));
        int i2 = 0;
        while (i2 < 3) {
            this.pages[i2].setVisibility(i2 == this.selectedPage ? 0 : 8);
            i2++;
        }
        int i3 = this.selectedPage == 0 ? 0 : this.selectedPage == 1 ? 2 : 4;
        for(ScrollView page:pages){page.animate().cancel();page.setTranslationX(0);}
        TabMotion.page(this,null,pages[selectedPage],previousTab,i3);
        String[] strArr = {"Control", "Curves", "Profiles", "Analytics", "Settings"};
        int i4 = 0;
        while (i4 < 5) {
            this.nav[i4].setSelected(i4 == i3);
            Button button = this.nav[i4];
            ThemeSpec.Palette palette = this.palette;
            button.setTextColor(i4 == i3 ? palette.ink : palette.secondary);
            this.nav[i4].setContentDescription(strArr[i4] + (i4 == i3 ? " tab, selected" : " tab"));
            i4++;
        }
    }

    public void stopScan() {
        if (this.scanTimeout != null) {
            this.handler.removeCallbacks(this.scanTimeout);
            this.scanTimeout = null;
        }
        if (this.scanner != null && this.scanCallback != null) {
            try {
                this.scanner.stopScan(this.scanCallback);
            } catch (Exception e) {
            }
        }
        this.scanCallback = null;
        this.scanner = null;
    }

    private TextView text(String str, int i, int i2) {
        return Ui.text(this, str, i, i2);
    }

    public void toast(String str) {
        Toast.makeText(this, str, 1).show();
    }

    private Switch toggle(LinearLayout linearLayout, String str, boolean z, int i) {
        Switch r0 = Ui.switchControl(this);
        r0.setText(str);
        r0.setTextSize(15.0f);
        r0.setTextColor(this.palette.ink);
        r0.setMinHeight(dp(48.0f));
        r0.setChecked(z);
        add(linearLayout, r0, i);
        return r0;
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "—";
        }
    }

    void m82lambda$addProfile$41$comzeuspeakwidgetMainActivity(Store.Profile profile, DialogInterface dialogInterface, int i) {
        PeakService.request(this, "select", profile.slot);
    }

    void m83lambda$addProfile$42$comzeuspeakwidgetMainActivity(Store.Profile profile, DialogInterface dialogInterface, int i) {
        PresetLibrary.edit(this, profile.name, profile.temp, profile.duration);
    }

    void m84lambda$addProfile$43$comzeuspeakwidgetMainActivity(final Store.Profile profile, View view) {
        new AppDialog.Builder(this).setTitle(profile.name).setMessage(profile.details(Store.fahrenheit(this)) + "\n" + profile.lighting).setPositiveButton("Select", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m82lambda$addProfile$41$comzeuspeakwidgetMainActivity(profile, dialogInterface, i);
            }
        }).setNeutralButton("Edit local preset", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m83lambda$addProfile$42$comzeuspeakwidgetMainActivity(profile, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    void m85lambda$addTile$40$comzeuspeakwidgetMainActivity(Store.Profile profile, View view) {
        PeakService.request(this, "select", profile.slot);
    }

    void m86lambda$beginScan$45$comzeuspeakwidgetMainActivity(DialogInterface dialogInterface, int i) {
        if (i < 0 || i >= this.devices.size()) {
            return;
        }
        BluetoothDevice bluetoothDevice = this.devices.get(i);
        stopScan();
        String string = Store.prefs(this).getString("address", "");
        String name = bluetoothDevice.getName();
        SharedPreferences.Editor editorPutString = Store.prefs(this).edit().putString("address", bluetoothDevice.getAddress());
        if (name == null) {
            name = "Peak Pro";
        }
        SharedPreferences.Editor editorPutString2 = editorPutString.putString("device_name", name).putString("last_message", "");
        if (!string.equals(bluetoothDevice.getAddress())) {
            editorPutString2.remove("profiles");
        }
        editorPutString2.apply();
        connectSaved();
    }

    void m87lambda$beginScan$46$comzeuspeakwidgetMainActivity(DialogInterface dialogInterface) {
        stopScan();
    }

    void m88lambda$beginScan$47$comzeuspeakwidgetMainActivity() {
        stopScan();
        if (this.scanDialog == null || !this.scanDialog.isShowing()) {
            return;
        }
        this.scanDialog.setTitle(this.devices.isEmpty() ? "No devices found" : "Choose your Peak Pro");
        if (this.devices.isEmpty()) {
            toast("Close Puffco Connect, enable device pairing, then scan again.");
        }
    }

    void m89lambda$build$3$comzeuspeakwidgetMainActivity(int i, View view) {
        if (i == 1) {
            TabMotion.open(this,new Intent(this,CurveHubActivity.class),selectedPage==0?0:selectedPage==1?2:4,1,false);
        } else {
            if(i==3)TabMotion.open(this,new Intent(this,InsightsActivity.class),selectedPage==0?0:selectedPage==1?2:4,3,false);else showPage(i==0?0:i==2?1:2);
        }
    }

    void m90lambda$buildControl$10$comzeuspeakwidgetMainActivity(View view) {Store.Snapshot snapshot=PeakService.snapshot(this);startForegroundService(new Intent(this,PeakService.class).setAction(PeakService.STEALTH).putExtra("enabled",!(snapshot.stealthRequested||snapshot.stealth==1)));}

    void m91lambda$buildControl$11$comzeuspeakwidgetMainActivity(View view) {DeviceActions.toggleLantern(this);}

    void m92lambda$buildControl$12$comzeuspeakwidgetMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) LightingActivity.class));
    }

    void m93lambda$buildControl$13$comzeuspeakwidgetMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) CurvesActivity.class).putExtra("page", "graph"));
    }

    private void requestBoost() {
        Store.Snapshot s=PeakService.snapshot(this);
        if(!s.canBoost()||!boostButton.isEnabled()){
            renderSnapshot(s);
            return;
        }
        boostButton.setEnabled(false);
        PeakService.request(this, PeakService.BOOST, s.selected);
    }

    void m95lambda$buildControl$15$comzeuspeakwidgetMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) CurvesActivity.class).putExtra("page", "device"));
    }

    void m96lambda$buildControl$16$comzeuspeakwidgetMainActivity(LinearLayout linearLayout, View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
        int paddingTop = linearLayout.getPaddingTop() + linearLayout.getPaddingBottom();
        for (int i9 = 0; i9 < linearLayout.getChildCount(); i9++) {
            View childAt = linearLayout.getChildAt(i9);
            if (childAt != this.sessionRing && childAt.getVisibility() != 8) {
                LinearLayout.LayoutParams layoutParams = (LinearLayout.LayoutParams) childAt.getLayoutParams();
                paddingTop += childAt.getMeasuredHeight() + layoutParams.topMargin + layoutParams.bottomMargin;
            }
        }
        int iMax = Math.min(linearLayout.getWidth(),Math.max(dp(224.0f),Math.min(dp(360.0f),this.pages[0].getHeight()-paddingTop)));
        if (this.sessionRing.getLayoutParams().height != iMax) {
            this.sessionRing.getLayoutParams().height = iMax;
            this.sessionRing.requestLayout();
        }
    }

    void m97lambda$buildControl$4$comzeuspeakwidgetMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) CurvesActivity.class).putExtra("page", "target"));
    }

    void m98lambda$buildControl$5$comzeuspeakwidgetMainActivity(View view) {
        editFavourites();
    }

    void m99lambda$buildControl$6$comzeuspeakwidgetMainActivity(View view) {
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if (snapshot.awaitingStart || snapshot.curveActive || SessionControl.end(snapshot.connected, snapshot.readable(), snapshot.state)) {
            PeakService.request(this, "end", -1);
            return;
        }
        // A stale Stop button must never start a new cycle after the device goes idle.
        if("Stop".contentEquals(start.getText())){render();return;}
        if(ChamberCare.prompt(this,snapshot,this::render))return;
        if(ChamberCare.ACTION.contentEquals(start.getText())){render();return;}
        if (!snapshot.connected) {
            connectSaved();
        } else if (Store.prefs(this).getBoolean("hold_start", false)) {
            toast("Hold Start for 0.8 seconds, or turn this option off in Settings");
        } else {
            confirmStart();
        }
    }

    boolean m100lambda$buildControl$7$comzeuspeakwidgetMainActivity() {
        Store.Snapshot snapshot = PeakService.snapshot(this);
        return this.resumed && this.selectedPage == 0 && ChamberCare.due(this,snapshot)==null && !ChamberCare.ACTION.contentEquals(start.getText()) && Store.prefs(this).getBoolean("hold_start", false) && snapshot.connected && !snapshot.busy && !snapshot.curveActive && snapshot.pending.isEmpty() && Protocol.idle(snapshot.state) && snapshot.current().valid;
    }

    int m101lambda$buildControl$8$comzeuspeakwidgetMainActivity() {
        return PeakService.snapshot(this).selected;
    }

    void m102lambda$buildControl$9$comzeuspeakwidgetMainActivity(int i) {
        if(FavouriteItems.selected(this)!=null){confirmStart();return;}PeakService.request(this, "start", i);
    }

    void m103lambda$buildProfiles$19$comzeuspeakwidgetMainActivity(View view) {
        editFavourites();
    }

    void m104lambda$buildProfiles$20$comzeuspeakwidgetMainActivity(View view) {
        PeakService.request(this, "refresh", -1);
    }

    void m105lambda$buildProfiles$21$comzeuspeakwidgetMainActivity(View view) {
        PresetLibrary.open(this);
    }

    void m106lambda$buildSettings$22$comzeuspeakwidgetMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) CurvesActivity.class).putExtra("page", "appearance"));
    }

    void m107lambda$buildSettings$23$comzeuspeakwidgetMainActivity(String str, View view) {
        if (str.equals(Store.prefs(this).getString("theme", "dark")) && Store.prefs(this).getString("theme_preset", "").isEmpty()) {
            return;
        }
        Store.prefs(this).edit().putString("theme", str).remove("theme_preset").apply();
        PeakWidget.updateAll(this);
        recreate();
    }

    void m108lambda$buildSettings$24$comzeuspeakwidgetMainActivity(View view) {
        startActivity(new Intent(this, (Class<?>) LightingActivity.class).putExtra("circle_effects", true));
    }

    void m109lambda$buildSettings$25$comzeuspeakwidgetMainActivity(DialogInterface dialogInterface, int i) {
        Store.prefs(this).edit().putString("accent_source", new String[]{"device", "profile", "experience", "custom"}[i]).apply();
        if (i == 3) {
            customAccent();
        } else {
            PeakWidget.updateAll(this);
            render();
        }
    }

    void m110lambda$buildSettings$26$comzeuspeakwidgetMainActivity(View view) {
        new AppDialog.Builder(this).setTitle("Accent source").setItems(new String[]{"Match device", "Match selected profile", "Circle effect", "Custom colour"}, new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m109lambda$buildSettings$25$comzeuspeakwidgetMainActivity(dialogInterface, i);
            }
        }).show();
    }

    void m111lambda$buildSettings$27$comzeuspeakwidgetMainActivity(CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean("reduced_motion", z).apply();
        render();
    }

    void m112lambda$buildSettings$28$comzeuspeakwidgetMainActivity(CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean("auto_reconnect", z).apply();
    }

    void m113lambda$buildSettings$29$comzeuspeakwidgetMainActivity(CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean("hold_start", z).apply();
    }


    void m115lambda$buildSettings$31$comzeuspeakwidgetMainActivity(CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean("compact_widget", z).apply();
        PeakWidget.applyMode(this);
        PeakWidget.updateAll(this);
    }

    void m116lambda$buildSettings$32$comzeuspeakwidgetMainActivity(CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean("fahrenheit", z).apply();
        this.lastSignature = "";
        render();
        PeakWidget.updateAll(this);
    }

    void m117lambda$buildSettings$33$comzeuspeakwidgetMainActivity(View view) {
        addWidget();
    }

    void m118lambda$buildSettings$34$comzeuspeakwidgetMainActivity(CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean("auto_updates", z).apply();
    }

    void m119lambda$buildSettings$35$comzeuspeakwidgetMainActivity(View view) {
        chooseDevice();
    }

    void m120lambda$buildSettings$36$comzeuspeakwidgetMainActivity(View view) {
        PeakService.request(this, "disconnect", -1);
    }

    void m121lambda$buildSettings$37$comzeuspeakwidgetMainActivity(View view) {
        showHelp();
    }

    void m122lambda$buildSettings$38$comzeuspeakwidgetMainActivity(View view) {
        showLicences();
    }

    void m123lambda$confirmStart$44$comzeuspeakwidgetMainActivity(int i, DialogInterface dialogInterface, int i2) {
        if(FavouriteItems.selected(this)!=null){confirmStart();return;}PeakService.request(this, "start", i);
    }

    void m124lambda$customAccent$39$comzeuspeakwidgetMainActivity(EditText editText, DialogInterface dialogInterface, int i) {
        try {
            if (!editText.getText().toString().matches("#[0-9a-fA-F]{6}")) {
                throw new Exception();
            }
            Store.prefs(this).edit().putInt("accent_custom", Color.parseColor(editText.getText().toString())).apply();
            PeakWidget.updateAll(this);
            render();
        } catch (Exception e) {
            toast("Use a six-digit hex colour, such as #4BA7CA");
        }
    }

    void m125lambda$deviceDetails$17$comzeuspeakwidgetMainActivity(Store.Snapshot snapshot, DialogInterface dialogInterface, int i) {
        if (snapshot.connected) {
            PeakService.request(this, "disconnect", -1);
        } else {
            connectSaved();
        }
    }

    void m126lambda$deviceDetails$18$comzeuspeakwidgetMainActivity(DialogInterface dialogInterface, int i) {
        chooseDevice();
    }

    void m127lambda$editFavourites$49$comzeuspeakwidgetMainActivity(final boolean[] zArr, String[] strArr, final List list, final DialogInterface dialogInterface, final int i, boolean z) {
        if (z) {
            int i2 = 0;
            for (int i3 = 0; i3 < zArr.length; i3++) {
                if (i3 != i && zArr[i3]) {
                    i2++;
                }
            }
            if (i2 >= 3) {
                zArr[i] = false;
                ((AlertDialog) dialogInterface).getListView().setItemChecked(i, false);
                new AppDialog.Builder(this).setTitle("Replace a favourite").setItems(new String[]{strArr[((Integer) list.get(0)).intValue()], strArr[((Integer) list.get(1)).intValue()], strArr[((Integer) list.get(2)).intValue()]}, new DialogInterface.OnClickListener() {
                    @Override
                    public final void onClick(DialogInterface dialogInterface2, int i4) {
                        MainActivity.lambda$editFavourites$48(list, zArr, dialogInterface, i, dialogInterface2, i4);
                    }
                }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
                return;
            }
        }
        zArr[i] = z;
        if (z && !list.contains(Integer.valueOf(i))) {
            list.add(Integer.valueOf(i));
        }
        if (z) {
            return;
        }
        list.remove(Integer.valueOf(i));
    }

    void m128lambda$editFavourites$51$comzeuspeakwidgetMainActivity(List list, final boolean[] zArr, DialogInterface dialogInterface, int i) {
        list.removeIf(new Predicate() {
            @Override
            public final boolean test(Object obj) {
                return MainActivity.lambda$editFavourites$50(zArr, (Integer) obj);
            }
        });
        for (int i2 = 0; i2 < 4; i2++) {
            if (zArr[i2] && !list.contains(Integer.valueOf(i2))) {
                list.add(Integer.valueOf(i2));
            }
        }
        Store.favourites(this, list);
        this.lastSignature = "";
        render();
        PeakWidget.updateAll(this);
    }

    void m129lambda$editFavourites$52$comzeuspeakwidgetMainActivity(DialogInterface dialogInterface, int i) {
        reorder();
    }

    void m130lambda$onCreate$0$comzeuspeakwidgetMainActivity(DialogInterface dialogInterface, int i) {
        Store.prefs(this).edit().putBoolean("intro_seen", true).apply();
        handlePage(getIntent());
    }

    void m131lambda$onCreate$1$comzeuspeakwidgetMainActivity() {
        handlePage(getIntent());
    }

    void m132lambda$reorder$53$comzeuspeakwidgetMainActivity(int[] iArr, DialogInterface dialogInterface, int i) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(Integer.valueOf(iArr[i]));
        for (int i2 : iArr) {
            if (i2 != iArr[i]) {
                arrayList.add(Integer.valueOf(i2));
            }
        }
        Store.favourites(this, arrayList);
        this.lastSignature = "";
        render();
        PeakWidget.updateAll(this);
    }

    @Override
    public void onCreate(Bundle bundle) {
        setTheme(Ui.light(this) ? R.style.AppThemeLight : R.style.AppTheme);
        super.onCreate(bundle);
        this.appearanceSignature = appearanceSignature();
        this.palette = Ui.colors(this);
        this.selectedPage = bundle == null ? 0 : bundle.getInt("page", 0);settingsSection=bundle==null?"":bundle.getString("settings_section","");
        if(bundle!=null){java.util.ArrayList<Integer> savedHistory=bundle.getIntegerArrayList("page_history");if(savedHistory!=null)pageHistory.addAll(savedHistory);}

        build();
        render();
        showPage(this.selectedPage);
        if (bundle != null && bundle.containsKey("favourites_draft")) {
            final Bundle restoredDraft = bundle.getBundle("favourites_draft");
            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                favouritesDialog = new FavouritesDialog(this, restoredDraft, () -> { lastSignature = ""; render(); });
                favouritesDialog.show();
            });
        }
        if (Store.prefs(this).getBoolean("intro_seen", false)) {
            this.handler.post(new Runnable() {
                @Override
                public final void run() {
                    MainActivity.this.m131lambda$onCreate$1$comzeuspeakwidgetMainActivity();
                }
            });
        } else {
            new AppDialog.Builder(this).setTitle("Connect your Peak Pro").setMessage("Close Puffco Connect before pairing. Choose your device, then check its saved profiles before your first session.\n\nThis independent app has not been verified on your hardware. If Bluetooth drops, use the device button to end heating. Pause is not supported.").setPositiveButton("Continue", new DialogInterface.OnClickListener() {
                @Override
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.m130lambda$onCreate$0$comzeuspeakwidgetMainActivity(dialogInterface, i);
                }
            }).show();
        }
    }

    @Override
    public void onDestroy() {
        if (this.updater != null) {
            this.updater.close();
        }
        this.handler.removeCallbacksAndMessages(null);
        stopScan();
        if (favouritesDialog != null) favouritesDialog.sheet.dismiss();
        super.onDestroy();
    }

    @Override
    public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handlePage(intent);
    }

    @Override
    public void onPause() {
        this.resumed = false;
        if (this.hold != null) {
            this.hold.cancel();
        }
        if (this.sessionRing != null) {
            this.sessionRing.running(false);
        }
        this.handler.removeCallbacks(this.ticker);
        stopScan();
        super.onPause();
    }

    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==12&&result==RESULT_OK)connectSaved();}
    @Override
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == 10) {
            if (!permissions()) {
                toast("Nearby devices permission is required to connect");
            } else if (this.scanAfterPermission) {
                beginScan();
            } else {
                connectSaved();
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (appIconSetting != null) appIconSetting.setText("App icon · " + AppIcons.current(this).label + "  ›");
        if (!this.appearanceSignature.equals(appearanceSignature())) {
            getWindow().getDecorView().setVisibility(4);
            recreate();
            return;
        }
        this.resumed = true;
        this.ticker.run();
        if (this.sessionRing != null) {
            this.sessionRing.running(this.selectedPage == 0);
        }
        if (this.updater != null) {
            this.updater.resume();
        }
        PeakWidget.updateAll(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle bundle) {
        if (favouritesDialog != null && favouritesDialog.sheet.isShowing()) bundle.putBundle("favourites_draft", favouritesDialog.state());
        bundle.putInt("page", this.selectedPage);
        bundle.putIntegerArrayList("page_history",new java.util.ArrayList<Integer>(pageHistory));
        super.onSaveInstanceState(bundle);bundle.putString("settings_section",settingsSection);
    }

    @Override
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (z || this.hold == null) {
            return;
        }
        this.hold.cancel();
    }
}
