package com.tuanphong.clock;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

abstract class ClockWidgetBase extends AppWidgetProvider {
    abstract String kind();

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) WidgetUpdater.update(c, m, id, kind());
        WidgetUpdater.scheduleTick(c);
    }
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) {
        WidgetUpdater.update(c, m, id, kind());
    }
    @Override public void onDeleted(Context c, int[] ids) {
        for (int id : ids) WidgetStore.remove(c, id);
    }
    @Override public void onEnabled(Context c) { WidgetUpdater.scheduleTick(c); }
    @Override public void onDisabled(Context c) {
        if (!WidgetUpdater.hasWidgets(c)) WidgetUpdater.cancelTick(c);
    }
}
