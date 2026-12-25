# TCUXUI_TC25 — Đối chiếu TCUXUI với sheet ngày 25/12
Ngày: 25/12/2026 · Mốc TC: 16:30, đọc lại cả A76:I105 lúc 16:40 · Dòng sheet: 76–105 (TCUXUI_NNN ở dòng NNN + 75)

Nhánh `fix/tcuxui-tc25` từ `integration/automation` `1486aaa`. Code `82a3070`, sửa sau review và theo mốc 16:30 ở `fa228cf`, sửa R10–R12 của review lượt 2 (Đạt) ở `6d54107`. Nhánh đã có hàm đăng nhập API chung của System Admin (`3df209b`).

## Testcase

TCUXUI_001–030, 30 ca. Đọc A76:I105 của tab Testcases, đối chiếu E–I với code của từng ca. Đổi mã theo `ma_tc_cu_moi_251226.csv`, không có chỗ nào khác danh sách được giao: 033 → 029, 036 → 030, sáu mã 029, 030, 031, 032, 034, 035 cũ đã bỏ.

| TC_ID | Việc | Nội dung |
|---|---|---|
| 001–011 | Giữ | E–I khớp code. 002 và 009 siết thêm phần kiểm sau review, xem R4, R8 |
| 012 | Giữ | Sheet chỉ thêm Pre-condition MFA, web chưa có nên không đổi code |
| 013 | Sửa | Đọc số trước khi publish, chờ chuông bằng số đó + 1 (R1) |
| 014 | Sửa | Bước 10: bảng có 3 event Critical, High, Medium và không có event Low. Code cũ đòi event Low có trong bảng. Kiểm thêm mức của 3 dòng (R8) |
| 015 | Giữ | E–I khớp code |
| 016 | Sửa | Bước 7 kiểm thêm ô số đỏ trên chuông mất sau khi mở. Bước 9 đổi count 1 → 0 theo ô I91 đã sửa ngày 25/12. Bước 6 giữ kiểm số 1 trước khi mở, là bằng chứng event A được tính và event B không được tính |
| 017 | Giữ | E–I khớp code |
| 018 | Sửa | Bước 4 bấm dòng thì mở /events/<id> của đúng event, Status New, hộp đóng. Bước 5 bấm AI Events rồi F5, Status vẫn New. Bỏ phần theo dõi web không chuyển trang và phần kiểm box New Events |
| 019 | Sửa | Bước 5 bấm dòng mở chi tiết của đúng event, mức Critical, Status New, hộp đóng. Bước 6 quay lại AI Events rồi F5 |
| 020, 023 | Sửa | Hai lần publish cách nhau hơn 1 giây để không trùng ts. 023 bước 4 chờ web tải xong số chưa đọc (R2, R6) |
| 021, 022 | Giữ | E–I khớp code |
| 024 | Sửa | Bước 2 so số và màu ở ô cạnh AI Events với chuông. Bước 3–6 kiểm cả ô này mất hẳn. Code cũ chỉ kiểm chuông. Bước 2 chờ cả hai ô cùng lên số trước publish + 1 (R1) |
| 025 | Sửa | Farm Manager, Pigpro 12 mục, Operator 11 mục. Mở đủ các trang trong menu. Bước 9 Operator gõ /users không thấy dữ liệu tài khoản |
| 026 | Giữ | E–I khớp code |
| 027 | Sửa | Bỏ hộp xóa camera. Bước 4 kiểm cột Actions chỉ có xem và cấu hình. Bước 5–6 dùng hộp Restart ở Edge Devices, tab Services |
| 028 | Sửa | Tên event Medium là "TCUXUI mau W" theo Data input |
| 029 | Đổi mã | Từ 033. Phần thêm chỉ là Pre-condition MFA |
| 030 | Đổi mã | Từ 036. Nội dung không đổi |
| 029, 030, 031, 032, 034, 035 cũ | Xóa | Sheet đã bỏ ca mobile. Xóa `MobileUxUiTest.kt` |

Tổng so với bản 36 ca: sửa 11, đổi mã 2, giữ 17 (002 và 009 trong nhóm giữ có siết phần kiểm), xóa 6.

### 16 TC đổi ở mốc 16:30

