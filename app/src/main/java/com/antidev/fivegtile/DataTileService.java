package com.antidev.fivegtile;

import android.content.ComponentName;
import android.content.SharedPreferences;
import android.database.ContentObserver;
import android.graphics.drawable.Icon;
import android.net.Uri;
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
public class DataTileService extends TileService {
    private static final String KEY_DATA = "is_data_enabled";
    private static final String PREF_NAME = "tile_state";
    private static final String TAG = "DataTile";
    private ContentObserver ephemeralObserver;
    private SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean isExecuting = new AtomicBoolean(false);

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        this.prefs = getSharedPreferences(PREF_NAME, 0);
    }

    @Override // android.service.quicksettings.TileService
    public void onStartListening() {
        super.onStartListening();
        boolean dataStateFast = readDataStateFast();
        this.prefs.edit().putBoolean(KEY_DATA, dataStateFast).apply();
        updateTileUi(dataStateFast);
        if (this.ephemeralObserver == null) {
            this.ephemeralObserver = new ContentObserver(this.mainHandler) { // from class: com.antidev.fivegtile.DataTileService.1
                @Override // android.database.ContentObserver
                public void onChange(boolean z, Uri uri) {
                    super.onChange(z, uri);
                    boolean dataStateFast2 = DataTileService.this.readDataStateFast();
                    DataTileService.this.prefs.edit().putBoolean(DataTileService.KEY_DATA, dataStateFast2).apply();
                    DataTileService.this.updateTileUi(dataStateFast2);
                }
            };
            try {
                getContentResolver().registerContentObserver(Settings.Global.getUriFor("mobile_data"), false, this.ephemeralObserver);
            } catch (Exception e) {
            }
        }
    }

    @Override // android.service.quicksettings.TileService
    public void onStopListening() {
        super.onStopListening();
        if (this.ephemeralObserver != null) {
            try {
                getContentResolver().unregisterContentObserver(this.ephemeralObserver);
            } catch (Exception e) {
            }
            this.ephemeralObserver = null;
        }
    }

    @Override // android.service.quicksettings.TileService
    public void onClick() {
        super.onClick();
        if (this.isExecuting.get()) {
            Log.w(TAG, "Data toggle in progress, ignoring click");
            return;
        }
        this.isExecuting.set(true);
        final boolean z = readDataStateFast() ? false : true;
        this.prefs.edit().putBoolean(KEY_DATA, z).apply();
        updateTileUi(z);
        TileExecutor.execute(new Runnable() { // from class: com.antidev.fivegtile.DataTileService.2
            /* JADX WARN: Multi-variable type inference failed */
            /* JADX WARN: Type inference failed for: r0v10, types: [java.util.concurrent.atomic.AtomicBoolean] */
            /* JADX WARN: Type inference failed for: r0v2, types: [java.util.concurrent.atomic.AtomicBoolean] */
            /* JADX WARN: Type inference failed for: r1v3, types: [java.util.concurrent.atomic.AtomicBoolean] */
            /* JADX WARN: Type inference failed for: r3v0, types: [boolean] */
            /* JADX WARN: Type inference failed for: r3v1 */
            /* JADX WARN: Type inference failed for: r3v10 */
            /* JADX WARN: Type inference failed for: r3v2, types: [java.lang.Class, java.lang.Class<com.antidev.fivegtile.DataTileService>] */
            /* JADX WARN: Type inference failed for: r3v3, types: [boolean] */
            /* JADX WARN: Type inference failed for: r3v5 */
            /* JADX WARN: Type inference failed for: r3v6 */
            /* JADX WARN: Type inference failed for: r3v7, types: [java.lang.Class, java.lang.Class<com.antidev.fivegtile.DataTileService>] */
            /* JADX WARN: Type inference failed for: r3v8 */
            /* JADX WARN: Type inference failed for: r3v9 */
            @Override // java.lang.Runnable
            public void run() {
                try {
                    RishHelper.exec(DataTileService.this, z ? "svc data enable" : "svc data disable");
                } catch (Exception e) {
                    Log.e(DataTileService.TAG, "Failed to toggle data", e);
                } finally {
                    DataTileService.this.isExecuting.set(false);
                    try {
                        TileService.requestListeningState(DataTileService.this, new ComponentName(DataTileService.this, (Class<?>) DataTileService.class));
                    } catch (Exception e2) {
                    }
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean readDataStateFast() {
        try {
            int i = Settings.Global.getInt(getContentResolver(), "mobile_data", -1);
            if (i == 1) {
                return true;
            }
            if (i == 0) {
                return false;
            }
            try {
                TelephonyManager telephonyManager = (TelephonyManager) getSystemService("phone");
                if (telephonyManager != null) {
                    return telephonyManager.isDataEnabled();
                }
            } catch (Exception e) {
            }
            return this.prefs != null && this.prefs.getBoolean(KEY_DATA, true);
        } catch (Exception e2) {
            return this.prefs != null && this.prefs.getBoolean(KEY_DATA, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateTileUi(boolean z) {
        Tile qsTile = getQsTile();
        if (qsTile != null) {
            try {
                qsTile.setIcon(Icon.createWithResource(this, R.drawable.ic_qs_data));
            } catch (Exception e) {
                Log.w(TAG, "Failed to set tile icon", e);
            }
            qsTile.setLabel("Mobile data");
            qsTile.setState(z ? 2 : 1);
            if (Build.VERSION.SDK_INT >= 29) {
                qsTile.setSubtitle(z ? "On" : "Off");
            }
            qsTile.updateTile();
            Log.i(TAG, "Data tile UI updated: enabled=" + z + ", state=" + qsTile.getState());
        }
    }
}
