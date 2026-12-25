# Review TCUXUI_TC25
Commit: 6d54107 (tài liệu fa64091) · Ngày: 25/12/2026 · Kết luận: Đạt ở lượt 3, không còn lỗi mở (phạm vi offline, chưa chạy web)

Lượt 1: 82a3070 (tài liệu 404d956, nền 1486aaa), Cần sửa. Lượt 2: fa228cf (tài liệu 6108caf), Đạt, 3 lỗi Thấp. Nội dung hai lượt này giữ nguyên ở dưới, kết luận hiện tại xem mục "Lượt 3".

Đọc độc lập Testcases A76:I105 trên sheet live trước 14:42, đối chiếu đủ 30 ca với code trước khi mở bản bàn giao. Sheet ở I91 đã là count 0, khớp code 016.

## Kết quả chạy

| Kiểm | Kết quả | Ghi chú |
|---|---|---|
| :tests:testClasses | Đạt | Phần compile lấy từ build cache |
| Dry-run tag TCUXUI | 30 bài, 30 mã duy nhất | JUnit dryRun, không thực thi hàm test |
| Dry-run toàn dự án | 492 bài, 469 bài có TC_ID, 469 mã duy nhất | Khớp số trong bàn giao |
| Đối chiếu 30 mã với cột A, C | 30/30 khớp | Tên hàm, tag mã, tiền tố DisplayName, tag loại ca. Thiếu 0, dư 0, trùng 0 |
| TableFileTest, ZoneGeometryTest, MonitoringOfflineTest, PigHistorySpecTest | 17/17 đạt | Không bài nào chạy qua code TCUXUI, chỉ xác nhận bản build |
| git diff --check 1486aaa 404d956 | Đạt | |
| :tests:secretScan | Đạt với 0 khóa | Worktree review không có `.env`, nên chỉ kiểm quy tắc code và file git. Chưa đối chiếu giá trị mật khẩu |

Chưa chạy ca TCUXUI nào trên web. Cột Lần 1–3 của mẫu chưa có dữ liệu.

## Lỗi

