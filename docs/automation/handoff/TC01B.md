# TC01B · Lắp đặt, MFA, camera, phân quyền và bảo mật

01/01/2027 · Đọc A–I live khoảng 10:07 ICT, đọc lại cột A lúc 16:13 ICT · Sheet sửa gần nhất lúc 15:14 ICT ngày 29/12/2026 · Nhánh `sua/ins-log-cam-role-sec-0101` từ `6af71f68`. [Testcases](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588)

## Testcase

| Module | Dòng Testcases | TC_ID | Số |
| --- | --- | --- | ---: |
| Installation & Setup | 40–43 | TCINS_012–015 | 4 |
| Login & Session | 70–73 | TCLOG_027–030 | 4 |
| Camera Management | 290–291 | TCCAM_035–036 | 2 |
| Role & Permissions | 355 | TCROLE_014 | 1 |
| Security & Data Protection | 587, 589–593 | TCSEC_004, 006–010 | 6 |
| Compatibility | 562–567 | TCCOMPAT_001–006 | 6 giữ lại |

A568 đã là TCPERF_001. TCCOMPAT_007/008 giả lập điện thoại đã bỏ trên Testcases, dỡ hàm, tag, bộ lọc cũ và nhánh chạm chỉ phục vụ hai ca này. Kết quả cũ giữ ở [bàn giao Tương thích](TCCOMPAT_001_008.md) và phần [đối chiếu mã](../requirements/RESULT_MAPPING.md). TCLOG_027–030 là kịch bản MFA hiện tại, tách khỏi các kết quả mã trùng trong lịch sử. TCFMON_012/014 chờ xác nhận theo F425/F427.

## File đã thêm hoặc sửa

- `InstallationAcceptanceTest` đối chiếu hồ sơ hai trại, đo loa/đèn theo mốc, mở UI và đọc GET đúng origin trại. Bằng chứng hiện trường ghi trong cùng lượt. Ca 012 đọc lại đúng event có media phát và độ phủ bản ghi. Ca 013 mở login trong LAN và đọc chứng cứ từ máy thứ hai. Ca 014 mở event và đọc API của từng trại. Ca 015 so Camera Management, thông tin Edge, sơ đồ và hai tài khoản.
- `LoginMfaTest` để người giữ tài khoản tự nhập toàn bộ thông tin System Admin trên trình duyệt. Quan sát UI, có/không có phiên, thời điểm POST xác nhận và phản hồi đã lọc của phần Postman. TCLOG_030 chạy UI và API với ba tài khoản được cấp.
- `CameraAiShutdownTest` kiểm luồng hình tiến trên Wall, giữ Total Cameras, kiểm đồng thời trạng thái API và khôi phục cả tập pipeline. Với 036, khóa định danh event và phát lại đúng một ô ghi, đối chiếu ngày trên video. Dùng lại `CameraActionSupport`, `PlaybackTestSupport`, `WallMotion` và workspace cleanup.
- `RoleAcceptanceTest` mở sidebar và các điều khiển tương ứng từng nhóm, chỉ xem và hủy Add User. Đối chiếu ma trận API bằng `PermissionMatrix`. `OperationLogPage` dùng chung cho nghiệp vụ nhật ký và kiểm quyền.
- `AuditLogTest` đọc nhật ký web/API, đối chiếu đủ thao tác cùng mã, người, giờ, đối tượng và lý do. TCSEC_009 dùng GET quyền đọc chuẩn với các phiên tách riêng. TCSEC_010 đọc dòng thật và so dấu vân tay với chứng cứ trước/sau đã cấp.
- `SecurityHandoverTest` đối chiếu chuỗi HTML trơ, quyền media và các báo cáo đã có. TCSEC_004 chỉ kiểm chuỗi trơ, ghi Blocked cho tác động của chuỗi gốc cần chứng cứ riêng. TCSEC_007 đọc báo cáo nguồn, thư viện, tệp route xuất từ spider và HTML có sẵn.
- `HandoverEvidence` dùng tệp UTF-8 theo ca, đối chiếu mã lượt và bản cài từ cấu hình. `HandoverEvidenceOfflineTest` kiểm dữ liệu thiếu, tệp sai, sai mốc, chuỗi bị parse thành phần tử, sai actor/đối tượng và nhật ký thay đổi.

