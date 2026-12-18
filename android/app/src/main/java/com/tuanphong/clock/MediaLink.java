package com.tuanphong.clock;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Liên kết với Media Player (com.tuanphong.mediaplayer) qua ClockLinkProvider.
 * Mọi hàm đều không ném lỗi: Media Player chưa cài, chưa mở lần nào, bị khoá bộ nhớ hay mất tệp thì trả null/rỗng
 * để người gọi rơi về chuông mặc định.
 */
final class MediaLink {
    static final String AUTH = "com.tuanphong.mediaplayer.clocklink";
    private static final Uri LIB = Uri.parse("content://" + AUTH + "/library");

    private MediaLink() {}

    /** JSON {v, tracks:[{p,t,a}], playlists:[{id,n,p[]}]} hoặc null. */
    static String library(Context c) {
        try (Cursor cur = c.getContentResolver().query(LIB, null, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                String j = cur.getString(0);
                if (j != null && j.length() > 2) return j;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    static ParcelFileDescriptor open(Context c, String path) {
        try {
            Uri u = new Uri.Builder().scheme("content").authority(AUTH).path("track").appendQueryParameter("p", path).build();
            return c.getContentResolver().openFileDescriptor(u, "r");
        } catch (Throwable t) { return null; }
    }

    static ParcelFileDescriptor openCover(Context c, String path) {
        try {
            Uri u = new Uri.Builder().scheme("content").authority(AUTH).path("cover").appendQueryParameter("p", path).build();
            return c.getContentResolver().openFileDescriptor(u, "r");
        } catch (Throwable t) { return null; }
    }

    /** Bản đồ path -> artist (chữ thường, đã trim) từ Media Player để tránh phát liên tiếp cùng nghệ sĩ khi Shuffle. */
    static java.util.Map<String, String> artistMap(Context c) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        try {
            String lib = library(c);
            if (lib == null) return map;
            JSONArray tracks = new JSONObject(lib).optJSONArray("tracks");
            for (int i = 0; tracks != null && i < tracks.length(); i++) {
                JSONObject t = tracks.optJSONObject(i);
                if (t == null) continue;
                String p = t.optString("p", "");
                String a = t.optString("a", "").trim().toLowerCase(java.util.Locale.ROOT);
                if (!p.isEmpty() && !a.isEmpty() && !"unknown artist".equals(a)) {
                    map.put(p, a);
                }
            }
        } catch (Throwable ignored) {}
        return map;
    }

    static boolean isPlaylist(Context c, String id) {
        JSONObject s = AlarmScheduler.getMpSource(c, id);
        return s != null && "p".equals(s.optString("k"));
    }

    /** Danh sách đường dẫn cần phát cho một id mp_*; danh sách phát lấy bản mới nhất từ Media Player, không có thì dùng bản chụp lúc chọn. */
    static List<String> resolve(Context c, String id) {
        List<String> out = new ArrayList<>();
        try {
            JSONObject s = AlarmScheduler.getMpSource(c, id);
            if (s == null) return out;
            JSONArray snap = s.optJSONArray("p");
            if ("p".equals(s.optString("k"))) {
                String lib = library(c);
                if (lib != null) {
                    JSONArray pls = new JSONObject(lib).optJSONArray("playlists");
                    String plId = s.optString("pl");
                    for (int i = 0; pls != null && i < pls.length(); i++) {
                        JSONObject pl = pls.getJSONObject(i);
                        if (plId.equals(pl.optString("id"))) { snap = pl.optJSONArray("p"); break; }
                    }
                }
            }
            for (int i = 0; snap != null && i < snap.length(); i++) {
                String p = snap.optString(i, "");
                if (!p.isEmpty()) out.add(p);
            }
        } catch (Throwable ignored) {}
        return out;
    }
}
