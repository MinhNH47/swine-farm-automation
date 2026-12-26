# TCDASH_TC2138 — Dashboard theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 · Nhánh `sua/tcdash-tc2138` từ `6f9678d` · Code `b855012`, `6420ccb`, `883351b`, `1ed7590`

Nguồn TC: bản chụp sheet 21:38 ngày 25/12/2026, `TCDASH_001–042`. Reviewer đọc lại sheet theo cột A, báo nếu nội dung đã đổi sau mốc này.

## Tổng

| Gỡ | Đổi mã và sửa | Sửa | Kiểm chuẩn bị | Viết mới | Chưa viết | Không đổi |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 5 | 1 | 25 | 1 | 5 | 1 | 9 |

41/42 TC có test. Chưa chạy ca nào trên web. "Đã sửa", "Đã viết" ở bảng dưới nghĩa là code đã compile và qua dry-run.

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
| Phiên đếm heo | 011, 027, 028, 039 | `SF_DASH_PIG_*`. 039 dùng `SF_TCPIG_CAMERA`, `SF_TCPIG_FIELDS`, `SF_TCPIG_STOP_CONFIRM`, `SF_TCPIG_RESET_CONFIRM`, `SF_TCPIG_QA_ORIGIN` |
| Nhật ký lượt AI | 029, 030, 031 | `SF_TCVEH_*`, `SF_TCPPE_*`, `SF_TCFMON_*`, `SF_TCFACE_LOG_FIELDS` |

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
- TCDASH_038 cho ts của 51 event cách nhau 1 giây để thứ tự "mới nhất" xác định được. TC ghi "như H1".

## Khi gộp

| Nhánh | Việc |
| --- | --- |
| `sua/tcnav-tc2138` | `CameraListSpec.kt` xung đột vì hai nhánh xóa hàm ở cạnh nhau. Giữ cả hai phần xóa: `containsFixture` và `containsCameraIdField`. `tests/support/Markup.kt` lấy đúng nội dung của nhánh này nên không xung đột |
| `sua/tccam-tc2138` | TCDASH_033 và `withOwnedCamera` (`2550cb1`) dùng cùng tín hiệu `camera-removed` với [mã, tên]. Hai khóa `SF_CAMERA_CHECKPOINTS`, `SF_CAMERA_RECONNECT_SECONDS` cùng chỗ, cùng chú thích |
| `tcppe` | Thay `PpeResultsPage` bằng page của TCPPE, bỏ 3 khóa trùng `SF_TCPPE_EN_UNDETERMINED`, `SF_TCPPE_LOG_FIELDS`, `SF_TCPPE_STATUS_VALUES`. `Markup.kt` bên đó có hàm `onMarkup`, cần gộp chung |
| `fix/tcveh-tc25` | Gộp xong thì viết TCDASH_040 |

## Câu hỏi

Đã ghi vào `CAN_RIN_CHOT.md` (Q104, Q105). Trong lúc chờ, code giữ cách nêu ở cột Đề xuất.

| TC_ID | Hỏi | Đề xuất |
| --- | --- | --- |
| TCDASH_025 (Q104) | Bước 4 ghi event High chỉ có ở chuông và AI Events, trong khi 020 và 038 ghi event High hiện ở Bảng Sự kiện High | Sửa câu ở bước 4 của 025. Code chỉ kiểm event High không nằm trong khối Live |
| TCDASH_041 (Q105) | Gọi ô là "thời gian phản hồi cảnh báo", 002 và 003 gọi "Thời gian hiển thị cảnh báo" | Dùng một tên. Code coi là cùng một ô |

## Lệnh chạy

```
gradlew.bat :tests:test --tests "*tests.dashboard.*"
```

## Kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 17 lớp offline | 84/84 Pass, trong đó 14 bài mới của `DashboardSpecTest`, `DashboardMarkupTest` |
| Dry-run module | 41 mã, không trùng, không dư. Thiếu TCDASH_040 như bảng trên. Tên hàm, tag, DisplayName và Scenario Type khớp bản TC |
| Dry-run toàn dự án | 556 bài, 472 mã, không trùng |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |
| Gộp thử (`git merge-tree`, chưa build bản gộp) | Code: chỉ `sua/tcnav-tc2138` và `tcppe` xung đột, xem mục Khi gộp. Tài liệu: xung đột với `sua/tcnav-tc2138`, `sua/tcevt-tc2138` ở chỗ các nhánh cùng thêm mục, giữ cả hai phần |
