# Review TCLOG_N1–N5 (TCLOG_001–031)
Commit: `f48cbff` (nhánh `tclog-n2-n5`) · Ngày: 02/12/2026 · Kết luận: **Cần sửa**

## Lượt 2 — commit `af91745` (02/12/2026 17:45): **Cần sửa**, chỉ còn R2

Chạy kiểm ở worktree riêng `D:\Java\Project\SwineFarm-claude` tại `af91745` (`.env` mật khẩu mới):
- `:tests:compileTestKotlin`: đạt.
- `:tests:test -PincludeTags=TCLOG -PSF_TRACE=false -PSF_RECORD_VIDEO=false -PSF_HEADLESS=true --offline`: 29 ca, **20 Pass · 8 Fail · 1 Skip**, khớp bàn giao. Fail: 001, 026 (Console: `favicon.ico` 404), 006 (nền ô lỗi `#F9FAFB`), 016 (thông báo "Username and password are required."), 017 (thẻ ghi "Admin User" / "Biosecurity Officer", User Management "System Administrator" / System Admin), 021, 029, 030 (mở `/login` khi còn phiên không về Dashboard): đều là lỗi sản phẩm đã phân loại, Rin đã log ticket hoặc quyết bỏ qua. Skip: 010 (thiếu `SF_OP8_USER`). 018, 019: tag `manual`.
- `:tests:secretScan`: đạt (4 khóa). Test hồi quy `SecretCaseMatchingTest`: 3/3 Pass.

| Mục | Lượt 2 |
|---|---|
| R1 | Đã sửa: `TraceRedactor`, `SecretScan` khớp không phân biệt hoa thường (nguyên văn, escape JSON, mã hóa URL, cả tên entry zip); trace không che được thì xóa; log lỗi chỉ in tên lớp exception. |
| R2 | **Chưa sửa, chặn** (xem dưới). |
| R3, R4, R10, R11 | Đã sửa: 022 dùng cùng tab; 020 token `abc.def.ghi`; 021 bấm sidebar; 017 so họ tên và nhóm quyền. |
| R5 | Chưa sửa, **không chặn** (xem dưới). |
| R6–R9 | Đã sửa: hàm mobile, thông báo hết phiên, bảng event chuyển sang `NavBarPage`, `LayoutPage`, `EventsPage`; 1 hàm `assertSignedIn` theo tab; `BrowserConfig.persistentContextOptions`; watcher lưu theo tab (`WeakHashMap`), chưa theo dõi thì báo lỗi rõ. |
| R12–R14 | Đã sửa: chỉ 018, 019 gắn `manual`; TCLOG_031 (mới) chạy bước 7; nền đo 6 điểm; dọn trình bày. TCLOG_026 còn tag `partial` (gắn với R2). |
| R15, R16 | Đã sửa: TCLOG_005 theo `Testcases!A45:I45`; xóa TCLOG_031 cũ, TCLOG_032 cũ thành TCLOG_031. |

Ghi chú nhỏ, không chặn: `LayoutPage` đặt 3 hàm public mới (`openMobileMenu`, `mobileMenuVisible`, `sessionExpiredNoticeVisible`) dưới tiêu đề mục `Locator`; chuyển lên trên khi sửa R2.

**Chốt R2 (Cao, chặn):** LOG-LOGIN-15 và TCLOG_026 yêu cầu 2 ô đăng nhập chịu được chuỗi kiểu SQL injection và thẻ script, API không trả 5xx, không lộ câu lệnh SQL hay stack trace. Mẫu thay thế (dấu nháy trong câu, thẻ `<qa-sample>`) không kiểm được 2 rủi ro này: không có điều kiện `OR` để thử thoát chuỗi SQL ở máy chủ, không có thẻ `script` để thử chèn và chạy mã ở trình duyệt. Hai chuỗi của sheet là dữ liệu kiểm thử đã chốt, chạy trên web test của chính dự án, chỉ cho kết quả "bị từ chối" hoặc "lỗi" và không làm đổi dữ liệu. Test hiện có thể Pass mà chưa kiểm bước 2–5, 9–10. Gỡ bằng 1 trong 2 cách:
1. Thêm nguyên văn chuỗi 1 `' OR '1'='1' --` và chuỗi 2 `<script>alert(1)</script>` vào dữ liệu TCLOG_026, chạy Request 1, 2 nguyên văn; bỏ tag `partial`.
2. Nếu topic code không thêm được: Rin quyết hoặc để review bổ sung 2 chuỗi này (thay đổi nhỏ ở `LoginNegativeData`), hoặc chấp nhận bước 2–5, 9–10 kiểm tay và ghi vào Testcases là bước thủ công; khi đó R2 đóng và lượt này thành Đạt.

