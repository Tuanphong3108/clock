package com.tuanphong.clock;

import android.app.Activity;
import android.app.VoiceInteractor;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.AlarmClock;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Xử lý các Intent chuẩn AlarmClock (Gemini / Google Assistant / Routines / Tasker).
 */
public class AlarmClockIntentActivity extends Activity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = getIntent();
        String action = intent == null ? null : intent.getAction();
        boolean skipUi = intent != null && intent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false);

        if (AlarmClock.ACTION_SET_ALARM.equals(action)) {
            handleSetAlarm(intent, skipUi);
        } else if (AlarmClock.ACTION_SET_TIMER.equals(action)) {
            handleSetTimer(intent, skipUi);
        } else if (AlarmClock.ACTION_DISMISS_ALARM.equals(action)) {
            handleDismissAlarm(intent, skipUi);
        } else if (AlarmClock.ACTION_SNOOZE_ALARM.equals(action)) {
            handleSnoozeAlarm(intent);
        } else if (AlarmClock.ACTION_DISMISS_TIMER.equals(action)) {
            handleDismissTimer(intent);
        }
        finish();
    }

    private void handleSetAlarm(Intent intent, boolean skipUi) {
        boolean hasHour = intent.hasExtra(AlarmClock.EXTRA_HOUR);
        if (!hasHour) {
            openMainTab("alarm");
            return;
        }
        int hour = Math.max(0, Math.min(23, intent.getIntExtra(AlarmClock.EXTRA_HOUR, 0)));
        int minute = Math.max(0, Math.min(59, intent.getIntExtra(AlarmClock.EXTRA_MINUTES, 0)));
        String message = intent.getStringExtra(AlarmClock.EXTRA_MESSAGE);
        if (message == null) message = "";
        String label = message.trim();
        boolean vibrate = intent.getBooleanExtra(AlarmClock.EXTRA_VIBRATE, true);
        String ringtone = intent.getStringExtra(AlarmClock.EXTRA_RINGTONE);
        String sound = AlarmClock.VALUE_RINGTONE_SILENT.equals(ringtone) ? "silent" : "default";
        int daysMask = parseDaysMask(intent.getIntegerArrayListExtra(AlarmClock.EXTRA_DAYS));

        try {
            // Theo chuẩn AlarmClock: nếu đã có báo thức trùng giờ/phút/lặp/nhãn thì bật lại thay vì tạo trùng
            JSONArray existing = AlarmScheduler.all(this);
            int reuseId = 0;
            JSONObject alarm = null;
            for (int i = 0; i < existing.length(); i++) {
                JSONObject o = existing.optJSONObject(i);
                if (o == null) continue;
                if (o.optInt("hour") == hour && o.optInt("minute") == minute
                        && o.optInt("days") == daysMask
                        && label.equalsIgnoreCase(o.optString("label", "").trim())) {
                    reuseId = o.optInt("id", 0);
                    alarm = o;
                    break;
                }
            }
            if (alarm == null) {
                alarm = new JSONObject();
                alarm.put("id", 0);
                alarm.put("hour", hour);
                alarm.put("minute", minute);
                alarm.put("days", daysMask);
                alarm.put("label", label);
                alarm.put("isWakeup", false);
            } else {
                alarm.put("id", reuseId);
            }
            alarm.put("sound", sound);
            alarm.put("vibrate", vibrate);
            alarm.put("enabled", true);
            AlarmScheduler.save(this, alarm.toString());
            sendBroadcast(new Intent(AlarmScheduler.ACTION_CHANGED).setPackage(getPackageName()));
            completeVoice(String.format(Locale.getDefault(), "Đã đặt báo thức lúc %02d:%02d", hour, minute));
        } catch (Exception ignored) {}

        if (!skipUi) openMainTab("alarm");
    }

    private void handleSetTimer(Intent intent, boolean skipUi) {
        int seconds = intent.getIntExtra(AlarmClock.EXTRA_LENGTH, 0);
        if (seconds <= 0) {
            openMainTab("timer");
            return;
        }
        seconds = Math.min(seconds, 86400);
        String message = intent.getStringExtra(AlarmClock.EXTRA_MESSAGE);
        String label = (message == null || message.trim().isEmpty())
                ? (seconds >= 3600 ? "Hẹn giờ " + Math.round(seconds / 3600f) + " giờ"
                : (seconds >= 60 ? "Bộ hẹn giờ " + Math.round(seconds / 60f) + " phút"
                : "Bộ hẹn giờ " + seconds + " giây"))
                : message.trim();
        long durMs = seconds * 1000L;
        long now = System.currentTimeMillis();

        try {
            JSONArray arr = new JSONArray(LiveStateStore.getTimersJson(this));
            int nextId = 1;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item != null) nextId = Math.max(nextId, item.optInt("id", 0) + 1);
            }
            JSONObject t = new JSONObject();
            t.put("id", nextId);
            t.put("label", label);
            t.put("origMs", durMs);
            t.put("totalMs", durMs);
            t.put("remMs", durMs);
            t.put("running", true);
            t.put("expired", false);
            t.put("endAt", now + durMs);
            arr.put(t);
            LiveStateStore.saveTimersJson(this, arr.toString());
            MainActivity.notifyWebLiveSync();
            completeVoice("Đã bắt đầu hẹn giờ " + label);
        } catch (Exception ignored) {}

        if (!skipUi) openMainTab("timer");
    }

    private void handleDismissAlarm(Intent intent, boolean skipUi) {
        try {
            startService(new Intent(this, RingService.class).setAction(RingService.STOP));
        } catch (Exception ignored) {}

        JSONArray arr = AlarmScheduler.all(this);
        Uri data = intent.getData();
        String mode = intent.getStringExtra(AlarmClock.EXTRA_ALARM_SEARCH_MODE);

        // 1. Khớp theo Data URI (clock://alarm/<id>)
        if (data != null && "alarm".equals(data.getHost())) {
            int targetId = parseUriId(data);
            if (targetId > 0) {
                AlarmScheduler.skipNext(this, targetId);
                completeVoice("Đã tắt báo thức");
                return;
            }
        }

        List<Integer> matched = new ArrayList<>();
        long now = System.currentTimeMillis();

        if (AlarmClock.ALARM_SEARCH_MODE_ALL.equals(mode)) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && o.optBoolean("enabled", true)) matched.add(o.optInt("id", -1));
            }
        } else if (AlarmClock.ALARM_SEARCH_MODE_NEXT.equals(mode)) {
            long bestAt = Long.MAX_VALUE;
            int bestId = -1;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null || !o.optBoolean("enabled", true)) continue;
                long t = AlarmScheduler.nextTrigger(o, now);
                if (t > now && t < bestAt) {
                    bestAt = t;
                    bestId = o.optInt("id", -1);
                }
            }
            if (bestId > 0) matched.add(bestId);
        } else if (AlarmClock.ALARM_SEARCH_MODE_TIME.equals(mode)) {
            boolean hasHour = intent.hasExtra(AlarmClock.EXTRA_HOUR);
            boolean hasMin = intent.hasExtra(AlarmClock.EXTRA_MINUTES);
            if (hasHour || hasMin) {
                int qHour = intent.getIntExtra(AlarmClock.EXTRA_HOUR, -1);
                int qMin = intent.getIntExtra(AlarmClock.EXTRA_MINUTES, 0);
                boolean hasPm = intent.hasExtra(AlarmClock.EXTRA_IS_PM);
                boolean isPm = intent.getBooleanExtra(AlarmClock.EXTRA_IS_PM, false);
                if (hasHour && hasPm) {
                    if (isPm && qHour < 12) qHour += 12;
                    else if (!isPm && qHour == 12) qHour = 0;
                }
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null || !o.optBoolean("enabled", true)) continue;
                    int ah = o.optInt("hour");
                    int am = o.optInt("minute");
                    boolean hourOk = !hasHour || (hasPm ? ah == qHour : (ah == qHour || (qHour <= 12 && ah % 12 == qHour % 12)));
                    boolean minOk = !hasMin || am == qMin;
                    if (hourOk && minOk) matched.add(o.optInt("id", -1));
                }
            }
        } else if (AlarmClock.ALARM_SEARCH_MODE_LABEL.equals(mode)) {
            String qLabel = intent.getStringExtra(AlarmClock.EXTRA_MESSAGE);
            String needle = qLabel == null ? "" : qLabel.trim().toLowerCase(Locale.getDefault());
            if (!needle.isEmpty()) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null || !o.optBoolean("enabled", true)) continue;
                    String lbl = o.optString("label", "").trim().toLowerCase(Locale.getDefault());
                    if (lbl.contains(needle)) matched.add(o.optInt("id", -1));
                }
            }
        } else {
            // Không truyền search mode: theo chuẩn Android, nếu chỉ có duy nhất 1 báo thức đang bật thì tắt luôn
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && o.optBoolean("enabled", true)) matched.add(o.optInt("id", -1));
            }
            if (matched.size() > 1 && !skipUi) {
                openMainTab("alarm");
                completeVoice("Có nhiều báo thức đang bật, vui lòng chọn báo thức cần tắt");
                return;
            }
        }

        if (matched.isEmpty()) {
            if (!skipUi) openMainTab("alarm");
            completeVoice("Không tìm thấy báo thức phù hợp");
            return;
        }
        if (matched.size() > 1 && !AlarmClock.ALARM_SEARCH_MODE_ALL.equals(mode)) {
            openMainTab("alarm");
            completeVoice("Có nhiều báo thức khớp, vui lòng chọn trên màn hình");
            return;
        }
        for (int id : matched) {
            if (id > 0) AlarmScheduler.skipNext(this, id);
        }
        completeVoice(AlarmClock.ALARM_SEARCH_MODE_ALL.equals(mode) ? "Đã tắt tất cả báo thức" : "Đã tắt báo thức");
    }

    private void handleSnoozeAlarm(Intent intent) {
        int customMin = intent.getIntExtra(AlarmClock.EXTRA_ALARM_SNOOZE_DURATION, -1);
        Intent svc = new Intent(this, RingService.class).setAction(RingService.SNOOZE);
        if (customMin >= 1 && customMin <= 60) {
            svc.putExtra(AlarmClock.EXTRA_ALARM_SNOOZE_DURATION, customMin);
        }
        try { startService(svc); } catch (Exception ignored) {}
        completeVoice(customMin >= 1 ? "Đã hoãn báo thức " + customMin + " phút" : "Đã hoãn báo thức");
    }

    private void handleDismissTimer(Intent intent) {
        try {
            startService(new Intent(this, RingService.class).setAction(RingService.STOP));
        } catch (Exception ignored) {}
        sendBroadcast(new Intent(RingActivity.TIMER_STOP).setPackage(getPackageName()));

        Uri data = intent.getData();
        int targetId = (data != null && "timer".equals(data.getHost())) ? parseUriId(data) : -1;

        try {
            JSONArray arr = new JSONArray(LiveStateStore.getTimersJson(this));
            boolean changed = false;
            if (targetId > 0) {
                JSONArray next = new JSONArray();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject t = arr.optJSONObject(i);
                    if (t == null) continue;
                    if (t.optInt("id", -1) == targetId) {
                        changed = true;
                        continue;
                    }
                    next.put(t);
                }
                arr = next;
            } else {
                // Theo chuẩn AlarmClock: không có Data URI -> tắt tất cả hẹn giờ đã hết
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject t = arr.optJSONObject(i);
                    if (t != null && t.optBoolean("expired", false)) {
                        long origMs = Math.max(0L, t.optLong("origMs", 0L));
                        t.put("expired", false);
                        t.put("running", false);
                        t.put("totalMs", origMs);
                        t.put("remMs", origMs);
                        t.put("endAt", 0L);
                        changed = true;
                    }
                }
            }
            if (changed) {
                LiveStateStore.saveTimersJson(this, arr.toString());
                MainActivity.notifyWebLiveSync();
            }
        } catch (Exception ignored) {}
        completeVoice("Đã tắt hẹn giờ");
    }

    private int parseUriId(Uri data) {
        try {
            String seg = data.getLastPathSegment();
            return seg == null ? -1 : Integer.parseInt(seg);
        } catch (Exception e) {
            return -1;
        }
    }

    private int parseDaysMask(ArrayList<Integer> days) {
        if (days == null || days.isEmpty()) return 0;
        int mask = 0;
        for (Integer d : days) {
            if (d == null) continue;
            // AlarmScheduler: bit 0 = Thứ 2 .. bit 6 = Chủ nhật
            int bit = -1;
            switch (d) {
                case Calendar.MONDAY: bit = 0; break;
                case Calendar.TUESDAY: bit = 1; break;
                case Calendar.WEDNESDAY: bit = 2; break;
                case Calendar.THURSDAY: bit = 3; break;
                case Calendar.FRIDAY: bit = 4; break;
                case Calendar.SATURDAY: bit = 5; break;
                case Calendar.SUNDAY: bit = 6; break;
            }
            if (bit >= 0) mask |= (1 << bit);
        }
        return mask;
    }

    private void openMainTab(String tab) {
        Intent i = new Intent(this, MainActivity.class)
                .putExtra("open_tab", tab)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        try { startActivity(i); } catch (Exception ignored) {}
    }

    private void completeVoice(String message) {
        if (Build.VERSION.SDK_INT >= 23 && isVoiceInteraction()) {
            try {
                VoiceInteractor vi = getVoiceInteractor();
                if (vi != null) {
                    vi.submitRequest(new VoiceInteractor.CompleteVoiceRequest(
                            new VoiceInteractor.Prompt(message), null));
                }
            } catch (Exception ignored) {}
        }
    }
}
