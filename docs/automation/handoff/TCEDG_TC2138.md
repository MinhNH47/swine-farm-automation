# TCEDG_TC2138 — Edge Devices theo Testcases 21:38 ngày 25/12/2026

Ngày: 27/12/2026 · Bản TC: `tc/TCEDG.md`, mốc 21:38 · Dòng sheet: 292–311

Nhánh `sua/tcedg-tc2138` từ `integration/automation` `e03a20d`. Code lượt 1 `4640eb4`, `3f7d281`, `6dbf9d3`. Lượt 2 sửa theo review `6a8cf9f`: gộp `integration/automation` `ba17d1e` ở `99e3ff3`, code `817b8c6`, `ae13878`, `a615744`. Chưa chạy trên web, chưa gửi request nào tới QA, chưa thao tác nào trên máy Edge.

## Testcase

20 mã, TCEDG_001 (dòng 292) tới TCEDG_020 (dòng 311). Dry-run thu đủ 20 mã, không thiếu, dư hay trùng.

| TC_ID | Việc | File, hàm | Trạng thái | Còn thiếu để chạy hết |
|---|---|---|---|---|
| 001–005 | Không đổi | `EdgeOverviewTest` | Không sửa | Như bàn giao cũ. 001 giữ 3 tab theo Testcases (Q91) |
| 006 | Đổi mã từ 023 | `EdgeOverviewTest.TCEDG_006` | Đã đổi | |
| 007 | Đổi mã từ 024 | `EdgeOverviewTest.TCEDG_007` | Đã đổi | |
| 008 | Đổi mã từ 025, kiểm chuẩn bị | `EdgeOverviewTest.TCEDG_008` | Đã đổi, sửa phần phối hợp với dev và trả lại | Máy Edge cô lập, SSH, dev giả lập lỗi 500, 403 |
| 009 | Sửa | `EdgeOverviewTest.TCEDG_009` | Đã sửa | Máy Edge cô lập, SSH, chữ khi dịch vụ dừng, mã thoát |
| 010 | Gỡ ca cũ, viết mới | `EdgeServiceTest.TCEDG_010` | Đã viết | 3 tài khoản đúng nhóm quyền, request khởi động lại, máy Edge cô lập |
| 011, 014 | Không đổi | `EdgeServiceTest` | Không sửa | Như bàn giao cũ |
| 012 | Sửa | `EdgeServiceTest.TCEDG_012` | Đã sửa | Máy Edge cô lập, SSH, chữ EN, mã thoát |
| 013 | Không đổi trong TC, buộc sửa 3 chỗ | `EdgeServiceTest.TCEDG_013` | Đã sửa | Máy Edge cô lập, SSH, chữ EN |
| 015 | Sửa | `EdgeServiceTest.TCEDG_015` | Đã sửa | Máy Edge cô lập, SSH, request khởi động lại |
| 016 | Đổi mã từ 022 | `EdgeServiceTest.TCEDG_016` | Đã đổi | 7 mô tả IMPACT |
| 017 | Gỡ ca cũ, viết mới | `EdgeAlertTest.TCEDG_017` | Đã viết, `manual` | Người gây sự cố, camera PPE, thời gian tự khởi động lại, tên event, SSH |
| 018 | Sửa | `EdgeResourceTest.TCEDG_018` | Đã sửa | 2 dòng nội dung chứa của ổ đĩa |
| 019 | Không đổi | `EdgeResourceTest` | Không sửa | Như bàn giao cũ |
| 020 | Gỡ ca cũ, viết mới | `EdgeAlertTest.TCEDG_020` | Đã viết, `manual` | SSH, dev giả lập GPU, ổ đĩa, ngưỡng, thời gian cảnh báo, tên event |

Tổng: gỡ 8 (006, 007, 008, 010, 016, 017, 020, 021 cũ), đổi mã 4, sửa 4, kiểm chuẩn bị 1 (thuộc 4 ca đổi mã), đổi riêng tiêu đề 0, viết mới 3, không đổi 9 (013 vẫn phải sửa), chưa làm 0.

