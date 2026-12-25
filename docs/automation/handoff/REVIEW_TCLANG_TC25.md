# Review TCLANG_TC25
Commit: 7f71036 (tài liệu 54a1d0f, merge hàm token cf6979e, nền 1486aaa) · Ngày: 25/12/2026 · Lượt 1 · Kết luận: Cần sửa (phạm vi offline, chưa chạy web)

Đọc độc lập Testcases A121:I141 trên sheet live, đối chiếu đủ 21 ca với code trước khi mở bản bàn giao.

Trong lúc review, sheet đổi 3 ô, đã đọc lại và so với lần đọc đầu:

| Ô | Thay đổi | Code tại 54a1d0f |
|---|---|---|
| I121 (001 bước 3) | Thêm ngoại lệ 2 box thời gian đổi dấu thập phân "." thành "," | TC đổi sau commit, kiểm lại ở lượt 2 |
| I133 (013 bước 3, 5) | Bỏ "Low", "Thấp" khỏi dropdown mức độ | TC đổi sau commit, kiểm lại ở lượt 2 |
| H136 (016 bước 4) | "Theo ngày" thành "7 ngày" | Đã khớp, code chọn "7 ngày" |

18 ca còn lại giữ nguyên nội dung giữa hai lần đọc.

## Kết quả chạy

| Kiểm | Kết quả | Ghi chú |
|---|---|---|
| :tests:compileTestKotlin --rerun --no-build-cache | Đạt | Không có cảnh báo của trình biên dịch |
| Bài offline: ServerCheckTest, MonitoringOfflineTest, PigHistorySpecTest, PigMarkupTest, SecretCaseMatchingTest, TableFileTest, ZoneGeometryTest | 27/27 đạt | Không bài nào chạy qua code TCLANG |
| Dry-run tag TCLANG | 21 bài, 21 mã duy nhất | Thiếu 0, dư 0, trùng 0 so với cột A |
| Tên hàm, tag mã, tiền tố DisplayName, tag loại ca | 21/21 khớp cột A, C | |
| Dry-run toàn dự án | 494 bài, 471 ca có TC_ID, 471 mã duy nhất | Khớp số trong bàn giao |
| git diff --check 1486aaa..54a1d0f | Đạt | |
| :tests:secretScan | Đạt, đối chiếu 4 khóa mật khẩu | |
| Mô phỏng hai nút EN, VI bằng Chrome trên máy | Tái hiện được R2 | Trang tự dựng, không gọi web test |

Chưa chạy ca TCLANG nào trên web. Cột Lần 1–3 của mẫu chưa có dữ liệu.

## Lỗi

