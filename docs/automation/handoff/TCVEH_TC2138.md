# TCVEH_TC2138 — Vehicle Access Control theo Testcases 21:38 ngày 25/12/2026

Ngày: 27/12/2026 · Mốc TC: 21:38 · Dòng sheet: 435–496 (TCVEH_NNN ở dòng NNN + 434)

Nhánh `fix/tcveh-tc25` từ `integration/automation` `14eb3e2`, đã gộp `ba17d1e` ở `a6438a9`, `b8fda57` ở `28d79bb`. Đã sửa R1–R14 của review lượt 1 (`57e334f`), chờ review lượt 2. Chưa chạy trên web, chưa tích hợp.

| Commit | Nội dung |
| --- | --- |
| `b1caa1b` | 001–020 theo sheet 25/12, trước bản 21:38 |
| `7c91245` | 021–031 |
| `fca6ded` | 032–042 |
| `fe696bc` | 043–058 |
| `a6438a9` | Gộp nhánh tích hợp |
| `3d383cd` | 013–020, 028 theo bản 21:38, siết phần trả lại dữ liệu |
| `4604967` | Viết mới 059–062 |
| `52efb60`, `6302145` | Sửa sau tự rà: trả hồ sơ xe ở 046, 049, 051, chờ trang tải xong, bỏ DELETE khỏi `ConfiguredApiClient` |
| `28d79bb` | Gộp nhánh tích hợp đã có TCROLE, TCEDG, TCCAM, TCCPB |
| `b7bcf55` | R1, R4, R13, R14 |
| `ddccba6` | R2, R3, R5–R12, mốc cuối của `switchedOn` |

## Sửa theo review lượt 1

Mã lỗi theo `REVIEW_TCVEH_TC2138.md` ở `57e334f`. Không nới Expected nào.

