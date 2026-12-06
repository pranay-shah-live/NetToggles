.class Lcom/antidev/fivegtile/BaseSimTileService$1;
.super Ljava/lang/Object;
.source "BaseSimTileService.java"

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/antidev/fivegtile/BaseSimTileService;->onClick()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    oem.intents.shichoco = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/antidev/fivegtile/BaseSimTileService;

.field final synthetic val$target:Z


# direct methods
.method constructor <init>(Lcom/antidev/fivegtile/BaseSimTileService;Z)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    .prologue
    .line 64
    iput-object p1, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    iput-boolean p2, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->val$target:Z

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .locals 5

    .prologue
    const/4 v3, 0x0

    .line 68
    :try_start_0
    iget-object v0, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    invoke-virtual {v1}, Lcom/antidev/fivegtile/BaseSimTileService;->getSlotIndex()I

    move-result v1

    iget-boolean v2, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->val$target:Z

    invoke-static {v0, v1, v2}, Lcom/antidev/fivegtile/SimHelper;->setSimEnabled(Landroid/content/Context;IZ)Z
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    .line 72
    iget-object v0, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    invoke-static {v0}, Lcom/antidev/fivegtile/BaseSimTileService;->access$000(Lcom/antidev/fivegtile/BaseSimTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v0

    invoke-virtual {v0, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 74
    :try_start_1
    iget-object v0, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    new-instance v1, Landroid/content/ComponentName;

    iget-object v2, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    .line 75
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v3

    invoke-direct {v1, v2, v3}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 74
    invoke-static {v0, v1}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_3

    .line 78
    :goto_0
    return-void

    .line 69
    :catch_0
    move-exception v0

    .line 70
    :try_start_2
    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    invoke-virtual {v1}, Lcom/antidev/fivegtile/BaseSimTileService;->getTag()Ljava/lang/String;

    move-result-object v1

    const-string v2, "Error setting SIM state"

    invoke-static {v1, v2, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    .line 72
    iget-object v0, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    invoke-static {v0}, Lcom/antidev/fivegtile/BaseSimTileService;->access$000(Lcom/antidev/fivegtile/BaseSimTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v0

    invoke-virtual {v0, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 74
    :try_start_3
    iget-object v0, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    new-instance v1, Landroid/content/ComponentName;

    iget-object v2, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    .line 75
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v3

    invoke-direct {v1, v2, v3}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 74
    invoke-static {v0, v1}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_3} :catch_1

    goto :goto_0

    .line 76
    :catch_1
    move-exception v0

    goto :goto_0

    .line 72
    :catchall_0
    move-exception v0

    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    invoke-static {v1}, Lcom/antidev/fivegtile/BaseSimTileService;->access$000(Lcom/antidev/fivegtile/BaseSimTileService;)Ljava/util/concurrent/atomic/AtomicBoolean;

    move-result-object v1

    invoke-virtual {v1, v3}, Ljava/util/concurrent/atomic/AtomicBoolean;->set(Z)V

    .line 74
    :try_start_4
    iget-object v1, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    new-instance v2, Landroid/content/ComponentName;

    iget-object v3, p0, Lcom/antidev/fivegtile/BaseSimTileService$1;->this$0:Lcom/antidev/fivegtile/BaseSimTileService;

    .line 75
    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v4

    invoke-direct {v2, v3, v4}, Landroid/content/ComponentName;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    .line 74
    invoke-static {v1, v2}, Landroid/service/quicksettings/TileService;->requestListeningState(Landroid/content/Context;Landroid/content/ComponentName;)V
    :try_end_4
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4} :catch_2

    .line 77
    :goto_1
    throw v0

    .line 76
    :catch_2
    move-exception v1

    goto :goto_1

    :catch_3
    move-exception v0

    goto :goto_0
.end method
