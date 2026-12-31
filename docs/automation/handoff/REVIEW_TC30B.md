# Review TC30B

Ngày 31/12/2026 · Lượt 2 trên `b5600519c558f40931e62219fdf6eaa47f855e58` · **Đạt cho tích hợp ở mức code và offline**

Lượt 1 trên `148c070ddb7bfe3cc4fa8f1c47f42b064e677969` · Cần sửa R1–R2

Đọc độc lập Testcases `A224:I239`, `A537:I561`, `A568:I576`. Đủ 50 mã, không thiếu, dư hoặc trùng. Tên hàm, `@Test`, tag mã, tag loại kịch bản và đầu `@DisplayName` khớp cả 50 mã.

| Module | Phạm vi | Kết luận |
| --- | --- | --- |
| TCPPE | 001–025, 25 mã | Đạt. 024 thay kịch bản mobile bằng hai camera và sáu lượt. 025 kiểm ảnh, hai event Medium và tập ID mới trên camera riêng để phát hiện cả event High bổ sung. |
| TCPERF | 001–009, 9 mã | Đạt. R1 đã sửa. 002 đo trên cùng trang và đối chiếu API. 005 kiểm dấu hiệu mất kết nối và Host uptime. 006 đối chiếu camera, khu vực và tên bộ với danh sách CP. |
| TCWALL | 001–016, 16 mã | Đạt. R2 đã sửa. Kiểm Alert và viền trong một lần đọc. Thao tác event dùng ID ngay cả khi thứ tự dòng thay đổi. |

## Kết quả chạy lượt 1

| Kiểm | Kết quả | Ghi chú |
| --- | --- | --- |
| Code review và `git diff --check` | Đã kiểm | So với nhóm A ở `14dac996` và bản B trước khi gộp ở `da27da55` |
| Offline | 109 đạt, 0 lỗi | 13 lớp offline trọng tâm và dùng chung |
| TCFMON_012, TCFMON_014 | 2 Blocked có chủ đích | XML ghi F425/F427 và `BaseTest.startSession:85`, stack không đi qua `ServerCheck` hoặc `DriverManager` |
| `:tests:secretScan` | Đạt | Quét 4 khóa |
| Chạy web | Chưa chạy | |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Chạy | `PipelinePage.kt:77`–`:86` tại `148c070d` | TCPERF_002 đo khung biến mất trong tối đa 3 giây. Với FaceID, PPE và Vehicle, `runningFrame()` hỏi trạng thái hiển thị rồi đọc nhiều thuộc tính. Nếu khung mất giữa các lần đọc, Playwright có thể chờ hết hạn trên phần tử đã biến mất và phép đo báo Fail dù hệ thống dừng đúng hạn. | Đọc code và đối chiếu TCVEH R15, đã dựng lại nguyên nhân trên khung của Vehicle. | Dùng phép hỏi hiển thị một lần từ Page Object cho điều kiện đang chạy và đã tắt. |
| R2 | Trung bình | Logic | `CameraRecovery.kt:95`, `:129`–`:149` tại `148c070d` | TCWALL_016 `I239` bước 7 dùng chung hạn phục hồi từ lúc trả hình. `CameraOutage.blackPicture` thêm hạn 10 giây từ lúc API báo Online cho ô camera và box. | Đọc code. API báo Online sau 5 giây và Wall có hình sau 20 giây, trong hạn chung 120 giây. Test có thể Fail từ phép kiểm 10 giây. | Dùng hạn chung từ checkpoint cho bước 7. Giữ hạn giao diện riêng ở các bước nêu rõ hạn đó. |

### Kiểm lại lượt 2

| Kiểm | Kết quả |
| --- | --- |
| `CameraRecoveryOfflineTest`, `PpeMarkupOfflineTest`, `VehicleWaitTest`, `WallInteractionOfflineTest` | 36/36 đạt, 0 lỗi |
| TCFMON_012, TCFMON_014 | 2 Blocked đúng F425/F427, trước kiểm máy chủ và khởi tạo trình duyệt |
| Biên dịch, `git diff --check`, `:tests:secretScan` | Đạt, quét 4 khóa |

- R1 đã sửa. `PipelinePage.matches` hỏi hiển thị khung FaceID, PPE và Vehicle bằng một lần đọc, còn `PpeLiveSupport` dùng cùng phép kiểm khi chờ khung xuất hiện hoặc mất.
- R2 đã sửa. `CameraRecovery` đối chiếu mốc giao diện với cùng hạn từ giờ trả hình ở TCWALL_016 bước 7. Các bước kiểm chuyển giao diện trong 5 giây từ API vẫn giữ hạn riêng. Bài regression phủ trường hợp API lên đúng hạn nhưng giao diện vượt hạn chung.
- `BaseTest.checkPreconditions` và danh sách hai mã trong `MonitoringSupport` giữ nguyên so với nhóm A. Phần dùng chung được kiểm cùng fixture Stop, đổi vị trí dòng event và khôi phục camera.

## Phân loại TC lỗi

| TC_ID | Bàn giao | Review | Lý do |
| --- | --- | --- | --- |
| TCPERF_002 | Đã nối với Page Object PPE | Lỗi test đã sửa | R1 |
| TCWALL_016 | Đã đo video cùng hạn phục hồi | Lỗi test đã sửa | R2 |
| TCFMON_012, TCFMON_014 | Chờ xác nhận | **CHỜ XÁC NHẬN** | Bản gộp giữ chốt chặn ở `BaseTest.startSession`, trước `ServerCheck` và khởi tạo trình duyệt. Hai ca thuộc nhóm A. |

## Đề xuất thêm vào PLAYBOOK

- Dùng kiểm hiện diện một lần khi đo thời điểm khung trạng thái mất. Chỉ đọc màu, chữ và vị trí khi phép kiểm thực sự yêu cầu các thuộc tính đó.

## Việc tiếp theo cho agent code

Giữ hai ca TCFMON ở trạng thái chờ theo F425 và F427. Lần chạy tại trại cần fixture PPE/Pig, danh sách bộ đồng phục của CP, dữ liệu tải và mẫu đo PERF, cùng mốc thao tác camera theo bàn giao.
