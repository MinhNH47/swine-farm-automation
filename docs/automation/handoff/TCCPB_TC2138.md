# TCCPB_TC2138 — Camera Playback theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 · Mốc TC: 21:38 ngày 25/12/2026 · Dòng sheet: 239–254 (TCCPB_NNN ở dòng NNN + 238)

Nhánh `sua/tccpb-tc2138` từ `integration/automation` `6f9678d`. Code lượt 1 `044410e`, `3b872c8`, `32badfc`, `6d172f9`. Sửa theo review lượt 1: `d17ef05`, `4cc9e3b`, `f70c6cc`, sau khi gộp `integration/automation` `4356d5c` (`7700747`) và chép phần dùng chung của TCCAM (`f3958da`). Đã gộp tiếp `integration/automation` `e03a20d` có TCEVT, TCUSER (`e6b89f6`). Chưa chạy trên web, chờ review lượt 2, chưa tích hợp.

## Testcase

16 ca, TCCPB_001–016. Đọc từ `tc/TCCPB.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 012, 013 cũ | Gỡ | `PlaybackMobileTest` (xóa file) | Xong | Hai ca điện thoại đã bỏ khỏi Testcases |
| 006 | Sửa | `PlaybackVideoTest.TCCPB_006` | Xong | Bỏ phần tải clip. Khung phát chỉ có đúng hàng nút TC liệt kê, không có nút tải xuống. Bước 10 là toàn màn hình, bước 11 là Esc và console |
| 012 | Viết mới | `PlaybackRecordingTest.TCCPB_012` | Xong | 4 nhóm quyền không có điều khiển ghi hình, API từ chối bật và tắt, 2 camera đủ 144 đoạn |
| 013 | Viết mới, `manual` | `PlaybackRetentionTest.TCCPB_013` | Xong | Tệp quá hạn bị dọn, tệp còn hạn còn nguyên và API từ chối xóa |
| 014 | Viết mới, `manual`, `real-data` | `PlaybackRecoveryTest.TCCPB_014` | Xong | Rút dây mạng và khởi động lại máy Edge, camera tự ghi tiếp |
| 015 | Viết mới, `manual` | `PlaybackRetentionTest.TCCPB_015` | Xong | Tệp hỏng và đoạn hết hạn có thông báo riêng, không quay tải mãi |
| 016 | Viết mới, `manual`, `real-data` | `PlaybackClockTest.TCCPB_016` | Xong | Người kiểm đọc đồng hồ trong hình, test tính độ lệch ở 4 mốc |
| 001–005, 007–011 | Không đổi | | Giữ nguyên | Thân test không sửa. 010 đã đối chiếu với thời hạn 30 ngày, khớp |

"Xong" nghĩa là đã có code và dry-run thu được. Chưa ca nào có kết quả trên web.

## File đã thêm hoặc sửa

- `tests/playback/PlaybackRecordingTest.kt`, `PlaybackRetentionTest.kt`, `PlaybackRecoveryTest.kt`, `PlaybackClockTest.kt`: các ca mới.
- `tests/playback/PlaybackOperatorSupport.kt`: camera riêng của ca, chạy bước trả lại môi trường.
- `tests/playback/OperatorWatch.kt`: gửi yêu cầu cho người thao tác, chờ giờ họ ghi, vẫn đọc trạng thái web trong lúc chờ.
- `tests/playback/CableOutage.kt`, `EdgeRestart.kt`: đo bước 1 và bước 5 của 014.
- `tests/playback/RecordingRequests.kt`: gửi request bật, tắt ghi hình của 012 và bật lại khi cần.
- `tests/playback/CameraStatusWatch.kt`, `RecordedParts.kt`, `ClockReading.kt`: đọc trạng thái camera, nhãn ô, giờ trên đồng hồ.
- `tests/playback/PlaybackMarkupTest.kt`, `PlaybackEvidenceTest.kt`, `PlaybackOperatorOfflineTest.kt`, `RecordingRequestsOfflineTest.kt`: 40 bài offline.
- `tests/playback/PlaybackTestSupport.kt`: thêm `configuredCamera`, `showRecordings`, `selectRecordings`, `showDay`, `slotsColored`, `slotOf`, `dragTo`. `slotRange` chuyển từ `PlaybackCalendarTest` sang. Lớp này nay kế thừa `CameraActionSupport` và dùng `today` của `BlockerTest`. Giá trị này đọc theo giờ thực, không giữ từ đầu ca, nên chỉ khác bản cũ khi chạy qua 0 giờ.
- `pages/camera/CameraPlaybackPage.kt`: thêm `playerNotice`, `loadingVisible`, `dragProgress`, `opensVideoFile`, `downloadControls`.
- `pages/camera/DownloadControls.kt`: so nút trong khung phát với hàng nút của TC, tìm nút tải ở phần còn lại của trang.
- `api/spec/CameraRecordingSpec.kt`: thêm `startOf` để tìm đoạn ghi của một tệp.
- `pages/camera/RecordingControlsPage.kt`: tìm công tắc, ô chọn, nút ghi hình trên trang và trong hộp. Chỉ trả loại điều khiển.
- `.env.example`: khóa của 012–016 và `SF_CAMERA_RECONNECT_SECONDS`.
- Hàm đã xóa: xem mục 6 của `TRANG_THAI.md`.

File chép nguyên từ nhánh khác, không sửa:

| File | Nhánh nguồn | Phần TCCPB dùng |
| --- | --- | --- |
| `tests/support/CameraRecovery.kt`, `StateRestore.kt`, `Settled.kt`, `SharedCameras.kt`, `RefusedDeletes.kt`, `OfflineConfig.kt`, `api/spec/RecordIdentity.kt`, `api/client/CameraApiClient.kt` | `sua/tccam-tc2138` `aceb54d` | `cameraReconnectLimit`, `cameraCheckpoints`, `throwFailureFirst`, `settled`, `SharedCameras.keyOf`, `RefusedDeletes` |
| `CameraRecoveryOfflineTest`, `RefusedDeletesOfflineTest`, `SharedCamerasOfflineTest` | `sua/tccam-tc2138` `aceb54d` | Bài offline đi kèm |

Các file này chưa sửa gì so với nguồn, riêng `RefusedDeletes.kt` có thêm hàm `isRefusal` của TCUSER do gộp `integration/automation`. `SharedCameras.kt` trên `sua/tcrole-tc2138` có thêm khóa `SF_TCROLE_DELETE_CAMERA_ID`, khi gộp thì lấy bản đó. `StateRestore.kt` được chép vì `CameraRecovery.kt` cần. `Markup.kt`, `RecordDeleteClient.kt`, `RecordPath.kt` nay đã có trên `integration/automation`.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCCPB
gradlew.bat :tests:test -PincludeTags=manual --tests "*PlaybackRecoveryTest.TCCPB_014"
gradlew.bat :tests:test --tests "*PlaybackMarkupTest" --tests "*PlaybackEvidenceTest" --tests "*PlaybackOperatorOfflineTest" --tests "*RecordingRequestsOfflineTest"
```

