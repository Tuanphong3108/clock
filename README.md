# Clock

Ứng dụng đồng hồ **Material Design 3 Expressive** cho Android (nền tối + **Material You** dynamic colors trên Android 12+): giao diện web kết hợp vỏ native WebView, lưu và lập lịch báo thức hoàn toàn ở tầng Android native.

## Tính năng chính

- **Chuông báo**: lập lịch chính xác (`setAlarmClock`, hỗ trợ Direct Boot), lặp theo ngày, tạm hoãn, bỏ qua lần kế tiếp, báo thức sắp tới chỉ thông báo 1 lần (và tự báo lại nếu bị xoá), màn hình báo thức toàn màn hình tự chứa (`alarm.html`).
- **Đồng hồ thế giới**: hỗ trợ đồng hồ số/kim, hiển thị giây, múi giờ nhà và tìm kiếm múi giờ/thành phố (có fallback offline).
- **Hẹn giờ**: nhiều bộ đếm chạy song song, vòng tiến trình gợn sóng MD3E, đồng bộ 2 chiều WebView ↔ native (`LiveStateStore`), màn hình hết giờ toàn màn hình (`timer.html`), thông báo **chronometer** đếm ngược hỗ trợ **Android 16+ Live Updates**.
- **Bấm giờ**: hiển thị chính xác **0.01s** mượt mà bằng `requestAnimationFrame` (tự tạm dừng khi rời tab/ẩn app), lưu vòng (Lap) & đánh dấu vòng nhanh nhất, đồng bộ nút bấm trên thông báo Live Updates.
- **Liên kết Media Player (`Tuanphong3108/music-player`)**: chọn chuông báo thức/hẹn giờ trực tiếp từ **Bài hát đã thích (Yêu thích)**, **Danh sách phát**, **Album** (có ảnh bìa), **Nghệ sĩ** và **Bài hát**, hỗ trợ **Smart Shuffle** và cập nhật danh sách live khi chuông reo.
- **Tích hợp Trợ lý (`AlarmClock` intents)**: hỗ trợ `SET_ALARM`, `SET_TIMER`, `SHOW_ALARMS`, `SHOW_TIMERS`, `DISMISS_ALARM`, `SNOOZE_ALARM`, `DISMISS_TIMER` cho Gemini / Google Assistant / Routines / Tasker.
- **Widget & Adaptive Icon**: 4 widget (Đồng hồ kim, Kỹ thuật số, Xếp chồng, Thế giới) + bộ **Adaptive Icon** vector 3 lớp (hỗ trợ Themed Icon Android 13+).
- **Offline & Cập nhật**: Service Worker (`sw.js`) cache sẵn app shell, tự kiểm tra bản mới qua GitHub Releases.

## Cấu trúc thư mục

- `index.html`, `css/`, `js/`: UI chính (GitHub Pages + bản đóng gói offline trong APK).
- `sw.js`: Service Worker quản lý cache (`CACHE_VERSION`).
- `android/`: vỏ Android native (`AlarmScheduler`, `LiveStateStore`, `MediaLink`, `AlarmClockIntentActivity`, `RingService`, Widgets).
- `android/app/src/main/assets/`: các trang tự chứa (`alarm.html`, `timer.html`, `widget-config.html`).
- `android/app/src/main/res/mipmap-anydpi-v26/`: bộ Adaptive Icon (`ic_launcher`, `ic_launcher_round`).

## Build & Phát hành

- Push lên nhánh `main` → GitHub Actions (`.github/workflows/android.yml`) tự build APK release và đăng bản mới lên **GitHub Releases**.

