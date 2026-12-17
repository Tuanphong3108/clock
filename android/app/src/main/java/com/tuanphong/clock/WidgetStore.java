package com.tuanphong.clock;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

/** Cấu hình từng widget (mặt đồng hồ, kiểu số, thành phố). */
final class WidgetStore {
    static final String[][] CITIES = {
        {"Hà Nội", "Asia/Ho_Chi_Minh"}, {"Bangkok", "Asia/Bangkok"}, {"Singapore", "Asia/Singapore"},
        {"Jakarta", "Asia/Jakarta"}, {"Manila", "Asia/Manila"}, {"Kuala Lumpur", "Asia/Kuala_Lumpur"},
        {"Hồng Kông", "Asia/Hong_Kong"}, {"Bắc Kinh", "Asia/Shanghai"}, {"Đài Bắc", "Asia/Taipei"},
        {"Tokyo", "Asia/Tokyo"}, {"Seoul", "Asia/Seoul"}, {"Delhi", "Asia/Kolkata"}, {"Dubai", "Asia/Dubai"},
        {"Istanbul", "Europe/Istanbul"}, {"Moscow", "Europe/Moscow"}, {"London", "Europe/London"},
        {"Paris", "Europe/Paris"}, {"Berlin", "Europe/Berlin"}, {"Cairo", "Africa/Cairo"},
        {"Johannesburg", "Africa/Johannesburg"}, {"Sydney", "Australia/Sydney"}, {"Auckland", "Pacific/Auckland"},
        {"Mountain View", "America/Los_Angeles"}, {"Los Angeles", "America/Los_Angeles"},
        {"Chicago", "America/Chicago"}, {"New York", "America/New_York"},
        {"Washington D.C.", "America/New_York"}, {"Toronto", "America/Toronto"}, {"São Paulo", "America/Sao_Paulo"},
    };

    static JSONObject defaults(String kind) {
        JSONObject o = new JSONObject();
        try {
            if ("analog".equals(kind)) o.put("face", "scallop");
            else if ("world".equals(kind)) {
                o.put("cities", new JSONArray().put(cityJson(0)).put(cityJson(15)));
            } else o.put("style", "solid");
        } catch (Exception ignored) {}
        return o;
    }
    static JSONObject cityJson(int i) throws Exception {
        return new JSONObject().put("name", CITIES[i][0]).put("tz", CITIES[i][1]);
    }
    private static android.content.SharedPreferences p(Context c) {
        return c.getSharedPreferences("widget_cfg", Context.MODE_PRIVATE);
    }
    static JSONObject get(Context c, int id, String kind) {
        try { return new JSONObject(p(c).getString("w" + id, "")); } catch (Exception e) { return defaults(kind); }
    }
    static void put(Context c, int id, JSONObject cfg) { p(c).edit().putString("w" + id, cfg.toString()).apply(); }
    static void remove(Context c, int id) { p(c).edit().remove("w" + id).apply(); }
}
