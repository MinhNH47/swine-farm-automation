# Prompt cho ChatGPT — code TCLOG (Login & Session)

Chép nguyên khối dưới đây sang ChatGPT/Codex. Claude viết ngày 01/12/2026, sau khi requirement cả module (32 TC) đã chốt và Testcases, Review UI v2 đã sửa trực tiếp.

---

Bạn viết automation cho module Login & Session (TCLOG) của CP Swine Farm System. Claude quản lý chất lượng: review code flow, logic, assertion và chạy lại để chốt Đạt / Cần sửa. Rin đã chốt phân vai này cho topic TCLOG.

## 1. Chuẩn bị

1. Làm việc trong `D:\Java\Project\SwineFarm-review`.
   - Chạy `git status`. Diff TCUXUI đang có không thuộc topic này: giữ nguyên, không trộn vào commit TCLOG.
   - Đưa worktree lên commit mới nhất của `master` (chỉ thêm tài liệu, code giống `b412ae7`): `git checkout --detach master`. Git giữ nguyên thay đổi chưa commit của bạn; nếu git báo xung đột thì dừng và báo người dùng.
2. Đọc `AGENTS.md`, `docs/automation/TRANG_THAI.md`, `docs/automation/PLAYBOOK.md` (nhất là PB-001, 002, 003, 004, 009, 012, 013, 014, 015, 016), `docs/automation/handoff/README.md`.
3. Đọc kết quả đối chiếu requirement:
   - `docs/automation/requirements/TCLOG.md`: nội dung chốt của 32 TC, các quyết định của Rin.
   - `docs/automation/handoff/REVIEW_TCLOG_N1.md`: kết luận từng TC; mục "Review code (chờ diff)" là checklist Claude sẽ dùng.
4. Đọc TC trên sheet online, không dùng bản chép:
   - Spreadsheet `1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k`, tab `Testcases`. Dò cột A trước.
   - Lúc 17:11 ngày 01/12/2026: TCLOG ở dòng 41–73, **dòng 45 trống**; TCLOG_031, 032 mới thêm. Sheet đổi sau giờ này thì ghi rõ trong file bàn giao.
   - Requirement tham khảo: Review UI v2 là Google Sheet `1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s`, nhóm `LOG-LOGIN-*` ở tab `03 Requirement`.
   - Không sửa Testcases hay Review UI. Thấy TC lệch requirement hoặc không làm được thì ghi vào mục "Muốn Claude soi kỹ" của file bàn giao.

## 2. Chia nhóm

| Nhóm | TC | Ghi chú |
|---|---|---|
| **N1 (làm ngay)** | TCLOG_001–007 | Giao diện EN/VI, đăng nhập đúng, Enter, chuẩn hóa Username, sai mật khẩu, tài khoản chưa có |
| N2 | TCLOG_008–016 | Validation mật khẩu, Username, ô trống. TCLOG_010 cần 2 tài khoản riêng (mục 5) |
| N3 | TCLOG_017, 020–026, 031 | Phiên, chặn khi chưa đăng nhập, đăng xuất, nhiều tab, bảo mật; 031: mở đường dẫn khi chưa đăng nhập, đăng nhập xong phải vào `/` |
| N4 | TCLOG_018, 019, 032 | Tag thêm `manual`: 018 chờ 60 phút; 019 cần dev rút ngắn thời hạn phiên rồi trả lại; 032 hộp lưu mật khẩu là giao diện của Chrome, automation chỉ kiểm bước 7 (2 ô không có autocomplete="off") |
| N5 | TCLOG_027–030 | Giả lập điện thoại 390×844 / 844×390 (Chromium cho Android, WebKit cho iOS, PB-003). Ý bàn phím ảo chỉ kiểm tay |

Mỗi nhóm: code, chạy, ghi `docs/automation/handoff/TCLOG_N<k>.md` theo mẫu A trong `handoff/README.md`, rồi báo Claude hash commit hoặc phạm vi diff. Chỉ sang nhóm sau khi Claude kết luận nhóm trước không còn lỗi mức Cao.

## 3. Quy ước bắt buộc

