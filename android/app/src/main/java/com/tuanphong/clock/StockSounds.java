package com.tuanphong.clock;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;
import java.io.IOException;

/** Âm thanh đóng gói sẵn trong assets/sounds. id dạng "stock_<tên file>". */
final class StockSounds {
    static boolean isStock(String id) {
        return id != null && id.matches("stock_(alarm|timer)_[a-z]+");
    }
    static void setSource(Context c, MediaPlayer p, String id) throws IOException {
        try (AssetFileDescriptor fd = c.getAssets().openFd("sounds/" + id.substring(6) + ".ogg")) {
            p.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
        }
    }
}
