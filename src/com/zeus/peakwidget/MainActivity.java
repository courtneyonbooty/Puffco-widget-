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
        Button button = button(profile.name + "\n" + profile.details(Store.fahrenheit(this)));
        button.setGravity(8388627);
        button.setSelected(snapshot.selected == profile.slot);
        button.setContentDescription("Select " + profile.name + ", " + profile.details(Store.fahrenheit(this)));
        button.setEnabled(snapshot.connected && !snapshot.busy && Protocol.idle(snapshot.state) && profile.valid);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m84lambda$addProfile$43$comzeuspeakwidgetMainActivity(profile, view);
            }
        });
        add(linearLayout, button, 8);
    }

    private void addTile(LinearLayout linearLayout, final Store.Profile profile, Store.Snapshot snapshot) {
        Button button = button(profile.name + (snapshot.connected ? "\n" + Store.formatTemp(profile.temp, Store.fahrenheit(this)) + " · " + profile.duration + "s" : ""));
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
            new AlertDialog.Builder(this).setTitle("Add a widget").setMessage("Long-press your home screen, open Widgets and select Puffco+.").setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
        }
    }

    private String appearanceSignature() {
        return Store.prefs(this).getString("theme", "dark") + ":" + Store.prefs(this).getString("theme_preset", "") + ":" + (getResources().getConfiguration().uiMode & 48);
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
        this.scanDialog = new AlertDialog.Builder(this).setTitle("Scanning for Peak Pro…").setAdapter(this.scanAdapter, new DialogInterface.OnClickListener() {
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
        buildSettings(page(2));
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
        linearLayoutColumn.addView(linearLayoutRow);
    }

    private ImageView deviceBadge;

    private void buildControl(final LinearLayout linearLayout) {
        LinearLayout linearLayoutRow = row();
        ImageView imageView = new ImageView(this);
        this.deviceBadge=imageView;
        imageView.setImageBitmap(DeviceGlyph.bitmap(this,PeakService.snapshot(this)));
        imageView.setImageTintList(ColorStateList.valueOf(this.palette.ink));
        imageView.setContentDescription("Puffco+");
        linearLayoutRow.addView(imageView, new LinearLayout.LayoutParams(dp(32.0f), dp(32.0f)));
        this.deviceTitle = text("Disconnected",22,this.palette.ink);
        View viewText = this.deviceTitle;
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMarginStart(dp(12.0f));
        linearLayoutRow.addView(viewText, layoutParams);
        this.deviceBattery = new BatteryView(this);
        linearLayoutRow.addView(this.deviceBattery, new LinearLayout.LayoutParams(dp(88.0f), dp(28.0f)));
        add(linearLayout, linearLayoutRow, 0);
        this.connection = text("Disconnected", 13, this.palette.secondary);
        add(linearLayout, this.connection, 8);
        this.sessionRing = new SessionRing(this);
        add(linearLayout, this.sessionRing, 0);
        this.sessionRing.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(Math.max(180.0f, Math.min(280.0f, (getResources().getDisplayMetrics().heightPixels / getResources().getDisplayMetrics().density) - 480.0f)))));
        LinearLayout linearLayoutRow2 = row();
        this.target = text("Target\n—", 14, this.palette.secondary);
        this.duration = text("Duration\n—", 14, this.palette.secondary);
        this.target.setGravity(17);
        this.duration.setGravity(17);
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
        linearLayoutRow3.addView(text("Favourites", 16, this.palette.ink), new LinearLayout.LayoutParams(0, -2, 1.0f));
        add(linearLayout, linearLayoutRow3, 0);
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
        add(linearLayout, this.lightShortcut, 12);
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
        Button button3 = button("Device & tools  ›");
        pair(linearLayoutRow5, button2, button3, 48);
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
        heading(linearLayout, "Profiles");
        add(linearLayout, text("Favourites · up to 3", 20, this.palette.ink), 24);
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
        add(linearLayout, text("Stored on your Peak Pro", 20, this.palette.ink), 28);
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

    private void buildSettings(LinearLayout linearLayout) {
        heading(linearLayout, "Settings");
        Button mainDisplay=button("Main page · displayed profiles");add(linearLayout,mainDisplay,12);mainDisplay.setOnClickListener(v->editFavourites());
        Button button = button("App themes & curve styles");
        add(linearLayout, button, 16);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m106lambda$buildSettings$22$comzeuspeakwidgetMainActivity(view);
            }
        });
        add(linearLayout, text("Appearance", 20, this.palette.ink), 28);
        LinearLayout linearLayoutRow = row();
        String[] strArr = {"dark", "light", "system"};
        String[] strArr2 = {"Dark", "Light", "System"};
        int i = 0;
        while (i < 3) {
            final String str = strArr[i];
            Button button2 = button(strArr2[i]);
            button2.setSelected(Store.prefs(this).getString("theme", "dark").equals(str));
            button2.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    MainActivity.this.m107lambda$buildSettings$23$comzeuspeakwidgetMainActivity(str, view);
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(48.0f), 1.0f);
            layoutParams.setMarginEnd(dp(i == 2 ? 0.0f : 8.0f));
            linearLayoutRow.addView(button2, layoutParams);
            i++;
        }
        add(linearLayout, linearLayoutRow, 12);
        Button button3 = button("Circle effects  ›");
        add(linearLayout, button3, 16);
        button3.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m108lambda$buildSettings$24$comzeuspeakwidgetMainActivity(view);
            }
        });
        Button button4 = button("Accent source");
        add(linearLayout, button4, 20);
        button4.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m110lambda$buildSettings$26$comzeuspeakwidgetMainActivity(view);
            }
        });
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
        toggle(linearLayout, "Compact widget", Store.prefs(this).getBoolean("compact_widget", false), 24).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m115lambda$buildSettings$31$comzeuspeakwidgetMainActivity(compoundButton, z);
            }
        });
        toggle(linearLayout, "Use Fahrenheit", Store.fahrenheit(this), 12).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m116lambda$buildSettings$32$comzeuspeakwidgetMainActivity(compoundButton, z);
            }
        });
        Button button5 = button("Add home-screen widget");
        add(linearLayout, button5, 20);
        button5.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m117lambda$buildSettings$33$comzeuspeakwidgetMainActivity(view);
            }
        });
        add(linearLayout, text("Resize the widget to show more profiles. Samsung stacks use widgets of the same size.", 13, this.palette.secondary), 12);
        Ui.line(linearLayout, 28);
        add(linearLayout, text("App updates", 20, this.palette.ink), 24);
        add(linearLayout, text("Version " + version(), 13, this.palette.secondary), 8);
        TextView textViewText = text("", 13, this.palette.secondary);
        add(linearLayout, textViewText, 12);
        ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        progressBar.setVisibility(8);
        add(linearLayout, progressBar, 8);
        Button button6 = button("Check for updates");
        Button button7 = button("Install downloaded update");
        add(linearLayout, button6, 8);
        add(linearLayout, button7, 8);
        this.updater = new UpdateController(this, textViewText, button6, button7, progressBar);
        toggle(linearLayout, "Check updates on open", Store.prefs(this).getBoolean("auto_updates", true), 12).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.m118lambda$buildSettings$34$comzeuspeakwidgetMainActivity(compoundButton, z);
            }
        });
        Ui.line(linearLayout, 28);
        add(linearLayout, text("Device", 20, this.palette.ink), 24);
        Button button8 = button("Choose device");
        Button button9 = button("Disconnect");
        add(linearLayout, button8, 12);
        add(linearLayout, button9, 8);
        button8.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m119lambda$buildSettings$35$comzeuspeakwidgetMainActivity(view);
            }
        });
        button9.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m120lambda$buildSettings$36$comzeuspeakwidgetMainActivity(view);
            }
        });
        Button button10 = button("Help & privacy");
        add(linearLayout, button10, 24);
        button10.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m121lambda$buildSettings$37$comzeuspeakwidgetMainActivity(view);
            }
        });
        Button button11 = button("Open-source notices");
        add(linearLayout, button11, 8);
        button11.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                MainActivity.this.m122lambda$buildSettings$38$comzeuspeakwidgetMainActivity(view);
            }
        });
        add(linearLayout, text("Independent app. Live hardware validation is pending.", 12, this.palette.secondary), 20);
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
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if (!snapshot.connected || snapshot.busy || !Protocol.idle(snapshot.state) || snapshot.selected < 0 || !snapshot.current().valid) {
            toast("Connect and select a profile while your Peak Pro is idle first");
            return;
        }
        final int i = snapshot.selected;
        Store.Profile profileCurrent = snapshot.current();
        if (this.startDialog == null || !this.startDialog.isShowing()) {
            this.startDialog = new AlertDialog.Builder(this).setTitle("Start " + profileCurrent.name + "?").setMessage(profileCurrent.details(Store.fahrenheit(this)) + "\n\nYour Peak Pro will start heating.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Start heating", new DialogInterface.OnClickListener() {
                @Override
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    MainActivity.this.m123lambda$confirmStart$44$comzeuspeakwidgetMainActivity(i, dialogInterface, i2);
                }
            }).create();
            this.startDialog.show();
        }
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
            toast("Turn Bluetooth on, then tap Connect");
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
        new AlertDialog.Builder(this).setTitle("Custom accent · #RRGGBB").setView(editText).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Save", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m124lambda$customAccent$39$comzeuspeakwidgetMainActivity(editText, dialogInterface, i);
            }
        }).show();
    }

    private void deviceDetails() {
        final Store.Snapshot snapshot = PeakService.snapshot(this);
        new AlertDialog.Builder(this).setTitle("Devices").setMessage(snapshot.device + "\n" + (snapshot.fresh() ? "Connected" : snapshot.status) + ((!snapshot.fresh() || snapshot.battery < 0) ? "" : "\nDevice battery " + snapshot.battery + "%")).setPositiveButton(snapshot.connected ? "Disconnect" : "Reconnect", new DialogInterface.OnClickListener() {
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
        Store.Snapshot snapshot = PeakService.snapshot(this);
        final String[] strArr = new String[4];
        final boolean[] zArr = new boolean[4];
        final ArrayList arrayList = new ArrayList();
        for (int i : Store.favourites(this)) {
            zArr[i] = true;
            arrayList.add(Integer.valueOf(i));
        }
        for (int i2 = 0; i2 < 4; i2++) {
            strArr[i2] = snapshot.profiles[i2].name;
        }
        new AlertDialog.Builder(this).setTitle("Favourites · maximum 3").setMultiChoiceItems(strArr, zArr, new DialogInterface.OnMultiChoiceClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i3, boolean z) {
                MainActivity.this.m127lambda$editFavourites$49$comzeuspeakwidgetMainActivity(zArr, strArr, arrayList, dialogInterface, i3, z);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Save", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i3) {
                MainActivity.this.m128lambda$editFavourites$51$comzeuspeakwidgetMainActivity(arrayList, zArr, dialogInterface, i3);
            }
        }).setNeutralButton("Reorder saved", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i3) {
                MainActivity.this.m129lambda$editFavourites$52$comzeuspeakwidgetMainActivity(dialogInterface, i3);
            }
        }).show();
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
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setPadding(dp(20.0f), dp(20.0f), dp(20.0f), dp(28.0f));
        scrollView.addView(linearLayoutColumn);
        this.pages[i] = scrollView;
        this.pageHost.addView(scrollView, new FrameLayout.LayoutParams(-1, -1));
        return linearLayoutColumn;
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
 if(deviceBadge!=null){deviceBadge.setImageBitmap(DeviceGlyph.bitmap(this,s));deviceBadge.setContentDescription(s.connected?DeviceLabel.title(true,s.device):"No device connected");}if(deviceTitle!=null)deviceTitle.setText(DeviceLabel.title(s.connected,s.device));boolean live=s.readable();boolean modesEnabled=s.connected&&!s.busy&&!s.curveActive&&s.pending.isEmpty()&&Protocol.idle(s.state);stealthButton.setText("Stealth "+(s.stealth<0?"—":s.stealth==1?"On":"Off"));stealthButton.setEnabled(modesEnabled);lanternButton.setText("Lantern "+(s.connected&&s.lanternUntil>SystemClock.elapsedRealtime()?"On":s.connected&&(s.lighting.equals("Lantern off")||s.lighting.equals("No active lantern reported")||s.lanternUntil>0)?"Off":"—"));lanternButton.setEnabled(modesEnabled);boostButton.setText(Store.fahrenheit(this)?"Boost +10°F · +15s":"Boost +5.6°C · +15s");boostButton.setVisibility(s.state==8&&!s.curveActive?View.VISIBLE:View.GONE);boostButton.setEnabled(s.fresh()&&s.state==8&&!s.curveActive&&!s.busy&&s.pending.isEmpty());lightShortcut.setText("Device lighting  ›"+(s.connected&&s.lanternUntil>SystemClock.elapsedRealtime()?"  ·  "+s.lighting:""));if(live){if(resumed&&lastHapticState>=0&&(lastHapticState!=s.state||lastHapticSlot!=s.selected)&&Store.prefs(this).getBoolean("haptics",false))getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.CONFIRM);lastHapticState=s.state;lastHapticSlot=s.selected;}Store.Profile p=s.current();target.setText("Target\n"+(s.connected&&Float.isFinite(s.deviceTarget)?Store.formatTemp(s.deviceTarget,Store.fahrenheit(this)):s.connected&&p.valid?Store.formatTemp(p.temp,Store.fahrenheit(this)):"—"));boolean remaining=live&&(s.state==8||s.state==9)&&Float.isFinite(s.elapsed)&&Float.isFinite(s.total);duration.setText((remaining?"Remaining":"Duration")+"\n"+(remaining?Protocol.clock(Math.max(0,s.total-s.elapsed)):s.connected&&p.valid?Protocol.clock(p.duration):"—"));sessionRing.update(s);deviceBattery.update(s);connection.setText(live?"Connected":s.connected?"Readings unavailable":s.busy?"Connecting…":"Disconnected");connection.setVisibility(View.VISIBLE);
  boolean pending=!s.pending.isEmpty(),ending=s.curveActive||SessionControl.end(s.connected,live,s.state),heatPending=s.pending.equals(PeakService.CURVE_START)||s.pending.equals(PeakService.START)||s.pending.equals(PeakService.END);start.setText(ending&&!heatPending?"End":pending?(s.pending.equals(PeakService.START)?"Starting…":s.pending.equals(PeakService.END)?"Ending…":"Updating…"):ending?"End":s.connected?"Start":s.busy?"Connecting…":"Reconnect");start.setEnabled((ending&&!heatPending)||!pending&&(ending||(s.connected?(live&&!s.busy&&Protocol.idle(s.state)&&p.valid):!s.busy)));if(start.getText().toString().equals("Start")&&Store.prefs(this).getBoolean("hold_start",false))start.setText("Hold to start");start.setContentDescription(start.getText());refresh.setEnabled(live&&!s.busy);
  if(startDialog!=null&&startDialog.isShowing()&&(!live||s.busy||!Protocol.idle(s.state)))startDialog.dismiss();
  String msg=s.curveActive?s.curveName+" · "+s.curveStatus:s.message;if(msg.isEmpty()&&!live)msg=Store.prefs(this).getString("last_message","");if(msg.equals("Disconnected")||msg.startsWith("Connected.")||msg.startsWith("Selected ")||msg.contains("Chamber may still be hot")||msg.startsWith("Heat cycle ended")||msg.startsWith("Device reports an active"))msg="";message.setText(msg);message.setVisibility(msg.isEmpty()?View.GONE:View.VISIBLE);
  boolean f=Store.fahrenheit(this);StringBuilder signature=new StringBuilder(s.selected+":"+s.state+":"+live+":"+s.busy+":"+f+Arrays.toString(Store.favourites(this)));for(Store.Profile x:s.profiles)signature.append(x.name).append(x.temp).append(x.duration).append(x.valid);if(!signature.toString().equals(lastSignature)){lastSignature=signature.toString();profiles.removeAllViews();quickProfiles.removeAllViews();favouriteProfiles.removeAllViews();for(Store.Profile x:s.profiles)addProfile(profiles,x,s);int[] favourites=Store.favourites(this);for(int slot:favourites){addTile(quickProfiles,s.profiles[slot],s);addProfile(favouriteProfiles,s.profiles[slot],s);}if(favourites.length==0)add(favouriteProfiles,text("Add up to three saved profiles.",14,palette.secondary),8);if(favourites.length==0)add(quickProfiles,text("Choose displayed profiles in Settings.",14,palette.secondary),8);}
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
        new AlertDialog.Builder(this).setTitle("Move a favourite to first").setItems(strArr, new DialogInterface.OnClickListener() {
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
        new AlertDialog.Builder(this).setTitle("Help & privacy").setMessage("Close Puffco Connect before pairing. Enable pairing mode on your Peak Pro if it does not appear. Nearby devices permission is required.\n\nEnd stops heating when the Bluetooth command succeeds. If the connection drops, use the device button. Disconnecting Bluetooth does not stop a heat cycle. Pause is not supported. Temperature is not a guarantee that the chamber is safe to touch or clean.\n\nOnly the four device profiles are read. Sync cloud-only profiles with Puffco Connect first. Firmware writes are never made. Deliberate profile edits and device lantern changes are acknowledged and checked before confirmation.\n\nDevice information and preferences stay in app-private storage. No analytics, advertising or location collection. Internet is used only for GitHub app updates; no device readings are uploaded. GitHub receives normal request data such as IP address. Android asks before installing an update.\n\nUninstalling clears local data. Backup is disabled. Live behaviour still needs verification on your hardware.").setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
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
                    new AlertDialog.Builder(this).setTitle("Open-source notices").setMessage(byteArrayOutputStream.toString("UTF-8")).setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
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
        new AlertDialog.Builder(this).setTitle(profile.name).setMessage(profile.details(Store.fahrenheit(this)) + "\n" + profile.lighting).setPositiveButton("Select", new DialogInterface.OnClickListener() {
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

    void m90lambda$buildControl$10$comzeuspeakwidgetMainActivity(View view) {
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if (snapshot.stealth < 0) {
            toast("Refresh device tools first");
        } else {
            startForegroundService(new Intent(this, (Class<?>) PeakService.class).setAction("stealth").putExtra("enabled", snapshot.stealth == 0));
        }
    }

    void m91lambda$buildControl$11$comzeuspeakwidgetMainActivity(View view) {
        if (PeakService.snapshot(this).lanternUntil > SystemClock.elapsedRealtime()) {
            PeakService.request(this, "light_off", -1);
            return;
        }
        try {
            startForegroundService(new Intent(this, (Class<?>) PeakService.class).setAction("light_apply").putExtra("color", Color.parseColor(Store.prefs(this).getString("device_light_color", "#FFB347"))).putExtra("effect", new int[]{1, 5, 7, 101}[Math.max(0, Math.min(3, Store.prefs(this).getInt("device_light_effect", 1)))]).putExtra("sleep_seconds", new int[]{60, 300, 600, 1800, 3600}[Math.max(0, Math.min(4, Store.prefs(this).getInt("device_light_timer", 2)))]));
        } catch (Exception e) {
            toast("Choose a valid colour in Device lighting");
        }
    }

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
        PeakService.request(this, "start", i);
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
        new AlertDialog.Builder(this).setTitle("Accent source").setItems(new String[]{"Match device", "Match selected profile", "Circle effect", "Custom colour"}, new DialogInterface.OnClickListener() {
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
        PeakService.request(this, "start", i);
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
                new AlertDialog.Builder(this).setTitle("Replace a favourite").setItems(new String[]{strArr[((Integer) list.get(0)).intValue()], strArr[((Integer) list.get(1)).intValue()], strArr[((Integer) list.get(2)).intValue()]}, new DialogInterface.OnClickListener() {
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
        this.selectedPage = bundle == null ? 0 : bundle.getInt("page", 0);
        if(bundle!=null){java.util.ArrayList<Integer> savedHistory=bundle.getIntegerArrayList("page_history");if(savedHistory!=null)pageHistory.addAll(savedHistory);}

        build();
        render();
        showPage(this.selectedPage);
        if (Store.prefs(this).getBoolean("intro_seen", false)) {
            this.handler.post(new Runnable() {
                @Override
                public final void run() {
                    MainActivity.this.m131lambda$onCreate$1$comzeuspeakwidgetMainActivity();
                }
            });
        } else {
            new AlertDialog.Builder(this).setTitle("Connect your Peak Pro").setMessage("Close Puffco Connect before pairing. Choose your device, then check its saved profiles before your first session.\n\nThis independent app has not been verified on your hardware. If Bluetooth drops, use the device button to end heating. Pause is not supported.").setPositiveButton("Continue", new DialogInterface.OnClickListener() {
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
        bundle.putInt("page", this.selectedPage);
        bundle.putIntegerArrayList("page_history",new java.util.ArrayList<Integer>(pageHistory));
        super.onSaveInstanceState(bundle);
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
