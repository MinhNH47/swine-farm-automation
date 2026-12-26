# Review TCCPB_TC2138
Commit: b967144 (code 6d172f9, nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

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
