package com.zeus.peakwidget;

import android.app.Activity;
import android.view.View;
import android.widget.*;

/** App animation controls live in the normal Themes gallery. */
final class AppMotionUi {
    static void add(Activity a,LinearLayout root,int columns,Runnable changed){
        ThemeSpec.Palette colors=Ui.colors(a);
        Ui.add(root,Ui.text(a,"Animated app themes",17,colors.ink),18);
        Switch enabled=Ui.switchControl(a);enabled.setText("App animations");enabled.setTextColor(colors.ink);enabled.setMinHeight(Ui.dp(a,48));enabled.setChecked(Store.prefs(a).getBoolean("motion_enabled",false));Ui.add(root,enabled,6);
        enabled.setOnCheckedChangeListener((v,on)->{android.content.SharedPreferences.Editor edit=Store.prefs(a).edit().putBoolean("motion_enabled",on);int preset=Store.prefs(a).getInt("motion_preset",-1);if(on)edit.putString("button_theme_source","motion");if(on&&(preset<0||preset>=MotionSpec.NAMES.length))edit.putInt("motion_preset",0);edit.apply();AppVisuals.refresh();PeakWidget.updateAll(a);changed.run();});
        choice(a,root,"Motion amount","motion_amount",new String[]{"Subtle","Balanced","Vivid"},0);
        choice(a,root,"Speed","motion_speed",new String[]{"Slow","Normal","Fast"},1);
        Button off=Ui.button(a,"Static / Off",false);off.setSelected(!Store.prefs(a).getBoolean("motion_enabled",false));Ui.add(root,off,10);
        off.setOnClickListener(v->{Store.prefs(a).edit().putBoolean("motion_enabled",false).apply();AppVisuals.refresh();PeakWidget.updateAll(a);changed.run();});
        LinearLayout row=null;
        for(int i=0;i<MotionSpec.NAMES.length;i++){
            final int index=i;
            if(i%columns==0){row=new GalleryRow(a);Ui.add(root,row,10);}
            LinearLayout card=Ui.column(a);card.setTag(GalleryRow.CARD);card.setPadding(Ui.dp(a,8),Ui.dp(a,8),Ui.dp(a,8),Ui.dp(a,8));card.setBackground(Ui.shape(a,colors.well,12,colors.line));
            card.addView(new VisualSettingsActivity.MotionPreview(a,index,false),new LinearLayout.LayoutParams(-1,Ui.dp(a,90)));
            Button use=Ui.button(a,(Store.prefs(a).getBoolean("motion_enabled",false)&&Store.prefs(a).getInt("motion_preset",-1)==index?"✓ ":"")+MotionSpec.NAMES[index],false);use.setTextSize(13);GalleryRow.slot(use,GalleryRow.TITLE);card.addView(use);use.setOnClickListener(v->{Store.prefs(a).edit().putInt("motion_preset",index).putString("button_theme_source","motion").putBoolean("motion_enabled",true).apply();AppVisuals.refresh();PeakWidget.updateAll(a);changed.run();});
            Ui.add(card,GalleryRow.slot(Ui.text(a,"Continuous motion",12,colors.secondary),GalleryRow.DETAIL),4);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(Ui.dp(a,3),0,Ui.dp(a,3),0);row.addView(card,lp);
        }
        if(row!=null)while(row.getChildCount()<columns)row.addView(new View(a),new LinearLayout.LayoutParams(0,1,1));
        Ui.add(root,Ui.text(a,AppVisuals.reduced(a)?"Motion is paused by Reduced motion or Android animation settings. Your selected theme is shown as a still.":"Each theme has its own moving colours. Circle style, curve style and session smoke stay independent.",13,colors.secondary),10);
    }
    private static void choice(Activity a,LinearLayout root,String title,String key,String[] items,int fallback){
        Ui.add(root,Ui.text(a,title,14,Ui.colors(a).ink),10);Spinner spinner=Ui.spinner(a,title,items);spinner.setSelection(Math.max(0,Math.min(items.length-1,Store.prefs(a).getInt(key,fallback))));Ui.add(root,spinner,4);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View view,int index,long id){if(Store.prefs(a).getInt(key,fallback)!=index){Store.prefs(a).edit().putInt(key,index).apply();AppVisuals.refresh();}}public void onNothingSelected(AdapterView<?> parent){}});
    }
    private AppMotionUi(){}
}