Đường dẫn rút gọn: `Session`, `Content` là `LanguageSessionTest.kt`, `LanguageContentTest.kt` trong `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/lang`. `Layout`, `NavBar`, `Bell`, `Login` là `LayoutPage.kt`, `NavBarPage.kt`, `EventBellPage.kt`, `LoginPage.kt` trong `pages/.../pages/common`. `CssColor` là `core/.../core/utils/CssColor.kt`.

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa | Nguồn |
|---|---|---|---|---|---|---|---|
| R1 | Trung bình | Logic | Session:82–84, 87, 91, 458 | 002 luôn Fail ở bước 1. `waitForDetail()` trả id của event, code lại coi là đường dẫn và so với `/events/[^/]+`. Bước 2, 3 cũng so id với `currentPath()` | Có đủ fixture MQTT, web mở đúng trang chi tiết. Hàm trả phần sau `/events/`, phép so ở dòng 84 trả false. Ca này trước giờ Blocked vì thiếu fixture nên lỗi chưa lộ | Dựng đường dẫn từ id như `NavigationTest.kt:104–108`, rồi so với `currentPath()` | Có sẵn |
| R2 | Trung bình | Logic | Session:127, 140; CssColor:104–118 | 003 bước 3 và 8 báo "hai nút cùng xanh" cả khi web đúng. `isBlue` nhận mọi màu có alpha lớn hơn 0, nên lúc nút này mờ dần và nút kia hiện dần đều tính là xanh | Lượt chạy web cũ Fail cả 3 lần ở bước 3 vì lý do này (`REVIEW_TCLANG.md`, dòng 130 và 203). Mô phỏng chuyển màu 150 ms, bấm 20 lần đúng thứ tự, mỗi lần chỉ bật một nút: 20 trong 26 mẫu bị tính là cùng xanh, không mẫu nào có hai nút cùng đậm hoàn toàn. Lượt 2 mới thêm nên ca Fail ở bước 3, không tới bước 8 | Chỉ tính cùng xanh khi cả hai nền gần đậm hoàn toàn, ví dụ alpha từ 200. Bàn giao ghi rõ ngưỡng | Hàm có sẵn, bước 8 mới |
| R3 | Trung bình | Logic | CssColor:101, 107, 116–118 | Bộ theo dõi hai nút ngừng lấy mẫu mà không báo. Khi không có mẫu, hàm trả false và bước 3, 8 đạt | Web dựng lại nút khi đổi ngôn ngữ: phần tử cũ rời trang sau lần bấm đầu, vòng lấy mẫu dừng, 19 lần bấm sau không được kiểm. Lượt bấm kéo dài quá 8 giây cũng vậy | Trả thêm việc bộ theo dõi còn chạy tới lần bấm cuối và đã thấy cả EN lẫn VI được chọn. Thiếu một trong hai thì Fail với lý do không theo dõi được | Có sẵn |
| R4 | Trung bình | Logic | Content:387–403, 431–437; Layout:219–225 | 019, 020 rà mã khóa dịch, "undefined" và cuộn ngang ngay khi có một tiêu đề, chưa chờ dữ liệu của trang hoặc của tab tải xong | Box số liệu hiện "undefined" sau khi API trả về, hoặc bảng nhiều cột tải xong mới gây cuộn ngang. Cả hai lần duyệt đều đọc trước lúc đó và ca đạt | Chờ trang tải xong rồi mới đọc, hoặc theo dõi điều kiện lỗi trong một khoảng cố định như bước 2 của 013 | Có sẵn, phần tab trang chính mới |
| R5 | Trung bình | Logic | Content:399–403 | Phần duyệt tab trang chính mới thêm không báo khi không tìm thấy tab. Thiết bị Edge có 3 tab và Quản lý người dùng có 2 tab theo page object của hai module | Dải tab của Thiết bị Edge không có lớp `border-b-2` như bộ tìm tab đang cần: `tabCount` bằng 0, không ghi finding, tab Dịch vụ và Tài nguyên không được rà mà bước 2 vẫn đạt. Chưa xác minh lớp CSS thật trên web | Khai báo số tab tối thiểu của hai trang này và ghi finding khi thiếu. Tab con trong FaceID và Kiểm soát xe cũng chưa duyệt, cần duyệt hoặc ghi vào phần kiểm tay | Mới |
| R6 | Trung bình | Logic | Content:268–271, 255–256 | Blocked che lỗi thật. I137 bước 3 nêu trường `total`, I136 bước 6 nêu trường `falsePositiveRate`, nhưng thiếu trường thì code báo Blocked | GET /api/events?limit=1 trả 500 hoặc trả 200 không có `total`: 017 Blocked ở bước 1 với lý do thiếu fixture. GET summary bỏ `falsePositiveRate`: 016 Blocked ở bước 6 | Kiểm status 200 và sự có mặt của trường bằng assertion (PB-050). Chỉ Blocked khi `total` đọc được và dưới 1.000 | Có sẵn |
| R7 | Thấp | Logic | Layout:170–171 | Phép rà mã khóa dịch bỏ qua mọi ô trong bảng | Nhãn trạng thái trong bảng AI Events hiện "status.new" hoặc "undefined", 019 vẫn đạt | Rà cả nhãn trong ô cho "undefined". Mã khóa dịch dễ trùng dữ liệu người dùng nhập thì ghi rõ vào phần kiểm tay | Có sẵn |
| R8 | Thấp | Luồng | Bell:12, 17; Layout:86–87; Login:234–236; NavBar:250, 264–267 | Tham số `touch` của `open`, `toggle`, `clickBell`, `switchLanguage` và `allowWrapping` của `menuItemsClipped` chỉ có ca mobile đã xóa truyền true. Nay là code chết | Tìm toàn repo: không còn nơi nào truyền giá trị khác mặc định | Xóa tham số và nhánh đi kèm, ghi vào TRANG_THAI mục 6. Các nhánh đang chờ gộp cũng chỉ dùng trong `LanguageMobileTest.kt` | Mới |
| R9 | Thấp | Logic | Session:317–319 | 007 bước 6 yêu cầu tab A đổi "tức thì". Code đo 1,5 giây cho phụ đề, còn sidebar được chờ tới 10 giây | Phụ đề đổi ngay, sidebar đổi sau 6 giây, ca vẫn đạt | Đưa tên menu vào cùng lần chờ 1,5 giây như bước 2 | Có sẵn |
| R10 | Thấp | Chạy | Content:224–236 | 016 đọc False Positive Rate ngay khi dòng seed đổi sang Resolved, box có thể chưa tính lại | Có 1 event False Positive và 2 Resolved, box ghi "33.3%". Đánh dấu thêm 1 Resolved, code đọc "33.3%", box đổi thành "25.0%" trước bước 2. Ca Fail dù web đúng | Chờ box khớp `falsePositiveRate` của API trước khi lấy mốc | Có sẵn |

