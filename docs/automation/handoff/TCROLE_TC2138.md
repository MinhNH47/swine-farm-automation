# TCROLE_TC2138 — Role-based Access Control theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 · Mốc TC: 21:38 · Dòng sheet: 340–352 (TCROLE_NNN ở dòng NNN + 339)

Nhánh `sua/tcrole-tc2138` từ `sua/tcuser-tc2138` `cbdde69`. Code `2e37aa2`, `7dbad4a`, `da840bd`, `8ffac5e`, `f520c14`, `a2eb3e7`, `becb5d5`, `06bfb97`. Gộp `integration/automation` `e03a20d` (đã có TCEVT, TCUSER) ở `ad1a248`. Review Đạt (`775a690`), đã tích hợp ở `81dcb9f`. R1–R4 sửa ở `be20438` trên `sua/loi-thap-dot1-tc2138`, chờ review. Chưa chạy trên web.

## Testcase

13 ca, TCROLE_001–013, không còn ca nào chờ câu trả lời. Đọc từ `tc/TCROLE.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 014, 015 cũ | Gỡ | `RoleScreenTest` | Xong | Hai ca điện thoại đã bỏ khỏi Testcases |
| 002 | Sửa | `RoleApiTest.TCROLE_002` | Xong | Cả 4 nhóm đều không xóa được camera, gồm System Admin. Lệnh xóa gửi qua `RefusedDeletes` vào camera thử dùng riêng |
| 003 | Đổi tiêu đề | `RoleApiTest.TCROLE_003` | Xong | Tên quyền mới, thân test không đổi |
| 004 | Viết mới | `RoleAccountTest.TCROLE_004` | Xong | Thêm tài khoản theo cấp, 3 lệnh xóa bị từ chối, dev gỡ 2 tài khoản |
| 005 | Sửa | `RolePermissionTest.TCROLE_005` | Xong | Bước 7 chỉ xét bấm nút thêm camera không mở hộp, bước 10 xem sau F5 |
| 006 | Sửa | `RolePermissionTest.TCROLE_006` | Xong | Bỏ request dừng qua API, dừng và bật bằng nút trên giao diện |
| 007 | Sửa | `RolePermissionTest.TCROLE_007` | Xong | Một công tắc chung cho camera, pipeline và vùng AI, 12 bước |
| 008 | Sửa | `RoleFaceTest.TCROLE_008` | Xong | Bật rồi tắt được pipeline khi có quyền. Tắt quyền thì khóa cả 2 nút, xem sau F5 |
| 009 | Viết mới | `RoleAccountTest.TCROLE_009` | Xong | Đổi mức quản lý người dùng của Pigpro sang "Không" rồi trả lại |
| 010 | Sửa | `RolePermissionTest.TCROLE_010` | Xong | Xem sau F5. Bước 8 kiểm thêm icon bút của xe vừa đăng ký |
| 011 | Sửa | `RolePermissionTest.TCROLE_011` | Xong | Xem sau F5, cùng phiên đăng nhập. Resolve được E1, E2 giữ New |
| 013 | Sửa cách đọc | `RoleApiTest.TCROLE_013` | Xong | TC không đổi. Bản gộp TCEVT đổi tên trường của `GET /api/events/summary` nên đọc theo `SF_TCEVT_SUMMARY_FIELDS` |
| 001, 012 | Không đổi | | Giữ nguyên | Thân test không sửa |

## Phần dùng chung đã sửa

1. **Quyền mặc định.** `PermissionMatrix` chuyển từ `tests/user` sang `tests/support`, dùng cho TCUSER, TCROLE, TCSEC. Bỏ `DefaultPermissions` và phần 6 quyền cũ của `PermissionGroupSpec` (chỉ còn `matrices`, hai nhóm trùng tên thì coi là không đọc được). `BlockerTest.requireDefaultPermissions` giữ tên, nay so đủ 11 chức năng của 4 nhóm.
2. **Đổi và trả quyền nhóm.** Một chỗ là `tests/support/PermissionEditor.kt`, chỉ lấy được qua `BlockerTest.permissionEditor`: đúng máy QA, có `SF_TCUSER_PERMISSION_CHANGE=true`, 4 nhóm đang ở mặc định, thiếu thì Blocked trước khi mở trang. TCUSER_026–029, TCROLE_005–011 cùng dùng.
   - Mở phiên trả quyền trước, đăng ký trả quyền trước lần gạt đầu tiên, trả cả khi ca Fail giữa hộp.
   - Chờ lần lưu cuối ghi xong rồi mới so, so lại mọi ô của 4 nhóm. Nhóm mà ca không mở bị lệch thì Fail kèm từng ô phải sửa tay, không tự sửa.
   - Công tắc và mức quản lý người dùng được trả theo vị trí, vì TCROLE_009 đổi quyền ở chế độ VI còn phiên trả quyền ở EN. TCUSER_026 chỉ bấm thử rồi hủy hộp, phần sửa quyền gửi qua API.
3. **`AccessTestSupport.requireDefaultOperator`.** Giữ tên, chữ ký và 12 nơi gọi. Nay so 10 quyền bật, tắt của Operator, không xét mức thêm, sửa tài khoản. Chỉ cần `SF_TCUSER_API_PERMISSIONS`. Thiếu khóa hoặc lệch quyền thì Blocked, nêu tên khóa hoặc tên quyền.
4. **Nút thêm camera.** Bỏ `RoleTestSupport.assertAddLocked`. `assertAddCameraLocked` nay tính mọi hộp mở ra là lỗi, không chỉ hộp có tiêu đề đã biết (R13 của review TCUSER lượt 2). Thêm `assertAddCameraOpensNothing` cho TCROLE_005 bước 7: không đòi nút trông có vẻ khóa, chỉ đòi nút hiện và bấm không mở hộp.
5. **`BlockerTest.assertPageSettled`.** Request đã yên và mọi request `/api` có phản hồi. Mọi chỗ kết luận "không có nút", "nút khóa" ở TCROLE gọi hàm này trước.
6. **TCSEC_001, 002** vẫn gọi `requireDefaultPermissions`, nội dung kiểm không đổi.

TCUSER: thân ca giữ nguyên ý nghĩa. Sửa thêm một chỗ ở TCUSER_028 bước 3: so token bằng `assertTrue` để thông báo không in token. `AccountTestSupport.assertRemovedByDev` tách thành phần chờ dev và phần so API để TCROLE_004 dùng lại, cách chạy của TCUSER không đổi.

## File chép từ nhánh khác

Chép nguyên từ `sua/tccam-tc2138` `fbd106b`: `OfflineConfig`, `SharedCameras`, `SharedCamerasOfflineTest`, `RefusedDeletes`, `RefusedDeletesOfflineTest`, `RecordIdentity`. Khác bản gốc hai chỗ:

- `RefusedDeletes` giữ thêm `isRefusal` của TCUSER.
- `SharedCameras.ID_KEYS` thêm `SF_TCROLE_DELETE_CAMERA_ID`.

`CameraApiClient` thêm `LIST_LIMIT` như bản TCCAM vì `SharedCameras` cần.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCROLE
gradlew.bat :tests:test --tests "*PermissionEditorOfflineTest" --tests "*PermissionMatrixOfflineTest" --tests "*RoleHelperOfflineTest"
```

