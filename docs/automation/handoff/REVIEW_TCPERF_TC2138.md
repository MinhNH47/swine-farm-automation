# Review TCPERF_TC2138
Lượt 1: code `d8ff77a3`, bàn giao `f9121f1f` (nền `fcbfce1a`) · Ngày: 28/12/2026 · Kết luận: **Cần sửa**

TC lấy từ `tc/TCPERF.md` bản 21:38 ngày 25/12. Chưa chạy ca nào trên web, chưa gửi request tới QA. Các lỗi kết luận từ việc đọc code, riêng R3 có mô phỏng bằng số.

Có 1 lỗi mức Cao (R1), 5 lỗi Trung bình (R2–R6), 5 lỗi Thấp (R7–R11). R1–R6 chặn gộp. R7–R11 sửa cùng lượt nếu tiện.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 52 lớp offline | 350/350 Pass, 0 Skip |
| Dry-run TCPERF, bật `manual` | 9 ca, 9 mã, không trùng |
| Dry-run toàn dự án | 821 bài, 471 TC_ID, không trùng mã |
| `git diff --check` trên `fcbfce1a..f9121f1f` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Số khớp với bàn giao.

## Đối chiếu TC
Đủ 9/9 mã, tên hàm, tag mã, tag loại và DisplayName khớp TC. Đủ 57 bước. TCPERF_002 bước 6 phần giao diện chờ gộp TCPPE, đúng lệnh giao.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Cao | Logic | `RecoveryTest.kt:102-113` | TCPERF_005 không kiểm máy Edge có thật sự khởi động lại. Ngay sau khi dev xác nhận, ca mở `/login` lần đầu, web còn sống thì ghi là đã phục hồi | Dev ghi giờ lúc gõ lệnh khởi động lại, máy cần thêm vài giây tới vài phút mới tắt. Bước 3 và 4 đạt sau 1–2 giây dù chưa đo gì. Máy không khởi động lại thì cả ca vẫn Pass | Ghi "Host uptime" trước bước 2. Sau khi dev xác nhận, chờ thấy web hoặc API ngừng trả lời rồi mới tính lúc mở lại, như TCCPB_014 làm bằng `apiAnswers`. Sau khi lên lại, uptime phải nhỏ hơn thời gian đã trôi qua từ lúc xác nhận. Không thấy dấu hiệu nào thì Blocked |
| R2 | Trung bình | Luồng | `PerformanceSupport.kt:32-37`, gọi ở `EnduranceTest.kt:154`, `RecoveryTest.kt:141, 148`, `ResponseTimeTest.kt:189, 233` | Mọi lần chờ người thao tác đều dừng ở 10 phút. Có việc chắc chắn lâu hơn, nên ca luôn Blocked giữa chừng | 004 bước 9 chờ máy nguội hoàn toàn sau 96 giờ chạy. 008 chờ sao lưu theo lịch và phục hồi. 003 xin file mức 30 ngay sau bước 7: xác nhận ở phút 1 thì hạn hết ở khoảng phút 11, dev còn chừng 1 phút để xuất file | Truyền thời hạn riêng cho từng việc, đọc từ một khóa giây do dev cung cấp, thiếu thì Blocked trước khi bắt đầu |
| R3 | Trung bình | Logic | `Measurements.kt:26-35` | File JMeter phải có request ở từng giây trong 600 giây. TC không đòi điều này, chỉ tài nguyên mới ghi mỗi giây | Kịch bản của TC cho mỗi người chờ 5 giây giữa các thao tác. Mô phỏng 200 lượt: mức 10 không lượt nào đủ mọi giây, trung bình trống 60 giây. Mức 20 đủ 22/200, mức 30 đủ 136/200. TCPERF_003 bước 1 sẽ luôn Blocked | Kiểm request đầu và cuối phủ hết 10 phút và không có khoảng trống dài bất thường, ví dụ quá 30 giây. Giữ kiểm từng giây cho CSV tài nguyên |
| R4 | Trung bình | Logic | `Measurements.kt:13-23, 25-37` | Lỗi định dạng che mất lỗi đã thấy. File được tách bằng dấu phẩy thô, dòng hỏng đầu tiên kết thúc Blocked | JMeter ghi `failureMessage` có dấu phẩy và ngoặc kép ở chính những request lỗi. Ca ra Blocked trong khi phải Fail. Một dòng lệch `allThreads` nằm trước request lỗi cũng cho kết quả như vậy | Đọc CSV có ngoặc kép. Đếm request lỗi trên toàn file trước, có lỗi thì Fail, sau đó mới xét thiếu mẫu. Làm tương tự với file tài nguyên. Thêm bài offline cho hai tình huống này |
| R5 | Trung bình | Luồng | `EnduranceTest.kt:20-23`, gọi ở `RecoveryTest.kt:112-113` | TCPERF_005 bước 4 chờ 13 dịch vụ bằng hạn mặc định 10 giây, không theo `SF_EDGE_RESTART_SECONDS` | Hạn 300 giây, web lên ở giây 60, dịch vụ AI lên ở giây 120. Ca Fail ở giây 70 dù hệ thống đạt TC | Chờ tới hết hạn tính từ lúc khởi động lại, đọc lại bảng dịch vụ trong lúc chờ |
| R6 | Trung bình | Logic | `ListLatencyTest.kt:35-47`, `.env.example` (`TABLE_*_LAST_SIZE`) | Trang cuối phải có đúng số dòng khai sẵn trong cấu hình. TC chỉ đòi trang đầy có 50 dòng | Có event mới giữa lúc khai và lúc chạy thì trang cuối đổi số dòng, ca Fail sai. Bảng "AI Events" có event liên tục | Bỏ 6 khóa `LAST_SIZE`. Trang cuối cần từ 1 tới 50 dòng, có dữ liệu và là trang cuối thật |
| R7 | Thấp | Luồng | `.env.example`, `PerformancePage.kt:6-9`, mọi lớp TCPERF | Thêm 127 khóa, phần lớn là selector CSS do dev điền. Page object có sẵn đã đọc được một phần: `VehicleGatePage.startZone/stopZone/pressStartZone/runningFrame`, `FaceVerificationPage.runningFrame`, dòng và trang của `EventsPage`, `AccessLogPage` | Người chuẩn bị phải điền hơn 100 ô trước khi chạy được, sai một ô là Blocked | Dùng page có sẵn trước. Chỉ khai khóa cho chữ, endpoint, dữ liệu, camera. Phần còn thiếu thì viết trong page của TCPERF. Trang của nhánh chưa gộp thì ghi lại để thay sau |
| R8 | Thấp | Luồng | `EnduranceTest.kt:119` | `SF_TCPERF_LIMITS` đọc ngoài `measure`, sai số thì ném lỗi và ca Fail | Khai `90;95;70` | Chuyển thành Blocked nêu tên khóa |
| R9 | Thấp | Logic | `ResponseTimeTest.kt:29-52` | 001 dừng ở trang đầu tiên quá 5 giây, không có số của các trang sau. TC bước 4 cần số lớn nhất của từng trang | Trang thứ 2 mất 6 giây thì 10 trang còn lại không được đo | Đo đủ 12 trang rồi mới kết luận, dùng `independently` cho từng trang |
| R10 | Thấp | Logic | `ListLatencyTest.kt:76` | Dữ liệu 179 ngày bị Blocked, TC ghi "khoảng 180 ngày" | Hệ thống xóa dữ liệu quá 180 ngày thì dòng cũ nhất luôn ở ngày 179 hoặc 180 | Cho lệch vài ngày, ghi số ngày thật vào log |
| R11 | Thấp | Luồng | `RecoveryTest.kt:145, 160-165` | 008 bước 7 nhờ người so vùng và bảng quyền với trước khi phục hồi, nhưng bước 1 không nhắc ghi lại. Bước 3 mất dữ liệu người dùng thì web về trang đăng nhập, ca không nhận ra là đã mất dữ liệu | Người kiểm không có gì để so ở bước 7 | Bước 1 yêu cầu ghi lại vùng và quyền, hoặc tự đọc bằng `PermissionMatrix`. Bước 3 nhận cả trang đăng nhập |

