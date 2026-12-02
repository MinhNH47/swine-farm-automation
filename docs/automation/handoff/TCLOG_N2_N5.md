# TCLOG_N2_N5 — Login & Session

Ngày 02/12/2026 · Nhánh `tclog-n2-n5` · Nền `9b34629` sau rebase · Worktree `D:\Java\Project\SwineFarm-review`.

## Nguồn và phạm vi

Lúc bàn giao N2–N5, header Testcases ở dòng 29, nhóm Login & Session ở dòng 41–73, dòng 45 trống. Phần bổ sung là `Testcases!A49:I73`, tức TCLOG_008–032. Đọc lại lúc 12:29 ICT, A–I khớp lần đọc đầu.

Các hàm mới nằm cùng package `com.nextrobotics.swinefarm.tests.login` với N1. Android chạy Chromium, iOS chạy WebKit. Tất cả dùng Playwright for Java và JUnit.

| File | Phạm vi |
|---|---|
| `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/login/LoginSessionTest.kt` | Thêm 25 ID, điều chỉnh tag OS theo từng ca, cập nhật phép đo chung và chẩn đoán luồng đăng nhập. |
| `pages/src/main/kotlin/com/nextrobotics/swinefarm/pages/common/LoginPage.kt` | Validation HTML5, theo dõi điều hướng được bảo vệ, tab trong cùng context, quan sát vị trí và request ở dạng cờ, đo bố cục di động. |
| `pages/src/main/kotlin/com/nextrobotics/swinefarm/pages/common/LoginBrowserProfile.kt` | Đóng và mở Chromium bằng cùng hồ sơ; hồ sơ tạm nằm dưới `build/`. |
| `api/src/main/kotlin/com/nextrobotics/swinefarm/api/spec/SessionResponseSpec.kt` | Kiểm cấu trúc phản hồi của API. Gọi endpoint qua `EventApiClient` và `UserApiClient` sẵn có. |
| `api/src/main/kotlin/com/nextrobotics/swinefarm/api/spec/LoginResponseSpec.kt` | Dùng tên trường token đã xác minh và nhận diện dấu hiệu lỗi nội bộ trong phản hồi. |
| `data/src/main/kotlin/com/nextrobotics/swinefarm/data/fixture/LoginNegativeData.kt` | Dữ liệu validation và độ dài. |
| `.env.example` | Thêm biến rỗng cho hai tài khoản Operator của TCLOG_010. |

## Kết quả trên web test trước khi rebase

Các lượt chạy web dưới đây được thực hiện trên nền `50ea3d2`. Sau rebase, các lệnh kiểm tra bàn giao là `:tests:compileTestKotlin` và `:tests:secretScan`.

## Lệnh kiểm chứng

Chạy theo package trên PowerShell:

```powershell
.\gradlew.bat :tests:test --tests "com.nextrobotics.swinefarm.tests.login.*" -PincludeTags=TCLOG -PSF_TRACE=false -PSF_RECORD_VIDEO=false
```

Chạy đầy đủ để đối chiếu định danh 32 ca, giữ hai ca thời hạn phiên ở trạng thái Blocked:

```powershell
.\gradlew.bat :tests:test --tests "*LoginSessionTest" "-PincludeTags=TCLOG,manual" -PSF_SESSION_IDLE_CONFIRMED=false -PSF_SESSION_TTL_CONFIRMED=false -PSF_TRACE=false -PSF_RECORD_VIDEO=false -PSF_HEADLESS=true --offline
```

Kết quả Gradle tại `tests/build/reports/tests/test/index.html`. Test chạy trên web test HTTP. Tên trường token trong JSON phản hồi POST đăng nhập đã xác minh là `token` ở cấp gốc.

## Kết quả các ca mới trong lượt chạy đủ 32 ca

Lượt cuối: 32 ca, 19 Pass, 10 Fail, 3 Skip trong Gradle. Riêng 25 ca mới: 15 Pass trên phạm vi đã chạy, 7 Fail, 3 Blocked.

