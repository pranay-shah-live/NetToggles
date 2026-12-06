package com.antidev.fivegtile;

/* JADX INFO: loaded from: /data/user/0/antigem.ai/files/usr/tmp/fivegtoggle/extracted/classes.dex */
public class Sim1TileService extends BaseSimTileService {
    @Override // com.antidev.fivegtile.BaseSimTileService
    protected int getSlotIndex() {
        return 0;
    }

    @Override // com.antidev.fivegtile.BaseSimTileService
    protected int getIconResId() {
        return R.drawable.ic_qs_sim1;
    }

    @Override // com.antidev.fivegtile.BaseSimTileService
    protected String getTileLabel() {
        return "SIM 1";
    }

    @Override // com.antidev.fivegtile.BaseSimTileService
    protected String getPrefKey() {
        return "is_sim1_enabled";
    }

    @Override // com.antidev.fivegtile.BaseSimTileService
    protected String getTag() {
        return "Sim1Tile";
    }
}