**Chốt R5 (Trung bình, không chặn):** chuỗi 30/31 ký tự của sheet chỉ trùng mật khẩu cũ còn trong `.env` của worktree `SwineFarm-review`. Với `.env` gốc (mật khẩu mới), review đã quét chuỗi đó lúc 16:05: không trùng. Dữ liệu thay thế đúng biên 30/31, cùng ý nghĩa (đúng định dạng, chưa có tài khoản), TCLOG_013 Pass. Rin chép `.env` mới sang `SwineFarm-review`, sau đó topic code trả dữ liệu về đúng sheet, chạy `secretScan` trước khi commit; theo dõi ở lượt sau, không chặn push.

Chưa push: dừng trước bước push theo yêu cầu.

Tin nhắn Rin chép sang ChatGPT:

```
Review lượt 2 TCLOG (commit af91745): Cần sửa, chỉ còn R2. Đọc mục "Lượt 2" trong D:\Java\Project\SwineFarm\docs\automation\handoff\REVIEW_TCLOG_N1_N5.md.
1. R2: TCLOG_026 thêm nguyên văn chuỗi 1 và chuỗi 2 của Testcases (dòng TCLOG_026, cột G) vào dữ liệu, chạy ở UI (bước 2–5) và Request 1, 2 (bước 9–10) nguyên văn; bỏ tag partial. Đây là dữ liệu kiểm thử đã chốt, chạy trên web test của dự án.
2. Nhỏ: chuyển 3 hàm public mới của LayoutPage lên trên mục Locator.
3. R5: sau khi Rin chép .env mới sang SwineFarm-review, trả dữ liệu 30/31 ký tự của TCLOG_013 về đúng sheet và chạy secretScan.
Xong: chạy -PincludeTags=TCLOG, :tests:secretScan đạt, cập nhật "Đã xử lý review" trong TCLOG_N2_N5.md, commit trên tclog-n2-n5 và báo hash.
```

## Lượt 1 — commit `f48cbff`

Cập nhật 02/12/2026 16:15 theo quyết định của Rin: TCLOG_005 viết lại (tên đăng nhập phân biệt hoa thường), bỏ TCLOG_031 cũ (vào lại đường dẫn đã mở là hợp lệ; TCLOG_032 cũ thành TCLOG_031), tài khoản Farm Manager, Pigpro, Operator đổi mật khẩu mạnh, 017, 021, 029, 030 đã có ticket. Testcases và Review UI v2 đã sửa (`requirements/CHANGELOG.md`). Mã TC trong bảng dưới là mã của code `f48cbff` (TCLOG_031, 032 theo mã cũ) trừ khi ghi khác.

Phạm vi: toàn bộ `LoginSessionTest` (32 TC), `LoginPage`, `LoginBrowserProfile`, `SessionResponseSpec`, `LoginResponseSpec.hasInternalError`, `LoginNegativeData`, `.env.example`. Đối chiếu từng TC với `Testcases!A41:I73` (đọc lúc 15:20 ngày 02/12/2026) và bàn giao `TCLOG_N1.md`, `TCLOG_N2_N5.md`.

## Kết quả chạy

Lần 1: ChatGPT (`TCLOG_N2_N5.md`, nền `282156a`, gồm lượt bổ sung 13:56). Lần 2: review chạy lại trên `f48cbff`, 02/12/2026 15:12, headless, `-PincludeTags=TCLOG -PSF_TRACE=false` (3 phút 16 giây): 29 TC chạy, 18 Pass, 10 Fail, 1 Skip; 018, 019, 032 có tag `manual` nên không chạy. Hai lần khớp nhau ở mọi TC, lỗi đều cùng bước, cùng giá trị đo, nên không phải flaky; chưa chạy lần 3.