Thứ tự nên sửa: R1, R2, R3, R5, R4, R6, rồi các mục Thấp.

## Phần đã kiểm, không có lỗi

- 003: đúng 2 lượt, mỗi lượt 20 lần. Lượt 1 từ EN tới VI, lượt 2 từ VI tới EN. Trạng thái cuối, 12 mục sidebar, hai bộ lọc, màu nút, không tải lại trang, không gọi /api, `cpf_lang`, F5 và Console đều được kiểm ở cả hai lượt. Console của lượt 1 được đọc trước khi xóa để bắt đầu lượt 2.
- 004, 021: bỏ họ tên trước khi tìm tên nhóm quyền. Dòng 2 của thẻ vẫn được so đúng chữ nên không tạo Pass sai.
- 005 bước 5, 8, 007 bước 3, 008 bước 6 và 021 khớp Expected.
- 013: chỉ còn 3 dòng, theo dõi dòng Low thêm 3 giây và kiểm lại ở bước 9 sau khi bảng tải lại. Event tìm theo mã chạy nên dữ liệu lượt trước không ảnh hưởng.
- 001, 006, 009, 010, 011, 012, 014, 015, 018: các bước khớp sheet, trừ ô I121 đổi sau commit.
- 019, 020 giữ tag `partial`. Phần rà chữ còn sót và tràn chữ bằng mắt đúng ghi chú ở F139, F140.
- Ngôn ngữ nằm trong context riêng của từng ca, đóng ở teardown kể cả khi ca lỗi, nên không để lại VI cho ca sau. Hồ sơ Chrome của 005 nằm trong thư mục tạm.
- Bốn ca mobile cũ không còn trên sheet: 21 ca TCLANG đều có cột D là Windows. 10 hàm page đã xóa không còn nơi gọi trong repo và trên `fix/tclog-tc25`, `fix/tcuxui-tc25`, `tcppe`, `tcsec`, `tccompat`.
- `LayoutPage`, `NavBarPage`, `EventBellPage`, `DashboardPage` chỉ bị xóa hàm và hằng số riêng của các hàm đó, không đổi hành vi với module khác.
- Hàm token System Admin ở cf6979e vẫn gọi POST /api/auth/login như trước. Các nơi gọi ở TCDASH, TCINS và `AppTest` giữ kết quả cũ.
- Diff code không có mật khẩu, token, URL, địa chỉ IP, tên người hoặc mã yêu cầu. Bàn giao nêu đủ ba điểm mâu thuẫn của TC, nay đã được chốt trên sheet.

