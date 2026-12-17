package com.tuanphong.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.core.content.ContextCompat;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int id = i.getIntExtra("id", 0);
        if (AlarmScheduler.get(c, id) == null) return;
        ContextCompat.startForegroundService(c, new Intent(c, RingService.class).putExtra("id", id));
        AlarmScheduler.fired(c, id, i.getBooleanExtra("snooze", false));
    }
}
