# TCUSER_TC2138 — User Management theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 · Mốc TC: 21:38 · Dòng sheet: 312–340 (TCUSER_NNN ở dòng NNN + 311)

Nhánh `sua/tcuser-tc2138` từ `integration/automation` `6f9678d`. Code `19b5f39`, `aaeeb7d`, `335fd74`, `6a7bdae`, `2dbeb23`, `556965f`, `135b4e8`. Chưa chạy trên web, chờ review, chưa tích hợp.

## Testcase

29 ca, TCUSER_001–029. Đọc từ `tc/TCUSER.md` và `doi_tc/TCUSER.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 019 cũ | Gỡ | `UserDialogTest` | Xong | Hộp xác nhận xóa tài khoản, TC đã bỏ. Mã 019 nay là ca khác |
| 001 | Sửa | `UserListTest.TCUSER_001` | Xong | 2 box, không có ô lọc trạng thái, khung nêu đủ nhóm |
| 002 | Sửa | `UserListTest.TCUSER_002` | Xong, có câu hỏi | Bỏ box và hộp xóa. Ô "Tất cả trạng thái" xem mục Câu hỏi |
| 003 | Sửa | `UserListTest.TCUSER_003` | Xong | 2 box, Active bằng Total Users |
| 004 | Sửa | `UserListTest.TCUSER_004` | Xong | Bỏ lọc trạng thái, đánh lại số bước |
| 005 | Sửa | `UserListTest.TCUSER_005` | Xong | Khung của từng nhóm không còn chữ xóa, câu đầy đủ do dev cung cấp |
| 007 | Sửa | `UserListTest.TCUSER_007` | Xong | Kiểm icon Sửa, Xem ở mọi dòng, không có icon Xóa |
| 011 | Sửa | `UserDialogTest.TCUSER_011` | Xong | System Admin chọn được 3 nhóm dưới, không có System Admin |
| 024 | Sửa | `PermissionGroupsTest.TCUSER_024` | Xong | Ma trận 11 chức năng, không có quyền xóa, tắt loa đèn |
| 025 | Sửa | `PermissionGroupsTest.TCUSER_025` | Xong | Công tắc khớp bảng quyền, không có quyền xóa |
| 006 | Viết mới | `UserLifecycleTest.TCUSER_006` | Xong, `manual` | Dừng ở bước 3 nếu web có màn đổi mật khẩu khởi tạo |
| 008 | Viết mới | `UserAccessTest.TCUSER_008` | Xong | Lệnh xóa qua `RefusedDeletes`, đúng mã 403 |
| 013 | Viết mới | `UserCreateTest.TCUSER_013` | Xong | Câu VI kiểm sau bước 5 vì lớp phủ che nút ngôn ngữ |
| 014 | Viết mới | `UserCreateTest.TCUSER_014` | Xong | |
| 015 | Viết mới | `UserCreateTest.TCUSER_015` | Xong | |
| 016 | Viết mới | `UserCreateTest.TCUSER_016` | Xong | Bước 5 dừng ở màn đổi mật khẩu khởi tạo |
| 017 | Viết mới | `UserCreateTest.TCUSER_017` | Xong | |
| 018 | Viết mới | `UserLifecycleTest.TCUSER_018` | Xong, `manual` | Chữ VI kiểm sau bước 5 |
| 019 | Viết mới | `UserAccessTest.TCUSER_019` | Xong | 3 lệnh xóa, 3 lệnh khóa đều phải bị từ chối |
| 020 | Viết mới | `UserLifecycleTest.TCUSER_020` | Xong, `manual` | Xem "Đổi mật khẩu khởi tạo" |
| 021 | Viết mới | `UserLifecycleTest.TCUSER_021` | Xong, `manual` | Như 020 |
| 026 | Viết mới | `PermissionChangeTest.TCUSER_026` | Xong | Phần giao diện chạy không cần cờ, request sửa quyền cần cờ |
| 027 | Viết mới | `PermissionChangeTest.TCUSER_027` | Xong | |
| 028 | Viết mới | `PermissionChangeTest.TCUSER_028` | Xong | |
| 029 | Viết mới | `PermissionChangeTest.TCUSER_029` | Xong | Như 026 |
| 009, 010, 012, 022, 023 | Không đổi | | Giữ nguyên | Thân test không sửa |

Lệnh giao việc ghi 024 có phần còi, đèn cho người quan sát dùng `AlarmLog`. TC 024 bản 21:38 chỉ yêu cầu bảng không có dòng quyền tắt loa và đèn, không có bước quan sát thiết bị, nên không chép `AlarmLog` sang. Phần này kiểm bằng `REMOVED_PERMISSION`.

## Đổi mật khẩu khởi tạo

Chưa có màn này để nhận diện nên test chỉ phân biệt ba trường hợp sau khi gửi mật khẩu khởi tạo:

- Vào thẳng web: 006, 016, 018 Fail, vì TC yêu cầu phải đổi mật khẩu trước. 006 vẫn kiểm tiếp cột đăng nhập cuối.
- Mở màn khác: Blocked, chờ dev cung cấp chữ và các ô.
- Báo sai tài khoản, mật khẩu: Fail.

TC 020, 021 cần tài khoản đã đổi mật khẩu trước bước 1. Hiện test tạo tài khoản rồi đăng nhập thẳng bằng mật khẩu do test sinh. Web có màn đổi mật khẩu thì hai ca Blocked, phải viết thêm phần đổi.

## File đã thêm hoặc sửa

- `tests/user/AccountTestSupport.kt`: nền của các ca có tạo tài khoản. Mã chạy riêng từng ca, điền và gửi hộp, đăng nhập lần đầu, nhờ dev gỡ.
- `tests/user/UserCreateTest.kt`, `UserLifecycleTest.kt`, `UserAccessTest.kt`, `PermissionChangeTest.kt`: ca mới.
- `tests/user/PermissionMatrix.kt`: 11 chức năng, ma trận mặc định, so theo khóa API.
- `tests/user/UserHelperOfflineTest.kt`: 7 bài offline.
- `data/fixture/AccountFormData.kt`: email, mật khẩu phải bị từ chối theo Data input của 014, 015.
- `pages/user/RemovalControls.kt`: tìm nút, icon, công tắc, lựa chọn xóa hoặc khóa. Chỉ trả loại điều khiển.
- `pages/user/UserManagementPage.kt`, `UserFormPage.kt`, `PermissionGroupsPage.kt`: hàm mới cho các ca trên, bỏ `Action.DELETE`, `pressEscape`.
- `api/spec/PermissionGroupSpec.kt`: thêm `matrices`, đọc mọi khóa trong `matrix`. `groups`, `KEYS` giữ nguyên vì TCROLE, TCSEC đang dùng.
- `UserTestSupport.kt`: hàm, hằng dùng chung của module. Là lớp cha của `SecurityTestSupport`, chỉ thêm, không đổi hành vi cũ.
- Chép nguyên từ `sua/tcnav-tc2138` `3ee0efc`, không sửa: `RecordDeleteClient`, `RecordPath`, `UserApiClient`, `RecordIdentity`, `RefusedDeletes`, `RefusedDeletesOfflineTest`, `Markup`, `PigMarkup`. `integration/automation` đã có cùng nội dung.
- `.env.example`: bỏ `SF_TCUSER_EN_LOCKED`, `SF_TCUSER_VI_ADMIN_USERS`, thêm các khóa ở mục dưới.
- Hàm đã xóa: mục 6 của `TRANG_THAI.md`.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCUSER
gradlew.bat :tests:test --tests "*UserHelperOfflineTest"
```

