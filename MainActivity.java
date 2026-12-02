package com.clickkos.launcher;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.KeyEvent;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private String btCallStatus = "BT Call";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WebView web = new WebView(this);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public String getNotifTitle() { return ClickkNotifService.lastApp; }

            @JavascriptInterface
            public String getNotifText() { return ClickkNotifService.lastText; }

            @JavascriptInterface
            public String getBtStatus() { return btCallStatus; }

            @JavascriptInterface
            public void launchApp(String pkg, String fallbackName) {
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) {
                    startActivity(i);
                } else {
                    Toast.makeText(MainActivity.this, "Install " + fallbackName + " from Play Store", Toast.LENGTH_SHORT).show();
                }
            }

            @JavascriptInterface
            public void openCamera() {
                try {
                    startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Camera app not found", Toast.LENGTH_SHORT).show();
                }
            }

            @JavascriptInterface
            public void openRecorder() {
                try {
                    startActivity(new Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Install a Voice Recorder app", Toast.LENGTH_SHORT).show();
                }
            }

            @JavascriptInterface
            public void vibrateTime() {
                Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (v == null || !v.hasVibrator()) return;

                Calendar c = Calendar.getInstance();
                int h = c.get(Calendar.HOUR);
                if (h == 0) h = 12;
                int m = c.get(Calendar.MINUTE);

                List<Long> pattern = new ArrayList<>();
                pattern.add(0L);
                addDigits(pattern, h);
                pattern.add(700L);
                addDigits(pattern, m);

                long[] timings = new long[pattern.size()];
                for (int i = 0; i < pattern.size(); i++) timings[i] = pattern.get(i);
                v.vibrate(VibrationEffect.createWaveform(timings, -1));
            }

            private void addDigits(List<Long> p, int num) {
                int tens = num / 10;
                int ones = num % 10;
                for (int i = 0; i < tens; i++) { p.add(320L); p.add(180L); }
                if (tens > 0 && ones > 0) p.set(p.size() - 1, 350L);
                for (int i = 0; i < ones; i++) { p.add(110L); p.add(150L); }
            }

            @JavascriptInterface
            public void mediaControl(String action) {
                AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                int key = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
                if ("next".equals(action)) key = KeyEvent.KEYCODE_MEDIA_NEXT;
                if ("prev".equals(action)) key = KeyEvent.KEYCODE_MEDIA_PREVIOUS;
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
            }

            @JavascriptInterface
            public void tryBtCalling() {
                BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
                if (adapter == null || !adapter.isEnabled()) { btCallStatus = "BT Off"; return; }
                boolean ok = adapter.getProfileProxy(MainActivity.this, new BluetoothProfile.ServiceListener() {
                    @Override
                    public void onServiceConnected(int profile, BluetoothProfile proxy) {
                        try {
                            Set<BluetoothDevice> bonded = adapter.getBondedDevices();
                            if (bonded.isEmpty()) { btCallStatus = "Pair Phone"; return; }
                            BluetoothDevice phone = bonded.iterator().next();
                            Method connect = proxy.getClass().getMethod("connect", BluetoothDevice.class);
                            connect.invoke(proxy, phone);
                            btCallStatus = "HFP Linked";
                        } catch (Exception e) { btCallStatus = "HFP Blocked"; }
                    }
                    @Override
                    public void onServiceDisconnected(int profile) { btCallStatus = "HFP Off"; }
                }, 16);
                if (!ok) btCallStatus = "No HFP ROM";
            }

            @JavascriptInterface
            public void openNotifAccess() { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }

            @JavascriptInterface
            public void openBatteryMode() { startActivity(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)); }

            @JavascriptInterface
            public void exitToAndroid() { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); }
        }, "Android");

        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    @Override
    public void onBackPressed() { }
}
