package com.tuanphong.clock;

import java.util.Calendar;

/** Ngày lễ VN. Ngày âm lịch tính sẵn theo múi giờ +7 cho 2027-2035. */
final class Holidays {
    // {năm, tháng mùng 1 Tết, ngày mùng 1 Tết, tháng Giỗ Tổ, ngày Giỗ Tổ}
    private static final int[][] LUNAR = {
        {2027,2,6,4,16},{2028,1,26,4,4},{2029,2,13,4,23},{2030,2,2,4,12},{2031,1,23,4,1},
        {2032,2,11,4,19},{2033,1,31,4,9},{2034,2,19,4,28},{2035,2,8,4,17},
    };
    static boolean isHoliday(Calendar c) {
        int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH) + 1, d = c.get(Calendar.DAY_OF_MONTH);
        int md = m * 100 + d;
        if (md == 101 || md == 430 || md == 501 || md == 902) return true;
        for (int[] r : LUNAR) {
            if (r[0] != y) continue;
            if (m == r[3] && d == r[4]) return true;
            Calendar t = (Calendar) c.clone();
            t.set(y, r[1] - 1, r[2]);
            t.add(Calendar.DAY_OF_MONTH, -1); // giao thừa .. mùng 5
            for (int i = 0; i < 6; i++) {
                if (t.get(Calendar.YEAR) == y && t.get(Calendar.MONTH) + 1 == m && t.get(Calendar.DAY_OF_MONTH) == d) return true;
                t.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
        return false;
    }
}