Đường dẫn rút gọn: `Bell`, `Palette`, `Layout`, `EventSupport` là `BellUxUiTest.kt`, `PaletteUxUiTest.kt`, `LayoutUxUiTest.kt`, `EventUxUiSupport.kt` trong `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/uxui`.

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Trung bình | Logic | Bell:40, 54, 448 | 013 và 024 bước 2 nhận bất kỳ số lớn hơn 0 trên chuông. Hai ca không đặt số chưa đọc về 0 nên có thể đọc số cũ, trước khi event vừa gửi tới | Tài khoản đang có 5 event chưa đọc. Broker xác nhận publish, chuông chưa kịp đổi, `assertBadge(2)` trả "5". 013 bước 5 so 5 với API trả 6. 024 chờ ô cạnh AI Events bằng "5" trong khi ô này có thể đã sang 6. 013 Fail, 024 Fail nếu ô cạnh AI Events đã đổi trước lần đọc đầu, dù web đúng | Đọc số trước khi publish rồi chờ chuông bằng số đó cộng 1. Ở 024, đọc lại cả hai ô trong cùng một điều kiện chờ tới khi bằng nhau |
| R2 | Trung bình | Logic | Bell:245–247, 415–424, 452–454; EventSupport:76 | Sau F5, code đọc chuông ngay, chưa chờ web tải số chưa đọc. `assertNoBadge` đạt ở lần đọc đầu tiên vì lúc đó chuông chưa có số | 019 bước 6: F5 xong số cũ hiện lại sau vài trăm ms, ca đã qua bước 6 và lần bấm chuông ở bước 7 xóa số đó, kết quả Pass sai. 024 bước 4 có cùng khoảng hở. 023 bước 4: đang có N chưa đọc nhưng đọc thành 0, bước 6 chờ 1 trong khi chuông hiện N + 1, kết quả Fail sai | Sau F5, chờ web nhận xong số chưa đọc (phản hồi request của trang) rồi mới đọc. Nếu không xác định được request, theo dõi chuông trong một khoảng cố định như `assertStaysWithoutBadge` |
| R3 | Trung bình | Logic | Bell:483–485 | `assertStaysWithoutBadge` dùng `unreadDisplay() != 0` nên chấp nhận ô đỏ hiện số "0". Bản này đã sửa `assertNoBadge` để bắt số "0" nhưng bỏ sót hàm này | 014, 016 bước 4: chuông hiện ô đỏ "0" suốt 10 giây, ca vẫn qua bước. Expected là không có ô tròn đỏ. 024 bước 3 bắt được lỗi này, 014 và 016 thì không | Đổi điều kiện thành `!layout.isBellVisible() \|\| bell.hasBadge()` |
| R4 | Trung bình | Logic | Layout:542–545; Palette:81, 116–117 | Kết luận Skip hoặc Blocked chỉ dựa vào giao diện, có thể che lỗi thật | 009: API có 5 event chưa đọc, chuông không hiện số, ca Skip với lý do tài khoản chưa có event. 027: box Total Cameras hiện 0 trong khi API trả nhiều camera, ca Blocked ở bước 4 và không chạy tới bước 7 là bước bắt lỗi này. Tab Services hiện sai nhãn trạng thái thì Blocked ở bước 5 | 009 gọi GET unread-count: count lớn hơn 0 mà chuông không có số thì Fail, count bằng 0 mới Skip. 027 kiểm tổng camera từ API trước khi Blocked ở bước 4. Bước 5 đối chiếu dịch vụ đang chạy qua API |
| R5 | Trung bình | Logic | Layout:802, 819–829 | Bước 2, 5, 8 của 025 nhận trang báo không có quyền bằng bốn cụm tiếng Anh đoán sẵn. Câu thật chưa có, và khi đã có `SF_TCROLE_EN_NO_ACCESS` thì code chỉ dùng ở bước 9 | Pigpro mở Edge Devices, web giữ tiêu đề trang và báo bằng câu khác bốn cụm đó. Bước 5 vẫn đạt. Khi khóa trống, Blocked chỉ nêu bước 9 | Truyền câu đã cấu hình vào phần kiểm từng trang ở bước 2, 5, 8. Khi khóa trống, lý do Blocked nêu cả các bước này |
| R6 | Trung bình | Logic | Bell:277–286, 303 | 020 gửi 3 event liền nhau, `ts` cắt tới giây, rồi đòi đúng thứ tự Critical, High, Medium. I95 bước 2 chỉ yêu cầu 3 event ở 3 dòng trên cùng | Ba lần publish rơi vào cùng một giây, `ts` bằng nhau. Nếu web hoặc API không xếp tiếp theo thứ tự nhận thì ca Fail dù đúng Expected. Chưa xác minh cách xếp khi trùng `ts` | So tập 3 tiêu đề của 3 dòng đầu, rồi ghép từng dòng theo tiêu đề. Hoặc gửi cách nhau trên 1 giây. 023 bước 8 cũng nên giữ khoảng cách này vì TC đòi thứ tự |
| R7 | Thấp | Logic | Bell:186, 197–201 | 018 đọc box New Events ngay khi dòng event hiện, không chờ số tải xong (PB-047) | Box còn giá trị giữ chỗ 0 ở bước 2 thì phép so ở bước 5 luôn đúng. Box chưa tải lại sau F5 thì bước 5 Fail sai | Bước 2 chờ số từ 1 trở lên. Bước 5 chờ số từ `before` trở lên |
| R8 | Thấp | Logic | Bell:73, 254; Layout:139–147 | Ba Expected chưa kiểm đủ | 014 bước 10 kiểm Status nhưng không kiểm mức của 3 dòng. 019 bước 9 không kiểm hộp ở ngay dưới chuông. 002 bước 3 vẫn đạt khi cuộn được 0 px | Thêm `fields(...).severity` ở 014, dùng lại phép kiểm vị trí của bước 4 ở 019, đòi `scrolled` lớn hơn 0 ở 002 |
| R9 | Thấp | Luồng | typography-v2.properties:4 | Chú thích ghi màu số Active Cameras theo bảng typography, nhưng bảng chưa có và TCUXUI_036.md ghi màu này do người dùng chốt. I105 bước 7 không nêu màu | Người điền bảng sẽ tưởng `#00A63E` đã được đối chiếu với bảng | Ghi "chốt riêng, không có trong Data input", không nêu tên người |