013–016 gắn `manual` nên lượt mặc định không chạy. Chạy từng ca, có người trực thư mục `SF_CAMERA_CHECKPOINTS`. 013 chạy sau cùng.

## Kết quả đã chạy

| Kiểm | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Bài offline của toàn dự án | 217/217, trong đó 40 bài của TCCPB |
| Tạm bỏ 8 phép kiểm của R1–R4, R9 rồi chạy lại bài offline | Cả 8 chỗ đều có bài Fail, code đã trả lại |
| Dry-run TCCPB, kể cả `manual` | 16 mã, không thiếu, dư, trùng so với `tc/TCCPB.md` |
| Dry-run toàn dự án | 693 bài, 476 mã, không trùng |
| `:tests:secretScan` | Đạt |
| Web | Chưa chạy |

## Còn thiếu để chạy

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 012 | `SF_CPB_CONTINUOUS_CAMERA_ID`, `SF_CPB_SECOND_CAMERA_ID`, `SF_CPB_RECORDING_START` | Hai camera ghi liên tục 72 giờ và giờ bắt đầu. Camera ghi 1 nằm ở trang đầu của Camera Management |
| 012 | `SF_CPB_RECORDING_SWITCH_ALLOWED` | Đồng ý gửi 8 request bật, tắt ghi hình. Thiếu thì bước 3 Blocked, chưa gửi request nào |
| 012 | `SF_CPB_API_RECORDING_ON`, `SF_CPB_API_RECORDING_OFF`, `SF_CPB_RECORDING_STATUS`, `SF_CAM_QA_ORIGIN` | Request bật, tắt ghi hình và mã từ chối của 4 nhóm quyền |
| 012 | `SF_CAM_EMPTY_IP`, tài khoản Farm Manager, Pigpro, Operator | Đi qua đủ 5 bước của hộp thêm camera, đăng nhập 4 nhóm quyền |
| 013 | `SF_CPB_RETENTION_CAMERA_ID`, `SF_CPB_FILE_EXPIRED`, `SF_CPB_FILE_RETAINED`, `SF_CPB_FILE_GONE_STATUS`, `SF_CPB_DELETE_STATUS`, `SF_CAM_QA_ORIGIN` | Đường dẫn hai tệp video, mã khi tệp đã dọn (404 hoặc 410), mã từ chối xóa |
| 013 | `SF_CPB_API_DELETE_FILE`, `SF_CPB_FILE_DELETE_DISPOSABLE` | Đường dẫn DELETE dạng `/api/.../{id}` và xác nhận mất tệp cũng không ảnh hưởng. GET phần trước `{id}` phải trả danh sách có tệp đó |
| 013, 014, 015, 016 | `SF_CAMERA_CHECKPOINTS` | Thư mục trao đổi với dev và người thao tác |
| 014 | `SF_CPB_RECOVERY_CAMERA_ID`, `SF_CAMERA_RECONNECT_SECONDS`, `SF_EDGE_RESTART_SECONDS` | Camera được phép rút dây, hai thời gian chờ tối đa |
| 015 | `SF_CPB_FAULT_CAMERA_ID`, `SF_CPB_FAULT_SLOTS`, `SF_CPB_EN_FILE_BROKEN`, `SF_CPB_EN_FILE_EXPIRED` | Ba đoạn thử và chữ của hai thông báo |
| 016 | `SF_CPB_IP_CAMERA_ID`, `SF_CPB_ANALOG_CAMERA_ID`, `SF_CPB_CLOCK_MARKS`, `SF_CPB_NTP_CONFIRMED`, `SF_HEADLESS=false` | Hai camera đã quay đồng hồ ở 4 mốc, xác nhận đồng bộ giờ |

