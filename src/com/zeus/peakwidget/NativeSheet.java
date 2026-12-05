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

    NativeSheet(Activity activity,String str){this(activity,str,true);}
    NativeSheet(Activity activity, String str,boolean closeIcon) {
        super(activity);
        this.preferredHeight = 590;
        this.owner = activity;setOwnerActivity(activity);
        requestWindowFeature(1);
        ThemeSpec.Palette paletteColors = Ui.colors(activity);
        LinearLayout linearLayoutColumn = new AppVisuals.Column(activity){@Override protected void onMeasure(int width,int height){android.graphics.Rect visible=new android.graphics.Rect();activity.getWindow().getDecorView().getWindowVisibleDisplayFrame(visible);int max=Math.min(dp(preferredHeight),visible.height()>0?visible.height()-dp(28):getResources().getDisplayMetrics().heightPixels-dp(96));super.onMeasure(width,View.MeasureSpec.makeMeasureSpec(Math.max(dp(120),max),View.MeasureSpec.AT_MOST));}};linearLayoutColumn.setOrientation(LinearLayout.VERTICAL);
        linearLayoutColumn.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(16.0f));
        linearLayoutColumn.setBackground(Ui.shape(activity, paletteColors.surface, 22, paletteColors.line));
        this.header = Ui.row(activity);
        this.title = Ui.text(activity, str, 22, paletteColors.ink);
        this.title.setTypeface(Typeface.create("sans-serif-medium", 0));
        this.header.addView(this.title, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = Ui.button(activity, "", false);
        button.setTextSize(28.0f);
        button.setPadding(0, 0, 0, 0);
        button.setBackgroundColor(0);
        button.setContentDescription("Close dialog");
        ActionGlyph close=new ActionGlyph(3,paletteColors.ink);close.setBounds(0,0,dp(20),dp(20));button.setCompoundDrawables(null,close,null,null);
        this.header.addView(button, new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f)));button.setVisibility(closeIcon?View.VISIBLE:View.GONE);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                NativeSheet.this.closeSheet(view);
            }
        });
        linearLayoutColumn.addView(this.header);
        this.scroll = Ui.scroll(activity);
        this.scroll.setFillViewport(false);
        this.body = Ui.column(activity);
        this.scroll.addView(this.body);
        linearLayoutColumn.addView(this.scroll, new LinearLayout.LayoutParams(-1, -2, 1.0f));
        this.actions = Ui.row(activity);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(18.0f);
        linearLayoutColumn.addView(this.actions, layoutParams);
        setContentView(linearLayoutColumn, new ViewGroup.LayoutParams(-1, -2));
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
        SessionScene.modal(owner,getWindow(),true);
        resize();
    }

     void sheetDismissed(DialogInterface dialogInterface) {
        SessionScene.modal(owner,getWindow(),false);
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
        window.setLayout(Math.min(this.owner.getResources().getDisplayMetrics().widthPixels - dp(24.0f), dp(440.0f)), ViewGroup.LayoutParams.WRAP_CONTENT);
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
        boolean stacked=owner.getResources().getConfiguration().fontScale>1.2f;actions.setOrientation(stacked?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        Button button = Ui.button(this.owner, str, false);
        Button button2 = Ui.button(this.owner, str2, true);
        button.setTextSize(16.0f);
        button2.setTextSize(16.0f);
        button.setMinHeight(dp(52));
        button2.setMinHeight(dp(52));
        LinearLayout.LayoutParams layoutParams = stacked?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1);
        if(stacked)layoutParams.bottomMargin=dp(8);else layoutParams.setMarginEnd(dp(10.0f));
        this.actions.addView(button, layoutParams);
        this.actions.addView(button2, stacked?new LinearLayout.LayoutParams(-1,-2):new LinearLayout.LayoutParams(0,-2,1.2f));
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
        new AppDialog.Builder(activity).setTitle(str).setMessage(str2).setNegativeButton("Cancel",null).setPositiveButton(str3,(dialog,which)->runnable.run()).show();
    }

    static  void confirmAction(NativeSheet nativeSheet, Runnable runnable) {
        nativeSheet.dismiss();
        runnable.run();
    }
}
