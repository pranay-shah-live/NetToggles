.class public Lcom/antidev/fivegtile/Sim2TileService;
.super Lcom/antidev/fivegtile/BaseSimTileService;
.source "Sim2TileService.java"


# direct methods
.method public constructor <init>()V
    .locals 0

    .prologue
    .line 3
    invoke-direct {p0}, Lcom/antidev/fivegtile/BaseSimTileService;-><init>()V

    return-void
.end method


# virtual methods
.method protected getIconResId()I
    .locals 1

    .prologue
    .line 11
    const v0, 0x7f020003

    return v0
.end method

.method protected getPrefKey()Ljava/lang/String;
    .locals 1

    .prologue
    .line 21
    const-string v0, "is_sim2_enabled"

    return-object v0
.end method

.method protected getSlotIndex()I
    .locals 1

    .prologue
    .line 6
    const/4 v0, 0x1

    return v0
.end method

.method protected getTag()Ljava/lang/String;
    .locals 1

    .prologue
    .line 26
    const-string v0, "Sim2Tile"

    return-object v0
.end method

.method protected getTileLabel()Ljava/lang/String;
    .locals 1

    .prologue
    .line 16
    const-string v0, "SIM 2"

    return-object v0
.end method
