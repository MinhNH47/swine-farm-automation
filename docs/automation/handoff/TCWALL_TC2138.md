# TCWALL_TC2138 — Camera Wall theo Testcases 21:38 ngày 25/12/2026

Ngày: 27/12/2026 · Mốc TC: 21:38 ngày 25/12/2026 · Dòng sheet: 223–238 (TCWALL_NNN ở dòng NNN + 222)

Nhánh `sua/tcwall-tc2138` từ `integration/automation` `b8fda57`. Code `cd1920f`, `97516ac`, `ab1cfb5`, `03afccc`. Đã gộp `integration/automation` `3d1c87c` (thêm TCFACE) ở `c669825`, không xung đột. Chưa chạy trên web, chờ review lượt 1, chưa tích hợp.

## Testcase

16 ca, TCWALL_001–016. Đọc từ `tc/TCWALL.md` và `doi_tc/TCWALL.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 016, 017 cũ | Gỡ | `CameraWallTest` | Xong | Hai ca điện thoại, TC đã bỏ. Mã 016 nay là ca mất tín hiệu hình |
| 003 | Sửa | `CameraWallTest.TCWALL_003` | Xong | With Alerts so với Total, không còn so với Online |
| 010 | Sửa | `CameraWallAlertTest.TCWALL_010` | Xong | Người đeo khẩu trang, E1 là event PPE mức Medium, phiên đếm chuyển "Cancelled". Dọn event và phiên đếm cả khi dừng giữa chừng |
| 014 | Sửa, `manual` | `CameraWallRecoveryTest.TCWALL_014` | Xong | Offline trong 60 giây, kết nối lại theo `SF_CAMERA_RECONNECT_SECONDS`. Ô còn Alert sau khi camera Online, hết Alert khi bấm icon tick |
| 015 | Sửa, `manual` | `CameraWallLifecycleTest.TCWALL_015` | Xong | Bỏ thao tác xóa trên web. Bước 6 dev gỡ camera, bước 6 và 7 F5 rồi kiểm |
| 016 | Viết mới, `manual` | `CameraWallRecoveryTest.TCWALL_016` | Xong | Hình đen, RTSP vẫn giữ: Offline trong thời gian dev cung cấp, đúng 1 event Critical, có hình lại thì Online |
| 001, 002, 004–009, 011–013 | Không đổi | | Giữ nguyên | Thân test không sửa. 008, 009 dùng chung hàm phụ đã chuyển sang `WallAlertSupport` |

"Xong" nghĩa là đã có code và dry-run thu được. Chưa ca nào có kết quả trên web.

## File đã thêm hoặc sửa

- `tests/wall/CameraWallRecoveryTest.kt` (mới): 014, 016. Lớp con `Outage` giữ số hai box, danh sách event có sẵn và việc xử lý event của ca.
- `tests/wall/WallAlertSupport.kt` (mới): phần chung của các ca có cảnh báo, chuyển từ `CameraWallAlertTest`. Khác bản cũ một điểm: chờ bộ lọc "All time" hiện rồi mới chọn, bản cũ đọc một lần ngay sau khi mở trang.
- `tests/wall/CameraWallAlertTest.kt`, `CameraWallLifecycleTest.kt`, `CameraWallTest.kt`: sửa các ca ở bảng trên.
- `pages/camera/CameraWallPage.kt`, `CameraManagementPage.kt`, `api/spec/PigCountingSpec.kt`: bỏ hàm không còn nơi gọi.
- `.env.example`: thêm `SF_CAMERA_SIGNAL_LOSS_SECONDS`, ghi thêm ca dùng các khóa camera. Không có khóa camera mới nên `SharedCameras` không đổi.
- Hàm đã xóa: xem mục 6 của `TRANG_THAI.md`.

## Phần dùng chung đã sửa

| File | Nội dung | Nơi dùng |
| --- | --- | --- |
| `tests/support/CameraRecovery.kt` | R15: lần đọc lúc hết hạn trễ dưới 1 giây thì tính theo mốc hạn, trễ hơn thì dùng giờ thật và ra Blocked. Câu Blocked nêu thêm trường hợp camera đổi trạng thái ngay sau thao tác và nhắc chạy lại | TCCAM_015, TCWALL_014, 016 |
| `tests/support/CameraRecovery.kt` | `cameraReached`: đọc trạng thái camera từ API, ném lỗi khi mã khác 200, thiếu camera hoặc trạng thái lạ | TCCAM_015 (R14), TCWALL_014, 016 |
| `tests/support/CameraRecovery.kt` | Tham số `onChange` của `verify`: phần kiểm thêm sau khi đo giao diện. Tham số `outage` của `CameraRecovery`: rút dây (mặc định) hoặc hình đen. Chữ ký cũ gọi như trước | TCWALL_014, 016 |
| `api/client/CameraApiClient.kt` | R16: bỏ `remove`, không còn nơi gọi | |
| `tests/support/AppTest.kt` | Bỏ `verifyCameraRecovery`, 014 là nơi gọi cuối cùng | |
| `tests/camera/CameraFlowSupport.kt` | Thông báo khi chưa gỡ được camera test nêu mã camera | TCCAM_027, TCWALL_015 |

R14, R15, R16 nằm riêng ở `97516ac`. TCCPB dùng `cameraReconnectLimit`, `cameraCheckpoints`, `throwFailureFirst`, ba hàm này giữ chữ ký.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCWALL
gradlew.bat :tests:test -PincludeTags=manual --tests "*CameraWallRecoveryTest.TCWALL_014"
gradlew.bat :tests:test --tests "*CameraRecoveryOfflineTest" --tests "*SharedCamerasOfflineTest"
```

