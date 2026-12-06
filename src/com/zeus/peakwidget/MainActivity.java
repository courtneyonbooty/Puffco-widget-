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
    private TextView deviceTitle;
    private TextView activeProfile;
    private TextView battery;
    private Button boostButton;
    private TextView connection;
    private Button deviceAction;
    private BatteryView deviceBattery;
    private TextView duration;
    private LinearLayout favouriteProfiles;
    private FavouritesDialog favouritesDialog;
    private ProgressBar heatProgress;
    private HoldAction hold;
    private Button lanternButton;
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
    private Button stealthButton;
    private TextView target;
    private TextView temperature;
    private UpdateController updater;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int lastHapticState = -1;
    private int lastHapticSlot = -1;
    private String lastSignature = "";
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
        linearLayout.addView(button, layoutParams);
    }

    private void addWidget() {
        AppWidgetManager appWidgetManager = (AppWidgetManager) getSystemService(AppWidgetManager.class);
        if (appWidgetManager.isRequestPinAppWidgetSupported()) {
            appWidgetManager.requestPinAppWidget(new ComponentName(this, (Class<?>) PeakWidget.class), null, null);
        } else {
            new AppDialog.Builder(this).setTitle("Add a widget").setMessage("Long-press your home screen, open Widgets and select Puffco+.").setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
        }
    }

    private String appearanceSignature() {
        return Store.prefs(this).getString("theme", "dark") + ":" + Store.prefs(this).getString("theme_preset", "") + ":" + (getResources().getConfiguration().uiMode & 48) + ":" + Store.prefs(this).getBoolean("motion_enabled",false) + ":" + Store.prefs(this).getInt("motion_preset",-1);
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

    private void styleConnectionButton(boolean connected){
        if(Boolean.valueOf(connected).equals(connectionButton.getTag()))return;connectionButton.setTag(connected);
        if(!connected){connectionButton.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[0]},new int[]{palette.disabled,palette.ink}));connectionButton.setBackground(Ui.shape(this,palette.well,12,palette.line));return;}
        int red=Ui.light(this)?0xffa63742:0xffefa4a4;connectionButton.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[0]},new int[]{palette.disabled,red}));
        connectionButton.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x22cc6666),Ui.shape(this,Accent.mix(palette.well,red,.07f),12,Accent.mix(palette.line,red,.50f)),null));
    }

    private ImageView deviceBadge;

    private void buildControl(final LinearLayout linearLayout) {
        LinearLayout header=row();header.setPadding(dp(8),dp(8),dp(8),dp(8));header.setBackground(Ui.shape(this,palette.well,12,palette.line));
        deviceBadge=new ImageView(this);header.addView(deviceBadge,new LinearLayout.LayoutParams(dp(28),dp(32)));
        LinearLayout identity=Ui.column(this);deviceTitle=text("",15,palette.ink);connection=text("Disconnected",12,palette.secondary);identity.addView(deviceTitle);identity.addView(connection);LinearLayout.LayoutParams identityLp=new LinearLayout.LayoutParams(0,-2,1);identityLp.setMarginStart(dp(6));header.addView(identity,identityLp);
        deviceBattery=new BatteryView(this);header.addView(deviceBattery,new LinearLayout.LayoutParams(dp(52),dp(24)));
        connectionGlyph=new ImageView(this);LinearLayout.LayoutParams bluetoothLp=new LinearLayout.LayoutParams(dp(16),dp(20));bluetoothLp.setMarginStart(dp(4));bluetoothLp.setMarginEnd(dp(10));header.addView(connectionGlyph,bluetoothLp);
        connectionButton=button("Connect");connectionButton.setTextSize(12);connectionButton.setPadding(dp(5),0,dp(5),0);header.addView(connectionButton,new LinearLayout.LayoutParams(dp(88),dp(48)));add(linearLayout,header,0);
        connectionButton.setOnClickListener(v->{Store.Snapshot live=PeakService.snapshot(this);if(live.busy||!live.pending.isEmpty())return;if(live.connected)PeakService.request(this,PeakService.DISCONNECT,-1);else connectSaved();});
        this.sessionRing = new SessionRing(this);
        add(linearLayout, this.sessionRing, 0);
        this.sessionRing.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(Math.max(180.0f, Math.min(280.0f, (getResources().getDisplayMetrics().heightPixels / getResources().getDisplayMetrics().density) - 480.0f)))));
        LinearLayout linearLayoutRow2 = row();
        this.target = text("Target\n—", 14, this.palette.secondary);
        this.duration = text("Duration\n—", 14, this.palette.secondary);
        this.target.setGravity(17);this.target.setBackground(Ui.shape(this,palette.well,10,palette.line));
        this.duration.setGravity(17);this.duration.setBackground(Ui.shape(this,palette.well,10,palette.line));
        this.target.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m97lambda$buildControl$4$comzeuspeakwidgetMainActivity(view);
            }
        });
        this.target.setContentDescription("Target temperature. Tap to edit.");
        pair(linearLayoutRow2, this.target, this.duration, 48);
        add(linearLayout, linearLayoutRow2, 0);
        LinearLayout linearLayoutRow3 = row();
        linearLayoutRow3.addView(text("Favourites", 18, this.palette.ink), new LinearLayout.LayoutParams(-2, -2));
        android.widget.ImageButton editFav=new android.widget.ImageButton(this);editFav.setImageResource(R.drawable.ic_edit);editFav.setImageTintList(ColorStateList.valueOf(palette.secondary));editFav.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x22555555),null,Ui.shape(this,0xffffffff,24,0)));editFav.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);editFav.setPadding(dp(8),dp(13),dp(18),dp(13));editFav.setContentDescription("Edit favourites");editFav.setTooltipText("Edit favourites");linearLayoutRow3.addView(editFav,new LinearLayout.LayoutParams(dp(48),dp(48)));editFav.setOnClickListener(v->editFavourites());add(linearLayout, linearLayoutRow3, 0);
        this.quickProfiles = Ui.row(this);
        add(linearLayout, this.quickProfiles, 0);
        this.start = Ui.button(this, "Reconnect", true);
        add(linearLayout, this.start, 12);
        this.start.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m99lambda$buildControl$6$comzeuspeakwidgetMainActivity(view);
            }
        });
        this.hold = new HoldAction(this.start, new BooleanSupplier() {
            @Override
            public final boolean getAsBoolean() {
                return MainActivity.this.m100lambda$buildControl$7$comzeuspeakwidgetMainActivity();
            }
        }, new IntSupplier() {
            @Override
            public final int getAsInt() {
                return MainActivity.this.m101lambda$buildControl$8$comzeuspeakwidgetMainActivity();
            }
        }, new IntConsumer() {
            @Override
            public final void accept(int i) {
                MainActivity.this.m102lambda$buildControl$9$comzeuspeakwidgetMainActivity(i);
            }
        });
        this.message = text("", 13, this.palette.secondary);
        this.message.setAccessibilityLiveRegion(1);
        add(linearLayout, this.message, 12);
        LinearLayout linearLayoutRow4 = row();
        this.stealthButton = button("Stealth —");
        this.lanternButton = button("Lantern —");
        pair(linearLayoutRow4, this.stealthButton, this.lanternButton, 48);
        add(linearLayout, linearLayoutRow4, 8);
        this.stealthButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m90lambda$buildControl$10$comzeuspeakwidgetMainActivity(view);
            }
        });
        this.lanternButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m91lambda$buildControl$11$comzeuspeakwidgetMainActivity(view);
            }
        });
        this.lightShortcut = button("Device lighting  ›");

        this.lightShortcut.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m92lambda$buildControl$12$comzeuspeakwidgetMainActivity(view);
            }
        });
        LinearLayout linearLayoutRow5 = row();
        Button button2 = button("Session graph  ›");
        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m93lambda$buildControl$13$comzeuspeakwidgetMainActivity(view);
            }
        });
        this.boostButton = button("Boost +5.6°C · +15s");
        add(linearLayout, this.boostButton, 8);
        this.boostButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m94lambda$buildControl$14$comzeuspeakwidgetMainActivity(view);
            }
        });
        Button button3 = button("Device information");
        this.lightShortcut.setText("Lighting");this.lightShortcut.setSingleLine(true);this.lightShortcut.setEllipsize(android.text.TextUtils.TruncateAt.END);this.lightShortcut.setTextSize(14);this.lightShortcut.setPadding(dp(8),dp(8),dp(8),dp(8));pair(linearLayoutRow5,this.lightShortcut,button2,48);
        add(linearLayout, linearLayoutRow5, 8);
        button3.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m95lambda$buildControl$15$comzeuspeakwidgetMainActivity(view);
            }
        });
        this.pages[0].addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public final void onLayoutChange(View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
                MainActivity.this.m96lambda$buildControl$16$comzeuspeakwidgetMainActivity(linearLayout, view, i, i2, i3, i4, i5, i6, i7, i8);
            }
        });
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
    private String settingsSection="";private Button connectionButton;private TextView cachedProfiles;private ImageView connectionGlyph;
    private LinearLayout settingsCard;
    private void settingsRow(LinearLayout root,String label,Runnable action){LinearLayout host=settingsCard!=null&&settingsCard.getParent()==root?settingsCard:root;Button b=button(label+"  ›");b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setTextSize(14);b.setPadding(dp(12),0,dp(12),0);b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x22555555),new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT),null));if(host.getChildCount()>0)Ui.line(host,0);host.addView(b,new LinearLayout.LayoutParams(-1,dp(50)));b.setOnClickListener(v->action.run());}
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
        toggle(linearLayout, "App confirmation haptics", Store.prefs(this).getBoolean("haptics", false), 12).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m114lambda$buildSettings$30$comzeuspeakwidgetMainActivity(compoundButton, z);
            }
        });
        return;
      }
      if(settingsSection.equals("Widgets")){Button edit=button("Main page · displayed profiles");add(linearLayout,edit,12);edit.setOnClickListener(v->editFavourites());toggle(linearLayout,"Compact widget",Store.prefs(this).getBoolean("compact_widget",false),12).setOnCheckedChangeListener((v,on)->m115lambda$buildSettings$31$comzeuspeakwidgetMainActivity(v,on));settingsRow(linearLayout,"Add home-screen widget",this::addWidget);add(linearLayout,text("Resize any widget to adapt its content. Layouts use the space reported by your launcher.",13,palette.secondary),12);return;}
      if(settingsSection.equals("App updates")){ensureUpdater();for(View view:new View[]{updateStatus,updateProgress,updateCheck,updateInstall}){if(view.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)view.getParent()).removeView(view);add(linearLayout,view,10);}add(linearLayout,text("Version "+version(),13,palette.secondary),8);toggle(linearLayout,"Check updates on open",Store.prefs(this).getBoolean("auto_updates",true),12).setOnCheckedChangeListener((v,on)->Store.prefs(this).edit().putBoolean("auto_updates",on).apply());updater.resume();return;}
      settingsGroup(linearLayout,"Appearance");
      settingsRow(linearLayout,"App theme",()->AppearanceGallery.show(this,false,()->{if(!appearanceSignature.equals(appearanceSignature()))recreate();}));
      settingsRow(linearLayout,"Session effects",()->startActivity(new Intent(this,VisualSettingsActivity.class).putExtra("visual_page","effects")));
      settingsRow(linearLayout,"Circle style",()->startActivity(new Intent(this,LightingActivity.class).putExtra("circle_effects",true)));
      settingsRow(linearLayout,"Curve style · "+ThemeLibrary.STYLES[ThemeLibrary.style(this)],()->AppearanceGallery.show(this,true,()->section("")));
      settingsGroup(linearLayout,"App preferences");
      settingsRow(linearLayout,"Units · "+(Store.fahrenheit(this)?"°F":"°C"),()->new AppDialog.Builder(this).setTitle("Temperature units").setSingleChoiceItems(new String[]{"Celsius","Fahrenheit"},Store.fahrenheit(this)?1:0,(d,i)->{Store.prefs(this).edit().putBoolean("fahrenheit",i==1).apply();lastSignature="";PeakWidget.updateAll(this);d.dismiss();section("");render();}).setNegativeButton("Cancel",null).show());
      settingsRow(linearLayout,"Widgets",()->section("Widgets"));settingsRow(linearLayout,"App updates",()->section("App updates"));settingsRow(linearLayout,"App preferences",()->section("App preferences"));
      settingsGroup(linearLayout,"Device");settingsRow(linearLayout,"Device information",()->startActivity(new Intent(this,CurvesActivity.class).putExtra("page","device")));settingsRow(linearLayout,"Backups & restore",()->startActivity(new Intent(this,CurvesActivity.class).putExtra("page","backups")));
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
        if(tile){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(60),1);lp.setMarginEnd(dp(4));parent.addView(b,lp);}else add(parent,b,6);
    }

    private void handlePage(Intent intent) {
        incomingTab=intent.getIntExtra("_tab_from",-1);intent.removeExtra("_tab_from");
        String requested=intent.getStringExtra("page");if("analytics".equals(requested)||"curves".equals(requested)){intent.removeExtra("page");TabMotion.open(this,new Intent(this,"analytics".equals(requested)?AnalyticsActivity.class:CurveHubActivity.class),incomingTab>=0?incomingTab:(selectedPage==0?0:selectedPage==1?2:4),TabMotion.index(requested),false);incomingTab=-1;return;}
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
 if(deviceBadge!=null){deviceBadge.setImageBitmap(DeviceGlyph.bitmap(this,s));deviceBadge.setContentDescription(s.connected?DeviceLabel.title(true,s.device):"No device connected");}if(deviceTitle!=null)deviceTitle.setText(DeviceLabel.live(s.connected,s.device));deviceTitle.setVisibility(DeviceLabel.identified(s.connected,s.device)?View.VISIBLE:View.GONE);deviceBadge.setVisibility(DeviceLabel.identified(s.connected,s.device)?View.VISIBLE:View.GONE);if(connectionGlyph!=null)connectionGlyph.setImageBitmap(ConnectionGlyph.bitmap(this,s));if(cachedProfiles!=null)cachedProfiles.setText(s.connected?"Synced with "+DeviceLabel.readable(s.device):"Saved profiles · cached, not live device readings");boolean connecting=!s.connected&&(s.busy||s.pending.equals(PeakService.CONNECT));connectionButton.setText(s.pending.equals(PeakService.DISCONNECT)?"Disconnecting…":connecting?"Connecting…":s.connected?"Disconnect":"Connect");connectionButton.setEnabled(!s.busy&&s.pending.isEmpty());styleConnectionButton(s.connected);boolean live=s.readable();boolean modesEnabled=s.connected&&!s.busy&&!s.curveActive&&s.pending.isEmpty()&&Protocol.idle(s.state);stealthButton.setText("Stealth "+(s.stealthRequested?(s.stealthConfirmed&&s.stealth==1?"On":"requested"):s.stealth==1?"On":s.stealth<0?"—":"Off"));stealthButton.setEnabled(live&&!s.busy&&s.pending.isEmpty());lanternButton.setText("Lantern "+(s.connected&&s.lanternUntil>SystemClock.elapsedRealtime()?"On":s.connected&&(s.lighting.equals("Lantern off")||s.lighting.equals("No active lantern reported")||s.lanternUntil>0)?"Off":"—"));lanternButton.setEnabled(modesEnabled&&!s.stealthRequested&&s.stealth==0);boostButton.setText(Store.fahrenheit(this)?"Boost +10°F · +15s":"Boost +5.6°C · +15s");boostButton.setVisibility(s.state==8&&!s.curveActive?View.VISIBLE:View.GONE);boostButton.setEnabled(s.fresh()&&s.state==8&&!s.curveActive&&!s.busy&&s.pending.isEmpty());lightShortcut.setText(lightingShortcutLabel(s));lightShortcut.setContentDescription("Lighting settings"+(s.connected&&s.lanternUntil>SystemClock.elapsedRealtime()?". "+s.lighting:""));if(live){if(resumed&&lastHapticState>=0&&(lastHapticState!=s.state||lastHapticSlot!=s.selected)&&Store.prefs(this).getBoolean("haptics",false))getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.CONFIRM);lastHapticState=s.state;lastHapticSlot=s.selected;}Store.Profile p=s.current();target.setText("Target\n"+(s.connected&&Float.isFinite(s.deviceTarget)?Store.formatTemp(s.deviceTarget,Store.fahrenheit(this)):s.connected&&p.valid?Store.formatTemp(p.temp,Store.fahrenheit(this)):"—"));float displayTotal=SessionTiming.total(s.curveActive,s.curveDuration,s.state,s.total,p.valid?p.duration:0);boolean remaining=live&&s.state==8&&Float.isFinite(s.elapsed)&&Float.isFinite(s.total);duration.setText("Duration\n"+(live&&Float.isFinite(displayTotal)?Protocol.clock(displayTotal):"—"));sessionRing.update(s);deviceBattery.update(s);connection.setText(live?"Connected":s.connected?"Readings unavailable":s.busy?"Connecting…":"Disconnected");connection.setVisibility(View.VISIBLE);
  boolean pending=!s.pending.isEmpty(),ending=s.curveActive||SessionControl.end(s.connected,live,s.state),heatPending=s.pending.equals(PeakService.CURVE_START)||s.pending.equals(PeakService.START)||s.pending.equals(PeakService.END);start.setText(s.pending.equals(PeakService.END)?"Stopping…":heatPending?"Starting…":ending?"Stop":"Start session");start.setEnabled((ending&&!heatPending)||!pending&&(ending||s.connected&&live&&!s.busy&&Protocol.idle(s.state)&&p.valid));CurveProgram chosenCurve=FavouriteItems.selected(this);if(!ending&&!pending&&chosenCurve!=null){start.setText("Start curve");start.setEnabled(FavouriteItems.prepared(s,chosenCurve));}if(start.getText().toString().equals("Start session")&&Store.prefs(this).getBoolean("hold_start",false))start.setText("Hold to start");start.setContentDescription(start.getText());refresh.setEnabled(live&&!s.busy);
  if(startDialog!=null&&startDialog.isShowing()&&(!live||s.busy||!Protocol.idle(s.state)))startDialog.dismiss();
  String msg=s.curveActive?s.curveName+" · "+s.curveStatus:s.message;if(msg.isEmpty()&&!live)msg=Store.prefs(this).getString("last_message","");if(msg.equals("Disconnected")||msg.startsWith("Connected.")||msg.startsWith("Selected ")||msg.contains("Chamber may still be hot")||msg.startsWith("Heat cycle ended")||msg.startsWith("Device reports an active"))msg="";if(!s.connected&&msg.isEmpty())msg="Connect above for live readings and session controls.";if(s.connected&&s.stealthRequested&&!s.stealthConfirmed)msg+=(msg.isEmpty()?"":"\n")+"Stealth requested · device blackout unconfirmed. Check Lighting for details.";message.setText(msg);message.setVisibility(msg.isEmpty()?View.GONE:View.VISIBLE);
  boolean f=Store.fahrenheit(this);StringBuilder signature=new StringBuilder(s.selected+":"+s.state+":"+live+":"+s.busy+":"+f+Store.prefs(this).getString("favourites_v2",Arrays.toString(Store.favourites(this)))+Store.prefs(this).getString("selected_favourite_curve","")+Store.prefs(this).getString("curve_programs_v2",""));for(Store.Profile x:s.profiles)signature.append(x.name).append(x.temp).append(x.duration).append(x.valid);if(!signature.toString().equals(lastSignature)){lastSignature=signature.toString();profiles.removeAllViews();quickProfiles.removeAllViews();favouriteProfiles.removeAllViews();for(Store.Profile x:s.profiles)addProfile(profiles,x,s);ArrayList<FavouriteItems.Item> favourites=FavouriteItems.list(this);for(FavouriteItems.Item item:favourites){if(item.curve()){addCurveFavourite(quickProfiles,item,s,true);addCurveFavourite(favouriteProfiles,item,s,false);}else{addTile(quickProfiles,s.profiles[item.slot],s);addProfile(favouriteProfiles,s.profiles[item.slot],s);}}if(favourites.isEmpty())add(favouriteProfiles,text("Add up to three saved profiles.",14,palette.secondary),8);if(favourites.isEmpty())add(quickProfiles,text("Choose displayed profiles in Settings.",14,palette.secondary),8);}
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
        new AppDialog.Builder(this).setTitle("Help & privacy").setMessage("Close Puffco Connect before pairing. Enable pairing mode on your Peak Pro if it does not appear. Nearby devices permission is required.\n\nEnd stops heating when the Bluetooth command succeeds. If the connection drops, use the device button. Disconnecting Bluetooth does not stop a heat cycle. Pause is not supported. Temperature is not a guarantee that the chamber is safe to touch or clean.\n\nOnly the four device profiles are read. Sync cloud-only profiles with Puffco Connect first. Firmware writes are never made. Deliberate profile edits and device lantern changes are acknowledged and checked before confirmation.\n\nDevice information and preferences stay in app-private storage. No analytics, advertising or location collection. Internet is used only for GitHub app updates; no device readings are uploaded. GitHub receives normal request data such as IP address. Android asks before installing an update.\n\nUninstalling clears local data. Backup is disabled. Live behaviour still needs verification on your hardware.").setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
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
        Switch r0 = new Switch(this);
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
            if(i==3)TabMotion.open(this,new Intent(this,AnalyticsActivity.class),selectedPage==0?0:selectedPage==1?2:4,3,false);else showPage(i==0?0:i==2?1:2);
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

    void m94lambda$buildControl$14$comzeuspeakwidgetMainActivity(View view) {
        PeakService.request(this, "boost", -1);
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
        int iMax = Math.max(dp(160.0f), Math.min(dp(340.0f), this.pages[0].getHeight() - paddingTop));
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
        if (snapshot.curveActive || SessionControl.end(snapshot.connected, snapshot.readable(), snapshot.state)) {
            PeakService.request(this, "end", -1);
            return;
        }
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
        return this.resumed && this.selectedPage == 0 && Store.prefs(this).getBoolean("hold_start", false) && snapshot.connected && !snapshot.busy && !snapshot.curveActive && snapshot.pending.isEmpty() && Protocol.idle(snapshot.state) && snapshot.current().valid;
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

    void m114lambda$buildSettings$30$comzeuspeakwidgetMainActivity(CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean("haptics", z).apply();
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
