package dev.aniclock.launcher;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Настройки часов, сериализуются как "k=v;k=v" для рассылки и prefs. */
public final class Config {
    public static final String MODULE_PKG = "dev.aniclock.launcher";
    public static final String ACTION = "dev.aniclock.launcher.action.CONFIG";
    public static final String EXTRA = "cfg";
    public static final String PERMISSION = "dev.aniclock.launcher.permission.CONFIG";

    public static final int FORMAT_SYSTEM = 0, FORMAT_12H = 1, FORMAT_24H = 2;

    public boolean enabled = true;
    public boolean animated = true;
    public int format = FORMAT_SYSTEM;
    public boolean seconds = false;
    public int scalePct = 80;
    public int spacingPct = 4;
    public int offsetPct = 0;
    public boolean tint = false;
    public int tintColor = 0xC03A5A;
    public int brightness = 100;
    public String match = "clock";

    public Config copy() {
        return parse(serialize());
    }

    public String serialize() {
        return String.format(Locale.US,
                "enabled=%d;animated=%d;format=%d;seconds=%d;size=%d;spacing=%d;offset=%d;tint=%d;tintColor=%06x;brightness=%d;match=%s",
                enabled ? 1 : 0, animated ? 1 : 0, format, seconds ? 1 : 0, scalePct, spacingPct, offsetPct,
                tint ? 1 : 0, tintColor & 0xFFFFFF, brightness, sanitize(match));
    }

    public static Config parse(String raw) {
        Config c = new Config();
        if (raw == null || raw.isEmpty()) return c;
        Map<String, String> m = new HashMap<>();
        for (String part : raw.split(";")) {
            int i = part.indexOf('=');
            if (i > 0) m.put(part.substring(0, i), part.substring(i + 1));
        }
        c.enabled = !"0".equals(m.get("enabled"));
        c.animated = !"0".equals(m.get("animated"));
        c.format = clamp(toInt(m.get("format"), 0, 10), 0, 2);
        c.seconds = "1".equals(m.get("seconds"));
        c.scalePct = clamp(toInt(m.get("size"), 80, 10), 20, 100);
        c.spacingPct = clamp(toInt(m.get("spacing"), 4, 10), -10, 40);
        c.offsetPct = clamp(toInt(m.get("offset"), 0, 10), -40, 40);
        c.tint = "1".equals(m.get("tint"));
        c.tintColor = toInt(m.get("tintColor"), 0xC03A5A, 16) & 0xFFFFFF;
        c.brightness = clamp(toInt(m.get("brightness"), 100, 10), 10, 100);
        String mt = m.get("match");
        c.match = (mt == null || mt.trim().isEmpty()) ? "clock" : sanitize(mt);
        return c;
    }

    public List<String> matchTokens() {
        List<String> out = new ArrayList<>();
        for (String t : match.split(",")) {
            t = t.trim().toLowerCase(Locale.ROOT);
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    private static String sanitize(String s) {
        return s == null ? "clock" : s.replace(";", "").replace("=", "");
    }

    private static int toInt(String s, int def, int radix) {
        if (s == null) return def;
        try { return Integer.parseInt(s, radix); } catch (NumberFormatException e) { return def; }
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