| Mã | TC_ID | Cách sửa | Commit | Bài offline bắt lỗi cũ |
| --- | --- | --- | --- | --- |
| R4 | 058 | `assertStartStopped` đọc nút trước khi bấm, theo dõi 3 giây. Nút bấm được ở bất kỳ lúc nào trong 3 giây đó thì sau khi bấm phải có câu báo mất kết nối. Nút mờ lúc gửi request hoặc lúc trang đang tải không được tính là web chặn | `b7bcf55` | `VehicleMarkupTest`: nút mờ 1,5 giây khi gửi, nút mờ hẳn sau khi bấm, nút mờ 1 giây lúc tải, đều không có câu báo thì Fail. Nút khóa từ đầu hoặc có câu báo thì đạt. Không có nút thì Fail |
| R1 | Ca có event, 060 | Tìm dòng theo mã event ở link của dòng (`EventsPage.labelsById`, `eventLabels`). Câu lỗi không nêu tên event | `b7bcf55` | `VehicleMarkupTest`: hai event cùng tên khác mức, mã `3` với `31`, thiếu dòng, trùng dòng |
| R3 | 018, 035, 037, 041, 042, 051 | Khóa `SF_TCVEH_CREATE_VEHICLES`, kiểm ở dòng đầu của ca và lần nữa trong `registerVehicles`. Chưa bật thì Blocked khi chưa mở trang | `ddccba6` | `VehicleRulesTest`: khóa false thì Blocked và nêu tên khóa. Việc 6 ca gọi ở dòng đầu chỉ kiểm bằng đọc code, vì bài chạy thật sẽ mở web |
| R5 | 059, 060 | Sau mỗi lượt xe, nơi nào loa hoặc đèn còn bật thì có tệp `tat-den-…` nhờ tắt rồi mới phát lượt sau. Lượt dừng trước khi có ghi chép thì nhờ cả 3 nơi. Cuối ca `onTeardown` nhờ cả 3 nơi, kể cả khi ca Fail hoặc Blocked. Hết 10 phút chưa đủ xác nhận thì phần trả lại Fail và nêu vị trí | `ddccba6` | `AlarmSwitchOffTest`, `AlarmLogTest.deviceStillOnAtTheEndIsLeftOn` |
| R2 | 013 | Bước 7 hỏi người trực `cong-tu-mo = co` hoặc `khong` (`GateReport`). Có thì Fail, không trả lời thì Blocked. Bước 8–10 vẫn chạy trong cả hai trường hợp | `ddccba6` | `GateReportTest` |
| R6 | 003 | Đếm lượt của ngày mới trong API nhật ký. Box lớn hơn số lượt đó là chưa về 0, Fail. Box khác 0 nhưng không vượt số lượt mới thì Blocked, cần chạy lại lúc không có xe | `ddccba6` | `VehicleRulesTest` |
| R7 | 008 | Bước 2 kiểm dòng đang áp dụng ghi đúng số phút đọc từ API | `ddccba6` | Không có |
| R8 | 022 | `SF_TCVEH_ZONE_COLORS` phải đủ 2 màu, thiếu thì Blocked | `ddccba6` | Không có, dùng `devTexts` có số lượng như các ca khác |
| R9 | 027 | Chọn dòng có SPRAYING "N/A" | `ddccba6` | Không có |
| R10 | 043 | Bỏ điều kiện đủ 3 trạng thái ở bước 1. Trang đầu thiếu xe của trạng thái nào thì chỉ phần nhãn của trạng thái đó Blocked, bước 2, 3, 5 vẫn kiểm | `ddccba6` | Không có |
| R11 | 047 | Bước 1 Blocked khi Valid from không sau 01/01/2026, trước khi ghi. Điều kiện có trong `.env.example` | `ddccba6` | `VehicleRulesTest` |
| R12 | 041 | Trước khi bấm, log ghi biển của các dòng lỗi do test sinh. Web đăng ký nhầm thì câu lỗi nêu đúng các biển đó, không nêu biển khác | `ddccba6` | Không có |
| R13 | 038 | Kiểm "Download Template" ở ngoài hàng chip bằng `VehicleBatchPage.showsOutsideChips`. Không dùng `showsHeading` như gợi ý vì chip đầu tiên có cùng chữ, khối mất tiêu đề vẫn đạt | `b7bcf55` | `VehicleMarkupTest`: chỉ có chip thì trả false |
| R14 | 049, 051 | `lockButton` bỏ mọi nút có chữ, `title`, `aria-label` hoặc icon là xóa, cả ở phần tử con | `b7bcf55` | `VehicleMarkupTest`: 6 kiểu nút xóa, không có nút khóa thì trả null, có nút khóa thì bấm đúng nút khóa |

Reviewer nêu thêm `switchedOn` đổi `<` thành `<=` mà không bài nào bắt. `AlarmLogTest` nay có thiết bị bật đúng giây của mốc cuối (ngoài khoảng) và đúng giây của mốc đầu (trong khoảng).

Đã rà các chỗ khác tìm dòng theo biển số hoặc tên: bảng Registered Vehicles tìm theo biển, web không cho hai xe trùng biển nên không có lỗi như R1. Nhật ký tìm theo biển kèm giờ của lượt. `EventBoard` chỉ dùng mã, camera và giờ.

Phạm vi review là toàn bộ diff so với `integration/automation`, gồm cả bốn commit đầu chưa được review.

## Testcase

62 ca trên sheet, 61 ca có code. Đọc từ `tc/TCVEH.md`, 001–058 đã so khớp với lần đọc sheet trước đó.

### Việc của bản 21:38