R1 (013), R2 (023), R4 (009), R6, R7 và phần 002, 019 bước 9 của R8 có từ trước bản này. Phạm vi review là cả 30 ca theo sheet hiện tại nên vẫn ghi.

## Phần đã kiểm, không có lỗi

- Đổi mã 033 → 029, 036 → 030 đủ ở tag, tên hàm, DisplayName, properties, `TypographySpec`, PLAYBOOK, RESULT_MAPPING. Bàn giao và review cũ giữ mã cũ vì là lịch sử. Còn `requirements/CAN_RIN_CHOT.md:141` ghi "036", đầu mối quản lý file này cập nhật.
- 016 khớp I91: bước 6 giữ số 1 trước khi mở chuông, bước 9 count 0.
- 018 bước 4 theo dõi 2 giây. Thời gian này đủ cho chuyển trang phía client, web chuyển trang chậm hơn thì F5 ở bước 5 mở lại trang chi tiết, không thấy dòng event nên ca vẫn Fail.
- 025 dùng 12 mục cho Farm Manager, Pigpro và 11 mục cho Operator, so lại menu sau khi mở các trang nên bắt được mục hiện muộn.
- 027 chỉ mở hộp Restart rồi bấm Cancel. Không có lệnh điền ô hay bấm Restart. Khi assertion ở bước 5 lỗi, ca dừng với hộp còn mở và không gửi lệnh khởi động lại.
- 028 đúng tên event, mã màu và trạng thái theo G103, I103.
- Các hàm đã xóa ở `LayoutPage`, `NavBarPage`, `CameraManagementPage`, `BellPanel` không còn nơi gọi. `actionLooksDisabled` giữ nguyên điều kiện opacity nhỏ hơn 1 nên TCEDG, TCNAV không đổi hành vi. `assertNoBadge` chỉ dùng trong package uxui.
- Diff không có mật khẩu, token, URL, địa chỉ IP, tên người hoặc mã yêu cầu trong code. Không có hàm mới bị bỏ không.

## Phân loại TC lỗi

Chưa có ca chạy web nên chưa có TC lỗi để phân loại.

## Chờ người dùng chốt, không tính lỗi code

- TCUXUI_018 bước 4 và TCUXUI_019 bước 5 mâu thuẫn về việc bấm dòng trong hộp chuông. Code giữ đúng từng TC, nên một trong hai ca sẽ Fail tới khi sheet được sửa.
- G82 của TCUXUI_007 ghi severity "Warning". Code gửi Medium, chỉ gửi khi bảng chưa có event.
- TCUXUI_025 bước 9 chờ câu báo không có quyền. TCUXUI_030 chờ 19 giá trị typography.

## Chưa kiểm được

- Hành vi trên web: thời điểm web tải số chưa đọc sau F5, cách xếp event trùng `ts`, class icon ở cột Actions, nhãn "Running", vị trí hộp Restart.
- `ConfirmDialogPage.cancelStyle` và `actionOpacity` mới đọc code, chưa chạy trên HTML giả hay web.

## Đề xuất thêm vào PLAYBOOK

- Với phép kiểm "không có" sau F5, chờ dữ liệu của phần đó tải xong hoặc theo dõi đủ một khoảng thời gian. Lần đọc đầu tiên luôn đạt khi phần tử chưa kịp hiện.
- Trước khi kết luận thiếu dữ liệu (Skip, Blocked), đối chiếu với API để không che lỗi hiển thị.

## Việc tiếp theo cho topic code

Sửa R1 → R6 theo thứ tự, R7–R9 làm cùng lượt. Chạy lại compile, dry-run TCUXUI, secretScan rồi gửi commit mới. Chưa chạy 013–024 trên web trước khi có R1–R4.

## Lượt 2

