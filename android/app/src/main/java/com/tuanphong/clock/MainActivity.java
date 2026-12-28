package com.tuanphong.clock;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.core.content.ContextCompat;
import androidx.webkit.WebViewAssetLoader;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    static final String APP_URL = "https://tuanphong3108.github.io/clock/";
    static final String LOCAL_URL = "https://appassets.androidplatform.net/assets/web/index.html";
    private static final int REQ_NOTIF = 1;
    private static final int REQ_PICK_AUDIO = 3;
    private static final int REQ_CONFIRM_CRED = 4;
    private String credCallback;
    private static volatile MainActivity instance;

    private WebView web;
    private AudioManager audioManager;
    private NotificationManager notificationManager;
    private BroadcastReceiver volumeReceiver;
    private BroadcastReceiver timerAddReceiver;
    private BroadcastReceiver timerStopReceiver;
    private BroadcastReceiver alarmChangedReceiver;
    private MediaPlayer previewPlayer;
    private String pendingTab;
    private boolean pageReady;
    private float safeTopDp, safeBottomDp, safeLeftDp, safeRightDp;
    private boolean imeVisible;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        instance = this;
        audioManager = getSystemService(AudioManager.class);
        notificationManager = getSystemService(NotificationManager.class);
        LiveStateStore.ensureLiveChannel(this);

        web = new WebView(this);
        int initBg = resolveIsDark() ? getSystemColorInt("system_neutral1_900", 0xFF121216) : getSystemColorInt("system_neutral1_10", 0xFFFBF8FD);
        web.setBackgroundColor(initBg);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.getSettings().setSupportZoom(false);
        web.getSettings().setBuiltInZoomControls(false);
        web.addJavascriptInterface(new Bridge(), "AndroidClock");
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (u != null && "appassets.androidplatform.net".equals(u.getHost()) && "/__mpcover/".equals(u.getPath())) {
                    String path = u.getQueryParameter("p");
                    String ed = u.getQueryParameter("ed");
                    if (path != null && !path.isEmpty()) {
                        android.os.ParcelFileDescriptor pfd = MediaLink.openCover(MainActivity.this, path, ed);
                        if (pfd != null) {
                            java.util.Map<String, String> headers = new java.util.HashMap<>();
                            headers.put("Cache-Control", "public, max-age=604800");
                            headers.put("Access-Control-Allow-Origin", "*");
                            return new WebResourceResponse("image/jpeg", null, 200, "OK", headers,
                                    new android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd));
                        }
                    }
                    return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", null,
                            new java.io.ByteArrayInputStream(new byte[0]));
                }
                if (u != null && "appassets.androidplatform.net".equals(u.getHost()) && "/__sndcover/".equals(u.getPath())) {
                    String sid = u.getQueryParameter("s");
                    java.io.InputStream in = SoundMeta.openCover(MainActivity.this, sid);
                    if (in != null) {
                        java.util.Map<String, String> headers = new java.util.HashMap<>();
                        headers.put("Cache-Control", "no-store");
                        headers.put("Access-Control-Allow-Origin", "*");
                        return new WebResourceResponse("image/jpeg", null, 200, "OK", headers, in);
                    }
                    return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", null,
                            new java.io.ByteArrayInputStream(new byte[0]));
                }
                return loader.shouldInterceptRequest(u);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (u.startsWith(APP_URL) || u.startsWith(LOCAL_URL)) return false;
                // Khung nhúng trang tải Media Player: chỉ cho điều hướng trong chính trang đó, link khác (vd. tệp APK) mở bằng trình duyệt ngoài
                if (!r.isForMainFrame() && u.startsWith("https://tuanphong3108.github.io/music-player")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception ignored) {}
                return true;
            }
            @Override public void onPageFinished(WebView v, String url) {
                pageReady = true;
                pushDynamicColorsToWeb();
                pushSafeAreaToWeb();
                pushAlarmVolumeToWeb();
                evalJs("window.__onNativeLiveSync && window.__onNativeLiveSync()");
                flushPendingTab();
            }
            @Override public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                // Tiến trình vẽ của WebView bị hệ thống thu hồi: không xử lý thì cả app sập. Giữ app sống và tải lại trang.
                try { v.loadUrl(APP_URL); } catch (Throwable ignored) {}
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadUrl(LOCAL_URL);
            }
            @Override public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse e) {
                if (r.isForMainFrame()) v.loadUrl(LOCAL_URL);
            }
        });
        applySystemBarsColor();
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.setBackgroundColor(initBg);
        root.addView(web, new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT));
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets sys = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = insets.getInsets(android.view.WindowInsets.Type.ime());
                float density = getResources().getDisplayMetrics().density;
                if (density <= 0f) density = 1f;
                safeTopDp = sys.top / density;
                safeBottomDp = sys.bottom / density;
                safeLeftDp = sys.left / density;
                safeRightDp = sys.right / density;
                imeVisible = ime.bottom > sys.bottom;
                // WebView luôn phủ full edge-to-edge sau status bar & gesture bar;
                // chỉ thu nhỏ đáy bằng chiều cao bàn phím (IME) để không bị cuộn nguyên khung.
                v.setPadding(0, 0, 0, imeVisible ? ime.bottom : 0);
                pushSafeAreaToWeb();
                return android.view.WindowInsets.CONSUMED;
            });
        } else {
            root.setFitsSystemWindows(true);
        }
        setContentView(root);
        web.setHapticFeedbackEnabled(false); // không rung mỗi lần nhấn giữ; chỉ rung ở chỗ app chủ động gọi
        web.loadUrl(APP_URL);
        showLastCrashIfAny();
        captureOpenTabIntent(getIntent());
        AlarmScheduler.rescheduleAll(this);
        // targetSdk 36+: predictive back bật mặc định, hệ thống không còn gọi onBackPressed()
        // Chỉ đăng ký callback khi web báo còn lớp để đóng (sheet/trang/hộp thoại/tab khác); ở màn hình chính để hệ thống tự chạy animation về Home
        if (Build.VERSION.SDK_INT >= 33) backCallback = makeBackCallback();

        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }

        // Lắng nghe thay đổi âm lượng báo thức từ phím cứng để đồng bộ 2 chiều lên UI
        volumeReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if ("android.media.VOLUME_CHANGED_ACTION".equals(intent.getAction())) {
                    int stream = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1);
                    if (stream == AudioManager.STREAM_ALARM) {
                        pushAlarmVolumeToWeb();
                    }
                }
            }
        };
        IntentFilter vf = new IntentFilter("android.media.VOLUME_CHANGED_ACTION");
        ContextCompat.registerReceiver(this, volumeReceiver, vf, ContextCompat.RECEIVER_EXPORTED);

        timerAddReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                evalJs("window.__onTimerAddMinute && window.__onTimerAddMinute()");
            }
        };
        ContextCompat.registerReceiver(this, timerAddReceiver, new IntentFilter(RingActivity.TIMER_ADD_MIN), ContextCompat.RECEIVER_NOT_EXPORTED);

        timerStopReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                evalJs("window.__onTimerStop && window.__onTimerStop()");
            }
        };
        ContextCompat.registerReceiver(this, timerStopReceiver, new IntentFilter(RingActivity.TIMER_STOP), ContextCompat.RECEIVER_NOT_EXPORTED);

        alarmChangedReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                evalJs("window.__onAlarmChanged && window.__onAlarmChanged()");
            }
        };
        ContextCompat.registerReceiver(this, alarmChangedReceiver, new IntentFilter(AlarmScheduler.ACTION_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override public void onBackPressed() { handleBack(); } // Android 12L trở xuống

    // ----- Dự đoán cử chỉ quay lại (Android 14+): chuyển tiến độ vuốt sang web để lớp trên cùng co lại theo tay -----
    private android.window.OnBackInvokedCallback backCallback;
    private boolean backOn;

    private void confirmViaActivity(android.app.KeyguardManager km, String fn, String ttl) {
        try {
            Intent i = km.createConfirmDeviceCredentialIntent(ttl, null);
            if (i == null) { credResult(fn, false); return; }
            credCallback = fn;
            startActivityForResult(i, REQ_CONFIRM_CRED);
        } catch (Throwable t) { credResult(fn, false); }
    }
    /** Xác thực thành công -> tắt "Yêu cầu xác thực từ màn hình khoá" ngay ở tầng native; web chỉ đọc lại trạng thái. */
    private void disableRequireAuthNative() {
        try {
            org.json.JSONObject st = AlarmScheduler.getSettings(this);
            st.put("requireAuthLock", false);
            AlarmScheduler.saveSettings(this, st.toString());
        } catch (Throwable ignored) {}
    }
    private void credResult(String fn, boolean ok) { if (ok) disableRequireAuthNative(); js("window." + fn + "&&window." + fn + "(" + ok + ")"); }
    private void showLastCrashIfAny() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences(ClockApp.CRASH_PREFS, MODE_PRIVATE);
            final String c = sp.getString("last", null);
            if (c == null) return;
            sp.edit().remove("last").apply();
            web.post(() -> {
                try {
                    android.app.AlertDialog.Builder bd = new android.app.AlertDialog.Builder(this)
                            .setTitle("Lần trước app bị sập")
                            .setMessage(c.length() > 1800 ? c.substring(0, 1800) : c)
                            .setPositiveButton("Sao chép", (d, w) -> {
                                try {
                                    android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("crash", c));
                                } catch (Throwable ignored) {}
                            })
                            .setNegativeButton("Đóng", null);
                    bd.show();
                } catch (Throwable ignored) {}
            });
        } catch (Throwable ignored) {}
    }
    private void js(String code) { if (web != null) web.evaluateJavascript(code, null); }

    private android.window.OnBackInvokedCallback makeBackCallback() {
        if (Build.VERSION.SDK_INT >= 34) {
            return new android.window.OnBackAnimationCallback() {
                @Override public void onBackStarted(android.window.BackEvent e) {
                    js("window.__backStart&&window.__backStart(" + e.getSwipeEdge() + ")");
                }
                @Override public void onBackProgressed(android.window.BackEvent e) {
                    js("window.__backProg&&window.__backProg(" + e.getProgress() + "," + e.getSwipeEdge() + ")");
                }
                @Override public void onBackCancelled() { js("window.__backCancel&&window.__backCancel()"); }
                @Override public void onBackInvoked() { commitBack(); }
            };
        }
        return this::handleBack;
    }

    private void commitBack() {
        if (web == null) { finish(); return; }
        web.evaluateJavascript("window.__backCommit ? window.__backCommit() : false", value -> {
            if (!"true".equals(value)) finish();
        });
    }

    private void applyBackEnabled(boolean on) {
        if (Build.VERSION.SDK_INT < 33 || backCallback == null || on == backOn) return;
        backOn = on;
        android.window.OnBackInvokedDispatcher d = getOnBackInvokedDispatcher();
        if (on) d.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
        else d.unregisterOnBackInvokedCallback(backCallback);
    }

    private void handleBack() {
        if (web == null) { finish(); return; }
        web.evaluateJavascript("window.__handleBack ? window.__handleBack() : false", value -> {
            if (!"true".equals(value)) finish();
        });
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        captureOpenTabIntent(intent);
        flushPendingTab();
    }

    /** PendingIntent mở app vào đúng tab (alarm | world | timer | stopwatch). reqCode phải khác nhau theo từng tab/thông báo. */
    static PendingIntent openTab(Context c, int reqCode, String tab) {
        Intent i = new Intent(c, MainActivity.class)
                .putExtra("open_tab", tab)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, reqCode, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void captureOpenTabIntent(Intent intent) {
        if (intent == null) return;
        String tab = intent.getStringExtra("open_tab");
        if (tab == null || tab.isEmpty()) {
            String act = intent.getAction();
            if ("android.intent.action.SHOW_TIMERS".equals(act)) tab = "timer";
            else if ("android.intent.action.SHOW_ALARMS".equals(act)) tab = "alarm";
        }
        if (tab != null && tab.matches("alarm|world|timer|stopwatch")) {
            pendingTab = tab;
        }
    }

    private void flushPendingTab() {
        if (!pageReady || pendingTab == null) return;
        String tab = pendingTab;
        pendingTab = null;
        evalJs("window.__openTab && window.__openTab('" + tab + "')");
    }

    @Override protected void onResume() {
        super.onResume();
        applySystemBarsColor();
        pushDynamicColorsToWeb();
        pushAlarmVolumeToWeb();
        evalJs("window.__onAppResume && window.__onAppResume()");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) {
            evalJs("window.__onAppResume && window.__onAppResume()");
        }
    }

    @Override protected void onDestroy() {
        stopPreviewPlayer();
        if (volumeReceiver != null) {
            try { unregisterReceiver(volumeReceiver); } catch (Exception ignored) {}
        }
        if (timerAddReceiver != null) {
            try { unregisterReceiver(timerAddReceiver); } catch (Exception ignored) {}
        }
        if (timerStopReceiver != null) {
            try { unregisterReceiver(timerStopReceiver); } catch (Exception ignored) {}
        }
        if (alarmChangedReceiver != null) {
            try { unregisterReceiver(alarmChangedReceiver); } catch (Exception ignored) {}
        }
        if (instance == this) instance = null;
        if (web != null) web.destroy();
        super.onDestroy();
    }

    static void notifyWebLiveSync() {
        MainActivity act = instance;
        if (act != null) {
            act.evalJs("window.__onNativeLiveSync && window.__onNativeLiveSync()");
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CONFIRM_CRED) {
            final String cb = credCallback; credCallback = null;
            // Ghi trạng thái ở native trước, không phụ thuộc vào việc trang web còn sống hay đã được tạo lại
            if (resultCode == RESULT_OK) disableRequireAuthNative();
            try { if (cb != null) js("window." + cb + "&&window." + cb + "(" + (resultCode == RESULT_OK) + ")"); } catch (Throwable ignored) {}
            return;
        }
        if (requestCode == REQ_PICK_AUDIO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            final Uri uri = data.getData();
            new Thread(() -> savePickedAudio(uri)).start();
        }
    }

    private void savePickedAudio(Uri uri) {
        try {
            String name = "Âm thanh tuỳ chỉnh";
            try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst() && c.getString(0) != null) {
                    name = c.getString(0).replaceFirst("\\.[^.]+$", "");
                }
            } catch (Exception ignored) {}
            String id = "custom_" + System.currentTimeMillis();
            File dir = new File(createDeviceProtectedStorageContext().getFilesDir(), "sounds");
            if (!dir.exists()) dir.mkdirs();
            File dest = new File(dir, id);
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(dest)) {
                if (in == null) return;
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            JSONObject item = new JSONObject();
            item.put("id", id);
            item.put("name", name);
            item.put("path", dest.getAbsolutePath());
            JSONArray list = AlarmScheduler.getCustomSounds(this);
            JSONArray next = new JSONArray();
            next.put(item);
            for (int i = 0; i < list.length(); i++) next.put(list.optJSONObject(i));
            AlarmScheduler.saveCustomSounds(this, next);
            evalJs("window.__onAndroidAudioPicked && window.__onAndroidAudioPicked(" + item.toString() + ")");
        } catch (Exception e) {
            evalJs("window.__onAndroidAudioError && window.__onAndroidAudioError()");
        }
    }

    private void stopPreviewPlayer() {
        if (previewPlayer != null) {
            try { previewPlayer.stop(); } catch (Exception ignored) {}
            try { previewPlayer.release(); } catch (Exception ignored) {}
            previewPlayer = null;
        }
    }

    private int getSystemColorInt(String name, int fallback) {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                int id = getResources().getIdentifier(name, "color", "android");
                if (id != 0) return getColor(id);
            } catch (Exception ignored) {}
        }
        return fallback;
    }

    private String toHex(int color) {
        return String.format("#%06X", (0xFFFFFF & color));
    }

    private boolean resolveSystemIsDark() {
        int mask = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return mask == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    private boolean resolveIsDark() {
        String mode = AlarmScheduler.getSettings(this).optString("theme", "system");
        if ("light".equals(mode)) return false;
        if ("dark".equals(mode)) return true;
        return resolveSystemIsDark();
    }

    private void applySystemBarsColor() {
        applySystemBarsColor(resolveIsDark());
    }

    private void applySystemBarsColor(boolean isDark) {
        int bg = isDark
                ? getSystemColorInt("system_neutral1_900", 0xFF121216)
                : getSystemColorInt("system_neutral1_10", 0xFFFBF8FD);
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                getWindow().setDecorFitsSystemWindows(false);
            }
            getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
            getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);
            if (Build.VERSION.SDK_INT >= 29) {
                getWindow().setNavigationBarContrastEnforced(false);
            }
            android.view.View decor = getWindow().getDecorView();
            decor.setBackgroundColor(bg);
            if (Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController ctrl = decor.getWindowInsetsController();
                if (ctrl != null) {
                    int lightMask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    ctrl.setSystemBarsAppearance(isDark ? 0 : lightMask, lightMask);
                }
            } else if (Build.VERSION.SDK_INT >= 23) {
                int flags = decor.getSystemUiVisibility();
                if (isDark) flags &= ~android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                else flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) {
                    if (isDark) flags &= ~android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                    else flags |= android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                decor.setSystemUiVisibility(flags);
            }
            if (web != null) {
                web.setBackgroundColor(bg);
                if (web.getParent() instanceof android.view.View) {
                    ((android.view.View) web.getParent()).setBackgroundColor(bg);
                }
            }
        } catch (Exception ignored) {}
    }

    private void pushSafeAreaToWeb() {
        if (!pageReady) return;
        float btm = imeVisible ? 0f : safeBottomDp;
        String js = String.format(java.util.Locale.US,
                "document.documentElement.style.setProperty('--safe-top','%.1fpx');"
                + "document.documentElement.style.setProperty('--safe-bottom','%.1fpx');"
                + "document.documentElement.style.setProperty('--safe-left','%.1fpx');"
                + "document.documentElement.style.setProperty('--safe-right','%.1fpx');",
                safeTopDp, btm, safeLeftDp, safeRightDp);
        evalJs(js);
    }

    private JSONObject buildDynamicColors() {
        return buildDynamicColors(resolveIsDark());
    }

    private JSONObject buildDynamicColors(boolean isDark) {
        JSONObject o = new JSONObject();
        if (Build.VERSION.SDK_INT < 31) return o;
        try {
            if (isDark) {
                o.put("primary", toHex(getSystemColorInt("system_accent1_200", 0xFFC4CFFF)));
                o.put("onPrimary", toHex(getSystemColorInt("system_accent1_800", 0xFF1F2F60)));
                o.put("primaryContainer", toHex(getSystemColorInt("system_accent1_700", 0xFF3F4C6E)));
                o.put("onPrimaryContainer", toHex(getSystemColorInt("system_accent1_100", 0xFFE5E8FF)));
                o.put("fab", toHex(getSystemColorInt("system_accent3_200", 0xFFE8D0FF)));
                o.put("onFab", toHex(getSystemColorInt("system_accent3_800", 0xFF3B1E5E)));
                o.put("secondaryContainer", toHex(getSystemColorInt("system_accent2_700", 0xFF2B2E38)));
                o.put("onSecondaryContainer", toHex(getSystemColorInt("system_accent2_100", 0xFFE4E2EC)));
                o.put("surface", toHex(getSystemColorInt("system_neutral1_900", 0xFF121216)));
                o.put("surfaceCard", toHex(getSystemColorInt("system_neutral2_900", 0xFF1A1B20)));
                o.put("surfaceHigh", toHex(getSystemColorInt("system_neutral2_800", 0xFF23242B)));
                o.put("nav", toHex(getSystemColorInt("system_neutral2_900", 0xFF191A20)));
                o.put("onSurface", toHex(getSystemColorInt("system_neutral1_100", 0xFFECEBF0)));
                o.put("onSurfaceVariant", toHex(getSystemColorInt("system_neutral2_200", 0xFFB8B7C2)));
                o.put("outline", toHex(getSystemColorInt("system_neutral2_400", 0xFF7D7C88)));
                o.put("accentGlow", toHex(getSystemColorInt("system_accent1_900", 0xFF1F2438)));
            } else {
                o.put("primary", toHex(getSystemColorInt("system_accent1_600", 0xFF3F51B5)));
                o.put("onPrimary", toHex(getSystemColorInt("system_neutral1_0", 0xFFFFFFFF)));
                o.put("primaryContainer", toHex(getSystemColorInt("system_accent1_100", 0xFFE0E4FF)));
                o.put("onPrimaryContainer", toHex(getSystemColorInt("system_accent1_900", 0xFF141E4A)));
                o.put("fab", toHex(getSystemColorInt("system_accent3_100", 0xFFEDD6FF)));
                o.put("onFab", toHex(getSystemColorInt("system_accent3_900", 0xFF2D1050)));
                o.put("secondaryContainer", toHex(getSystemColorInt("system_accent2_100", 0xFFE7E6F0)));
                o.put("onSecondaryContainer", toHex(getSystemColorInt("system_accent2_900", 0xFF1C1B22)));
                o.put("surface", toHex(getSystemColorInt("system_neutral1_10", 0xFFFBF8FD)));
                o.put("surfaceCard", toHex(getSystemColorInt("system_neutral1_0", 0xFFFFFFFF)));
                o.put("surfaceHigh", toHex(getSystemColorInt("system_neutral2_100", 0xFFEFEDF4)));
                o.put("nav", toHex(getSystemColorInt("system_neutral2_50", 0xFFF4F2F8)));
                o.put("onSurface", toHex(getSystemColorInt("system_neutral1_900", 0xFF1A1B20)));
                o.put("onSurfaceVariant", toHex(getSystemColorInt("system_neutral2_700", 0xFF4B4A55)));
                o.put("outline", toHex(getSystemColorInt("system_neutral2_500", 0xFF797785)));
                o.put("accentGlow", toHex(getSystemColorInt("system_accent1_50", 0xFFE8ECFF)));
            }
        } catch (Exception ignored) {}
        return o;
    }

    private void pushDynamicColorsToWeb() {
        JSONObject colors = buildDynamicColors();
        if (colors.length() > 0) {
            evalJs("window.__applyDynamicColors && window.__applyDynamicColors(" + colors.toString() + ")");
        }
    }

    private void pushAlarmVolumeToWeb() {
        if (audioManager == null) return;
        int cur = audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
        int max = Math.max(1, audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM));
        evalJs("window.__onAndroidAlarmVolume && window.__onAndroidAlarmVolume(" + cur + "," + max + ")");
    }

    private void evalJs(String js) {
        if (web == null) return;
        runOnUiThread(() -> {
            try { web.evaluateJavascript(js, null); } catch (Exception ignored) {}
        });
    }

    class Bridge {
        @JavascriptInterface public String list() { return AlarmScheduler.all(MainActivity.this).toString(); }
        @JavascriptInterface public boolean save(String json) {
            try { AlarmScheduler.save(MainActivity.this, json); return true; } catch (Exception e) { return false; }
        }
        @JavascriptInterface public void remove(int id) { AlarmScheduler.delete(MainActivity.this, id); }
        @JavascriptInterface public void skipAlarm(int id) { AlarmScheduler.skipNext(MainActivity.this, id); }

        @JavascriptInterface public String getSettings() { return AlarmScheduler.getSettings(MainActivity.this).toString(); }
        @JavascriptInterface public boolean saveSettings(String json) {
            try { AlarmScheduler.saveSettings(MainActivity.this, json); return true; } catch (Exception e) { return false; }
        }

        // Màu hệ thống Material You (Light/Dark Dynamic Colors, Android 12+)
        @JavascriptInterface public String getDynamicColors() {
            return buildDynamicColors().toString();
        }
        @JavascriptInterface public String getDynamicColorsForTheme(boolean isDark) {
            return buildDynamicColors(isDark).toString();
        }
        @JavascriptInterface public void setTheme(String mode) {
            boolean isDark = "light".equals(mode) ? false : ("dark".equals(mode) ? true : resolveSystemIsDark());
            runOnUiThread(() -> applySystemBarsColor(isDark));
        }
        @JavascriptInterface public String getSystemLanguage() {
            return ClockI18n.getSystemLanguage();
        }
        @JavascriptInterface public void setLanguage(String lang) {
            String norm = (lang == null || lang.trim().isEmpty()) ? "system" : lang.trim().toLowerCase(java.util.Locale.ROOT);
            try {
                JSONObject st = AlarmScheduler.getSettings(MainActivity.this);
                st.put("language", norm);
                AlarmScheduler.saveSettings(MainActivity.this, st.toString());
            } catch (Exception ignored) {}
            if (Build.VERSION.SDK_INT >= 33) {
                try {
                    android.app.LocaleManager lm = getSystemService(android.app.LocaleManager.class);
                    if (lm != null) {
                        android.os.LocaleList list = "system".equals(norm)
                                ? android.os.LocaleList.getEmptyLocaleList()
                                : android.os.LocaleList.forLanguageTags(norm);
                        lm.setApplicationLocales(list);
                    }
                } catch (Exception ignored) {}
            }
            ClockI18n.refreshAllNotifications(MainActivity.this);
            WidgetUpdater.updateAll(MainActivity.this);
        }

        // Chọn, lưu (device-protected storage cho Direct Boot), phát thử & xoá âm thanh tuỳ chỉnh
        @JavascriptInterface public void pickCustomAudio() {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("audio/*");
                    startActivityForResult(i, REQ_PICK_AUDIO);
                } catch (Exception e) {
                    evalJs("window.__onAndroidAudioError && window.__onAndroidAudioError()");
                }
            });
        }
        /** Thư viện Media Player đã chia sẻ (JSON) hoặc "" nếu chưa cài / chưa mở / lỗi. */
        /** Web báo còn lớp để đóng bằng Back hay không; quyết định có đăng ký callback dự đoán cử chỉ quay lại. */
        /** Cần xác thực (vân tay/PIN/hình của máy) trước khi tắt "Yêu cầu xác thực từ màn hình khoá". Máy không có khoá bảo mật thì cho qua. */
        @JavascriptInterface public void confirmDeviceCredential(String cb, String title) {
            final String fn = (cb != null && cb.matches("[A-Za-z_$][A-Za-z0-9_$]*")) ? cb : null;
            final String ttl = (title == null || title.isEmpty()) ? "Clock" : title;
            runOnUiThread(() -> {
                if (fn == null) return;
                try {
                    android.app.KeyguardManager km = (android.app.KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
                    if (km == null || !km.isDeviceSecure()) { credResult(fn, true); return; }
                    if (Build.VERSION.SDK_INT >= 30) {
                        try {
                            android.hardware.biometrics.BiometricPrompt bp = new android.hardware.biometrics.BiometricPrompt.Builder(MainActivity.this)
                                    .setTitle(ttl)
                                    .setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
                                            | android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                                    .build();
                            bp.authenticate(new android.os.CancellationSignal(), getMainExecutor(),
                                    new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                                        @Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult r) { credResult(fn, true); }
                                        @Override public void onAuthenticationError(int code, CharSequence msg) {
                                            // 5/10/13: người dùng tự huỷ. Lỗi khác (không có phần cứng, hệ thống từ chối...) thì thử màn hình xác thực khoá máy
                                            if (code == 5 || code == 10 || code == 13) credResult(fn, false);
                                            else confirmViaActivity(km, fn, ttl);
                                        }
                                    });
                            return;
                        } catch (Throwable t) { /* rơi xuống cách dùng màn hình xác thực khoá máy */ }
                    }
                    confirmViaActivity(km, fn, ttl);
                } catch (Throwable t) { credResult(fn, false); }
            });
        }
        @JavascriptInterface public void setBackEnabled(boolean on) {
            runOnUiThread(() -> applyBackEnabled(on));
        }
        @JavascriptInterface public boolean mpInstalled() {
            try { getPackageManager().getPackageInfo(MediaLink.PKG_STD, 0); return true; } catch (Exception e) { return false; }
        }
        @JavascriptInterface public boolean mpMd1Installed() {
            try { getPackageManager().getPackageInfo(MediaLink.PKG_MD1, 0); } catch (Exception e) { return false; }
            // Đồng bộ 2 chiều đang bật + đã có bản thường -> ẩn tab MD1 (dữ liệu đã giống nhau)
            if (mpInstalled() && MediaLink.peerSyncOn(MainActivity.this)) return false;
            return true;
        }
        @JavascriptInterface public String mpLibrary() {
            String j = MediaLink.library(MainActivity.this);
            return j == null ? "" : j;
        }
        @JavascriptInterface public String mpLibraryFor(String ed) {
            String j = MediaLink.library(MainActivity.this, ed);
            return j == null ? "" : j;
        }
        @JavascriptInterface public void setMpShuffle(String id, boolean on) {
            if (id == null || !id.matches("mp_[a-z0-9_]+")) return;
            AlarmScheduler.setMpShuffle(MainActivity.this, id, on);
        }
        @JavascriptInterface public void saveMpSource(String id, String json) {
            if (id == null || !id.matches("mp_[a-z0-9_]+") || json == null) return;
            AlarmScheduler.putMpSource(MainActivity.this, id, json);
        }
        @JavascriptInterface public String getMpSourceName(String id) {
            if (id == null || !id.matches("mp_[a-z0-9_]+")) return "";
            JSONObject o = AlarmScheduler.getMpSource(MainActivity.this, id);
            return o == null ? "" : o.optString("n", "").trim();
        }
        @JavascriptInterface public String listCustomAudios() {
            JSONArray list = AlarmScheduler.getCustomSounds(MainActivity.this);
            JSONArray out = new JSONArray();
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.optJSONObject(i);
                if (o == null) continue;
                try {
                    JSONObject c = new JSONObject(o.toString());
                    SoundMeta.Meta m = SoundMeta.read(MainActivity.this, o.optString("id"));
                    if (!m.title.isEmpty()) c.put("t", m.title);
                    if (!m.artist.isEmpty()) c.put("a", m.artist);
                    c.put("cv", m.hasCover);
                    out.put(c);
                } catch (Exception e) { out.put(o); }
            }
            return out.toString();
        }
        /** Metadata của âm thanh mặc định hệ thống: {t: tên bài, a: tác giả, cv: có ảnh bìa}. */
        @JavascriptInterface public String getDefaultSoundMeta() {
            try {
                SoundMeta.Meta m = SoundMeta.read(MainActivity.this, "default");
                JSONObject o = new JSONObject();
                o.put("t", m.title);
                o.put("a", m.artist);
                o.put("cv", m.hasCover);
                return o.toString();
            } catch (Exception e) { return "{}"; }
        }
        @JavascriptInterface public void deleteCustomAudio(String id) {
            if (id == null || id.isEmpty()) return;
            JSONArray list = AlarmScheduler.getCustomSounds(MainActivity.this);
            JSONArray next = new JSONArray();
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.optJSONObject(i);
                if (o == null) continue;
                if (id.equals(o.optString("id"))) {
                    String path = o.optString("path", null);
                    if (path != null) {
                        try { new File(path).delete(); } catch (Exception ignored) {}
                    }
                } else {
                    next.put(o);
                }
            }
            AlarmScheduler.saveCustomSounds(MainActivity.this, next);
        }
        @JavascriptInterface public boolean hasStockSounds() { return true; }
        @JavascriptInterface public String getDefaultSoundTitle(String kind) {
            try {
                int type = "timer".equals(kind) ? android.media.RingtoneManager.TYPE_ALARM : android.media.RingtoneManager.TYPE_ALARM;
                Uri uri = android.media.RingtoneManager.getActualDefaultRingtoneUri(MainActivity.this, type);
                if (uri == null) uri = android.media.RingtoneManager.getDefaultUri(type);
                if (uri == null) return "";
                android.media.Ringtone rt = android.media.RingtoneManager.getRingtone(MainActivity.this, uri);
                if (rt == null) return "";
                String title = rt.getTitle(MainActivity.this);
                return title == null ? "" : title.trim();
            } catch (Exception e) {
                return "";
            }
        }
        @JavascriptInterface public void previewCustomAudio(String id) {
            runOnUiThread(() -> {
                stopPreviewPlayer();
                boolean isDefault = "default".equals(id);
                boolean stock = StockSounds.isStock(id);
                if (id != null && id.startsWith("mp_")) {
                    String ed = MediaLink.editionOf(MainActivity.this, id);
                    java.util.List<String> q = MediaLink.resolve(MainActivity.this, id);
                    for (String mp : q) {
                        android.os.ParcelFileDescriptor pfd = MediaLink.open(MainActivity.this, mp, ed);
                        if (pfd == null) continue;
                        MediaPlayer p = new MediaPlayer();
                        try {
                            p.setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ALARM)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                            p.setDataSource(pfd.getFileDescriptor());
                            p.prepare();
                            p.start();
                            previewPlayer = p;
                            return;
                        } catch (Exception e) {
                            p.release();
                        } finally {
                            try { pfd.close(); } catch (Exception ignored) {}
                        }
                    }
                    return;
                }
                String path = (isDefault || stock) ? null : AlarmScheduler.getCustomSoundPath(MainActivity.this, id);
                if (!isDefault && !stock && (path == null || !new File(path).exists())) return;
                MediaPlayer p = new MediaPlayer();
                try {
                    p.setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                    if (isDefault) {
                        Uri uri = android.media.RingtoneManager.getActualDefaultRingtoneUri(MainActivity.this, android.media.RingtoneManager.TYPE_ALARM);
                        if (uri == null) uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM);
                        if (uri == null) uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION);
                        if (uri == null) { p.release(); return; }
                        p.setDataSource(MainActivity.this, uri);
                    } else if (stock) {
                        StockSounds.setSource(MainActivity.this, p, id);
                    } else {
                        p.setDataSource(path);
                    }
                    p.prepare();
                    p.start();
                    previewPlayer = p;
                } catch (Exception e) {
                    p.release();
                }
            });
        }
        @JavascriptInterface public void stopAudioPreview() {
            runOnUiThread(MainActivity.this::stopPreviewPlayer);
        }

        // Đồng bộ 2 chiều trạng thái Hẹn giờ & Bấm giờ với native SharedPreferences
        @JavascriptInterface public String getTimersState() {
            return LiveStateStore.getTimersJson(MainActivity.this);
        }
        @JavascriptInterface public void saveTimersState(String json) {
            LiveStateStore.saveTimersJson(MainActivity.this, json);
        }
        @JavascriptInterface public String getTimerDiag() { return LiveStateStore.diagTimerJson(MainActivity.this); }
        @JavascriptInterface public String getStopwatchState() {
            return LiveStateStore.getStopwatchJson(MainActivity.this);
        }
        @JavascriptInterface public void saveStopwatchState(String json) {
            LiveStateStore.saveStopwatchJson(MainActivity.this, json);
        }

        // Live Updates (Cảnh báo trực tiếp) — delegate sang LiveStateStore để tương thích bản web cũ
        @JavascriptInterface public void updateStopwatchNotification(boolean running, long baseEpochMs, long elapsedMs) {
            LiveStateStore.updateStopwatchNotification(MainActivity.this, running, baseEpochMs, elapsedMs);
        }

        @JavascriptInterface public void cancelStopwatchNotification() {
            LiveStateStore.cancelStopwatchNotification(MainActivity.this);
        }

        // Live Updates (Cảnh báo trực tiếp) cho nhiều bộ hẹn giờ cùng lúc
        @JavascriptInterface public void syncTimerNotifications(String jsonArray) {
            try {
                LiveStateStore.syncTimerNotifications(MainActivity.this, new JSONArray(jsonArray == null ? "[]" : jsonArray));
            } catch (Exception ignored) {}
        }

        // Live Updates (Cảnh báo trực tiếp) cho Hẹn giờ (fallback 1 thông báo cho web bản cũ)
        @JavascriptInterface public void updateTimerNotification(boolean running, long endEpochMs, String label, long remainingMs) {
            LiveStateStore.ensureLiveChannel(MainActivity.this);
            LiveStateStore.postTimerNotif(MainActivity.this, LiveStateStore.NOTIF_ID_TIMER, 0, running, endEpochMs, label, remainingMs);
        }

        @JavascriptInterface public void cancelTimerNotification() {
            LiveStateStore.cancelAllTimerNotifications(MainActivity.this);
        }

        // Cảnh báo hết hẹn giờ toàn màn hình riêng (timer.html) + chuông nền RingService
        @JavascriptInterface public void triggerTimerAlert(String label, long endAt) {
            String safeLabel = (label == null || label.isEmpty()) ? "Hết giờ hẹn!" : label;
            Intent svc = new Intent(MainActivity.this, RingService.class)
                    .putExtra("mode", "timer")
                    .putExtra("label", safeLabel)
                    .putExtra("endAt", endAt);
            try { ContextCompat.startForegroundService(MainActivity.this, svc); } catch (Exception ignored) {}
            Intent act = new Intent(MainActivity.this, RingActivity.class)
                    .putExtra("mode", "timer")
                    .putExtra("label", safeLabel)
                    .putExtra("endAt", endAt)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(act); } catch (Exception ignored) {}
        }
        @JavascriptInterface public void stopTimerAlert() {
            if (!RingService.isRingingTimer) return;
            try {
                startService(new Intent(MainActivity.this, RingService.class)
                        .setAction(RingService.STOP)
                        .putExtra("mode", "timer")
                        .putExtra("onlyTimer", true));
            } catch (Exception ignored) {}
        }

        // Đồng bộ 2 chiều âm lượng báo thức (AudioManager.STREAM_ALARM)
        @JavascriptInterface public int getAlarmVolume() {
            return audioManager == null ? 80 : audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
        }
        @JavascriptInterface public int getAlarmMaxVolume() {
            return audioManager == null ? 100 : Math.max(1, audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM));
        }
        @JavascriptInterface public int getAlarmMinVolume() {
            if (audioManager == null) return 0;
            try { return Build.VERSION.SDK_INT >= 28 ? audioManager.getStreamMinVolume(AudioManager.STREAM_ALARM) : 0; } catch (Exception e) { return 0; }
        }
        @JavascriptInterface public void setAlarmVolume(int value) {
            if (audioManager == null) return;
            int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM);
            int min = getAlarmMinVolume();
            int clamped = Math.max(min, Math.min(max, value));
            try { audioManager.setStreamVolume(AudioManager.STREAM_ALARM, clamped, 0); } catch (Exception ignored) {}
            // Máy có thể tự nâng lên mức tối thiểu của nó: đọc lại giá trị thật rồi đồng bộ lên giao diện
            runOnUiThread(() -> pushAlarmVolumeToWeb());
        }

        // Haptic feedback
        @JavascriptInterface public void haptic(String kind) {
            runOnUiThread(() -> {
                try {
                    android.os.Vibrator vib = (android.os.Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                    if (vib != null && vib.hasVibrator()) {
                        int eff;
                        if ("long".equals(kind)) eff = android.os.VibrationEffect.EFFECT_HEAVY_CLICK;
                        else if ("toggle_on".equals(kind) || "toggle_off".equals(kind)) eff = android.os.VibrationEffect.EFFECT_CLICK;
                        else eff = android.os.VibrationEffect.EFFECT_TICK;
                        vib.vibrate(android.os.VibrationEffect.createPredefined(eff));
                        return;
                    }
                } catch (Exception ignored) {}
                try {
                    if (web != null) web.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
                } catch (Exception ignored) {}
            });
        }

        // Quyền thông báo toàn màn hình (Android 14+)
        @JavascriptInterface public boolean isIgnoringBatteryOptimizations() {
            try { return getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()); } catch (Throwable t) { return false; }
        }
        @JavascriptInterface public void requestIgnoreBatteryOptimizations() {
            runOnUiThread(() -> {
                try {
                    if (isIgnoringBatteryOptimizations()) {
                        // Đang bật: mở trang cài đặt để người dùng tắt lại nếu muốn
                        startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                    } else {
                        startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
                    }
                    return;
                } catch (Throwable ignored) {}
                try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); } catch (Throwable ignored) {}
            });
        }
        @JavascriptInterface public boolean hasNotificationPermission() {
            try {
                if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    return false;
                }
                return notificationManager == null || notificationManager.areNotificationsEnabled();
            } catch (Exception e) {
                return true;
            }
        }
        @JavascriptInterface public void openNotificationSettings() {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    startActivity(i);
                } catch (Exception e) {
                    openAppDetailsSettings();
                }
            });
        }
        @JavascriptInterface public boolean hasFullScreenIntentPermission() {
            if (Build.VERSION.SDK_INT >= 34) {
                return notificationManager == null || notificationManager.canUseFullScreenIntent();
            }
            return true;
        }
        @JavascriptInterface public void openFullScreenIntentSettings() {
            if (Build.VERSION.SDK_INT >= 34) {
                try {
                    Intent i = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Exception e) {
                    openAppDetailsSettings();
                }
            }
        }

        // Mở cài đặt ngày giờ hệ thống
        @JavascriptInterface public void openDateTimeSettings() {
            try { startActivity(new Intent(Settings.ACTION_DATE_SETTINGS)); } catch (Exception ignored) {}
        }
        // Hệ thống đang dùng chế độ 24 giờ hay 12 giờ
        @JavascriptInterface public boolean is24Hour() {
            try { return android.text.format.DateFormat.is24HourFormat(MainActivity.this); } catch (Exception e) { return true; }
        }
        // Múi giờ hiện tại của hệ thống Android (IANA ID)
        @JavascriptInterface public String getSystemTimezone() {
            try {
                String id = java.util.TimeZone.getDefault().getID();
                return id == null ? "" : id.trim();
            } catch (Exception e) {
                return "";
            }
        }

        // Thông tin phiên bản app để tự kiểm tra cập nhật GitHub Releases
        @JavascriptInterface public String getAppVersion() {
            try {
                PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                return pi.versionName == null ? "1.0.0" : pi.versionName;
            } catch (Exception e) {
                return "1.0.0";
            }
        }
        @JavascriptInterface public void openExternalUrl(String url) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception ignored) {}
        }
        private void openAppDetailsSettings() {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) {}
        }
    }
}