| TC_ID | Việc | File, hàm | Trạng thái | Phần đổi |
| --- | --- | --- | --- | --- |
| 003, 013, 014, 016, 017, 018, 020, 028 | Sửa | `VehiclePassTest` | Còn tín hiệu tự động của cổng ở 013 bước 7 | Lời nhắn cho dev theo tiêu chí rửa xe mới: tuân thủ hoặc không tuân thủ rửa xung quanh xe. 014, 020 chỉ đổi chữ ở hằng dùng chung |
| 015 | Sửa | `VehiclePassTest.TCVEH_015` | Xong | Cả xe có đúng 1 kết quả rửa sơ bộ, không tách theo mặt xe (`assertSingleOutcome`) |
| 029 | Kiểm chuẩn bị | `VehicleDecisionTest.TCVEH_029` | Xong | Chỉ đổi lời bước thủ công, phần chuẩn bị giữ nguyên |
| 059 | Viết mới | `VehicleAlarmTest.TCVEH_059` | Còn bước 4, 6 | Chưa biết mở lượt xe ở màn nào thì đèn tắt. Các bước khác đủ, `manual` |
| 060 | Viết mới | `VehicleAlarmTest.TCVEH_060` | Xong | Rời cách ly sớm và event High khác, `manual` |
| 061 | Viết mới | `VehicleDecisionTest.TCVEH_061` | Xong | Không đủ điều kiện quan sát rửa xe |
| 062 | Viết mới | `VehiclePipelineTest.TCVEH_062` | Xong | Quyền đổi thời gian của Operator, Farm Manager, Pigpro |
| 054 | Không viết code | | Chờ BA | Đã chốt chưa viết |

47 ca còn lại không đổi ở bản 21:38.

### Phần của 001–058 đã sửa trước đó trên nhánh này

So với code đang ở `integration/automation`.

| TC_ID | Việc | Phần đổi |
| --- | --- | --- |
| 001, 004, 005, 010, 011, 012, 021, 031, 033, 036 | Giữ | Thân ca không đổi, chỉ chịu ảnh hưởng của hàm chung |
| 002 | Giữ | Thêm kiểm qua 00:00 lúc đang đọc |
| 003, 014, 015, 020, 028 | Giữ kịch bản | Phần đổi chính ở bảng trên, ngoài ra chỉnh thông báo và số dòng đọc API theo Data input |
| 006, 007 | Sửa | Thời gian khử trùng nhập bằng phút, API đọc bằng giây |
| 008 | Sửa | Đọc thời gian cách ly bằng giây |
| 009 | Sửa | Camera chưa vẽ vùng vẫn bật được, xét toàn khung hình |
| 013, 016, 017, 018 | Sửa | Bỏ nhãn "Whitelisted", "Not Whitelisted". Thêm cột thời gian cách ly |
| 019 | Sửa | Bước 3 là Denied với lý do hết hạn, không còn nhãn đỏ |
| 022 | Sửa | 4 loại vùng, X không lưu |
| 023, 024 | Sửa | Loại vùng mới. Operator không lưu được thời gian |
| 025, 026, 027, 030 | Sửa | Nhật ký không có Export, bộ lọc, nút tải. Thêm cột cách ly, lượt "Unknown" |
| 029 | Thay | Trước là Export nhật ký, nay là lượt biển không đọc được |
| 032, 034, 035, 037 | Sửa | Bỏ ô chính sách ra vào. Hai ô ngày không cần nhập |
| 038–042 | Sửa | File mẫu 9 cột. 040, 041 dùng tệp 10 dòng, 6 dòng Ready |
| 043, 044, 050 | Sửa | 11 cột, chỉ lọc trạng thái, không có Export |
| 045 | Sửa | Thêm API xóa xe bị từ chối |
| 046 | Giữ | Thêm bước trả tên tài xế khi web lưu nhầm |
| 047 | Sửa | Valid to để trống vẫn lưu được |
| 048 | Thay | Trước là Export danh sách xe, nay là tệp quá 500 dòng, 500 MB, trùng biển |
| 049 | Thay | Trước là Operator sửa được xe, nay Operator chỉ xem |
| 051 | Thay | Trước là màn điện thoại, nay là xe đã khóa hồ sơ |
| 052 | Thay | Trước là màn điện thoại, nay là đếm đúng 10 lượt mỗi nhóm |
| 053, 055–058 | Viết mới | Kịch bản mới của sheet 25/12 |

