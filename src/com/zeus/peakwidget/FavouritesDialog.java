package com.zeus.peakwidget;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.Objects;

final class FavouritesDialog {
    final Activity activity;
    final FavouriteDraft draft;
    final Runnable saved;
    final NativeSheet sheet;
    final Store.Snapshot snapshot;

    FavouritesDialog(Activity activity, Bundle bundle, Runnable runnable) {
        this.activity = activity;
        this.saved = runnable;
        this.snapshot = PeakService.snapshot(activity);
        ArrayList<String> arrayList = new ArrayList<>();
        if (bundle != null) {
            arrayList = bundle.getStringArrayList("keys");
        } else {
            Iterator<FavouriteItems.Item> it = FavouriteItems.list(activity).iterator();
            while (it.hasNext()) {
                arrayList.add(it.next().key());
            }
        }
        this.draft = new FavouriteDraft(arrayList == null ? Collections.emptyList() : arrayList);
        if (bundle != null) {
            this.draft.tab = bundle.getString("tab", "Profiles");
            this.draft.adding = bundle.getString("adding", "");
            this.draft.replacement = bundle.getInt("replacement", -1);
        }
        this.sheet = new NativeSheet(activity, "Edit favourites");
        render();
    }

    void show() {
        this.sheet.show();
    }

    Bundle state() {
        Bundle bundle = new Bundle();
        bundle.putStringArrayList("keys", new ArrayList<>(this.draft.keys));
        bundle.putString("tab", this.draft.tab);
        bundle.putString("adding", this.draft.adding);
        bundle.putInt("replacement", this.draft.replacement);
        return bundle;
    }

    int dp(float f) {
        return Ui.dp(this.activity, f);
    }

    String name(String str) {
        if (str.startsWith("profile:")) {
            return this.snapshot.profiles[Integer.parseInt(str.substring(8))].name;
        }
        CurveProgram curveProgramFind = FavouriteItems.find(this.activity, str.substring(6));
        return curveProgramFind == null ? "Deleted curve" : curveProgramFind.name;
    }

    CurveProgram curve(String str) {
        if (str.startsWith("curve:")) {
            return FavouriteItems.find(this.activity, str.substring(6));
        }
        return null;
    }

