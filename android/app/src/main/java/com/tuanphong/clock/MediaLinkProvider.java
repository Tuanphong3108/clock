package com.tuanphong.clock;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Cầu nối ngược cho Media Player (com.tuanphong.mediaplayer) đọc danh sách báo thức, tạo báo thức mới và đặt nhạc/playlist làm âm báo thức.
 *  - query  content://com.tuanphong.clock.medialink/alarms  -> 1 hàng, cột "json" = mảng báo thức kèm soundLabel.
 *  - call   "setAlarmsSound"  -> lưu nguồn mp_* vào mp_sources và gán sound cho các alarmId được chọn.
 *  - call   "createAlarm"     -> tạo báo thức mới (tuỳ chọn gắn sẵn nguồn mp_*) và trả về {ok, id, alarmJson}.
 * Chỉ gói Media Player (hoặc chính Clock) được gọi; gói khác nhận SecurityException.
 */
public class MediaLinkProvider extends ContentProvider {
    static final String AUTH = "com.tuanphong.clock.medialink";
    private static final String ALLOWED = "com.tuanphong.mediaplayer";
    private static final String ALLOWED_MD1 = "com.tuanphong.mediaplayer.md1";

    private void check() {
        String cp = getCallingPackage();
        Context c = getContext();
        if (cp == null || !(cp.equals(ALLOWED) || cp.equals(ALLOWED_MD1) || (c != null && cp.equals(c.getPackageName())))) {
            throw new SecurityException("Not allowed");
        }
    }

    private static String stockName(String id) {
        if ("stock_alarm_sunrise".equals(id)) return "Bình minh";
        if ("stock_alarm_chime".equals(id)) return "Chuông gió";
        if ("stock_alarm_marimba".equals(id)) return "Marimba";
        if ("stock_alarm_digital".equals(id)) return "Điện tử";
        if ("stock_erika_german_march".equals(id)) return "Erika";
        if ("stock_oz".equals(id)) return "Bộ hẹn giờ đã hết hạn";
        if ("stock_timer_ding".equals(id)) return "Ting";
        if ("stock_timer_kitchen".equals(id)) return "Nhà bếp";
        if ("stock_timer_pop".equals(id)) return "Bong bóng";
        if ("stock_timer_pulse".equals(id)) return "Nhịp";
        return "";
    }

