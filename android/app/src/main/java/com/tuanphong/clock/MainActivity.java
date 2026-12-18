package com.tuanphong.clock;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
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
import java.lang.reflect.Method;

public class MainActivity extends Activity {
    static final String APP_URL = "https://tuanphong3108.github.io/clock/";
    static final String LOCAL_URL = "https://appassets.androidplatform.net/assets/web/index.html";
    private static final int REQ_NOTIF = 1;
    private static final int REQ_PICK_AUDIO = 3;
    private static final String LIVE_CHANNEL_ID = "live_timers_v2";
    private static final int NOTIF_ID_STOPWATCH = 100;
    private static final int NOTIF_ID_TIMER = 101;
    private static final int NOTIF_ID_TIMER_BASE = 2000;
    static final String ACTION_LIVE = "com.tuanphong.clock.LIVE_ACTION";
    private static volatile MainActivity instance;
    private final java.util.Set<Integer> activeTimerNotifIds = new java.util.HashSet<>();
    private BroadcastReceiver liveActionReceiver;

    private WebView web;
    private AudioManager audioManager;
    private NotificationManager notificationManager;
    private BroadcastReceiver volumeReceiver;
    private BroadcastReceiver timerAddReceiver;
    private BroadcastReceiver timerStopReceiver;
    private BroadcastReceiver alarmChangedReceiver;
    private MediaPlayer previewPlayer;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        instance = this;
        audioManager = getSystemService(AudioManager.class);
        notificationManager = getSystemService(NotificationManager.class);
        ensureLiveChannel();

