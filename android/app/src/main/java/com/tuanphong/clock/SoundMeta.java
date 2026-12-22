package com.tuanphong.clock;

import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Metadata cơ bản (tên bài, tác giả, ảnh bìa) của âm thanh mặc định / tệp thêm từ ngoài / âm thanh có sẵn. */
final class SoundMeta {
    static final class Meta {
        String title = "";
        String artist = "";
        boolean hasCover;
    }

    private static String clean(String s) {
        if (s == null) return "";
        s = s.trim();
        return "<unknown>".equalsIgnoreCase(s) || "unknown artist".equalsIgnoreCase(s) ? "" : s;
    }

    static Uri defaultUri(Context c) {
        Uri u = null;
        try { u = RingtoneManager.getActualDefaultRingtoneUri(c, RingtoneManager.TYPE_ALARM); } catch (Exception ignored) {}
        if (u == null) { try { u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM); } catch (Exception ignored) {} }
        return u;
    }

    private static File coverFile(Context c, String key) {
        File d = new File(c.createDeviceProtectedStorageContext().getCacheDir(), "soundcov");
        if (!d.exists()) d.mkdirs();
        return new File(d, key.replaceAll("[^A-Za-z0-9_]", "_") + ".img");
    }

    /** Đọc metadata + trích ảnh bìa nhúng (nếu có) vào bộ nhớ đệm. id: "default" hoặc "custom_*". */
    static Meta read(Context c, String id) {
        Meta m = new Meta();
        MediaMetadataRetriever r = null;
        try {
            r = new MediaMetadataRetriever();
            String key;
            if ("default".equals(id)) {
                Uri u = defaultUri(c);
                if (u == null) return m;
                r.setDataSource(c, u);
                key = "default_" + Math.abs(u.toString().hashCode());
            } else {
                String path = AlarmScheduler.getCustomSoundPath(c, id);
                if (path == null || !new File(path).exists()) return m;
                r.setDataSource(path);
                key = id;
            }
            m.title = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE));
            String ar = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST));
            if (ar.isEmpty()) ar = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST));
            m.artist = ar;
            byte[] pic = r.getEmbeddedPicture();
            if (pic != null && pic.length > 0) {
                File f = coverFile(c, key);
                if (!f.exists() || f.length() != pic.length) {
                    try (FileOutputStream o = new FileOutputStream(f)) { o.write(pic); }
                }
                m.hasCover = true;
            }
        } catch (Throwable ignored) {
        } finally {
            if (r != null) { try { r.release(); } catch (Throwable ignored) {} }
        }
        return m;
    }

    /** Đọc metadata trực tiếp từ FileDescriptor của bài đang phát để tránh lệch tên/tác giả/ảnh bìa với cache thư viện. */
    static Meta readFd(Context c, java.io.FileDescriptor fd, String coverKey) {
        Meta m = new Meta();
        if (fd == null) return m;
        MediaMetadataRetriever r = null;
        try {
            r = new MediaMetadataRetriever();
            r.setDataSource(fd);
            m.title = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE));
            String ar = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST));
            if (ar.isEmpty()) ar = clean(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST));
            m.artist = ar;
            if (coverKey != null && !coverKey.isEmpty()) {
                byte[] pic = r.getEmbeddedPicture();
                File f = coverFile(c, coverKey);
                if (pic != null && pic.length > 0) {
                    if (!f.exists() || f.length() != pic.length) {
                        try (FileOutputStream o = new FileOutputStream(f)) { o.write(pic); }
                    }
                    m.hasCover = true;
                } else if (f.exists()) {
                    try { f.delete(); } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (r != null) { try { r.release(); } catch (Throwable ignored) {} }
        }
        return m;
    }

    /** Tên bài: thẻ Title, không có thì tên tệp (custom lưu sẵn tên tệp), mặc định thì tên chuông hệ thống. */
    static String title(Context c, String id, Meta m, String storedName) {
        if (m != null && !m.title.isEmpty()) return m.title;
        if (storedName != null && !storedName.trim().isEmpty()) return storedName.trim();
        if ("default".equals(id)) {
            try {
                Uri u = defaultUri(c);
                Ringtone rt = u == null ? null : RingtoneManager.getRingtone(c, u);
                String t = rt == null ? null : rt.getTitle(c);
                if (t != null && !t.trim().isEmpty()) return t.trim();
            } catch (Exception ignored) {}
        }
        return "";
    }

    static String artistOrUnknown(Context c, String artist) {
        String a = clean(artist);
        return a.isEmpty() ? ClockI18n.str(c, "unknown_artist") : a;
    }

    // Luồng ảnh bìa theo id âm thanh: stock lấy từ assets/covers, custom và default lấy ảnh nhúng.
    static InputStream openCover(Context c, String id) {
        try {
            if (id == null) return null;
            if (id.matches("stock_[a-z0-9_]+")) {
                return c.getAssets().open("covers/" + id.substring(6) + ".jpg");
            }
            if ("default".equals(id) || id.matches("custom_[0-9]+") || id.matches("mpcov_[0-9]+")) {
                String key;
                if (id.matches("mpcov_[0-9]+")) {
                    key = id;
                } else {
                    Meta m = read(c, id);
                    if (!m.hasCover) return null;
                    if ("default".equals(id)) key = "default_" + Math.abs(String.valueOf(defaultUri(c)).hashCode());
                    else key = id;
                }
                File f = coverFile(c, key);
                if (!f.exists()) return null;
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                byte[] all = new byte[(int) f.length()];
                int off = 0, n;
                while (off < all.length && (n = in.read(all, off, all.length - off)) > 0) off += n;
                in.close();
                return new ByteArrayInputStream(all);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    static boolean hasStockCover(Context c, String id) {
        if (id == null || !id.matches("stock_[a-z0-9_]+")) return false;
        try (InputStream in = c.getAssets().open("covers/" + id.substring(6) + ".jpg")) { return true; }
        catch (Throwable t) { return false; }
    }
}
