package com.antidev.fivegtile;

/* JADX INFO: loaded from: /data/user/0/antigem.ai/files/usr/tmp/fivegtoggle/extracted/classes.dex */
public class Sim2TileService extends BaseSimTileService {
    @Override // com.antidev.fivegtile.BaseSimTileService
    protected int getSlotIndex() {
        return 1;
    }

    @Override // com.antidev.fivegtile.BaseSimTileService
    protected int getIconResId() {
        return R.drawable.ic_qs_sim2;
    }

    @Override // com.antidev.fivegtile.BaseSimTileService
    protected String getTileLabel() {
        return "SIM 2";
    }

    @Override // com.antidev.fivegtile.BaseSimTileService
    protected String getPrefKey() {
        return "is_sim2_enabled";
    }

    @Override // com.antidev.fivegtile.BaseSimTileService
    protected String getTag() {
        return "Sim2Tile";
    }
}
