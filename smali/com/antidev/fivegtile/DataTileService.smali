.class public Lcom/antidev/fivegtile/DataTileService;
.super Landroid/service/quicksettings/TileService;
.source "DataTileService.java"


# static fields
.field private static final KEY_DATA:Ljava/lang/String; = "is_data_enabled"

.field private static final PREF_NAME:Ljava/lang/String; = "tile_state"

.field private static final TAG:Ljava/lang/String; = "DataTile"


# instance fields
.field private ephemeralObserver:Landroid/database/ContentObserver;

.field private final isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

.field private final mainHandler:Landroid/os/Handler;

.field private prefs:Landroid/content/SharedPreferences;


# direct methods
.method public constructor <init>()V
    .locals 2

    .prologue
    .line 20
    invoke-direct {p0}, Landroid/service/quicksettings/TileService;-><init>()V

    .line 25
    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->mainHandler:Landroid/os/Handler;

    .line 26
    new-instance v0, Ljava/util/concurrent/atomic/AtomicBoolean;

    const/4 v1, 0x0

    invoke-direct {v0, v1}, Ljava/util/concurrent/atomic/AtomicBoolean;-><init>(Z)V

    iput-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    return-void
.end method

.method static synthetic access$000(Lcom/antidev/fivegtile/DataTileService;)Z
    .locals 1

    .prologue
    .line 20
    invoke-direct {p0}, Lcom/antidev/fivegtile/DataTileService;->readDataStateFast()Z

    move-result v0

    return v0
.end method

.method static synthetic access$100(Lcom/antidev/fivegtile/DataTileService;)Landroid/content/SharedPreferences;
    .locals 1

    .prologue
    .line 20
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->prefs:Landroid/content/SharedPreferences;

    return-object v0
.end method

.method static synthetic access$200(Lcom/antidev/fivegtile/DataTileService;Z)V
    .locals 0

    .prologue
    .line 20
    invoke-direct {p0, p1}, Lcom/antidev/fivegtile/DataTileService;->updateTileUi(Z)V

    return-void
.end method

