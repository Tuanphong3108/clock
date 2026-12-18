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
    static final String STOP = "stop", SNOOZE = "snooze";
    private MediaPlayer player;
    private Vibrator vib;
    private PowerManager.WakeLock wake;
    private int id;
    private boolean isTimer;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Runnable fadeRunnable;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        String act = i == null ? null : i.getAction();
        if (STOP.equals(act) || SNOOZE.equals(act)) {
            if (STOP.equals(act) && isTimer) {
                sendBroadcast(new Intent(RingActivity.TIMER_STOP).setPackage(getPackageName()));
            }
            if (SNOOZE.equals(act) && id > 0) AlarmScheduler.snooze(this, id);
            stopSelf();
            return START_NOT_STICKY;
        }
        isTimer = i != null && "timer".equals(i.getStringExtra("mode"));
        if (i != null) id = i.getIntExtra("id", 0);

        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel("ring", "Báo thức", NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        nm.createNotificationChannel(ch);

        String label;
        boolean shouldVibrate;
        String soundId;
        Intent fullIntent;

        JSONObject st = AlarmScheduler.getSettings(this);
        int fadeInSec;
        if (isTimer) {
            label = i.getStringExtra("label");
            if (label == null || label.isEmpty()) label = "Hết giờ hẹn!";
            shouldVibrate = st.optBoolean("timerVibrate", true);
            soundId = st.optString("timerSound", "default");
            fadeInSec = st.optInt("timerFadeInSeconds", 0);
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
            fullIntent = new Intent(this, RingActivity.class)
                    .putExtra("id", id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }

        PendingIntent full = PendingIntent.getActivity(this, isTimer ? 999 : id, fullIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder nb = new NotificationCompat.Builder(this, "ring")
                .setSmallIcon(R.drawable.ic_clock)
                .setContentTitle(label.isEmpty() ? (isTimer ? "Hết giờ hẹn!" : "Báo thức") : label)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setContentIntent(full)
                .setFullScreenIntent(full, true);
        if (isTimer) {
            nb.addAction(0, "Dừng", svc(STOP));
        } else {
            nb.addAction(0, "Báo lại", svc(SNOOZE)).addAction(0, "Tắt", svc(STOP));
        }
        ServiceCompat.startForeground(this, 1, nb.build(),
                Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED : 0);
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
                                AlarmScheduler.UPCOMING_CHANNEL_ID, "Chuông báo sắp tới", NotificationManager.IMPORTANCE_DEFAULT);
                        m.createNotificationChannel(missCh);
                        PendingIntent openApp = PendingIntent.getActivity(this, 5000 + alarmId,
                                new Intent(this, MainActivity.class),
                                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                        String body = "Đã bỏ qua chuông báo do kêu quá " + mins + " phút"
                                + (alarmTitle != null && !alarmTitle.isEmpty() ? " (" + alarmTitle + ")" : "");
                        NotificationCompat.Builder missNb = new NotificationCompat.Builder(this, AlarmScheduler.UPCOMING_CHANNEL_ID)
                                .setSmallIcon(R.drawable.ic_clock)
                                .setContentTitle("Đã bỏ qua chuông báo")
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

    private PendingIntent svc(String action) {
        return PendingIntent.getService(this, action.hashCode(), new Intent(this, RingService.class).setAction(action),
                PendingIntent.FLAG_IMMUTABLE);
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
        if (player != null || "silent".equals(soundId)) return;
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
                    return;
                } catch (Exception e) { p.release(); }
            }
        }
        if (soundId != null && soundId.startsWith("mp_") && startMedia(soundId, fadeInSec)) return;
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
                return;
            } catch (Exception e) { p.release(); }
        }
        startDefaultRing();
    }

    private void startDefaultRing() {
        int fadeInSec = mpFade;
        MediaPlayer gone = player;
        player = null;
        if (gone != null) { try { gone.release(); } catch (Exception ignored) {} }
        Uri[] tries = { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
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
                player = p;
                return;
            } catch (Exception e) { p.release(); }
        }
    }

    // --- Nhạc từ Media Player (bài lẻ lặp lại; danh sách phát phát lần lượt rồi quay vòng). Lỗi ở đâu thì rơi về chuông mặc định. ---
    private java.util.List<String> mpQueue;
    private int mpIdx;
    private int mpFade;
    private boolean mpShuffle;

    private boolean startMedia(String soundId, int fadeInSec) {
        mpQueue = MediaLink.resolve(this, soundId);
        if (mpQueue.isEmpty()) return false;
        mpIdx = 0;
        mpFade = fadeInSec;
        JSONObject src = AlarmScheduler.getMpSource(this, soundId);
        mpShuffle = src != null && src.optBoolean("sh", false);
        if (mpShuffle) java.util.Collections.shuffle(mpQueue);
        return playMpFrom(0, true);
    }

    private boolean playMpFrom(int from, boolean first) {
        int n = mpQueue.size();
        for (int t = 0; t < n; t++) {
            int i = (from + t) % n;
            ParcelFileDescriptor pfd = MediaLink.open(this, mpQueue.get(i));
            if (pfd == null) continue;
            MediaPlayer p = new MediaPlayer();
            try {
                p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                p.setDataSource(pfd.getFileDescriptor());
                p.prepare();
                mpIdx = i;
                final MediaPlayer old = player;
                if (n == 1) {
                    p.setLooping(true);
                } else {
                    p.setOnCompletionListener(mp -> {
                        if (player != mp) return;
                        int next = mpIdx + 1;
                        if (mpShuffle && next >= mpQueue.size()) { java.util.Collections.shuffle(mpQueue); next = 0; }
                        if (!playMpFrom(next, false)) startDefaultRing();
                    });
                }
                player = p;
                if (first) startWithFade(p, mpFade); else { p.setVolume(1f, 1f); p.start(); }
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
        h.removeCallbacksAndMessages(null);
        if (player != null) player.release();
        if (vib != null) vib.cancel();
        if (wake != null && wake.isHeld()) wake.release();
        sendBroadcast(new Intent(RingActivity.CLOSE).setPackage(getPackageName()));
    }
}
