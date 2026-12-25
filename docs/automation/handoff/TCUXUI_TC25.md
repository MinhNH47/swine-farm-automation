# TCUXUI_TC25 — Đối chiếu TCUXUI với sheet ngày 25/12
Ngày: 25/12/2026 · Đọc sheet lúc: 14:31, đọc lại dòng 91 sau khi ô I91 được sửa · Dòng sheet: 76–105 (TCUXUI_NNN ở dòng NNN + 75)

Nhánh `fix/tcuxui-tc25` từ `integration/automation` `1486aaa`. Code `82a3070`.

## Testcase

TCUXUI_001–030, 30 ca. Đọc A76:I105 của tab Testcases, đối chiếu E–I với code của từng ca. Đổi mã theo `ma_tc_cu_moi_251226.csv`, không có chỗ nào khác danh sách được giao: 033 → 029, 036 → 030, sáu mã 029, 030, 031, 032, 034, 035 cũ đã bỏ.

| TC_ID | Việc | Nội dung |
|---|---|---|
| 001–011 | Giữ | E–I khớp code. Riêng 007 xem câu hỏi 2 |
| 012 | Giữ | Sheet chỉ thêm Pre-condition MFA, web chưa có nên không đổi code |
| 013 | Giữ | E–I khớp code |
| 014 | Sửa | Bước 10: bảng có 3 event Critical, High, Medium và không có event Low. Code cũ đòi event Low có trong bảng |
| 015 | Giữ | E–I khớp code |
| 016 | Sửa | Bước 7 kiểm thêm ô số đỏ trên chuông mất sau khi mở. Bước 9 đổi count 1 → 0 theo ô I91 đã sửa ngày 25/12 (hash B–I bf7a7a5e, trước là e91544ac). Bước 6 giữ kiểm số 1 trước khi mở, là bằng chứng event A được tính và event B không được tính |
| 017 | Giữ | E–I khớp code |
| 018 | Sửa | Bước 4 theo dõi 2 giây rồi mới kết luận web không chuyển trang, kiểm thêm không mở hộp khác. Xem câu hỏi 1 |
| 019 | Sửa | Bước 5 bấm dòng mở chi tiết của đúng event, mức Critical, Status New, hộp đóng. Bước 6 quay lại AI Events rồi F5 |
| 020–023 | Giữ | E–I khớp code |
| 024 | Sửa | Bước 2 so số và màu ở ô cạnh AI Events với chuông. Bước 3–6 kiểm cả ô này mất hẳn. Code cũ chỉ kiểm chuông |
| 025 | Sửa | Farm Manager, Pigpro 12 mục, Operator 11 mục. Mở đủ các trang trong menu. Bước 9 Operator gõ /users không thấy dữ liệu tài khoản |
| 026 | Giữ | E–I khớp code |
| 027 | Sửa | Bỏ hộp xóa camera. Bước 4 kiểm cột Actions chỉ có xem và cấu hình. Bước 5–6 dùng hộp Restart ở Edge Devices, tab Services |
| 028 | Sửa | Tên event Medium là "TCUXUI mau W" theo Data input |
| 029 | Đổi mã | Từ 033. Phần thêm chỉ là Pre-condition MFA |
| 030 | Đổi mã | Từ 036. Nội dung không đổi |
| 029, 030, 031, 032, 034, 035 cũ | Xóa | Sheet đã bỏ ca mobile. Xóa `MobileUxUiTest.kt` |

Tổng: sửa 8, đổi mã 2, giữ 20, xóa 6.

`EventUxUiSupport.assertNoBadge` giờ yêu cầu không còn ô số nào trên chuông. Bản cũ chấp nhận ô hiện số 0. Thay đổi này áp cho mọi ca chuông có dùng hàm, kể cả ca xếp Giữ.

## File đã thêm hoặc sửa

- `tests/uxui/LayoutUxUiTest.kt`: 025, 029.
- `tests/uxui/BellUxUiTest.kt`, `EventUxUiSupport.kt`: 014, 016, 018, 019, 024.
- `tests/uxui/PaletteUxUiTest.kt`: 027, 028.
- `tests/uxui/TypographyUxUiTest.kt`, `TypographySpec.kt`, `typography-v2.properties`: 030, bỏ tên người và mã yêu cầu trong chú thích, thông báo.
- `tests/uxui/MobileUxUiTest.kt`: xóa.
- `BellPanel`: thêm `otherDialogVisible`, xóa `footerVisible`.
- `NavBarPage`: thêm `menuItemHasFill`, xóa `missingMobileSidebarControls`, `openMobileMenu`, `selectMobileMenu`, `scrollToMobileAccount`.
- `LayoutPage`: xóa `metricsFit`, `addUserDisabled`, `tryAddUser`.
- `CameraManagementPage`: thêm `actionIcons`, xóa `firstCamera`, `cancelStyle`.
- `ConfirmDialogPage`: thêm `cancelStyle`, `actionOpacity`. `actionLooksDisabled` dùng lại `actionOpacity`.
- `.env.example`: chú thích `SF_TCROLE_EN_NO_ACCESS` nêu thêm TCUXUI_025.

