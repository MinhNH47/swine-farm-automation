# TCDASH · 16/12/2026 · Dashboard

## Testcase

Google Sheets live Testcases A152:I192. TCDASH_001–041. Kiểm 38 hàm riêng, tên, tag, DisplayName, Scenario Type khớp mã. Còn thiếu TCDASH_029–031. Mốc đối chiếu 92abcf9.

## File đã thêm hoặc sửa

- tests/.../dashboard/*.kt đổi mã 014–026 thành 016–028, 027–036 thành 032–041. 013 cũ kiểm đường tổng được thay bằng giữ bộ lọc. Thêm 014–015 kiểm một phần bộ lọc và biểu đồ. Đổi mức Medium, Low. Bổ sung mốc 50 dòng ở 024, tab nền ở 032 và 6 ô điện thoại.
- DashboardPage.kt bổ sung điều khiển thời gian và biểu đồ. DashboardSpec.kt bỏ kiểm cứng tên khóa của ca 001.

## Lệnh chạy

gradlew.bat :tests:test --test-dry-run -PincludeTags=TCDASH --offline

## Kết quả topic code chạy

| Phạm vi | Kết quả | Ghi chú |
|---|---|---|
| 001–028, 032–041 | Compile và dry-run thành công | Secret scan đạt 4 khóa. Không kết luận Pass. |

## Muốn reviewer soi kỹ

- Chưa kiểm UI/DOM hoặc chạy ứng dụng. Cần nhãn EN của ô thời gian SF_DASH_ALERT_TIME_EN, SF_DASH_PROCESS_TIME_EN, ô chênh lệch SF_DASH_DIFFERENCE_EN/VI và SF_DASH_PPE_EN. 014 cần SF_DASH_30_DAYS_EN. Trình duyệt có thể không thực sự ẩn tab khi chạy headless.
- 006 cần checkpoint dev ngắt/nối. 014 chưa kiểm 422 và đủ các ô. 015 cần schema theo tháng và đối chiếu chiều cao từng đoạn. 026–028 còn kiểm đồ thị cũ, 034–036 chưa đủ dữ liệu theo bộ lọc và biểu đồ mới. Không ghi kết quả theo mã mới khi còn lệch. Chờ hợp đồng API và nhãn chính thức để hoàn thiện.
- Chưa triển khai ba ca 029–031 theo biểu đồ Biosecurity, PPE và Face Monitoring.

## Đã xử lý review

Chờ đối chiếu độc lập.

## Sau khi gộp
TCDASH_006 dùng SF_TEST_CAMERA_ID và SF_DASH_CHECKPOINTS là thư mục có sẵn. Theo dõi camera-offline.ready, camera-online.ready và ghi file .confirmed tương ứng với thời điểm ISO UTC thực tế sau thao tác dây mạng. Dev luôn nối lại nếu lỗi giữa chừng. Không chạy với dữ liệu thật. TCINS kiểm dạng biểu đồ mới, TCLANG dùng chung hai nhãn mobile. Dry-run đạt, chưa có môi trường chạy nghiệp vụ.