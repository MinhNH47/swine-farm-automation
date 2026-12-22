# Review TCUSER_001_031, đợt 1
Lượt 1: 4dccffc (gồm c09effc, so với c4d1143) · 22/12/2026 · Cần sửa
Lượt 2: 25db68a (code 866bd1e) · 22/12/2026 · Đạt phần code, chưa chạy trên QA. Xem mục Lượt 2

Chưa chạy trên QA theo yêu cầu của người dùng. Kết luận dựa trên đọc code, Testcases live A318:I329 và A336:I342, DOM khảo sát ngày 22/12/2026, biên dịch, dry-run và một phép thử cục bộ trên localhost.

## Kết quả chạy
| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCUSER_001–005, 007, 009–012, 019, 022–025 | Dry-run 15/15 | — | — | Chưa có kết quả Pass/Fail nghiệp vụ |

| Lệnh | Kết quả |
|---|---|
| `gradlew.bat testClasses --offline` | Đạt |
| `gradlew.bat :core:test --offline` | `ServerCheckTest` 3/3 Pass. Ba ca gọi `checkResponse` với probe giả, chưa ca nào đi qua `verify` và HTTP thật |
| `gradlew.bat :tests:test --test-dry-run --tests "*tests.user*" --offline` | Đủ 15 mã, không trùng. Tên hàm, tag, DisplayName khớp cột A |
| `gradlew.bat :tests:secretScan --offline` | Đạt, 4 khóa |

