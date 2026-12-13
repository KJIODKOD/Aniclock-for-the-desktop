package io.github.libxposed.api;

public interface XposedModuleInterface {
    interface ModuleLoadedParam { }

    interface PackageReadyParam {
        String getPackageName();
        ClassLoader getClassLoader();
    }

    default void onModuleLoaded(ModuleLoadedParam param) { }
    default void onPackageReady(PackageReadyParam param) { }
}
