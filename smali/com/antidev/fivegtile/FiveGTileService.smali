.class public Lcom/antidev/fivegtile/FiveGTileService;
.super Landroid/service/quicksettings/TileService;
.source "FiveGTileService.java"


# static fields
.field private static final KEY_5G:Ljava/lang/String; = "is_5g_enabled"

.field private static final MASK_4G:Ljava/lang/String; = "01001101001110000111"

.field private static final MASK_5G:Ljava/lang/String; = "11001101001110000111"

.field private static final PREF_NAME:Ljava/lang/String; = "tile_state"

.field private static final TAG:Ljava/lang/String; = "FiveGTile"


# instance fields
.field private final isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

.field private prefs:Landroid/content/SharedPreferences;


# direct methods
.method public constructor <init>()V
    .locals 2

    .prologue
    .line 15
    invoke-direct {p0}, Landroid/service/quicksettings/TileService;-><init>()V

    .line 24
    new-instance v0, Ljava/util/concurrent/atomic/AtomicBoolean;

    const/4 v1, 0x0

    invoke-direct {v0, v1}, Ljava/util/concurrent/atomic/AtomicBoolean;-><init>(Z)V

    iput-object v0, p0, Lcom/antidev/fivegtile/FiveGTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    return-void
.end method

.method static synthetic access$000(Lcom/antidev/fivegtile/FiveGTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;
    .locals 1

    .prologue
    .line 15
    iget-object v0, p0, Lcom/antidev/fivegtile/FiveGTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    return-object v0
.end method

.method private read5GStateFast()Z
    .locals 4

    .prologue
    const/4 v0, 0x1

    const/4 v1, 0x0

    .line 82
    :try_start_0
    invoke-virtual {p0}, Lcom/antidev/fivegtile/FiveGTileService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v2

    const-string v3, "preferred_network_mode"

    invoke-static {v2, v3}, Landroid/provider/Settings$Global;->getString(Landroid/content/ContentResolver;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    .line 83
    if-eqz v2, :cond_2

    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_2

    .line 84
    const-string v3, ","

    invoke-virtual {v2, v3}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v2

    const/4 v3, 0x0

    aget-object v2, v2, v3

    invoke-virtual {v2}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v2

    .line 85
    invoke-static {v2}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    move-result v2

    .line 87
    const/16 v3, 0x17

    if-lt v2, v3, :cond_1

    .line 91
    :cond_0
    :goto_0
    return v0

    :cond_1
    move v0, v1

    .line 87
    goto :goto_0

    .line 89
    :catch_0
    move-exception v2

    .line 91
    :cond_2
    iget-object v2, p0, Lcom/antidev/fivegtile/FiveGTileService;->prefs:Landroid/content/SharedPreferences;

    if-eqz v2, :cond_3

    iget-object v2, p0, Lcom/antidev/fivegtile/FiveGTileService;->prefs:Landroid/content/SharedPreferences;

    const-string v3, "is_5g_enabled"

    invoke-interface {v2, v3, v1}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v2

    if-nez v2, :cond_0

    :cond_3
    move v0, v1

    goto :goto_0
.end method

.method private updateTileUi(Z)V
    .locals 4

    .prologue
    .line 95
    invoke-virtual {p0}, Lcom/antidev/fivegtile/FiveGTileService;->getQsTile()Landroid/service/quicksettings/Tile;

    move-result-object v1

    .line 96
    if-nez v1, :cond_0

    .line 113
    :goto_0
    return-void

    .line 99
    :cond_0
    const/high16 v0, 0x7f020000

    :try_start_0
    invoke-static {p0, v0}, Landroid/graphics/drawable/Icon;->createWithResource(Landroid/content/Context;I)Landroid/graphics/drawable/Icon;

    move-result-object v0

    invoke-virtual {v1, v0}, Landroid/service/quicksettings/Tile;->setIcon(Landroid/graphics/drawable/Icon;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 104
    :goto_1
    const-string v0, "5G"

    invoke-virtual {v1, v0}, Landroid/service/quicksettings/Tile;->setLabel(Ljava/lang/CharSequence;)V

    .line 105
    if-eqz p1, :cond_2

    const/4 v0, 0x2

    :goto_2
    invoke-virtual {v1, v0}, Landroid/service/quicksettings/Tile;->setState(I)V

    .line 107
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1d

    if-lt v0, v2, :cond_1

    .line 108
    if-eqz p1, :cond_3

    const-string v0, "On"

    :goto_3
    invoke-virtual {v1, v0}, Landroid/service/quicksettings/Tile;->setSubtitle(Ljava/lang/CharSequence;)V

    .line 111
    :cond_1
    invoke-virtual {v1}, Landroid/service/quicksettings/Tile;->updateTile()V

    .line 112
    const-string v0, "FiveGTile"

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "5G Tile UI updated: is5G="

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v2

    const-string v3, ", state="

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v1}, Landroid/service/quicksettings/Tile;->getState()I

    move-result v1

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v0, v1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    goto :goto_0

    .line 100
    :catch_0
    move-exception v0

    .line 101
    const-string v2, "FiveGTile"

    const-string v3, "Failed to set tile icon"

    invoke-static {v2, v3, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    goto :goto_1

    .line 105
    :cond_2
    const/4 v0, 0x1

    goto :goto_2

    .line 108
    :cond_3
    const-string v0, "Off"

    goto :goto_3
.end method


# virtual methods
.method public onClick()V
    .locals 3

    .prologue
    const/4 v0, 0x1

    .line 44
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onClick()V

    .line 45
    iget-object v1, p0, Lcom/antidev/fivegtile/FiveGTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    invoke-virtual {v1}, Ljava/util/concurrent/atomic/AtomicBoolean;->get()Z

    move-result v1

    if-eqz v1, :cond_0

    .line 46
    const-string v0, "FiveGTile"

    const-string v1, "Command in progress, debouncing click"

    invoke-static {v0, v1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 77
    :goto_0
    return-void

    .line 49
    :cond_0
    iget-object v1, p0, Lcom/antidev/fivegtile/FiveGTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    invoke-virtual {v1, v0}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 51
    invoke-direct {p0}, Lcom/antidev/fivegtile/FiveGTileService;->read5GStateFast()Z

    move-result v1

    .line 52
    if-nez v1, :cond_1

    .line 55
    :goto_1
    iget-object v1, p0, Lcom/antidev/fivegtile/FiveGTileService;->prefs:Landroid/content/SharedPreferences;

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const-string v2, "is_5g_enabled"

    invoke-interface {v1, v2, v0}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 56
    invoke-direct {p0, v0}, Lcom/antidev/fivegtile/FiveGTileService;->updateTileUi(Z)V

    .line 58
    new-instance v1, Lcom/antidev/fivegtile/FiveGTileService$1;

    invoke-direct {v1, p0, v0}, Lcom/antidev/fivegtile/FiveGTileService$1;-><init>(Lcom/antidev/fivegtile/FiveGTileService;Z)V

    invoke-static {v1}, Lcom/antidev/fivegtile/TileExecutor;->execute(Ljava/lang/Runnable;)V

    goto :goto_0

    .line 52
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

    invoke-virtual {p0, v0, v1}, Lcom/antidev/fivegtile/FiveGTileService;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object v0

    iput-object v0, p0, Lcom/antidev/fivegtile/FiveGTileService;->prefs:Landroid/content/SharedPreferences;

    .line 31
    return-void
.end method

.method public onStartListening()V
    .locals 3

    .prologue
    .line 35
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onStartListening()V

    .line 37
    invoke-direct {p0}, Lcom/antidev/fivegtile/FiveGTileService;->read5GStateFast()Z

    move-result v0

    .line 38
    iget-object v1, p0, Lcom/antidev/fivegtile/FiveGTileService;->prefs:Landroid/content/SharedPreferences;

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const-string v2, "is_5g_enabled"

    invoke-interface {v1, v2, v0}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 39
    invoke-direct {p0, v0}, Lcom/antidev/fivegtile/FiveGTileService;->updateTileUi(Z)V

    .line 40
    return-void
.end method