| TC_ID | Dòng | Kết quả | Bằng chứng hoặc phạm vi |
|---|---:|---|---|
| TCLOG_008 | 49 | Pass | Đổi hoa thường bị từ chối, status khớp mẫu sai mật khẩu, đăng nhập lại bằng mật khẩu đúng. |
| TCLOG_009 | 50 | Pass | Ba biến thể mật khẩu đều bị từ chối ở UI và API. |
| TCLOG_010 | 51 | Blocked | Gradle báo thiếu SF_OP8_USER. Cần hai tài khoản Operator đúng 8/32 ký tự với biến tương ứng trong `.env`. Gradle ghi Skip. |
| TCLOG_011 | 52 | Pass | Hai trường hợp mật khẩu có khoảng trắng ở biên đều bị từ chối. |
| TCLOG_012 | 53 | Pass | Sai định dạng Username bị từ chối bằng thông báo chung. |
| TCLOG_013 | 54 | Pass | Hai biên hợp lệ gửi đúng một POST cho mỗi lần, hai biên ngoài bị từ chối. |
| TCLOG_014 | 55 | Pass | Ký tự sai quy tắc bị từ chối, Username có một dấu chấm hợp lệ gửi đúng một POST. |
| TCLOG_015 | 56 | Pass | Ba tổ hợp ô trống có thông báo HTML5 và không gửi POST. |
| TCLOG_016 | 57 | Fail | Bước 4 mong đợi `Invalid username or password.`. Web hiện `Username and password are required.` với mật khẩu chỉ gồm khoảng trắng. Hai ô không có thông báo validation gốc của trình duyệt. Lỗi sản phẩm. |
| TCLOG_017 | 58 | Fail | Bước 5 hiển thị `Biosecurity Officer` thay vì `System Admin`. Giữ phiên qua F5, tab mới và đóng/mở Chromium đã chạy tới cuối. Cần so quyền cấu hình với nhãn hiển thị. |
| TCLOG_018 | 59 | Blocked | Cần xác nhận TTL 14 ngày và máy test không ngủ trong 60 phút. Gradle ghi Skip. |
| TCLOG_019 | 60 | Blocked | Cần dev rút ngắn TTL và xác nhận chạy riêng. Bước hoàn nguyên 14 ngày do dev xác nhận. Gradle ghi Skip. |
| TCLOG_020 | 61 | Pass | Năm đường dẫn được bảo vệ về /login, API đọc khi thiếu hoặc sai token trả 401. |
| TCLOG_021 | 62 | Fail | Bước 3 mở lại /login khi có token: vẫn ở /login và form hiện. Mong đợi vào /. Lỗi sản phẩm. |
| TCLOG_022 | 63 | Pass | Đăng xuất dọn token phía trình duyệt. API đọc số chưa đọc vẫn trả 200 với token của chính phiên đã dùng, đúng Expected của sheet. |
| TCLOG_023 | 64 | Pass | Đăng xuất từ Camera Management rồi đăng nhập lại vào /. |
| TCLOG_024 | 65 | Pass | Kiểm tra đăng xuất trên các tab cùng context và tab mới. |
| TCLOG_025 | 66 | Pass | Kiểm tra mật khẩu trong cửa sổ quan sát network, Console và browser storage. HTTPS chờ kiểm trên web chính thức. |
| TCLOG_026 | 67 | Fail trên phần đã automate | Nhánh dữ liệu 300 ký tự bị từ chối qua UI/API. Bước 1 có lỗi tải tài nguyên 404 trong Console. Các bước thử chuỗi có khả năng thực thi mã còn ngoài phạm vi automation này. |
| TCLOG_027 | 68 | Pass phần automation | Chromium mô phỏng Android qua dọc/ngang, EN/VI. Bàn phím thật ở bước 4–5 kiểm tay. |
| TCLOG_028 | 69 | Pass phần automation | WebKit mô phỏng iOS qua dọc/ngang, EN/VI. Bàn phím thật ở bước 4–5 kiểm tay. |
| TCLOG_029 | 70 | Fail | Android bước 9 mở /login khi có phiên không vào Dashboard. Bước 10–11 chưa tới trong lượt chạy. |
| TCLOG_030 | 71 | Fail | iOS bước 9 mở /login khi có phiên không vào Dashboard. Bước 10–11 chưa tới trong lượt chạy. |
| TCLOG_031 | 72 | Fail | Bước 2 sau đăng nhập từ /events quay lại /events thay vì /. Nhánh /users chưa tới trong lượt chạy. Lỗi sản phẩm. |
| TCLOG_032 | 73 | Pass phần automation | Đã chạy bước 7, hai input không có `autocomplete="off"`. Hộp Chrome Password Manager và autofill ở bước 3–6 kiểm tay. |