Thiếu khóa ở một phần thì phần đó Blocked và nêu tên khóa, các phần còn lại vẫn chạy. Riêng 013 kiểm đủ khóa trước khi dọn dữ liệu, thiếu khóa nào thì cả ca Blocked. Phần nào Fail thì ca Fail, không bị Blocked che.

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 012 | Gửi 8 request bật, tắt ghi hình của camera ghi 1. Đúng TC thì API từ chối hết | Gửi bật trước tắt, dừng ở request đầu tiên không bị từ chối đúng mã. Lệnh tắt không trả 403, 404, 405 thì gửi lại lệnh bật ngay, chưa được thì cuối ca gửi thêm lần nữa |
| 012 | Mở hộp thêm và hộp sửa camera, điền tới bước 5 | Đóng hộp, không lưu |
| 013 | Dev rút thời hạn lưu còn 1 ngày và dọn dữ liệu, test gửi 1 lệnh DELETE vào tệp còn hạn | Dev trả về 30 ngày. Video cũ hơn 1 ngày của mọi camera mất hẳn |
| 014 | Rút dây mạng một camera, khởi động lại máy Edge | Luôn gửi yêu cầu cắm lại dây. Web ngừng trong lúc máy khởi động lại |
| 015 | Dev làm hỏng một tệp và cho một đoạn quá hạn | Dev trả lại tệp hỏng và cấu hình, test yêu cầu cả khi dừng giữa chừng. Đoạn đã dọn không lấy lại được |