    private static String resolveSoundLabel(Context c, String soundId) {
        if (soundId == null || soundId.isEmpty() || "default".equals(soundId)) return "";
        if ("silent".equals(soundId)) return "Im lặng";
        if (soundId.startsWith("mp_")) {
            JSONObject src = AlarmScheduler.getMpSource(c, soundId);
            if (src != null) {
                String n = src.optString("n", "").trim();
                if (!n.isEmpty()) return n;
            }
            return "Media Player";
        }
        if (soundId.startsWith("custom_")) {
            JSONArray list = AlarmScheduler.getCustomSounds(c);
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.optJSONObject(i);
                if (o != null && soundId.equals(o.optString("id"))) {
                    String n = o.optString("name", "").trim();
                    if (!n.isEmpty()) return n;
                }
            }
            return "Âm thanh tuỳ chỉnh";
        }
        return stockName(soundId);
    }

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        check();
        Context c = getContext();
        MatrixCursor mc = new MatrixCursor(new String[]{"json"});
        if (c == null) return mc;
        JSONArray out = new JSONArray();
        try {
            JSONArray list = AlarmScheduler.all(c);
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.optJSONObject(i);
                if (o == null) continue;
                JSONObject copy = new JSONObject(o.toString());
                String sid = copy.optString("sound", "default");
                copy.put("soundLabel", resolveSoundLabel(c, sid));
                out.put(copy);
            }
        } catch (Throwable ignored) {}
        mc.addRow(new Object[]{out.toString()});
        return mc;
    }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        check();
        Bundle res = new Bundle();
        Context c = getContext();
        if (c == null) {
            res.putBoolean("ok", false);
            res.putString("error", "NO_CONTEXT");
            return res;
        }
        if ("createAlarm".equals(method)) {
            if (extras == null) {
                res.putBoolean("ok", false);
                res.putString("error", "BAD_ARGS");
                return res;
            }
            String alarmRaw = extras.getString("alarmJson", "");
            String sourceId = extras.getString("sourceId", "");
            String sourceJson = extras.getString("sourceJson", "");
            try {
                JSONObject in = new JSONObject(alarmRaw == null || alarmRaw.isEmpty() ? "{}" : alarmRaw);
                int h = in.getInt("hour");
                int m = in.getInt("minute");
                if (h < 0 || h > 23 || m < 0 || m > 59) {
                    res.putBoolean("ok", false);
                    res.putString("error", "BAD_TIME");
                    return res;
                }
                boolean hasSource = sourceId != null && sourceId.matches("mp_[a-z0-9_]+") && sourceJson != null && sourceJson.length() >= 2;
                if (hasSource) {
                    new JSONObject(sourceJson);
                    AlarmScheduler.putMpSource(c, sourceId, sourceJson);
                }
                JSONObject clean = new JSONObject();
                clean.put("id", 0);
                clean.put("hour", h);
                clean.put("minute", m);
                clean.put("days", in.optInt("days", 0));
                clean.put("startDate", in.optString("startDate", ""));
                clean.put("endDate", in.optString("endDate", ""));
                clean.put("label", in.optString("label", ""));
                clean.put("vibrate", in.optBoolean("vibrate", true));
                clean.put("isWakeup", in.optBoolean("isWakeup", false));
                clean.put("shuffle", in.optBoolean("shuffle", false));
                clean.put("sound", hasSource ? sourceId : in.optString("sound", "default"));
                clean.put("enabled", in.optBoolean("enabled", true));
                AlarmScheduler.save(c, clean.toString());
                int newId = AlarmScheduler.prefs(c).getInt("next", 1) - 1;
                JSONObject created = AlarmScheduler.get(c, newId);
                if (created != null) {
                    JSONObject copy = new JSONObject(created.toString());
                    copy.put("soundLabel", resolveSoundLabel(c, copy.optString("sound", "default")));
                    res.putString("alarmJson", copy.toString());
                    res.putInt("id", copy.optInt("id", newId));
                } else {
                    res.putInt("id", newId);
                }
                c.sendBroadcast(new Intent(AlarmScheduler.ACTION_CHANGED).setPackage(c.getPackageName()));
                res.putBoolean("ok", true);
            } catch (Throwable t) {
                res.putBoolean("ok", false);
                res.putString("error", String.valueOf(t.getMessage()));
            }
            return res;
        }
        if (!"setAlarmsSound".equals(method)) {
            res.putBoolean("ok", false);
            res.putString("error", "UNKNOWN_METHOD");
            return res;
        }
        if (extras == null) {
            res.putBoolean("ok", false);
            res.putString("error", "BAD_ARGS");
            return res;
        }
        String idsRaw = extras.getString("alarmIdsJson", "[]");
        String sourceId = extras.getString("sourceId", "");
        String sourceJson = extras.getString("sourceJson", "");
        if (sourceId == null || !sourceId.matches("mp_[a-z0-9_]+") || sourceJson == null || sourceJson.length() < 2) {
            res.putBoolean("ok", false);
            res.putString("error", "BAD_SOURCE");
            return res;
        }
        try {
            // Kiểm tra JSON nguồn hợp lệ trước khi lưu
            new JSONObject(sourceJson);
            JSONArray idsArr = new JSONArray(idsRaw == null ? "[]" : idsRaw);
            java.util.Set<Integer> targetIds = new java.util.HashSet<>();
            for (int i = 0; i < idsArr.length(); i++) {
                int aid = idsArr.optInt(i, -1);
                if (aid > 0) targetIds.add(aid);
            }
            if (targetIds.isEmpty()) {
                res.putBoolean("ok", false);
                res.putString("error", "NO_ALARMS");
                return res;
            }
            AlarmScheduler.putMpSource(c, sourceId, sourceJson);
            int updated = 0;
            for (int aid : targetIds) {
                JSONObject alarm = AlarmScheduler.get(c, aid);
                if (alarm == null) continue;
                JSONObject copy = new JSONObject(alarm.toString());
                copy.put("sound", sourceId);
                AlarmScheduler.save(c, copy.toString());
                updated++;
            }
            if (updated > 0) {
                c.sendBroadcast(new Intent(AlarmScheduler.ACTION_CHANGED).setPackage(c.getPackageName()));
            }
            res.putBoolean("ok", updated > 0);
            res.putInt("count", updated);
            if (updated == 0) res.putString("error", "NOT_FOUND");
        } catch (Throwable t) {
            res.putBoolean("ok", false);
            res.putString("error", String.valueOf(t.getMessage()));
        }
        return res;
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
