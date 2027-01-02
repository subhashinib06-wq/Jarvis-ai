package com.jarvis.ai;

import android.Manifest;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.provider.AlarmClock;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.webkit.JavascriptInterface;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    private static final String TAG = "JARVIS";
    private static final int AUDIO_PERMISSION_CODE = 101;

    private static final String WEBSITE_URL =
            "https://subhashinib06-wq.github.io/Jarvis-ai/";

    private static final String TRUSTED_HOST =
            "subhashinib06-wq.github.io";

    private WebView webView;
    private TextToSpeech textToSpeech;
    private boolean ttsReady = false;
    private SpeechRecognizer speechRecognizer;

    private PermissionRequest pendingAudioRequest;

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setMediaPlaybackRequiresUserGesture(false);

        webView.addJavascriptInterface(new AndroidTTS(), "AndroidTTS");
        webView.addJavascriptInterface(new JarvisApps(), "JarvisApps");

        webView.addJavascriptInterface(new JarvisDevice(), "JarvisDevice");

        webView.addJavascriptInterface(new JarvisVoice(), "JarvisVoice");

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                Uri origin = request.getOrigin();

                boolean trusted = origin != null
                        && "https".equalsIgnoreCase(origin.getScheme())
                        && TRUSTED_HOST.equalsIgnoreCase(origin.getHost());

                if (!trusted) {
                    request.deny();
                    return;
                }

                boolean audioRequested = false;

                for (String resource : request.getResources()) {
                    if (PermissionRequest.RESOURCE_AUDIO_CAPTURE
                            .equals(resource)) {
                        audioRequested = true;
                        break;
                    }
                }

                if (!audioRequested) {
                    request.deny();
                    return;
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                        && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) {

                    if (pendingAudioRequest != null) {
                        pendingAudioRequest.deny();
                    }

                    pendingAudioRequest = request;

                    requestPermissions(
                            new String[]{Manifest.permission.RECORD_AUDIO},
                            AUDIO_PERMISSION_CODE
                    );
                    return;
                }

                request.grant(new String[]{
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE
                });
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view, String url) {

                if (url == null) return true;

                if (url.startsWith("jarvis://")) {
                    handleJarvisUrl(url);
                    return true;
                }

                Uri uri = Uri.parse(url);

                return !("https".equalsIgnoreCase(uri.getScheme())
                        && TRUSTED_HOST.equalsIgnoreCase(uri.getHost()));
            }
        });

        initializeTTS();
        webView.loadUrl(WEBSITE_URL);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == AUDIO_PERMISSION_CODE) {
            if (pendingAudioRequest != null) {
                if (grantResults.length > 0
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                    pendingAudioRequest.grant(new String[]{
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE
                    });
                } else {
                    pendingAudioRequest.deny();
                }

                pendingAudioRequest = null;
            }
        }
    }

    private void initializeTTS() {
        textToSpeech = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = textToSpeech.setLanguage(
                        new Locale("en", "IN"));

                if (result == TextToSpeech.LANG_MISSING_DATA
                        || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    textToSpeech.setLanguage(Locale.US);
                }

                ttsReady = true;
            } else {
                ttsReady = false;
                Log.e(TAG, "TextToSpeech initialization failed");
            }
        });
    }

    private void handleJarvisUrl(String url) {
        Uri uri = Uri.parse(url);
        String host = uri.getHost();

        if (host == null) return;

        if ("settings".equalsIgnoreCase(host)) {
            openSystemSettings(new Intent(
                    android.provider.Settings.ACTION_SETTINGS));

        } else if ("wifi-settings".equalsIgnoreCase(host)) {
            openSystemSettings(new Intent(
                    android.provider.Settings.ACTION_WIFI_SETTINGS));

        } else if ("bluetooth-settings".equalsIgnoreCase(host)) {
            openSystemSettings(new Intent(
                    android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));

        } else if ("app".equalsIgnoreCase(host)) {
            String name = uri.getQueryParameter("name");

            if (name != null && !name.trim().isEmpty()) {
                new JarvisApps().openAppByName(name);
            }
        }
    }

    private void openSystemSettings(Intent intent) {
        try {
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            }
        } catch (Exception e) {
            Log.e(TAG, "Could not open settings", e);
        }
    }

    public class AndroidTTS {

        @JavascriptInterface
        public void speak(String message) {
            speak(message, "en-IN");
        }

        @JavascriptInterface
        public void speak(String message, String language) {
            if (message == null || message.trim().isEmpty()) return;

            mainHandler.post(() -> {
                if (textToSpeech == null || !ttsReady) return;

                Locale locale = "te-IN".equalsIgnoreCase(language)
                        ? new Locale("te", "IN")
                        : new Locale("en", "IN");

                int result = textToSpeech.setLanguage(locale);

                if (result == TextToSpeech.LANG_MISSING_DATA
                        || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    textToSpeech.setLanguage(Locale.US);
                }

                textToSpeech.speak(
                        message,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "JARVIS_TTS"
                );
            });
        }

        @JavascriptInterface
        public void stop() {
            mainHandler.post(() -> {
                if (textToSpeech != null) {
                    textToSpeech.stop();
                }
            });
        }
    }

    public class JarvisVoice {

        @JavascriptInterface
        public boolean isOffline() {
            try {
                ConnectivityManager manager = (ConnectivityManager)
                        getSystemService(Context.CONNECTIVITY_SERVICE);

                NetworkCapabilities network = manager.getNetworkCapabilities(
                        manager.getActiveNetwork());

                return network == null || !network.hasCapability(
                        NetworkCapabilities.NET_CAPABILITY_VALIDATED);
            } catch (Exception e) {
                Log.e(TAG, "Network check failed", e);
                return false;
            }
        }

        @JavascriptInterface
        public boolean downloadLanguage(String language) {
            if (Build.VERSION.SDK_INT < 33
                    || !SpeechRecognizer.isRecognitionAvailable(MainActivity.this)) {
                return false;
            }

            mainHandler.post(() -> {
                try {
                    if (speechRecognizer != null) speechRecognizer.destroy();

                    speechRecognizer = SpeechRecognizer
                            .createSpeechRecognizer(MainActivity.this);

                    Intent intent = new Intent(
                            RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                            "te-IN".equals(language) ? "te-IN" : "en-IN");

                    speechRecognizer.triggerModelDownload(intent);
                } catch (Exception e) {
                    Log.e(TAG, "Voice download failed", e);
                }
            });

            return true;
        }

        @JavascriptInterface
        public void listen(String language) {
            mainHandler.post(() -> startOfflineListening(language));
        }

        @JavascriptInterface
        public void stop() {
            mainHandler.post(() -> {
                if (speechRecognizer != null) speechRecognizer.cancel();
            });
        }
    }

    private void startOfflineListening(String language) {
        if (webView == null) return;

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    AUDIO_PERMISSION_CODE);
            sendToPage("onJarvisSpeechError", "permission");
            return;
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            sendToPage("onJarvisSpeechError", "unavailable");
            return;
        }

        if (textToSpeech != null) textToSpeech.stop();
        if (speechRecognizer != null) speechRecognizer.destroy();

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onResults(Bundle results) {
                ArrayList<String> words = results.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION);

                if (words == null || words.isEmpty()) {
                    sendToPage("onJarvisSpeechError", "nomatch");
                } else {
                    sendToPage("onJarvisSpeech", words.get(0));
                }
            }

            @Override
            public void onError(int error) {
                sendToPage("onJarvisSpeechError", String.valueOf(error));
            }

            @Override public void onReadyForSpeech(Bundle params) { }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float rmsdB) { }
            @Override public void onBufferReceived(byte[] buffer) { }
            @Override public void onEndOfSpeech() { }
            @Override public void onPartialResults(Bundle partialResults) { }
            @Override public void onEvent(int eventType, Bundle params) { }
        });

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                "te-IN".equals(language) ? "te-IN" : "en-IN");
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        speechRecognizer.startListening(intent);
    }

    private void sendToPage(String function, String value) {
        mainHandler.post(() -> {
            if (webView != null) {
                webView.evaluateJavascript("window." + function + " && window."
                        + function + "(" + JSONObject.quote(value) + ")", null);
            }
        });
    }

    public class JarvisDevice {

        @JavascriptInterface
        public boolean setTorch(boolean on) {
            try {
                CameraManager manager =
                        (CameraManager) getSystemService(Context.CAMERA_SERVICE);

                for (String id : manager.getCameraIdList()) {
                    Boolean hasFlash = manager.getCameraCharacteristics(id)
                            .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);

                    if (Boolean.TRUE.equals(hasFlash)) {
                        manager.setTorchMode(id, on);
                        return true;
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Torch failed", e);
            }

            return false;
        }

        @JavascriptInterface
        public boolean setAlarm(int hour, int minute) {
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                return false;
            }

            Intent intent = new Intent(AlarmClock.ACTION_SET_ALARM);
            intent.putExtra(AlarmClock.EXTRA_HOUR, hour);
            intent.putExtra(AlarmClock.EXTRA_MINUTES, minute);
            return startClock(intent);
        }

        @JavascriptInterface
        public boolean setTimer(int seconds) {
            if (seconds < 1 || seconds > 86400) return false;

            Intent intent = new Intent(AlarmClock.ACTION_SET_TIMER);
            intent.putExtra(AlarmClock.EXTRA_LENGTH, seconds);
            return startClock(intent);
        }

        private boolean startClock(Intent intent) {
            intent.putExtra(AlarmClock.EXTRA_SKIP_UI, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            try {
                startActivity(intent);
                return true;
            } catch (Exception e) {
                Log.e(TAG, "Clock request failed", e);
                return false;
            }
        }
    }

    public class JarvisApps {

        @JavascriptInterface
        public String getAppsJson() {
            JSONArray array = new JSONArray();

            try {
                List<ResolveInfo> apps = getLauncherApps();
                Set<String> seen = new HashSet<>();

                for (ResolveInfo info : apps) {
                    if (info.activityInfo == null) continue;

                    String packageName = info.activityInfo.packageName;

                    if (packageName == null || seen.contains(packageName)) {
                        continue;
                    }

                    seen.add(packageName);

                    String appName =
                            info.loadLabel(getPackageManager()).toString();

                    JSONObject item = new JSONObject();
                    item.put("name", appName);
                    item.put("packageName", packageName);

                    array.put(item);
                }

            } catch (Exception e) {
                Log.e(TAG, "App list error", e);
            }

            return array.toString();
        }

        @JavascriptInterface
        public boolean openApp(String packageName) {
            if (packageName == null || packageName.trim().isEmpty()) {
                return false;
            }

            Intent launchIntent =
                    getPackageManager().getLaunchIntentForPackage(
                            packageName.trim());

            if (launchIntent == null) return false;

            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            mainHandler.post(() -> {
                try {
                    startActivity(launchIntent);
                } catch (Exception e) {
                    Log.e(TAG, "App launch failed: " + packageName, e);
                }
            });

            return true;
        }

        @JavascriptInterface
        public boolean openAppByName(String appName) {
            if (appName == null || appName.trim().isEmpty()) {
                return false;
            }

            String requested = normalize(appName);
            List<ResolveInfo> apps = getLauncherApps();

            String matchedPackage = null;
            int matchCount = 0;

            for (ResolveInfo info : apps) {
                if (info.activityInfo == null) continue;

                String label =
                        info.loadLabel(getPackageManager()).toString();

                String packageName = info.activityInfo.packageName;

                if (normalize(label).equals(requested)
                        || normalize(packageName).equals(requested)) {

                    matchedPackage = packageName;
                    matchCount++;
                }
            }

            if (matchCount != 1 || matchedPackage == null) {
                return false;
            }

            return openApp(matchedPackage);
        }
    }

    private List<ResolveInfo> getLauncherApps() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> apps =
                getPackageManager().queryIntentActivities(intent, 0);

        Collections.sort(apps, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo b) {
                String first =
                        a.loadLabel(getPackageManager()).toString();

                String second =
                        b.loadLabel(getPackageManager()).toString();

                return first.compareToIgnoreCase(second);
            }
        });

        return apps;
    }

    private String normalize(String value) {
        return value == null
                ? ""
                : value.toLowerCase(Locale.ROOT)
                        .replaceAll("[^\\p{L}\\p{N}]", "");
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
        if (pendingAudioRequest != null) {
            pendingAudioRequest.deny();
            pendingAudioRequest = null;
        }

        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }

        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
        }

        if (webView != null) {
            webView.removeJavascriptInterface("AndroidTTS");
            webView.removeJavascriptInterface("JarvisApps");
            webView.removeJavascriptInterface("JarvisDevice");
            webView.removeJavascriptInterface("JarvisVoice");
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
