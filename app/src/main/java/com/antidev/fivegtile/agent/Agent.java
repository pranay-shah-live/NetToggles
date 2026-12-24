package com.antidev.fivegtile.agent;

import android.net.Credentials;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Phone control engine. Runs as the shell user in its own process, separate from the NetToggle app:
 *
 *   CLASSPATH=<NetToggle apk> app_process / com.antidev.fivegtile.agent.Agent
 *
 * It starts only when a client asks and exits when idle, so it costs nothing between tasks. Clients talk JSON
 * lines over the abstract socket "nettoggle_agent" (reach it with adb forward). Only shell and root may connect.
 */
public final class Agent {
    static final String TAG = "NetToggleAgent";
    static final String SOCKET = "nettoggle_agent";
    static final int VERSION = 1;
    private static final long EXIT_AFTER_MS = 10 * 60_000L;
    private static final long UI_RELEASE_AFTER_MS = 60_000L;
    private static final long SCREEN_OFF_AFTER_MS = 3 * 60_000L;

    private static volatile long lastUse = SystemClock.elapsedRealtime();
    private static final AtomicInteger busy = new AtomicInteger();
    private static Handler main;

    private Agent() {}

    public static void main(String[] args) {
        Looper.prepareMainLooper();
        main = new Handler(Looper.getMainLooper());
        final LocalServerSocket server;
        try {
            server = new LocalServerSocket(SOCKET);
        } catch (IOException e) {
            System.exit(0); // another engine already serves
            return;
        }
        Env.init();
        Thread accept = new Thread(() -> {
            while (true) {
                try {
                    LocalSocket client = server.accept(); // blocks: no CPU while waiting
                    new Thread(() -> serve(client), "client").start();
                } catch (IOException e) {
                    Log.w(TAG, "accept failed", e);
                    System.exit(1);
                }
            }
        }, "accept");
        accept.start();
        main.postDelayed(Agent::checkIdle, UI_RELEASE_AFTER_MS);
        Looper.loop();
    }

    /** One timer, re-armed for the next deadline instead of ticking. */
    private static void checkIdle() {
        long idle = busy.get() > 0 ? 0 : SystemClock.elapsedRealtime() - lastUse;
        long next = UI_RELEASE_AFTER_MS;
        if (idle >= UI_RELEASE_AFTER_MS) {
            Ui.release();
            Phone.release();
            next = SCREEN_OFF_AFTER_MS;
        }
        if (idle >= SCREEN_OFF_AFTER_MS) { // apps on it would keep running
            VScreen.stop();
            next = EXIT_AFTER_MS;
        }
        if (idle >= EXIT_AFTER_MS) {
            if (!Phone.torchHeld()) { // the torch turns off if its process exits
                System.exit(0);
            }
            next = idle + EXIT_AFTER_MS;
        }
        main.postDelayed(Agent::checkIdle, Math.max(next - idle, 1000));
    }

    private static void serve(LocalSocket client) {
        try (LocalSocket socket = client) {
            Credentials peer = socket.getPeerCredentials();
            if (peer.getUid() != 2000 && peer.getUid() != 0) {
                return;
            }
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            OutputStream out = socket.getOutputStream();
            String line;
            while ((line = in.readLine()) != null) {
                busy.incrementAndGet();
                String reply;
                try {
                    reply = handle(line);
                } finally {
                    busy.decrementAndGet();
                    lastUse = SystemClock.elapsedRealtime();
                }
                out.write((reply + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
        } catch (IOException e) {
            Log.i(TAG, "client gone: " + e.getMessage());
        }
    }

    private static String handle(String line) {
        JSONObject reply = new JSONObject();
        try {
            try {
                JSONObject request = new JSONObject(line);
                Object result = run(request.getString("op"), request);
                reply.put("ok", true).put("result", result == null ? JSONObject.NULL : result);
            } catch (Throwable t) {
                reply = new JSONObject().put("ok", false).put("error", message(t));
            }
        } catch (org.json.JSONException impossible) {
            return "{\"ok\":false,\"error\":\"json\"}";
        }
        return reply.toString();
    }

    static String message(Throwable t) {
        while (t instanceof InvocationTargetException && t.getCause() != null) {
            t = t.getCause();
        }
        if (!(t instanceof Fail)) {
            Log.w(TAG, "op failed", t);
            return t.getClass().getSimpleName() + ": " + t.getMessage();
        }
        return t.getMessage();
    }

    /** An expected failure whose message is meant for the caller. */
    static final class Fail extends RuntimeException {
        Fail(String message) {
            super(message);
        }
    }

    static Object run(String op, JSONObject a) throws Throwable {
        switch (op) {
            case "ping":
                return new JSONObject().put("version", VERSION).put("uid", android.os.Process.myUid());
            case "exit":
                main.postDelayed(() -> {
                    VScreen.stop();
                    System.exit(0);
                }, 100);
                return "Engine stopping.";
            case "shell":
                return Env.sh(a.getString("command"));
            case "batch":
                return batch(a.getJSONArray("steps"));
            default:
                Object result = Phone.run(op, a);
                if (result == Phone.UNKNOWN) {
                    result = Ui.run(op, a);
                }
                if (result == Phone.UNKNOWN) {
                    throw new Fail("Unknown op " + op);
                }
                return result;
        }
    }

    /** Runs the steps here on the phone, one after the other; stops at the first failure. */
    private static JSONArray batch(JSONArray steps) throws Exception {
        JSONArray results = new JSONArray();
        for (int i = 0; i < steps.length(); i++) {
            JSONObject step = steps.getJSONObject(i);
            long start = SystemClock.elapsedRealtime();
            JSONObject entry = new JSONObject().put("op", step.optString("op"));
            try {
                Object r = run(step.getString("op"), step);
                entry.put("ok", true).put("result", r == null ? JSONObject.NULL : r);
            } catch (Throwable t) {
                entry.put("ok", false).put("error", message(t));
            }
            results.put(entry.put("ms", SystemClock.elapsedRealtime() - start));
            if (!entry.getBoolean("ok")) {
                break;
            }
        }
        return results;
    }
}
