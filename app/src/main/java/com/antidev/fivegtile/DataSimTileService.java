package com.antidev.fivegtile;

import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.telephony.SubscriptionManager;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;

public class DataSimTileService extends TileService {
    private static final String TAG = "DataSimTile";
    private final AtomicBoolean isExecuting = new AtomicBoolean(false);

    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTileUi(getCurrentDataSlot());
    }

    @Override
    public void onClick() {
        super.onClick();
        if (this.isExecuting.get()) {
            return;
        }
        this.isExecuting.set(true);
        final int currentSlot = getCurrentDataSlot();
        final int targetSlot = currentSlot == 0 ? 1 : 0;
        updateTileUi(targetSlot);

        TileExecutor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    int targetSubId = SimHelper.getSubId(DataSimTileService.this, targetSlot);
                    String res = RishHelper.exec(DataSimTileService.this, "set-default-data-sub-id " + targetSubId);
                    RishHelper.exec(DataSimTileService.this, "svc data enable");
                    Log.i(TAG, "Switched default data SIM to slot=" + targetSlot + " subId=" + targetSubId + " res=" + res);
                } catch (Exception e) {
                    Log.e(TAG, "Failed to switch default data SIM", e);
                } finally {
                    DataSimTileService.this.isExecuting.set(false);
                }
            }
        });
    }

    private int getCurrentDataSlot() {
        if (Build.VERSION.SDK_INT >= 24) {
            int defaultSubId = SubscriptionManager.getDefaultDataSubscriptionId();
            int sub0 = SimHelper.getSubId(this, 0);
            int sub1 = SimHelper.getSubId(this, 1);
            if (defaultSubId == sub1) return 1;
            if (defaultSubId == sub0) return 0;
        }
        return 0;
    }

    private void updateTileUi(int slot) {
        Tile qsTile = getQsTile();
        if (qsTile != null) {
            try {
                qsTile.setIcon(Icon.createWithResource(this, R.drawable.ic_qs_data_sim));
            } catch (Exception ignored) {
            }
            qsTile.setLabel("Data SIM");
            qsTile.setState(Tile.STATE_ACTIVE);
            if (Build.VERSION.SDK_INT >= 29) {
                qsTile.setSubtitle(slot == 0 ? "SIM 1" : "SIM 2");
            }
            qsTile.updateTile();
        }
    }
}
