package com.tuanphong.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import androidx.core.content.ContextCompat;
import org.json.JSONObject;

public class AlarmReceiver extends BroadcastReceiver {
    private static void holdWakeBriefly(Context c) {
        try {
            PowerManager pm = c.getSystemService(PowerManager.class);
            if (pm != null) {
                pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "clock:receiver").acquire(10_000L);
            }
        } catch (Exception ignored) {}
    }

    @Override public void onReceive(Context c, Intent i) {
        String action = i == null ? null : i.getAction();
        int id = i == null ? 0 : i.getIntExtra("id", 0);
        if (AlarmScheduler.ACTION_UPCOMING.equals(action)) {
            JSONObject o = AlarmScheduler.get(c, id);
            if (o != null && o.optBoolean("enabled", true)) {
                AlarmScheduler.showUpcomingNotification(c, o);
            }
            return;
        }
        if (AlarmScheduler.ACTION_SKIP.equals(action)) {
            AlarmScheduler.skipNext(c, id);
            return;
        }
        if (LiveStateStore.ACTION_LIVE.equals(action)) {
            boolean ok = LiveStateStore.handleAction(
                    c,
                    i.getStringExtra("target"),
                    i.getStringExtra("op"),
                    i.getIntExtra("timerId", 0)
            );
            if (ok) MainActivity.notifyWebLiveSync();
            return;
        }
        if (LiveStateStore.ACTION_TIMER_EXPIRED.equals(action)) {
            int timerId = i.getIntExtra("timerId", 0);
            long recvAt = System.currentTimeMillis();
            LiveStateStore.diagTimer(c, "end", i.getLongExtra("endAt", 0L));
            LiveStateStore.diagTimer(c, "recv", recvAt);
            if (!LiveStateStore.timerStillValid(c, timerId)) return;
            String label = i.getStringExtra("label");
            if (label == null || label.isEmpty()) label = "Hết giờ hẹn!";
            long endAt = i.getLongExtra("endAt", recvAt);
            // Cho chuông kêu trước; việc ghi trạng thái và dựng lại thông báo làm sau để không làm trễ
            Intent svc = new Intent(c, RingService.class)
                    .putExtra("mode", "timer")
                    .putExtra("label", label)
                    .putExtra("endAt", endAt);
            holdWakeBriefly(c);
            ContextCompat.startForegroundService(c, svc);
            LiveStateStore.markTimerExpired(c, timerId);
            MainActivity.notifyWebLiveSync();
            return;
        }
        if (AlarmScheduler.get(c, id) == null) return;
        holdWakeBriefly(c);
        ContextCompat.startForegroundService(c, new Intent(c, RingService.class).putExtra("id", id));
        AlarmScheduler.fired(c, id, i.getBooleanExtra("snooze", false));
    }
}
