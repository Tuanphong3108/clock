package com.tuanphong.clock;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

/**
 * Giữ widget luôn đúng giờ: khi process còn sống, mỗi phút (TIME_TICK) và mỗi lần bật màn hình / mở khoá
 * đều vẽ lại widget và dựng lại chuỗi hẹn giờ, phòng khi hệ thống đã huỷ báo thức nền của app.
 */
public class ClockApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        try {
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_TIME_TICK);
            f.addAction(Intent.ACTION_SCREEN_ON);
            f.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    try {
                        if (!WidgetUpdater.hasWidgets(c)) return;
                        WidgetUpdater.updateAll(c);
                        if (!Intent.ACTION_TIME_TICK.equals(i.getAction())) WidgetUpdater.scheduleTick(c);
                    } catch (Throwable ignored) {}
                }
            }, f);
        } catch (Throwable ignored) {}
        try { if (WidgetUpdater.hasWidgets(this)) WidgetUpdater.scheduleTick(this); } catch (Throwable ignored) {}
    }
}
