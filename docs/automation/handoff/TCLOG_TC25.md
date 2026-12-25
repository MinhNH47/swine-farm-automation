# TCLOG_TC25 — Đối chiếu TCLOG với Testcases ngày 25/12/2026

Ngày: 25/12/2026 · Nhánh `fix/tclog-tc25` từ `1486aaa`, code `a1ca661` · Dòng sheet: `Testcases!A42:I75`, 34 mã TCLOG_001–034

Mốc TC: 16:30 ngày 25/12/2026. Đọc lại sheet online lúc 16:39, từng dòng ở cột A–I của 34 ca đều có trong bản `tc/TCLOG.md` cùng mốc. Chưa chạy ca nào trên web. Review lượt 1 kết luận Cần sửa trên `8520022`, cách xử lý R1–R4 ở cuối file.

## Kết quả đối chiếu

| TC_ID | Việc đã làm | Nội dung |
|---|---|---|
| 003, 004, 025, 031 | Sửa | Dùng tài khoản Farm Manager theo cột F, G. Trước đó code dùng System Admin. 031 bước 4 kiểm nhóm quyền "Farm Manager". |
| 026 | Sửa | Nhập và gửi API nguyên văn chuỗi 1, 2 của cột G. Trước đó code dùng hai chuỗi thay thế nên mang tag `partial`, nay bỏ tag. |
| 018, 019, 022, 031, 032 | Sửa DisplayName | Khớp cột E hiện tại. 018, 019 vẫn `manual`. 032 có `partial`, `manual` vì cột F ghi bước 1–6 làm tay. |
| 033 | Thêm, `partial`, `manual` | Kiểm bước 1, 2 rồi Blocked ở bước 1 vì chưa có màn đổi mật khẩu. Bước 7 chờ dev xác nhận đã gỡ tài khoản, chạy cả khi test lỗi. Bước 3–6 chưa có code. |
| 034 | Thêm, `partial`, `manual` | Đăng nhập hai cửa sổ theo Pre-condition rồi Blocked ở bước 1 vì chưa có chức năng đổi mật khẩu. Bước 1–7 chưa có code. Test không đổi mật khẩu nào. |
| 027, 028, 029, 030 | Xóa code cũ, chưa viết mới | Bốn mã nay là ca MFA. Code mobile cũ mang các mã này đã xóa. Xem danh sách chờ. |
| 001, 002, 005–017, 020, 021, 023, 024 | Giữ dữ liệu và bước | 19 ca khớp E–I hiện tại. Các ca có đăng nhập được thêm nhánh Blocked khi gặp 429 (R1). 010 ghi đúng số bước trong thông báo. |

`ma_tc_cu_moi_251226.csv` không đổi mã ca TCLOG nào còn code. TCLOG_001–026, 031, 032 giữ mã, 027–030 cũ ghi "Đã bỏ hoặc viết lại hẳn".

## 10 TC đổi lúc 16:30 ngày 25/12/2026

| TC_ID | Code | Lý do |
|---|---|---|
| 004, 031 | Đã sửa | Chuyển sang Farm Manager ở mọi bước. Hai ca này không có bước gọi API riêng, phản hồi `POST /api/auth/login` lấy từ chính lần đăng nhập trên web. |
| 006, 007, 008 | Không cần sửa theo cột F | Code chưa từng đặt lại số lần sai hay chờ hết khóa. Mỗi ca gọi đăng nhập 3, 5 và 3 lần. Quá 10 lần mỗi phút thì xử lý theo R1. Đã bỏ câu "đặt lại bộ đếm" trong `PLAYBOOK.md`. |
| 010 | Không cần sửa luồng | Tài khoản đọc từ cấu hình và kiểm đúng 8, 32 ký tự. Chú thích trong `.env.example` thêm điều kiện đã đổi mật khẩu khởi tạo. |
| 017 | Sửa phần đọc danh sách tài khoản | Token để đọc `GET /api/users` lấy qua `loginSystemAdmin`. Token ở bước 8, 9 giữ là `cpf_token` của trình duyệt vừa mở lại, theo bước 8. |
| 018, 019, 022 | Không cần sửa | Các bước dùng token chép từ `cpf_token` của chính phiên đang kiểm. Token lấy riêng qua API là phiên khác, không chứng minh được phiên này còn hạn hay đã bị thu hồi. |

007, 013, 014 cũng đọc danh sách tài khoản qua `loginSystemAdmin`. Chỗ kiểm chính `POST /api/auth/login` (005–009, 011) vẫn gọi `login()`.

## Danh sách chờ BA và dev

