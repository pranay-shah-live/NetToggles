package com.antidev.fivegtile;

import android.content.ComponentName;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.telephony.TelephonyManager;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;

/* JADX INFO: loaded from: /data/user/0/antigem.ai/files/usr/tmp/fivegtoggle/extracted/classes.dex */
public class FiveGTileService extends TileService {
    private static final String KEY_5G = "is_5g_enabled";
    private static final String MASK_4G = "01001101001110000111";
    private static final String MASK_5G = "11001101001110000111";
    private static final String PREF_NAME = "tile_state";
    private static final String TAG = "FiveGTile";
    private final AtomicBoolean isExecuting = new AtomicBoolean(false);
    private SharedPreferences prefs;

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        this.prefs = getSharedPreferences(PREF_NAME, 0);
    }

    @Override // android.service.quicksettings.TileService
    public void onStartListening() {
        super.onStartListening();
        final boolean cached = read5GStateFast();
        updateTileUi(cached);
        if (!this.isExecuting.get()) {
            TileExecutor.execute(new Runnable() { // from class: com.antidev.fivegtile.FiveGTileService.2
                @Override // java.lang.Runnable
                public void run() {
                    try {
                        String out = RishHelper.exec(FiveGTileService.this, "cmd phone get-allowed-network-types-for-users -s 0");
                        if (out != null && !out.trim().isEmpty()) {
                            final boolean actual = out.contains(FiveGTileService.MASK_5G) || out.contains("NR");
                            if (actual != cached) {
                                FiveGTileService.this.prefs.edit().putBoolean(FiveGTileService.KEY_5G, actual).apply();
                                new Handler(Looper.getMainLooper()).post(new Runnable() {
                                    @Override
                                    public void run() {
                                        FiveGTileService.this.updateTileUi(actual);
                                    }
                                });
                            }
                        }
                    } catch (Exception e) {
                        Log.w(FiveGTileService.TAG, "Failed to sync 5G state", e);
                    }
                }
            });
        }
    }

    @Override // android.service.quicksettings.TileService
    public void onClick() {
        super.onClick();
        if (this.isExecuting.get()) {
            Log.w(TAG, "Command in progress, debouncing click");
            return;
        }
        this.isExecuting.set(true);
        final boolean z = read5GStateFast() ? false : true;
        this.prefs.edit().putBoolean(KEY_5G, z).apply();
        updateTileUi(z);
        TileExecutor.execute(new Runnable() { // from class: com.antidev.fivegtile.FiveGTileService.1
            @Override // java.lang.Runnable
            public void run() {
                try {
                    String str = z ? FiveGTileService.MASK_5G : FiveGTileService.MASK_4G;
                    RishHelper.exec(FiveGTileService.this, "cmd phone set-allowed-network-types-for-users -s 0 " + str + "; cmd phone set-allowed-network-types-for-users -s 1 " + str + " 2>/dev/null");
                } catch (Exception e) {
                    Log.e(FiveGTileService.TAG, "Failed to toggle 5G", e);
                } finally {
                    FiveGTileService.this.isExecuting.set(false);
                    try {
                        TileService.requestListeningState(FiveGTileService.this, new ComponentName(FiveGTileService.this, (Class<?>) FiveGTileService.class));
                    } catch (Exception e2) {
                    }
                }
            }
        });
    }

    private boolean read5GStateFast() {
        return this.prefs != null && this.prefs.getBoolean(KEY_5G, false);
    }

    private void updateTileUi(boolean z) {
        Tile qsTile = getQsTile();
        if (qsTile != null) {
            try {
                qsTile.setIcon(Icon.createWithResource(this, R.drawable.ic_qs_5g));
            } catch (Exception e) {
                Log.w(TAG, "Failed to set tile icon", e);
            }
            qsTile.setLabel("5G");
            qsTile.setState(z ? 2 : 1);
            if (Build.VERSION.SDK_INT >= 29) {
                qsTile.setSubtitle(z ? "On" : "Off");
            }
            qsTile.updateTile();
            Log.i(TAG, "5G Tile UI updated: is5G=" + z + ", state=" + qsTile.getState());
        }
    }
}
