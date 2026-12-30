
package com.jarvis.ai;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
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

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;

public class MainActivity extends Activity {

    private WebView webView;
    private PermissionRequest pendingRequest;
    private static final int MIC_REQUEST_CODE = 101;
    private TextToSpeech textToSpeech;
    private boolean ttsReady = false;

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

    private void setupTextToSpeech() {
        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true;
            } else {
                ttsReady = false;
            }
        });
    }

    private class JarvisVoice {

        @JavascriptInterface
        public void speak(String message, String language) {
            runOnUiThread(() -> {
                if (textToSpeech == null || !ttsReady
                    || message == null || message.trim().isEmpty()) {
                    return;
                }

                Locale locale;

                if (language != null &&
                    language.toLowerCase().startsWith("te")) {
                    locale = Locale.forLanguageTag("te-IN");
                } else {
                    locale = Locale.forLanguageTag("en-IN");
                }

                int result = textToSpeech.setLanguage(locale);

                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    textToSpeech.setLanguage(Locale.getDefault());
                }

                textToSpeech.setSpeechRate(0.9f);
                textToSpeech.setPitch(1.0f);

                textToSpeech.speak(
                    message,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "JARVIS_VOICE"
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

    private void handleMicPermission(PermissionRequest request) {
        if (!"https".equals(request.getOrigin().getScheme())
            || !"subhashinib06-wq.github.io".equals(
                request.getOrigin().getHost())) {
            request.deny();
            return;
        }

        boolean audioRequested = false;

        for (String resource : request.getResources()) {
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) {
                audioRequested = true;
            } else {
                request.deny();
                return;
            }
        }

        if (!audioRequested) {
            request.deny();
            return;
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
            new JarvisVoice(),
            "AndroidTTS"
        );

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> handleMicPermission(request));
            }

            @Override
            public void onPermissionRequestCanceled(
                PermissionRequest request) {
                if (pendingRequest == request) {
                    pendingRequest = null;
                }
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
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                        return true;
                    }

                    if ("wifi-settings".equals(command)) {
                        startActivity(new Intent(
                            Settings.ACTION_WIFI_SETTINGS));
                        return true;
                    }

                    if ("bluetooth-settings".equals(command)) {
                        startActivity(new Intent(
                            Settings.ACTION_BLUETOOTH_SETTINGS));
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
    public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] grantResults) {

        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults);

        if (requestCode == MIC_REQUEST_CODE && pendingRequest != null) {

            if (grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                pendingRequest.grant(new String[] {
                    PermissionRequest.RESOURCE_AUDIO_CAPTURE
                });

            } else {
                pendingRequest.deny();
                Toast.makeText(this,
                    "Microphone permission denied",
                    Toast.LENGTH_SHORT).show();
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
            webView.destroy();
        }

        super.onDestroy();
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
