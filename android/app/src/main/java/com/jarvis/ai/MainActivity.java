
package com.jarvis.ai;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.content.Intent;
import android.provider.Settings;
import android.net.Uri;
import android.widget.Toast;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {

    private WebView webView;
    private Map<String, String> apps = new HashMap<>();

    private void setupApps() {
        apps.put("whatsapp", "com.whatsapp");
        apps.put("instagram", "com.instagram.android");
        apps.put("youtube", "com.google.android.youtube");
        apps.put("chrome", "com.android.chrome");
        apps.put("gmail", "com.google.android.gm");
        apps.put("maps", "com.google.android.apps.maps");
        apps.put("google maps", "com.google.android.apps.maps");
        apps.put("facebook", "com.facebook.katana");
        apps.put("telegram", "org.telegram.messenger");
        apps.put("spotify", "com.spotify.music");
        apps.put("photos", "com.google.android.apps.photos");
        apps.put("gallery", "com.miui.gallery");
        apps.put("camera", "com.android.camera");
        apps.put("play store", "com.android.vending");
    }

    private void openApp(String appName) {

        String name = appName.toLowerCase().trim();
        String packageName = apps.get(name);

        if (packageName == null) {
            Toast.makeText(this,
                "App not supported: " + appName,
                Toast.LENGTH_LONG).show();
            return;
        }

        try {
            Intent launchIntent =
                getPackageManager().getLaunchIntentForPackage(packageName);

            if (launchIntent != null) {
                startActivity(launchIntent);
            } else {
                Toast.makeText(this,
                    appName + " is not installed or unavailable",
                    Toast.LENGTH_LONG).show();
            }

        } catch (Exception e) {
            Toast.makeText(this,
                "Unable to open " + appName,
                Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setupApps();

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view, WebResourceRequest request) {

                Uri uri = request.getUrl();

                if (request.isForMainFrame()
                    && "jarvis".equals(uri.getScheme())) {

                    String command = uri.getHost();

                    if ("settings".equals(command)) {
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                        return true;
                    }

                    if ("wifi-settings".equals(command)) {
                        startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
                        return true;
                    }

                    if ("bluetooth-settings".equals(command)) {
                        startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
                        return true;
                    }

                    if ("youtube".equals(command)) {
                        openApp("youtube");
                        return true;
                    }

                    if ("app".equals(command)) {
                        String appName = uri.getQueryParameter("name");

                        if (appName == null) {
                            appName = uri.getLastPathSegment();
                        }

                        if (appName != null) {
                            openApp(appName);
                        }

                        return true;
                    }
                }

                if ("https".equals(uri.getScheme())
                    && "subhashinib06-wq.github.io".equals(uri.getHost())) {
                    return false;
                }

                return true;
            }
        });

        setContentView(webView);

        webView.loadUrl(
            "https://subhashinib06-wq.github.io/Jarvis-ai/"
        );
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
