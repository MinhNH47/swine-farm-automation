# Tình trạng project automation Swine Farm

Cập nhật 03/12/2026 · TCLANG_001–024 đã chạy ba nhóm trên nhánh `tclang`, xem `handoff/TCLANG.md`. TCNAV xem `handoff/REVIEW_TCNAV_N2_N4.md`.

Đầu mỗi topic mới: đọc file này, rồi `PLAYBOOK.md` và `handoff/README.md`. File này ghi đè các chỗ `KE_HOACH_SUA_PROJECT.md` mô tả khác.

## 1. Tóm tắt

- Giai đoạn 1 (dựng lại project) xong: Kotlin + Playwright for Java + JUnit 6, Gradle Kotlin DSL; đã dọn code thừa, dependency không dùng, thư mục rỗng.
- TCUXUI nhóm 1 (TCUXUI_001–012) đã automate: **8 Pass · 3 Fail (lỗi sản phẩm / dữ liệu) · 1 Skip (`manual`)**.
- Quy trình 2 agent: Claude đọc sheet và viết code; Codex (ChatGPT) quản lý chất lượng và tiến độ: review, chạy kiểm, kết luận Đạt / Cần sửa, giao việc tiếp theo. Lượt review đầu (`TCUXUI_N1`) đang chờ Codex.
- TCLOG (Login & Session, 31 TC): code trên nhánh `tclog-n2-n5` ở worktree `SwineFarm-review`. Đã đối chiếu sheet sau khi sửa TCLOG_005 và đánh lại TCLOG_031. Kết quả hiện tại và phạm vi còn mở ở `handoff/TCLOG_N2_N5.md`, mục "Đã xử lý review".
- Rà chất lượng code toàn project ngày 02/12/2026: gộp code trùng (token, danh sách user, đọc JSON, nhóm màu, hình học), xóa code chết, bỏ URL viết cứng, thêm bước quét lộ mật khẩu `:tests:secretScan` tự chạy sau mỗi lần test. Quy tắc cho mọi module sau: `AGENTS.md`, mục "Bảo mật" và "Chất lượng code".
- TCNAV có 19 TC theo sheet ngày 02/12/2026. Nhóm 1 (`TCNAV_001–008`, điều hướng desktop) đã review Đạt. Nhóm 2–4 (`TCNAV_009–019`, thời gian, xác nhận thao tác, mobile) đã có test, xử lý R1–R6 của lượt review đầu và chờ xác minh độc lập. 013 và 015 bàn giao với phần tự động còn chờ fixture/API.

- TCDASH_001–036 có test trên nhánh tcdash (baseline TCNAV 56b5a14). Compile đạt. Lượt code cuối lúc 15:01–15:03 ngày 03/12/2026 có 0 Pass, 6 Fail, 0 Skip và 30 Blocked. Kiểm riêng 024 lúc 14:57–14:58 chỉ còn lệch thứ tự nhóm. Secret scan đạt. Tiến độ đối chiếu độc lập và điều kiện fixture ở handoff/TCDASH_001_036.md và báo cáo review.
- TCLANG có 24 test trên Testcases dòng 126–149, chia ba nhóm chạy độc lập. Cần fixture MQTT cho 002, 013–016 và camera tên pha Việt/Anh cho 018. 019–020 có 13 trang được nêu tên và chờ Rin xác nhận trang thứ 14.

## 2. Đã làm

