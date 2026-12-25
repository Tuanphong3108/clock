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
    static final String PKG_STD = "com.tuanphong.mediaplayer";
    static final String PKG_MD1 = "com.tuanphong.mediaplayer.md1";
    static final String AUTH = "com.tuanphong.mediaplayer.clocklink";
    static final String AUTH_MD1 = "com.tuanphong.mediaplayer.md1.clocklink";
    private static final Uri LIB = Uri.parse("content://" + AUTH + "/library");
    private static final Uri LIB_MD1 = Uri.parse("content://" + AUTH_MD1 + "/library");

    private MediaLink() {}

    /** Đồng bộ 2 chiều Media Player <-> MD1 đang bật (ở bất kỳ bản nào): thư viện giống nhau nên chỉ cần 1 nguồn. */
    static boolean peerSyncOn(Context c) {
        String[] auths = {AUTH, AUTH_MD1};
        for (String a : auths) {
            try (Cursor cur = c.getContentResolver().query(Uri.parse("content://" + a + "/syncstate"), null, null, null, null)) {
                if (cur != null && cur.moveToFirst() && "1".equals(cur.getString(0))) return true;
            } catch (Throwable ignored) {}
        }
        return false;
    }

    static String authFor(String ed) {
        return "md1".equals(ed) ? AUTH_MD1 : AUTH;
    }

    static String editionOf(Context c, String id) {
        try {
            JSONObject s = AlarmScheduler.getMpSource(c, id);
            if (s != null) {
                String ed = s.optString("ed", "").trim();
                if ("md1".equals(ed) || "std".equals(ed)) return ed;
            }
        } catch (Throwable ignored) {}
        return (id != null && id.startsWith("mp_md1_")) ? "md1" : "std";
    }

    /** JSON {v, tracks:[{p,t,a}], playlists:[{id,n,p[]}]} hoặc null. */
    static String library(Context c) {
        return library(c, "std");
    }

    static String library(Context c, String ed) {
        Uri uri = "md1".equals(ed) ? LIB_MD1 : LIB;
        try (Cursor cur = c.getContentResolver().query(uri, null, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                String j = cur.getString(0);
                if (j != null && j.length() > 2) return j;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    static ParcelFileDescriptor open(Context c, String path) {
        return open(c, path, "std");
    }

    static ParcelFileDescriptor open(Context c, String path, String ed) {
        try {
            Uri u = new Uri.Builder().scheme("content").authority(authFor(ed)).path("track").appendQueryParameter("p", path).build();
            return c.getContentResolver().openFileDescriptor(u, "r");
        } catch (Throwable t) { return null; }
    }

    static ParcelFileDescriptor openCover(Context c, String path) {
        return openCover(c, path, "std");
    }

    static ParcelFileDescriptor openCover(Context c, String path, String ed) {
        try {
            Uri u = new Uri.Builder().scheme("content").authority(authFor(ed)).path("cover").appendQueryParameter("p", path).build();
            return c.getContentResolver().openFileDescriptor(u, "r");
        } catch (Throwable t) { return null; }
    }

    /** Bản đồ path -> artist (chữ thường, đã trim) từ Media Player để tránh phát liên tiếp cùng nghệ sĩ khi Shuffle. */
    static java.util.Map<String, String> artistMap(Context c) {
        return artistMap(c, "std");
    }

    static java.util.Map<String, String> artistMap(Context c, String ed) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        try {
            String lib = library(c, ed);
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
        if (s == null) return false;
        String k = s.optString("k");
        return "p".equals(k) || "liked".equals(k) || "album".equals(k) || "artist".equals(k);
    }

    /** Danh sách đường dẫn cần phát cho một id mp_*; playlist/liked/album/artist lấy bản mới nhất từ Media Player, không có thì dùng bản chụp lúc chọn. */
    static List<String> resolve(Context c, String id) {
        List<String> out = new ArrayList<>();
        try {
            JSONObject s = AlarmScheduler.getMpSource(c, id);
            if (s == null) return out;
            JSONArray snap = s.optJSONArray("p");
            String k = s.optString("k");
            if ("p".equals(k) || "liked".equals(k) || "album".equals(k) || "artist".equals(k)) {
                String lib = library(c, editionOf(c, id));
                if (lib != null) {
                    JSONObject root = new JSONObject(lib);
                    if ("liked".equals(k)) {
                        JSONArray lk = root.optJSONArray("liked");
                        if (lk != null) snap = lk;
                    } else {
                        String key = "album".equals(k) ? "albums" : ("artist".equals(k) ? "artists" : "playlists");
                        JSONArray groups = root.optJSONArray(key);
                        String plId = s.optString("pl");
                        for (int i = 0; groups != null && i < groups.length(); i++) {
                            JSONObject g = groups.getJSONObject(i);
                            if (plId.equals(g.optString("id"))) { snap = g.optJSONArray("p"); break; }
                        }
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
