# Báo cáo kiểm thử (trung thực)

Môi trường tạo dự án **không có Android SDK, không có điện thoại, không có mạng, không có tài khoản Google**. Vì vậy:
- Build Gradle và mọi chức năng chạy trên thiết bị đều chưa được kiểm tra.
- Lần build đầu trên GitHub Actions là phép thử thật đầu tiên. Nếu đỏ, gửi log để sửa.

## Đã kiểm tra
| Hạng mục | Trạng thái | Ghi chú |
|---|---|---|
| Cú pháp toàn bộ file Java (bộ phân tích javac) | PASS | chỉ cú pháp, chưa biên dịch với Android SDK |
| Cú pháp `index.html`, `native.js` | PASS | |
| Nạp `index.html` + `native.js` với cầu nối giả | PASS | không lỗi khi khởi động |
| Bộ phân tích câu lệnh tạo đơn, phân loại thông báo, định dạng tên và địa chỉ | PASS | thử với đầu vào mẫu |

## Chưa kiểm tra
| Hạng mục | Trạng thái |
|---|---|
| Build Gradle Debug / Release | NOT TESTED |
| Cài APK và mở lần đầu | NOT TESTED |
| Gọi trợ lý, nói lệnh nhiều lượt, nghe → AI → TTS → mở lại micro | NOT TESTED |
| Đọc tin Zalo, Messenger, SMS, ngân hàng (màn hình khóa, ứng dụng ở nền) | NOT TESTED |
| Nhiều thông báo liên tục không đọc chồng | NOT TESTED |
| Thẻ nổi phát hiện tiền cọc, nút Tạo đơn, Để sau, ✕ | NOT TESTED |
| Lưu lịch sử thông báo (SQLite) sau khi khởi động lại máy | NOT TESTED |
| Lưu dữ liệu làm việc, sao lưu và khôi phục ra file | NOT TESTED |
| Chọn ảnh/video, danh bạ, định vị, in qua hệ thống (PDF) | NOT TESTED |
| Tương thích HONOR MagicOS (pin, tự khởi chạy) | NOT TESTED |

## Chưa hỗ trợ / BLOCKED (nút đã vô hiệu hóa trong giao diện)
| Hạng mục | Lý do |
|---|---|
| Đăng nhập Google, Google Drive sao lưu và khôi phục | BLOCKED: cần OAuth client của bạn |
| Đồng bộ Lịch Google | BLOCKED: cần OAuth |
| Nghe từ khóa "OK trợ lý" liên tục ở nền | chưa làm (cần engine từ khóa) |
| Tắt trợ lý khi bỏ túi, lắc 2 lần để gọi | chưa làm |
| Âm "ting" bật/tắt | không điều khiển được (do dịch vụ nhận dạng của hệ thống) |
| Đọc cuộc gọi đến | chưa làm |
| Cảnh báo thời tiết | chưa có nguồn dữ liệu |
| Kết quả xổ số | chưa có nguồn dữ liệu (app mở trang kết quả) |
| In nhiệt Bluetooth/ESC-POS, lưu phiếu JPG | chưa làm (hiện in qua hệ thống, chọn Lưu PDF) |
| Trình phát nhạc/phim trong app | chưa làm (mở YouTube trên máy) |
| Tải gói TTS và giọng riêng | dùng giọng của Android; chỉnh cao độ, tốc độ |
| Logo ngân hàng bản gốc | hình mô phỏng theo màu thương hiệu |
| Hình ảnh video trong kho sau khi mở lại app | chưa lưu video, chỉ lưu ảnh |