| Commit | Nội dung |
|---|---|
| `622e84a` | Automate TCUXUI nhóm 1; quy trình Claude/Codex (`AGENTS.md` là luật chung, `CLAUDE.md` nạp lại, thư mục `handoff/`) |
| `0089452` | Dọn code: xóa ~1.350 dòng (file, hàm không ai gọi), bỏ dependency không dùng (`datafaker`, `kotlin-test`, `gson` ở `data`/`tests`), JUnit/Allure chỉ khai báo ở `:tests`, xóa thư mục rỗng, `.kotlin` chuyển vào `build/kotlin` |
| `cca0661` | Che mật khẩu trong trace: `TraceRedactor` chạy trong `BrowserConfig.stopTracing`, che mọi giá trị `*_PASS`, che không hết thì xóa trace; bỏ `withoutTracing` (PB-014, PB-015) |
| `84fe50a` | Report Allure HTML (plugin `io.qameta.allure` 4.3.1, Allure 2.46.2); sửa chờ chuyển màu nút ngôn ngữ (TCUXUI_004, PB-009); file bàn giao `handoff/TCUXUI_N1.md` |
| `50ea3d2` | ChatGPT automate TCLOG_001–007 (`LoginSessionTest`, `LoginPage`, `UserApiClient`, `LoginResponseSpec`); bàn giao `handoff/TCLOG_N1.md` |
| (02/12) | Rà chất lượng code: `BasePage.waitUntil` gộp `waitUntilTrue`; `LoginPage.login` (nuốt `TimeoutError`) gộp vào `loginAndWait`; đọc JSON gom về `api/spec` (`LoginResponseSpec`, `UserListSpec`, `JsonFields`); nhóm màu vào `CssColor.Rgba` (`isRed`, `isGray`, `isDark`, `isBlue`); hình học vào `tests/support/Boxes.kt`; `AppTest.userDirectory`, `assertColor`; `BaseApiClient` che lỗi mạng (PB-018); `SF_URL` bắt buộc, `codegen` đọc qua `EnvConfig`; bỏ áp plugin Kotlin 2 lần; thêm `core/tools/SecretScan` (PB-017) |

## 3. Trạng thái code

- Cấu trúc module, file: `structure.md`. Lệnh cài đặt, chạy: `README.md`.
- Thư viện ghim (`gradle/libs.versions.toml`): Kotlin 2.3.21, Playwright 1.60.0, JUnit 6.1.0, HiveMQ 1.4.2, Gson 2.14.0, Allure Java 2.35.2, Allure report 2.46.2 (plugin 4.3.1), slf4j 2.0.18, logback 1.5.34. JDK 25.
- Lệnh hay dùng:
  - Cả module: `gradlew.bat :tests:test -PincludeTags=TCUXUI` hoặc `gradlew.bat :tests:test -PincludeTags=TCNAV`.
  - 1 TC: `gradlew.bat :tests:test --tests "*LayoutUxUiTest.TCUXUI_002" -PSF_HEADLESS=false`
  - Chạy lại khi code không đổi: thêm `--rerun`
  - Report: `gradlew.bat :tests:allureReport` → `tests/build/reports/allure-report/allureReport/index.html`
  - Quét lộ mật khẩu: `gradlew.bat :tests:secretScan` (tự chạy sau `:tests:test`; chạy thêm trước mỗi commit)
- Bảo mật: mật khẩu chỉ ở `.env` (git bỏ qua); trace lưu ra đĩa đã che `*_PASS`; `secretScan` ngày 02/12: 4 khóa mật khẩu, 0 rò rỉ trong code, tài liệu, `reports/` (gồm 7 trace), kết quả test.

## 4. Kết quả test (02/12/2026 14:27, headless, code sau khi rà chất lượng)