Commit: fa228cf (tài liệu 6108caf, có hàm token chung 3df209b) · Kết luận: Đạt, phạm vi offline

Đọc lại A76:I105 trên sheet live theo mốc 16:30, so từng ô F–I với bản đã đọc ở lượt 1, rồi đối chiếu code trước khi mở bàn giao. Có 16 TC đổi: 007, 013–025, 027, 028. Tên hàm, tag và loại ca của 30 mã vẫn khớp cột A, C.

### Kết quả chạy lượt 2

| Kiểm | Kết quả | Ghi chú |
|---|---|---|
| :tests:testClasses | Đạt | Phần compile lấy từ build cache |
| Dry-run tag TCUXUI | 30 bài, 30 mã duy nhất | JUnit dryRun, không thực thi hàm test |
| Dry-run toàn dự án | 492 bài, 469 bài có TC_ID, trùng 0 | Khớp bàn giao |
| TableFileTest, ZoneGeometryTest, MonitoringOfflineTest, PigHistorySpecTest | 17/17 đạt | Không bài nào chạy qua code TCUXUI |
| git diff --check 1486aaa 6108caf | Đạt | |
| :tests:secretScan | Đạt, 4 khóa | Đặt ENV_FILE trỏ tới cấu hình của project chính, chỉ Gradle đọc |

Chưa chạy ca nào trên web, chưa gửi request tới QA.

### Lỗi lượt 1

| Mã | Kết quả | Kiểm |
|---|---|---|
| R1 | Đã sửa | 013, 024 đọc số trước khi publish rồi chờ đúng số đó cộng 1. 024 đọc cả hai ô trong cùng điều kiện chờ. Còn trường hợp biên ở R11 |
| R2 | Đã sửa | 019 bước 6, 024 bước 4 và `resetUnread` theo dõi 10 giây sau F5. 023 bước 4 chờ chuông bằng count của API |
| R3 | Đã sửa | `assertStaysWithoutBadge` dùng `hasBadge`, ô đỏ "0" là Fail |
| R4 | Đã sửa | 009 và 027 đối chiếu API trước khi Skip hoặc Blocked. Còn R12 ở phần trạng thái dịch vụ |
| R5 | Đã sửa | Câu trong `SF_TCROLE_EN_NO_ACCESS` được dò ở mọi trang của bước 2, 5, 8. Khóa trống thì Blocked nêu đủ các bước này |
| R6 | Đã sửa | Giãn 1,1 giây nên `ts` cắt tới giây luôn khác nhau |
| R7 | Không còn áp dụng | I93 bước 5 đã bỏ box New Events, code đã gỡ |
| R8 | Đã sửa | Đủ ba phần. Phần 002 cần thêm bước chờ, xem R10 |
| R9 | Đã sửa | Chú thích ghi màu chốt riêng |

### 16 TC đổi

- 018 khớp H93, I93. Bước 4 so mã trên địa chỉ với mã của dòng event ở bước 2, kiểm Status New và hộp đóng. Bước 5 bấm AI Events, chờ đúng path /events, F5 rồi đọc lại Status. Bước 6, 7 giữ nguyên.
- 007 gửi Medium, khớp G82.
- 013–017, 019–024, 027, 028 chỉ đổi cách lấy token ở Pre-condition. Nội dung còn lại không đổi so với lượt 1.
- 025 chỉ đổi phần chuẩn bị tài khoản. Tài khoản lấy từ cấu hình nên không cần đổi code.
- Mọi nơi lấy token trong uxui đi qua `tokenOf()`. System Admin dùng `systemAdminToken`, Farm Manager và Operator dùng `token`, đúng F92. Hiện hai đường cùng gọi POST /api/auth/login nên hành vi chưa đổi.

### Bốn điểm topic code nêu

