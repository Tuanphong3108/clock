package com.tuanphong.clock;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Locale;

/**
 * Centralized localization helper for Android notifications and channels.
 * Supported languages: vi, en, ja, zh-CN, zh-TW, ko (with "system" auto-detection).
 */
final class ClockI18n {
    private ClockI18n() {}

    static String normalizeLang(String raw) {
        if (raw == null) return "";
        String s = raw.trim().replace('_', '-').toLowerCase(Locale.US);
        if ("vi".equals(s) || "en".equals(s) || "ja".equals(s) || "ko".equals(s)) return s;
        if (s.startsWith("zh")) {
            if (s.contains("hant") || s.contains("-tw") || s.contains("-hk") || s.contains("-mo")) {
                return "zh-TW";
            }
            return "zh-CN";
        }
        return "";
    }

    /** Nhãn buổi chiều theo ngôn ngữ ứng dụng (chế độ 12 giờ). */
    static String pmLabel(Context c) {
        switch (resolveLang(c)) {
            case "vi": return "CH";
            case "ja": return "午後";
            case "zh-CN": case "zh-TW": return "下午";
            case "ko": return "오후";
            default: return "PM";
        }
    }

    static String resolveLang(Context c) {
        String mode = "system";
        try {
            mode = AlarmScheduler.getSettings(c).optString("language", "system").trim();
        } catch (Exception ignored) {}
        String norm = normalizeLang(mode);
        if (!norm.isEmpty()) return norm;
        String sys = getSystemLanguage();
        String normSys = normalizeLang(sys);
        return normSys.isEmpty() ? "en" : normSys;
    }

    static String getSystemLanguage() {
        try {
            Locale loc = Locale.getDefault();
            String lang = loc.getLanguage();
            if (lang != null) {
                String l = lang.toLowerCase(Locale.US);
                if (l.startsWith("vi")) return "vi";
                if (l.startsWith("ja")) return "ja";
                if (l.startsWith("zh")) {
                    String script = loc.getScript();
                    String country = loc.getCountry();
                    if ("Hant".equalsIgnoreCase(script)
                            || "TW".equalsIgnoreCase(country)
                            || "HK".equalsIgnoreCase(country)
                            || "MO".equalsIgnoreCase(country)) {
                        return "zh-TW";
                    }
                    return "zh-CN";
                }
                if (l.startsWith("ko")) return "ko";
                if (l.startsWith("en")) return "en";
            }
        } catch (Exception ignored) {}
        return "en";
    }

    static String str(Context c, String key) {
        String lang = resolveLang(c);
        switch (lang) {
            case "vi": return vi(key);
            case "ja": return ja(key);
            case "zh-CN":
            case "zh": return zh(key);
            case "zh-TW": return zhTw(key);
            case "ko": return ko(key);
            default:   return en(key);
        }
    }

    static String snoozedUntil(Context c, String time) {
        return String.format(Locale.US, str(c, "snoozed_until"), time);
    }

    static String missedBody(Context c, int mins, String label) {
        String base = String.format(Locale.US, str(c, "missed_body"), mins);
        if (label != null && !label.isEmpty()) return base + " (" + label + ")";
        return base;
    }

    private static String vi(String k) {
        switch (k) {
            case "ch_ring": return "Báo thức";
            case "ch_upcoming": return "Chuông báo sắp tới";
            case "ch_live": return "Cảnh báo trực tiếp (Hẹn giờ & Bấm giờ)";
            case "ch_live_desc": return "Hiển thị trực tiếp bộ đếm giờ và bấm giờ đang chạy";
            case "alarm": return "Báo thức";
            case "timer": return "Hẹn giờ";
            case "timer_done": return "Hết giờ hẹn!";
            case "ringing_n": return "%d chuông đang kêu";
            case "stopwatch": return "Bấm giờ";
            case "running": return "Đang chạy";
            case "counting_down": return "Đang đếm ngược";
            case "paused": return "Tạm dừng";
            case "upcoming_title": return "Chuông báo sắp tới";
            case "snoozed_until": return "Hoãn đến %s";
            case "skip": return "Bỏ qua";
            case "stop": return "Dừng";
            case "dismiss": return "Tắt";
            case "snooze": return "Báo lại";
            case "pause": return "Tạm dừng";
            case "resume": return "Tiếp tục";
            case "reset": return "Đặt lại";
            case "missed_title": return "Đã bỏ qua chuông báo";
            case "missed_body": return "Đã bỏ qua chuông báo do kêu quá %d phút";
            case "silent": return "Im lặng";
            case "unknown_artist": return "Chưa biết tác giả";
            default: return k;
        }
    }

