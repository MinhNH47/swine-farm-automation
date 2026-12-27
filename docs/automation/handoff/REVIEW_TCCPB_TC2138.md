# Review TCCPB_TC2138
Lượt 3: a31583f · Ngày: 27/12/2026 · Kết luận: **Đạt**, xem mục [Lượt 3](#lượt-3)
Lượt 2: 7c93407 · Ngày: 27/12/2026 · Kết luận: **Cần sửa**, xem mục [Lượt 2](#lượt-2)
Lượt 1: b967144 (code 6d172f9, nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

Đọc diff và Testcases trước, đọc bàn giao sau. TC lấy từ `tc/TCCPB.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA. Không có lỗi Cao. Có 3 lỗi Trung bình và 8 lỗi Thấp. R1, R2 xếp cùng mức với lỗi R4 của `REVIEW_TCCAM_TC2138.md` vì cùng một nguyên nhân: giờ ghi muộn.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Dry-run `-PincludeTags=TCCPB,manual` trên gói `playback` | 16 bài, 16 TC_ID, không trùng, khớp `tc/TCCPB.md` |
| Dry-run `-PincludeTags=TCCPB` | 12 bài, vì 013–016 gắn `manual` |
| Dry-run toàn dự án | 555 bài, 471 TC_ID, không trùng |
| Mọi lớp offline, `--rerun` | 84/84 Pass, 0 Skip |
| `git diff --check` trên `6f9678d..b967144` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với 5 nhánh, xem mục "Khi gộp" | Biên dịch được. Dry-run toàn dự án 633 bài, 470 TC_ID, không trùng. Gói `playback` vẫn đủ 16 TC_ID |

Số liệu khớp bàn giao. Tên hàm, tag, mã trong DisplayName và Scenario Type của 16 ca khớp TC. Hai ca điện thoại đã gỡ hết. 001–005 và 007–011 không đổi thân hàm, riêng `today` nay lấy giờ lúc chạy (bàn giao đã nêu).

Làm hỏng code trên bản clone tạm rồi chạy `PlaybackEvidenceTest`, `PlaybackMarkupTest`. Cả 8 lần đều có bài Fail:

| Phần làm hỏng | Bài Fail |
| --- | --- |
| Bỏ kiểm khoảng mất ghi, bỏ kiểm phần sau khi Online, dung sai 5 phút | `reportsEachWrongPartOfTheTimeline` |
| Camera rớt lần hai mà vẫn giữ giờ Online cũ | `remembersTheLastTimeTheCameraCameBack` |
| Bỏ xử lý lệch giờ qua 0 giờ | `measuresTheOffsetAcrossMidnight` |
| Bỏ nhận nút tải theo icon | `findsEveryKindOfDownloadControl` |
| Bỏ nhận công tắc ghi hình | `findsEveryKindOfRecordingControl` |
| Giữ chữ "đang tải" trong thông báo | `readsTheNoticeWithoutClockSpeedAndLoadingText` |

## Lỗi

"Đã dựng lại" là chạy với máy chủ giả trên máy hoặc trang HTML tự viết, ở bản clone tạm.

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Logic | `PlaybackRecoveryTest.kt:56-64` | 014 bước 1 chỉ kiểm `t2 <= pluggedAt + reconnect`. Camera Online trước giờ cắm dây được ghi thì phép kiểm vẫn đạt, thời gian kết nối lại ra số âm | Đã dựng lại: giới hạn 5 giây, camera mất 25 giây mới Online. Ghi đúng giờ thì Fail ở bước 1. Ghi muộn 15 giây sau khi Online thì qua bước 1, chỉ dừng vì khoảng mất ghi của bản giả dưới 3 phút. Ngoài thực tế khoảng này khoảng 10 phút nên ca đi tiếp và có thể Pass | `t2` sớm hơn giờ cắm được ghi thì Blocked "giờ ghi muộn hơn lúc camera Online". `watch` đã đọc API trong lúc chờ nên có sẵn dữ liệu |
| R2 | Trung bình | Logic | `PlaybackRecoveryTest.kt:78-88`, `97-99` | 014 bước 5 đếm số lần web không trả lời nhưng không nhớ giờ, nên không phát hiện t3 ghi muộn. `reopened <= t3 + restart` đạt cả khi web mở lại trước t3. Bước 7 gọi `checkGap` với `before = null` nên cũng không thấy phần mất ghi bắt đầu trước t3 | Đã dựng lại: giới hạn 5 giây, web ngừng 30 giây. Ghi đúng giờ thì Fail ở bước 5, ghi muộn thì qua bước 5 và 6. Ví dụ thực tế: máy dừng 14:00, giới hạn 10 phút, web mở lại 14:12, ghi t3 là 14:05, camera Online 14:13. Ca Pass dù web mất 12 phút | Nhớ giờ của lần đầu web không trả lời trong chuỗi lần hỏng. t3 muộn hơn giờ đó thì Blocked "giờ ghi muộn hơn lúc web ngừng trả lời" |
| R3 | Trung bình | Logic | `CameraPlaybackPage.kt:121-124`, `391-392`; `PlaybackVideoTest.kt:76` | 006 "không có nút tải clip" chỉ nhận icon `lucide-download`, `arrow-down-to-line`, thuộc tính `download` và vài nhãn. Nút dạng khác thì đạt sai. Chưa có lượt chạy nào qua bước 1 nên chưa biết icon thật của web | Đã dựng lại, `downloadVisible()` trả false với: nút chỉ có icon `lucide-file-down`, `lucide-cloud-download`, `lucide-hard-drive-download` hoặc SVG không có class; nút tên "Save video", "Export clip", "Tải đoạn này"; mục menu "Download clip" | TC liệt kê đủ hàng nút, nên so đúng tập nút đang hiện trong khung phát: 5 nút điều khiển, 4 tốc độ, toàn màn hình. Có nút thừa thì Fail và nêu vị trí. Giữ `downloadVisible` cho phần còn lại của trang |
| R4 | Thấp | Dọn dữ liệu | `PlaybackRecordingTest.kt:101-103`, `115-118` | 012 coi mọi mã 400–499 là lệnh tắt đã bị từ chối. 408, 409 có thể đã nhận lệnh. Cấu hình ON và OFF giống nhau cũng không bị chặn, và nếu điền ngược thì lệnh tắt gửi lúc `maybeOff` còn false | Đã dựng lại: lệnh tắt trả 408, test dừng sau 2 request và không gửi lệnh bật lại | Chỉ bỏ qua bật lại khi mã là 403, 404 hoặc 405. Hai request giống nhau thì Blocked. Nhắc trong `.env.example` là điền ngược sẽ tắt ghi hình |
| R5 | Thấp | Dọn dữ liệu | `PlaybackRecordingTest.kt:109-112` | Lệnh bật lại chỉ gửi ở teardown, sau khi `checkRecordedHours` chạy xong | Lệnh tắt được nhận, camera ngừng ghi thêm vài phút cho tới cuối ca | Gửi bật lại ngay trong `finally` của phần gửi request, giữ teardown làm dự phòng |
| R6 | Thấp | Luồng | `PlaybackRecordingTest.kt:97-104` | 012 không gắn `manual` và không có cờ đồng ý riêng. Đã khai đủ khóa thì lượt chạy mặc định nào cũng gửi 8 request bật, tắt | Chạy cả nhóm TCCPB để kiểm việc khác, request vẫn được gửi | Thêm cờ riêng như `SF_CAM_DELETE_DISPOSABLE` của TCCAM. Thiếu cờ thì bước 3 Blocked |
| R7 | Thấp | Logic | `PlaybackRetentionTest.kt:31`, `111` | 013 nhận mọi số ở `SF_CPB_FILE_GONE_STATUS`. Khả năng giải mã của tệp còn hạn chỉ được kiểm sau khi dữ liệu cũ đã bị dọn | Khai 200: tệp quá hạn vẫn đọc được mà bước 2 đạt. Tệp mẫu không phải video: chỉ biết sau khi đã mất dữ liệu | Chỉ nhận 404, 410. Gọi `opensVideoFile` một lần trước khi yêu cầu rút hạn lưu |
| R8 | Thấp | Luồng | `PlaybackRecoveryTest.kt:52-54`, `61`, `122-124` | 014: lời gọi chờ xác nhận rút dây ném lỗi (trình duyệt hỏng) thì không gửi yêu cầu cắm lại. Xác nhận rút dây được ghi sau khi đã cắm lại thì `lostAt` null và ca Fail sai. `signInAgain` xem form đúng một lần, có thể hụt lúc trang đang chuyển về `/login` | Người thao tác làm xong cả hai việc rồi mới ghi tệp: bước 1 Fail dù web đúng | Bọc phần chờ để luôn gửi yêu cầu cắm lại. Không thấy lúc mất kết nối và xác nhận tới quá muộn thì Blocked. Chờ tới khi thấy form hoặc trang Playback rồi mới xét |
| R9 | Thấp | Luồng | `PlaybackOperatorSupport.kt:22-23` | Tệp `.confirmed` sai dạng giờ bị bỏ qua, không ghi log. `ClockReading` của 016 thì có báo | Ghi "14:05": test chờ hết 15 phút rồi Blocked "chưa có xác nhận" | Ghi log một lần khi tệp có nội dung nhưng không dùng được, nêu tên tệp và dạng cần có |
| R10 | Thấp | Luồng | `PlaybackRetentionTest.kt:63-66` | 015: Fail hoặc Blocked trước `runThenRestore` thì không yêu cầu trả tệp hỏng, dù dev đã làm hỏng tệp trước khi chạy | Thiếu `SF_CAMERA_CHECKPOINTS` hoặc đăng nhập lỗi | Khi không gửi được yêu cầu, ghi rõ trong thông báo Blocked là tệp hỏng cần được trả lại |
| R11 | Thấp | Tài liệu | `PLAYBOOK.md:260` | PB-121 dẫn tới PB-116, mục này chỉ có trên `sua/tccam-tc2138` | Đọc PLAYBOOK trên nhánh này | Tự hết khi gộp TCCAM. Kiểm lại lúc gộp |

## Hai lỗi của `CameraRecovery.kt` và TCCPB_014

TCCPB_014 chỉ dùng `cameraReconnectLimit`, `cameraCheckpoints`, `throwFailureFirst`, không dùng `CameraRecovery.verify`.

| Lỗi bên TCCAM | Ảnh hưởng tới TCCPB_014 |
| --- | --- |
| Ghi giờ muộn vẫn Pass | Có lỗi tương tự trong code riêng (R1, R2). Chép bản `CameraRecovery.kt` đã sửa không làm hết lỗi, phải sửa ở `PlaybackRecoveryTest` |
| Thiếu xác nhận rút dây thì không yêu cầu cắm lại | Không bị. Dòng 53–54 gửi yêu cầu cắm lại cả khi hết giờ chờ. Còn trường hợp ném lỗi ở R8 |

Khi TCCAM sửa, cần giữ chữ ký của ba hàm trên.

## Các điểm được yêu cầu soi

| Điểm | Nhận xét |
| --- | --- |
| 012, điều kiện gửi | Cần `SF_CAM_QA_ORIGIN` trùng `SF_URL`, đủ mã từ chối, đủ hai request có `{cameraId}`, không phải GET, đủ 4 token. Thiếu thứ nào thì Blocked trước request đầu tiên. Chưa có cờ đồng ý riêng (R6) |
| 012, dừng và trả lại | Chạy với máy chủ giả. Từ chối hết: 8 request, bật trước tắt sau. Lệnh bật được nhận, hoặc mã từ chối sai: dừng ngay. Lệnh tắt trả 200, 500 hoặc đứt kết nối: dừng và gửi bật lại bằng System Admin. Còn R4, R5 |
| 012, giới hạn đã biết | Ba nhóm quyền ngoài System Admin chỉ được xem trang khi chưa chọn camera. Mã 404 không chứng minh được đường dẫn đúng. Bàn giao đã ghi cả hai |
| 013, xác nhận riêng | Lệnh DELETE chỉ gửi sau khi có tệp `.confirmed` của "retention-shortened". Tệp yêu cầu nói rõ sẽ mất video cũ và sẽ gửi DELETE. Không có xác nhận thì Blocked. Ca gắn `manual` |
| 013, trả hạn lưu | `runThenRestore` luôn yêu cầu trả 30 ngày, kể cả khi Fail hoặc Blocked giữa chừng. Không ai xác nhận thì Blocked, không ra Pass |
| 014, giờ thiếu hoặc sai | Thiếu, sai dạng, ở tương lai hoặc trước lúc yêu cầu: Blocked. t1 hoặc t3 ghi sớm: Fail vì khoảng đó còn bản ghi. t1 ghi muộn hơn 1 phút: Fail nhờ kiểm phần trước. Giờ cắm dây hoặc t3 ghi muộn: R1, R2 |
| 014, không có video thật | Fail. `startsWithinTenSeconds` và `dragTo` cần vị trí video tăng thật và giờ trên khung hình sau t2, t4 |
| 014, dung sai 1 phút | Áp cho hai đầu khoảng mất ghi, đúng mức nhãn ô thể hiện được. Khoảng dưới 3 phút thì Blocked. Giữ nguyên tới khi Q112 được chốt |
| 015 | Phân biệt được. Tệp hỏng và đoạn hết hạn phải có hai thông báo khác nhau sau khi bỏ chữ số, và khớp chữ dev cung cấp. Thiếu chữ thì Blocked. Trang còn quay tải sau 10 giây, hoặc tải lại trong 3 giây tiếp theo thì Fail |
| 016 | So giờ khi video đang dừng, lệch quá 5 giây thì Fail, "không thấy" đồng hồ thì Fail. Bắt buộc hai camera khác nhau, hai mốc của mỗi camera ở hai ngày khác nhau |
| 006, trang chưa tải xong | Không đạt sai. Phép kiểm chạy sau khi video đã phát và cùng lúc với phép kiểm đủ hàng nút |
| 006, nút chỉ có icon | Nhận được icon của Lucide tên `download`. Các dạng khác: R3 |
| Sáu file chép | Giống hệt nguồn theo mã blob. `CameraRecovery.kt` lấy từ `403da02`, năm file còn lại từ `3ee0efc` |

## Khi gộp

Đã `git grep` các hàm bị xóa trên nhánh này và 6 nhánh chưa gộp: `tapToday`, `selectWorkspaceDay`, `todayStyle`, `todaySelected`, `horizontallyFits`, `inspectDownloadedClip`, `Clip`, tham số `touch` và `mobile`, lớp `PlaybackMobileTest`. Chỉ các file của Playback gọi, và các nhánh khác không sửa những file đó. `CompatibilityTest` dùng `CameraPlaybackPage` nhưng các hàm nó gọi vẫn còn.

| Nhánh | Xung đột với b967144 |
| --- | --- |
| `integration/automation` (e742f41, đã có TCNAV 3ee0efc) | `PLAYBOOK.md`, `TRANG_THAI.md`, `RESULT_MAPPING.md` |
| `sua/tcevt-tc2138` (669cbae) | Tài liệu. Cần gộp trước khi chạy 013, vì bản sửa HTTP/2 của `EventEvidenceClient` nằm ở đây |
| `sua/tcdash-tc2138` (af24b13) | Tài liệu. Riêng `CameraListSpec.kt` xung đột giữa TCEVT và TCDASH, không do TCCPB, giữ cả hai hàm |
| `sua/tccam-tc2138` (403da02) | Tài liệu và `RecordDeleteClient.kt`. Lấy bản của TCNAV, TCCAM còn giữ bản cũ |
| `fix/tcveh-tc25` (fe696bc) | Không có |
| `tcppe` (30a0dd7) | Các xung đột code (`.env.example`, `FacePlacementZonePage.kt`, `Markup.kt`, `VehicleTestSupport.kt`) đã có khi so với `integration/automation`, không do TCCPB. Chưa biên dịch thử |

- Không có chỗ nào hỏng biên dịch khi gộp 5 nhánh đầu.
- Sau khi gộp, sáu khóa camera mới của TCCPB (`SF_CPB_SECOND_CAMERA_ID`, `SF_CPB_RETENTION_CAMERA_ID`, `SF_CPB_RECOVERY_CAMERA_ID`, `SF_CPB_FAULT_CAMERA_ID`, `SF_CPB_IP_CAMERA_ID`, `SF_CPB_ANALOG_CAMERA_ID`) phải có trong danh sách camera không được sửa, xóa của `CameraFlowSupport`, `CameraWallTest`, `NavigationDeleteTest`. Chưa thêm thì đừng chạy các ca gửi DELETE camera.
- Mã PLAYBOOK mới (PB-120 đến PB-124) không trùng với các nhánh khác.

## Phân loại TC lỗi

Chưa chạy trên web nên chưa có TC lỗi để phân loại. Web có thể lệch TC, giữ Expected theo TC:

| TC_ID | Điểm có thể lệch |
| --- | --- |
| 006 | Bản test trước 25/12 kiểm nút tải clip có hiện. Web còn nút này thì bước 2 Fail |
| 012 | API có thể còn nhận lệnh bật, tắt ghi hình |

## Chờ người phụ trách QA chốt

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCCPB_012 (mới) | Bước 4: ô 30 phút chỉ ghi được một phần có tính là "có bản ghi" không? Test đang xem màu ô nên ô ghi thiếu vài phút vẫn được tính | Không tính. Camera chạy bình thường 72 giờ thì mỗi ô phải đủ 30 phút, kiểm thêm khoảng ghi của từng ô qua API |
| TCCPB_014 (Q112, đã có) | Camera ghi lại trước lúc API báo Online hơn 1 phút thì xử lý thế nào? | Giữ đề xuất của Q112. Nếu chọn, cần đo từ giờ cắm dây hoặc lúc web chạy lại, nên sửa R1, R2 trước |

## Đề xuất thêm vào PLAYBOOK

- Giờ do người thao tác ghi thì đối chiếu với lần đầu test thấy trạng thái đổi. Giờ ghi muộn hơn thì Blocked, không dùng để tính thời gian phục hồi.
- Kiểm "không có nút X" thì so đúng tập nút đang hiện của vùng đó. Tìm theo icon hoặc nhãn chỉ bắt được các dạng đã biết.

## Việc tiếp theo cho phiên code

1. Sửa R1, R2 trong `PlaybackRecoveryTest`, kèm bài offline cho giờ ghi muộn.
2. Sửa R3, thêm các dạng nút ở cột "Cách tái hiện" vào `PlaybackMarkupTest`.
3. Sửa R4 đến R10, hoặc ghi lý do không sửa vào mục "Đã xử lý review" của bàn giao.
4. Chép lại `CameraRecovery.kt` khi TCCAM sửa xong, rồi báo hash mới để review lần 2.

## Lượt 2

Commit: 7c93407 (sửa ở f3958da, d17ef05, 4cc9e3b, f70c6cc, gộp e6b89f6) · Ngày: 27/12/2026 · Kết luận: **Cần sửa**

R1–R10 đã sửa. Còn chặn gộp vì hai lỗi Trung bình có từ trước lượt sửa này, lượt 1 không thấy: R12 làm mọi ca bấm vào ô 30 phút Fail sai, R13 làm phần đăng nhập lại của 014 có thể hỏng. Mỗi lỗi sửa một dòng, đã thử trên bản clone tạm. Các lỗi R14–R18 mức Thấp, không chặn gộp.

Chưa chạy ca nào trên web, chưa gửi request tới QA. Ở bản clone tạm, với web giả trên máy và tệp cấu hình giả, đã chạy cả thân ca 013, 015, phần gửi request của 012 và phần đo thời gian của 014. Chưa chạy phần sau của 014 vì khoảng mất ghi của web giả dưới 3 phút. Web giả tự viết nên không chứng minh được giao diện thật giống vậy.

### Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `git diff --check b967144 7c93407` | Đạt |
| `build -x test` | Đạt |
| Dry-run `-PincludeTags=TCCPB,manual` trên gói `playback` | 16 bài, 16 TC_ID, không trùng |
| Dry-run toàn dự án | 693 bài, 476 TC_ID, không trùng |
| Mọi lớp offline, `--rerun` | 217/217 Pass, 0 Skip |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với `sua/tccam-tc2138` (fbd106b) | Biên dịch được. Dry-run 705 bài, 475 TC_ID, không trùng |

Số liệu khớp bàn giao.

### R1–R11

| Mã | Trạng thái | Cách kiểm |
| --- | --- | --- |
| R1 | Đã hết | Dựng lại: camera mất 25 giây mới Online, giới hạn 5 giây. Ghi muộn 15 giây thì Blocked "giờ cắm dây được ghi muộn hơn". Ghi đúng giờ thì Fail |
| R2 | Đã hết | Dựng lại: web ngừng 30 giây, ghi muộn 15 giây thì Blocked. Web ngừng 40 giây, giới hạn 15 giây, ghi đúng giờ thì Fail |
| R3 | Đã hết | Dựng lại 8 dạng nút cũ. Bảy dạng được nhận là nút tải, SVG không có class thì Blocked kèm vị trí. Còn R14 |
| R4 | Đã hết | Dựng lại: lệnh tắt trả 408, test gửi bật lại ngay, camera còn ghi. ON trùng OFF thì Blocked (đọc code và bài offline) |
| R5 | Đã hết | Lệnh tắt được nhận ở nhóm thứ ba: bật lại ngay sau đó, trước khi kiểm phần còn lại |
| R6 | Đã hết | Thiếu cờ đồng ý thì Blocked, web giả nhận 0 request |
| R7 | Đã hết | Khai 200 thì Blocked trước mọi việc khác. Thứ tự ghi được ở web giả: đọc hai tệp, mở tệp còn hạn thành video, rồi mới tạo yêu cầu dọn dữ liệu |
| R8 | Hết trong code của 014, còn vướng R13 | Hủy phiên trong lúc chờ: test đăng nhập lại và đo tiếp. Chỉ đúng khi response 401 có header `WWW-Authenticate` |
| R9 | Đã hết | Đọc code và bài offline |
| R10 | Đã hết | Đăng nhập lỗi, hoặc khai thiếu ô: cả hai lần đều có yêu cầu "recording-restored" |
| R11 | Chờ gộp TCCAM | PB-116, PB-118, PB-132 được dẫn tới nhưng chỉ có trên `sua/tccam-tc2138` |

### Lỗi mới

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R12 | Trung bình | Locator | `CameraPlaybackPage.kt:341-342` | `slotButton` dựng tên ô bằng `Regex.escape`, ra `\Q…\E`. Playwright chuyển regex sang JavaScript nên không khớp ô nào, trái PB-006. Mọi ca đọc, rê hoặc bấm ô đều hết giờ và Fail sai: 005, 006, 007, 008, 011, 013, 014, 015, 016, thêm TCCOMPAT_002 bước 3. Riêng 013, 014 chỉ Fail sau khi đã dọn dữ liệu, rút dây hoặc khởi động lại máy. Có từ b69673a ngày 07/12. Các lượt chạy web cũ Blocked ở dữ liệu trước khi tới ô nên chưa lộ | Trang có ô "06:30–07:00 · Recorded": regex hiện tại tìm thấy 0 nút, regex thường tìm thấy 1. Thân ca 013, 015 trên web giả hết giờ 10 giây rồi lỗi. Các ca còn lại suy từ việc dùng chung hàm này | Dùng `TextMatch.escape(range)`. Đã thử: đọc được ô, 013 và 015 Pass trên web giả. Thêm bài offline gọi `slot`, `clickSlot`, `hoverSlot` trên trang tự viết |
| R13 | Trung bình | Luồng, file dùng chung | `core/.../NetworkRecorder.kt:63` | `headerValues("www-authenticate")` trả null khi response 401 không có header này, và ném `NullPointerException` vào lệnh Playwright kế tiếp. Ở 014, máy khởi động lại làm mất phiên thì ca lỗi thay vì đăng nhập lại. Mọi module có 401 đều có thể gặp. Có từ 869cda4 ngày 16/12, không do TCCPB. Chưa biết API của web có gửi header này không | Web giả trả 401 không có header: `playback.open()` ném lỗi. Có header thì đạt | Thêm `.orEmpty()` trước `.any`. Đã thử, cả hai trường hợp đều đạt. Đầu mối quyết định sửa ở nhánh này hay nhánh chung |
| R14 | Thấp, không chặn | Logic | `DownloadControls.kt` | 006 có thể Blocked mãi với hai dạng nút hợp lệ: nút tốc độ có `aria-label` hoặc `title` (tên ghép thành "1.5× 1.5×" nên không khớp mẫu tốc độ), và lớp phủ trong suốt `cursor:pointer` nằm trên video | Trang tự viết, cả hai dạng đều ra "icon không rõ" | So mẫu tốc độ với chữ của nút trước khi ghép nhãn. Bỏ qua phần tử không chữ, không icon phủ gần hết khung video |
| R15 | Thấp, không chặn | Dọn dữ liệu | `RecordingRequests.kt`, `.env.example` | Còn ba đường để camera ngừng ghi mà không ai được báo, xem điểm 3 | Đã dựng lại hai đường đầu | Request nào được nhận thì thông báo thêm "cần dev kiểm camera còn ghi hình". Ghi log trước lệnh tắt và sau lệnh bật lại. Sửa câu trong `.env.example` về việc điền ngược |
| R16 | Thấp, không chặn | Logic | `PlaybackRetentionTest.kt:108-118` | 013 Blocked khi tệp video nằm ở thư mục không có danh sách JSON, xem điểm 4. Tệp ở thư mục đó tải quá 10 giây thì ca báo lỗi thay vì Blocked. Cả hai xảy ra trước khi đụng dữ liệu | Khai tệp ở `/api/files/video/`, tệp trả sau 14 giây: `IllegalStateException` | Xem điểm 4 |
| R17 | Thấp, không chặn | Luồng | `EdgeRestart.kt:43`, `CableOutage.kt:50-53` | Đồng hồ của người thao tác nhanh hơn máy chạy test vài giây là Blocked, phải khởi động lại máy lần nữa | Đồng hồ nhanh 8 giây, web mở lại trong hạn: Blocked | Lệch trong khoảng 30 giây thì đo từ mốc sớm hơn. Cách này chỉ làm phép đo chặt hơn. Lệch nhiều hơn vẫn Blocked |
| R18 | Thấp, không chặn | Dữ liệu | `PlaybackRetentionTest.kt:33` | Tệp còn hạn quay từ hôm trước có thể quá 24 giờ khi hạn lưu rút còn 1 ngày, làm bước 3 Fail sai sau khi đã dọn dữ liệu | Đọc code, chưa dựng lại | Ghi trong `.env.example` là tệp phải quay trong hôm nay, hoặc kiểm giờ của tệp trước khi dọn |

### Trả lời 7 điểm

1. **R1–R10.** Xem bảng trên. Bốn phần chưa có bài offline (R6, R7, R8, R10) đã chạy với web giả và đúng, trừ điều kiện R13.
2. **Nút hợp lệ ở 006.** Không Blocked với nút phát đổi thành tạm dừng, thanh kéo, khung video bấm được, lớp bọc tooltip. Blocked mãi với hai dạng ở R14. Nút âm lượng và thanh điều khiển của trình duyệt có mục tải cũng Blocked. Hai thứ này không có trong TC nên giữ như vậy.
3. **Camera ngừng ghi mà không ai biết.** Còn ba đường:
   - Điền ngược ON và OFF, API lại nhận lệnh. Test dừng sau một request, thông báo ghi "từ chối bật ghi hình" trong khi camera đã tắt và không được bật lại.
   - Lệnh bật lại trả 2xx nhưng không có tác dụng. Test coi như đã xong.
   - Tiến trình bị dừng giữa lệnh tắt và lệnh bật lại. Chưa có dòng log nào trước lệnh tắt.

   API nhận lệnh tắt mà từ chối bật lại thì có báo: phần dọn cuối ca Fail với câu "cần dev bật ghi hình cho camera". Cả ba đường cần API sai cùng lúc với điều kiện khác, và ca chỉ chạy khi có cờ đồng ý, nên xếp mức Thấp.
4. **Chứng minh đường dẫn bằng GET video.** Đủ an toàn nếu có thêm các điều kiện sau. Chỉ "GET trả 200 và giải mã được" thì chưa đủ, vì máy chủ có thể trả cùng một video cho mọi đường dẫn.
   - GET đúng URL mà lệnh DELETE sẽ dùng, cùng cách mã hóa, cùng máy chủ, không theo chuyển hướng.
   - Đối chứng: một tên tệp không tồn tại ở cùng thư mục phải không trả 200.
   - Giữ các điều kiện đang có: cờ đồng ý xóa, kiểm máy chủ, mã từ chối khai trước, xác nhận của người thao tác.
   - Sau DELETE, đọc lại tệp phải còn 200 và cùng dung lượng.

   Nên đặt trong `RefusedDeletes`, thành một cách chứng minh riêng cho tệp. Hàm tự gửi GET, tự kiểm mã, `Content-Type` là video và đối chứng, không nhận kết quả đúng/sai từ nơi gọi, để các module dùng JSON không bị nới điều kiện. Phần giải mã giữ ở TCCPB. Nếu đặt riêng ở TCCPB thì phải gọi thẳng `RecordDeleteClient` và chép lại các điều kiện.

   Cách này không cần cho lần gộp này. Tệp nằm dưới `/api/cameras/{id}/recordings/` thì cách hiện tại đã chạy được trên web giả. Nên hỏi dev đường dẫn thật trước khi viết thêm.
5. **014 có Blocked quá tay không.** API cập nhật chậm không gây Blocked vì giờ. Đã dựng lại: ghi đúng giờ, API trả lời sau 3 giây và báo Online sau 6 giây, ca qua cả hai phép kiểm giờ. Đồng hồ hai máy lệch vài giây thì có Blocked (R17).
6. **11 file chép.** Bản f3958da giống hệt aceb54d. So với fbd106b chỉ khác `RefusedDeletes.kt`, đúng một hàm `isRefusal` của TCUSER.
7. **Lệnh kiểm.** Xem bảng kết quả chạy.

### Khi gộp

| Nhánh | Xung đột với 7c93407 |
| --- | --- |
| `integration/automation` (e03a20d) | Không có |
| `sua/tccam-tc2138` (fbd106b) | `TRANG_THAI.md`. Sau khi gộp, kiểm PB-116, PB-118, PB-132 (R11) |
| `sua/tcrole-tc2138` (becb5d5) | `SharedCameras.kt`. Lấy bản của TCROLE, hơn đúng một khóa `SF_TCROLE_DELETE_CAMERA_ID` |
| `fix/tcveh-tc25` (fe696bc) | Không có |

Các khóa camera mới của TCCPB đã có trong `SharedCameras`, nên ghi chú về danh sách camera ở lượt 1 không còn.

### Web lệch TC và câu hỏi

Chưa chạy web nên chưa có điểm lệch mới. Hai điểm có thể lệch ở lượt 1 (006, 012) giữ nguyên. Hai câu hỏi của lượt 1 vẫn chờ: TCCPB_012 bước 4 và TCCPB_014 (Q112).

| TC_ID | Câu hỏi mới, gửi dev | Đề xuất |
| --- | --- | --- |
| TCCPB_013 | Đường dẫn đọc tệp video và đường dẫn xóa tệp là gì, có danh sách JSON cho thư mục đó không? | Có danh sách thì giữ cách hiện tại. Không có thì thêm cách chứng minh ở điểm 4 |

### Việc tiếp theo cho phiên code

1. Sửa R12, thêm bài offline cho `slot`, `clickSlot`, `hoverSlot`.
2. Sửa R13 hoặc nhận bản sửa từ nhánh chung, thêm bài offline cho 401 không có header.
3. R14–R18 sửa cùng lượt nếu tiện, hoặc ghi vào bàn giao là việc để sau.
4. Báo hash mới. Lượt 3 chỉ cần kiểm R12, R13 và phần thay đổi kèm theo.

## Lượt 3

Commit: a31583f (sửa ở b2dfcac, e7856ae, 30aa025, 2628d98, 4443b97, e31b814, 48d9868, gộp f2ad315, chép 3a60805) · Ngày: 27/12/2026 · Kết luận: **Đạt**

R12–R18 đã hết. Không có lỗi Cao hoặc Trung bình. Còn 4 lỗi Thấp mới, R19–R22, không chặn gộp. R19 nên sửa trước lượt chạy 014 đầu tiên trên web.

Chỉ kiểm phần vừa sửa. Chưa chạy ca nào trên web, chưa gửi request tới QA. Đã chạy với web giả trên máy, tệp cấu hình giả, ở bản clone tạm: cả thân ca 013, 015, phần gửi request của 012, phần đo thời gian của 014. Phần sau của 014 (đọc nhãn ô, phát lại) chỉ kiểm bằng đọc code và mô phỏng.

### Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `git diff --check 7c93407 a31583f` | Đạt |
| `build -x test` | Đạt |
| Dry-run `-PincludeTags=TCCPB,manual` trên gói `playback` | 16 bài, 16 TC_ID, không trùng |
| Dry-run toàn dự án | 732 bài, 476 TC_ID, không trùng |
| Mọi lớp offline, `--rerun` | 256/256 Pass, 0 Skip |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với TCCAM b9153b4 | Biên dịch được. Dry-run 747 bài, 475 TC_ID, không trùng |
| Gộp thử thêm `integration/automation` 2cb5197 | Biên dịch được. Dry-run 756 bài, 475 TC_ID, không trùng |
| 11 file chép so với b9153b4 | Giống hệt theo mã blob |

Số liệu khớp bàn giao.

### R12–R18

| Mã | Trạng thái | Cách kiểm |
| --- | --- | --- |
| R12 | Đã hết | Chạy lại thân ca 013, 015 trên web giả: cả hai Pass, trước đây hết giờ ở ô đầu tiên. Không còn `Regex.escape` nào trong locator của `pages` |
| R13 | Đã hết | Web giả trả 401 không có header, phiên bị hủy trong lúc chờ của 014: test đăng nhập lại và đo tiếp. Xem điểm 1 về các module khác |
| R14 | Đã hết | Nút tốc độ có `aria-label` hoặc `title`, lớp phủ trong suốt: không còn Blocked. Còn R21 |
| R15 | Đã hết | Điền ngược hai request, lệnh tắt trả 200, 408, lệnh bật lại không có tác dụng: thông báo Fail đều có "cần dev kiểm camera ... còn ghi hình" |
| R16 | Đã hết phần sửa được | Tệp trả lời sau 14 giây: Blocked ở bước 1 hoặc bước 4, nêu lý do. Cách chứng minh cho tệp video chờ Q120 |
| R17 | Đã hết | Đồng hồ nhanh 8 giây, web mở lại trong hạn: đo được, không còn Blocked. Còn R19, R20 |
| R18 | Đã hết | Tệp không có trong danh sách hôm nay: Blocked ở bước 3 sau 1 giây, chưa gửi yêu cầu nào |

R11 hết khi gộp TCCAM: bản gộp thử có đủ PB-116, PB-118, PB-132.

### Lỗi mới

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R19 | Thấp, không chặn | Logic | `PlaybackRecoveryTest.kt:58`, `RecordedParts.gapProblems` | 014 bước 3 có thể Fail sai "phần trước lúc mất ghi không có bản ghi" khi giờ rút dây được ghi muộn vài giây. Phép kiểm đòi bản ghi tới sát 1 phút trước giờ ghi, trong khi nhãn cắt bỏ giây có thể đã mất gần 1 phút | Mô phỏng bằng đúng hàm `gapProblems`, nhãn cắt bỏ giây: ghi muộn 5 giây Fail 4/60 lượt, 10 giây 9/60, 20 giây 19/60, 30 giây 29/60. Ghi đúng giờ hoặc nhãn làm tròn thì không lượt nào Fail. Chưa biết web cắt hay làm tròn. Có từ lượt 1 | Phần kiểm trước lúc rút dây dừng sớm hơn thêm `OPERATOR_CLOCK_LEAD` (30 giây). Vẫn còn hơn 8 phút để kiểm nên không bỏ sót lỗi |
| R20 | Thấp, không chặn | Logic, tài liệu | `ActionTimeOfflineTest.kt:10`, bàn giao, `OperatorWatch.kt` | Câu "đồng hồ lệch chỉ làm phép đo chặt hơn" chỉ đúng khi giờ ghi muộn hơn dấu hiệu test thấy. API có thể mất tới 60 giây mới báo Offline, máy có thể mất hàng chục giây mới dừng, nên nhiều trường hợp đồng hồ nhanh không bị phát hiện. Bàn giao cũng đã bỏ câu nhắc đồng bộ đồng hồ | Mô phỏng, xem điểm 4 | Nhắc đồng bộ đồng hồ trong nội dung yêu cầu và `.env.example`. Tệp `.confirmed` có giờ ở tương lai là bằng chứng đồng hồ nhanh, nay chỉ ghi log rồi vẫn nhận: nên trừ 30 giây như khi đã phát hiện |
| R21 | Thấp, không chặn | Logic | `DownloadControls.kt`, hàm `overlay` | Lớp phủ được bỏ qua cả khi bên trong có nút tải vẽ bằng CSS, vì chỉ xét nhãn của chính lớp phủ và thẻ svg, i, img | Lớp phủ chứa `span` có `title="Download"` hoặc `aria-label="Tải xuống"`, hoặc `span` chỉ có class `icon-download`: không báo gì. Bản trước báo nút lạ. Nút tải bằng svg, thẻ `i`, `button` hoặc có chữ thì vẫn bắt được, kể cả nằm trong lớp phủ | Trước khi bỏ qua, xét thêm `title`, `aria-label`, class của phần tử con. Khung video tự bấm được (lớp bọc chứa thẻ video) cũng cần cách này |
| R22 | Thấp, không chặn | Luồng | `ActionTime.kt`, `within`; `CableOutage.kt` | API không đọc được từ lúc cắm dây tới hết hạn thì 014 Fail "camera chưa về Online", dù camera có thể đã Online | Web giả trả 503 trong 30 giây, camera Online sau 5 giây, hạn 20 giây: Fail | Không có lần đọc nào thấy Offline từ lúc hết hạn trở đi thì đọc thêm vài nhịp. Vẫn không đọc được thì báo lỗi API, không kết luận về camera. `CameraRecovery` đã làm như vậy |

### Trả lời các điểm được yêu cầu

1. **R13 và các module khác.** Response có header thì kết quả giữ nguyên. Response 401 thiếu header trước đây ném lỗi ngay trong lúc ghi nhận, nên request đó còn bị coi là đang chờ. Nay được đếm và ghi như mọi response khác. TCLOG và TCUSER đọc `basicChallenge`, `unauthorizedCount`: hai giá trị này không đổi nghĩa.
2. **Nút tải thật bị coi là lớp phủ.** Chỉ có ở dạng vẽ bằng CSS nằm trong lớp phủ (R21). Web đang dùng icon svg nên ít gặp.
3. **R15.** Log ghi trước lệnh tắt, sau khi có mã trả về và sau lệnh bật lại, đúng thứ tự. Điền ngược hai request: dừng sau một request, thông báo có nhắc kiểm camera. Mất kết nối ở lệnh tắt: test gửi bật lại ngay, câu nhắc nằm trong log.
4. **R17.** Mô phỏng đúng code đang dùng với nhịp đọc 2 giây, đồng hồ lệch từ -30 tới +30 giây, hạn 60 và 120 giây.

   | Đồng hồ | Test thấy đồng hồ lệch | Kết quả |
   | --- | --- | --- |
   | Đúng giờ | — | Không Pass sai, không Fail sai |
   | Nhanh, giờ ghi muộn hơn dấu hiệu | Có | Không Pass sai, không Fail sai. Blocked khi kết quả nằm trong khoảng 30 giây trước lúc hết hạn |
   | Nhanh, giờ ghi vẫn trước dấu hiệu | Không | Pass sai khi quá hạn ít hơn độ lệch, tối đa 30 giây (R20) |
   | Chậm | Không | Fail sai khi kết quả tới sát hạn hơn độ lệch, tối đa 29 giây (R20) |

   Khi đồng hồ nhanh hơn thời gian camera nối lại thì 014 Blocked, vì giờ cắm dây rơi sau lúc Online. Cách này đúng, không nên nới. Lỗi R1 và R2 không quay lại: ghi muộn sau khi camera Online hoặc sau khi web ngừng hơn 30 giây vẫn Blocked. Dựng lại trên web giả cũng ra như vậy, ghi đúng giờ mà quá hạn thì Fail.
5. **R16, R18.** Mọi trường hợp tệp không dùng được đều Blocked khi chưa có yêu cầu dọn dữ liệu và chưa gửi DELETE. Khi chạy đủ, thứ tự ghi được là: đọc hai tệp, mở thử video, yêu cầu dọn, đọc lại, DELETE, đọc lại.
6. **File chép.** Giống hệt b9153b4.
7. **Quy ước mới của `CameraRecovery.verify`.** TCCPB_014 không gọi hàm này, chỉ dùng `cameraReconnectLimit`, `cameraCheckpoints`, `CAMERA_OFFLINE_LIMIT`, `throwFailureFirst`. Cách đọc riêng của 014 cũng không coi lần đọc lỗi là trạng thái cũ. Chỗ còn thiếu là R22.

### Khi gộp

| Nhánh | Xung đột với a31583f |
| --- | --- |
| `integration/automation` (2cb5197) | Không có. `NetworkRecorder.kt` có sửa ở cả hai nhánh, bản gộp giữ đủ cả hai |
| `sua/tccam-tc2138` (b9153b4) | Chỉ `TRANG_THAI.md` |

`CameraRecovery.kt` trên nhánh này là bản mới nhưng chưa có ca nào gọi `verify`. TCCAM_015 và TCWALL_014 ở đây vẫn dùng `AppTest.verifyCameraRecovery` cũ, nên quy ước mới chưa ảnh hưởng tới nhánh này.

### Web lệch TC và câu hỏi

Chưa chạy web nên chưa có điểm lệch mới. Không có câu hỏi mới cho người phụ trách QA. Vẫn chờ: TCCPB_012 bước 4, TCCPB_014 (Q112), TCCPB_013 (Q120).

Lượt chạy web đầu tiên của 014 cần xem nhãn ô cắt hay làm tròn giây. Nếu cắt thì R19 là lỗi chập chờn thật, cần sửa trước khi dùng kết quả của ca.

### Đề xuất cho phiên code

1. Gộp được. R19 sửa trước lượt chạy 014 đầu tiên trên web.
2. R20, R21, R22 đưa vào đợt sửa lỗi Thấp.