005–011 đổi quyền của cả nhóm nên chạy riêng, không cùng lúc với TCUSER, TCSEC hay người khác đang dùng QA.

## Còn thiếu để chạy

Thiếu khóa thì ca Blocked và nêu tên khóa.

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| Tất cả trừ 013 | `SF_TCUSER_API_PERMISSIONS`, `SF_TCUSER_API_USER_LEVELS` | Khóa API của 11 chức năng, mức quản lý tài khoản của 4 nhóm |
| 005–011 | `SF_TCUSER_PERMISSION_CHANGE`, `SF_CAM_QA_ORIGIN` | Cho phép đổi quyền nhóm trên QA |
| 005–008, 010, 011 | `SF_TCUSER_EN_PERMISSIONS` | Tên EN của 11 chức năng |
| 009 | `SF_TCUSER_VI_PERMISSIONS`, `SF_TCROLE_EN_NO_ACCESS` | Tên VI của 11 chức năng, câu báo không có quyền |
| 002 | `SF_TCROLE_DELETE_CAMERA_ID`, `SF_TCROLE_DELETE_DISPOSABLE` | Camera Online dùng riêng, có tên và IP, dev xác nhận mất cũng không ảnh hưởng |
| 002 | `SF_CAM_API_DELETE`, `SF_CAM_DELETE_STATUS` | Đường dẫn xóa camera, 4 mã từ chối theo thứ tự 4 nhóm |
| 003, 005–007, 012 | `SF_TCROLE_CAMERA_ID`, `SF_TCROLE_SERVICE`, `SF_CAM_STOP_SERVICE_PATH`, `SF_TCROLE_API_START_SERVICE`, `SF_CAM_EN_STOPPED` | Camera và service đang chạy, request dừng và bật (003), chữ trạng thái dừng |
| 004, 009 | `SF_TCUSER_CREATE_ACCOUNTS`, `SF_TCUSER_CHECKPOINTS` | Cho phép tạo tài khoản, thư mục để dev xác nhận đã gỡ |
| 004, 009 | `SF_TCROLE_API_CREATE_USER`, `SF_TCROLE_API_GROUP_VALUES` | Request thêm tài khoản có `{email}`, `{password}`, `{name}`, `{group}`, và giá trị của 4 nhóm |
| 004 | `SF_TCUSER_API_DELETE_USER`, `SF_TCUSER_DELETE_STATUS` | Đường dẫn xóa tài khoản, mã từ chối |
| 006 | `SF_PIGPRO2_USER`, `SF_PIGPRO2_PASS` | Tài khoản Pigpro thứ hai |
| 008 | `SF_TCROLE_FACE_ZONE`, `SF_TCROLE_FACE_CAMERA_ID`, `SF_TCFACE_PIPELINE_DEDICATED`, `SF_TCFACE_START_SECONDS`, `SF_TCFACE_ROI_FIELDS`, `SF_TCFPZ_SCALE`, `SF_TCFPZ_API_SAVE` | Camera FaceID dùng riêng, xác nhận pipeline của camera đó không dùng chung với camera khác (Q55), thời gian khởi động pipeline, trường và request lưu vùng |
| 010 | `SF_TCROLE_REGISTERED_PLATE`, `SF_TCROLE_API_REGISTER_VEHICLE` | Xe đang Active, request đăng ký xe |
| 013 | `SF_TCEVT_SUMMARY_FIELDS` | Tên trường của 3 box đầu |