## Kết quả chạy lại N1

TCLOG_002, 003, 004 và 007 Pass. TCLOG_001 gặp lỗi 404 trong Console khi mở trang. TCLOG_005 ở /login, POST trả 401 với Username viết HOA kèm khoảng trắng. TCLOG_006 đo nền ô lỗi ra `#F9FAFB`, Expected `#FEF2F2`. Nền gradient và vị trí nút ngôn ngữ của N1 được đo lại theo DOM thực tế.

## Muốn Claude soi kỹ

- TCLOG_010 cần hai cặp `SF_OP8_USER`/ `SF_OP8_PASS` và `SF_OP32_USER`/ `SF_OP32_PASS`. TCLOG_018 chỉ chạy riêng sau khi xác nhận điều kiện và đặt `SF_SESSION_IDLE_CONFIRMED=true`. TCLOG_019 chạy riêng sau khi dev xác nhận TTL thử, đặt `SF_SESSION_TTL_CONFIRMED=true` và `SF_SESSION_TTL_MINUTES`.
- Rà locator dùng để phát hiện dấu hiệu UI được bảo vệ ở TCLOG_020 và TCLOG_024. Các ca này theo dõi cả thay đổi DOM từ trước khi app chạy và phản hồi API theo yêu cầu của từng ca.
- Kiểm chứng nhóm quyền của tài khoản dùng cho TCLOG_017. Ở các ca nhiều nhánh, bước thất bại có thể chặn các bước UI sau. Ưu tiên chạy lại TCLOG_021, TCLOG_029 và TCLOG_030 sau khi dev sửa chuyển hướng /login khi còn phiên.
- Các biến thể độc lập trong TCLOG_009, 011–014, 016 tải lại form trước lần thử tiếp theo để mỗi thông báo phải được tạo bởi lần submit tương ứng.

## Đề xuất thêm vào PLAYBOOK

- Đo màu nền gradient theo pixel đã render. Đo riêng hình học của thẻ và cụm nút ngôn ngữ vì hai nút nằm ngoài phần nền trắng.

## Kiểm tra bổ sung · 02/12/2026, 13:56 ICT

Đối chiếu lại Testcases và mã nguồn. Cả hai có đủ 32 TCLOG, mỗi ID có một hàm test. Hai lần chạy có 10 ID khác nhau, kết quả 2 Pass và 8 Fail. Báo cáo HTML Gradle hiển thị lượt mobile cuối. Hai log Gradle ở `reports/tclog-followup-chromium.log` và `reports/tclog-followup-mobile-final.log`.