        web = new WebView(this);
        web.setBackgroundColor(getSystemColorInt("system_neutral1_900", 0xFF121216));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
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
            @Override public void onPageFinished(WebView v, String url) {
                pushDynamicColorsToWeb();
                pushAlarmVolumeToWeb();
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadUrl(LOCAL_URL);
            }
            @Override public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse e) {
                if (r.isForMainFrame()) v.loadUrl(LOCAL_URL);
            }
        });
        applySystemBarsColor();
        web.setFitsSystemWindows(true);
        setContentView(web);
        web.loadUrl(APP_URL);
        AlarmScheduler.rescheduleAll(this);
        // targetSdk 36+: predictive back bật mặc định, hệ thống không còn gọi onBackPressed()
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }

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

        liveActionReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                dispatchLiveAction(
                        intent.getStringExtra("target"),
                        intent.getStringExtra("op"),
                        intent.getIntExtra("timerId", 0)
                );
            }
        };
        ContextCompat.registerReceiver(this, liveActionReceiver, new IntentFilter(ACTION_LIVE), ContextCompat.RECEIVER_NOT_EXPORTED);

        alarmChangedReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                evalJs("window.__onAlarmChanged && window.__onAlarmChanged()");
            }
        };
        ContextCompat.registerReceiver(this, alarmChangedReceiver, new IntentFilter(AlarmScheduler.ACTION_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override public void onBackPressed() { handleBack(); } // Android 12L trở xuống

    private void handleBack() {
        if (web == null) { finish(); return; }
        web.evaluateJavascript("window.__handleBack ? window.__handleBack() : false", value -> {
            if (!"true".equals(value)) finish();
        });
    }

    @Override protected void onResume() {
        super.onResume();
        applySystemBarsColor();
        pushDynamicColorsToWeb();
        pushAlarmVolumeToWeb();
        evalJs("window.__onAppResume && window.__onAppResume()");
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
        if (liveActionReceiver != null) {
            try { unregisterReceiver(liveActionReceiver); } catch (Exception ignored) {}
        }
        // Trạng thái bộ đếm nằm trong WebView, đóng app là mất: bỏ thông báo để nút bấm không thành nút chết
        if (notificationManager != null) {
            try {
                notificationManager.cancel(NOTIF_ID_STOPWATCH);
                notificationManager.cancel(NOTIF_ID_TIMER);
                synchronized (activeTimerNotifIds) {
                    for (int nid : activeTimerNotifIds) notificationManager.cancel(nid);
                    activeTimerNotifIds.clear();
                }
            } catch (Exception ignored) {}
        }
        if (alarmChangedReceiver != null) {
            try { unregisterReceiver(alarmChangedReceiver); } catch (Exception ignored) {}
        }
        if (instance == this) instance = null;
        if (web != null) web.destroy();
        super.onDestroy();
    }

    static boolean dispatchLiveAction(String target, String op, int timerId) {
        MainActivity act = instance;
        if (act == null || target == null || op == null || !op.matches("toggle|reset|add")) return false;
        if ("stopwatch".equals(target)) {
            act.evalJs("window.__onLiveStopwatch && window.__onLiveStopwatch('" + op + "')");
            return true;
        }
        if ("timer".equals(target)) {
            act.evalJs("window.__onLiveTimer && window.__onLiveTimer('" + op + "', " + timerId + ")");
            return true;
        }
        return false;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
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

    private void ensureLiveChannel() {
        if (notificationManager == null) return;
        try { notificationManager.deleteNotificationChannel("live_timers"); } catch (Exception ignored) {}
        NotificationChannel ch = new NotificationChannel(
                LIVE_CHANNEL_ID,
                "Cảnh báo trực tiếp (Hẹn giờ & Bấm giờ)",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        ch.setDescription("Hiển thị trực tiếp bộ đếm giờ và bấm giờ đang chạy");
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setShowBadge(false);
        notificationManager.createNotificationChannel(ch);
    }

    private PendingIntent liveActionIntent(String target, String op, int reqCode) {
        return liveActionIntent(target, op, 0, reqCode);
    }

    private PendingIntent liveActionIntent(String target, String op, int timerId, int reqCode) {
        Intent i = new Intent(this, AlarmReceiver.class)
                .setAction(ACTION_LIVE)
                .putExtra("target", target).putExtra("op", op).putExtra("timerId", timerId);
        return PendingIntent.getBroadcast(this, reqCode, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private PendingIntent openAppIntent(int reqCode) {
        Intent i = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(this, reqCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void applyPromotedOngoing(Notification.Builder nb, String shortChipText) {
        Bundle extras = new Bundle();
        extras.putBoolean("android.requestPromotedOngoing", true);
        if (shortChipText != null && !shortChipText.isEmpty()) {
            extras.putString("android.shortCriticalText", shortChipText);
        }
        nb.addExtras(extras);
        // Gọi reflection các API Android 16+ (Live Updates) để compile an toàn trên mọi SDK
        try {
            Method m = nb.getClass().getMethod("setRequestPromotedOngoing", boolean.class);
            m.invoke(nb, true);
        } catch (Exception ignored) {}
        try {
            if (shortChipText != null && !shortChipText.isEmpty()) {
                Method m2 = nb.getClass().getMethod("setShortCriticalText", String.class);
                m2.invoke(nb, shortChipText);
            }
        } catch (Exception ignored) {}
    }

    private String formatDuration(long ms) {
        long sec = Math.max(0, ms / 1000L);
        long h = sec / 3600L;
        long m = (sec % 3600L) / 60L;
        long s = sec % 60L;
        if (h > 0) return String.format("%d:%02d:%02d", h, m, s);
        return String.format("%02d:%02d", m, s);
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

    private void applySystemBarsColor() {
        int bg = getSystemColorInt("system_neutral1_900", 0xFF121216);
        int nav = getSystemColorInt("system_neutral2_900", 0xFF191A20);
        try {
            getWindow().setStatusBarColor(bg);
            getWindow().setNavigationBarColor(nav);
            getWindow().getDecorView().setBackgroundColor(bg);
            if (web != null) web.setBackgroundColor(bg);
        } catch (Exception ignored) {}
    }

    private JSONObject buildDynamicColors() {
        JSONObject o = new JSONObject();
        if (Build.VERSION.SDK_INT < 31) return o;
        try {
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

        // Màu hệ thống Material You (Dark Dynamic Colors, Android 12+)
        @JavascriptInterface public String getDynamicColors() {
            return buildDynamicColors().toString();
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
        @JavascriptInterface public String listCustomAudios() {
            return AlarmScheduler.getCustomSounds(MainActivity.this).toString();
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

        // Live Updates (Cảnh báo trực tiếp) cho Bấm giờ
        @JavascriptInterface public void updateStopwatchNotification(boolean running, long baseEpochMs, long elapsedMs) {
            if (notificationManager == null) return;
            ensureLiveChannel();
            String timeText = formatDuration(elapsedMs);
            Notification.Builder nb = new Notification.Builder(MainActivity.this, LIVE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_clock)
                    .setContentTitle(running ? "Bấm giờ" : timeText)
                    .setContentText(running ? "Đang chạy" : "Bấm giờ · Tạm dừng")
                    .setCategory(Notification.CATEGORY_STOPWATCH)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(openAppIntent(NOTIF_ID_STOPWATCH))
                    .addAction(0, running ? "Tạm dừng" : "Tiếp tục", liveActionIntent("stopwatch", "toggle", 410))
                    .addAction(0, "Đặt lại", liveActionIntent("stopwatch", "reset", 411));
            if (running) {
                nb.setWhen(baseEpochMs).setShowWhen(true).setUsesChronometer(true);
            } else {
                nb.setShowWhen(false).setUsesChronometer(false);
            }
            applyPromotedOngoing(nb, running ? null : timeText);
            try { notificationManager.notify(NOTIF_ID_STOPWATCH, nb.build()); } catch (Exception ignored) {}
        }

        @JavascriptInterface public void cancelStopwatchNotification() {
            if (notificationManager != null) {
                try { notificationManager.cancel(NOTIF_ID_STOPWATCH); } catch (Exception ignored) {}
            }
        }

        private void postTimerNotif(int notifId, int timerId, boolean running, long endEpochMs, String label, long remainingMs) {
            String title = (label == null || label.isEmpty()) ? "Hẹn giờ" : label;
            String timeText = formatDuration(remainingMs);
            int slot = Math.abs(timerId) % 500;
            int rcBase = timerId > 0 ? (4200 + slot * 3) : 420;
            Notification.Builder nb = new Notification.Builder(MainActivity.this, LIVE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_clock)
                    .setContentTitle(running ? title : timeText)
                    .setContentText(running ? "Đang đếm ngược" : (title + " · Tạm dừng"))
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(openAppIntent(notifId))
                    .addAction(0, "+1:00", liveActionIntent("timer", "add", timerId, rcBase))
                    .addAction(0, running ? "Tạm dừng" : "Tiếp tục", liveActionIntent("timer", "toggle", timerId, rcBase + 1))
                    .addAction(0, "Đặt lại", liveActionIntent("timer", "reset", timerId, rcBase + 2));
            if (running) {
                nb.setWhen(endEpochMs).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true);
            } else {
                nb.setShowWhen(false).setUsesChronometer(false);
            }
            applyPromotedOngoing(nb, running ? null : timeText);
            try { notificationManager.notify(notifId, nb.build()); } catch (Exception ignored) {}
        }

        // Live Updates (Cảnh báo trực tiếp) cho nhiều bộ hẹn giờ cùng lúc
        @JavascriptInterface public void syncTimerNotifications(String jsonArray) {
            if (notificationManager == null) return;
            ensureLiveChannel();
            java.util.Set<Integer> nextIds = new java.util.HashSet<>();
            try {
                JSONArray arr = new JSONArray(jsonArray == null ? "[]" : jsonArray);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    int tid = Math.max(1, o.optInt("id", i + 1));
                    int notifId = NOTIF_ID_TIMER_BASE + (Math.abs(tid) % 500);
                    nextIds.add(notifId);
                    postTimerNotif(
                            notifId,
                            tid,
                            o.optBoolean("running", false),
                            o.optLong("endAt", 0L),
                            o.optString("label", "Hẹn giờ"),
                            o.optLong("remMs", 0L)
                    );
                }
            } catch (Exception ignored) {}
            try { notificationManager.cancel(NOTIF_ID_TIMER); } catch (Exception ignored) {}
            synchronized (activeTimerNotifIds) {
                for (int oldId : activeTimerNotifIds) {
                    if (!nextIds.contains(oldId)) {
                        try { notificationManager.cancel(oldId); } catch (Exception ignored) {}
                    }
                }
                activeTimerNotifIds.clear();
                activeTimerNotifIds.addAll(nextIds);
            }
        }

        // Live Updates (Cảnh báo trực tiếp) cho Hẹn giờ (fallback 1 thông báo cho web bản cũ)
        @JavascriptInterface public void updateTimerNotification(boolean running, long endEpochMs, String label, long remainingMs) {
            if (notificationManager == null) return;
            ensureLiveChannel();
            postTimerNotif(NOTIF_ID_TIMER, 0, running, endEpochMs, label, remainingMs);
        }

        @JavascriptInterface public void cancelTimerNotification() {
            if (notificationManager != null) {
                try {
                    notificationManager.cancel(NOTIF_ID_TIMER);
                    synchronized (activeTimerNotifIds) {
                        for (int nid : activeTimerNotifIds) notificationManager.cancel(nid);
                        activeTimerNotifIds.clear();
                    }
                } catch (Exception ignored) {}
            }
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
            try {
                startService(new Intent(MainActivity.this, RingService.class).setAction(RingService.STOP));
            } catch (Exception ignored) {}
        }

        // Đồng bộ 2 chiều âm lượng báo thức (AudioManager.STREAM_ALARM)
        @JavascriptInterface public int getAlarmVolume() {
            return audioManager == null ? 80 : audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
        }
        @JavascriptInterface public int getAlarmMaxVolume() {
            return audioManager == null ? 100 : Math.max(1, audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM));
        }
        @JavascriptInterface public void setAlarmVolume(int value) {
            if (audioManager == null) return;
            int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM);
            int clamped = Math.max(0, Math.min(max, value));
            try { audioManager.setStreamVolume(AudioManager.STREAM_ALARM, clamped, 0); } catch (Exception ignored) {}
        }

        // Haptic feedback
        @JavascriptInterface public void haptic(String kind) {
            runOnUiThread(() -> {
                if (web == null) return;
                try {
                    if ("toggle_on".equals(kind) || "toggle_off".equals(kind)) {
                        web.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                    } else {
                        web.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    }
                } catch (Exception ignored) {}
            });
        }

        // Quyền thông báo toàn màn hình (Android 14+)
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
