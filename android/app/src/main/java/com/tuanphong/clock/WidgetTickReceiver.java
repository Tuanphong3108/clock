package com.tuanphong.clock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class WidgetTickReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!WidgetUpdater.hasWidgets(c)) return;
        WidgetUpdater.updateAll(c);
        WidgetUpdater.scheduleTick(c);
    }
}
