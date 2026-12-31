package com.jarvis.ai;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.webkit.WebResourceRequest;
import android.webkit.JavascriptInterface;
import android.content.Intent;
import android.provider.Settings;
import android.net.Uri;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.List;

public class MainActivity extends Activity {

    private WebView webView;
    private PermissionRequest pendingRequest;

    private static final int MIC_REQUEST_CODE = 101;

    private TextToSpeech textToSpeech;
    private boolean ttsReady = false;

    private final Map<String, String> apps = new HashMap<>();

    private String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT).trim();
    }

    // Universal installed app discovery
    private void setupApps() {
        apps.clear();

        PackageManager pm = getPackageManager();

        List<ApplicationInfo> installed =
            pm.getInstalledApplications(
                PackageManager.GET_META_DATA
            );

        for (ApplicationInfo info : installed) {
            try {
                String packageName = info.packageName;

                if (packageName == null) continue;

                Intent launchIntent =
                    pm.getLaunchIntentForPackage(packageName);

                if (launchIntent == null) continue;

                String label =
                    pm.getApplicationLabel(info).toString();

                apps.put(normalize(label), packageName);

            } catch (Exception e) {
                // Skip unavailable apps
            }
        }
    }

    // Open app by name or package name
    private boolean openApp(String appName) {

        if (appName == null || appName.trim().isEmpty()) {
            return false;
        }

        String name = normalize(appName);

        if (name.equals("settings")) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
            return true;
        }

        String packageName = apps.get(name);

        if (packageName == null) {
            for (Map.Entry<String, String> entry : apps.entrySet()) {
                if (entry.getKey().contains(name) ||
                    name.contains(entry.getKey())) {
                    packageName = entry.getValue();
                    break;
                }
            }
        }

        if (packageName == null) {
            // Allow direct package-name requests
            packageName = appName.trim();
        }

        return launchPackage(packageName);
    }

    private boolean launchPackage(String packageName) {

        if (packageName == null) return false;

        try {
            Intent launch = getPackageManager()
                .getLaunchIntentForPackage(packageName);

            if (launch == null) return false;

            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
            return true;

        } catch (Exception e) {
            return false;
        }
    }

    // Text to speech
    private void setupTextToSpeech() {
        textToSpeech = new TextToSpeech(this, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
        });
    }

    private void speakText(String message, String language) {

        if (textToSpeech == null || !ttsReady ||
            message == null || message.trim().isEmpty()) {
            return;
        }

        Locale locale = language != null &&
            language.toLowerCase(Locale.ROOT).startsWith("te")
            ? Locale.forLanguageTag("te-IN")
            : Locale.forLanguageTag("en-IN");

        int result = textToSpeech.setLanguage(locale);

        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED) {
            textToSpeech.setLanguage(Locale.getDefault());
        }

        textToSpeech.setSpeechRate(0.9f);

        textToSpeech.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "JARVIS_VOICE"
        );
    }

    private class JarvisVoice {

        @JavascriptInterface
        public void speak(String message) {
            runOnUiThread(() ->
                speakText(message, "en-IN")
            );
        }

        @JavascriptInterface
        public void speak(String message, String language) {
            runOnUiThread(() ->
                speakText(message, language)
            );
        }

        @JavascriptInterface
        public void stop() {
            runOnUiThread(() -> {
                if (textToSpeech != null) {
                    textToSpeech.stop();
                }
            });
        }
    }

    // JavaScript bridge for universal app launcher
    private class JarvisApps {

        @JavascriptInterface
        public String getAppsJson() {

            setupApps();

            JSONArray array = new JSONArray();

            for (Map.Entry<String, String> entry : apps.entrySet()) {
                try {
                    JSONObject item = new JSONObject();

                    item.put("name", entry.getKey());
                    item.put("packageName", entry.getValue());

                    array.put(item);

                } catch (Exception e) {
                    // Skip invalid entry
                }
            }

            return array.toString();
        }

        @JavascriptInterface
        public boolean openApp(String packageName) {

            if (packageName == null) return false;

            final boolean[] result = {false};

            runOnUiThread(() -> {
                result[0] = launchPackage(packageName);
            });

            return true;
        }
    }

    // Microphone permission
    private void handleMicPermission(PermissionRequest request) {

        if (!"https".equals(request.getOrigin().getScheme())
            || !"subhashinib06-wq.github.io".equals(
                request.getOrigin().getHost())) {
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

            request.grant(new String[] {
                PermissionRequest.RESOURCE_AUDIO_CAPTURE
            });

        } else {
            pendingRequest = request;

            requestPermissions(
                new String[] { Manifest.permission.RECORD_AUDIO },
                MIC_REQUEST_CODE
            );
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setupApps();
        setupTextToSpeech();

        webView = new WebView(this);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);

        webView.addJavascriptInterface(
            new JarvisVoice(), "AndroidTTS"
        );

        webView.addJavascriptInterface(
            new JarvisApps(), "JarvisApps"
        );

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> handleMicPermission(request));
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view, WebResourceRequest request) {

                Uri uri = request.getUrl();

                if (request.isForMainFrame()
                    && "jarvis".equals(uri.getScheme())) {

                    String command = uri.getHost();

                    if ("settings".equals(command)) {
                        startActivity(
                            new Intent(Settings.ACTION_SETTINGS)
                        );
                        return true;
                    }

                    if ("wifi-settings".equals(command)) {
                        startActivity(
                            new Intent(Settings.ACTION_WIFI_SETTINGS)
                        );
                        return true;
                    }

                    if ("bluetooth-settings".equals(command)) {
                        startActivity(
                            new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                        );
                        return true;
                    }

                    if ("app".equals(command)) {
                        String appName =
                            uri.getQueryParameter("name");

                        if (appName != null) {
                            setupApps();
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
    public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] grantResults) {

        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        );

        if (requestCode == MIC_REQUEST_CODE &&
            pendingRequest != null) {

            if (grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                pendingRequest.grant(new String[] {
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

        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }

        if (webView != null) {
            webView.removeJavascriptInterface("AndroidTTS");
            webView.removeJavascriptInterface("JarvisApps");
            webView.destroy();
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