| TC_ID | Lần 1 | Lần 2 | Ghi chú |
|---|---|---|---|
| 002–004, 007–009, 011–015, 020, 022–025, 027, 028 | Pass | Pass | 027, 028: bàn phím thật ở bước 4–5 kiểm tay |
| 001 | Fail | Fail | Bước 1: Console có lỗi ngay khi mở `/login` (ChatGPT ghi: tài nguyên trả 404); các bước 2–8 đạt |
| 005 | Fail | Fail | Bước 4: `POST /api/auth/login` trả 401 với Username viết HOA có khoảng trắng; bước 6: API trả 401 với Username viết HOA |
| 006 | Fail | Fail | Bước 5: nền cả 2 ô `#F9FAFB`, sheet `#FEF2F2`; các bước 4, 6–11 đạt |
| 016 | Fail | Fail | Bước 4, 7: không có "Invalid username or password." (ChatGPT ghi: web hiện "Username and password are required.") |
| 017 | Fail | Fail | Bước 5: thẻ tài khoản ghi "Biosecurity Officer", sheet "System Admin"; các bước 1–4, 6–10 đạt |
| 021 | Fail | Fail | Bước 3, 4: mở `/login` khi còn phiên vẫn ở `/login`, form hiện, token còn |
| 026 | Fail | Fail | Bước 1: lỗi Console như 001. Nhánh 300 ký tự đạt; nhánh SQL, script chưa có (R2) |
| 029, 030 | Fail | Fail | Bước 9: như 021; ChatGPT đã kiểm bước 10–11 đạt khi tự mở Dashboard |
| 031 | Fail | Fail | Bước 2, 5: sau đăng nhập quay lại `/events`, `/users`, sheet là `/` |
| 010 | Blocked | Skip | Thiếu 2 tài khoản Operator mật khẩu 8 và 32 ký tự (`SF_OP8_*`, `SF_OP32_*`) |
| 018, 019 | Blocked | Không chạy | Cần xác nhận TTL 14 ngày, máy không ngủ (018); dev rút ngắn TTL (019) |
| 032 | Pass phần tự động | Không chạy | Tag `manual` (R12) |

Secret scan sau lượt 2: code, `reports/`, kết quả test đạt. Bước quét chỉ báo dòng R5 của chính file review này (chép chuỗi dữ liệu sheet chứa mật khẩu); đã sửa, quét lại đạt.

### Lần 3: chạy lại các TC lỗi, nguyên nhân cụ thể (02/12/2026 16:00)

Chạy ở worktree riêng `D:\Java\Project\SwineFarm-claude` tại `f48cbff`, headless, có trace (đã che mật khẩu, kiểm trong trace thấy `********`). Kết quả khớp lần 1, 2. Nguyên nhân lấy từ thông báo assertion và trace.

