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

## Lượt 2

Commit: fbd106b (`b059227`, `9a41e0d`, `3af60e1`, `2f3def3`, `aceb54d`), review trên `092c25a` có code trùng · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

K1, K2, R1 tới R9 và R6 tới R9 của TCNAV đã hết. Còn một lỗi Trung bình là R10: phần dọn của TCCAM_010 có thể để service chạy nhầm trên web mà không báo. Lỗi này có từ trước nhánh này, lượt 1 chưa bắt được. Ba lỗi Thấp R11, R12, R13 không chặn việc gộp. Sửa R10 xong thì lượt 3 chỉ cần xem lại TCCAM_010.

Chưa chạy ca nào trên web, chưa gửi request tới QA. Các lần chạy thử thân ca đều ở bản clone tạm, web giả tại `127.0.0.1`, cấu hình giả.

### Kết quả chạy lượt 2

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 27 lớp offline, `--rerun` | 146/146 Pass, 0 Skip |
| Dry-run TCCAM | 35 bài, 35 TC_ID, không trùng, thiếu đúng 035, 036 |
| Dry-run toàn dự án | 613 bài, 467 TC_ID, không trùng. TCNAV 15, TCDASH 41, TCWALL 17, TCROLE 13 |
| `git diff --check` trên `403da02..HEAD` và `4356d5c..HEAD` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| So 25 ca "giữ nguyên" với `6f9678d` | Thân hàm giống hệt |
| Gộp thử với `integration/automation` `e03a20d` | Chỉ xung đột ở phần đầu `TRANG_THAI.md`. Biên dịch được, 190/190 bài offline Pass, dry-run 666 bài, 476 TC_ID, không trùng, secretScan đạt |

Bàn giao ghi 22 lớp, 116 bài offline và 583 bài dry-run. Số này lấy trước khi gộp TCDASH nên thấp hơn, không phải sai lệch.

### Lỗi lượt 1

| Mã | Cách kiểm | Kết quả | Đánh giá |
| --- | --- | --- | --- |
| K1 | Đọc code, 17 bài offline của `RefusedDeletes` có đường dẫn sai loại. Chạy 013 với mã camera không có trong API | Blocked, 0 lệnh DELETE | Hết |
| K2 | Chạy 013 với `SF_CAM_DELETE_STATUS` có mã 500 | Blocked, 0 lệnh DELETE | Hết |
| K2 | Chạy 013, lệnh thứ hai trả 204 hoặc 401 | Fail, dừng sau 2 lệnh | Hết |
| R1 | Đối chiếu từng khóa của `.env.example`, bài offline | Đủ khóa một mã, khóa danh sách, khóa theo tên | Hết |
| R2 | Icon thùng rác hiện muộn 1,4 giây sau khi có quyền | Fail ở bước 1 cho cả 4 nhóm | Hết |
| R2 | Một request `/api/` treo, không có trả lời | Bước 1 Blocked, không ra Đạt. Bước 3 vẫn gửi đủ 4 lệnh và bị từ chối | Hết |
| R3 | 017: bật service mất 32 giây | Bước 6 Fail. Phần dọn chờ service chạy xong rồi mới trả tên cũ | Hết |
| R3 | 016: API nhận lệnh sửa của Operator | Bước 8 Fail, tên cũ được trả lại | Hết |
| R4, R6 | 6 bài offline, bỏ thử từng phần | Bài tương ứng Fail | Hết. Còn khoảng hở nhỏ ở R11 |
| R5 | 037: ảnh trong hộp vẽ tới chậm | Đọc đúng vùng, kéo, lưu và trả lại đúng vùng cũ | Hết |
| R5 | Máy chủ lưu lệch vùng | Fail "vùng lạ", không ghi đè thêm | Hết |
| R7 | Đọc code cho trường hợp trang đầu không có camera Offline. Lần chạy có icon thùng rác ở trên cho thấy bước 1 kiểm riêng từng nhóm | Bước 1 vẫn kiểm đủ 4 nhóm, chỉ bước 2 Blocked | Hết |
| R8 | Camera xuất hiện 20 giây sau khi thêm lỗi | Tìm thấy, có yêu cầu gỡ | Hết |
| R9 | 037: khung hình của camera B đứng sau khi dừng camera A | Bước 3 Fail, camera A được bật lại | Hết |
| R9 | Hai vùng giống nhau | Đọc code và bài offline: Blocked ở bước 1 | Hết |

