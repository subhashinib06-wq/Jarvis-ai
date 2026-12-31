
package com.jarvis.ai;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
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
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class MainActivity extends Activity {

    private WebView webView;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    private PermissionRequest pendingRequest;

    private static final int MIC_REQUEST_CODE = 101;

    private static final String WEBSITE_HOST =
            "subhashinib06-wq.github.io";

    private static final String WEBSITE_URL =
            "https://subhashinib06-wq.github.io/Jarvis-ai/";

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Map<String, String> appMap =
            new HashMap<>();

    private BroadcastReceiver appReceiver;

    // Normalize names for matching
    private String normalize(String value) {

        if (value == null) return "";

        return value.toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    // Discover all installed launcher applications
    private synchronized JSONArray discoverApps() {

        appMap.clear();

        JSONArray result = new JSONArray();

        PackageManager pm = getPackageManager();

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> activities =
                pm.queryIntentActivities(intent, 0);

        Map<String, String> uniqueApps =
                new HashMap<>();

        for (ResolveInfo info : activities) {

            try {

                String packageName =
                        info.activityInfo.packageName;

                String label =
                        info.loadLabel(pm).toString();

                if (packageName == null ||
                        label == null ||
                        label.trim().isEmpty()) {
                    continue;
                }

                uniqueApps.put(packageName, label);

            } catch (Exception ignored) {
            }
        }

        List<Map.Entry<String, String>> sortedApps =
                new ArrayList<>(uniqueApps.entrySet());

        Collections.sort(
                sortedApps,
                Comparator.comparing(
                        Map.Entry::getValue,
                        String.CASE_INSENSITIVE_ORDER
                )
        );

        for (Map.Entry<String, String> entry : sortedApps) {

            String packageName = entry.getKey();
            String label = entry.getValue();

            appMap.put(normalize(label), packageName);

            try {

                JSONObject item = new JSONObject();

                item.put("name", label);
                item.put("packageName", packageName);

                result.put(item);

            } catch (Exception ignored) {
            }
        }

        return result;
    }

    // Return app list to JavaScript
    private String getAppsJson() {

        return discoverApps().toString();
    }

    // Find package using app display name
    private synchronized String findPackage(String appName) {

        String requested = normalize(appName);

        if (requested.isEmpty()) return null;

        discoverApps();

        String exact = appMap.get(requested);

        if (exact != null) return exact;

        String matchedPackage = null;

        for (Map.Entry<String, String> entry :
                appMap.entrySet()) {

            String label = entry.getKey();

            if (label.length() < 3 ||
                    requested.length() < 3) {
                continue;
            }

            if (label.contains(requested) ||
                    requested.contains(label)) {

                if (matchedPackage != null &&
                        !matchedPackage.equals(entry.getValue())) {
                    return null;
                }

                matchedPackage = entry.getValue();
            }
        }

        return matchedPackage;
    }

    // Launch an application by package name
    private boolean launchPackage(String packageName) {

        if (packageName == null ||
                packageName.trim().isEmpty()) {
            return false;
        }

        try {

            Intent launchIntent =
                    getPackageManager()
                            .getLaunchIntentForPackage(
                                    packageName.trim()
                            );

            if (launchIntent == null) return false;

            launchIntent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
            );

            startActivity(launchIntent);

            return true;

        } catch (Exception e) {

            return false;
        }
    }

    // Launch by display name
    private boolean openAppByName(String appName) {

        String packageName = findPackage(appName);

        if (packageName == null) return false;

        return launchPackage(packageName);
    }

    // Text to speech
    private void setupTTS() {

        tts = new TextToSpeech(this, status -> {

            ttsReady =
                    status == TextToSpeech.SUCCESS;

            if (ttsReady && tts != null) {
                tts.setSpeechRate(0.9f);
            }
        });
    }

    private void speakText(
            String message,
            String language
    ) {

        if (tts == null ||
                !ttsReady ||
                message == null ||
                message.trim().isEmpty()) {
            return;
        }

        Locale locale =
                language != null &&
                language.toLowerCase(Locale.ROOT)
                        .startsWith("te")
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

    // Voice bridge
    private class JarvisVoice {

        @JavascriptInterface
        public void speak(String message) {

            handler.post(() ->
                    speakText(message, "en-IN")
            );
        }

        @JavascriptInterface
        public void speak(
                String message,
                String language
        ) {

            handler.post(() ->
                    speakText(message, language)
            );
        }

        @JavascriptInterface
        public void stop() {

            handler.post(() -> {

                if (tts != null) {
                    tts.stop();
                }
            });
        }
    }

    // App launcher JavaScript bridge
    private class JarvisApps {

        @JavascriptInterface
        public String getAppsJson() {

            return MainActivity.this.getAppsJson();
        }

        @JavascriptInterface
        public boolean openApp(String packageName) {

            if (packageName == null ||
                    packageName.trim().isEmpty()) {
                return false;
            }

            Intent launchIntent =
                    getPackageManager()
                            .getLaunchIntentForPackage(
                                    packageName.trim()
                            );

            if (launchIntent == null) return false;

            handler.post(() -> {

                launchPackage(packageName);
            });

            return true;
        }

        @JavascriptInterface
        public boolean openAppByName(String appName) {

            if (appName == null) return false;

            String packageName = findPackage(appName);

            if (packageName == null) return false;

            return openApp(packageName);
        }
    }

    // Refresh list when apps are installed or removed
    private void registerAppReceiver() {

        appReceiver = new BroadcastReceiver() {

            @Override
            public void onReceive(
                    Context context,
                    Intent intent
            ) {

                discoverApps();

                if (webView != null) {

                    webView.post(() ->
                            webView.evaluateJavascript(
                                    "if(window.loadInstalledApps){" +
                                    "window.loadInstalledApps();" +
                                    "}",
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

        if (Build.VERSION.SDK_INT >= 33) {

            registerReceiver(
                    appReceiver,
                    filter,
                    Context.RECEIVER_EXPORTED
            );

        } else {

            registerReceiver(
                    appReceiver,
                    filter
            );
        }
    }

    // Check microphone permission
    private void handleMicPermission(
            PermissionRequest request
    ) {

        Uri origin = request.getOrigin();

        if (origin == null ||
                !"https".equals(origin.getScheme()) ||
                !WEBSITE_HOST.equals(origin.getHost())) {

            request.deny();
            return;
        }

        String[] resources = request.getResources();

        for (String resource : resources) {

            if (!PermissionRequest.RESOURCE_AUDIO_CAPTURE
                    .equals(resource)) {

                request.deny();
                return;
            }
        }

        if (checkSelfPermission(
                Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED) {

            request.grant(new String[]{
                    PermissionRequest.RESOURCE_AUDIO_CAPTURE
            });

        } else {

            pendingRequest = request;

            requestPermissions(
                    new String[]{
                            Manifest.permission.RECORD_AUDIO
                    },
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
                new JarvisVoice(),
                "AndroidTTS"
        );

        webView.addJavascriptInterface(
                new JarvisApps(),
                "JarvisApps"
        );

        webView.setWebChromeClient(
                new WebChromeClient() {

            @Override
            public void onPermissionRequest(
                    PermissionRequest request
            ) {

                runOnUiThread(() ->
                        handleMicPermission(request)
                );
            }
        });

        webView.setWebViewClient(
                new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request
            ) {

                Uri uri = request.getUrl();

                if (uri == null) return true;

                if (request.isForMainFrame() &&
                        "jarvis".equals(uri.getScheme())) {

                    String command = uri.getHost();

                    try {

                        if ("settings".equals(command)) {

                            startActivity(
                                    new Intent(
                                            Settings.ACTION_SETTINGS
                                    )
                            );

                            return true;
                        }

                        if ("wifi-settings".equals(command)) {

                            startActivity(
                                    new Intent(
                                            Settings.ACTION_WIFI_SETTINGS
                                    )
                            );

                            return true;
                        }

                        if ("bluetooth-settings".equals(command)) {

                            startActivity(
                                    new Intent(
                                            Settings.ACTION_BLUETOOTH_SETTINGS
                                    )
                            );

                            return true;
                        }

                        if ("app".equals(command)) {

                            String name =
                                    uri.getQueryParameter("name");

                            if (name != null) {
                                openAppByName(name);
                            }

                            return true;
                        }

                    } catch (Exception ignored) {

                        return true;
                    }
                }

                if ("https".equals(uri.getScheme()) &&
                        WEBSITE_HOST.equals(uri.getHost())) {

                    return false;
                }

                return true;
            }
        });

        setContentView(webView);

        webView.loadUrl(WEBSITE_URL);
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (webView != null) {
            discoverApps();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == MIC_REQUEST_CODE &&
                pendingRequest != null) {

            if (grantResults.length > 0 &&
                    grantResults[0] ==
                    PackageManager.PERMISSION_GRANTED) {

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

            try {
                unregisterReceiver(appReceiver);
            } catch (Exception ignored) {
            }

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

        if (webView != null &&
                webView.canGoBack()) {

            webView.goBack();

        } else {

            super.onBackPressed();
        }
    }
}