| TC_ID | Kết quả bổ sung |
|---|---|
| TCLOG_001 | Đã chạy phần giao diện EN sau khi Console báo lỗi. Các assertion giao diện đạt. TC vẫn Fail ở bước 1. |
| TCLOG_005 | POST từ UI với Username viết HOA và có khoảng trắng trả 401. POST trực tiếp ở bước 6 với Username viết HOA cũng trả 401, Expected 200. |
| TCLOG_006 | Cả Username và Password có nền `#F9FAFB`, Expected `#FEF2F2`. Assertion API và các bước đổi VI rồi về EN đã chạy và đạt. |
| TCLOG_016 | Cả hai biến thể khoảng trắng chạy tới assertion. Bước 4 và 7 thiếu dòng lỗi mong đợi. Không có thông báo validation HTML5 và bước 8 không có khóa token. |
| TCLOG_021 | Cả tab đang mở và tab mới vẫn ở `/login` và hiện form. Token của hai tab trùng token ban đầu. Bước đối chiếu thẻ tài khoản cần Dashboard. |
| TCLOG_027 | Pass với thao tác chạm Username trên Chromium, đo focus, tỷ lệ zoom, input trong viewport và vị trí thẻ sau khi bỏ focus. |
| TCLOG_028 | Pass với focus/bỏ focus trên WebKit và các phép đo viewport tương ứng. |
| TCLOG_029, TCLOG_030 | Cả hai Fail bước 9 vì còn ở `/login` với phiên đang hiệu lực. Sau khi điều hướng rõ ràng về Dashboard trong cùng tab và cùng phiên, cả hai Pass bước 10–11 (sidebar phủ trang và đăng xuất). |
| TCLOG_031 | Trang được bảo vệ đưa người chưa đăng nhập về form. Sau khi đăng nhập, cả hai nhánh quay lại đường dẫn ban đầu (`/events`, `/users`), Expected `/`. Bước đăng xuất giữa hai nhánh đã chạy và đạt. |

WebKit trên Windows đứng khi teardown sau thử nghiệm chạm thật qua Playwright. IntelliJ attach được nhưng lấy thread dump lỗi JDWP 113. Thread dump từ JDK xác nhận worker chờ ở `Browser.close()` trong `DriverManager.stop()`. Lượt sau với focus/bỏ focus trên WebKit đã kết thúc bình thường. Bàn phím hệ điều hành, tương tác lưu mật khẩu của Chrome và các bước TCLOG_026 ngoài nhánh 300 ký tự vẫn chờ kiểm ngoài automation này. Các điều kiện của TCLOG_010, 018, 019 vẫn như bảng trên.

## Điều chỉnh sau rebase

TCLOG_013 dùng địa chỉ giả mới cho biên 30/31 ký tự vì dữ liệu mẫu cũ trùng chuỗi với mật khẩu môi trường. Giữ cùng miền, cùng độ dài và bước kiểm tra tài khoản chưa tồn tại.

## Đã xử lý review

Đối chiếu review `6dd5fea` với `Testcases!A41:I71` ngày 02/12/2026. Nhóm hiện có 31 TC. Phần kết quả lịch sử ở trên dùng mã trước khi sheet đánh lại. Diff từ `f48cbff` gồm `LoginSessionTest`, fixture, page object dùng chung, `BrowserConfig`, `DriverManager`, mã che/quét mật khẩu, test hồi quy và tài liệu bàn giao.

