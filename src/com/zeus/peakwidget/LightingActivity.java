package com.zeus.peakwidget;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;
import com.zeus.peakwidget.Store;
import com.zeus.peakwidget.ThemeSpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.UUID;
import java.util.function.Predicate;

public final class LightingActivity extends Activity {
    private SeekBar globalBrightness;
    private Spinner effectSpinner;
    private DeviceEffectPreview effectPreview;private Spinner previewSpeed;private TextView appearanceSource;private Button appearanceChoice;
    private boolean pendingMusic;
    private int pendingMusicColor,pendingMusicTimer=600;
    private static final int AUDIO_PERMISSION=94,PLAYBACK_CONSENT=95;
    private Button applyLight;private Button brightnessApply,connectLight;
    private LinearLayout body;
    private boolean circleEffects;
    private TextView deviceStatus;
    private SessionRing editingPreview;
    private Button offLight;
    private SessionRing preview;
    private boolean resumed;
    private Spinner sleepTimer;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable deviceTicker = new Runnable() {
        @Override
        public void run() {
            if (!LightingActivity.this.resumed || LightingActivity.this.circleEffects) {
                return;
            }
            LightingActivity.this.renderDevice();
            LightingActivity.this.handler.postDelayed(this, 700L);
        }
    };

    private void actions(final Experience experience) {
        this.preview.preview(experience);
        new AppDialog.Builder(this).setTitle(experience.name).setItems(new String[]{"Use for circle and widget", "Edit", "Duplicate", "Delete"}, new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                LightingActivity.this.m71lambda$actions$11$comzeuspeakwidgetLightingActivity(experience, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private void edit(final Experience experience, boolean z) {
        ThemeSpec.Palette paletteColors = Ui.colors(this);
        final SessionRing sessionRing = new SessionRing(this);
        this.editingPreview = sessionRing;
        sessionRing.preview(experience);
        sessionRing.running(true);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setPadding(Ui.dp(this, 20.0f), 0, Ui.dp(this, 20.0f), Ui.dp(this, 20.0f));
        linearLayoutColumn.addView(sessionRing, new LinearLayout.LayoutParams(-1, Ui.dp(this, 180.0f)));
        final EditText editText = new EditText(this);
        final EditText editText2 = new EditText(this);
        editText.setSingleLine();
        editText.setText(experience.name);
        StringBuilder sb = new StringBuilder();
        for (int i : experience.colors) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(String.format("#%06X", Integer.valueOf(i & 16777215)));
        }
        editText2.setText(sb.toString());
        Ui.add(linearLayoutColumn, Ui.text(this, "Name", 14, paletteColors.ink), 12);
        Ui.add(linearLayoutColumn, editText, 8);
        Ui.add(linearLayoutColumn, Ui.text(this, "Palette · 1–5 hex colours in order", 14, paletteColors.ink), 12);
        Ui.add(linearLayoutColumn, editText2, 8);
        final String[] strArr = {"Solid", "Drift", "Breathing", "Wave"};
        final Spinner spinner=Ui.spinner(this,"App animation",strArr);
        for (int i2 = 0; i2 < 4; i2++) {
            if (strArr[i2].equals(experience.mode)) {
                spinner.setSelection(i2);
            }
        }
        Ui.add(linearLayoutColumn, Ui.text(this, "App animation", 14, paletteColors.ink), 12);
        Ui.add(linearLayoutColumn, spinner, 8);
        Ui.add(linearLayoutColumn, Ui.text(this, "Speed", 14, paletteColors.ink), 12);
        final SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(99);
        seekBar.setProgress(experience.speed - 1);
        Ui.add(linearLayoutColumn, seekBar, 8);
        Ui.add(linearLayoutColumn, Ui.text(this, "App brightness", 14, paletteColors.ink), 12);
        final SeekBar seekBar2 = new SeekBar(this);
        seekBar2.setMax(90);
        seekBar2.setProgress(experience.brightness - 10);
        Ui.add(linearLayoutColumn, seekBar2, 8);
        Button button = Ui.button(this, "Reverse palette order", false);
        Ui.add(linearLayoutColumn, button, 8);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                LightingActivity.lambda$edit$12(editText2, view);
            }
        });
        ScrollView scrollView = Ui.scroll(this);
        scrollView.addView(linearLayoutColumn);
        final AlertDialog alertDialogCreate = new AppDialog.Builder(this).setTitle(z ? "Create circle effect" : "Edit Experience").setView(scrollView).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setNeutralButton("Preview", (DialogInterface.OnClickListener) null).setPositiveButton("Save", (DialogInterface.OnClickListener) null).create();
        alertDialogCreate.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public final void onDismiss(DialogInterface dialogInterface) {
                sessionRing.running(false);
            }
        });
        alertDialogCreate.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public final void onShow(DialogInterface dialogInterface) {
                LightingActivity.this.m73lambda$edit$16$comzeuspeakwidgetLightingActivity(experience, editText, editText2, strArr, spinner, seekBar, seekBar2, alertDialogCreate, sessionRing, dialogInterface);
            }
        });
        alertDialogCreate.show();
    }

    static void lambda$edit$12(EditText editText, View view) {
        String[] strArrSplit = editText.getText().toString().split(",");
        Collections.reverse(Arrays.asList(strArrSplit));
        editText.setText(String.join(",", strArrSplit));
    }

    static WindowInsets lambda$showDevice$0(View view, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
        return windowInsets;
    }

    public void renderDevice() {
        if (this.deviceStatus == null) {
            return;
        }
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if(effectPreview!=null){effectPreview.sync(snapshot);if(appearanceSource!=null)appearanceSource.setText(snapshot.connected?DeviceAppearance.source(this,snapshot):"Local preview · no device connected");if(appearanceChoice!=null)appearanceChoice.setText(snapshot.connected?"Device appearance":"Local preview appearance");}
        boolean z = snapshot.readable() && !snapshot.busy && snapshot.pending.isEmpty() && !snapshot.stealthRequested && snapshot.stealth==0 && Protocol.idle(snapshot.state);
        this.applyLight.setEnabled(z&&!pendingMusic);if(brightnessApply!=null)brightnessApply.setEnabled(z);if(connectLight!=null){connectLight.setVisibility(snapshot.connected?View.GONE:View.VISIBLE);connectLight.setText(snapshot.busy?"Connecting…":"Connect");connectLight.setEnabled(!snapshot.busy&&snapshot.pending.isEmpty());}
        this.offLight.setEnabled(z);
        String str = snapshot.stealthRequested||snapshot.stealth==1 ? "Stealth overrides device lighting. Turn it off in Control before applying an effect." : !snapshot.connected ? "Reconnect in Control to change device lights" : snapshot.busy ? "Updating device…" : !Protocol.idle(snapshot.state) ? "End the current session before changing lights" : snapshot.lanternUntil > SystemClock.elapsedRealtime() ? snapshot.lighting + " · " + Protocol.clock((snapshot.lanternUntil - SystemClock.elapsedRealtime()) / 1000.0f) + " left" : (snapshot.lighting.equals("Lantern off") || snapshot.lighting.equals("No active lantern reported")) ? "Lantern off · last checked" : "Lantern status unavailable";
        if (snapshot.message.startsWith("Device lighting:") || snapshot.message.startsWith("Device confirmed")) {
            str = str + "\n" + snapshot.message;
        }
        if(snapshot.stealthRequested&&!snapshot.stealthConfirmed)str+="\n"+snapshot.lighting;
        if(effectSpinner!=null&&DeviceEffects.idAt(effectSpinner.getSelectedItemPosition())==DeviceEffects.MUSIC)str+="\n"+MusicCaptureService.status+(MusicCaptureService.capturing()?" · "+Math.round(100*MusicCaptureService.level())+"%":"");
        this.deviceStatus.setText(str);
    }

    private void requestMusic(int color,int timer){
        if(pendingMusic)return;Store.Snapshot s=PeakService.snapshot(this);
        if(!s.readable()||s.busy||!s.pending.isEmpty()||!Protocol.idle(s.state)||s.stealthRequested||s.stealth!=0){deviceStatus.setText("Connect an idle device with Stealth off first");return;}
        if(MusicCaptureService.capturing()){sendLight("light_apply",color,DeviceEffects.MUSIC);return;}
        pendingMusic=true;pendingMusicColor=color;pendingMusicTimer=timer;applyLight.setEnabled(false);
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},AUDIO_PERMISSION);return;}
        playbackConsent();
    }
    private void playbackConsent(){
        android.media.projection.MediaProjectionManager manager=getSystemService(android.media.projection.MediaProjectionManager.class);
        try{Intent permission=android.os.Build.VERSION.SDK_INT>=34?manager.createScreenCaptureIntent(android.media.projection.MediaProjectionConfig.createConfigForDefaultDisplay()):manager.createScreenCaptureIntent();startActivityForResult(permission,PLAYBACK_CONSENT);}catch(Exception failure){pendingMusic=false;deviceStatus.setText("Playback capture is unavailable on this phone");}
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==AUDIO_PERMISSION){if(results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)playbackConsent();else{pendingMusic=false;MusicCaptureService.status="Audio permission was not granted";deviceStatus.setText("Audio permission was not granted; music lighting has not started");}}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PLAYBACK_CONSENT)return;pendingMusic=false;
        if(result!=RESULT_OK||data==null){MusicCaptureService.status="Playback sharing cancelled";deviceStatus.setText("Playback sharing cancelled; music lighting has not started");return;}
        try{startForegroundService(new Intent(this,MusicCaptureService.class).putExtra("projection_result",result).putExtra("projection_data",data).putExtra("color",pendingMusicColor).putExtra("sleep_seconds",pendingMusicTimer));deviceStatus.setText("Starting music reactive lighting…");}catch(Exception failure){deviceStatus.setText("Playback capture could not start");}
    }
    @Override protected void onSaveInstanceState(Bundle state){state.putBoolean("music_pending",pendingMusic);state.putInt("music_color",pendingMusicColor);state.putInt("music_timer",pendingMusicTimer);super.onSaveInstanceState(state);}

    private void sendLight(String str, int i, int i2) {
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if (snapshot.readable() && !snapshot.busy && !snapshot.stealthRequested && snapshot.stealth==0 && Protocol.idle(snapshot.state)) {
            this.applyLight.setEnabled(false);
            this.offLight.setEnabled(false);
            this.deviceStatus.setText("Sending device lighting command…");
            try {
                startForegroundService(new Intent(this, (Class<?>) PeakService.class).setAction(str).putExtra("color", i).putExtra("effect", i2).putExtra("sleep_seconds", new int[]{60, 300, 600, 1800, 3600}[this.sleepTimer.getSelectedItemPosition()]));
            } catch (Exception e) {
                this.deviceStatus.setText("Reconnect in Control first");
            }
        }
    }

    private void showDevice() {
        ThemeSpec.Palette paletteColors = Ui.colors(this);
        ScrollView scrollView = Ui.scroll(this);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(paletteColors.bg);
        linearLayoutColumn.setPadding(Ui.dp(this, 20.0f), Ui.dp(this, 20.0f), Ui.dp(this, 20.0f), Ui.dp(this, 28.0f));
        scrollView.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                return LightingActivity.lambda$showDevice$0(view, windowInsets);
            }
        });
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        Button button = Ui.button(this, "‹", false);button.setContentDescription("Back");LinearLayout header=Ui.row(this);header.addView(button,new LinearLayout.LayoutParams(Ui.dp(this,48),Ui.dp(this,48)));header.addView(Ui.text(this,"Device lighting",20,paletteColors.ink),new LinearLayout.LayoutParams(0,-2,1));Ui.add(linearLayoutColumn,header,0);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                LightingActivity.this.m74lambda$showDevice$1$comzeuspeakwidgetLightingActivity(view);
            }
        });

        Ui.add(linearLayoutColumn, Ui.text(this, "Lantern · lights only", 16, paletteColors.secondary), 8);
        this.deviceStatus = Ui.text(this, "", 14, paletteColors.secondary);
        this.deviceStatus.setAccessibilityLiveRegion(1);
        Ui.add(linearLayoutColumn, this.deviceStatus, 16);
        Button connect=Ui.button(this,"Connect",false);connectLight=connect;Ui.add(linearLayoutColumn,connect,8);connect.setOnClickListener(v->DeviceActions.connect(this));
        Button thermal=Ui.button(this,"Thermal Flow · curve lighting",false);Ui.add(linearLayoutColumn,thermal,14);thermal.setOnClickListener(v->startActivity(new Intent(this,ThermalFlowActivity.class)));
        Ui.add(linearLayoutColumn, Ui.text(this, "Colour", 16, paletteColors.ink), 20);
        final EditText editText = new EditText(this);
        editText.setSingleLine(true);
        editText.setText(Store.prefs(this).getString("device_light_color", "#EAB87C"));
        editText.setTextColor(paletteColors.ink);
        editText.setHint("#RRGGBB");
        editText.setContentDescription("Device light colour in hex");
        Ui.add(linearLayoutColumn, editText, 8);
        LinearLayout linearLayoutRow = Ui.row(this);
        String[] strArr = {"#EAB87C", "#EC7695", "#69ABDC", "#FFFFFF"};
        for (int i = 0; i < 4; i++) {
            final String str = strArr[i];
            Button button2 = Ui.button(this, "●", false);
            button2.setTextColor(Color.parseColor(str));
            button2.setContentDescription("Choose " + str);
            button2.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    editText.setText(str);
                }
            });
            linearLayoutRow.addView(button2, new LinearLayout.LayoutParams(0, Ui.dp(this, 48.0f), 1.0f));
        }
        Ui.add(linearLayoutColumn, linearLayoutRow, 8);
        Ui.add(linearLayoutColumn, Ui.text(this, "Device animation", 16, paletteColors.ink), 20);
        final Spinner spinner=Ui.spinner(this,"Device animation",DeviceEffects.choices());effectSpinner=spinner;
        spinner.setSelection(Math.max(0, Math.min(DeviceEffects.IDS.length-1, Store.prefs(this).getInt("device_light_effect", 0))));
        Ui.add(linearLayoutColumn, spinner, 8);
        effectPreview=new DeviceEffectPreview(this);linearLayoutColumn.addView(effectPreview,new LinearLayout.LayoutParams(-1,Ui.dp(this,260)));
        appearanceSource=Ui.text(this,"Local preview",13,paletteColors.secondary);Ui.add(linearLayoutColumn,appearanceSource,8);
        appearanceChoice=Ui.button(this,"Device appearance",false);Ui.add(linearLayoutColumn,appearanceChoice,8);appearanceChoice.setOnClickListener(v->{Store.Snapshot connected=PeakService.snapshot(this);if(connected.connected){DeviceAppearance.show(this,()->renderDevice());}else{new AppDialog.Builder(this).setTitle("Local preview appearance").setItems(DeviceAppearancePolicy.LABELS,(dialog,which)->{effectPreview.localEdition(DeviceAppearancePolicy.IDS[which]);}).setNegativeButton("Close",null).show();}});
        android.widget.Switch localStealth=Ui.switchControl(this);localStealth.setText("Stealth preview · lights off");Ui.add(linearLayoutColumn,localStealth,8);localStealth.setOnCheckedChangeListener((toggleView,on)->effectPreview.stealth(on));
        Ui.add(linearLayoutColumn,Ui.text(this,"Speed",15,paletteColors.ink),12);previewSpeed=Ui.spinner(this,"Preview speed",new String[]{"Slow","Normal","Fast"});previewSpeed.setSelection(Math.max(0,Math.min(2,Store.prefs(this).getInt("device_party_speed",1))));Ui.add(linearLayoutColumn,previewSpeed,6);previewSpeed.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> p,View view,int index,long id){effectPreview.speed(index);}public void onNothingSelected(android.widget.AdapterView<?> p){}});
        TextView effectDetails=Ui.text(this,"",14,paletteColors.secondary);Ui.add(linearLayoutColumn,effectDetails,8);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> parent,View view,int position,long id){int mode=DeviceEffects.idAt(position);int color;try{color=Color.parseColor(editText.getText().toString().trim());}catch(Exception ignored){color=0xffb347;}effectPreview.select(mode,color);if(previewSpeed!=null)previewSpeed.setEnabled(DeviceEffects.custom(mode)||mode==101);effectDetails.setText(DeviceEffects.custom(mode)?DeviceEffects.DETAILS[mode-DeviceEffects.FIRST]+" · connected app required":"Native lantern effect · preview timing is illustrative");if(applyLight!=null)applyLight.setText(mode==DeviceEffects.MUSIC?"Start music lighting":"Apply device lighting");}public void onNothingSelected(android.widget.AdapterView<?> parent){}});
        editText.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){try{effectPreview.select(DeviceEffects.idAt(spinner.getSelectedItemPosition()),Color.parseColor(s.toString().trim()));}catch(IllegalArgumentException ignored){}}public void afterTextChanged(android.text.Editable e){}});
        Ui.add(linearLayoutColumn, Ui.text(this, "Sleep timer", 16, paletteColors.ink), 20);
        this.sleepTimer=Ui.spinner(this,"Sleep timer",new String[]{"1 minute", "5 minutes", "10 minutes", "30 minutes", "60 minutes"});
        this.sleepTimer.setSelection(Math.max(0, Math.min(4, Store.prefs(this).getInt("device_light_timer", 2))));
        Ui.add(linearLayoutColumn, this.sleepTimer, 8);
        Ui.add(Ui.disclosure(this,linearLayoutColumn,"Effect details"), Ui.text(this, "Breathing and Circling run on the device. Candle and the 12 new presets use the connected app and the same Solid lighting format. Custom presets use their own palettes and the brightness cap. Music uses phone playback audio after Android approval; some apps protect their audio. Newer Android versions stop sharing when the phone locks. No audio is saved. All effects use the sleep timer and stop updating when Stealth or heating takes over.", 14, paletteColors.secondary), 16);
        Button warm=Ui.button(this,"Warm yellow · breathing",false);Ui.add(linearLayoutColumn,warm,12);warm.setOnClickListener(v->{editText.setText("#FFB347");spinner.setSelection(1);});
        Button candle=Ui.button(this,"Warm candle · flicker",false);Ui.add(linearLayoutColumn,candle,8);candle.setOnClickListener(v->{editText.setText("#FFB347");spinner.setSelection(3);});
        this.applyLight = Ui.button(this, "Apply to device", true);
        this.offLight = Ui.button(this, "Turn lantern off", false);
        Ui.add(linearLayoutColumn, this.applyLight, 20);
        Ui.add(linearLayoutColumn, this.offLight, 8);
        this.applyLight.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                LightingActivity.this.m75lambda$showDevice$3$comzeuspeakwidgetLightingActivity(editText, spinner, view);
            }
        });
        this.offLight.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                LightingActivity.this.m76lambda$showDevice$4$comzeuspeakwidgetLightingActivity(view);
            }
        });
        Ui.add(linearLayoutColumn, Ui.text(this, "12 connected-app presets include Lightning, Rainbow Flow, Aurora and music-reactive lighting. Choose a mode above and tap Apply.", 13, paletteColors.secondary), 20);
        final SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(255);
        seekBar.setProgress(Store.prefs(this).getInt("device_brightness_cap",128));this.globalBrightness=seekBar;effectPreview.brightness(seekBar.getProgress());seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){effectPreview.brightness(n);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        Ui.add(linearLayoutColumn, Ui.text(this, "Lighting brightness", 16, paletteColors.ink), 20);
        Ui.add(linearLayoutColumn, seekBar, 8);
        Button button3 = Ui.button(this, "Apply brightness to all LEDs", false);brightnessApply=button3;
        Ui.add(linearLayoutColumn, button3, 8);
        button3.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                LightingActivity.this.m77lambda$showDevice$5$comzeuspeakwidgetLightingActivity(seekBar, view);
            }
        });
        Ui.add(linearLayoutColumn, Ui.text(this, "The illustration keeps the device finish separate from simulated glass and base light. These are preview regions, not individual LED controls. Colour, brightness, speed and Stealth previews send no device commands. Apply is separate; actual light spread and native timing depend on the device.", 13, paletteColors.secondary), 16);
        renderDevice();
    }

    private void showLibrary() {
        ThemeSpec.Palette paletteColors = Ui.colors(this);
        ScrollView scrollView = Ui.scroll(this);
        this.body = Ui.column(this);
        this.body.setPadding(Ui.dp(this, 20.0f), Ui.dp(this, 24.0f), Ui.dp(this, 20.0f), Ui.dp(this, 32.0f));
        this.body.setBackgroundColor(paletteColors.bg);
        this.body.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                return LightingActivity.this.m78lambda$showLibrary$6$comzeuspeakwidgetLightingActivity(view, windowInsets);
            }
        });
        scrollView.addView(this.body);
        setContentView(scrollView);
        Button button = Ui.button(this, "Back", false);
        Ui.add(this.body, button, 0);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                LightingActivity.this.m79lambda$showLibrary$7$comzeuspeakwidgetLightingActivity(view);
            }
        });
        Ui.add(this.body, Ui.text(this, "Circle effects", 26, paletteColors.ink), 20);
        PeakService.snapshot(this);
        Ui.add(this.body, Ui.text(this, "Appearance · app and widget", 14, paletteColors.secondary), 12);
        Ui.add(this.body, Ui.text(this, "These effects change the app circle and widget palette. They do not control device LEDs.", 14, paletteColors.secondary), 12);
        this.preview = new SessionRing(this);
        this.body.addView(this.preview, new LinearLayout.LayoutParams(-1, Ui.dp(this, 240.0f)));
        if(Store.prefs(this).getString("accent_source","device").equals("experience"))this.preview.preview(Experience.selected(this));else this.preview.update(PeakService.snapshot(this));
        this.preview.running(this.resumed);
        for(String option:new String[]{"Match app theme","Classic White"}){Button b=Ui.button(this,option,false);Ui.add(this.body,b,8);b.setOnClickListener(v->{Store.prefs(this).edit().putString("accent_source",option.equals("Classic White")?"white":"theme").apply();preview.preview(null);preview.update(PeakService.snapshot(this));PeakWidget.updateAll(this);});}
        Iterator<Experience> it = Experience.library(this).iterator();
        while (it.hasNext()) {
            final Experience next = it.next();
            Button button2 = Ui.button(this, next.name + "\n" + next.mode, false);
            Ui.add(this.body, button2, 8);
            button2.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    LightingActivity.this.m80lambda$showLibrary$8$comzeuspeakwidgetLightingActivity(next, view);
                }
            });
        }
        Button button3 = Ui.button(this, "Create circle effect", true);
        Ui.add(this.body, button3, 20);
        button3.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                LightingActivity.this.m81lambda$showLibrary$9$comzeuspeakwidgetLightingActivity(view);
            }
        });
    }

    void m71lambda$actions$11$comzeuspeakwidgetLightingActivity(final Experience experience, DialogInterface dialogInterface, int i) {
        ArrayList<Experience> arrayListLibrary = Experience.library(this);
        if (i == 0) {
            Store.prefs(this).edit().putString("experience", experience.id).putString("accent_source", "experience").apply();
            PeakWidget.updateAll(this);
            this.preview.preview(experience);
        } else {
            if (i == 1) {
                edit(experience, false);
                return;
            }
            if (i != 2) {
                arrayListLibrary.removeIf(new Predicate() {
                    @Override
                    public final boolean test(Object obj) {
                        return ((Experience) obj).id.equals(experience.id);
                    }
                });
                Experience.save(this, arrayListLibrary);
                showLibrary();
            } else {
                try {
                    Experience experienceFrom = Experience.from(experience.json());
                    experienceFrom.id = UUID.randomUUID().toString();
                    experienceFrom.name = experience.name + " copy";
                    edit(experienceFrom, true);
                } catch (Exception e) {
                }
            }
        }
    }

    void m72lambda$edit$15$comzeuspeakwidgetLightingActivity(Experience experience, EditText editText, EditText editText2, String[] strArr, Spinner spinner, SeekBar seekBar, SeekBar seekBar2, AlertDialog alertDialog, SessionRing sessionRing, View view) {
        try {
            final Experience experience2 = new Experience();
            experience2.id = experience.id;
            experience2.name = editText.getText().toString().trim();
            if (experience2.name.isEmpty() || experience2.name.length() > 40) {
                throw new Exception();
            }
            String[] strArrSplit = editText2.getText().toString().split(",");
            if (strArrSplit.length < 1 || strArrSplit.length > 5) {
                throw new Exception();
            }
            experience2.colors = new int[strArrSplit.length];
            for (int i = 0; i < strArrSplit.length; i++) {
                String strTrim = strArrSplit[i].trim();
                if (!strTrim.matches("#[A-Fa-f0-9]{6}")) {
                    throw new Exception();
                }
                experience2.colors[i] = Color.parseColor(strTrim);
            }
            experience2.mode = strArr[spinner.getSelectedItemPosition()];
            experience2.speed = seekBar.getProgress() + 1;
            experience2.brightness = seekBar2.getProgress() + 10;
            if (view == alertDialog.getButton(-3)) {
                sessionRing.preview(experience2);
                return;
            }
            ArrayList<Experience> arrayListLibrary = Experience.library(this);
            arrayListLibrary.removeIf(new Predicate() {
                @Override
                public final boolean test(Object obj) {
                    return ((Experience) obj).id.equals(experience2.id);
                }
            });
            arrayListLibrary.add(experience2);
            Experience.save(this, arrayListLibrary);
            alertDialog.dismiss();
            showLibrary();
        } catch (Exception e) {
            Toast.makeText(this, "Enter a name and 1–5 colours, such as #3FAACC, #E5BB44", 1).show();
        }
    }

    void m73lambda$edit$16$comzeuspeakwidgetLightingActivity(final Experience experience, final EditText editText, final EditText editText2, final String[] strArr, final Spinner spinner, final SeekBar seekBar, final SeekBar seekBar2, final AlertDialog alertDialog, final SessionRing sessionRing, DialogInterface dialogInterface) {
        View.OnClickListener onClickListener = new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                LightingActivity.this.m72lambda$edit$15$comzeuspeakwidgetLightingActivity(experience, editText, editText2, strArr, spinner, seekBar, seekBar2, alertDialog, sessionRing, view);
            }
        };
        alertDialog.getButton(-1).setOnClickListener(onClickListener);
        alertDialog.getButton(-3).setOnClickListener(onClickListener);
    }

    void m74lambda$showDevice$1$comzeuspeakwidgetLightingActivity(View view) {
        finish();
    }

    void m75lambda$showDevice$3$comzeuspeakwidgetLightingActivity(EditText editText, Spinner spinner, View view) {
        String strTrim = editText.getText().toString().trim();
        if (!strTrim.matches("#[0-9a-fA-F]{6}")) {
            Toast.makeText(this, "Enter a colour like #EAB87C", 1).show();
            return;
        }
        int selectedItemPosition = spinner.getSelectedItemPosition();
        Store.prefs(this).edit().putInt("device_brightness_cap",globalBrightness.getProgress()).putInt("device_party_speed",previewSpeed.getSelectedItemPosition()).putString("device_light_color", strTrim).putInt("device_light_effect", selectedItemPosition).putInt("device_light_timer", this.sleepTimer.getSelectedItemPosition()).apply();
        int effect=DeviceEffects.idAt(selectedItemPosition);
        if(effect==DeviceEffects.MUSIC)requestMusic(Color.parseColor(strTrim),new int[]{60,300,600,1800,3600}[sleepTimer.getSelectedItemPosition()]);
        else sendLight("light_apply",Color.parseColor(strTrim),effect);
    }

    void m76lambda$showDevice$4$comzeuspeakwidgetLightingActivity(View view) {
        sendLight("light_off", 0, 1);
    }

    void m77lambda$showDevice$5$comzeuspeakwidgetLightingActivity(SeekBar seekBar, View view) {
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if (snapshot.connected && !snapshot.curveActive && Protocol.idle(snapshot.state)) {
            startForegroundService(new Intent(this, (Class<?>) PeakService.class).setAction("brightness").putExtra("target", seekBar.getProgress()));
        } else {
            Toast.makeText(this, "Connect an idle device first", 1).show();
        }
    }

    WindowInsets m78lambda$showLibrary$6$comzeuspeakwidgetLightingActivity(View view, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        this.body.setPadding(Ui.dp(this, 20.0f) + insets.left, Ui.dp(this, 24.0f) + insets.top, Ui.dp(this, 20.0f) + insets.right, Ui.dp(this, 32.0f) + insets.bottom);
        return windowInsets;
    }

    void m79lambda$showLibrary$7$comzeuspeakwidgetLightingActivity(View view) {
        finish();
    }

    void m80lambda$showLibrary$8$comzeuspeakwidgetLightingActivity(Experience experience, View view) {
        actions(experience);
    }

    void m81lambda$showLibrary$9$comzeuspeakwidgetLightingActivity(View view) {
        edit(new Experience(), true);
    }

    @Override
    public void onCreate(Bundle bundle) {
        setTheme(Ui.light(this) ? R.style.AppThemeLight : R.style.AppTheme);
        super.onCreate(bundle);
        if(bundle!=null){pendingMusic=bundle.getBoolean("music_pending");pendingMusicColor=bundle.getInt("music_color");pendingMusicTimer=bundle.getInt("music_timer",600);}
        this.circleEffects = getIntent().getBooleanExtra("circle_effects", false);
        if (this.circleEffects) {
            showLibrary();
        } else {
            showDevice();
        }
    }

    @Override
    public void onPause() {
        this.resumed = false;
        this.handler.removeCallbacks(this.deviceTicker);
        if (this.preview != null) {
            this.preview.running(false);
        }
        if (this.editingPreview != null) {
            this.editingPreview.running(false);
        }
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();if(globalBrightness!=null)globalBrightness.setProgress(Store.prefs(this).getInt("device_brightness_cap",128));
        this.resumed = true;
        if(!circleEffects&&getIntent().getBooleanExtra("request_music",false)){getIntent().removeExtra("request_music");effectSpinner.setSelection(DeviceEffects.IDS.length-1);handler.post(()->{int color;try{color=Color.parseColor(Store.prefs(this).getString("device_light_color","#A252FF"));}catch(Exception ignored){color=0xffa252ff;}requestMusic(color,new int[]{60,300,600,1800,3600}[sleepTimer.getSelectedItemPosition()]);});}
        if (!this.circleEffects) {
            this.deviceTicker.run();
        }
        if (this.preview != null) {
            this.preview.running(true);
        }
        if (this.editingPreview != null) {
            this.editingPreview.running(true);
        }
    }
}