## Phân loại TC lỗi

Chưa có ca chạy web nên chưa có TC lỗi để phân loại. Kết quả Fail cũ của 003 ở bước 3 cần xét lại sau khi sửa R2, vì bằng chứng lúc đó nằm trong hiệu ứng chuyển màu.

## Chờ người phụ trách QA chốt

- TCLANG_003 bước 3, 8: khoảng chuyển màu ngắn khi nút này mờ dần, nút kia hiện dần có tính là "cả 2 nút cùng nền xanh" không. Đề xuất không tính, chỉ tính khi cả hai cùng đậm.
- Dev cấp 6 tên loại sự kiện VI (014) và đơn vị EN ở dòng đếm (017).

## Chưa kiểm được

- 002 tìm tiêu đề "Event <mã>" cả ở chế độ VI. Sheet không nêu tiêu đề này đổi hay giữ khi sang VI, cần xem trên web.
- 003 bước 4, 9: web test nhận event thật liên tục. Nếu trang AI Events gọi lại /api khi có event mới thì request đó bị tính là do bấm nút. Cần chạy lúc ít event để phân biệt.
- 013 và 014 để lại event Critical, High ở trạng thái New trên camera fixture. Sheet không yêu cầu dọn. Xếp lịch riêng với TCWALL vì ô camera tính cảnh báo theo các event này (PB-066).

## Đề xuất thêm vào PLAYBOOK

- Khi kiểm hai nút không cùng được chọn trong lúc bấm nhanh, bỏ qua màu còn trong suốt và xác nhận bộ theo dõi chạy tới lần bấm cuối.
- `EventDetailPage.waitForDetail` trả id, không trả đường dẫn. Ghép với `EventsPage.PATH` trước khi so URL.

## Việc tiếp theo cho agent code

Sửa R1–R6 trước, R7–R10 sửa cùng lượt hoặc ghi lý do. Cập nhật 001 và 013 theo I121, I133. Ghi hash mới vào bàn giao để review lượt 2.

# Lượt 2
Commit: d7089fc, 13e9d49 (tài liệu 0f6ab91, nền lượt 1 là 54a1d0f) · Ngày: 25/12/2026 · Kết luận: Cần sửa (phạm vi offline, chưa chạy web)

R1–R10 đã sửa. Còn 1 lỗi mức Trung bình (R11) và 1 lỗi mức Thấp (R12), cả hai nằm ở phần duyệt tab Thiết bị Edge mới thêm khi sửa R5.

Đọc lại A121:I141 trên sheet live và so từng ô với bản đọc ở lượt 1. Đúng 5 ô đổi: I121 (001), I123 (003), I133 (013), E136 và H136 (016). Câu hỏi về chuyển màu ở lượt 1 đã được chốt ở I123: chỉ tính khi cả hai nút cùng xanh đậm.

## Kết quả chạy lượt 2

| Kiểm | Kết quả | Ghi chú |
|---|---|---|
| :tests:compileTestKotlin --rerun --no-build-cache | Đạt | Không có cảnh báo |
| Bài offline | 33/33 đạt | 4 bài core, 29 bài tests, trong đó LanguageMarkupTest 6 bài |
| LanguageMarkupTest chạy lặp với --rerun | 11/11 lượt đạt | 7 lượt bình thường, 4 lượt có tải CPU do review tạo thêm |
| Dry-run tag TCLANG | 21 bài, 21 mã duy nhất | Thiếu 0, dư 0, trùng 0 so với cột A |
| Dry-run toàn dự án | 500 bài, 471 ca có TC_ID, 471 mã duy nhất | Khớp bàn giao |
| git diff --check 1486aaa..0f6ab91 | Đạt | |
| :tests:secretScan | Đạt, đối chiếu 4 khóa mật khẩu | |
| Đoạn thử riêng trên bản clone tạm | Tái hiện được R11 | Trang tự dựng, không gọi web test, không commit |

