.class public abstract Lcom/antidev/fivegtile/BaseSimTileService;
.super Landroid/service/quicksettings/TileService;
.source "BaseSimTileService.java"


# static fields
.field private static final PREF_NAME:Ljava/lang/String; = "tile_state"


# instance fields
.field private final isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

.field private prefs:Landroid/content/SharedPreferences;


# direct methods
.method public constructor <init>()V
    .locals 2

    .prologue
    .line 15
    invoke-direct {p0}, Landroid/service/quicksettings/TileService;-><init>()V

    .line 18
    new-instance v0, Ljava/util/concurrent/atomic/AtomicBoolean;

    const/4 v1, 0x0

    invoke-direct {v0, v1}, Ljava/util/concurrent/atomic/AtomicBoolean;-><init>(Z)V

    iput-object v0, p0, Lcom/antidev/fivegtile/BaseSimTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    return-void
.end method

.method static synthetic access$000(Lcom/antidev/fivegtile/BaseSimTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;
    .locals 1

    .prologue
    .line 15
    iget-object v0, p0, Lcom/antidev/fivegtile/BaseSimTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    return-object v0
.end method

.method private getSavedState()Z
    .locals 3

    .prologue
    const/4 v0, 0x1

    .line 83
    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService;->prefs:Landroid/content/SharedPreferences;

    if-eqz v1, :cond_0

    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService;->prefs:Landroid/content/SharedPreferences;

    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getPrefKey()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2, v0}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v1

    if-eqz v1, :cond_0

    :goto_0
    return v0

    :cond_0
    const/4 v0, 0x0

    goto :goto_0
.end method

.method private isAirplaneModeOn()Z
    .locals 4

    .prologue
    const/4 v0, 0x0

    .line 88
    :try_start_0
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v1

    const-string v2, "airplane_mode_on"

    const/4 v3, 0x0

    invoke-static {v1, v2, v3}, Landroid/provider/Settings$Global;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    move-result v1

    if-eqz v1, :cond_0

    const/4 v0, 0x1

    .line 90
    :cond_0
    :goto_0
    return v0

    .line 89
    :catch_0
    move-exception v1

    goto :goto_0
.end method

