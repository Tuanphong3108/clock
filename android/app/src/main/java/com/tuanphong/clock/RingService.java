package com.tuanphong.clock;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.net.Uri;
import android.os.*;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import org.json.JSONObject;

public class RingService extends Service {
    static final String STOP = "stop", SNOOZE = "snooze", REPOST = "repost";
    static final String NOW_PLAYING = "com.tuanphong.clock.NOW_PLAYING";
    static volatile JSONObject lastNowPlaying;
    static volatile boolean isRingingTimer;
    private MediaPlayer player;
    private Vibrator vib;
    private PowerManager.WakeLock wake;
    private Notification lastRingNotif;
    private int id;
    private boolean isTimer;
    // Nhiều chuông/hẹn giờ cùng kêu: giữ danh sách (key -> nhãn), âm thanh của cái đầu tiên tiếp tục phát
    static class Item { boolean timer; int id; long endAt; String label; }
    static volatile int ringingCount;
    static final String NEXT = "com.tuanphong.clock.RING_NEXT";
    private final java.util.LinkedHashMap<String, Item> ringing = new java.util.LinkedHashMap<>();
    private static Item item(boolean timer, int id, long endAt, String label) {
        Item it = new Item(); it.timer = timer; it.id = id; it.endAt = endAt; it.label = label; return it;
    }
    private void syncCount() { ringingCount = ringing.size(); }
    /** Màn hình chuông tắt/báo lại riêng cái đang hiện; các chuông còn lại tiếp tục kêu và được hiện tiếp. */
    private void handleSingle(String act, Intent i) {
        String fk = ringing.keySet().iterator().next();
        Item front = ringing.remove(fk);
        if (STOP.equals(act) && front.timer) {
            LiveStateStore.stopExpiredTimers(this);
            MainActivity.notifyWebLiveSync();
            sendBroadcast(new Intent(RingActivity.TIMER_STOP).setPackage(getPackageName()));
        }
        if (SNOOZE.equals(act) && !front.timer && front.id > 0) {
            int customMin = i.getIntExtra(android.provider.AlarmClock.EXTRA_ALARM_SNOOZE_DURATION, -1);
            if (customMin >= 1 && customMin <= 60) AlarmScheduler.snooze(this, front.id, customMin * 60_000L);
            else AlarmScheduler.snooze(this, front.id);
        }
        Item next = ringing.values().iterator().next();
        isTimer = next.timer;
        id = next.id;
        isRingingTimer = isTimer;
        syncCount();
        postMultiNotification();
        sendBroadcast(new Intent(NEXT).setPackage(getPackageName())
                .putExtra("mode", next.timer ? "timer" : "alarm")
                .putExtra("id", next.id)
                .putExtra("endAt", next.endAt)
                .putExtra("label", next.label));
    }
    private boolean anyTimer() { for (String k : ringing.keySet()) if (k.startsWith("t")) return true; return false; }
    private final Handler h = new Handler(Looper.getMainLooper());
    private Runnable fadeRunnable;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        String act = i == null ? null : i.getAction();
        if (REPOST.equals(act)) {
            if (lastRingNotif != null && (player != null || vib != null || wake != null)) {
                NotificationManager m = getSystemService(NotificationManager.class);
                if (m != null) {
                    try { m.notify(1, lastRingNotif); } catch (SecurityException ignored) {}
                }
            }
            return START_NOT_STICKY;
        }
        if ((STOP.equals(act) || SNOOZE.equals(act)) && i.getBooleanExtra("single", false) && ringing.size() > 1) {
            handleSingle(act, i);
            return START_NOT_STICKY;
        }
        if (STOP.equals(act) || SNOOZE.equals(act)) {
            if (STOP.equals(act) && i.getBooleanExtra("onlyTimer", false) && !isTimer && !anyTimer()) {
                return START_NOT_STICKY;
            }
            boolean timerStop = isTimer || anyTimer() || "timer".equals(i.getStringExtra("mode"));
            if (STOP.equals(act) && timerStop) {
                LiveStateStore.stopExpiredTimers(this);
                MainActivity.notifyWebLiveSync();
                sendBroadcast(new Intent(RingActivity.TIMER_STOP).setPackage(getPackageName()));
            }
            if (SNOOZE.equals(act)) {
                // Báo lại tất cả báo thức đang kêu (kể cả cái kêu sau)
                for (String k : ringing.keySet()) {
                    if (k.startsWith("a") && !k.equals("a" + id)) {
                        try { AlarmScheduler.snooze(this, Integer.parseInt(k.substring(1))); } catch (Exception ignored) {}
                    }
                }
            }
            if (SNOOZE.equals(act) && id > 0) {
                int customMin = i.getIntExtra(android.provider.AlarmClock.EXTRA_ALARM_SNOOZE_DURATION, -1);
                if (customMin >= 1 && customMin <= 60) {
                    AlarmScheduler.snooze(this, id, customMin * 60_000L);
                } else {
                    AlarmScheduler.snooze(this, id);
                }
            }
            lastRingNotif = null;
            ringing.clear();
            syncCount();
            stopSelf();
            return START_NOT_STICKY;
        }
        // Có chuông khác đang kêu: gộp vào, không khởi động lại âm thanh
        if (!ringing.isEmpty() && i != null) {
            boolean t2 = "timer".equals(i.getStringExtra("mode"));
            int id2 = i.getIntExtra("id", 0);
            String key = t2 ? "t" + i.getLongExtra("endAt", 0) : "a" + id2;
            if (ringing.containsKey(key)) return START_REDELIVER_INTENT;
            String lb;
            if (t2) {
                lb = i.getStringExtra("label");
                if (lb == null || lb.isEmpty()) lb = ClockI18n.str(this, "timer_done");
            } else {
                JSONObject o2 = AlarmScheduler.get(this, id2);
                lb = o2 == null ? "" : o2.optString("label");
                if (lb.isEmpty()) lb = ClockI18n.str(this, "alarm");
            }
            ringing.put(key, item(t2, id2, t2 ? i.getLongExtra("endAt", 0) : 0, lb));
            syncCount();
            postMultiNotification();
            return START_REDELIVER_INTENT;
        }
        isTimer = i != null && "timer".equals(i.getStringExtra("mode"));
        isRingingTimer = isTimer;
        if (i != null) id = i.getIntExtra("id", 0);

        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel("ring", ClockI18n.str(this, "ch_ring"), NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        nm.createNotificationChannel(ch);

        String label;
        boolean shouldVibrate;
        String soundId;
        Intent fullIntent;

        JSONObject st = AlarmScheduler.getSettings(this);
        int fadeInSec;
        boolean shufflePref;
        if (isTimer) {
            label = i.getStringExtra("label");
            if (label == null || label.isEmpty()) label = ClockI18n.str(this, "timer_done");
            shouldVibrate = st.optBoolean("timerVibrate", true);
            soundId = st.optString("timerSound", "stock_oz");
            fadeInSec = st.optInt("timerFadeInSeconds", 0);
            shufflePref = st.has("timerShuffle") ? st.optBoolean("timerShuffle", false) : false;
            hasShufflePref = st.has("timerShuffle");
            long endAt = i.getLongExtra("endAt", System.currentTimeMillis());
            fullIntent = new Intent(this, RingActivity.class)
                    .putExtra("mode", "timer")
                    .putExtra("label", label)
                    .putExtra("endAt", endAt)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        } else {
            JSONObject o = AlarmScheduler.get(this, id);
            label = o == null ? "" : o.optString("label");
            shouldVibrate = o == null || o.optBoolean("vibrate", true);
            soundId = o == null ? "default" : o.optString("sound", "default");
            fadeInSec = st.optInt("fadeInSeconds", 0);
            hasShufflePref = o != null && o.has("shuffle");
            shufflePref = hasShufflePref && o.optBoolean("shuffle", false);
            fullIntent = new Intent(this, RingActivity.class)
                    .putExtra("id", id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        mpShufflePref = shufflePref;

        PendingIntent full = PendingIntent.getActivity(this, isTimer ? 999 : id, fullIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder nb = new NotificationCompat.Builder(this, "ring")
                .setSmallIcon(R.drawable.ic_clock)
                .setContentTitle(label.isEmpty() ? ClockI18n.str(this, isTimer ? "timer_done" : "alarm") : label)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setDeleteIntent(svc(REPOST))
                .setContentIntent(full)
                .setFullScreenIntent(full, true);
        if (isTimer) {
            nb.addAction(0, ClockI18n.str(this, "stop"), svc(STOP));
        } else {
            nb.addAction(0, ClockI18n.str(this, "snooze"), svc(SNOOZE)).addAction(0, ClockI18n.str(this, "dismiss"), svc(STOP));
        }
        ringing.clear();
        ringing.put(isTimer ? "t" + i.getLongExtra("endAt", 0) : "a" + id,
                item(isTimer, id, isTimer ? i.getLongExtra("endAt", 0) : 0, label.isEmpty() ? ClockI18n.str(this, isTimer ? "timer_done" : "alarm") : label));
        syncCount();
        Notification ringNotif = nb.build();
        ringNotif.flags |= Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR;
        lastRingNotif = ringNotif;
        ServiceCompat.startForeground(this, 1, ringNotif,
                Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED : 0);
        if (isTimer) LiveStateStore.diagTimer(this, "ring", System.currentTimeMillis());
        h.removeCallbacksAndMessages(null);
        fadeRunnable = null;
        startRinging(shouldVibrate, soundId, fadeInSec);
        int silenceMin = isTimer ? 15 : AlarmScheduler.getSilenceAfterMin(this);
        if (silenceMin > 0) {
            final boolean timerMode = isTimer;
            final int alarmId = id;
            final int mins = silenceMin;
            final String alarmTitle = label;
            h.postDelayed(() -> {
                if (!timerMode) {
                    NotificationManager m = getSystemService(NotificationManager.class);
                    if (m != null) {
                        NotificationChannel missCh = new NotificationChannel(
                                AlarmScheduler.UPCOMING_CHANNEL_ID, ClockI18n.str(this, "ch_upcoming"), NotificationManager.IMPORTANCE_DEFAULT);
                        m.createNotificationChannel(missCh);
                        PendingIntent openApp = MainActivity.openTab(this, 5000 + alarmId, "alarm");
                        String body = ClockI18n.missedBody(this, mins, alarmTitle);
                        NotificationCompat.Builder missNb = new NotificationCompat.Builder(this, AlarmScheduler.UPCOMING_CHANNEL_ID)
                                .setSmallIcon(R.drawable.ic_clock)
                                .setContentTitle(ClockI18n.str(this, "missed_title"))
                                .setContentText(body)
                                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                                .setCategory(NotificationCompat.CATEGORY_ALARM)
                                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                                .setAutoCancel(true)
                                .setContentIntent(openApp);
                        try { m.notify(5000 + alarmId, missNb.build()); } catch (SecurityException ignored) {}
                    }
                }
                stopSelf();
            }, silenceMin * 60_000L);
        }
        return START_REDELIVER_INTENT;
    }

    private void postMultiNotification() {
        boolean hasAlarm = false;
        for (String k : ringing.keySet()) if (k.startsWith("a")) hasAlarm = true;
        NotificationCompat.InboxStyle inbox = new NotificationCompat.InboxStyle();
        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        for (Item it : ringing.values()) labels.add(it.label);
        for (String lb : labels) inbox.addLine(lb);
        Intent open = new Intent(this, RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (isTimer) open.putExtra("mode", "timer"); else open.putExtra("id", id);
        PendingIntent full = PendingIntent.getActivity(this, 998, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder nb = new NotificationCompat.Builder(this, "ring")
                .setSmallIcon(R.drawable.ic_clock)
                .setContentTitle(ringing.size() == 1 ? labels.get(0)
                        : String.format(java.util.Locale.US, ClockI18n.str(this, "ringing_n"), ringing.size()))
                .setContentText(ringing.size() == 1 ? null : String.join(", ", labels))
                .setStyle(ringing.size() == 1 ? null : inbox)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setDeleteIntent(svc(REPOST))
                .setContentIntent(full)
                .setFullScreenIntent(full, true);
        if (hasAlarm) nb.addAction(0, ClockI18n.str(this, "snooze"), svc(SNOOZE));
        nb.addAction(0, ClockI18n.str(this, hasAlarm ? "dismiss" : "stop"), svc(STOP));
        Notification n = nb.build();
        n.flags |= Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR;
        lastRingNotif = n;
        NotificationManager m = getSystemService(NotificationManager.class);
        if (m != null) { try { m.notify(1, n); } catch (SecurityException ignored) {} }
    }

    private PendingIntent svc(String action) {
        Intent it = new Intent(this, RingService.class)
                .setAction(action)
                .putExtra("mode", isTimer ? "timer" : "alarm");
        return PendingIntent.getService(this, action.hashCode() + (isTimer ? 10 : 0), it,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void startRinging(boolean shouldVibrate, String soundId, int fadeInSec) {
        if (wake == null) {
            wake = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "clock:ring");
            wake.acquire(30 * 60_000L);
        }
        if (shouldVibrate && vib == null) {
            vib = getSystemService(Vibrator.class);
            vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 600, 500}, 0),
                    new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        }
        if (player != null) return;
        lastNowPlaying = null;
        if ("silent".equals(soundId)) {
            emitNowPlaying(false, ClockI18n.str(this, "silent"), "", "");
            return;
        }
        mpFade = fadeInSec;
        if (soundId != null && soundId.startsWith("custom_")) {
            String path = AlarmScheduler.getCustomSoundPath(this, soundId);
            if (path != null && new java.io.File(path).exists()) {
                MediaPlayer p = new MediaPlayer();
                try {
                    p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                    p.setDataSource(path);
                    p.setLooping(true);
                    p.prepare();
                    startWithFade(p, fadeInSec);
                    player = p;
                    SoundMeta.Meta cm = SoundMeta.read(this, soundId);
                    emitNowPlaying(false, SoundMeta.title(this, soundId, cm, customSoundName(soundId)),
                            SoundMeta.artistOrUnknown(this, cm.artist), "", cm.hasCover ? soundId : null);
                    return;
                } catch (Exception e) { p.release(); }
            }
        }
        if (soundId != null && soundId.startsWith("mp_")) { startMediaAsync(soundId, fadeInSec); return; }
        if (StockSounds.isStock(soundId)) {
            MediaPlayer p = new MediaPlayer();
            try {
                p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                StockSounds.setSource(this, p, soundId);
                p.setLooping(true);
                p.prepare();
                startWithFade(p, fadeInSec);
                player = p;
                emitNowPlaying(false, stockSoundName(soundId), "", "", SoundMeta.hasStockCover(this, soundId) ? soundId : null);
                return;
            } catch (Exception e) { p.release(); }
        }
        startDefaultRing();
    }

    // Chuông mặc định "kêu tạm" chạy ở luồng chính có thể xong SAU khi nhạc Media Player đã vào: lúc đó phải nhường, không ghi đè player
    private volatile boolean fallbackRunning;
    private volatile boolean mpTookOver;
    private synchronized boolean adoptPlayer(MediaPlayer p) {
        if (fallbackRunning && mpTookOver) { try { p.release(); } catch (Exception ignored) {} return false; }
        player = p;
        return true;
    }

    private void startDefaultRing() {
        if (fallbackRunning && mpTookOver) return;
        int fadeInSec = mpFade;
        MediaPlayer gone = player;
        player = null;
        if (gone != null) { try { gone.release(); } catch (Exception ignored) {} }
        Uri[] tries = { RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM),
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) };
        for (Uri u : tries) {
            if (u == null) continue;
            MediaPlayer p = new MediaPlayer();
            try {
                p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                p.setDataSource(this, u);
                p.setLooping(true);
                p.prepare();
                startWithFade(p, fadeInSec);
                if (!adoptPlayer(p)) return;
                String title = "Chuông mặc định";
                try {
                    Ringtone rt = RingtoneManager.getRingtone(this, u);
                    if (rt != null) {
                        String t = rt.getTitle(this);
                        if (t != null && !t.trim().isEmpty()) title = t.trim();
                    }
                } catch (Exception ignored) {}
                SoundMeta.Meta dm = SoundMeta.read(this, "default");
                if (!dm.title.isEmpty()) title = dm.title;
                // Nhạc Media Player có thể đã vào trong lúc đọc metadata ở trên: khi đó không được ghi đè tên bài
                synchronized (this) {
                    if (player == p && !(fallbackRunning && mpTookOver)) {
                        emitNowPlaying(false, title, SoundMeta.artistOrUnknown(this, dm.artist), "", dm.hasCover ? "default" : null);
                    }
                }
                return;
            } catch (Exception e) { p.release(); }
        }
        // Fallback cuối cùng: dùng âm thanh có sẵn trong APK nếu URI hệ thống bị lỗi/null
        String fallbackId = "stock_alarm_sunrise"; // Bình minh, cả báo thức lẫn hẹn giờ
        MediaPlayer p = new MediaPlayer();
        try {
            p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            StockSounds.setSource(this, p, fallbackId);
            p.setLooping(true);
            p.prepare();
            startWithFade(p, fadeInSec);
            if (!adoptPlayer(p)) return;
            synchronized (this) {
                if (player == p && !(fallbackRunning && mpTookOver)) {
                    emitNowPlaying(false, stockSoundName(fallbackId), "", "", SoundMeta.hasStockCover(this, fallbackId) ? fallbackId : null);
                }
            }
        } catch (Exception e) { p.release(); }
    }

    // --- Nhạc từ Media Player (bài lẻ lặp lại; danh sách phát phát lần lượt rồi quay vòng). Lỗi ở đâu thì rơi về chuông mặc định. ---
    private java.util.List<String> mpQueue;
    private java.util.Map<String, String> mpArtists;
    private java.util.Map<String, String[]> mpTrackMeta;
    private String mpLastPath;
    private String mpLastKey;
    private String mpEd = "std";
    private int mpIdx;
    private int mpFade;
    private boolean mpShuffle;
    private boolean mpShufflePref;
    private boolean hasShufflePref;

    private String customSoundName(String id) {
        org.json.JSONArray list = AlarmScheduler.getCustomSounds(this);
        for (int i = 0; i < list.length(); i++) {
            JSONObject o = list.optJSONObject(i);
            if (o != null && id.equals(o.optString("id"))) {
                String n = o.optString("name", "").trim();
                if (!n.isEmpty()) return n;
            }
        }
        return "Âm thanh tuỳ chỉnh";
    }

    private static String stockSoundName(String id) {
        if ("stock_alarm_sunrise".equals(id)) return "Bình minh";
        if ("stock_alarm_chime".equals(id)) return "Chuông gió";
        if ("stock_alarm_marimba".equals(id)) return "Marimba";
        if ("stock_alarm_digital".equals(id)) return "Điện tử";
        if ("stock_erika_german_march".equals(id)) return "Erika";
        if ("stock_oz".equals(id)) return "Bộ hẹn giờ đã hết hạn";
        if ("stock_timer_ding".equals(id)) return "Ting";
        if ("stock_timer_kitchen".equals(id)) return "Nhà bếp";
        if ("stock_timer_pop".equals(id)) return "Bong bóng";
        if ("stock_timer_pulse".equals(id)) return "Nhịp";
        return "Chuông báo";
    }

    private void emitNowPlaying(boolean isMp, String title, String artist, String coverPath) {
        emitNowPlaying(isMp, title, artist, coverPath, null);
    }

    private void emitNowPlaying(boolean isMp, String title, String artist, String coverPath, String coverSoundId) {
        try {
            JSONObject o = new JSONObject();
            o.put("isMp", isMp);
            o.put("title", title == null ? "" : title);
            o.put("artist", artist == null ? "" : artist);
            o.put("coverPath", coverPath == null ? "" : coverPath);
            o.put("coverUrl", coverSoundId == null ? "" : "https://clock-ring.local/__cover/?s=" + android.net.Uri.encode(coverSoundId));
            lastNowPlaying = o;
            sendBroadcast(new Intent(NOW_PLAYING).setPackage(getPackageName()));
        } catch (Exception ignored) {}
    }

    private void loadMpTrackMeta(String ed) {
        java.util.Map<String, String[]> map = new java.util.HashMap<>();
        try {
            String lib = MediaLink.library(this, ed);
            if (lib != null) {
                org.json.JSONArray tracks = new JSONObject(lib).optJSONArray("tracks");
                for (int i = 0; tracks != null && i < tracks.length(); i++) {
                    JSONObject t = tracks.optJSONObject(i);
                    if (t == null) continue;
                    String p = t.optString("p", "");
                    String title = t.optString("t", "").trim();
                    String artist = t.optString("a", "").trim();
                    if ("unknown artist".equalsIgnoreCase(artist)) artist = "";
                    if (!p.isEmpty()) map.put(p, new String[]{ title, artist });
                }
            }
        } catch (Throwable ignored) {}
        mpTrackMeta = map;
    }

    // Nhạc từ Media Player: việc mở file có thể phải khởi động cả app Media Player (nguội) nên chạy ở luồng riêng,
    // không để chuông kêu trễ. Quá 1,2 giây chưa sẵn sàng thì kêu chuông mặc định trước, nhạc xong sẽ thay vào.
    private volatile int ringGen;
    private volatile boolean destroyed;
    private void startMediaAsync(final String soundId, final int fadeInSec) {
        final int gen = ++ringGen;
        mpTookOver = false;
        mpFade = fadeInSec;
        final Runnable fallback = () -> {
            if (destroyed || gen != ringGen || player != null || mpTookOver) return;
            fallbackRunning = true;
            try { startDefaultRing(); } finally { fallbackRunning = false; }
        };
        h.postDelayed(fallback, 1200L);
        new Thread(() -> {
            boolean ok = false;
            try { ok = startMedia(soundId, fadeInSec); } catch (Exception ignored) {}
            h.removeCallbacks(fallback);
            if (!ok) h.post(fallback);
        }, "clock-mp-start").start();
    }

    private boolean startMedia(String soundId, int fadeInSec) {
        mpEd = MediaLink.editionOf(this, soundId);
        mpQueue = MediaLink.resolve(this, soundId);
        if (mpQueue.isEmpty()) return false;
        mpIdx = 0;
        mpFade = fadeInSec;
        mpLastKey = "mp_last_" + (isTimer ? "timer" : ("alarm_" + id)) + "_" + soundId;
        String prevLast = AlarmScheduler.prefs(this).getString(mpLastKey, null);
        mpLastPath = prevLast;
        loadMpTrackMeta(mpEd);
        JSONObject src = AlarmScheduler.getMpSource(this, soundId);
        mpShuffle = hasShufflePref ? mpShufflePref : (src != null && src.optBoolean("sh", false));
        if (mpShuffle && mpQueue.size() > 1) {
            mpArtists = MediaLink.artistMap(this, mpEd);
            // Chọn ngẫu nhiên 1 bài mở đầu (ưu tiên khác bài kêu lần trước), rồi xáo trộn lại phần còn lại
            java.util.Random rng = new java.util.Random();
            java.util.List<Integer> candidates = new java.util.ArrayList<>();
            for (int i = 0; i < mpQueue.size(); i++) {
                if (prevLast == null || !mpQueue.get(i).equals(prevLast)) candidates.add(i);
            }
            int firstIdx = candidates.isEmpty() ? rng.nextInt(mpQueue.size()) : candidates.get(rng.nextInt(candidates.size()));
            String firstPath = mpQueue.remove(firstIdx);
            smartShuffle(mpQueue, mpArtists, firstPath);
            mpQueue.add(0, firstPath);
        } else {
            mpArtists = null;
        }
        return playMpFrom(0, true);
    }

    /**
     * Xáo trộn danh sách phát:
     * 1) Fisher-Yates chuẩn (dùng Random mới)
     * 2) Chống lặp bài vừa phát khi quay vòng (wrap-around)
     * 3) Giãn nghệ sĩ (tránh phát liền nhau 2 bài cùng ca sĩ, ưu tiên khác cả 2 bài gần nhất)
     */
    private static void smartShuffle(java.util.List<String> queue, java.util.Map<String, String> artists, String lastPlayed) {
        if (queue == null || queue.size() <= 1) return;
        java.util.Random rng = new java.util.Random();
        for (int i = queue.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            String tmp = queue.get(i);
            queue.set(i, queue.get(j));
            queue.set(j, tmp);
        }
        java.util.List<String> pool = new java.util.ArrayList<>(queue);
        java.util.List<String> out = new java.util.ArrayList<>(queue.size());
        String prevPath = lastPlayed;
        String prevArtist = (artists != null && lastPlayed != null) ? artists.get(lastPlayed) : null;
        String prev2Artist = null;

        while (!pool.isEmpty()) {
            int pick = -1;
            // Ưu tiên: không trùng bài ngay trước và khác cả 2 nghệ sĩ gần nhất
            for (int i = 0; i < pool.size(); i++) {
                String p = pool.get(i);
                if (out.isEmpty() && prevPath != null && p.equals(prevPath)) continue;
                String a = artists != null ? artists.get(p) : null;
                if (a != null && (a.equals(prevArtist) || a.equals(prev2Artist))) continue;
                pick = i;
                break;
            }
            // Dự phòng 1: khác bài ngay trước và khác nghệ sĩ ngay trước
            if (pick < 0) {
                for (int i = 0; i < pool.size(); i++) {
                    String p = pool.get(i);
                    if (out.isEmpty() && prevPath != null && p.equals(prevPath)) continue;
                    String a = artists != null ? artists.get(p) : null;
                    if (a != null && a.equals(prevArtist)) continue;
                    pick = i;
                    break;
                }
            }
            // Dự phòng 2: chỉ cần khác bài ngay trước (tránh lặp khi wrap)
            if (pick < 0 && out.isEmpty() && prevPath != null) {
                for (int i = 0; i < pool.size(); i++) {
                    if (!pool.get(i).equals(prevPath)) {
                        pick = i;
                        break;
                    }
                }
            }
            if (pick < 0) pick = 0;
            String chosen = pool.remove(pick);
            out.add(chosen);
            prev2Artist = prevArtist;
            prevArtist = artists != null ? artists.get(chosen) : null;
            prevPath = chosen;
        }
        queue.clear();
        queue.addAll(out);
    }

    private boolean playMpFrom(int from, boolean first) {
        int n = mpQueue.size();
        for (int t = 0; t < n; t++) {
            int i = (from + t) % n;
            String path = mpQueue.get(i);
            ParcelFileDescriptor pfd = MediaLink.open(this, path, mpEd);
            if (pfd == null) continue;
            MediaPlayer p = new MediaPlayer();
            try {
                p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                p.setDataSource(pfd.getFileDescriptor());
                p.prepare();
                mpIdx = i;
                mpLastPath = path;
                if (mpShuffle && mpLastKey != null) {
                    AlarmScheduler.prefs(this).edit().putString(mpLastKey, path).apply();
                }
                synchronized (this) {
                    if (destroyed) { p.release(); return true; }
                    mpTookOver = true;
                }
                final MediaPlayer old = player;
                if (n == 1) {
                    p.setLooping(true);
                } else {
                    p.setOnCompletionListener(mp -> {
                        if (player != mp) return;
                        int next = mpIdx + 1;
                        if (mpShuffle && next >= mpQueue.size()) {
                            smartShuffle(mpQueue, mpArtists, mpLastPath);
                            next = 0;
                        }
                        if (!playMpFrom(next, false)) startDefaultRing();
                    });
                }
                player = p;
                if (first) startWithFade(p, mpFade); else { p.setVolume(1f, 1f); p.start(); }
                String coverKey = "mpcov_" + Math.abs(path.hashCode());
                SoundMeta.Meta em = SoundMeta.readFd(this, pfd.getFileDescriptor(), coverKey);
                String[] meta = mpTrackMeta != null ? mpTrackMeta.get(path) : null;
                String title = !em.title.isEmpty() ? em.title : ((meta != null && meta[0] != null && !meta[0].isEmpty()) ? meta[0] : "");
                String artist = !em.artist.isEmpty() ? em.artist : ((meta != null && meta[1] != null) ? meta[1] : "");
                if (title.isEmpty()) {
                    int sl = path.lastIndexOf('/');
                    String fname = sl >= 0 ? path.substring(sl + 1) : path;
                    int dot = fname.lastIndexOf('.');
                    title = dot > 0 ? fname.substring(0, dot) : fname;
                }
                emitNowPlaying(true, title, SoundMeta.artistOrUnknown(this, artist), path, em.hasCover ? coverKey : null);
                if (old != null) { try { old.release(); } catch (Exception ignored) {} }
                return true;
            } catch (Exception e) {
                p.release();
            } finally {
                try { pfd.close(); } catch (Exception ignored) {}
            }
        }
        return false;
    }

    private void startWithFade(MediaPlayer p, int fadeInSec) {
        if (fadeInSec <= 0) {
            p.setVolume(1f, 1f);
            p.start();
            return;
        }
        final long durationMs = fadeInSec * 1000L;
        final long startedAt = SystemClock.elapsedRealtime();
        p.setVolume(0.05f, 0.05f);
        p.start();
        fadeRunnable = new Runnable() {
            @Override public void run() {
                if (player != p) return;
                long elapsed = SystemClock.elapsedRealtime() - startedAt;
                float vol = Math.min(1f, 0.05f + 0.95f * (elapsed / (float) durationMs));
                try { p.setVolume(vol, vol); } catch (Exception ignored) { return; }
                if (vol < 1f) h.postDelayed(this, 100L);
            }
        };
        h.postDelayed(fadeRunnable, 100L);
    }

    @Override public void onDestroy() {
        destroyed = true;
        h.removeCallbacksAndMessages(null);
        lastNowPlaying = null;
        isRingingTimer = false;
        ringingCount = 0;
        synchronized (this) { if (player != null) player.release(); }
        if (vib != null) vib.cancel();
        if (wake != null && wake.isHeld()) wake.release();
        sendBroadcast(new Intent(RingActivity.CLOSE).setPackage(getPackageName()));
    }
}
