package com.tuanphong.clock;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.*;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import org.json.JSONObject;

/** Màn báo thức & hết hẹn giờ: WebView load assets/alarm.html hoặc assets/timer.html. */
public class RingActivity extends Activity {
    static final String CLOSE = "com.tuanphong.clock.RING_CLOSE";
    static final String TIMER_ADD_MIN = "com.tuanphong.clock.TIMER_ADD_MIN";
    static final String TIMER_STOP = "com.tuanphong.clock.TIMER_STOP";
    private WebView web;
    private LinearLayout fallback;
    private boolean isTimer;
    private final BroadcastReceiver closer = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { if (!keepOpen) finish(); }
    };
    private boolean keepOpen;
    private Bundle pendingNext;
    private int gen;
    private boolean fadeInPending;
    private final BroadcastReceiver nextReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            pendingNext = i.getExtras();
            if (!keepOpen) showNext(); // animation đang chạy thì đợi JS gọi finishNow()
        }
    };
    private final BroadcastReceiver nowPlayingReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { pushNowPlaying(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ContextCompat.registerReceiver(this, closer, new IntentFilter(CLOSE), ContextCompat.RECEIVER_NOT_EXPORTED);
        ContextCompat.registerReceiver(this, nextReceiver, new IntentFilter(RingService.NEXT), ContextCompat.RECEIVER_NOT_EXPORTED);
        ContextCompat.registerReceiver(this, nowPlayingReceiver, new IntentFilter(RingService.NOW_PLAYING), ContextCompat.RECEIVER_NOT_EXPORTED);

        isTimer = "timer".equals(getIntent().getStringExtra("mode"));
        String timerLabel = getIntent().getStringExtra("label");
        long endAt = getIntent().getLongExtra("endAt", System.currentTimeMillis());

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        try {
            web = new WebView(this);
            web.setBackgroundColor(Color.BLACK);
            web.getSettings().setJavaScriptEnabled(true);
            web.getSettings().setCacheMode(WebSettings.LOAD_CACHE_ELSE_NETWORK);
            web.getSettings().setSupportZoom(false);
            web.getSettings().setBuiltInZoomControls(false);
            web.addJavascriptInterface(new Bridge(), "Ring");
            web.setWebViewClient(new WebViewClient() {
                @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                    android.net.Uri u = r.getUrl();
                    if (u != null && "clock-ring.local".equals(u.getHost()) && "/__cover/".equals(u.getPath())) {
                        String sid = u.getQueryParameter("s");
                        if (sid != null && !sid.isEmpty()) {
                            java.io.InputStream in = SoundMeta.openCover(RingActivity.this, sid);
                            if (in != null) {
                                java.util.Map<String, String> headers = new java.util.HashMap<>();
                                headers.put("Cache-Control", "no-store");
                                headers.put("Access-Control-Allow-Origin", "*");
                                return new WebResourceResponse("image/jpeg", null, 200, "OK", headers, in);
                            }
                        }
                        String path = u.getQueryParameter("p");
                        if (path != null && !path.isEmpty()) {
                            ParcelFileDescriptor pfd = MediaLink.openCover(RingActivity.this, path);
                            if (pfd != null) {
                                java.util.Map<String, String> headers = new java.util.HashMap<>();
                                headers.put("Cache-Control", "no-store");
                                headers.put("Access-Control-Allow-Origin", "*");
                                return new WebResourceResponse("image/jpeg", null, 200, "OK", headers,
                                        new ParcelFileDescriptor.AutoCloseInputStream(pfd));
                            }
                        }
                        return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", null,
                                new java.io.ByteArrayInputStream(new byte[0]));
                    }
                    return super.shouldInterceptRequest(v, r);
                }
                @Override public void onPageFinished(WebView v, String url) {
                    pushDynamicColors();
                    pushNowPlaying();
                    if (fadeInPending) {
                        fadeInPending = false;
                        v.postDelayed(() -> v.animate().alpha(1f).setDuration(450).start(), 120);
                    }
                }
            });
            loadScreen(isTimer, timerLabel, endAt, getIntent().getIntExtra("id", 0));
            root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t) { web = null; }

        fallback = new LinearLayout(this);
        fallback.setOrientation(LinearLayout.VERTICAL);
        fallback.setGravity(Gravity.CENTER);
        if (isTimer) {
            fallback.addView(btn(ClockI18n.str(this, "stop"), () -> withAuth(ok -> { if (ok) send(RingService.STOP); })));
            fallback.addView(btn("+1:00", () -> withAuth(ok -> { if (ok) addMinuteAndClose(); })));
        } else {
            fallback.addView(btn(ClockI18n.str(this, "dismiss"), () -> withAuth(ok -> { if (ok) send(RingService.STOP); })));
            fallback.addView(btn(ClockI18n.str(this, "snooze"), () -> withAuth(ok -> { if (ok) send(RingService.SNOOZE); })));
        }
        root.addView(fallback, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        hideSystemBars();
    }

    private void loadScreen(boolean timer, String timerLabel, long endAt, int alarmId) {
        String lang = ClockI18n.resolveLang(this);
        if (timer) {
            String safeLbl = (timerLabel == null || timerLabel.isEmpty()) ? ClockI18n.str(this, "timer_done") : timerLabel;
            web.loadUrl("file:///android_asset/timer.html#label=" + android.net.Uri.encode(safeLbl) + "&endAt=" + endAt + "&lang=" + lang);
        } else {
            JSONObject o = AlarmScheduler.get(this, alarmId);
            String label = o == null ? "" : o.optString("label");
            int snoozeMin = AlarmScheduler.getSettings(this).optInt("snoozeMinutes", (int) AlarmScheduler.DEFAULT_SNOOZE_MIN);
            web.loadUrl("file:///android_asset/alarm.html#label=" + android.net.Uri.encode(label) + "&snooze=" + snoozeMin + "&lang=" + lang);
        }
    }

    /** Chuông trước xong animation: ẩn, nạp màn hình chuông kế tiếp rồi fade-in. */
    private void showNext() {
        Bundle b = pendingNext;
        if (b == null || web == null) { finish(); return; }
        pendingNext = null;
        keepOpen = false;
        gen++;
        isTimer = "timer".equals(b.getString("mode"));
        web.animate().cancel();
        web.setAlpha(0f);
        fadeInPending = true;
        loadScreen(isTimer, b.getString("label"), b.getLong("endAt", System.currentTimeMillis()), b.getInt("id", 0));
    }
    private void finishOrNext() { if (pendingNext != null) showNext(); else finish(); }

    private void hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (ctrl != null) {
            ctrl.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            ctrl.hide(WindowInsetsCompat.Type.systemBars());
        }
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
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

    private void pushDynamicColors() {
        if (web == null || Build.VERSION.SDK_INT < 31) return;
        try {
            JSONObject o = new JSONObject();
            o.put("primary", toHex(getSystemColorInt("system_accent1_200", 0xFFC4CFFF)));
            o.put("onPrimary", toHex(getSystemColorInt("system_accent1_800", 0xFF1F2F60)));
            o.put("primaryContainer", toHex(getSystemColorInt("system_accent1_700", 0xFF3F4C6E)));
            o.put("onPrimaryContainer", toHex(getSystemColorInt("system_accent1_100", 0xFFE5E8FF)));
            o.put("secondaryContainer", toHex(getSystemColorInt("system_accent2_700", 0xFF2B2E38)));
            o.put("onSecondaryContainer", toHex(getSystemColorInt("system_accent2_100", 0xFFE4E2EC)));
            o.put("surface", toHex(getSystemColorInt("system_neutral1_900", 0xFF121216)));
            o.put("surfaceHigh", toHex(getSystemColorInt("system_neutral2_800", 0xFF23242B)));
            o.put("onSurface", toHex(getSystemColorInt("system_neutral1_100", 0xFFECEBF0)));
            o.put("onSurfaceVariant", toHex(getSystemColorInt("system_neutral2_200", 0xFFB8B7C2)));
            o.put("accentGlow", toHex(getSystemColorInt("system_accent1_900", 0xFF1F2438)));
            final String js = "window.__applyDynamicColors && window.__applyDynamicColors(" + o.toString() + ")";
            runOnUiThread(() -> {
                try { web.evaluateJavascript(js, null); } catch (Exception ignored) {}
            });
        } catch (Exception ignored) {}
    }

    private void pushNowPlaying() {
        if (web == null) return;
        JSONObject np = RingService.lastNowPlaying;
        if (np == null) return;
        final String js = "window.__setNowPlaying && window.__setNowPlaying(" + np.toString() + ")";
        runOnUiThread(() -> {
            try { web.evaluateJavascript(js, null); } catch (Exception ignored) {}
        });
    }

    private Button btn(String text, Runnable r) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> r.run());
        return b;
    }
    private boolean authPending;
    /** Bật "Yêu cầu xác thực từ màn hình khoá" + máy đang khoá + có khoá bảo mật -> phải mở khoá mới tắt/báo lại được. */
    private boolean needsAuth() {
        try {
            if (!AlarmScheduler.getSettings(this).optBoolean("requireAuthLock", false)) return false;
            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isKeyguardLocked() && km.isDeviceSecure();
        } catch (Throwable t) { return false; }
    }
    /** Gọi done(true) khi được phép (không cần xác thực hoặc đã mở khoá), done(false) nếu huỷ/lỗi. Chuông vẫn kêu trong lúc chờ. */
    private void withAuth(java.util.function.Consumer<Boolean> done) {
        if (!needsAuth()) { done.accept(true); return; }
        if (authPending) return;
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        authPending = true;
        try {
            km.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                @Override public void onDismissSucceeded() { authPending = false; done.accept(true); }
                @Override public void onDismissCancelled() { authPending = false; done.accept(false); }
                @Override public void onDismissError() { authPending = false; done.accept(false); }
            });
        } catch (Throwable t) { authPending = false; done.accept(false); }
    }
    private void send(String action) { send(action, true); }
    private void send(String action, boolean close) {
        if (isTimer && RingService.STOP.equals(action)) {
            LiveStateStore.stopExpiredTimers(this);
            MainActivity.notifyWebLiveSync();
            sendBroadcast(new Intent(TIMER_STOP).setPackage(getPackageName()));
        }
        boolean more = RingService.ringingCount > 1;
        startService(new Intent(this, RingService.class)
                .setAction(action)
                .putExtra("single", true)
                .putExtra("mode", isTimer ? "timer" : "alarm"));
        if (close && !more) finish();
    }
    private void keepAndSend(String action) {
        keepOpen = true;
        send(action, false);
        final int g = gen;
        web.postDelayed(() -> { if (g == gen) finishOrNext(); }, 7000); // chốt an toàn nếu JS không gọi finishNow()
    }
    private void addMinuteAndClose() { addMinuteImpl(true); }
    private void addMinuteImpl(boolean close) {
        if (!close) keepOpen = true;
        LiveStateStore.addMinuteToExpiredTimer(this);
        MainActivity.notifyWebLiveSync();
        boolean more = RingService.ringingCount > 1;
        startService(new Intent(this, RingService.class)
                .setAction(RingService.STOP)
                .putExtra("single", true)
                .putExtra("mode", "timer"));
        sendBroadcast(new Intent(TIMER_ADD_MIN).setPackage(getPackageName()));
        if (close) { if (!more) finish(); }
        else { final int g = gen; web.postDelayed(() -> { if (g == gen) finishOrNext(); }, 7000); } // chốt an toàn
    }
    class Bridge {
        @JavascriptInterface public boolean is24Hour() {
            try { return android.text.format.DateFormat.is24HourFormat(RingActivity.this); } catch (Exception e) { return true; }
        }
        @JavascriptInterface public boolean needsAuth() { return RingActivity.this.needsAuth(); }
        /** Hiện khung xác thực của hệ thống; xong gọi window.<cb>(true|false) trong trang. */
        @JavascriptInterface public void authenticate(String cb) {
            final String fn = (cb != null && cb.matches("[A-Za-z_$][A-Za-z0-9_$]*")) ? cb : null;
            runOnUiThread(() -> withAuth(ok -> {
                if (fn != null && web != null) web.evaluateJavascript("window." + fn + "&&window." + fn + "(" + ok + ")", null);
            }));
        }
        @JavascriptInterface public void ready() { runOnUiThread(() -> fallback.setVisibility(android.view.View.GONE)); }
        @JavascriptInterface public void stop() { runOnUiThread(() -> send(RingService.STOP)); }
        @JavascriptInterface public void snooze() { runOnUiThread(() -> send(RingService.SNOOZE)); }
        /** Tắt/báo lại nhưng giữ màn hình mở để chạy animation; JS gọi finishNow() khi xong. */
        @JavascriptInterface public void stopKeep() { runOnUiThread(() -> keepAndSend(RingService.STOP)); }
        @JavascriptInterface public void snoozeKeep() { runOnUiThread(() -> keepAndSend(RingService.SNOOZE)); }
        @JavascriptInterface public void finishNow() { runOnUiThread(RingActivity.this::finishOrNext); }
        @JavascriptInterface public void addMinuteKeep() { runOnUiThread(() -> RingActivity.this.addMinuteImpl(false)); }
        @JavascriptInterface public void addMinute() { runOnUiThread(RingActivity.this::addMinuteAndClose); }
    }
    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            org.json.JSONObject st = AlarmScheduler.getSettings(this);
            // Đang yêu cầu xác thực từ màn hình khoá: nút âm lượng chỉ chỉnh âm lượng, không tắt/báo lại
            String action = st.optBoolean("requireAuthLock", false) ? "volume" : st.optString("volumeButtonAction", "volume");
            if ("dismiss".equals(action)) {
                withAuth(ok -> { if (ok) send(RingService.STOP); });
                return true;
            } else if ("snooze".equals(action)) {
                withAuth(ok -> { if (ok) { if (isTimer) addMinuteAndClose(); else send(RingService.SNOOZE); } });
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onDestroy() {
        unregisterReceiver(closer);
        unregisterReceiver(nowPlayingReceiver);
        unregisterReceiver(nextReceiver);
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
