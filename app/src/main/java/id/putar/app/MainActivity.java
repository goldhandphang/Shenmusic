package id.putar.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView web;
    private PowerManager.WakeLock lock;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF0E1320);
        getWindow().setNavigationBarColor(0xFF0E1320);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        startForegroundService(new Intent(this, PlaybackService.class));

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "putar:playback");
        lock.setReferenceCounted(false);

        web = new WebView(this);
        web.setBackgroundColor(0xFF0E1320);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "Native");
        web.setWebViewClient(new WebViewClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private class Bridge {
        @JavascriptInterface
        public void playing(boolean on) {
            if (on) {
                lock.acquire(6 * 60 * 60 * 1000L);
            } else if (lock.isHeld()) {
                lock.release();
            }
        }
    }

    @Override
    public void onBackPressed() {
        // Tombol kembali menyembunyikan aplikasi, musik tetap jalan.
        moveTaskToBack(true);
    }

    @Override
    protected void onDestroy() {
        if (lock != null && lock.isHeld()) {
            lock.release();
        }
        stopService(new Intent(this, PlaybackService.class));
        if (web != null) {
            web.destroy();
        }
        super.onDestroy();
    }
}
