package com.tuanphong.clock;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {
    static final String APP_URL = "https://tuanphong3108.github.io/clock/";
    static final String LOCAL_URL = "https://appassets.androidplatform.net/assets/web/index.html";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "AndroidClock");
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith(APP_URL) || u.startsWith(LOCAL_URL)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception ignored) {}
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadUrl(LOCAL_URL);
            }
            @Override public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse e) {
                if (r.isForMainFrame()) v.loadUrl(LOCAL_URL);
            }
        });
        web.setFitsSystemWindows(true);
        setContentView(web);
        web.loadUrl(APP_URL);
        AlarmScheduler.rescheduleAll(this);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    class Bridge {
        @JavascriptInterface public String list() { return AlarmScheduler.all(MainActivity.this).toString(); }
        @JavascriptInterface public boolean save(String json) {
            try { AlarmScheduler.save(MainActivity.this, json); return true; } catch (Exception e) { return false; }
        }
        @JavascriptInterface public void remove(int id) { AlarmScheduler.delete(MainActivity.this, id); }
    }
}