TCLOG_027, 028, 029, 030: chưa viết code. Còn thiếu màn liên kết ứng dụng lần đầu, cách xử lý khi nhập sai mã nhiều lần, cách đặt lại khi mất điện thoại. Cột H, I còn cần màn nhập mã, API gửi mã và thời hạn mã do dev cung cấp.

## File đã thêm hoặc sửa

- `tests/.../tests/login/LoginSessionTest.kt`: các ca ở bảng trên. Lớp kế thừa `BlockerTest` để có Blocked theo bước và phần hoàn nguyên.
- `data/.../fixture/FirstLoginData.kt`: mới, email và mật khẩu khởi tạo của TCLOG_033 theo cột G.
- `data/.../fixture/LoginNegativeData.kt`: chuỗi 1, 2 của TCLOG_026.
- `api/.../spec/LoginResponseSpec.kt`, `tests/.../login/LoginResponseOfflineTest.kt`: nhận diện SQL, stack trace và bài offline (R2).
- `tests/.../support/BlockerTest.kt`, `tests/.../role/RoleTestSupport.kt`: chuyển `independently` lên lớp chung, giữ nguyên nội dung. Nhánh `tcsec` có cùng thay đổi này.
- `pages/.../common/LoginPage.kt`: thêm `loginStatuses`, `isSubmitVisible`, không tính 429 là lần từ chối mới.
- `pages/.../common/LoginPage.kt`, `LayoutPage.kt`, `NavBarPage.kt`: bỏ các hàm chỉ phục vụ bốn ca mobile cũ. Tên hàm ghi ở `TRANG_THAI.md` mục 6. Phần mobile dùng chung (`DeviceProfile`, `DriverManager`) giữ nguyên vì module khác còn dùng.
- `.env.example`: bốn khóa ở bảng dưới.

`AuthApiClient`, `AppTest` không sửa ở lượt này, chỉ dùng hàm chung đã gộp từ `3df209b`.

## Khóa cấu hình mới

| Khóa | Dùng cho | Nội dung |
|---|---|---|
| `SF_INVALID_LOGIN_STATUS` | 008 | Khóa đã dùng từ trước nhưng thiếu trong tệp mẫu. Mã 4xx do dev xác nhận khi sai mật khẩu, khác 429. |
| `SF_TCLOG_CHECKPOINTS` | 033 | Thư mục đã có sẵn. Test ghi `operator-created.ready` kèm email cần tạo và chờ tệp `.confirmed` tối đa 10 phút. `operator-removed` làm tương tự khi dọn. |
| `SF_TCLOG_SELF_USER`, `SF_TCLOG_SELF_PASS` | 034 | Tài khoản Operator dùng riêng, mật khẩu 8–32 ký tự có chữ, số, ký hiệu. Trùng một trong bốn tài khoản vai trò thì test Blocked. |

## Lệnh kiểm và kết quả

Gradle chạy `--offline`, `-Pkotlin.compiler.execution.strategy=in-process`, từng lệnh một.

| Kiểm | Kết quả |
|---|---|
| `:tests:compileTestKotlin` | Đạt |
| 7 lớp kiểm thử offline (`LoginResponseOfflineTest`, `MonitoringOfflineTest`, `PigHistorySpecTest`, `PigMarkupTest`, `SecretCaseMatchingTest`, `TableFileTest`, `ZoneGeometryTest`) | 25/25 đạt |
| Dry-run `-PincludeTags=TCLOG` | 25 mã, không trùng |
| Dry-run `-PincludeTags=TCLOG,manual` | 30 mã TCLOG, thêm 018, 019, 032, 033, 034. Thiếu đúng 027–030 |
| Dry-run toàn dự án | 495 bài, 470 TC_ID, không trùng. Lượt trước 496 bài, 473 TC_ID: ba ca chuyển sang `manual`, thêm hai bài offline |
| `git diff --check` | Không có lỗi |
| `:tests:secretScan` | Đạt với 4 khóa mật khẩu. `ENV_FILE` trỏ tới cấu hình của project chính, chỉ Gradle đọc |
| Chạy trên web test | Chưa chạy, không thuộc phạm vi lượt này |

Dry-run chỉ xác nhận danh sách ca, chưa chứng minh hành vi trên web. Khi chạy web, chia TCLOG thành nhóm nhỏ để không quá 10 lần đăng nhập mỗi phút, nếu không nhiều ca sẽ Blocked vì 429.

## Chỗ có thể lệch giữa TC và sản phẩm

Theo mã nguồn sản phẩm do đầu mối chuyển lại, chưa kiểm trên web test. Expected vẫn giữ theo TC.

