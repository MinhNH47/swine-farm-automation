# TCCAM_TC2138 — Camera Management theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 · Mốc TC: 21:38 ngày 25/12/2026 · Dòng sheet: 255–291 (TCCAM_NNN ở dòng NNN + 254)

Nhánh `sua/tccam-tc2138` từ `integration/automation` `6f9678d`. Code `8cc8d2a`, `2550cb1`, `545e41d`. Gộp `integration/automation` `a61dbeb` (đã có TCNAV) ở `09756a9`. Sửa sau review lượt 1 (`a998cc7`) ở `b059227`, `9a41e0d`, `3af60e1`, `2f3def3`. Sửa sau review lượt 2 (`3d26696`) ở `c004b38`, `267789b`, `d33b9b1`. Đã gộp thêm `integration/automation` `e03a20d` (TCDASH, TCEVT, TCUSER) ở `455a640` và `sua/tcrole-tc2138` `27cb3d9` ở `86b3355`. Chưa chạy trên web, chờ review lượt 3, chưa tích hợp.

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
| 010 | Không đổi, sửa phần dọn | `CameraLifecycleTest.TCCAM_010` | Xong | Bước kiểm và Expected giữ nguyên. Phần dọn chuyển sang `onTeardown`, bước 7 đọc API rồi so, không sửa trạng thái trước khi so |
| 24 ca còn lại | Không đổi | | Giữ nguyên | 001, 003–009, 012, 014, 019–026, 028–032, 034 |

016 và 017 trước đây cùng dùng `createOwnedCamera` rồi xóa. Hai ca nay dùng `SF_CAM_PERMISSION_ID`, trả lại tên và trạng thái service ở cuối ca.

## File đã thêm hoặc sửa

- `tests/camera/CameraDeleteTest.kt`, `CameraTwoServicesTest.kt`: 013, 037.
- `tests/camera/FrameProgress.kt`: 037 cần khung hình mới hai lần, mỗi lần cách ít nhất 3 giây.
- `tests/camera/CameraHelperTest.kt` (11 bài), `CameraZoneOfflineTest.kt` (5 bài): bài offline của TCCAM.
- `tests/camera/CameraFlowSupport.kt`: `withOwnedCamera` nhờ dev gỡ camera qua thư mục `SF_CAMERA_CHECKPOINTS`, thêm `cameraRemoved`, `assertNoDelete`, `assertNoDeleteControls`, `forbiddenDelete`.
- `pages/face/ZoneGeometry.kt` (`DrawnZone`), `FacePlacementZonePage`, `ActiveZonePage` (thêm tham số tiêu đề hộp, mặc định như cũ), `PigCountingPage` (`drawnZone`, `dialogPhotoLoaded`): đọc vùng vẽ theo tỉ lệ của khung.
- `api/client/CameraApiClient.kt`: thêm `ppeLog`. `api/spec/CameraActivitySpec.kt`: đọc thời điểm trong nhật ký PPE và trong API khung hình. `CameraListSpec.ManagementCamera.settings`: thông tin khai báo để so trước và sau.
- `pages/common/DeleteControlsPage.kt` (của TCNAV): thêm `appearingOnPage`, theo dõi trang trong một khoảng thời gian. Hàm cũ không đổi.
- `.env.example`: khóa ở mục dưới. Bỏ `SF_CAM_EN_DELETE_TITLE`, `SF_CAM_EN_DELETE_IRREVERSIBLE`.
- Hàm chết đã xóa: xem mục 6 của `TRANG_THAI.md`.

`CameraApiClient.remove` giữ nguyên theo yêu cầu trước đó. Sau khi gộp TCROLE thì không còn nơi gọi, xem mục "Phần của module khác". TCCAM_013, 016, 017 gửi qua `RefusedDeletes` với đường dẫn dev cung cấp, vì đoán sai đường dẫn cũng ra 404 và ca sẽ đạt nhầm.

## Phần dùng chung sửa ở lượt này

