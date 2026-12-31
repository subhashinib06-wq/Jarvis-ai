package com.jarvis.ai;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    private static final String WEBSITE_URL =
            "https://subhashinib06-wq.github.io/Jarvis-ai/";

    private static final String WEBSITE_HOST =
            "subhashinib06-wq.github.io";

    private static final int MIC_PERMISSION_REQUEST = 501;

    private WebView webView;
    private TextToSpeech textToSpeech;
    private PermissionRequest pendingWebPermission;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);

        webView.addJavascriptInterface(
                new AndroidTTSBridge(), "AndroidTTS"
        );

        webView.addJavascriptInterface(
                new JarvisAppsBridge(), "JarvisApps"
        );

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    Uri origin = request.getOrigin();

                    boolean trusted = origin != null
                            && "https".equalsIgnoreCase(origin.getScheme())
                            && WEBSITE_HOST.equalsIgnoreCase(origin.getHost());

                    if (!trusted) {
                        request.deny();
                        return;
                    }

                    boolean asksForAudio = false;

                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE
                                .equals(resource)) {
                            asksForAudio = true;
                            break;
                        }
                    }

                    if (!asksForAudio) {
                        request.deny();
                        return;
                    }

                    if (checkSelfPermission(
                            Manifest.permission.RECORD_AUDIO
                    ) != PackageManager.PERMISSION_GRANTED) {

                        pendingWebPermission = request;

                        requestPermissions(
                                new String[]{
                                        Manifest.permission.RECORD_AUDIO
                                },
                                MIC_PERMISSION_REQUEST
                        );

                    } else {
                        request.grant(new String[]{
                                PermissionRequest.RESOURCE_AUDIO_CAPTURE
                        });
                    }
                });
            }
        });

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request) {
                return handleUrl(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    String url) {
                return handleUrl(Uri.parse(url));
            }
        });

        initializeTTS();
        webView.loadUrl(WEBSITE_URL);
    }

    private boolean handleUrl(Uri uri) {
        if (uri == null) return true;

        String scheme = uri.getScheme();
        String host = uri.getHost();

        if ("https".equalsIgnoreCase(scheme)
                && WEBSITE_HOST.equalsIgnoreCase(host)) {
            return false;
        }

        if (!"jarvis".equalsIgnoreCase(scheme)) return true;

        String command = host == null ? "" : host;

        switch (command) {
            case "settings":
                openSystemSettings(
                        new Intent(
                                android.provider.Settings.ACTION_SETTINGS
                        )
                );
                return true;

            case "wifi-settings":
                openSystemSettings(
                        new Intent(
                                android.provider.Settings.ACTION_WIFI_SETTINGS
                        )
                );
                return true;

            case "bluetooth-settings":
                openSystemSettings(
                        new Intent(
                                android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
                        )
                );
                return true;

            case "app":
                String appName = uri.getQueryParameter("name");
                if (appName != null) {
                    openAppByNameInternal(appName);
                }
                return true;

            default:
                return true;
        }
    }

    private void openSystemSettings(Intent intent) {
        try {
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initializeTTS() {
        textToSpeech = new TextToSpeech(
                getApplicationContext(),
                status -> {
                    if (status == TextToSpeech.SUCCESS
                            && textToSpeech != null) {
                        textToSpeech.setLanguage(
                                new Locale("en", "IN")
                        );
                    }
                }
        );
    }

    public class AndroidTTSBridge {

        @JavascriptInterface
        public void speak(String text) {
            speak(text, "en-IN");
        }

        @JavascriptInterface
        public void speak(String text, String language) {
            if (text == null || textToSpeech == null) return;

            runOnUiThread(() -> {
                if (textToSpeech == null) return;

                Locale locale = language != null
                        && language.toLowerCase(Locale.ROOT)
                        .startsWith("te")
                        ? new Locale("te", "IN")
                        : new Locale("en", "IN");

                int result = textToSpeech.setLanguage(locale);

                if (result == TextToSpeech.LANG_MISSING_DATA
                        || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    textToSpeech.setLanguage(
                            new Locale("en", "IN")
                    );
                }

                textToSpeech.speak(
                        text,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "JARVIS_TTS"
                );
            });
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

    public class JarvisAppsBridge {

        @JavascriptInterface
        public String getAppsJson() {
            return getInstalledAppsJson();
        }

        @JavascriptInterface
        public boolean openApp(String packageName) {
            if (packageName == null
                    || packageName.trim().isEmpty()) {
                return false;
            }

            Intent launchIntent = getPackageManager()
                    .getLaunchIntentForPackage(packageName);

            if (launchIntent == null) return false;

            runOnUiThread(() -> {
                try {
                    launchIntent.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                    );
                    startActivity(launchIntent);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });

            // True means launch request queued, not confirmed app launch.
            return true;
        }

        @JavascriptInterface
        public boolean openAppByName(String appName) {
            if (appName == null || appName.trim().isEmpty()) {
                return false;
            }

            runOnUiThread(() ->
                    openAppByNameInternal(appName)
            );

            return true;
        }
    }

    private String getInstalledAppsJson() {
        JSONArray apps = new JSONArray();
        Set<String> seenPackages = new HashSet<>();

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        try {
            List<ResolveInfo> results =
                    getPackageManager().queryIntentActivities(
                            intent,
                            PackageManager.MATCH_ALL
                    );

            for (ResolveInfo info : results) {
                if (info.activityInfo == null) continue;

                String packageName =
                        info.activityInfo.packageName;

                if (packageName == null
                        || packageName.equals(getPackageName())
                        || !seenPackages.add(packageName)) {
                    continue;
                }

                CharSequence label =
                        info.loadLabel(getPackageManager());

                JSONObject app = new JSONObject();

                app.put(
                        "name",
                        label == null ? packageName : label.toString()
                );

                app.put("packageName", packageName);
                apps.put(app);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return apps.toString();
    }

    private void openAppByNameInternal(String appName) {
        String wanted = normalize(appName);
        if (wanted.isEmpty()) return;

        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);

        try {
            List<ResolveInfo> results =
                    getPackageManager().queryIntentActivities(
                            query,
                            PackageManager.MATCH_ALL
                    );

            ResolveInfo exact = null;
            ResolveInfo partial = null;
            int partialCount = 0;

            for (ResolveInfo info : results) {
                if (info.activityInfo == null) continue;

                CharSequence label =
                        info.loadLabel(getPackageManager());

                String candidate = normalize(
                        label == null ? "" : label.toString()
                );

                if (candidate.equals(wanted)) {
                    exact = info;
                    break;
                }

                if (candidate.length() >= 3
                        && wanted.length() >= 3
                        && (candidate.contains(wanted)
                        || wanted.contains(candidate))) {
                    partial = info;
                    partialCount++;
                }
            }

            ResolveInfo selected = exact != null
                    ? exact
                    : (partialCount == 1 ? partial : null);

            if (selected != null) {
                Intent launchIntent =
                        getPackageManager().getLaunchIntentForPackage(
                                selected.activityInfo.packageName
                        );

                if (launchIntent != null) {
                    startActivity(launchIntent);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String normalize(String value) {
        if (value == null) return "";

        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == MIC_PERMISSION_REQUEST
                && pendingWebPermission != null) {

            if (grantResults.length > 0
                    && grantResults[0]
                    == PackageManager.PERMISSION_GRANTED) {

                pendingWebPermission.grant(new String[]{
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE
                });

            } else {
                pendingWebPermission.deny();
            }

            pendingWebPermission = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (pendingWebPermission != null) {
            pendingWebPermission.deny();
            pendingWebPermission = null;
        }

        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
        }

        if (webView != null) {
            webView.removeJavascriptInterface("AndroidTTS");
            webView.removeJavascriptInterface("JarvisApps");
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
