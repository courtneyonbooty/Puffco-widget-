package com.zeus.peakwidget;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.zeus.peakwidget.CurveChart;
import com.zeus.peakwidget.Store;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class CurvesActivity extends Activity {
    private LinearLayout body;
    private CurveChart chart;
    private boolean dirty;
    private HeatCurve draft;
    private Button editPrepare;
    private Button editStart;
    private LinearLayout footer;
    private long previewStart;
    private boolean previewing;
    private boolean resumed;
    private LinearLayout rows;
    private Button runEnd;
    private Button runStart;
    private TextView running;
    private LinearLayout screenHeader;
    private boolean stylePage;
    private double targetDraft = Double.NaN;
    private String page = "library";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String pendingExport = "";
    private String exportType = "curve";
    private final Runnable ticker=new Runnable(){public void run(){if(!resumed)return;Store.Snapshot s=PeakService.snapshot(CurvesActivity.this);
if(page.equals("run")&&running!=null){if(runStart!=null)runStart.setEnabled(ready(s));if(runEnd!=null)runEnd.setEnabled(s.connected&&(s.curveActive||Protocol.active(s.state)||s.pending.equals(PeakService.CURVE_START)));running.setText(s.message+"\n"+s.curveName+"\n"+s.curveStatus+"\n"+Protocol.clock(s.curveElapsed)+" / "+Protocol.clock(s.curveDuration)+"\nConfirmed target "+Store.formatTemp(s.curveTarget,Store.fahrenheit(CurvesActivity.this))+" · Bowl "+(s.readable()?Store.formatTemp(s.temp,Store.fahrenheit(CurvesActivity.this)):"—"));chart.cursor=s.curveElapsed;chart.invalidate();}
else if(page.equals("preview")&&previewing){float elapsed=(SystemClock.elapsedRealtime()-previewStart)/1000f;chart.cursor=Math.min(draft.duration(),elapsed);chart.invalidate();running.setText("Preview only · no device commands\n"+Protocol.clock(elapsed)+" / "+Protocol.clock(draft.duration())+" · "+Store.formatTemp(draft.at(Math.min(draft.duration(),elapsed)),Store.fahrenheit(CurvesActivity.this)));if(elapsed>=draft.duration())previewing=false;}
else if(page.equals("edit")){if(editStart!=null)editStart.setEnabled(ready(s));if(editPrepare!=null)editPrepare.setEnabled(s.connected&&!s.busy&&!s.curveActive&&s.pending.isEmpty()&&Protocol.idle(s.state));}
else if(page.equals("device")&&running!=null)running.setText(s.metrics+"\n"+s.message);
else if(page.equals("graph")){if(runEnd!=null)runEnd.setEnabled(s.connected&&(s.curveActive||Protocol.active(s.state)));chart.invalidate();running.setText("Target: solid · Measured: dashed\nReported session "+(Float.isFinite(s.elapsed)?Protocol.clock(s.elapsed):"—")+" / "+(Float.isFinite(s.total)?Protocol.clock(s.total):"—")+"\nPeak "+Store.formatTemp(PeakService.trace.peak(),Store.fahrenheit(CurvesActivity.this))+" · Average "+Store.formatTemp(PeakService.trace.average(),Store.fahrenheit(CurvesActivity.this))+"\n"+(s.connected?Protocol.stateName(s.state):"Disconnected · gaps are not measurements"));}
handler.postDelayed(this,page.equals("preview")?50:700);}};

    private void appearance(final boolean z) {
        String str;
        this.stylePage = z;
        screen("appearance", z ? "Curve style" : "Appearance");
        button(z ? "Switch to app themes" : "Switch to curve styles", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m6lambda$appearance$40$comzeuspeakwidgetCurvesActivity(z);
            }
        });
        if (z) {
            LinearLayout linearLayoutRow = Ui.row(this);
            String[] strArr = {"All 12", "Animated 9", "Static 3"};
            for (int loop_i = 0; loop_i < 3; loop_i++) { final int i=loop_i;
                Button button = Ui.button(this, strArr[i], false);
                button.setTextSize(12.0f);
                linearLayoutRow.addView(button, new LinearLayout.LayoutParams(0, dp(48), 1.0f));
                button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public final void onClick(View view) {
                        CurvesActivity.this.m7lambda$appearance$41$comzeuspeakwidgetCurvesActivity(i, view);
                    }
                });
            }
            Ui.add(this.body, linearLayoutRow, 12);
            this.rows = Ui.column(this);
            Ui.add(this.body, this.rows, 8);
            styleCards(0);
            str = "Style affects charts only. Reduced motion freezes decorative effects; execution timing is unchanged.";
        } else {
            button("Neutral · follow Dark / Light / System", false, new Runnable() {
                @Override
                public final void run() {
                    CurvesActivity.this.m8lambda$appearance$42$comzeuspeakwidgetCurvesActivity();
                }
            });
            LinearLayout linearLayoutRow2 = Ui.row(this);
            for (int loop_i2 = 0; loop_i2 < 3; loop_i2++) { final int i2=loop_i2;
                Button button2 = Ui.button(this, new String[]{"All 18", "Dark 14", "Light 4"}[i2], false);
                button2.setTextSize(12.0f);
                linearLayoutRow2.addView(button2, new LinearLayout.LayoutParams(0, dp(48), 1.0f));
                button2.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public final void onClick(View view) {
                        CurvesActivity.this.m9lambda$appearance$43$comzeuspeakwidgetCurvesActivity(i2, view);
                    }
                });
            }
            Ui.add(this.body, linearLayoutRow2, 12);
            this.rows = Ui.column(this);
            Ui.add(this.body, this.rows, 8);
            themeCards(0);
            str = "App themes and curve style are independent. Device profile colour takes priority during heating.";
        }
        label(str);
    }

    private Button button(String str, boolean z, final Runnable runnable) {
        Button button = Ui.button(this, str, z);
        Ui.add(this.body, button, 12);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                CurvesActivity.this.m10lambda$button$4$comzeuspeakwidgetCurvesActivity(runnable, view);
            }
        });
        return button;
    }

    private void confirmCurve(final boolean z) {
        try {
            this.draft.validate();
            Store.Snapshot snapshot = PeakService.snapshot(this);
            if (snapshot.connected && !snapshot.busy && !snapshot.curveActive && Protocol.idle(snapshot.state) && snapshot.current().valid) {
                final int i = snapshot.selected;
                new AlertDialog.Builder(this).setTitle((z ? new StringBuilder().append("Start ").append(this.draft.name).append("?") : new StringBuilder().append("Prepare slot ").append(i + 1).append("?")).toString()).setMessage(z ? "Phone-driven playback uses the selected profile. Its start temperature must match the first point and its duration must cover the curve. Keep Bluetooth connected. End stops the curve. Playback is not certified on your firmware." : "Back up supported profile fields locally, then change slot " + (i + 1) + " to " + Store.formatTemp(this.draft.temp[0], Store.fahrenheit(this)) + " / " + Protocol.clock(this.draft.duration()) + ". This does not start heating. Restore the original in Device tools.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton(z ? "Start heating" : "Back up & prepare", new DialogInterface.OnClickListener() {
                    @Override
                    public final void onClick(DialogInterface dialogInterface, int i2) {
                        CurvesActivity.this.m11lambda$confirmCurve$32$comzeuspeakwidgetCurvesActivity(z, i, dialogInterface, i2);
                    }
                }).show();
                return;
            }
            toast("Connect and select an idle device profile first");
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    private void createFile(String str) {
        startActivityForResult(new Intent("android.intent.action.CREATE_DOCUMENT").setType("application/json").addCategory("android.intent.category.OPENABLE").putExtra("android.intent.extra.TITLE", str), 22);
    }

    private void device() {
        screen("device", "Device & tools");
        final Store.Snapshot snapshot = PeakService.snapshot(this);
        label(snapshot.connected ? snapshot.device + " · Connected" : "Disconnected · reconnect in Control");
        this.running = Ui.text(this, snapshot.metrics, 14, Ui.colors(this).secondary);
        Ui.add(this.body, this.running, 12);
        label("Device metrics above are unavailable until refreshed from the device. Cached metrics are not live sensor readings.");
        button("Refresh hardware metrics", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m12lambda$device$46$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Stealth on · lantern off", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m13lambda$device$47$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Stealth off", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m14lambda$device$48$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Device lighting", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m15lambda$device$49$comzeuspeakwidgetCurvesActivity();
            }
        });
        final String string = Store.prefs(this).getString("profile_backup_" + Store.prefs(this).getString("address", ""), "");
        label(string.isEmpty() ? "No local supported-field backup for this device" : "A local backup is available for this device");
        button("Back up profile names, targets and durations", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m17lambda$device$51$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Restore one slot", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m20lambda$device$54$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Import backup file", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m21lambda$device$55$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Export backup file", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m22lambda$device$56$comzeuspeakwidgetCurvesActivity(string);
            }
        });
        button("Export sanitized local status", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m23lambda$device$57$comzeuspeakwidgetCurvesActivity();
            }
        });
        label("Status export excludes device address, serial number and profile names. Files are exported only when you choose a destination.");
        button(snapshot.connected ? "Disconnect" : "Reconnect", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m24lambda$device$58$comzeuspeakwidgetCurvesActivity(snapshot);
            }
        });
    }

    public int dp(int i) {
        return Ui.dp(this, i);
    }

    private void drawRows() {
        this.rows.removeAllViews();
        boolean zFahrenheit = Store.fahrenheit(this);
        int loop_i = 0;
        while (loop_i < this.draft.time.length) { final int i=loop_i;
            int i2 = i + 1;
            Button button = Ui.button(this, String.format(Locale.UK, "%d · %.1fs   %s", Integer.valueOf(i2), Float.valueOf(this.draft.time[i]), Store.formatTemp(this.draft.temp[i], zFahrenheit)), false);
            Ui.add(this.rows, button, 8);
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    CurvesActivity.this.m25lambda$drawRows$26$comzeuspeakwidgetCurvesActivity(i, view);
                }
            });
            loop_i = i2;
        }
    }

    public void edit() {
        screen("edit", "Edit curve");
        Button button = Ui.button(this, "Save", false);
        this.screenHeader.addView(button, new LinearLayout.LayoutParams(dp(64), dp(48)));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                CurvesActivity.this.m26lambda$edit$12$comzeuspeakwidgetCurvesActivity(view);
            }
        });
        this.footer.setVisibility(0);
        Button button2 = Ui.button(this, "Preview", false);
        Button button3 = Ui.button(this, "Start curve", true);
        this.footer.addView(button2, new LinearLayout.LayoutParams(0, dp(48), 1.0f));
        this.footer.addView(button3, new LinearLayout.LayoutParams(0, dp(48), 1.0f));
        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                CurvesActivity.this.m27lambda$edit$13$comzeuspeakwidgetCurvesActivity(view);
            }
        });
        button3.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                CurvesActivity.this.m28lambda$edit$14$comzeuspeakwidgetCurvesActivity(view);
            }
        });
        this.editStart = button3;
        button3.setEnabled(ready(PeakService.snapshot(this)));
        input(this.draft.name, "Curve name").addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
            }

            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                CurvesActivity.this.draft.name = charSequence.toString();
                CurvesActivity.this.dirty = true;
            }
        });
        this.chart = new CurveChart(this);
        this.chart.curve = this.draft;
        this.chart.editable = true;
        this.chart.changed = new CurveChart.Changed() {
            @Override
            public final void changed() {
                CurvesActivity.this.m29lambda$edit$15$comzeuspeakwidgetCurvesActivity();
            }
        };
        this.body.addView(this.chart, new LinearLayout.LayoutParams(-1, dp(240)));
        label("Drag a point, or edit its numeric values below. Time starts at zero; duplicate timestamps are rejected.");
        this.rows = Ui.column(this);
        Ui.add(this.body, this.rows, 8);
        drawRows();
        button("+ Add point", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m30lambda$edit$16$comzeuspeakwidgetCurvesActivity();
            }
        });
        Switch r0 = new Switch(this);
        r0.setText("Snap dragging · 5 seconds / 5°F");
        r0.setTextColor(Ui.colors(this).ink);
        r0.setMinHeight(dp(48));
        r0.setChecked(Store.prefs(this).getBoolean("curve_snap", false));
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                CurvesActivity.this.m31lambda$edit$17$comzeuspeakwidgetCurvesActivity(compoundButton, z);
            }
        });
        Ui.add(this.body, r0, 12);
        button("Interpolation: " + this.draft.mode, false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m33lambda$edit$19$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Notes", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m35lambda$edit$21$comzeuspeakwidgetCurvesActivity();
            }
        });
        this.editPrepare = button("Back up & prepare selected profile", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m36lambda$edit$22$comzeuspeakwidgetCurvesActivity();
            }
        });
        this.editPrepare.setEnabled(PeakService.snapshot(this).connected && !PeakService.snapshot(this).busy && !PeakService.snapshot(this).curveActive && Protocol.idle(PeakService.snapshot(this).state));
        button("Share / export / QR", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.share();
            }
        });
        button("Duplicate", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m37lambda$edit$23$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Delete curve", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m39lambda$edit$25$comzeuspeakwidgetCurvesActivity();
            }
        });
    }

    private void editPoint(final int i) {
        LinearLayout linearLayoutColumn = Ui.column(this);
        final EditText editText = new EditText(this);
        final EditText editText2 = new EditText(this);
        editText.setInputType(8194);
        editText2.setInputType(8194);
        editText.setText(String.valueOf(this.draft.time[i]));
        editText.setEnabled(i != 0);
        editText2.setText(String.valueOf(Store.fahrenheit(this) ? (this.draft.temp[i] * 1.8f) + 32.0f : this.draft.temp[i]));
        editText.setContentDescription("Time in seconds");
        editText2.setContentDescription("Target temperature");
        Ui.add(linearLayoutColumn, Ui.text(this, "Time (seconds)", 14, Ui.colors(this).ink), 8);
        Ui.add(linearLayoutColumn, editText, 8);
        Ui.add(linearLayoutColumn, Ui.text(this, Store.fahrenheit(this) ? "Target °F" : "Target °C", 14, Ui.colors(this).ink), 8);
        Ui.add(linearLayoutColumn, editText2, 8);
        final AlertDialog alertDialogCreate = new AlertDialog.Builder(this).setTitle("Keyframe " + (i + 1)).setView(linearLayoutColumn).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setNeutralButton((i <= 0 || this.draft.time.length <= 2) ? "Close" : "Remove", (DialogInterface.OnClickListener) null).setPositiveButton("Apply", (DialogInterface.OnClickListener) null).create();
        alertDialogCreate.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public final void onShow(DialogInterface dialogInterface) {
                CurvesActivity.this.m42lambda$editPoint$29$comzeuspeakwidgetCurvesActivity(alertDialogCreate, i, editText, editText2, dialogInterface);
            }
        });
        alertDialogCreate.show();
    }

    public void graph() {
        screen("graph", "Session graph");
        this.chart = new CurveChart(this);
        this.chart.trace = PeakService.trace;
        this.body.addView(this.chart, new LinearLayout.LayoutParams(-1, dp(300)));
        this.running = Ui.text(this, "", 16, Ui.colors(this).ink);
        Ui.add(this.body, this.running, 12);
        this.footer.setVisibility(0);
        Button button = Ui.button(this, "End session", true);
        this.runEnd = button;
        this.footer.addView(button, new LinearLayout.LayoutParams(-1, dp(48)));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                CurvesActivity.this.m43lambda$graph$35$comzeuspeakwidgetCurvesActivity(view);
            }
        });
        button("Clear completed graph", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m44lambda$graph$36$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Export graph JSON", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m45lambda$graph$37$comzeuspeakwidgetCurvesActivity();
            }
        });
        label("Completed graphs stay available until a new session or Clear. Measurements separated by more than three seconds are not joined.");
    }

    private void importBackup(final String str) throws Exception {
        JSONObject jSONObject = new JSONObject(str);
        Store.Snapshot snapshot = PeakService.snapshot(this);
        final String string = Store.prefs(this).getString("address", "");
        if (string.isEmpty() || jSONObject.getInt("schema") != 1 || !string.equals(jSONObject.getString("device"))) {
            throw new IllegalArgumentException("Backup is not for the selected device");
        }
        if (!snapshot.firmware.isEmpty() && !jSONObject.optString("firmware", "").isEmpty() && !snapshot.firmware.equals(jSONObject.getString("firmware"))) {
            throw new IllegalArgumentException("Backup firmware does not match");
        }
        JSONArray jSONArray = jSONObject.getJSONArray("slots");
        if (jSONArray.length() != 4) {
            throw new IllegalArgumentException("Expected four slots");
        }
        for (int i = 0; i < 4; i++) {
            JSONArray jSONArray2 = jSONArray.getJSONArray(i);
            if (jSONArray2.length() != 3) {
                throw new IllegalArgumentException("Invalid backup fields");
            }
            String[] strArr = {"name", "temp", "time"};
            for (int i2 = 0; i2 < 3; i2++) {
                String string2 = jSONArray2.getString(i2);
                if (string2.length() > 128 || !Protocol.profileSetting("/u/app/hc/" + i + "/" + strArr[i2], Base64.decode(string2, 2))) {
                    throw new IllegalArgumentException("Backup contains unsupported data");
                }
            }
        }
        new AlertDialog.Builder(this).setTitle("Import this device backup?").setMessage("Save the four supported-field records locally. Import does not restore anything or start heating.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Save backup", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i3) {
                CurvesActivity.this.m46lambda$importBackup$63$comzeuspeakwidgetCurvesActivity(string, str, dialogInterface, i3);
            }
        }).show();
    }

    private void importCurve(String str) throws Exception {
        final HeatCurve heatCurve = CurveStore.parse(str);
        new AlertDialog.Builder(this).setTitle("Import " + heatCurve.name + "?").setMessage(heatCurve.time.length + " points · " + Protocol.clock(heatCurve.duration()) + "\nImport saves a new curve. It never starts heating.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Save as new", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                CurvesActivity.this.m47lambda$importCurve$39$comzeuspeakwidgetCurvesActivity(heatCurve, dialogInterface, i);
            }
        }).show();
    }

    private EditText input(String str, String str2) {
        EditText editText = new EditText(this);
        editText.setTextColor(Ui.colors(this).ink);
        editText.setHint(str2);
        editText.setContentDescription(str2);
        editText.setSingleLine();
        editText.setText(str);
        Ui.add(this.body, editText, 8);
        return editText;
    }

    private void label(String str) {
        Ui.add(this.body, Ui.text(this, str, 14, Ui.colors(this).secondary), 12);
    }

    static WindowInsets lambda$screen$1(View view, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
        return windowInsets;
    }

    static void lambda$targetEditor$60(EditText editText, boolean z, float f) {
        if (z) {
            f = (f * 1.8f) + 32.0f;
        }
        editText.setText(String.valueOf(f));
    }

    public void library() {
        screen("library", "Heating curves");
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if (snapshot.curveActive) {
            button("Running: " + snapshot.curveName + " · Return to controls", true, new Runnable() {
                @Override
                public final void run() {
                    CurvesActivity.this.m50lambda$library$5$comzeuspeakwidgetCurvesActivity();
                }
            });
        }
        button("+ New curve", true, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m51lambda$library$6$comzeuspeakwidgetCurvesActivity();
            }
        });
        Iterator<HeatCurve> it = CurveStore.library(this).iterator();
        while (it.hasNext()) {
            final HeatCurve next = it.next();
            LinearLayout linearLayoutColumn = Ui.column(this);
            linearLayoutColumn.setPadding(dp(12), dp(8), dp(12), dp(8));
            linearLayoutColumn.setBackground(Ui.shape(this, Ui.colors(this).well, 12, Ui.colors(this).line));
            CurveChart curveChart = new CurveChart(this);
            curveChart.curve = next;
            linearLayoutColumn.addView(curveChart, new LinearLayout.LayoutParams(-1, dp(90)));
            Button button = Ui.button(this, next.name + " · " + Protocol.clock(next.duration()), false);
            linearLayoutColumn.addView(button);
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    CurvesActivity.this.m52lambda$library$7$comzeuspeakwidgetCurvesActivity(next, view);
                }
            });
            Ui.add(this.body, linearLayoutColumn, 12);
        }
        button("Import curve file", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m53lambda$library$8$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Import QR image", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m54lambda$library$9$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Scan QR with camera", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m48lambda$library$10$comzeuspeakwidgetCurvesActivity();
            }
        });
        button("Curve appearance", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m49lambda$library$11$comzeuspeakwidgetCurvesActivity();
            }
        });
        label("Examples are editable starting points, not validated optimal settings. All curve values stay in Celsius internally.");
    }

    private void openFile(String str, int i) {
        startActivityForResult(new Intent("android.intent.action.OPEN_DOCUMENT").setType(str).addCategory("android.intent.category.OPENABLE"), i);
    }

    private void preview() {
        try {
            this.draft.validate();
            screen("preview", "Curve preview");
            this.chart = new CurveChart(this);
            this.chart.curve = this.draft;
            this.body.addView(this.chart, new LinearLayout.LayoutParams(-1, dp(280)));
            this.running = Ui.text(this, "Preview only · no device commands", 16, Ui.colors(this).ink);
            Ui.add(this.body, this.running, 16);
            this.previewStart = SystemClock.elapsedRealtime();
            this.previewing = true;
            button("Restart preview", true, new Runnable() {
                @Override
                public final void run() {
                    CurvesActivity.this.m56lambda$preview$30$comzeuspeakwidgetCurvesActivity();
                }
            });
            button("Stop preview", false, new Runnable() {
                @Override
                public final void run() {
                    CurvesActivity.this.m57lambda$preview$31$comzeuspeakwidgetCurvesActivity();
                }
            });
            button("Edit curve", false, new Runnable() {
                @Override
                public final void run() {
                    CurvesActivity.this.edit();
                }
            });
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    public boolean ready(Store.Snapshot snapshot) {
        return this.draft != null && snapshot.connected && !snapshot.busy && !snapshot.curveActive && snapshot.pending.isEmpty() && Protocol.idle(snapshot.state) && snapshot.current().valid && Math.abs(snapshot.current().temp - this.draft.temp[0]) <= 0.2f && ((float) snapshot.current().duration) >= this.draft.duration() && snapshot.current().duration <= 120;
    }

    private void runView() {
        screen("run", "Curve controls");
        this.chart = new CurveChart(this);
        this.chart.curve = this.draft;
        this.body.addView(this.chart, new LinearLayout.LayoutParams(-1, dp(260)));
        this.running = Ui.text(this, "Waiting for device…", 17, Ui.colors(this).ink);
        Ui.add(this.body, this.running, 12);
        this.footer.setVisibility(0);
        boolean z = true;
        this.runEnd = Ui.button(this, "End / Abort now", true);
        this.footer.addView(this.runEnd, new LinearLayout.LayoutParams(-1, dp(48)));
        this.runEnd.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                CurvesActivity.this.m58lambda$runView$33$comzeuspeakwidgetCurvesActivity(view);
            }
        });
        this.runStart = button("Start prepared curve", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m59lambda$runView$34$comzeuspeakwidgetCurvesActivity();
            }
        });
        Store.Snapshot snapshot = PeakService.snapshot(this);
        this.runStart.setEnabled(ready(snapshot));
        Button button = this.runEnd;
        if (!snapshot.connected || (!snapshot.curveActive && !Protocol.active(snapshot.state) && !snapshot.pending.equals("curve_start"))) {
            z = false;
        }
        button.setEnabled(z);
        label("Actual heater target is read back. No missed targets are replayed after reconnect. A lost connection cannot confirm that heating stopped.");
        button("Live graph", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.graph();
            }
        });
        button("Library", false, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.library();
            }
        });
    }

    private void saveDraft() {
        try {
            this.draft.validate();
            CurveStore.save(this, this.draft);
            this.dirty = false;
            toast("Curve saved");
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    private void screen(String str, String str2) {
        this.page = str;
        this.previewing = false;
        this.chart = null;
        this.running = null;
        this.editPrepare = null;
        this.editStart = null;
        this.runEnd = null;
        this.runStart = null;
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.colors(this).bg);
        linearLayoutColumn.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                return CurvesActivity.lambda$screen$1(view, windowInsets);
            }
        });
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        this.body = Ui.column(this);
        this.body.setPadding(dp(20), dp(16), dp(20), dp(24));
        scrollView.addView(this.body);
        linearLayoutColumn.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        TextView textViewText = Ui.text(this, str2, 25, Ui.colors(this).ink);
        LinearLayout linearLayoutRow = Ui.row(this);
        this.screenHeader = linearLayoutRow;
        Button button = Ui.button(this, "‹", false);
        button.setContentDescription("Back");
        linearLayoutRow.addView(button, new LinearLayout.LayoutParams(dp(48), dp(48)));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                CurvesActivity.this.m60lambda$screen$2$comzeuspeakwidgetCurvesActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMarginStart(dp(12));
        linearLayoutRow.addView(textViewText, layoutParams);
        Ui.add(this.body, linearLayoutRow, 0);
        this.footer = Ui.row(this);
        this.footer.setPadding(dp(20), dp(8), dp(20), dp(8));
        this.footer.setVisibility(8);
        linearLayoutColumn.addView(this.footer);
        LinearLayout linearLayoutRow2 = Ui.row(this);
        String[] strArr = {"Control", "Curves", "Profiles", "Settings"};
        String[] strArr2 = {"home", "curves", "profiles", "settings"};
        int i = 0;
        while (i < 4) {
            final String str3 = strArr2[i];
            Button button2 = Ui.button(this, strArr[i], false);
            button2.setTextSize(12.0f);
            button2.setSelected(i == ((str.equals("appearance") || str.equals("device")) ? 3 : (str.equals("target") || str.equals("graph")) ? 0 : 1));
            linearLayoutRow2.addView(button2, new LinearLayout.LayoutParams(0, dp(48), 1.0f));
            button2.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    CurvesActivity.this.m61lambda$screen$3$comzeuspeakwidgetCurvesActivity(str3, view);
                }
            });
            i++;
        }
        linearLayoutColumn.addView(linearLayoutRow2);
        setContentView(linearLayoutColumn);
    }

    private void sendStealth(boolean z) {
        String str;
        Store.Snapshot snapshot = PeakService.snapshot(this);
        if (!snapshot.connected || snapshot.busy || snapshot.curveActive || !Protocol.idle(snapshot.state)) {
            str = "Connect an idle device first";
        } else {
            startForegroundService(new Intent(this, (Class<?>) PeakService.class).setAction("stealth").putExtra("enabled", z));
            str = "Request sent; confirm the device status in Control";
        }
        toast(str);
    }

    public void share() {
        try {
            this.pendingExport = CurveStore.json(this.draft).toString();
            new AlertDialog.Builder(this).setTitle("Share curve").setItems(new String[]{"Show QR", "Save JSON file", "Share text"}, new DialogInterface.OnClickListener() {
                @Override
                public final void onClick(DialogInterface dialogInterface, int i) {
                    CurvesActivity.this.m62lambda$share$38$comzeuspeakwidgetCurvesActivity(dialogInterface, i);
                }
            }).show();
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    private void styleCards(final int i) {
        this.rows.removeAllViews();
        int loop_i2 = 0;
        while (loop_i2 < ThemeLibrary.STYLES.length) { final int i2=loop_i2;
            boolean z = i2 > 0 && i2 < 10;
            if ((i != 1 || z) && (i != 2 || !z)) {
                LinearLayout linearLayoutColumn = Ui.column(this);
                CurveChart curveChart = new CurveChart(this);
                curveChart.curve = HeatCurve.presets().get(i2 % 5);
                curveChart.styleOverride = i2;
                linearLayoutColumn.addView(curveChart, new LinearLayout.LayoutParams(-1, dp(120)));
                Button button = Ui.button(this, ThemeLibrary.STYLES[i2] + (z ? " · Animated" : " · Static"), false);
                button.setSelected(ThemeLibrary.style(this) == i2);
                linearLayoutColumn.addView(button);
                button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public final void onClick(View view) {
                        CurvesActivity.this.m63lambda$styleCards$45$comzeuspeakwidgetCurvesActivity(i2, i, view);
                    }
                });
                Ui.add(this.rows, linearLayoutColumn, 12);
            }
            loop_i2++;
        }
    }

    private void targetEditor() {
        screen("target", "Target temperature");
        Store.Snapshot snapshot = PeakService.snapshot(this);
        label("Confirmed heater target: " + (snapshot.connected ? Store.formatTemp(snapshot.deviceTarget, Store.fahrenheit(this)) : "—"));
        float f = Double.isFinite(this.targetDraft) ? (float) this.targetDraft : snapshot.current().valid ? snapshot.current().temp : 246.0f;
        this.targetDraft = f;
        final boolean zFahrenheit = Store.fahrenheit(this);
        final EditText editTextInput = input(String.valueOf(zFahrenheit ? (1.8f * f) + 32.0f : f), zFahrenheit ? "Draft target °F" : "Draft target °C");
        editTextInput.setInputType(8194);
        
        final boolean[] zArr = {false};
        editTextInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
            }

            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) throws NumberFormatException {
                if (zArr[0]) {
                    return;
                }
                try {
                    double d = Double.parseDouble(charSequence.toString());
                    CurvesActivity curvesActivity = CurvesActivity.this;
                    if (zFahrenheit) {
                        d = (d - 32.0d) / 1.8d;
                    }
                    curvesActivity.targetDraft = d;
                } catch (Exception e) {
                    CurvesActivity.this.targetDraft = Double.NaN;
                }
            }
        });
        LinearLayout linearLayoutRow = Ui.row(this);
        int[] iArr = {-1, 1};
        int i = 0;
        while (i < 2) {
            final int i2 = iArr[i];
            Button button = Ui.button(this, i2 < 0 ? "− 5°F" : "+ 5°F", false);
            linearLayoutRow.addView(button, new LinearLayout.LayoutParams(0, dp(48), 1.0f));
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    CurvesActivity.this.m64lambda$targetEditor$59$comzeuspeakwidgetCurvesActivity(i2, zArr, editTextInput, zFahrenheit, view);
                }
            });
            i++;

        }
        Ui.add(this.body, linearLayoutRow, 12);
        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(1055);
        seekBar.setProgress(Math.round((f - 204.5f) * 10.0f));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar2, int i3, boolean z) {
                if (z) {
                    float f2 = (i3 / 10.0f) + 204.5f;
                    CurvesActivity.this.targetDraft = f2;
                    zArr[0] = true;
                    EditText editText = editTextInput;
                    if (zFahrenheit) {
                        f2 = (f2 * 1.8f) + 32.0f;
                    }
                    editText.setText(String.valueOf(f2));
                    zArr[0] = false;
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }
        });
        Ui.add(this.body, seekBar, 12);
        float[] fArr = {238.0f, 246.0f, 266.0f};
        for (int i3 = 0; i3 < 3; i3++) {
            final float f2 = fArr[i3];
            button(Store.formatTemp(f2, zFahrenheit), false, new Runnable() {
                @Override
                public final void run() {
                    CurvesActivity.lambda$targetEditor$60(editTextInput, zFahrenheit, f2);
                }
            });
        }
        label("Changing a draft never starts heating. Idle Apply changes the selected saved profile; session Apply uses the live target. Curve playback locks this control.");
        button("Apply target", true, new Runnable() {
            @Override
            public final void run() {
                CurvesActivity.this.m66lambda$targetEditor$62$comzeuspeakwidgetCurvesActivity(zFahrenheit);
            }
        }).setEnabled(snapshot.connected && !snapshot.curveActive && !snapshot.busy && (Protocol.idle(snapshot.state) || snapshot.state == 8));
    }

    private void themeCards(int i) {
        this.rows.removeAllViews();
        LinearLayout linearLayoutRow = null;
        int loop_i2 = 0;
        while (loop_i2 < ThemeLibrary.NAMES.length) { final int i2=loop_i2;
            if ((i != 1 || i2 < 14) && (i != 2 || i2 >= 14)) {
                if (linearLayoutRow == null || linearLayoutRow.getChildCount() == 2) {
                    linearLayoutRow = Ui.row(this);
                    Ui.add(this.rows, linearLayoutRow, 8);
                }
                LinearLayout linearLayoutColumn = Ui.column(this);
                linearLayoutColumn.addView(new View(this) {
                    final Paint paint = new Paint(3);

                    @Override
                    protected void onDraw(Canvas canvas) {
                        super.onDraw(canvas);
                        this.paint.setColor(ThemeLibrary.BG[i2]);
                        canvas.drawRoundRect(0.0f, 0.0f, getWidth(), getHeight(), CurvesActivity.this.dp(10), CurvesActivity.this.dp(10), this.paint);
                        this.paint.setColor(i2 >= 14 ? -14671840 : -1118482);
                        this.paint.setTextSize(CurvesActivity.this.dp(12));
                        canvas.drawText("P+    Peak Pro", CurvesActivity.this.dp(12), CurvesActivity.this.dp(22), this.paint);
                        this.paint.setStyle(Paint.Style.STROKE);
                        this.paint.setStrokeWidth(CurvesActivity.this.dp(2));
                        this.paint.setColor(ThemeLibrary.ACCENT[i2]);
                        canvas.drawCircle(getWidth() / 2.0f, CurvesActivity.this.dp(58), CurvesActivity.this.dp(22), this.paint);
                        this.paint.setStyle(Paint.Style.FILL);
                        this.paint.setColor(i2 < 14 ? -1118482 : -14671840);
                        canvas.drawRoundRect(CurvesActivity.this.dp(16), CurvesActivity.this.dp(90), getWidth() - CurvesActivity.this.dp(16), CurvesActivity.this.dp(102), CurvesActivity.this.dp(4), CurvesActivity.this.dp(4), this.paint);
                    }
                }, new LinearLayout.LayoutParams(-1, dp(112)));
                Button button = Ui.button(this, ThemeLibrary.NAMES[i2], false);
                button.setSelected(ThemeLibrary.index(this) == i2);
                button.setTextSize(13.0f);
                button.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public final void onClick(View view) {
                        CurvesActivity.this.m67lambda$themeCards$44$comzeuspeakwidgetCurvesActivity(i2, view);
                    }
                });
                linearLayoutColumn.addView(button);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                layoutParams.setMargins(dp(3), 0, dp(3), 0);
                linearLayoutRow.addView(linearLayoutColumn, layoutParams);
            }
            loop_i2++;
        }
    }

    private void toast(String str) {
        if (str == null) {
            str = "Could not complete action";
        }
        Toast.makeText(this, str, 1).show();
    }

    void m6lambda$appearance$40$comzeuspeakwidgetCurvesActivity(boolean z) {
        appearance(!z);
    }

    void m7lambda$appearance$41$comzeuspeakwidgetCurvesActivity(int i, View view) {
        styleCards(i);
    }

    void m8lambda$appearance$42$comzeuspeakwidgetCurvesActivity() {
        Store.prefs(this).edit().remove("theme_preset").apply();
        PeakWidget.updateAll(this);
        recreate();
    }

    void m9lambda$appearance$43$comzeuspeakwidgetCurvesActivity(int i, View view) {
        themeCards(i);
    }

    void m10lambda$button$4$comzeuspeakwidgetCurvesActivity(Runnable runnable, View view) {
        try {
            runnable.run();
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    void m11lambda$confirmCurve$32$comzeuspeakwidgetCurvesActivity(boolean z, int i, DialogInterface dialogInterface, int i2) {
        try {
            CurveStore.save(this, this.draft);
            String string = CurveStore.json(this.draft).toString();
            Store.prefs(this).edit().putString("curve_document", string).apply();
            startForegroundService(new Intent(this, (Class<?>) PeakService.class).setAction(z ? "curve_start" : "curve_prepare").putExtra("slot", i).putExtra("curve", string));
            this.dirty = false;
            runView();
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    void m12lambda$device$46$comzeuspeakwidgetCurvesActivity() {
        PeakService.request(this, "metrics", -1);
    }

    void m13lambda$device$47$comzeuspeakwidgetCurvesActivity() {
        sendStealth(true);
    }

    void m14lambda$device$48$comzeuspeakwidgetCurvesActivity() {
        sendStealth(false);
    }

    void m15lambda$device$49$comzeuspeakwidgetCurvesActivity() {
        startActivity(new Intent(this, (Class<?>) LightingActivity.class));
    }

    void m16lambda$device$50$comzeuspeakwidgetCurvesActivity(DialogInterface dialogInterface, int i) {
        PeakService.request(this, "backup", -1);
    }

    void m17lambda$device$51$comzeuspeakwidgetCurvesActivity() {
        new AlertDialog.Builder(this).setTitle("Replace the local backup?").setMessage("Read all four device slots while idle and replace this device's supported-field backup. Other profile fields are unchanged.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Back up", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                CurvesActivity.this.m16lambda$device$50$comzeuspeakwidgetCurvesActivity(dialogInterface, i);
            }
        }).show();
    }

    void m18lambda$device$52$comzeuspeakwidgetCurvesActivity(int i, DialogInterface dialogInterface, int i2) {
        PeakService.request(this, "restore", i);
    }

    void m19lambda$device$53$comzeuspeakwidgetCurvesActivity(DialogInterface dialogInterface, final int i) {
        new AlertDialog.Builder(this).setTitle("Restore slot " + (i + 1) + "?").setMessage("Replace this slot's name, target and duration from this device's local backup. Nothing heats.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Restore", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface2, int i2) {
                CurvesActivity.this.m18lambda$device$52$comzeuspeakwidgetCurvesActivity(i, dialogInterface2, i2);
            }
        }).show();
    }

    void m20lambda$device$54$comzeuspeakwidgetCurvesActivity() {
        new AlertDialog.Builder(this).setTitle("Choose slot to restore").setItems(new String[]{"Slot 1", "Slot 2", "Slot 3", "Slot 4"}, new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                CurvesActivity.this.m19lambda$device$53$comzeuspeakwidgetCurvesActivity(dialogInterface, i);
            }
        }).show();
    }

    void m21lambda$device$55$comzeuspeakwidgetCurvesActivity() {
        openFile("application/json", 25);
    }

    void m22lambda$device$56$comzeuspeakwidgetCurvesActivity(String str) {
        if (str.isEmpty()) {
            toast("Create a backup first");
            return;
        }
        this.pendingExport = str;
        this.exportType = "backup";
        createFile("PuffcoPlus-profile-backup.json");
    }

    void m23lambda$device$57$comzeuspeakwidgetCurvesActivity() {
        Store.Snapshot snapshot = PeakService.snapshot(this);
        this.pendingExport = "{\"app\":\"Puffco+\",\"connected\":" + snapshot.connected + ",\"state\":" + snapshot.state + ",\"curveActive\":" + snapshot.curveActive + ",\"curveStatus\":" + JSONObject.quote(snapshot.curveStatus) + "}";
        createFile("PuffcoPlus-status.json");
    }

    void m24lambda$device$58$comzeuspeakwidgetCurvesActivity(Store.Snapshot snapshot) {
        if (snapshot.connected) {
            PeakService.request(this, "disconnect", -1);
        } else {
            startActivity(new Intent(this, (Class<?>) MainActivity.class).putExtra("page", "connect").addFlags(67108864));
            finish();
        }
    }

    void m25lambda$drawRows$26$comzeuspeakwidgetCurvesActivity(int i, View view) {
        editPoint(i);
    }

    void m26lambda$edit$12$comzeuspeakwidgetCurvesActivity(View view) {
        saveDraft();
    }

    void m27lambda$edit$13$comzeuspeakwidgetCurvesActivity(View view) {
        preview();
    }

    void m28lambda$edit$14$comzeuspeakwidgetCurvesActivity(View view) {
        confirmCurve(true);
    }

    void m29lambda$edit$15$comzeuspeakwidgetCurvesActivity() {
        this.dirty = true;
        drawRows();
    }

    void m30lambda$edit$16$comzeuspeakwidgetCurvesActivity() {
        if (this.draft.time.length >= 10) {
            toast("Maximum ten points");
            return;
        }
        float f = 0.0f;
        float f2 = 0.0f;
        int i = 1;
        for (int i2 = 1; i2 < this.draft.time.length; i2++) {
            int i3 = i2 - 1;
            if (this.draft.time[i2] - this.draft.time[i3] > f) {
                f = this.draft.time[i2] - this.draft.time[i3];
                f2 = (this.draft.time[i2] + this.draft.time[i3]) / 2.0f;
                i = i2;
            }
        }
        if (f < 0.2f) {
            toast("No room between points");
            return;
        }
        float fAt = this.draft.at(f2);
        int length = this.draft.time.length + 1;
        float[] fArr = new float[length];
        float[] fArr2 = new float[length];
        int i4 = 0;
        for (int i5 = 0; i5 < length; i5++) {
            if (i5 == i) {
                fArr[i5] = f2;
                fArr2[i5] = fAt;
            } else {
                fArr[i5] = this.draft.time[i4];
                fArr2[i5] = this.draft.temp[i4];
                i4++;
            }
        }
        this.draft.time = fArr;
        this.draft.temp = fArr2;
        this.dirty = true;
        drawRows();
        this.chart.invalidate();
    }

    void m31lambda$edit$17$comzeuspeakwidgetCurvesActivity(CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean("curve_snap", z).apply();
    }

    void m32lambda$edit$18$comzeuspeakwidgetCurvesActivity(DialogInterface dialogInterface, int i) {
        this.draft.mode = i == 0 ? "Linear" : "Hold";
        this.dirty = true;
        edit();
    }

    void m33lambda$edit$19$comzeuspeakwidgetCurvesActivity() {
        new AlertDialog.Builder(this).setTitle("Interpolation").setItems(new String[]{"Linear", "Hold"}, new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                CurvesActivity.this.m32lambda$edit$18$comzeuspeakwidgetCurvesActivity(dialogInterface, i);
            }
        }).show();
    }

    void m34lambda$edit$20$comzeuspeakwidgetCurvesActivity(EditText editText, DialogInterface dialogInterface, int i) {
        this.draft.notes = editText.getText().toString();
        this.dirty = true;
    }

    void m35lambda$edit$21$comzeuspeakwidgetCurvesActivity() {
        final EditText editText = new EditText(this);
        editText.setText(this.draft.notes);
        new AlertDialog.Builder(this).setTitle("Curve notes").setView(editText).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Save", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                CurvesActivity.this.m34lambda$edit$20$comzeuspeakwidgetCurvesActivity(editText, dialogInterface, i);
            }
        }).show();
    }

    void m36lambda$edit$22$comzeuspeakwidgetCurvesActivity() {
        confirmCurve(false);
    }

    void m37lambda$edit$23$comzeuspeakwidgetCurvesActivity() {
        this.draft = this.draft.copy();
        this.draft.id = UUID.randomUUID().toString();
        StringBuilder sb = new StringBuilder();
        HeatCurve heatCurve = this.draft;
        heatCurve.name = sb.append(heatCurve.name).append(" copy").toString();
        this.dirty = true;
        edit();
    }

    void m38lambda$edit$24$comzeuspeakwidgetCurvesActivity(DialogInterface dialogInterface, int i) {
        try {
            CurveStore.delete(this, this.draft.id);
            this.dirty = false;
            library();
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    void m39lambda$edit$25$comzeuspeakwidgetCurvesActivity() {
        new AlertDialog.Builder(this).setTitle("Delete " + this.draft.name + "?").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Delete", new DialogInterface.OnClickListener() {
            @Override
            public final void onClick(DialogInterface dialogInterface, int i) {
                CurvesActivity.this.m38lambda$edit$24$comzeuspeakwidgetCurvesActivity(dialogInterface, i);
            }
        }).show();
    }

    void m40lambda$editPoint$27$comzeuspeakwidgetCurvesActivity(int i, EditText editText, EditText editText2, AlertDialog alertDialog, View view) throws NumberFormatException {
        try {
            HeatCurve heatCurveCopy = this.draft.copy();
            heatCurveCopy.time[i] = i == 0 ? 0.0f : Float.parseFloat(editText.getText().toString());
            float f = Float.parseFloat(editText2.getText().toString());
            float[] fArr = heatCurveCopy.temp;
            if (Store.fahrenheit(this)) {
                f = (f - 32.0f) / 1.8f;
            }
            fArr[i] = f;
            heatCurveCopy.validate();
            this.draft = heatCurveCopy;
            this.chart.curve = this.draft;
            this.dirty = true;
            drawRows();
            this.chart.invalidate();
            alertDialog.dismiss();
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    void m41lambda$editPoint$28$comzeuspeakwidgetCurvesActivity(int i, AlertDialog alertDialog, View view) {
        if (i > 0 && this.draft.time.length > 2) {
            int length = this.draft.time.length - 1;
            float[] fArr = new float[length];
            float[] fArr2 = new float[length];
            int i2 = 0;
            for (int i3 = 0; i3 < this.draft.time.length; i3++) {
                if (i3 != i) {
                    fArr[i2] = this.draft.time[i3];
                    fArr2[i2] = this.draft.temp[i3];
                    i2++;
                }
            }
            try {
                HeatCurve heatCurveCopy = this.draft.copy();
                heatCurveCopy.time = fArr;
                heatCurveCopy.temp = fArr2;
                heatCurveCopy.validateGeometry();
                this.draft = heatCurveCopy;
                this.chart.curve = this.draft;
                this.dirty = true;
                drawRows();
                this.chart.invalidate();
            } catch (Exception e) {
                toast(e.getMessage());
            }
        }
        alertDialog.dismiss();
    }

    void m42lambda$editPoint$29$comzeuspeakwidgetCurvesActivity(final AlertDialog alertDialog, final int i, final EditText editText, final EditText editText2, DialogInterface dialogInterface) {
        alertDialog.getButton(-1).setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) throws NumberFormatException {
                CurvesActivity.this.m40lambda$editPoint$27$comzeuspeakwidgetCurvesActivity(i, editText, editText2, alertDialog, view);
            }
        });
        alertDialog.getButton(-3).setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                CurvesActivity.this.m41lambda$editPoint$28$comzeuspeakwidgetCurvesActivity(i, alertDialog, view);
            }
        });
    }

    void m43lambda$graph$35$comzeuspeakwidgetCurvesActivity(View view) {
        PeakService.request(this, "end", -1);
    }

    void m44lambda$graph$36$comzeuspeakwidgetCurvesActivity() {
        if (PeakService.snapshot(this).curveActive || Protocol.active(PeakService.snapshot(this).state)) {
            toast("End the session first");
            return;
        }
        PeakService.trace.clear();
        Store.prefs(this).edit().remove("last_session_trace").apply();
        this.chart.invalidate();
    }

    void m45lambda$graph$37$comzeuspeakwidgetCurvesActivity() {
        try {
            this.pendingExport = TraceStore.document(PeakService.trace);
            createFile("PuffcoPlus-session-graph.json");
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    void m46lambda$importBackup$63$comzeuspeakwidgetCurvesActivity(String str, String str2, DialogInterface dialogInterface, int i) {
        Store.prefs(this).edit().putString("profile_backup_" + str, str2).apply();
        device();
    }

    void m47lambda$importCurve$39$comzeuspeakwidgetCurvesActivity(HeatCurve heatCurve, DialogInterface dialogInterface, int i) {
        try {
            heatCurve.id = UUID.randomUUID().toString();
            CurveStore.save(this, heatCurve);
            this.draft = heatCurve;
            this.dirty = false;
            edit();
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    void m48lambda$library$10$comzeuspeakwidgetCurvesActivity() {
        startActivityForResult(new Intent(this, (Class<?>) QrScanActivity.class), 24);
    }

    void m49lambda$library$11$comzeuspeakwidgetCurvesActivity() {
        appearance(true);
    }

    void m50lambda$library$5$comzeuspeakwidgetCurvesActivity() {
        try {
            this.draft = CurveStore.parse(Store.prefs(this).getString("curve_document", ""));
            runView();
        } catch (Exception e) {
            toast("Use End in Control to abort");
        }
    }

    void m51lambda$library$6$comzeuspeakwidgetCurvesActivity() {
        this.draft = new HeatCurve();
        this.dirty = true;
        edit();
    }

    void m52lambda$library$7$comzeuspeakwidgetCurvesActivity(HeatCurve heatCurve, View view) {
        this.draft = heatCurve.copy();
        this.dirty = false;
        edit();
    }

    void m53lambda$library$8$comzeuspeakwidgetCurvesActivity() {
        openFile("application/json", 20);
    }

    void m54lambda$library$9$comzeuspeakwidgetCurvesActivity() {
        openFile("image/*", 21);
    }

    void m55lambda$onBackPressed$0$comzeuspeakwidgetCurvesActivity(DialogInterface dialogInterface, int i) {
        this.dirty = false;
        library();
    }

    void m56lambda$preview$30$comzeuspeakwidgetCurvesActivity() {
        this.previewStart = SystemClock.elapsedRealtime();
        this.previewing = true;
    }

    void m57lambda$preview$31$comzeuspeakwidgetCurvesActivity() {
        this.previewing = false;
    }

    void m58lambda$runView$33$comzeuspeakwidgetCurvesActivity(View view) {
        PeakService.request(this, "end", -1);
    }

    void m59lambda$runView$34$comzeuspeakwidgetCurvesActivity() {
        confirmCurve(true);
    }

    void m60lambda$screen$2$comzeuspeakwidgetCurvesActivity(View view) {
        onBackPressed();
    }

    void m61lambda$screen$3$comzeuspeakwidgetCurvesActivity(String str, View view) {
        if (this.dirty) {
            onBackPressed();
        } else if (str.equals("curves")) {
            library();
        } else {
            startActivity(new Intent(this, (Class<?>) MainActivity.class).putExtra("page", str).addFlags(67108864));
            finish();
        }
    }

    void m62lambda$share$38$comzeuspeakwidgetCurvesActivity(DialogInterface dialogInterface, int i) {
        if (i != 0) {
            if (i != 1) {
                startActivity(Intent.createChooser(new Intent("android.intent.action.SEND").setType("text/plain").putExtra("android.intent.extra.TEXT", this.pendingExport), "Share curve"));
                return;
            } else {
                this.exportType = "curve";
                createFile(this.draft.name + ".json");
                return;
            }
        }
        try {
            ImageView imageView = new ImageView(this);
            imageView.setImageBitmap(CurveQr.image(this.pendingExport));
            new AlertDialog.Builder(this).setTitle(this.draft.name).setView(imageView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    void m63lambda$styleCards$45$comzeuspeakwidgetCurvesActivity(int i, int i2, View view) {
        Store.prefs(this).edit().putInt("curve_style", i).apply();
        styleCards(i2);
    }

    void m64lambda$targetEditor$59$comzeuspeakwidgetCurvesActivity(int i, boolean[] zArr, EditText editText, boolean z, View view) {
        try {
            if (!Double.isFinite(this.targetDraft)) {
                throw new IllegalArgumentException();
            }
            this.targetDraft += (i * 25.0d) / 9.0d;
            zArr[0] = true;
            editText.setText(String.format(Locale.US, "%.3f", Double.valueOf(z ? (this.targetDraft * 1.8d) + 32.0d : this.targetDraft)));
            zArr[0] = false;
        } catch (Exception e) {
            toast("Enter a target");
        }
    }

    void m65lambda$targetEditor$61$comzeuspeakwidgetCurvesActivity(Store.Snapshot snapshot, float f, DialogInterface dialogInterface, int i) {
        startForegroundService(new Intent(this, (Class<?>) PeakService.class).setAction("target_set").putExtra("slot", snapshot.selected).putExtra("target", f));
    }

    void m66lambda$targetEditor$62$comzeuspeakwidgetCurvesActivity(boolean z) {
        try {
            final float f = (float) this.targetDraft;
            if (f < 204.5f || f > 310.0f || !Float.isFinite(f)) {
                throw new IllegalArgumentException("Target out of range");
            }
            final Store.Snapshot snapshot = PeakService.snapshot(this);
            new AlertDialog.Builder(this).setTitle(Protocol.idle(snapshot.state) ? "Save selected profile target?" : "Apply live target?").setMessage(Store.formatTemp(f, z) + ". No heating is started by this action.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Apply", new DialogInterface.OnClickListener() {
                @Override
                public final void onClick(DialogInterface dialogInterface, int i) {
                    CurvesActivity.this.m65lambda$targetEditor$61$comzeuspeakwidgetCurvesActivity(snapshot, f, dialogInterface, i);
                }
            }).show();
        } catch (Exception e) {
            toast(e.getMessage());
        }
    }

    void m67lambda$themeCards$44$comzeuspeakwidgetCurvesActivity(int i, View view) {
        Store.prefs(this).edit().putString("theme_preset", ThemeLibrary.NAMES[i]).apply();
        PeakWidget.updateAll(this);
        recreate();
    }

    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null)return;try{
if(request==24){importCurve(data.getStringExtra("curve"));return;}
if(request==22){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){out.write(pendingExport.getBytes(StandardCharsets.UTF_8));}toast("File saved");return;}
if(request==21){importCurve(CurveQr.readImage(this,data.getData()));return;}
try(InputStream in=getContentResolver().openInputStream(data.getData())){ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] buffer=new byte[1024];int n;int limit=request==25?16384:8192;while((n=in.read(buffer))!=-1){if(bytes.size()+n>limit)throw new IllegalArgumentException("File is too large");bytes.write(buffer,0,n);}String value=new String(bytes.toByteArray(),StandardCharsets.UTF_8);if(request==25)importBackup(value);else importCurve(value);}
}catch(Exception e){toast(e.getMessage());}}

    @Override
    public void onBackPressed() {
        if (this.page.equals("preview")) {
            edit();
            return;
        }
        if (this.dirty) {
            new AlertDialog.Builder(this).setTitle("Discard unsaved changes?").setNegativeButton("Keep editing", (DialogInterface.OnClickListener) null).setPositiveButton("Discard", new DialogInterface.OnClickListener() {
                @Override
                public final void onClick(DialogInterface dialogInterface, int i) {
                    CurvesActivity.this.m55lambda$onBackPressed$0$comzeuspeakwidgetCurvesActivity(dialogInterface, i);
                }
            }).show();
        } else if (this.page.equals("library")) {
            super.onBackPressed();
        } else {
            library();
        }
    }

    @Override
    public void onCreate(Bundle bundle) {
        setTheme(Ui.light(this) ? R.style.AppThemeLight : R.style.AppTheme);
        super.onCreate(bundle);
        TraceStore.restore(this, PeakService.trace);
        String stringExtra = bundle == null ? getIntent().getStringExtra("page") : bundle.getString("page", "library");
        if (bundle != null) {
            this.pendingExport = bundle.getString("export", "");
            this.exportType = bundle.getString("export_type", "curve");
            this.targetDraft = bundle.getDouble("target_draft", Double.NaN);
            if (bundle.containsKey("draft_times")) {
                HeatCurve heatCurve = new HeatCurve();
                heatCurve.id = bundle.getString("draft_id", heatCurve.id);
                heatCurve.name = bundle.getString("draft_name", "");
                heatCurve.notes = bundle.getString("draft_notes", "");
                heatCurve.mode = bundle.getString("draft_mode", "Linear");
                heatCurve.time = bundle.getFloatArray("draft_times");
                heatCurve.temp = bundle.getFloatArray("draft_values");
                try {
                    heatCurve.validateGeometry();
                    this.draft = heatCurve;
                    this.dirty = bundle.getBoolean("dirty");
                } catch (Exception e) {
                }
            }
        }
        if ("edit".equals(stringExtra) && this.draft != null) {
            edit();
            return;
        }
        boolean z = false;
        if ("preview".equals(stringExtra) && this.draft != null) {
            preview();
            this.previewing = false;
            return;
        }
        if ("run".equals(stringExtra) && this.draft != null) {
            runView();
            return;
        }
        if ("target".equals(stringExtra)) {
            targetEditor();
            return;
        }
        if ("graph".equals(stringExtra)) {
            graph();
            return;
        }
        if ("device".equals(stringExtra)) {
            device();
            return;
        }
        if (!"appearance".equals(stringExtra)) {
            library();
            return;
        }
        if (bundle != null && bundle.getBoolean("styles")) {
            z = true;
        }
        appearance(z);
    }

    @Override
    public void onPause() {
        this.resumed = false;
        this.previewing = false;
        this.handler.removeCallbacks(this.ticker);
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        this.resumed = true;
        this.handler.removeCallbacks(this.ticker);
        this.ticker.run();
    }

    @Override
    public void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        bundle.putString("page", this.page);
        bundle.putBoolean("styles", this.stylePage);
        bundle.putString("export", this.pendingExport);
        bundle.putString("export_type", this.exportType);
        bundle.putDouble("target_draft", this.targetDraft);
        if (this.draft != null) {
            bundle.putString("draft_id", this.draft.id);
            bundle.putString("draft_name", this.draft.name);
            bundle.putString("draft_notes", this.draft.notes);
            bundle.putString("draft_mode", this.draft.mode);
            bundle.putFloatArray("draft_times", this.draft.time);
            bundle.putFloatArray("draft_values", this.draft.temp);
            bundle.putBoolean("dirty", this.dirty);
        }
    }
}