| Mục | Xử lý |
|---|---|
| R1 | `TraceRedactor` và `SecretScan` dùng chung đối sánh không phân biệt hoa thường cho dạng nguyên văn, escape JSON, mã hóa URL. Trace bị xóa khi không thể làm sạch. TCLOG_008 chạy với `-PSF_TRACE=false` và Pass. Ba test hồi quy che/quét cũng Pass. |
| R2 | TCLOG_026 thêm mẫu dấu câu và thẻ HTML trơ qua UI và API. Kiểm tra giá trị nhập, mật khẩu che, thông báo từ chối, lỗi trang, hộp thoại và phản hồi API. Giữ tag `partial` vì chuỗi 1, 2 và Request 1, 2 đúng nguyên văn sheet chưa chạy. |
| R3, R4 | TCLOG_022 kiểm `/events` ở tab vừa đăng xuất. TCLOG_020 dùng token giả đúng cấu trúc trong sheet. |
| R10, R11 | TCLOG_021 mở AI Events qua sidebar. TCLOG_017 đối chiếu họ tên trên tab mới với User Management và nhóm quyền với sheet. |
| R6, R7 | Chuyển nút menu di động và thông báo hết phiên sang `LayoutPage`, sidebar và mục điều hướng sang `NavBarPage`, bảng sự kiện sang `EventsPage`. Dùng một hàm kiểm đăng nhập theo tab, gồm mốc 10 giây, đích Dashboard, khung ứng dụng và trạng thái form. |
| R8, R9 | Hồ sơ Chromium của TCLOG_017 lấy option từ `BrowserConfig`. Watcher chống hiển thị nội dung được bảo vệ cài một lần trên mỗi tab và đặt lại khi bắt đầu lần quan sát. |
| R15, R16 | TCLOG_005 theo dòng 45, kiểm Username viết hoa bị từ chối ở UI và API rồi sửa về chữ thường để vào Dashboard. Xóa TCLOG_031 cũ về đích điều hướng, chuyển TCLOG_032 cũ thành TCLOG_031 hiện tại. |
| R5 | Dữ liệu 30/31 ký tự nguyên văn từ dòng 53 vẫn trùng các khóa `SF_FM_PASS`, `SF_PIGPRO_PASS`, `SF_OP_PASS` trong cấu hình của worktree theo `secretScan`. Giữ hai địa chỉ tổng hợp cùng độ dài. Chờ cập nhật cấu hình worktree, sau đó lấy lại dữ liệu sheet và chạy quét trước khi commit. |
| R12–R14 | Chỉ TCLOG_018 và TCLOG_019 gắn `manual`. TCLOG_031 chạy bước 7 trong lượt thường. TCLOG_001 đo 6 điểm nền ngoài thẻ. Dọn khoảng trắng, import, điều kiện TTL và dấu tiếng Việt trong `.env.example`. |