## Lỗi
| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Chạy | `core/base/ServerCheck.kt:18–20` | `HttpClient` mặc định HTTP/2 nên HEAD tới địa chỉ `http` kèm `Connection: Upgrade` và `Upgrade: h2c`. Server Node có listener `upgrade` mà không trả lời nâng cấp này thì request treo tới hết hạn. DOM khảo sát tải ảnh từ `/src/assets/`, dấu hiệu của Vite dev server, loại server dùng listener đó cho HMR. Nếu QA đúng cấu hình này, mọi TC của mọi module (trừ TCINS chọn site HTTPS) sẽ Fail "Không kết nối được máy chủ" dù web đang chạy | Trên localhost, server Node có listener `upgrade` không phản hồi: HTTP_2 báo `HttpTimeoutException`, HTTP_1_1 trả 200. Server không có listener: cả hai trả 200. Chưa xác nhận trên QA | Thêm `.version(HttpClient.Version.HTTP_1_1)`. Thêm test offline gọi `verify` tới server localhost, kiểm request không có header `Upgrade` |
| R2 | Trung bình | Chạy | `tests/user/PermissionGroupsTest.kt:32–33, 40–41`, `UserTestSupport.kt:50–53` | TCUSER_022 đọc màu tab ngay khi thẻ hiện. Nút tab có `transition-colors` nên dễ đọc màu giữa hiệu ứng, trái PB-009 | DOM `p-tab-en.html`, class của nút tab | Chờ chữ và gạch dưới của tab nhóm quyền về #155DFC rồi mới đọc |
| R3 | Trung bình | Logic | `PermissionGroupsTest.kt:100, 114, 190–198` | Kiểm quyền xóa camera của TCUSER_024 không thể đạt. Bảng phải có đúng 6 tên dòng, còn `SF_TCUSER_VI_CAMERA_DELETE` phải trỏ tới một dòng có giá trị ✓ ⊗ ⊗ ⊗. Không dòng nào trong `DEFAULTS` có giá trị đó. Khi dev cấp biến, TC luôn Fail | Đối chiếu dòng 100, `DEFAULTS` và 195–196 | Giữ Blocked cho tới khi dev chốt cách hiện, rồi viết kiểm theo cách đó. Bỏ nhánh so tên dòng hiện tại |
| R4 | Trung bình | Logic | `UserListTest.kt:256–261` | TCUSER_005 bước 5 chỉ kiểm "không thấy dữ liệu trong 5 giây". Trang trắng, lỗi hoặc tải chậm quá 5 giây vẫn đạt. Khi web chuyển Operator về trang khác, `showsUserData` lại tìm bảng và khung (i) trên trang đó nên có thể Fail sai | Đọc `showsUserData` và `content()`: không ràng buộc path hay trang đã tải xong | Chờ sidebar và nội dung trang ổn định. Còn ở `/users` thì kiểm không có bảng, khung, nút. Đã rời `/users` thì ghi nhận path đích. Ghi blocker cho cách báo không có quyền |
| R5 | Trung bình | Luồng | `UserListTest.kt:240–267` | TCUSER_005 đăng nhập Farm Manager, Pigpro, Operator bên trong `assertAll`. Thiếu biến tài khoản thì `TestAbortedException` bị gom vào `MultipleFailuresError`, TC thành Fail thay vì Skip | Bỏ trống tài khoản của một role | Gọi `credentialsOf` cho cả 4 role ở đầu TC. Áp dụng cả TCUSER_011 để dừng sớm |
| R6 | Trung bình | Logic | `UserListTest.kt:80–94` | TCUSER_002 dừng sau `assertAll` đầu tiên. Web đang ghi "Farm Manager", "Operator" trong phụ đề VI nên bước 6–7 không bao giờ được kiểm, kết quả thiếu các lệch ở tab nhóm quyền | Phụ đề trong `admin-vi.txt` khác chuỗi ở dòng 81 | Gom kết quả bước 2–5 và 6–7 vào một `assertAll` ngoài, mỗi phần là một nhánh |
| R7 | Trung bình | Logic | `UserListTest.kt:76, 106` | Bước 7 loại mọi họ tên khỏi danh sách chữ Anh còn sót. Tài khoản test đang có họ tên "Farm Manager", "Operator" nên hai nhãn này ở ô lọc nhóm và đầu cột bảng quyền bị bỏ qua | `admin-vi.txt`: ô lọc vẫn ghi "Farm Manager", "Operator" | Kiểm riêng `filterOptions(GROUP)` và `columns()` theo `GROUPS_VI`, hoặc loại phần bảng tài khoản trước khi so |
| R8 | Trung bình | Logic | `UserDialogTest.kt:43–46` | TCUSER_009 kiểm từng giá trị bằng `value in opened`. Họ tên và nhóm của tài khoản test đều là "Pigpro" nên thiếu một trong hai vẫn đạt | `api_api_users.txt`, tài khoản Pigpro | Đọc theo cặp nhãn và giá trị khi có DOM hộp xem. Trước mắt đếm số lần xuất hiện hoặc ghi blocker |
| R9 | Trung bình | Logic | `UserListTest.kt:284, 312–322` | TCUSER_007 dừng `forEach` ở dòng System Admin. Web chưa có icon Xem nên phép kiểm luôn lỗi ở đó, dòng của chính mình không được báo cáo | Icon Xem chưa có trong `fm-list.html` | Tách mỗi dòng thành một nhánh của `assertAll` |
| R10 | Trung bình | Logic | `UserFormPage.kt:60–71, 107`, `UserDialogTest.kt:218–225` | Danh sách nhóm đang mở không có trong DOM khảo sát (0 `role="option"`). Locator option, dấu `lucide-check` và chữ "Level N", "Cấp N" là giả định, bàn giao mới nêu giả định cho hộp xem | Tìm `role="option"` trong `survey-user/*.html` | Khảo sát ô nhóm quyền khi mở, sửa theo DOM thật. Ghi giả định vào bàn giao |
| R11 | Trung bình | Luồng | `UserTestSupport.kt:98–114` | `changeLanguage` bắt lỗi request `/api` ở cả TCUSER_005, 011, 012, 024, 025, trong khi chỉ TCUSER_002 có Expected này. Request nền trong 1,5 giây làm các TC đó Fail sai | Gọi `changeLanguage` khi trang có request định kỳ | Tách phần kiểm network, chỉ gọi ở TCUSER_002, có đối chiếu request định kỳ như TCDASH_003 |
| R12 | Thấp | Logic | `UserDialogTest.kt:132, 152, 165, 209`, `UserListTest.kt:174`, `PermissionGroupsTest.kt:81` | Không kiểm `Directory.isComplete` trước khi so số lượng hoặc kết luận không có tài khoản. API hiện trả đủ một mảng nên chưa gây sai | KDoc của `UserListSpec.Directory` | Khẳng định `isComplete` ở các TC đếm và TC kiểm vắng mặt |
| R13 | Thấp | Luồng | `UserTestSupport.kt:89–90`, `UserListTest.kt:287–294` | Khi icon khóa vẫn mở hộp, hộp không được đóng nên các bước sau của TCUSER_007 lỗi dây chuyền | Đọc code | Đóng hộp nếu đã mở rồi mới báo lỗi |
| R14 | Thấp | Logic | `UserListTest.kt:286` | TCUSER_007 kiểm màu icon Xóa dòng Operator, chưa kiểm `enabled` | Đọc code | Thêm `enabled == true` cho Xóa |
| R15 | Thấp | Logic | `PermissionGroupsTest.kt:131, 201–205` | `userLevel` coi mọi chữ lạ là `addDelete`. Bước 7 so ✓/⊗, chưa so mức quản lý người dùng sau khi đổi EN | Đọc code | Ánh xạ tường minh, chữ lạ thì báo lỗi. So thêm mức của dòng quản lý người dùng |
| R16 | Thấp | Bảo mật | `UserListTest.kt:309, 335` | Đã tắt ảnh, trace vì trang hiện email mọi tài khoản, nhưng `assertEquals` trên `UserRow` in họ tên, email vào báo cáo khi lỗi. `reports/` không được commit | Đọc code | So bằng boolean hoặc chỉ nêu số dòng lệch |

