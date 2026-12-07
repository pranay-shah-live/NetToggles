package com.antidev.fivegtile;

import android.content.Context;
import android.util.Log;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/* JADX INFO: loaded from: /data/user/0/antigem.ai/files/usr/tmp/fivegtoggle/extracted/classes.dex */
public class RishHelper {
    private static final long DEFAULT_TIMEOUT_MS = 3500;
    private static final String TAG = "RishHelper";

    public static synchronized File ensureRishDex(Context context) {
        File file;
        try {
            file = new File(context.getFilesDir(), "rish_shizuku.dex");
            InputStream inputStreamOpen = context.getAssets().open("rish_shizuku.dex");
            int iAvailable = inputStreamOpen.available();
            if (!file.exists() || file.length() != iAvailable) {
                if (file.exists()) {
                    file.setWritable(true);
                    file.delete();
                }
                FileOutputStream fileOutputStream = new FileOutputStream(file);
                byte[] bArr = new byte[8192];
                while (true) {
                    int i = inputStreamOpen.read(bArr);
                    if (i <= 0) {
                        break;
                    }
                    fileOutputStream.write(bArr, 0, i);
                }
                fileOutputStream.flush();
                fileOutputStream.close();
            }
            inputStreamOpen.close();
            file.setReadOnly();
        } catch (Exception e) {
            Log.e(TAG, "Failed to prepare rish_shizuku.dex", e);
            file = null;
        }
        return file;
    }

    public static String exec(Context context, String str) {
        return exec(context, str, DEFAULT_TIMEOUT_MS);
    }

    public static String exec(Context context, String str, long j) {
        Process processStart;
        try {
            File fileEnsureRishDex = ensureRishDex(context);
            if (fileEnsureRishDex == null || !fileEnsureRishDex.exists()) {
                return null;
            }
            ProcessBuilder processBuilder = new ProcessBuilder("/system/bin/app_process", "-Djava.class.path=" + fileEnsureRishDex.getAbsolutePath(), "/system/bin", "--nice-name=rish", "rikka.shizuku.shell.ShizukuShellLoader", "-c", str);
            processBuilder.environment().put("RISH_APPLICATION_ID", "oem.intents.shichoco");
            processBuilder.environment().put("MANAGER_APPLICATION_ID", "oem.intents.shichoco");
            processBuilder.redirectErrorStream(true);
            processStart = processBuilder.start();
            try {
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(processStart.getInputStream()));
                StringBuilder sb = new StringBuilder();
                while (true) {
                    String line = bufferedReader.readLine();
                    if (line == null) {
                        break;
                    }
                    sb.append(line).append("\n");
                }
                bufferedReader.close();
                if (!processStart.waitFor(j, TimeUnit.MILLISECONDS)) {
                    Log.w(TAG, "Command timed out after " + j + "ms: " + str);
                    processStart.destroyForcibly();
                    return null;
                }
                return sb.toString().trim();
            } catch (Exception e) {
                Log.e(TAG, "exec failed: " + str, e);
            }
        } catch (Exception e2) {
            processStart = null;
            Log.e(TAG, "exec failed: " + str, e2);
            return null;
        }
        if (processStart == null) {
            return null;
        }
        try {
            processStart.destroyForcibly();
            return null;
        } catch (Exception e3) {
            return null;
        }
    }
}
