package dev.aniclock.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.ImageDecoder;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.text.format.DateFormat;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Builds the image sequence for the current time and draws it centered. */
final class ClockRenderer {
    private final Context ctx;
    private final Drawable.Callback callback;

    private List<String> tokens = new ArrayList<>();
    private Drawable[] slots = new Drawable[0];
    private boolean slotsAnimated;
    private String appliedLook = "";

    ClockRenderer(Context ctx, Drawable.Callback callback) {
        this.ctx = ctx;
        this.callback = callback;
    }

    private List<String> buildTokens(Config cfg) {
        Calendar cal = Calendar.getInstance();
        boolean is24;
        switch (cfg.format) {
            case Config.FORMAT_12H: is24 = false; break;
            case Config.FORMAT_24H: is24 = true; break;
            default: is24 = DateFormat.is24HourFormat(ctx);
        }
        int h = is24 ? cal.get(Calendar.HOUR_OF_DAY) : cal.get(Calendar.HOUR);
        if (!is24 && h == 0) h = 12;
        String hs = is24 ? String.format(Locale.US, "%02d", h) : String.valueOf(h);
        String ms = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE));
        List<String> out = new ArrayList<>();
        for (char c : hs.toCharArray()) out.add(String.valueOf(c));
        out.add("colon");
        for (char c : ms.toCharArray()) out.add(String.valueOf(c));
        if (cfg.seconds) {
            out.add("colon");
            for (char c : String.format(Locale.US, "%02d", cal.get(Calendar.SECOND)).toCharArray()) {
                out.add(String.valueOf(c));
            }
        }
        return out;
    }

    private Drawable load(String name, boolean animated) {
        ByteBuffer bb = ModuleAssets.glyph(animated ? "animated" : "static", name);
        if (bb == null) return null;
        try {
            Drawable d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(bb));
            d.setCallback(callback);
            if (d instanceof AnimatedImageDrawable) {
                AnimatedImageDrawable a = (AnimatedImageDrawable) d;
                a.setRepeatCount(animated ? AnimatedImageDrawable.REPEAT_INFINITE : 0);
                if (animated) a.start();
            }
            return d;
        } catch (Exception e) {
            HookEntry.info("failed to decode digit asset " + name + ": " + e);
            return null;
        }
    }

    private void release() {
        for (Drawable d : slots) {
            if (d == null) continue;
            if (d instanceof AnimatedImageDrawable) ((AnimatedImageDrawable) d).stop();
            d.setCallback(null);
        }
        slots = new Drawable[0];
    }

    void stop() {
        for (Drawable d : slots) {
            if (d instanceof AnimatedImageDrawable) ((AnimatedImageDrawable) d).stop();
        }
        tokens = new ArrayList<>();
    }

    /** @return true when every required glyph is ready to draw. */
    boolean update(Config cfg) {
        List<String> next = buildTokens(cfg);
        if (!next.equals(tokens) || slotsAnimated != cfg.animated) {
            release();
            Drawable[] arr = new Drawable[next.size()];
            boolean ok = true;
            for (int i = 0; i < arr.length; i++) {
                arr[i] = load(next.get(i), cfg.animated);
                if (arr[i] == null) ok = false;
            }
            if (!ok) {
                for (Drawable d : arr) {
                    if (d instanceof AnimatedImageDrawable) ((AnimatedImageDrawable) d).stop();
                    if (d != null) d.setCallback(null);
                }
                tokens = new ArrayList<>();
                return false;
            }
            slots = arr;
            tokens = next;
            slotsAnimated = cfg.animated;
            appliedLook = "";
        }
        String look = cfg.tint + ":" + cfg.tintColor + ":" + cfg.brightness;
        if (!look.equals(appliedLook)) {
            ColorMatrixColorFilter f = makeFilter(cfg);
            for (Drawable d : slots) d.setColorFilter(f);
            appliedLook = look;
        }
        return slots.length > 0;
    }

    private static ColorMatrixColorFilter makeFilter(Config cfg) {
        float b = cfg.brightness / 100f;
        if (cfg.tint) {
            final float lr = 0.213f, lg = 0.715f, lb = 0.072f;
            float r = ((cfg.tintColor >> 16) & 0xFF) / 255f * b;
            float g = ((cfg.tintColor >> 8) & 0xFF) / 255f * b;
            float bl = (cfg.tintColor & 0xFF) / 255f * b;
            return new ColorMatrixColorFilter(new ColorMatrix(new float[] {
                    lr * r,  lg * r,  lb * r,  0, 0,
                    lr * g,  lg * g,  lb * g,  0, 0,
                    lr * bl, lg * bl, lb * bl, 0, 0,
                    0, 0, 0, 1, 0}));
        }
        ColorMatrix m = new ColorMatrix();
        m.setScale(b, b, b, 1f);
        return new ColorMatrixColorFilter(m);
    }

    void draw(Canvas canvas, int width, int height, Config cfg) {
        if (slots.length == 0 || width <= 0 || height <= 0) return;
        float gap = cfg.spacingPct / 100f;
        float[] ratio = new float[slots.length];
        float units = 0;
        for (int i = 0; i < slots.length; i++) {
            Drawable d = slots[i];
            ratio[i] = d.getIntrinsicHeight() > 0
                    ? (float) d.getIntrinsicWidth() / d.getIntrinsicHeight() : 0.6f;
            units += ratio[i];
        }
        units += gap * (slots.length - 1);
        if (units <= 0) return;

        float digitH = Math.min(height * cfg.scalePct / 100f, width * cfg.scalePct / 100f / units);
        float x = (width - units * digitH) / 2f;
        float y = (height - digitH) / 2f + height * cfg.offsetPct / 100f;
        for (int i = 0; i < slots.length; i++) {
            float w = ratio[i] * digitH;
            slots[i].setBounds(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + digitH));
            slots[i].draw(canvas);
            x += w + gap * digitH;
        }
    }
}
