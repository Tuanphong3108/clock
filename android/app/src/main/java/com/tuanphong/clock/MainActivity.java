package com.tuanphong.clock;

import android.Manifest;
import android.app.Activity;
import android.app.AppOpsManager;
import android.app.NotificationManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.BroadcastReceiver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.CalendarContract;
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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    static final String APP_URL = "https://tuanphong3108.github.io/clock/";
    static final String LOCAL_URL = "https://appassets.androidplatform.net/assets/web/index.html";
    private static final int REQ_NOTIF = 1;
    private static final int REQ_CALENDAR = 2;

    private WebView web;
    private AudioManager audioManager;
    private BroadcastReceiver volumeReceiver;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        audioManager = getSystemService(AudioManager.class);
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
    }

    @Override protected void onResume() {
        super.onResume();
        applySystemBarsColor();
        pushDynamicColorsToWeb();
        pushAlarmVolumeToWeb();
        evalJs("window.__onAppResume && window.__onAppResume()");
    }

    @Override protected void onDestroy() {
        if (volumeReceiver != null) {
            try { unregisterReceiver(volumeReceiver); } catch (Exception ignored) {}
        }
        if (web != null) web.destroy();
        super.onDestroy();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CALENDAR) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            evalJs("window.__onCalendarPermission && window.__onCalendarPermission(" + granted + ")");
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

    private boolean checkUsagePermission() {
        try {
            AppOpsManager appOps = getSystemService(AppOpsManager.class);
            int mode = Build.VERSION.SDK_INT >= 29
                    ? appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName())
                    : appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    class Bridge {
        @JavascriptInterface public String list() { return AlarmScheduler.all(MainActivity.this).toString(); }
        @JavascriptInterface public boolean save(String json) {
            try { AlarmScheduler.save(MainActivity.this, json); return true; } catch (Exception e) { return false; }
        }
        @JavascriptInterface public void remove(int id) { AlarmScheduler.delete(MainActivity.this, id); }

        @JavascriptInterface public String getSettings() { return AlarmScheduler.getSettings(MainActivity.this).toString(); }
        @JavascriptInterface public boolean saveSettings(String json) {
            try { AlarmScheduler.saveSettings(MainActivity.this, json); return true; } catch (Exception e) { return false; }
        }

        // Màu hệ thống Material You (Dark Dynamic Colors, Android 12+)
        @JavascriptInterface public String getDynamicColors() {
            return buildDynamicColors().toString();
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
                NotificationManager nm = getSystemService(NotificationManager.class);
                return nm == null || nm.canUseFullScreenIntent();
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

        // Quyền Digital Wellbeing / Usage Access
        @JavascriptInterface public boolean hasUsagePermission() { return checkUsagePermission(); }
        @JavascriptInterface public void openUsageSettings() {
            try {
                startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
            } catch (Exception ignored) {}
        }
        @JavascriptInterface public String getSleepUsageStats() {
            JSONArray out = new JSONArray();
            if (!checkUsagePermission()) return out.toString();
            try {
                UsageStatsManager usm = getSystemService(UsageStatsManager.class);
                PackageManager pm = getPackageManager();
                long now = System.currentTimeMillis();
                for (int d = 6; d >= 0; d--) {
                    Calendar cal = Calendar.getInstance();
                    cal.setTimeInMillis(now);
                    cal.add(Calendar.DAY_OF_YEAR, -d);
                    cal.set(Calendar.HOUR_OF_DAY, 0);
                    cal.set(Calendar.MINUTE, 0);
                    cal.set(Calendar.SECOND, 0);
                    cal.set(Calendar.MILLISECOND, 0);
                    long start = cal.getTimeInMillis();
                    long end = start + 24L * 60L * 60L * 1000L;
                    List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, Math.min(end, now));
                    long totalMs = 0;
                    Map<String, Long> byPkg = new HashMap<>();
                    if (stats != null) {
                        for (UsageStats s : stats) {
                            long fg = s.getTotalTimeInForeground();
                            if (fg > 60_000L && !s.getPackageName().equals(getPackageName())) {
                                byPkg.put(s.getPackageName(), byPkg.getOrDefault(s.getPackageName(), 0L) + fg);
                            }
                        }
                    }
                    List<Map.Entry<String, Long>> sorted = new ArrayList<>(byPkg.entrySet());
                    Collections.sort(sorted, (a, b) -> Long.compare(b.getValue(), a.getValue()));
                    JSONArray topApps = new JSONArray();
                    for (int i = 0; i < sorted.size(); i++) {
                        totalMs += sorted.get(i).getValue();
                        if (i < 3) {
                            String pkg = sorted.get(i).getKey();
                            String appLabel = pkg;
                            try { appLabel = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString(); } catch (Exception ignored) {}
                            JSONObject ao = new JSONObject();
                            ao.put("pkg", pkg);
                            ao.put("name", appLabel);
                            ao.put("minutes", Math.round(sorted.get(i).getValue() / 60_000.0));
                            topApps.put(ao);
                        }
                    }
                    int dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;
                    JSONObject day = new JSONObject();
                    day.put("dow", dow);
                    day.put("minutes", Math.round(totalMs / 60_000.0));
                    day.put("apps", topApps);
                    out.put(day);
                }
            } catch (Exception ignored) {}
            return out.toString();
        }

        // Quyền Lịch (READ_CALENDAR)
        @JavascriptInterface public boolean hasCalendarPermission() {
            return ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.READ_CALENDAR)
                    == PackageManager.PERMISSION_GRANTED;
        }
        @JavascriptInterface public void requestCalendarPermission() {
            runOnUiThread(() -> {
                if (hasCalendarPermission()) {
                    evalJs("window.__onCalendarPermission && window.__onCalendarPermission(true)");
                } else {
                    requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, REQ_CALENDAR);
                }
            });
        }
        @JavascriptInterface public String getUpcomingEvents() {
            JSONArray out = new JSONArray();
            if (!hasCalendarPermission()) return out.toString();
            long now = System.currentTimeMillis();
            long end = now + 7L * 24L * 60L * 60L * 1000L;
            Uri.Builder builder = CalendarContract.Instances.CONTENT_URI.buildUpon();
            ContentUris.appendId(builder, now);
            ContentUris.appendId(builder, end);
            String[] proj = {
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY
            };
            try (Cursor c = getContentResolver().query(builder.build(), proj, null, null,
                    CalendarContract.Instances.BEGIN + " ASC")) {
                int count = 0;
                while (c != null && c.moveToNext() && count < 10) {
                    JSONObject o = new JSONObject();
                    o.put("title", c.getString(0) == null ? "Sự kiện" : c.getString(0));
                    o.put("begin", c.getLong(1));
                    o.put("end", c.getLong(2));
                    o.put("allDay", c.getInt(3) == 1);
                    out.put(o);
                    count++;
                }
            } catch (Exception ignored) {}
            return out.toString();
        }
        @JavascriptInterface public void openCalendarApp() {
            try {
                Uri.Builder builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time");
                ContentUris.appendId(builder, System.currentTimeMillis());
                startActivity(new Intent(Intent.ACTION_VIEW, builder.build()));
            } catch (Exception ignored) {}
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
