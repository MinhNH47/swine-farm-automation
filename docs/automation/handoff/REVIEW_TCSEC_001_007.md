# Review TCSEC_001_007
Commit: b561b93 (nền 1486aaa, code 8590136 và b4bec3d) · Ngày: 24/12/2026 · Kết luận: **Cần sửa** (lượt 1). Kết quả mới nhất ở mục [Lượt 3](#lượt-3)

Phạm vi: TCSEC_001, 002, 003, 005. Đã đọc `Testcases!A568:I574` trên sheet live và Review UI v2 tab 02, 03 (LOG-LOGIN, USER-LIST), 05, 06. R1–R6 cần xử lý trước khi chạy trên QA. R7–R10 có thể sửa cùng lượt.

## Kết quả chạy
Chưa chạy ca nào trên web và chưa gửi request nào tới QA. Kết luận dựa trên code, sheet, bài offline và dry-run.

| Lệnh | Kết quả |
|---|---|
| `git diff --check 1486aaa b561b93` | Đạt |
| `:tests:compileTestKotlin` | Đạt (lấy từ build cache) |
| `SecurityHelperOfflineTest`, `SecretCaseMatchingTest` | 5/5 và 3/3 đạt |
| Dry-run `*tests.security*` | 12 bài: 4 mã TCSEC, mỗi mã một lần, và 8 bài offline |
| Dry-run toàn dự án | 507 bài, 479 mã, không trùng. TCROLE 13, TCFACE 46, TCUSER 15, TCLOG 30, TCPIG 25, khớp bàn giao |
| `:tests:secretScan` | Đạt |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001, 002, 003, 005 | Chưa chạy | Chưa chạy | Chưa chạy | Chỉ dry-run |

## Lỗi
Đường dẫn file test tính từ `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/`.

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Luồng | `security/TokenPermissionTest.kt:157-166`; `UserApiClient.kt:15-22` | Request tạo System Admin được gửi khi chưa chắc xóa được. `createAdmin` chỉ kiểm `SF_TCSEC_REMOVE_USER_PATH` có giá trị. Dạng đường dẫn tới lúc xóa mới được kiểm, và `require` ném `IllegalArgumentException` mà `readForRestore` không bắt. Việc API có trả mã tài khoản cũng không được kiểm trước ở bước 2. Trái PB-082. | (a) Điền `DELETE /api/users/{userId}` theo thói quen của 5 khóa còn lại. (b) `GET /api/users` không trả `id`, `userId` (tab 05 không liệt kê trường này): bước 1 Blocked nhưng bước 2 vẫn gửi. Web nhận nhầm thì tài khoản System Admin ở lại QA. Web trả 403 thì cấu hình sai không lộ ra. | Trước khi gửi, kiểm dạng đường dẫn và kiểm danh sách hiện tại có mã tài khoản. Thiếu một trong hai thì Blocked bước 2. |
| R2 | Trung bình | Luồng | `security/TokenPermissionTest.kt:46-50, 119-130`; `PigCountingSpec.kt:44-47` | Dọn phiên chỉ dựa vào mã lô trong danh sách, bỏ qua mã phiên trong response của POST. Không thấy mã lô thì coi là sạch. Thấy dòng nhưng thiếu `sessionId` thì cả danh sách thành null và không phiên nào được hủy. `stopTime` khác kiểu chuỗi cũng bị coi là đang chạy, trái PLAYBOOK dòng 214. | (a) Web nhận token sửa, trả 2xx, lưu mã lô khác chuỗi đã gửi: bước 3 Fail, nhưng phần trả lại và bước 6 đều đạt trong khi phiên vẫn chạy. (b) Tab 05 ghi Session ID sinh lúc kết thúc phiên, nên phiên đang chạy có thể chưa có mã: báo lỗi nhưng không hủy được. | Nhận 2xx thì lấy mã phiên từ response để hủy. 2xx mà không tìm thấy phiên thì báo cần kiểm tay. Hỏi dev trường mã của phiên đang chạy. Chỉ coi `stopTime` là JSON null là đang chạy. |
| R3 | Trung bình | Luồng | `security/TokenPermissionTest.kt:46, 123-130, 143-146, 148, 161-166` | Phần trả lại chỉ đọc một lần, không chờ. Request hết giờ ở client vẫn có thể được web xử lý sau lần đọc này. Web mất kết nối ngắn lúc dọn cũng không được thử lại. `RolePermissionSupport.restorePermissions` đã có vòng chờ cho tình huống này. | Request nâng quyền hết 10 giây ở client. Teardown đọc thấy Operator nên không gửi request trả quyền, sau đó web ghi xong và tài khoản thành System Admin. Tương tự với tạo tài khoản và tạo phiên. | Ghi lại request không có response. Khi đó teardown theo dõi trong một khoảng có hạn, thấy dữ liệu đổi thì trả lại rồi đọc lại. Lỗi đọc trong khoảng này thì thử tiếp. |
| R4 | Trung bình | Logic | `security/TokenPermissionTest.kt:35, 79` | 002 kiểm `SF_OP_USER` thuộc nhóm Operator nhưng không kiểm `SF_FM_USER` thuộc Farm Manager. 001 không kiểm nhóm của `SF_OP_USER`. | `SF_FM_USER` là tài khoản Operator: 403 đến từ việc không có quyền thêm người dùng, bước 2 đạt sai và không kiểm được việc Farm Manager tạo System Admin. | Kiểm nhóm qua `accountOf` và `UserListSpec.roleKey` trước khi gửi, sai thì Blocked, như `RolePermissionTest.kt:350`. |
| R5 | Trung bình | Logic | `security/InjectionTest.kt:80-84`; `support/BlockerTest.kt:144-160` | `settle` coi mạng yên khi đã 1 giây không có request mới, không chờ response. `searchFor` lại chỉ xét response đã về. | Tìm với chuỗi thử mất hơn 1 giây và bảng trống trong lúc tải: 0 dòng nên đạt, mã 500 về sau không được ghi nhận. Nếu bảng giữ dòng cũ thì ca Fail sai. | Trong `searchFor`, chờ số response (kể cả lỗi -1) của `apiPrefix` bằng số request đã phát, rồi mới đọc bảng và mã lỗi. Hết giờ thì Fail. |
| R6 | Trung bình | Logic | `security/TokenPermissionTest.kt:40` | Token gốc không đọc được cả hai API thì ca Blocked, trong khi Expected bước 1 là 200. Đây là Blocked che Fail. | Web trả 401 hoặc 500 cho token Operator vừa đăng nhập: báo cáo ghi Blocked, không có Fail bước 1. | Vẫn assert bước 1 bằng 200 để ra Fail. Chỉ đánh dấu bước 2–6 là chưa kết luận được. Giữ 200 tới khi Q78 được chốt. |
| R7 | Thấp | Logic | `security/InjectionTest.kt:37-39, 101-111` | Lượt gọi sạch trả danh sách rỗng thì bước 4, 5 vẫn đạt. Bước 3 không kiểm có camera nào gán `vehicle`. PB-083 ghi bảng rỗng không chứng minh được gì. | QA chưa có phiên đếm nào: bước 4 so 0 với 0 và đạt. | Danh sách sạch rỗng thì vẫn kiểm mã trả về, sau đó Blocked bước tương ứng. |
| R8 | Thấp | Bảo mật | `support/AppTest.kt:92, 99`; `support/BlockerTest.kt:128`; `security/TokenPermissionTest.kt:75, 77, 84-85` | Đăng nhập lấy token, đọc nhóm quyền và danh sách tài khoản không truyền origin. Các request này theo redirect và theo cấu hình bỏ qua lỗi chứng chỉ. Request thử của TCSEC thì đã chặn redirect. | Web QA trả 307 sang máy khác cho `/api/auth/login`: body có mật khẩu được gửi theo. | Cho `tokenOf`, `userDirectory`, `permissionGroups` nhận origin tùy chọn, TCSEC truyền `qaOrigin()`. |
| R9 | Thấp | Luồng | `docs/automation/handoff/TCSEC_007_ZAP.md:12, 15` | Hướng dẫn tắt AJAX Spider để tránh request ghi, nhưng chưa nhắc Spider thường cũng có tùy chọn gửi form POST, mặc định bật theo tài liệu ZAP. | Chạy Spider thường với cấu hình mặc định trên trang có form HTML. | Thêm bước tắt gửi form POST trong tùy chọn Spider và xác nhận trên bản ZAP sẽ dùng. |
| R10 | Thấp | Luồng | `security/TokenPermissionTest.kt:19, 182` | Import `assertFalse` không dùng. Chuỗi "Edge Devices" viết lại dù đã có `EdgeDevicesPage.MENU_EN`. | Đọc file. | Xóa import, dùng hằng có sẵn. |

## Đối chiếu với Testcases
- Tên hàm, `@Tag`, tiền tố DisplayName của 4 ca khớp cột A. Tag `SecurityPermissionCase` khớp cột C.
- 001: đủ 6 bước, đòi đúng 401. Token A giữ chữ ký, Token B giữ dấu chấm cuối, đúng cột G. Bước 1 giữ 200 theo I568.
- 002: đủ 4 bước, đòi đúng 403. Bước 3 đọc bằng System Admin, bước 4 đăng nhập lại trên web và chờ sidebar tải xong.
- 003: đủ 5 bước. `hasPasswordOrHash` ở bước 3 vẫn bắt chuỗi hex dài. TCLOG_025 dùng cùng phép kiểm và đã Pass trên web, nên chưa có căn cứ coi là Fail sai.
- 005: đủ 5 bước, chỉ gửi GET và gõ vào ô tìm. Phần còn hở nêu ở R5, R7.
- 004, 006 chờ `tcppe` gộp, 007 chờ Q66. Bàn giao ghi đúng là chưa viết, không có hàm rỗng.

## Token, mật khẩu, địa chỉ
- Không thấy token, mật khẩu trong log, thông báo assertion, DisplayName hay tài liệu của diff. Log Token A chỉ ghi cách sửa. `ApiCall.toString` không in body, `BaseApiClient` chỉ nêu method và path khi lỗi mạng.
- Cả 4 ca tắt ảnh, video, trace qua `UserTestSupport.captureSessionArtifacts`.
- 7 khóa mới trong `.env.example` để trống. Diff không thêm địa chỉ nội bộ.
- Thiếu hoặc sai `SF_CAM_QA_ORIGIN` thì `serverUrl` là null nên không có request kiểm kết nối, sau đó `qaOrigin()` cho Blocked.

## Hồi quy phần chuyển hàm
Không thấy hồi quy trong code. Chưa kiểm bằng lượt chạy web.

| Phần | Kết quả đối chiếu với 1486aaa |
|---|---|
| `independently`, `confirmedCall`, `readForRestore`, `permissionGroups` | Thân hàm giống hệt bản cũ ở `RoleTestSupport`. Bản riêng của `PermissionGroupsTest` (TCUSER) có cùng assertion và thông báo |
| `requireDefaultPermissions`, `DefaultPermissions` | Cùng bảng quyền, cùng phép so, cùng thông báo Blocked. Nơi gọi: `RoleApiTest`, `RoleScreenTest`, `RolePermissionSupport`, `SecurityTestSupport` |
| `settle` | Giữ thứ tự và thời hạn 1,5 giây. Lần chờ đầu chuyển từ `navBar` sang `view`, hai page cùng một tab ở TCFACE. Nơi gọi: `FaceLogTest`, `FaceProfilesTest`. Điểm hở ở R5 có sẵn từ bản cũ |
| `LoginResponseSpec.hasPasswordOrHash` | Bằng phép kiểm cũ cộng khóa tên đúng `hash`. Ảnh hưởng TCLOG_003, TCLOG_025 và hai file `InstallationApplicationTest`, `InstallationHttpsTest`. Các ca này sẽ Fail nếu phản hồi có khóa `hash`. Cần để ý ở lượt web kế tiếp |
| `ConfiguredApiClient`, `FaceApiClient` | Tham số origin mặc định null nên nơi gọi cũ giữ hành vi. `profiles(offset)` gửi cùng query |

## Tài liệu bàn giao
Số dòng của 4 ca, số khóa cấu hình, số bài dry-run và danh sách file khớp code. Review UI v2 tab 06 không có dòng mới sau 188. Sau khi sửa, cập nhật cột hoàn nguyên của 001, 002 theo R1–R3 và câu về Blocked ở mục "001 · bước 1" theo R6.

## Phân loại TC lỗi
| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| — | — | — | Chưa chạy trên web nên chưa có ca lỗi |

## Giới hạn của lượt review
- Chưa chạy web, chưa gọi API, chưa quét ZAP. Chưa xác nhận được locator, thời gian tải bảng, schema thật của `/api/users` và `/api/pig-counting/sessions`.
- Các kịch bản hỏng ở R1–R8 suy ra từ đọc code, chưa tái hiện bằng lượt chạy.
- Mặc định của Spider ở R9 lấy theo tài liệu ZAP, chưa kiểm trên bản cài.

## Cần chốt
- Q78: bước 1 của 001 là 200 hay 403. Q65: khóa `cpf_user`. Q66: cách chạy ZAP. Q51: lịch chạy trên QA.
- Hỏi dev: `GET /api/users` có trả mã tài khoản không, và phiên đếm đang chạy có `sessionId` không.

## Đề xuất thêm vào PLAYBOOK
- Kiểm đủ điều kiện dọn (dạng request, có mã bản ghi) trước khi gửi request có thể ghi, không đợi tới lúc dọn.
- Kiểm "không có lỗi máy chủ" thì chờ mọi request đã phát có response rồi mới kết luận.

## Việc tiếp theo cho agent code
Sửa R1 trước, rồi R2–R6. R7–R10 làm cùng lượt nếu được. Thêm bài offline cho phần kiểm đường dẫn xóa và phần nhận diện phiên. Cập nhật bàn giao và gửi hash mới để review lượt 2.

## Lượt 2
Commit: 2495562 (tiếp theo b561b93) · Ngày: 25/12/2026 · Kết luận: **Cần sửa**

R1–R10 đã xử lý, riêng R5 còn một phần (R12). Bản sửa sinh ra R11 mức Cao: phần dọn của 001 có thể hủy phiên đếm không do test tạo. Cần sửa R11 và R12 trước khi chạy trên QA.

### Kết quả kiểm
Chưa chạy web, chưa gửi request tới QA, chưa quét ZAP.

| Lệnh | Kết quả |
|---|---|
| `git diff --check b561b93 2495562` | Đạt |
| `:tests:compileTestKotlin` | Đạt (lấy từ build cache) |
| `SecurityHelperOfflineTest`, `SecretCaseMatchingTest` | 7/7 và 3/3 đạt |
| Dry-run `*tests.security*` | 14 bài: 4 mã TCSEC, mỗi mã một lần, và 10 bài offline |
| Dry-run toàn dự án | 509 bài, 479 mã, không trùng. Số ca từng nhóm giữ như lượt 1 |
| `:tests:secretScan` | Đạt |

Nhánh review sau khi gộp 2495562 chỉ khác commit này ở file REVIEW.

### Trạng thái R1–R10
| Mã | Kết luận | Căn cứ trong code |
|---|---|---|
| R1 | Đã sửa | `TokenPermissionTest.kt:183-185` kiểm dạng đường dẫn xóa và mã của mọi tài khoản trước khi gửi, thiếu thì Blocked |
| R2 | Đã sửa, sinh R11 | 2xx mà không thấy phiên và chưa hủy được thì báo kiểm tay (dòng 142). Dòng thiếu `sessionId` không còn làm mất cả danh sách. `stopTime` chỉ là đang chạy khi JSON null |
| R3 | Đã sửa, còn R13, R14 | Không có response hoặc 5xx thì theo dõi đủ 20 giây, lỗi đọc thì thử lại tới hết hạn |
| R4 | Đã sửa | `requireWriteRun` kiểm nhóm của `SF_OP_USER` ở 001, thêm `SF_FM_USER` ở 002, sai thì Blocked |
| R5 | Sửa một phần, xem R12 | Mã 5xx về muộn đã được ghi nhận. Bảng vẫn có thể bị đọc trước khi vẽ xong |
| R6 | Đã sửa | Bước 1 luôn được assert 200, chỉ bước 2–6 thành chưa kết luận |
| R7 | Đã sửa | Danh sách sạch rỗng thì Blocked, xét sau assertion nên không che Fail |
| R8 | Đã sửa | `tokenOf`, `userDirectory`, `permissionGroups` dùng `apiOrigin`, TCSEC trả về `qaOrigin()` |
| R9 | Đã sửa | Hướng dẫn có bước tắt gửi form của Spider |
| R10 | Đã sửa | Import đã xóa, dùng `EdgeDevicesPage.MENU_EN` |

### Lỗi mới
| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R11 | Cao | Luồng | `security/TokenPermissionTest.kt:30-31, 120, 139-147`; `PigCountingSpec.kt:45-52` | Mã phiên lấy từ mọi response của POST, không xét mã trả về và không kiểm phiên đó có mang mã lô của test. Danh sách lại được lọc theo bất kỳ giá trị nào trùng mã phiên, không riêng trường `sessionId`. | (a) Web bỏ qua chữ ký, camera đang đếm thật. POST trả 409, hoặc 200, kèm `sessionId` của phiên đang chạy. `cancelSession` tìm thấy phiên đó và gửi lệnh hủy bằng token System Admin, dữ liệu đếm thật bị mất. (b) Mã phiên là chuỗi số như "12": dòng khác có số đếm 12 cũng khớp và bị hủy. | Chỉ lấy mã phiên khi response là 2xx. So mã phiên đúng trường `sessionId`. Đọc danh sách trước khi gửi, không hủy phiên đã có từ trước. Dòng tìm theo mã phiên mà mang mã lô khác thì không hủy, chỉ báo kiểm tay. Thêm bài offline cho các trường hợp này. |
| R12 | Trung bình | Logic | `support/BlockerTest.kt:144-159`; `security/InjectionTest.kt:83-93` | Có response chưa có nghĩa bảng đã vẽ xong. Khi response về sau hơn 1 giây, hai lần đọc bảng diễn ra ngay sau đó, cách nhau rất ngắn. `allAnswered` chỉ so số lượng, nên response của request phát trước `clearNetwork` cũng được tính. | (a) Tìm kiếm mất 1,5 giây, bảng đang ở trạng thái tải: hai lần đọc đều 0 dòng, bước 1 hoặc 2 của 005 đạt dù bảng sau đó hiện mọi bản ghi. (b) Một request `/api/faceid/` cũ trả lời sau `clearNetwork`: số đếm đã đủ trong khi request tìm kiếm còn chờ. | Sau `allAnswered`, đòi bảng giữ nguyên một khoảng (ví dụ 500 ms). Ghép response với đúng request đã phát sau `clearNetwork`. |
| R13 | Thấp | Luồng | `security/TokenPermissionTest.kt:166-171, 190-194` | 002 chưa xét trường hợp web trả 2xx như 001. | (a) Tạo tài khoản trả 2xx nhưng danh sách không thấy email: phần trả lại báo sạch. (b) Nâng quyền trả 2xx, sau đó `GET /api/users` lỗi suốt lúc dọn: request trả quyền không được gửi lần nào. Hai trường hợp đều đã Fail ở bước 1 hoặc 2. | 2xx mà không thấy tài khoản thì báo kiểm tay. Nâng quyền được nhận mà chưa đọc được danh sách thì vẫn gửi request trả quyền. |
| R14 | Thấp | Luồng | `security/SecurityTestSupport.kt:40-47`; `security/TokenPermissionTest.kt:139` | Vòng dọn chỉ xử lý hết giờ. `waitUntil` hết giờ khi web mất kết nối sẽ ném lỗi kết nối trước khi tới câu "cần kiểm tay". Body 200 rỗng làm `FaceSpec.rows` ném exception ngoài `readForRestore`, vòng lặp dừng ngay. Giữa hai lượt không có khoảng nghỉ, nên lệnh hủy, xóa hoặc trả quyền bị từ chối sẽ được gửi lại liên tục trong 30 giây. | Tắt web lúc dọn: báo cáo ghi không kết nối được máy chủ, phần còn sót chỉ có trong log "Trả lại: …". | Giữ câu nêu dữ liệu cần kiểm tay khi mất kết nối. Đưa bước đọc JSON vào trong `readForRestore`. Giãn mỗi lượt khoảng 1–2 giây. |

### Đã kiểm, không thấy lỗi
- `restoreUntilClean` không báo sạch khi chưa đọc được dữ liệu. 401 và 403 thì chỉ đọc, không gửi request ghi.
- Lệnh xóa tài khoản chỉ nhắm email `sec<mã chạy>@test.local`. Request trả quyền chỉ nhắm mã của `SF_OP_USER`.
- `Attempt.uncertain` là true khi chưa có response hoặc 5xx, `accepted` chỉ đúng với 2xx. Với 5xx, ca dài thêm khoảng 40 giây mỗi request do theo dõi ở cả lúc kiểm và lúc teardown.
- `apiOrigin` mặc định null, chỉ `SecurityTestSupport` ghi đè, nên module khác gửi request như trước.
- `settle` ở TCFACE: request đã có response thì không đổi. Request không bao giờ trả lời thì mỗi lượt chờ thêm tối đa `SF_TIMEOUT_MS`, sau đó đi tiếp như bản cũ. Điểm hở R12 cũng áp cho `FaceLogTest`, `FaceProfilesTest`.
- Bước 3 của 005 gọi thêm một GET không có `zone` để đối chứng, không ghi dữ liệu.
- Không thấy token, mật khẩu hay địa chỉ nội bộ trong phần thêm mới. Số dòng, số bài và mô tả trong bàn giao khớp code, trừ câu "R5 đã sửa" cần cập nhật theo R12.

### Giới hạn
Các kịch bản R11–R14 suy ra từ đọc code và mã nguồn `waitForCondition` của Playwright 1.60, chưa tái hiện bằng lượt chạy. Phần dọn và `allAnswered` chưa có bài offline.

### Cần chốt
Q78, Q65, Q66, Q51 giữ như lượt 1. Hỏi thêm dev: POST tạo phiên khi camera đang đếm trả mã nào, có kèm `sessionId` của phiên đang chạy không, và camera dùng cho 001 có dành riêng không.

### Việc tiếp theo cho agent code
Sửa R11 trước, rồi R12. R13, R14 làm cùng lượt nếu được. Gửi hash mới để review lượt 3.

## Lượt 3
Commit: 656bfc6 (tiếp theo 2495562) · Ngày: 25/12/2026 · Kết luận: **Đạt** phần code, chưa chạy trên web

R5, R11, R12, R13, R14 đã xử lý đúng. Không thấy lỗi mức Cao hoặc Trung bình mới. R15, R16 mức Thấp, không chặn việc gộp nhánh. R15 nên xong trước khi điền `SF_TCSEC_API_START_SESSION`.

### Kết quả kiểm
Chưa chạy web, chưa gửi request tới QA, chưa quét ZAP.

| Lệnh | Kết quả |
|---|---|
| `git diff --check 2495562 656bfc6` | Đạt |
| `:tests:compileTestKotlin` | Đạt (lấy từ build cache) |
| `SecurityHelperOfflineTest`, `SecretCaseMatchingTest` | 9/9 và 3/3 đạt |
| Dry-run `*tests.security*` | 16 bài: 4 mã TCSEC, mỗi mã một lần, và 12 bài offline |
| Dry-run toàn dự án | 511 bài, 479 mã, không trùng. Số ca từng nhóm giữ như lượt 2 |
| `:tests:secretScan` | Đạt |

Nhánh review sau khi gộp 656bfc6 chỉ khác commit này ở file REVIEW.

### Trạng thái các mục còn mở
| Mã | Kết luận | Căn cứ trong code |
|---|---|---|
| R5 | Đã sửa | Phần còn lại nằm ở R12 |
| R11 | Đã sửa | `createdSessionId` và `markedSessions` đã xóa. `cancelSession` chỉ hủy dòng mang mã lô của lượt chạy, lấy mã từ đúng trường `sessionId` của dòng đó. Response 409 hoặc 2xx kèm mã phiên khác không dẫn tới lệnh hủy nào. Mã lô có sẵn trong danh sách trước khi gửi thì Blocked |
| R12 | Đã sửa | `NetworkRecorder.pending` ghép theo chính đối tượng `Request`, nên response của request trước `clear()` không còn được tính. `settle` đòi bảng giữ nguyên 500 ms liên tục, có thay đổi thì tính lại từ đầu |
| R13 | Đã sửa | Tạo tài khoản nhận 2xx mà không thấy email và chưa xóa được thì báo kiểm tay. Nâng quyền nhận 2xx hoặc chưa rõ kết quả, danh sách lại không đọc được, thì request trả quyền vẫn được gửi |
| R14 | Đã sửa | Khoảng nghỉ tự đúng sau 1,5 giây nên không rơi vào nhánh kiểm kết nối, vòng dọn đi hết hạn và nêu câu "cần kiểm tay". Khi web đã mất kết nối, `BaseTest` vẫn đặt lỗi kết nối lên đầu, câu này nằm ở phần Suppressed của stack trace. Body 200 rỗng trả null, vòng dọn thử lại |

### Lỗi mới
| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R15 | Thấp | Cấu hình | `.env.example:577`; `handoff/TCSEC_001_007.md:47` | Điều kiện camera dành riêng cho test chỉ ghi trong bàn giao. Dòng hướng dẫn ở `.env.example`, nơi người chạy điền body, chỉ nói body hợp lệ có `{batch}`. Code không kiểm được điều này. | Người chạy điền body với camera đang dùng thật. Web bỏ qua chữ ký thì phiên của test được mở trên camera đó tới khi phần dọn hủy xong. | Thêm vào chú thích của `SF_TCSEC_API_START_SESSION`: camera trong body phải dành riêng cho test, không có phiên đang đếm. |
| R16 | Thấp | Bài kiểm | `security/SecurityHelperOfflineTest.kt`, bài `responseOfAnOlderRequestDoesNotAnswerTheNewOne` | Bài này không phát hiện được nếu `NetworkRecorder.clear()` quên xóa `pending`. | Suy theo code: bỏ `pending.clear()` thì sau khi `old` có response vẫn còn 1 request chờ, sau `search` còn 0, hai assertion đều đạt. Trên web, request cũ bị treo sẽ làm `allAnswered` luôn false và 005 báo lỗi sai. | Thêm assertion `pendingRequests().size` bằng 1 ngay sau khi phát `search`, trước `answer(old)`. |

### File dùng chung
- **`NetworkRecorder`, mốc giờ media.** Bytecode sau biên dịch giữ đúng thứ tự: lấy khỏi map, kiểm loại `media`, rồi mới gọi `timing()` và gán mốc. Request không phải media không gọi `timing()`. `PlaybackVideoTest:262-279`, nơi duy nhất trong tests đọc `mediaStartedAtEpochMs`, nhận giá trị như trước. `apiCalls`, `startedRequests`, `documentRequests` không đổi, nên các module chỉ dùng những hàm này không bị ảnh hưởng.
- **`BaseTest.pendingRequests`.** Chỉ đọc. Nơi gọi duy nhất là `BlockerTest.allAnswered`.
- **`settle` ở TCFACE.** `FaceLogTest.reloadLog` và `FaceProfilesTest.reloadList` chờ thêm khoảng 0,5 giây mỗi lượt. Bảng không đứng yên thì chờ tối đa `SF_TIMEOUT_MS` rồi đi tiếp như trước.
- **`FaceSpec.rows`.** Chỉ đổi khi body rỗng hoặc là một giá trị đơn: trước ném exception, giờ trả null. Các nơi gọi ở TCFACE, TCFMON, TCSEC và `PigCountingSpec` đều đã xử lý null thành Blocked, Fail hoặc chưa đọc được.
- **`UserListSpec.directory`.** Trước đây body 200 rỗng thành danh sách rỗng, giờ là null. `AppTest.userDirectory`, `InstallationFarmTest`, `PasswordExposureTest` dừng ở assertion về schema. `LayoutUxUiTest` Fail ở bước 3 như trước.

### Bài offline mới
| Bài | Bắt được | Chưa bắt được |
|---|---|---|
| `cleanupKeepsWatchingLateWritesAndStopsAtTheLimit` | Dừng ngay khi vừa sạch, bỏ qua lần ghi muộn, báo sạch khi hết giờ. Số lượt đọc 1, 4, 6, 9 đúng khi tính tay | Việc `restoreUntilClean` truyền đúng 20 giây, 30 giây |
| `attemptSeparatesRefusedAcceptedAndUncertain` | Phân loại sai 401, 403, 409, 2xx, 5xx và trường hợp chưa có response | Quyết định dọn dựa trên hai cờ này trong `cancelSession`, `removeCreated`, `restoreRole` |
| `onlySessionsOfTheRunBatchAreFound` | Nhận nhầm phiên của mã lô khác, mã lô khớp một phần, body rỗng | Không có |
| `responseOfAnOlderRequestDoesNotAnswerTheNewOne` | Đếm số lượng hoặc ghép theo path thay vì theo request | Quên xóa `pending` (R16), khoảng ổn định 500 ms của `settle` |

### Đã kiểm, không thấy lỗi
- `cleanWithin` không thể báo sạch trước khi hết thời gian theo dõi, và luôn đọc lại sau lượt sửa cuối trước khi báo sạch.
- Lệnh xóa hoặc hủy đã có hiệu lực nhưng mất response thì phần dọn có thể báo kiểm tay dù dữ liệu đã sạch. Hướng sai này an toàn.
- Số dòng, số bài và mô tả trong bàn giao khớp code. Không thấy token, mật khẩu hay địa chỉ nội bộ trong phần thêm mới.

### Giới hạn
- Kết luận dựa trên đọc code, bài offline và dry-run. Phần "Bắt được" và R16 là suy theo code, chưa sửa thử code để chạy lại.
- Bảng vẽ chậm hơn 500 ms sau khi có response vẫn có thể bị đọc sớm. Cần xem ở lượt chạy web đầu tiên của 005.
- 001, 002 chưa có request do dev xác nhận nên phần dọn chưa được chạy thật lần nào.

### Cần chốt
Q78, Q65, Q66, Q51 giữ như lượt 1. Các câu hỏi dev ở lượt 2 về mã trả khi camera đang đếm và camera dành riêng vẫn mở.

### Việc tiếp theo cho agent code
Sửa R15, R16 khi tiện, không cần thêm lượt review riêng. Cập nhật dòng TCSEC trong `TONG_HOP_AUTOMATION.md` theo kết luận này.