.method static synthetic access$300(Lcom/antidev/fivegtile/DataTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;
    .locals 1

    .prologue
    .line 20
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    return-object v0
.end method

.method private readDataStateFast()Z
    .locals 5

    .prologue
    const/4 v2, 0x0

    const/4 v1, 0x1

    .line 112
    :try_start_0
    invoke-virtual {p0}, Lcom/antidev/fivegtile/DataTileService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v0

    const-string v3, "mobile_data"

    const/4 v4, -0x1

    invoke-static {v0, v3, v4}, Landroid/provider/Settings$Global;->getInt(Landroid/content/ContentResolver;Ljava/lang/String;I)I
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    move-result v0

    .line 113
    if-ne v0, v1, :cond_0

    .line 125
    :goto_0
    return v1

    .line 114
    :cond_0
    if-nez v0, :cond_1

    move v1, v2

    goto :goto_0

    .line 115
    :catch_0
    move-exception v0

    .line 119
    :cond_1
    :try_start_1
    const-string v0, "phone"

    invoke-virtual {p0, v0}, Lcom/antidev/fivegtile/DataTileService;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/telephony/TelephonyManager;

    .line 120
    if-eqz v0, :cond_2

    .line 121
    invoke-virtual {v0}, Landroid/telephony/TelephonyManager;->isDataEnabled()Z
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_1

    move-result v1

    goto :goto_0

    .line 123
    :catch_1
    move-exception v0

    .line 125
    :cond_2
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->prefs:Landroid/content/SharedPreferences;

    if-eqz v0, :cond_3

    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->prefs:Landroid/content/SharedPreferences;

    const-string v3, "is_data_enabled"

    invoke-interface {v0, v3, v1}, Landroid/content/SharedPreferences;->getBoolean(Ljava/lang/String;Z)Z

    move-result v0

    if-eqz v0, :cond_3

    move v0, v1

    :goto_1
    move v1, v0

    goto :goto_0

    :cond_3
    move v0, v2

    goto :goto_1
.end method

.method private updateTileUi(Z)V
    .locals 4

    .prologue
    .line 129
    invoke-virtual {p0}, Lcom/antidev/fivegtile/DataTileService;->getQsTile()Landroid/service/quicksettings/Tile;

    move-result-object v1

    .line 130
    if-nez v1, :cond_0

    .line 147
    :goto_0
    return-void

    .line 133
    :cond_0
    const v0, 0x7f020001

    :try_start_0
    invoke-static {p0, v0}, Landroid/graphics/drawable/Icon;->createWithResource(Landroid/content/Context;I)Landroid/graphics/drawable/Icon;

    move-result-object v0

    invoke-virtual {v1, v0}, Landroid/service/quicksettings/Tile;->setIcon(Landroid/graphics/drawable/Icon;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 138
    :goto_1
    const-string v0, "Mobile data"

    invoke-virtual {v1, v0}, Landroid/service/quicksettings/Tile;->setLabel(Ljava/lang/CharSequence;)V

    .line 139
    if-eqz p1, :cond_2

    const/4 v0, 0x2

    :goto_2
    invoke-virtual {v1, v0}, Landroid/service/quicksettings/Tile;->setState(I)V

    .line 141
    sget v0, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v2, 0x1d

    if-lt v0, v2, :cond_1

    .line 142
    if-eqz p1, :cond_3

    const-string v0, "On"

    :goto_3
    invoke-virtual {v1, v0}, Landroid/service/quicksettings/Tile;->setSubtitle(Ljava/lang/CharSequence;)V

    .line 145
    :cond_1
    invoke-virtual {v1}, Landroid/service/quicksettings/Tile;->updateTile()V

    .line 146
    const-string v0, "DataTile"

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "Data tile UI updated: enabled="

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

    .line 134
    :catch_0
    move-exception v0

    .line 135
    const-string v2, "DataTile"

    const-string v3, "Failed to set tile icon"

    invoke-static {v2, v3, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    goto :goto_1

    .line 139
    :cond_2
    const/4 v0, 0x1

    goto :goto_2

    .line 142
    :cond_3
    const-string v0, "Off"

    goto :goto_3
.end method


# virtual methods
.method public onClick()V
    .locals 3

    .prologue
    const/4 v0, 0x1

    .line 76
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onClick()V

    .line 77
    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    invoke-virtual {v1}, Ljava/util/concurrent/atomic/AtomicBoolean;->get()Z

    move-result v1

    if-eqz v1, :cond_0

    .line 78
    const-string v0, "DataTile"

    const-string v1, "Data toggle in progress, ignoring click"

    invoke-static {v0, v1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    .line 107
    :goto_0
    return-void

    .line 81
    :cond_0
    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService;->isExecuting:Ljava/util/concurrent/atomic/AtomicBoolean;

    invoke-virtual {v1, v0}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 83
    invoke-direct {p0}, Lcom/antidev/fivegtile/DataTileService;->readDataStateFast()Z

    move-result v1

    .line 84
    if-nez v1, :cond_1

    .line 87
    :goto_1
    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService;->prefs:Landroid/content/SharedPreferences;

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const-string v2, "is_data_enabled"

    invoke-interface {v1, v2, v0}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 88
    invoke-direct {p0, v0}, Lcom/antidev/fivegtile/DataTileService;->updateTileUi(Z)V

    .line 90
    new-instance v1, Lcom/antidev/fivegtile/DataTileService$2;

    invoke-direct {v1, p0, v0}, Lcom/antidev/fivegtile/DataTileService$2;-><init>(Lcom/antidev/fivegtile/DataTileService;Z)V

    invoke-static {v1}, Lcom/antidev/fivegtile/TileExecutor;->execute(Ljava/lang/Runnable;)V

    goto :goto_0

    .line 84
    :cond_1
    const/4 v0, 0x0

    goto :goto_1
.end method

.method public onCreate()V
    .locals 2

    .prologue
    .line 32
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onCreate()V

    .line 33
    const-string v0, "tile_state"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Lcom/antidev/fivegtile/DataTileService;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object v0

    iput-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->prefs:Landroid/content/SharedPreferences;

    .line 34
    return-void
.end method

.method public onStartListening()V
    .locals 4

    .prologue
    .line 38
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onStartListening()V

    .line 40
    invoke-direct {p0}, Lcom/antidev/fivegtile/DataTileService;->readDataStateFast()Z

    move-result v0

    .line 41
    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService;->prefs:Landroid/content/SharedPreferences;

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const-string v2, "is_data_enabled"

    invoke-interface {v1, v2, v0}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 42
    invoke-direct {p0, v0}, Lcom/antidev/fivegtile/DataTileService;->updateTileUi(Z)V

    .line 45
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->ephemeralObserver:Landroid/database/ContentObserver;

    if-nez v0, :cond_0

    .line 46
    new-instance v0, Lcom/antidev/fivegtile/DataTileService$1;

    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService;->mainHandler:Landroid/os/Handler;

    invoke-direct {v0, p0, v1}, Lcom/antidev/fivegtile/DataTileService$1;-><init>(Lcom/antidev/fivegtile/DataTileService;Landroid/os/Handler;)V

    iput-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->ephemeralObserver:Landroid/database/ContentObserver;

    .line 56
    :try_start_0
    invoke-virtual {p0}, Lcom/antidev/fivegtile/DataTileService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v0

    const-string v1, "mobile_data"

    .line 57
    invoke-static {v1}, Landroid/provider/Settings$Global;->getUriFor(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v1

    const/4 v2, 0x0

    iget-object v3, p0, Lcom/antidev/fivegtile/DataTileService;->ephemeralObserver:Landroid/database/ContentObserver;

    .line 56
    invoke-virtual {v0, v1, v2, v3}, Landroid/content/ContentResolver;->registerContentObserver(Landroid/net/Uri;ZLandroid/database/ContentObserver;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 60
    :cond_0
    :goto_0
    return-void

    .line 58
    :catch_0
    move-exception v0

    goto :goto_0
.end method

.method public onStopListening()V
    .locals 2

    .prologue
    .line 64
    invoke-super {p0}, Landroid/service/quicksettings/TileService;->onStopListening()V

    .line 66
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->ephemeralObserver:Landroid/database/ContentObserver;

    if-eqz v0, :cond_0

    .line 68
    :try_start_0
    invoke-virtual {p0}, Lcom/antidev/fivegtile/DataTileService;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v0

    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService;->ephemeralObserver:Landroid/database/ContentObserver;

    invoke-virtual {v0, v1}, Landroid/content/ContentResolver;->unregisterContentObserver(Landroid/database/ContentObserver;)V
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    .line 70
    :goto_0
    const/4 v0, 0x0

    iput-object v0, p0, Lcom/antidev/fivegtile/DataTileService;->ephemeralObserver:Landroid/database/ContentObserver;

    .line 72
    :cond_0
    return-void

    .line 69
    :catch_0
    move-exception v0

    goto :goto_0
.end method
