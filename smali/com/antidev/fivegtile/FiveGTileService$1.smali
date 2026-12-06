.class Lcom/antidev/fivegtile/FiveGTileService$1;
.super Ljava/lang/Object;
.source "FiveGTileService.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/antidev/fivegtile/FiveGTileService;->onClick()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    oem.intents.shichoco = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/antidev/fivegtile/FiveGTileService;

.field final synthetic val$target:Z


# direct methods
.method constructor <init>(Lcom/antidev/fivegtile/FiveGTileService;Z)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .prologue
    .line 58
    iput-object p1, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    iput-boolean p2, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->val$target:Z

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .locals 5

    .prologue
    const/4 v3, 0x0

    .line 62
    :try_start_0
    iget-boolean v0, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->val$target:Z

    if-eqz v0, :cond_0

    const-string v0, "11001101001110000111"

    .line 63
    :goto_0
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "cmd phone set-allowed-network-types-for-users -s 0 "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "; cmd phone set-allowed-network-types-for-users -s 1 "

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, " 2>/dev/null"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 65
    iget-object v1, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    invoke-static {v1, v0}, Lcom/antidev/fivegtile/RishHelper;->exec(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 69
    iget-object v0, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    invoke-static {v0}, Lcom/antidev/fivegtile/FiveGTileService;->access$000(Lcom/antidev/fivegtile/FiveGTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v0

    invoke-virtual {v0, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 71
    :try_start_1
    iget-object v0, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    new-instance v1, Landroid/content/ComponentName;

    iget-object v2, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    const-class v3, Lcom/antidev/fivegtile/FiveGTileService;

    invoke-direct {v1, v2, v3}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-static {v0, v1}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_3

    .line 75
    :goto_1
    return-void

    .line 62
    :cond_0
    :try_start_2
    const-string v0, "01001101001110000111"
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_0
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    goto :goto_0

    .line 66
    :catch_0
    move-exception v0

    .line 67
    :try_start_3
    const-string v1, "FiveGTile"

    const-string v2, "Failed to toggle 5G"

    invoke-static {v1, v2, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    .line 69
    iget-object v0, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    invoke-static {v0}, Lcom/antidev/fivegtile/FiveGTileService;->access$000(Lcom/antidev/fivegtile/FiveGTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v0

    invoke-virtual {v0, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 71
    :try_start_4
    iget-object v0, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    new-instance v1, Landroid/content/ComponentName;

    iget-object v2, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    const-class v3, Lcom/antidev/fivegtile/FiveGTileService;

    invoke-direct {v1, v2, v3}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-static {v0, v1}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_4
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4} :catch_1

    goto :goto_1

    .line 73
    :catch_1
    move-exception v0

    goto :goto_1

    .line 69
    :catchall_0
    move-exception v0

    iget-object v1, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    invoke-static {v1}, Lcom/antidev/fivegtile/FiveGTileService;->access$000(Lcom/antidev/fivegtile/FiveGTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v1

    invoke-virtual {v1, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 71
    :try_start_5
    iget-object v1, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    new-instance v2, Landroid/content/ComponentName;

    iget-object v3, p0, Lcom/antidev/fivegtile/FiveGTileService$1;->this$0:Lcom/antidev/fivegtile/FiveGTileService;

    const-class v4, Lcom/antidev/fivegtile/FiveGTileService;

    invoke-direct {v2, v3, v4}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-static {v1, v2}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_5
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_5} :catch_2

    .line 74
    :goto_2
    throw v0

    .line 73
    :catch_2
    move-exception v1

    goto :goto_2

    :catch_3
    move-exception v0

    goto :goto_1
.end method
