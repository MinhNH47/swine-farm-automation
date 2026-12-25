# Review TCLOG_TC25

Commit: `85200222706272032a1115be42d743854ba2d8af` (tài liệu `3b0b3b3`), nền `1486aaa` · Ngày: 25/12/2026 · Kết luận: **Cần sửa** (phạm vi offline)

Không có lỗi mức Cao. Còn 3 lỗi mức Trung bình và 1 lỗi mức Thấp. R1, R2 có từ trước commit này, nêu ở đây vì mốc so là sheet hiện tại.

Nguồn: đọc trực tiếp `Testcases!A42:I75` ngày 25/12/2026, đối chiếu E–I với code trước khi mở bàn giao.

## Kết quả chạy

Chưa chạy ca nào trên web, chưa gửi request tới QA. Gradle chạy `--offline`, từng lệnh một.

| Lệnh hoặc phạm vi | Kết quả |
|---|---|
| `:tests:compileTestKotlin` | Đạt. Các module lấy kết quả biên dịch từ build cache, không biên dịch lại từ đầu |
| 6 lớp offline: `MonitoringOfflineTest`, `PigHistorySpecTest`, `PigMarkupTest`, `SecretCaseMatchingTest`, `TableFileTest`, `ZoneGeometryTest` | 23/23 đạt. Không lớp nào kiểm riêng code TCLOG |
| Dry-run `-PincludeTags=TCLOG` | 28 mã, không trùng |
| Dry-run `-PincludeTags=TCLOG,manual` | 30 mã TCLOG, thêm 018 và 019 |
| Dry-run toàn dự án | 496 bài, 473 TC_ID, không trùng |
| `git diff --check 1486aaa 3b0b3b3` | Không có lỗi |
| `:tests:secretScan` | Đạt với 4 khóa mật khẩu |

