package dev.aniclock.widget;

import android.content.Context;
import android.content.SharedPreferences;

final class WidgetSettings {
    static final int FORMAT_SYSTEM = 0, FORMAT_12H = 1, FORMAT_24H = 2;

    int format = FORMAT_SYSTEM;
    int scalePct = 90;
    int spacingPct = 4;
    int offsetPct = 0;
    int brightness = 100;
    boolean tint = false;
    int tintColor = 0xFFFFFF;
    int tintOpacityPct = 100;
    int bgAlpha = 0;
    int bgColor = 0x000000;

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("widgets", Context.MODE_PRIVATE);
    }

    static WidgetSettings load(Context c, int id) {
        SharedPreferences p = sp(c);
        String k = "w" + id + "_";
        WidgetSettings s = new WidgetSettings();
        s.format = p.getInt(k + "format", s.format);
        s.scalePct = p.getInt(k + "scale", s.scalePct);
        s.spacingPct = p.getInt(k + "spacing", s.spacingPct);
        s.offsetPct = p.getInt(k + "offset", s.offsetPct);
        s.brightness = p.getInt(k + "bright", s.brightness);
        s.tint = p.getBoolean(k + "tint", s.tint);
        s.tintColor = p.getInt(k + "tintColor", s.tintColor);
        s.tintOpacityPct = p.getInt(k + "tintOpacity", s.tintOpacityPct);
        s.bgAlpha = p.getInt(k + "bgAlpha", s.bgAlpha);
        s.bgColor = p.getInt(k + "bgColor", s.bgColor);
        return s;
    }

    void save(Context c, int id) {
        String k = "w" + id + "_";
        sp(c).edit()
                .putInt(k + "format", format).putInt(k + "scale", scalePct)
                .putInt(k + "spacing", spacingPct).putInt(k + "offset", offsetPct)
                .putInt(k + "bright", brightness).putBoolean(k + "tint", tint)
                .putInt(k + "tintColor", tintColor).putInt(k + "tintOpacity", tintOpacityPct)
                .putInt(k + "bgAlpha", bgAlpha)
                .putInt(k + "bgColor", bgColor).apply();
    }

    static void delete(Context c, int id) {
        SharedPreferences p = sp(c);
        SharedPreferences.Editor e = p.edit();
        String k = "w" + id + "_";
        for (String key : p.getAll().keySet()) {
            if (key.startsWith(k)) e.remove(key);
        }
        e.apply();
    }
}