TCEDG_013 buộc sửa vì hàm đo giờ dừng cũ đã thay. Bản cũ dừng ở giữa chừng thì PPE nằm dừng luôn, tệp xác nhận tới muộn thì Fail oan. Nay ca này dùng chung cách đo và cách trả lại với 012. Expected không đổi.

Ca `manual`: 017, 020. Các ca 008, 009, 010, 012, 013, 015 cũng cần người thao tác hoặc máy cô lập nhưng giữ nguyên tag, chưa khai khóa đồng ý thì dừng ở Blocked trước khi đổi máy.

## File đã thêm hoặc sửa

- `tests/edge/EdgeOperator.kt`: nhờ người thao tác qua tệp ready và confirmed, đo thời gian, nhờ trả lại. Mới.
- `tests/edge/EdgeClock.kt`: đo độ lệch đồng hồ giữa máy Edge và máy test. `ServiceKeeper.kt`: điều kiện coi PPE đã được trả lại, gửi request phải bị từ chối. Mới ở lượt 2.
- `tests/edge/EdgeAlerts.kt`, `EdgeAlertTest.kt`: nhận ra cảnh báo của máy Edge, hai ca 017 và 020. Mới.
- `tests/edge/EdgeScenario.kt`: kế thừa `BlockerTest`. Thêm `requireIsolated`, `operate`, `assertShown`, `restoreByOperator`, `keepPpeRunning`, `edgeClock`, `waitWeb`. Dùng `assertPageSettled` của `BlockerTest`.
- `tests/edge/EdgeOverviewTest.kt`, `EdgeServiceTest.kt`, `EdgeResourceTest.kt`: các ca ở bảng trên.
- `tests/edge/EdgeDockerReference.kt`: đọc thêm RestartCount, FinishedAt và giờ của máy Edge.
- `tests/edge/EdgeMobileTest.kt`: xóa.
- `tests/edge/EdgeOperatorTest.kt`, `EdgeClockTest.kt`, `ServiceKeeperTest.kt`, `EdgeAlertListTest.kt`, `EdgeMarkupTest.kt`: 35 bài offline.
- `tests/support`: thêm `SF_EDGE_PPE_CAMERA_ID` vào `SharedCameras`. `InstallationCheckpoints.confirmation` nhận thêm hàm đổi giờ, bỏ trống thì chạy như cũ.
- `pages/common/EdgeDevicesPage.kt`: thêm `diskGauge`, `exportControls`. Bỏ phần cảnh báo ngưỡng và phần mobile.
- `pages/common/EdgeServicesPage.kt`: nhận tab như các page khác. Thêm `dotColors`, `startVisible`, `rowActionOpensConfirmation`, `rowOrNull`. Bỏ ngăn nhật ký.
- `api/client/EdgeSystemApiClient.kt`: thêm `ppeCameraState`, bỏ `logs`. `api/spec/EdgeSystemSpec.kt`: bỏ phần đọc nhật ký, cảnh báo.
- `.env.example`: khai các khóa ở mục dưới.

Danh sách hàm đã xóa ở `TRANG_THAI.md` mục 6.

## Cách kiểm các điểm đổi chính

