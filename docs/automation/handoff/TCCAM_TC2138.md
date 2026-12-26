# TCCAM_TC2138 — Camera Management theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 · Mốc TC: 21:38 ngày 25/12/2026 · Dòng sheet: 255–291 (TCCAM_NNN ở dòng NNN + 254)

Nhánh `sua/tccam-tc2138` từ `integration/automation` `6f9678d`. Code `8cc8d2a`, `2550cb1`, `545e41d`. Chưa chạy trên web, chờ review, chưa tích hợp.

## Testcase

37 mã, có code 35 ca: TCCAM_001–034 và 037. Đọc từ `tc/TCCAM.md` và `doi_tc/TCCAM.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 013 cũ | Gỡ | `CameraLifecycleTest` | Xong | Hộp xác nhận xóa camera, TC đã bỏ |
| 035, 036 cũ | Gỡ | `CameraManagementTest` | Xong | Hai ca điện thoại, TC đã bỏ |
| 002 | Sửa | `CameraManagementTest.TCCAM_002` | Xong | Bỏ hộp xóa. Bước 6 kiểm mọi dòng chỉ có xem và cấu hình, bước 7 đổi ngôn ngữ |
| 011 | Sửa | `CameraManagementTest.TCCAM_011` | Xong | Hai icon thay cho ba, bỏ bước mở hộp xóa |
| 015 | Sửa | `CameraManagementTest.TCCAM_015` | Xong | Offline trong 60 giây, thời gian kết nối lại do dev cung cấp, ghi thời gian thực tế vào log |
| 018 | Sửa | `CameraWizardTest.TCCAM_018` | Xong | Khu vực "đang có của trại". Phép kiểm giữ nguyên, đổi DisplayName và thông báo |
| 027 | Sửa | `CameraLifecycleTest.TCCAM_027` | Xong | Bước 7 bỏ hạn 10 giây. Bước 9 dev gỡ camera, F5 rồi kiểm |
| 033 | Sửa | `CameraLifecycleTest.TCCAM_033` | Xong | Offline trong 60 giây, kết nối lại theo khóa dev cung cấp |
| 017 | Đổi tiêu đề | `CameraLifecycleTest.TCCAM_017` | Xong | Sửa thêm phần dữ liệu, lý do ở dưới |
| 016 | Không đổi, buộc phải sửa | `CameraLifecycleTest.TCCAM_016` | Xong | Ca cũ tự thêm camera rồi xóa bằng DELETE. Web không có thao tác xóa nên đổi sang camera dev cung cấp. Expected giữ nguyên |
| 013 | Viết mới | `CameraDeleteTest.TCCAM_013` | Xong | 4 nhóm không thấy nút xóa, API từ chối 4 lệnh xóa |
| 037 | Viết mới | `CameraTwoServicesTest.TCCAM_037` | Xong | Một camera hai dịch vụ, dừng và bật pipeline của camera khác |
| 035, 036 | Không viết code | | Chờ dev | Mục 5 của `HOI_DAP_DA_CHOT.md`: camera ngừng sử dụng chưa có quy tắc |
| 25 ca còn lại | Không đổi | | Giữ nguyên | 001, 003–010, 012, 014, 019–026, 028–032, 034 |

016 và 017 trước đây cùng dùng `createOwnedCamera` rồi xóa. Hai ca nay dùng `SF_CAM_PERMISSION_ID`, trả lại tên và trạng thái service ở cuối ca.

## File đã thêm hoặc sửa

- `tests/camera/CameraDeleteTest.kt`, `CameraTwoServicesTest.kt`: 013, 037.
- `tests/camera/CameraHelperTest.kt`: 4 bài offline cho hàm mới.
- `tests/camera/CameraFlowSupport.kt`: `withOwnedCamera` nhờ dev gỡ camera qua thư mục `SF_CAMERA_CHECKPOINTS`, thêm `cameraRemoved`, `assertNoDelete`, `confirmedDeletePath`, `sendDelete`.
- `tests/support/CameraRecovery.kt` (dùng chung, file mới): các bước rút, cắm mạng của TCCAM_015 và TCWALL_014, `cameraReconnectLimit`, `cameraCheckpoints`.
- `api/client/CameraApiClient.kt`: thêm `ppeLog`. `api/spec/CameraActivitySpec.kt`: đọc thời điểm trong nhật ký PPE và trong API khung hình. `CameraListSpec.ManagementCamera.settings`: thông tin khai báo để so trước và sau.
- `api/client/RecordDeleteClient.kt`, `pages/common/DeleteControlsPage.kt`: chép nguyên từ `sua/tcnav-tc2138`, trùng từng byte nên gộp không xung đột. Bài offline của hai file ở nhánh đó.
- `.env.example`: khóa ở mục dưới. Bỏ `SF_CAM_EN_DELETE_TITLE`, `SF_CAM_EN_DELETE_IRREVERSIBLE`.
- Hàm chết đã xóa: xem mục 6 của `TRANG_THAI.md`.

`CameraApiClient.remove` giữ nguyên vì TCROLE_002 bước 6 dùng. TCCAM_013, 016, 017 gửi qua `RecordDeleteClient` với đường dẫn dev cung cấp, vì đoán sai đường dẫn cũng ra 404 và ca sẽ đạt nhầm.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCCAM
gradlew.bat :tests:test --tests "*CameraHelperTest"
```

