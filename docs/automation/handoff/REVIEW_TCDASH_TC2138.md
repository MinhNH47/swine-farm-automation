# Review TCDASH_TC2138
Kết luận mới nhất: **Đạt** ở mức code và kiểm offline, lượt 2 tại f9836eb. Xem mục Lượt 2 ở cuối.

Lượt 1 · Commit: 9afb370 (code 1ed7590, nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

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

## Lượt 2

Commit: f9836eb (code af24b13, 0ddb03e) · Ngày: 26/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline

Đọc diff `9afb370..f9836eb` và đối chiếu lại TC của các ca bị sửa, đọc bàn giao sau. R1 đến R14 đã hết. Có 3 lỗi Thấp mới, không chặn việc gộp. Chưa chạy ca nào trên web, chưa gửi request tới QA.

### Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Dry-run toàn dự án | 572 bài, 472 TC_ID, không trùng mã |
| Phần Dashboard trong lượt trên | 71 bài, 41 TC_ID |
| 18 lớp offline, `--rerun` | 100/100 Pass, 0 Skip |
| `git diff --check` trên `9afb370..f9836eb` và `6f9678d..f9836eb` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

### R1 đến R14

Trên clone tạm, đổi lại 15 chỗ về cách làm sai rồi chạy bài offline. Chỗ nào cũng có đúng bài tương ứng Fail.

| Mã | Kết quả | Căn cứ |
| --- | --- | --- |
| R1 | Hết | 006, 039, 042 nhận mã ở `cameraId` hoặc `id`. Đổi về `cameraId` thì `findsCameraByIdOrCameraId` Fail |
| R2 | Hết | Xem mục Xác nhận tới muộn |
| R3 | Hết | So tỉ lệ tính từ nhật ký và tỉ lệ đang hiện trước khi gửi tín hiệu. Bỏ một trong hai phép so đều có bài Fail. `clearNetwork()` cũng được chuyển lên trước tín hiệu, nên bước 4 thấy cả lần tải lại trang trong lúc chờ dev |
| R4 | Hết lỗi cũ | Trang thật trên máy cục bộ mở 2 kết nối lúc tải: vẫn đếm đủ 2 sau khi xóa bản ghi. Còn R15 |
| R5 | Hết | 028 đọc theo trang `limit=200`, bỏ Cancelled, dùng chung `allSessions` với 027 |
| R6 | Hết, đọc code | Bước 5 gọi `choose`: xóa bản ghi trước khi chọn, đợi 7 mốc, rồi `assertNoReload(5)`. Lần tải lại trang giữa chừng bị ghi là `document` nên Fail |
| R7 | Hết, đọc code | Yêu cầu trả môi trường được đăng ký trước. Dev không xác nhận nạp dữ liệu thì vẫn nhận yêu cầu trả |
| R8 | Hết, đọc code | Khi API chưa có camera thì theo dõi thêm 5 giây, bằng khoảng của `withOwnedCamera`. Ca Pass không chờ thêm vì camera có sẵn ở lần đọc đầu |
| R9 | Hết, đọc code | Khóa được đọc trước khi mở Dashboard. Sai dạng thì Blocked, chưa ngắt camera. Thiếu thì ghi blocker, vẫn kiểm phần mất kết nối và yêu cầu nối lại |
| R10 | Hết phần số liệu | Xem mục Đọc lại số liệu. Còn R16 |
| R11 | Hết | Nhãn số phiên lấy từ khóa dev. Trang đầu chưa đủ phiên mà còn trang sau thì Blocked |
| R12 | Hết | Chỉ đọc cột có tên trong `SF_DASH_BIO_SPRAY_COLUMN`. Thiếu khóa thì Blocked, không Pass |
| R13 | Hết | Khối có "Last 7 Days", "Total Denied", "9" mà cần 7 thì ra sai, cần 9 thì ra đúng. Chưa chắc thì Blocked. Khi có nhãn từ dev cần thử lại, vì dòng dạng "Total denied (last 7 days)" kèm "9 passes" vẫn bị đọc thành 7 |
| R14 | Hết | Gộp thử `tcppe` rồi thay `PpeResultsPage` đúng các bước trong bàn giao: biên dịch được. Thiếu một bước nhỏ, xem R17 |

### Lỗi mới

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R15 | Thấp | Flaky | `DashboardReadings.kt:61-76`, `DashboardTrendTest.kt:271-272` | 032 đếm số lần mở kết nối SSE từ lúc tải trang. TC bước 8 ghi "tab Dashboard có không quá 1 kết nối SSE", tức số kết nối đang mở. Đề xuất ở R4 lượt 1 chưa tính tới trường hợp nối lại | Trang cục bộ mở 1 kết nối, server ngắt sau 1 giây: sau 3 giây `opened()` ra 3 dù lúc nào cũng chỉ có 1 kết nối. Trang tự đóng rồi mở lại: ra 2. Cả hai đều Fail sai | Đếm kết nối đang mở. Playwright báo `requestfinished` khi server ngắt và `requestfailed` khi trang tự đóng, nên trừ hai sự kiện này là đủ. Hai kết nối mở cùng lúc vẫn ra 2. Nên sửa trước khi chạy 032 trên web |
| R16 | Thấp | Flaky | `DashboardOverviewTest.kt:117`, `125-126` | 003 cộng dồn request lạ của mọi lượt đọc, kể cả lượt đã bỏ vì dữ liệu đổi giữa chừng | Event của camera khác tới trong 1,5 giây sau khi bấm VI, web gọi lại `/api/dashboard`. Lượt sau đọc sạch, số khớp, nhưng bước 10 vẫn Fail vì request của lượt đầu | Chỉ xét request của lượt được dùng để so. Lỗi thật xảy ra ở mọi lần đổi ngôn ngữ nên lượt đó vẫn bắt được |
| R17 | Thấp | Tài liệu | `TCDASH_TC2138.md`, mục Khi gộp và Câu hỏi | Có dòng trống giữa bảng Câu hỏi nên 4 dòng cuối không hiện thành bảng. Các bước thay `PpeResultsPage` thiếu `PpeResultsPage.PATH` thành `PpePage.PATH`. `sua/tccam-tc2138` nay đã chứa TCNAV nên cũng xung đột `CameraListSpec.kt` | Xem bàn giao ở chế độ hiển thị. Xóa `PpeResultsPage.kt` thì 030 không biên dịch | Sửa trong commit tài liệu kế tiếp |

### Xác nhận tới muộn (R2)

Cách làm đúng với TC và PB-064:

- Đã quá hạn, nhìn thêm 5 giây mà trang vẫn sai thì Fail là đúng. TC yêu cầu đổi trong 60 giây kể từ lúc ngắt, lúc này đã quá 60 giây mà chưa đổi, nên kết luận không phụ thuộc vào việc tệp tới muộn.
- Đã quá hạn mà trang đúng thì không biết đổi lúc nào, nên Blocked. PB-064 cấm kết luận Đạt ở trường hợp này.
- Đã nhìn được trang trong hạn thì hạn 60 giây giữ nguyên. Trang đổi ở giây 60,5 vẫn Fail.
- Còn 300 ms mà một lần đọc mất 1 giây thì được tính là chưa nhìn trong hạn, không Fail oan.

031 còn một giới hạn có từ trước: người khác đi qua camera trong lúc chờ làm số vượt mong đợi và Fail. Khi hẹn lượt chạy nên giữ khu vực camera trống.

### Đọc lại số liệu (R10)

Không thấy đường nào biến lỗi thật thành Pass:

- 019, 036 chỉ so hai lần đọc với nhau, không so với số mong đợi. Hai số đứng yên mà lệch thì vẫn Fail. Số không đứng yên sau 6 lần thì Blocked.
- 003 lệch mà API không đổi thì Fail ngay, không đọc lại. API đổi ở cả 3 lượt thì Blocked.
- 035 không đọc lại. Lệch mà API đã đổi thì Blocked.
- Trang cập nhật chậm vài giây có thể qua được 019, 036. Hai TC này không đo thời gian, phần 5 giây nằm ở 032.

Còn khả năng Fail sai ở 003: `sourceData` không gồm số của PPE, khuôn mặt, an toàn sinh học. Lượt người hoặc xe qua camera giữa hai lần đọc làm số trên biểu đồ đổi mà API được coi là không đổi. Chốt Q110 theo đề xuất sẽ hết phần này.

### Thay đổi ngoài R1 đến R14

Không có thay đổi nào ngoài phạm vi, không nới Expected:

- Các chỗ chặt hơn: 027 so thêm từng dòng Counting History với API. 029 kiểm API của lượt G khác "không áp dụng".
- Các chỗ chuyển từ kiểm yếu sang Blocked: số phiên ở 027 và cột khử trùng ở 029 khi thiếu khóa, tổng Denied ở 031 khi chưa chắc số nào là của nhãn. Không chỗ nào thành Pass.
- 036 đọc API trước khi mở chi tiết event, khác thứ tự TC. Chấp nhận được vì hai bước không phụ thuộc nhau và số trên trang phải đọc trước khi rời Dashboard.
- 9 ca Không đổi không bị sửa. DisplayName và tag giữ nguyên.

### Khi gộp

| Nhánh | Kết quả gộp thử |
| --- | --- |
| `sua/tccam-tc2138` 09756a9 (đã chứa `integration/automation` a61dbeb), rồi `sua/tcevt-tc2138` 669cbae, rồi `fix/tcveh-tc25` fe696bc | Code chỉ xung đột `CameraListSpec.kt`, bỏ cả hai hàm. Biên dịch được, 30 bài offline của Dashboard Pass, không trùng khóa trong `.env.example` |
| `tcppe` 30a0dd7, thay `PpeResultsPage` theo bàn giao | Biên dịch được. Xung đột ở `FacePlacementZonePage.kt`, `VehicleTestSupport.kt` có sẵn từ nền |

### Phân loại TC lỗi

Không có, vì chưa chạy trên web. Chưa ghi nhận chỗ nào web lệch TC.

### Chờ người phụ trách QA chốt

Q104, Q105, Q110, Q111 đã có trong `CAN_RIN_CHOT.md`. Hai câu trong bàn giao chưa có mã:

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCDASH_029 | Cột nào của Access Log ghi kết quả khử trùng Unknown ở bước 8 | Dev cung cấp tên cột, ghi vào Expected bước 8 |
| TCDASH_031 | Tổng số lượt Denied hiện ở đâu, nhãn EN là gì | Dev cung cấp nhãn, ghi vào Expected bước 4 |

### Việc tiếp theo

Gộp được `sua/tcdash-tc2138`. Sửa R15 trước khi chạy 032 trên web, R16 và R17 trong commit kế tiếp. Ba lỗi này không cần thêm lượt review riêng, xem chung khi viết TCDASH_040.