- **Đồng ý trước khi đổi máy Edge.** `SF_EDGE_ISOLATED_CASE` phải đúng mã của ca đang chạy và `SF_CAM_QA_ORIGIN` trùng `SF_URL`. Mỗi lần chỉ một ca được phép. Test không gửi lệnh nào tới máy, chỉ 010 và 015 bấm Restart trên web và gửi request như TC ghi.
- **Giờ thao tác ghi muộn.** Trong lúc chờ tệp confirmed, test vẫn đọc API mỗi giây và nhìn web. API đổi trước giờ đã ghi thì lấy lúc API đổi làm mốc. Quá hạn là Fail. Trong hạn mà giờ ghi muộn thì phần đo thời gian là Blocked, các bước khác vẫn kiểm.
- **Đồng hồ hai máy.** Người thao tác ghi giờ theo máy Edge. Trước lần nhờ đầu tiên, test đọc giờ máy Edge qua `SF_EDGE_SSH_ALIAS` bằng một lệnh chỉ đọc (`hostname`, `date`), cùng cách kiểm khóa máy như `docker inspect`, rồi đổi giờ ghi về đồng hồ máy test. Thiếu khóa, sai máy hoặc trả lời quá 1 giây thì Blocked trước khi nhờ. Bước đo thời gian Fail thì thông báo có giờ ghi, giờ API đổi, giờ web đổi và độ lệch.
- **Trả lại.** Đăng ký trước lần đổi đầu tiên, chạy cả khi ca Fail hoặc Blocked. PPE đã bị đổi thì chỉ bỏ qua việc nhờ khi API báo đang chạy và `startedAt` khác mọi lần chạy đã bị dừng. Chờ 60 giây chưa được như vậy thì nhờ `docker restart`. Lệnh này cũng bật dịch vụ đang dừng, và luôn tạo lần chạy mới nên phân biệt được với API còn báo trạng thái cũ. Yêu cầu hết 10 phút không ai trả lời thì test ghi thêm tệp báo hủy, để người thao tác không làm sau khi ca đã dừng. Không trả lại được thì Fail ở "Trả lại môi trường" kèm việc cần làm tay.
- **009, 012: mã thoát và giờ dừng.** Mã thoát phải đứng riêng, "0" trong "10:00" không tính. Ở 009, mã thoát và giờ phải cùng một dòng. Giờ dừng lấy từ `docker inspect`, `State.FinishedAt`.
- **010.** Năm phần chạy độc lập: Farm Manager, Pigpro, Operator, 3 GET, request của Operator. Farm Manager và Pigpro phải làm `startedAt` trong API đổi, không chỉ thấy nhãn đổi. Với Operator, test bấm chuột vào từng nút và icon ở dòng PPE, vì icon mờ vẫn có thể bấm được. Request của Operator phải trả 403, sau đó theo dõi 20 giây `startedAt` và trạng thái không đổi. Request sai tên ở 015 kiểm cùng cách. Chưa đọc được trạng thái PPE thì không gửi.
- **013 bước 3 (Q124).** Vẫn tính 10 giây từ lúc chạy `docker stop` như TC. Khi Fail, thông báo có thêm giờ dịch vụ dừng hẳn (`State.FinishedAt`), để biết ca có đạt không nếu người dùng chọn tính từ mốc đó.
- **017.** Ghi StartedAt, RestartCount, pipeline và 50 mã event có sẵn trước khi nhờ gây sự cố. Dòng PPE về Running và API có `startedAt` mới trong thời gian dev cấp. RestartCount phải tăng đúng 1. Bước 4, 5, 6 chạy độc lập để một phần Fail không làm mất kết quả phần khác.
- **018.** Bỏ kiểm màu theo ngưỡng 85%. Trang phải yên và mọi request `/api` có phản hồi rồi mới kết luận không có nút xuất số liệu. Tìm cả nút chữ, liên kết, icon tải. Chữ nội dung ổ đĩa so với chữ dev cấp, thiếu thì phần này Blocked. Riêng thời hạn 30 ngày và không nhắc bản sao lưu vẫn kiểm.
- **020.** Cảnh báo tính là đã hiện khi event có trong API và có dòng ở hộp chuông. Ô GPU, ổ đĩa đọc trên web. Sau 2 phút, mọi event tên GPU hoặc ổ đĩa sinh thêm đều Fail, kể cả mức khác High. Danh sách 50 event không lùi tới event cũ thì phần đếm là Blocked.
- **Event không mang mã lượt chạy.** Cảnh báo do máy Edge tự sinh nên không gắn mã được. Test nhận bằng tên, giờ và danh sách mã event ghi trước sự cố. Không so tổng số trên chuông.