| TC_ID | TC yêu cầu | Theo mã nguồn |
|---|---|---|
| 033 bước 1, 2 | Đăng nhập lần đầu phải đổi mật khẩu trước khi vào web | Chưa có bước bắt buộc này. Nếu web test giống mã nguồn, ca sẽ Fail ở bước 1 thay vì Blocked. |
| 034 bước 1 | Có chức năng đổi mật khẩu ở thẻ tài khoản | Có API đổi mật khẩu, chưa có giao diện. |
| 034 bước 4, 5 | Phiên cũ hết hiệu lực sau khi đổi | Token cũ chưa bị thu hồi. |
| 006–009, 011 | Không có khóa tài khoản khi nhập sai nhiều lần | Chưa có thông tin. Nếu web khóa tài khoản thì ghi là điểm lệch của web, Expected giữ nguyên. |

## Các chỗ đăng nhập không qua hàm dùng chung

Khi web có MFA, các chỗ này cần sửa riêng vì không đi qua `loginAs`, `loginAndWait` hoặc `tokenOf`.

- `login/LoginSessionTest.kt`: `assertSignedIn`, `loginApi`, vì TCLOG kiểm từng bước đăng nhập.
- `installation/InstallationTest.kt`: `submitToHome`. `InstallationApplicationTest.kt`: TCINS_009.
- `nav/NavigationTest.kt`: TCNAV_004, `loginTo`, `submitLoginTo`, `checkApiLogin`.
- `role/RolePermissionTest.kt:352`: gọi thẳng `AuthApiClient().token` bằng tài khoản Pigpro thứ hai, không cần MFA. `DashboardEventsTest` và `InstallationTest.apiLogin` đã chuyển sang hàm chung ở `3df209b`.
- Có qua `loginAndWait` nhưng đặt giới hạn thời gian riêng: `DashboardTrendTest:47`, `EdgeOverviewTest:558`, `InstallationFarmTest:159`, `LanguageSessionTest:258, 472`, `LayoutUxUiTest:581, 767`.

## Câu hỏi

Q80, Q81, Q82 đã chốt và đã sửa trên sheet, code theo bản mới. Không có câu hỏi mới. Q18 (TCLOG_026) hỏi cách nghiệm thu phần chưa tự động hóa, phần này nay đã có code, đề xuất đóng sau khi review.

## Muốn reviewer soi kỹ

- TCLOG_026: chuỗi 1, 2 khớp nguyên văn cột G, `observeDialogs` bắt được hộp alert.
- TCLOG_033: đăng ký dọn dẹp sau khi System Admin xác nhận đã tạo. Nếu xác nhận tới muộn quá 10 phút thì tài khoản phải gỡ tay.
- TCLOG_033, 034: `blocked(...)` nằm ngoài `assertAll` (PB-080).

## Đã xử lý review

Review lượt 1 `4e5f25a`, sửa ở `a1ca661`.

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1 | Sửa | Mọi lần đăng nhập trên giao diện và API đi qua `blockIfRateLimited`: gặp 429 thì Blocked đúng bước. Gồm cả đăng nhập đúng và lấy token chuẩn bị, trước đó báo Fail. Các ca 005, 006, 016, 026, 033 đổi `assertAll` có nhánh Blocked sang `independently`, nên lỗi ở phần khác vẫn làm ca Fail. 008 giữ điều kiện mã do dev xác nhận phải khác 429, bước 5 gặp 429 thì Blocked. |
| R2 | Sửa | `hasInternalError` kiểm body gốc và từng chuỗi JSON đã giải mã. Thêm câu SQL, `[SQL:`, `File "…", line N`, khung lệnh Node và Java. Bài offline có 13 mẫu phải bắt và 9 mẫu không được bắt, gồm ba chuỗi nhập của TCLOG_026. |
| R3 | Sửa | 033 lấy phản hồi bằng `loginPage.loginResponse`. Phản hồi 5xx, còn nút "Sign In" sau 10 giây hoặc đã vào web đều Fail ở bước 1. |
| R4 | Sửa | 032, 033, 034 gắn `manual`, giữ `partial`. Cột F của cả ba ghi "Bước thủ công": 032 thao tác hộp lưu mật khẩu của Chrome, 033 tạo và gỡ tài khoản, 034 chuẩn bị tài khoản riêng. Không dùng `real-data` vì không ca nào cần camera hay dữ liệu AI thật. |

Phần chờ phản hồi 401, 429 và trường hợp web tự từ chối đã chạy thử trên trang giả trong Chromium, đạt. Bài thử này không giữ trong repo.
