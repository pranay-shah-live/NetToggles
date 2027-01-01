package com.antidev.fivegtile;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.quicksettings.TileService;
import android.util.Log;

/**
 * Coordinates Wi-Fi-driven automation for SIM 2, Default Data SIM, Mobile Data, and 5G.
 */
public class WifiAutomationManager {
    private static final String TAG = "WifiAutomation";
    public static final String PREF_NAME = "tile_state";
    public static final String KEY_WIFI_AWARE_5G = "wifi_aware_5g";
    public static final String KEY_5G = "is_5g_enabled";
    private static final String KEY_DATA = "is_data_enabled";
    private static final String KEY_SIM2 = "is_sim2_enabled";

    private static final String MASK_4G = "01001101001110000111";
    private static final String MASK_5G = "11001101001110000111";
    private static final long DEBOUNCE_MS = 4000L;
    private static final long WAKELOCK_TIMEOUT_MS = 15000L;

    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static ConnectivityManager.NetworkCallback wifiCallback;
    private static PowerManager.WakeLock transitionWakeLock;
    private static Runnable pendingRunnable;
    private static Boolean lastAppliedWifiState = null;

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_WIFI_AWARE_5G, false);
    }

    public static synchronized void register(final Context rawContext) {
        final Context context = rawContext.getApplicationContext();
        registerInProcessCallback(context);
        WifiAutomationService.start(context);
    }

    public static synchronized void registerInProcessCallback(final Context rawContext) {
        if (wifiCallback != null) return;
        final Context context = rawContext.getApplicationContext();
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return;

        NetworkRequest req = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        wifiCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                scheduleStateChange(context, true);
            }

            @Override
            public void onLost(Network network) {
                scheduleStateChange(context, false);
            }
        };
        try {
            cm.registerNetworkCallback(req, wifiCallback);
        } catch (Exception e) {
            Log.w(TAG, "Failed to register in-process NetworkCallback", e);
            wifiCallback = null;
        }
    }

    public static synchronized void unregisterInProcessCallback(Context rawContext) {
        if (wifiCallback == null) return;
        Context context = rawContext.getApplicationContext();
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            try {
                cm.unregisterNetworkCallback(wifiCallback);
            } catch (Exception ignored) {
            }
        }
        wifiCallback = null;
    }

    public static synchronized void unregister(Context rawContext) {
        Context context = rawContext.getApplicationContext();
        if (pendingRunnable != null) {
            mainHandler.removeCallbacks(pendingRunnable);
            pendingRunnable = null;
        }
        releaseWakeLock();
        lastAppliedWifiState = null;

        unregisterInProcessCallback(context);
        WifiAutomationService.stop(context);
    }

    private static synchronized void acquireWakeLock(Context context) {
        if (transitionWakeLock == null) {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                transitionWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NetToggle:WifiTransition");
                transitionWakeLock.setReferenceCounted(false);
            }
        }
        if (transitionWakeLock != null) {
            try {
                transitionWakeLock.acquire(WAKELOCK_TIMEOUT_MS);
            } catch (Exception e) {
                Log.w(TAG, "Failed to acquire transition WakeLock", e);
            }
        }
    }

    private static synchronized void releaseWakeLock() {
        if (transitionWakeLock != null && transitionWakeLock.isHeld()) {
            try {
                transitionWakeLock.release();
            } catch (Exception ignored) {
            }
        }
    }

    public static synchronized void scheduleStateChange(final Context rawContext, final boolean wifiConnected) {
        final Context context = rawContext.getApplicationContext();
        if (!isEnabled(context)) return;

        if (pendingRunnable != null) {
            mainHandler.removeCallbacks(pendingRunnable);
        }
        acquireWakeLock(context);
        pendingRunnable = new Runnable() {
            @Override
            public void run() {
                TileExecutor.execute(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (!isEnabled(context)) return;
                            boolean actualWifi = isWifiConnected(context);
                            if (actualWifi != wifiConnected) {
                                Log.d(TAG, "Skipping stale event; expected=" + wifiConnected + " actual=" + actualWifi);
                                return;
                            }
                            if (lastAppliedWifiState != null && lastAppliedWifiState == actualWifi) {
                                return;
                            }
                            if (actualWifi) {
                                applyWifiConnected(context);
                            } else {
                                applyWifiDisconnected(context);
                            }
                            lastAppliedWifiState = actualWifi;
                        } finally {
                            releaseWakeLock();
                        }
                    }
                });
            }
        };
        mainHandler.postDelayed(pendingRunnable, DEBOUNCE_MS);
    }

    public static boolean isWifiConnected(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        try {
            Network[] networks = cm.getAllNetworks();
            for (Network net : networks) {
                NetworkCapabilities caps = cm.getNetworkCapabilities(net);
                if (caps != null
                        && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                        && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    return true;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to check Wi-Fi state", e);
        }
        return false;
    }

    private static void applyWifiConnected(Context context) {
        Log.i(TAG, "Applying Wi-Fi connected state");
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        // Persist both subIds before disabling SIM 2.
        SimHelper.getSubId(context, 0);
        int subId1 = SimHelper.getSubId(context, 1);

        if (SimHelper.getDefaultDataSlot(context) != 0) {
            SimHelper.setDefaultDataSim(context, 0);
        }

        StringBuilder cmd = new StringBuilder();
        appendCmd(cmd, build5GCmd(context, false));
        editor.putBoolean(KEY_5G, false);
        if (SimHelper.isSimEnabledFast(context, 1)) {
            appendCmd(cmd, "service call isub 46 i32 0 i32 " + subId1);
            editor.putBoolean(KEY_SIM2, false);
        }
        editor.apply();

        if (cmd.length() > 0) {
            RishHelper.exec(context, cmd.toString());
        }
        refreshTiles(context, Sim2TileService.class, FiveGTileService.class, DataSimTileService.class);
    }

    private static void applyWifiDisconnected(Context context) {
        Log.i(TAG, "Applying Wi-Fi disconnected state");
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        if (!SimHelper.isSimEnabledFast(context, 1)) {
            SimHelper.setSimEnabled(context, 1, true);
            editor.putBoolean(KEY_SIM2, true).apply();
            waitForSim2Active(context);
        }

        if (SimHelper.getDefaultDataSlot(context) != 1) {
            SimHelper.setDefaultDataSim(context, 1);
        }

        StringBuilder cmd = new StringBuilder();
        appendCmd(cmd, "svc data enable");
        editor.putBoolean(KEY_DATA, true);
        editor.putBoolean(KEY_5G, true);
        editor.apply();

        if (cmd.length() > 0) {
            RishHelper.exec(context, cmd.toString());
        }

        // Apply 5G last, after SIM 2 and the data SIM have settled. The modem can reset
        // the allowed network types when a SIM is enabled or becomes the data SIM, which
        // left the connection on 4G. Re-apply once more after a short delay to be sure.
        RishHelper.exec(context, build5GCmd(context, true));
        try {
            Thread.sleep(2000L);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        RishHelper.exec(context, build5GCmd(context, true));

        refreshTiles(context, Sim2TileService.class, DataTileService.class, FiveGTileService.class, DataSimTileService.class);
    }

    private static void waitForSim2Active(Context context) {
        for (int i = 0; i < 10; i++) {
            if (SimHelper.isSimEnabledFast(context, 1)) {
                SimHelper.getSubId(context, 1);
                return;
            }
            try {
                Thread.sleep(500L);
            } catch (InterruptedException ignored) {
                return;
            }
        }
    }

    public static void apply5G(final Context rawContext, final boolean enable5G) {
        final Context context = rawContext.getApplicationContext();
        TileExecutor.execute(new Runnable() {
            @Override
            public void run() {
                RishHelper.exec(context, build5GCmd(context, enable5G));
                context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                        .edit().putBoolean(KEY_5G, enable5G).apply();
                refreshTiles(context, FiveGTileService.class);
            }
        });
    }

    public static String build5GCmd(Context context, boolean enable5G) {
        String mask = enable5G ? MASK_5G : MASK_4G;
        return "cmd phone set-allowed-network-types-for-users -s 0 " + mask
                + "; cmd phone set-allowed-network-types-for-users -s 1 " + mask + " 2>/dev/null";
    }

    public static Boolean query5GState(Context context) {
        int dataSlot = SimHelper.getDefaultDataSlot(context);
        String out = RishHelper.exec(context, "cmd phone get-allowed-network-types-for-users -s " + dataSlot);
        if (out != null && !out.trim().isEmpty()
                && !out.contains("No valid subscription")
                && !out.contains("not a valid SLOT_ID")) {
            return out.contains(MASK_5G) || out.contains("NR");
        }
        return null;
    }

    private static void appendCmd(StringBuilder sb, String part) {
        if (sb.length() > 0) {
            sb.append("; ");
        }
        sb.append(part);
    }

    private static void refreshTiles(Context context, Class<?>... serviceClasses) {
        for (Class<?> cls : serviceClasses) {
            try {
                TileService.requestListeningState(context, new ComponentName(context, cls));
            } catch (Exception ignored) {
            }
        }
    }
}