Dry-run chỉ xác nhận danh sách ca, không chứng minh hành vi trên web.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Trung bình | Logic | `LoginSessionTest.kt:531`, `LoginSessionTest.kt:1155`, `LoginPage.kt:353` | Mã 429 (giới hạn tần suất) được tính là "bị từ chối 4xx". Cột F của 006–008 ghi không quá 10 lần đăng nhập mỗi phút. Riêng 008 bước 5 đã loại 429 | Chạy cả nhóm TCLOG: 006–009 có khoảng 17 lần gọi đăng nhập liền nhau. Nếu máy chủ đang trả 429, bước API của 005, 006, 007, 009, 011, 012, 026 vẫn đạt dù dữ liệu chưa được kiểm. 005 bước 6 và 007 bước 9 so hai mã 429 với nhau cũng thấy bằng nhau. Nếu web hiện cùng câu báo lỗi cho 429 thì bước trên giao diện cũng đạt sai | Trong `assertDeniedApi` và `rejectedDetail`, loại 429 trước khi kiểm 4xx. Ở giao diện, gặp 429 từ `POST /api/auth/login` thì kết thúc Blocked với lý do giới hạn tần suất, đặt ngoài `assertAll` (PB-080) |
| R2 | Trung bình | Logic | `LoginResponseSpec.kt:12`, dùng ở `LoginSessionTest.kt:918` | TCLOG_026 bước 9–11 yêu cầu body không lộ câu lệnh SQL hay stack trace. Biểu thức `INTERNAL_ERROR` không nhận ra câu lệnh SQL. Stack trace nằm trong chuỗi JSON cũng bị bỏ sót vì xuống dòng đã thành `\n`. Ca này vừa bỏ `partial` nên kết quả sẽ được hiểu là đủ | Thử cùng biểu thức với 6 body mẫu: body có `[SQL: SELECT … FROM users WHERE …]`, stack trace kiểu Node, Java trong JSON và dòng `File "…", line N` đều không bị bắt. Chỉ bắt được `Traceback` | Kiểm trên cả body gốc và các chuỗi đã giải mã từ JSON. Thêm mẫu câu lệnh SQL (`SELECT … FROM`, `INSERT INTO`, `UPDATE … SET`, `DELETE FROM`, `[SQL:`) và `File "…", line N`. Không bắt nhầm chuỗi `' OR '1'='1' --` khi máy chủ trả lại dữ liệu đã nhập. Thêm bài offline cho các mẫu này |
| R3 | Trung bình | Logic | `LoginSessionTest.kt:1036–1040`, `LoginSessionTest.kt:1004` | TCLOG_033 bước 1 chỉ kiểm không có câu báo sai mật khẩu và không có sidebar, chuông. Đăng nhập hỏng theo cách khác vẫn qua bước 1, 2 rồi kết thúc Blocked với lý do "chưa có màn đổi mật khẩu" | `POST /api/auth/login` trả 500 cho tài khoản mới, hoặc web đứng yên ở form đăng nhập. Bước 2 mở `/events` bị đưa về `/login` nên cũng đạt. Lỗi sản phẩm bị ghi thành Blocked | Lấy phản hồi bằng `loginPage.loginResponse(loginPage::submitByClick)`, kiểm không phải 5xx. Sau thời gian chờ, nếu nút "Sign In" của form đăng nhập còn hiện thì Fail ở bước 1. Chỉ Blocked khi web đã rời form đăng nhập mà chưa nhận diện được màn mới |
| R4 | Thấp | Luồng | `LoginSessionTest.kt:974`, `LoginSessionTest.kt:987`, `LoginSessionTest.kt:1008` | 032, 033, 034 thuộc nhóm C trong `TINH_TRANG_TC_10_MODULE.md`. `PROMPT_MODULE.md` mục 4 yêu cầu nhóm C gắn `manual` hoặc `real-data`, ba ca này chỉ có `partial` | Đã khai báo `SF_TCLOG_CHECKPOINTS` rồi chạy mặc định: 033 chờ người xác nhận tối đa 10 phút, thêm tối đa 10 phút khi dọn | Thêm `@Tag("manual")` cho 033. Với 032, 034, gắn theo quy ước hoặc ghi lý do giữ `partial` trong bàn giao |

## Đối chiếu sheet và code

- 34 mã trên sheet, 30 mã có code. Thiếu đúng 027–030 (MFA) theo quyết định đã chốt. Không dư, không trùng.
- Cả 30 ca khớp tên hàm, tag TC_ID, tag loại kịch bản, tag hệ điều hành. DisplayName khớp nguyên văn cột E.

| TC_ID | Kết quả đọc code |
|---|---|
| 001, 002, 004, 010, 013–025, 031 | Đủ bước và Expected, đúng dữ liệu và tài khoản. 019 bước 12 cần dev xác nhận |
| 003 | Đủ. Đã dùng Farm Manager ở cả giao diện và API. 025 cũng vậy |
| 005, 006, 007, 009, 011, 012 | Đủ bước, còn R1. 013, 014 cũng nhận 429 ở bước cần có POST |
| 008 | Đủ. Bước 5 đã so mã do dev xác nhận và loại 429 |
| 026 | Ba chuỗi khớp nguyên văn cột G ở giao diện và API. Bộ bắt hộp thoại gắn trước khi nhập. Còn R1, R2 |
| 032 | Kiểm bước 7, bước 1–6 làm tay theo cột F |
| 033 | Kiểm được một phần bước 1, 2 và bước 7. Bước 3–6 chưa có code. Còn R3, R4 |
| 034 | Kiểm Pre-condition, Blocked ở bước 1. Bước 1–7 chưa có code |

## Các điểm được yêu cầu soi kỹ

