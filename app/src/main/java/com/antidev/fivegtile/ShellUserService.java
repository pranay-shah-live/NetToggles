package com.antidev.fivegtile;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class ShellUserService extends IShellService.Stub {
    @Override
    public String exec(String command) {
        if (command != null && command.startsWith("set-default-data-sub-id ")) {
            try {
                int subId = Integer.parseInt(command.substring("set-default-data-sub-id ".length()).trim());
                Class<?> smClass = Class.forName("android.os.ServiceManager");
                Object binder = smClass.getMethod("getService", String.class).invoke(null, "isub");
                Class<?> stubClass = Class.forName("com.android.internal.telephony.ISub$Stub");
                Object isub = stubClass.getMethod("asInterface", Class.forName("android.os.IBinder")).invoke(null, binder);
                isub.getClass().getMethod("setDefaultDataSubId", int.class).invoke(isub, subId);
                return "OK";
            } catch (Exception e) {
                return "ERROR: " + e.getMessage();
            }
        }
        StringBuilder sb = new StringBuilder();
        try {
            Process p = new ProcessBuilder("sh", "-c", command)
                    .redirectErrorStream(true)
                    .start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            p.waitFor();
        } catch (Exception e) {
            sb.append("ERROR: ").append(e.getMessage());
        }
        return sb.toString().trim();
    }

    @Override
    public void destroy() {
        System.exit(0);
    }
}
