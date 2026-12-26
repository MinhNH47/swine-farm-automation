# TCCPB_TC2138 — Camera Playback theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 · Mốc TC: 21:38 ngày 25/12/2026 · Dòng sheet: 239–254 (TCCPB_NNN ở dòng NNN + 238)

Nhánh `sua/tccpb-tc2138` từ `integration/automation` `6f9678d`. Code `044410e`, `3b872c8`, `32badfc`, `6d172f9`. Chưa chạy trên web, chờ review, chưa tích hợp.

## Testcase

16 ca, TCCPB_001–016. Đọc từ `tc/TCCPB.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 012, 013 cũ | Gỡ | `PlaybackMobileTest` (xóa file) | Xong | Hai ca điện thoại đã bỏ khỏi Testcases |
| 006 | Sửa | `PlaybackVideoTest.TCCPB_006` | Xong | Bỏ phần tải clip. Khung phát không có nút tải xuống, bước 10 là toàn màn hình, bước 11 là Esc và console |
| 012 | Viết mới | `PlaybackRecordingTest.TCCPB_012` | Xong | 4 nhóm quyền không có điều khiển ghi hình, API từ chối bật và tắt, 2 camera đủ 144 đoạn |
| 013 | Viết mới, `manual` | `PlaybackRetentionTest.TCCPB_013` | Xong | Tệp quá hạn bị dọn, tệp còn hạn còn nguyên và API từ chối xóa |
| 014 | Viết mới, `manual`, `real-data` | `PlaybackRecoveryTest.TCCPB_014` | Xong | Rút dây mạng và khởi động lại máy Edge, camera tự ghi tiếp |
| 015 | Viết mới, `manual` | `PlaybackRetentionTest.TCCPB_015` | Xong | Tệp hỏng và đoạn hết hạn có thông báo riêng, không quay tải mãi |
| 016 | Viết mới, `manual`, `real-data` | `PlaybackClockTest.TCCPB_016` | Xong | Người kiểm đọc đồng hồ trong hình, test tính độ lệch ở 4 mốc |
| 001–005, 007–011 | Không đổi | | Giữ nguyên | Thân test không sửa. 010 đã đối chiếu với thời hạn 30 ngày, khớp |

"Xong" nghĩa là đã có code và dry-run thu được. Chưa ca nào có kết quả trên web.

## File đã thêm hoặc sửa

- `tests/playback/PlaybackRecordingTest.kt`, `PlaybackRetentionTest.kt`, `PlaybackRecoveryTest.kt`, `PlaybackClockTest.kt`: các ca mới.
- `tests/playback/PlaybackOperatorSupport.kt`: gửi yêu cầu cho người thao tác, chờ có hạn, chạy bước trả lại môi trường.
- `tests/playback/CameraStatusWatch.kt`, `RecordedParts.kt`, `ClockReading.kt`: đọc trạng thái camera, nhãn ô, giờ trên đồng hồ.
- `tests/playback/PlaybackMarkupTest.kt`, `PlaybackEvidenceTest.kt`: 14 bài offline.
- `tests/playback/PlaybackTestSupport.kt`: thêm `configuredCamera`, `showRecordings`, `selectRecordings`, `showDay`, `slotsColored`, `slotOf`, `dragTo`. `slotRange` chuyển từ `PlaybackCalendarTest` sang. Lớp này nay kế thừa `CameraActionSupport` và dùng `today` của `BlockerTest`. Giá trị này đọc theo giờ thực, không giữ từ đầu ca, nên chỉ khác bản cũ khi chạy qua 0 giờ.
- `pages/camera/CameraPlaybackPage.kt`: thêm `playerNotice`, `loadingVisible`, `dragProgress`, `opensVideoFile`. `downloadVisible` nhận thêm icon, nút và liên kết tải xuống.
- `pages/camera/RecordingControlsPage.kt`: tìm công tắc, ô chọn, nút ghi hình trên trang và trong hộp. Chỉ trả loại điều khiển.
- `.env.example`: khóa của 012–016 và `SF_CAMERA_RECONNECT_SECONDS`.
- Hàm đã xóa: xem mục 6 của `TRANG_THAI.md`.

File chép nguyên từ nhánh khác, không sửa:

| File | Nhánh nguồn | Phần TCCPB dùng |
| --- | --- | --- |
| `tests/support/CameraRecovery.kt` | `sua/tccam-tc2138` `403da02` | `cameraReconnectLimit`, `cameraCheckpoints`, `throwFailureFirst` |
| `tests/support/Markup.kt` | `sua/tcnav-tc2138` `3ee0efc` | `withMarkup` |
| `tests/support/RefusedDeletes.kt`, `api/client/RecordDeleteClient.kt`, `api/client/RecordPath.kt`, `api/spec/RecordIdentity.kt` | `sua/tcnav-tc2138` `3ee0efc` | `expectedCodes`, `send`, `isRecordPath` |

`RecordDeleteClient.kt` trên `sua/tccam-tc2138` là bản cũ hơn nên sẽ xung đột khi gộp. Lấy bản của `sua/tcnav-tc2138`. Thử `git merge-tree` với các nhánh TCNAV, TCEVT, TCDASH không thấy xung đột ở code, đây là xung đột duy nhất với TCCAM tại thời điểm chưa có commit tài liệu này.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCCPB
gradlew.bat :tests:test -PincludeTags=manual --tests "*PlaybackRecoveryTest.TCCPB_014"
gradlew.bat :tests:test --tests "*PlaybackMarkupTest" --tests "*PlaybackEvidenceTest"
```

