package com.tuanphong.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        AlarmScheduler.rescheduleAll(c);
        // Widget nằm ở bộ nhớ chỉ đọc được sau khi mở khóa
        if (c.getSystemService(android.os.UserManager.class).isUserUnlocked() && WidgetUpdater.hasWidgets(c)) {
            WidgetUpdater.updateAll(c);
            WidgetUpdater.scheduleTick(c);
        }
    }
}