## Lỗi đã sửa

| Mã | Kết quả | Bằng chứng |
|---|---|---|
| R1 | Đã sửa | 002 ghép `/events` với id, bước 1–3 so cùng `currentPath()` |
| R2 | Đã sửa | Bấm nhanh với chuyển màu 150 ms: 100/100 lượt không báo nhầm. Hai nút cùng xanh đậm 100 ms: 150/150 lượt đều bắt được |
| R3 | Đã sửa | Nút dựng lại thì theo nút mới. Mất nút, tải lại trang hoặc quá 120 giây thì `complete` là false và ca Fail kèm lý do |
| R4 | Đã sửa | Chờ API yên 1 giây ở từng trang, từng tab và lượt duyệt thứ hai |
| R5 | Đã sửa phần báo thiếu tab | Cách mở tab Edge sinh R11, R12 |
| R6 | Đã sửa | 016, 017 kiểm status 200 và trường bằng assertion. Chỉ Blocked khi `total` dưới 1.000 |
| R7 | Đã sửa | Dò "undefined" trong ô bảng. Mã khóa dịch trong ô bảng đã ghi vào phần kiểm tay |
| R8 | Đã sửa | Không còn nơi truyền `touch` cho chuông, nút ngôn ngữ hoặc `allowWrapping`. Các nhánh khác chỉ còn ở bản cũ của `LanguageTest`, `LanguageMobileTest` |
| R9 | Đã sửa | 007 bước 6 chờ trang và sidebar chung 1,5 giây |
| R10 | Đã sửa | 016 chờ box khớp API rồi mới lấy mốc |

## Lỗi còn lại

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa | Nguồn |
|---|---|---|---|---|---|---|---|
| R11 | Trung bình | Logic | `LanguageContentTest.kt:493–502`; `EdgeDevicesPage.kt:387` | 019 không thể Pass. `waitForTab(RESOURCES)` chờ thẻ có tiêu đề "Disks", nhưng ở chế độ VI thẻ này là "Ổ đĩa" (Review UI v2, EDG-RESOURCE-01 và 05) | Web dịch đúng: tab Tài nguyên mở được nhưng code chờ hết 10 giây, không rà tab này rồi báo Blocked "mới rà 2/3 tab". Trang tự dựng cho kết quả EN mở được, VI không mở được. Nếu web còn sót chữ "Disks" thì code lại coi là mở được | Cho điều kiện tab Tài nguyên nhận cả "Disks" và "Ổ đĩa" như `STOPPED` ở cùng file. Thêm bài offline cho cả hai ngôn ngữ | Mới, do dùng `waitForTab` ở chế độ VI |
| R12 | Thấp | Logic | `LanguageContentTest.kt:495–499, 441, 489` | Tab Edge sai ngôn ngữ thành Blocked thay vì Fail | Ở chế độ VI, web hiện đủ 3 tab nhưng một tab vẫn ghi "Services". Tab bị bỏ qua, ca báo Blocked, trong khi I139 bước 2 không cho còn chữ tiếng Anh | Dải tab đã hiện mà tên khác danh sách trên sheet thì ghi vào `findings`. Chỉ Blocked khi không tìm thấy dải tab | Mới |

## Điểm được yêu cầu kiểm kỹ