Chạy trọn 013, 016, 017 với web giả đúng TC: Pass, trạng thái ban đầu được trả lại.

R6 tới R9 của TCNAV:

| Mã | Kết quả |
| --- | --- |
| R6 | Hết. Hai loại chung đường dẫn thì Blocked. Dòng có trường `id` khác mã đang thử không được tính. Camera thiếu tên hoặc IP thì Blocked |
| R7 | Hết. `RecordIdentity.find` tìm theo trường `id` trên mọi trang trước |
| R8 | Hết. `prepare` tự so máy đích với `SF_CAM_QA_ORIGIN` và `SF_URL` |
| R9 | Hết. `TCNAV_TC2138.md:76` ghi đủ 11 tên trường |

TCNAV_013 vẫn đúng TC: 5 lệnh, mã 403, 404 hoặc 405, tải lại rồi tìm lại từng bản ghi, cuối cùng đọc lại camera từ API.

Bài offline bắt được cả 11 phần làm hỏng trên bản clone: máy đích, đường dẫn trùng, trường `id`, cờ bỏ được, dừng khi gặp mã lạ, tách khóa danh sách, chờ lệnh cuối, giờ ghi muộn, yêu cầu cắm lại, chờ ảnh, hai lần khung hình mới.

### Lỗi mới

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R10 | **Trung bình, cần sửa** | Dọn dữ liệu | `CameraLifecycleTest.kt:63-76` | TCCAM_010 đọc API một lần rồi quyết định có trả lại không, giống R3. Lệnh bật còn đang xử lý thì API vẫn trả "stopped", phần dọn bỏ qua và kết thúc như đã trả xong | Web giả cho lệnh bật mất 32 giây. Bước 2 Fail, phần dọn không gửi lệnh dừng và không báo gì. 5 giây sau service vốn đang dừng chuyển sang chạy và ở lại như vậy | Thay `AutoCloseable` bằng hai `onTeardown` gọi `restorePipeline`, một cho service dừng, một cho service chạy. Trước lệnh Restart ở dòng 94 gọi `sending(stateOf(runningTarget), RUNNING, 30_000)`. Đã thử hai `onTeardown` trên bản clone: phần dọn chờ lệnh bật xong rồi gửi lệnh dừng, service về "stopped". Expected của ca không đổi |
| R11 | Thấp, không chặn | Logic | `CameraRecovery.kt:98-126` | API được đọc mỗi 5 giây nên giờ camera đổi trạng thái có thể trễ tối đa 5 giây so với thực tế | Giờ thao tác ghi muộn hơn lúc đổi nhưng trước lần đọc kế tiếp: Pass, đúng ra là Blocked. Camera đổi trong 5 giây cuối của giới hạn: Fail sai. Cả hai đã dựng lại với chu kỳ đọc rút ngắn | Nhớ giờ của lần đọc cuối còn thấy trạng thái cũ. Giờ thao tác sau mốc đó mà API đã đổi thì Blocked. Đọc thêm một lần đúng lúc hết hạn |
| R12 | Thấp, không chặn | Luồng | `CameraRecovery.kt:120-124` | Một lần đọc API ném lỗi là ngừng theo dõi và cả bước Fail, trong khi có thể phải chờ tới 10 phút | Đứt kết nối một lần giữa lúc chờ. TCCAM_015 trả false khi mã khác 200 nên chỉ dính khi lỗi mạng | Bỏ qua lỗi lẻ, giữ lỗi cuối để báo khi hết hạn mà chưa đọc được |
| R13 | Thấp, không chặn | Dọn dữ liệu | `CameraTwoServicesTest.kt:183-191`, `212-216` | Khi trả vùng PPE, `saved()` dùng `readZone` có assert. Một lần ảnh không tải xong trong 10 giây thì phần dọn dừng, không kéo vùng về | Ảnh của lần mở hộp đầu tiên lúc dọn mất 12 giây: vùng đã sửa ở lại trên camera. Ca có báo Fail "Trả lại môi trường" và vùng cũ có trong log nên xếp Thấp | `saved()` trả null khi chưa đọc được để `putBack` đọc lại. Nên sửa cùng lượt với R10 |

### Đường gửi DELETE