## Còn thiếu để chạy

Khóa của các ca không đổi giữ như [CAM_COMPLETE22](CAM_COMPLETE22.md). Phần mới:

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 002, 013 | `SF_CAM_NEXT_PAGE_VI`, `SF_CAM_NEXT_PAGE_EN` | Nhãn nút trang sau, chỉ cần khi bảng có hơn 50 camera |
| 015, 027 | `SF_CAMERA_CHECKPOINTS` | Thư mục nhận xác nhận của người rút dây mạng và của dev gỡ camera |
| 015, 033 | `SF_CAMERA_RECONNECT_SECONDS` | Thời gian tối đa để camera tự kết nối lại |
| 013, 016, 017 | `SF_CAM_API_DELETE`, `SF_CAM_DELETE_DISPOSABLE`, `SF_CAM_QA_ORIGIN` | Đường dẫn DELETE, xác nhận camera thử bỏ được, đúng máy QA |
| 013 | `SF_CAM_DELETE_CAMERA_ID`, `SF_CAM_DELETE_STATUS` | Camera Offline để thử lệnh xóa, mã từ chối của 4 nhóm |
| 013 | Tài khoản Farm Manager, Pigpro, Operator | Thiếu một nhóm thì không gửi lệnh xóa nào |
| 016, 017 | `SF_CAM_PERMISSION_ID` | Camera Online, Pig Counting đang chạy, không dùng cho ca khác |
| 037 | `SF_CAM_TWO_SERVICES_CONFIRMED`, `SF_CAM_TWO_SERVICES_ID`, `SF_CAM_PPE_A_ID`, `SF_CAM_PPE_B_ID`, `SF_CAM_EN_STOPPED` | Ba camera và xác nhận được điều khiển, có heo và người đi qua trong 10 phút |
| 037 | `SF_CAM_PPE_LOG_TIME_FIELD` | Tên trường thời điểm trong nhật ký PPE |
| 037 | `SF_CAM_API_FRAME_TIME`, `SF_CAM_FRAME_TIME_PATH` | Cách xem thời điểm xử lý khung hình gần nhất |

Thiếu khóa của bước 3 thì TCCAM_013 vẫn kiểm bước 1, 2 cho cả 4 nhóm và Fail nếu thấy nút xóa. Thiếu khóa khung hình thì TCCAM_037 vẫn chạy các phần khác rồi kết thúc Blocked.

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 013 | Gửi 4 lệnh DELETE vào một camera. Đúng TC thì API từ chối hết. Web lỗi thì camera mất thật | Không tạo lại được. Chỉ dùng camera thử, dừng gửi ngay khi một lệnh được nhận |
| 016, 017 | Gửi 1 lệnh DELETE vào camera thử. 016 thử sửa, dừng bằng Operator. 017 đổi tên, dừng rồi bật service | Trả tên và service. DELETE được nhận thì không trả lại được |
| 027 | Thêm 1 camera test | Dev gỡ khỏi dữ liệu. Chưa gỡ thì ca không đạt và camera còn trên web |
| 037 | Chạy phiên đếm 10 phút, sửa vùng PPE, dừng và bật pipeline PPE | Reset phiên, kéo vùng về chỗ cũ (lệch tối đa 3 px), bật lại pipeline |
| 010, 030, 031, 033 | Như bản cũ: điều khiển service, sửa camera riêng | Code hoàn nguyên không đổi |

