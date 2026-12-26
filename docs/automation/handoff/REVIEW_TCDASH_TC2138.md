# Review TCDASH_TC2138
Commit: 9afb370 (code 1ed7590, nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

Đọc diff và Testcases trước, đọc bàn giao sau. TC lấy từ `tc/TCDASH.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA, nên mọi lỗi dưới đây tìm từ code, TC và bằng chứng đã có trong repo. Có 6 lỗi Trung bình, 8 lỗi Thấp, không có lỗi Cao.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Dry-run `*tests.dashboard.*` | 55 bài, 41 TC_ID, không trùng mã |
| Dry-run toàn dự án | 556 bài, 472 TC_ID, không trùng mã |
| 17 lớp offline, `--rerun` | 84/84 Pass, 0 Skip |
| `git diff --check` trên `6f9678d..9afb370` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với từng nhánh chưa gộp, `:tests:compileTestKotlin` | Cả 5 nhánh biên dịch được sau khi gỡ xung đột, xem mục Khi gộp |

Thử làm hỏng code trên bản clone tạm, chạy `DashboardMarkupTest` và `DashboardSpecTest`. Cả 6 lần đều có đúng một bài Fail:

| Phần làm hỏng | Bài Fail |
| --- | --- |
| `metrics` giữ cả dòng ghi chú | `metricKeepsValueAndDropsNote` |
| `pigPairs` bỏ kiểm hai cột chồng nhau | `pigPairsCountEmptyMarksAndRejectOverlap` |
| `highHasPagination` luôn trả false | `highTableDetectsPagination` |
| `dimmedPanels` bỏ qua độ mờ của chính khối | `titleLinesAndDimmedPanels` |
| `DashboardSpec.isNull` coi trường thiếu là null | `missingFieldIsNotNullValue` |
| `valuesAt` lấy mốc đầu khi có hai mốc cùng tháng | `readsSeriesByDayAndMonth` |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Dữ liệu | `DashboardCameraTest.kt:101`, `DashboardPigSessionTest.kt:83` | Tìm camera bằng `cameraId`. Theo PB-024 và bàn giao TCNAV_012, TCCPB_003, API trả mã ở `items[].id`, không có `cameraId`. TC 006, 042 chỉ yêu cầu tên trường `cameraStatus` | Bài offline tạm với `{"id":"CAM-1","cameraStatus":"Online"}`: `identity` ra `CAM-1`, `cameraId` ra null. Khi đó 006, 042 Fail ngay bước 1 "Thiếu camera test", 039 Blocked với lý do sai "Cần camera đếm Online" | Dùng `it.identity` ở cả hai chỗ |
| R2 | Trung bình | Assertion | `DashboardTestSupport.kt:301-313`, `340-345`; nơi gọi `DashboardCameraTest.kt:75-77`, `83-91`, `DashboardPigTest.kt:181-189`, `DashboardAcceptanceTest.kt:68-73`, `172-177` | Xác nhận đến muộn bị tính là Fail. `signal` lấy giờ ghi trong tệp, còn `observedWithin` trả false ngay khi đã quá hạn, chưa nhìn trang lần nào | Kỹ thuật viên ngắt camera lúc 10:00:00, 10:01:10 mới lưu tệp. 006 báo "Hai ô camera chưa đổi trong 60 giây" dù web có thể đã đổi đúng. Tương tự với 028, 029, 031, 042 | Hết hạn trước khi bắt đầu quan sát thì Blocked "xác nhận đến muộn" theo PB-064, như `PigSessionTest.timed`. Event gửi bằng `publishTimed` giữ cách hiện tại |
| R3 | Trung bình | Assertion | `DashboardAcceptanceTest.kt:64-73` | 029 có thể Pass khi biểu đồ không cập nhật, vì không kiểm tỉ lệ trước lượt khác tỉ lệ mong đợi | Chạy lần hai trong ngày: khử trùng từ 2/3 thành 4/6, cách ly từ 1/2 thành 2/4. Tỉ lệ không đổi nên bước 4 đạt ngay cả khi biểu đồ đứng yên | So tỉ lệ đang hiện với tỉ lệ mong đợi trước khi gửi tín hiệu. Bằng nhau ở đường nào thì Blocked và nêu cần dữ liệu khác, theo PB-064 |
| R4 | Trung bình | Assertion | `DashboardTrendTest.kt:246`, `271` | 032 không thấy kết nối SSE mở lúc tải trang, vì `clearNetwork()` ở bước 1 đã xóa bản ghi. TC bước 8 cho tối đa 1 kết nối | Web mở 2 kết nối SSE khi vào Dashboard rồi giữ nguyên: test đếm được 0 và Pass. Dòng này có từ trước, nhưng 032 thuộc nhóm Sửa | Đếm `eventsource` trước `clearNetwork()` rồi cộng số mở thêm sau đó |
| R5 | Trung bình | Dữ liệu | `DashboardPigTest.kt:169`, `182`, `250-254` | 028 gọi `/api/pig-counting/sessions` không có `limit=200`, trong khi Data input ghi `?limit=200` | Mặc định của server ít hơn số phiên trong 7 ngày: tổng tính từ API thiếu phiên, bước 1 Fail sai. 010, 011 không ghi `limit` nên giữ nguyên | Dùng lại `allSessions` như 027 |
| R6 | Trung bình | Expected | `DashboardPigTest.kt:142-143` | 027 bước 5 yêu cầu "trang không tải lại" nhưng không có assertion. Lượt về 7 ngày đi qua `selectWeek`, không qua `choose` | Web tải lại cả trang khi chọn "7 days", bộ lọc đã lưu nên biểu đồ vẫn đủ 7 mốc: test Pass | Thêm `assertNoReload(5)` ngay sau `restoreWeekAfter`, hoặc gọi `choose(5, WEEK, …)` như 028 |
| R7 | Thấp | Dọn dữ liệu | `DashboardAverageTimeTest.kt:32-33` | 041 gửi yêu cầu nạp dữ liệu trước khi đăng ký yêu cầu trả môi trường | Dev đã nạp E1 đến E4 nhưng tệp xác nhận không tới: test Blocked, không ai được yêu cầu dọn | Đưa lệnh nạp vào trong khối `AutoCloseable` |
| R8 | Thấp | Dọn dữ liệu | `DashboardCameraTest.kt:207-211` | 033 đọc API một lần rồi kết luận camera test không tồn tại | `submit()` hết giờ, vài giây sau web mới ghi camera: `awaitRemoval` thoát sớm, camera nằm lại (PB-082) | Theo dõi thêm một khoảng trước khi bỏ qua, như `withOwnedCamera` ở `sua/tccam-tc2138` |
| R9 | Thấp | Luồng | `DashboardCameraTest.kt:83-84` | `SF_CAMERA_RECONNECT_SECONDS` chỉ được đọc sau khi đã ngắt và nối lại camera thật | Thiếu khóa hoặc khóa sai dạng: kỹ thuật viên thao tác xong mới thấy Blocked | Đọc và kiểm khóa trước tín hiệu ngắt. Thiếu khóa vẫn ghi `block` và chạy tiếp được bước 3, 4 |
| R10 | Thấp | Flaky | `DashboardOverviewTest.kt:116-134` (003), `287`, `316-319` (035), `350-360` (036); `DashboardEventsTest.kt:120-124` (019) | So số giữa hai lần đọc mà không có điều kiện "không có nguồn event khác". TC của các ca này cũng không ghi điều kiện đó | Một event Critical của camera khác tới giữa hai lần đọc: Fail sai (PB-093). Không thấy trường hợp Pass sai | Đọc lại UI và API tới khi hai bên đứng yên rồi mới so. Hoặc bổ sung Pre-condition, xem mục Chờ chốt |
| R11 | Thấp | Assertion | `DashboardPigTest.kt:153`, `208` | 027 đoán nhãn "Sessions" hoặc "Session" trong tooltip, bàn giao không ghi đây là chữ chưa chốt. Bước 8 chỉ đọc trang đầu của Counting History | Web ghi "3 lots": Fail sai. Phiên của ngày cần so nằm ở trang sau: tổng thiếu, Fail sai | Lấy nhãn từ khóa do dev điền, ghi vào bàn giao. Bảng còn trang sau thì đọc tiếp hoặc Blocked bằng `hasNext()` |
| R12 | Thấp | Assertion | `DashboardAcceptanceTest.kt:259`, `262-266` | 029 bước 8 chấp nhận "Unknown" ở bất kỳ cột nào của lượt G. Kết quả khử trùng của A, B, C chỉ kiểm qua API | Cột người lái hiện "Unknown" còn cột khử trùng hiện "Failed": vẫn Pass | Kiểm "Unknown" ở cột kết quả khử trùng của G, thêm cột này cho A, B, C |
| R13 | Thấp | Assertion | `DashboardAcceptanceTest.kt:184`, `DashboardTestSupport.kt:158-162` | Tổng Denied của 031 đạt nếu có một số bất kỳ trong khối bằng số cần tìm. Bàn giao mới nói chung là `textOutsideChart` chưa đối chiếu DOM | Tổng Denied thật là 7 nhưng web hiện 9, trong khối có chữ "Last 7 Days": vẫn Pass | Tìm số cạnh nhãn Denied. Chưa có nhãn thì ghi rõ giới hạn và đối chiếu khi chạy web |
| R14 | Thấp | Tài liệu | `TCDASH_TC2138.md:87`, `PpeResultsPage.kt:5` | Ghi chú gộp `tcppe` chưa đủ để thay `PpeResultsPage` an toàn. Chỉ bàn giao nói đây là bản tạm, trong code và `.env.example` không có | Thay bằng `PpeVideoPage` rồi giữ `recent(statuses) - shown`: `Recent` bên đó là `class` thường, so theo tham chiếu, nên 5 dòng cũ đều bị coi là mới và 030 Fail sai | Bổ sung vào bàn giao các điểm ở mục Khi gộp, thêm một dòng "bản tạm" ở KDoc |

## Các điểm được yêu cầu soi

| Điểm | Nhận xét |
| --- | --- |
| TCDASH_040 | Bàn giao ghi rõ ở ba chỗ: chưa viết, chờ `VehiclePassSupport` của `fix/tcveh-tc25`. Không tính là thiếu |
| TCDASH_038, giờ cách nhau 1 giây | Còn đúng ý TC. Giờ khác nhau thì thứ tự 51 dòng mới kiểm được. "Tối đa 50 dòng" chắc: so đúng cả danh sách 50 dòng, event High có sẵn cũ hơn nên bị đẩy ra. Chỉ event High mới của nguồn khác làm Fail sai, đã chặn bằng `SF_DASH_ISOLATED` |
| TCDASH_027, 028 | Ngày lấy từ giờ kết thúc đổi sang giờ Việt Nam. Cửa sổ 7 ngày là D−6 đến D, 6 tháng bắt đầu từ ngày 1 của tháng D−5. `duringDay` chặn chạy sát nửa đêm. 027 bỏ phiên Cancelled và bắt buộc có 1 phiên như vậy. TC của hai ca này không có khoảng 30 ngày. 028 chỉ lọc "đã lưu", đủ khi phiên hủy không có cờ đã lưu. Khi sửa R5 thì lọc Cancelled luôn |
| TCDASH_039, 041 | Trung bình đúng: 2.00 và 3.00, thêm E5 thành 3.00 và 4.00, E4 ở 73 giờ bị loại. Trường hợp không có dữ liệu nằm ở TCDASH_034. 039 kiểm phiên khớp và phiên hủy không tăng số lệch, phiên lệch tăng 1 trong 5 giây |
| TCDASH_006, 042 | Kiểm đúng Critical, New, mỗi camera một event, ở cả API và AI Events, hạn 60 giây. Yêu cầu nối lại được đăng ký trước khi ngắt. Còn R1, R2, R9 |
| TCDASH_033 | Không gửi DELETE. Ca Fail giữa chừng vẫn gửi yêu cầu dọn. Trừ trường hợp R8 |
| TCDASH_010, 012 | Hàm dùng chung bị sửa không làm hai ca đổi hành vi: `openDashboard` giữ nguyên, `metrics` bỏ dòng ghi chú bằng cách khác nhưng cho cùng kết quả. Hai ca vẫn dựa vào bộ lọc còn lại của tài khoản. Nên chuyển sang `openWeekDashboard()` khi có dịp sửa, cùng 016, 017 |
| Ca đếm event | Các ca khác đã chặn bằng `SF_DASH_ISOLATED`. Còn 003, 019, 035, 036 ở R10 |

So thân test giữa hai mốc: đúng 9 ca giữ nguyên là 004, 005, 010, 012, 015, 016, 017, 024, 026, khớp nhóm Không đổi. Mọi ca có việc đều có thay đổi, trừ 040. Không còn test đã gỡ.

## Khi gộp

Trong nhánh này không còn nơi gọi hàm đã xóa. Ở 5 nhánh kia, `containsFixture` và `deleteCreatedCamera` chỉ còn phần khai báo, không có nơi gọi. Các nơi ngoài thư mục `dashboard` dùng `DashboardPage`, `DashboardSpec` đều gọi hàm còn giữ và nhận kết quả như cũ.

| Nhánh | Xung đột code | Biên dịch sau khi gỡ | Cần làm |
| --- | --- | --- | --- |
| `sua/tccam-tc2138` 545e41d | Không | Đạt | Không trùng khóa trong `.env.example` |
| `fix/tcveh-tc25` fe696bc | Không | Đạt | Viết TCDASH_040 |
| `sua/tcevt-tc2138` adcffb7 | Không | Đạt | Tài liệu: giữ cả hai phần |
| `sua/tcnav-tc2138` 529f419 | `CameraListSpec.kt` | Đạt | Bỏ cả `containsFixture` và `containsCameraIdField`, đúng như bàn giao |
| `tcppe` 30a0dd7 | `.env.example`, `Markup.kt`, `FacePlacementZonePage.kt`, `VehicleTestSupport.kt` | Đạt | Hai file cuối đã xung đột sẵn với 6f9678d, không do nhánh này. `LanguageMobileTest` bên đó còn gọi `MOBILE_TIME_VI`, nhưng file đã bị xóa ở nền nên không còn khi gộp |

Khi thay `PpeResultsPage` bằng page của `tcppe`, người gộp cần biết:

- `PpeVideoPage.Recent` không phải `data class`. So lượt mới bằng cặp giờ và trạng thái, không dùng phép trừ hai danh sách.
- Khối kết quả gần đây ở `PpeVideoPage`, bảng ở `PpeLogPage`. `dayRows` của 030 phải nhận `PpeLogPage`.
- `waitForRecent` đổi thành chờ `recentShown()`. `openLog` cần thay bằng cách mở tab của `PpePage`.
- Ba khóa `SF_TCPPE_*` trùng tên và cùng thứ tự giá trị. Chỉ cần bỏ bản ở phần TCDASH.
- `onMarkup` của `tcppe` đặt màn hình 1440×900 và hạn chờ 3 giây, `withMarkup` thì không. Giữ một hàm, chạy lại các lớp Markup của cả hai bên.

## Ghi chú ngoài phạm vi

`PigSupport.kt:165`, `171`, `PigSetupTest.kt:103` và `InstallationFarmTest.kt:263` cũng tìm camera bằng `cameraId`. Phiên TCPIG và TCINS nên xem lại theo R1.

## Phân loại TC lỗi

Không có, vì chưa chạy trên web. Chưa ghi nhận chỗ nào web lệch TC.

## Chờ người phụ trách QA chốt

Q104 (TCDASH_025) và Q105 (TCDASH_041) đã ghi trong bàn giao, đồng ý với đề xuất của hai câu. Thêm:

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCDASH_003, 019, 035, 036 | Các ca này so số đếm giữa hai lần đọc nhưng Pre-condition không loại event của nguồn khác. Có thêm điều kiện như TCDASH_032 không | Thêm câu "Trong lúc chạy TC không có nguồn khác sinh event" vào bốn ca. Chưa chốt thì code đọc lại tới khi số đứng yên |
| TCDASH_027 | Nhãn số phiên trong tooltip của biểu đồ heo là chữ gì ở EN | Dev cung cấp, ghi vào Expected bước 4 và 6 |

## Đề xuất thêm vào PLAYBOOK

- Mở rộng PB-064 cho mọi hàm đo từ mốc do người khác xác nhận: hết hạn trước khi quan sát là Blocked, không phải Fail.
- Kiểm số kết nối SSE thì đếm trước `clearNetwork()`, vì kết nối mở lúc tải trang không phát lại request.

## Việc tiếp theo

Sửa R1 đến R6 rồi chuyển commit mới để review lượt 2. R7 đến R14 nên sửa cùng lượt, không chặn kết luận. Trước khi sửa xong R1, R2 thì chưa nên hẹn kỹ thuật viên ngắt camera cho 006, 042.
