# Vĩ Lương Business (Android)

Ứng dụng Android: giao diện kính lỏng trong WebView (`app/src/main/assets/www`) + phần lõi Android Native (Java, không thư viện ngoài).

## Cấu trúc
- `app/src/main/java/com/viluong/business/`
  - `MainActivity` WebView, chọn ảnh/video, định vị, sao lưu/khôi phục (SAF), danh bạ
  - `Bridge` cầu nối JS ⇄ Native (SpeechRecognizer, TTS, thông báo, quyền, in, gọi, chia sẻ)
  - `Tts` MỘT đầu mối Native TTS (hàng đợi, chia đoạn dài, báo khi đọc xong)
  - `NotificationService` đọc thông báo nền, lọc theo app và khung giờ, không đọc trùng, lưu SQLite
  - `Db` SQLite hàng đợi thông báo; `OverlayService` nút nổi; `OverlayCard` thẻ phát hiện tiền cọc; `BootReceiver`
- `app/src/main/assets/www/index.html` giao diện, `native.js` nối giao diện với Native

## Build APK
**Cách 1 (GitHub, không cần Android Studio):** đưa toàn bộ thư mục lên một repo GitHub (giữ thư mục ẩn `.github/workflows`), vào tab **Actions > Build Vi Luong Business APK > Run workflow**, tải artifact `VI_LUONG_BUSINESS_debug_apk` (file `app-debug.apk`).

**Cách 2 (Android Studio):** File > Open thư mục này, để Studio tự đồng bộ Gradle (dự án chưa kèm gradle wrapper, hãy chọn dùng wrapper mặc định khi Studio hỏi), rồi Build > Build APK(s).

Bản Release cần keystore để cài được. Xem `docs/HUONG_DAN.md`.

Xem `docs/BAO_CAO_KIEM_THU.md` để biết chức năng nào đã kiểm tra, chưa kiểm tra, chưa hỗ trợ.
