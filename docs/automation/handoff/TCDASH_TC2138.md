# TCDASH_TC2138 — Dashboard theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 · Nhánh `sua/tcdash-tc2138` từ `6f9678d` · Code `b855012`, `6420ccb`, `883351b`, `1ed7590`, sửa sau review lượt 1 `af24b13`, `0ddb03e`

Nguồn TC: bản chụp sheet 21:38 ngày 25/12/2026, `TCDASH_001–042`. Reviewer đọc lại sheet theo cột A, báo nếu nội dung đã đổi sau mốc này.

## Tổng

| Gỡ | Đổi mã và sửa | Sửa | Kiểm chuẩn bị | Viết mới | Chưa viết | Không đổi |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 5 | 1 | 25 | 1 | 5 | 1 | 9 |

41/42 TC có test. Chưa chạy ca nào trên web. "Đã sửa", "Đã viết" ở bảng dưới nghĩa là code đã compile và qua dry-run.

## Đã xử lý review lượt 2

Review `5d2fc6d`: Đạt, 3 lỗi Thấp. Sửa ở `ef2a9ef`, `5f4cfce` trên `sua/loi-thap-dot1-tc2138`, chờ review. Expected giữ nguyên.

| Mã | Cách sửa | Bài offline |
| --- | --- | --- |
| R15 | `NetworkRecorder.openStreams` đếm kết nối SSE đang mở. Server ngắt, trang tự đóng, tải lại trang hoặc đóng tab thì trừ. `clearNetwork()` không làm mất kết nối đang mở nên bỏ `StreamCounter` | `reconnectedStreamIsCountedOnce`, `onlyStreamsStillOpenAreCounted`, chạy trình duyệt thật với máy chủ trên máy cục bộ |
| R16 | `Reading.strayRequests` giữ request của riêng lượt đọc. 003 bước 10 chỉ xét lượt được dùng để so | `requestsOfADiscardedRoundAreNotReported` |
| R17 | Bỏ dòng trống giữa bảng Câu hỏi, thêm bước thay `PATH`, cập nhật dòng của `sua/tccam-tc2138` ở mục Khi gộp | Không cần |

Bỏ phần trừ kết nối đã đóng của R15 rồi chạy lại thì cả hai bài Fail.

## Đã xử lý review lượt 1

Review `1cf85e6` kết luận Cần sửa, 6 lỗi Trung bình và 8 lỗi Thấp. Cả 14 mục đã sửa ở `af24b13`, `0ddb03e`. Hướng dẫn của R14 nằm ở mục Khi gộp. Expected giữ nguyên. Các hàm đọc và đối chiếu số liệu tách ra `DashboardReadings.kt` để kiểm được không cần web.

