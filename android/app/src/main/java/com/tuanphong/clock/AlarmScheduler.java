package com.tuanphong.clock;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.core.app.NotificationCompat;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;

/** Nguồn sự thật duy nhất của báo thức & cài đặt. Lưu ở device-protected storage để đọc được trước khi mở khóa. */
final class AlarmScheduler {
    static final long DEFAULT_SNOOZE_MIN = 10L;
    static final long UPCOMING_WINDOW_MS = 4L * 3600_000L;
    static final String ACTION_UPCOMING = "com.tuanphong.clock.UPCOMING_ALARM";
    static final String ACTION_SKIP = "com.tuanphong.clock.SKIP_ALARM";
    static final String ACTION_CHANGED = "com.tuanphong.clock.ALARM_CHANGED";
    static final String UPCOMING_CHANNEL_ID = "upcoming_alarms";

    static SharedPreferences prefs(Context c) {
        return c.createDeviceProtectedStorageContext().getSharedPreferences("alarms", Context.MODE_PRIVATE);
    }
    static synchronized JSONArray getCustomSounds(Context c) {
        try { return new JSONArray(prefs(c).getString("custom_sounds", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    static synchronized void saveCustomSounds(Context c, JSONArray a) {
        prefs(c).edit().putString("custom_sounds", a.toString()).commit();
    }
    static synchronized String getCustomSoundPath(Context c, String id) {
        if (id == null || id.isEmpty()) return null;
        JSONArray a = getCustomSounds(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) {
                return o.optString("path", null);
            }
        }
        return null;
    }
    /** Nguồn nhạc lấy từ Media Player: id "mp_..." -> {k:"t"|"p", n:tên, pl:id danh sách phát, p:[đường dẫn]}. */
    static synchronized void putMpSource(Context c, String id, String json) {
        try {
            JSONObject all;
            try { all = new JSONObject(prefs(c).getString("mp_sources", "{}")); } catch (Exception e) { all = new JSONObject(); }
            all.put(id, new JSONObject(json));
            prefs(c).edit().putString("mp_sources", all.toString()).commit();
        } catch (Exception ignored) {}
    }
    static synchronized void setMpShuffle(Context c, String id, boolean on) {
        try {
            JSONObject all = new JSONObject(prefs(c).getString("mp_sources", "{}"));
            JSONObject o = all.optJSONObject(id);
            if (o == null) return;
            o.put("sh", on);
            prefs(c).edit().putString("mp_sources", all.toString()).commit();
        } catch (Exception ignored) {}
    }
    static synchronized JSONObject getMpSource(Context c, String id) {
        try { return new JSONObject(prefs(c).getString("mp_sources", "{}")).optJSONObject(id); } catch (Exception e) { return null; }
    }
    static synchronized JSONArray all(Context c) {
        try { return new JSONArray(prefs(c).getString("list", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    private static void store(Context c, JSONArray a) {
        prefs(c).edit().putString("list", a.toString()).commit();
    }
    static synchronized JSONObject getSettings(Context c) {
        try { return new JSONObject(prefs(c).getString("settings", "{}")); } catch (Exception e) { return new JSONObject(); }
    }
    static synchronized void saveSettings(Context c, String json) throws Exception {
        JSONObject s = new JSONObject(json);
        prefs(c).edit().putString("settings", s.toString()).commit();
    }
    static long getSnoozeMs(Context c) {
        int min = getSettings(c).optInt("snoozeMinutes", (int) DEFAULT_SNOOZE_MIN);
        if (min < 1) min = 1;
        if (min > 60) min = 60;
        return min * 60_000L;
    }
    static int getSilenceAfterMin(Context c) {
        return getSettings(c).optInt("silenceAfterMinutes", 10);
    }
    static synchronized JSONObject get(Context c, int id) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optInt("id") == id) return a.optJSONObject(i);
        return null;
    }
    static synchronized void save(Context c, String json) throws Exception {
        JSONObject in = new JSONObject(json);
        int h = in.getInt("hour"), m = in.getInt("minute");
        if (h < 0 || h > 23 || m < 0 || m > 59) throw new IllegalArgumentException("time");
        JSONArray a = all(c);
        int id = in.optInt("id", 0);
        if (id == 0) { id = prefs(c).getInt("next", 1); prefs(c).edit().putInt("next", id + 1).commit(); }
        in.put("id", id);
        in.remove("snoozeAt");
        in.remove("skipUntil");
        boolean found = false;
        for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).getInt("id") == id) { a.put(i, in); found = true; }
        if (!found) a.put(in);
        store(c, a);
        schedule(c, in);
    }
    static synchronized void skipNext(Context c, int id) {
        JSONArray a = all(c);
        long now = System.currentTimeMillis();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null || o.optInt("id") != id) continue;
            if (o.optLong("snoozeAt", 0L) > now) {
                // Đang hoãn: "Bỏ qua" = huỷ lần hoãn, không đụng tới lịch các ngày sau
                try {
                    o.remove("snoozeAt");
                    if (o.optInt("days") == 0) o.put("enabled", false);
                } catch (Exception ignored) {}
                store(c, a);
                c.getSystemService(AlarmManager.class).cancel(pending(c, id, true));
                schedule(c, o);
                c.sendBroadcast(new Intent(ACTION_CHANGED).setPackage(c.getPackageName()));
                break;
            }
            long t = nextTrigger(o, now);
            try {
                o.remove("snoozeAt");
                if (o.optInt("days") == 0) {
                    if (!hasDateRange(o)) {
                        o.put("enabled", false);
                    } else if (nextTrigger(o, now + 1000L) <= 0L) {
                        o.put("enabled", false);
                        o.remove("startDate");
                        o.remove("endDate");
                    }
                    o.remove("skipUntil");
                } else if (hasDateRange(o) && nextTrigger(o, now + 1000L) <= 0L) {
                    o.put("enabled", false);
                    o.remove("startDate");
                    o.remove("endDate");
                    o.remove("skipUntil");
                } else if (t > 0) {
                    o.put("skipUntil", t + 1000L);
                }
            } catch (Exception ignored) {}
            store(c, a);
            AlarmManager am = c.getSystemService(AlarmManager.class);
            am.cancel(pending(c, id, true));
            am.cancel(pendingUpcoming(c, id));
            cancelUpcomingNotification(c, id);
            schedule(c, o);
            c.sendBroadcast(new Intent(ACTION_CHANGED).setPackage(c.getPackageName()));
            break;
        }
    }
    static synchronized void delete(Context c, int id) {
        JSONArray a = all(c), out = new JSONArray();
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optInt("id") != id) out.put(a.optJSONObject(i));
        store(c, out);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(pending(c, id, false));
        am.cancel(pending(c, id, true));
        am.cancel(pendingUpcoming(c, id));
        cancelUpcomingNotification(c, id);
        WidgetUpdater.refreshIfAny(c);
    }
    static synchronized void fired(Context c, int id, boolean snooze) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o.optInt("id") != id) continue;
            try {
                if (snooze) {
                    o.remove("snoozeAt");
                    long nextAfter = nextTrigger(o, System.currentTimeMillis() + 1000L);
                    if (hasDateRange(o) && nextAfter <= 0L) {
                        o.put("enabled", false);
                        o.remove("startDate");
                        o.remove("endDate");
                    } else if (o.optInt("days") == 0 && !hasDateRange(o)) {
                        o.put("enabled", false); // hoãn xong, báo thức 1 lần coi như đã reo
                    }
                } else {
                    o.remove("skipUntil");
                    long nextAfter = nextTrigger(o, System.currentTimeMillis() + 1000L);
                    if (hasDateRange(o) && nextAfter <= 0L) {
                        o.put("enabled", false);
                        o.remove("startDate");
                        o.remove("endDate");
                    } else if (o.optInt("days") == 0 && !hasDateRange(o)) {
                        o.put("enabled", false);
                    }
                }
            } catch (Exception ignored) {}
            store(c, a);
            cancelUpcomingNotification(c, id);
            if (!snooze) schedule(c, o);
            c.sendBroadcast(new Intent(ACTION_CHANGED).setPackage(c.getPackageName()));
        }
    }
    static synchronized void snooze(Context c, int id) {
        snooze(c, id, getSnoozeMs(c));
    }
    static synchronized void snooze(Context c, int id, long durationMs) {
        JSONArray a = all(c);
        long safeMs = durationMs >= 60_000L && durationMs <= 3600_000L ? durationMs : getSnoozeMs(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o.optInt("id") != id) continue;
            long at = System.currentTimeMillis() + safeMs;
            try {
                o.put("snoozeAt", at);
                o.put("enabled", true); // báo thức 1 lần vẫn bật trong app khi đang hoãn
            } catch (Exception ignored) {}
            store(c, a);
            set(c, id, true, at);
            showSnoozeNotification(c, o);
            c.sendBroadcast(new Intent(ACTION_CHANGED).setPackage(c.getPackageName()));
        }
    }
    static synchronized void rescheduleAll(Context c) {
        JSONArray a = all(c);
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o.optBoolean("enabled", true) && hasDateRange(o) && o.optLong("snoozeAt", 0L) <= now && nextTrigger(o, now) <= 0L) {
                try {
                    o.put("enabled", false);
                    o.remove("startDate");
                    o.remove("endDate");
                    changed = true;
                } catch (Exception ignored) {}
            }
            schedule(c, o);
            long s = o.optLong("snoozeAt");
            if (s > 0) set(c, o.optInt("id"), true, Math.max(s, now + 2000));
        }
        if (changed) {
            store(c, a);
            c.sendBroadcast(new Intent(ACTION_CHANGED).setPackage(c.getPackageName()));
        }
    }
    private static void schedule(Context c, JSONObject o) {
        int id = o.optInt("id");
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(pending(c, id, false));
        am.cancel(pendingUpcoming(c, id));
        if (!o.optBoolean("enabled", true)) {
            am.cancel(pending(c, id, true));
            cancelUpcomingNotification(c, id);
            return;
        }
        long now = System.currentTimeMillis();
        long t = nextTrigger(o, now);
        if (t > 0) {
            set(c, id, false, t);
            long upcomingAt = t - UPCOMING_WINDOW_MS;
            if (upcomingAt <= now) {
                showUpcomingNotification(c, o);
            } else {
                cancelUpcomingNotification(c, id);
                try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, upcomingAt, pendingUpcoming(c, id)); }
                catch (SecurityException e) { android.util.Log.e("Clock", "upcoming alarm denied", e); }
            }
        } else {
            cancelUpcomingNotification(c, id);
        }
        // Đang hoãn thì thông báo "Hoãn đến" thắng thông báo sắp reo / bị xoá ở trên
        if (o.optLong("snoozeAt", 0L) > now) showSnoozeNotification(c, o);
        WidgetUpdater.refreshIfAny(c);
    }
    static void showSnoozeNotification(Context c, JSONObject o) {
        long at = o.optLong("snoozeAt", 0L);
        if (at <= System.currentTimeMillis()) return;
        int id = o.optInt("id");
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(UPCOMING_CHANNEL_ID, ClockI18n.str(c, "ch_upcoming"), NotificationManager.IMPORTANCE_DEFAULT));
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(at);
        String until = fmtClock(c, k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE));
        String orig = fmtClock(c, o.optInt("hour"), o.optInt("minute"));
        String label = o.optString("label", "");
        PendingIntent openApp = PendingIntent.getActivity(c, 2000 + id, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent skipPi = PendingIntent.getBroadcast(c, 3000 + id,
                new Intent(c, AlarmReceiver.class).setAction(ACTION_SKIP).putExtra("id", id),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder nb = new NotificationCompat.Builder(c, UPCOMING_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_clock)
                .setContentTitle(ClockI18n.snoozedUntil(c, until))
                .setContentText(label.isEmpty() ? orig : orig + " · " + label)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(openApp)
                .setAutoCancel(false)
                .addAction(0, ClockI18n.str(c, "skip"), skipPi);
        try { nm.notify(2000 + id, nb.build()); } catch (SecurityException ignored) {}
    }
    private static android.service.notification.StatusBarNotification findActiveNotification(NotificationManager nm, int notifId) {
        if (nm == null) return null;
        try {
            android.service.notification.StatusBarNotification[] list = nm.getActiveNotifications();
            if (list == null) return null;
            for (android.service.notification.StatusBarNotification sbn : list) {
                if (sbn != null && sbn.getId() == notifId) return sbn;
            }
        } catch (Throwable ignored) {}
        return null;
    }
    static void showUpcomingNotification(Context c, JSONObject o) {
        showUpcomingNotification(c, o, false);
    }
    static void showUpcomingNotification(Context c, JSONObject o, boolean force) {
        if (o == null || !o.optBoolean("enabled", true)) return;
        int id = o.optInt("id");
        int notifId = 2000 + id;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        String timeStr = fmtClock(c, o.optInt("hour"), o.optInt("minute"));
        String label = o.optString("label", "");
        String text = label.isEmpty() ? timeStr : timeStr + " · " + label;
        if (!force) {
            android.service.notification.StatusBarNotification active = findActiveNotification(nm, notifId);
            if (active != null && active.getNotification() != null && active.getNotification().extras != null) {
                android.os.Bundle ex = active.getNotification().extras;
                if (ex.getBoolean("is_upcoming", false) && text.equals(ex.getString("upcoming_text", ""))) {
                    // Thông báo vẫn đang hiện trên thanh trạng thái với đúng nội dung -> không báo lại
                    return;
                }
            }
        }
        NotificationChannel ch = new NotificationChannel(UPCOMING_CHANNEL_ID, ClockI18n.str(c, "ch_upcoming"), NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(ch);
        PendingIntent openApp = PendingIntent.getActivity(c, notifId, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent skipPi = PendingIntent.getBroadcast(c, 3000 + id,
                new Intent(c, AlarmReceiver.class).setAction(ACTION_SKIP).putExtra("id", id),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        android.os.Bundle extras = new android.os.Bundle();
        extras.putBoolean("is_upcoming", true);
        extras.putString("upcoming_text", text);
        NotificationCompat.Builder nb = new NotificationCompat.Builder(c, UPCOMING_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_clock)
                .setContentTitle(ClockI18n.str(c, "upcoming_title"))
                .setContentText(text)
                .setExtras(extras)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOnlyAlertOnce(true)
                .setSilent(force)
                .setContentIntent(openApp)
                .setAutoCancel(false)
                .addAction(0, ClockI18n.str(c, "skip"), skipPi);
        try { nm.notify(notifId, nb.build()); } catch (SecurityException ignored) {}
    }
    static void cancelUpcomingNotification(Context c, int id) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(2000 + id);
    }
    private static boolean hasDateRange(JSONObject o) {
        if (o == null) return false;
        String s = o.optString("startDate", "").trim();
        String e = o.optString("endDate", "").trim();
        return !s.isEmpty() || !e.isEmpty();
    }
    private static String dateKey(Calendar k) {
        return String.format(java.util.Locale.US, "%04d-%02d-%02d",
                k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH));
    }
    /** days: bitmask, bit 0 = Thứ 2 .. bit 6 = Chủ nhật; 0 = kêu một lần (hoặc mỗi ngày trong [startDate, endDate]). */
    static long nextTrigger(JSONObject o, long now) {
        int days = o.optInt("days");
        // Báo thức 1 lần không có dải ngày đang hoãn: chỉ còn lần hoãn, không hẹn lại ngày mai
        if (days == 0 && !hasDateRange(o) && o.optLong("snoozeAt", 0L) > now) return -1;
        long skipUntil = o.optLong("skipUntil", 0L);
        String startDate = o.optString("startDate", "").trim();
        String endDate = o.optString("endDate", "").trim();
        for (int off = 0; off < 800; off++) {
            Calendar k = Calendar.getInstance();
            k.setTimeInMillis(now);
            k.add(Calendar.DAY_OF_MONTH, off);
            k.set(Calendar.HOUR_OF_DAY, o.optInt("hour"));
            k.set(Calendar.MINUTE, o.optInt("minute"));
            k.set(Calendar.SECOND, 0);
            k.set(Calendar.MILLISECOND, 0);
            String dk = dateKey(k);
            if (!startDate.isEmpty() && dk.compareTo(startDate) < 0) continue;
            if (!endDate.isEmpty() && dk.compareTo(endDate) > 0) break;
            if (k.getTimeInMillis() <= now) continue;
            if (skipUntil > 0L && k.getTimeInMillis() < skipUntil) continue;
            if (days == 0) return k.getTimeInMillis();
            int bit = (k.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            if ((days & (1 << bit)) == 0) continue;
            return k.getTimeInMillis();
        }
        return -1;
    }
    private static PendingIntent pending(Context c, int id, boolean snooze) {
        Intent i = new Intent(c, AlarmReceiver.class).putExtra("id", id).putExtra("snooze", snooze);
        return PendingIntent.getBroadcast(c, id * 2 + (snooze ? 1 : 0), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent pendingUpcoming(Context c, int id) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACTION_UPCOMING).putExtra("id", id);
        return PendingIntent.getBroadcast(c, 4000 + id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    private static void set(Context c, int id, boolean snooze, long at) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        try { am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pending(c, id, snooze)); }
        catch (SecurityException e) { android.util.Log.e("Clock", "exact alarm denied", e); }
    }

    /** Giờ theo chế độ 12/24 giờ của máy; 12 giờ thì buổi chiều thêm PM. */
    static String fmtClock(Context c, int h, int m) {
        if (android.text.format.DateFormat.is24HourFormat(c)) return String.format(java.util.Locale.US, "%02d:%02d", h, m);
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return String.format(java.util.Locale.US, "%d:%02d", h12, m) + (h >= 12 ? " " + ClockI18n.pmLabel(c) : "");
    }
}