## Điểm làm tốt
- 002 đăng ký tắt pipeline trước lần bấm bật, đo API và giao diện cùng một mốc 3 giây, không tải lại trang.
- 008 chặn trước bước 1 khi thiếu cờ môi trường riêng.
- P95 lấy đúng vị trí. Đã so với cách tính số nguyên cho mọi cỡ mẫu tới 200.000, không lệch.
- Bài dài chia mốc đầu và mốc cuối, file mốc không chứa thông tin đăng nhập.
- Không gọi Playwright từ class test, không ghi cứng địa chỉ hay tài khoản, không sửa hàm dùng chung.

## Phân loại TC lỗi
Chưa có lượt chạy web nên chưa có TC lỗi.

## Đề xuất thêm vào PLAYBOOK
- Ca nhờ người khởi động lại máy: phải thấy hệ thống ngừng rồi mới đo lúc phục hồi, và kiểm uptime để chắc máy đã khởi động lại.
- File đo từ công cụ ngoài: xét lỗi đã thấy trước, xét thiếu mẫu sau.

## Việc tiếp theo cho agent code
Sửa R1–R6 trước, R7–R11 cùng lượt nếu tiện. Thêm bài offline cho R1, R3, R4. Cập nhật mục "Đã xử lý review" trong `TCPERF_TC2138.md`, rồi giao lại để review lượt 2.