Cần hỏi trước lần chạy đầu của 012–015.

## Web lệch TC

Chưa ghi nhận, vì chưa chạy web. 006 có thể Fail ở bước không có nút tải xuống nếu web còn nút này, giữ nguyên Expected.

## Muốn reviewer soi kỹ

- 012 bước 3: mã 404 chỉ có nghĩa là "bị từ chối" khi dev xác nhận đúng đường dẫn. Test không tự chứng minh được vì không có request đọc tương ứng.
- 012 bước 1: ba nhóm quyền ngoài System Admin chỉ được xem trang chưa chọn camera, vì chọn camera sẽ đổi không gian làm việc của các tài khoản đó. System Admin được xem lại khi đã chọn camera ở bước 4.
- 013 dùng `EventEvidenceClient`. Bản đã sửa HTTP/2 (PB-061) nay có trên nhánh này nhờ gộp TCEVT.
- 013 bước 4: `RefusedDeletes` chỉ chấp nhận đường dẫn khi API trả danh sách JSON có tệp đó. Web chưa có danh sách ở phần trước `{id}` thì cả ca Blocked trước khi dọn dữ liệu, vì dọn xong không lấy lại được video. Xem mục phần dùng chung.
- 006: nút lạ trong khung phát, như nút có icon không rõ, thì ca Blocked kèm mô tả nút. Biết công dụng của nút rồi mới sửa danh sách nút hợp lệ hoặc báo lỗi.
- 014: còn một trường hợp test không thấy được. Người thao tác cắm dây lúc 14:00, ghi giờ 14:01 và API trả Online lúc 14:02 thì thời gian đo ngắn hơn thực tế 1 phút, vì đến 14:01 API vẫn ở trạng thái cũ. Tệp yêu cầu đã nhắc ghi đúng giờ thao tác.
- 014: nhãn ô chỉ tới phút nên mỗi đầu khoảng được lệch 1 phút, khoảng mất ghi dưới 3 phút thì Blocked. Đồng hồ của người thao tác và máy chạy test cần đồng bộ.
- 014: t2 và t4 là lúc API báo Online như Data input. Nếu camera ghi lại trước lúc API báo hơn 1 phút thì bước 3 và 7 sẽ Fail.
- 014: API không báo mất kết nối trong lúc rút dây thì Fail. Dây rút dưới 60 giây thì Blocked vì API chưa kịp báo. Không thấy web ngừng trả lời khi khởi động lại thì Blocked.
- 015: chưa có chữ do dev cung cấp thì vẫn kiểm việc có thông báo, hai thông báo khác nhau và không quay tải, sau đó Blocked ở phần chữ.
- 016: người kiểm ghi "không thấy" thì Fail.

## Phần dùng chung cần phiên khác xử lý

- Các khóa camera của TCCPB đã có trong `SharedCameras`. `CameraWallTest`, `NavigationDeleteTest` cần dùng danh sách này khi TCCAM được gộp.
- `RefusedDeletes` chỉ nhận chứng minh bằng danh sách hoặc chi tiết JSON. Bản ghi là tệp video thì GET đúng đường dẫn trả nội dung tệp, không có JSON. Nếu web không có danh sách ở phần trước `{id}`, cần thêm cách chứng minh "GET đúng đường dẫn này trả 200 và giải mã được".
- `SF_EDGE_RESTART_SECONDS` là thời gian khởi động lại cả máy Edge. TCPERF có biến cùng nghĩa nên dùng chung khóa này. TCEDG có biến cùng tên nhưng là thời gian một dịch vụ tự chạy lại, cần khóa riêng.

## Đã xử lý review

Review lượt 1: `e3d323f`, kết luận Cần sửa. Expected giữ nguyên.

