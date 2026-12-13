package dev.aniclock.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

/** Живёт в процессе лаунчера: хранит текущие настройки и слушает рассылку от приложения-модуля. */
final class ConfigStore {
    private static volatile Config current = new Config();
    private static volatile boolean inited;

    static Config get() { return current; }

    static void ensureInit(Context any) {
        if (inited) return;
        init(any);
    }

    private static synchronized void init(Context any) {
        if (inited) return;
        Context app = any.getApplicationContext();
        if (app == null) app = any;
        final SharedPreferences prefs = app.getSharedPreferences("aniclock_launcher_cfg", Context.MODE_PRIVATE);
        current = Config.parse(prefs.getString("raw", null));

        BroadcastReceiver r = new BroadcastReceiver() {
            @Override public void onReceive(Context ctx, Intent intent) {
                String raw = intent.getStringExtra(Config.EXTRA);
                if (raw == null) return;
                current = Config.parse(raw);
                prefs.edit().putString("raw", raw).apply();
            }
        };
        IntentFilter f = new IntentFilter(Config.ACTION);
        Handler h = new Handler(Looper.getMainLooper());
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(r, f, Config.PERMISSION, h, Context.RECEIVER_EXPORTED);
            } else {
                app.registerReceiver(r, f, Config.PERMISSION, h);
            }
            inited = true;
        } catch (RuntimeException e) {
            HookEntry.info("config receiver registration failed: " + e);
            inited = true;
        }
    }

    private ConfigStore() { }
}