## Cần có để chạy

Các khóa đều để trống trong `.env.example`. Khóa ghi "cũ" đã có trong code từ trước nhưng chưa khai.

| Khóa | Dùng cho |
|---|---|
| `SF_EDGE_ISOLATED_CASE`, `SF_EDGE_CHECKPOINT_DIR` (cũ) | 008, 009, 010, 012, 013, 015, 017, 020 |
| `SF_EDGE_START_EN`, `SF_EDGE_STOPPED_EN`, `SF_EDGE_RESTARTING_EN`, `SF_EDGE_ONE_STOPPED_EN`, `SF_EDGE_PPE_EXIT_CODE` (cũ) | 009, 010, 012, 013, 015 |
| `SF_EDGE_PPE_RESTART_PATH`, `SF_EDGE_CONFIRM_FIELD` (cũ) | 010, 015 |
| `SF_EDGE_WRONG_NAME_STATUS` (cũ) | 015 |
| `SF_EDGE_IMPACT_<CONTAINER>`, 7 khóa (cũ) | 016 |
| `SF_EDGE_DEPLOYMENT_PURPOSE_EN`, `SF_EDGE_RAID_PURPOSE_EN` | 018 |
| `SF_EDGE_PPE_CAMERA_ID`, `SF_EDGE_SERVICE_RESTART_SECONDS`, `SF_EDGE_SERVICE_ALERT_EN` | 017 |
| `SF_EDGE_GPU_ALERT_PERCENT`, `SF_EDGE_DISK_ALERT_PERCENT`, `SF_EDGE_ALERT_SECONDS`, `SF_EDGE_SIMULATED_DISK`, `SF_EDGE_GPU_ALERT_EN`, `SF_EDGE_DISK_ALERT_EN` | 020 |

`SF_EDGE_STATUS_FIELD`, `SF_EDGE_RUNNING_VALUE` nay dùng thêm cho 009, 010, 012, 015, 017. `SF_EDGE_SSH_ALIAS` dùng cho 014, 015, 017 (đọc `docker inspect`) và nay thêm 008, 009, 012, 013, 020 (đọc giờ máy Edge).

`SF_EDGE_SERVICE_RESTART_SECONDS` là thời gian của một dịch vụ, khác `SF_EDGE_RESTART_SECONDS` là thời gian cả máy Edge ở TCCPB_014 và TCPERF.

## TC có ghi dữ liệu hoặc ảnh hưởng máy Edge

- 009, 012, 013: người thao tác dừng PPE. 009, 013 khởi động lại bằng nút trên web, 012 bằng lệnh.
- 010: khởi động lại PPE 2 lần trên web, gửi thêm 1 request phải bị từ chối. Web lỗi thì request này khởi động lại PPE thật.
- 015: 1 request sai tên phải bị từ chối, 1 lần khởi động lại PPE.
- 017: làm PPE dừng đột ngột, sinh event không xóa được.
- 020: giả lập GPU, ổ đĩa vượt ngưỡng, sinh 2 event không xóa được. Không làm đầy ổ đĩa của trại.
- 008: dev cho API Tổng quan trả 500 rồi 403, mọi người đang mở trang này đều thấy lỗi.

Cần người dùng duyệt trước lần chạy đầu.

## Lệnh chạy

```
gradlew.bat :tests:test --tests "*tests.edge*"
gradlew.bat :tests:test --tests "*EdgeAlertTest" -PincludeTags=TCEDG,manual
```

Lệnh đầu bỏ qua 017 và 020. Ca cần máy cô lập thì chạy riêng từng ca, đổi `SF_EDGE_ISOLATED_CASE` trước mỗi ca.

## Kết quả đã kiểm