    private static String en(String k) {
        switch (k) {
            case "ch_ring": return "Alarm";
            case "ch_upcoming": return "Upcoming alarms";
            case "ch_live": return "Live updates (Timer & Stopwatch)";
            case "ch_live_desc": return "Shows running timers and stopwatch live";
            case "alarm": return "Alarm";
            case "timer": return "Timer";
            case "timer_done": return "Time's up!";
            case "ringing_n": return "%d alarms ringing";
            case "stopwatch": return "Stopwatch";
            case "running": return "Running";
            case "counting_down": return "Counting down";
            case "paused": return "Paused";
            case "upcoming_title": return "Upcoming alarm";
            case "snoozed_until": return "Snoozed until %s";
            case "skip": return "Dismiss";
            case "stop": return "Stop";
            case "dismiss": return "Dismiss";
            case "snooze": return "Snooze";
            case "pause": return "Pause";
            case "resume": return "Resume";
            case "reset": return "Reset";
            case "missed_title": return "Missed alarm";
            case "missed_body": return "Alarm dismissed after ringing for %d min";
            case "silent": return "Silent";
            case "unknown_artist": return "Unknown artist";
            default: return k;
        }
    }

    private static String ja(String k) {
        switch (k) {
            case "ch_ring": return "アラーム";
            case "ch_upcoming": return "今後のアラーム";
            case "ch_live": return "ライブ更新（タイマー・ストップウォッチ）";
            case "ch_live_desc": return "実行中のタイマーとストップウォッチを表示します";
            case "alarm": return "アラーム";
            case "timer": return "タイマー";
            case "timer_done": return "時間です！";
            case "ringing_n": return "%d件が鳴っています";
            case "stopwatch": return "ストップウォッチ";
            case "running": return "計測中";
            case "counting_down": return "カウントダウン中";
            case "paused": return "一時停止";
            case "upcoming_title": return "まもなくアラーム";
            case "snoozed_until": return "%s までスヌーズ";
            case "skip": return "スキップ";
            case "stop": return "停止";
            case "dismiss": return "閉じる";
            case "snooze": return "スヌーズ";
            case "pause": return "一時停止";
            case "resume": return "再開";
            case "reset": return "リセット";
            case "missed_title": return "不在アラーム";
            case "missed_body": return "%d 分間鳴ったためアラームを停止しました";
            case "silent": return "サイレント";
            case "unknown_artist": return "アーティスト不明";
            default: return k;
        }
    }

    private static String zh(String k) {
        switch (k) {
            case "ch_ring": return "闹钟";
            case "ch_upcoming": return "即将响铃的闹钟";
            case "ch_live": return "实时提醒（计时器与秒表）";
            case "ch_live_desc": return "实时显示正在运行的计时器和秒表";
            case "alarm": return "闹钟";
            case "timer": return "计时器";
            case "timer_done": return "时间到！";
            case "ringing_n": return "%d 个提醒正在响";
            case "stopwatch": return "秒表";
            case "running": return "正在运行";
            case "counting_down": return "正在倒计时";
            case "paused": return "已暂停";
            case "upcoming_title": return "即将响铃的闹钟";
            case "snoozed_until": return "已延后至 %s";
            case "skip": return "跳过";
            case "stop": return "停止";
            case "dismiss": return "关闭";
            case "snooze": return "稍后提醒";
            case "pause": return "暂停";
            case "resume": return "继续";
            case "reset": return "重置";
            case "missed_title": return "错过的闹钟";
            case "missed_body": return "闹钟响铃超过 %d 分钟已自动停止";
            case "silent": return "静音";
            case "unknown_artist": return "未知作者";
            default: return k;
        }
    }