| Nơi gửi | Đánh giá |
| --- | --- |
| TCCAM_013, 016, 017 và TCNAV_013 qua `RefusedDeletes` | An toàn. Máy đích, cờ bỏ được, dạng đường dẫn, mã từ chối, đúng loại bản ghi được kiểm trước lệnh đầu. Camera dùng chung bị chặn ở `SharedCameras.deleteTarget`. Gặp mã lạ thì dừng |
| TCUSER trên `e03a20d` | Dùng cùng `RefusedDeletes`. Bản gộp thử biên dịch được, bài offline của cả hai module Pass |
| TCROLE_002 bước 6, `RoleApiTest.kt:57-61` | Còn gửi thẳng `CameraApiClient.remove` tới `SF_TCROLE_CAMERA_ID`. Có kiểm máy đích và dừng ở mã lạ đầu tiên. Chưa có cờ bỏ được, chưa so với `SharedCameras`. Code của TCROLE, nhánh này không đổi nên không chặn TCCAM. Đề xuất TCROLE chuyển sang `RefusedDeletes` |
| TCWALL_015, `CameraWallLifecycleTest.kt:83-86` | Xóa qua giao diện, chỉ camera do chính ca tạo, mã riêng cho từng lượt chạy. Bàn giao đã ghi việc cần đổi |

`SharedCameras` có đủ mọi khóa camera trong `.env.example`, gồm `SF_DASH_OUTAGE_IP_CAMERA_ID` và `SF_DASH_OUTAGE_ANALOG_CAMERA_ID` của TCDASH. Gộp với `e03a20d` cũng không thiếu khóa nào. 8 khóa dư là của TCCPB và TCPPE, hai nhánh chưa gộp. `SF_EDGE_LOG_CAMERA_MARKER` là một phần URL luồng nên không so được.

### Báo cho TCCPB và TCWALL

- `SharedCameras`: dùng được như hiện tại, không có lỗi.
- `CameraRecovery`: dùng được, chữ ký không đổi khi sửa R11, R12. TCCPB đã chép bản `aceb54d`, R11 và R12 sửa sau thì chép lại.
- TCCPB_014 và TCWALL_014: hàm đọc API truyền vào `verify` phải trả false khi API lỗi, không assert bên trong, vì một lần ném lỗi là cả bước Fail (R12).
- Kết quả đo gần sát giới hạn, chênh trong 5 giây, thì xem lại log trước khi báo lỗi web (R11).

### Khi gộp

`TRANG_THAI.md` xung đột ở các dòng đầu, giữ cả hai phần. `RefusedDeletes.kt`, `CameraManagementPage.kt`, `.env.example`, `PLAYBOOK.md` tự gộp được. Hàm `isRefusal` của TCUSER vẫn còn sau khi gộp.

### Phân loại TC lỗi, câu hỏi

Chưa chạy trên web nên chưa có TC lỗi để phân loại, chưa có điểm lệch mới được xác nhận. Không có câu hỏi mới. Ba câu của lượt 1 về TCCAM_016, 017, 037 vẫn chờ người phụ trách QA chốt.

### Việc tiếp theo

1. Sửa R10. Nên sửa R13 cùng lượt vì cùng là phần dọn.
2. R11, R12 sửa lượt này hoặc sau khi gộp đều được, báo TCCPB và TCWALL khi có bản mới.
3. Báo hash mới. Lượt 3 chỉ kiểm phần sửa rồi kết luận.
4. Trước lần chạy web đầu của 013, 016, 017, 027, 037 vẫn cần hỏi người dùng.

## Lượt 3

Commit: b9153b4 (`455a640`, `c004b38`, `267789b`, `d33b9b1`, `86b3355`), review trên `bb222f2` có code trùng · Ngày: 27/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline

R10 tới R13 đã hết. Còn 3 lỗi Thấp R14, R15, R16, không chặn việc gộp. TCWALL gộp tiếp được. Chưa chạy ca nào trên web, chưa gửi request tới QA. Phần chạy thử thân ca ở bản clone tạm, web giả tại `127.0.0.1`, cấu hình giả.

### Kết quả chạy lượt 3

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 33 lớp offline, `--rerun` | 214/214 Pass, 0 Skip |
| Dry-run TCCAM | 35 bài, 35 TC_ID, không trùng, thiếu đúng 035, 036 |
| Dry-run toàn dự án | 690 bài, 476 TC_ID, không trùng |
| `git diff --check` trên `fbd106b..HEAD` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với `integration/automation` `ba17d1e` | Chỉ xung đột ở phần đầu `TRANG_THAI.md`, giữ cả hai phần. Code sau khi gộp trùng hoàn toàn với bản đã review nên các kết quả trên vẫn đúng |

