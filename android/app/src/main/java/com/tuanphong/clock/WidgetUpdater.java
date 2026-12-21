package com.tuanphong.clock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.widget.RemoteViews;
import org.json.JSONObject;

final class WidgetUpdater {
    static final Class<?>[] PROVIDERS = { AnalogWidget.class, DigitalWidget.class, StackedWidget.class, WorldWidget.class };

    static String kindOf(String className) {
        if (className.endsWith("AnalogWidget")) return "analog";
        if (className.endsWith("StackedWidget")) return "stacked";
        if (className.endsWith("WorldWidget")) return "world";
        return "digital";
    }

    /** Cỡ bitmap theo kích thước widget hiện tại, giới hạn để RemoteViews không vượt dung lượng cho phép. */
    static int[] sizePx(Context c, AppWidgetManager m, int id, String kind) {
        Bundle o = m.getAppWidgetOptions(id);
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        // Màn hình ngang dùng (rộng tối đa x cao tối thiểu), dọc dùng (rộng tối thiểu x cao tối đa): đúng khung widget lúc này
        boolean land = c.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        int wDp = o.getInt(land ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int hDp = o.getInt(land ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (wDp <= 0) wDp = "world".equals(kind) ? 250 : 110;
        if (hDp <= 0) hDp = 110;
        float w = wDp * dm.density, h = hDp * dm.density;
        float k = Math.min(1f, 640f / Math.max(w, h));
        return new int[]{Math.round(w * k), Math.round(h * k)};
    }

    static void update(Context c, AppWidgetManager m, int id, String kind) {
        try {
            JSONObject cfg = WidgetStore.get(c, id, kind);
            if ("analog".equals(kind)) {
                // AnalogClock của hệ thống tự chạy kim (kể cả kim giây), không cần vẽ lại mỗi phút
                String f = cfg.optString("face", "scallop");
                if (!f.matches("scallop|numbers|date|clover")) f = "scallop";
                int layout = f.equals("numbers") ? R.layout.widget_analog_numbers : f.equals("date") ? R.layout.widget_analog_date
                        : f.equals("clover") ? R.layout.widget_analog_clover : R.layout.widget_analog_scallop;
                RemoteViews a = new RemoteViews(c.getPackageName(), layout);
                if (f.equals("date")) a.setImageViewBitmap(R.id.date_bg, WidgetRenderer.dateDial(c, 480, System.currentTimeMillis()));
                if (f.equals("scallop") && Build.VERSION.SDK_INT >= 31) {
                    a.setIcon(R.id.analog, "setSecondHand",
                            Icon.createWithBitmap(WidgetRenderer.secondHandWithDate(c, f, 480, System.currentTimeMillis())));
                }
                a.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, 9000, new Intent(c, MainActivity.class),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
                m.updateAppWidget(id, a);
                return;
            }
            int[] sz = sizePx(c, m, id, kind);
            RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_image);
            rv.setImageViewBitmap(R.id.widget_img, WidgetRenderer.render(c, kind, cfg, sz[0], sz[1], System.currentTimeMillis()));
            rv.setOnClickPendingIntent(R.id.widget_img, PendingIntent.getActivity(c, 9000, new Intent(c, MainActivity.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            m.updateAppWidget(id, rv);
        } catch (Throwable t) { android.util.Log.e("Clock", "widget update failed", t); }
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (Class<?> cls : PROVIDERS) {
            String kind = kindOf(cls.getName());
            for (int id : m.getAppWidgetIds(new ComponentName(c, cls))) {
                // Analog tự chạy kim nên khỏi vẽ lại, trừ mặt "Ngày" và "Vỏ sò" cần đổi ngày
                String af = WidgetStore.get(c, id, kind).optString("face", "scallop");
                if ("analog".equals(kind) && !"date".equals(af) && !"scallop".equals(af)) continue;
                update(c, m, id, kind);
            }
        }
    }

    static boolean hasWidgets(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (Class<?> cls : PROVIDERS) if (m.getAppWidgetIds(new ComponentName(c, cls)).length > 0) return true;
        return false;
    }

    private static PendingIntent tickIntent(Context c) {
        return PendingIntent.getBroadcast(c, 9100, new Intent(c, WidgetTickReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Hẹn lần cập nhật ở đầu phút kế tiếp. Loại RTC (không đánh thức máy): máy sáng lên là nhận ngay. */
    static void scheduleTick(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        long next = (System.currentTimeMillis() / 60_000L + 1) * 60_000L + 300L;
        try { am.setExact(AlarmManager.RTC, next, tickIntent(c)); }
        catch (SecurityException e) { am.set(AlarmManager.RTC, next, tickIntent(c)); }
    }

    static void cancelTick(Context c) { c.getSystemService(AlarmManager.class).cancel(tickIntent(c)); }

    /** Gọi khi báo thức thay đổi để dòng "báo thức kế tiếp" trên widget cập nhật. */
    static void refreshIfAny(Context c) {
        try {
            if (hasWidgets(c)) updateAll(c);
        } catch (Throwable ignored) {}
    }
}