| TC_ID | Hash | Đổi trên sheet | Code |
|---|---|---|---|
| 007 | 2fcf2819 | Severity trong payload "Warning" → "Medium", cách lấy token | Không cần sửa. Code đã gửi Medium và lấy token qua `tokenOf()` |
| 013 | 9553b6a8 | Cách lấy token | Token không cần sửa. Có sửa theo R1 |
| 014 | 48ea9f69 | Cách lấy token | Token không cần sửa. Có sửa theo R3, R8 |
| 015 | 9b86e486 | Cách lấy token | Không cần sửa trong ca. `resetUnread` dùng chung có theo dõi thêm 10 giây sau F5 |
| 016 | 4fc0683c | Bước 9 count 0, cách lấy token | Bước 9 không cần sửa, code đã so count 0. Có sửa theo R3 |
| 017 | 30564dc6 | Cách lấy token | Không cần sửa trong ca. Dùng chung `resetUnread` như 015 |
| 018 | 0a7b9614 | Steps 5, Expected 4–5, cách lấy token | Đã viết lại bước 2, 4, 5 |
| 019 | f372ca1e | Cách lấy token | Token không cần sửa. Có sửa theo R2, R8 |
| 020 | 18f09627 | Cách lấy token | Token không cần sửa. Có sửa theo R6 |
| 021 | 8f92dc9a | Cách lấy token | Không cần sửa |
| 022 | 2a815a42 | Cách lấy token | Không cần sửa |
| 023 | 5eaec817 | Cách lấy token | Token không cần sửa. Có sửa theo R2, R6 |
| 024 | be9f93de | Cách lấy token | Token không cần sửa. Có sửa theo R1, R2 |
| 025 | 88c4d134 | 3 tài khoản đã đổi mật khẩu khởi tạo | Phần chuẩn bị không cần sửa: ca lấy tài khoản qua `credentialsOf`, tài khoản và mật khẩu hiện tại nằm ở cấu hình. Có sửa theo R5 |
| 027 | 5085edd6 | Cách lấy token | Token không cần sửa. Có sửa theo R4 |
| 028 | b75f9b92 | Cách lấy token | Không cần sửa |

Mọi nơi lấy token System Admin trong `tests/uxui` đều gọi `tokenOf()`, hàm này đã dùng `AuthApiClient.systemAdminToken`. Không có chỗ nào gọi `/api/auth/login` riêng. 010 đọc khóa cpf_token trên trình duyệt vì đó là phần cần kiểm của phiên Farm Manager.

`EventUxUiSupport.assertNoBadge` giờ yêu cầu không còn ô số nào trên chuông. Bản cũ chấp nhận ô hiện số 0. Thay đổi này áp cho mọi ca chuông có dùng hàm, kể cả ca xếp Giữ.

## File đã thêm hoặc sửa

- `tests/uxui/LayoutUxUiTest.kt`: 002, 009, 025, 029.
- `tests/uxui/BellUxUiTest.kt`, `EventUxUiSupport.kt`: 013–016, 018–020, 023, 024.
- `tests/uxui/PaletteUxUiTest.kt`: 027, 028.
- `tests/uxui/TypographyUxUiTest.kt`, `TypographySpec.kt`, `typography-v2.properties`: 030, bỏ tên người và mã yêu cầu trong chú thích, thông báo.
- `tests/uxui/MobileUxUiTest.kt`: xóa.
- `BellPanel`: xóa `footerVisible`.
- `NavBarPage`: thêm `menuItemHasFill`, xóa `missingMobileSidebarControls`, `openMobileMenu`, `selectMobileMenu`, `scrollToMobileAccount`.
- `LayoutPage`: xóa `metricsFit`, `addUserDisabled`, `tryAddUser`.
- `CameraManagementPage`: thêm `actionIcons`, xóa `firstCamera`, `cancelStyle`.
- `ConfirmDialogPage`: thêm `cancelStyle`, `actionOpacity`. `actionLooksDisabled` dùng lại `actionOpacity`.
- `EdgeSystemSpec`: thêm `status`, `runtime` giữ nguyên hành vi.
- `.env.example`: chú thích `SF_TCROLE_EN_NO_ACCESS` nêu thêm TCUXUI_025, thêm ba khóa `SF_EDGE_*` để trống.

Giữ lại vì module khác còn gọi: `DeviceProfile`, `DriverManager`, `BaseTest` (không sửa), `setViewport`, `hasHorizontalScroll`, `openNewTab`, `switchToTab`, `NavBarPage.mobileMenuVisible`, `mobileSidebarVisible`, `mobileSidebarOverlaysContent`, `LayoutPage.openMobileMenu`, `mobileMenuVisible`, `addUserVisible`, `LoginPage.credentialsFitViewport`, `CameraManagementPage.deleteStyle`, `actionPositions`.