Biển số và tên tài xế trong Data input đọc từ `.env`, không còn trong code. Mọi ca TCVEH không lưu trace, ảnh, video vì trang có biển số, tên và hình xe thật.

## Phần dùng chung đã sửa

| File | Thay đổi | Ảnh hưởng |
| --- | --- | --- |
| `PanelPage.withoutValue` | Hàm mới, lỗi khi điền không kèm giá trị đã điền | Các trang xe |
| `AccessTestSupport.confirm` | Thêm tham số `timeout`, mặc định như cũ | Không đổi nơi gọi khác |
| `VehicleFixtures.find` | Thông báo không nêu biển số | TCROLE_010, TCNAV_013 cũng dùng, hành vi không đổi |
| `AlarmLog` | Thêm `switchedOn`, `litThrough`, `leftOn`. `plain` từ private thành internal | TCEVT, TCINS không đổi |
| `InstallationCheckpoints.Request.answer` | Hàm mới, tách từ `AlarmLog.read` để `GateReport` dùng chung | `AlarmLog.read` giữ hành vi |
| `EventsPage.labelsById` | Hàm mới. Thân `labels` tách ra `labelsIn` | `labels` giữ hành vi |
| `SampleFiles` | Thêm `heavyXlsx`, tách phần ghi xlsx | Tệp xlsx cũ giữ nội dung |
| `SharedCameras.ID_LIST_KEYS` | Đủ 6 khóa camera của TCVEH: `SF_TCVEH_SETUP_CAMERAS`, `GATE`, `MULTI`, `FLOW`, `TST`, `EXIT` | Ca thử xóa camera nhận ra các camera này đang dùng |

`VehiclePassSupport.pauseUntil` giống hàm riêng của `EventsTestSupport`. Muốn gộp thì chuyển lên `BlockerTest` ở lượt sửa phần dùng chung.

6 khóa camera ở trên giữ nhiều id cách nhau bằng `|` nên được so theo từng id. TCVEH không có khóa nào giữ tên camera: `*_ZONE` là tên khu vực, `SF_TCVEH_CSV_GATE` là tên cổng, không cần thêm vào nhóm so theo tên. `SharedCamerasOfflineTest` kiểm mọi khóa camera trong `.env.example`, thêm khóa mới mà quên khai thì bài này Fail.

Hàm chung của nhánh tích hợp:

| Hàm | TCVEH | Lý do |
| --- | --- | --- |
| `cameraReconnectLimit`, `CAMERA_OFFLINE_LIMIT` | Dùng ở 058 | Thay cho phần đọc khóa và số 60 giây tự viết |
| `CameraRecovery.verify` | Không dùng | Hàm này ngắt rồi nối lại liền một mạch, 058 cần kiểm bước 3–5 khi camera còn mất kết nối |
| `restoreState` | Không dùng | TCVEH theo dõi thêm một khoảng (`stays`) khi chưa biết lệnh trước đã xong chưa, và chờ tới hết thời gian khởi động pipeline |
| `settled` | Không dùng | `eventBoard` đọc 3 API mỗi giây và có hai lý do Blocked khác nhau |
| `ActionTime` | Không dùng | Các mốc giờ của TCVEH do người tại chỗ ghi hoặc là chính kết quả cần đo |
| `OperatorWatch` | Không dùng | Hàm này chờ một giờ thao tác và đọc web trong lúc chờ. Câu trả lời ở 013 là có hoặc không, `follow` không đọc được. Phần nhờ tắt đèn chờ chung một hạn cho 3 nơi và chạy trong teardown nên không được phụ thuộc trang còn mở. 058 chờ bằng `AccessTestSupport.confirm`, tệp đến muộn hơn 60 giây thì phần đo thời hạn Blocked, không đạt sai |
| `ClockOffset`, `EdgeOperator` | Không dùng | Đo đồng hồ Edge qua ssh, TCVEH không vào Edge |

