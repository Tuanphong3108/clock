# Clock

Đồng hồ Material 3 Expressive cho Android: UI web + vỏ WebView (cấu trúc giống music-player).

- `index.html`, `css/`, `js/`: UI chính (GitHub Pages, có bản đóng gói sẵn trong APK để chạy offline)
- `android/`: vỏ Android. Báo thức được lưu và lên lịch hoàn toàn ở native
- `android/app/src/main/assets/alarm.html`: màn báo thức ở màn hình khóa, một file tự chứa
- Push vào `main` → GitHub Actions build APK và tạo release