Giữ lại vì module khác còn gọi: `DeviceProfile`, `DriverManager`, `BaseTest` (không sửa), `setViewport`, `hasHorizontalScroll`, `openNewTab`, `switchToTab`, `NavBarPage.mobileMenuVisible`, `mobileSidebarVisible`, `mobileSidebarOverlaysContent`, `LayoutPage.openMobileMenu`, `mobileMenuVisible`, `addUserVisible`, `LoginPage.credentialsFitViewport`, `CameraManagementPage.deleteStyle`, `actionPositions`.

## Ca tự đăng nhập, không qua AppTest.loginAs

010 bước 1, 012 bước 8, 025 bước 1, 4, 7 và 029 bước 6 gọi `loginPage.loginAndWait`. `SurveyTest` (manual) cũng vậy. Khi web có MFA, 012 và 029 cần thêm bước nhập mã vì đăng nhập lại bằng System Admin.

## Lệnh chạy

gradlew.bat :tests:test --tests "*tests.uxui.*"

## Kết quả topic code chạy

Chưa chạy ca nào trên web, chưa gửi request tới máy chủ.

| Kiểm | Kết quả |
|---|---|
| :tests:compileTestKotlin | Đạt |
| Test offline TableFileTest, ZoneGeometryTest | 3 + 3 đạt |
| HTML giả, Chromium offline, file tạm đã xóa | 3 bài đạt: `menuItemHasFill`, `menuItemBadgeText`, `hasBadge`, `otherDialogVisible`, `actionIcons`. Chưa kiểm `cancelStyle`, `actionOpacity` của ConfirmDialogPage |
| :tests:test --test-dry-run --tests "*tests.uxui.*" | 30 mã, thiếu 0, dư 0, trùng 0. Tên hàm, tag mã, tiền tố DisplayName, tag loại ca khớp cột A, C |
| :tests:test --test-dry-run | 492 bài, 469 ca có TC_ID, trùng 0. Trước đó 498 và 475 |
| git diff --check | Đạt |
| :tests:secretScan | Đạt, 4 khóa. Biến ENV_FILE trỏ tới file cấu hình của project chính, chỉ công cụ quét nạp file này |

## Fixture và cấu hình còn thiếu

| TC_ID | Cần | Khi thiếu |
|---|---|---|
| 013–017, 023, 024 | `SF_AI_PIPELINE_PAUSED=true` sau khi dev tạm dừng pipeline, `SF_MQTT_HOST`, `SF_CAMERA_ID` | Skip trước bước 1 |
| 025 | `SF_TCROLE_EN_NO_ACCESS` | Chạy đủ 10 bước rồi Blocked ở bước 9, riêng phần câu báo |
| 027 | Ít nhất 1 camera, 1 dịch vụ đang chạy. `SF_CAM_NEXT_PAGE_EN` khi danh sách camera có hơn 1 trang | Blocked ở bước 4 hoặc 5 |
| 030 | 19 giá trị của bảng typography v2 trong `typography-v2.properties` | Skip trước khi đăng nhập |

## Câu hỏi cần chốt

| # | TC_ID | Câu hỏi | Đề xuất |
|---|---|---|---|
| 1 | TCUXUI_018 bước 4, TCUXUI_019 bước 5 | 018 ghi bấm dòng trong hộp chuông thì web không chuyển trang. 019 ghi bấm dòng thì mở trang chi tiết. Hai ca không thể cùng Pass | Sửa 018 theo 019: bước 4 mở /events/<id> và Status vẫn New, bước 5 quay lại AI Events rồi F5. Code 018 đang giữ theo TC |
| 2 | TCUXUI_007 | Payload ở Data input ghi severity "Warning", các ca khác chỉ dùng Critical, High, Medium, Low | Sửa ô G82 thành "Medium". Code đang gửi Medium, chỉ gửi khi bảng chưa có event |
| 3 | TCUXUI_025 bước 9 | Operator gõ /users thì web báo không có quyền bằng câu nào, ở chế độ EN? | Dev cấp câu chữ, dùng chung khóa `SF_TCROLE_EN_NO_ACCESS` với TCROLE_014, 015 |
| 4 | TCUXUI_030 | Bảng typography v2 còn thiếu 19 giá trị font, cỡ chữ, độ đậm | Người thiết kế cấp bảng, chưa có thì ca tiếp tục Skip |

## Muốn reviewer soi kỹ

- 018 bước 4: mốc theo dõi 2 giây trước khi kết luận web không chuyển trang.
- 014 bước 10: event Low được tìm trong trang đầu của bảng sau khi đã thấy 3 event còn lại.
- 027 bước 4: nhận nút xem và cấu hình theo class icon `lucide-eye`, `lucide-settings*`.
- 027 bước 5: opacity 0.4 của nút Restart lấy từ Data input, Expected chỉ ghi không bấm được.

## Đã xử lý review (điền ở các vòng sau)

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
