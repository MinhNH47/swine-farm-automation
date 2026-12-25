# TCLANG_TC25 — Đối chiếu TCLANG với sheet ngày 25/12
Ngày: 25/12/2026 · Đọc sheet lúc: 16:45, đọc lại sau lượt sửa sheet 16:49 và khi sửa theo review lượt 1 · Dòng sheet: 121–141 (TCLANG_NNN ở dòng NNN + 120)

Nhánh `fix/tclang-tc25` từ `integration/automation` `1486aaa`. Code `7f71036`, `d7089fc`, `13e9d49` (sửa theo review lượt 1) và `992e25d` (sửa theo review lượt 2). Đã gộp `fix/admin-token` (`3df209b`) ở `cf6979e`.

## Testcase

TCLANG_001–021, 21 ca. Đọc A121:I141 của tab Testcases, đối chiếu E–I với code từng ca. Hash B–I khớp mốc 16:30 ngày 25/12, trừ 4 ca được sửa trên sheet sau đó: 001 (3befc63f → 21186519, ô I121), 003 (704459a5 → cfe97ce4, ô I123), 013 (5be9327f → b1c67d98, ô I133), 016 (15996509 → 1fd4dda1 → aa563590, ô H136 rồi E136). Code đã theo bản mới của 4 ca này.

| TC_ID | Việc | Nội dung |
|---|---|---|
| 001 | Giữ | Bước 3 so số ở 4 box Active Cameras, Offline Cameras, Total Critical Events, Pig In / Out. Không đọc 2 box thời gian nên dấu phẩy ở VI không làm ca Fail. `d7089fc` chỉ sửa câu thông báo |
| 002 | Sửa | Bước 1–3 so URL với `/events/<id>` dựng từ id của event. Trước đó so nhầm id với đường dẫn nên ca luôn Fail |
| 003 | Sửa | Viết lại đủ 10 bước, hash nay là cfe97ce4. Lượt 1 bấm 20 lần từ EN tới VI, lượt 2 từ VI tới EN. Mỗi lượt kiểm sidebar 12 mục, hai bộ lọc, màu nút, không lúc nào hai nút cùng xanh đậm (không tính lúc đang chuyển màu), không gọi /api, cpf_lang, F5 và Console |
| 004 | Sửa | Bước 3 kiểm cả sidebar VI và thẻ không còn "Operator". Bước 8 kiểm sidebar EN |
| 005 | Sửa | Bước 5 kiểm tab mới vào đúng đường dẫn Camera Wall. Bước 8 kiểm sidebar EN |
| 006, 011, 015 | Giữ | Sheet chỉ thêm Pre-condition MFA, web chưa có |
| 007 | Sửa | Bước 3 và 6 kiểm sidebar, trước chỉ kiểm nút ngôn ngữ. Sidebar ở bước 6 phải đổi trong 1,5 giây cùng với trang |
| 008 | Sửa | Bước 6 kiểm sidebar EN ở từng trang |
| 009, 010, 012, 014, 018 | Giữ | E–I khớp code |
| 017 | Sửa | Bước 1 kiểm status 200 và trường `total` trước. Chỉ Blocked khi `total` dưới 1.000 |
| 013 | Sửa | Bảng có 3 dòng Critical, High, Medium và không có dòng Low. Code cũ đòi có dòng Low. Dropdown ở bước 3 và 5 chỉ có 4 lựa chọn, có "Low" hoặc "Thấp" là Fail. Vẫn gửi event Low và kiểm dòng này không hiện ở bước 2, 6, 9 |
| 016 | Sửa | Bước 1 chờ box False Positive Rate khớp API rồi mới lấy mốc. Bước 6 Fail khi thiếu trường `falsePositiveRate`. Bước 4 giữ "7 ngày" như sheet |
| 019, 020 | Sửa | Duyệt tab ở cả 12 trang, trước chỉ 5 trang ứng dụng. Chờ API trả đủ mới rà chữ và cuộn ngang, rà cả "undefined" trong ô bảng. Dải tab của Thiết bị Edge khác tên trên sheet, hoặc tiêu đề của tab Tổng quan, Tài nguyên còn ở ngôn ngữ kia thì Fail. Trang chưa tải xong, không thấy dải tab hoặc không mở được tab thì Blocked. Vẫn `partial` vì chữ còn sót và chữ tràn kiểm bằng mắt |
| 021 | Đổi mã | Từ 025. Bước 3 bỏ họ tên ra trước khi tìm "Farm Manager" |
| 021–024 cũ | Xóa | Sheet đã bỏ ca mobile. Xóa `LanguageMobileTest.kt` |

