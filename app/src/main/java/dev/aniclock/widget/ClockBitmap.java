package dev.aniclock.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.format.DateFormat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ClockBitmap {
    private static final Map<String, Bitmap> GLYPHS = new HashMap<>();

    private static synchronized Bitmap glyph(Context c, String name) {
        Bitmap b = GLYPHS.get(name);
        if (b != null) return b;
        try {
            b = ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(c.getAssets(), "digits/static/" + name + ".gif"),
                    (decoder, info, src) -> decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE));
            GLYPHS.put(name, b);
        } catch (Throwable t) {
            b = null;
        }
        return b;
    }

    static List<String> tokens(Context c, WidgetSettings s) {
        Calendar cal = Calendar.getInstance();
        boolean is24 = s.format == WidgetSettings.FORMAT_24H
                || (s.format == WidgetSettings.FORMAT_SYSTEM && DateFormat.is24HourFormat(c));
        int h = is24 ? cal.get(Calendar.HOUR_OF_DAY) : cal.get(Calendar.HOUR);
        if (!is24 && h == 0) h = 12;
        String hs = is24 ? String.format("%02d", h) : String.valueOf(h);
        String ms = String.format("%02d", cal.get(Calendar.MINUTE));
        List<String> t = new ArrayList<>();
        for (char ch : hs.toCharArray()) t.add(String.valueOf(ch));
        t.add("colon");
        for (char ch : ms.toCharArray()) t.add(String.valueOf(ch));
        return t;
    }

    static Bitmap render(Context c, int w, int h, WidgetSettings s) {
        w = Math.max(w, 16);
        h = Math.max(h, 16);
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);

        if (s.bgAlpha > 0) {
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(0xFF000000 | s.bgColor);
            bg.setAlpha(Math.round(255 * s.bgAlpha / 100f));
            float r = Math.min(w, h) * 0.2f;
            cv.drawRoundRect(new RectF(0, 0, w, h), r, r, bg);
        }

        List<Bitmap> bmps = new ArrayList<>();
        for (String token : tokens(c, s)) {
            Bitmap glyph = glyph(c, token);
            if (glyph == null) return out;
            bmps.add(glyph);
        }

        float gap = s.spacingPct / 100f;
        float widthUnits = 0;
        for (Bitmap glyph : bmps) {
            widthUnits += (float) glyph.getWidth() / glyph.getHeight();
        }
        widthUnits += gap * (bmps.size() - 1);

        float digitH = Math.min(h * s.scalePct / 100f, w * s.scalePct / 100f / widthUnits);
        float x = (w - widthUnits * digitH) / 2f;
        float y = (h - digitH) / 2f + h * s.offsetPct / 100f;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setColorFilter(filter(s));
        for (Bitmap glyph : bmps) {
            float dw = digitH * glyph.getWidth() / glyph.getHeight();
            cv.drawBitmap(glyph, null, new RectF(x, y, x + dw, y + digitH), p);
            x += dw + gap * digitH;
        }
        return out;
    }

    private static ColorMatrixColorFilter filter(WidgetSettings s) {
        float b = s.brightness / 100f;
        if (s.tint) {
            float r = ((s.tintColor >> 16) & 0xFF) * b;
            float g = ((s.tintColor >> 8) & 0xFF) * b;
            float bl = (s.tintColor & 0xFF) * b;
            float opacity = s.tintOpacityPct / 100f;
            return new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                    0, 0, 0, 0, r,
                    0, 0, 0, 0, g,
                    0, 0, 0, 0, bl,
                    0, 0, 0, opacity, 0}));
        }
        ColorMatrix m = new ColorMatrix();
        m.setScale(b, b, b, 1f);
        return new ColorMatrixColorFilter(m);
    }

    private ClockBitmap() {}
}