## Review bổ sung ngày 28/12/2026 · Đạt trong phạm vi TCPERF_003, TCPERF_006 và R4 đã đổi

Commit `f0705883`. Đọc độc lập Testcases A562:I562 và A565:I565 lúc 13:53 ICT. Hai mã, tag, tên hàm và DisplayName khớp sheet. Đối chiếu các dòng “+” trong `doi_tc_281226.md`. Kết luận này chỉ áp dụng cho thay đổi ngày 28/12, chưa kết luận gộp cả module.

### Kết quả chạy và đối chiếu

| Phạm vi | Kết quả |
| --- | --- |
| TCPERF_003 · `3980509a` | Bước 1, 3, 5 ghi Error % và P95 theo mức 10, 20, 30 người dùng. HTTP 429, lỗi không có mã HTTP và P95 trên 2 giây chỉ là số liệu. Có ngắt phiên thì Fail. Thiếu bằng chứng ngắt phiên thì Blocked. Bước 2, 4, 6 giữ P95 tài nguyên ≤ 60%, bước 7 giữ hạn 5 giây. |
| R4 | CSV đọc được dấu phẩy và ngoặc kép trong thông báo. Dòng sai trước mẫu có ngắt phiên không che kết quả Fail. Với tài nguyên, giữ Fail khi cận dưới P95 đã vượt 60%. |
| TCPERF_006 · `c78a614e` | Bước 3 kiểm 30 ID khác nhau, 2 wall và 28 single, cùng chạy đủ 30 phút trong đợt 72 giờ. Có hình sau 15 giây vẫn đạt, bỏ qua freezes. Không có hình, ngắt phiên hoặc thiếu thời gian đều Fail. Bước 1, 2, 4, 5 giữ nguyên. |
| Offline | `:tests:test --tests "*MeasurementsTest" --tests "*RestartEvidenceTest" --rerun` đạt 8/8 và 2/2. Secret scan đạt. Diff sạch. |

### Lỗi và việc tiếp theo

Không phát hiện lỗi mới trong phần bổ sung. Chưa chạy web, JMeter thật hoặc đợt 72 giờ. Cần xác nhận công cụ xuất trường disconnects và firstMs trước lượt đo. Giữ các mục ngoài phạm vi cho lượt review đầy đủ.
