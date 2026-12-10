package com.zeus.peakwidget;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.Switch;
import java.util.Objects;

public final class VisualSettingsActivity extends Activity {
    LinearLayout body;
    String page;

    @Override
    protected void onCreate(Bundle bundle) {
        setTheme(Ui.light(this) ? R.style.AppThemeLight : R.style.AppTheme);
        super.onCreate(bundle);
        this.page = getIntent().getStringExtra("visual_page");
        if("motion".equals(page)){setContentView(AppearanceGallery.motionPage(this,this::finish));return;}
        build();
    }

    void save(String str, int i) {
        if (Store.prefs(this).contains(str) && Store.prefs(this).getInt(str, i) == i) {
            return;
        }
        Store.prefs(this).edit().putInt(str, i).apply();
        AppVisuals.refresh();
        PeakWidget.updateAll(this);
    }

     void toggleChanged(String str, CompoundButton compoundButton, boolean z) {
        Store.prefs(this).edit().putBoolean(str, z).apply();
        AppVisuals.refresh();
        PeakWidget.updateAll(this);
    }

    void toggle(String str, final String str2, boolean z) {
        Switch r0 = Ui.switchControl(this);
        r0.setText(str);
        r0.setTextSize(15.0f);
        r0.setTextColor(Ui.colors(this).ink);
        r0.setPadding(0, Ui.dp(this, 10.0f), 0, Ui.dp(this, 10.0f));
        r0.setMinHeight(Ui.dp(this, 48.0f));
        r0.setChecked(Store.prefs(this).getBoolean(str2, z));
        Ui.add(this.body, r0, 8);
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z2) {
                VisualSettingsActivity.this.toggleChanged(str2, compoundButton, z2);
            }
        });
    }

    void choices(String str, final String str2, String[] strArr, int i) {
        Ui.add(this.body, Ui.text(this, str, 15, Ui.colors(this).ink), 14);
        Spinner spinner = Ui.spinner(this,str,strArr);
        spinner.setSelection(Store.prefs(this).getInt(str2, i));
        Ui.add(this.body, spinner, 4);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i2, long j) {
                VisualSettingsActivity.this.save(str2, i2);
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {
            }
        });
    }

    static  WindowInsets applyInsets(View view, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
        return windowInsets;
    }

    void build() {
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.colors(this).bg);
        linearLayoutColumn.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                return VisualSettingsActivity.applyInsets(view, windowInsets);
            }
        });
        ScrollView scrollView = Ui.scroll(this);
        this.body = Ui.column(this);
        this.body.setPadding(Ui.dp(this, 20.0f), Ui.dp(this, 12.0f), Ui.dp(this, 20.0f), Ui.dp(this, 24.0f));
        scrollView.addView(this.body);
        linearLayoutColumn.addView(scrollView);
        LinearLayout linearLayoutRow = Ui.row(this);
        Button button = Ui.button(this, "‹", false);
        button.setContentDescription("Back");
        linearLayoutRow.addView(button, new LinearLayout.LayoutParams(Ui.dp(this, 48.0f), Ui.dp(this, 48.0f)));
        linearLayoutRow.addView(Ui.text(this, "motion".equals(this.page) ? "App motion themes" : "Session effects", 20, Ui.colors(this).ink));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                VisualSettingsActivity.this.goBack(view);
            }
        });
        Ui.add(this.body, linearLayoutRow, 0);
        setContentView(linearLayoutColumn);
        if ("motion".equals(this.page)) {
            toggle("App animations", "motion_enabled", false);
            choices("Motion amount", "motion_amount", new String[]{"Subtle", "Balanced", "Vivid"}, 0);
            choices("Speed", "motion_speed", new String[]{"Slow", "Normal", "Fast"}, 1);
            Button button2 = Ui.button(this, "Static / Off", false);
            Ui.add(this.body, button2, 14);
            button2.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    VisualSettingsActivity.this.disableMotion(view);
                }
            });
            for (int index = 0; index < MotionSpec.NAMES.length; index++) {
                final int i = index;
                LinearLayout linearLayoutColumn2 = Ui.column(this);
                linearLayoutColumn2.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
                linearLayoutColumn2.setBackground(Ui.shape(this, Ui.colors(this).well, 14, Ui.colors(this).line));
                linearLayoutColumn2.addView(new MotionPreview(this, i, false), new LinearLayout.LayoutParams(-1, Ui.dp(this, 100.0f)));
                Button button3 = Ui.button(this, (Store.prefs(this).getInt("motion_preset", -1) == i ? "✓ " : "") + MotionSpec.NAMES[i], false);
                linearLayoutColumn2.addView(button3);
                button3.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public final void onClick(View view) {
                        VisualSettingsActivity.this.selectMotion(i, view);
                    }
                });
                Ui.add(linearLayoutColumn2, Ui.text(this, MotionSpec.SECONDS[i] + " second loop · palette colours", 12, Ui.colors(this).secondary), 4);
                Ui.add(this.body, linearLayoutColumn2, 12);
            }
            return;
        }
        toggle("Session smoke", "smoke_enabled", false);
        toggle("Show in app", "smoke_app", true);
        toggle("Show in widgets", "smoke_widgets", true);
        choices("Intensity", "smoke_intensity", new String[]{"Subtle", "Balanced", "Dense"}, 0);
        choices("Colour", "smoke_colour", new String[]{"Neutral smoke", "Match app palette"}, 0);
        Ui.add(this.body, Ui.text(this, "Smoke fills the app after the device reaches temperature. Widgets show intermittent mist inside their bounds on existing session refreshes. Reduced motion uses static mist. Preview is local and works disconnected.", 14, Ui.colors(this).secondary), 18);
        Button button4 = Ui.button(this, "Preview full-screen", false);
        Ui.add(this.body, button4, 16);
        button4.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                VisualSettingsActivity.this.previewSmoke(view);
            }
        });
    }

     void goBack(View view) {
        finish();
    }

     void disableMotion(View view) {
        save("motion_preset", -1);
        Store.prefs(this).edit().putBoolean("motion_enabled", false).apply();
        build();
    }

     void selectMotion(int i, View view) {
        save("motion_preset", i);
        Store.prefs(this).edit().putBoolean("motion_enabled", true).apply();
        build();
    }

     void previewSmoke(View view) {
        SessionScene.preview(this);
    }


    @Override public void onBackPressed(){ if(SessionScene.previewing()){SessionScene.stopPreview();return;} super.onBackPressed(); }

    static final class MotionPreview extends View {
        long frameOverride;
        long renderedFrames;
        volatile long animationCallbacks;
        final MotionPainter painter;
        VividMotionPainter vivid;
        final int preset;
        final boolean smoke;
        final Paint text;
        final Rect visible=new Rect();
        final android.view.ViewTreeObserver.OnScrollChangedListener viewportChanged=()->{if(isShown()&&getGlobalVisibleRect(visible))invalidate();};
        final MotionFrameLoop frames=new MotionFrameLoop(this::animating,()->{animationCallbacks++;invalidate();},this::framePeriod);
        private long framePeriod(){return smoke||vivid==null?FrameCadence.SIXTY_HZ:vivid.framePeriodNanos();}
        private boolean animating(){return frameOverride<0&&!AppVisuals.reduced(getContext())&&Boolean.TRUE.equals(AppVisuals.resumed.get(AppVisuals.activity(getContext())))&&isShown()&&hasWindowFocus()&&getGlobalVisibleRect(visible)&&getWindowVisibility()==VISIBLE&&((PowerManager)getContext().getSystemService(PowerManager.class)).isInteractive();}
        private void stop(){frames.stop();if(vivid!=null)vivid.suspend();}

        MotionPreview(Context context, int i, boolean z) {
            super(context);
            this.painter = new MotionPainter();
            this.text = new Paint(3);
            this.frameOverride = -1L;
            this.preset = i;
            this.smoke = z;
            setContentDescription(z ? "Local smoke preview" : MotionSpec.NAMES[i] + " native animation preview");
        }

        @Override
        protected void onDraw(Canvas canvas) {
            renderedFrames++;
            int iAccent;
            super.onDraw(canvas);
            ThemeSpec.Palette paletteColors = Ui.colors(getContext());
            canvas.drawColor(paletteColors.bg);
            int iIndex = ThemeLibrary.index(getContext());
            this.painter.palette(ThemeLibrary.accent(getContext()), iIndex < 0 ? paletteColors.secondary : ThemeLibrary.ALT[iIndex], iIndex < 0 ? paletteColors.ink : ThemeLibrary.HOT[iIndex]);
            long jUptimeMillis = this.frameOverride >= 0 ? this.frameOverride : SystemClock.uptimeMillis();
            boolean zReduced = AppVisuals.reduced(getContext());
            if (this.smoke) {
                if (Store.prefs(getContext()).getInt("smoke_colour", 0) == 1) {
                    iAccent = ThemeLibrary.accent(getContext());
                } else {
                    iAccent = Ui.light(getContext()) ? -13290187 : -1118482;
                }
                this.painter.smoke(canvas, 0.0f, 0.0f, getWidth(), getHeight(), zReduced ? 0.3f : (jUptimeMillis % 10000) / 10000.0f, SessionSmoke.strength(getContext()), iAccent);
            } else {
                if(vivid==null){vivid=new VividMotionPainter(true);vivid.setInvalidator(this::invalidate);}
                if(isShown()&&hasWindowFocus()&&getGlobalVisibleRect(visible)&&getWindowVisibility()==VISIBLE&&Boolean.TRUE.equals(AppVisuals.resumed.get(AppVisuals.activity(getContext()))))vivid.resume();else vivid.suspend();
                double time=zReduced?4:frameOverride>=0?4+frameOverride/1000d:AppVisuals.seconds(getContext());float amount=MotionSpec.amount(Store.prefs(getContext()).getInt("motion_amount",0));if(frameOverride<0)vivid.drawLive(canvas,getWidth(),getHeight(),preset,time,amount,Ui.light(getContext()),AppVisuals.visiblePreviews());else vivid.draw(canvas,getWidth(),getHeight(),preset,time,amount,Ui.light(getContext()));
            }
            this.text.setColor(paletteColors.ink);
            this.text.setTextAlign(Paint.Align.CENTER);
            this.text.setTextSize(Ui.dp(getContext(), 15.0f));
            canvas.drawText(this.smoke ? "Local preview" : MotionSpec.NAMES[this.preset], getWidth() / 2.0f, getHeight() / 2.0f, this.text);
            if(animating())frames.request();else frames.stop();
        }

        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();AppVisuals.previews.add(this);getViewTreeObserver().addOnScrollChangedListener(viewportChanged);invalidate();}
        @Override protected void onDetachedFromWindow(){stop();AppVisuals.previews.remove(this);if(getViewTreeObserver().isAlive())getViewTreeObserver().removeOnScrollChangedListener(viewportChanged);super.onDetachedFromWindow();}
        @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)invalidate();else stop();}
        @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);if(visibility==VISIBLE)invalidate();else stop();}

        @Override
        public void onWindowFocusChanged(boolean z) {
            super.onWindowFocusChanged(z);
            if(z)invalidate();else stop();
        }
    }
}