TCDASH_040 chờ nhánh này, dùng lại `WASHED`, `NOT_WASHED` và cách phát lượt trong `VehiclePassSupport`.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCVEH
gradlew.bat :tests:test -PincludeTags=TCVEH,manual --tests "*VehicleAlarmTest"
gradlew.bat :tests:test --tests "*AlarmLogTest" --tests "*EventBoardTest" --tests "*ObserverTableTest" --tests "*VehicleSpecTest" --tests "*VehicleMarkupTest" --tests "*VehicleRulesTest" --tests "*GateReportTest" --tests "*AlarmSwitchOffTest"
```

016, 020 và `VehicleAlarmTest` chạy riêng. Ca đổi pipeline, thời gian, vùng không chạy cùng TCCAM, TCWALL, TCEVT, TCDASH.

## Còn thiếu để chạy

Thiếu khóa thì ca Blocked và nêu tên khóa. Ý nghĩa từng khóa ghi trong `.env.example`.

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 003, 013–020, 028, 029, 051–053, 055–057, 059–061 | `SF_TCVEH_DEV_READY`, `SF_TCVEH_CHECKPOINT_DIR` | Dev phát lượt xe, thư mục tệp ready và confirmed |
| 018, 035, 037, 041, 042, 051 | `SF_TCVEH_CREATE_VEHICLES` | `true` khi được để lại xe trên web |
| Ca có lượt xe | `SF_TCVEH_FLOW_*`, `SF_TCVEH_FLOW_PLATE`, `SF_TCVEH_DRIVER` | Khu vực đủ 3 bước đang chạy, xe tải Active và tên tài xế |
| Ca có lượt xe | `SF_TCVEH_EN_OUTCOMES`, `SF_TCVEH_EN_REASONS`, `SF_TCVEH_LOG_FIELDS`, `SF_TCVEH_LOG_VALUES` | Chữ kết quả, 10 lý do Decision, tên trường và giá trị trên API |
| 006–009, 011, 012, 019, 021–024, 031, 051, 058, 062 | `SF_TCVEH_GATE_*` | Khu vực 3 camera, camera cuối chưa vẽ vùng, pipeline chưa chạy |
| 009 | `SF_TCVEH_API_ZONE_SCOPE`, `SF_TCVEH_FULL_FRAME_MARK` | Cách biết dịch vụ đang xét toàn khung hình |
| 009, 010, 019, 023, 024, 051, 058 | `SF_TCVEH_START_SECONDS` | Thời gian khởi động pipeline tối đa |
| 022, 023, 024 | `SF_TCVEH_API_SAVE_ZONES`, `SF_TCVEH_EN_ZONE_TYPES`, `SF_TCVEH_ZONE_COLORS` (022) | Request lưu vùng, tên và màu loại vùng |
| 024, 058 | `SF_TCVEH_API_START`, `SF_TCVEH_API_SAVE_DISINFECTION` (024) | Request bật pipeline, lưu thời gian khử trùng |
| 024, 029, 030, 037, 042, 049 | `SF_TCUSER_API_PERMISSIONS` | Khóa API của 11 chức năng, để kiểm quyền mặc định của Operator |
| 062 | `SF_TCUSER_API_PERMISSIONS`, `SF_TCUSER_API_USER_LEVELS`, `SF_TCVEH_API_SAVE_ISOLATION` | Quyền của 4 nhóm, request lưu thời gian cách ly |
| 008, 057, 059, 060, 062 | `SF_TCVEH_API_ISOLATION`, `SF_TCVEH_ISOLATION_FIELD`, `SF_TCVEH_ISOLATION_DEFAULT_MINUTES` | Đọc thời gian cách ly, giá trị mặc định |
| 029 | `SF_TCVEH_EN_EVENT_REVIEW` | Nhãn ô lý do, ô biển số, nút lưu ở chi tiết event |
| 040, 041, 044, 046, 049 | `SF_TCVEH_FLEET_PLATE`, `SF_TCVEH_FLEET_DRIVER` | Xe có "51D" của CP Logistics, Active |
| 041, 042 | `SF_TCVEH_CSV_GATE`, `SF_TCVEH_DRIVER` | Tên cổng, tên tài xế trong tệp đăng ký |
| 045 | `SF_TCVEH_API_DELETE`, `SF_TCVEH_DELETE_STATUS`, `SF_TCVEH_DELETE_PLATE`, `SF_TCVEH_DELETE_DISPOSABLE`, `SF_CAM_QA_ORIGIN` | Một xe Disabled dùng riêng, dev xác nhận mất cũng không ảnh hưởng |
| 047, 019 | `SF_TCVEH_EXPIRED_PLATE` | Xe hết hạn, Valid from sau 01/01/2026. 047 làm xe này thành Active nên chạy 019 trước |
| 048 | `SF_TCVEH_EN_OVER_ROWS`, `SF_TCVEH_EN_OVER_SIZE` | Câu báo quá 500 dòng, quá 500 MB. Máy chạy cần trống khoảng 510 MB |
| 049 | `SF_TCVEH_API_EDIT_NOTE` | Request sửa Note |
| 051 | `SF_TCVEH_LOG_LOCKED_REASON`, `SF_TCVEH_EN_LOCK_CONFIRM` | Lý do hồ sơ đã khóa trên API, chữ nút xác nhận nếu web có hộp |
| 053, 061 | `SF_TCVEH_EN_UNDETERMINED`, `SF_TCVEH_LOG_UNDETERMINED`, `SF_DASH_BIOSECURITY_EN` (061) | Chữ và giá trị "không xác định", nhãn ô vi phạm ở Dashboard |
| 055 | `SF_TCVEH_LOG_MARKS`, `SF_TCVEH_OBSERVER_FILE`, `SF_TCVEH_LOG_SPRAY_SECONDS`, `SF_TCVEH_LOG_ISOLATION_SECONDS` | 8 trường mốc giờ, bảng ghi của người xem video |
| 058 | `SF_CAMERA_RECONNECT_SECONDS`, `SF_TCVEH_EN_CAMERA_LOST`, `SF_TCVEH_API_START_REFUSAL` | Người ngắt và nối camera, câu báo mất kết nối, mã từ chối |
| 059, 060 | `SF_TCVEH_TST_*`, `SF_TCVEH_EXIT_*` | Khu vực xe ở Tiền sát trùng và Cổng bảo vệ, loa và đèn thật, 3 người quan sát |
| 060 | `SF_MQTT_HOST`, `SF_CAMERA_ID`, `SF_TCVEH_EN_LEFT_EARLY` | Gửi event High, nội dung event khi xe rời sớm |

Các chữ EN, VI khác thiếu thì ca vẫn kiểm phần còn lại rồi kết thúc Blocked.

## TC có ghi dữ liệu lên web hoặc bật loa, đèn thật

Hỏi người dùng trước lần chạy đầu của mọi ca trong bảng.

| TC_ID | Thao tác | Trả lại, phần để lại |
| --- | --- | --- |
| 003, 013–020, 028, 029, 051–053, 055–057, 059–061 | Dev phát lượt xe | Lượt, ảnh, event ở lại nhật ký. 052 cần 30 lượt xe và 10 lượt người đi bộ |
| 059, 060 | Bật loa, đèn thật ở Tiền sát trùng, Cổng bảo vệ, phòng bảo vệ | Sau mỗi lượt và cuối ca có tệp `tat-den-…` nhờ người tại chỗ tắt, chờ xác nhận tối đa 10 phút |
| 060 | Publish 1 event High `TCVEH loa den <mã chạy>` | Event ở lại web |
| 018, 035, 037 | Đăng ký 1 xe mỗi ca, cần `SF_TCVEH_CREATE_VEHICLES=true` | Xe không xóa được trên web, biển số có trong log của lượt chạy |
| 041, 042 | Đăng ký 6 xe, 2 xe, cần khóa trên | Như trên |
| 051 | Đăng ký 1 xe, khóa, mở, khóa lại, cần khóa trên | Xe ở lại, trạng thái Disabled, kể cả khi ca Fail |
| Cả 6 ca trên | | Một lượt chạy đủ để lại 12 xe |
| 029 | Lưu lý do và biển số vào event | Ở lại event |
| 045 | Gửi 1 lệnh xóa thật vào xe dùng riêng | Web lỗi thì xe mất thật |
| 046 | Nhập tên tài xế rồi Cancel, X | Web lưu nhầm thì trả tên cũ |
| 047 | Sửa Valid to của xe hết hạn | Thử trả ngày cũ, web không cho thì log nêu cần xe khác |
| 049 | Bấm nút khóa đang mờ, gửi request sửa Note bằng Operator | Web lỡ nhận thì mở khóa, trả Note |
| 006, 008, 057, 059, 060, 062 | Đổi thời gian khử trùng, cách ly | Trả giá trị cũ, đọc lại API |
| 007 | Thử lưu giá trị sai | Web lỡ lưu thì trả giá trị cũ |
| 009, 010, 019, 023, 051, 058 | Bật pipeline | Tắt lại, theo dõi hết thời gian khởi động |
| 023 | Lưu vùng của camera | Trả vùng cũ qua API |
| 022 | Vẽ vùng rồi Cancel, X | Web lưu nhầm thì trả vùng cũ |
| 024, 062 | Gửi request bật pipeline, lưu thời gian, lưu vùng bằng Operator | Web lỡ nhận thì trả lại |
| 058 | Ngắt mạng camera đầu của khu vực GATE | Yêu cầu nối lại, kể cả khi ca Fail |
| 020 | Bấm chuông | Event của tài khoản thành đã đọc |

## Web lệch TC

Chưa chạy web với code mới nên chưa có lệch nào được xác nhận. Danh sách gap ngày 25/11 cho thấy các ca sau có thể Fail, giữ Expected theo TC:

- Cách ly và rửa sơ bộ chưa có trên web: 008, 013, 015–018, 020, 028, 053, 055–057, 059–062.
- Export, bộ lọc, chính sách ra vào còn trên web: 025, 030, 032, 035, 038–044, 050.
- Camera chưa vẽ vùng còn bị chặn: 009. Thời gian khử trùng còn nhập bằng giây: 006, 007.
- Thao tác xóa xe còn trên web: 045, 049.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Bài offline | 51 lớp, 342/342 Pass, chạy ba đợt (140, 90, 112) |
| Đổi sai có chủ đích | Đổi lại cách cũ hoặc đổi dấu so sánh ở `lockButton`, `labelsById`, `showsOutsideChips`, `assertStartStopped`, `boxesNotReset`, `switchedOn`: bài offline đều Fail. Đã trả code về |
| Dry-run TCVEH, kể cả `manual` | 61 ca, đủ mã của `tc/TCVEH.md` trừ 054, không dư, không trùng. Tên hàm, tag, tiền tố DisplayName, Scenario Type khớp |
| Dry-run toàn dự án | 817 bài, 475 mã, không trùng (nền `b8fda57` 784 bài, 468 mã; thêm 7 mã mặc định, 2 mã `manual` không tính) |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

Chưa có bằng chứng chạy thật. Bài offline mới: `ObserverTableTest` 3 bài, `VehicleSpecTest` 2 bài, `AlarmLogTest` thêm 3, `TableFileTest` thêm 1. Từ lượt sửa review: `VehicleMarkupTest` 9 bài, `VehicleRulesTest` 3, `GateReportTest` 3, `AlarmSwitchOffTest` 2.

## Câu hỏi

Mới, chưa có trong danh sách chờ:

| TC_ID | Vướng | Đề xuất | Cách đang làm |
| --- | --- | --- | --- |
| 013 | Bước 7 chưa có tín hiệu cho biết cổng vật lý vừa mở | Dev cấp trạng thái cổng qua API hoặc log | Người trực cổng ghi có hoặc không, đang chờ dev |
| 059, 060 | 009 bước 6 đòi ô "Zone" khóa khi pipeline chạy, còn 059, 060 cần hai khu vực cùng chạy và đổi được thời gian của từng nơi | Ô "Zone" vẫn chọn được khi khu vực khác đang chạy, hoặc TC ghi đặt thời gian trước khi bật pipeline | Không chọn được khu vực thì Blocked ở bước 1 |

Đã nêu ở các lượt trước, chưa có câu trả lời:

| TC_ID | Vướng | Đề xuất |
| --- | --- | --- |
| 059 | Bước 4, 6 chưa ghi mở lượt xe ở màn nào thì đèn tắt | Dev xác nhận màn và thao tác |
| 019, 051 | Pre-condition ghi pipeline vừa chưa chạy vừa đang chạy | Giữ "chưa chạy", ca tự bật rồi tắt |
| 037 | Data input thiếu Vendor | "An Phát" |
| 013, 014, 053–057 | "Vùng phun thuốc" khác "vùng khử trùng" ở 022, 023 | Dùng "vùng khử trùng" |
| 001, 002 | Nhãn box "(in the loaded log)" trái với cách đếm không theo nhật ký đang tải | Bỏ cụm này |
| 014, 026 | "45s" khác dạng "<m>m <ss>s" | 026 nhận thêm "<ss>s", code đang nhận cả hai |
| 045 | Bước 4 gửi lệnh xóa thật | Dev cấp một xe dùng riêng |
| 052 | Badge không có sai số, một nhóm dài hơn 10 phút | Giữ đúng +10, chờ xác nhận tối đa 40 phút |

## Khi gộp

TCROLE, TCEDG, TCCAM, TCCPB đã có trong nhánh này từ `28d79bb`.

- **TCFACE**: đang chép đúng `PanelPage.withoutValue`, hàm này giữ nguyên tên, chữ ký và vị trí.
- **`tcppe`** (`30a0dd7`): gộp thử trước `28d79bb` bằng `git merge-tree` thấy xung đột ở `VehicleLogSpec`, `VehiclePassSupport`, `VehicleTestSupport`, `Markup`, `FacePlacementZonePage`, `.env.example`. Ba file xe đã đổi nhiều ở nhánh này: `Outcome`, `Reason` thêm giá trị, `keepDuration`, `showZone`, `requireVehicle` đổi tham số.
- **TCDASH_040**: viết sau khi nhánh này vào nền.

## Muốn reviewer soi kỹ

- `VehicleAlarmTest`: loa hoặc đèn bật trước giây thứ 55 là Fail, giây 55–60 coi là lệch đồng hồ vì TC chỉ quan sát tới giây thứ 55. Thiết bị đã bật từ trước lượt là Blocked. Event khác làm phòng bảo vệ báo thì phần đó Blocked.
- `VehicleAlarmTest` bước 4, 6 của 059 ghi Blocked, các bước khác vẫn chạy và vẫn Fail nếu sai.
- `stays`, `returned`, `keepDuration`, `keepStopped`: phần trả lại đọc API trong một khoảng thời gian, chưa đọc được thì vẫn trả.
- `foreignEvents`, `BoxCounts`, `assertBoxesKept`: box đổi mà có event hay lượt khác thì Blocked, không có thì Fail.
- 015: `assertSingleOutcome` đếm số dòng trùng nguyên văn chữ kết quả trong thẻ rửa sơ bộ.
- 058: mã và chữ từ chối so với `SF_TCVEH_API_START_REFUSAL`, camera nối lại được đo theo `SF_CAMERA_RECONNECT_SECONDS`.
- 062: gõ giá trị khác vào ô trước khi kết luận nút khóa, vì nút lưu mờ khi giá trị chưa đổi. Bốn phần sau bước 2 chạy độc lập để lỗi của vai này không che vai kia.
- Locator của trang xe chưa khảo sát trên web, xem lại đầu tiên khi chạy thật: nút khóa hồ sơ, khối nhập biển ở chi tiết event, ô thời gian cách ly.
