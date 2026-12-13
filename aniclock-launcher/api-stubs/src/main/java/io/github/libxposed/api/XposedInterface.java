package io.github.libxposed.api;

import android.content.pm.ApplicationInfo;
import java.lang.reflect.Executable;

/** Compile-time stub. This module is compileOnly and is not packaged into the APK. */
public interface XposedInterface {
    int LOG_DEBUG = 3, LOG_INFO = 4, LOG_WARN = 5, LOG_ERROR = 6;

    enum ExceptionMode { DEFAULT, PASSTHROUGH, PROTECTIVE }

    interface Chain {
        Object getThisObject();
        Object proceed() throws Throwable;
    }

    interface Hooker {
        Object intercept(Chain chain) throws Throwable;
    }

    interface HookHandle { }

    interface HookBuilder {
        HookBuilder setExceptionMode(ExceptionMode mode);
        HookHandle intercept(Hooker hooker);
    }

    HookBuilder hook(Executable origin);
    void log(int priority, String tag, String msg, Throwable tr);
    ApplicationInfo getModuleApplicationInfo();
}
