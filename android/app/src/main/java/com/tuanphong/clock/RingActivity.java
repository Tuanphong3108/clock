package com.tuanphong.clock;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.view.Gravity;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.*;
import androidx.core.content.ContextCompat;
import org.json.JSONObject;

/** Màn báo thức: WebView load assets/alarm.html. Nút native hiện sẵn, chỉ ẩn khi trang báo đã vẽ xong. */
public class RingActivity extends Activity {
    static final String CLOSE = "com.tuanphong.clock.RING_CLOSE";
    private WebView web;
    private LinearLayout fallback;
    private final BroadcastReceiver closer = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { finish(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ContextCompat.registerReceiver(this, closer, new IntentFilter(CLOSE), ContextCompat.RECEIVER_NOT_EXPORTED);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        try {
            web = new WebView(this);
            web.setBackgroundColor(Color.BLACK);
            web.getSettings().setJavaScriptEnabled(true);
            web.getSettings().setBlockNetworkLoads(true);
            web.addJavascriptInterface(new Bridge(), "Ring");
            JSONObject o = AlarmScheduler.get(this, getIntent().getIntExtra("id", 0));
            String label = o == null ? "" : o.optString("label");
            web.loadUrl("file:///android_asset/alarm.html#" + android.net.Uri.encode(label));
            root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t) { web = null; } // trước khi mở khóa lần đầu, WebView có thể không chạy

        fallback = new LinearLayout(this);
        fallback.setOrientation(LinearLayout.VERTICAL);
        fallback.setGravity(Gravity.CENTER);
        fallback.addView(btn("Tắt", RingService.STOP));
        fallback.addView(btn("Báo lại 10 phút", RingService.SNOOZE));
        root.addView(fallback, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    private Button btn(String text, String action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> send(action));
        return b;
    }
    private void send(String action) {
        startService(new Intent(this, RingService.class).setAction(action));
        finish();
    }
    class Bridge {
        @JavascriptInterface public void ready() { runOnUiThread(() -> fallback.setVisibility(android.view.View.GONE)); }
        @JavascriptInterface public void stop() { runOnUiThread(() -> send(RingService.STOP)); }
        @JavascriptInterface public void snooze() { runOnUiThread(() -> send(RingService.SNOOZE)); }
    }
    @Override protected void onDestroy() {
        unregisterReceiver(closer);
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