- SSE không giữ 019, 020 ở trạng thái chờ. Trace cũ (TCUXUI_009, 010, 012, 026, 034) cho thấy `/api/stream/notifications` và `/api/stream/events` có response 200 trong khoảng 0,25 giây, nên bộ ghi coi là xong.
- Request định kỳ đã biết cách nhau 5 giây trở lên: Kiểm soát xe 5 giây, Edge 10 giây, tab Tài nguyên 15 giây theo Review UI v2. Khoảng yên 1 giây vẫn đạt được. Chưa có trace hoặc nhịp gọi thật của Camera Wall và Giám sát khuôn mặt, cần xem khi chạy web.
- Blocked không che lỗi đã tìm thấy: `assertAll` kiểm `findings` và Console trước, `blocked` gọi sau cùng.
- Nền của nút không chọn: web hiện dùng nền trong suốt (PB-009 ghi alpha 45 giữa lúc chuyển màu) nên ngưỡng 200 đúng. Màu xám đục đứng yên không bị tính là xanh. Nếu web đổi sang nền xám đục có chuyển màu, màu pha giữa xám và xanh sẽ làm 003 Fail sai, đã tái hiện trên trang tự dựng. Bàn giao đã nêu giới hạn này, chưa cần sửa.
- 001: 4 box camera, event, heo giữ nguyên số. Hai box thời gian đổi "." thành "," chưa kiểm vì chưa có nhãn EN. Bàn giao đã ghi ở phần chưa kiểm.
- 003, 013, 016 khớp sheet mới. 013 vẫn gửi event Low và kiểm dòng này không hiện ở bước 2, 6, 9.
- `NetworkRecorder` chỉ thêm phần theo dõi request đang chờ, không đổi dữ liệu các module khác đang đọc. `PairWatch` chỉ TCLANG_003 dùng. `menuItemsClipped` giữ nguyên nhánh mặc định mà TCUXUI gọi.
- LanguageMarkupTest bắt được lỗi thật: các bài có cả trường hợp đúng và sai. Test chỉ dùng Chromium và máy chủ loopback, không đọc cấu hình, không gọi web test.
- Phần thêm mới không có mật khẩu, token, URL, địa chỉ IP, tên người hoặc mã yêu cầu. Không thấy code chết mới.

## Còn chờ

- Dev cấp nhãn EN của 4 box mới ở Dashboard (001), 6 tên loại sự kiện VI (014), đơn vị EN ở dòng đếm (017).
- Các mục "Chưa kiểm được" của lượt 1 vẫn cần xem khi chạy web.

## Việc tiếp theo cho agent code

Sửa R11, R12 trong cùng một commit rồi báo hash. Lượt 3 chỉ kiểm phần tab Edge và chạy lại các lệnh offline.

# Lượt 3
Commit: 992e25d (tài liệu 7d7dbee, nền lượt 2 là 0f6ab91) · Ngày: 25/12/2026 · Kết luận: Đạt về code trong phạm vi offline, chưa xác nhận trên web

R11, R12 đã sửa đúng. Không còn lỗi mở từ ba lượt review. Sheet A121:I141 không đổi so với lượt 2.

## Kết quả chạy lượt 3

| Kiểm | Kết quả | Ghi chú |
|---|---|---|
| :tests:compileTestKotlin --rerun --no-build-cache | Đạt | Không có cảnh báo |
| Bài offline | 37/37 đạt | 4 bài core, 33 bài tests, trong đó LanguageMarkupTest 10 bài |
| LanguageMarkupTest chạy riêng với --rerun | 5/5 lượt đạt | Mỗi lượt 10 bài, 34–37 giây |
| Dry-run tag TCLANG | 21 bài, 21 mã duy nhất | Thiếu 0, dư 0, trùng 0 so với cột A |
| Dry-run toàn dự án | 504 bài, 471 ca có TC_ID, 471 mã duy nhất | Khớp bàn giao |
| git diff --check 1486aaa..7d7dbee | Đạt | |
| :tests:secretScan | Đạt, đối chiếu 4 khóa mật khẩu | |

## Lỗi đã sửa