Chạy cả 4 ca `manual`: `-PincludeTags=TCUSER,manual --tests "*tests.user*"`. 026–029 đổi quyền chung nên không chạy cùng lúc với TCROLE, TCSEC hay người khác đang dùng QA.

## Còn thiếu để chạy

Thiếu khóa thì ca Blocked và nêu tên khóa, các phần không cần khóa vẫn chạy.

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 001, 002, 005 | `SF_TCUSER_EN_ADMIN_INFO`, `SF_TCUSER_EN_PIGPRO_INFO`, `SF_TCUSER_VI_*_INFO` | Câu trong khung thông tin từng nhóm |
| 005 | `SF_TCUSER_VI_NO_ACCESS` | Câu báo không có quyền, chế độ VI |
| 008, 021 | `SF_TCROLE_EN_NO_ACCESS` | Câu báo không có quyền, chế độ EN |
| 006, 013–016, 018, 020, 021 | `SF_TCUSER_CREATE_ACCOUNTS`, `SF_CAM_QA_ORIGIN` | Cho phép tạo tài khoản trên QA |
| 006, 014–016, 018, 020, 021 | `SF_TCUSER_CHECKPOINTS` | Thư mục trao đổi để dev xác nhận đã gỡ |
| 013, 014, 015, 018 | `SF_TCUSER_EN_DUPLICATE`, `SF_TCUSER_EN_EMAIL_ERROR`, `SF_TCUSER_EN_PASSWORD_ERRORS`, `SF_TCUSER_EN_EDIT_TITLE`, `SF_TCUSER_EN_EDIT_BUTTONS` | Chữ EN |
| 008, 015, 021 | `SF_TCUSER_API_CREATE_OPERATOR`, `SF_TCUSER_PASSWORD_STATUS` | Request thêm tài khoản, mã từ chối mật khẩu sai |
| 008, 019 | `SF_TCUSER_TARGET_USER`, `SF_TCUSER_TARGET_PASS`, `SF_TCUSER_DELETE_DISPOSABLE` | Tài khoản Operator dùng riêng, đã đổi mật khẩu khởi tạo |
| 008, 019 | `SF_TCUSER_API_DELETE_USER`, `SF_TCUSER_DELETE_STATUS`, `SF_TCUSER_API_LOCK_USER`, `SF_TCUSER_LOCK_STATUS` | Đường dẫn xóa, request khóa, mã từ chối |
| 024–029 | `SF_TCUSER_VI_PERMISSIONS`, `SF_TCUSER_EN_PERMISSIONS`, `SF_TCUSER_API_PERMISSIONS`, `SF_TCUSER_VI_USER_LEVELS`, `SF_TCUSER_API_USER_LEVELS` | Tên dòng quyền và khóa API của 11 chức năng, mức quản lý tài khoản |
| 025 | `SF_TCUSER_PIGPRO_SWITCHES`, `SF_TCUSER_VI_PIGPRO_SCOPE` | Số công tắc, dòng mô tả trong hộp của Pigpro |
| 026–029 | `SF_TCUSER_PERMISSION_CHANGE` | Cho phép đổi quyền nhóm trên QA |
| 026, 029 | `SF_TCUSER_API_EDIT_ADMIN_GROUP`, `SF_TCUSER_API_EDIT_OPERATOR_GROUP` | Request sửa quyền xử lý sự kiện, có `{value}` |
| 028 | `SF_TCUSER_API_ADD_CAMERA` | Request thêm camera, có `{cameraId}` |