| TC (mã cũ) | Kết quả | Nguyên nhân cụ thể | Ảnh hưởng bảo mật | Hướng xử lý |
|---|---|---|---|---|
| 001, 026 (bước 1) | Fail | Console có đúng 1 lỗi khi mở `/login`: `GET /favicon.ico` trả 404 ("Failed to load resource: the server responded with a status of 404"). Web chưa có file icon tab. Các bước khác của 001 đạt; 026 còn 1 dòng Console 401 của chính request đăng nhập bị từ chối (trình duyệt tự ghi, không phải lỗi JavaScript). | Không | Có thể bỏ qua; nếu bỏ qua thì sửa Expected bước 1 của 001, 026 cho phép lỗi tải `favicon.ico` |
| 005 | Fail (theo TC cũ) | Web từ chối Username viết HOA: UI bước 4 trả 401, API bước 6 trả 401. Đúng với requirement mới (phân biệt hoa thường) | Không | TC đã viết lại; code cần viết lại (R15) |
| 006 | Fail | Sai mật khẩu: viền 2 ô đỏ và chữ lỗi `#E7000B` đúng, nhưng nền 2 ô vẫn `#F9FAFB` (xám nhạt như lúc bình thường), sheet `#FEF2F2` (hồng nhạt) | Không | Có thể bỏ qua (chỉ là màu nền) |
| 016 | Fail | Ô chỉ có khoảng trắng (Password 8 khoảng trắng; hoặc Username 3 khoảng trắng): web vẫn gửi đăng nhập và hiện dòng đỏ "Username and password are required." (coi như ô trống), viền đỏ có; sheet chốt phải hiện "Invalid username or password." như đăng nhập sai | Không: chỉ khác chữ thông báo, không lộ tài khoản có tồn tại hay không | Có thể bỏ qua; nếu bỏ qua thì sửa Expected bước 4, 7 theo chữ web đang hiện |
| 017 | Fail | Bước 5: thẻ tài khoản ghi nhóm "Biosecurity Officer" cho tài khoản System Admin; giữ phiên qua F5, tab mới, đóng/mở trình duyệt đều đạt | Cần dev xác nhận chỉ sai nhãn hay sai quyền | Rin đã log ticket |
| 021, 029, 030 | Fail | Đã đăng nhập mà mở `/login` (cùng tab, tab mới): web vẫn hiện form đăng nhập, không về Dashboard; token còn nguyên, phiên không mất | Thấp | Rin đã log ticket |
| 031 (cũ) | Fail (theo TC cũ) | Sau đăng nhập web vào lại `/events`, `/users` đã mở trước đó | Không: Rin xác nhận hợp lệ | Đã bỏ TC; code cần xóa (R16) |
| 010 | Skip | `Bỏ qua: thiếu biến cấu hình SF_OP8_USER`. Test cần 2 cặp biến `SF_OP8_USER`/`SF_OP8_PASS` (mật khẩu đúng 8 ký tự) và `SF_OP32_USER`/`SF_OP32_PASS` (đúng 32 ký tự); operator2@cpf.co.th vừa thêm chưa nằm ở các biến này | Không | Rin khai báo đúng tên biến (và tạo tài khoản thứ 2 nếu chưa có) |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Bảo mật | `LoginSessionTest.kt:279-287` | TCLOG_008 nhập mật khẩu thật đổi hoa thường đúng 1 chữ. `TraceRedactor` và `secretScan` chỉ tìm đúng nguyên văn `*_PASS`, nên chuỗi gần như mật khẩu thật này nằm nguyên trong trace (tham số `fill`, DOM snapshot, body POST) khi test lỗi, và bước quét không bắt được. | Chạy TCLOG_008 với `SF_TRACE=true` khi web từ chối sai (hoặc làm test lỗi ở bước 7), mở `reports/traces/TCLOG_008.zip`. | Cho `TraceRedactor.formsOf` và `SecretScan` so khớp không phân biệt hoa thường (che, quét mọi dạng khác hoa thường của mật khẩu). Thêm 1 dòng PLAYBOOK. Trước khi sửa: chạy TCLOG_008 với `-PSF_TRACE=false`. |
| R2 | Cao | Logic | `LoginSessionTest.kt:847-870` | TCLOG_026 chỉ automate chuỗi 300 ký tự (bước 6–7) và bước 1, 8, 11. Bước 2–5 (chuỗi `' OR '1'='1' --`, `<script>alert(1)</script>`) và Request 1, 2 (bước 9–10) không có, nhưng test vẫn có thể Pass: test pass sai so với TC. | Đọc hàm: không có dòng nào nhập chuỗi 1, 2 hay gọi Request 1, 2. | Thêm 2 nhánh như nhánh 300 ký tự: nhập vào cả 2 ô, kiểm chuỗi hiện dạng chữ (giá trị ô bằng chuỗi đã nhập), từ chối đúng thông báo, không hộp thoại, không `pageerror`, không token; gọi Request 1, 2 và kiểm 4xx, không token, `hasInternalError` false. Đây là dữ liệu kiểm thử của sheet, không phải tấn công. Bỏ tag `partial`. |
| R3 | Trung bình | Logic | `LoginSessionTest.kt:671`, `753` | TCLOG_022 bước 5 phải truy cập `/events` **trên cùng tab** vừa đăng xuất; `assertProtectedRoute(EventsPage.PATH)` mặc định mở tab mới. | Đọc hàm `TCLOG_022`, tham số mặc định `tab = loginPage.newTab()`. | Gọi `assertProtectedRoute(EventsPage.PATH, loginPage)`. |
| R4 | Trung bình | Logic | `LoginSessionTest.kt:1166`, `623` | TCLOG_020 Request 2 dùng token giả `invalid-session-token`; Data input của sheet là `abc.def.ghi` (dạng JWT 3 phần, máy chủ xử lý khác chuỗi không có dấu chấm). | So hằng số với `Testcases!G60` (dòng mới). | Đặt `INVALID_SESSION_TOKEN = "abc.def.ghi"`. |
| R5 | Trung bình | Logic, dữ liệu | `LoginNegativeData.kt` (`USERNAME_LENGTHS` 30, 31) | TCLOG_013 dùng chuỗi mới cùng độ dài thay chuỗi 30/31 ký tự của sheet, vì chuỗi trong sheet chứa mật khẩu cũ của tài khoản test. Rin đã đổi mật khẩu mạnh cho Farm Manager, Pigpro, Operator (02/12/2026); quét lại với `.env` mới: chuỗi của sheet không còn trùng mật khẩu nào. | So với `Testcases!G53` (dòng mới sau khi xóa dòng trống 45). | Trả `USERNAME_LENGTHS` 30, 31 về đúng chuỗi của sheet, chạy `secretScan` xác nhận. |
| R6 | Trung bình | Luồng | `LoginPage.kt:298-302`, `370-396`, `463-477` | `LoginPage` gánh việc của page khác: nút ≡ và sidebar trên mobile (`openMobileMenu`, `mobileMenuVisible`, `isMobileSidebarVisible`, `mobileSidebarOverlaysContent`), bảng event (`eventTableVisible`), link Dashboard (`clickDashboardIfStillAuthenticated`), thông báo hết phiên. File 590 dòng, khó dùng lại cho module NAV, UXUI mobile. | Đọc file. | Chuyển sidebar, nút ≡, link menu sang `NavBarPage`; nút ≡ ở header sang `LayoutPage`; bảng event sang `EventsPage`. Test tạo page object theo tab: `NavBarPage(tab)`, bỏ `navigation()`, `layout()` trong `LoginPage`. |
| R7 | Trung bình | Luồng | `LoginSessionTest.kt:500-504`, `794-800`, `1041-1054`; `LoginPage.kt:451-461` | 2 bộ hàm song song cho cùng việc "bấm Sign In rồi kiểm vào Dashboard trong 10 giây": `submitDashboard`/`assertDashboard` (chỉ tab chính) và `signInOn` + `clickLoginAndWait` + `authenticatedAt` (theo tab). | Đọc các hàm. | Giữ 1 hàm theo tab, ví dụ `assertSignedIn(tab, step, started)`, gom đủ kiểm tra của `assertDashboard` (path, chuông, sidebar, không còn form, không còn thông báo lỗi). |
| R8 | Trung bình | Luồng | `LoginBrowserProfile.kt:15-33` | Tự dựng lại option trình duyệt (headless, slowMo, channel, viewport, locale, timezone, HTTPS) thay vì dùng `BrowserConfig`; đã lệch: thiếu `CHROMIUM_ARGS`. Sửa cấu hình ở `BrowserConfig` sẽ không áp cho TCLOG_017. | So với `BrowserConfig.launchOptions`, `contextOptions`. | Thêm `BrowserConfig.persistentContextOptions(profile)` dùng chung phần option, `LoginBrowserProfile` chỉ giữ thư mục hồ sơ. |
| R9 | Thấp | Luồng | `LoginPage.kt:417-449` | Cờ `protectedUiWatcherInstalled` gắn với instance `LoginPage`, không gắn với tab. `loginPage` (tab = null) theo tab hiện tại của session; nếu tab đổi, watcher không cài lại, `didShowProtectedUi()` đọc biến chưa có và trả true (báo lỗi giả). Hiện chưa xảy ra vì các test không đổi tab hiện tại. | Gọi `watchProtectedUi()` rồi `switchToTab(1)` và gọi lại. | Lưu cờ theo `Page` (ví dụ map `Page → Boolean`) hoặc tạo `LoginPage(tab)` cố định cho mỗi tab. |
| R10 | Thấp | Logic | `LoginSessionTest.kt:635` | TCLOG_021 bước 1 là "bấm mục sidebar AI Events"; code mở URL `/events`. | Đọc hàm. | `navBar.clickMenu(EVENTS_MENU)` như TCLOG_017. |
| R11 | Thấp | Logic | `LoginSessionTest.kt:535`, `547` | TCLOG_017 bước 5 "thẻ tài khoản hiện đúng tài khoản System Admin": chỉ so nhóm quyền, không so họ tên. | Đọc hàm. | So thêm họ tên với `userDirectory().find(admin.username)` như `assertAdminAccountCard`. |
| R12 | Thấp | Quy ước | `LoginSessionTest.kt:849`, `904` | Tag không thống nhất: TCLOG_026 dùng tag mới `partial`; TCLOG_032 cũ (nay là TCLOG_031) gắn `manual` nên bước 7 (đã automate) không chạy trong lượt thường. | `-PincludeTags=TCLOG` không chạy TCLOG_032. | `manual` chỉ cho TC cần người hoặc cấu hình đặc biệt mới chạy được (018, 019). TC có bước kiểm tay: bỏ `manual`, ghi bước tay trong `@DisplayName`/bàn giao. Ghi quy ước tag vào `AGENTS.md` nếu Rin đồng ý. |
| R13 | Thấp | Logic | `LoginPage.kt:121-125` | TCLOG_001 bước 1 "nền trang màu tối" chỉ lấy 1 pixel tại (4, 4). | — | Lấy vài điểm ngoài thẻ (4 góc, giữa mép trái/phải), yêu cầu tất cả tối. |
| R15 | Trung bình | Logic | `LoginSessionTest.kt:154-177` | TCLOG_005 trên sheet đã viết lại (Rin 02/12/2026): tên đăng nhập phân biệt hoa thường. Code còn kiểm requirement cũ (Username HOA có khoảng trắng phải đăng nhập được, API trả 200). | Đọc `Testcases!A45:I45`. | Viết lại theo sheet: nhập Username HOA (không khoảng trắng) và mật khẩu đúng, bấm Sign In: từ chối như sai mật khẩu (`assertRejected`), không cpf_token; API với Username HOA trả 4xx cùng mã với sai mật khẩu, không token; sửa Username về chữ thường, bấm Sign In: vào `/` trong 10 giây. Bỏ phần kiểm thẻ tài khoản. |
| R16 | Trung bình | Logic | `LoginSessionTest.kt:718-747`, `900-911` | TCLOG_031 cũ đã bỏ khỏi sheet (vào lại đường dẫn đã mở là hợp lệ); công thức sheet tự đánh lại TCLOG_032 cũ thành TCLOG_031. | Đọc `Testcases!A69:A71`. | Xóa hàm `TCLOG_031` cũ; đổi hàm, `@Tag`, `@DisplayName` của `TCLOG_032` thành `TCLOG_031`. |
| R14 | Thấp | Trình bày | nhiều chỗ | 2 dòng trống liền (`LoginPage.kt:296-297`; `LoginSessionTest.kt:270-271`, `512-513`, `810-811`); tên đầy đủ `kotlin.math.abs` (`LoginPage.kt:328`, đã import `abs`), `java.time.Duration` (`LoginSessionTest.kt:562`); điều kiện `minutes in 1..(Long.MAX_VALUE / 60_000 - 1)` thừa (`:582`); comment `.env.example` không dấu. | — | Dọn khi sửa các mục trên. |