.method private updateTileUi(Z)V
    .locals 6

    .prologue
    const/16 v5, 0x1d

    const/4 v0, 0x1

    .line 95
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getQsTile()Landroid/service/quicksettings/Tile;

    move-result-object v2

    .line 96
    if-nez v2, :cond_0

    .line 121
    :goto_0
    return-void

    .line 99
    :cond_0
    :try_start_0
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getIconResId()I

    move-result v1

    invoke-static {p0, v1}, Landroid/graphics/drawable/Icon;->createWithResource(Landroid/content/Context;I)Landroid/graphics/drawable/Icon;

    move-result-object v1

    invoke-virtual {v2, v1}, Landroid/service/quicksettings/Tile;->setIcon(Landroid/graphics/drawable/Icon;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 104
    :goto_1
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getTileLabel()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v2, v1}, Landroid/service/quicksettings/Tile;->setLabel(Ljava/lang/CharSequence;)V

    .line 106
    invoke-direct {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->isAirplaneModeOn()Z

    move-result v1

    .line 107
    if-eqz v1, :cond_2

    .line 108
    invoke-virtual {v2, v0}, Landroid/service/quicksettings/Tile;->setState(I)V

    .line 109
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    if-lt v0, v5, :cond_1

    .line 110
    const-string v0, "Airplane mode"

    invoke-virtual {v2, v0}, Landroid/service/quicksettings/Tile;->setSubtitle(Ljava/lang/CharSequence;)V

    .line 119
    :cond_1
    :goto_2
    invoke-virtual {v2}, Landroid/service/quicksettings/Tile;->updateTile()V

    .line 120
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getTag()Ljava/lang/String;

    move-result-object v0

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    const-string v4, "Tile UI updated: enabled="

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, p1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v3

    const-string v4, ", airplane="

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3, v1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v3, ", state="

    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v2}, Landroid/service/quicksettings/Tile;->getState()I

    move-result v2

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v0, v1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    goto :goto_0

    .line 100
    :catch_0
    move-exception v1

    .line 101
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getTag()Ljava/lang/String;

    move-result-object v3

    const-string v4, "Failed to set tile icon"

    invoke-static {v3, v4, v1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    goto :goto_1

    .line 113
    :cond_2
    if-eqz p1, :cond_3

    const/4 v0, 0x2

    :cond_3
    invoke-virtual {v2, v0}, Landroid/service/quicksettings/Tile;->setState(I)V

    .line 114
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    if-lt v0, v5, :cond_1

    .line 115
    if-eqz p1, :cond_4

    const-string v0, "On"

    :goto_3
    invoke-virtual {v2, v0}, Landroid/service/quicksettings/Tile;->setSubtitle(Ljava/lang/CharSequence;)V

    goto :goto_2

    :cond_4
    const-string v0, "Off"

    goto :goto_3
.end method


# virtual methods
.method protected abstract getIconResId()I
.end method

.method protected abstract getPrefKey()Ljava/lang/String;
.end method

.method protected abstract getSlotIndex()I
.end method

.method protected abstract getTag()Ljava/lang/String;
.end method

.method protected abstract getTileLabel()Ljava/lang/String;
.end method

.method public onClick()V
    .locals 3

    .prologue
    const/4 v0, 0x1

    .line 50
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onClick()V

    .line 51
    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    invoke-virtual {v1}, Ljava/util/concurrent/atomic/AtomicBoolean;->get()Z

    move-result v1

    if-eqz v1, :cond_0

    .line 52
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getTag()Ljava/lang/String;

    move-result-object v0

    const-string v1, "SIM toggle in progress, debouncing click"

    invoke-static {v0, v1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 80
    :goto_0
    return-void

    .line 55
    :cond_0
    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    invoke-virtual {v1, v0}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 57
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getSlotIndex()I

    move-result v1

    invoke-static {p0, v1}, Lcom/antidev/fivegtile/SimHelper;->isSimEnabledFast(Landroid/content/Context;I)Z

    move-result v1

    .line 58
    if-nez v1, :cond_1

    .line 61
    :goto_1
    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService;->prefs:Landroid/content/SharedPreferences;

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getPrefKey()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2, v0}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 62
    invoke-direct {p0, v0}, Lcom/antidev/fivegtile/BaseSimTileService;->updateTileUi(Z)V

    .line 64
    new-instance v1, Lcom/antidev/fivegtile/BaseSimTileService$1;

    invoke-direct {v1, p0, v0}, Lcom/antidev/fivegtile/BaseSimTileService$1;-><init>(Lcom/antidev/fivegtile/BaseSimTileService;Z)V

    invoke-static {v1}, Lcom/antidev/fivegtile/TileExecutor;->execute(Ljava/lang/Runnable;)V

    goto :goto_0

    .line 58
    :cond_1
    const/4 v0, 0x0

    goto :goto_1
.end method

.method public onCreate()V
    .locals 2

    .prologue
    .line 29
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onCreate()V

    .line 30
    const-string v0, "tile_state"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Lcom/antidev/fivegtile/BaseSimTileService;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object v0

    iput-object v0, p0, Lcom/antidev/fivegtile/BaseSimTileService;->prefs:Landroid/content/SharedPreferences;

    .line 31
    return-void
.end method

.method public onStartListening()V
    .locals 3

    .prologue
    .line 35
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onStartListening()V

    .line 37
    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getSlotIndex()I

    move-result v0

    invoke-static {p0, v0}, Lcom/antidev/fivegtile/SimHelper;->isSimEnabledFast(Landroid/content/Context;I)Z

    move-result v0

    .line 38
    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService;->prefs:Landroid/content/SharedPreferences;

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-virtual {p0}, Lcom/antidev/fivegtile/BaseSimTileService;->getPrefKey()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v1, v2, v0}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 39
    invoke-direct {p0, v0}, Lcom/antidev/fivegtile/BaseSimTileService;->updateTileUi(Z)V

    .line 40
    return-void
.end method

.method public onStopListening()V
    .locals 0

    .prologue
    .line 44
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onStopListening()V

    .line 46
    return-void
.end method
