.class Lcom/antidev/fivegtile/DataTileService$1;
.super Landroid/database/ContentObserver;
.source "DataTileService.java"


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/antidev/fivegtile/DataTileService;->onStartListening()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    oem.intents.shichoco = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/antidev/fivegtile/DataTileService;


# direct methods
.method constructor <init>(Lcom/antidev/fivegtile/DataTileService;Landroid/os/Handler;)V
    .locals 0

    .prologue
    .line 46
    iput-object p1, p0, Lcom/antidev/fivegtile/DataTileService$1;->this$0:Lcom/antidev/fivegtile/DataTileService;

    invoke-direct {p0, p2}, Landroid/database/ContentObserver;-><init>(Landroid/os/Handler;)V

    return-void
.end method


# virtual methods
.method public onChange(ZLandroid/net/Uri;)V
    .locals 3

    .prologue
    .line 49
    invoke-super {p0, p1, p2}, Landroid/database/ContentObserver;->onChange(ZLandroid/net/Uri;)V

    .line 50
    iget-object v0, p0, Lcom/antidev/fivegtile/DataTileService$1;->this$0:Lcom/antidev/fivegtile/DataTileService;

    invoke-static {v0}, Lcom/antidev/fivegtile/DataTileService;->access$000(Lcom/antidev/fivegtile/DataTileService;)Z

    move-result v0

    .line 51
    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService$1;->this$0:Lcom/antidev/fivegtile/DataTileService;

    invoke-static {v1}, Lcom/antidev/fivegtile/DataTileService;->access$100(Lcom/antidev/fivegtile/DataTileService;)Landroid/content/SharedPreferences;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    const-string v2, "is_data_enabled"

    invoke-interface {v1, v2, v0}, Landroid/content/SharedPreferences$Editor;->putBoolean(Ljava/lang/String;Z)Landroid/content/SharedPreferences$Editor;

    move-result-object v1

    invoke-interface {v1}, Landroid/content/SharedPreferences$Editor;->apply()V

    .line 52
    iget-object v1, p0, Lcom/antidev/fivegtile/DataTileService$1;->this$0:Lcom/antidev/fivegtile/DataTileService;

    invoke-static {v1, v0}, Lcom/antidev/fivegtile/DataTileService;->access$200(Lcom/antidev/fivegtile/DataTileService;Z)V

    .line 53
    return-void
.end method