## Cấu hình khi chạy tại QA hoặc trại

Cài Chrome và viewport theo Testcases. Dùng PB-012 để tránh trùng tài khoản và thiết bị giữa các lượt. Mốc trong bằng chứng lấy từ nguồn quan sát đã cấp, dưới dạng UTC ISO 8601. Lưu tệp ngoài worktree theo tên `<TC_ID>.properties`, một khóa bằng một giá trị trên mỗi dòng UTF-8. Tệp có thể có BOM ở đầu, như khi lưu từ PowerShell. Danh sách ngăn cách bằng `|`, giá trị `-` biểu thị danh sách rỗng. Biến `SF_TC01B_EVIDENCE_DIR` trỏ tới thư mục chứng cứ. Đặt `SF_TC01B_EVIDENCE_RUN` và `SF_TC01B_RELEASE` từ lịch QA/bản triển khai, độc lập với tệp. Lỗi phân tích chỉ hiện tên trường. Mỗi tệp bắt đầu với:

```properties
case=TCLOG_027
format=1
run=qa-run-id
release=qa-release-id
```

Chứng cứ chỉ gồm trường cần so sánh. Loại bỏ mật khẩu, mã MFA, token, cookie, URL ký và body xác thực trước khi giao. Bật trình duyệt hiển thị cho các bước người dùng nhập thông tin. Thư mục ready/confirmed lấy từ `SF_TCINS_CHECKPOINTS_DIR`. Với MFA, tệp `.confirmed` chỉ ghi giờ UTC ISO 8601. Test tắt trace, video và ảnh của phiên có xác thực. Chọn lọc kết quả phản hồi bằng trạng thái, loại challenge và việc token dùng được, không lưu giá trị token.

