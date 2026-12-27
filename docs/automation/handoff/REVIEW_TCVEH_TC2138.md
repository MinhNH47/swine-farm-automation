# Review TCVEH_TC2138
Lượt 1: code `6302145`, bàn giao `d9beb11` (nền `ba17d1e`) · Ngày: 27/12/2026 · Kết luận: **đang review**, đã xong nhóm 001–020

TC lấy từ `tc/TCVEH.md` bản 21:38 ngày 25/12, không đọc lại sheet. Không chạy ca nào trên web, không gửi request tới QA.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Chạy | `VehiclePassSupport.kt:359-362` | `assertEvent` đã có mã event từ API nhưng lại tìm dòng trên bảng theo tên. `waitForEvent` chờ đúng một phần tử, có hai dòng cùng tên thì Playwright báo strict mode chứ không phải hết giờ, ca Fail sai. Câu lỗi còn kèm tên event, tên có biển số thì lộ biển của xe thật vào báo cáo. Hàm cũ, phần này có từ trước | 014, 015, 016, 017 dùng chung xe ở `SF_TCVEH_FLOW_PLATE`. Web đặt cùng một tên event cho các lượt của một xe thì từ ca thứ hai trở đi đều Fail | Tìm dòng theo mã event (`hasEventId`, `rows()` của `EventsPage` đã có mã, mức, trạng thái) |
| R2 | Trung bình | Luồng | `VehiclePassTest.kt:82` | Bước 7 của 013 chỉ nhận xác nhận khi cổng không tự mở. Cổng tự mở thì người trực không xác nhận, 10 phút sau ca ra "Blocked: hết hạn chờ", giống hệt lúc không ai trả lời. Đây là Expected chính của ca, và bước 8–10 cũng không chạy. Trái PB-096. Dòng này có từ trước đợt sửa | Cổng thật tự mở khi xe đạt đủ 3 bước: báo cáo ghi Blocked, không có Fail | Cho người trực ghi kết quả có hoặc không vào tệp như PB-096, "có" thì Fail, không trả lời thì ghi blocker rồi chạy tiếp bước 8–10 |
| R3 | Thấp | Logic | `VehiclePassTest.kt:47` | Bước 4 của 003 đòi 5 box bằng 0 lúc 00:01:05. Xe khác qua cổng sau 00:00 thì box đúng vẫn lớn hơn 0, ca Fail sai | Một xe thật qua cổng lúc 00:00:30 | So với số đếm từ API nhật ký ngày mới, hoặc có lượt mới thì ghi blocker |
| R4 | Thấp | Logic | `VehiclePipelineTest.kt:81-86` | Bước 2 của 008 chưa kiểm dòng giá trị đang áp dụng trước khi lưu, Expected 2 có nêu dòng này | Dòng đang áp dụng trống hoặc sai số lúc mở trang: bước 2 vẫn đạt | Thêm `isApplied(block, original)` |

R3, R4 không chặn gộp.

## Nhóm 001–020

Đã đối chiếu từng bước, dữ liệu, Expected của 20 ca. 001, 002, 004–007, 009–012, 014–020 không có lỗi riêng của ca, 014–020 chịu R1 qua hàm chung.

**Lượt của lần chạy này.** Lượt nhận theo biển số và giờ từ lúc nhờ dev phát, lượt không đọc được biển thì loại thêm các lượt đã có từ trước. Khối trên trang phải chưa đúng điều kiện trước khi phát, nếu không là Blocked. Event của xe khác làm số đếm không kết luận được thì ca ghi Blocked, không Pass.

**Trả trạng thái.** Pipeline, thời gian khử trùng, thời gian cách ly đăng ký việc trả trước lần ghi đầu, chạy cả khi Fail hoặc Blocked, trả xong có chờ và đọc lại API.