| Mã | Cách sửa | Bài offline |
| --- | --- | --- |
| R1 | 006, 039, 042 tìm camera bằng `CameraListSpec.managementCamera`, nhận mã ở `cameraId` hoặc `id` | `findsCameraByIdOrCameraId` |
| R2 | `assertConfirmedWithin` cho mốc do người khác xác nhận, dùng ở 006, 028, 029, 031, 042. Đã hết hạn khi bắt đầu nhìn trang thì nhìn thêm 5 giây: trang đã đúng thì Blocked phần đo, vẫn sai thì Fail. Còn trong hạn thì vẫn đo như cũ | `lateConfirmationIsUnmeasuredWhenPageIsRight`, `lateConfirmationStillFailsWhenPageIsWrong`, `confirmationInTimeKeepsTheLimit` |
| R3 | 029 so tỉ lệ tính từ nhật ký và tỉ lệ đang hiện với tỉ lệ mong đợi trước khi gửi tín hiệu. Trùng ở đường nào thì Blocked, nêu tên đường đó | `findsRatesThatDoNotShowUpdates` |
| R4 | `StreamCounter` giữ số kết nối SSE qua các lần xóa bản ghi, tính từ lần tải trang gần nhất. 032 và `selectWeek` xóa bản ghi qua lớp này. Đã thay ở R15 | `countsStreamsOpenedBeforeClear`, nay thay bằng bài của R15 |
| R5 | 028 đọc phiên theo trang, mỗi trang `limit=200`, bỏ phiên Cancelled, dùng chung hàm với 027 | `readsEveryPageOfSessions`, `dropsCancelledSessions` |
| R6 | 027 bước 5 đi qua `choose`, có kiểm trang không tải lại | Không có, cần trang thật |
| R7 | 041 đăng ký trả môi trường trước khi báo dev nạp dữ liệu | Không có, chỉ đổi thứ tự |
| R8 | 033 theo dõi API 5 giây rồi mới kết luận không có camera cần gỡ | Không có, cần API |
| R9 | 006, 042 đọc `SF_CAMERA_RECONNECT_SECONDS` trước tín hiệu ngắt. Sai dạng thì Blocked ngay. Thiếu thì ghi blocker, vẫn chạy phần mất kết nối và nối lại | Không có, chỉ đổi thứ tự |
| R10 | 019, 036 đọc trang và API tới khi hai lần liền nhau giống nhau, tối đa 6 lần, cách 5 giây, rồi so một lần. 003, 035 lệch số thì xem dữ liệu ở API: không đổi là Fail, đã đổi thì 003 đọc lại tối đa 3 lượt, 035 Blocked. Không đọc lại chỉ vì lệch | `steadyMismatchIsReturned`, `changingNumbersNeverSettle`, `comparesOnlyKeyOfReadings`, `mismatchIsReadAgainOnlyWhenSourceChanged` |
| R11 | Chữ cạnh số phiên lấy từ `SF_DASH_PIG_SESSIONS_EN`, thiếu thì Blocked. Bước 8 so từng dòng đang thấy ở Counting History với API, còn trang sau mà trang đầu chưa đủ phiên của ngày thì Blocked | `readsNumberOnEitherSideOfLabel` |
| R12 | Kết quả khử trùng của A, B, C, G chỉ đọc ở cột có tên trong `SF_DASH_BIO_SPRAY_COLUMN`, thiếu thì Blocked. API của G phải khác giá trị "không áp dụng". Tên cột so không phân biệt hoa thường | `unknownInAnotherColumnIsNotTheResult` |
| R13 | 031 đọc số đứng cạnh chữ "Denied". Số đúng chỉ nằm ở chỗ khác trong khối thì Blocked, số cạnh "Denied" sai thì Fail | `numberElsewhereInBlockIsNotTheTotal`, `ambiguousTotalIsUnclear` |
| R14 | Cách thay `PpeResultsPage` ghi đủ ở mục Khi gộp, KDoc của page ghi "Bản tạm" | Không cần |

Đã đổi lại từng chỗ về cách làm cũ của R1–R5, R10, R12, R13 và chạy bài offline: chỗ nào cũng có bài Fail.

