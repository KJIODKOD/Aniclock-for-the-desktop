# AniClock Launcher

This is a standalone LSPosed module project. It does not depend on the older
AniClock Widget application in the repository.

Build a debug APK with:

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The API classes in `api-stubs` exist for compilation only and are excluded from
the APK. The module expects the supported Xposed runtime to provide libxposed API
101 at runtime.

The numeric/colon GIFs currently in `app/src/main/assets/digits` are temporary
glyphs because the original uploaded image binaries were not available in the
workspace. Replace them with the original artwork for the intended appearance.
