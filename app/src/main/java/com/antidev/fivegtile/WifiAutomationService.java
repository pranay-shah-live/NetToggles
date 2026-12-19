package com.antidev.fivegtile;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import androidx.core.content.ContextCompat;

/**
 * Minimal foreground service that keeps the Wi-Fi NetworkCallback alive while locked.
 * Performs no polling and holds no wake lock when idle.
 */
public class WifiAutomationService extends Service {
    private static final String TAG = "WifiAutomationSvc";
    private static final String CHANNEL_ID = "wifi_automation";
    private static final int NOTIF_ID = 1001;

    public static void start(Context context) {
        Intent intent = new Intent(context, WifiAutomationService.class);
        try {
            ContextCompat.startForegroundService(context, intent);
        } catch (Exception e) {
            Log.w(TAG, "Failed to start WifiAutomationService", e);
        }
    }

    public static void stop(Context context) {
        try {
            context.stopService(new Intent(context, WifiAutomationService.class));
        } catch (Exception e) {
            Log.w(TAG, "Failed to stop WifiAutomationService", e);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        ensureChannel();
        Notification notification = buildNotification();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, notification);
            }
        } catch (Exception e) {
            Log.w(TAG, "startForeground failed", e);
            stopSelf();
            return;
        }
        WifiAutomationManager.registerInProcessCallback(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!WifiAutomationManager.isEnabled(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        WifiAutomationManager.registerInProcessCallback(this);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        WifiAutomationManager.unregisterInProcessCallback(this);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        "Wi-Fi Automation",
                        NotificationManager.IMPORTANCE_MIN
                );
                channel.setDescription("Keeps Wi-Fi automation active while the screen is locked.");
                channel.setShowBadge(false);
                nm.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification() {
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return builder
                .setSmallIcon(R.drawable.ic_qs_5g)
                .setContentTitle("Wi-Fi automation active")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(Notification.PRIORITY_MIN)
                .build();
    }
}
