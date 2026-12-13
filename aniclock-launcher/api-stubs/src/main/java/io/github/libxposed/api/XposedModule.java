package io.github.libxposed.api;

import android.content.pm.ApplicationInfo;
import java.lang.reflect.Executable;

public class XposedModule implements XposedInterface, XposedModuleInterface {
    public XposedModule() { }
    @Override public HookBuilder hook(Executable origin) { throw new UnsupportedOperationException("stub"); }
    @Override public void log(int priority, String tag, String msg, Throwable tr) { throw new UnsupportedOperationException("stub"); }
    @Override public ApplicationInfo getModuleApplicationInfo() { throw new UnsupportedOperationException("stub"); }
}