014, 015, 016 gắn `manual` nên lượt mặc định không chạy. Chạy từng ca, có người trực thư mục `SF_CAMERA_CHECKPOINTS`. 008–010 không gắn `manual`, chỉ chạy khi `SF_TCWALL_ISOLATED=true` và có người trực thư mục `SF_TCWALL_CHECKPOINTS`.

## Còn thiếu để chạy

Khóa của các ca không đổi giữ như [WALL_COMPLETE23](WALL_COMPLETE23.md).

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 010 | `SF_TCWALL_ISOLATED`, `SF_TCWALL_CHECKPOINTS`, `SF_CAM_QA_ORIGIN` | Phiên cô lập, thư mục trao đổi với người thao tác, đúng máy QA |
| 010 | `SF_TCWALL_FACE_CAMERA_ID`, `SF_TCWALL_VEHICLE_CAMERA_ID`, `SF_TCWALL_PIG_CAMERA_ID`, `SF_TCWALL_VEH_SERVICE` | Ba camera khác nhau. Camera đếm đang không có phiên |
| 010 | `SF_TCWALL_FACE_EVENT_TYPE`, `SF_TCWALL_VEH_EVENT_TYPE` | Loại event của lượt không xác định và của xe chưa đăng ký |
| 010 | `SF_TCWALL_PIG_ACTIVE_PATH`, `SF_TCWALL_PIG_EVIDENCE_PATH`, `SF_TCWALL_PIG_RESET_CONFIRM` | Đường dẫn đọc phiên đếm, kết quả đếm và chữ nút xác nhận Reset |
| 010 | `SF_MQTT_HOST`, `SF_FARM_ID`, `SF_TCWALL_MQTT_QA_HOST`, `SF_TCWALL_MQTT_QA_FARM` | Broker và farm QA để gửi E1 |
| 014 | `SF_TCWALL_ONLINE_CAMERA_ID`, `SF_TCWALL_OFFLINE_CAMERA_ID` | Pre-condition: một camera Online, một camera Offline, mọi camera đã gán Edge |
| 014, 016 | `SF_TCWALL_RECOVERY_CAMERA_ID` | Camera riêng để ngắt, đang Online có hình, không còn event Critical, High chưa xử lý, không trùng khóa camera nào khác |
| 014, 016 | `SF_CAMERA_RECONNECT_SECONDS` | Thời gian tối đa để camera tự kết nối lại |
| 016 | `SF_CAMERA_SIGNAL_LOSS_SECONDS` (mới) | Thời gian tối đa để hệ thống báo Offline khi mất tín hiệu hình |
| 014, 015, 016 | `SF_CAMERA_CHECKPOINTS`, `SF_CAM_QA_ORIGIN` | Thư mục nhận xác nhận, đúng máy QA |
| 015 | Các khóa camera test của hộp thêm camera, như TCCAM_027 | Camera chưa có trên web |

014 và 016 đọc đủ khóa trước khi ghi yêu cầu đầu tiên. 010 đọc đủ khóa trước khi mở phiên đếm.

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 008, 009 | Như bản cũ: sinh event PPE thật, gửi event qua MQTT, đổi Status | Xử lý đúng event của lượt |
| 010 | Mở một phiên đếm, sinh event của người đeo khẩu trang, xe, heo, gửi E1 | Reset phiên của lượt, xử lý E1, event của người và xe còn New. Đăng ký trước mỗi thao tác nên vẫn chạy khi ca Fail hoặc Blocked. Phiên "Cancelled" và lượt xe còn trong lịch sử |
| 014 | Rút và cắm dây mạng một camera, xử lý event Camera Offline | Luôn yêu cầu cắm lại dây. Event mới của camera còn New thì xử lý qua API |
| 015 | Thêm một camera test | Dev gỡ khỏi dữ liệu. Chưa gỡ thì ca không đạt và thông báo nêu mã camera |
| 016 | Chuyển luồng camera sang hình đen, xử lý event Camera Offline | Luôn yêu cầu trả lại hình. Event như 014 |

