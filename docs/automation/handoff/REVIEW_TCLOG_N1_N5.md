# Review TCLOG_N1–N5 (TCLOG_001–032)
Commit: `f48cbff` (nhánh `tclog-n2-n5`) · Ngày: 02/12/2026 · Kết luận: **Cần sửa**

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

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Bảo mật | `LoginSessionTest.kt:279-287` | TCLOG_008 nhập mật khẩu thật đổi hoa thường đúng 1 chữ. `TraceRedactor` và `secretScan` chỉ tìm đúng nguyên văn `*_PASS`, nên chuỗi gần như mật khẩu thật này nằm nguyên trong trace (tham số `fill`, DOM snapshot, body POST) khi test lỗi, và bước quét không bắt được. | Chạy TCLOG_008 với `SF_TRACE=true` khi web từ chối sai (hoặc làm test lỗi ở bước 7), mở `reports/traces/TCLOG_008.zip`. | Cho `TraceRedactor.formsOf` và `SecretScan` so khớp không phân biệt hoa thường (che, quét mọi dạng khác hoa thường của mật khẩu). Thêm 1 dòng PLAYBOOK. Trước khi sửa: chạy TCLOG_008 với `-PSF_TRACE=false`. |
| R2 | Cao | Logic | `LoginSessionTest.kt:847-870` | TCLOG_026 chỉ automate chuỗi 300 ký tự (bước 6–7) và bước 1, 8, 11. Bước 2–5 (chuỗi `' OR '1'='1' --`, `<script>alert(1)</script>`) và Request 1, 2 (bước 9–10) không có, nhưng test vẫn có thể Pass: test pass sai so với TC. | Đọc hàm: không có dòng nào nhập chuỗi 1, 2 hay gọi Request 1, 2. | Thêm 2 nhánh như nhánh 300 ký tự: nhập vào cả 2 ô, kiểm chuỗi hiện dạng chữ (giá trị ô bằng chuỗi đã nhập), từ chối đúng thông báo, không hộp thoại, không `pageerror`, không token; gọi Request 1, 2 và kiểm 4xx, không token, `hasInternalError` false. Đây là dữ liệu kiểm thử của sheet, không phải tấn công. Bỏ tag `partial`. |
| R3 | Trung bình | Logic | `LoginSessionTest.kt:671`, `753` | TCLOG_022 bước 5 phải truy cập `/events` **trên cùng tab** vừa đăng xuất; `assertProtectedRoute(EventsPage.PATH)` mặc định mở tab mới. | Đọc hàm `TCLOG_022`, tham số mặc định `tab = loginPage.newTab()`. | Gọi `assertProtectedRoute(EventsPage.PATH, loginPage)`. |
| R4 | Trung bình | Logic | `LoginSessionTest.kt:1166`, `623` | TCLOG_020 Request 2 dùng token giả `invalid-session-token`; Data input của sheet là `abc.def.ghi` (dạng JWT 3 phần, máy chủ xử lý khác chuỗi không có dấu chấm). | So hằng số với `Testcases!G61`. | Đặt `INVALID_SESSION_TOKEN = "abc.def.ghi"`. |
| R5 | Trung bình | Logic, dữ liệu | `LoginNegativeData.kt` (`USERNAME_LENGTHS` 30, 31) | TCLOG_013 dùng chuỗi mới cùng độ dài thay chuỗi 30/31 ký tự của sheet, vì chuỗi trong sheet chứa mật khẩu thật của tài khoản test (`secretScan` báo; lượt review này cũng bị báo khi chép chuỗi đó). Dữ liệu lệch nguồn chốt, và cho thấy mật khẩu của 3 tài khoản Farm Manager, Pigpro, Operator rất yếu. | So với `Testcases!G54`. | Giữ tạm, ghi lý do vào `TCLOG_N2_N5.md` (đã ghi). Báo Rin: đặt mật khẩu mạnh cho tài khoản test (`TRANG_THAI.md` mục 7.3), rồi trả dữ liệu về đúng sheet; hoặc Rin chốt sửa Data input trên sheet. |
| R6 | Trung bình | Luồng | `LoginPage.kt:298-302`, `370-396`, `463-477` | `LoginPage` gánh việc của page khác: nút ≡ và sidebar trên mobile (`openMobileMenu`, `mobileMenuVisible`, `isMobileSidebarVisible`, `mobileSidebarOverlaysContent`), bảng event (`eventTableVisible`), link Dashboard (`clickDashboardIfStillAuthenticated`), thông báo hết phiên. File 590 dòng, khó dùng lại cho module NAV, UXUI mobile. | Đọc file. | Chuyển sidebar, nút ≡, link menu sang `NavBarPage`; nút ≡ ở header sang `LayoutPage`; bảng event sang `EventsPage`. Test tạo page object theo tab: `NavBarPage(tab)`, bỏ `navigation()`, `layout()` trong `LoginPage`. |
| R7 | Trung bình | Luồng | `LoginSessionTest.kt:500-504`, `794-800`, `1041-1054`; `LoginPage.kt:451-461` | 2 bộ hàm song song cho cùng việc "bấm Sign In rồi kiểm vào Dashboard trong 10 giây": `submitDashboard`/`assertDashboard` (chỉ tab chính) và `signInOn` + `clickLoginAndWait` + `authenticatedAt` (theo tab). | Đọc các hàm. | Giữ 1 hàm theo tab, ví dụ `assertSignedIn(tab, step, started)`, gom đủ kiểm tra của `assertDashboard` (path, chuông, sidebar, không còn form, không còn thông báo lỗi). |
| R8 | Trung bình | Luồng | `LoginBrowserProfile.kt:15-33` | Tự dựng lại option trình duyệt (headless, slowMo, channel, viewport, locale, timezone, HTTPS) thay vì dùng `BrowserConfig`; đã lệch: thiếu `CHROMIUM_ARGS`. Sửa cấu hình ở `BrowserConfig` sẽ không áp cho TCLOG_017. | So với `BrowserConfig.launchOptions`, `contextOptions`. | Thêm `BrowserConfig.persistentContextOptions(profile)` dùng chung phần option, `LoginBrowserProfile` chỉ giữ thư mục hồ sơ. |
| R9 | Thấp | Luồng | `LoginPage.kt:417-449` | Cờ `protectedUiWatcherInstalled` gắn với instance `LoginPage`, không gắn với tab. `loginPage` (tab = null) theo tab hiện tại của session; nếu tab đổi, watcher không cài lại, `didShowProtectedUi()` đọc biến chưa có và trả true (báo lỗi giả). Hiện chưa xảy ra vì các test không đổi tab hiện tại. | Gọi `watchProtectedUi()` rồi `switchToTab(1)` và gọi lại. | Lưu cờ theo `Page` (ví dụ map `Page → Boolean`) hoặc tạo `LoginPage(tab)` cố định cho mỗi tab. |
| R10 | Thấp | Logic | `LoginSessionTest.kt:635` | TCLOG_021 bước 1 là "bấm mục sidebar AI Events"; code mở URL `/events`. | Đọc hàm. | `navBar.clickMenu(EVENTS_MENU)` như TCLOG_017. |
| R11 | Thấp | Logic | `LoginSessionTest.kt:535`, `547` | TCLOG_017 bước 5 "thẻ tài khoản hiện đúng tài khoản System Admin": chỉ so nhóm quyền, không so họ tên. | Đọc hàm. | So thêm họ tên với `userDirectory().find(admin.username)` như `assertAdminAccountCard`. |
| R12 | Thấp | Quy ước | `LoginSessionTest.kt:849`, `904` | Tag không thống nhất: TCLOG_026 dùng tag mới `partial`; TCLOG_032 gắn `manual` nên bước 7 (đã automate) không chạy trong lượt thường. | `-PincludeTags=TCLOG` không chạy TCLOG_032. | `manual` chỉ cho TC cần người hoặc cấu hình đặc biệt mới chạy được (018, 019). TC có bước kiểm tay: bỏ `manual`, ghi bước tay trong `@DisplayName`/bàn giao. Ghi quy ước tag vào `AGENTS.md` nếu Rin đồng ý. |
| R13 | Thấp | Logic | `LoginPage.kt:121-125` | TCLOG_001 bước 1 "nền trang màu tối" chỉ lấy 1 pixel tại (4, 4). | — | Lấy vài điểm ngoài thẻ (4 góc, giữa mép trái/phải), yêu cầu tất cả tối. |
| R14 | Thấp | Trình bày | nhiều chỗ | 2 dòng trống liền (`LoginPage.kt:296-297`; `LoginSessionTest.kt:270-271`, `512-513`, `810-811`); tên đầy đủ `kotlin.math.abs` (`LoginPage.kt:328`, đã import `abs`), `java.time.Duration` (`LoginSessionTest.kt:562`); TCLOG_031 đặt giữa 024 và 025; điều kiện `minutes in 1..(Long.MAX_VALUE / 60_000 - 1)` thừa (`:582`); comment `.env.example` không dấu. | — | Dọn khi sửa các mục trên. |

