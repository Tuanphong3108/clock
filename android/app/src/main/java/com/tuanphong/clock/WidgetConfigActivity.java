package com.tuanphong.clock;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.*;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.webkit.WebViewAssetLoader;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;

/** Màn chọn mặt đồng hồ / kiểu / thành phố: trang HTML riêng, ảnh xem trước vẽ bằng đúng bộ vẽ của widget. */
public class WidgetConfigActivity extends Activity {
    private int widgetId;
    private String kind;
    private WebView web;
    private boolean pageReady;
    private int safeTopDp, safeBottomDp, safeLeftDp, safeRightDp;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        setResult(RESULT_CANCELED, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
        AppWidgetProviderInfo info = widgetId == AppWidgetManager.INVALID_APPWIDGET_ID ? null
                : AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId);
        if (info == null) { finish(); return; }
        kind = WidgetUpdater.kindOf(info.provider.getClassName());

        web = new WebView(this);
        web.setBackgroundColor(WidgetRenderer.palette(this).bg);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setBlockNetworkLoads(true);
        web.addJavascriptInterface(new Bridge(), "WidgetCfg");
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override public void onPageFinished(WebView v, String url) {
                pageReady = true;
                pushSafeAreaToWeb();
            }
        });
        ViewCompat.setOnApplyWindowInsetsListener(web, (v, ins) -> {
            Insets i = ins.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            float d = getResources().getDisplayMetrics().density;
            if (d <= 0f) d = 1f;
            safeTopDp = Math.round(i.top / d);
            safeBottomDp = Math.round(i.bottom / d);
            safeLeftDp = Math.round(i.left / d);
            safeRightDp = Math.round(i.right / d);
            pushSafeAreaToWeb();
            return WindowInsetsCompat.CONSUMED;
        });
        setContentView(web);
        web.loadUrl("https://appassets.androidplatform.net/assets/widget-config.html");
    }

    private void pushSafeAreaToWeb() {
        if (!pageReady || web == null) return;
        String js = "(()=>{const s=document.documentElement.style;"
                + "s.setProperty('--safe-top','" + safeTopDp + "px');"
                + "s.setProperty('--safe-bottom','" + safeBottomDp + "px');"
                + "s.setProperty('--safe-left','" + safeLeftDp + "px');"
                + "s.setProperty('--safe-right','" + safeRightDp + "px');})()";
        web.post(() -> { if (web != null) web.evaluateJavascript(js, null); });
    }

    @Override protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }

    private static String hex(int c) { return String.format("#%06X", 0xFFFFFF & c); }

    class Bridge {
        @JavascriptInterface public String info() {
            try {
                WidgetRenderer.Pal p = WidgetRenderer.palette(WidgetConfigActivity.this);
                JSONArray cities = new JSONArray();
                for (int i = 0; i < WidgetStore.CITIES.length; i++) cities.put(WidgetStore.cityJson(i));
                return new JSONObject().put("kind", kind)
                        .put("lang", ClockI18n.resolveLang(WidgetConfigActivity.this))
                        .put("current", WidgetStore.get(WidgetConfigActivity.this, widgetId, kind))
                        .put("cities", cities)
                        .put("colors", new JSONObject().put("bg", hex(p.bg)).put("text", hex(p.text))
                                .put("muted", hex(p.muted)).put("accent", hex(p.num)).put("onAccent", hex(p.onNum)))
                        .toString();
            } catch (Exception e) { return "{}"; }
        }
        /** Trả data URL PNG của widget với cấu hình truyền vào. */
        @JavascriptInterface public String preview(String cfgJson) {
            try {
                boolean world = "world".equals(kind);
                Bitmap bmp = WidgetRenderer.render(WidgetConfigActivity.this, kind, new JSONObject(cfgJson),
                        world ? 640 : 400, world ? 300 : 400, System.currentTimeMillis());
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                return "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
            } catch (Exception e) { return ""; }
        }
        @JavascriptInterface public void save(String cfgJson) {
            runOnUiThread(() -> {
                try {
                    WidgetStore.put(WidgetConfigActivity.this, widgetId, new JSONObject(cfgJson));
                    WidgetUpdater.update(WidgetConfigActivity.this, AppWidgetManager.getInstance(WidgetConfigActivity.this), widgetId, kind);
                    WidgetUpdater.scheduleTick(WidgetConfigActivity.this);
                    setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
                } catch (Exception ignored) {}
                finish();
            });
        }
        @JavascriptInterface public void cancel() { runOnUiThread(WidgetConfigActivity.this::finish); }
    }
}
