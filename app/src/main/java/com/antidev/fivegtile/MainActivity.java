package com.antidev.fivegtile;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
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

        final SharedPreferences prefs = getSharedPreferences(WifiAutomationManager.PREF_NAME, MODE_PRIVATE);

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
        boolean isSim2Data = SimHelper.getDefaultDataSlot(this) == 1;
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
        final boolean[] programmatic5GUpdate = {false};
        boolean is5G = prefs.getBoolean(WifiAutomationManager.KEY_5G, false);
        networkSwitch.setText(is5G ? "Network: 5G" : "Network: 4G");
        networkSwitch.setChecked(is5G);
        networkSwitch.setPadding(0, pad / 2, 0, pad / 2);
        networkSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (programmatic5GUpdate[0]) return;
                networkSwitch.setText(isChecked ? "Network: 5G" : "Network: 4G");
                WifiAutomationManager.apply5G(getApplicationContext(), isChecked);
            }
        });
        layout.addView(networkSwitch);
        TileExecutor.execute(new Runnable() {
            @Override
            public void run() {
                final Boolean actual = WifiAutomationManager.query5GState(MainActivity.this);
                if (actual != null) {
                    prefs.edit().putBoolean(WifiAutomationManager.KEY_5G, actual).apply();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            programmatic5GUpdate[0] = true;
                            networkSwitch.setChecked(actual);
                            networkSwitch.setText(actual ? "Network: 5G" : "Network: 4G");
                            programmatic5GUpdate[0] = false;
                        }
                    });
                }
            }
        });

        // 5. Wi-Fi Automation (SIM 2, 5G, Data SIM, Mobile Data)
        Switch wifiSwitch = new Switch(this);
        wifiSwitch.setText("Wi-Fi Automation (SIM 2, 5G, Data)");
        wifiSwitch.setChecked(prefs.getBoolean(WifiAutomationManager.KEY_WIFI_AWARE_5G, false));
        wifiSwitch.setPadding(0, pad / 2, 0, pad / 2);
        wifiSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                prefs.edit().putBoolean(WifiAutomationManager.KEY_WIFI_AWARE_5G, isChecked).apply();
                if (isChecked) {
                    requestBatteryOptimizationExemption();
                    WifiAutomationManager.register(getApplicationContext());
                } else {
                    WifiAutomationManager.unregister(getApplicationContext());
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

        if (prefs.getBoolean(WifiAutomationManager.KEY_WIFI_AWARE_5G, false)) {
            requestBatteryOptimizationExemption();
            WifiAutomationManager.register(getApplicationContext());
        }
    }

    private void requestBatteryOptimizationExemption() {
        if (Build.VERSION.SDK_INT >= 23) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                try {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception ignored) {
                }
            }
        }
    }
}
