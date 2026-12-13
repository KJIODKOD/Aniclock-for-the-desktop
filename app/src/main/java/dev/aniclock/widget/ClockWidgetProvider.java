package dev.aniclock.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.widget.RemoteViews;

public class ClockWidgetProvider extends AppWidgetProvider {
    static final String ACTION_TICK = "dev.aniclock.widget.TICK";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        String action = intent.getAction();
        if (ACTION_TICK.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            updateAll(ctx);
        }
    }

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) update(ctx, mgr, id);
        scheduleNext(ctx);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle options) {
        update(ctx, mgr, id);
    }

    @Override
    public void onDeleted(Context ctx, int[] ids) {
        for (int id : ids) WidgetSettings.delete(ctx, id);
    }

    @Override
    public void onEnabled(Context ctx) {
        scheduleNext(ctx);
    }

    @Override
    public void onDisabled(Context ctx) {
        AlarmManager am = ctx.getSystemService(AlarmManager.class);
        if (am != null) am.cancel(tickIntent(ctx));
    }

    static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, ClockWidgetProvider.class));
        for (int id : ids) update(ctx, mgr, id);
        if (ids.length > 0) scheduleNext(ctx);
    }

    static void update(Context ctx, AppWidgetManager mgr, int id) {
        try {
            int[] size = sizePx(ctx, mgr.getAppWidgetOptions(id));
            Bitmap bitmap = ClockBitmap.render(ctx, size[0], size[1], WidgetSettings.load(ctx, id));
            RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.widget_clock);
            views.setImageViewBitmap(R.id.clock_image, bitmap);
            Intent open = new Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            views.setOnClickPendingIntent(
                    R.id.root,
                    PendingIntent.getActivity(
                            ctx,
                            0,
                            open,
                            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            mgr.updateAppWidget(id, views);
        } catch (Throwable ignored) {
        }
    }

    static int[] sizePx(Context ctx, Bundle options) {
        float density = ctx.getResources().getDisplayMetrics().density;
        boolean landscape = ctx.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int widthDp = options.getInt(
                landscape
                        ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                        : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
                250);
        int heightDp = options.getInt(
                landscape
                        ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                        : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                110);
        if (widthDp <= 0) widthDp = 250;
        if (heightDp <= 0) heightDp = 110;

        float width = widthDp * density;
        float height = heightDp * density;
        float area = width * height;
        if (area > 1_000_000f) {
            float scale = (float) Math.sqrt(1_000_000f / area);
            width *= scale;
            height *= scale;
        }
        return new int[]{Math.round(width), Math.round(height)};
    }

    private static PendingIntent tickIntent(Context ctx) {
        Intent intent = new Intent(ctx, ClockWidgetProvider.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(
                ctx,
                1,
                intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void scheduleNext(Context ctx) {
        AlarmManager alarmManager = ctx.getSystemService(AlarmManager.class);
        if (alarmManager == null) return;
        long nextMinute = (System.currentTimeMillis() / 60000L + 1) * 60000L;
        PendingIntent pendingIntent = tickIntent(ctx);
        try {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pendingIntent);
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pendingIntent);
            }
        } catch (SecurityException e) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pendingIntent);
        }
    }
}