Điểm làm tốt, giữ nguyên:
- Bảo mật: `inspectLoginTraffic` chỉ trả cờ, không giữ URL, body, header; token so bằng `assertTrue(a == b)` để không in giá trị; `rejectedDetail` ẩn detail chưa xác minh; `fillPassword`, `passwordMatches`, `browserStorageContains` bọc lỗi Playwright; hồ sơ trình duyệt tạm bị xóa sau TCLOG_017.
- Luồng: `assertAll` lồng để TC nhiều nhánh chạy hết các bước sau khi 1 bước lỗi (005, 006, 016, 021, 029–031); TC cần dữ liệu hay cấu hình đặc biệt dùng `assumeTrue` với lý do "Blocked" rõ ràng (007, 010, 013, 014, 018, 019).
- TCLOG_001–007 (N1) khớp đủ bước và Expected của sheet sau lượt rà chất lượng.

## Phân loại TC lỗi

| TC_ID | Phân loại của ChatGPT | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| 001, 026 (bước 1) | Fail ở bước 1 | Lỗi sản phẩm (nhẹ) | `favicon.ico` trả 404, Console ghi lỗi đỏ khi mở `/login`; không ảnh hưởng bảo mật |
| 005 | Lỗi sản phẩm (401) | Không phải lỗi: requirement đổi | Tên đăng nhập phân biệt hoa thường (Rin 02/12/2026); TC viết lại, code sửa theo R15 |
| 006 | Lỗi sản phẩm | Lỗi sản phẩm (nhẹ) | Nền ô lỗi giữ `#F9FAFB`, không đổi sang `#FEF2F2`; viền, chữ lỗi đạt; không ảnh hưởng bảo mật |
| 016 | Lỗi sản phẩm | Lỗi sản phẩm (nhẹ) | Ô chỉ có khoảng trắng hiện "Username and password are required." thay "Invalid username or password."; không ảnh hưởng bảo mật |
| 017 | Cần so quyền với nhãn | Lỗi sản phẩm hoặc dữ liệu, đã có ticket | Thẻ tài khoản hiện nhóm "Biosecurity Officer" cho System Admin (cùng hiện tượng TCUXUI_010) |
| 021, 029, 030 | Lỗi sản phẩm | Lỗi sản phẩm, đã có ticket | `/login` khi còn phiên không chuyển về Dashboard |
| 031 (cũ) | Lỗi sản phẩm | Không phải lỗi: hành vi hợp lệ | Rin xác nhận vào lại đường dẫn đã mở là đúng; TC đã bỏ, code xóa theo R16 |
| 010 | Blocked | Lỗi dữ liệu (Blocked) | Thiếu biến `SF_OP8_*`, `SF_OP32_*` trong `.env` |
| 018, 019 | Blocked | Lỗi môi trường (Blocked) | Cần xác nhận, cấu hình của dev |

