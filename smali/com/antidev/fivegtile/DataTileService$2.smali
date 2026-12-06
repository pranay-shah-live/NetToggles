.class Lcom/antidev/fivegtile/DataTileService$2;
.super Ljava/lang/Object;
.source "DataTileService.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/antidev/fivegtile/DataTileService;->onClick()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    oem.intents.shichoco = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/antidev/fivegtile/DataTileService;

.field final synthetic val$target:Z


# direct methods
.method constructor <init>(Lcom/antidev/fivegtile/DataTileService;Z)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .prologue
    .line 90
    iput-object p1, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    iput-boolean p2, p0, Lcom/antidev/fivegtile/DataTileService$2;->val$target:Z

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .locals 5

    .prologue
    const/4 v3, 0x0

    .line 94
    :try_start_0
    iget-boolean v0, p0, Lcom/antidev/fivegtile/DataTileService$2;->val$target:Z

    if-eqz v0, :cond_0

    const-string v0, "svc data enable"

    .line 95
    :goto_0
    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    invoke-static {v1, v0}, Lcom/antidev/fivegtile/RishHelper;->exec(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 99
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    invoke-static {v0}, Lcom/antidev/fivegtile/DataTileService;->access$300(Lcom/antidev/fivegtile/DataTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v0

    invoke-virtual {v0, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 101
    :try_start_1
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    new-instance v1, Landroid/content/ComponentName;

    iget-object v2, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    const-class v3, Lcom/antidev/fivegtile/DataTileService;

    invoke-direct {v1, v2, v3}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-static {v0, v1}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_3

    .line 105
    :goto_1
    return-void

    .line 94
    :cond_0
    :try_start_2
    const-string v0, "svc data disable"
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_0
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    goto :goto_0

    .line 96
    :catch_0
    move-exception v0

    .line 97
    :try_start_3
    const-string v1, "DataTile"

    const-string v2, "Failed to toggle data"

    invoke-static {v1, v2, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    .line 99
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    invoke-static {v0}, Lcom/antidev/fivegtile/DataTileService;->access$300(Lcom/antidev/fivegtile/DataTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v0

    invoke-virtual {v0, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 101
    :try_start_4
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    new-instance v1, Landroid/content/ComponentName;

    iget-object v2, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    const-class v3, Lcom/antidev/fivegtile/DataTileService;

    invoke-direct {v1, v2, v3}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-static {v0, v1}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_4
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4} :catch_1

    goto :goto_1

    .line 103
    :catch_1
    move-exception v0

    goto :goto_1

    .line 99
    :catchall_0
    move-exception v0

    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    invoke-static {v1}, Lcom/antidev/fivegtile/DataTileService;->access$300(Lcom/antidev/fivegtile/DataTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v1

    invoke-virtual {v1, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 101
    :try_start_5
    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    new-instance v2, Landroid/content/ComponentName;

    iget-object v3, p0, Lcom/antidev/fivegtile/DataTileService$2;->this$0:Lcom/antidev/fivegtile/DataTileService;

    const-class v4, Lcom/antidev/fivegtile/DataTileService;

    invoke-direct {v2, v3, v4}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-static {v1, v2}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_5
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_5} :catch_2

    .line 104
    :goto_2
    throw v0

    .line 103
    :catch_2
    move-exception v1

    goto :goto_2

    :catch_3
    move-exception v0

    goto :goto_1
.end method
