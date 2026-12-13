package dev.aniclock.launcher;

import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetProviderInfo;
import android.graphics.Canvas;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

public class HookEntry extends XposedModule {
    private static final String TAG = "AniClockLauncher";
    private static final Set<String> HOSTS = new HashSet<>(Arrays.asList(
            "com.google.android.apps.nexuslauncher",
            "com.android.launcher3",
            "com.miui.home",
            "com.bbk.launcher2",
            "com.sec.android.app.launcher",
            "com.oppo.launcher",
            "com.android.launcher"));

    private static volatile HookEntry instance;
    private static final Set<Class<?>> HOOKED_CLASSES =
            Collections.synchronizedSet(new HashSet<>());
    private boolean installed;

    static void info(String msg) {
        HookEntry h = instance;
        if (h != null) h.log(Log.INFO, TAG, msg, null);
        else Log.i(TAG, msg);
    }

    @Override public void onModuleLoaded(ModuleLoadedParam param) { }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!HOSTS.contains(param.getPackageName()) || installed) return;
        installed = true;
        instance = this;
        try {
            ModuleAssets.setApkPath(getModuleApplicationInfo().sourceDir);
        } catch (RuntimeException e) {
            log(Log.WARN, TAG, "module APK path unavailable; will use fallback", e);
        }
        try {
            hookSafe(View.class.getDeclaredMethod("onAttachedToWindow"), chain -> {
                Object result = chain.proceed();
                Object view = chain.getThisObject();
                if (view instanceof View) ClockController.consider((View) view);
                return result;
            });
            hookSafe(View.class.getDeclaredMethod("onDetachedFromWindow"), chain -> {
                Object view = chain.getThisObject();
                if (view instanceof View) ClockController.detach((View) view);
                return chain.proceed();
            });
            hookSafe(AppWidgetHostView.class.getDeclaredMethod(
                    "setAppWidget", int.class, AppWidgetProviderInfo.class), chain -> {
                Object result = chain.proceed();
                Object view = chain.getThisObject();
                if (view instanceof View && ((View) view).isAttachedToWindow()) {
                    ClockController.consider((View) view);
                }
                return result;
            });
            hookSafe(TextView.class.getDeclaredMethod("onDraw", Canvas.class), skipHooker());
            hookSafe(ViewGroup.class.getDeclaredMethod("dispatchDraw", Canvas.class), skipHooker());
        } catch (ReflectiveOperationException e) {
            log(Log.ERROR, TAG, "hook install failed", e);
        }
    }

    private XposedInterface.Hooker skipHooker() {
        return chain -> {
            Object view = chain.getThisObject();
            if (view instanceof View && ClockController.shouldSkip((View) view)) return null;
            return chain.proceed();
        };
    }

    private void hookSafe(Method method, XposedInterface.Hooker hooker) {
        try {
            hook(method).setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(hooker);
        } catch (RuntimeException e) {
            log(Log.ERROR, TAG, "hook failed: " + method, e);
        }
    }

    /** Hooks discovered custom clock views so their original drawing can be suppressed. */
    static void hookDrawOf(View view) {
        HookEntry h = instance;
        if (h == null) return;
        for (Class<?> c = view.getClass(); c != null; c = c.getSuperclass()) {
            String name = c.getName();
            if (name.startsWith("android.") || name.startsWith("androidx.")) break;
            if (!HOOKED_CLASSES.add(c)) continue;
            for (String methodName : new String[] {"onDraw", "dispatchDraw"}) {
                try {
                    Method method = c.getDeclaredMethod(methodName, Canvas.class);
                    h.hookSafe(method, h.skipHooker());
                } catch (NoSuchMethodException ignored) {
                    // This class does not override the draw method.
                }
            }
        }
    }
}
