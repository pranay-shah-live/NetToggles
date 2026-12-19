package com.antidev.fivegtile;

import android.app.Application;

/**
 * Registers Wi-Fi automation on process startup when enabled.
 */
public class NetToggleApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        if (WifiAutomationManager.isEnabled(this)) {
            WifiAutomationManager.register(this);
        }
    }
}
