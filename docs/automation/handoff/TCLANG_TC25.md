# TCLANG_TC25 — Đối chiếu TCLANG với sheet ngày 25/12
Ngày: 25/12/2026 · Đọc sheet lúc: 16:45 · Dòng sheet: 121–141 (TCLANG_NNN ở dòng NNN + 120)

Nhánh `fix/tclang-tc25` từ `integration/automation` `1486aaa`. Code `7f71036`. Đã gộp `fix/admin-token` (`3df209b`) ở `cf6979e`.

## Testcase

TCLANG_001–021, 21 ca. Đọc A121:I141 của tab Testcases, đối chiếu E–I với code từng ca. Hash B–I của cả 21 ca khớp mốc 16:30 ngày 25/12.

| TC_ID | Việc | Nội dung |
|---|---|---|
| 001 | Giữ | E–I khớp luồng. Bước 3 mới so số ở 4 box đã có nhãn, xem câu hỏi 3 |
| 002 | Giữ | E–I khớp code |
| 003 | Sửa | Viết lại đủ 10 bước theo hash 704459a5, trước là 40debd57. Lượt 1 bấm 20 lần từ EN tới VI, lượt 2 từ VI tới EN. Mỗi lượt kiểm sidebar 12 mục, hai bộ lọc, màu nút, không lúc nào hai nút cùng xanh, không gọi /api, cpf_lang, F5 và Console |
| 004 | Sửa | Bước 3 kiểm cả sidebar VI và thẻ không còn "Operator". Bước 8 kiểm sidebar EN |
| 005 | Sửa | Bước 5 kiểm tab mới vào đúng đường dẫn Camera Wall. Bước 8 kiểm sidebar EN |
| 006, 011, 015 | Giữ | Sheet chỉ thêm Pre-condition MFA, web chưa có |
| 007 | Sửa | Bước 3 và 6 kiểm sidebar, trước chỉ kiểm nút ngôn ngữ |
| 008 | Sửa | Bước 6 kiểm sidebar EN ở từng trang |
| 009, 010, 012, 014, 017, 018 | Giữ | E–I khớp code |
| 013 | Sửa | Bảng có 3 dòng Critical, High, Medium và không có dòng Low. Code cũ đòi có dòng Low. Xem câu hỏi 1 |
| 016 | Giữ | Chỉ bỏ mã yêu cầu trong chú thích. Xem câu hỏi 2 |
| 019, 020 | Sửa | Duyệt tab ở cả 12 trang, trước chỉ 5 trang ứng dụng. Vẫn `partial` vì chữ còn sót và chữ tràn kiểm bằng mắt |
| 021 | Đổi mã | Từ 025. Bước 3 bỏ họ tên ra trước khi tìm "Farm Manager" |
| 021–024 cũ | Xóa | Sheet đã bỏ ca mobile. Xóa `LanguageMobileTest.kt` |

Tổng: sửa 8, đổi mã 1, giữ 12, xóa 4.

## File đã thêm hoặc sửa

- `tests/lang/LanguageSessionTest.kt`: 003, 004, 005, 007, 008, 021.
- `tests/lang/LanguageContentTest.kt`: 013, 019, 020, chú thích của 016.
- `tests/lang/LanguageTest.kt`: bỏ tham số `touch` của `openBell`, chuyển `ALL_STATUS_EN` lên lớp chung.
- `tests/lang/LanguageMobileTest.kt`: xóa.
- `NavBarPage`: xóa `tapLanguage`, `tapLogout`, `scrollToAccountCard`, `isAccountCardInViewport`.
- `LayoutPage`: xóa `isMobileMenuVisible`, `visibleControlTextFits`, `visibleHeadingFits`, `filterAndActionLayoutFits`.
- `EventBellPage`: xóa `fitsHorizontally`. `DashboardPage`: xóa `metricLabelsClearOfValues`.
- `.env.example`: khai báo `SF_TCLANG_EVENT_TYPES_VI`, `SF_TCLANG_EVENTS_UNIT_EN`. Code đã đọc hai khóa này từ trước nhưng file mẫu chưa có.

Các hàm đã xóa không có nơi gọi nào khác trên nhánh này và trên `fix/tclog-tc25`, `fix/tcuxui-tc25`, `tcppe`, `tcsec`, `tccompat`. Không đổi chữ ký hàm nào trong file dùng chung.

## Token và MFA

TCLANG không gọi API đăng nhập để lấy token System Admin nên không có chỗ nào cần đổi sang hàm chung. 002, 004, 009, 013–018, 021 lấy `cpf_token` của phiên trình duyệt đang kiểm và giữ nguyên.

