# TCLOG_N2_N5 — Login & Session

Ngày 02/12/2026 · Nhánh `tclog-n2-n5` · Nền `ac0e665` sau rebase · Worktree `D:\Java\Project\SwineFarm-review`.

## Nguồn và phạm vi

Đã dò cột A của Testcases. Header ở dòng 29, nhóm Login & Session ở dòng 41–73, dòng 45 trống. Phần bổ sung là `Testcases!A49:I73`, tức TCLOG_008–032. Đọc lại lúc 12:29 ICT, A–I khớp lần đọc đầu.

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

Các lượt chạy web dưới đây được thực hiện trên nền `282156a`. Sau rebase, các lệnh kiểm tra bàn giao là `:tests:compileTestKotlin` và `:tests:secretScan`.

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
- Rà locator dùng để phát hiện dấu hiệu UI được bảo vệ ở TCLOG_020, 024, 031. Các ca này theo dõi cả thay đổi DOM từ trước khi app chạy và phản hồi API theo yêu cầu của từng ca.
- Kiểm chứng nhóm quyền của tài khoản dùng cho TCLOG_017. Ở các ca nhiều nhánh, bước thất bại có thể chặn các bước UI sau. Ưu tiên chạy lại TCLOG_021, 029–031 sau khi dev sửa luồng /login và đích điều hướng.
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