## TC có ghi dữ liệu lên web

Web không có thao tác xóa tài khoản. Test không đoán endpoint xóa, chỉ tạo đúng số tài khoản TC yêu cầu và nhờ dev gỡ ở bước cuối. Không có `SF_TCUSER_CHECKPOINTS` thì bước này Blocked, kèm email cần gỡ. TC dừng giữa chừng thì vẫn ghi log và tệp `accounts-to-remove.ready`.

| TC_ID | Thao tác | Tài khoản để lại tới lúc dev gỡ |
| --- | --- | --- |
| 006, 016, 018, 020 | Tạo `tcuser<mã chạy>@cpf.co.th` | 1 mỗi ca |
| 021 | Tạo `tcgrp<mã chạy>@cpf.co.th`, đổi nhóm | 1 |
| 014 | Tạo `tcup<mã chạy>@cpf.co.th` | 1 |
| 015 | Tạo `tcpass<mã chạy>`, `tcpasx<mã chạy>` | 2 |
| 013, 017 | Không tạo nếu web đúng | 0 |
| 008 | Request thêm `tcop<mã chạy>` phải bị từ chối, 1 lệnh xóa vào tài khoản dùng riêng | 0 |
| 019 | 3 lệnh xóa, 3 lệnh khóa vào tài khoản dùng riêng | 0. Web lỗi thì tài khoản có thể mất hoặc bị khóa thật |
| 026, 029 | Request sửa quyền phải bị từ chối | Web lỡ nhận thì gửi lại giá trị cũ, so lại API |
| 027, 028 | Tắt rồi bật quyền camera của Pigpro | Trả quyền kể cả khi ca Fail, so lại API |

Không dùng chung tài khoản giữa các ca: mỗi ca cần tài khoản chưa đăng nhập lần nào hoặc đổi mật khẩu, nhóm của nó, và TC ghi rõ tạo ngay trước TC. Một lượt đủ 7 ca để lại 8 tài khoản.

Hỏi người dùng trước lần chạy đầu của các ca trong bảng, trừ 017.

## Web lệch TC

Chưa chạy web với code mới. Các điểm dưới đây lấy từ khảo sát ngày 22/12/2026 và `LECH_TC_CODE.md`. Web chưa đổi thì ca Fail, giữ Expected theo TC:

- Còn box tài khoản đã khóa: 001, 002, 003.
- Còn ô lọc trạng thái: 001, 004.
- Còn icon xóa ở các dòng: 002, 007, 008, 019.
- Không có icon Xem ở các dòng: 007, 009.
- Tên nhóm trong khung thông tin không in đậm: 001, 005.
- Operator gõ `/users` vẫn vào được trang: 005, 008, 021.
- Chế độ VI còn tên nhóm tiếng Anh: 002, 005.
- Bảng quyền còn dòng xóa dữ liệu đăng ký và chữ "xoá" ở dòng camera, hộp quyền còn lựa chọn thêm và xóa: 024, 025.
- Hộp sửa có ô trạng thái với lựa chọn Suspended: 019.
- Ô mật khẩu cắt ở 32 ký tự nên mật khẩu 33 ký tự không báo lỗi: 015.
- Đăng nhập lần đầu vào thẳng web, không đòi đổi mật khẩu: 006, 016, 018.
- Đổi mật khẩu xong token cũ còn dùng được: 020.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 17 lớp offline | 89/89 Pass (nền 70, `RefusedDeletesOfflineTest` 12, `UserHelperOfflineTest` 7) |
| Dry-run TCUSER, gồm `manual` | 29 ca, đủ 29 mã của `tc/TCUSER.md`, không thiếu, dư, trùng. Tên hàm, tag, DisplayName, loại kịch bản khớp |
| Dry-run toàn dự án | 571 bài, 482 mã, không trùng (nền 472 mã, thêm 10; 4 ca `manual` không nằm trong lượt mặc định) |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

Chưa có bằng chứng chạy thật cho phần tạo tài khoản, đăng nhập lần đầu, đổi quyền và trả quyền. Các phần này mới compile và dry-run, locator lấy từ khảo sát ngày 22/12/2026.

## Câu hỏi

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| 002 | Expected bước 2 còn ô "Tất cả trạng thái", trong khi 001, 004 ghi không có ô lọc trạng thái | Bỏ ô này khỏi TC 002. Hiện ô không có thì ca Blocked, có thì so chữ |
| 013 | Web lỡ nhận email trùng sẽ có hai tài khoản cùng email với tài khoản Operator dùng chung | Cho dùng một tài khoản Operator riêng làm email trùng |
| 006, 016, 018, 020, 021 | Màn đổi mật khẩu khởi tạo có những ô, nút, chữ nào | Dev cung cấp, test viết thêm phần đổi |

## Phần dùng chung cần sửa

- `tests/support/DefaultPermissions` và `PermissionGroupSpec.KEYS` còn 6 quyền của bản cũ, có quyền xóa dữ liệu đăng ký. TCROLE, TCSEC gọi qua `requireDefaultPermissions` nên sẽ Blocked khi web lên ma trận mới. Khi sửa hai module này nên chuyển sang `PermissionMatrix`.
- `RolePermissionSupport` của TCROLE có cơ chế đổi và trả quyền riêng, gắn tag TCROLE nên TCUSER không kế thừa được. Nên gộp với phần của `PermissionChangeTest` khi sửa TCROLE.

## Muốn reviewer soi kỹ

- `AccountTestSupport.refuseEach`: web lỡ tạo tài khoản với giá trị sai thì dừng thử các giá trị sau. Ô nhập cắt bớt ký tự thì Fail trước khi bấm tạo.
- `AccountTestSupport.assertRemovedByDev`: Blocked khi chưa có xác nhận của dev, nhưng lỗi ở bước khác vẫn phải làm ca Fail.
- `UserAccessTest.assertLockRefused`: request khóa chỉ được gửi khi đường dẫn trùng hoặc nằm dưới đường dẫn xóa đã chứng minh bằng GET. Đường dẫn con gõ sai vẫn trả 404 và không phát hiện được.
- `PermissionChangeTest`: thứ tự đăng ký trả quyền, mở phiên trả quyền trước lần lưu đầu, chờ lần lưu cuối ghi xong rồi mới so.
- `PermissionChangeTest.TCUSER_028`: kiểm quyền đã tắt trong API trước khi gửi request thêm camera, vì web lỡ nhận thì test không gỡ được camera.
- `RemovalControls`: nhận chữ delete, remove, xóa, lock, suspend, khóa và icon tương ứng. Nút ghi chữ khác, không kèm icon thì không thấy.
- Mật khẩu: tài khoản test dùng `temporaryPassword()`. Các mật khẩu cố định chỉ là giá trị sai hoặc chuỗi thử của TC, không mở được tài khoản nào nếu web đúng.
