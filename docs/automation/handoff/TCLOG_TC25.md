# TCLOG_TC25 — Đối chiếu TCLOG với Testcases ngày 25/12/2026

Ngày: 25/12/2026 · Nhánh `fix/tclog-tc25` từ `1486aaa`, code `8520022` · Dòng sheet: `Testcases!A42:I75`, 34 mã TCLOG_001–034

Đọc đủ cột A–I của 34 dòng trên sheet online, đối chiếu E–I với code từng ca. Chưa chạy ca nào trên web, chưa có review.

## Kết quả đối chiếu

| TC_ID | Việc đã làm | Nội dung |
|---|---|---|
| 003, 025 | Sửa | Dùng tài khoản Farm Manager theo cột F, G. Trước đó code dùng System Admin. |
| 026 | Sửa | Nhập và gửi API nguyên văn chuỗi 1, 2 của cột G. Trước đó code dùng hai chuỗi thay thế nên mang tag `partial`, nay bỏ tag. |
| 018, 019, 022, 031, 032 | Sửa DisplayName | Khớp cột E hiện tại. Luồng kiểm giữ nguyên. 018, 019 vẫn `manual`, 032 vẫn `partial` vì cột F ghi bước 1–6 làm tay. |
| 033 | Thêm, `partial` | Kiểm bước 1, 2 rồi Blocked ở bước 1 vì chưa có màn đổi mật khẩu. Bước 7 chờ dev xác nhận đã gỡ tài khoản, chạy cả khi test lỗi. Bước 3–6 chưa có code. |
| 034 | Thêm, `partial` | Đăng nhập hai cửa sổ theo Pre-condition rồi Blocked ở bước 1 vì chưa có chức năng đổi mật khẩu. Bước 1–7 chưa có code. Test không đổi mật khẩu nào. |
| 027, 028, 029, 030 | Xóa code cũ, chưa viết mới | Bốn mã nay là ca MFA. Code mobile cũ mang các mã này đã xóa. Xem danh sách chờ. |
| 001, 002, 004–017, 020, 021, 023, 024 | Giữ | 20 ca, code khớp E–I hiện tại. |

`ma_tc_cu_moi_251226.csv` không đổi mã ca TCLOG nào còn code. TCLOG_001–026, 031, 032 giữ mã, 027–030 cũ ghi "Đã bỏ hoặc viết lại hẳn". Bảng hash trong `TINH_TRANG_TC_10_MODULE.md` không ghi cách tính nên chưa tính lại, việc đối chiếu dựa trên nội dung ô.

## Danh sách chờ BA và dev

TCLOG_027, 028, 029, 030: chưa viết code. Còn thiếu màn liên kết ứng dụng lần đầu, cách xử lý khi nhập sai mã nhiều lần, cách đặt lại khi mất điện thoại. Cột H, I còn cần màn nhập mã, API gửi mã và thời hạn mã do dev cung cấp.

## File đã thêm hoặc sửa

- `tests/.../tests/login/LoginSessionTest.kt`: các ca ở bảng trên. Lớp kế thừa `BlockerTest` để có Blocked theo bước và phần hoàn nguyên.
- `data/.../fixture/FirstLoginData.kt`: mới, email và mật khẩu khởi tạo của TCLOG_033 theo cột G.
- `data/.../fixture/LoginNegativeData.kt`: chuỗi 1, 2 của TCLOG_026.
- `pages/.../common/LoginPage.kt`, `LayoutPage.kt`, `NavBarPage.kt`: bỏ các hàm chỉ phục vụ bốn ca mobile cũ. Tên hàm ghi ở `TRANG_THAI.md` mục 6. Phần mobile dùng chung (`DeviceProfile`, `DriverManager`) giữ nguyên vì module khác còn dùng.
- `.env.example`: ba khóa mới.

Hàm đăng nhập dùng chung không đổi.

## Khóa cấu hình mới

| Khóa | Dùng cho | Nội dung |
|---|---|---|
| `SF_TCLOG_CHECKPOINTS` | 033 | Thư mục đã có sẵn. Test ghi `operator-created.ready` kèm email cần tạo và chờ tệp `.confirmed` tối đa 10 phút. `operator-removed` làm tương tự khi dọn. |
| `SF_TCLOG_SELF_USER`, `SF_TCLOG_SELF_PASS` | 034 | Tài khoản Operator dùng riêng, mật khẩu 8–32 ký tự có chữ, số, ký hiệu. Trùng một trong bốn tài khoản vai trò thì test Blocked. |

## Lệnh kiểm và kết quả

Gradle chạy `--offline`, `-Pkotlin.compiler.execution.strategy=in-process`, từng lệnh một.

