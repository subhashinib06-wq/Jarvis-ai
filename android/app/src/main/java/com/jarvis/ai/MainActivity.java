package com.jarvis.ai;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.BroadcastReceiver;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.webkit.WebResourceRequest;
import android.webkit.JavascriptInterface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {

    private WebView webView;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private PermissionRequest pendingRequest;

    private static final int MIC_REQUEST_CODE = 101;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Map<String, String> appMap =
            new HashMap<>();

    private BroadcastReceiver appReceiver;

    private String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    // Discover installed launcher apps
    private synchronized JSONArray discoverApps() {

        appMap.clear();

        JSONArray array = new JSONArray();

        PackageManager pm = getPackageManager();

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> activities =
                pm.queryIntentActivities(intent, 0);

        for (ResolveInfo info : activities) {
            try {
                String packageName =
                        info.activityInfo.packageName;

                String label =
                        info.loadLabel(pm).toString();

                if (packageName == null || label == null) {
                    continue;
                }

                appMap.put(normalize(label), packageName);

            } catch (Exception ignored) {
            }
        }

        for (Map.Entry<String, String> entry : appMap.entrySet()) {
            try {
                JSONObject item = new JSONObject();
                item.put("name", entry.getKey());
                item.put("packageName", entry.getValue());
                array.put(item);
            } catch (Exception ignored) {
            }
        }

        return array;
    }

    private String getAppsJson() {
        return discoverApps().toString();
    }

    private String findPackage(String appName) {

        String requested = normalize(appName);
        if (requested.isEmpty()) return null;

        discoverApps();

        String exact = appMap.get(requested);
        if (exact != null) return exact;

        String matchedPackage = null;
        int matches = 0;

        for (Map.Entry<String, String> entry : appMap.entrySet()) {

            String label = entry.getKey();

            if (label.contains(requested)) {
                if (!entry.getValue().equals(matchedPackage)) {
                    matchedPackage = entry.getValue();
                    matches++;
                }
            }
        }

        return matches == 1 ? matchedPackage : null;
    }

    private boolean launchPackage(String packageName) {

        if (packageName == null || packageName.trim().isEmpty()) {
            return false;
        }

        try {
            Intent launchIntent =
                    getPackageManager().getLaunchIntentForPackage(
                            packageName.trim()
                    );

            if (launchIntent == null) return false;

            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launchIntent);
            return true;

        } catch (Exception e) {
            return false;
        }
    }

    private boolean openAppByName(String name) {

        if (name == null || name.trim().isEmpty()) return false;

        if (normalize(name).equals("settings")) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        String packageName = findPackage(name);

        if (packageName == null) return false;

        return launchPackage(packageName);
    }

    // Text to speech
    private void setupTTS() {

        tts = new TextToSpeech(this, status -> {

            ttsReady = status == TextToSpeech.SUCCESS;

            if (ttsReady) {
                tts.setSpeechRate(0.9f);
            }
        });
    }

    private void speakText(String message, String language) {

        if (tts == null || !ttsReady ||
                message == null || message.trim().isEmpty()) {
            return;
        }

        Locale locale = language != null &&
                language.toLowerCase(Locale.ROOT).startsWith("te")
                ? Locale.forLanguageTag("te-IN")
                : Locale.forLanguageTag("en-IN");

        int result = tts.setLanguage(locale);

        if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.getDefault());
        }

        tts.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "JARVIS_TTS"
        );
    }

    private class JarvisVoice {

        @JavascriptInterface
        public void speak(String message) {
            handler.post(() -> speakText(message, "en-IN"));
        }

        @JavascriptInterface
        public void speak(String message, String language) {
            handler.post(() -> speakText(message, language));
        }

        @JavascriptInterface
        public void stop() {
            handler.post(() -> {
                if (tts != null) tts.stop();
            });
        }
    }

    // JavaScript bridge
    private class JarvisApps {

        @JavascriptInterface
        public String getAppsJson() {
            return MainActivity.this.getAppsJson();
        }

        @JavascriptInterface
        public boolean openApp(String packageName) {

            if (packageName == null) return false;

            try {
                Intent intent =
                        getPackageManager().getLaunchIntentForPackage(
                                packageName.trim()
                        );

                if (intent == null) return false;

                handler.post(() -> launchPackage(packageName));
                return true;

            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public boolean openAppByName(String appName) {

            if (appName == null) return false;

            String packageName = findPackage(appName);

            if (packageName == null) return false;

            return openApp(packageName);
        }
    }

    // Refresh apps after install/uninstall
    private void registerAppReceiver() {

        appReceiver = new BroadcastReceiver() {

            @Override
            public void onReceive(Context context, Intent intent) {

                discoverApps();

                if (webView != null) {
                    webView.post(() ->
                            webView.evaluateJavascript(
                                    "if(window.loadInstalledApps){window.loadInstalledApps();}",
                                    null
                            )
                    );
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");

        registerReceiver(
                appReceiver,
                filter,
                Context.RECEIVER_EXPORTED
        );
    }

    // Microphone permission
    private void handleMicPermission(PermissionRequest request) {

        Uri origin = request.getOrigin();

        if (origin == null ||
                !"https".equals(origin.getScheme()) ||
                !"subhashinib06-wq.github.io".equals(origin.getHost())) {
            request.deny();
            return;
        }

        for (String resource : request.getResources()) {
            if (!PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) {
                request.deny();
                return;
            }
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {

            request.grant(new String[]{
                    PermissionRequest.RESOURCE_AUDIO_CAPTURE
            });

        } else {

            pendingRequest = request;

            requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    MIC_REQUEST_CODE
            );
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        discoverApps();
        setupTTS();
        registerAppReceiver();

        webView = new WebView(this);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);

        webView.addJavascriptInterface(
                new JarvisVoice(), "AndroidTTS");

        webView.addJavascriptInterface(
                new JarvisApps(), "JarvisApps");

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> handleMicPermission(request));
            }
        });

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request) {

                Uri uri = request.getUrl();

                if (request.isForMainFrame() &&
                        "jarvis".equals(uri.getScheme())) {

                    String command = uri.getHost();

                    if ("settings".equals(command)) {
                        startActivity(
                                new Intent(Settings.ACTION_SETTINGS));
                        return true;
                    }

                    if ("wifi-settings".equals(command)) {
                        startActivity(
                                new Intent(Settings.ACTION_WIFI_SETTINGS));
                        return true;
                    }

                    if ("bluetooth-settings".equals(command)) {
                        startActivity(
                                new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
                        return true;
                    }

                    if ("app".equals(command)) {
                        String name = uri.getQueryParameter("name");
                        if (name != null) openAppByName(name);
                        return true;
                    }
                }

                if (uri != null &&
                        "https".equals(uri.getScheme()) &&
                        "subhashinib06-wq.github.io".equals(uri.getHost())) {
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
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == MIC_REQUEST_CODE &&
                pendingRequest != null) {

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                pendingRequest.grant(new String[]{
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE
                });

            } else {
                pendingRequest.deny();
            }

            pendingRequest = null;
        }
    }

    @Override
    protected void onDestroy() {

        if (pendingRequest != null) {
            pendingRequest.deny();
            pendingRequest = null;
        }

        if (appReceiver != null) {
            unregisterReceiver(appReceiver);
            appReceiver = null;
        }

        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }

        if (webView != null) {
            webView.removeJavascriptInterface("AndroidTTS");
            webView.removeJavascriptInterface("JarvisApps");
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
