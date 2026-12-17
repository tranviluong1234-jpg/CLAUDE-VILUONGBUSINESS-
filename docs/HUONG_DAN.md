# Hướng dẫn sử dụng và cấu hình

## 1. Cấp quyền (Cài đặt > Quyền trong app)
App mở đúng màn hình cài đặt cho từng quyền. Android không cho app tự cấp:
1. **Micro** và **Thông báo**: bấm Cấp, chọn Cho phép.
2. **Truy cập thông báo** (để đọc Zalo, Messenger, SMS, ngân hàng): bấm Cấp, bật mục "Vĩ Lương Business".
   - Android 13 trở lên với APK cài ngoài Google Play: nếu nút bị mờ, vào *Cài đặt > Ứng dụng > Vĩ Lương Business > dấu ba chấm > Cho phép cài đặt bị hạn chế*, rồi quay lại bật.
3. **Hiện trên ứng dụng khác**: để có nút nổi và thẻ phát hiện tiền cọc.
4. **Bỏ qua tối ưu pin** và **Tự khởi chạy**: bắt buộc trên HONOR/MagicOS, Xiaomi, Oppo... nếu không hệ thống sẽ tắt dịch vụ nền. Trên HONOR: Cài đặt > Pin > Khởi chạy ứng dụng > Vĩ Lương Business > Quản lý thủ công, bật cả 3 công tắc (tự khởi chạy, khởi chạy liên kết, chạy nền).

## 2. Đọc thông báo
Tab **Đọc TB**: bật công tắc đọc, bấm "Quét ứng dụng trên máy", bật công tắc cho từng ứng dụng muốn đọc (Zalo, Messenger, ứng dụng ngân hàng, ứng dụng tin nhắn...). Chọn giờ được đọc (24 ô), khung không làm phiền.
- Khi app đóng hoặc màn hình khóa: dịch vụ nền đọc bằng Native TTS (hàng đợi, không đọc chồng, không đọc trùng trong 8 giây) và lưu SQLite. Khi mở app, tin được nạp vào tab Lịch sử.
- Khi phát hiện tiền cọc lúc app đóng: hiện thẻ nổi có ✕, nút Tạo đơn và Để sau.

## 3. Trợ lý giọng nói
Gọi bằng nút nổi hoặc chạm quả cầu micro. Luồng: nghe (SpeechRecognizer tiếng Việt) → xử lý lệnh → Native TTS đọc → tự mở lại micro. Micro tự dừng khi TTS đang đọc để không thu lại giọng đọc.
Câu hỏi tự do cần API Key AI (Cài đặt > Trợ lý). Chưa nhập thì app báo "Chưa cấu hình API Key AI".
Nghe từ khóa đánh thức liên tục khi ở nền: **chưa hỗ trợ** (cần engine từ khóa riêng).

## 4. Sao lưu
- **Sao lưu ra máy**: lưu file `.json` (không chứa API Key) bằng hộp chọn file của Android; **Khôi phục từ máy** kiểm tra định dạng, hiện số bản ghi trước khi thay thế và báo lại số bản ghi sau khi khôi phục.
- Dữ liệu làm việc được ghi tự động vào file riêng của app (có bản dự phòng `state.bak.json`).
- **Google Drive: chưa hỗ trợ** trong bản này.

## 5. Thêm Google Đăng nhập và Drive (làm sau, cần tài khoản của bạn)
1. Google Cloud Console: tạo dự án, bật Drive API, màn hình đồng ý OAuth, tạo OAuth Client loại Android với `applicationId = com.viluong.business` và SHA-1 của keystore.
2. Thêm thư viện Google Sign-In/Identity và gọi Drive REST (phạm vi `drive.appdata`) từ lớp Native mới; không đặt khóa hay token vào mã nguồn.

## 6. Ký bản Release
Tạo keystore: `keytool -genkeypair -v -keystore vi-luong.jks -alias viluong -keyalg RSA -keysize 2048 -validity 10000`, lưu vào GitHub Secrets (base64) và thêm bước ký vào workflow. Không đưa keystore vào repo.