Khi web có MFA, các chỗ đăng nhập System Admin qua form cần thêm bước nhập mã: 004 bước 6, 006 bước 7, 008 bước 3, 011 bước 5, 015 bước 3. Mốc thời gian của 006 lúc đó tính từ lúc xác nhận mã. Các ca còn lại đăng nhập qua `AppTest.loginAs`.

## Lệnh chạy

gradlew.bat :tests:test --tests "*tests.lang.*"

## Kết quả topic code chạy

Chưa chạy ca nào trên web, chưa gửi request tới máy chủ. Các kiểm dưới đây chạy trên `cf6979e`, trừ dòng HTML giả.

| Kiểm | Kết quả |
|---|---|
| :tests:compileTestKotlin | Đạt |
| Test offline TableFileTest, ZoneGeometryTest, MonitoringOfflineTest, PigHistorySpecTest, PigMarkupTest | 20 bài đạt |
| HTML giả, Chromium offline, trước khi commit, file tạm đã xóa | 3 bài đạt: 20 lần bấm cho hai lượt và phát hiện được lúc hai nút cùng xanh, bộ lọc đang chọn, duyệt tab |
| :tests:test --test-dry-run --tests "*tests.lang.*" | 21 mã, thiếu 0, dư 0, trùng 0. Tên hàm, tag mã, tiền tố DisplayName, tag loại ca khớp cột A, C |
| :tests:test --test-dry-run | 494 bài, 471 ca có TC_ID, trùng 0. Trước đó 498 và 475 |
| git diff --check | Đạt |
| :tests:secretScan | Đạt với 0 khóa mật khẩu. Worktree không có `.env` nên lượt này mới kiểm quy tắc code và file git, chưa dò giá trị mật khẩu |

Cần chạy lại secretScan ở nơi có cấu hình trước khi gộp hoặc push.

## Fixture và cấu hình còn thiếu

| TC_ID | Cần | Khi thiếu |
|---|---|---|
| 002, 013–016 | `SF_MQTT_HOST`, `SF_FARM_ID`, `SF_CAMERA_ID` | Blocked ở bước publish |
| 004 | Tài khoản Operator có họ tên | Blocked bước 3 |
| 014 | `SF_TCLANG_EVENT_TYPES_VI`, 6 tên loại sự kiện VI | Blocked bước 3 |
| 017 | `SF_TCLANG_EVENTS_UNIT_EN` và ít nhất 1.000 event | Blocked bước 1 |
| 018 | Camera "Cổng Gate 01 test" ở khu vực Văn phòng | Blocked bước 1 |
| 021 | Tài khoản Farm Manager và Pigpro có họ tên | Dừng khi đăng nhập hoặc Blocked bước 4 |

## Câu hỏi cần chốt

| # | TC_ID | Câu hỏi | Đề xuất |
|---|---|---|---|
| 1 | TCLANG_013 bước 3, 5 | Dropdown mức độ có "Low", "Thấp" không? TCEVT_005 bước 3 ghi không có "Low", phần hỏi đáp đã chốt cũng ghi không có | Bỏ "Low", "Thấp" khỏi Expected bước 3 và 5. Code đang giữ theo TC nên hai ca không thể cùng Pass |
| 2 | TCLANG_016 bước 4 | Bộ lọc thời gian không có "Theo ngày", TCDASH ghi 7 ngày, 30 ngày, 6 tháng | Sửa thành "7 ngày". Code đang chọn 7 ngày |
| 3 | TCLANG_001 bước 3, TCLANG_016 | 001 ghi số trong các box không đổi, 016 ghi dấu thập phân "." không đổi. TCDASH_003 ghi hai box thời gian đổi "0.82 s" thành "0,82 s" ở VI | Trừ hai box thời gian ở 001 và giới hạn 016 ở tỉ lệ phần trăm, hoặc chọn một cách viết cho cả web |
| 4 | TCLANG_001, 014, 017 | Còn thiếu nhãn EN của 4 box mới ở Dashboard, 6 tên loại sự kiện VI, đơn vị EN ở dòng đếm của AI Events | Dev cấp chữ |

## Muốn reviewer soi kỹ

- 003: Network và Console được xóa ngay trước mỗi lượt bấm, sau khi Console của lượt trước đã được ghi lại.
- 013 bước 2: theo dõi thêm 3 giây sau khi thấy đủ 3 dòng rồi mới kết luận dòng Low không hiện.
- 019, 020: trang chính không có tab thì không báo lỗi, trang ứng dụng không có tab thì báo.

## Đã xử lý review (điền ở các vòng sau)

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