| Kiểm | Kết quả |
|---|---|
| `build -x test` | Đạt |
| Bài offline toàn dự án | 222/222 đạt, gồm 35 bài của TCEDG |
| Đưa lại 11 lỗi cũ (R1–R7, R9, R10, thiếu khóa camera) rồi chạy 35 bài của TCEDG và 5 bài `SharedCamerasOfflineTest` | 12 bài Fail, 28 bài còn lại đạt. Đã trả code về `a615744` |
| Dry-run TCEDG kèm `manual` | 20 mã, không trùng |
| Dry-run toàn dự án | 692 bài, 470 mã, không trùng. 017, 020 là `manual` nên không được thu |
| `git diff --check`, `:tests:secretScan` | Đạt |
| Chạy trên web, chạy với máy Edge | Chưa chạy |

## Đã xử lý review

Review lượt 1 ở `6a8cf9f`. Code sửa ở `a615744`, riêng R6 và phần đọc dòng của R2 ở `ae13878`.

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1 | Sửa | `ServiceKeeper` nhớ các lần chạy đã bị dừng: khi có xác nhận hoặc API đã đổi (009, 012, 013, 017), ngay trước cú bấm khởi động hay Restart (009, 010, 013, 015), khi request không bị từ chối bằng 4xx (010, 015). Lúc trả lại chỉ tính là xong khi API báo đang chạy ở lần chạy khác. 008 cũng nhớ lần giả lập lỗi đã xác nhận. Bài offline: API chậm, API chuyển sang `exited`, request được nhận, request lỗi giữa chừng |
| R2 | Sửa | Trong vòng chờ, dòng dịch vụ đọc bằng `rowOrNull`, không có dòng thì trả null ngay. Vòng chờ dừng sớm vì hết giờ đọc phần tử thì `waitThrough` chờ tiếp phần còn lại, tệp xác nhận được đọc trước khi nhìn web. Áp dụng cho mọi vòng chờ của TCEDG đọc dòng dịch vụ, ô số liệu và chuông. Ô Overview và dòng dịch vụ mất khỏi trang tính là chưa thấy |
| R3 | Sửa | `ClockOffset` đo qua SSH, `OperatorStep` đổi giờ. Giờ của event (017, 020), StartedAt (015, 017) cũng so theo đồng hồ máy Edge. `.env.example` và phần này nêu điều kiện |
| R4 | Sửa | Đánh dấu yêu cầu đang treo trước khi chờ, bỏ khi có xác nhận |
| R5 | Sửa | `ServiceKeeper.sendRefused` không gửi request khi chưa đọc được trạng thái, ca Blocked. Không đọc được sau request cũng Blocked |
| R6 | Sửa | Cuộn từng nút vào giữa màn hình trước khi lấy tọa độ. `EdgeMarkupTest` có dòng ở 1500 px |
| R7 | Sửa | `AlertsSince.hasHigh` trả null khi danh sách thiếu mà chưa thấy cảnh báo, bước 6 của 017 là Blocked |
| R8 | Sửa | Cờ `simulating` chỉ bật khi thao tác đã được xác nhận hoặc ô số liệu đã đổi. Yêu cầu đã gửi mà chưa ai trả lời thì vẫn nhờ bỏ giả lập. Hai tên cảnh báo trùng nhau thì Blocked ở bước 1. Không có bài offline vì phần này nằm trong ca chạy web |
| R9 | Sửa | 009, 012 so phút trên web với giờ `FinishedAt` đã ghi, giữ nguyên đồng hồ máy Edge |
| R10 | Sửa | Kênh đỏ và xanh dương tối đa bằng 75% kênh lục. Vàng chanh, xanh ngọc, nền rất nhạt và đen đều bị loại |
| R11 | Sửa | DisplayName của 007 đổi thành "tự phục hồi trong 10 giây khi có mạng lại" |

Ngoài review: bước 3 của 015 theo dõi 20 giây như 010 bước 7, thay cho một lượt đọc ngay sau request. Bước 8 của 009 chờ PPE ở lần chạy mới.

## Web lệch TC

