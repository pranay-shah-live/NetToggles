package com.antidev.fivegtile;

import android.content.ComponentName;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;

/* JADX INFO: loaded from: /data/user/0/antigem.ai/files/usr/tmp/fivegtoggle/extracted/classes.dex */
public abstract class BaseSimTileService extends TileService {
    private static final String PREF_NAME = "tile_state";
    private final AtomicBoolean isExecuting = new AtomicBoolean(false);
    private SharedPreferences prefs;

    protected abstract int getIconResId();

    protected abstract String getPrefKey();

    protected abstract int getSlotIndex();

    protected abstract String getTag();

    protected abstract String getTileLabel();

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        this.prefs = getSharedPreferences(PREF_NAME, 0);
    }

    @Override // android.service.quicksettings.TileService
    public void onStartListening() {
        super.onStartListening();
        boolean zIsSimEnabledFast = SimHelper.isSimEnabledFast(this, getSlotIndex());
        this.prefs.edit().putBoolean(getPrefKey(), zIsSimEnabledFast).apply();
        updateTileUi(zIsSimEnabledFast);
    }

    @Override // android.service.quicksettings.TileService
    public void onStopListening() {
        super.onStopListening();
    }

    @Override // android.service.quicksettings.TileService
    public void onClick() {
        super.onClick();
        if (this.isExecuting.get()) {
            Log.w(getTag(), "SIM toggle in progress, debouncing click");
            return;
        }
        this.isExecuting.set(true);
        final boolean z = SimHelper.isSimEnabledFast(this, getSlotIndex()) ? false : true;
        this.prefs.edit().putBoolean(getPrefKey(), z).apply();
        updateTileUi(z);
        TileExecutor.execute(new Runnable() { // from class: com.antidev.fivegtile.BaseSimTileService.1
            /* JADX WARN: Multi-variable type inference failed */
            /* JADX WARN: Type inference failed for: r0v2, types: [java.util.concurrent.atomic.AtomicBoolean] */
            /* JADX WARN: Type inference failed for: r0v8, types: [java.util.concurrent.atomic.AtomicBoolean] */
            /* JADX WARN: Type inference failed for: r1v4, types: [java.util.concurrent.atomic.AtomicBoolean] */
            /* JADX WARN: Type inference failed for: r3v0, types: [boolean] */
            /* JADX WARN: Type inference failed for: r3v1 */
            /* JADX WARN: Type inference failed for: r3v10 */
            /* JADX WARN: Type inference failed for: r3v2, types: [java.lang.Class] */
            /* JADX WARN: Type inference failed for: r3v3, types: [boolean] */
            /* JADX WARN: Type inference failed for: r3v5 */
            /* JADX WARN: Type inference failed for: r3v6 */
            /* JADX WARN: Type inference failed for: r3v7, types: [java.lang.Class] */
            /* JADX WARN: Type inference failed for: r3v8 */
            /* JADX WARN: Type inference failed for: r3v9 */
            @Override // java.lang.Runnable
            public void run() {
                try {
                    SimHelper.setSimEnabled(BaseSimTileService.this, BaseSimTileService.this.getSlotIndex(), z);
                } catch (Exception e) {
                    Log.e(BaseSimTileService.this.getTag(), "Error setting SIM state", e);
                } finally {
                    BaseSimTileService.this.isExecuting.set(false);
                    try {
                        TileService.requestListeningState(BaseSimTileService.this, new ComponentName(BaseSimTileService.this, getClass()));
                    } catch (Exception e2) {
                    }
                }
            }
        });
    }

    private boolean getSavedState() {
        return this.prefs != null && this.prefs.getBoolean(getPrefKey(), true);
    }

    private boolean isAirplaneModeOn() {
        try {
            return Settings.Global.getInt(getContentResolver(), "airplane_mode_on", 0) != 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void updateTileUi(boolean z) {
        Tile qsTile = getQsTile();
        if (qsTile != null) {
            try {
                qsTile.setIcon(Icon.createWithResource(this, getIconResId()));
            } catch (Exception e) {
                Log.w(getTag(), "Failed to set tile icon", e);
            }
            qsTile.setLabel(getTileLabel());
            boolean zIsAirplaneModeOn = isAirplaneModeOn();
            if (zIsAirplaneModeOn) {
                qsTile.setState(1);
                if (Build.VERSION.SDK_INT >= 29) {
                    qsTile.setSubtitle("Airplane mode");
                }
            } else {
                qsTile.setState(z ? 2 : 1);
                if (Build.VERSION.SDK_INT >= 29) {
                    qsTile.setSubtitle(z ? "On" : "Off");
                }
            }
            qsTile.updateTile();
            Log.i(getTag(), "Tile UI updated: enabled=" + z + ", airplane=" + zIsAirplaneModeOn + ", state=" + qsTile.getState());
        }
    }
}