TCUXUI (code 009, 010, 012 vẫn theo requirement cũ, xem mục 7.10):

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| 001, 003, 004, 005, 006, 007, 008, 011 | Pass | |
| 009 | Pass | Bản code cũ (chưa kiểm #FB2C36) |
| 012 | Pass | Bản code cũ 7 bước; lần chạy 01/12 lỗi bước 5 (F5), nay sidebar về mặc định |
| 002 | Fail | Bước 4: header cao 61 px, Expected 64 px — lỗi sản phẩm (như 01/12) |
| 010 | Fail | Bước 5: thẻ tài khoản "Admin User" / "Biosecurity Officer", User Management ghi họ tên "Farm Manager" — dữ liệu hoặc lỗi sản phẩm (như 01/12) |

TCLOG N1 (code ChatGPT, lần đầu chạy được; trước đó web rớt mạng):

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| 003, 004, 007 | Pass | |
| 001 | Fail | Bước 1: nền trang đăng nhập #FFFFFF, test cần nền tối — cần đối chiếu Expected trên sheet |
| 002 | Fail | Bước 4: `formFitsCard` false ở VI |
| 005 | Fail | Bước 4: Username viết hoa có khoảng trắng 2 đầu không vào `/` trong 10 giây |
| 006 | Fail | Bước 5: nền ô lỗi #F9FAFB, Expected #FEF2F2 |

4 ca TCLOG lỗi chạy lại trên code gốc `50ea3d2`: lỗi y hệt (cùng bước, cùng giá trị), không do lượt rà code. Chưa phân loại lỗi test hay lỗi sản phẩm: làm trong lượt review TCLOG_N1 (`handoff/REVIEW_TCLOG_N1.md`).

### TCLOG sau review N1–N5 ngày 02/12/2026, 17:21 ICT

`-PincludeTags=TCLOG` chọn 29 ca · **20 Pass · 8 Fail · 1 Skip**. 2 ca `manual` không nằm trong lượt chạy. TCLOG_005 mới, TCLOG_008 khi tắt trace và bước tự động của TCLOG_031 đều Pass. WebKit kết thúc lượt chạy sau điều chỉnh teardown. `Secret scan: đạt`. Chi tiết từng ca và các mục còn mở ở `handoff/TCLOG_N2_N5.md`.

### TCNAV nhóm 1 (Chrome headless ngày 02/12/2026)

Lượt code sau sửa R4 có **1 Pass · 3 Fail · 0 Skip · 4 Blocked**, compile đạt, `Secret scan: đạt` (4 khóa). TCNAV_001 Pass ở lượt này và từng Fail do lỗi Console trong tab mới, TCNAV_004 quay lại Camera Management sau đăng nhập, TCNAV_007–008 thiếu trang 404 có điều khiển về Dashboard. TCNAV_002, 003, 005 chờ `SF_CAMERA_ID`. TCNAV_006 chờ `SF_SESSION_TTL_MINUTES`. Review lượt 1 (`02fa72e`) yêu cầu chỉnh vùng nội dung 404 và tín hiệu tải Camera Wall. Lượt 2 (`7da6cb3`) ghi TCNAV_001 Pass/Fail/Fail, xác nhận R1–R2 và nêu R4 về điều kiện trước F5. Bản sửa Camera Wall lấy trạng thái trước F5 làm mốc khi có, rồi xác nhận kết quả sau F5. Chi tiết tại `handoff/TCNAV_N1.md`.

### TCNAV nhóm 2–4 (Chrome và WebKit headless ngày 02–03/12/2026)

Hai lượt code chạy đủ 11 ca trước và sau sửa R1–R6 cùng có **0 Pass · 1 Fail · 0 Skip · 10 Blocked**, compile đạt và Secret scan đạt (4 khóa). TCNAV_012 bước 7 xác nhận camera còn ở `items[].id`. Contract `cameraId` của sheet hiện chưa có trong API. TCNAV_013 qua phần kiểm trước xóa và chờ fixture được phép xóa cùng POST phục hồi. TCNAV_015 chờ fixture dịch vụ và GET container, schema trạng thái/S0/R0. Tám ca khác chờ `SF_CAMERA_ID`. Bản sửa yêu cầu control All time thật, đọc đúng items[0], kiểm hình học trên chuông, trạng thái nút restart, thông báo 404 và trạng thái trước khi đổi. Chi tiết trong `handoff/TCNAV_N2_N4.md`.

### TCLANG (Chrome, Android Chromium, WebKit, 03/12/2026)

Chạy đủ ba nhóm nối tiếp trên worktree `SwineFarm-tclang`. Compile và secretScan đạt. Lượt code sau sửa review có **7 Pass · 11 Fail · 0 Skip · 6 Blocked**. 012 đạt sau khi chọn đúng tab Xác minh khuôn mặt. Kết quả từng ca, điểm dừng, cách chạy và phần rà tay theo sheet ở `handoff/TCLANG.md`. 024 cùng với 021–023 kiểm drawer và bố cục trên giả lập. Hồ sơ Chrome của 005 nằm trong thư mục tạm và được dọn sau test. 006 chỉ thu HTTP status và tên trường cấp ngoài của payload.

## 5. Quy trình Claude ↔ Codex

- Vai trò, mẫu bàn giao, checklist review: `handoff/README.md`.
- Claude làm ở `D:\Java\Project\SwineFarm`; Codex làm ở worktree `D:\Java\Project\SwineFarm-review` (cùng repo, mở bằng cửa sổ IntelliJ thứ 2). `.env` đã chép sang worktree; đổi `.env` thì chép lại.
- Prompt khởi động session Codex: `handoff/PROMPT_CODEX.md`.
- **Đang chờ:** Codex review commit mới nhất của `master` (code giống `84fe50a`) theo `handoff/TCUXUI_N1.md`, ghi `REVIEW_TCUXUI_N1.md` trong worktree. Claude đọc tại `D:\Java\Project\SwineFarm-review\docs\automation\handoff\REVIEW_TCUXUI_N1.md`.
- **Codex đọc Google Sheet:** đang cấu hình. Khi Codex đọc được, file bàn giao chỉ cần TC_ID, dòng sheet và thời điểm đọc (xem `handoff/README.md`, mẫu A).

## 6. Hàm, file đã xóa vì chưa dùng — khôi phục hoặc viết lại khi TC cần

`KE_HOACH_SUA_PROJECT.md` mục 3–5, 7 còn nhắc các hàm dưới đây. Lấy bản cũ: `git show 622e84a:<đường dẫn file>`.

| Đã xóa | TC dự kiến cần | Ghi chú |
|---|---|---|
| `BasePage.hardReload` | TCNAV_002 bước 5 | Đã khôi phục trên `tcnav` |
| `DriverManager.reopenContext`, `BaseTest.reopenWithTimezone`, `BasePage.browserUtcOffsetMinutes` | TCNAV_011 | |
| `DriverManager.runInIsolatedContext` | TCNAV_005 | |
| `BaseTest.awaitApiCall`, `DriverManager.waitForNetwork` | TC chờ 1 request API cụ thể | |
| `core/utils/TimeText`, `ResponseSpec.instants` | TCNAV_009, 010 (ngày giờ) | |
| `EventApiClient.markRead`, `unreadCountValue` | TCUXUI_014, 017, 024 | |
| `pages/common/BellPanel` | TCUXUI_013–024 | Viết lại: bản cũ tìm chuông trong thẻ `header`, web không có (PB-007) |
| `pages/common/DashboardPage`, `BasePage.rowTextNear` | TC kiểm dòng mới ở Dashboard | Viết lại: bản cũ dùng thẻ `main` |
| `pages/camera/CameraManagementPage`, `api/client/CameraApiClient` | TCUXUI_027, TCNAV_012 | Viết lại page: bản cũ dùng `header`/`main` |
| `EventsPage.dataRowCount`, `firstRowEventCode`, `EventDetailPage.back` | TCNAV_003 | |
| `LoginPage.isFieldVisible`, `isSubmitVisible` | TCLOG | |
| `AppTest.assertMenuActive`, `ScreenshotUtils.captureViewport/captureElement`, `DomProbe.numberNear`, `LayoutPage.isHeaderVisible`, `CssColor.isTransparent` | — | |
| `BaseTest.visitedPaths`, ghi điều hướng trong `NetworkRecorder` (xóa 02/12/2026) | TCNAV_001 (kiểm không đi qua `/login`) | Đã khôi phục dưới dạng path, hỗ trợ bộ ghi riêng theo tab |
| `NetworkRecorder.Entry.url` (xóa 02/12/2026) | — | Chỉ giữ path để không giữ query string có token |
| `NavBarPage.menuItemHasBadge`, `ResponseSpec.containsText`, `findByValue`, `count`, `findToken` (xóa 02/12/2026) | TCUXUI chuông (`count`) | Token: `LoginResponseSpec.tokenField` |
| `BrowserConfig.contextOptions(timezoneId, storageState)`, `DriverManager.Session.primaryContext` (xóa 02/12/2026) | TCNAV_011 (múi giờ), TC giữ phiên khi mở context mới | |
| `SurveyTest.surveyFarmManagerRecord` (xóa 02/12/2026) | — | Chẩn đoán dữ liệu TCUXUI_010, in bản ghi user ra console |
| `core/utils/WaitUtils`, `VideoUtils` | — | Không khôi phục: `WaitUtils.hardWait` dùng `Thread.sleep` (trái PB-002); `BaseTest` đã xử lý video |
| `EnvConfig`: đọc `env/<ENV>.env` trên classpath | — | Muốn dùng file cấu hình khác: biến `ENV_FILE` |
| `docs/automation/TCUXUI_tu_sheet_3011.md`, `TCNAV_tu_sheet_3011.md` | — | Đọc sheet online |

## 7. Việc còn mở

1. Báo dev 2 lỗi TCUXUI ở mục 4 (002, 010); với TCUXUI_010, kiểm tài khoản Farm Manager trong `.env` có đúng là tài khoản họ tên "Hoàng Thu Hà" không.
2. TCUXUI_009 (`manual`): cần dev tạm dừng pipeline AI và cấp `SF_CAMERA_ID`.
3. Đề nghị dev đặt mật khẩu mạnh cho các tài khoản test, rồi cập nhật `.env` (cả ở worktree).
4. Trace vẫn chứa token phiên đăng nhập (chỉ che `*_PASS`): không gửi trace ra ngoài.
5. `reports/allure-results` cộng dồn qua các lần chạy; xóa trước khi chạy nếu chỉ muốn report của 1 lần.
6. TC khóa tài khoản rồi đăng nhập lại: dùng tài khoản tạm (PB-016); `UserApiClient` mới có `list()`, cần thêm tạo / khóa / xóa user khi automate module đó.
7. Skill swine-farm-automation (đồng bộ từ claude.ai) còn ghi `tests/src/test/resources/{junit-platform.properties,allure.properties}` (đã không còn), chưa có lệnh `allureReport` và việc che mật khẩu trong trace: cập nhật skill trên claude.ai.
8. TCLOG chờ review lại nhánh `tclog-n2-n5`. TCLOG_026 còn phạm vi `partial`. Đã khôi phục dữ liệu 30/31 ký tự của TCLOG_013 theo Testcases trên cấu hình mới và chạy Pass. TCLOG tắt ảnh lỗi, frame trace và video theo PB-039. TCLOG_010 cần hai tài khoản Operator ở đúng biên. TCLOG_018–019 chạy riêng sau khi xác nhận TTL.
9. `git push` đẩy tới 2 repo cùng lúc (`origin` có 2 push URL).
10. Requirement TCUXUI_009, 010, 012 đã đổi trên Testcases ngày 01/12/2026 (xem `requirements/CHANGELOG.md`): code `LayoutUxUiTest` của 3 TC này và kết quả ở mục 4 theo bản cũ; cần viết lại 3 hàm theo `requirements/TCUXUI_N1.md` rồi chạy lại (TCUXUI_012 bản mới 8 bước, có bước bấm nút Reload của trình duyệt; TCUXUI_009 thêm kiểm 2 ô số nền #FB2C36, chữ #FFFFFF). Testcases và Review UI v2 (Google Sheet) sửa trực tiếp theo `AGENTS.md`; lịch sử ở `requirements/CHANGELOG.md`.

## 8. Bắt đầu topic viết TC

1. Đọc file này, `PLAYBOOK.md`, `handoff/README.md`.
2. Đã có `REVIEW_TCUXUI_N1.md` thì xử lý review trước (sửa hoặc ghi lý do vào `TCUXUI_N1.md`, commit, nhắn Codex kiểm lại).
3. Đọc TC nhóm tiếp theo trên sheet (cách đọc ở `AGENTS.md`, mục Nguồn TC); khôi phục hoặc viết lại hàm ở mục 6 khi TC cần.
4. Xong nhóm: chạy, ghi `runs/<yyyymmdd-hhmm>/`, viết file bàn giao, commit, nhắn Codex.
5. Cập nhật file này khi xong mỗi nhóm.