## Ca tự đăng nhập, không qua AppTest.loginAs

010 bước 1, 012 bước 8, 025 bước 1, 4, 7 và 029 bước 6 gọi `loginPage.loginAndWait`. `SurveyTest` (manual) cũng vậy. Khi web có MFA, 012 và 029 cần thêm bước nhập mã vì đăng nhập lại bằng System Admin.

## Lệnh chạy

gradlew.bat :tests:test --tests "*tests.uxui.*"

## Kết quả topic code chạy (`6d54107`)

Chưa chạy ca nào trên web, chưa gửi request tới máy chủ.

| Kiểm | Kết quả |
|---|---|
| :tests:compileTestKotlin | Đạt |
| Test offline TableFileTest, ZoneGeometryTest | 3 + 3 đạt. Có một lượt 3 bài TableFileTest Fail, chạy lại 4 lượt đều đạt trên cùng code. Chưa giữ được log của lượt lỗi, các bài này ghi vào thư mục tạm của Windows |
| Bài tạm cho R10–R12, đã xóa | Đạt: cuộn trang dài ra sau 1,5 giây và trang không cuộn được, các dạng số có dấu "+", đọc trạng thái dịch vụ khi sai tên trường |
| HTML giả, Chromium offline, file tạm đã xóa (chạy ở `82a3070`, không chạy lại) | 3 bài đạt: `menuItemHasFill`, `menuItemBadgeText`, `hasBadge`, `actionIcons`. Chưa kiểm `cancelStyle`, `actionOpacity` của ConfirmDialogPage |
| :tests:test --test-dry-run --tests "*tests.uxui.*" | 30 mã, thiếu 0, dư 0, trùng 0. Tên hàm, tag mã, tiền tố DisplayName, tag loại ca khớp cột A, C |
| :tests:test --test-dry-run | 492 bài, 469 ca có TC_ID, trùng 0 |
| git diff --check | Đạt |
| :tests:secretScan | Đạt, 4 khóa. Biến ENV_FILE trỏ tới file cấu hình của project chính, chỉ công cụ quét nạp file này |

## Fixture và cấu hình còn thiếu

| TC_ID | Cần | Khi thiếu |
|---|---|---|
| 013–017, 023, 024 | `SF_AI_PIPELINE_PAUSED=true` sau khi dev tạm dừng pipeline, `SF_MQTT_HOST`, `SF_CAMERA_ID` | Skip trước bước 1 |
| 013, 023 | Số chưa đọc đủ nhỏ để chuông không rút gọn bằng dấu "+" | Chạy hết phần kiểm được rồi Blocked ở bước 5 (013) hoặc bước 6 (023) |
| 025 | `SF_TCROLE_EN_NO_ACCESS` | Chạy đủ 10 bước rồi Blocked ở bước 9, nêu cả bước 2, 5, 8 chưa kết luận |
| 027 | Ít nhất 1 camera, 1 dịch vụ đang chạy. `SF_CAM_NEXT_PAGE_EN` khi danh sách camera có hơn 1 trang | Blocked ở bước 4 hoặc 5, sau khi đối chiếu API |
| 027 | `SF_EDGE_STATUS_FIELD`, `SF_EDGE_RUNNING_VALUE` (dùng chung với TCEDG, TCNAV) | Chỉ cần khi bảng Services không có dòng Running. Thiếu hoặc sai tên trường thì Blocked ở bước 5 và nêu khóa |
| 030 | 19 giá trị của bảng typography v2 trong `typography-v2.properties` | Skip trước khi đăng nhập |

## Câu hỏi cần chốt

| # | TC_ID | Câu hỏi | Đề xuất |
|---|---|---|---|
| 1 | TCUXUI_025 bước 9 | Operator gõ /users thì web báo không có quyền bằng câu nào, ở chế độ EN? | Dev cấp câu chữ, dùng chung khóa `SF_TCROLE_EN_NO_ACCESS` với TCROLE_014, 015 |
| 2 | TCUXUI_030 | Bảng typography v2 còn thiếu 19 giá trị font, cỡ chữ, độ đậm | Người thiết kế cấp bảng, chưa có thì ca tiếp tục Skip |

## Muốn reviewer soi kỹ