## Từng ca

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, thay đổi chính |
| --- | --- | --- | --- | --- |
| 029, 037–040 cũ | Gỡ | `DashboardMobileTest`, `DashboardAcceptanceTest` | Đã gỡ | Sheet bỏ kịch bản mobile và biểu đồ Biosecurity đếm số lượt |
| 041 cũ → 037 | Đổi mã, sửa | `DashboardEventsTest` | Đã sửa | Expected mới của dòng phụ, chạy ở môi trường chưa có event |
| 001–003 | Sửa | `DashboardOverviewTest` | Đã sửa | 8 ô số liệu, bộ lọc ở đầu trang, Bảng Sự kiện High. Dữ liệu event nạp trước để kiểm được chữ |
| 006 | Sửa | `DashboardCameraTest.verifyOutage` | Đã sửa | Kiểm event Camera Offline, thời gian nối lại lấy từ `SF_CAMERA_RECONNECT_SECONDS` |
| 007–009 | Sửa | `DashboardEventsTest` | Đã sửa | Ô Critical chỉ đếm hôm nay, mọi Status |
| 011, 027, 028 | Sửa | `DashboardPigTest` | Đã sửa | Bảy mốc và tổng nhập, xuất tính lại từ phiên. 011 dùng S1–S4 của dev, 028 chờ dev dừng phiên theo tín hiệu |
| 013 | Kiểm chuẩn bị | `DashboardTrendTest` | Đã sửa | Chọn "7 days" trước khi bắt đầu |
| 014, 018, 032 | Sửa | `DashboardTrendTest` | Đã sửa | Một bộ lọc chung cho cả trang, có lựa chọn 30 ngày |
| 019–023, 025 | Sửa | `DashboardEventsTest` | Đã sửa | Khối Live chỉ có event Critical, Status New trong 24 giờ |
| 030, 031 | Sửa | `DashboardAcceptanceTest` | Đã sửa | Dev phát lượt theo tín hiệu, so tooltip, Access Log và API |
| 033 | Sửa | `DashboardCameraTest` | Đã sửa | Chờ dev gỡ camera test qua tệp checkpoint, web không có thao tác xóa |
| 034–036 | Sửa | `DashboardOverviewTest` | Đã sửa | Trạng thái chưa có dữ liệu, lỗi API có giờ và nút thử lại, Operator xem đủ các khối |
| 029 | Viết mới | `DashboardAcceptanceTest` | Đã viết | 7 lượt xe A–G, tỉ lệ khử trùng, cách ly và 3 tỉ lệ của cả khoảng |
| 038 | Viết mới | `DashboardHighEventsTest` | Đã viết | Bảng Sự kiện High, tối đa 50 dòng |
| 039 | Viết mới | `DashboardPigSessionTest` | Đã viết | Chạy 3 phiên đếm trên giao diện |
| 041 | Viết mới | `DashboardAverageTimeTest` | Đã viết | Trung bình 72 giờ, không đổi theo bộ lọc |
| 042 | Viết mới | `DashboardCameraTest` | Đã viết | Ngắt cùng lúc 1 camera IP, 1 camera analog |
| 040 | Viết mới | — | Chờ TCVEH gộp | Cần dữ liệu lượt xe của `VehiclePassSupport` trên `fix/tcveh-tc25`, chưa gộp |
| 004, 005, 010, 012, 015–017, 024, 026 | Không đổi | — | Giữ nguyên | Hash TC trùng bản đã viết |

015, 026 vẫn gắn `partial` như trước.

## Cần có để chạy

Thiếu khóa thì ca Blocked và nêu đúng tên khóa. Ý nghĩa, định dạng từng khóa ghi ở phần TCDASH của `.env.example`.

| Nhóm | TC_ID | Cần |
| --- | --- | --- |
| Publish event | 002, 003, 007–009, 016–025, 032, 036–038 | `SF_CAMERA_ID`, `SF_MQTT_HOST`, `SF_FARM_ID`. Ca đếm số tuyệt đối cần thêm `SF_DASH_ISOLATED` |
| Chữ do dev cung cấp | 001–003, 014, 029, 030, 034–036, 038, 039, 041 | Nhãn ô, dòng phụ, tiêu đề Bảng Sự kiện High, chú thích biểu đồ, thông báo lỗi, nút thử lại |
| Tên trường API | Các ca có bước API | `SF_DASH_*_FIELD`, `SF_DASH_*_SERIES`, `SF_DASH_BIO_RATE_FIELDS` |
| Dev thao tác theo tín hiệu | 028–031, 041 | Thư mục `SF_DASH_CHECKPOINTS` |
| Kỹ thuật hoặc dev thao tác camera | 006, 033, 042 | Thư mục `SF_CAMERA_CHECKPOINTS`, `SF_CAMERA_RECONNECT_SECONDS`, mã camera test |
| Môi trường riêng | 034, 037, 041 | `SF_DASH_EMPTY`, `SF_DASH_EMPTY_EVENTS`, `SF_DASH_AVERAGE_ENV` |
| Tài khoản mới mỗi lượt | 014 | `SF_DASH_NEW_OP_USER`, `SF_DASH_NEW_OP_PASS` |
| Phiên đếm heo | 011, 027, 028, 039 | `SF_DASH_PIG_*`, trong đó `SF_DASH_PIG_STATUS_FIELD` nay cần cho cả 028 và `SF_DASH_PIG_SESSIONS_EN` là khóa mới của 027. 039 dùng `SF_TCPIG_CAMERA`, `SF_TCPIG_FIELDS`, `SF_TCPIG_STOP_CONFIRM`, `SF_TCPIG_RESET_CONFIRM`, `SF_TCPIG_QA_ORIGIN` |
| Nhật ký lượt AI | 029, 030, 031 | `SF_TCVEH_*`, `SF_TCPPE_*`, `SF_TCFMON_*`, `SF_TCFACE_LOG_FIELDS`. 029 thêm khóa mới `SF_DASH_BIO_SPRAY_COLUMN` |