| Ca | Phần cần cấu hình hoặc bằng chứng được cấp |
| --- | --- |
| TCINS_012 | Cho từng TC1/TC2 ghi mốc `internetDown`, `internetUp`, lần tải công cộng trước/sau, thời gian Wall và Playback, 4 event AI và event đếm với `eventId`, `cameraId`, `observedAt`, `eventType`, `severity`. Ghi thời điểm, mã, trạng thái và các giá trị lô, PDF, xe theo cột G–I. Ghi `recordingCameras` gồm hai mã. Kết quả tại thời điểm mất Internet là bằng chứng hiện trường. UI/API chạy lại sau khi khôi phục dùng ID và thời gian đã ghi. |
| TCINS_013 | Ở LAN máy 1 dùng `SF_TCINS_SITE` và HTTPS trại. Giao biên nhận máy ngoài LAN gồm mã máy, kết quả tải Internet, lần mở web, đầu truy cập công cộng, API và lần chuyển máy vào LAN. Nhận diện hai máy và các mốc `external.time`, `joined.time`. |
| TCINS_014 | Biên bản vật lý ba vị trí mỗi trại nhập `locations`, `inventory`, trạng thái đầu, mốc `triggered`, `sirenOn`, `sirenOff`, `lampOn`, kết quả đèn. Ghi trạng thái vị trí khác, thời lượng cách ly trước/sau, mã event Critical, hai camera/lượt xe và giờ vào/rời cách ly. |
| TCINS_015 | Dùng `SF_TCINS_TC1_INVENTORY_JSON` và `SF_TCINS_TC2_INVENTORY_JSON`. Giao trích xuất đọc được của biên bản, hướng dẫn, năm tài liệu kỹ thuật và hai mục chuyển giao. Trường `*.readableRef` là tệp văn bản đã lọc đặt cùng thư mục. Đối chiếu thêm `diagramCameras`, `diagramEdge`, `edgeIdentities`, `admins` từng trại. Hai người giữ tài khoản tự nhập mật khẩu và mã MFA ở bước 7. |
| TCLOG_027–029 | Dev chốt nhãn màn MFA, nút, thông báo, path POST và thời hạn/ngưỡng sai qua `SF_TCLOG_MFA_*`. Đặt bí danh tài khoản QA ở `SF_TCLOG_MFA_ACCOUNT_ALIAS`, cùng trường `account.alias` trong bằng chứng. Ghi `observedAt`, challenge/verify/users và các trạng thái; nhánh 029 ghi có/không có email hoặc SMS và cấu hình `SF_TC01B_PUBLIC_SITE`. |
| TCLOG_030 | Ba tài khoản nhóm thấp đã đổi mật khẩu lần đầu. Kỳ vọng API 200 với trường token phiên. |
| TCCAM_035–036 | `SF_CAM_ALL_AI_QA=true`, `SF_CAM_QA_ORIGIN` bằng `SF_URL`, hai mã camera chỉ dùng cho 035/036, nhãn dừng, schema event/media. Ca 036 cần ngày trên đồng hồ video để xác minh nguồn. Khi chỉ có giờ, ca dừng ở bước cần xác nhận ngày nguồn. |
| TCROLE_014 | Ma trận đã ký và báo cáo web/API của bốn nhóm. Trong tệp có `signed.matrix`, `report.matrix` trùng mã phiên bản ma trận, `signed.bothParties`, `report.<ROLE>.web/api` gồm 12 mục `1:pass|...|12:pass`. Dev cấp path/title nhật ký, event thông thường New, camera và khu vực cổng xe, dịch vụ Edge, mã lô đã chốt và nhãn lập hồ sơ. Cấp các khóa ma trận API chuẩn của TCUSER. Đọc API ở cuối bước 3 khi phiên System Admin còn hiệu lực, đối chiếu ở bước 10. Đăng xuất thu hồi token theo TCLOG_022. |
| TCSEC_004 | Tài liệu/ảnh đối chứng đã lọc cho chuỗi HTML trơ ở màu PPE, mã lô và họ tên. Ghi văn bản nguyên dạng, số phần tử in đậm parse, tiêu đề, tình trạng phiên và đối tượng đã dọn. Bước tác động của chuỗi gốc chưa tự kiểm. |
| TCSEC_006 | Cho từng loại `face`, `counting`, `ppe`, gắn cùng bí danh media ở ba lần quan sát. Ghi tình trạng có phiên, chưa có cookie/token/Authorization, HTTP status, có dữ liệu file và việc ảnh/video có render. Chỉ lưu đường dẫn tương đối ở chân hộp FaceID. |
| TCSEC_007 | Giao tệp báo cáo source, dependencies và web với tên công cụ, bản cài, ngày, số Critical còn mở. Giao tệp route spider đã xuất, HTML và mã cảnh báo High được dev rà. Bài kiểm đọc tệp có sẵn ở chế độ offline. |
| TCSEC_008–010 | `SF_TC01B_AUDIT_PATH`, `_AUDIT_TITLE`, `_AUDIT_API`, `_AUDIT_ID_FIELD` do dev chốt. Với 008, dùng cùng `operation.marker` 14 chữ số với dữ liệu G591, danh sách ID/thời điểm/cặp thao tác–đối tượng, thứ tự sáu cột UI và sáu trường API. Với 010, giao phản hồi từ chối đã lọc cho bốn nhóm, cùng ID và dấu vân tay SHA-256 của bản ghi trước/sau theo JSON UTF-8, object sắp khóa từ điển, giữ thứ tự phần tử mảng, bỏ khoảng trắng dư. Code chỉ đọc UI/GET và so báo cáo. |

Tên khóa chi tiết lấy theo phương thức từng TC để tránh chép dấu vân tay hoặc nội dung nhạy cảm vào bàn giao. Mục nhận định hiện trường phải được gắn biên bản quan sát tương ứng. Tệp cần bổ sung được báo Blocked bằng tên trường.

## Lệnh chạy

