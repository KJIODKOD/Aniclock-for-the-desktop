package dev.aniclock.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String[] HOSTS = {
            "com.google.android.apps.nexuslauncher", "com.android.launcher3", "com.miui.home",
            "com.bbk.launcher2", "com.sec.android.app.launcher", "com.oppo.launcher", "com.android.launcher"};

    private Config cfg;
    private SharedPreferences prefs;
    private PreviewView preview;
    private TextView swatch;
    private final float[] hsv = new float[3];

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ModuleAssets.setApkPath(getApplicationInfo().sourceDir);
        prefs = getSharedPreferences("ui_prefs", Context.MODE_PRIVATE);
        cfg = Config.parse(prefs.getString("raw", null));
        Color.colorToHSV(0xFF000000 | cfg.tintColor, hsv);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("AniClock Launcher");
        title.setTextSize(24);
        root.addView(title);

        preview = new PreviewView(this);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(180));
        previewParams.topMargin = dp(12);
        root.addView(preview, previewParams);

        TextView hint = new TextView(this);
        hint.setText("Включите модуль в LSPosed, отметьте лаунчер и перезапустите его. "
                + "Заменяются виджеты, у которых в пакете/классе есть слово из списка ниже. "
                + "Размер виджета меняется как обычно: зажать и потянуть за рамку.");
        hint.setPadding(0, dp(8), 0, dp(8));
        root.addView(hint);

        root.addView(toggle("Заменить часы", cfg.enabled, (button, on) -> {
            cfg.enabled = on;
            push();
        }));
        root.addView(toggle("Анимированные цифры (GIF)", cfg.animated, (button, on) -> {
            cfg.animated = on;
            push();
        }));
        root.addView(toggle("Показывать секунды", cfg.seconds, (button, on) -> {
            cfg.seconds = on;
            push();
        }));

        RadioGroup format = new RadioGroup(this);
        format.setOrientation(RadioGroup.HORIZONTAL);
        String[] formatNames = {"Система", "12 ч", "24 ч"};
        for (int i = 0; i < formatNames.length; i++) {
            RadioButton radio = new RadioButton(this);
            radio.setText(formatNames[i]);
            radio.setId(1000 + i);
            format.addView(radio);
        }
        format.check(1000 + cfg.format);
        format.setOnCheckedChangeListener((group, id) -> {
            cfg.format = id - 1000;
            push();
        });
        root.addView(label("Формат времени"));
        root.addView(format);

        root.addView(slider("Размер цифр в виджете", 20, 100, cfg.scalePct, " %",
                value -> cfg.scalePct = value));
        root.addView(slider("Расстояние между цифрами", -10, 40, cfg.spacingPct, " %",
                value -> cfg.spacingPct = value));
        root.addView(slider("Сдвиг по вертикали", -40, 40, cfg.offsetPct, " %",
                value -> cfg.offsetPct = value));
        root.addView(slider("Яркость", 10, 100, cfg.brightness, " %",
                value -> cfg.brightness = value));

        root.addView(toggle("Перекрасить в свой цвет (как в оригинале)", cfg.tint, (button, on) -> {
            cfg.tint = on;
            push();
        }));
        swatch = new TextView(this);
        swatch.setPadding(dp(12), dp(8), dp(12), dp(8));
        root.addView(swatch);
        root.addView(slider("Оттенок", 0, 360, Math.round(hsv[0]), "°", value -> {
            hsv[0] = value;
            applyHsv();
        }));
        root.addView(slider("Насыщенность", 0, 100, Math.round(hsv[1] * 100), " %", value -> {
            hsv[1] = value / 100f;
            applyHsv();
        }));
        root.addView(slider("Светлота цвета", 10, 100, Math.round(hsv[2] * 100), " %", value -> {
            hsv[2] = value / 100f;
            applyHsv();
        }));
        updateSwatch();

        root.addView(label("Что заменять (слова через запятую)"));
        EditText match = new EditText(this);
        match.setSingleLine(true);
        match.setText(cfg.match);
        match.setHint("clock, deskclock");
        match.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable text) {
                String value = text.toString().trim();
                cfg.match = value.isEmpty() ? "clock" : value;
                push();
            }
        });
        root.addView(match);
        preview.setConfig(cfg);
    }

    private void applyHsv() {
        cfg.tintColor = Color.HSVToColor(hsv) & 0xFFFFFF;
        updateSwatch();
        push();
    }

    private void updateSwatch() {
        int color = 0xFF000000 | cfg.tintColor;
        swatch.setBackgroundColor(color);
        swatch.setText(String.format("Цвет: #%06X", cfg.tintColor));
        swatch.setTextColor(hsv[2] > 0.6f && hsv[1] < 0.5f ? Color.BLACK : Color.WHITE);
    }

    private interface IntSetter { void set(int value); }

    private View slider(String name, int min, int max, int value, String unit, IntSetter setter) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(12), 0, 0);
        TextView text = new TextView(this);
        text.setText(name + ": " + value + unit);
        SeekBar seek = new SeekBar(this);
        seek.setMax(max - min);
        seek.setProgress(value - min);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int next = progress + min;
                text.setText(name + ": " + next + unit);
                if (fromUser) {
                    setter.set(next);
                    push();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        box.addView(text);
        box.addView(seek);
        return box;
    }

    private Switch toggle(String text, boolean checked, CompoundButton.OnCheckedChangeListener listener) {
        Switch button = new Switch(this);
        button.setText(text);
        button.setChecked(checked);
        button.setPadding(0, dp(10), 0, dp(10));
        button.setOnCheckedChangeListener(listener);
        return button;
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setPadding(0, dp(12), 0, 0);
        return view;
    }

    /** Saves settings, refreshes the preview, and broadcasts to supported launchers. */
    private void push() {
        String raw = cfg.serialize();
        prefs.edit().putString("raw", raw).apply();
        preview.setConfig(Config.parse(raw));
        for (String packageName : HOSTS) {
            Intent intent = new Intent(Config.ACTION);
            intent.setPackage(packageName);
            intent.putExtra(Config.EXTRA, raw);
            sendBroadcast(intent);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        push();
    }

    private int dp(int value) {
        return Math.round(value * Resources.getSystem().getDisplayMetrics().density);
    }
}