Lượt đầu dừng ở bước đóng WebKit sau TCLOG_028. Thread dump xác nhận worker đợi trong `DriverManager.stop()` ở `Browser.close()`. `DriverManager` đóng các context trước và dùng `Playwright.close()` để kết thúc phiên WebKit theo [API Playwright for Java](https://playwright.dev/java/docs/api/class-playwright#playwright-close).

### Phần kiểm tay và điều kiện chạy riêng

- TCLOG_018 cần xác nhận TTL 14 ngày và thời gian chờ không hoạt động. TCLOG_019 cần dev xác nhận rút ngắn TTL trước lượt chạy và hoàn nguyên sau khi chạy.
- TCLOG_027 và TCLOG_028 bước 4–5 cần kiểm bàn phím thật. TCLOG_031 bước 3–6 cần kiểm hộp thoại lưu mật khẩu và autofill của Chrome.

### Kết quả chạy lại sau khi sửa teardown

`gradlew.bat :tests:test -PincludeTags=TCLOG -PSF_TRACE=false -PSF_RECORD_VIDEO=false -PSF_HEADLESS=true --offline` kết thúc lúc 17:21 ICT. Gradle chọn 29 ca, gồm **20 Pass · 8 Fail · 1 Skip**. Hai ca `manual` bị lọc ra. Bước quét tự động đạt, quét 4 khóa mật khẩu.

| TC_ID | Kết quả | Bằng chứng hoặc phạm vi |
|---|---|---|
| 002–005, 007–009, 011–015, 020, 022–025 | Pass | TCLOG_005 đạt theo yêu cầu phân biệt hoa thường mới. TCLOG_013 đạt với dữ liệu biên thay thế. TCLOG_025 vẫn chờ kiểm HTTPS trên web chính thức. |
| 027, 028, 031 | Pass phần automation | Chromium Android, WebKit iOS và bước 7 kiểm autocomplete. |
| 001, 026 | Fail bước 1 | Console báo lỗi ngay khi mở trang, khớp lỗi favicon 404 trong review. 001 đạt các assertion giao diện, gồm sáu điểm nền. 026 đạt các nhánh dữ liệu đã chạy. |
| 006 | Fail bước 5 | Cả hai ô có nền `#F9FAFB`, sheet yêu cầu `#FEF2F2`. |
| 016 | Fail bước 4, 7 | Thiếu thông báo `Invalid username or password.` khi mỗi ô chỉ chứa khoảng trắng. |
| 017 | Fail bước 5 | Thẻ hiển thị `Admin User` thay vì `System Administrator` trong User Management, và `Biosecurity Officer` thay vì `System Admin`. Luồng giữ phiên, đóng/mở Chromium và đăng xuất đạt. |
| 021, 029, 030 | Fail | Còn phiên nhưng mở `/login` vẫn thấy form đăng nhập. TCLOG_021 lỗi cả cùng tab và tab mới. TCLOG_029 và TCLOG_030 đạt bước 10–11 sau khi mở Dashboard để kiểm phần còn lại. |
| 010 | Skip | Thiếu `SF_OP8_USER`. Cần đủ hai cặp tài khoản Operator 8 và 32 ký tự. |
| 018, 019 | Ngoài lượt chạy | Tag `manual`, cần xác nhận các điều kiện ở trên. |

Báo cáo Gradle ở `tests/build/reports/tests/test/index.html`. Log lượt chạy lại ở `reports/tclog-review-final.log`.

### Lượt tiếp theo · R5, LayoutPage và bảo vệ ảnh khi chạy TCLOG

Đọc lại `Testcases!A41:I71` lúc 17:36 ICT ngày 02/12/2026. Header ở dòng 29, nhóm gồm TCLOG_001–031. TCLOG_013 lấy đúng hai giá trị 30/31 ký tự từ `Testcases!G53` sau khi đồng bộ cấu hình kiểm thử của worktree. Không đưa giá trị dữ liệu nguồn vào bàn giao.

| Mục | Kết quả xử lý |
|---|---|
| R5 | Đã khôi phục hai giá trị theo sheet. TCLOG_013 Pass và `secretScan` đạt. |
| LayoutPage | Đưa `openMobileMenu`, `mobileMenuVisible`, `sessionExpiredNoticeVisible` lên trên mục Locator. Thân ba phương thức giữ nguyên. |
| Bảo mật | `LoginSessionTest` tắt chụp ảnh lỗi, ghi frame ảnh trong trace và ghi video bằng `captureVisualArtifacts`. Cờ dùng chung cho context chính và context phụ. Trace dạng dữ liệu vẫn qua `BrowserConfig.stopTracing` và `TraceRedactor`. |
| R2 | Còn mở. TCLOG_026 giữ `partial`. Bước 2–5 và Request 1–2 nguyên văn chưa được tự động hóa. Chờ chốt phạm vi nghiệm thu. |

Lượt toàn nhóm sau R5 và đổi vị trí hàm vào lúc 17:37–17:40 ICT chạy với `-PincludeTags=TCLOG -PSF_TRACE=false -PSF_RECORD_VIDEO=false -PSF_HEADLESS=true --offline`. Kết quả **20 Pass · 8 Fail · 1 Skip**, tiếp tục loại hai ca `manual` 018 và 019. Danh sách Fail giữ ở TCLOG_001, 006, 016, 017, 021, 026, 029, 030 với cùng kết quả trong bảng trên. TCLOG_010 vẫn Skip do thiếu `SF_OP8_USER`. `Secret scan: đạt`.

Sau thay đổi bảo mật, lượt riêng TCLOG_001 bật `SF_TRACE` và `SF_RECORD_VIDEO` kết thúc với lỗi Console đã ghi nhận. Lượt này không điền thông tin đăng nhập. Trace lưu sau khi che có dữ liệu, 0 `screencast-frame`, 0 video mới và `secretScan` đạt. Lượt review độc lập sẽ kiểm lại toàn nhóm trên commit chứa cả hai thay đổi. Log topic code ở `reports/tclog-solo-code.log` và `reports/tclog-solo-visual-artifacts.log`.