```powershell
$env:ENV_FILE='D:/Java/Project/SwineFarm/.env'
$runner='D:/Java/Project/SF_tools/scripts/gradle1.sh'
$worktree='D:/Java/Project/SF01B'
$bash='C:/Program Files/Git/bin/bash.exe'
& $bash $runner $worktree build -x test --console=plain
& $bash $runner $worktree :tests:test --tests '*HandoverEvidenceOfflineTest' --tests '*LoginResponseOfflineTest' --tests '*PermissionMatrixOfflineTest' --tests '*SharedCamerasOfflineTest' --tests '*PlaybackEvidenceTest' --tests '*InstallationFixturesTest' --tests '*CompatibilityConfigTest' --tests '*WallRecoveryOfflineTest' --console=plain
& $bash $runner $worktree :tests:test -I D:/Java/Project/SF_tools/scripts/dry.gradle '-PincludeTags=manual,TCLOG_030,TCCOMPAT' --tests '*CameraAiShutdownTest' --tests '*InstallationAcceptanceTest' --tests '*LoginMfaTest' --tests '*RoleAcceptanceTest' --tests '*AuditLogTest' --tests '*SecurityHandoverTest' --tests '*CompatibilityTest' --console=plain
& $bash $runner $worktree :tests:secretScan --console=plain
```

## Kết quả topic code chạy

| Phạm vi | Kết quả | Ghi chú |
| --- | --- | --- |
| Build và secretScan | Đạt | Dùng EnvConfig từ cấu hình gốc qua biến đường dẫn. |
| Offline trọng tâm | 44/44 | Tám lớp, 8 bài mới. |
| Dry-run | 23 mã | 17 mã nhóm B và 6 mã TCCOMPAT, không thực thi thân test. |
| 17 mã bàn giao | Chưa chạy hiện trường | Cần cấp các kịch bản vận hành, tài liệu thật, màn MFA, thiết bị và hợp đồng nhật ký. |

## Muốn reviewer soi kỹ

- Cột A–I, Scenario Type, giới hạn bằng chứng ngoài web. Rà mỗi ca theo bảng trên để phân biệt test UI/API trực tiếp với bước quan sát hiện trường.
- Camera tắt một phần rồi lỗi giữa chừng, xác minh khôi phục từng pipeline và toàn bộ tập trạng thái ban đầu. Kiểm mốc nửa giờ qua nửa đêm và ngày ghi trên media.
- MFA tách phiên pending, lỗi trống/sai/hết hạn, request xác nhận và thời gian Dashboard. Xem lại luồng API quyền của Operator và nhánh nhật ký từ chối.
- Các kiểm chứng chỉ đọc, gồm hiện trạng nhật ký, tệp báo cáo đã cấp và bằng chứng thao tác đã lọc. TCSEC_004 còn Blocked ở yêu cầu tác động chuỗi gốc.

## Đã xử lý review

| Mục trao đổi trước bàn giao | Thay đổi |
| --- | --- |
| Phân biệt chứng cứ cũ, UI thật và placeholder | So run/release từ cấu hình, bí danh/timestamp MFA, đọc tệp gốc của báo cáo hiện có, so dấu vân tay dòng nhật ký với API hiện đọc được. |
| Role nhận dạng đúng camera, audit và trường hợp denied | Chọn đúng khu vực ở Vehicle Gate Setup, kiểm dòng nhật ký trống độc lập với heading. |
| CAM036 và TCINS012 | Kiểm ngày trên overlay video, số mẫu video tiến, loại và mức độ event, đồng hồ loa/đèn từ một biến cố cùng ID. |
| Tag và phát hiện ca | TCSEC_008 là E2ECase. TCLOG_030 được phát hiện ở suite mặc định. |
| TCROLE_014 · thời điểm GET ma trận | Đọc ma trận lúc hoàn tất kiểm System Admin, trước khi đăng xuất. Giữ đối chiếu ở bước 10 để mỗi nhóm chỉ cần đăng nhập một lần. |
| Biên nhận UTF-8 trên Windows | Nhận BOM ở đầu tệp và kiểm hồi quy cho BOM đầu tệp lẫn BOM nằm trước một khóa ở giữa tệp. |
