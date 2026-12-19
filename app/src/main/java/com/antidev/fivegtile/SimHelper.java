package com.antidev.fivegtile;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.util.Log;

/* JADX INFO: loaded from: /data/user/0/antigem.ai/files/usr/tmp/fivegtoggle/extracted/classes.dex */
public class SimHelper {
    private static final String TAG = "SimHelper";
    private static final String PREF_NAME = "tile_state";
    private static final String KEY_SUB_ID_0 = "cached_sub_id_0";
    private static final String KEY_SUB_ID_1 = "cached_sub_id_1";
    private static volatile int cachedSubId0 = -1;
    private static volatile int cachedSubId1 = -1;

    private static int getPersistedSubId(Context context, int slot) {
        int mem = slot == 0 ? cachedSubId0 : cachedSubId1;
        if (mem > 0) {
            return mem;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int def = slot == 0 ? 2 : 3;
        int val = prefs.getInt(slot == 0 ? KEY_SUB_ID_0 : KEY_SUB_ID_1, def);
        if (slot == 0) {
            cachedSubId0 = val;
        } else {
            cachedSubId1 = val;
        }
        return val;
    }

    private static void saveSubId(Context context, int slot, int subId) {
        if (slot == 0) {
            cachedSubId0 = subId;
        } else {
            cachedSubId1 = subId;
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(slot == 0 ? KEY_SUB_ID_0 : KEY_SUB_ID_1, subId)
                .apply();
    }

    public static int getSubId(Context context, int slot) {
        int subscriptionId = getPersistedSubId(context, slot);
        try {
            SubscriptionManager subscriptionManager = (SubscriptionManager) context.getSystemService("telephony_subscription_service");
            if (subscriptionManager != null) {
                SubscriptionInfo info = subscriptionManager.getActiveSubscriptionInfoForSimSlotIndex(slot);
                if (info != null) {
                    subscriptionId = info.getSubscriptionId();
                    saveSubId(context, slot, subscriptionId);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to resolve subId for slot " + slot, e);
        }
        return subscriptionId;
    }

    public static boolean isSimEnabledFast(Context context, int slot) {
        try {
            SubscriptionManager subscriptionManager = (SubscriptionManager) context.getSystemService("telephony_subscription_service");
            if (subscriptionManager != null) {
                SubscriptionInfo info = subscriptionManager.getActiveSubscriptionInfoForSimSlotIndex(slot);
                if (info != null) {
                    saveSubId(context, slot, info.getSubscriptionId());
                    return true;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Error checking active subscription in-process", e);
        }
        return false;
    }

    public static boolean setSimEnabled(Context context, int slot, boolean enable) {
        try {
            int subId = getSubId(context, slot);
            String strExec = RishHelper.exec(context, "service call isub 46 i32 " + (enable ? 1 : 0) + " i32 " + subId);
            Log.i(TAG, "setSimEnabled slot=" + slot + " subId=" + subId + " enable=" + enable + " res=" + strExec);
            return strExec != null && strExec.contains("Result: Parcel");
        } catch (Exception e) {
            Log.e(TAG, "Failed to set SIM state for slot " + slot, e);
            return false;
        }
    }

    public static int getDefaultDataSlot(Context context) {
        if (Build.VERSION.SDK_INT >= 24) {
            int defaultSubId = SubscriptionManager.getDefaultDataSubscriptionId();
            int sub0 = getSubId(context, 0);
            int sub1 = getSubId(context, 1);
            if (defaultSubId == sub1) return 1;
            if (defaultSubId == sub0) return 0;
        }
        return 0;
    }

    public static void setDefaultDataSim(Context context, int slot) {
        int targetSubId = getSubId(context, slot);
        String res = RishHelper.exec(context, "set-default-data-sub-id " + targetSubId);
        Log.i(TAG, "setDefaultDataSim slot=" + slot + " subId=" + targetSubId + " res=" + res);
    }
}