Điểm làm tốt, giữ nguyên:
- Bảo mật: `inspectLoginTraffic` chỉ trả cờ, không giữ URL, body, header; token so bằng `assertTrue(a == b)` để không in giá trị; `rejectedDetail` ẩn detail chưa xác minh; `fillPassword`, `passwordMatches`, `browserStorageContains` bọc lỗi Playwright; hồ sơ trình duyệt tạm bị xóa sau TCLOG_017.
- Luồng: `assertAll` lồng để TC nhiều nhánh chạy hết các bước sau khi 1 bước lỗi (005, 006, 016, 021, 029–031); TC cần dữ liệu hay cấu hình đặc biệt dùng `assumeTrue` với lý do "Blocked" rõ ràng (007, 010, 013, 014, 018, 019).
- TCLOG_001–007 (N1) khớp đủ bước và Expected của sheet sau lượt rà chất lượng.

## Phân loại TC lỗi

| TC_ID | Phân loại của ChatGPT | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| 001, 026 (bước 1) | Fail ở bước 1 | Lỗi sản phẩm | Console đỏ khi mở `/login`, trước mọi thao tác; cần dev xem tài nguyên 404 |
| 005 | Lỗi sản phẩm (401) | Lỗi sản phẩm | API không chuẩn hóa hoa thường, khoảng trắng của Username (LOG-LOGIN đã chốt) |
| 006 | Lỗi sản phẩm | Lỗi sản phẩm | Nền ô lỗi không đổi sang `#FEF2F2`; viền, chữ lỗi đạt |
| 016 | Lỗi sản phẩm | Lỗi sản phẩm | Thông báo khác sheet cho ô chỉ có khoảng trắng |
| 017 | Cần so quyền với nhãn | Lỗi sản phẩm hoặc dữ liệu | Cùng hiện tượng TCUXUI_010: thẻ tài khoản hiện nhóm quyền "Biosecurity Officer" cho tài khoản System Admin |
| 021, 029, 030 | Lỗi sản phẩm | Lỗi sản phẩm | `/login` khi còn phiên không chuyển về Dashboard |
| 031 | Lỗi sản phẩm | Lỗi sản phẩm | Web quay lại đường dẫn đã mở trước đăng nhập, sheet chốt vào `/` |
| 010 | Blocked | Lỗi dữ liệu (Blocked) | Chưa có tài khoản; Rin tạo khi được nhờ |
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
5. R12–R14: tag, đo nền nhiều điểm, dọn trình bày.
R5 giữ nguyên dữ liệu đã đổi, chờ Rin đặt mật khẩu mạnh.
Xong: chạy -PincludeTags=TCLOG, :tests:secretScan đạt, ghi mục "Đã xử lý review" trong TCLOG_N2_N5.md, commit trên tclog-n2-n5 (message không nhắc AI, không đại từ nhân xưng) và báo hash.
```