Tổng: sửa 11, đổi mã 1, giữ 9, xóa 4.

## File đã thêm hoặc sửa

- `tests/lang/LanguageSessionTest.kt`: 002, 003, 004, 005, 007, 008, 021, câu thông báo của 001.
- `tests/lang/LanguageContentTest.kt`: 013, 016, 017, 019, 020.
- `tests/lang/LanguageMarkupTest.kt`: mới, 10 bài offline trên trang tự dựng, không có TC_ID.
- `tests/lang/EdgeTabInspection.kt`: mới, duyệt 3 tab của Thiết bị Edge cho 019, 020.
- `EdgeDevicesPage`: tab Tài nguyên nhận tiêu đề "Disks" hoặc "Ổ đĩa", thêm `titleInOtherLanguage`, nhận tab trình duyệt truyền vào như `NavBarPage`. TCEDG chạy ở EN giữ kết quả cũ, TCNAV không gọi `waitForTab`.
- `CssColor`: `recordedBluePair` trả `PairWatch` thay cho true/false. `isBlue` giữ nguyên.
- `NetworkRecorder`: thêm `isApiQuietSince`. `BaseTest`: thêm `waitForApiQuiet`.
- `tests/lang/LanguageTest.kt`: bỏ tham số `touch` của `openBell`, chuyển `ALL_STATUS_EN` lên lớp chung.
- `tests/lang/LanguageMobileTest.kt`: xóa.
- `NavBarPage`: xóa `tapLanguage`, `tapLogout`, `scrollToAccountCard`, `isAccountCardInViewport`.
- `LayoutPage`: xóa `isMobileMenuVisible`, `visibleControlTextFits`, `visibleHeadingFits`, `filterAndActionLayoutFits`.
- `EventBellPage`: xóa `fitsHorizontally`. `DashboardPage`: xóa `metricLabelsClearOfValues`.
- `.env.example`: khai báo `SF_TCLANG_EVENT_TYPES_VI`, `SF_TCLANG_EVENTS_UNIT_EN`. Code đã đọc hai khóa này từ trước nhưng file mẫu chưa có.

Các hàm đã xóa không có nơi gọi nào khác trên nhánh này và trên `fix/tclog-tc25`, `fix/tcuxui-tc25`, `tcppe`, `tcsec`, `tccompat`. Chữ ký đổi trong file dùng chung, đã tìm nơi gọi trên nhánh này và trên `fix/tclog-tc25`, `fix/tcuxui-tc25`, `fix/tc25-ins-dash-cpb-veh`, `tcppe`, `tcsec`, `tccompat`:

- Bỏ tham số `touch` của `EventBellPage.open`, `toggle`, `LayoutPage.clickBell`, `LoginPage.switchLanguage` và `allowWrapping` của `NavBarPage.menuItemsClipped`. Trên các nhánh kia chỉ bản cũ của `LanguageTest`, `LanguageMobileTest` còn truyền hai tham số này, nên khi gộp phải lấy bản xóa của nhánh này.
- `NavBarPage.sawSimultaneousLanguageSelection` đổi thành `languageSelectionWatch`, chỉ TCLANG_003 dùng.

## Token và MFA

TCLANG không gọi API đăng nhập để lấy token System Admin nên không có chỗ nào cần đổi sang hàm chung. 002, 004, 009, 013–018, 021 lấy `cpf_token` của phiên trình duyệt đang kiểm và giữ nguyên.

