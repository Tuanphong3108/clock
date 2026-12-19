package com.tuanphong.clock;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import org.json.JSONArray;
import org.json.JSONObject;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * Kho lưu trữ trạng thái Hẹn giờ & Bấm giờ ở tầng native (SharedPreferences)
 * làm nguồn sự thật chung giữa WebView và các nút bấm trên thông báo Live Update.
 */
final class LiveStateStore {
    static final String PREFS_NAME = "clock_live";
    static final String KEY_TIMERS = "timers_state";
    static final String KEY_STOPWATCH = "stopwatch_state";
    static final String KEY_ACTIVE_TIMER_NOTIFS = "active_timer_notif_ids";
    static final String KEY_SCHEDULED_TIMER_ALARMS = "scheduled_timer_alarm_ids";

    static final String LIVE_CHANNEL_ID = "live_timers_v2";
    static final int NOTIF_ID_STOPWATCH = 100;
    static final int NOTIF_ID_TIMER = 101;
    static final int NOTIF_ID_TIMER_BASE = 2000;
    static final String ACTION_LIVE = "com.tuanphong.clock.LIVE_ACTION";
    static final String ACTION_TIMER_EXPIRED = "com.tuanphong.clock.TIMER_EXPIRED";
    private static final int TIMER_ALARM_REQ_BASE = 9000;

    private LiveStateStore() {}

    private static SharedPreferences prefs(Context c) {
        return c.createDeviceProtectedStorageContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    static String getTimersJson(Context c) {
        return prefs(c).getString(KEY_TIMERS, "[]");
    }

    static void saveTimersJson(Context c, String json) {
        String safe = (json == null || json.isEmpty()) ? "[]" : json;
        try {
            JSONArray arr = new JSONArray(safe);
            prefs(c).edit().putString(KEY_TIMERS, arr.toString()).apply();
            syncTimerNotifications(c, arr);
            syncTimerAlarms(c, arr);
        } catch (Exception ignored) {}
    }

    static synchronized void syncTimerAlarms(Context c, JSONArray arr) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        SharedPreferences p = prefs(c);
        Set<String> prev = new HashSet<>(p.getStringSet(KEY_SCHEDULED_TIMER_ALARMS, new HashSet<>()));
        Set<String> next = new HashSet<>();
        long now = System.currentTimeMillis();
        PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);