Khóa mới: `SF_TCROLE_DELETE_CAMERA_ID`, `SF_TCROLE_DELETE_DISPOSABLE`, `SF_CAM_API_DELETE`, `SF_CAM_DELETE_STATUS`, `SF_TCROLE_API_CREATE_USER`, `SF_TCROLE_API_GROUP_VALUES`.

## TC có ghi dữ liệu lên web

Hỏi người dùng trước lần chạy đầu của mọi ca trong bảng.

| TC_ID | Thao tác | Trả lại, phần để lại |
| --- | --- | --- |
| 002 | Đổi tên camera thử 3 lần, gửi 4 lệnh xóa vào camera đó | Trả tên cũ. Web lỗi thì camera mất thật, dừng ở mã đầu tiên ngoài 403, 404, 405 |
| 003, 006, 007 | Dừng và bật service của camera QA | Bật lại, kể cả khi ca Fail |
| 005, 012 | Bấm nút dừng đang khóa | Web lỡ nhận lệnh thì bật lại service |
| 004 | Tạo `tcrpp<mã chạy>`, `tcrfs<mã chạy>`, 3 lệnh xóa vào `tcrpp` | 2 tài khoản tới lúc dev gỡ. API lỡ nhận một request phải bị từ chối thì dừng tạo thêm |
| 005, 006, 011, 012 | Publish 1–3 event `TCROLE …`, đổi Status | Event ở lại web |
| 005–011 | Đổi rồi trả một quyền của Operator hoặc Pigpro | Trả quyền kể cả khi ca Fail, so lại API |
| 007 | Đổi tên camera QA | Trả tên cũ |
| 008 | Bật, tắt pipeline và lưu vùng đặt mặt của camera FaceID | Tắt pipeline, trả vùng mặc định |
| 009 | Tạo `tcrole<mã chạy>@cpf.co.th` | 1 tài khoản tới lúc dev gỡ |
| 010 | Đăng ký xe `60C-6<số>` | Xe không xóa được, ở lại web |