Cần hỏi trước lần chạy đầu của 008, 009, 010, 014, 015, 016.

## Web lệch TC

Chưa ghi nhận, vì chưa chạy web. Điểm có khả năng lệch, giữ Expected theo TC:

- 010: phiên bị Reset có thể không nằm trong Counting History. Khi đó bước 10 Fail.

## Kết quả đã chạy

| Kiểm | Kết quả |
| --- | --- |
| `build -x test` trên bản đã gộp `c669825` | Đạt |
| 49 lớp offline trên bản đã gộp | 354/354 Pass, 0 Skip. `CameraRecoveryOfflineTest` có 19 bài, thêm 8 |
| Dry-run TCWALL, kể cả `manual` | 16 mã, không thiếu, dư, trùng so với `tc/TCWALL.md`. Lượt mặc định nhận 13 mã |
| Dry-run toàn dự án | 818 bài, 464 mã ở lượt mặc định và 23 mã `manual`, tổng 487 mã, không trùng |
| Cài lại 4 lỗi trong `CameraRecovery`: luôn chạy `onChange`, hình đen dùng hạn 60 giây, lần đọc trễ luôn tính đúng hạn, mã khác 200 trả false | 6 bài offline Fail, code đã trả lại |
| So 11 ca Không đổi với `b8fda57` | Thân hàm giống hệt |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |
| Web | Chưa chạy |

## Muốn reviewer soi kỹ

- `CameraRecovery`: tham số mới có làm đổi hành vi của TCCAM_015 không. Các câu chữ và số bước của ca rút dây được giữ như cũ, trừ câu Blocked nêu ở trên.
- 014, 016: `onChange` chạy sau khi đo giao diện, trong lúc chưa có xác nhận của người thao tác thì phần này vẫn kiểm. Lỗi của nó đứng trước Blocked.
- 014, 016: event của ca là event Camera Offline của camera có mã chưa thấy trước sự cố. Không lọc theo giờ để tránh lệch đồng hồ. Camera chỉ dùng cho hai ca này nên event khác không lẫn vào.
- 014 bước 7: ô, box, danh sách đo trong 5 giây từ khi API trả Online. Nhãn Alert và viền đỏ kiểm ngay sau đó, thêm tối đa 5 giây.
- 016 bước 5: theo dõi thêm 5 giây sau event đầu tiên để thấy event thứ hai. Event thứ hai tới muộn hơn thì không thấy.
- 016 bước 7, 8: TC không nêu hạn cho giao diện nên dùng thời gian chờ chung 10 giây.
- 014, 016: TC ghi gửi request mỗi 5 giây, code đọc mỗi 2 giây như TCCAM_015 để đo hẹp hơn.
- 015 bước 3: Testcases đã bỏ hạn 5 giây của bản cũ, nay chỉ ghi "không cần F5". Code dùng thời gian chờ chung 10 giây.
- 010: event được tìm từ lúc gửi yêu cầu cho người thao tác theo đồng hồ máy chạy test. Đồng hồ máy chủ chậm hơn thì có thể bỏ sót event và ca Fail.
- 010: Status "Cancelled" đọc ở cột trạng thái của bảng Counting History, theo thứ tự cột của TCPIG.
- 003: With Alerts so với cờ cảnh báo của `GET /api/cameras`, không tự đếm từ `GET /api/events` vì TC không có bước đó.

## Câu hỏi

| TC_ID | Hỏi | Đề xuất |
| --- | --- | --- |
| TCWALL_015 | Bước 3 "Total Cameras" tăng trong bao lâu, bước 7 của TCWALL_016 giao diện đổi trong bao lâu? | Ghi "trong tối đa 5 giây" như các bước khác. Code đang chờ 10 giây |
| TCWALL_016 | `<T mất tín hiệu>` là bao nhiêu giây? | Dev cung cấp, điền `SF_CAMERA_SIGNAL_LOSS_SECONDS` |
| TCWALL_010 | Event của người đeo khẩu trang và xe có cần xử lý ở cuối ca không? TC chỉ nêu Reset phiên | Thêm vào bước 10: xử lý các event của lượt. Code đã xử lý |
