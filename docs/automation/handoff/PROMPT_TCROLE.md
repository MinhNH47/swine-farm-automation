# Prompt automation TCROLE – Role-based Access Control

Soạn ngày 23/12/2026 từ Testcases `A349:I363`, SRS v0.3 (23/12/2026), Review UI v2, bảng gap SRS–code và code tại `456a521`. Cách làm lấy theo TCCAM, nhất là TCCAM_016, 017 và các lỗi review R1–R13. Dán toàn bộ phần dưới đường kẻ vào session code.

---

Tiếp tục automation CP Swine Farm trên project SwineFarm trong IntelliJ. Module: **TCROLE – Role-based Access Control**, TCROLE_001–015, 15 TC, chưa có code.

Lượt này làm 13 TC. **TCROLE_004 và 009 chưa viết**, chờ Rin chốt vì SRS v0.3 đã bỏ chức năng xóa tài khoản (mục 8).

## 1. Đọc trước

- `AGENTS.md`, `docs/automation/TRANG_THAI.md`, `PLAYBOOK.md`, `TONG_HOP_AUTOMATION.md`, `requirements/CHANGELOG.md`, `requirements/RESULT_MAPPING.md`, `handoff/README.md`.
- Mẫu TCCAM: `handoff/CAM_COMPLETE22.md`, `REVIEW_CAM_COMPLETE22.md`, `tests/camera/CameraFlowSupport.kt`, TCCAM_016 và 017 trong `tests/camera/CameraLifecycleTest.kt`.
- PLAYBOOK cần áp dụng: PB-002, 006, 009, 012, 013, 015, 016, 018, 020, 025, 028, 033, 035, 040, 047, 049, 055, 060, 062, 063, 065, 066.
- [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit): dò cột A tìm TCROLE (ngày 23/12 ở dòng 349–363), đọc A–I. Đây là nguồn chốt.
- [SRS v0.3](https://drive.google.com/file/d/1yyFPxhzTY2t1l8OKBqNZjjd64BE9vgUH/view): mục 2.3 (đặc điểm người dùng), 3.1.1, FR-EVT-05, FR-ADM-03, 04, 05, 07, 08 và ma trận phân quyền ngay sau bảng FR-ADM. Đọc phần tiếng Việt, vì phần tiếng Anh của FR-ADM-07 còn nội dung cũ.
- [Review UI v2](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit): tab 02 (GEN-02, 21), 03 (các Req ID ở mục 4), 05, 06.
- [Gap SRS–code](https://docs.google.com/spreadsheets/d/102Hae1WjJgmwEcArBNsQpRaPFm1-gTlFUoeTb4iEvoY/edit): BUG-037, 038, 042, 044. Bảng này đối chiếu code web ngày 25/11/2026 nên có thể đã cũ.

Thứ tự khi các nguồn lệch nhau: Testcases, SRS v0.3, Review UI. Bỏ qua các câu hỏi và trả lời cũ. Điểm lệch thì làm theo mục 8 và ghi vào bàn giao, không tự sửa kỳ vọng.

## 2. Nhánh và worktree

- Nền: `integration/automation`, mốc `456a521`. Fetch và kiểm tra commit mới nhất trước khi tách nhánh.
- Nhánh `tcrole`, worktree `D:\Java\Project\SF23role`. Agent review dùng `D:\Java\Project\SF23role-review`.
- Nhánh `fix/tcwall-complete23` (`711c061`) chưa tích hợp, có sửa `AppTest`, `CameraFlowSupport`, `InstallationCheckpoints`, `EventApiClient`, `EventsPage`, `CameraWizardPage`. Nhánh đó đã chuyển `qaOrigin()` lên `AppTest`. Kiểm nhánh này trước khi sửa file chung, dùng cùng chữ ký.
- Chạy Gradle ở worktree khác thì đặt `ENV_FILE` trỏ tới `.env` của project chính. Không mở file đó.
- Giữ nguyên thay đổi chưa commit và worktree của session khác.

## 3. Quy tắc chung

1. Dùng đúng hai agent, code và review độc lập, theo `AGENTS.md`.
2. Đối chiếu từng Pre-condition, Data input, Steps, Expected với test. Mỗi bước có Expected phải có assertion, thông báo bắt đầu bằng "Bước N:".
3. Tên hàm, `@Tag`, tiền tố `@DisplayName` đúng TC_ID ở cột A. Tag loại kịch bản: `SecurityPermissionCase`, `E2ECase`; 014 thêm `Android`, 015 thêm `iOS`.
4. Không tạo placeholder để tăng số lượng. TC làm được một phần thì kết thúc Blocked và ghi rõ bước còn thiếu.
5. Test không gọi trực tiếp `Page`, `Locator`. Page Object không chứa assertion. Không `Thread.sleep`, `println`, `!!`.
6. Không truy cập production. Không đọc `.env`. Không viết cứng URL, IP, tài khoản, mật khẩu, mã camera, tên khu vực.
7. Viết code từ TC trước. Chỉ chạy TC trên web khi Rin yêu cầu. Locator chưa khảo sát trên DOM thật thì ghi "giả định" trong bàn giao.
8. `BaseTest`, `BasePage`, `ServerCheck` đã xử lý mất kết nối. Không tự bắt lỗi mạng trong test.
9. Commit trên nhánh `tcrole`. Chưa merge, chưa push, chưa sửa Google Sheets.
10. Chỉ ghi Pass cho test đã chạy thành công trên web. Compile và dry-run ghi riêng.

## 4. Phạm vi 15 TC

| Đợt | TC_ID | Nội dung | Req ID |
|---|---|---|---|
| 1. Quyền mặc định, API | 001 | PATCH event: 3 nhóm 200, Operator 403 | EVT-DETAIL-17, USER-GROUP-07 |
| | 002 | Sửa tên camera, xóa camera bị từ chối | CAM-EDIT-13, CAM-LIST-26, USER-GROUP-07 |
| | 003 | Dừng, bật service | CAM-LIST-19, USER-GROUP-07 |
| | 013 | API đọc của Operator, 403 và 401 | USER-LIST-12, GEN-02 |
| 2. Quyền mặc định, giao diện | 012 | Gỡ khóa nút bằng DOM, gọi thẳng API | GEN-02, EVT-DETAIL-17 |
| | 014, 015 | Operator trên Android, iOS, màn dọc và ngang | GEN-02, EVT-LIST-26, EVT-DETAIL-17, CAM-ADD-25, USER-LIST-12 |
| 3a. Đổi quyền nhóm | 005, 006 | Xử lý sự kiện của Operator, Pigpro | USER-GROUP-08–14, EVT-LIST-26, CAM-LIST-19 |
| | 007 | Quản lý camera của Operator | USER-GROUP-08–14, CAM-ADD-25, CAM-EDIT-13, CAM-LIST-26 |
| | 010 | Dữ liệu đăng ký của Operator | USER-GROUP-08–14, VEH-REG-12, VEH-LIST-16 |
| | 011 | Đổi quyền khi trang chi tiết đang mở | USER-GROUP-14, EVT-DETAIL-17 |
| 3b. Cần trang FaceID | 008 | Cấu hình thuật toán AI của Operator | USER-GROUP-08–14, FPZ-ZONE-01, 08 |
| 4. Chờ Rin chốt, chưa viết | 004, 009 | Thêm, xóa tài khoản theo cấp; mức quản lý người dùng | USER-LIST-11, 12, 15, 24, USER-GROUP-11 |

Req ID là ánh xạ theo nội dung, cột TC của các dòng này trên Review UI chưa ghi TCROLE. Đối chiếu lại rồi ghi vào bàn giao.

Làm theo thứ tự đợt. Mỗi đợt compile, dry-run và `secretScan` đạt, commit rồi mới sang đợt sau.

## 5. Thiết kế code

**Dùng lại**

| Việc | Có sẵn |
|---|---|
| Đăng nhập, phiên thứ hai, gom Blocked | `AppTest.loginAs`, `newSecondSession(role)`; `BlockerTest.block`, `assertDevText`, `finishWithBlockers` |
| Token của phiên giao diện | `LoginPage.storedSessionToken` (PB-049), mẫu `CameraFlowSupport.browserToken`, `roleTab` |
| Camera | `CameraApiClient.list`, `rename`, `stopService`, `remove`; `CameraListSpec.managementCameras`; `CameraManagementPage.tryAdd`, `tryServiceAction`, `serviceHasStatus`, `serviceActions` |
| Event | `EventApiClient.list`, `updateStatus`, `summary`; `EventsPage.rowActionNames`, `setResolved`, `clickViewEvidence`, `scrollTableToActions`, `browserBack`; `EventDetailPage.actionNames`, `clickAction`, `waitForStatus`, `noteEditorVisible` |
| Bảng quyền | `PermissionGroupsPage.permissionRows`, `switches`, `clickCardAction`; `UserApiClient.permissionGroups`; `PermissionGroupSpec` |
| Xe | `VehicleRegistrationPage`, `RegisteredVehiclesPage`; `VehicleTestSupport.newPlates`, `registerVehicles`, `findVehicle` |
| Không tải lại trang, cuộn ngang | `BasePage.documentIdentity`, `hasHorizontalScroll`, `setViewport` |

**Chuyển lên `tests/support` vì có module thứ hai dùng.** Không chép bản thứ hai, giữ nguyên hành vi của module cũ:

- `VehicleTestSupport.onTeardown` và `restoreEnvironment`.
- `CameraFlowSupport`: `observeWithin`, `browserToken`, `pipelineTarget`; `CameraLifecycleTest`: `command`, `renameCamera`, `assertNoDelete`.
- `EventsTestSupport`: `camera`, `broker`, `publish`, `seededId`. Lớp này gắn `@Tag("TCEVT")` nên TCROLE **không kế thừa trực tiếp**. Tiền tố marker truyền vào, TCROLE dùng `TCROLE E1 <mã chạy>`.
- `VehicleTestSupport.newPlates`, `registerVehicles`; `VehicleApiClient.ApiCall`.

**Tạo mới**

- `tests/role/`: `RoleTestSupport.kt` và class theo đợt. `captureSessionArtifacts = false` như TCCAM.
- `PermissionGroupsPage`: bật hoặc tắt một công tắc theo tên, bấm lưu, chờ hộp đóng. TCUSER_026–029 cũng cần các hàm này nên đặt ở page, không đặt trong test TCROLE.
- `CameraManagementPage`: gỡ thuộc tính khóa của nút trong đúng hàng service (012).
- 008: page object tối thiểu cho FaceID Access Control, chỉ gồm chọn khu vực, chọn camera, đọc "Start Pipeline", hộp "Face placement zone". Project chưa có page này, TCFACE và TCFPZ sẽ dùng tiếp.

**Endpoint**

| Việc | Endpoint | Trạng thái |
|---|---|---|
| Đổi Status event | `PATCH /api/events/{id}` | Đã có trong code |
| Sửa tên, xóa camera | `PUT`, `DELETE /api/cameras/{id}` | Đã có trong code |
| Dừng service | `SF_CAM_STOP_SERVICE_PATH` | Đã có khóa |
| Bật service | Gap nêu `POST /api/ai-services/{name}/use-camera` | Chưa xác nhận |
| Đọc vùng đặt mặt | `GET /api/cameras/{id}/face-roi` | Theo TC |
| Lưu vùng đặt mặt | Chưa có | Dev cung cấp |
| Đăng ký xe | `POST /api/vehicle-access/whitelist` | Theo TC, tên trường do dev cung cấp |
| Sửa quyền nhóm | Chưa có | Làm qua giao diện |

Không đoán endpoint. Khóa trống thì Blocked ở đúng bước đó.

## 6. Fixture

Thêm vào `.env.example`, để trống giá trị:

| Khóa | Dùng cho |
|---|---|
| `SF_TCROLE_CAMERA_ID`, `SF_TCROLE_SERVICE` | 002, 003, 005, 006, 007, 012. Camera QA riêng, Online, service đang chạy |
| `SF_TCROLE_API_START_SERVICE` | 003. Dạng `METHOD /api/path [body]` |
| `SF_PIGPRO2_USER`, `SF_PIGPRO2_PASS` | 006. Tài khoản Pigpro thứ hai. Tên khóa `*_PASS` để `secretScan` quét được. `Role` chỉ có 4 nhóm nên đọc riêng qua `EnvConfig`, không thêm nhóm mới vào `Role` |
| `SF_TCROLE_FACE_ZONE`, `SF_TCROLE_FACE_CAMERA_ID`, `SF_TCROLE_FACE_LEFT_FIELD`, `SF_TCROLE_API_SAVE_FACE_ROI` | 008 |
| `SF_TCROLE_REGISTERED_PLATE` | 010, xe `<biển B>` đang Active |
| `SF_TCROLE_API_REGISTER_VEHICLE` | 010, body do dev cung cấp |
| `SF_TCROLE_EN_NO_ACCESS` | 014, 015 bước 6, cách báo không có quyền |

Dùng khóa có sẵn: 4 cặp tài khoản, `SF_MQTT_*`, `SF_CAMERA_ID`, `SF_CAM_QA_ORIGIN`, `SF_CAM_STOP_SERVICE_PATH`, `SF_CAM_EN_STOPPED`.

**Khác TCCAM ở camera.** TCCAM tạo camera dùng một lần rồi xóa (`withOwnedCamera`). TCROLE dùng camera QA cố định do dev cung cấp, vì:

- Pre-condition của TC ghi như vậy.
- SRS v0.3 (FR-ADM-04) bỏ chức năng xóa camera. Khi web làm theo, `withOwnedCamera` không dọn được và lượt sau bị chặn vì trùng IP.

Trước mỗi TC, kiểm `SF_CAM_QA_ORIGIN` trùng `SF_URL`, camera Online, service đang chạy, tên camera không bắt đầu bằng "TCROLE". Sai thì Blocked và nêu điều kiện. Theo BUG-037, pipeline tự dừng sau 5 phút không ai mở trang có camera đó, nên kiểm ngay trước bước thao tác chứ không chỉ ở đầu TC.

**Event.** Publish xong thì tìm theo `detectedObject` để lấy id. Không lấy dòng đầu bảng.

**Xe (010).** Không xóa được, mỗi lượt để lại một xe. Kiểm cả hai biển `60C-7…`, `60C-6…` chưa có trong whitelist, chỉ đăng ký khi các bước trước đã đạt, ghi biển vào bàn giao. Không gọi `DELETE …/whitelist/{id}`.

## 7. Bảo vệ dữ liệu dùng chung

Đợt 3 đổi quyền của **cả nhóm**, ảnh hưởng mọi người đang dùng tài khoản nhóm đó trên QA.

1. Đọc `GET /api/permission-groups` trước khi mở hộp sửa. Quyền khác mặc định thì Blocked, không tự sửa về mặc định.
2. Đăng ký hoàn nguyên **trước** lần bấm lưu đầu tiên (lỗi R3 của TCCAM, PB-062, PB-066). Hoàn nguyên chạy trên phiên System Admin riêng, không phụ thuộc trang mà test đang dừng.
3. Hoàn nguyên xong đọc lại API và so đủ 6 quyền của cả 4 nhóm với mốc ban đầu. Lệch thì Fail, thông báo nêu nhóm, quyền và giá trị cần trả bằng tay.
4. Đợt 3 chạy riêng, tuần tự. Không chạy cùng TCUSER, TCCAM, TCEVT, TCVEH, TCWALL, TCDASH hay lượt test tay nào dùng Pigpro, Operator. Ghi giờ bắt đầu, kết thúc (PB-035).
5. 003, 005 dừng service. Theo BUG-038, camera khác cùng dịch vụ có thể mất xử lý khoảng 10 giây. Hoàn nguyên bật lại service và chờ `running`.
6. 002, 007 đổi tên camera. Hoàn nguyên trả tên cũ. Ở 007, nếu Operator không đổi lại được tên thì hoàn nguyên bằng System Admin.
7. 002 bước 6 gửi request xóa camera. Được chấp nhận thì báo Fail, nêu mã camera để dev tạo lại, không gửi tiếp các request xóa còn lại.
8. Request kỳ vọng 403 mà được chấp nhận: báo Fail, hoàn nguyên, đọc lại dữ liệu.
9. 008 lưu vùng đặt mặt. Đọc vùng gốc qua API trước, hoàn nguyên về đúng vùng đó.
10. Không bấm chuông trong module này (PB-012).

## 8. Điểm cần xử lý theo requirement hiện tại

**TC lệch SRS v0.3.** Làm theo cột "Cách làm" và đưa vào bàn giao để Rin chốt:

| TC_ID | TC ghi | SRS v0.3 ghi | Cách làm |
|---|---|---|---|
| 004 | System Admin thêm được System Admin; Farm Manager, System Admin xóa được tài khoản | FR-ADM-07: chỉ thêm, sửa nhóm thấp hơn; không có chức năng xóa hay khóa tài khoản | Chưa viết. Tài khoản tạo ra không còn cách dọn |
| 009 | Hai mức "chỉ thêm", "thêm và xoá" | Không còn quyền xóa tài khoản | Chưa viết |
| 008–011 | Quyền mới áp trong 5 giây, không F5 | FR-ADM-08: có hiệu lực sau khi tải lại trang | Viết theo TC, ghi "chờ chốt" |
| 003, 005, 006, 007 | Bật, tắt pipeline đi theo quyền Xử lý sự kiện | Ma trận xếp pipeline cùng dòng với thêm, sửa camera | Viết theo TC. Giá trị mặc định 2 cách như nhau nên 003 không bị ảnh hưởng |
| 010 | Mặc định Operator được thêm và sửa dữ liệu đăng ký | Operator được đăng ký, không được sửa | Viết theo TC, ghi "chờ chốt" |
| 002 | Tiêu đề: chỉ System Admin xóa được camera | FR-ADM-04: không nhóm nào xóa được, chỉ chuyển Ngừng sử dụng | Các bước chỉ kiểm 3 nhóm bị 403 nên vẫn đúng. Không thêm bước xóa bằng System Admin |

**Web có thể chưa đạt (BUG-044).** Theo bảng gap, API áp quyền mới ngay nhưng giao diện giữ nút theo quyền cũ tới khi đăng nhập lại. Bước giao diện của 005–008, 010, 011 có thể Fail. Giữ nguyên assertion, không đăng xuất rồi đăng nhập lại để lách. Phần API của cùng TC vẫn phải kiểm được: dùng `assertAll` cho các kiểm tra độc lập trong một bước.

**TC tự lệch hoặc thiếu**

| TC_ID | Vấn đề | Cách làm |
|---|---|---|
| 010 | Data input thiếu Vendor, trong khi Vendor cần nhập | Nhập "An Phát" như TCVEH_037 |
| 010 | Biển dùng 4 số cuối của mã chạy nên có thể trùng | Dùng `newPlates` |
| 009 | Bước 10 ghi `add_delete`, API đang đọc là `addDelete` | Ghi vào bàn giao, chưa viết |
| 004 | Bước 7 gửi request xóa tài khoản System Admin dùng chung | Khi được viết: xóa vào tài khoản System Admin tạm, cần Rin duyệt như TCUSER_008 |

**Khi viết assertion**

- 008, 010, 011: đo 5 giây bằng `observeWithin`, mốc tính từ lúc hộp quyền lưu xong. Kiểm `documentIdentity` của phiên Operator không đổi.
- 005: bước 4 và 6 mở URL, bước 11 có F5. Không dùng assertion "không tải lại trang" cho TC này.
- 005, 007, 010: "các ô khác không đổi" là so toàn bộ bảng quyền trước và sau, trừ đúng một ô.
- 006: kiểm bằng cả hai tài khoản Pigpro, phiên giao diện của tài khoản 1 và token của tài khoản 2.
- 005 bước 8, 014 và 015 bước 5: nút thêm camera phải **hiện** và không mở hộp. Nút bị ẩn là Fail.
- 001, 006, 012, 014, 015: nút đổi trạng thái event phải **không có**, khác với nút bị khóa (GEN-02). Chờ dòng event và khối thao tác tải xong rồi mới kết luận vắng mặt.
- 012 bước 6–7: bắt request từ trước khi bấm. Không phát sinh request thì đạt; có request thì mọi response phải là 403. Sau 10 giây kiểm lại service bằng cả giao diện và API.
- 013: kiểm khóa cấp ngoài `items`, `total`, `limit`, `offset`. Bước 3 kiểm không có trường `password` ở mọi cấp JSON. Bước 6 dùng client không token.
- 003: chờ state trên API tới khi đổi, tối đa 10 giây khi dừng, 30 giây khi bật. Không chờ cố định.
- 014, 015 chạy giả lập Chromium và WebKit, 390×844 rồi 844×390. Ghi cần đối chứng thiết bị thật.

**Lỗi review của TCCAM cần tránh**

- Dùng `TextMatch.escape` trong regex của locator, không dùng `Pattern.quote`.
- Nút service phải nằm trong đúng hàng của camera và service, tìm ra đúng một nút.
- API thiếu `items` hoặc `total` thì chưa được kết luận là dữ liệu đã trả về cũ.
- Bảng fixture trong bàn giao phải khớp khóa mà từng TC thực sự đọc.
- Không để lại hàm không có nơi gọi.

## 9. Kiểm tra và review

1. Compile, `git diff --check`.
2. `gradlew.bat :tests:test --test-dry-run --tests "*tests.role*"`: đúng 13 mã, không thiếu, dư, trùng so với cột A (trừ 004, 009).
3. Dry-run toàn dự án để chắc module khác không mất ca. Mốc trước khi làm: 350 ca mặc định, 352 TC_ID. Đọc lại mốc trong `TONG_HOP_AUTOMATION.md` nếu nhánh nền đã đi tiếp.
4. Có chuyển hàm lên `tests/support` thì rà nơi gọi và dry-run riêng TCCAM, TCEVT, TCVEH, TCUSER.
5. Khi Rin yêu cầu chạy thật: chạy từng đợt, báo Rin trước khi bắt đầu đợt 3. Fail thì chạy lại 2 lần, riêng 010 không chạy lại tự động vì mỗi lượt để lại một xe.
6. `gradlew.bat :tests:secretScan` đạt trước mỗi commit và sau mỗi lượt chạy. Dựa vào exit code.
7. Agent review kiểm đúng hash trên worktree riêng, tự đọc sheet, soi kỹ: thứ tự đăng ký hoàn nguyên, đường hoàn nguyên khi test dừng giữa chừng, assertion phần tử vắng mặt, chỗ Blocked che mất lỗi thật, token có lọt vào log hay thông báo assertion không.

## 10. Bàn giao

- `handoff/TCROLE_001_015.md` theo mẫu A, `handoff/REVIEW_TCROLE_001_015.md` theo mẫu B.
- Cập nhật PLAYBOOK, TRANG_THAI, TONG_HOP_AUTOMATION trên nhánh `tcrole`. Chỉ thêm phần của TCROLE.
- Ghi các hàm sửa quyền nhóm để TCUSER_026–029 dùng lại, và page FaceID để TCFACE, TCFPZ dùng lại.

Báo cáo cuối:

| Req ID | TC_ID live | TC_ID code | Thay đổi | File:dòng | Kết quả xác minh | Trạng thái |
|---|---|---|---|---|---|---|

Kèm số TC đã viết, partial, chưa viết; số TC chạy thật Pass, Fail; điều kiện để mở từng TC Blocked; danh sách việc cần dev cung cấp; điểm lệch giữa Testcases, SRS v0.3 và Review UI; hash code và hash review.

Mục tiêu: 13/15 TC có automation thực chất. Thiếu fixture hoặc endpoint thì ghi điều kiện Blocked và làm tiếp TC độc lập.
