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
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_READ_PHONE_STATE = 1001;
    private static final String PREF_NAME = "tile_state";
    private static final String KEY_WIFI_AWARE_5G = "wifi_aware_5g";
    private static ConnectivityManager.NetworkCallback wifiCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("NetToggle Settings");
        title.setTextSize(20f);
        layout.addView(title);

        final SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        Switch wifiSwitch = new Switch(this);
        wifiSwitch.setText("Auto-4G on Wi-Fi (Wi-Fi-aware 5G)");
        wifiSwitch.setChecked(prefs.getBoolean(KEY_WIFI_AWARE_5G, false));
        wifiSwitch.setPadding(0, pad, 0, pad);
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
        setContentView(layout);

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
                        .edit().putBoolean("is_5g_enabled", enable5G).apply();
            }
        });
    }
}
