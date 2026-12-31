# Review TC30A

Lượt 2 · Commit `14dac99691023f004c156037ab1464f07ccf8dc2` · 31/12/2026 · Kết luận **Đạt cho tích hợp**, TCFMON_012 và TCFMON_014 **CHỜ XÁC NHẬN**.

Lượt 1 · Commit `4c956e24327ba7370651d55ca67b0fcc77e6a38b` · 30/12/2026 · Kết luận **Cần sửa** (R1–R2).

Đối chiếu độc lập Google Sheet Testcases `A404:I413`, `A414:I438`, `A439:I504`. Cả 101 mã khớp tên hàm, `@Test`, tag mã, tag loại kịch bản và tiền tố `@DisplayName`. Kiểm chứng trên worktree `review/veh-fmon-fpz-3012`.

| Module | Phạm vi | Kết luận code và offline |
| --- | --- | --- |
| TCFPZ | 001–010, 10 mã | Đạt. 008 nhận số lượt thực tế ở hai điểm và giữ kết quả sai khi hoàn nguyên. |
| TCFMON | 001–025, 25 mã | Đạt cho tích hợp. R2 đã sửa. 012 và 014 **CHỜ XÁC NHẬN**, dừng trước thao tác. |
| TCVEH | 001–066, 66 mã | Đạt. R1 đã sửa. 059 bước 4 và 6 có checkpoint, cần dev xác nhận màn để kiểm tại trại. |

## Kết quả chạy lượt 1

| Kiểm | Kết quả | Ghi chú |
| --- | --- | --- |
| `build -x test` | Đạt | Biên dịch đến các lớp test |
| Đối chiếu tĩnh cột A, C | 101/101 | Không thiếu, dư hoặc trùng |
| `git diff --check 7e173f00 HEAD` | Đạt | |
| 16 lớp offline trong bàn giao | 113/113, 0 lỗi, 0 bỏ qua | `MonitoringControlsOfflineTest` đạt 6/6, gồm fixture bấm Stop |
| `:tests:secretScan` | Đạt | Quét 4 khóa |
| Chạy web | Chưa chạy | |

## Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Logic | `VehicleTimingTest.kt:91` và `:164`–`:184` | TCVEH_065 `I503` bước 7 đối chiếu thời gian phun, cách ly và quyết định của ba lượt. Lượt 2 dừng trước khu cách ly dùng `isolation = null`, vì vậy bỏ cả kiểm nhật ký và trường API về thời gian cách ly của lượt này. | Đọc code. Cho API trả thời gian cách ly khác nhật ký ở riêng lượt 2, các kiểm tra còn lại vẫn có thể đạt. | Phân biệt lượt chưa cách ly với trường không thuộc phạm vi. Đối chiếu giá trị UI và API biểu diễn chưa cách ly theo hợp đồng dev. Nếu thiếu hợp đồng, ghi Blocked riêng kiểm tra này. |
| R2 | Thấp | Luồng | `RecognitionTest.kt:162`–`:171`, `PassSupport.kt:143`–`:156` | TCFMON_014 bước 3 có checkpoint yêu cầu clip hoặc dữ liệu và số 1–2 frame. Khi bằng chứng bước 3 thiếu hoặc mẫu đi quá số frame, `blocked` dừng luôn bước 4 và 5 dù fixture có thể dùng để kiểm tiếp lượt đứng đủ ba giây. | Đọc code. Xác nhận lượt đi mép vùng và để trống số frame. Test dừng trước lượt đứng trong vùng. | Ghi Blocked riêng bước 3, chạy bước 4–5 nếu pipeline vẫn chạy và lấy mốc box mới để đo lượt bước 4. |

### Kiểm lại lượt 2

| Kiểm | Kết quả |
| --- | --- |
| Biên dịch và 16 lớp offline trọng tâm | 113/113 đạt, gồm fixture bấm Stop |
| TCFMON_012 và TCFMON_014 | 2 Blocked có chủ đích. XML ghi `TestAbortedException` tại `BaseTest.startSession:85`, lần lượt nêu F425 và F427. Stack không đi qua `ServerCheck` hoặc `DriverManager`. |
| `git diff --check` và `:tests:secretScan` | Đạt, quét 4 khóa |

| Mục | Kết luận | Bằng chứng |
| --- | --- | --- |
| R1 | Đã sửa | `VehicleTimingTest.checkTurns` kiểm cả ba lượt TCVEH_065. Lượt 2 so giá trị biểu diễn chưa cách ly trên nhật ký và API, kể cả hợp đồng API trả JSON null. Thiếu giá trị quy ước thì ghi Blocked ngay phần đó. |
| R2 | Đã sửa luồng, ca **CHỜ XÁC NHẬN** | Bước 3 và bước 4–5 ở các nhánh `independently`. Bước 4 đọc lại mốc box. Kiểm qua diff, bước 3–5 chờ điều kiện chạy được xác nhận. |
| TCFMON_012/014 | **CHỜ XÁC NHẬN** | `BaseTest.startSession` gọi `checkPreconditions` ngay sau khi xác định mã TC, trước khi lấy đích trình duyệt, kiểm máy chủ hoặc khởi tạo phiên. `MonitoringSupport` chặn đúng hai mã, nêu F425 hoặc F427. Dọn phiên bỏ qua khi trình duyệt chưa khởi động. |
| TCVEH_059 | Bổ sung kiểm bước 4 và 6 | Checkpoint thu giờ mở, khu vực, biển số và giờ xe tới. Code so với lượt API và đọc lịch sử đèn theo giờ mở. Cần dev xác nhận màn, sau đó mới kiểm thiết bị tại trại. |

## Phân loại TC lỗi

| TC_ID | Bàn giao | Review | Lý do |
| --- | --- | --- | --- |
| TCVEH_065 | Đã thêm ca | Lỗi test | R1 |
| TCFMON_014 | Đã yêu cầu đối chứng frame | Lỗi luồng test khi thiếu hoặc sai fixture bước 3 | R2 |
| TCVEH_059 | Bước 4 và 6 còn Blocked | Cần hợp đồng thao tác | Xác nhận màn nào mở đúng lượt, nội dung nào chứng minh đúng lượt, và mốc đèn tắt. |
| TCVEH_058 | Đã chọn ngắt mạng | Phạm vi offline, phương án ngắt điện chờ lần chạy thích hợp | Sheet có hai điều kiện khôi phục, 2 phút khi nối mạng và 5 phút khi nối nguồn. |

## Đề xuất thêm vào PLAYBOOK

- Khi TC so dữ liệu nhiều lượt, mô hình test cần phân biệt trạng thái chưa được thực hiện với trường ngoài phạm vi kiểm tra.

## Việc tiếp theo cho agent code

F425 và F427 ghi cả hai điều kiện pipeline dừng và chạy. Theo H/I, camera đích đang chạy từ đầu. Với 012, kiểm vùng mới có hiệu lực bằng lượt thực tế trong khi pipeline giữ trạng thái chạy. Với 014, chỉ kết luận bước 3 khi trung tâm mặt thực sự ở trong vùng 1–2 frame. Giữ chốt chặn đến khi Rin xác nhận F425 và F427. TCVEH_059 cần dev xác nhận màn mở lượt.

Ngày 31/12/2026, đọc lại đúng ba vùng A–I và so từng ô với lượt trước. Các giá trị giữ nguyên. Theo quyết định của Rin, TCFMON_012 và TCFMON_014 ở trạng thái **CHỜ XÁC NHẬN** và chỉ có thể gộp với chốt chặn trước thao tác. Lượt review tiếp theo kiểm đúng chốt chặn này.