Cần hỏi người dùng trước lần chạy đầu của 013, 016, 017, 027, 037.

## Web lệch TC

Chưa chạy web nên chưa có lệch mới được xác nhận. Điểm có khả năng lệch, giữ Expected theo TC:

- 002, 011, 013, 017: lượt chạy tháng 12/2026 còn thấy icon thùng rác và hộp xóa. Web chưa bỏ thì các ca này Fail.
- 013: Expected cũ cho System Admin xóa được. API chưa chặn thì ca Fail và camera thử mất.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 16 lớp offline | 74/74 Pass (trước 70, thêm 4) |
| Dry-run TCCAM | 35 ca, không trùng. So với 37 mã của `tc/TCCAM.md` chỉ thiếu 035, 036 |
| Dry-run toàn dự án | 545 bài, 471 mã, không trùng (trước 542 bài, 472 mã; gỡ 3, thêm 2 ca và 4 bài offline) |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

## Muốn reviewer soi kỹ

- 013: mã 404 cũng xuất hiện khi sai đường dẫn. Code đọc camera trong API trước khi gửi, còn đường dẫn đúng hay sai thì dựa vào dev.
- 013: lấy đủ 4 token rồi mới gửi. Bước 4 so `settings`, bỏ trạng thái và pipeline vì hai phần này tự đổi.
- 013: `SHARED_CAMERAS` chặn camera đang khai báo cho ca khác. Các khóa chứa danh sách camera (TCVEH) hoặc tên camera (TCINS, TCPIG) chưa nằm trong đó.
- 016: ca thuộc nhóm Không đổi nhưng đổi nguồn camera. So lại từng Expected với TC.
- 027: đổi hoàn nguyên từ DELETE sang nhờ dev. Hết thời gian chờ thì bước 9 Blocked và phần dọn Fail, vì camera còn trên web.
- 037: "chạy liên tục" kiểm mỗi 10 giây trong 10 phút qua API, dừng ngắn hơn khoảng đó có thể không thấy.
- 037: nhật ký PPE so với lượt mới nhất trước khi chạy, thời điểm khung hình so với lần đọc trước, nên không phụ thuộc đồng hồ máy chạy test.
- 037: vùng PPE đọc theo vị trí đỉnh trên màn hình. Phiên đếm kết thúc bằng Reset nên thành "Cancelled".

## Phần của module khác

| Module | Việc |
| --- | --- |
| TCWALL_014 | Chuyển từ `AppTest.verifyCameraRecovery` sang `CameraRecovery`, rồi xóa hàm cũ. TCCAM không còn dùng |
| TCWALL_015 | Bước 6 còn xóa qua giao diện bằng `openDeleteById`, `deleteStyle`, `confirmDelete`. Đổi sang `cameraRemoved` rồi xóa ba hàm này. Ca này nay cần `SF_CAMERA_CHECKPOINTS` vì dùng `withOwnedCamera` |
| TCDASH | Dùng chung khóa `SF_CAMERA_RECONNECT_SECONDS`. Hai nhánh cùng thêm khóa này vào `.env.example`, khi gộp giữ một dòng |
| TCNAV | Gộp xong thì `CameraManagementPage.openDelete`, `DELETE_TITLE`, `tableScrollsWithinContainer` không còn nơi gọi, xóa lúc gộp |
| TCPPE | Nhánh `tcppe` có `PpeApiClient`. Gộp xong thì thay `CameraApiClient.ppeLog` bằng hàm của nhánh đó |

## Câu hỏi

| TC_ID | Hỏi | Đề xuất |
| --- | --- | --- |
| TCCAM_037 | Ai cho heo và người đi qua camera trong 10 phút? Pre-condition chưa nêu, thiếu thì số đếm và nhật ký PPE không có kết quả | Thêm vào Pre-condition: người thao tác cho heo và người đi qua camera khi chạy, hoặc dev phát video mẫu |
| TCCAM_037 | Bước 2 có cần trả vùng PPE về như cũ không? | Thêm vào bước 5: vẽ lại vùng PPE ban đầu. Code đã trả lại |
| TCCAM_016, 017 | TC dùng camera nào để thử lệnh xóa? Web lỗi thì camera mất thật | Ghi rõ là camera thử riêng, bỏ được |

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
| --- | --- | --- |