Khi web có MFA, các chỗ đăng nhập System Admin qua form cần thêm bước nhập mã: 004 bước 6, 006 bước 7, 008 bước 3, 011 bước 5, 015 bước 3. Mốc thời gian của 006 lúc đó tính từ lúc xác nhận mã. Các ca còn lại đăng nhập qua `AppTest.loginAs`.

## Lệnh chạy

gradlew.bat :tests:test --tests "*tests.lang.*"

## Kết quả topic code chạy

Chưa chạy ca nào trên web, chưa gửi request tới máy chủ. Các kiểm dưới đây chạy trên code của `992e25d`, trừ dòng HTML giả trước `7f71036`.

| Kiểm | Kết quả |
|---|---|
| :tests:compileTestKotlin | Đạt |
| Test offline LanguageMarkupTest, TableFileTest, ZoneGeometryTest, MonitoringOfflineTest, PigHistorySpecTest, PigMarkupTest, SecretCaseMatchingTest | 33 bài đạt, trong đó LanguageMarkupTest 10 bài |
| HTML giả, Chromium offline, trước commit `7f71036`, file tạm đã xóa | 3 bài đạt: 20 lần bấm cho hai lượt và phát hiện được lúc hai nút cùng xanh, bộ lọc đang chọn, duyệt tab |
| :tests:test --test-dry-run --tests "*tests.lang.*" | 21 mã, thiếu 0, dư 0, trùng 0. Tên hàm, tag mã, tiền tố DisplayName, tag loại ca khớp cột A, C |
| :tests:test --test-dry-run | 504 bài, 471 ca có TC_ID, trùng 0. Thêm 4 bài offline so với lượt trước |
| git diff --check | Đạt |
| :tests:secretScan | Đạt, 4 khóa. Biến ENV_FILE trỏ tới file cấu hình của project chính, chỉ Gradle đọc |

## Fixture và cấu hình còn thiếu

| TC_ID | Cần | Khi thiếu |
|---|---|---|
| 002, 013–016 | `SF_MQTT_HOST`, `SF_FARM_ID`, `SF_CAMERA_ID` | Blocked ở bước publish |
| 004 | Tài khoản Operator có họ tên | Blocked bước 3 |
| 014 | `SF_TCLANG_EVENT_TYPES_VI`, 6 tên loại sự kiện VI | Blocked bước 3 |
| 017 | `SF_TCLANG_EVENTS_UNIT_EN` và ít nhất 1.000 event | Blocked bước 1 |
| 018 | Camera "Cổng Gate 01 test" ở khu vực Văn phòng | Blocked bước 1 |
| 021 | Tài khoản Farm Manager và Pigpro có họ tên | Dừng khi đăng nhập hoặc Blocked bước 4 |

## Phần chưa kiểm

TCLANG_001 bước 3: chưa so 4 box còn lại của Dashboard là ô phiên đếm heo bị lệch, ô vi phạm an toàn sinh học và 2 box thời gian, vì chưa có nhãn EN. Code của TCDASH_003 cũng mới so 4 box đầu, chưa có hàm đọc box thời gian để dùng lại. Khi có nhãn thì thêm phần kiểm 2 box thời gian đổi "." thành ",", hoặc giữ dấu gạch khi chưa có số liệu.

TCLANG_019, 020 cần kiểm tay thêm:

- Tab con bên trong FaceID và Kiểm soát xe chưa được duyệt.
- Tên 2 tab của Quản lý người dùng. Code mở và rà nội dung hai tab nhưng chưa so tên tab với sheet.
- Mã khóa dịch nằm trong ô bảng. Code chỉ dò "undefined" ở ô bảng vì dữ liệu người dùng nhập có thể giống mã khóa.

TCLANG_002: chưa xem trên web tiêu đề "Event <mã>" ở chế độ VI. TCLANG_003 bước 4, 9: nếu trang gọi lại /api khi có event mới thì request đó bị tính là do bấm nút, nên chạy lúc ít event. TCLANG_013, 014 để lại event New trên camera fixture, xếp lịch riêng với TCWALL.

## Câu hỏi cần chốt

