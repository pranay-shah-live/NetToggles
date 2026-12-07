package com.antidev.fivegtile;

import android.content.Context;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.util.Log;

/* JADX INFO: loaded from: /data/user/0/antigem.ai/files/usr/tmp/fivegtoggle/extracted/classes.dex */
public class SimHelper {
    private static final String TAG = "SimHelper";
    private static volatile int cachedSubId0 = 2;
    private static volatile int cachedSubId1 = 3;

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:14:0x001f -> B:16:0x0018). Please report as a decompilation issue!!! */
    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:15:0x0022 -> B:16:0x0018). Please report as a decompilation issue!!! */
    public static int getSubId(Context context, int i) {
        int subscriptionId = i == 0 ? cachedSubId0 : cachedSubId1;
        SubscriptionInfo activeSubscriptionInfoForSimSlotIndex;
        try {
            SubscriptionManager subscriptionManager = (SubscriptionManager) context.getSystemService("telephony_subscription_service");
            if (subscriptionManager != null && (activeSubscriptionInfoForSimSlotIndex = subscriptionManager.getActiveSubscriptionInfoForSimSlotIndex(i)) != null) {
                subscriptionId = activeSubscriptionInfoForSimSlotIndex.getSubscriptionId();
                if (i == 0) {
                    cachedSubId0 = subscriptionId;
                } else {
                    cachedSubId1 = subscriptionId;
                }
            } else {
                subscriptionId = i == 0 ? cachedSubId0 : cachedSubId1;
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to resolve subId for slot " + i, e);
        }
        return subscriptionId;
    }

    public static boolean isSimEnabledFast(Context context, int i) {
        SubscriptionInfo activeSubscriptionInfoForSimSlotIndex;
        try {
            SubscriptionManager subscriptionManager = (SubscriptionManager) context.getSystemService("telephony_subscription_service");
            if (subscriptionManager != null && (activeSubscriptionInfoForSimSlotIndex = subscriptionManager.getActiveSubscriptionInfoForSimSlotIndex(i)) != null) {
                if (i == 0) {
                    cachedSubId0 = activeSubscriptionInfoForSimSlotIndex.getSubscriptionId();
                } else {
                    cachedSubId1 = activeSubscriptionInfoForSimSlotIndex.getSubscriptionId();
                }
                return true;
            }
        } catch (Exception e) {
            Log.w(TAG, "Error checking active subscription in-process", e);
        }
        return false;
    }

    public static boolean setSimEnabled(Context context, int i, boolean z) {
        try {
            int subId = getSubId(context, i);
            String strExec = RishHelper.exec(context, "service call isub 46 i32 " + (z ? 1 : 0) + " i32 " + subId);
            Log.i(TAG, "setSimEnabled slot=" + i + " subId=" + subId + " enable=" + z + " res=" + strExec);
            return strExec != null && strExec.contains("Result: Parcel");
        } catch (Exception e) {
            Log.e(TAG, "Failed to set SIM state for slot " + i, e);
            return false;
        }
    }
}
