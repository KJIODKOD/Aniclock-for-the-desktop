package dev.aniclock.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class ConfigActivity extends Activity {
    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private WidgetSettings settings;
    private ImageView preview;
    private int previewWidth;
    private int previewHeight;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);
        widgetId = getIntent().getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }
        settings = WidgetSettings.load(this, widgetId);

        int[] previewSize = ClockWidgetProvider.sizePx(
                this,
                AppWidgetManager.getInstance(this).getAppWidgetOptions(widgetId));
        previewWidth = previewSize[0];
        previewHeight = previewSize[1];

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        root.setPadding(padding, padding, padding, padding);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFitsSystemWindows(true);
        scrollView.addView(root);
        setContentView(scrollView);

        preview = new ImageView(this);
        preview.setBackgroundColor(0xFF444444);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(160)));

        TextView hint = new TextView(this);
        hint.setText("Размер виджета меняется на рабочем столе: зажмите виджет и потяните за рамку.");
        hint.setPadding(0, dp(8), 0, dp(8));
        root.addView(hint);

        RadioGroup formatGroup = new RadioGroup(this);
        formatGroup.setOrientation(RadioGroup.HORIZONTAL);
        String[] names = {"Система", "12 ч", "24 ч"};
        for (int i = 0; i < names.length; i++) {
            RadioButton button = new RadioButton(this);
            button.setText(names[i]);
            button.setId(2000 + i);
            formatGroup.addView(button);
        }
        formatGroup.check(2000 + settings.format);
        formatGroup.setOnCheckedChangeListener((group, id) -> {
            settings.format = id - 2000;
            refresh();
        });
        root.addView(formatGroup);

        root.addView(slider("Размер цифр", 30, 100, settings.scalePct, " %", value -> settings.scalePct = value));
        root.addView(slider("Расстояние", 0, 40, settings.spacingPct, " %", value -> settings.spacingPct = value));
        root.addView(slider("Сдвиг по вертикали", -40, 40, settings.offsetPct, " %", value -> settings.offsetPct = value));
        root.addView(slider("Яркость", 10, 100, settings.brightness, " %", value -> settings.brightness = value));
        root.addView(slider("Плотность фона", 0, 100, settings.bgAlpha, " %", value -> settings.bgAlpha = value));

        Switch tint = new Switch(this);
        tint.setText("Свой цвет цифр");
        tint.setChecked(settings.tint);
        tint.setPadding(0, dp(12), 0, dp(4));
        View tintOpacity = slider(
                "Прозрачность своего цвета",
                0,
                100,
                settings.tintOpacityPct,
                " %",
                value -> settings.tintOpacityPct = value);
        tintOpacity.setVisibility(settings.tint ? View.VISIBLE : View.GONE);
        tint.setOnCheckedChangeListener((button, checked) -> {
            settings.tint = checked;
            tintOpacity.setVisibility(checked ? View.VISIBLE : View.GONE);
            refresh();
        });
        root.addView(tint);
        root.addView(tintOpacity);
        root.addView(hex("Цвет цифр HEX, напр. FFB300", settings.tintColor, value -> settings.tintColor = value));
        root.addView(hex("Цвет фона HEX, напр. 000000", settings.bgColor, value -> settings.bgColor = value));

        Button done = new Button(this);
        done.setText("Готово");
        done.setOnClickListener(view -> {
            settings.save(this, widgetId);
            ClockWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId);
            ClockWidgetProvider.scheduleNext(this);
            setResult(
                    RESULT_OK,
                    new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
            finish();
        });
        root.addView(done);
        refresh();
    }

    private void refresh() {
        preview.setImageBitmap(ClockBitmap.render(this, previewWidth, previewHeight, settings));
    }

    private interface IntSetter {
        void set(int value);
    }

    private View slider(String name, int min, int max, int value, String unit, IntSetter setter) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(12), 0, 0);

        TextView label = new TextView(this);
        label.setText(name + ": " + value + unit);

        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(max - min);
        seekBar.setProgress(value - min);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int newValue = progress + min;
                label.setText(name + ": " + newValue + unit);
                if (fromUser) {
                    setter.set(newValue);
                    refresh();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        box.addView(label);
        box.addView(seekBar);
        return box;
    }

    private EditText hex(String hint, int color, IntSetter setter) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setSingleLine(true);
        editText.setText(String.format("%06X", color & 0xFFFFFF));
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable editable) {
                String text = editable.toString().replace("#", "").trim();
                if (text.length() != 6) return;
                try {
                    setter.set(Integer.parseInt(text, 16) & 0xFFFFFF);
                    refresh();
                } catch (NumberFormatException ignored) {}
            }
        });
        return editText;
    }

    private int dp(int value) {
        return Math.round(value * Resources.getSystem().getDisplayMetrics().density);
    }
}