        for (int i = 0; i < arr.length(); i++) {
            JSONObject t = arr.optJSONObject(i);
            if (t == null || t.optBoolean("expired", false) || !t.optBoolean("running", false)) continue;
            int id = t.optInt("id", 0);
            long endAt = t.optLong("endAt", 0L);
            if (id <= 0 || endAt <= now) continue;
            String label = t.optString("label", "Hết giờ hẹn!");
            PendingIntent pi = timerAlarmPending(c, id, label, endAt);
            try {
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(endAt, show), pi);
                next.add(String.valueOf(id));
            } catch (SecurityException e) {
                android.util.Log.e("Clock", "timer exact alarm denied", e);
            }
        }
        for (String oldIdStr : prev) {
            if (next.contains(oldIdStr)) continue;
            try {
                int oldId = Integer.parseInt(oldIdStr);
                am.cancel(timerAlarmPending(c, oldId, "", 0L));
            } catch (Exception ignored) {}
        }
        p.edit().putStringSet(KEY_SCHEDULED_TIMER_ALARMS, next).apply();
    }

    // --- Chẩn đoán độ trễ hẹn giờ: giờ hẹn (end), lúc receiver nhận (recv), lúc chuông bắt đầu kêu (ring) ---
    static void diagTimer(Context c, String field, long value) {
        try { prefs(c).edit().putLong("diag_timer_" + field, value).apply(); } catch (Exception ignored) {}
    }
    static String diagTimerJson(Context c) {
        SharedPreferences p = prefs(c);
        return "{\"end\":" + p.getLong("diag_timer_end", 0L) + ",\"recv\":" + p.getLong("diag_timer_recv", 0L)
                + ",\"ring\":" + p.getLong("diag_timer_ring", 0L) + "}";
    }

    // Chỉ đọc: hẹn giờ này còn hợp lệ để kêu không (không ghi gì, không dựng thông báo)
    static boolean timerStillValid(Context c, int timerId) {
        try {
            JSONArray arr = new JSONArray(getTimersJson(c));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null || t.optInt("id", 0) != timerId) continue;
                return t.optBoolean("running", false) || t.optBoolean("expired", false);
            }
        } catch (Exception ignored) {}
        return false;
    }

    static synchronized JSONObject markTimerExpired(Context c, int timerId) {
        try {
            JSONArray arr = new JSONArray(getTimersJson(c));
            JSONObject matched = null;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null || t.optInt("id", 0) != timerId) continue;
                if (!t.optBoolean("running", false) && !t.optBoolean("expired", false)) {
                    // Đã bị tạm dừng/đặt lại -> bỏ qua báo trễ
                    return null;
                }
                t.put("running", false);
                t.put("expired", true);
                arr.put(i, t);
                matched = t;
                break;
            }
            if (matched != null) {
                prefs(c).edit().putString(KEY_TIMERS, arr.toString()).apply();
                syncTimerNotifications(c, arr);
                syncTimerAlarms(c, arr);
            }
            return matched;
        } catch (Exception e) {
            return null;
        }
    }

    static synchronized boolean stopExpiredTimers(Context c) {
        try {
            JSONArray arr = new JSONArray(getTimersJson(c));
            boolean changed = false;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null || !t.optBoolean("expired", false)) continue;
                long origMs = Math.max(0L, t.optLong("origMs", 0L));
                t.put("expired", false);
                t.put("running", false);
                t.put("totalMs", origMs);
                t.put("remMs", origMs);
                t.put("endAt", 0L);
                arr.put(i, t);
                changed = true;
            }
            if (changed) {
                prefs(c).edit().putString(KEY_TIMERS, arr.toString()).apply();
                syncTimerNotifications(c, arr);
                syncTimerAlarms(c, arr);
            }
            return changed;
        } catch (Exception e) {
            return false;
        }
    }

    static synchronized boolean addMinuteToExpiredTimer(Context c) {
        try {
            JSONArray arr = new JSONArray(getTimersJson(c));
            boolean changed = false;
            long now = System.currentTimeMillis();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject t = arr.optJSONObject(i);
                if (t == null || !t.optBoolean("expired", false)) continue;
                t.put("expired", false);
                t.put("running", true);
                t.put("totalMs", 60000L);
                t.put("remMs", 60000L);
                t.put("endAt", now + 60000L);
                arr.put(i, t);
                changed = true;
                break;
            }
            if (changed) {
                prefs(c).edit().putString(KEY_TIMERS, arr.toString()).apply();
                syncTimerNotifications(c, arr);
                syncTimerAlarms(c, arr);
            }
            return changed;
        } catch (Exception e) {
            return false;
        }
    }

    private static PendingIntent timerAlarmPending(Context c, int timerId, String label, long endAt) {
        Intent i = new Intent(c, AlarmReceiver.class)
                .setAction(ACTION_TIMER_EXPIRED)
                .putExtra("timerId", timerId)
                .putExtra("label", label == null ? "" : label)
                .putExtra("endAt", endAt);
        return PendingIntent.getBroadcast(c, TIMER_ALARM_REQ_BASE + timerId, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static String getStopwatchJson(Context c) {
        return prefs(c).getString(KEY_STOPWATCH, "{\"running\":false,\"startAt\":0,\"elapsed\":0,\"laps\":[]}");
    }

    static void saveStopwatchJson(Context c, String json) {
        try {
            JSONObject o = (json == null || json.isEmpty())
                    ? defaultStopwatch()
                    : new JSONObject(json);
            prefs(c).edit().putString(KEY_STOPWATCH, o.toString()).apply();
            syncStopwatchNotificationFromObj(c, o);
        } catch (Exception ignored) {}
    }

    private static JSONObject defaultStopwatch() {
        JSONObject o = new JSONObject();
        try {
            o.put("running", false);
            o.put("startAt", 0L);
            o.put("elapsed", 0L);
            o.put("laps", new JSONArray());
        } catch (Exception ignored) {}
        return o;
    }

    static boolean handleAction(Context c, String target, String op, int timerId) {
        if (target == null || op == null || !op.matches("toggle|reset|add")) return false;
        if ("stopwatch".equals(target)) {
            return applyStopwatchAction(c, op);
        }
        if ("timer".equals(target)) {
            return applyTimerAction(c, op, timerId);
        }
        return false;
    }

    private static boolean applyStopwatchAction(Context c, String op) {
        long now = System.currentTimeMillis();
        try {
            JSONObject o = new JSONObject(getStopwatchJson(c));
            boolean running = o.optBoolean("running", false);
            long startAt = o.optLong("startAt", 0L);
            long elapsed = Math.max(0L, o.optLong("elapsed", 0L));
            JSONArray laps = o.optJSONArray("laps");
            if (laps == null) laps = new JSONArray();

            if ("toggle".equals(op)) {
                if (running) {
                    if (startAt > 0L) elapsed += Math.max(0L, now - startAt);
                    running = false;
                    startAt = 0L;
                } else {
                    startAt = now;
                    running = true;
                }
            } else if ("reset".equals(op)) {
                running = false;
                startAt = 0L;
                elapsed = 0L;
                laps = new JSONArray();
            } else {
                return false;
            }

            o.put("running", running);
            o.put("startAt", startAt);
            o.put("elapsed", elapsed);
            o.put("laps", laps);
            prefs(c).edit().putString(KEY_STOPWATCH, o.toString()).apply();
            syncStopwatchNotificationFromObj(c, o);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isTimerActiveForLive(JSONObject t) {
        if (t == null || t.optBoolean("expired", false)) return false;
        if (t.optBoolean("running", false)) return true;
        long remMs = t.optLong("remMs", 0L);
        long origMs = t.optLong("origMs", 0L);
        return remMs > 0L && remMs != origMs;
    }

    private static boolean applyTimerAction(Context c, String op, int timerId) {
        long now = System.currentTimeMillis();
        try {
            JSONArray arr = new JSONArray(getTimersJson(c));
            int targetIdx = -1;
            if (timerId > 0) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject t = arr.optJSONObject(i);
                    if (t != null && t.optInt("id", -1) == timerId) {
                        targetIdx = i;
                        break;
                    }
                }
            } else {
                long bestEnd = Long.MAX_VALUE;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject t = arr.optJSONObject(i);
                    if (t != null && !t.optBoolean("expired", false) && t.optBoolean("running", false)) {
                        long end = t.optLong("endAt", Long.MAX_VALUE);
                        if (end < bestEnd) { bestEnd = end; targetIdx = i; }
                    }
                }
                if (targetIdx < 0) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject t = arr.optJSONObject(i);
                        if (isTimerActiveForLive(t)) { targetIdx = i; break; }
                    }
                }
            }
            if (targetIdx < 0) return false;
            JSONObject t = arr.optJSONObject(targetIdx);
            if (t == null || t.optBoolean("expired", false)) return false;

            boolean running = t.optBoolean("running", false);
            long origMs = Math.max(0L, t.optLong("origMs", 0L));
            long totalMs = Math.max(origMs, t.optLong("totalMs", origMs));
            long remMs = Math.max(0L, t.optLong("remMs", origMs));
            long endAt = t.optLong("endAt", 0L);

            if (running && endAt > 0L) {
                remMs = Math.max(0L, endAt - now);
            }

            if ("toggle".equals(op)) {
                if (running) {
                    running = false;
                    endAt = 0L;
                } else {
                    if (remMs <= 0L) return false;
                    running = true;
                    endAt = now + remMs;
                }
            } else if ("add".equals(op)) {
                totalMs += 60000L;
                remMs += 60000L;
                if (running) {
                    endAt = (endAt > 0L ? endAt : now) + 60000L;
                }
            } else if ("reset".equals(op)) {
                running = false;
                totalMs = origMs;
                remMs = origMs;
                endAt = 0L;
            } else {
                return false;
            }

            t.put("running", running);
            t.put("totalMs", totalMs);
            t.put("remMs", remMs);
            t.put("endAt", endAt);
            arr.put(targetIdx, t);

            prefs(c).edit().putString(KEY_TIMERS, arr.toString()).apply();
            syncTimerNotifications(c, arr);
            syncTimerAlarms(c, arr);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static void ensureLiveChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        try { nm.deleteNotificationChannel("live_timers"); } catch (Exception ignored) {}
        NotificationChannel ch = new NotificationChannel(
                LIVE_CHANNEL_ID,
                ClockI18n.str(c, "ch_live"),
                NotificationManager.IMPORTANCE_DEFAULT
        );
        ch.setDescription(ClockI18n.str(c, "ch_live_desc"));
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    private static PendingIntent liveActionIntent(Context c, String target, String op, int timerId, int reqCode) {
        Intent i = new Intent(c, AlarmReceiver.class)
                .setAction(ACTION_LIVE)
                .putExtra("target", target)
                .putExtra("op", op)
                .putExtra("timerId", timerId);
        return PendingIntent.getBroadcast(c, reqCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent openAppIntent(Context c, int reqCode) {
        Intent i = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, reqCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void applyPromotedOngoing(Notification.Builder nb, String shortChipText) {
        Bundle extras = new Bundle();
        extras.putBoolean("android.requestPromotedOngoing", true);
        if (shortChipText != null && !shortChipText.isEmpty()) {
            extras.putString("android.shortCriticalText", shortChipText);
        }
        nb.addExtras(extras);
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

    private static String formatDuration(long ms) {
        long sec = Math.max(0, ms / 1000L);
        long h = sec / 3600L;
        long m = (sec % 3600L) / 60L;
        long s = sec % 60L;
        if (h > 0) return String.format("%d:%02d:%02d", h, m, s);
        return String.format("%02d:%02d", m, s);
    }

    static void syncStopwatchNotificationFromObj(Context c, JSONObject o) {
        if (o == null) {
            cancelStopwatchNotification(c);
            return;
        }
        boolean running = o.optBoolean("running", false);
        long startAt = o.optLong("startAt", 0L);
        long elapsed = Math.max(0L, o.optLong("elapsed", 0L));
        if (!running && elapsed <= 0L) {
            cancelStopwatchNotification(c);
            return;
        }
        long now = System.currentTimeMillis();
        long curElapsed = running && startAt > 0L ? elapsed + Math.max(0L, now - startAt) : elapsed;
        long baseEpochMs = running ? (now - curElapsed) : 0L;
        updateStopwatchNotification(c, running, baseEpochMs, curElapsed);
    }

    static void updateStopwatchNotification(Context c, boolean running, long baseEpochMs, long elapsedMs) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        ensureLiveChannel(c);
        String timeText = formatDuration(elapsedMs);
        String swTitle = ClockI18n.str(c, "stopwatch");
        Notification.Builder nb = new Notification.Builder(c, LIVE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_clock)
                .setContentTitle(running ? swTitle : timeText)
                .setContentText(running ? ClockI18n.str(c, "running") : (swTitle + " · " + ClockI18n.str(c, "paused")))
                .setCategory(Notification.CATEGORY_STOPWATCH)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openAppIntent(c, NOTIF_ID_STOPWATCH))
                .addAction(0, ClockI18n.str(c, running ? "pause" : "resume"), liveActionIntent(c, "stopwatch", "toggle", 0, 410))
                .addAction(0, ClockI18n.str(c, "reset"), liveActionIntent(c, "stopwatch", "reset", 0, 411));
        if (running) {
            nb.setWhen(baseEpochMs).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(false);
        } else {
            nb.setShowWhen(false).setUsesChronometer(false);
        }
        applyPromotedOngoing(nb, running ? null : timeText);
        try { nm.notify(NOTIF_ID_STOPWATCH, nb.build()); } catch (Exception ignored) {}
    }

    static void cancelStopwatchNotification(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) {
            try { nm.cancel(NOTIF_ID_STOPWATCH); } catch (Exception ignored) {}
        }
    }

    static void postTimerNotif(Context c, int notifId, int timerId, boolean running, long endEpochMs, String label, long remainingMs) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        String defaultTimer = ClockI18n.str(c, "timer");
        String title = (label == null || label.isEmpty() || "Hẹn giờ".equals(label)) ? defaultTimer : label;
        String timeText = formatDuration(remainingMs);
        int slot = Math.abs(timerId) % 500;
        int rcBase = timerId > 0 ? (4200 + slot * 3) : 420;
        Notification.Builder nb = new Notification.Builder(c, LIVE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_clock)
                .setContentTitle(running ? title : timeText)
                .setContentText(running ? ClockI18n.str(c, "counting_down") : (title + " · " + ClockI18n.str(c, "paused")))
                .setSubText(running ? defaultTimer : null)
                .setCategory(Notification.CATEGORY_ALARM)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openAppIntent(c, notifId))
                .addAction(0, "+1:00", liveActionIntent(c, "timer", "add", timerId, rcBase))
                .addAction(0, ClockI18n.str(c, running ? "pause" : "resume"), liveActionIntent(c, "timer", "toggle", timerId, rcBase + 1))
                .addAction(0, ClockI18n.str(c, "reset"), liveActionIntent(c, "timer", "reset", timerId, rcBase + 2));
        if (running) {
            nb.setWhen(endEpochMs).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true);
        } else {
            nb.setShowWhen(false).setUsesChronometer(false);
        }
        applyPromotedOngoing(nb, running ? null : timeText);
        Notification n = nb.build();
        n.flags |= Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR;
        try { nm.notify(notifId, n); } catch (Exception ignored) {}
    }

    static void syncTimerNotifications(Context c, JSONArray arr) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        ensureLiveChannel(c);
        long now = System.currentTimeMillis();
        Set<String> nextIds = new HashSet<>();
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (!isTimerActiveForLive(o)) continue;
                int tid = Math.max(1, o.optInt("id", i + 1));
                int notifId = NOTIF_ID_TIMER_BASE + (Math.abs(tid) % 500);
                nextIds.add(String.valueOf(notifId));
                boolean running = o.optBoolean("running", false);
                long endAt = o.optLong("endAt", 0L);
                long remMs = running && endAt > 0L ? Math.max(0L, endAt - now) : Math.max(0L, o.optLong("remMs", 0L));
                postTimerNotif(
                        c,
                        notifId,
                        tid,
                        running,
                        endAt,
                        o.optString("label", "Hẹn giờ"),
                        remMs
                );
            }
        }
        try { nm.cancel(NOTIF_ID_TIMER); } catch (Exception ignored) {}
        SharedPreferences p = prefs(c);
        Set<String> oldIds = new HashSet<>(p.getStringSet(KEY_ACTIVE_TIMER_NOTIFS, new HashSet<>()));
        for (String s : oldIds) {
            if (!nextIds.contains(s)) {
                try { nm.cancel(Integer.parseInt(s)); } catch (Exception ignored) {}
            }
        }
        p.edit().putStringSet(KEY_ACTIVE_TIMER_NOTIFS, nextIds).apply();
    }

    static void cancelAllTimerNotifications(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        try { nm.cancel(NOTIF_ID_TIMER); } catch (Exception ignored) {}
        SharedPreferences p = prefs(c);
        Set<String> oldIds = new HashSet<>(p.getStringSet(KEY_ACTIVE_TIMER_NOTIFS, new HashSet<>()));
        for (String s : oldIds) {
            try { nm.cancel(Integer.parseInt(s)); } catch (Exception ignored) {}
        }
        p.edit().putStringSet(KEY_ACTIVE_TIMER_NOTIFS, new HashSet<>()).apply();
    }
}
