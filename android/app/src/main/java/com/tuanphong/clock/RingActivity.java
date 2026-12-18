package com.tuanphong.clock;

import android.app.Activity;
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
        @Override public void onReceive(Context c, Intent i) { finish(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ContextCompat.registerReceiver(this, closer, new IntentFilter(CLOSE), ContextCompat.RECEIVER_NOT_EXPORTED);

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
            web.addJavascriptInterface(new Bridge(), "Ring");
            web.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView v, String url) {
                    pushDynamicColors();
                }
            });
            if (isTimer) {
                String safeLbl = timerLabel == null ? "Hết giờ hẹn!" : timerLabel;
                web.loadUrl("file:///android_asset/timer.html#label=" + android.net.Uri.encode(safeLbl) + "&endAt=" + endAt);
            } else {
                JSONObject o = AlarmScheduler.get(this, getIntent().getIntExtra("id", 0));
                String label = o == null ? "" : o.optString("label");
                int snoozeMin = AlarmScheduler.getSettings(this).optInt("snoozeMinutes", (int) AlarmScheduler.DEFAULT_SNOOZE_MIN);
                web.loadUrl("file:///android_asset/alarm.html#label=" + android.net.Uri.encode(label) + "&snooze=" + snoozeMin);
            }
            root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t) { web = null; }

        fallback = new LinearLayout(this);
        fallback.setOrientation(LinearLayout.VERTICAL);
        fallback.setGravity(Gravity.CENTER);
        if (isTimer) {
            fallback.addView(btn("Dừng", () -> send(RingService.STOP)));
            fallback.addView(btn("+1:00", this::addMinuteAndClose));
        } else {
            fallback.addView(btn("Tắt", () -> send(RingService.STOP)));
            fallback.addView(btn("Báo lại", () -> send(RingService.SNOOZE)));
        }
        root.addView(fallback, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        hideSystemBars();
    }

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

    private Button btn(String text, Runnable r) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> r.run());
        return b;
    }
    private void send(String action) {
        if (isTimer && RingService.STOP.equals(action)) {
            sendBroadcast(new Intent(TIMER_STOP).setPackage(getPackageName()));
        }
        startService(new Intent(this, RingService.class).setAction(action));
        finish();
    }
    private void addMinuteAndClose() {
        startService(new Intent(this, RingService.class).setAction(RingService.STOP));
        sendBroadcast(new Intent(TIMER_ADD_MIN).setPackage(getPackageName()));
        finish();
    }
    class Bridge {
        @JavascriptInterface public void ready() { runOnUiThread(() -> fallback.setVisibility(android.view.View.GONE)); }
        @JavascriptInterface public void stop() { runOnUiThread(() -> send(RingService.STOP)); }
        @JavascriptInterface public void snooze() { runOnUiThread(() -> send(RingService.SNOOZE)); }
        @JavascriptInterface public void addMinute() { runOnUiThread(RingActivity.this::addMinuteAndClose); }
    }
    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            String action = AlarmScheduler.getSettings(this).optString("volumeButtonAction", "volume");
            if ("dismiss".equals(action)) {
                send(RingService.STOP);
                return true;
            } else if ("snooze".equals(action)) {
                if (isTimer) addMinuteAndClose();
                else send(RingService.SNOOZE);
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onDestroy() {
        unregisterReceiver(closer);
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
