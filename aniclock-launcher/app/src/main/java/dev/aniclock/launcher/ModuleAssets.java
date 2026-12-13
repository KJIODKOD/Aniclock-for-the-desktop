package dev.aniclock.launcher;

import android.content.Context;
import android.content.pm.ApplicationInfo;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Читает GIF-цифры напрямую из APK модуля (через ZipFile), без createPackageContext. */
final class ModuleAssets {
    private static volatile String apkPath;
    private static final Map<String, ByteBuffer> CACHE = new HashMap<>();

    static void setApkPath(String p) { apkPath = p; }
    static boolean hasPath() { return apkPath != null; }

    static void resolveFallback(Context ctx) {
        if (apkPath != null) return;
        try {
            ApplicationInfo ai = ctx.getPackageManager().getApplicationInfo(Config.MODULE_PKG, 0);
            apkPath = ai.sourceDir;
        } catch (Exception e) {
            HookEntry.info("module APK path lookup failed: " + e);
        }
    }

    static synchronized ByteBuffer glyph(String style, String name) {
        String entry = "assets/digits/" + style + "/" + name + ".gif";
        ByteBuffer cached = CACHE.get(entry);
        if (cached != null) return cached.duplicate();
        String path = apkPath;
        if (path == null) return null;
        try (ZipFile zf = new ZipFile(path)) {
            ZipEntry e = zf.getEntry(entry);
            if (e == null) return null;
            try (InputStream in = zf.getInputStream(e)) {
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                byte[] data = bos.toByteArray();
                ByteBuffer bb = ByteBuffer.allocateDirect(data.length);
                bb.put(data).flip();
                CACHE.put(entry, bb);
                return bb.duplicate();
            }
        } catch (Exception e) {
            HookEntry.info("failed to read module asset " + entry + ": " + e);
            return null;
        }
    }

    private ModuleAssets() { }
}
