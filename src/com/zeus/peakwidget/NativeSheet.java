package com.zeus.peakwidget;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Objects;

final class NativeSheet extends Dialog {
    final LinearLayout actions;
    final LinearLayout body;
    final LinearLayout header;
    final Activity owner;
    int preferredHeight;
    final ScrollView scroll;
    final TextView title;

    NativeSheet(Activity activity, String str) {
        super(activity);
        this.preferredHeight = 590;
        this.owner = activity;
        requestWindowFeature(1);
        ThemeSpec.Palette paletteColors = Ui.colors(activity);
        LinearLayout linearLayoutColumn = Ui.column(activity);
        linearLayoutColumn.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(16.0f));
        linearLayoutColumn.setBackground(Ui.shape(activity, paletteColors.surface, 22, paletteColors.line));
        this.header = Ui.row(activity);
        this.title = Ui.text(activity, str, 22, paletteColors.ink);
        this.title.setTypeface(Typeface.create("sans-serif-medium", 0));
        this.header.addView(this.title, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = Ui.button(activity, "×", false);
        button.setTextSize(28.0f);
        button.setPadding(0, 0, 0, 0);
        button.setBackgroundColor(0);
        button.setContentDescription("Close dialog");
        this.header.addView(button, new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f)));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                NativeSheet.this.closeSheet(view);
            }
        });
        linearLayoutColumn.addView(this.header);
        this.scroll = new ScrollView(activity);
        this.scroll.setFillViewport(false);
        this.body = Ui.column(activity);
        this.scroll.addView(this.body);
        linearLayoutColumn.addView(this.scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.actions = Ui.row(activity);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(18.0f);
        linearLayoutColumn.addView(this.actions, layoutParams);
        setContentView(linearLayoutColumn, new ViewGroup.LayoutParams(-1, -1));
        setCanceledOnTouchOutside(true);
        setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public final void onShow(DialogInterface dialogInterface) {
                NativeSheet.this.sheetShown(dialogInterface);
            }
        });
        setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public final void onDismiss(DialogInterface dialogInterface) {
                NativeSheet.this.sheetDismissed(dialogInterface);
            }
        });
    }

     void closeSheet(View view) {
        cancel();
    }

     void sheetShown(DialogInterface dialogInterface) {
        AppVisuals.modal(this.owner, true);
        resize();
    }

     void sheetDismissed(DialogInterface dialogInterface) {
        AppVisuals.modal(this.owner, false);
    }

    int dp(float f) {
        return Ui.dp(this.owner, f);
    }

    void resize() {
        Window window = getWindow();
        if (window == null) {
            return;
        }
        window.setBackgroundDrawable(new ColorDrawable(0));
        window.addFlags(2);
        WindowManager.LayoutParams attributes = window.getAttributes();
        attributes.dimAmount = 0.55f;
        window.setAttributes(attributes);
        window.setLayout(Math.min(this.owner.getResources().getDisplayMetrics().widthPixels - dp(24.0f), dp(440.0f)), Math.min(this.owner.getResources().getDisplayMetrics().heightPixels - dp(96.0f), dp(this.preferredHeight)));
        window.setSoftInputMode(16);
    }

    static  void runSecondary(Runnable runnable, View view) {
        runnable.run();
    }

    static  void runPrimary(Runnable runnable, View view) {
        runnable.run();
    }

    void buttons(String str, final Runnable runnable, String str2, final Runnable runnable2) {
        this.actions.removeAllViews();
        Button button = Ui.button(this.owner, str, false);
        Button button2 = Ui.button(this.owner, str2, true);
        button.setTextSize(16.0f);
        button2.setTextSize(16.0f);
        button.setMinHeight(dp(52));
        button2.setMinHeight(dp(52));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMarginEnd(dp(10.0f));
        this.actions.addView(button, layoutParams);
        this.actions.addView(button2, new LinearLayout.LayoutParams(0, -2, 1.2f));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                NativeSheet.runSecondary(runnable, view);
            }
        });
        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                NativeSheet.runPrimary(runnable2, view);
            }
        });
    }

    static void confirm(Activity activity, String str, String str2, String str3, final Runnable runnable) {
        final NativeSheet nativeSheet = new NativeSheet(activity, str);
        nativeSheet.preferredHeight = 300;
        Ui.add(nativeSheet.body, Ui.text(activity, str2, 15, Ui.colors(activity).secondary), 8);
        Objects.requireNonNull(nativeSheet);
        nativeSheet.buttons("Cancel", nativeSheet::dismiss, str3, new Runnable() {
            @Override
            public final void run() {
                NativeSheet.confirmAction(nativeSheet, runnable);
            }
        });
        nativeSheet.show();
    }

    static  void confirmAction(NativeSheet nativeSheet, Runnable runnable) {
        nativeSheet.dismiss();
        runnable.run();
    }
}
