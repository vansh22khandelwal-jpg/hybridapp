package com.hybridapp;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

public class MainActivity extends Activity {

    private WebView myWebView;

    // GitHub Actions build ke waqt isko automatically user ke URL se replace kar dega
    private String WEBSITE_URL = "REPLACE_WITH_USER_URL";

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Top Title Bar hatane ke liye
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        setContentView(R.layout.activity_main);

        myWebView = findViewById(R.id.myWebView);

        // Android 15+ (targetSdk 36) edge-to-edge fix
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH) {
            myWebView.setOnApplyWindowInsetsListener((v, insets) -> {
                v.setPadding(
                    insets.getSystemWindowInsetLeft(),
                    insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),
                    insets.getSystemWindowInsetBottom()
                );
                return insets;
            });
        }

        // WebView settings
        WebSettings webSettings = myWebView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setAllowFileAccess(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setUseWideViewPort(true);

        // Links app ke andar khulein aur offline hone par clean error page dikhe
        myWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    String offlineHtml = "<html><body style='text-align:center; padding-top:120px; font-family:sans-serif;'>" +
                            "<h2>No Internet Connection</h2>" +
                            "<p>Please check your network and try again.</p>" +
                            "<button onclick='location.reload()' style='padding:12px 24px; background:#000; color:#fff; border:none; border-radius:6px; font-size:16px;'>Retry</button>" +
                            "</body></html>";
                    view.loadData(offlineHtml, "text/html", "UTF-8");
                }
            }
        });

        myWebView.setWebChromeClient(new WebChromeClient());

        // JavaScript Bridge Connect Karein
        myWebView.addJavascriptInterface(new WebAppInterface(this), "AndroidBridge");

        // Dynamic Website URL Load Karein
        myWebView.loadUrl(WEBSITE_URL);
    }

    @Override
    public void onBackPressed() {
        if (myWebView.canGoBack()) {
            myWebView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // Native Bridge Class (Website ke JS se Android features chalane ke liye)
    public static class WebAppInterface {
        Context mContext;

        WebAppInterface(Context c) {
            mContext = c;
        }

        // 1. Toast Message: Hybrid.toast("Hello")
        @JavascriptInterface
        public void showToast(String message) {
            Toast.makeText(mContext, message, Toast.LENGTH_SHORT).show();
        }

        // 2. Vibrate: Hybrid.vibrate(200)
        @JavascriptInterface
        public void vibrate(long milliseconds) {
            Vibrator v = (Vibrator) mContext.getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(milliseconds, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    @SuppressWarnings("deprecation")
                    long ms = milliseconds;
                    v.vibrate(ms);
                }
            }
        }

        // 3. Native Share Sheet: Hybrid.share("Title", "Link or Text")
        @JavascriptInterface
        public void share(String title, String text) {
            Intent sendIntent = new Intent();
            sendIntent.setAction(Intent.ACTION_SEND);
            sendIntent.putExtra(Intent.EXTRA_TEXT, text);
            sendIntent.setType("text/plain");
            Intent shareIntent = Intent.createChooser(sendIntent, title);
            shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            mContext.startActivity(shareIntent);
        }

        // 4. Native Alert Dialog: Hybrid.alert("Title", "Message")
        @JavascriptInterface
        public void showAlert(String title, String message) {
            if (mContext instanceof Activity) {
                ((Activity) mContext).runOnUiThread(() -> {
                    new AlertDialog.Builder(mContext)
                        .setTitle(title)
                        .setMessage(message)
                        .setPositiveButton("OK", null)
                        .show();
                });
            }
        }
    }
}
