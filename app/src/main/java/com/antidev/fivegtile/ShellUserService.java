package com.antidev.fivegtile;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class ShellUserService extends IShellService.Stub {
    @Override
    public String exec(String command) {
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
