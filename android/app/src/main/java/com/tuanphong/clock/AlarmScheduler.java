package com.tuanphong.clock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;

/** Nguồn sự thật duy nhất của báo thức. Lưu ở device-protected storage để đọc được trước khi mở khóa. */
final class AlarmScheduler {
    static final long SNOOZE_MS = 10 * 60_000L;

    private static SharedPreferences prefs(Context c) {
        return c.createDeviceProtectedStorageContext().getSharedPreferences("alarms", Context.MODE_PRIVATE);
    }
    static synchronized JSONArray all(Context c) {
        try { return new JSONArray(prefs(c).getString("list", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    private static void store(Context c, JSONArray a) {
        prefs(c).edit().putString("list", a.toString()).commit();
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
        boolean found = false;
        for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).getInt("id") == id) { a.put(i, in); found = true; }
        if (!found) a.put(in);
        store(c, a);
        schedule(c, in);
    }
    static synchronized void delete(Context c, int id) {
        JSONArray a = all(c), out = new JSONArray();
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optInt("id") != id) out.put(a.optJSONObject(i));
        store(c, out);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(pending(c, id, false));
        am.cancel(pending(c, id, true));
    }
    static synchronized void fired(Context c, int id, boolean snooze) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o.optInt("id") != id) continue;
            try {
                if (snooze) o.remove("snoozeAt");
                else if (o.optInt("days") == 0) o.put("enabled", false);
            } catch (Exception ignored) {}
            store(c, a);
            if (!snooze) schedule(c, o);
        }
    }
    static synchronized void snooze(Context c, int id) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o.optInt("id") != id) continue;
            long at = System.currentTimeMillis() + SNOOZE_MS;
            try { o.put("snoozeAt", at); } catch (Exception ignored) {}
            store(c, a);
            set(c, id, true, at);
        }
    }
    static synchronized void rescheduleAll(Context c) {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            schedule(c, o);
            long s = o.optLong("snoozeAt");
            if (s > 0) set(c, o.optInt("id"), true, Math.max(s, System.currentTimeMillis() + 2000));
        }
    }
    private static void schedule(Context c, JSONObject o) {
        int id = o.optInt("id");
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(pending(c, id, false));
        if (!o.optBoolean("enabled", true)) { am.cancel(pending(c, id, true)); return; }
        long t = nextTrigger(o, System.currentTimeMillis());
        if (t > 0) set(c, id, false, t);
    }
    /** days: bitmask, bit 0 = Thứ 2 .. bit 6 = Chủ nhật; 0 = kêu một lần. */
    static long nextTrigger(JSONObject o, long now) {
        int days = o.optInt("days");
        for (int off = 0; off < 400; off++) {
            Calendar k = Calendar.getInstance();
            k.setTimeInMillis(now);
            k.add(Calendar.DAY_OF_MONTH, off);
            k.set(Calendar.HOUR_OF_DAY, o.optInt("hour"));
            k.set(Calendar.MINUTE, o.optInt("minute"));
            k.set(Calendar.SECOND, 0);
            k.set(Calendar.MILLISECOND, 0);
            if (k.getTimeInMillis() <= now) continue;
            if (days == 0) return k.getTimeInMillis();
            int bit = (k.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            if ((days & (1 << bit)) == 0) continue;
            if (o.optBoolean("skipHolidays") && Holidays.isHoliday(k)) continue;
            return k.getTimeInMillis();
        }
        return -1;
    }
    private static PendingIntent pending(Context c, int id, boolean snooze) {
        Intent i = new Intent(c, AlarmReceiver.class).putExtra("id", id).putExtra("snooze", snooze);
        return PendingIntent.getBroadcast(c, id * 2 + (snooze ? 1 : 0), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    private static void set(Context c, int id, boolean snooze, long at) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        try { am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pending(c, id, snooze)); }
        catch (SecurityException e) { android.util.Log.e("Clock", "exact alarm denied", e); }
    }
}