Từ lượt 2 tới nay, trong các lớp ca của TCCAM chỉ thân ca 010 và phần dọn vùng PPE của 037 thay đổi.

### Lỗi lượt 2

| Mã | Cách kiểm | Kết quả | Đánh giá |
| --- | --- | --- | --- |
| R10 | Web giả đúng TC | Pass, chỉ gửi bật, dừng, khởi động lại. Phần dọn không gửi thêm lệnh | Hết |
| R10 | Lệnh bật mất 32 giây | Bước 2 Fail. Phần dọn chờ service chạy rồi gửi lệnh dừng, service về "stopped" | Hết |
| R10 | Như trên, API trả 500 trong 5 giây lúc dọn | Đọc lại cho tới khi được rồi gửi lệnh dừng | Hết |
| R10 | Khởi động lại mất 38 giây, API trả "stopped" trong lúc đó | Bước 6 Fail. Phần dọn chờ service chạy lại, không gửi thêm lệnh bật. Lệnh `sending` trước Restart có tác dụng | Hết |
| R11 | Giờ ghi muộn hơn lúc đổi, nằm giữa hai lần đọc | Blocked | Hết |
| R11 | Camera đổi sau 2,9 giây, hạn 3 giây | Pass. Tệp xác nhận tới sau hạn thì Blocked, không còn Fail sai | Hết |
| R12 | Đọc code, bài offline có một lần đọc lỗi và có API hỏng tới hết hạn | Lỗi lẻ được bỏ qua, API hỏng tới hết hạn thì báo đúng lỗi đó | Hết. TCCAM_015 chưa dùng hết phần này, xem R14 |
| R13 | Ảnh chậm ở lần mở hộp đầu tiên lúc dọn | Vùng PPE về như cũ, ca Pass | Hết |
| R13 | Ảnh chậm ở lần mở hộp để kéo | Phần dọn làm lại, vùng về như cũ, ca Pass | Hết |
| R13 | Ảnh không bao giờ tải xong | Ca Fail, nêu "chưa đọc được trạng thái", không ghi vùng nào lên camera. Vùng cũ có trong log | Đúng |

**Bước 7 của TCCAM_010.** Đúng TC: đọc API một lần sau bước 6, cần 200, service chạy là "running", service dừng là "stopped". Bản cũ trả lại trạng thái trước rồi mới so, nên bản mới chặt hơn. Expected không bị nới.

**`putBack` ở 016, 017.** Đã chạy lại trên web giả. 016 và 017 đúng TC: Pass. 016 khi API nhận lệnh sửa của Operator: bước 8 Fail, tên cũ được trả lại. 017 khi bật service mất 32 giây: phần dọn chờ service chạy rồi trả tên, không gửi lệnh thừa. Lỗi đọc vẫn được báo Fail khi hết giờ chờ nên không bị che.

**Luồng 037.** Đã chạy hết phần kéo, lưu, đọc lại, kéo về bằng đúng hàm của ca. Chưa chạy trọn ca vì bước 1, 2 cần phiên đếm 10 phút. Phần đó chỉ đọc code.

### Nhịp đọc 2 giây và trường hợp Blocked

Blocked khi camera đổi trạng thái trước lần đọc kế tiếp sau giờ thao tác. Khả năng gặp là khoảng `1 − d/2`, với `d` là số giây từ lúc thao tác tới lúc API đổi. `d` từ khoảng 2 giây trở lên thì không gặp.

- Suy từ TC: hạn Offline là 60 giây, thời gian kết nối lại do dev cung cấp, nên `d` thường là nhiều giây. Chưa có số đo trên web.
- Người thao tác ghi giờ muộn vài giây thì khoảng này ngắn lại, nên vẫn có lúc gặp.
- Blocked ở đây là an toàn, chỉ cần rút, cắm lại lần nữa. Không ra Pass hay Fail sai.

Cách sửa nhỏ, không bắt buộc: thêm vào thông báo "hoặc camera đổi trạng thái ngay sau thao tác, hãy chạy lại". Câu hiện tại chỉ nói giờ ghi muộn nên dễ hiểu nhầm là lỗi của người thao tác.

TC ghi gửi request mỗi 5 giây, code đọc mỗi 2 giây. Đọc dày hơn để đo chính xác hơn, không đổi Expected nên không tính là lỗi. Nên ghi vào bàn giao.