Mật khẩu tài khoản test do test sinh lúc chạy, không dùng mật khẩu ghi trong Data input của 004, 009.

## Web lệch TC

Chưa chạy web với code mới. Web chưa đổi theo TC thì ca Fail hoặc Blocked, giữ Expected theo TC:

- Bảng quyền trên web còn bộ quyền cũ, có quyền xóa: mọi ca có `requireDefaultPermissions` sẽ Blocked vì khác mặc định.
- Quyền camera và quyền cấu hình thuật toán AI còn là hai công tắc: 007 bước 1, 008.
- Operator gõ `/users` vẫn vào được trang (khảo sát TCUSER ngày 22/12/2026): Pigpro ở mức "Không" có thể cũng vậy, 009 bước 3.
- Hộp sửa quyền còn lựa chọn thêm và xóa tài khoản: 009 bước 1.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Bài offline | 30 lớp, 187/187 Pass, chạy ba đợt |
| Dry-run TCROLE | 13 ca, đủ 13 mã của `tc/TCROLE.md`, không thiếu, dư, trùng |
| Dry-run toàn dự án | 664 bài, 477 mã, không trùng (nền đã gộp 638 bài, 477 mã; gỡ 2 mã, thêm 2 mã) |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

Chưa có bằng chứng chạy thật cho phần nào của lượt này. Bài offline mới:

- `PermissionEditorOfflineTest`, 8 bài trên trang giả: đăng ký trả quyền trước lần gạt đầu, ca dừng khi hộp còn mở, lần lưu ghi muộn, nhóm khác bị đổi, API không đọc được, trả theo vị trí khi khác ngôn ngữ, ô khác bị đổi trên bảng, quyền chưa tắt ở API thì không gửi request.
- `PermissionMatrixOfflineTest`, 5 bài: Operator đúng mặc định thì qua, lệch một quyền hoặc thiếu khóa thì Blocked và chưa gọi API, response không đọc được, hai nhóm trùng tên.
- `LockedAddButtonOfflineTest`, thêm 1 bài và 1 trường hợp: hộp tiêu đề khác là Fail, nút không có dấu hiệu khóa nhưng không mở hộp thì đạt ở phép kiểm riêng của 005.
- `RoleHelperOfflineTest`, 2 bài: nhận công tắc camera hoặc AI đứng riêng, mã nào mới chắc là chưa tạo tài khoản.

## Câu hỏi

Không có câu hỏi mới. TCROLE_008 chờ Q55: camera FaceID đã xác nhận riêng nhưng pipeline thực tế dùng chung 9 camera, tắt pipeline là tắt cả nhóm. Chưa trả lời thì để trống `SF_TCFACE_PIPELINE_DEDICATED`, ca Blocked trước khi mở trang.

## Đã xử lý review

Review `775a690`: Đạt, 4 lỗi Thấp, sửa ở `be20438`. Expected giữ nguyên.

| Mã lỗi | Cách sửa | Bài offline |
| --- | --- | --- |
| R1 | Chờ lần ghi cuối hết giờ thì Fail, nêu tên nhóm và nhờ kiểm bằng tay. TCUSER_026, 029 gửi request sửa quyền qua `PermissionEditor.sendRefusedEdit`: không có phản hồi thì chờ lần ghi muộn rồi trả lại, chờ hết giờ cũng Fail kèm tên nhóm | `saveThatHasNotLandedInTimeIsReported`, `editRequestWithoutAnAnswerIsUndoneWhenItLands`, `editRequestThatNeverLandsIsReported`, `refusedEditRequestIsNotUndone` |
| R2 | TCROLE_008 đòi `SF_TCFACE_PIPELINE_DEDICATED=true` ở dòng đầu, thiếu thì Blocked ở bước 1. Q55 ghi lại ở mục Câu hỏi và trong `.env.example` | `faceCaseStopsBeforeAnyActionWithoutADedicatedPipeline` |
| R3 | `assertRevoked` kiểm API đã tắt quyền trước request bị cấm ở 006 bước 6, 007 bước 11, 008 bước 9. TCROLE_010 bỏ hàm riêng, dùng chung hàm này | Hàm kiểm có `requestIsNotSentWhileTheApiStillGrantsThePermission`. Thứ tự gọi trong ba ca chưa có bài, cần phiên web |
| R4 | TCROLE_013 không còn đòi quyền mặc định. Token Operator chỉ lấy trong phần bước 1–5, nên thiếu tài khoản thì bước 6 vẫn chạy | Không có, ca gọi thẳng API |