| Mã | Kết quả | Bằng chứng |
|---|---|---|
| R11 | Đã sửa | Tab Tài nguyên mở được khi thẻ ghi "Disks" hoặc "Ổ đĩa". Thẻ còn sai ngôn ngữ thì ghi vào `findings`. "Ổ đĩa" khớp EDG-RESOURCE-01, 05 và "Disks" khớp TCEDG_018. "Dịch vụ không chạy" khớp EDG-OVERVIEW-10 và TCEDG_002 |
| R12 | Đã sửa | Dải tab hiện mà tên khác sheet thì ghi vào `findings`, tab sai ngôn ngữ vẫn được mở để rà. Chỉ vào `unchecked` khi không thấy dải tab hoặc không mở được tab. `assertAll` kiểm `findings` trước khi gọi `blocked` |

## Bài offline mới có bắt được lỗi không

Thử cố ý làm hỏng code trên bản clone tạm, không commit:

| Phần làm hỏng | Kết quả |
|---|---|
| Tab Tài nguyên chỉ nhận "Disks" như trước | 3 bài Fail |
| Bỏ phép so tên dải tab | `englishEdgeTabInVietnameseIsAFinding` Fail |
| Bỏ phép kiểm tiêu đề sai ngôn ngữ | `titleInOtherLanguageIsAFindingAfterTheTabOpens` Fail |

Các bài dùng máy chủ loopback với cổng tự cấp, không có URL viết cứng, không gọi web test.

## Ảnh hưởng tới TCEDG

- `waitForTab` chỉ nới điều kiện của tab Tài nguyên. Khối dịch vụ không chạy đã nhận cả hai ngôn ngữ từ trước. Web hiện đúng ngôn ngữ thì mọi ca TCEDG giữ kết quả cũ.
- Web ở EN hiện nhầm "Ổ đĩa": trước đây mọi ca mở tab Tài nguyên đều Fail ở bước mở tab. Nay TCEDG_003 và các ca chỉ mở tab sẽ đi tiếp, vì Expected của các ca này không nói tới tiêu đề thẻ. TCEDG_018 vẫn Fail ở bước 2 và TCEDG_019 vẫn Fail ở bước 1 vì tìm thẻ "Disks". TCLANG_020 cũng Fail. Lỗi này không bị bỏ sót.

## Đã kiểm thêm

- `EdgeTabInspection.kt` nằm trong `tests/lang`, chỉ gọi page object, không gọi trực tiếp Playwright. Bản cũ của hàm trong `LanguageContentTest.kt` đã xóa, không trùng, không có code chết mới.
- Tham số `tab` của `EdgeDevicesPage` có giá trị mặc định nên các nơi gọi trên nhánh này và 6 nhánh đang chờ gộp không phải sửa.
- Phần thêm mới không có mật khẩu, token, URL, địa chỉ IP, tên người hoặc mã yêu cầu.

## Chờ người phụ trách QA chốt

- Thiết bị Edge có 3 hay 4 tab. TCEDG_001 bước 3 ghi đúng 3 tab, còn EDG-OVERVIEW-02 ghi thêm tab "Lịch sử thao tác". Code theo Testcases. Khi web có tab thứ tư, TCLANG_019, 020 và TCEDG_001, 002 sẽ Fail cho tới khi sheet được sửa.

## Cần xem khi chạy web

- Nhịp gọi API của Camera Wall và Giám sát khuôn mặt, vì gọi dày hơn 1 giây một lần sẽ làm 019, 020 Blocked.
- Tiêu đề "Event <mã>" của 002 ở chế độ VI.
- Request do event thật trong lúc bấm nhanh ở 003 bước 4, 9.
- Dữ liệu dev còn phải cấp cho 001, 014, 017 như lượt 2.

## Việc tiếp theo cho agent code

Có thể đưa nhánh vào hàng chờ tích hợp. Khi gộp, giữ bản đã xóa của `LanguageMobileTest.kt` và bản mới của `LanguageTest.kt`. Chạy 21 ca trên web khi có lịch, tách khỏi lượt chạy dùng chung chuông (PB-012).
