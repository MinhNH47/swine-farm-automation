# WAVE1 — Tám ca đợt 1

Đọc lại Testcases live lúc 10:01 ICT ngày 02/01/2027. Tám dòng A–I khớp bản đã đọc ngày 01/01. Nhánh sua/wave1-eight từ 4586e73e.

| TC_ID | Dòng A–I | Luồng và điều kiện còn thiếu |
|---|---:|---|
| TCCAM_035 | 290 | Camera Wall, cấu hình AI, GET camera và phục hồi tập trạng thái |
| TCCAM_036 | 291 | Event thật, bằng chứng và video hôm qua trước/sau khi tắt AI, sau đó phục hồi |
| TCROLE_014 | 355 | Hai tài liệu nghiệm thu nguồn, đăng nhập bốn nhóm, UI chỉ đọc và GET ma trận |
| TCPIG_027 | 531 | Tạo P1/P2 trên UI, đọc lại biểu mẫu, POST của P4 phải bị từ chối |
| TCSEC_006 | 589 | Ba hộp bằng chứng, URL thực từ Network, điều hướng ẩn danh và GET không xác thực |
| TCSEC_008 | 591 | 20 thao tác qua hai phiên UI, GET đối chiếu bước lưu, đối chiếu nhật ký và hoàn nguyên |
| TCSEC_009 | 592 | Đăng nhập độc lập, mở URL trực tiếp, kiểm GET 200, 403 và 401 |
| TCSEC_010 | 593 | Kiểm điều khiển UI, gửi sửa/xóa tới bản ghi QA đã xác nhận và đọc lại |

## Điều kiện thực thi

