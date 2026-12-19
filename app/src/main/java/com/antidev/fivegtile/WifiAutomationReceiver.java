package com.antidev.fivegtile;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Receives Wi-Fi NetworkCallback PendingIntents and BOOT_COMPLETED to keep automation active.
 */
public class WifiAutomationReceiver extends BroadcastReceiver {
    public static final String ACTION_WIFI_AVAILABLE = "com.antidev.fivegtile.ACTION_WIFI_AVAILABLE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !WifiAutomationManager.isEnabled(context)) {
            return;
        }
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            WifiAutomationService.start(context);
        } else if (ACTION_WIFI_AVAILABLE.equals(action)) {
            WifiAutomationService.start(context);
            WifiAutomationManager.scheduleStateChange(context, true);
        }
    }
}
