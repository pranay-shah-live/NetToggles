package com.antidev.fivegtile;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* Cleaned up: single background thread for quick-setting toggles. */
public class TileExecutor {
    public static final ExecutorService INSTANCE = Executors.newSingleThreadExecutor();

    public static void execute(Runnable runnable) {
        INSTANCE.execute(runnable);
    }
}