    private static String zhTw(String k) {
        switch (k) {
            case "ch_ring": return "鬧鐘";
            case "ch_upcoming": return "即將響鈴的鬧鐘";
            case "ch_live": return "即時提醒（計時器與碼錶）";
            case "ch_live_desc": return "即時顯示正在執行的計時器和碼錶";
            case "alarm": return "鬧鐘";
            case "timer": return "計時器";
            case "timer_done": return "時間到！";
            case "ringing_n": return "%d 個提醒正在響";
            case "stopwatch": return "碼錶";
            case "running": return "執行中";
            case "counting_down": return "倒數計時中";
            case "paused": return "已暫停";
            case "upcoming_title": return "即將響鈴的鬧鐘";
            case "snoozed_until": return "已延後至 %s";
            case "skip": return "略過";
            case "stop": return "停止";
            case "dismiss": return "關閉";
            case "snooze": return "稍後提醒";
            case "pause": return "暫停";
            case "resume": return "繼續";
            case "reset": return "重設";
            case "missed_title": return "錯過的鬧鐘";
            case "missed_body": return "鬧鐘響鈴超過 %d 分鐘已自動停止";
            case "silent": return "靜音";
            case "unknown_artist": return "未知作者";
            default: return k;
        }
    }

    private static String ko(String k) {
        switch (k) {
            case "ch_ring": return "알람";
            case "ch_upcoming": return "예정된 알람";
            case "ch_live": return "실시간 알림 (타이머 및 스톱워치)";
            case "ch_live_desc": return "실행 중인 타이머와 스톱워치를 실시간으로 표시합니다";
            case "alarm": return "알람";
            case "timer": return "타이머";
            case "timer_done": return "시간 종료!";
            case "ringing_n": return "%d개 울리는 중";
            case "stopwatch": return "스톱워치";
            case "running": return "실행 중";
            case "counting_down": return "카운트다운 중";
            case "paused": return "일시정지됨";
            case "upcoming_title": return "곧 울릴 알람";
            case "snoozed_until": return "%s까지 다시 알림";
            case "skip": return "건너뛰기";
            case "stop": return "중지";
            case "dismiss": return "해제";
            case "snooze": return "다시 알림";
            case "pause": return "일시정지";
            case "resume": return "계속";
            case "reset": return "초기화";
            case "missed_title": return "놓친 알람";
            case "missed_body": return "알람이 %d분 동안 울려 자동 중지되었습니다";
            case "silent": return "무음";
            case "unknown_artist": return "알 수 없는 아티스트";
            default: return k;
        }
    }

    /** Re-creates channels with updated language and refreshes active notifications immediately. */
    static void refreshAllNotifications(Context c) {
        try {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(new NotificationChannel(
                        "ring", str(c, "ch_ring"), NotificationManager.IMPORTANCE_HIGH));
                nm.createNotificationChannel(new NotificationChannel(
                        AlarmScheduler.UPCOMING_CHANNEL_ID, str(c, "ch_upcoming"), NotificationManager.IMPORTANCE_DEFAULT));
            }
            LiveStateStore.ensureLiveChannel(c);
            long now = System.currentTimeMillis();
            JSONArray alarms = AlarmScheduler.all(c);
            for (int i = 0; i < alarms.length(); i++) {
                JSONObject a = alarms.optJSONObject(i);
                if (a == null || !a.optBoolean("enabled", true)) continue;
                if (a.optLong("snoozeAt", 0L) > now) {
                    AlarmScheduler.showSnoozeNotification(c, a);
                } else {
                    long t = AlarmScheduler.nextTrigger(a, now);
                    if (t > 0 && (t - AlarmScheduler.UPCOMING_WINDOW_MS) <= now) {
                        AlarmScheduler.showUpcomingNotification(c, a, true);
                    }
                }
            }
            JSONArray timers = new JSONArray(LiveStateStore.getTimersJson(c));
            LiveStateStore.syncTimerNotifications(c, timers);
            JSONObject sw = new JSONObject(LiveStateStore.getStopwatchJson(c));
            LiveStateStore.syncStopwatchNotificationFromObj(c, sw);
        } catch (Exception ignored) {}
    }
}