## Mất kết nối web
- Trước TC: `verify` ném `AssertionError` trong `@BeforeEach`, thân TC không chạy, trình duyệt không mở. JUnit chạy tiếp TC sau, Gradle không bật `failFast`. `@AfterEach` của Events và Playback thoát an toàn khi TC chưa bắt đầu.
- Giữa TC: khi thân TC ném lỗi, `handleTestExecutionException` kiểm lại và giữ lỗi gốc ở suppressed. `TestAbortedException` ném trực tiếp giữ nguyên Skip hoặc Blocked. `failed` vẫn đúng vì extension chạy trước `afterTestExecution`.
- Mọi class test chạy web đều kế thừa `BaseTest`. `ServerCheckTest` và `SecretCaseMatchingTest` không mở web.
- Các đường chưa được bao phủ:
  1. TC không bị ngắt ngay lúc mất kết nối. Handler chỉ chạy sau khi thân TC ném lỗi, nên TC đang chờ hoặc còn nhánh trong `assertAll` vẫn chạy hết các timeout (ví dụ TCUSER_005).
  2. TCINS đặt `serverUrl = null` nên không kiểm lại giữa chừng. `InstallationTest.requireNetworkResponse` báo Blocked. Có thể lưu origin đã chọn để handler dùng.
  3. TC đổi kết quả chờ thành Blocked thì mất kết nối vẫn báo Blocked, ví dụ `NavigationTest.kt:163, 493, 500` và `AppTest.verifyCameraRecovery`. JUnit vẫn sang TC sau.
  4. Lỗi trong `@AfterEach` không qua handler, ví dụ phục hồi workspace của Playback.
- R1 phải sửa trước khi gộp vì phần này tác động mọi module. Nhánh `fix/tclog-live` dùng cùng `ServerCheck`.

## Bảo mật
Không thấy URL, IP, email hay mật khẩu thật trong diff. `Test@1234` là Data input của TCUSER_010. Các khóa mới trong `.env.example` để trống. Còn R16.

## Phân loại TC lỗi
| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| 001, 002, 005, 007, 009, 011, 012, 024, 025 | Web lệch TC, dự kiến Fail | Phù hợp với DOM khảo sát ở các điểm đã nêu, chưa phải kết quả chạy. Phần ô nhóm quyền của 011 chưa có DOM | Chưa chạy QA |

Hai mâu thuẫn đã nêu trong bàn giao là có thật trên sheet và cần Rin chốt: quyền xóa dữ liệu đăng ký của Pigpro (024 và 025), chữ "Thêm/Xoá" và "Thêm & xoá".

## Đề xuất thêm vào PLAYBOOK
- Kiểm kết nối bằng Java `HttpClient` tới địa chỉ `http` thì đặt HTTP/1.1. Header `Upgrade: h2c` mặc định có thể làm server Node có WebSocket không trả lời.
- Gọi `credentialsOf` cho mọi role trước `assertAll`, vì `assertAll` đổi Skip thành Fail.

## Việc tiếp theo cho ChatGPT
Sửa R1 trước, kèm test offline cho `verify`. Tiếp theo R2–R11, rồi R12–R16. Bàn giao hash mới để review lượt 2. Chưa gộp `tcuser` hoặc `ServerCheck` vào `integration/automation` trước khi R1 đạt.

## Lượt 2
Commit: 25db68a (code 866bd1e) · Ngày: 22/12/2026 · Kết luận: Đạt phần code, còn ba mục mức Thấp

Chưa chạy trên QA theo yêu cầu của người dùng. Các mục "Chờ SRS" trong bàn giao không tính là lỗi. Kết luận này thay phần "Việc tiếp theo" của lượt 1.