| Điểm | Kết luận |
|---|---|
| 020 giữ thứ tự mới nhất ở trên | Giữ được. I95 bước 2 không ghi thứ tự, nhưng I94 bước 4 và 11 quy định mới nhất ở trên cho cùng hộp và API. `ts` đã khác nhau nên chỉ Fail khi web xếp sai quy tắc này |
| 013, 023, 024 Blocked khi chuông có dấu "+" | 013, 023 đúng, vì phải so số N và N + 1. 024 không cần Blocked, xem R11 |
| 019 theo dõi 10 giây, không yêu cầu tạm dừng pipeline | Event thật tới trong 10 giây này làm ca Fail, nhưng không thêm loại Fail mới. Bước 7 và 9 đòi 3 dòng trên cùng là event của ca, nên event đó cũng làm Fail ở đó. Rủi ro có sẵn trong TC và áp cho cả 018, 020. Nên chạy các ca này khi pipeline đã tạm dừng |
| 002 bước 3 đòi cuộn hơn 0 px | Đúng I77 bước 3 "chỉ vùng nội dung cuộn". Cần chờ nội dung tải xong trước khi cuộn, xem R10 |

### Lỗi còn lại

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R10 | Thấp | Logic | Layout:124, 139, 144 | 002 chỉ chờ tiêu đề Dashboard rồi cuộn một lần. Phép kiểm `scrolled > 0` mới thêm có thể Fail sai khi các khối chưa tải xong. Chưa có bằng chứng xảy ra trên web nên xếp Thấp, gặp khi chạy thật thì tính là flaky | Tiêu đề hiện trước, các khối chưa vẽ, nội dung ngắn hơn 900 px, cuộn được 0 px | Chờ các khối Dashboard hiện, như TCDASH_001 chờ `panelBoxes`, hoặc cuộn trong `waitUntil` tới khi lớn hơn 0 |
| R11 | Thấp | Logic | EventSupport:64–80; Bell:42, 417, 441–444 | Xử lý dấu "+" chưa đúng ở hai chỗ. 024 bị Blocked dù I99 bước 2 chỉ cần hai ô cùng một số từ 1 trở lên. Khi số trước publish nằm ngay ở mức rút gọn, 013, 023, 024 Fail sai vì chuông chuyển sang dạng có "+" | 024: tài khoản có hơn 99 event chưa đọc, chuông "99+", ca dừng ở bước 1. Biên: chuông đang 99, publish xong chuông "99+", ca chờ 100 rồi Fail. Số 99 là ví dụ, mức rút gọn thật chưa có trong TC | 024: khi có "+", so chuỗi của hai ô với nhau và so count của API tăng 1. 013, 023: nếu sau publish chuông có "+" thì Blocked với cùng lý do như trước publish |
| R12 | Thấp | Luồng, Logic | Palette:151–157; .env.example:229–238 | Ba khóa `SF_EDGE_RESTART_COUNT_FIELD`, `SF_EDGE_STATUS_FIELD`, `SF_EDGE_RUNNING_VALUE` không có trong `.env.example`. `EdgeSystemSpec.runtime` trả null khi một trong các trường không đọc được, code coi dịch vụ đó là không chạy | Điền sai tên trường số lần khởi động lại. Mọi dịch vụ đọc ra null, ca báo "cần ít nhất một dịch vụ đang chạy" dù API có dịch vụ đang chạy | Thêm ba khóa, để trống giá trị, vào mục Edge Devices của `.env.example`. Khi `runtime` trả null thì Blocked nêu tên khóa cần kiểm lại |

Về câu hỏi có cần thêm ba khóa: có. Khóa có từ TCEDG và TCNAV nhưng chỉ được ghi trong bàn giao, nay thêm module thứ ba dùng. Giá trị để trống không ảnh hưởng ca nào.

### Phần dùng chung

- `resetUnread` chỉ được 014–017 gọi. Mỗi ca chạy lâu thêm 10 giây, cả bốn ca đều yêu cầu tạm dừng pipeline nên không thêm nguy cơ Fail do event thật.
- `assertNoBadge`, `assertBadge`, `assertStaysWithoutBadge` của `EventUxUiSupport` chỉ dùng trong uxui. `DashboardEventsTest` có hàm `assertBadge` riêng.
- `BellPanel.otherDialogVisible` đã xóa, không còn nơi gọi. Không có hàm nào trong các page liên quan bị bỏ không sau bản sửa.
- `tokenOf`, `InstallationTest.apiLogin`, `DashboardEventsTest` chuyển sang hàm chung, request gửi đi không đổi.
- Diff không có mật khẩu, token, URL, IP, `Thread.sleep`, `println` hoặc `!!`.

