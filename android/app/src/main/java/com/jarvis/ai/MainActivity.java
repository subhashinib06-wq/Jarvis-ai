
package com.jarvis.ai;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.content.Intent;
import android.provider.Settings;
import android.net.Uri;

public class MainActivity extends Activity {

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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

                    if ("settings".equals(uri.getHost())) {
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                        return true;
                    }

                    if ("wifi-settings".equals(uri.getHost())) {
                        startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
                        return true;
                    }

                    if ("bluetooth-settings".equals(uri.getHost())) {
                        startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
                        return true;
                    }

                    if ("youtube".equals(uri.getHost())) {
                        Intent launchIntent =
                            getPackageManager().getLaunchIntentForPackage(
                                "com.google.android.youtube"
                            );

                        if (launchIntent != null) {
                            startActivity(launchIntent);
                        } else {
                            startActivity(new Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.youtube.com")
                            ));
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