| Lệnh | Kết quả |
|---|---|
| `testClasses --offline` | exit 0 |
| `:core:test --rerun --offline` | exit 0, 4/4 Pass. Chạy thêm 5 lần đều đạt, test máy chủ giả mất 0,2–0,3 giây |
| `:tests:test --test-dry-run --tests "*tests.user*" --offline` | exit 0, đủ 15 mã |
| `:tests:secretScan --offline` | exit 0, đạt với 4 khóa |
| `git diff --check 4dccffc 25db68a` | exit 0 |

### Đối chiếu lượt 1
| Mã | Kết quả | Ghi chú |
|---|---|---|
| R1 | Đã sửa | HTTP/1.1, có test với máy chủ giả bỏ qua request kèm `Upgrade`. Bàn giao ghi topic code đã đo được lỗi này trên web test, review không đo lại |
| R2, R3, R5–R9, R11–R14, R16 | Đã sửa | R3 chuyển thành Blocked chờ SRS |
| R4 | Sửa phần lớn | Hết Fail sai khi web chuyển trang. Còn N1 |
| R10 | Để lại | Chưa mở web, giả định đã ghi trong bàn giao |
| R15 | Sửa một phần | `userLevel` đã ánh xạ tường minh. Còn N2 |

### Thay đổi chung ở core
- `BasePage.falseOnTimeout` kiểm máy chủ khi hết giờ. Web còn phản hồi thì vẫn trả false, các lần chờ âm giữ nguyên kết quả và thêm một request HEAD. HEAD gửi từ JVM nên không vào `NetworkRecorder`, không mang token nên không kéo dài phiên. Các ca chặn route trong trình duyệt như TCEDG_024 không bị ảnh hưởng.
- Web mất kết nối thì lần chờ ném `AssertionError`. Không chỗ nào trong page hoặc test bắt và bỏ qua lỗi này. Những TC đổi kết quả chờ thành Blocked, ví dụ `NavigationTest.kt:163, 493, 500`, giờ báo lỗi kết nối.
- Handler `@AfterEach` giữ lỗi gốc ở suppressed, bỏ qua `TestAbortedException`. `reset()` chạy trước `verify` ở đầu TC nên TC sau không dùng địa chỉ của TC trước. Khi `@BeforeEach` thất bại, địa chỉ hiện tại trống nên `@AfterEach` không kiểm lại.
- TCINS dùng địa chỉ kiểm gần nhất. TCINS_011 mở TC1 rồi TC2 nên lúc TC1 cố ý ngắt, bước kiểm lại vẫn trỏ tới TC2 và không làm TC dừng nhầm.

### Còn lại
| Mã | Mức | Loại | file:dòng | Mô tả | Đề xuất |
|---|---|---|---|---|---|
| N1 | Thấp | Logic | `UserListTest.kt:264–267` | Sidebar hiện nhưng phần nội dung trắng hoặc tải quá 5 giây thì bước 5 của TCUSER_005 vẫn đạt. Khi các biến chữ đã có giá trị, TC có thể Pass dù chưa kiểm cách báo không có quyền | Thêm `block(...)` cho phần này như đã làm với quyền xóa camera, thay bằng assertion khi có SRS |
| N2 | Thấp | Logic | `PermissionGroupsTest.kt:131` | Bước 7 của TCUSER_024 vẫn chỉ so ✓/⊗. Mức quản lý người dùng đổi sau khi sang EN không bị phát hiện. Bàn giao ghi R15 đã sửa | So thêm mức của dòng quản lý người dùng khi có nhãn EN, hoặc ghi vào "Chờ SRS" |
| N3 | Thấp | Luồng | `ServerCheck.kt:23–32` | TC dùng hai trại chỉ kiểm lại địa chỉ gần nhất. TCINS_010, 011 mất TC1 ngoài ý muốn thì báo lỗi chờ thông thường, JUnit vẫn sang TC sau | Chấp nhận được. Ghi giới hạn này vào PB-060, bỏ cụm "trừ TCINS" đã cũ |

Trong `assertAll`, mỗi nhánh còn lại chạy tới lần chờ hết giờ đầu tiên rồi mới dừng, đúng như bàn giao đã ghi. Lệnh Playwright không qua `BasePage` cũng chờ hết timeout của nó trước khi handler kiểm lại.

### Việc tiếp theo cho ChatGPT
Có thể tích hợp phần code. Đưa bản `ServerCheck` này thay bản cũ ở `fix/tclog-live` và worktree chính. Xử lý N1–N3 cùng lượt sửa theo SRS. Khi được chạy QA, chạy 15 ca và khảo sát ô nhóm quyền khi mở (R10).