| Kiểm | Kết quả |
|---|---|
| `:tests:compileTestKotlin` | Đạt |
| 6 lớp kiểm thử offline (`MonitoringOfflineTest`, `PigHistorySpecTest`, `PigMarkupTest`, `SecretCaseMatchingTest`, `TableFileTest`, `ZoneGeometryTest`) | 23/23 đạt |
| Dry-run `-PincludeTags=TCLOG` | 28 mã, không trùng |
| Dry-run `-PincludeTags=TCLOG,manual` | 30 mã TCLOG, thêm 018 và 019. Thiếu đúng 027–030 |
| Dry-run toàn dự án | 496 bài, 473 TC_ID, không trùng. Mốc trước 498 bài, 475 TC_ID, giảm 4 ca cũ và thêm 2 ca mới |
| `git diff --check` | Không có lỗi |
| `:tests:secretScan` | Đạt với 4 khóa mật khẩu. `ENV_FILE` trỏ tới cấu hình của project chính, chỉ Gradle đọc |
| Chạy trên web test | Chưa chạy, không thuộc phạm vi lượt này |

Dry-run chỉ xác nhận danh sách ca, chưa chứng minh hành vi trên web.

## Chỗ có thể lệch giữa TC và sản phẩm

Theo mã nguồn sản phẩm do đầu mối chuyển lại, chưa kiểm trên web test. Expected vẫn giữ theo TC.

| TC_ID | TC yêu cầu | Theo mã nguồn |
|---|---|---|
| 033 bước 1, 2 | Đăng nhập lần đầu phải đổi mật khẩu trước khi vào web | Chưa có bước bắt buộc này. Nếu web test giống mã nguồn, ca sẽ Fail ở bước 1 thay vì Blocked. |
| 034 bước 1 | Có chức năng đổi mật khẩu ở thẻ tài khoản | Có API đổi mật khẩu, chưa có giao diện. |
| 034 bước 4, 5 | Phiên cũ hết hiệu lực sau khi đổi | Token cũ chưa bị thu hồi. |

## Các chỗ đăng nhập không qua hàm dùng chung

Khi web có MFA, các chỗ này cần sửa riêng vì không đi qua `loginAs`, `loginAndWait` hoặc `tokenOf`.

- `login/LoginSessionTest.kt`: `assertSignedIn`, `loginApi`, vì TCLOG kiểm từng bước đăng nhập.
- `installation/InstallationTest.kt`: `submitToHome`, `apiLogin`. `InstallationApplicationTest.kt`: TCINS_009.
- `nav/NavigationTest.kt`: TCNAV_004, `loginTo`, `submitLoginTo`, `checkApiLogin`.
- `dashboard/DashboardEventsTest.kt:368`, `role/RolePermissionTest.kt:352`: gọi thẳng `AuthApiClient().token`.
- Có qua `loginAndWait` nhưng đặt giới hạn thời gian riêng: `DashboardTrendTest:47`, `EdgeOverviewTest:558`, `InstallationFarmTest:159`, `LanguageSessionTest:258, 472`, `LayoutUxUiTest:581, 767`.

## Câu hỏi mới

| # | TC_ID | Câu hỏi | Đề xuất |
|---|---|---|---|
| 1 | TCLOG_006, 007, 008 | Cột F còn ghi tài khoản bị tạm khóa 15 phút sau 5 lần sai, trong khi đáp án đã chốt là không có chức năng khóa tài khoản. TCLOG_009 cũng nhập sai 6 lần liên tiếp bằng tài khoản System Admin. | Bỏ phần tạm khóa khỏi cột F. Nếu vẫn có khóa tạm thì TCLOG_009 cần thêm bước đặt lại số lần sai. Code hiện không đặt lại bộ đếm. |
| 2 | TCLOG_004, 031 với 027 | Bước 5 của 004 và 031 cần token ngay trong phản hồi `POST /api/auth/login` của System Admin. Bước 6 của 027 lại yêu cầu phản hồi này không có token dùng được khi chưa nhập mã. Cột F của 031 cũng chưa nhắc tới MFA. | Đổi 004 và 031 sang tài khoản Farm Manager như 003 và 025. |
| 3 | TCLOG_010 | Hai tài khoản tạo bằng "Add User" sẽ phải đổi mật khẩu ở lần đăng nhập đầu theo 033, nên không vào thẳng Dashboard bằng mật khẩu ở cột G. | Thêm "đã đổi mật khẩu khởi tạo" vào cột F, giống 030. |

Q18 (TCLOG_026) trong `CAN_RIN_CHOT.md` hỏi cách nghiệm thu phần chưa tự động hóa. Phần này nay đã có code, đề xuất đóng câu hỏi sau khi review.

## Muốn reviewer soi kỹ

- TCLOG_026: chuỗi 1, 2 khớp nguyên văn cột G, `observeDialogs` bắt được hộp alert.
- TCLOG_033: đăng ký dọn dẹp sau khi System Admin xác nhận đã tạo. Nếu xác nhận tới muộn quá 10 phút thì tài khoản phải gỡ tay.
- TCLOG_033, 034: `blocked(...)` nằm ngoài `assertAll` (PB-080).