- **Công nghệ và tên gọi:**
  - Kotlin, Playwright for Java, JUnit 6. Class đề xuất `tests/.../login/LoginSessionTest.kt` với `@Tag("TCLOG")`.
  - Mỗi TC 1 hàm: tên hàm = TC_ID; `@Tag(TC_ID)`; `@DisplayName` = TC_ID + nguyên văn cột E.
  - Tag Scenario Type theo cách đặt ở `LayoutUxUiTest`: Happy Case → `HappyCase`, Negative Case → `NegativeCase`, Edge Case → `EdgeCase`, Security/Permission Case → `SecurityPermissionCase`, E2E Case → `E2ECase`, Endurance Test → `EnduranceTest`.
  - Tag OS: `Windows`, `Android`, `iOS`.
- **Cấu trúc:** test không gọi `Page`, `Locator`. Page Object (`LoginPage`, `NavBarPage`…) trả dữ liệu, không assert. Assertion dùng JUnit 6.
- **Chờ:** không `Thread.sleep` (PB-002); chờ bằng điều kiện quan sát được. Ngưỡng theo TC: vào `/` trong 10 giây; tab 2 về `/login` trong 5 giây (TCLOG_024).
- **Cấu hình:** không viết cứng URL, tài khoản. Lấy qua `EnvConfig`, `Credentials`, `Role`.
- **Bảo mật:**
  - Mật khẩu thật và token không vào log, message assertion, `@DisplayName`, Allure, ảnh chụp.
  - Không đọc giá trị ô Password về Kotlin (PB-014). Page Object chỉ trả `type`, độ dài (`e.value.length`) hoặc kết quả so sánh true/false.
  - Đọc ô Username thì được (email, không bí mật).
  - Khi chạy kiểm dùng `-PSF_TRACE=false -PSF_RECORD_VIDEO=false`.
  - Dữ liệu sai cố ý trong sheet (Sai@12345, Test@12345, chuỗi SQL…) đặt trong module `data`, không phải bí mật.