- Cấp tài khoản QA System Admin, Farm Manager, Pigpro và Operator tương ứng với ca. Mỗi phiên dùng đăng nhập chuẩn. Nếu triển khai yêu cầu MFA tương tác, cần phương thức xác thực chính thức hỗ trợ automation cho các tài khoản này. Kiểm các lượt dùng chung theo PB-012.
- SF_WAVE1_QA_ORIGIN trùng origin SF_URL được cấp. TCPIG_027, TCSEC_008 và TCSEC_010 chỉ chạy khi cấu hình SF_WAVE1_DISPOSABLE=true trên triển khai QA dùng một lần.
- TCCAM_035/036 giữ SF_CAM_QA_ORIGIN, SF_CAM_ALL_AI_QA, SF_CAM_ALL_AI_35_ID, SF_CAM_ALL_AI_36_ID và SF_CAM_EN_STOPPED. TCCAM_036 cần SF_TCEVT_IMAGE_FIELD, SF_TCEVT_EVIDENCE_FIELD, schema bản ghi và ngày trên đồng hồ nguồn video. Hai mã camera phải tách riêng. Xem [TC01B](TC01B.md).
- TCROLE_014 giữ SF_TCROLE_CAMERA_ID, SF_TC01B_ROLE_VEHICLE_ZONE, SF_TC01B_ROLE_EVENT_ID, SF_TC01B_ROLE_SERVICE, SF_TC01B_ROLE_BATCH, SF_TC01B_ROLE_FORM_LABEL, SF_TCUSER_API_PERMISSIONS và SF_TCUSER_API_USER_LEVELS. SF_WAVE1_ROLE_EVENT_TYPE_LABEL và SF_WAVE1_ROLE_EVENT_TYPE nhận diện event thông thường. SF_WAVE1_ROLE_FACE_PHOTO là ảnh QA được phép dùng để chuẩn bị form. SF_WAVE1_ROLE_FACE_VALIDATE_PATH tùy chọn là API xác thực ảnh cùng origin được dev xác nhận chỉ kiểm ảnh và không lưu. Ca kiểm nút khi form hợp lệ, bỏ đi mà không bấm đăng ký. SF_WAVE1_ROLE_SIGNED_MATRIX và SF_WAVE1_ROLE_SUBMITTED_REPORT trỏ hai tài liệu nguồn dạng máy đọc JSON. Ma trận có id, version, approvals với mã phê duyệt developer và client, permissionGroups theo API và rows theo tên enum từng nhóm, mỗi nhóm có khóa 1–12. Dòng 1 là danh sách sidebar ngăn bằng |, dòng 8 là danh sách nhóm phân quyền ngăn bằng | hoặc absent. Các dòng khác theo giá trị allowed, unavailable hoặc absent như RoleAcceptanceMatrix. Báo cáo có matrixId, matrixVersion và results theo nhóm rồi theo web/api, mỗi mục 1–12 có expected, observed và result. Nếu bản gốc hiện chỉ có PDF hoặc XLSX, cần dev cấp bản máy đọc đối ứng cùng mã và phiên bản.
- TCPIG_027 khai bốn mã SF_WAVE1_PIG_P1 đến P4 và SF_TCPIG_FORM_RUN. Cả bốn thuộc lô dùng một lần vì biểu mẫu đã lưu không xóa được. SF_WAVE1_PIG_HISTORY_COLUMNS ánh xạ tên cột của 12 trường phiên và status. SF_WAVE1_PIG_FORM_FIELDS ánh xạ CSS trong hộp cho cùng trường cùng status, driver và plate. Tên trường phiên theo thứ tự session, batch, document, farm, gate, direction, start, end, expected, aiCount, difference, reason. Khi bảng không có đủ 12 trường của P2, khai SF_WAVE1_PIG_SESSION_LOOKUP với {id} và SF_WAVE1_PIG_SESSION_FIELDS ánh xạ các khóa nguồn JSON (chấm để đọc trường lồng), cùng mã phiên. SF_WAVE1_PIG_FORM_LABELS gồm create, open, save, close, pending, stopped. Khai SF_WAVE1_PIG_LAYOUT_SELECTOR và thứ tự nhãn do CP duyệt trong SF_TCPIG_027_CP_LAYOUT, ngăn bằng |. SF_WAVE1_PIG_FORM_LOOKUP là path GET theo phiên chứa {id}. SF_WAVE1_PIG_FORM_ARRAY là khóa mảng tại gốc hoặc @ cho mảng gốc. Khai SF_WAVE1_PIG_FORM_ID_FIELD, SF_WAVE1_PIG_FORM_SESSION_FIELD, SF_WAVE1_PIG_CREATE_FORM dạng POST path và body JSON chứa {id}, cùng SF_TCPIG_027_CREATE_ERROR do dev xác nhận.
- TCSEC_006 cần SF_WAVE1_MEDIA_FACE_CAMERA, SF_WAVE1_MEDIA_FACE_TIME, SF_WAVE1_MEDIA_PPE_CAMERA, SF_WAVE1_MEDIA_PPE_TIME, SF_WAVE1_MEDIA_PIG_SESSION. Thời gian dùng đúng chữ hiển thị ở Access Log. Khai các khóa SF_WAVE1_MEDIA_FACE_PREFIX, SF_WAVE1_MEDIA_PPE_PREFIX, SF_WAVE1_MEDIA_PIG_PREFIX là tiền tố cùng origin, bắt đầu và kết thúc bằng /. Khi ứng dụng dùng blob trong modal, khai SF_WAVE1_MEDIA_FACE_FILE, SF_WAVE1_MEDIA_PPE_FILE hoặc SF_WAVE1_MEDIA_PIG_FILE cho tên tệp fixture thực. Ba media phải là ba tài nguyên QA khác nhau. GET từ chối chấp nhận body rỗng hoặc lỗi UTF-8 dạng JSON, Problem Details, HTML hoặc text. Các kiểu nội dung khác cần hợp đồng dev.
- TCSEC_008–010 dùng SF_TC01B_AUDIT_PATH, SF_TC01B_AUDIT_TITLE, SF_TC01B_AUDIT_API và SF_TC01B_AUDIT_ID_FIELD. TCSEC_009 cần SF_WAVE1_AUDIT_DENIED_PATH hoặc SF_WAVE1_AUDIT_DENIED_LABEL. TCSEC_010 cần SF_WAVE1_AUDIT_TARGET_ID, SF_WAVE1_AUDIT_MARKER_FIELD, SF_WAVE1_AUDIT_MARKER bắt đầu QA-WAVE1-, SF_WAVE1_AUDIT_EDIT dạng PUT/PATCH path và body JSON chỉ chứa trường SF_WAVE1_AUDIT_MUTATING_FIELD, cùng SF_WAVE1_AUDIT_DELETE_PATH. Hai path ghi phải chứa đoạn {id}. SF_WAVE1_AUDIT_EDIT_STATUSES và SF_WAVE1_AUDIT_DELETE_STATUSES lần lượt chứa bốn mã dev chốt, ngăn bằng |, thứ tự System Admin, Farm Manager, Pigpro, Operator. SF_WAVE1_AUDIT_DETAIL_LABEL nhận tên nút hoặc liên kết mở chi tiết, row nếu mở bằng cả dòng, hoặc absent khi UI không có chi tiết. Có thể khai SF_WAVE1_AUDIT_LIST_LIMIT nếu GET mặc định không trả bản ghi fixture sau lượt đăng nhập bốn nhóm.

## Hợp đồng cấu hình TCSEC_008

