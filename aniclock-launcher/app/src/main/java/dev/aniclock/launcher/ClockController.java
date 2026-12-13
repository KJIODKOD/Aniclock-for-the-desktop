package dev.aniclock.launcher;

import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/** Finds launcher clock views and draws the clock digits in a ViewOverlay. */
final class ClockController {
    private static final Map<View, Overlay> MAP = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Class<?>, Boolean> NAME_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile String cacheKey = "";

    static void consider(View view) {
        try {
            Overlay existing = MAP.get(view);
            if (existing != null) {
                existing.start();
                return;
            }
            Context ctx = view.getContext();
            ConfigStore.ensureInit(ctx);
            String reason = match(view, ConfigStore.get());
            if (reason == null) return;
            ModuleAssets.resolveFallback(ctx);
            Overlay overlay = new Overlay(view);
            MAP.put(view, overlay);
            view.getOverlay().add(overlay);
            HookEntry.hookDrawOf(view);
            HookEntry.info("clock replaced: " + reason);
            overlay.start();
        } catch (RuntimeException e) {
            HookEntry.info("failed to inspect view " + view.getClass().getName() + ": " + e);
        }
    }

    static void detach(View view) {
        Overlay overlay = MAP.get(view);
        if (overlay != null) overlay.stop();
    }

    static boolean shouldSkip(View view) {
        Overlay overlay = MAP.get(view);
        return overlay != null && overlay.ready && ConfigStore.get().enabled;
    }

    private static String match(View view, Config cfg) {
        if (view instanceof TextClock) {
            float density = view.getResources().getDisplayMetrics().density;
            return ((TextClock) view).getTextSize() >= 30f * density
                    ? "TextClock " + view.getClass().getName() : null;
        }
        List<String> tokens = cfg.matchTokens();
        if (view instanceof AppWidgetHostView) {
            AppWidgetProviderInfo info = ((AppWidgetHostView) view).getAppWidgetInfo();
            if (info == null || info.provider == null) return null;
            ComponentName provider = info.provider;
            String flat = provider.flattenToString().toLowerCase(Locale.ROOT);
            return containsAny(flat, tokens) ? "widget " + provider.flattenToString() : null;
        }
        if (view instanceof TextView) return null;
        if (!cfg.match.equals(cacheKey)) {
            NAME_CACHE.clear();
            cacheKey = cfg.match;
        }
        Class<?> type = view.getClass();
        Boolean hit = NAME_CACHE.get(type);
        if (hit == null) {
            hit = containsAny(type.getName().toLowerCase(Locale.ROOT), tokens);
            NAME_CACHE.put(type, hit);
        }
        return hit ? "view " + type.getName() : null;
    }

    private static boolean containsAny(String value, List<String> tokens) {
        for (String token : tokens) if (value.contains(token)) return true;
        return false;
    }

    private static final class Overlay extends Drawable implements Drawable.Callback {
        private final View target;
        private final ClockRenderer renderer;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private boolean running;
        volatile boolean ready;

        private final Runnable tick = new Runnable() {
            @Override public void run() {
                if (!running) return;
                Config cfg = ConfigStore.get();
                float density = target.getResources().getDisplayMetrics().density;
                boolean bigEnough = target.getWidth() >= 48 * density
                        && target.getHeight() >= 32 * density;
                boolean wasReady = ready;
                ready = cfg.enabled && bigEnough && renderer.update(cfg);
                setBounds(0, 0, target.getWidth(), target.getHeight());
                invalidateSelf();
                if (wasReady != ready) target.invalidate();
                handler.postDelayed(this, 250);
            }
        };

        Overlay(View target) {
            this.target = target;
            renderer = new ClockRenderer(target.getContext(), this);
        }

        void start() {
            running = true;
            handler.removeCallbacks(tick);
            handler.post(tick);
        }

        void stop() {
            running = false;
            boolean wasReady = ready;
            ready = false;
            handler.removeCallbacks(tick);
            renderer.stop();
            if (wasReady) target.invalidate();
        }

        @Override public void draw(Canvas canvas) {
            if (ready) renderer.draw(canvas, target.getWidth(), target.getHeight(), ConfigStore.get());
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter colorFilter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

        @Override public void invalidateDrawable(Drawable who) { invalidateSelf(); }

        @Override public void scheduleDrawable(Drawable who, Runnable what, long when) {
            handler.postAtTime(what, who, when);
        }

        @Override public void unscheduleDrawable(Drawable who, Runnable what) {
            handler.removeCallbacks(what, who);
        }
    }

    private ClockController() { }
}