- **Assertion:** kiểm đúng và đủ Expected của sheet, không thêm, không bớt.
  - Màu ô lỗi đăng nhập: TCLOG_006 bước 5 so đúng mã sheet ghi (viền #FF6467, nền #FEF2F2, chữ lỗi #E7000B), đọc màu theo PB-001.
  - Các bước từ chối khác ghi "cả 2 ô có viền đỏ" (TCLOG_007–009, 011–014, 016, 026, 029, 030): assert viền của **cả 2 ô** có màu đỏ theo tông màu (hue đỏ, độ bão hòa đủ cao), không so mã hex (Rin chốt 01/12/2026).
  - Mã #FB2C36 chỉ dùng cho ô số đỏ ở chuông và cạnh "AI Events" (TCUXUI), không dùng cho TCLOG.
  - Điểm sheet chưa rõ thì không assert, chỉ ghi giá trị đo được vào kết quả.

## 4. Code sẵn có cần sửa hoặc bổ sung

- `LoginPage.login()` (bắt `TimeoutError` rồi bỏ qua) đã bỏ ngày 02/12/2026; đăng nhập sẵn dùng `loginAndWait`, TC đăng nhập tự làm từng bước.
  - TC cần đăng nhập thành công phải assert rõ: URL `/`, chuông hiện (PB-013), thẻ đăng nhập biến mất.
  - Tách hàm bấm nút (`submitByClick`) và nhấn Enter (`submitByEnter`): TCLOG_003 bắt buộc bấm nút, TCLOG_004 bắt buộc nhấn Enter.
- `LoginPage` thiếu các hàm đọc:
  - nhãn, placeholder, `type` của 2 ô;
  - dòng lỗi: chữ, màu, vị trí dưới ô Password;
  - màu viền, nền ô (đọc màu theo PB-001);
  - các nút ngôn ngữ và trạng thái đang chọn;
  - logo, tiêu đề, phụ đề, chân trang;
  - danh sách phần tử bấm được trong thẻ.
  - Hàm `isFieldVisible`, `isSubmitVisible` đã xóa: lấy lại bằng `git show c05e127:pages/src/main/kotlin/com/nextrobotics/swinefarm/pages/common/LoginPage.kt`.
- `NetworkRecorder` chỉ ghi khi có response hoặc request lỗi, nên bỏ sót request còn đang chờ (R3 của `REVIEW_TCUXUI_N1`).
  - Các TC cần đếm request (TCLOG_002, 004, 013, 014, 015) phải ghi theo sự kiện request bắt đầu (`onRequest`).
  - Khung đếm mở trước thao tác và đóng sau một khoảng ổn định có điều kiện rõ ràng.
- `AuthApiClient.token()` đang đoán tên trường token. Lần chạy đầu ghi lại tên trường thật vào file bàn giao, sau đó dùng đúng tên đó.
- Đọc `cpf_token`, `cpf_lang`, Session Storage qua Page Object (`evaluate` trả tên khóa và giá trị đã lọc). Không in token.
- `DriverManager` chưa có persistent context. TCLOG_017 cần đóng rồi mở lại trình duyệt với cùng thư mục hồ sơ, đặt dưới `build/`, xóa thư mục trong teardown.
- `UserApiClient` mới có `list()`. Dùng nó để xác nhận tài khoản tồn tại hay không (TCLOG_005, 007, 013, 014). Chưa có API thêm user (câu 790).

## 5. Dữ liệu và môi trường (Rin xác nhận 01/12/2026)

- **Tài khoản trong `.env`:** 4 tài khoản System Admin, Farm Manager, Pigpro, Operator đều đúng.
- **Ngoại lệ System Admin:** tài khoản System Admin gốc `admin@cpf.co.th` là tài khoản đầu tiên của hệ thống, được miễn quy tắc Username (LOG-LOGIN-10). Mọi tài khoản khác phải đúng quy tắc.
  - TCLOG_005 dùng tài khoản này bình thường: chuẩn hóa hoa thường, khoảng trắng vẫn áp dụng.
  - Không kiểm độ dài phần trước @ của tài khoản này.
- **Sai mật khẩu nhiều lần không khóa tài khoản:** TCLOG_006–009, 011 chạy bằng tài khoản System Admin thật được, không cần hỏi lại.
- **TCLOG_007, 013, 014:** trước bước đăng nhập, gọi GET `/api/users` xác nhận email ở Data input **chưa có** tài khoản. Có rồi thì báo Blocked, không pass.
- **TCLOG_012:** ví dụ 5 ký tự trước @ là `abcde@cpf.co.th` (đã đổi từ `admin@cpf.co.th`).
- **TCLOG_010 (N2):** cần 2 tài khoản Operator mật khẩu đúng 8 và 32 ký tự; `.env` chưa có.
  - Khi làm N2, nhờ người dùng tạo và điền vào `.env`.
  - Thêm khóa rỗng vào `.env.example`: `SF_OP8_USER`, `SF_OP8_PASS`, `SF_OP32_USER`, `SF_OP32_PASS`.
  - Lúc chạy, kiểm độ dài mật khẩu (8, 32); thiếu hoặc sai thì Blocked (lỗi dữ liệu). Không tự tạo tài khoản qua UI.
- **TCLOG_018, 019:** tag `manual`. TCLOG_019 dùng `SF_SESSION_TTL_MINUTES`, chỉ chạy khi người dùng báo dev đã rút ngắn thời hạn phiên; không chạy song song TC khác.
- **Mạng:** lúc 17:00 ngày 01/12/2026 web test không vào được do rớt mạng. Không vào được web thì ghi lỗi môi trường (Blocked), không sửa code để né.
- Không chạy cùng lúc với lượt chạy của Claude (PB-012).

## 6. Checklist N1 (Claude sẽ review theo đúng các điểm này)

| TC | Phải có |
|---|---|
| Chung | Context mới, không có `cpf_token`, `cpf_lang` trước bước 1. Thu lỗi Console từ trước khi mở trang. |
| TCLOG_001 | `type="password"` đọc từ thuộc tính. Đếm mọi phần tử bấm được trong thẻ: đúng 2 ô, nút "Sign In", 2 nút ngôn ngữ; không link Forgot / Sign up / Register. Nút EN đang chọn xác định bằng thuộc tính trạng thái hoặc khác biệt nền so với nút VI; không assert mã màu (TC không ghi). Không có sidebar, không có chuông. Chân trang không đè thẻ (so bounding box). |
| TCLOG_002 | Ghi request `/api/` từ trước khi bấm VI và EN. Assert 0 request và không có request document mới. `cpf_lang` = "vi" rồi "en"; không có `cpf_token`. Đúng các chữ VI ở sheet. |
| TCLOG_003 | Bấm nút (không Enter). Mật khẩu dạng che. `/` trong 10 giây + chuông + sidebar + không thẻ đăng nhập + không thông báo lỗi. `cpf_token` khác rỗng. API 200, token khác rỗng, body không có khóa `password` và không có chuỗi giống hash (bcrypt `$2…`, hex dài). |
| TCLOG_004 | Focus ở ô Password rồi nhấn Enter, không bấm nút. Đúng 1 POST `/api/auth/login`, 200, có token; đếm theo request bắt đầu. |
| TCLOG_005 | Chuỗi nhập = 2 khoảng trắng + Username System Admin viết HOA + 2 khoảng trắng; ô Username nhận đúng chuỗi đó. Họ tên và nhóm "System Admin" trên thẻ tài khoản so với bản ghi GET `/api/users` của đúng tài khoản, không viết cứng. API gửi Username viết HOA trả 200. |
| TCLOG_006 | Màu đo trên cả 2 ô: viền #FF6467, nền #FEF2F2; chữ lỗi #E7000B, nằm dưới ô Password. Ô Username giữ email, ô Password giữ độ dài cũ. Không `cpf_token`. API status 400–499, body không có token; ghi lại mã và `detail`. Bước VI: thông báo "Sai tên đăng nhập hoặc mật khẩu.", nút "Đăng nhập"; nhập lại nếu ô bị xóa; về EN đúng nhãn. |
| TCLOG_007 | Xác nhận email chưa có (mục 5). So nguyên văn, vị trí, màu thông báo của ca A (chưa có tài khoản) với ca B (sai mật khẩu); cả 2 ô viền đỏ ở cả 2 ca. Request A và B cùng mã HTTP, cùng `detail`, không có token. Không assert nguyên văn `detail` (TC chỉ đòi A = B). |

Ghi chú cho các nhóm sau (Claude sẽ soát thêm):
- TCLOG_012–014, 016, 026: mỗi bước từ chối kiểm viền của cả 2 ô có màu đỏ (dùng chung hàm đọc màu với TCLOG_006, so tông màu thay vì mã hex).
- TCLOG_013: không kiểm số request ở ca 5 và 31 ký tự, vì TC không nói có gửi hay không.
- TCLOG_015: kiểm có thông báo của trình duyệt (`validationMessage` khác rỗng hoặc `:invalid`), không kiểm nguyên văn.
- TCLOG_016: kiểm không có thông báo của trình duyệt.
- TCLOG_024: tab 2 chấp nhận tự chuyển hoặc chuyển khi bấm, trong 5 giây.
- TCLOG_025: chỉ kiểm `https://` khi `SF_URL` là https; ngược lại ghi "web test dùng HTTP".
- TCLOG_026: bắt hộp `alert` bằng `page.onDialog`; có hộp là Fail.
- TCLOG_031: kiểm cả lúc chưa đăng nhập không lộ dữ liệu (kể cả thoáng qua) và sau đăng nhập URL là `/`, không phải /events hay /users.

## 6b. Đổi API ngày 02/12/2026 (rà chất lượng code, commit trên `master`)

Nhánh `tclog-n2-n5` rebase lên `master` mới rồi sửa theo bảng; build lỗi ở đâu thì tra bảng này. Quy tắc chung: `AGENTS.md`, mục "Bảo mật" và "Chất lượng code".

| Cũ | Mới |
|---|---|
| `page.waitUntilTrue(t) { … }` | `page.waitUntil(t) { … }` (cùng 1 hàm, đã gộp) |
| `LoginPage.isDisplayed(t)` | `LoginPage.waitForForm(t)`; kiểm ngay không chờ: `isFormVisible()` |
| `LoginPage.login(c)` | đã bỏ: `loginAndWait(c)`, hoặc `fillUsername` + `fillPassword` + `submitByClick` / `loginResponse { … }` |
| `LoginPage.setViewport` | chuyển lên `BasePage.setViewport`, gọi như cũ |
| `UserApiClient.directory(r)`, `UserApiClient.Directory`, `Account` | `UserListSpec.directory(r)`, `UserListSpec.Directory`, `Account`; tìm 1 tài khoản: `directory.find(username)`; so nhóm quyền: `UserListSpec.roleKey(text)` |
| tự gọi login API + `LoginResponseSpec.tokenField` để lấy token gọi API khác | `tokenOf(role)`; danh sách tài khoản: `userDirectory()` (AppTest) |
| `ResponseSpec.findToken`, `userAccount`, `findByValue`, `containsText`, `count` | đã bỏ; token: `LoginResponseSpec.tokenField(result)?.value` |
| `try { … } catch (PlaywrightException)` quanh gọi API | bỏ: `BaseApiClient` đã đổi lỗi mạng thành thông báo chỉ có method, path (PB-018) |
| hàm `isRed` riêng, công thức độ sáng riêng trong test | `CssColor.Rgba.isRed`, `isDark`, `isGray`, `isBlue`, `luminance` |
| `assertNotNull(x, …)` rồi `requireNotNull(x)` hoặc `x!!` | `import org.junit.jupiter.api.assertNotNull` (bản Kotlin), sau đó dùng `x` trực tiếp |
| `private val log = LoggerFactory.getLogger(…)` trong test, `println` | `log` có sẵn của `BaseTest`, placeholder `{}` |
| `private val login = loginPage` | dùng thẳng `loginPage` |
| `NetworkRecorder.Entry.url`, `visitedPaths()` | đã bỏ (chỉ giữ path, không giữ query string) |
| `BrowserConfig.contextOptions(profile, timezoneId, storageState)`, `Session.primaryContext` | `contextOptions(profile)`, `Session.context`; cần `storageState` thì thêm lại tham số kèm TC dùng nó |
| `EnvConfig.secretValues()` | `EnvConfig.secrets()` (tên khóa → giá trị; chỉ dùng để che hoặc quét, không in) |
| `EnvConfig.baseUrl` có IP mặc định | bắt buộc khai báo `SF_URL` trong `.env` |

Trước khi báo hash commit: `gradlew.bat :tests:compileTestKotlin` không lỗi và `gradlew.bat :tests:secretScan` ra "Secret scan: đạt".

## 7. Chạy và bàn giao

- Lệnh: `gradlew.bat :tests:test --tests "*LoginSessionTest" -PincludeTags=TCLOG -PSF_TRACE=false -PSF_RECORD_VIDEO=false`; 1 TC: `--tests "*LoginSessionTest.TCLOG_003"`.
- TC lỗi thì chạy lại 2 lần để tách lỗi thật với flaky. Phân loại từng lỗi kèm bằng chứng (bước, Expected, Actual): lỗi test, lỗi sản phẩm, lỗi dữ liệu hoặc lỗi môi trường.
- File bàn giao `docs/automation/handoff/TCLOG_N1.md` (mẫu A) phải ghi:
  - dòng sheet và giờ đọc;
  - commit nền và danh sách file sửa;
  - lệnh chạy;
  - bảng kết quả, mỗi TC 1 dòng: Pass / Fail / Skip / Blocked, bước lỗi, Expected, Actual, phân loại;
  - tên trường token thật;
  - các chỗ bạn chưa chắc.
- Ghi bài học mới vào mục "Đề xuất thêm vào PLAYBOOK" trong file bàn giao. Claude giữ PLAYBOOK và sẽ chép vào.
- Commit trên nhánh riêng tạo từ `master` trong worktree của bạn (`git switch -c tclog-n1`), không commit trên HEAD tách rời; chỉ add file TCLOG, không kèm diff TCUXUI. Không push. Không commit `.env`, `reports/`, trace, video.