Các lỗi sản phẩm trên không phụ thuộc R1–R14; sửa code theo review không làm đổi kết quả của chúng.

## Đề xuất thêm vào PLAYBOOK
- Mật khẩu biến đổi từ mật khẩu thật (đổi hoa thường, thêm ký tự) cũng là bí mật: che và quét không phân biệt hoa thường (R1).
- Màu nền dạng gradient: đo pixel đã render ở nhiều điểm ngoài thẻ, không dùng `background-color` (đề xuất của ChatGPT, kèm R13).

## Việc tiếp theo cho ChatGPT
Tin nhắn Rin chép sang ChatGPT:

```
Review TCLOG_N1–N5 (commit f48cbff): Cần sửa. Đọc D:\Java\Project\SwineFarm\docs\automation\handoff\REVIEW_TCLOG_N1_N5.md. Làm trên nhánh tclog-n2-n5, theo thứ tự:
1. R1 (bảo mật): TraceRedactor và SecretScan so khớp không phân biệt hoa thường; tới lúc đó chạy TCLOG_008 với -PSF_TRACE=false.
2. R2: thêm nhánh chuỗi 1, 2 và Request 1, 2 cho TCLOG_026, bỏ tag partial.
3. R3, R4, R10, R11: sửa bước lệch sheet ở TCLOG_022, 020, 021, 017.
4. R6–R9: chuyển hàm sidebar, nút ≡, bảng event ra NavBarPage, LayoutPage, EventsPage; gộp 2 bộ hàm đăng nhập vào 1 hàm theo tab; LoginBrowserProfile dùng option của BrowserConfig; cờ watcher theo tab.
5. R15, R16 (requirement mới 02/12): viết lại TCLOG_005 theo Testcases!A45:I45 (Username HOA bị từ chối, API 4xx, sửa về chữ thường thì vào /); xóa TCLOG_031 cũ, đổi TCLOG_032 thành TCLOG_031.
6. R5: trả dữ liệu 30/31 ký tự của TCLOG_013 về đúng sheet (mật khẩu tài khoản test đã đổi). Rin chép .env mới sang worktree SwineFarm-review trước lượt chạy kiểm.
7. R12–R14: tag, đo nền nhiều điểm, dọn trình bày.
Xong: chạy -PincludeTags=TCLOG, :tests:secretScan đạt, ghi mục "Đã xử lý review" trong TCLOG_N2_N5.md, commit trên tclog-n2-n5 (message không nhắc AI, không đại từ nhân xưng) và báo hash.
```

