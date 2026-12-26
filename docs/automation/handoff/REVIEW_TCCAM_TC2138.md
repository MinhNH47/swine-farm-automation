# Review TCCAM_TC2138
Commit: 403da02 (code 545e41d, nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

Đọc diff và Testcases trước, đọc bàn giao sau. TC lấy từ `tc/TCCAM.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA. Lỗi dưới đây tìm từ code và TC, riêng R4 đã dựng lại bằng bài offline tạm. Không có lỗi Cao. Có 5 lỗi Trung bình, 4 lỗi Thấp, chưa tính 2 điểm đang chờ phần dùng chung của TCNAV.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Dry-run `-PincludeTags=TCCAM` | 35 bài, 35 TC_ID, không trùng. So với 37 mã của `tc/TCCAM.md` thiếu đúng 035, 036 |
| Dry-run toàn dự án | 545 bài, 471 TC_ID, không trùng |
| 16 lớp offline, `--rerun` | 74/74 Pass, 0 Skip |
| `git diff --check` trên `6f9678d..403da02` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với `sua/tcnav-tc2138`, `sua/tcevt-tc2138`, `sua/tcdash-tc2138`, `fix/tcveh-tc25` | Biên dịch được. Dry-run 584 bài, 471 TC_ID, không trùng |

Số liệu khớp bàn giao. Tên hàm, tag, DisplayName và Scenario Type của 35 ca khớp TC. 25 ca ghi "giữ nguyên" không đổi dòng nào trong thân hàm.

Thử làm hỏng code trên bản clone tạm, chạy `CameraHelperTest`:

| Phần làm hỏng | Kết quả |
| --- | --- |
| `settings` bỏ nhà cung cấp | `comparesOnlyTheDeclaredSettingsOfACamera` Fail |
| `throwFailureFirst` lấy lỗi đầu tiên, kể cả Blocked | `reportsTheFailureBeforeTheMissingConfirmation` Fail |
| `CameraActivitySpec.times` bỏ qua dòng không đọc được giờ | `readsTimesOnlyWhenEveryRowHasOne` Fail |

## Đã biết, chờ sửa

Phiên TCNAV đang viết phần dùng chung cho hai điểm này, TCCAM lấy bản đó.

| Mã | TC_ID | Điểm chờ sửa |
| --- | --- | --- |
| K1 | 013, 016, 017 | Chưa chứng minh đường dẫn DELETE đúng loại bản ghi. Ở 013, gõ sai thì 404 vẫn được tính là từ chối. Ở 016, 017 gõ sai ra 404 thì Fail, nhưng đường dẫn của loại khác (ví dụ tài khoản) có thể trả 403 và ca vẫn Pass |
| K2 | 013 | `CameraDeleteTest.kt:79-90` gửi lệnh rồi mới đọc `SF_CAM_DELETE_STATUS`. Vòng gửi chỉ dừng khi có 2xx, nên gặp 500 vẫn gửi tiếp cho nhóm sau |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Luồng | `CameraFlowSupport.kt:178`, `252-261` | `SHARED_CAMERAS` còn thiếu khóa và chỉ so bằng cả giá trị, nên khóa dạng danh sách có thêm vào cũng không khớp. KDoc của `confirmedDeletePath` lại ghi "[id] không dùng cho ca khác". Danh sách khóa thiếu ở mục dưới | `SF_CAM_PERMISSION_ID` cần camera Online đang chạy Pig Counting, dễ bị điền trùng `SF_TCPIG_CAMERA`. 016, 017 vẫn gửi DELETE. Web lỗi nhận lệnh thì cả nhóm TCPIG mất camera, không tạo lại được. 013 gặp tương tự khi một camera trong `SF_TCVEH_GATE_CAMERAS` đang Offline | Bổ sung khóa thiếu. Tách giá trị theo dấu `\|` rồi so từng mã. Khóa theo tên thì so với tên camera đọc từ API. Đặt phép kiểm ở phần dùng chung để TCNAV_013 dùng cùng danh sách |
| R2 | Trung bình | Logic | `CameraFlowSupport.kt:154-167`, `CameraDeleteTest.kt:52-66` | Kết luận "không có nút xóa" ngay lần đọc đầu, chưa chờ trang tải xong. Quyền của tài khoản có thể tải sau bảng (PB-042, PB-091). `NavigationDeleteTest` của TCNAV có `waitForQuietNetwork` trước cả hai phép kiểm này | Web hiện dòng camera trước, nửa giây sau mới thêm icon thùng rác theo quyền. 013 đọc xong trước lúc đó và Pass bước 1. Hộp chi tiết, hộp sửa cũng vậy. 016, 017 ít bị vì đã thao tác nhiều bước trước đó | Gọi `waitForQuietNetwork` trước `controls.onPage()` ở mỗi trang và sau khi mở mỗi hộp |
| R3 | Trung bình | Luồng | `CameraTwoServicesTest.kt:112-117`, `126-128`, `219-224`; `CameraLifecycleTest.kt:464-476` | Bước trả lại đọc API một lần rồi quyết định có cần làm gì không. Lệnh bật, dừng đang xử lý vẫn trả trạng thái cũ (PB-062), nên bước trả lại bị bỏ qua | 037: Start PPE quá 30 giây, API còn "stopped". Teardown bỏ qua lệnh dừng, sau đó PPE chạy và không ai tắt. Chiều ngược lại: lệnh dừng camera A chậm, API còn "running", teardown bỏ qua lệnh bật và A nằm ở trạng thái dừng. 017 bước 5 giống vậy | Ghi lại lệnh cuối đã gửi. Khi trả lại, theo dõi API hết thời gian khởi động hoặc dừng rồi mới kết luận, như `issueStart`, `startRemaining` ở `AccessTestSupport`. Phiên đếm của 037 làm tương tự |
| R4 | Trung bình | Logic | `CameraRecovery.kt:52-73`, `InstallationCheckpoints.kt:26-49` | Trong lúc chờ người thao tác, test không đọc API. Camera đổi trạng thái trước giờ được ghi thì thời gian đo ra khoảng 0 giây và ca vẫn Pass. PB-064 yêu cầu điều kiện còn sai trước mốc đo | Bài offline tạm: API trả Online ngay từ lúc yêu cầu cắm lại, tệp xác nhận ghi giờ sau 8 giây. `verify` Pass, log "Bước 6: API trả Online sau 0 giây". Ngoài thực tế: giới hạn là 60 giây, camera mất 90 giây mới Online, kỹ thuật viên về tới máy sau đó rồi ghi giờ hiện tại | Trong lúc chờ xác nhận vẫn đọc API mỗi 5 giây và nhớ lần đầu đổi trạng thái. Đổi trước giờ được ghi thì Blocked "giờ ghi muộn hơn lúc camera đổi trạng thái" |
| R5 | Trung bình | Luồng | `CameraTwoServicesTest.kt:186-195`, `166-184` | Hộp vùng PPE chỉ chờ đủ 3 đỉnh, không chờ ảnh camera. Tọa độ đỉnh đo theo màn hình nên lệch nếu ảnh tải xong sau đó. `ActiveZoneTest.kt:26` và `RecognitionTest.kt:133` đều chờ ảnh | Đỉnh hiện trước, ảnh tới sau làm khung đổi kích thước. `before` là tọa độ sai, bước 2 Fail sai. Teardown so thấy lệch, kéo đỉnh về tọa độ sai rồi lưu, vùng PPE của camera thật bị đổi. Chưa thấy trên web, suy ra từ code | Chờ ảnh tải xong và tọa độ đứng yên trước khi đo. `photo.loaded()` trên nhánh này chỉ tìm hộp "Face placement zone" nên chưa dùng được cho "Work zone". Nhánh `tcppe` có `ActiveZonePage("Work zone")` xử lý được. Trả vùng thì so theo tỉ lệ khung hình, hoặc Fail kèm yêu cầu trả tay thay vì tự kéo |
| R6 | Thấp | Luồng | `CameraRecovery.kt:59` | Không có xác nhận rút dây thì ca dừng ở bước 2, không yêu cầu cắm lại. KDoc dòng 49 và PB-118 ghi là luôn yêu cầu. Hàm cũ `verifyCameraRecovery` có yêu cầu | Dây đã rút nhưng tệp ghi sai dạng giờ. Sau 10 phút ca Blocked, camera nằm Offline mà không ai được báo | Đưa phần chờ rút dây vào cùng nhóm `throwFailureFirst`, luôn gửi yêu cầu cắm lại sau khi đã yêu cầu rút |
| R7 | Thấp | Luồng | `CameraDeleteTest.kt:26`, `37-44` | Trang đầu không có camera Offline thì cả 013 Blocked ở bước 1. Icon thùng rác đang hiện ở các dòng khác không được báo Fail | Mọi camera đang Online, bảng có icon thùng rác: kết quả là Blocked | Kiểm mọi dòng của 4 nhóm trước. Chỉ phần cần dòng Offline (bước 2) mới Blocked |
| R8 | Thấp | Dọn dữ liệu | `CameraFlowSupport.kt:131-143` | Phần dọn chỉ theo dõi 5 giây rồi coi như camera test chưa được tạo | `submit()` của 027 hết giờ, API ghi camera sau đó 10 giây: không ai được yêu cầu gỡ (PB-082) | Nếu đã bấm nút thêm mà chưa thấy camera thì theo dõi lâu hơn, hết hạn vẫn ghi mã camera vào log để dev kiểm |
| R9 | Thấp | Logic | `CameraTwoServicesTest.kt:257-264`, `49-53` | 037 bước 3, 4 chỉ cần một khung hình mới là đạt, camera B đứng ngay sau đó thì không thấy. Điều kiện "hai vùng khác nhau" của Pre-condition không được kiểm | B xử lý nốt khung đang dở sau khi A dừng, rồi đứng: bước 3 Pass | Cần ít nhất hai lần thời điểm khung hình tăng, cách nhau vài giây. So hai vùng ở bước 1, giống nhau thì Blocked |

### Khóa camera còn thiếu (R1)

| Loại | Khóa |
| --- | --- |
| Một mã | `SF_TCPIG_CAMERA`, `SF_TCPIG_CAMERA2`, `SF_TCPIG_FILTER_CAMERA`, `SF_TCFPZ_CAMERA_B`, `SF_NAV_DISPOSABLE_CAMERA_ID` (hết khi gộp TCNAV) |
| Danh sách cách nhau bằng dấu `\|` | `SF_TCVEH_SETUP_CAMERAS`, `SF_TCVEH_GATE_CAMERAS`, `SF_TCVEH_MULTI_CAMERAS`, `SF_TCVEH_FLOW_CAMERAS` |
| Theo tên | `SF_TEST_CAMERA_NAME`, `SF_TCCOMPAT_CAMERA_NAME`, `SF_TCINS_TEST_LIVE_CAMERA_NAME`, `SF_TCINS_TC1_LIVE_CAMERA_NAME`, `SF_TCINS_TC2_LIVE_CAMERA_NAME`, `SF_TCINS_TC1_EVENT_CAMERA_NAME`, `SF_TCINS_TC2_EVENT_CAMERA_NAME` |
| Trong chính TCCAM | `SF_CAM_PERMISSION_ID` khi kiểm cho 013, `SF_CAM_DELETE_CAMERA_ID` khi kiểm cho 016, 017 |
| Thêm khi gộp | `SF_TCPPE_CAMERA_ID`, `SF_TCPPE_SECOND_CAMERA_ID` (`tcppe`), `SF_DASH_OUTAGE_ANALOG_CAMERA_ID`, `SF_DASH_OUTAGE_IP_CAMERA_ID` (`sua/tcdash-tc2138`) |

Bàn giao ghi khóa của TCPIG là tên camera. Code TCPIG so với mã camera của phiên (`PigSessionSupport.start`, `owned`), nên thêm thẳng vào danh sách mã được.

## Các điểm được yêu cầu soi

| Điểm | Nhận xét |
| --- | --- |
| 035, 036 | Không viết đúng theo mục 5 của HOI_DAP. Hai hàm cũ đã gỡ, không tính là thiếu |
| 016 | Đủ 11 bước và Expected như TC. Chỉ đổi nguồn camera: dùng `SF_CAM_PERMISSION_ID` thay cho tự thêm rồi xóa. Bước 4 chặt hơn trước vì xem mọi trang của bảng. Bước 8 đến 11 chạy tách nhau, một bước lỗi không che bước khác. Tên và service được trả lại ở cuối ca |
| Điều kiện gửi DELETE | Chỉ gửi khi `SF_CAM_QA_ORIGIN` trùng `SF_URL`, có `SF_CAM_DELETE_DISPOSABLE=true`, đường dẫn dạng `/api/.../{id}`. 013 còn cần đủ 4 token và camera đang Offline trong API. Client không đi theo chuyển hướng. Còn K1, K2, R1 |
| Danh sách camera không được thử xóa | Chưa đủ: thiếu khóa một mã, khóa danh sách và khóa theo tên. Xem R1 |
| Dọn dữ liệu của `withOwnedCamera` | Thiếu thư mục checkpoint: Blocked trước khi thêm camera, đúng yêu cầu. Fail giữa chừng: teardown đọc API theo mã, kiểm IP, yêu cầu gỡ rồi đọc lại. Không ai xác nhận: bước 9 Blocked, teardown Fail nên kết quả là Fail, không ra Đạt nhầm. Xác nhận mà camera còn: Fail. Còn R8 |
| CameraRecovery | 60 giây Offline đúng TC. `SF_CAMERA_RECONNECT_SECONDS` được đọc trước khi yêu cầu rút dây hoặc đổi IP, thiếu thì Blocked. Thời gian thực tế có trong log |
| Giờ ghi sai hoặc thiếu | Thiếu, sai dạng, ở tương lai hoặc trước lúc yêu cầu: không nhận, ca Blocked. Ghi muộn quá hạn: Blocked. Ghi muộn trong hạn: ca có thể Pass nhầm (R4). Giờ ghi muộn nhưng vẫn trước lúc API đổi thì test không phát hiện được, cần ghi rõ trong `.env.example` và tệp ready là phải ghi giờ lúc rút, cắm |
| 037 so với TC | Chạy đủ 10 phút, mỗi 10 giây đọc trạng thái hai dịch vụ và phiên đếm. Có kiểm số đếm heo lớn hơn 0 và nhật ký PPE có lượt mới. Bước 5 kiểm API của A và B. Dừng ngắn hơn 10 giây không thấy, chấp nhận được và bàn giao đã ghi. Còn R9 |
| 037 trả lại khi Fail giữa chừng | Vùng PPE, phiên đếm, pipeline PPE và camera A đều đăng ký trả lại trước khi thao tác, chạy ngược thứ tự, một bước lỗi không chặn bước sau. Còn R3, R5 |
| 018 | Pre-condition mới chỉ cần danh sách khu vực đang có của trại. `SF_CAM_ZONES` giữ danh sách này, bước 5 so cả với thanh lọc. Phần chuẩn bị khớp |
| 033 | Pre-condition mới cần `<T kết nối lại>`. Khóa được đọc trước khi đổi IP. Fail giữa chừng vẫn trả IP gốc. Thời gian tính từ lúc lưu ở bước 7. Phần chuẩn bị khớp |
| 002, 011, 015, 027 | Khớp Steps và Expected mới |
| Ca Không đổi | Chỉ 016 đổi, lý do hợp lệ. Hàm dùng chung bị sửa giữ nguyên hành vi mặc định |

## Khi gộp

Đã `git grep` các hàm và khóa bị xóa trên nhánh này và 5 nhánh chưa gộp. Hàm bị xóa gồm `visibleCameraRow`, `deleteVisibleInActions`, `dialogFits`, `singleColumnEditor`, `deleteDialogMessage`, `dialogButtons`, `actionPositions`, `cancelDelete`, `stepsFit`, `createOwnedCamera`, `removeOwnedCamera`, `configuredRunning`, tham số `exercise`, hai khóa `SF_CAM_EN_DELETE_*`.

| Nhánh | Kết quả |
| --- | --- |
| `403da02` | Không còn nơi gọi |
| `sua/tcnav-tc2138` (529f419) | Chỉ `tests/camera` gọi, các file này lấy bản TCCAM. Xung đột ở `PLAYBOOK.md`, `TRANG_THAI.md`, `RESULT_MAPPING.md`. `RecordDeleteClient`, `DeleteControlsPage` giống hệt nhau |
| `sua/tcevt-tc2138` (adcffb7) | Chỉ `tests/camera` gọi. Xung đột ở `PLAYBOOK.md` |
| `sua/tcdash-tc2138` (9afb370) | Chỉ `tests/camera` gọi. Xung đột ở `PLAYBOOK.md`, `TRANG_THAI.md`, `RESULT_MAPPING.md`. Cùng thêm `SF_CAMERA_RECONNECT_SECONDS`, bản gộp thử còn một dòng |
| `fix/tcveh-tc25` (fe696bc) | Chỉ `tests/camera` gọi. Không xung đột |
| `tcppe` (30a0dd7) | `PaletteUxUiTest.kt:85`, `92` của nhánh này gọi `actionPositions`, `cancelDelete`, nhưng bản gộp lấy file của integration nên không còn nơi gọi. Khi gỡ xung đột đừng lấy lại bản của `tcppe`. Các xung đột code đã có sẵn từ `6f9678d`, không do TCCAM. Chưa biên dịch thử |

- Không có chỗ nào hỏng biên dịch khi gộp 4 nhánh đầu.
- Gộp xong TCNAV thì `openDelete`, `DELETE_TITLE`, `tableScrollsWithinContainer` hết nơi gọi. `confirmDelete`, `openDeleteById`, `deleteStyle` hết nơi gọi sau khi phiên TCWALL sửa 015.
- TCWALL_015 dùng `withOwnedCamera` nên từ lúc gộp TCCAM cần `SF_CAMERA_CHECKPOINTS`. Trước khi được sửa, ca Fail ở bước 6 nếu web đã bỏ nút xóa, phần dọn vẫn yêu cầu dev gỡ camera.
- TCWALL_014 vẫn chạy bằng `AppTest.verifyCameraRecovery` với hạn cũ 30 và 60 giây. Chuyển sang `CameraRecovery` sau khi R4, R6 đã sửa.
- Mã PLAYBOOK mới (PB-115 đến PB-119) không trùng với TCNAV, TCEVT, TCDASH.

## Phân loại TC lỗi

Chưa chạy trên web nên chưa có TC lỗi để phân loại. Web có khả năng lệch TC, giữ Expected theo TC:

| TC_ID | Điểm có thể lệch |
| --- | --- |
| 002, 011, 013, 017 | Lượt chạy tháng 12/2026 còn icon thùng rác và hộp xóa camera |
| 013 | API có thể còn cho System Admin xóa. Khi đó ca Fail và camera thử mất thật |

## Chờ người phụ trách QA chốt

Ba câu của bàn giao là hợp lý, không có câu mới.

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCCAM_037 | Ai cho heo và người đi qua camera trong 10 phút? | Thêm vào Pre-condition: người thao tác cho đi qua, hoặc dev phát video mẫu |
| TCCAM_037 | Bước 2 có trả vùng PPE về như cũ không? | Có. Thêm vào bước 5: vẽ lại vùng PPE ban đầu |
| TCCAM_016, 017 | Dùng camera nào để thử lệnh xóa? | Ghi rõ là camera thử riêng, mất cũng không ảnh hưởng |

## Đề xuất thêm vào PLAYBOOK

- Bổ sung PB-118: giờ do người thao tác ghi chỉ dùng làm mốc đo khi API còn ở trạng thái cũ tới đúng giờ đó. Đọc API cả trong lúc chờ xác nhận.
- Bổ sung PB-116: chặn camera dùng chung thì tách khóa danh sách theo dấu `|`, so cả tên. Module thêm khóa camera mới thì thêm vào cùng danh sách.
- Bổ sung PB-117: đo tọa độ đỉnh sau khi ảnh trong hộp vẽ đã tải xong.

## Việc tiếp theo

1. Lấy phần dùng chung của TCNAV cho K1, K2, đưa luôn phép chặn camera dùng chung (R1) vào đó.
2. Sửa R2, R3, R4, R5.
3. R6 đến R9 sửa cùng lượt nếu tiện, không sửa thì ghi lý do vào bàn giao.
4. Báo hash mới để review vòng 2. Trước lần chạy web đầu của 013, 016, 017, 027, 037 cần hỏi người dùng.