### Lỗi mới

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R14 | Thấp, không chặn | Logic | `CameraManagementTest.kt:983-987` | Hàm đọc API của TCCAM_015 trả false khi mã khác 200 hoặc danh sách thiếu camera. `CameraRecovery` hiểu false là đã đọc được và camera còn trạng thái cũ, nên phần bỏ qua lỗi đọc không áp dụng cho lỗi HTTP | Hai trường hợp đã dựng lại, đều cần API lỗi đúng lúc. API trả 500 đúng lần đọc lúc hết hạn, camera đã về trước đó: Fail sai. API trả 500 suốt lúc camera đổi trạng thái và giờ ghi muộn hơn lúc đổi: Pass sai. Đổi sang ném lỗi thì cả hai ra Blocked | Ném lỗi khi mã khác 200 hoặc không tìm thấy camera, ví dụ `assertEquals(200, result.status)` rồi `assertNotNull(camera)` |
| R15 | Thấp, không chặn | Logic | `CameraRecovery.kt:100`, `148-152` | Lần đọc lúc hết hạn luôn được tính đúng mốc hạn, kể cả khi bắt đầu trễ vì lần đọc trước đó bị chậm | Lần đọc ngay trước hạn mất 2,5 giây, camera về trễ hạn 1,3 giây: Pass sai. API trả lời nhanh thì không gặp | Chỉ tính theo mốc hạn khi lần đọc bắt đầu trễ dưới 1 giây. Trễ hơn thì dùng giờ thật, kết quả sẽ là Blocked |
| R16 | Thấp, không chặn | Code chết | `CameraApiClient.kt:18` | `remove` không còn nơi gọi sau khi gộp TCROLE | Tìm trong toàn dự án | Xóa. Còn hàm này thì ca mới có thể gửi DELETE mà không qua `RefusedDeletes` |

### Bài offline gặp Blocked (`d33b9b1`)

Cách bắt đúng, không che lỗi khác. `assertDoesNotThrow` đổi mọi lỗi thành Fail và giữ lỗi gốc trong thông báo. Bài mong Fail dùng `assertThrows(AssertionError)`, gặp Blocked thì bài Fail vì sai loại lỗi. Bài mong Blocked còn so cả bước và nội dung thông báo.

Làm hỏng 6 phần trên bản clone, bài tương ứng Fail cả 6: giờ thao tác nằm giữa hai lần đọc, đọc lúc hết hạn, bỏ qua lỗi đọc lẻ, `putBack` gặp lỗi đọc, làm lại phần dọn, ghi lệnh cuối. Khi bỏ lần đọc lúc hết hạn, code trả Blocked và bài báo Fail, không còn thành Skipped.

### Phần gộp TCROLE

- `RefusedDeletes`, `SharedCameras`, `RecordIdentity`, `RoleApiTest`, `RoleTestSupport`, `BlockerTest` trùng bản đã review của TCROLE `27cb3d9`.
- `.env.example` còn một bộ `SF_CAM_API_DELETE`, `SF_CAM_DELETE_STATUS` ở mục TCCAM, không có khóa nào khai hai lần. Chú thích đã nêu TCROLE_002 dùng chung.
- `SharedCameras` có `SF_TCROLE_DELETE_CAMERA_ID`.
- TCROLE_002 nay gửi lệnh xóa qua `RefusedDeletes` với camera riêng. Góp ý ở lượt 2 về ca này đã xong.

### Báo cho TCCPB và TCWALL

- `CameraRecovery`: dùng bản `c004b38` trở đi. TCCPB đang có đúng bản này.
- Hàm đọc API truyền vào `verify` phải ném lỗi khi API trả mã khác 200 hoặc thiếu camera, chỉ trả false khi đọc được và camera còn trạng thái cũ. Lời dặn ở lượt 2 (trả false khi API lỗi) chỉ đúng với bản cũ, nay bỏ.
- R15 sửa sau thì chép lại tệp, chữ ký không đổi.

### Phân loại TC lỗi, câu hỏi

Chưa chạy trên web nên chưa có TC lỗi để phân loại, chưa có điểm lệch mới được xác nhận. Không có câu hỏi mới. Ba câu của lượt 1 về TCCAM_016, 017, 037 vẫn chờ người phụ trách QA chốt.

### Việc tiếp theo

1. Gộp được vào `integration/automation`, giữ cả hai phần của `TRANG_THAI.md`.
2. Sửa R14 trước lần chạy TCCAM_015 trên web. R15, R16 sửa cùng lúc nếu tiện.
3. Trước lần chạy web đầu của 013, 016, 017, 027, 037 vẫn cần hỏi người dùng.
