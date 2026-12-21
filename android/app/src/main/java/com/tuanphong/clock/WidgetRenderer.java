package com.tuanphong.clock;

import android.app.AlarmManager;
import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.*;
import android.os.Build;
import android.text.format.DateFormat;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.TimeZone;

/** Vẽ widget thành Bitmap để dùng được Google Sans Flex (RemoteViews không cho đổi phông). */
final class WidgetRenderer {
    private static Typeface light, regular, medium, heavy;

    static synchronized void initFonts(Context c) {
        if (regular != null) return;
        AssetManager am = c.getAssets();
        light = font(am, "light", "sans-serif-light");
        regular = font(am, "regular", "sans-serif");
        medium = font(am, "medium", "sans-serif-medium");
        heavy = font(am, "heavy", "sans-serif-black");
    }
    private static Typeface font(AssetManager am, String n, String fallback) {
        String path = "fonts/gsf-" + n + ".ttf";
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                Typeface tf = new Typeface.Builder(am, path)
                        .setFontVariationSettings("'ROND' 100")
                        .build();
                if (tf != null) return tf;
            }
            return Typeface.createFromAsset(am, path);
        } catch (Exception e) { return Typeface.create(fallback, Typeface.NORMAL); }
    }

    static final class Pal { int bg, text, muted, accent, num, onNum; }
    static Pal palette(Context c) {
        Pal p = new Pal();
        p.bg = 0xFF191A20; p.text = 0xFFDCE1FF; p.muted = 0xFF8F94AD; p.accent = 0xFFEBD6FF; p.num = 0xFFB9C6F7; p.onNum = 0xFF1F2F60;
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                p.bg = c.getColor(android.R.color.system_neutral1_900);
                p.text = c.getColor(android.R.color.system_accent1_100);
                p.muted = c.getColor(android.R.color.system_accent2_400);
                p.accent = c.getColor(android.R.color.system_accent3_100);
                p.num = c.getColor(android.R.color.system_accent1_200);
                p.onNum = c.getColor(android.R.color.system_accent1_800);
            } catch (Exception ignored) {}
        }
        return p;
    }

    static Bitmap render(Context c, String kind, JSONObject cfg, int w, int h, long nowMs) {
        initFonts(c);
        w = Math.max(48, w); h = Math.max(48, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        Pal p = palette(c);
        boolean is24 = DateFormat.is24HourFormat(c);
        Calendar now = Calendar.getInstance();
        now.setTimeInMillis(nowMs);
        switch (kind) {
            case "analog": analog(cv, p, c, cfg.optString("face", "scallop"), w, h, now); break;
            case "digital": digital(cv, p, c, "clear".equals(cfg.optString("style")), false, w, h, now, is24); break;
            case "stacked": digital(cv, p, c, "clear".equals(cfg.optString("style")), true, w, h, now, is24); break;
            case "world": world(cv, p, c, cfg.optJSONArray("cities"), w, h, nowMs, is24); break;
        }
        return bmp;
    }

    /** Nền mặt đồng hồ "Ngày": đĩa tròn + ô chữ nhật bo tròn + số ngày, vẽ bằng Google Sans Flex để không lệch phông/vị trí. Kim chạy bằng AnalogClock đặt đè lên. */
    static Bitmap dateDial(Context c, int size, long nowMs) {
        initFonts(c);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        Pal pal = palette(c);
        float u = size / 100f;
        cv.drawCircle(50 * u, 50 * u, 49 * u, fill(pal.bg));
        RectF pill = new RectF(66 * u, 42.5f * u, 93 * u, 57.5f * u);
        cv.drawRoundRect(pill, 5 * u, 5 * u, fill(pal.num));
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(nowMs);
        String day = String.valueOf(k.get(Calendar.DAY_OF_MONTH));
        Paint t = text(medium, pal.onNum);
        fit(t, day, pill.width() * 0.62f, 11.5f * u);
        center(cv, day, pill.centerX(), pill.centerY(), t);
        return bmp;
    }

    /** Định dạng ngày ngắn gọn cho chữ cong trên mặt đồng hồ Vỏ sò (đủ 6 ngôn ngữ). */
    private static String shortDate(Context c, Calendar k) {
        String lang = ClockI18n.resolveLang(c);
        int d = k.get(Calendar.DAY_OF_MONTH), m = k.get(Calendar.MONTH) + 1;
        switch (lang) {
            case "vi": return d + " thg " + m;
            case "ja":
            case "zh":
            case "zh-CN":
            case "zh-TW": return m + "月" + d + "日";
            case "ko": return m + "월 " + d + "일";
            default: {
                try {
                    java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("MMM d", java.util.Locale.ENGLISH);
                    fmt.setTimeZone(k.getTimeZone());
                    return fmt.format(k.getTime());
                } catch (Exception e) {
                    return m + "/" + d;
                }
            }
        }
    }

    /** Vẽ chữ ngày tháng xếp cong (không nền) ở vị trí đối diện kim giây (6 giờ) trên mặt Vỏ sò. */
    private static void drawCurvedDate(Canvas cv, String label, float cx, float cy, float arcR, float textSize, int color) {
        Paint t = text(medium, color);
        t.setTextSize(textSize);
        t.setLetterSpacing(0.06f);
        float maxArcLen = (float) (arcR * Math.toRadians(110));
        float w = t.measureText(label);
        if (w > maxArcLen && w > 0) {
            t.setTextSize(textSize * (maxArcLen / w));
        }
        Path arc = new Path();
        RectF oval = new RectF(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
        // Đi ngược chiều kim đồng hồ từ 150° sang 30° qua 90° (6 giờ) để chữ đọc xuôi từ trái sang phải, đỉnh chữ hướng vào tâm
        arc.addArc(oval, 150f, -120f);
        cv.drawTextOnPath(label, arc, 0f, 0f, t);
    }

    /** Vẽ kim giây kèm chữ ngày tháng xếp cong đối diện (180°) cho mặt Vỏ sò để AnalogClock tự xoay liên tục theo từng giây. */
    static Bitmap secondHandWithDate(Context c, String face, int size, long nowMs) {
        initFonts(c);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        Pal pal = palette(c);
        float u = size / 100f;
        float cx = 50f * u, cy = 50f * u;
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(nowMs);
        String label = shortDate(c, k);

        cv.drawCircle(cx, 13.5f * u, 3.2f * u, fill(pal.accent));
        drawCurvedDate(cv, label, cx, cy, 33.5f * u, 6.2f * u, pal.num);
        return bmp;
    }

    // ---------- helpers ----------
    private static Paint text(Typeface tf, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(tf); p.setColor(color); p.setTextAlign(Paint.Align.CENTER);
        if (Build.VERSION.SDK_INT >= 26) {
            try { p.setFontVariationSettings("'ROND' 100"); } catch (Exception ignored) {}
        }
        return p;
    }
    private static void fit(Paint p, String s, float maxW, float maxSize) {
        p.setTextSize(100);
        float w = Math.max(1f, p.measureText(s));
        p.setTextSize(Math.min(maxSize, 100f * maxW / w));
    }
    /** Vẽ chữ canh giữa theo cả chiều ngang lẫn dọc quanh (cx, cy). */
    private static void center(Canvas cv, String s, float cx, float cy, Paint p) {
        Rect r = new Rect();
        p.getTextBounds(s, 0, s.length(), r);
        cv.drawText(s, cx, cy - r.exactCenterY(), p);
    }
    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(color); return p;
    }
    private static Paint stroke(int color, float width) {
        Paint p = fill(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width); p.setStrokeCap(Paint.Cap.ROUND); return p;
    }
    private static final String[] WD_SHORT = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
    private static final String[] WD_FULL = {"Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};
    private static String timeStr(Calendar k, boolean is24) {
        int h = k.get(Calendar.HOUR_OF_DAY), m = k.get(Calendar.MINUTE);
        if (is24) return String.format(java.util.Locale.US, "%02d:%02d", h, m);
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return String.format(java.util.Locale.US, "%d:%02d", h12, m);
    }
    /** Nhãn PM (theo ngôn ngữ) khi 12 giờ và buổi chiều; rỗng nếu không cần. */
    private static String pmOf(Context c, Calendar k, boolean is24) {
        return (!is24 && k.get(Calendar.HOUR_OF_DAY) >= 12) ? ClockI18n.pmLabel(c) : "";
    }
    /** Vẽ giờ canh giữa kèm chữ PM nhỏ bên phải (nếu có). */
    private static void centerPm(Canvas cv, String s, String pm, float cx, float cy, Paint p) {
        if (pm.isEmpty()) { center(cv, s, cx, cy, p); return; }
        Paint q = new Paint(p);
        q.setTextSize(p.getTextSize() * 0.3f);
        q.setTextAlign(Paint.Align.LEFT);
        Paint t = new Paint(p);
        t.setTextAlign(Paint.Align.LEFT);
        float tw = t.measureText(s), gap = p.getTextSize() * 0.06f, pw = q.measureText(pm);
        float x0 = cx - (tw + gap + pw) / 2f;
        Rect r = new Rect(); t.getTextBounds(s, 0, s.length(), r);
        float base = cy - r.exactCenterY();
        cv.drawText(s, x0, base, t);
        cv.drawText(pm, x0 + tw + gap, base, q);
    }
    private static java.util.Locale localeFor(Context c) {
        String lang = ClockI18n.resolveLang(c);
        switch (lang) {
            case "en": return java.util.Locale.ENGLISH;
            case "ja": return java.util.Locale.JAPANESE;
            case "zh": return java.util.Locale.SIMPLIFIED_CHINESE;
            case "ko": return java.util.Locale.KOREAN;
            default: return new java.util.Locale("vi", "VN");
        }
    }
    private static String[] wdShort(Context c) {
        switch (ClockI18n.resolveLang(c)) {
            case "en": return new String[]{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            case "ja": return new String[]{"日", "月", "火", "水", "木", "金", "土"};
            case "zh": return new String[]{"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
            case "ko": return new String[]{"일", "월", "화", "수", "목", "금", "토"};
            default: return WD_SHORT;
        }
    }
    private static String[] wdFull(Context c) {
        switch (ClockI18n.resolveLang(c)) {
            case "en": return new String[]{"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
            case "ja": return new String[]{"日曜日", "月曜日", "火曜日", "水曜日", "木曜日", "金曜日", "土曜日"};
            case "zh": return new String[]{"星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"};
            case "ko": return new String[]{"일요일", "월요일", "화요일", "수요일", "목요일", "금요일", "토요일"};
            default: return WD_FULL;
        }
    }
    private static String dateLine(Context c, Calendar k) {
        String lang = ClockI18n.resolveLang(c);
        if ("vi".equals(lang)) {
            int d = k.get(Calendar.DAY_OF_WEEK) - 1;
            String wd = d == 0 ? "CN" : "Thứ " + (d + 1);
            return wd + ", " + k.get(Calendar.DAY_OF_MONTH) + " thg " + (k.get(Calendar.MONTH) + 1);
        }
        try {
            java.text.SimpleDateFormat fmt;
            switch (lang) {
                case "ja": fmt = new java.text.SimpleDateFormat("M月d日 (E)", java.util.Locale.JAPANESE); break;
                case "zh": fmt = new java.text.SimpleDateFormat("M月d日 E", java.util.Locale.SIMPLIFIED_CHINESE); break;
                case "ko": fmt = new java.text.SimpleDateFormat("M월 d일 (E)", java.util.Locale.KOREAN); break;
                default: fmt = new java.text.SimpleDateFormat("EEE, MMM d", localeFor(c)); break;
            }
            fmt.setTimeZone(k.getTimeZone());
            return fmt.format(k.getTime());
        } catch (Exception e) {
            return wdShort(c)[k.get(Calendar.DAY_OF_WEEK) - 1] + ", " + (k.get(Calendar.MONTH) + 1) + "/" + k.get(Calendar.DAY_OF_MONTH);
        }
    }
    private static String nextAlarm(Context c, boolean is24) {
        try {
            AlarmManager.AlarmClockInfo i = c.getSystemService(AlarmManager.class).getNextAlarmClock();
            if (i == null) return null;
            Calendar k = Calendar.getInstance();
            k.setTimeInMillis(i.getTriggerTime());
            String pmA = pmOf(c, k, is24);
            return wdShort(c)[k.get(Calendar.DAY_OF_WEEK) - 1] + " " + timeStr(k, is24) + (pmA.isEmpty() ? "" : " " + pmA);
        } catch (Exception e) { return null; }
    }
    private static void alarmIcon(Canvas cv, float cx, float cy, float s, int color) {
        Paint p = stroke(color, s * 0.1f);
        cv.drawCircle(cx, cy + s * 0.04f, s * 0.34f, p);
        cv.drawLine(cx, cy + s * 0.04f, cx, cy - s * 0.12f, p);
        cv.drawLine(cx, cy + s * 0.04f, cx + s * 0.12f, cy + s * 0.12f, p);
        cv.drawArc(new RectF(cx - s * 0.48f, cy - s * 0.46f, cx - s * 0.1f, cy - s * 0.08f), 180, 90, false, p);
        cv.drawArc(new RectF(cx + s * 0.1f, cy - s * 0.46f, cx + s * 0.48f, cy - s * 0.08f), 270, 90, false, p);
    }

    // ---------- digital / stacked ----------
    private static void digital(Canvas cv, Pal pal, Context c, boolean clear, boolean stacked, int w, int h, Calendar now, boolean is24) {
        // Luôn lấp đầy toàn bộ khung widget (không chừa lề theo tỉ lệ cố định); chữ co giãn theo cả hai chiều
        float sw = w, sh = h, left = 0, top = 0, cx = w / 2f;
        if (!clear) {
            float rad = Math.min(w, h) * (stacked ? 0.42f : 0.28f);
            cv.drawRoundRect(new RectF(left, top, left + sw, top + sh), rad, rad, fill(pal.bg));
        }
        int main = pal.text;
        String alarm = nextAlarm(c, is24);

        Paint date = text(regular, main);
        Paint time = text(light, main);
        Paint al = text(regular, main);
        if (clear) {
            time.setShadowLayer(sh * 0.02f, 0, sh * 0.008f, 0x99000000);
            date.setShadowLayer(sh * 0.012f, 0, 0, 0xAA000000);
            al.setShadowLayer(sh * 0.012f, 0, 0, 0xAA000000);
        }
        String ds = dateLine(c, now);
        String ts = timeStr(now, is24);
        String pm = pmOf(c, now, is24);
        float pmK = pm.isEmpty() ? 1f : 0.8f;
        if (!stacked) {
            fit(date, ds, sw * 0.8f, sh * 0.09f);
            center(cv, ds, cx, top + sh * (alarm != null ? 0.2f : 0.27f), date);
            fit(time, ts, sw * 0.82f * pmK, Math.min(sh * 0.36f, sw * 0.3f));
            centerPm(cv, ts, pm, cx, top + sh * (alarm != null ? 0.5f : 0.58f), time);
        } else {
            fit(date, ds, sw * 0.84f, sh * 0.05f);
            center(cv, ds, cx, top + sh * 0.12f, date);
            String[] hm = ts.split(":");
            fit(time, "00", sw * 0.7f * pmK, sh * 0.27f);
            center(cv, hm[0], cx, top + sh * (alarm != null ? 0.36f : 0.4f), time);
            centerPm(cv, hm[1], pm, cx, top + sh * (alarm != null ? 0.62f : 0.66f), time);
        }
        if (alarm != null) {
            fit(al, alarm, sw * 0.5f, sh * (stacked ? 0.05f : 0.085f));
            float ay = top + sh * (stacked ? 0.86f : 0.8f);
            float is = al.getTextSize() * 1.15f, tw = al.measureText(alarm);
            float total = is + al.getTextSize() * 0.3f + tw;
            float x0 = cx - total / 2f;
            alarmIcon(cv, x0 + is / 2f, ay, is, main);
            al.setTextAlign(Paint.Align.LEFT);
            Rect r = new Rect(); al.getTextBounds(alarm, 0, alarm.length(), r);
            cv.drawText(alarm, x0 + is + al.getTextSize() * 0.3f, ay - r.exactCenterY(), al);
        }
    }

    // ---------- analog ----------
    private static Path polar(float cx, float cy, float r0, float amp, int lobes, float phase) {
        Path path = new Path();
        for (int i = 0; i <= 360; i++) {
            double t = Math.toRadians(i);
            double r = r0 * (1 + amp * Math.cos(lobes * t + phase));
            float x = (float) (cx + r * Math.cos(t)), y = (float) (cy + r * Math.sin(t));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        return path;
    }
    private static void hand(Canvas cv, float cx, float cy, float deg, float from, float to, Paint p) {
        double a = Math.toRadians(deg - 90);
        float cs = (float) Math.cos(a), sn = (float) Math.sin(a);
        cv.drawLine(cx + cs * from, cy + sn * from, cx + cs * to, cy + sn * to, p);
    }
    private static void analog(Canvas cv, Pal pal, Context c, String face, int w, int h, Calendar now) {
        float s = Math.min(w, h), R = s / 2f, cx = w / 2f, cy = h / 2f;
        Paint bg = fill(pal.bg);
        switch (face) {
            case "scallop": cv.drawPath(polar(cx, cy, R * 0.94f, 0.05f, 12, 0), bg); break;
            case "clover": cv.drawPath(polar(cx, cy, R * 0.9f, 0.115f, 4, (float) Math.PI), bg); break;
            default: cv.drawCircle(cx, cy, R * 0.98f, bg);
        }
        int hh = now.get(Calendar.HOUR), mm = now.get(Calendar.MINUTE);
        float hourDeg = (hh + mm / 60f) * 30f, minDeg = mm * 6f;
        switch (face) {
            case "numbers": {
                Paint n = text(heavy, pal.num);
                n.setTextSize(R * 0.4f);
                center(cv, "12", cx, cy - R * 0.62f, n);
                center(cv, "3", cx + R * 0.64f, cy, n);
                center(cv, "6", cx, cy + R * 0.62f, n);
                center(cv, "9", cx - R * 0.64f, cy, n);
                hand(cv, cx, cy, hourDeg, 0, R * 0.46f, stroke(pal.muted, R * 0.1f));
                hand(cv, cx, cy, minDeg, 0, R * 0.8f, stroke(pal.text, R * 0.04f));
                break;
            }
            case "date": {
                RectF pill = new RectF(cx + R * 0.32f, cy - R * 0.15f, cx + R * 0.86f, cy + R * 0.15f);
                cv.drawRoundRect(pill, R * 0.1f, R * 0.1f, fill(pal.num));
                Paint d = text(medium, pal.onNum);
                d.setTextSize(R * 0.2f);
                center(cv, String.valueOf(now.get(Calendar.DAY_OF_MONTH)), pill.centerX(), pill.centerY(), d);
                hand(cv, cx, cy, hourDeg, 0, R * 0.44f, stroke(pal.muted, R * 0.11f));
                hand(cv, cx, cy, hourDeg, 0, R * 0.44f, stroke(pal.bg, R * 0.055f));
                hand(cv, cx, cy, minDeg, 0, R * 0.8f, stroke(pal.text, R * 0.04f));
                break;
            }
            case "clover": {
                hand(cv, cx, cy, hourDeg, 0, R * 0.4f, stroke(pal.muted, R * 0.12f));
                hand(cv, cx, cy, minDeg, 0, R * 0.72f, stroke(pal.text, R * 0.045f));
                break;
            }
            default: {
                hand(cv, cx, cy, hourDeg, 0, R * 0.38f, stroke(pal.muted, R * 0.13f));
                hand(cv, cx, cy, minDeg, 0, R * 0.62f, stroke(pal.text, R * 0.13f));
            }
        }
        float secDeg = now.get(Calendar.SECOND) * 6f;
        if (face.equals("scallop")) {
            cv.save();
            cv.rotate(secDeg, cx, cy);
            cv.drawCircle(cx, cy - R * 0.73f, R * 0.064f, fill(pal.accent));
            drawCurvedDate(cv, shortDate(c, now), cx, cy, R * 0.67f, R * 0.124f, pal.num);
            cv.restore();
        } else {
            hand(cv, cx, cy, secDeg, -R * 0.14f, R * 0.85f, stroke(pal.text, R * 0.022f));
            cv.drawCircle(cx, cy, R * 0.052f, fill(pal.accent));
        }
    }

    // ---------- world ----------
    private static void world(Canvas cv, Pal pal, Context c, JSONArray cities, int w, int h, long nowMs, boolean is24) {
        int n = cities == null ? 0 : Math.min(3, cities.length());
        if (n == 0) return;
        float gap = h * 0.04f, tw = (w - gap * (n - 1)) / n;
        float rad = Math.min(tw, h) * 0.2f;
        String[] wds = wdFull(c);
        for (int i = 0; i < n; i++) {
            JSONObject o = cities.optJSONObject(i);
            if (o == null) continue;
            TimeZone tz = TimeZone.getTimeZone(o.optString("tz", "UTC"));
            Calendar k = Calendar.getInstance(tz);
            k.setTimeInMillis(nowMs);
            float x = i * (tw + gap);
            cv.drawRoundRect(new RectF(x, 0, x + tw, h), rad, rad, fill(pal.bg));
            float cx = x + tw / 2f;
            Paint name = text(regular, pal.text), time = text(light, pal.text), day = text(regular, pal.text);
            String ts = timeStr(k, is24);
            fit(name, o.optString("name"), tw * 0.84f, h * 0.12f);
            center(cv, o.optString("name"), cx, h * 0.2f, name);
            String pmW = pmOf(c, k, is24);
            fit(time, "00:00", tw * 0.86f * (pmW.isEmpty() ? 1f : 0.75f), h * 0.36f);
            centerPm(cv, ts, pmW, cx, h * 0.5f, time);
            fit(day, wds[4], tw * 0.7f, h * 0.12f);
            center(cv, wds[k.get(Calendar.DAY_OF_WEEK) - 1], cx, h * 0.8f, day);
        }
    }
}
