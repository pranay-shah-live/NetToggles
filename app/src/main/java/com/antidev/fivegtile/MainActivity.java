package com.antidev.fivegtile;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SubscriptionManager;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_READ_PHONE_STATE = 1001;
    private static final String PREF_NAME = "tile_state";
    private static final String KEY_WIFI_AWARE_5G = "wifi_aware_5g";
    private static final String KEY_5G = "is_5g_enabled";
    private static ConnectivityManager.NetworkCallback wifiCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);
        scroll.addView(layout);

        TextView title = new TextView(this);
        title.setText("NetToggle Settings");
        title.setTextSize(20f);
        title.setPadding(0, 0, 0, pad / 2);
        layout.addView(title);

        final SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        // 1. SIM 1 On/Off
        Switch sim1Switch = new Switch(this);
        sim1Switch.setText("SIM 1 (On / Off)");
        sim1Switch.setChecked(SimHelper.isSimEnabledFast(this, 0));
        sim1Switch.setPadding(0, pad / 2, 0, pad / 2);
        sim1Switch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, final boolean isChecked) {
                TileExecutor.execute(new Runnable() {
                    @Override
                    public void run() {
                        SimHelper.setSimEnabled(MainActivity.this, 0, isChecked);
                    }
                });
            }
        });
        layout.addView(sim1Switch);

        // 2. SIM 2 On/Off
        Switch sim2Switch = new Switch(this);
        sim2Switch.setText("SIM 2 (On / Off)");
        sim2Switch.setChecked(SimHelper.isSimEnabledFast(this, 1));
        sim2Switch.setPadding(0, pad / 2, 0, pad / 2);
        sim2Switch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, final boolean isChecked) {
                TileExecutor.execute(new Runnable() {
                    @Override
                    public void run() {
                        SimHelper.setSimEnabled(MainActivity.this, 1, isChecked);
                    }
                });
            }
        });
        layout.addView(sim2Switch);

        // 3. Data SIM (Off = SIM 1, On = SIM 2)
        final Switch dataSimSwitch = new Switch(this);
        boolean isSim2Data = false;
        if (Build.VERSION.SDK_INT >= 24) {
            int defaultSubId = SubscriptionManager.getDefaultDataSubscriptionId();
            isSim2Data = defaultSubId == SimHelper.getSubId(this, 1);
        }
        dataSimSwitch.setText(isSim2Data ? "Data SIM: SIM 2" : "Data SIM: SIM 1");
        dataSimSwitch.setChecked(isSim2Data);
        dataSimSwitch.setPadding(0, pad / 2, 0, pad / 2);
        dataSimSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, final boolean isChecked) {
                final int targetSlot = isChecked ? 1 : 0;
                dataSimSwitch.setText(isChecked ? "Data SIM: SIM 2" : "Data SIM: SIM 1");
                TileExecutor.execute(new Runnable() {
                    @Override
                    public void run() {
                        int targetSubId = SimHelper.getSubId(MainActivity.this, targetSlot);
                        RishHelper.exec(MainActivity.this, "set-default-data-sub-id " + targetSubId);
                        RishHelper.exec(MainActivity.this, "svc data enable");
                    }
                });
            }
        });
        layout.addView(dataSimSwitch);

        // 4. Network (5G / 4G)
        final Switch networkSwitch = new Switch(this);
        boolean is5G = prefs.getBoolean(KEY_5G, false);
        networkSwitch.setText(is5G ? "Network: 5G" : "Network: 4G");
        networkSwitch.setChecked(is5G);
        networkSwitch.setPadding(0, pad / 2, 0, pad / 2);
        networkSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                networkSwitch.setText(isChecked ? "Network: 5G" : "Network: 4G");
                apply5G(getApplicationContext(), isChecked);
            }
        });
        layout.addView(networkSwitch);

        // 5. Auto-4G on Wi-Fi
        Switch wifiSwitch = new Switch(this);
        wifiSwitch.setText("Auto-4G on Wi-Fi (Wi-Fi-aware 5G)");
        wifiSwitch.setChecked(prefs.getBoolean(KEY_WIFI_AWARE_5G, false));
        wifiSwitch.setPadding(0, pad / 2, 0, pad / 2);
        wifiSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                prefs.edit().putBoolean(KEY_WIFI_AWARE_5G, isChecked).apply();
                if (isChecked) {
                    registerWifiCallback(getApplicationContext());
                } else {
                    unregisterWifiCallback(getApplicationContext());
                }
            }
        });
        layout.addView(wifiSwitch);

        setContentView(scroll);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_PHONE_STATE}, REQ_READ_PHONE_STATE);
        }

        if (prefs.getBoolean(KEY_WIFI_AWARE_5G, false)) {
            registerWifiCallback(getApplicationContext());
        }
    }

    public static synchronized void registerWifiCallback(final Context context) {
        if (wifiCallback != null) return;
        final ConnectivityManager cm = (ConnectivityManager) context.getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null) return;

        wifiCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                apply5G(context, false);
            }

            @Override
            public void onLost(Network network) {
                apply5G(context, true);
            }
        };

        NetworkRequest req = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build();
        cm.registerNetworkCallback(req, wifiCallback);
    }

    public static synchronized void unregisterWifiCallback(Context context) {
        if (wifiCallback == null) return;
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(CONNECTIVITY_SERVICE);
        if (cm != null) {
            try {
                cm.unregisterNetworkCallback(wifiCallback);
            } catch (Exception ignored) {
            }
        }
        wifiCallback = null;
    }

    private static void apply5G(final Context context, final boolean enable5G) {
        TileExecutor.execute(new Runnable() {
            @Override
            public void run() {
                String mask = enable5G ? "11001101001110000111" : "01001101001110000111";
                RishHelper.exec(context, "cmd phone set-allowed-network-types-for-users -s 0 " + mask
                        + "; cmd phone set-allowed-network-types-for-users -s 1 " + mask + " 2>/dev/null");
                context.getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                        .edit().putBoolean(KEY_5G, enable5G).apply();
            }
        });
    }
}
