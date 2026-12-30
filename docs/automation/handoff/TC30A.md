# TC30A — TCVEH, TCFMON và TCFPZ
Ngày 30/12/2026 · Đọc lại Testcases live lúc 22:40 ICT · So với bản Testcases 25/12 lúc 21:38

## Testcase

| Testcases | Phạm vi | Số mã |
| --- | --- | --- |
| A404:I413 | `TCFPZ_001–010` | 10 |
| A414:I438 | `TCFMON_001–025` | 25 |
| A439:I504 | `TCVEH_001–066` | 66 |

101 mã khớp tên hàm, tag TC_ID, loại kịch bản và tiền tố DisplayName. Các mã có thay đổi B–I hoặc mới trong Testcases live:

TCFPZ_008, TCFPZ_009, TCFMON_005, TCFMON_021, TCVEH_001, TCVEH_002, TCVEH_003, TCVEH_009, TCVEH_013, TCVEH_014, TCVEH_015, TCVEH_016, TCVEH_017, TCVEH_018, TCVEH_019, TCVEH_020, TCVEH_025, TCVEH_026, TCVEH_028, TCVEH_029, TCVEH_031, TCVEH_037, TCVEH_045, TCVEH_051, TCVEH_052, TCVEH_053, TCVEH_054, TCVEH_055, TCVEH_056, TCVEH_057, TCVEH_058, TCVEH_059, TCVEH_060, TCVEH_061, TCVEH_063, TCVEH_064, TCVEH_065, TCVEH_066.

## File đã thêm hoặc sửa

- `tests/vehicle/VehicleTimingTest.kt` và `VehiclePassSupport.kt` dùng cùng fixture xe và checkpoint cho 054, 063–065. So số lượt bằng biển, khu vực và mốc riêng của lượt. Dữ liệu có số giây chính xác của 065 chỉ chạy qua công cụ giả lập. 064 cần camera chỉ có Vùng phương tiện; khôi phục vùng nếu QA phải tháo vùng để chuẩn bị.
- `tests/vehicle/VehiclePassTest.kt`, `VehicleDecisionTest.kt`, `VehicleLogTest.kt`, `VehicleAccessPage.kt`, `VehicleGatePage.kt`, `VehicleLogPage.kt` cập nhật nhãn, Dashboard Live của 016, Note và Resolve của 029, Unknown khi không quan sát được cách ly của 066. 019 và 051 dùng pipeline đã chạy sẵn. 037 đã nhập Vendor, 045 đã dùng xe Disabled chuyên dùng và yêu cầu cờ cho phép thử xóa.
- `VehicleAccuracyTest.kt` thử lại tối đa hai lần ở 052 và giữ nguyên số lượt quan sát trên nhật ký. `VehiclePipelineTest.kt` kiểm hai mốc Camera Management và Camera Wall của 058 sau khi cắm lại dây. `VehicleAlarmTest.kt` tắt cả hai pipeline trước khi lưu thời gian và bật lại sau bước 8.
- `tests/fmon/LogPagingTest.kt` và `LogSupport.kt` đối chiếu lịch sử qua các trang, chỉ tìm tên tiếng Việt có dấu trong ngày chạy. `PassSupport.kt` và `RecognitionTest.kt` yêu cầu đối chứng số frame cho 014.
- `PlacementSupport.kt` chờ nhãn vùng ổn định. `PlacementSaveTest.kt` kiểm số lượt AI tại hai điểm thuộc riêng mỗi vùng, kể cả khi kết quả khác kỳ vọng, rồi hoàn nguyên.

## Lệnh chạy

```text
gradlew.bat build -x test
gradlew.bat :tests:test -I D:/Java/Project/SF_tools/scripts/dry.gradle -PincludeTags=TCVEH,TCFMON,TCFPZ,manual
gradlew.bat :tests:test --tests "*VehicleWaitTest" --tests "*VehicleMarkupTest" --tests "*VehicleRulesTest" --tests "*VehicleGateLayoutTest" --tests "*VehicleSpecTest" --tests "*AlarmSwitchOffTest" --tests "*ObserverTableTest" --tests "*EventBoardTest" --tests "*GateReportTest" --tests "*MonitoringPageOfflineTest" --tests "*MonitoringOfflineTest" --tests "*MonitoringLogOfflineTest" --tests "*MonitoringControlsOfflineTest" --tests "*PlacementOfflineTest" --tests "*WallRecoveryOfflineTest" --tests "*AlarmLogTest"
gradlew.bat :tests:secretScan
```

## Kết quả topic code chạy

| TC_ID | Kết quả | Ghi chú |
| --- | --- | --- |
| TCVEH, TCFMON, TCFPZ | Build và dry-run đạt | 101 mã đúng phạm vi, không thiếu, dư hoặc trùng. Lần dry-run thu thêm 20 mã manual ngoài phạm vi và 2 bài không có TC_ID. |
| 16 lớp offline | Đang chờ lượt chạy lại | Lượt đầu có timeout Playwright ở fixture TCFMON khi bấm Stop, đã bỏ giới hạn 1 giây riêng của fixture. |
| TCVEH, TCFMON, TCFPZ | Chưa chạy web | Không gửi request đến QA. |

## Muốn reviewer soi kỹ

- F425 và F427 của TCFMON_012/014 đồng thời ghi “không camera nào đang chạy” và camera đích đang chạy. Dùng tiền điều kiện cụ thể của camera đích và bước H/I, giữ pipeline chạy trong thao tác chính. Chờ Rin chốt F425/F427. Với 005, tiêu đề nhắc F5 và rời trang, còn H5 chỉ yêu cầu đóng tab rồi mở tab mới.
- TCFPZ_008 cần người đối chứng số lượt AI của hai điểm, overlay đơn lẻ chưa đủ chứng minh vùng pipeline áp dụng.
- TCVEH_058 chạy phương án rút dây mạng và dùng hạn hai phút. Phương án ngắt nguồn của sheet có hạn năm phút và chưa kiểm trong lượt này. API bật pipeline và nhãn phản hồi từ chối dùng khai báo dev hiện có.
- TCVEH_059 bước 4/6 cần dev xác nhận màn mở lượt để tắt đèn. TCVEH_054/063–065 cần nhãn thời lượng thực tế và tên trường số giây do dev cấp. TCVEH_066 cần nhãn ô vi phạm và lý do Unknown theo cấu hình. Khoanh camera/vùng thử riêng trước khi phát lượt.
- TCVEH_003 và các ca dùng flow nhận mốc thời lượng đã đặt sẵn. Người chuẩn bị ghi và trả cấu hình nếu phải chỉnh mốc hoặc tháo vùng. 059/060 hoàn nguyên tự động cả khi lỗi.

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
| --- | --- | --- |
| R15–R20 của TCVEH 25/12 | Có trên nền | Giữ kiểm khung bằng `showsRunning`, locator đọc mã camera theo phần tử, video nằm cùng ô với mã camera, khóa an toàn và chống dùng camera chung. |