### Phân loại TC lỗi lượt 2

Chưa có ca chạy web nên chưa có TC lỗi để phân loại.

### Chờ chốt

- Mâu thuẫn 018 và 019, severity "Warning" ở 007 đã xử lý trên sheet, bỏ khỏi danh sách chờ.
- 025 còn chờ câu báo không có quyền. 030 còn chờ 19 giá trị typography.

### Việc tiếp theo cho topic code

R10 nên sửa trước khi chạy 002 trên web. R11, R12 sửa cùng lượt. Ba lỗi này không chặn gộp nhánh. Khi chạy web, xác minh thêm thời điểm web tải số chưa đọc sau F5, mức rút gọn "+" và class icon ở cột Actions.

## Lượt 3

Commit: 6d54107 (tài liệu fa64091) · Kết luận: Đạt, phạm vi offline · Chỉ kiểm phần đổi từ 6108caf tới fa64091

Sheet live A76:I105 đọc lại, cả 30 ca không đổi so với lượt 2.

### Kết quả chạy lượt 3

| Kiểm | Kết quả | Ghi chú |
|---|---|---|
| :tests:testClasses | Đạt | |
| Dry-run toàn dự án | 492 bài, 469 bài có TC_ID, trùng 0 | |
| Dry-run tag TCUXUI | 30 bài, 30 mã duy nhất | |
| TableFileTest, ZoneGeometryTest, MonitoringOfflineTest, PigHistorySpecTest | 17/17 đạt | |
| TableFileTest với --rerun | 5 lượt, mỗi lượt 3/3 đạt | Log ghi task thực thi thật, không lấy từ cache |
| git diff --check 1486aaa fa64091 | Đạt | |
| :tests:secretScan | Đạt, 4 khóa | ENV_FILE trỏ tới cấu hình của project chính, chỉ Gradle đọc |

Chưa chạy ca nào trên web, chưa gửi request tới QA.

### Lỗi lượt 2

| Mã | Kết quả | Kiểm |
|---|---|---|
| R10 | Đã sửa | 002 chờ đủ các khối Dashboard rồi cuộn trong `waitUntil`. Trace TCUXUI_002 ngày 02/12 cho thấy vùng nội dung cuộn được 201 px ở 1440×900, và chính vùng này được chọn để cuộn. Hết giờ vẫn 0 px thì Fail |
| R11 | Đã sửa | Xem bảng thử bên dưới |
| R12 | Đã sửa | 027 chỉ đọc trường trạng thái. API có dịch vụ đang chạy mà bảng không có dòng Running thì Fail. Không đọc được trạng thái thì Blocked nêu `SF_EDGE_STATUS_FIELD`. Không khớp giá trị đang chạy thì Blocked liệt kê trạng thái API trả và nêu `SF_EDGE_RUNNING_VALUE` |

### Thử chuỗi số của R11

Chép lại điều kiện của `UnreadBadge` và thứ tự kiểm trong 013, 023, 024 ra script riêng rồi cho chạy từng chuỗi. Đây là kiểm logic, chưa phải chạy trên web. "Pass" ở 024 là qua bước 2, các bước sau vẫn kiểm tiếp.

| Chuông trước → sau | API trước → sau | 013 | 023 | 024 |
|---|---|---|---|---|
| 98 → 99 | 98 → 99 | Pass | Pass | Pass |
| 99 → 99+ | 99 → 100 | Blocked | Blocked | Pass |
| 99+ → 99+ | 150 → 151 | Blocked | Blocked | Pass |
| 98 đứng yên | 98 → 99 | Fail | Fail | Fail |
| 99+ → 99+, API không tăng | 150 → 150 | Fail | Fail | Fail |
| 99+ → 99+, API tăng 2 | 150 → 152 | Fail | Fail | Fail |
| 5 → 7 | 5 → 7 | Fail | Fail | Fail |
| 98 → 99, API không tăng | 98 → 98 | Fail | Pass | Pass |
| 98 → 99, ô cạnh AI Events 98 | 98 → 99 | Pass | Pass | Fail |
| 99 → 99+, ô cạnh AI Events 99 | 99 → 100 | Blocked | Blocked | Fail |
| 5 → 6, thiếu ô cạnh AI Events | 5 → 6 | Pass | Pass | Fail |
| 99+ → 99+, API chỉ có 50 | 50 → 51 | Fail | Fail | Fail |