Bỏ từng chỗ sửa của R1, R2 rồi chạy lại: chỗ nào cũng có bài Fail.

## Khi gộp

Đã gộp thử từng nhánh bằng `git merge-tree` (chưa biên dịch bản gộp): không còn chỗ nào gọi hàm, hằng đã bỏ.

- **`sua/tccam-tc2138`** (`fbd106b`): code chỉ xung đột ở `SharedCameras`, giữ thêm khóa `SF_TCROLE_DELETE_CAMERA_ID` của nhánh này. `RefusedDeletes` tự gộp, kiểm lại là còn `isRefusal`. `.env.example` tự gộp nhưng có hai bộ `SF_CAM_API_DELETE`, `SF_CAM_DELETE_STATUS`: bỏ một bộ, chú thích ghi cả TCCAM_013 và TCROLE_002.
- **`fix/tcveh-tc25`**: tự gộp, không xung đột. Bản cũ của nhánh đó còn bộ 6 quyền ở `PermissionGroupSpec`, `RolePermissionSupport`, `RoleTestSupport`, `AccessTestSupport`, `PermissionGroupsTest`, chú thích của `UserApiClient`. Nhánh đó chỉ sửa hàm `confirm` của `AccessTestSupport`, nên bản gộp lấy phần quyền của nhánh này. `VehicleDecisionTest` gọi `requireDefaultOperator()`, không phải đổi.
- **`tcppe`**: bộ 6 quyền cũ còn ở `PermissionGroupSpec`, `AccessTestSupport`, `PermissionGroupsTest`, chú thích của `UserApiClient`. Nhánh đó không sửa các file này nên bản gộp lấy của nhánh này. `PpeSupport` gọi `requireDefaultOperator()`, không phải đổi. Xung đột ở `Markup`, `FacePlacementZonePage`, `VehicleTestSupport`, `.env.example` không liên quan phần quyền.
- Mọi ca gọi `requireDefaultOperator` (TCFACE, TCFMON, TCFPZ, TCVEH, TCPPE) nay cần thêm `SF_TCUSER_API_PERMISSIONS`, thiếu thì Blocked.

## Muốn reviewer soi kỹ

- `PermissionEditor.restore`: thứ tự chờ lần lưu cuối, trả nhóm đã mở, rồi so 4 nhóm. Phần nào lỗi thì phần sau vẫn chạy.
- TCROLE_002: `RefusedDeletes.prepare` chạy trước lần đổi tên đầu tiên vì tên camera là dấu nhận biết khi kiểm đường dẫn. Chưa đủ điều kiện xóa thì bước 6 Blocked, các bước còn lại vẫn chạy.
- TCROLE_004: mọi request, token và khóa của lệnh xóa được kiểm trước request đầu tiên. Chỉ mã 4xx mới được coi là chưa tạo tài khoản. Mã khác hoặc mất kết nối thì các bước tạo sau không chạy.
- TCROLE_009: bước 6 chỉ gửi lại request thêm khi bước 4 đã chắc không tạo tài khoản. Bước 4 chỉ gửi khi API báo quyền đã tắt.
- TCROLE_008 bước 8: bấm nút Start Pipeline đang khóa rồi theo dõi hết thời gian khởi động tối đa. Khung trực tiếp chưa hiện thì phần nút vùng đặt mặt Blocked, vì không phân biệt được khóa do quyền hay do chưa có hình.
- TCROLE_010: xe không xóa được. Chỉ bấm thử nút khóa và gửi request khi API báo quyền đã tắt, chỉ đăng ký xe thứ hai khi các bước khóa đạt đủ.
- TCROLE_013: `falsePositiveRate` là null (chưa có event nào được đóng trong ngày) thì phần này Blocked, vì TC đòi đủ 4 số. Thiếu trường thì Fail.