Phần thao tác dùng hai phiên trình duyệt. GET chỉ dùng để đối chiếu thao tác đã lưu, lấy ID do ứng dụng sinh và đối chiếu nhật ký. Dev cấp API dọn QA có thể gọi lại nếu bước chính hoặc lần đọc cuối bị gián đoạn. Body hoàn nguyên camera, vùng PPE và quyền Operator cần {snapshot}.

| Khối JSON của SF_WAVE1_AUDIT_WORKFLOW | Trường bắt buộc |
|---|---|
| fixture | admin, manager là tên tác nhân hiện trong nhật ký. operator là định danh nhóm API. camera, countCamera, event và service là định danh fixture riêng. eventDecisionLabel, serviceRunning và restartConfirm là nhãn UI do dev cấp. |
| fixture, thao tác hồ sơ | faceRole, faceGate, facePhoto, faceLock, faceLockConfirm, vehicleType, vehicleGate, vehicleLockConfirm. facePhoto là ảnh tình nguyện viên QA được phép dùng để đăng ký. |
| fixture, người dùng và camera | userDeleteTemplate chứa {email}, userDeleteConfirm, cancel, permissionLabel, operatorPermissionApiKey, cameraDescriptionLabel. Khai mật khẩu tài khoản sinh trong lượt qua SF_WAVE1_AUDIT_USER_PASS. |
| fixture, PPE và đếm | ppeZone, ppeCameraLabel, ppeZoneReadPath chứa {camera}, ppePoints gồm ít nhất ba điểm khác nhau theo tỉ lệ khung dạng x,y\|x,y\|x,y. countZone, countCameraLabel, countStopConfirm, countResetConfirm. |
| labels | login, eventNote, eventResolve, edgeRestart là nhãn thao tác của nhật ký. |
| operations | Bắt buộc có personCreate/personEdit/personLock, vehicleCreate/vehicleEdit/vehicleLock, userCreate/userEdit/userDelete/operatorPermissionEdit, cameraEdit/ppeZoneSave, countStartFirst/countStop/countStartSecond/countReset. Mỗi mục có label, read (GET cùng tài nguyên), field (khóa JSON, đường dẫn chấm hoặc @ ở gốc), expected (giá trị JSON thật). Có resultId cho personCreate, vehicleCreate, userCreate, countStartFirst và countStartSecond. targetKey tùy chọn để đối chiếu mã hệ thống sinh thay cho tên hay mã lô. |
| cleanup | Có person, vehicle, user, operator, camera, ppe, event, counting. Mỗi mục có read, field và request dọn của phạm vi /api/qa/ theo hợp đồng. read trả snapshot cùng schema trước/sau. Hồ sơ người, xe, tài khoản và phiên riêng trả null hoặc mảng rỗng khi chưa dùng. |

Template API dùng {camera}, {event}, {operator}, {batch}, {person}, {vehicle}, {user} và các định danh fixture đã cấp. Tên, biển số, email, lô và ghi chú sinh từ mã lượt. Biến {description}, {editedDriver}, {initialUserName} và {editedUserName} mang các giá trị dùng trên UI. ID của đối tượng mới nhận từ GET và điền qua {personCreateId}, {vehicleCreateId}, {userCreateId}, {countStartFirstId}, {countStartSecondId}. Dùng {snapshot} ngoài dấu nháy trong body hoàn nguyên khi muốn gửi đúng JSON đã đọc. Không đặt thông tin xác thực trong URL, nội dung mô tả hoặc JSON hợp đồng.

SF_WAVE1_AUDIT_COLUMNS và SF_WAVE1_AUDIT_FIELDS lần lượt là sáu chỉ số cột và khóa API, theo thứ tự ID, người thực hiện, giờ, thao tác, đối tượng và lý do, ngăn bằng dấu |. SF_WAVE1_AUDIT_PAGE_REQUEST là path GET cùng endpoint gốc nhật ký, có query chứa {offset} khi dev hỗ trợ phân trang. Khi phân trang, dữ liệu phải sắp mới trước và trả đúng kích thước SF_WAVE1_AUDIT_PAGE_SIZE, từ 1 đến 200. SF_WAVE1_AUDIT_NEXT_LABEL là tên nút sang trang theo hợp đồng hoặc absent nếu UI hiển thị đủ cửa sổ test trên một trang. SF_WAVE1_AUDIT_SCAN_PAGES giới hạn số trang đọc, từ 1 đến 20. Mốc giờ chấp nhận ISO hoặc dd/MM/yyyy HH:mm[:ss] theo giờ Việt Nam. Dữ liệu UI và API cùng ID phải khớp đến độ chính xác UI hiển thị.