- Dòng "98 → 99, API không tăng": 023 và 024 Pass đúng phạm vi TC, vì hai TC này không so số trên chuông với unread-count sau publish. 013 bước 5 bắt lỗi này.
- 013 và 023 Blocked sau khi các bước còn lại đã kiểm xong, nên lỗi ở bước sau vẫn là Fail.
- Giới hạn còn lại: TC chưa ghi mức rút gọn, nên chuông đổi từ 5 sang "5+" vẫn được nhận nếu API tăng đúng 1. Khi có mức chính thức thì siết `afterOneMore`. Không tính là lỗi code.

### Phần dùng chung

- `EdgeSystemSpec.runtime` giữ nguyên điều kiện chọn dòng theo `id` và ba điều kiện trả null. Các nơi gọi ở TCEDG, TCNAV không đổi. Hàm mới `status` chỉ được 027 gọi.
- `.env.example` có ba khóa `SF_EDGE_*` để trống. Chú thích chỉ có tên endpoint và mã TC, không có thông tin nhạy cảm.
- `unreadDisplay` đã bỏ, không còn nơi gọi.

### TableFileTest Fail một lượt

Đã tìm được nguyên nhân, không phải lỗi của bài test hay của code TCUXUI. Kết quả Allure trong worktree của topic code còn giữ lượt lỗi lúc 16:54:53:

- Cả 3 bài báo "Failed to create default temp directory", gốc là `NoSuchFileException`. Đường dẫn thư mục tạm lúc đó là `…\tests\uxui\TmpMarkupTest.kt\junit-…`, tức thư mục tạm của JVM đang trỏ vào đường dẫn một file Kotlin tạm.
- Bài tạm `lateScroll` chạy cùng lượt cũng lỗi "Failed to create driver" với cùng đường dẫn. ZoneGeometryTest không dùng thư mục tạm nên vẫn đạt.
- Lý do khả dĩ nhất là lệnh shell của lượt đó dùng tên biến `TMP` hoặc `TEMP` để giữ đường dẫn file. Trên Windows, JVM lấy thư mục tạm từ hai biến này. Phần này suy từ đường dẫn, không có lệnh gốc để đối chiếu.

Đọc bài test: mỗi bài có `@TempDir` riêng, không dùng dữ liệu tĩnh thay đổi được, không phụ thuộc thứ tự. Project không bật chạy song song. Không cần sửa code.

Bàn giao ghi "chạy lại 4 lượt đều đạt". Ba log còn giữ của topic code đều là `FROM-CACHE`, không thực thi bài test. Allure chỉ có một lượt chạy lại thật lúc 16:55. Năm lượt `--rerun` ở trên bù phần này.

### Lỗi còn lại

Không có.

### Đề xuất thêm vào PLAYBOOK

- Không đặt tên biến shell là `TMP`, `TEMP` hoặc `TMPDIR` khi gọi Gradle. JVM lấy thư mục tạm từ đó, mọi bài dùng `@TempDir` và Playwright sẽ lỗi hàng loạt.
- Muốn xác nhận bài test hết lỗi thất thường thì chạy với `--rerun` và xem dòng `Task :tests:test`. `FROM-CACHE` hoặc `UP-TO-DATE` không phải một lượt chạy.

### Việc tiếp theo

Có thể gộp nhánh. Khi gộp, bàn giao có thể thay ghi chú TableFileTest bằng nguyên nhân ở trên. 025 còn chờ câu báo không có quyền, 030 còn chờ 19 giá trị typography. Cần chạy web cho các ca đủ fixture.