013–016 gắn `manual` nên lượt mặc định không chạy. Chạy từng ca, có người trực thư mục `SF_CAMERA_CHECKPOINTS`. 013 chạy sau cùng.

## Kết quả đã chạy

| Kiểm | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Bài offline của toàn dự án | 84/84, trong đó 14 bài của TCCPB |
| Dry-run TCCPB, kể cả `manual` | 16 mã, không thiếu, dư, trùng so với `tc/TCCPB.md` |
| Dry-run toàn dự án | 555 bài, 471 mã, không trùng |
| `:tests:secretScan` | Đạt |
| Web | Chưa chạy |

## Còn thiếu để chạy

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 012 | `SF_CPB_CONTINUOUS_CAMERA_ID`, `SF_CPB_SECOND_CAMERA_ID`, `SF_CPB_RECORDING_START` | Hai camera ghi liên tục 72 giờ và giờ bắt đầu. Camera ghi 1 nằm ở trang đầu của Camera Management |
| 012 | `SF_CPB_API_RECORDING_ON`, `SF_CPB_API_RECORDING_OFF`, `SF_CPB_RECORDING_STATUS`, `SF_CAM_QA_ORIGIN` | Request bật, tắt ghi hình và mã từ chối của 4 nhóm quyền |
| 012 | `SF_CAM_EMPTY_IP`, tài khoản Farm Manager, Pigpro, Operator | Đi qua đủ 5 bước của hộp thêm camera, đăng nhập 4 nhóm quyền |
| 013 | `SF_CPB_RETENTION_CAMERA_ID`, `SF_CPB_FILE_EXPIRED`, `SF_CPB_FILE_RETAINED`, `SF_CPB_FILE_GONE_STATUS`, `SF_CPB_DELETE_STATUS`, `SF_CAM_QA_ORIGIN` | Đường dẫn hai tệp video, mã khi tệp đã dọn, mã từ chối xóa |
| 013, 014, 015, 016 | `SF_CAMERA_CHECKPOINTS` | Thư mục trao đổi với dev và người thao tác |
| 014 | `SF_CPB_RECOVERY_CAMERA_ID`, `SF_CAMERA_RECONNECT_SECONDS`, `SF_EDGE_RESTART_SECONDS` | Camera được phép rút dây, hai thời gian chờ tối đa |
| 015 | `SF_CPB_FAULT_CAMERA_ID`, `SF_CPB_FAULT_SLOTS`, `SF_CPB_EN_FILE_BROKEN`, `SF_CPB_EN_FILE_EXPIRED` | Ba đoạn thử và chữ của hai thông báo |
| 016 | `SF_CPB_IP_CAMERA_ID`, `SF_CPB_ANALOG_CAMERA_ID`, `SF_CPB_CLOCK_MARKS`, `SF_CPB_NTP_CONFIRMED`, `SF_HEADLESS=false` | Hai camera đã quay đồng hồ ở 4 mốc, xác nhận đồng bộ giờ |