## Lượt 3 — commit `1cd04e3` (02/12/2026 17:51 ICT)

**Kết luận: Cần sửa.** R2 còn mở ở mức Cao do phạm vi tự động của TCLOG_026 chưa khớp Testcases. R5, bố trí hàm trong `LayoutPage` và R17 đã được xử lý.

### Phạm vi và lệnh kiểm chứng

Dùng worktree `SwineFarm-claude` tại `1cd04e3`. Đọc lại Testcases online, xác nhận header ở A29 và đủ 31 ca trong `Testcases!A41:I71`. Đối chiếu dữ liệu, thao tác, Expected, tên hàm, tag loại ca và hệ điều hành. Kiểm tra diff từ `af91745` và đường gọi của test, page object, cấu hình trình duyệt và teardown.

- `gradlew.bat :tests:compileTestKotlin --offline` đạt.
- `gradlew.bat :tests:test -PincludeTags=TCLOG -PSF_TRACE=false -PSF_RECORD_VIDEO=false -PSF_HEADLESS=true --offline` chạy 29 ca. Kết quả **20 Pass · 8 Fail · 1 Skip**. Hai ca có tag `manual` được loại khỏi lượt thường.
- Hai lượt chạy lại riêng tám ca Fail đều ra cùng danh sách 8 Fail.
- `gradlew.bat :tests:secretScan` trên ứng viên báo **Secret scan: đạt** với 4 khóa. Ba test `SecretCaseMatchingTest` đều Pass.

### Kết quả chạy và phân loại

