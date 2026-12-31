package com.jarvis.ai;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Locale;
import java.util.List;

public class MainActivity extends Activity {

    private WebView webView;
    private PermissionRequest pendingRequest;

    private static final int MIC_REQUEST_CODE = 101;

    private TextToSpeech textToSpeech;
    private boolean ttsReady = false;

    private final Map<String, String> apps = new HashMap<>();
    private final Set<String> launchablePackages = new HashSet<>();

    private String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT).trim();
    }

    // Discover apps that have launcher activities
    private void setupApps() {
        apps.clear();
        launchablePackages.clear();

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> activities =
            getPackageManager().queryIntentActivities(intent, 0);

        for (ResolveInfo info : activities) {
            if (info.activityInfo == null) continue;

            String packageName = info.activityInfo.packageName;

            if (packageName == null) continue;

            String label = info.loadLabel(getPackageManager()).toString();

            if (!launchablePackages.contains(packageName)) {
                launchablePackages.add(packageName);
                apps.put(normalize(label), packageName);
            }
        }

        apps.put("settings", "android.settings");
    }

    // Open app using its package name
    private void openApp(String appName) {
        String name = normalize(appName);

        if (name.equals("settings")) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
            return;
        }

        String packageName = apps.get(name);

        if (packageName == null) {
            Toast.makeText(this,
                "App not found: " + appName,
                Toast.LENGTH_LONG).show();
            return;
        }

        launchPackage(packageName);
    }

    private void launchPackage(String packageName) {
        if (packageName == null ||
            !launchablePackages.contains(packageName)) {
            Toast.makeText(this,
                "App not found",
                Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Intent launch = getPackageManager()
                .getLaunchIntentForPackage(packageName);

            if (launch != null) {
                startActivity(launch);
            } else {
                Toast.makeText(this,
                    "App unavailable",
                    Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            Toast.makeText(this,
                "Unable to open app",
                Toast.LENGTH_SHORT).show();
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

        // Supports HTML calling speak(text)
        @JavascriptInterface
        public void speak(String message) {
            runOnUiThread(() ->
                speakText(message, "en-IN")
            );
        }

        // Supports HTML calling speak(text, language)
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

    // JavaScript bridge for installed apps
    private class JarvisApps {

        @JavascriptInterface
        public String getAppsJson() {
            JSONArray array = new JSONArray();

            for (Map.Entry<String, String> entry : apps.entrySet()) {
                String packageName = entry.getValue();

                if (packageName == null ||
                    packageName.equals("android.settings")) {
                    continue;
                }

                try {
                    JSONObject item = new JSONObject();
                    item.put("name", entry.getKey());
                    item.put("packageName", packageName);
                    array.put(item);

                } catch (Exception e) {
                    // Skip invalid app entry
                }
            }

            return array.toString();
        }

        @JavascriptInterface
        public boolean openApp(String packageName) {
            if (packageName == null ||
                !launchablePackages.contains(packageName)) {
                return false;
            }

            runOnUiThread(() -> launchPackage(packageName));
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
