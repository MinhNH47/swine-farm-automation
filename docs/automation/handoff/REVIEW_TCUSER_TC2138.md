# Review TCUSER_TC2138
Lượt 2: `cbdde69` · Ngày: 26/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline, xem [Lượt 2](#lượt-2)

Lượt 1: code `135b4e8`, bàn giao `a41246c` (nền `6f9678d`) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

TC lấy từ `tc/TCUSER.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA. Có 2 lỗi mức Cao (TCUSER_020 và 028 có thể Pass sai), 3 lỗi Trung bình, 5 lỗi Thấp. 8 file chép từ `3ee0efc` và phần trả quyền của 026–029 không có lỗi.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 17 lớp offline | 89/89 Pass, 0 Skip |
| Dry-run TCUSER, gồm `manual` | 29 ca, 29 mã, không trùng |
| Dry-run toàn dự án | 571 bài, 482 TC_ID, không trùng mã |
| `git diff --check` trên `6f9678d..a41246c` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

R2 và R4 được thử trên bản clone tạm bằng trang HTML tự viết, trình duyệt ngắt mạng. Các lỗi còn lại kết luận từ việc đọc code.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Cao | Logic | `UserLifecycleTest.kt:177` | Bước 6 của TCUSER_020 chỉ gọi `firstLogin(changed, 6)` và bỏ qua `entered`. Hàm này trả về bình thường khi web không báo sai mật khẩu và form đăng nhập đã biến mất, kể cả khi sidebar không hiện. Expected 6 là đăng nhập thành công, web đòi đổi mật khẩu thì đổi theo hướng dẫn. Xếp Cao theo README (test pass sai) | Sau khi bấm đăng nhập bằng mật khẩu mới, web ra trang trắng, trang lỗi hoặc màn đổi mật khẩu: bước 6 vẫn đạt | Dùng `enterWith(changed, 6)`: vào được web thì đạt, màn chưa nhận diện được thì Blocked như bước 1 |
| R2 | Cao | Logic | `PermissionChangeTest.kt:248-254` | Bước 3 của TCUSER_028 bấm ngay khi nút thêm camera vừa hiện sau F5, rồi coi 1 giây không thấy hộp là nút đã khóa. Nút chưa sẵn sàng vì trang còn tải quyền cũng cho kết quả đó. Xếp Cao vì đây là ý chính của ca, điều kiện xảy ra là trang tải chậm hơn thao tác | Trang giả có nút bị khóa lúc đầu, 1,5 giây sau bấm được và mở hộp: phép kiểm hiện tại đạt, bấm lại sau khi trang tải xong thì hộp mở | Gọi `waitForQuietNetwork(view)` trước khi bấm và kiểm thêm nút đang bị khóa. Thêm bài offline cho nút sẵn sàng muộn. `RoleTestSupport.assertAddLocked` (dòng 216) có cùng cách kiểm, nên sửa chung một hàm |
| R3 | Trung bình | Bảo mật | `UserAccessTest.kt:168` | `target()` chỉ loại 4 tài khoản của `Role`. Các tài khoản đăng nhập khác của automation (`SF_OP8_USER`, `SF_OP32_USER`, `SF_TCLOG_SELF_USER`, `SF_PIGPRO2_USER`, `SF_TCINS_*_USER`) không bị loại, trong khi `.env.example:354-355` ghi tài khoản đích phải khác mọi `SF_*_USER`. Ba khóa đầu là nhóm Operator nên qua được cả phép kiểm nhóm | Khai `SF_TCUSER_TARGET_USER` trùng `SF_TCLOG_SELF_USER`, `DISPOSABLE=true`. Web lỡ nhận lệnh xóa thì mất tài khoản của TCLOG_034 | So với mọi khóa tài khoản đăng nhập web đã khai, trùng thì Blocked trước khi gửi |
| R4 | Trung bình | Bảo mật | `UserFormPage.kt:40`, gọi ở `AccountTestSupport.kt:69`, `UserLifecycleTest.kt:159` | `fill` không che lỗi Playwright. Log của lỗi có nguyên giá trị đang điền, tức mật khẩu sinh lúc chạy, rồi vào JUnit XML và Allure. `secretScan` chỉ tìm giá trị `*_PASS` nên không bắt được. `LoginPage.fillPassword` đã che đúng trường hợp này. Giảm nhẹ: điền lỗi thì form chưa gửi, mật khẩu đó chưa thuộc tài khoản nào | Ô mật khẩu bị khóa, gọi `form.fill(Field.PASSWORD, …)`: thông báo lỗi chứa giá trị vừa điền | Ô mật khẩu dùng hàm riêng, thay lỗi Playwright bằng câu không kèm giá trị như `LoginPage`. Thêm bài offline |
| R5 | Trung bình | Luồng | `UserCreateTest.kt:45-51`; cùng kiểu ở `109-116` | `refuseEach` dừng khi web lỡ tạo tài khoản, nhưng phần kiểm chữ VI ngay sau đó vẫn điền lại và bấm tạo. Trái với quy tắc ghi ở `AccountTestSupport.kt:95`. Ở 013 mỗi lần lỡ nhận là thêm một tài khoản mang email của Operator dùng chung, `UserListSpec.Directory.find` không còn tìm được Operator cho tới khi dev gỡ hết | Web nhận email trùng: ca để lại 2 tài khoản "TC Dup" thay vì 1 | Giữ kết quả lỡ nhận ở lớp nền, phần VI thấy đã lỡ tạo thì bỏ qua |
| R6 | Thấp | Logic | `UserLifecycleTest.kt:107-111` | Mốc 5 giây của bước 4 TCUSER_018 lấy sau khi request lưu đã có phản hồi. Expected ghi "Hộp đóng; trong tối đa 5 giây dòng hiện…", đọc theo nghĩa tính từ lúc bấm lưu thì ca bỏ lọt | Web lưu mất 8 giây rồi mới đóng hộp: bước 4 vẫn đạt | Lấy mốc ngay trước khi bấm lưu |
| R7 | Thấp | Luồng | `PermissionChangeTest.kt:257-264` | Mã camera cần gỡ chỉ nằm trong thông báo so mã 403. Request mất kết nối sau khi web đã nhận thì lỗi không có mã camera. Ca cũng không ghi yêu cầu vào `SF_TCUSER_CHECKPOINTS` như tài khoản | Máy chủ tạo camera rồi ngắt kết nối: ca Fail, không ghi mã camera ở đâu | Đăng ký việc báo camera cần gỡ trước khi gửi, bỏ báo khi nhận 403 |
| R8 | Thấp | Luồng | `UserAccessTest.kt:158` | Lệnh khóa gửi tiếp khi nhận mọi mã 4xx, còn lệnh xóa dừng ở mã đầu tiên ngoài 403, 404, 405. Không Pass sai vì `expected` chỉ nhận 3 mã đó. Lệnh khóa được nhận thì thông báo không nhắc mở khóa tài khoản đích | Lệnh đầu trả 400: vẫn gửi 2 lệnh sau | Dừng ở mã đầu tiên ngoài nhóm từ chối, thông báo kèm việc cần dev mở khóa |
| R9 | Thấp | Luồng | `UserAccessTest.kt:78` | Bước 8 của TCUSER_008 gửi request thêm tài khoản mà không cần `SF_TCUSER_CREATE_ACCOUNTS`. Web lỡ nhận thì tài khoản nằm lại dù cờ đang tắt. Vẫn cần đúng máy QA và có báo email cần gỡ | Cờ tắt, web nhận request của Operator | Kiểm cờ trước bước 8, hoặc ghi rõ ngoại lệ ở `.env.example:339` |
| R10 | Thấp | Bảo mật | `UserListTest.kt:218` | Ô tìm không trống sau khi đặt lại thì thông báo in phần trước @ của email Operator. Dòng này có từ trước đợt sửa | Nút đặt lại không xóa ô tìm | So bằng `assertTrue(...isEmpty())` |

## Các điểm được giao xem kỹ

**Mật khẩu.** Không có trong code, DisplayName hay thông báo so sánh; ca chỉ so độ dài. Lớp TCUSER tắt ảnh, video, trace cho cả phiên phụ. `Credentials` và `BaseApiClient` không in mật khẩu, body. Chỗ còn hở là R4.

**Dữ liệu dòng tài khoản trong thông báo.** `UserRow` chỉ in nhóm và lần đăng nhập cuối, nên các chỗ so cả bảng ở `UserListTest.kt:300` và `assertShown` không lộ họ tên, email. Còn R10.

**TCUSER_008, 019.** Lệnh xóa chỉ gửi khi đủ cờ, đúng máy QA, đủ cấu hình, GET chứng minh đúng tài khoản, và dừng ở mã đầu tiên ngoài nhóm từ chối. Lệnh khóa chỉ gửi sau khi phần xóa đạt. Còn R3, R8.

**TCUSER_026–029, trả quyền.** Không tìm thấy đường nào để lại quyền sai mà ca không báo.
- 027, 028 đăng ký trả quyền trước khi gạt công tắc lần đầu và mở sẵn phiên trả quyền trước khi lưu.
- 026, 029 đăng ký lệnh ngược trước khi gửi.
- Việc trả quyền chạy ở teardown nên ca Fail giữa chừng vẫn chạy. Cuối cùng so lại mọi khóa của 4 nhóm với mốc đọc trước khi ghi, lệch thì Fail kèm danh sách ô cần sửa tay.
- Teardown của 027, 028 chỉ sửa công tắc của Pigpro. Web lỡ đổi nhóm khác thì ca báo để sửa tay, không tự trả.

**TCUSER_028, thêm camera.** Ca kiểm quyền đã tắt trong API rồi mới gửi. Web lỡ nhận thì thông báo có mã camera cần gỡ. Còn R7.

**Tài khoản để lại.** Đúng 8 như bàn giao: 006, 014, 016, 018, 020, 021 mỗi ca 1, ca 015 có 2. TC yêu cầu tạo ngay trước từng ca nên không bớt được. Ca Fail giữa chừng có ghi email cần gỡ vào log, và vào tệp khi có `SF_TCUSER_CHECKPOINTS`.

**Màn đổi mật khẩu khởi tạo.** 006, 016, 018 không Pass được: vào thẳng web là Fail, màn lạ là Blocked. 020, 021 Blocked ở bước 1 khi web mở màn này. Khi web không mở màn, 020 và 021 chạy tiếp bằng mật khẩu khởi tạo nên vẫn có thể Pass, xem mục Cần chốt. Bước 6 của 020 là R1.

**Ma trận quyền và khóa tài khoản.** `PermissionMatrix` khớp 11 chức năng của TCUSER_024. 001–005 không còn box, cột hay ô lọc khóa; 024, 025 kiểm không có quyền xóa. Ô "Tất cả trạng thái" của 002 thành Blocked khi web không có, đúng Q116.

**Ca Không đổi.** Thân 009, 010, 012, 022, 023 giữ nguyên. DisplayName, tag và loại của 29 ca khớp TC.

**8 file chép từ `3ee0efc`.** Trùng từng byte với nguồn và với `integration/automation`.

## Ảnh hưởng khi gộp

Gộp thử lần lượt trên bản clone `integration/automation` (753894d), `sua/tcevt-tc2138`, `sua/tcdash-tc2138`, `sua/tccam-tc2138`, `sua/tccpb-tc2138`: cây gộp biên dịch được cả phần test. Không nhánh nào gọi `Action.DELETE`, `pressEscape`, `descriptionColor` của bảng quyền, `SF_TCUSER_EN_LOCKED` hay `SF_TCUSER_VI_ADMIN_USERS` ở ngoài thư mục `user`. `UserApiClient.remove`, `PermissionGroupSpec.groups`, `UserListSpec` giữ nguyên cách gọi.

| Nhánh | Xung đột với `a41246c` | Cách xử lý |
| --- | --- | --- |
| `integration/automation`, `sua/tcevt-tc2138`, `sua/tcdash-tc2138`, `sua/tccam-tc2138`, `sua/tccpb-tc2138` | `PLAYBOOK.md`, `TRANG_THAI.md`, `RESULT_MAPPING.md` | Giữ cả hai phần. PB-125–129 không trùng mã với nhánh nào |
| `fix/tcveh-tc25` | Không | Chưa biên dịch thử cây gộp |
| `tcppe` (chưa biên dịch thử) | `Markup.kt` (hai bản khác tên hàm: `onMarkup` và `withMarkup`), `.env.example`, `FacePlacementZonePage.kt`, `VehicleTestSupport.kt`, 3 file tài liệu | Giữ `withMarkup`, sửa nơi gọi của TCPPE. Hai file Kotlin còn lại không do TCUSER sửa |

Khóa `SF_TCUSER_EN_PERMISSIONS` đổi từ 6 sang 11 giá trị, cần điền lại trong `.env`.

## Cần chốt

- TCUSER_013: Q117 đang chờ. Đề xuất dùng một tài khoản Operator riêng làm email trùng, khi đó tác hại của R5 cũng nhỏ hơn.
- TCUSER_020, 021 (câu hỏi mới): Pre-condition yêu cầu đã đổi mật khẩu khởi tạo, nhưng web không mở màn đổi thì ca đang chạy tiếp bằng mật khẩu khởi tạo và có thể Pass. Đề xuất giữ cách này vì ý chính của hai ca là hết phiên và đổi nhóm, còn lỗi không đòi đổi mật khẩu đã Fail ở 006, 016, 018.

## Lượt 2

Code `dc47bf3`, `9ac065f`, `8c0e7a7`, `93901e9`, bàn giao `cbdde69`, nền đã gộp `integration/automation` `4356d5c` ở `d28519b`. Kết luận: **Đạt**. R1–R10 đã hết. Có 4 lỗi mới, đều mức Thấp và **không chặn gộp**. Vẫn chưa chạy ca nào trên web, chưa gửi request tới QA.

### Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 23 lớp offline | 133/133 Pass, 0 Skip |
| Dry-run TCUSER, gồm `manual` | 29 ca, 29 mã, không trùng |
| Dry-run toàn dự án | 611 bài, 478 TC_ID, không trùng mã |
| `git diff --check` trên `4356d5c..cbdde69` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

R2, R4 và các phép thử ở mục dưới chạy trên bản clone tạm bằng trang HTML tự viết. Các mục còn lại kết luận từ đọc code và bài offline của phiên viết.

### R1–R10

| Mã | Kết quả | Bằng chứng |
| --- | --- | --- |
| R1 | Đã hết | Bước 6 của 020 dùng `enterWith`, chỉ đạt khi có sidebar. Còn R12 về cách phân loại |
| R2 | Đã hết | Chạy lại trang giả của lượt 1 (nút bật sau 1,5 giây): nay Fail với "nút thêm camera phải bị khóa khi trang đã tải xong" |
| R3 | Đã hết | So với mọi khóa `SF_*_USER` đã khai, trùng thì Blocked trước khi gửi |
| R4 | Đã hết | Chạy lại với ô mật khẩu bị khóa: thông báo và stack trace không còn giá trị đã điền, không kèm lỗi gốc |
| R5 | Đã hết | Phần VI của 013, 015 kiểm API và cờ `stopped` trước khi bấm. Còn R11 ở các lần thử trong cùng một bước |
| R6 | Đã hết | Mốc 5 giây lấy ngay trước khi bấm lưu |
| R7 | Đã hết | Không nhận được 403, kể cả mất kết nối, thì ghi mã camera vào log và `camera-to-remove.ready` |
| R8 | Đã hết | Dừng ở mã đầu tiên ngoài 403, 404, 405, nhờ dev mở khóa và chỉ nêu tên khóa cấu hình |
| R9 | Đã hết | `createByApi` cần `SF_TCUSER_CREATE_ACCOUNTS` |
| R10 | Đã hết | Thông báo không in nội dung ô tìm |

### Lỗi mới, không chặn gộp

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R11 | Thấp | Luồng | `AccountTestSupport.kt:49`, `103`; `AccountChecks.kt:28` | "Web đã nhận" chỉ được xét bằng việc hộp đã đóng, đọc khoảng 1 giây sau khi request có phản hồi. Web lưu xong nhưng đóng hộp muộn hơn thì `stopped` vẫn là false và các giá trị sai tiếp theo vẫn được bấm. Ca vẫn Fail, nhưng 014 có thể để lại tới 5 tài khoản vì mỗi giá trị là một email khác | Hộp chưa đóng lúc kiểm: 3 lần thử đều bấm | Tính là đã nhận khi request ghi trả 2xx hoặc chưa có phản hồi, không chỉ khi hộp đóng |
| R12 | Thấp | Logic | `UserLifecycleTest.kt:176`, `AccountTestSupport.kt:181-189` | Trang trắng và trang lỗi ra Blocked với lý do "chưa có màn đổi mật khẩu khởi tạo". Expected 6 là đăng nhập thành công nên hai trường hợp này phải là Fail. Blocked không làm ca Pass sai, nhưng người đọc sẽ chờ dev thay vì báo lỗi web. Đề xuất ở R1 lượt 1 chưa tách trường hợp này. 006, 016, 018, 021 dùng chung cách phân loại | Sau đăng nhập web ra trang trắng hoặc trang 500 | Màn có ô mật khẩu thì Blocked, không có ô nào thì Fail |
| R13 | Thấp | Logic | `LockedAddButton.kt:21` | Bước bấm thử chỉ nhận hộp theo tiêu đề đã biết của hộp thêm camera. Hàm cũ của TCROLE còn kiểm `view.dialogOpen()`. Nút chỉ có con trỏ `not-allowed` mà mở hộp mang tiêu đề khác thì vẫn đạt | Trang giả có `cursor: not-allowed`, bấm vào mở hộp "New camera": đạt | Thêm `view.dialogOpen()` vào điều kiện |
| R14 | Thấp | Trình bày | `UserCreateTest.kt:31`, `AccountTestSupport.kt:64` | Thiếu `SF_TCUSER_DUPLICATE_USER` thì ca dừng với "Bỏ qua: thiếu biến cấu hình SF_TCUSER_DUPLICATE_USER", không có chữ "Blocked: Bước 1" như bàn giao ghi. Tên khóa nêu đúng | Bỏ trống khóa rồi chạy 013 | Dùng `blocked(1, ...)` khi thiếu khóa, hoặc sửa chữ trong bàn giao thành Skip |

### Các điểm được giao xem kỹ

**`WrongDataAttempts`.** Không bỏ qua lần thử nào mà không báo: `stopped` chỉ thành true khi lần bấm đó đã Fail. Lỗi gốc của lần bấm được giữ nguyên. Trường hợp hộp đóng chậm là R11.

**`addLocked`.** Nút trông như khóa nhưng bấm được vẫn bị bắt ở bước bấm thử: con trỏ `not-allowed` đặt chung trên `body` và nút mở được hộp thì Fail. Giới hạn còn lại:
- Nút có kiểu khóa mà hộp mở chậm hơn 1,5 giây, hoặc có tiêu đề khác (R13), thì không bắt được.
- Nút tự bật lại sau hơn 2,5 giây thì riêng hàm này không thấy. TCUSER_028 đã chờ mọi request `/api/` có phản hồi trước đó, nơi gọi khác cũng phải chờ như vậy.
- Nút chỉ làm mờ, không có dấu hiệu khóa nào khác thì Fail dù bấm không mở hộp.

**`loginKeyOf`, `EnvConfig.declaredKeys`.** Chỉ trả tên khóa. Thông báo của `dedicatedOperator` cũng chỉ nêu tên khóa. Đã thử với giá trị giả, không thấy giá trị trong kết quả.

**TCUSER_013.** Vẫn đúng ý TC: email của một tài khoản đang có, bản viết HOA và bản có khoảng trắng đầu, API còn đúng một tài khoản. Khác TC ở chỗ dùng tài khoản riêng thay cho Username Operator, chờ Q117. Khóa trùng tài khoản khác hoặc sai nhóm thì Blocked.

### Chuyển cho phiên TCROLE

- `PermissionMatrix`, `PermissionChangeTest`: không có lỗi mới.
- `LockedAddButton`: R13. Khi thay `RoleTestSupport.assertAddLocked`, gọi sau khi request tải trang đã có phản hồi. Expected bước 7 của ca bật quyền Xử lý sự kiện cho Operator chỉ ghi "Nút hiện nhưng không mở hộp thêm camera", còn hàm này đòi thêm dấu hiệu khóa, nên web khóa bằng cách khác sẽ ra Fail.

### Khi gộp

Gộp thử lần lượt `sua/tccam-tc2138` (fbd106b), `sua/tccpb-tc2138` (f3958da), `sua/tcevt-tc2138` (3d1f2b7) vào `cbdde69` trên bản clone: biên dịch được, 204/204 bài offline của cây gộp Pass. `RefusedDeletes.kt` tự gộp, có cả `isRefusal` và phép kiểm máy đích của TCCAM.

| Nhánh | Xung đột với `cbdde69` |
| --- | --- |
| `integration/automation` (4356d5c), `fix/tcveh-tc25` | Không. `fix/tcveh-tc25` chưa biên dịch thử |
| `sua/tccam-tc2138` | `TRANG_THAI.md` |
| `sua/tccpb-tc2138` | `PLAYBOOK.md`, `TRANG_THAI.md`, `RESULT_MAPPING.md` |
| `sua/tcevt-tc2138` | `PLAYBOOK.md`, `TONG_HOP_AUTOMATION.md` |
| `tcppe` | Như lượt 1, chưa biên dịch thử |