- `unreadBeforePublish`: lấy count của API làm mốc web đã tải xong số chưa đọc. Quá 5 giây chưa khớp thì dùng số đang hiện.
- `UnreadBadge.afterOneMore`: mức rút gọn chưa biết nên số n được phép thành "n+" hoặc "(n + 1)+". Khi có dấu "+", count của API phải tăng đúng 1.
- `assertStaysWithoutBadge` sau F5 theo dõi 10 giây. 019 không có Pre-condition tạm dừng pipeline nên event thật đến trong lúc này làm ca Fail.
- 002 bước 3 chờ các khối Dashboard rồi thử cuộn tới hết thời gian chờ mặc định. Trang vẫn không cuộn được ở 1440×900 thì Fail.
- 014 bước 10: event Low được tìm trong trang đầu của bảng sau khi đã thấy 3 event còn lại.
- 027 bước 4: nhận nút xem và cấu hình theo class icon `lucide-eye`, `lucide-settings*`.
- 027 bước 5: opacity 0.4 của nút Restart lấy từ Data input, Expected chỉ ghi không bấm được.

## Đã xử lý review (điền ở các vòng sau)

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1 | Sửa, `fa228cf` | 013, 024 đọc số bằng `unreadBeforePublish` rồi chờ đúng số đó + 1. 024 đọc chuông và ô cạnh AI Events trong cùng điều kiện chờ. 013 bước 5 so API với cùng số này |
| R2 | Sửa, `fa228cf` | Trong repo không có bằng chứng web gọi request nào để tải số chưa đọc sau F5, nên không dựa vào request của trang. 019 bước 6, 024 bước 4 và `resetUnread` theo dõi chuông 10 giây, 024 theo dõi cả ô cạnh AI Events. 023 bước 4 chờ số trên chuông bằng count của API |
| R3 | Sửa, `fa228cf` | `assertStaysWithoutBadge` dùng `hasBadge`, ô đỏ hiện "0" là Fail |
| R4 | Sửa, `fa228cf` | 009 gọi GET unread-count khi chuông không có số, count khác 0 thì Fail, bằng 0 mới Skip. 027 bước 4 so tổng camera với API trước khi Blocked. Bước 5 so số dịch vụ với GET /api/system/services, trạng thái đọc theo khóa dùng chung với TCEDG, xem R12 |
| R5 | Sửa, `fa228cf` | Câu trong `SF_TCROLE_EN_NO_ACCESS` được dò trên từng trang ở bước 2, 5, 8 và ở bước 9. Khóa trống thì chạy hết rồi Blocked, nêu đủ bước 2, 5, 8, 9 |
| R6 | Sửa, `fa228cf` | 020 và 023 bước 8 giãn 1,1 giây giữa hai lần publish. Thứ tự mới nhất ở trên giữ nguyên |
| R7 | Không áp dụng | TC mới của 018 bỏ phần box New Events, code đã gỡ phần này |
| R8 | Sửa, `fa228cf` | 014 bước 10 kiểm mức từng dòng. 019 bước 9 kiểm vị trí hộp dưới chuông. 002 bước 3 đòi cuộn được hơn 0 px |
| R9 | Sửa, `fa228cf` | Chú thích ghi màu số Active Cameras chốt riêng, không có trong Data input |
| R10 | Sửa, `6d54107` | 002 bước 3 chờ `DashboardPage.panelBoxes` hiện đủ, rồi cuộn trong `waitUntil` tới khi lớn hơn 0 px. Hết giờ vẫn 0 px thì Fail |
| R11 | Sửa, `6d54107` | 024 không còn Blocked vì dấu "+": hai ô phải cùng chuỗi, và count của API tăng đúng 1. 013, 023 chấp nhận số vừa chạm mức rút gọn, kiểm API tăng 1, chạy hết các bước còn lại rồi mới Blocked. Số đứng yên không có dấu "+", hai ô khác nhau hoặc API không tăng đều Fail |
| R12 | Sửa, `6d54107` | Thêm ba khóa vào `.env.example`. 027 đọc riêng trạng thái qua `EdgeSystemSpec.status`, không cần trường số lần khởi động lại. Không đọc được trường trạng thái thì Blocked nêu `SF_EDGE_STATUS_FIELD`. Không dịch vụ nào khớp giá trị đang chạy thì lý do Blocked liệt kê trạng thái API trả và nêu `SF_EDGE_RUNNING_VALUE` |