## Ca ghi dữ liệu lên web

Hỏi người phụ trách trước lần chạy đầu.

| TC_ID | Ghi gì | Dọn |
| --- | --- | --- |
| 002, 003, 007–009, 016–025, 032, 036–038 | Publish event test. 008, 016, 023, 038 đổi Status của event do ca tạo | Event còn lại trên web, web không có thao tác xóa |
| 033 | Thêm camera `CAM-TCDASH-01` | Dev gỡ qua checkpoint, chạy cả khi ca lỗi giữa chừng |
| 039 | 3 phiên đếm heo `TCK`, `TCH`, `TCL` | Phiên đã lưu không xóa được. Chỉ chạy khi `SF_TCPIG_QA_ORIGIN` trùng web đang chạy. Phiên còn chạy khi ca lỗi được hủy lúc dọn |
| 006, 042 | Ngắt camera thật | Nối lại theo checkpoint |
| 029–031, 028, 041 | Lượt AI, phiên, event do dev nạp | Dev dọn. 041 có tín hiệu trả môi trường |
| 013, 014, 041 và các ca chọn "7 days" | Lựa chọn bộ lọc của tài khoản | Ca đổi sang mốc khác trả về "7 days" |

## Web lệch TC

Chưa chạy trên web nên chưa có lệch nào được xác nhận.

## Muốn reviewer soi kỹ

- Locator chưa đối chiếu với DOM thật: Bảng Sự kiện High (`highBox`, `highRows`, `highHasPagination`), các ô số liệu mới, chú thích và số kèm biểu đồ (`textOutsideChart`), khối "Recent PPE results" của `PpeResultsPage`.
- File của module khác đã đụng: `CameraWizardPage`, `CameraListSpec` (TCCAM, bỏ hàm hết nơi gọi), `PigCountingSpec.status` (TCPIG, hàm mới).
- 010 và 012 thuộc nhóm Không đổi, vẫn dựa vào bộ lọc đang ở "7 days".
- R2: xác nhận tới muộn vẫn có thể ra Fail, khi đã quá hạn và nhìn thêm 5 giây mà trang vẫn sai. Đây là lỗi thật nên không đổi thành Blocked.
- TCDASH_032 đếm kết nối SSE đang mở ở bước 8, lúc tab Dashboard vừa về nền. Tab thứ hai mở ở bước này là trang trống nên không thêm kết nối.
- TCDASH_029: các cột đã chốt của Access Log không có kết quả khử trùng. Cột "DISINFECTION" ghi thời gian phun hoặc "–", cột bổ sung chỉ có rửa xe và cách ly.
- TCDASH_038 cho ts của 51 event cách nhau 1 giây để thứ tự "mới nhất" xác định được. TC ghi "như H1".

## Khi gộp

| Nhánh | Việc |
| --- | --- |
| `sua/tcnav-tc2138` (đã gộp ở `e742f41`) | `CameraListSpec.kt` xung đột vì hai nhánh xóa hàm ở cạnh nhau. Giữ cả hai phần xóa: `containsFixture` và `containsCameraIdField`. `tests/support/Markup.kt` lấy đúng nội dung của nhánh này nên không xung đột |
| `sua/tccam-tc2138` | TCDASH_033 và `withOwnedCamera` (`2550cb1`) dùng cùng tín hiệu `camera-removed` với [mã, tên]. Hai khóa `SF_CAMERA_CHECKPOINTS`, `SF_CAMERA_RECONNECT_SECONDS` cùng chỗ, cùng chú thích. Nhánh này đã nhận TCNAV và TCDASH từ `integration/automation`. Gộp thử `b9153b4` ngày 27/12/2026: `CameraListSpec.kt` không còn xung đột và cả hai hàm `containsFixture`, `containsCameraIdField` đều đã bỏ |
| `tcppe` | Thay `PpeResultsPage` theo các bước bên dưới, gộp `onMarkup` và `withMarkup` |
| `fix/tcveh-tc25` | Gộp xong thì viết TCDASH_040 |

Các bước thay `PpeResultsPage` khi gộp `tcppe` (đối chiếu với `30a0dd7`). Chỉ TCDASH_030 dùng page này:

1. Khối kết quả gần đây lấy từ `PpeVideoPage`. Thay `waitForRecent(OPEN_LIMIT)` bằng `waitUntil(OPEN_LIMIT) { recentShown() }`.
2. `PpeVideoPage.Recent` là `class` thường, không phải `data class`, nên so theo tham chiếu. Giữ phép trừ `recent(statuses) - shown` thì mọi dòng cũ đều bị coi là mới và 030 Fail sai. Đổi mỗi lượt thành cặp (`clock`, `status`) ở cả `shown` lẫn lần đọc sau rồi mới trừ.
3. Bảng Access Log lấy từ `PpeLogPage`, truyền page này vào `dayRows`. Cột "PPE STATUS" là `PpeLogPage.STATUS`.
4. Thay `openLog()` bằng `PpePage().openTab(PpePage.Tab.LOG)`.
5. Thay `PpeResultsPage.PATH` bằng `PpePage.PATH`.
6. Xóa `PpeResultsPage.kt`.
7. Trong `.env.example`, bỏ `SF_TCPPE_EN_UNDETERMINED`, `SF_TCPPE_LOG_FIELDS`, `SF_TCPPE_STATUS_VALUES` ở phần TCDASH. Bản của TCPPE trùng tên, cùng thứ tự giá trị.
8. `onMarkup` đặt màn hình 1440×900 và hạn chờ 3 giây, `withMarkup` không đặt. Giữ một hàm rồi chạy lại mọi lớp Markup của hai bên.

## Câu hỏi

Đã ghi vào `CAN_RIN_CHOT.md` (Q104, Q105, Q110, Q111). Hai câu cuối bảng chưa có mã. Trong lúc chờ, code giữ cách nêu ở cột Đề xuất.

| TC_ID | Hỏi | Đề xuất |
| --- | --- | --- |
| TCDASH_025 (Q104) | Bước 4 ghi event High chỉ có ở chuông và AI Events, trong khi 020 và 038 ghi event High hiện ở Bảng Sự kiện High | Sửa câu ở bước 4 của 025. Code chỉ kiểm event High không nằm trong khối Live |
| TCDASH_041 (Q105) | Gọi ô là "thời gian phản hồi cảnh báo", 002 và 003 gọi "Thời gian hiển thị cảnh báo" | Dùng một tên. Code coi là cùng một ô |
| TCDASH_003, 019, 035, 036 (Q110) | Các ca so số ở hai lần đọc nhưng Pre-condition không loại event của nguồn khác | Thêm điều kiện như TCDASH_032. Code đang đọc lại có giới hạn, số không đứng yên thì Blocked |
| TCDASH_027 (Q111) | Chữ EN của số phiên trong tooltip biểu đồ heo | Dev cung cấp. Khóa `SF_DASH_PIG_SESSIONS_EN` để trống, 027 Blocked ở phần này |
| TCDASH_029 | Bước 8 ghi lượt G có kết quả khử trùng Unknown, nhưng Access Log chưa chốt cột nào ghi kết quả khử trùng | Dev cung cấp tên cột cho `SF_DASH_BIO_SPRAY_COLUMN`, ghi vào Expected bước 8 |
| TCDASH_031 | Tổng số lượt Denied hiện ở đâu trong khối, nhãn EN là gì | Dev cung cấp nhãn, ghi vào Expected bước 4 |

## Lệnh chạy

```
gradlew.bat :tests:test --tests "*tests.dashboard.*"
```

## Kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 18 lớp offline, `--rerun` | 100/100 Pass, thêm 15 bài của `DashboardReadingsTest`, 1 bài của `DashboardSpecTest` so với lượt trước |
| Dry-run module | 41 mã, không trùng, không dư. Thiếu TCDASH_040 như bảng trên. Tên hàm, tag, DisplayName và Scenario Type khớp bản TC |
| Dry-run toàn dự án | 572 bài, 472 mã, không trùng |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |
| Gộp thử (`git merge-tree`, chưa build bản gộp) | Code: chỉ `integration/automation` `e742f41` (đã có TCNAV) và `tcppe` xung đột, xem mục Khi gộp. `sua/tccam-tc2138` `403da02`, `sua/tcevt-tc2138` `669cbae`, `fix/tcveh-tc25` `fe696bc` không xung đột code. Tài liệu xung đột ở chỗ các nhánh cùng thêm mục, giữ cả hai phần |