| TC_ID | Kết quả | Bằng chứng | Ảnh hưởng bảo mật |
|---|---|---|---|
| 002–005, 007–009, 011–015, 020, 022–025 | Pass | TCLOG_005 đạt yêu cầu phân biệt hoa thường. TCLOG_008 chạy với trace tắt. TCLOG_013 dùng đúng dữ liệu Testcases. TCLOG_025 chạy trên web test, HTTPS cần xác nhận trên web chính thức. | TCLOG_022 trả 200 với token cũ sau đăng xuất theo Expected hiện tại. |
| 027, 028, 031 | Pass phần tự động | Chromium Android, WebKit iOS và bước 7 kiểm `autocomplete`. Bàn phím thật và chức năng lưu/điền lại của Chrome thuộc phần kiểm tay. | Không ghi nhận lỗi. |
| 001, 026 | Fail bước 1 | Console báo lỗi ngay khi mở trang. Lượt 2 đã xác định `GET /favicon.ico` trả 404. TCLOG_026 đạt các nhánh đã tự động, còn thiếu phạm vi R2. | Không đối với lỗi favicon. Còn thiếu kiểm chứng cho các nhánh R2. |
| 006 | Fail bước 5 | Nền cả hai ô lỗi là `#F9FAFB`, Expected `#FEF2F2`. | Không. |
| 016 | Fail bước 4 và 7 | Thiếu `Invalid username or password.` ở hai nhánh chỉ nhập khoảng trắng. Lượt 2 quan sát web hiện `Username and password are required.`. | Không. |
| 017 | Fail bước 5 | Thẻ tài khoản hiện `Admin User` và `Biosecurity Officer`. User Management trả họ tên `System Administrator`, Expected nhóm quyền `System Admin`. | Cần dev xác nhận quyền thực tế. |
| 021, 029, 030 | Fail | Khi còn phiên, mở `/login` vẫn hiện form tại `/login` và còn token. 021 lỗi bước 3–4 ở cả hai tab. 029 và 030 lỗi bước 9. | Thấp, lệch điều hướng khi phiên đang hiệu lực. |
| 010 | Skip | Thiếu cấu hình `SF_OP8_USER`. Cần hai cặp tài khoản Operator ở biên 8 và 32 ký tự. | Không. |
| 018, 019 | Chưa chạy | Tag `manual`, cần mốc 60 phút hoặc dev hỗ trợ điều chỉnh TTL. | Chưa kiểm chứng. |

### Đối chiếu yêu cầu và chất lượng code

| Mục | Mức | Kết quả |
|---|---|---|
| R2 | Cao, còn mở | `LoginSessionTest.kt:813–857` giữ `partial`. TCLOG_026 chưa có bước 2–5 và Request 1–2 nguyên văn từ `Testcases!A66:I66`. Giữ nguyên phần đã tự động và ghi rõ thiếu phạm vi. |
| R5 | Đã xử lý | `LoginNegativeData.USERNAME_LENGTHS` khớp nguyên văn toàn bộ bốn giá trị trong `Testcases!G53`. TCLOG_013 xác minh tài khoản mẫu hợp lệ chưa tồn tại, kiểm đúng một POST ở biên 6/30 ký tự và Pass. |
| Bố trí `LayoutPage` | Đã xử lý | Ba hàm public `openMobileMenu`, `mobileMenuVisible`, `sessionExpiredNoticeVisible` đều nằm trước mục Locator. Diff chỉ đổi vị trí mục. |
| R17 | Đã xử lý | `LoginSessionTest` tắt artifact hình ảnh qua `BaseTest.captureVisualArtifacts`. Cờ áp dụng cho context chính, context bổ sung và ảnh screencast trong trace. Persistent profile không ghi video. Các module khác giữ mặc định hiện có. Trace dạng chữ vẫn qua `TraceRedactor`. Smoke TCLOG_001 với hai cờ trace/video bật tạo trace mới với 1 mục dữ liệu chữ, 0 khung screencast, 0 video mới |

Các thay đổi không lặp lại locator hay luồng đăng nhập. Lệnh gọi Playwright nằm ở page object hoặc lớp hạ tầng. Kiểm tra diff và compile xác nhận các nơi gọi dùng chung cùng một cờ artifact.

### Việc còn chờ quyết định

- Chốt phạm vi tự động của TCLOG_026 trước khi kết luận Đạt và push.
- Chốt Expected cho 001/026 (favicon), 006 (màu nền) và 016 (thông báo với khoảng trắng), quy tắc cắt khoảng trắng của Username và đích đăng nhập lại ở TCLOG_019 bước 7.
- Bổ sung thông tin hai tài khoản Operator để chạy TCLOG_010.
