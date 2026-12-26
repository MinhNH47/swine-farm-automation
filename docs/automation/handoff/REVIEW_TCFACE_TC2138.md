# Review TCFACE_TC2138
Lượt 1: code `c5e32f3`, bàn giao `671acc5` (nền `e03a20d`) · Ngày: 27/12/2026 · Kết luận: đang review, xem tiến độ từng nhóm ở dưới

TC lấy từ `tc/TCFACE.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA.

## Tiến độ

| Nhóm | Ca | Trạng thái |
| --- | --- | --- |
| 1. Nhật ký và lượt qua cổng | 001–021, 042, 043, 045, 046 | Đã đọc xong |
| 2. Đăng ký thủ công | 022–030 | Chờ ghi |
| 3. Đăng ký hàng loạt | 031–036 | Chờ ghi |
| 4. Danh sách hồ sơ | 037–041, 044 | Chờ ghi |

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 28 lớp offline | 178/178 Pass, 0 Skip |
| Dry-run TCFACE | 46 ca, 46 mã, không trùng |
| Dry-run toàn dự án | 655 bài, 477 TC_ID, không trùng mã |
| `git diff --check` trên `e03a20d..671acc5` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R4 | Trung bình | Luồng | `FaceZones.kt:35`, `FaceWithoutZoneTest.kt:32-48, 69-73` | TCFACE_046 coi mọi response thiếu cả 4 trường là "chưa có vùng", nên khai sai `SF_TCFACE_ROI_FIELDS` cũng ra "chưa có vùng" và ca vẽ đè lên vùng có thật. Lúc trả lại, ca so "không đọc được" với "không đọc được", thấy bằng nhau nên không nhờ dev xóa. Vùng ô nhỏ ở bước 1 cũng chỉ ghi Blocked rồi vẽ đè | Khai sai tên trường: bước 6 Fail sau khi đã lưu vùng test, phần trả lại không báo gì | Đọc vùng của `SF_TCFACE_CAMERA_ID` trước để chứng minh tên trường đúng; hai camera phải khác nhau; API trả vùng ô nhỏ thì vẫn kiểm bước 2–5 rồi dừng trước khi vẽ |
| R5 | Trung bình | Bảo mật | `RegisteredListPage.kt` (`search`), gọi từ `FaceProfilePassTest.kt:90, 98, 118` | 043, 045 điền họ tên người A vào ô tìm bằng `fill`. Lỗi Playwright có kèm giá trị đang điền, rồi vào JUnit XML và Allure | Ô tìm bị khóa hoặc chưa hiện khi gọi `findNamed(personA)` | Thay lỗi Playwright bằng câu không kèm giá trị, như `LoginPage.fillPassword`. Thêm bài offline |