| File | Nội dung | Nơi dùng |
| --- | --- | --- |
| `tests/support/SharedCameras.kt` (mới) | Danh sách khóa camera các ca đang khai: khóa một mã, khóa danh sách tách theo dấu `\|`, khóa theo tên. `keyOf` cho biết khóa nào đang dùng camera, `deleteTarget` dựng camera thử lệnh xóa. Module thêm khóa camera mới thì thêm vào đây, bài offline đọc `.env.example` sẽ báo khi quên | TCCAM_013, 016, 017, TCNAV_013, TCWALL_014 |
| `tests/support/RefusedDeletes.kt` | `prepare` Blocked khi máy đích khác `SF_CAM_QA_ORIGIN` hoặc `SF_URL`, khi hai loại có cùng đường dẫn | TCCAM, TCNAV_013 |
| `api/spec/RecordIdentity.kt` | Dòng có trường `id` khác `id` của bản ghi thử thì không được tính. `find` ưu tiên trường `id` trên mọi trang | `RefusedDeletes`, TCNAV_013 |
| `tests/support/StateRestore.kt` (mới), `CameraActionSupport.kt` | `sending` ghi lại lệnh cuối cùng của ca, `putBack` và `restorePipeline` chờ lệnh đó có kết quả rồi mới so, gửi lệnh trả lại và chờ API xác nhận. Một lần đọc lỗi thì đọc lại. `retryRestore` làm lại cả bước khi lỗi, chỉ cho bước tự đọc trạng thái trước khi ghi | TCCAM_010, 016, 017, 037. TCROLE kế thừa lớp này nhưng hành vi không đổi |
| `tests/support/CameraRecovery.kt` (mới ở lượt 1) | Rút, cắm mạng của TCCAM_015. Đọc API mỗi 2 giây từ lúc gửi yêu cầu, thêm một lần đúng lúc hết hạn. Lỗi đọc lẻ được bỏ qua. `cameraReconnectLimit`, `cameraCheckpoints`, `throwFailureFirst` giữ chữ ký | TCCAM_015, sau này TCCPB_014, TCWALL_014 |
| `tests/support/Settled.kt` (mới) | `settled`: chỉ trả giá trị khi đã sẵn sàng và đứng yên | TCCAM_037 |
| `tests/support/OfflineConfig.kt` (mới) | Đặt khóa cấu hình cho bài offline rồi trả lại | Bài offline |
| `tests/wall/CameraWallTest.kt` | TCWALL_014 lấy danh sách camera từ `SharedCameras`, bỏ danh sách riêng. Nay Blocked cả khi camera trùng `SF_CPB_RECOVERY_CAMERA_ID` | TCWALL_014 |

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCCAM
gradlew.bat :tests:test --tests "*CameraHelperTest" --tests "*CameraZoneOfflineTest" --tests "*CameraRecoveryOfflineTest" --tests "*SharedCamerasOfflineTest"
```

## Còn thiếu để chạy

Khóa của các ca không đổi giữ như [CAM_COMPLETE22](CAM_COMPLETE22.md). Phần mới:

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 002, 013 | `SF_CAM_NEXT_PAGE_VI`, `SF_CAM_NEXT_PAGE_EN` | Nhãn nút trang sau, chỉ cần khi bảng có hơn 50 camera |
| 015, 027 | `SF_CAMERA_CHECKPOINTS` | Thư mục nhận xác nhận của người rút dây mạng và của dev gỡ camera. Rút, cắm dây thì ghi giờ đúng lúc rút, cắm |
| 015, 033 | `SF_CAMERA_RECONNECT_SECONDS` | Thời gian tối đa để camera tự kết nối lại |
| 013, 016, 017 | `SF_CAM_API_DELETE`, `SF_CAM_DELETE_DISPOSABLE`, `SF_CAM_QA_ORIGIN` | Đường dẫn DELETE, xác nhận camera thử bỏ được, đúng máy QA |
| 013 | `SF_CAM_DELETE_CAMERA_ID`, `SF_CAM_DELETE_STATUS` | Camera Offline để thử lệnh xóa, có tên và IP trong API, không khai ở khóa camera nào khác. Mã từ chối của 4 nhóm |
| 013 | Tài khoản Farm Manager, Pigpro, Operator | Thiếu một nhóm thì không gửi lệnh xóa nào |
| 016, 017 | `SF_CAM_PERMISSION_ID` | Camera Online, Pig Counting đang chạy, có tên và IP trong API, không khai ở khóa camera nào khác |
| 037 | `SF_CAM_TWO_SERVICES_CONFIRMED`, `SF_CAM_TWO_SERVICES_ID`, `SF_CAM_PPE_A_ID`, `SF_CAM_PPE_B_ID`, `SF_CAM_EN_STOPPED` | Ba camera và xác nhận được điều khiển, có heo và người đi qua trong 10 phút. Camera hai dịch vụ có vùng đếm heo và vùng PPE khác nhau |
| 037 | `SF_CAM_PPE_LOG_TIME_FIELD` | Tên trường thời điểm trong nhật ký PPE |
| 037 | `SF_CAM_API_FRAME_TIME`, `SF_CAM_FRAME_TIME_PATH` | Cách xem thời điểm xử lý khung hình gần nhất |

Thiếu khóa của bước 3 thì TCCAM_013 vẫn kiểm bước 1, 2 cho cả 4 nhóm và Fail nếu thấy nút xóa. Trang đầu không có camera Offline thì chỉ bước 2 Blocked. Thiếu khóa khung hình thì TCCAM_037 vẫn chạy các phần khác rồi kết thúc Blocked.

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 013 | Gửi 4 lệnh DELETE vào một camera. Đúng TC thì API từ chối hết. Web lỗi thì camera mất thật | Không tạo lại được. Chỉ dùng camera thử, dừng gửi ngay khi một lệnh được nhận |
| 016, 017 | Gửi 1 lệnh DELETE vào camera thử. 016 thử sửa, dừng bằng Operator. 017 đổi tên, dừng rồi bật service | Trả tên và service. DELETE được nhận thì không trả lại được |
| 027 | Thêm 1 camera test | Dev gỡ khỏi dữ liệu. Chưa gỡ thì ca không đạt và camera còn trên web |
| 037 | Chạy phiên đếm 10 phút, sửa vùng PPE, dừng và bật pipeline PPE | Reset phiên, kéo vùng về chỗ cũ (lệch tối đa 3 px), bật lại pipeline. Vùng đang lưu khác cả vùng cũ lẫn vùng đã sửa thì không ghi, Fail và nhờ xem lại vùng cũ trong log |
| 010 | Như bản cũ: bật, dừng, khởi động lại service | Chờ lệnh cuối có kết quả rồi trả từng service về trạng thái đầu |
| 030, 031, 033 | Như bản cũ: sửa camera riêng | Code hoàn nguyên không đổi. Ba ca luôn ghi lại giá trị cũ, không đọc API để quyết định nên không có lỗi như R10. Một lần thao tác trên giao diện lỗi thì phần dọn dừng và ca Fail |

Cần hỏi người dùng trước lần chạy đầu của 013, 016, 017, 027, 037.

## Web lệch TC

Chưa chạy web nên chưa có lệch mới được xác nhận. Điểm có khả năng lệch, giữ Expected theo TC:

- 002, 011, 013, 017: lượt chạy tháng 12/2026 còn thấy icon thùng rác và hộp xóa. Web chưa bỏ thì các ca này Fail.
- 013: Expected cũ cho System Admin xóa được. API chưa chặn thì ca Fail và camera thử mất.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 33 lớp offline | 214/214 Pass, 0 Skip. Bản trước khi sửa lượt này là 146, gộp TCEVT, TCUSER, TCROLE rồi thêm 8 bài của TCCAM |
| Dry-run TCCAM | 35 ca, không trùng. So với 37 mã của `tc/TCCAM.md` chỉ thiếu 035, 036 |
| Dry-run toàn dự án | 690 bài, 476 mã, không trùng |
| Bỏ lần lượt 9 phần ở lượt 2 và 6 phần ở lượt 3: đọc lúc hết hạn, giờ thao tác nằm giữa hai lần đọc, tệp tới muộn, một lần đọc lỗi (`CameraRecovery`), một lần đọc lỗi (`putBack`), ghi lại lệnh cuối | Bài offline tương ứng Fail, đã trả lại |
| TCCAM_010 với web giả ở `127.0.0.1`, cấu hình giả, không nạp `.env` | Đúng TC: Pass. Lệnh bật mất 32 giây: bước 2 Fail, phần dọn chờ service chạy rồi dừng lại. Bản cũ để service chạy. Web giả không đưa vào repo |
| So 24 ca Không đổi với `6f9678d` | Thân hàm giống hệt |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

## Muốn reviewer soi kỹ

- 013: `RefusedDeletes` chứng minh đường dẫn bằng GET. Trường hợp không phát hiện được: API có hai đường dẫn cùng đọc được camera, dev đưa đường dẫn không phải của lệnh xóa.
- 013: lấy đủ 4 token rồi mới gửi. Bước 4 so `settings`, bỏ trạng thái và pipeline vì hai phần này tự đổi.
- 013, 016, 017: chỉ kết luận không có nút xóa khi mạng đã yên, mọi request `/api/` đã có trả lời và theo dõi thêm 2 giây. Còn request treo thì Blocked. Web thêm nút sau khoảng đó thì không thấy.
- 015: test chỉ biết camera đổi trạng thái giữa hai lần đọc API cách nhau 2 giây. Giờ thao tác hoặc lúc hết hạn rơi đúng vào khoảng đó thì Blocked, nên camera đổi trạng thái trong 2 giây sau khi rút dây cũng có thể ra Blocked. Giờ ghi muộn nhưng vẫn trước khoảng đó thì test không phát hiện được. Tệp ready và `.env.example` đã nhắc ghi giờ lúc rút, cắm.
- 016, 017: đường dẫn được chứng minh trước khi 017 đổi tên camera, vì tên là giá trị riêng dùng để chứng minh.
- 016: ca thuộc nhóm Không đổi nhưng đổi nguồn camera. So lại từng Expected với TC.
- 027: đổi hoàn nguyên từ DELETE sang nhờ dev. Hết thời gian chờ thì bước 9 Blocked và phần dọn Fail, vì camera còn trên web.
- 037: "chạy liên tục" kiểm mỗi 10 giây trong 10 phút qua API, dừng ngắn hơn khoảng đó có thể không thấy.
- 037: nhật ký PPE so với lượt mới nhất trước khi chạy, thời điểm khung hình so với lần đọc trước, nên không phụ thuộc đồng hồ máy chạy test. Bước 3, 4 chờ khung hình mới hai lần, tối đa 20 giây.
- 037: vùng vẽ đọc theo tỉ lệ của khung, sau khi ảnh tải xong và đứng yên 1 giây. Hai lần đọc vùng PPE khác nhau thì Blocked, không sửa vùng. Phiên đếm kết thúc bằng Reset nên thành "Cancelled".

## Phần của module khác

| Module | Việc |
| --- | --- |
| TCWALL_014 | Chuyển từ `AppTest.verifyCameraRecovery` sang `CameraRecovery`, rồi xóa hàm cũ. TCCAM không còn dùng. R4, R6 đã sửa nên chuyển được. Camera phải khác `SF_CPB_RECOVERY_CAMERA_ID` |
| TCWALL_015 | Bước 6 còn xóa qua giao diện bằng `openDeleteById`, `deleteStyle`, `confirmDelete`. Đổi sang `cameraRemoved` rồi xóa ba hàm này. Ca này nay cần `SF_CAMERA_CHECKPOINTS` vì dùng `withOwnedCamera` |
| TCDASH, TCEVT, TCUSER | Đã gộp ở `455a640`. `RefusedDeletes` giữ cả bản của nhánh này và `isRefusal` của TCUSER |
| TCROLE | Đã gộp ở `86b3355`. `SharedCameras` lấy bản TCROLE, thêm `SF_TCROLE_DELETE_CAMERA_ID`. `.env.example` giữ một bộ `SF_CAM_API_DELETE`, `SF_CAM_DELETE_STATUS` ở mục TCCAM. TCROLE_002 nay dùng `RefusedDeletes` nên `CameraApiClient.remove` không còn nơi gọi, đề xuất xóa |
| TCNAV | Đã gộp. `CameraManagementPage.openDelete`, `DELETE_TITLE`, `tableScrollsWithinContainer` không còn nơi gọi nên đã xóa |
| TCCPB | 6 khóa camera `SF_CPB_*` đã có trong `SharedCameras`. TCCPB đã chép `CameraRecovery` bản `aceb54d`, cần lấy lại bản này. Chữ ký không đổi, hàm đọc API truyền vào `verify` được phép ném lỗi, lần sau sẽ đọc lại |
| TCPPE | Nhánh `tcppe` có `PpeApiClient`, gộp xong thì thay `CameraApiClient.ppeLog` bằng hàm của nhánh đó. `ActiveZonePage`, `FacePlacementZonePage` cũng được nhánh đó thêm tham số tiêu đề: ở đây `FacePlacementZonePage(tab, heading)` để không hỏng nơi gọi cũ |

## Câu hỏi

| TC_ID | Hỏi | Đề xuất |
| --- | --- | --- |
| TCCAM_037 | Ai cho heo và người đi qua camera trong 10 phút? Pre-condition chưa nêu, thiếu thì số đếm và nhật ký PPE không có kết quả | Thêm vào Pre-condition: người thao tác cho heo và người đi qua camera khi chạy, hoặc dev phát video mẫu |
| TCCAM_037 | Bước 2 có cần trả vùng PPE về như cũ không? | Thêm vào bước 5: vẽ lại vùng PPE ban đầu. Code đã trả lại |
| TCCAM_016, 017 | TC dùng camera nào để thử lệnh xóa? Web lỗi thì camera mất thật | Ghi rõ là camera thử riêng, bỏ được |

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
| --- | --- | --- |
| K1 | Sửa | `9a41e0d`. Ba ca gửi qua `RefusedDeletes`, GET để chứng minh đường dẫn trước lệnh đầu. 013 là một bản ghi với 4 token, danh sách đọc với `limit=500`. 016, 017 mong đợi 403. 017 chứng minh đường dẫn trước khi đổi tên |
| K2 | Sửa | `9a41e0d`. Đọc `SF_CAM_DELETE_STATUS` trước khi gửi, dừng ở mã đầu tiên ngoài 403, 404, 405 |
| R1 | Sửa | `b059227`. `SharedCameras` có đủ khóa trong bảng của review, 6 khóa `SF_CPB_*`, khóa của `tcppe` và TCDASH. Khóa của TCPIG là mã camera nên nằm ở nhóm một mã |
| R2 | Sửa | `9a41e0d`. Chờ mạng yên, mọi request có trả lời, theo dõi thêm 2 giây. Chưa đủ điều kiện thì Blocked |
| R3 | Sửa | `9a41e0d` (016, 017), `2f3def3` (037). Chờ lệnh cuối có kết quả, trả lại rồi chờ API xác nhận. Không về được thì Fail |
| R4 | Sửa | `3af60e1`. Đọc API trong lúc chờ xác nhận. API đổi trước giờ được ghi thì Blocked |
| R5 | Sửa | `2f3def3`. Đọc vùng khi ảnh đã tải xong và đứng yên, đọc hai lần. Không chắc vùng cũ thì không lưu |
| R6 | Sửa | `3af60e1`. Đã yêu cầu rút thì luôn yêu cầu cắm lại, rồi mới báo lỗi hoặc Blocked của bước 2 |
| R7 | Sửa | `9a41e0d`. Kiểm icon ở các dòng trước, thiếu camera Offline chỉ chặn bước 2 |
| R8 | Sửa | `9a41e0d`. Theo dõi 60 giây khi chưa ai được yêu cầu gỡ, ghi mã camera vào log |
| R9 | Sửa | `2f3def3`. Hai lần khung hình mới cách nhau ít nhất 3 giây. Hai vùng giống nhau thì Blocked ở bước 1 |
| R10 | Sửa | `267789b`. TCCAM_010 dùng hai `onTeardown` gọi `restorePipeline`, ghi lệnh Restart bằng `sending`. Các ca khác của TCCAM không còn kiểu đọc API một lần rồi quyết định |
| R11 | Sửa | `c004b38`. Nhớ lần đọc cuối còn trạng thái cũ, giờ thao tác sau mốc đó thì Blocked. Đọc thêm một lần đúng lúc hết hạn. Đọc API mỗi 2 giây thay cho 5 giây |
| R12 | Sửa | `c004b38`. Lỗi đọc lẻ được bỏ qua. Hết hạn mà vẫn chưa đọc được thì báo lỗi cuối cùng |
| R13 | Sửa | `267789b`. Lần đọc vùng PPE bị lỗi được tính là chưa đọc được và đọc lại, áp dụng cho mọi `putBack`. Phần dọn vùng PPE làm lại tối đa 3 lần, mỗi lần đọc vùng đang lưu trước khi kéo |
