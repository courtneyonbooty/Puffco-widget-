package com.zeus.peakwidget;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** Themed, accessible icon previews using the same adaptive resources as the launcher. */
public final class AppIconPickerActivity extends Activity {
    private Button defaultButton;
    private final List<View> cards = new ArrayList<>();
    private final List<RadioButton> checks = new ArrayList<>();

    @Override protected void onCreate(Bundle state) {
        setTheme(Ui.light(this) ? R.style.AppThemeLight : R.style.AppTheme);
        super.onCreate(state);
        ThemeSpec.Palette palette = Ui.colors(this);
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(palette.bg);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        LinearLayout header = Ui.row(this);
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 4));
        Button back = Ui.button(this, "‹", false);
        back.setContentDescription("Back to Settings");
        back.setOnClickListener(view -> finish());
        header.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        TextView heading = Ui.text(this, "App icon", 22, palette.ink);
        heading.setAccessibilityHeading(true);
        LinearLayout.LayoutParams headingLayout = new LinearLayout.LayoutParams(0, -2, 1);
        headingLayout.setMarginStart(Ui.dp(this, 12));
        header.addView(heading, headingLayout);
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scroll = Ui.scroll(this);
        LinearLayout body = Ui.column(this);
        body.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 24));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        Ui.add(body, Ui.text(this, "Choose the icon shown on your home screen.", 14, palette.secondary), 0);

        defaultButton=Ui.button(this,"Use default · Geometric P",false);
        Ui.add(body,defaultButton,12);
        defaultButton.setOnClickListener(v->{if(AppIcons.select(this,AppIcons.DEFAULT))refreshSelection();else Toast.makeText(this,"Could not restore the default icon. Try again.",Toast.LENGTH_SHORT).show();});

        int width = getResources().getConfiguration().screenWidthDp;
        float fontScale = getResources().getConfiguration().fontScale;
        int columns = fontScale > 1.3f ? 1 : Math.max(1, Math.min(3, (width - 40) / 156));
        AppIcons.Icon[] icons = AppIcons.Icon.values();
        LinearLayout row = null;
        for (int i = 0; i < icons.length; i++) {
            if (i % columns == 0) {
                row = Ui.row(this);
                row.setBaselineAligned(false);
                Ui.add(body, row, 12);
            }
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, -1, 1);
            if (i % columns != 0) layout.setMarginStart(Ui.dp(this, 12));
            row.addView(card(icons[i]), layout);
        }
        int remaining = (columns - icons.length % columns) % columns;
        for (int i = 0; i < remaining; i++) {
            LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, 0, 1);
            layout.setMarginStart(Ui.dp(this, 12));
            row.addView(new View(this), layout);
        }
        Ui.add(body, Ui.text(this, "Home-screen icons can take a moment to refresh.", 13, palette.secondary), 20);
        setContentView(root);
        refreshSelection();
    }

    private View card(AppIcons.Icon icon) {
        ThemeSpec.Palette palette = Ui.colors(this);
        LinearLayout card = Ui.column(this);
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.action(this, false));
        card.setClickable(true);
        card.setFocusable(true);
        card.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        ImageView image = new ImageView(this);
        image.setImageDrawable(getDrawable(icon.drawable));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(image, new LinearLayout.LayoutParams(Ui.dp(this, 88), Ui.dp(this, 88)));
        TextView label = Ui.text(this, icon.title(), 15, palette.ink);
        label.setGravity(Gravity.CENTER);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Ui.add(card, label, 8);
        LinearLayout status = Ui.row(this);
        status.setGravity(Gravity.CENTER);
        TextView detail = Ui.text(this, icon == AppIcons.DEFAULT ? "Default" : "", 12, palette.secondary);
        detail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        status.addView(detail, new LinearLayout.LayoutParams(-2, -2));
        RadioButton check = new RadioButton(this);
        check.setButtonTintList(ColorStateList.valueOf(palette.action));
        check.setClickable(false);
        check.setFocusable(false);
        check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        status.addView(check, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        Ui.add(card, status, 4);
        cards.add(card);
        checks.add(check);
        card.setOnClickListener(view -> {
            if (AppIcons.select(this, icon)) {
                refreshSelection();
                card.announceForAccessibility(icon.label + " icon selected");
            } else {
                refreshSelection();
                Toast.makeText(this, "Couldn’t update the app icon. Try again.", Toast.LENGTH_LONG).show();
            }
        });
        return card;
    }

    private void refreshSelection() {
        AppIcons.Icon selected = AppIcons.current(this);
        AppIcons.Icon[] icons = AppIcons.Icon.values();
        for (int i = 0; i < icons.length; i++) {
            boolean checked = icons[i] == selected;
            cards.get(i).setSelected(checked);
            cards.get(i).setContentDescription(icons[i].title()
                + (icons[i] == AppIcons.DEFAULT ? ", default" : ""));
            cards.get(i).setStateDescription(checked ? "Selected" : "Not selected");
            checks.get(i).setChecked(checked);
        }
    }
}