| # | TC_ID | Câu hỏi | Đề xuất |
|---|---|---|---|
| 1 | TCLANG_001, 014, 017 | Còn thiếu nhãn EN của 4 box mới ở Dashboard, 6 tên loại sự kiện VI, đơn vị EN ở dòng đếm của AI Events | Dev cấp chữ |

## Muốn reviewer soi kỹ

- 003: Network và Console được xóa ngay trước mỗi lượt bấm, sau khi Console của lượt trước đã được ghi lại.
- 003 bước 3, 8: nút tính là đang chọn khi nền xanh và alpha từ 200 trên 255. Cách này dựa vào nút không chọn có nền trong suốt như web hiện tại. Nếu web đổi sang nền xám đục thì phải xem lại ngưỡng.
- 019, 020: trang coi là tải xong khi không còn request /api chờ response và đã yên 1 giây, tối đa 10 giây. Trang gọi /api liên tục dưới 1 giây một lần sẽ thành Blocked.
- 013 bước 2: theo dõi thêm 3 giây sau khi thấy đủ 3 dòng rồi mới kết luận dòng Low không hiện.
- 019, 020: chữ "Ổ đĩa" lấy từ Review UI v2, EDG-RESOURCE-01 và 05. Nếu web thêm tab "Lịch sử thao tác" (EDG-OVERVIEW-02) thì hai ca Fail cho tới khi sheet ghi thêm tab này, vì TCEDG_001 đang yêu cầu đúng 3 tab.
- 019, 020: trang chính không có tab thì không báo lỗi, trang ứng dụng không có tab thì báo.

## Đã xử lý review (điền ở các vòng sau)

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1 | Sửa | `13e9d49`. Ghép `EventsPage.PATH` với id, bước 1–3 so với `currentPath()` |
| R2 | Sửa | `13e9d49`. Chỉ tính cùng xanh khi cả hai nền xanh có alpha từ 200. Sheet đã chốt ở I123 bước 3, 8 |
| R3 | Sửa | `13e9d49`. Nút dựng lại thì theo nút mới. Mất nút, trang tải lại, quá 120 giây hoặc chưa thấy đủ EN và VI được chọn thì Fail |
| R4 | Sửa | `13e9d49`. Chờ /api yên 1 giây ở từng trang, từng tab và lượt duyệt thứ hai. Quá 10 giây thì ghi là chưa rà |
| R5 | Sửa | `13e9d49`. Thiết bị Edge cần 3 tab, Quản lý người dùng cần 2 tab theo sheet. Thiếu thì Blocked bước 2 kèm tên trang, riêng tên tab Edge xem R12. Tab con FaceID, Kiểm soát xe chuyển sang kiểm tay |
| R6 | Sửa | `13e9d49`. Status khác 200 hoặc thiếu `falsePositiveRate`, `total` thì Fail |
| R7 | Sửa | `13e9d49`. Dò "undefined" trong ô bảng, mã khóa dịch trong ô bảng để kiểm tay |
| R8 | Sửa | `13e9d49`. Xóa `touch`, `allowWrapping` sau khi tìm nơi gọi ở 6 nhánh |
| R9 | Sửa | `13e9d49`. Trang, 12 mục sidebar và nhãn nhóm chờ chung 1,5 giây |
| R10 | Sửa | `13e9d49`. Chờ box khớp API rồi mới lấy mốc, hỏi API tối đa 1 lần mỗi giây |
| R11 | Sửa | `992e25d`. Tab Tài nguyên mở được khi thẻ ghi "Disks" hoặc "Ổ đĩa". Web ở VI còn "Disks", hoặc EN còn "Ổ đĩa", thì vẫn Fail. Áp dụng như vậy cho tiêu đề khối dịch vụ không chạy ở Tổng quan. Tab Dịch vụ nhận biết bằng dòng trong bảng, không phụ thuộc ngôn ngữ |
| R12 | Sửa | `992e25d`. Dải tab Edge đã hiện mà tên khác sheet thì Fail kèm tên đang hiện, tab sai ngôn ngữ vẫn được mở để rà. Chỉ Blocked khi không thấy dải tab hoặc không mở được |