    void render() {
        this.sheet.body.removeAllViews();
        boolean z = !this.draft.adding.isEmpty();
        this.sheet.title.setText(z ? "Replace a favourite" : "Edit favourites");
        ThemeSpec.Palette paletteColors = Ui.colors(this.activity);
        Ui.add(this.sheet.body, Ui.text(this.activity, z ? "All 3 slots are in use. Choose one to replace with " + name(this.draft.adding) + "." : "Choose up to 3 profiles or curves", 15, paletteColors.secondary), 4);
        if (z) {
            row(this.draft.adding, false, false, "Adding · " + name(this.draft.adding), null);
            for (int index = 0; index < this.draft.keys.size(); index++) {
                final int i = index;
                row(this.draft.keys.get(i), this.draft.replacement == i, true, null, new Runnable() {
                    @Override
                    public final void run() {
                        FavouritesDialog.this.selectReplacement(i);
                    }
                });
            }
            Ui.add(this.sheet.body, Ui.text(this.activity, "Only changes your app favourites.", 13, paletteColors.secondary), 16);
            this.sheet.buttons("Back", new Runnable() {
                @Override
                public final void run() {
                    FavouritesDialog.this.backToPicker();
                }
            }, "Replace slot", new Runnable() {
                @Override
                public final void run() {
                    FavouritesDialog.this.replaceDraftSlot();
                }
            });
            this.sheet.actions.getChildAt(1).setEnabled(this.draft.replacement >= 0);
            return;
        }
        TextView textViewText = Ui.text(this.activity, this.draft.keys.size() + " of 3", 13, paletteColors.ink);
        textViewText.setPadding(dp(10.0f), dp(3.0f), dp(10.0f), dp(3.0f));
        textViewText.setBackground(Ui.shape(this.activity, paletteColors.well, 12, paletteColors.line));
        LinearLayout linearLayoutRow = Ui.row(this.activity);
        linearLayoutRow.addView(textViewText);
        Ui.add(this.sheet.body, linearLayoutRow, 10);
        LinearLayout linearLayoutRow2 = Ui.row(this.activity);
        linearLayoutRow2.setBackground(Ui.shape(this.activity, paletteColors.well, 12, paletteColors.line));
        String[] strArr = {"Profiles", "Curves"};
        for (int i2 = 0; i2 < 2; i2++) {
            final String str = strArr[i2];
            Button button = Ui.button(this.activity, str, str.equals(this.draft.tab));
            button.setTextSize(15.0f);
            button.setPadding(dp(6.0f), 0, dp(6.0f), 0);
            linearLayoutRow2.addView(button, new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f));
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    FavouritesDialog.this.selectTab(str, view);
                }
            });
        }
        Ui.add(this.sheet.body, linearLayoutRow2, 14);
        if (this.draft.tab.equals("Profiles")) {
            for (int i3 = 0; i3 < 4; i3++) {
                final String str2 = "profile:" + i3;
                row(str2, this.draft.keys.contains(str2), true, null, new Runnable() {
                    @Override
                    public final void run() {
                        FavouritesDialog.this.toggleProfile(str2);
                    }
                });
            }
        } else {
            ArrayList<CurveProgram> arrayListLibrary = CurveProgramStore.library(this.activity);
            if (arrayListLibrary.isEmpty()) {
                Ui.add(this.sheet.body, Ui.text(this.activity, "No saved curves yet. Create one in Curves.", 15, paletteColors.secondary), 18);
            }
            Iterator<CurveProgram> it = arrayListLibrary.iterator();
            while (it.hasNext()) {
                final String str3 = "curve:" + it.next().id;
                row(str3, this.draft.keys.contains(str3), true, null, new Runnable() {
                    @Override
                    public final void run() {
                        FavouritesDialog.this.toggleCurve(str3);
                    }
                });
            }
            Ui.add(this.sheet.body, Ui.text(this.activity, "Curves run through the connected app.", 13, paletteColors.secondary), 16);
        }
        NativeSheet nativeSheet = this.sheet;
        NativeSheet nativeSheet2 = this.sheet;
        Objects.requireNonNull(nativeSheet2);
        nativeSheet.buttons("Cancel", nativeSheet2::dismiss, "Save favourites", new Runnable() {
            @Override
            public final void run() {
                FavouritesDialog.this.saveFavourites();
            }
        });
    }

     void selectReplacement(int i) {
        this.draft.replacement = i;
        render();
    }

     void backToPicker() {
        this.draft.adding = "";
        this.draft.replacement = -1;
        render();
    }

     void replaceDraftSlot() {
        if (this.draft.replacement >= 0) {
            this.draft.replace();
            render();
        }
    }

     void selectTab(String str, View view) {
        this.draft.tab = str;
        render();
    }

     void toggleProfile(String str) {
        this.draft.toggle(str);
        render();
    }

     void toggleCurve(String str) {
        this.draft.toggle(str);
        render();
    }

     void saveFavourites() {
        FavouriteItems.Item item;
        ArrayList arrayList = new ArrayList();
        for (String str : this.draft.keys) {
            if (str.startsWith("profile:")) {
                item = new FavouriteItems.Item(Integer.parseInt(str.substring(8)), "");
            } else if (curve(str) != null) {
                item = new FavouriteItems.Item(-1, str.substring(6));
            } else {
                continue;
            }
            arrayList.add(item);
        }
        FavouriteItems.save(this.activity, arrayList);
        this.sheet.dismiss();
        this.saved.run();
    }

    static  void runRowAction(Runnable runnable, View view) {
        runnable.run();
    }

    void row(String str, boolean z, boolean z2, String str2, final Runnable runnable) {
        String str3;
        ThemeSpec.Palette paletteColors = Ui.colors(this.activity);
        LinearLayout linearLayoutRow = Ui.row(this.activity);
        linearLayoutRow.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(10.0f));
        GradientDrawable gradientDrawableShape = Ui.shape(this.activity, paletteColors.well, 12, z ? paletteColors.ink : paletteColors.line);
        if (z) {
            gradientDrawableShape.setStroke(dp(2.0f), paletteColors.ink);
        }
        linearLayoutRow.setBackground(gradientDrawableShape);
        CurveProgram curveProgramCurve = curve(str);
        linearLayoutRow.addView(curveProgramCurve == null ? new ProfileIcon(this.activity) : spark(curveProgramCurve), new LinearLayout.LayoutParams(dp(38.0f), dp(38.0f)));
        LinearLayout linearLayoutColumn = Ui.column(this.activity);
        TextView textViewText = Ui.text(this.activity, str2 == null ? name(str) : str2, 16, paletteColors.ink);
        textViewText.setTypeface(Typeface.create("sans-serif-medium", 0));
        textViewText.setMaxLines(2);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutColumn.addView(textViewText);
        if (str2 == null) {
            if (curveProgramCurve != null) {
                str3 = (curveProgramCurve.builtin() ? "Template" : "Custom curve") + " · " + Math.round(curveProgramCurve.durationMs() / 1000.0f) + "s";
            } else if (str.startsWith("profile:")) {
                Store.Profile profile = this.snapshot.profiles[Integer.parseInt(str.substring(8))];
                if (profile.valid) {
                    str3 = Store.formatTemp(profile.temp, Store.fahrenheit(this.activity)) + " · " + profile.duration + "s" + (this.snapshot.connected ? "" : " · cached");
                } else {
                    str3 = "Not read yet";
                }
            } else {
                str3 = "Reference no longer available";
            }
            Ui.add(linearLayoutColumn, Ui.text(this.activity, str3, 13, paletteColors.secondary), 4);
        }
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(dp(10.0f), 0, dp(8.0f), 0);
        linearLayoutRow.addView(linearLayoutColumn, layoutParams);
        if (z2) {
            TextView textViewText2 = Ui.text(this.activity, z ? "✓" : "○", 26, paletteColors.ink);
            textViewText2.setGravity(17);
            linearLayoutRow.addView(textViewText2, new LinearLayout.LayoutParams(dp(28.0f), dp(36.0f)));
        }
        linearLayoutRow.setMinimumHeight(dp(64.0f));
        linearLayoutRow.setContentDescription((str2 == null ? name(str) : str2) + (z ? ", selected" : ""));
        linearLayoutRow.setClickable(runnable != null);
        linearLayoutRow.setFocusable(runnable != null);
        if (runnable != null) {
            linearLayoutRow.setOnClickListener(new View.OnClickListener() {
                @Override
                public final void onClick(View view) {
                    FavouritesDialog.runRowAction(runnable, view);
                }
            });
        }
        Ui.add(this.sheet.body, linearLayoutRow, 10);
    }

    static final class CurveIcon extends View {
        final CurveProgram curve;
        final Path line;
        final Paint pen;

        CurveIcon(Context context, CurveProgram curveProgram) {
            super(context);
            this.pen = new Paint(3);
            this.line = new Path();
            this.curve = curveProgram;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (this.curve.points.isEmpty()) {
                return;
            }
            double dMin = Double.POSITIVE_INFINITY;
            double dMax = Double.NEGATIVE_INFINITY;
            for (CurveProgram.Point point : this.curve.points) {
                dMin = Math.min(dMin, point.c);
                dMax = Math.max(dMax, point.c);
            }
            double dMax2 = Math.max(1.0d, dMax - dMin);
            float fDp = Ui.dp(getContext(), 4.0f);
            float f = 2.0f * fDp;
            float width = getWidth() - f;
            float height = getHeight() - f;
            long jMax = Math.max(1L, this.curve.durationMs());
            this.line.reset();
            float f2 = 0.0f;
            for (int i = 0; i < this.curve.points.size(); i++) {
                CurveProgram.Point point2 = this.curve.points.get(i);
                float f3 = ((point2.ms * width) / jMax) + fDp;
                float f4 = fDp + ((1.0f - ((float) ((point2.c - dMin) / dMax2))) * height);
                if (i == 0) {
                    this.line.moveTo(f3, f4);
                } else {
                    if (this.curve.interpolation.equals("Hold")) {
                        this.line.lineTo(f3, f2);
                    }
                    this.line.lineTo(f3, f4);
                }
                f2 = f4;
            }
            this.pen.setColor(ThemeLibrary.accent(getContext()));
            this.pen.setStyle(Paint.Style.STROKE);
            this.pen.setStrokeWidth(Ui.dp(getContext(), 1.8f));
            this.pen.setStrokeCap(Paint.Cap.ROUND);
            this.pen.setStrokeJoin(Paint.Join.ROUND);
            canvas.drawPath(this.line, this.pen);
        }
    }

    View spark(CurveProgram curveProgram) {
        CurveIcon curveIcon = new CurveIcon(this.activity, curveProgram);
        curveIcon.setImportantForAccessibility(2);
        return curveIcon;
    }

    static final class ProfileIcon extends View {
        final Paint p;
        final Path path;

        ProfileIcon(Context context) {
            super(context);
            this.p = new Paint(3);
            this.path = new Path();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            this.p.setColor(Ui.colors(getContext()).ink);
            this.p.setStyle(Paint.Style.STROKE);
            this.p.setStrokeWidth(Ui.dp(getContext(), 1.7f));
            this.p.setStrokeJoin(Paint.Join.ROUND);
            float width = getWidth() / 2.0f;
            float height = getHeight() / 2.0f;
            float width2 = getWidth() * 0.35f;
            for (int i = 0; i < 3; i++) {
                float f = ((i - 1) * width2 * 0.45f) + height;
                this.path.reset();
                this.path.moveTo(width - width2, f);
                float f2 = 0.5f * width2;
                this.path.lineTo(width, f - f2);
                this.path.lineTo(width + width2, f);
                this.path.lineTo(width, f + f2);
                this.path.close();
                canvas.drawPath(this.path, this.p);
            }
        }
    }
}