Thiếu khóa ở một phần thì phần đó Blocked và nêu tên khóa, các phần còn lại vẫn chạy. Phần nào Fail thì ca Fail, không bị Blocked che.

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 012 | Gửi 8 request bật, tắt ghi hình của camera ghi 1. Đúng TC thì API từ chối hết | Gửi bật trước tắt, dừng ở request đầu tiên không bị từ chối đúng mã. Lệnh tắt có thể đã được nhận thì cuối ca gửi lại lệnh bật |
| 012 | Mở hộp thêm và hộp sửa camera, điền tới bước 5 | Đóng hộp, không lưu |
| 013 | Dev rút thời hạn lưu còn 1 ngày và dọn dữ liệu, test gửi 1 lệnh DELETE vào tệp còn hạn | Dev trả về 30 ngày. Video cũ hơn 1 ngày của mọi camera mất hẳn |
| 014 | Rút dây mạng một camera, khởi động lại máy Edge | Luôn gửi yêu cầu cắm lại dây. Web ngừng trong lúc máy khởi động lại |
| 015 | Dev làm hỏng một tệp và cho một đoạn quá hạn | Dev trả lại tệp hỏng và cấu hình. Đoạn đã dọn không lấy lại được |

Cần hỏi trước lần chạy đầu của 012–015.

## Web lệch TC

Chưa ghi nhận, vì chưa chạy web. 006 có thể Fail ở bước không có nút tải xuống nếu web còn nút này, giữ nguyên Expected.

## Muốn reviewer soi kỹ

- 012 bước 3: mã 404 chỉ có nghĩa là "bị từ chối" khi dev xác nhận đúng đường dẫn. Test không tự chứng minh được vì không có request đọc tương ứng.
- 012 bước 1: ba nhóm quyền ngoài System Admin chỉ được xem trang chưa chọn camera, vì chọn camera sẽ đổi không gian làm việc của các tài khoản đó. System Admin được xem lại khi đã chọn camera ở bước 4.
- 013 dùng `EventEvidenceClient`. Bản trên nhánh này còn thử nâng cấp HTTP/2, web test http không trả lời (PB-061). Bản sửa nằm ở `sua/tcevt-tc2138`, nên chạy 013 sau khi gộp nhánh đó.
- 013 bước 4 xóa đúng tệp vừa đọc được 200, vì vậy mã 404 không thể do sai đường dẫn.
- 014: nhãn ô chỉ tới phút nên mỗi đầu khoảng được lệch 1 phút, khoảng mất ghi dưới 3 phút thì Blocked. Đồng hồ của người thao tác và máy chạy test cần đồng bộ.
- 014: t2 và t4 là lúc API báo Online như Data input. Nếu camera ghi lại trước lúc API báo hơn 1 phút thì bước 3 và 7 sẽ Fail.
- 014: API không báo mất kết nối trong lúc rút dây thì Fail. Không thấy web ngừng trả lời khi khởi động lại thì Blocked.
- 015: chưa có chữ do dev cung cấp thì vẫn kiểm việc có thông báo, hai thông báo khác nhau và không quay tải, sau đó Blocked ở phần chữ.
- 016: người kiểm ghi "không thấy" thì Fail.

## Phần dùng chung cần phiên khác xử lý

- Camera khai ở `SF_CPB_SECOND_CAMERA_ID`, `SF_CPB_RETENTION_CAMERA_ID`, `SF_CPB_RECOVERY_CAMERA_ID`, `SF_CPB_FAULT_CAMERA_ID`, `SF_CPB_IP_CAMERA_ID`, `SF_CPB_ANALOG_CAMERA_ID` cần thêm vào danh sách camera không được sửa hoặc xóa của `CameraFlowSupport`, `CameraWallTest`, `NavigationDeleteTest`.
- `SF_EDGE_RESTART_SECONDS` là thời gian khởi động lại cả máy Edge. TCPERF có biến cùng nghĩa nên dùng chung khóa này. TCEDG có biến cùng tên nhưng là thời gian một dịch vụ tự chạy lại, cần khóa riêng.

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
| --- | --- | --- |