Lượt này chưa chạy nên chưa có lệch mới. Các điểm thấy ở lượt chạy 09/12/2026 cần xem lại đầu tiên, TC vẫn giữ Expected:

- 010 bước 1: khi đó tài khoản Farm Manager không có mục Edge Devices.
- 018 bước 5: Deployment disk hiện dấu — ở loại ổ và điểm gắn, dòng nội dung là tiếng Việt dù web ở EN.
- 008 và mọi ca dùng System Admin: TC mới có bước nhập mã MFA sau khi bấm Sign In. Code chưa có bước này vì màn nhập mã do dev cung cấp, sửa chung ở phần đăng nhập.

## Muốn reviewer soi kỹ

- `EdgeScenario.operate`, `ServiceKeeper`: còn đường nào máy Edge đã bị đổi mà ca kết thúc không nhờ trả lại không.
- `EdgeDockerReference.clockOffset`: lệnh gửi qua SSH có đúng chỉ đọc không, treo thì có tự ngắt không. Phần này chưa chạy với máy thật.
- `waitThrough`, `OperatorNote.timing`, `assertShown`: có đường nào để kết quả quá hạn thành đạt hoặc Blocked không.
- `rowActionOpensConfirmation`: đã đủ để kết luận Operator không mở được hộp chưa.
- `AlertsSince`: nhận nhầm hoặc bỏ sót event ở 017 và 020.
- Module vẫn tắt ảnh, video, trace (`captureSessionArtifacts = false`). Lý do cũ là ngăn nhật ký có thể hiện thông tin đăng nhập camera. Test không còn mở nhật ký, có thể bật lại sau lượt chạy web đầu tiên.

## Câu hỏi

| Mã | Vấn đề | Đang làm trong code |
|---|---|---|
| TCEDG_013 (Q124) | Bước 3 tính 10 giây từ lúc chạy lệnh hay từ lúc dịch vụ dừng hẳn | Từ lúc chạy lệnh, đúng TC. Fail thì thông báo có cả hai mốc |
| TCEDG_020 | "Vượt ngưỡng" có tính lúc bằng đúng ngưỡng không | Bằng ngưỡng là vượt. Đề xuất ghi vào TC |
| TCEDG_017 | TC không nêu cảnh báo phải hiện trên chuông trong bao lâu | Phải có khi hết thời gian tự khởi động lại, cộng 10 giây mở chuông. Đề xuất dùng chung `<T cảnh báo>` của TCEDG_020 |
| TCEDG_017, 020 | "Thời điểm khớp giờ đã ghi" được lệch bao nhiêu | Sớm nhất 1 phút trước giờ đã ghi, muộn nhất là hết thời gian dev cấp. Đề xuất ghi vào TC |

## Liên quan module khác

- TCSEC_002: `TokenPermissionTest.ADMIN_ONLY` coi Edge Devices là mục không dành cho Operator, ngược với TCEDG_010 bước 4. Phiên quản lý đã ghi việc này cho phiên TCSEC.
- `EdgeOperator` làm cùng việc với `OperatorWatch` của TCCPB (`sua/tccpb-tc2138`, chưa review xong). Nên gộp về `tests/support` sau khi hai nhánh review xong.
- `ClockOffset` khác `ActionTime` của TCCPB (`tests/support/ActionTime.kt`): `ClockOffset` đo độ lệch hai đồng hồ, `ActionTime` tính khoảng thời gian thao tác có thể đã xảy ra khi không đo được. Giữ cả hai. Cách gộp: chuyển `ClockOffset` sang `tests/support`, đổi giờ ghi về đồng hồ máy test trước rồi gọi `ActionTime.of` với `lead` 1 giây, khi đó `OperatorNote` bỏ được. Nơi không có SSH thì chỉ dùng `ActionTime` với `lead` 30 giây.
- `isGreen` đang để trong gói `tests.edge` vì `CssColor` chưa có. `BlockerTest.readForRestore` ghi log "Trả lại" cả khi dùng để theo dõi trong lúc chạy.