| Mã lỗi | Sửa / Không sửa | Cách sửa, commit | Bài offline |
| --- | --- | --- | --- |
| R1 | Sửa | `f70c6cc`. API được đọc từ lúc yêu cầu rút dây tới khi camera Online ổn định. API trả Online trước giờ cắm được ghi, hoặc mất kết nối trước giờ rút được ghi, thì Blocked | `plugTimeWrittenAfterTheCameraIsBackIsBlocked`, `unplugTimeWrittenAfterTheLossIsBlocked`, `slowCameraFails` |
| R2 | Sửa | `f70c6cc`. Nhớ giờ của lần đầu web không trả lời. t3 muộn hơn giờ đó thì Blocked. Sau bước 7, 8, bản ghi đã dừng trước t3 hơn 1 phút và tính từ lúc dừng thì web mở lại quá hạn, ca cũng Blocked | `restartTimeWrittenAfterTheStopIsBlocked`, `slowRestartFails`, `stopIsCountedFromTheFirstOfTwoMisses`, `restartTimeIsDoubtedWhenRecordingStoppedEarlier` |
| R3 | Sửa | `d17ef05`. So mọi nút trong khung phát với 5 nút điều khiển, 4 tốc độ, toàn màn hình, theo dõi thêm 2 giây. Nút có dấu hiệu tải thì Fail, nút khác thì Blocked kèm icon, tên, vị trí. Ngoài khung phát tìm nút tải và nút không nhận ra được | `findsEveryKindOfDownloadControl` (13 dạng, trong và ngoài khung), `describesPlayerControlsOutsideTheKnownRow`, `knownControlsAndHiddenDownloadsAreNotReported`, `waitsForADownloadButtonThatAppearsLate` |
| R4 | Sửa | `4cc9e3b`. Chỉ 403, 404, 405 là bị từ chối. Hai request giống nhau thì Blocked. `.env.example` nhắc việc điền ngược | `turnsRecordingBackOnUnlessTheOffRequestWasRefused`, `sameOrReadingRequestsAreNotUsable` |
| R5 | Sửa | `4cc9e3b`. Bật lại ngay sau phần gửi request, teardown thử lại nếu chưa được | `lostConnectionDuringOffIsTreatedAsAccepted`, `failedRestoreIsRetriedAtTheEnd` |
| R6 | Sửa | `4cc9e3b`. Khóa `SF_CPB_RECORDING_SWITCH_ALLOWED`, kiểm trước mọi việc khác của bước 3. Ngoài ra bước 1 chờ request của trang trả lời xong rồi mới kết luận, bước 1 và 2 theo dõi thêm 2 giây (PB-132) | Không có, đọc từ code |
| R7 | Sửa | `f70c6cc`. Chỉ nhận 404, 410. Mở thử tệp còn hạn trước khi yêu cầu rút hạn lưu | Phần mở tệp: `opensOnlyFilesThatDecodeAsVideo` |
| R8 | Sửa | `f70c6cc`. Phần chờ bị lỗi vẫn gửi yêu cầu cắm lại. Dây rút quá ngắn mà API không báo thì Blocked. `signInAgain` chờ màn hình đứng yên 1 giây. Token hết hạn trong lúc chờ thì đăng nhập lại | `replugIsRequestedWhenTheFirstWaitBreaks`, `replugIsRequestedWithoutUnplugConfirmation`, `missingLossIsBlockedOnlyForAShortOutage` |
| R9 | Sửa | `f70c6cc`. Ghi log một lần cho mỗi nội dung không dùng được, nêu tên tệp và dạng cần có | `unusableConfirmationIsLoggedOnceForEachContent` |
| R10 | Sửa | `f70c6cc`. Đăng nhập và mở trang nằm trong `runThenRestore`. Thiếu thư mục trao đổi thì Blocked nêu camera, ngày, đoạn cần trả lại | `missingDirectoryNamesWhatMustBeReturned` |
| R11 | Không sửa | PB-116, 118, 132 có khi gộp TCCAM | |

Ngoài review: DELETE của 013 đi qua `RefusedDeletes` với khóa đồng ý riêng, đường dẫn được chứng minh trước khi dọn dữ liệu. Camera của 013, 014, 015 trùng camera ở khóa khác thì Blocked (`SharedCameras.keyOf`).