Bước dọn trả mô tả camera, vùng PPE và quyền Operator về snapshot gốc, gỡ hồ sơ, phiên riêng và trả trạng thái event QA. Cần hợp đồng dọn dùng lại được, ghi rõ định danh fixture. Chưa có API dọn được dev xác nhận. Không bật SF_WAVE1_DISPOSABLE cho triển khai đang dùng chung.

## File và lệnh kiểm

- CameraAiShutdownTest, PlaybackTestSupport xử lý fixture camera, token, bản ghi và phục hồi.
- PigConfirmationLiveTest, PigConfirmationFormPage, PigCountingHistoryPage xử lý biểu mẫu và nguồn phiên.
- RoleAcceptanceTest, RoleAcceptanceMatrix và AcceptanceDocuments dùng cùng ma trận cho tài liệu và lượt xem UI.
- EvidenceAccessTest, EvidenceMediaPage và AnonymousMediaClient kiểm quyền xem ảnh/video thật.
- AuditLogTest, AuditWorkflowUi, AuditAccessTest và OperationLogPage thực hiện nghiệp vụ, quyền đọc, quyền ghi và quan sát nhật ký. Các API client chỉ gọi các request đã khai. WaveOneTest kiểm origin và phiên QA.
- Hai lớp hồi quy mới là WaveOneSecurityOfflineTest và AcceptanceDocumentsOfflineTest.

~~~powershell
$env:ENV_FILE = 'D:/Java/Project/SwineFarm/.env'
$bash = 'C:/Program Files/Git/bin/bash.exe'
$runner = 'D:/Java/Project/SF_tools/scripts/gradle1.sh'
$worktree = 'D:/Java/Project/SF-Wave1'
& $bash $runner $worktree :tests:compileTestKotlin --console=plain
& $bash $runner $worktree :tests:test --tests '*HandoverEvidenceOfflineTest' --tests '*LoginResponseOfflineTest' --tests '*PermissionMatrixOfflineTest' --tests '*SharedCamerasOfflineTest' --tests '*PlaybackEvidenceTest' --tests '*InstallationFixturesTest' --tests '*CompatibilityConfigTest' --tests '*WallRecoveryOfflineTest' --tests '*SecurityHelperOfflineTest' --tests '*WaveOneSecurityOfflineTest' --tests '*AcceptanceDocumentsOfflineTest' --console=plain
& $bash $runner $worktree :tests:test -PincludeTags=wave1 --test-dry-run --console=plain
& $bash $runner $worktree :tests:secretScan --console=plain
~~~

## Xử lý review

| Mã | Cập nhật |
|---|---|
| R1 | Giữ token phiên UI trước khi mở tab, dùng cho danh sách camera, event và metadata bản ghi |
| R2 | So T0 với danh sách API đầy đủ và đúng mã camera QA |
| R3 | Quan sát đúng URL ảnh/video thực, tách GET ẩn danh và có bài hồi quy trang đăng nhập có logo |
| R4 | Chuyển các thao tác 2–5 và 8 sang Page Object trong hai phiên thật. Kiểm GET sau lưu, hai ID phiên khác nhau, Stop tự lưu và Reset thành Cancelled |
| R5 | Khôi phục qua snapshot đăng ký trước và retry kể cả lỗi ở lần GET kiểm ban đầu của cleanup |
| R6 | Đọc các trang cần thiết và đợi đủ từng nhóm thao tác mới. Kiểm ID trùng, mốc giờ và API cùng dòng |
| R7 | Dùng các mã HTTP do dev xác nhận từng vai trò, yêu cầu thay giá trị thật, kiểm có hoặc không có chi tiết. Lỗi trong lượt ghi dừng thao tác kế tiếp và vẫn GET kiểm trạng thái |
| R8 | Kỳ vọng 12 dòng dùng chung giữa tài liệu đã ký và từng lượt kiểm UI. Có bài hồi quy hai tài liệu cùng ghi sai quyền. Chỉ kiểm nút Register FaceID sau khi các ô hợp lệ và ảnh QA đã mở |

Các sửa bổ sung sau mốc vòng 2 giới hạn trường nguồn biểu mẫu ở P2, giữ token của TCSEC_009 trước điều hướng bị từ chối và kiểm snapshot sau cửa sổ hoàn nguyên.

## Kết quả

Build đạt. Bộ offline 58/58 bài thuộc 11 lớp đạt, gồm sáu bài hồi quy mới. Dry-run phát hiện đúng tám TC_ID. Lượt chạy với hai khóa origin cố ý sai dừng cả tám ca tại kiểm cấu hình trước trình duyệt. Secret scan đạt. Chưa chạy web QA vì dev chưa cung cấp fixture và hợp đồng cần điền. Tám ca giữ nguyên mã Testcases và tag wave1.