- 033: mã chạy tạo email riêng mỗi lần, không đụng tài khoản dùng chung. Phần dọn được đăng ký sau khi có xác nhận đã tạo và chạy cả khi test lỗi. Dev không xác nhận đã gỡ thì ca Fail, đúng quy ước không đổi lỗi hoàn nguyên thành Blocked. Xác nhận tạo tới sau 10 phút thì tài khoản phải gỡ tay, thông báo đã nêu.
- 034: chặn trùng bốn tài khoản vai trò, không đổi mật khẩu nào nên chưa cần hoàn nguyên. Lý do Blocked đúng vì vị trí và chữ của chức năng do dev cung cấp. Khi viết bước 3 cần thêm hoàn nguyên và chặn trùng cả `SF_OP8_USER`, `SF_OP32_USER`.
- Kế thừa `BlockerTest`: không đổi hành vi các ca cũ. `restoreEnvironment` không có việc khi ca không đăng ký dọn và chạy trước khi đóng trình duyệt. `EN`, `VI` trong lớp vẫn là bộ nhãn riêng. Các lệnh `blocked` nằm ngoài `assertAll`.
- Hàm đã xóa: không còn nơi gọi ở `LoginPage`, `LayoutPage`, `NavBarPage`. Các ca mobile của module khác dùng `NavBarPage.openMobileMenu`, `mobileMenuVisible`, `mobileSidebarOverlaysContent` và `LayoutPage.isMobileMenuVisible`, đều còn. Tên hàm đã ghi ở `TRANG_THAI.md` mục 6.
- Bảo mật: không có mật khẩu, token trong log, thông báo assertion, tệp checkpoint. Không có tên người, mã yêu cầu, số câu hỏi trong code của commit. `SF_TCLOG_SELF_PASS` được `TraceRedactor` và `secretScan` nhận theo hậu tố `_PASS`.
- `FirstLoginData.INITIAL_PASSWORD` là hằng số theo cột G. Giá trị này không nằm trong danh sách che của trace, nên trace khi 033 Fail còn chứa mật khẩu khởi tạo. Không tính lỗi vì sheet quy định giá trị và tài khoản được gỡ ở bước 7. Cần gỡ tài khoản đúng hạn.
- Không thấy code chết hoặc trùng lặp do commit này tạo ra.

## Phân loại TC lỗi

Chưa có lượt chạy web nên chưa có ca để phân loại.

## Chưa kiểm được

- Hành vi thật của 30 ca trên web test, gồm locator, thời gian chờ, màu và phản hồi API.
- Máy chủ có áp giới hạn 10 lần đăng nhập mỗi phút hay khóa tạm hay không.
- 018, 019 cần dev xác nhận thời hạn phiên. 025 cần đích HTTPS cho bước 6.
- Các nhận định về mã nguồn sản phẩm trong bàn giao (033, 034) chưa được kiểm lại.

## Chờ chốt

Ba câu hỏi trong bàn giao hợp lý, giữ nguyên để gửi người phụ trách QA. Về câu 1, cột F của 006–008 yêu cầu số lần sai bằng 0 và có khóa tạm sau 5 lần, `HOI_DAP_DA_CHOT.md` ghi không có khóa tài khoản. 006 và 008 chưa tự đặt lại số lần sai. Nếu có khóa tạm, 009 với 6 lần sai liên tiếp sẽ khóa tài khoản System Admin dùng chung, nên cần chốt trước lượt chạy web.

## Đề xuất thêm vào PLAYBOOK

- Kiểm "bị từ chối 4xx" ở API đăng nhập thì loại 429, để giới hạn tần suất không bị tính là kết quả đúng.
- Tìm stack trace trong phản hồi JSON thì giải mã chuỗi trước, vì xuống dòng trong body gốc là `\n`.

## Việc tiếp theo

1. Sửa R1, R2, R3 trong `LoginSessionTest.kt`, `LoginResponseSpec.kt`. Thêm bài offline cho R2.
2. Xử lý R4 hoặc ghi lý do vào bàn giao.
3. Gửi hash mới để review lượt 2, sau đó mới xếp lịch chạy web.
