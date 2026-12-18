package com.tuanphong.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.core.content.ContextCompat;
import org.json.JSONObject;

public class AlarmReceiver extends BroadcastReceiver {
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
        if (AlarmScheduler.get(c, id) == null) return;
        ContextCompat.startForegroundService(c, new Intent(c, RingService.class).putExtra("id", id));
        AlarmScheduler.fired(c, id, i.getBooleanExtra("snooze", false));
    }
}
