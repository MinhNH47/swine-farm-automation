# TCEVT_TC2138 — AI Events theo Testcases 21:38 ngày 25/12/2026

Ngày: 26/12/2026 (lượt 3, sau review lượt 2) · Bản TC: `tc/TCEVT.md`, mốc 21:38, khớp sheet 557/557 · Dòng sheet: 185–222

Nhánh `sua/tcevt-tc2138` từ `6f9678d`, code `b0c2e4d`. Lượt 1 là `428fbeb`, lượt 2 là `b4e1d03`. Đã gộp `integration/automation` (`a61dbeb`, có TCNAV) ở `0a8066d`. Chưa chạy trên web, chưa gửi request nào tới QA.

## Testcase

38 mã, TCEVT_001 (dòng 185) tới TCEVT_038 (dòng 222). Dry-run thu đủ 38 mã, không thiếu, dư hay trùng. DisplayName khớp cột E của cả 38 ca, tag khớp Scenario Type.

| TC_ID | Việc | File, hàm | Trạng thái | Còn thiếu để chạy hết |
|---|---|---|---|---|
| 001 | Sửa | `EventsListTest.TCEVT_001` | Đã sửa | Nhãn EN và tên trường 3 box đầu |
| 002 | Sửa | `EventsListTest.TCEVT_002` | Đã sửa | Nhãn VI 3 box đầu |
| 003 | Sửa, viết lại luồng | `EventsListTest.TCEVT_003` | Đã sửa | Nguồn event cô lập, tên trường 3 box đầu, chạy sau 01:00 |
| 004 | Sửa, viết lại công thức | `EventsListTest.TCEVT_004` | Đã sửa | Nguồn event cô lập, tham số lọc theo ngày của API |
| 005 | Sửa | `EventsListTest.TCEVT_005` | Đã sửa | |
| 006–012 | Không đổi | `EventsListTest` | Không sửa | Như bàn giao cũ |
| 013 | Sửa | `EventsActionsTest.TCEVT_013` | Đã sửa, bước 8 theo đề xuất | Nguồn event cô lập, chốt câu hỏi 1 |
| 014, 015, 017–019 | Không đổi | `EventsActionsTest` | Không sửa | Như bàn giao cũ |
| 016 | Sửa | `EventsActionsTest.TCEVT_016` | Đã sửa | Nguồn event cô lập |
| 020 | Sửa | `EventsActionsTest.TCEVT_020` | Đã sửa | Nguồn event cô lập |
| 021 | Sửa | `EventsActionsTest.TCEVT_021` | Đã sửa | |
| 022 | Sửa | `EventsActionsTest.TCEVT_022` | Đã sửa | Môi trường rỗng, nhãn và tên trường 3 box đầu |
| 023 | Sửa | `EventDetailTest.TCEVT_023` | Đã sửa | 2 nhãn phần phân tích AI |
| 024, 025, 028, 030, 031 | Không đổi | `EventDetailTest` | Không sửa | Như bàn giao cũ |
| 026 | Kiểm chuẩn bị | `EventDetailTest.TCEVT_026` | Thêm kiểm mẫu đủ 4 loại sự kiện, tag `real-data`. Ngưỡng P95 3 giây và 5 giây giữ nguyên theo TC | Mẫu 100 event AI thật, `eventType` của 4 loại |
| 027 | Sửa | `EventDetailTest.TCEVT_027` | Đã sửa, vẫn `partial`, thêm `real-data` | Event có clip thật. Giờ in trên hình chưa đọc được, mới so giờ lớp phủ |
| 029 | Sửa | `EventDetailTest.TCEVT_029` | Đã sửa | Nguồn event cô lập |
| 032 | Gỡ ca mobile cũ, viết mới | `EventAlarmTest.TCEVT_032` | Đã viết, `manual` | Camera test, người rút dây, người quan sát |
| 033 | Gỡ ca mobile cũ, viết mới | `EventAlarmTest.TCEVT_033` | Đã viết, `manual` | Người quan sát, nguồn event cô lập |
| 034 | Sửa | `EventDetailTest.TCEVT_034` | Đã sửa | Fixture 179 và 181 ngày, chữ báo hết bằng chứng |
| 035 | Viết mới | `EventSituationTest.TCEVT_035` | Đã viết, `manual`, `real-data` | Dev phát 12 tình huống mẫu |
| 036 | Viết mới | `EventAlarmTest.TCEVT_036` | Đã viết, `manual` | Người quan sát, nguồn event cô lập |
| 037 | Viết mới | `EventAlarmTest.TCEVT_037` | Đã viết, `manual` | Người quan sát, nguồn event cô lập |
| 038 | Viết mới | `EventDetailTest.TCEVT_038` | Đã viết | 2 chữ báo lỗi khi không lưu được |

Tổng: gỡ 2, đổi mã 0, sửa 14, kiểm chuẩn bị 1, đổi riêng tiêu đề 0, viết mới 6, không đổi 17, chưa làm 0.

## File đã thêm hoặc sửa

- `tests/events/EventsTestSupport.kt`: kế thừa `BlockerTest`. Thêm phần đếm "hôm nay" (`closedToday`, `filteredToday`, `watchRate`, `rateMoves`, `assertHolds`, `todayFields`, `apiRate`) và phần phối hợp người thao tác (`handOver`, `awaitOperator`, `operatorDone`, `pauseUntil`).
- `tests/events/EventsListTest.kt`, `EventsActionsTest.kt`, `EventDetailTest.kt`: các ca ở bảng trên.
- `tests/events/EventAlarmTest.kt`, `EventSituationTest.kt`: ca mới 032, 033, 035, 036, 037.
- `tests/events/EventsMobileTest.kt`: xóa.
- `tests/events/EventMarkupTest.kt`, `tests/support/EventMarkup.kt`: 10 bài offline cho hàm page object mới. Context ngắt mạng, request được trả tại chỗ.
- `tests/support/AlarmLog.kt`, `AlarmLogTest.kt`: đọc kết quả quan sát loa, đèn, 13 bài offline.
- `tests/support/ClosedToday.kt`, `ClosedTodayTest.kt`: công thức tỷ lệ, đếm theo ngày Việt Nam, bỏ mức Low, `rateProblem` theo dõi box quanh lần đổi Status cuối, 5 bài offline.
- `pages/events/EventsPage.kt`: thêm `actionIconClasses`, `controls`, `alarmControls`, `closeNotices`, mở `RATE_VI`. Bỏ `summaryLabelsFit`, `tapResolved`, `tapEventCode`.
- `pages/events/EventDetailPage.kt`: thêm `confidenceVisible`, `downloadControlVisible`, `evidenceShows`, `setSavesBlocked`, `successVisible`, `observeSave`. Bỏ `contentFitsViewport`, `textDoesNotOverlap`.
- `pages/events/EventSourceLogPage.kt`: đọc 3 bảng nhật ký của TCEVT_035 theo tên cột, dùng lại `AccessLogPage`.
- `pages/common/BellPanel.kt` (dùng chung): thêm `eventDotColor(id)`. `dotColor(title)` giữ nguyên hành vi, chỉ tách phần tìm chấm ra hàm private.
- `api/spec/EventResponseSpec.kt`: thêm `integers`. `api/client/EventApiClient.kt`: bỏ tham số `filters` của `summary`, không nơi gọi nào khác truyền tham số này. `api/client/EventEvidenceClient.kt`: dùng HTTP/1.1 khi web là `http`.
- `.env.example`: khóa mới ở mục dưới.

## Cách kiểm các điểm đổi chính

- **Box theo ngày.** Ba box đầu so mức tăng theo event của lượt, đọc từ web. "Hôm nay" theo giờ Việt Nam. Qua 00:00 trong lúc chạy thì Blocked, cần chạy lại.
- **False Positive Rate.** Công thức tính từ số Resolved và False Positive hôm nay, đếm trên toàn danh sách API nên không cần tham số lọc ngày. API trả thêm event mức Low thì ghi log và không tính, vì web không hiện mức này. TCEVT_004 còn so thêm với 2 request lọc từ 00:00 khi có `SF_TCEVT_TODAY_QUERY`. Trước lần đổi Status cuối, box phải đang đúng tỷ lệ tính tới lúc đó, chờ tối đa 5 giây. Sau lần đổi cuối, box phải thành tỷ lệ mới trong 5 giây. Box đứng yên thì Fail ở một trong hai chỗ. Hai tỷ lệ trùng nhau thì giá trị vẫn được so, riêng phần "box đổi" là Blocked. Áp dụng cho 004, 013, 016, 029.
- **TCEVT_029.** Từ bước 3, tab 1 đã có thể hiện Resolved và đúng tỷ lệ cuối. Test chuyển sang tab 1 sau bước 5, chờ dòng thành False Positive và box theo kịp, rồi mới bấm lại Resolve ở tab 2. Hạn 5 giây của bước 7 tính từ lần bấm này.
- **TCEVT_003 bước 7.** Mọi event hôm nay đều khớp bộ lọc thì box tính theo bộ lọc cũng ra số cũ, nên phần này là Blocked.
- **TCEVT_013 bước 8.** Đọc `newEvents` trước bước 5, sau bước 6 so giảm 2. Xem câu hỏi 1.
- **Loa, đèn.** Người quan sát ghi giờ bật và tắt của từng thiết bị vào tệp confirmed, ví dụ `loa = 21:14:32.4 -> 21:14:36.5` và `den = 21:14:33 -> 21:15:50`. Loa phải có phần mười giây kể cả số 0, ghi `21:14:32 -> 21:14:36` thì tệp không được nhận và log báo ghi lại. Đèn ghi tới giây. Test so loa phát, đèn sáng trong 5 giây, loa phát đúng 1 lần dài 3 đến 5 giây, đèn sáng tới lúc web mở hoặc xử lý event rồi tắt trong 10 giây. Thiết bị đã bật từ trước lượt thì Blocked, cần quan sát lại.
- **TCEVT_033 bước 2.** Lúc đèn đang tắt, test đọc tên các nút ở header, hộp chuông, Dashboard, AI Events. Lúc đèn sáng đọc lại, có nút mới là Fail kèm tên nút. Trước mỗi lần đọc, test chờ API yên 1 giây. Số trên chuông, ngày giờ, mã event không tính là nút mới. Nút có chữ hoặc icon về loa, đèn thì Fail dù đã có sẵn từ lúc đèn tắt. Nút có giờ `hh:mm:ss` hoặc ngày `dd/mm/yyyy` là dòng event, chỉ xét phần nút mới. Riêng nút có mã event của lượt thì bỏ mã đi rồi xét chữ còn lại, dù nút có giờ. Đọc đủ các nơi rồi mới so.
- **Thông báo nổi ở TCEVT_033.** Nút Close, Dismiss, Đóng, × hoặc chỉ có icon `lucide-x` nằm trong thông báo thì không tính là nút mới. Test bấm đóng, chờ thêm 11 giây rồi mới mở event ở bước 3. Nút đó làm đèn tắt thì ca Fail vì đèn tắt trước lúc mở event. Mọi nút mới khác, kể cả trong cùng thông báo, vẫn Fail.
- **TCEVT_032.** API phải báo camera mất kết nối sau khi rút dây, vẫn Online thì Fail ở bước 1. Nhận tệp cắm lại dây muộn hơn 60 giây kể từ lúc cắm mà camera đã Online thì bước 6 là Blocked, camera chưa Online thì Fail.
- **TCEVT_037.** Event 2 publish khi event 1 đã vào API. Có `SF_TCEVT_SIREN_DELAY_SECONDS` thì chờ thêm tới lúc loa chắc chắn đang phát. Số này lấy ở dòng log "Loa phát sau ... giây" của TCEVT_036. Nếu giờ publish không nằm trong khoảng loa phát thì Blocked và nêu số giây cần khai.
- **TCEVT_038.** Trước mỗi lần lưu, chờ chữ báo của lần lưu trước tắt trong 5 giây, chưa tắt thì phần đó là Blocked. Chặn mọi request khác GET tới `/api/events/`. Phải có request bị chặn, web không báo thành công, Status và ghi chú giữ nguyên. Thiếu chữ lỗi thì các phần này vẫn kiểm, ca kết thúc Blocked.

## Cần có để chạy

Khóa mới trong `.env.example`, đều để trống:

| Khóa | Dùng cho |
|---|---|
| `SF_TCEVT_BOXES_EN`, `SF_TCEVT_BOXES_VI` | 001, 002, 022: nhãn 3 box đầu, cách nhau bằng `\|` |
| `SF_TCEVT_SUMMARY_FIELDS` | 001, 003, 022: tên 3 trường trong `GET /api/events/summary` |
| `SF_TCEVT_TODAY_QUERY` | 004: tham số lọc từ 00:00 của `GET /api/events` |
| `SF_TCEVT_AI_TYPE_LABEL`, `SF_TCEVT_AI_OBJECT_LABEL` | 023 |
| `SF_TCEVT_AI_SAMPLE_TYPES` | 026: `eventType` của 4 loại sự kiện |
| `SF_TCEVT_RETENTION_DATE`, `SF_TCEVT_179_*`, `SF_TCEVT_181_*`, `SF_TCEVT_IMAGE_FIELD`, `SF_TCEVT_EVIDENCE_GONE_TEXT` | 034. Chỉ khóa cuối là mới, các khóa kia trước đây dùng mà chưa khai |
| `SF_TCEVT_CHECKPOINTS` | 032, 033, 035, 036, 037: thư mục tệp ready/confirmed |
| `SF_TCEVT_SIREN_DELAY_SECONDS` | 037: độ trễ của loa, không khai vẫn chạy được |
| `SF_TCEVT_SAVE_ERRORS_EN` | 038: chữ lỗi khi đổi Status, khi lưu ghi chú |

Khóa `SF_TCEVT_AI_CONFIDENCE_LABEL` không còn dùng vì TC mới không hiện độ tin cậy.

Điều kiện khác: broker nhận kết nối từ máy test, `SF_TCEVT_ISOLATED_FEED=true` cho 003, 004, 013, 015, 016, 020, 029, 032, 033, 035, 036, 037. TCEVT_032 rút dây camera `SF_TEST_CAMERA_ID`, TCEVT_035 ngắt 1 camera ở tình huống 3. Cả hai luôn yêu cầu nối lại, kể cả khi ca lỗi giữa chừng. TCEVT_035 chờ tệp `noi-lai-camera.confirmed`, quá 10 phút thì Fail ở phần trả lại môi trường.

## TC có ghi dữ liệu lên web

- Publish event qua MQTT: 001, 003, 004, 005, 007, 008, 011–016, 020, 021, 023, 024, 025, 028, 029, 030, 033, 036, 037, 038. Event không có API xóa nên còn lại trên web, phân biệt bằng mã chạy.
- Đổi Status của event thuộc lượt: 003, 004, 005, 013, 014, 016, 021, 028, 029, 030, 033, 038. Lưu ghi chú: 030, 038.
- TCEVT_018 gửi POST tạo event để kiểm bị từ chối.
- 033, 036, 037 làm loa, đèn thật ở phòng bảo vệ hoạt động. 032 làm mất kết nối một camera. 035 sinh event, lượt ra vào và phiên đếm từ video mẫu.

Cần người dùng duyệt trước lần chạy đầu.

## Lệnh chạy

```
gradlew.bat :tests:test --tests "*tests.events*"
gradlew.bat :tests:test --tests "*EventAlarmTest" --tests "*EventSituationTest" -PincludeTags=TCEVT,manual
```

Lệnh đầu bỏ qua 5 ca `manual`.

## Kết quả đã kiểm

| Kiểm | Kết quả |
|---|---|
| `build -x test` | Đạt |
| Bài offline toàn dự án | 115/115 đạt, gồm 28 bài của TCEVT. Lượt chạy trước đó 114/115: `LanguageMarkupTest.bothSolidIsReported` của TCLANG Fail ở hạn chờ 2 giây, chạy lại riêng lớp này 3 lần đều đạt, TCEVT không sửa file này |
| Làm hỏng lại 8 chỗ vừa sửa rồi chạy `AlarmLogTest`, `EventMarkupTest`, `ClosedTodayTest` | 8 bài phụ trách Fail, 20 bài còn lại đạt. Đã trả code về `b0c2e4d` |
| Dry-run TCEVT kèm manual | 38 bài, 38 mã, không trùng |
| Dry-run toàn dự án | 582 bài, 467 mã, không trùng. 5 ca `manual` của TCEVT không được thu |
| `git diff --check`, `:tests:secretScan` | Đạt |
| Chạy trên web | Chưa chạy |

## Web lệch TC

Lượt này chưa chạy nên chưa có lệch mới. Các lượt cũ có những điểm cần xem lại đầu tiên, TC của các ca này vẫn giữ Expected: 002 nhãn VI, 018 `severity=Extreme` trả 200, 019 bước 3, 031 bước 2 không thấy thông báo.

## Câu hỏi

| Mã | Vấn đề | Đang làm trong code |
|---|---|---|
| TCEVT_013 | Bước 8 ghi `newEvents` = N0 − 2, N0 nay đếm mọi Status nên hai số chỉ khớp khi mọi event hôm nay đang New | So `newEvents` giảm 2 so với trước bước 5 |
| TCEVT_032, 033, 036, 037 (Q101) | TC không nêu đèn phải tắt trong bao lâu sau khi mở hoặc xử lý event | Tạm dùng 10 giây tính từ lúc bắt đầu mở trang, tắt muộn hơn là Fail. Đổi hạn ở `AlarmLog.LIGHT_OFF_LIMIT`, thời gian giữ trang đổi theo. Đề xuất ghi vào TC: tối đa 5 giây tính từ lúc trang chi tiết hiện hoặc Status của dòng đổi |
| TCEVT_033, 036, 037 (Q109) | Loa phải phát 3 đến 5 giây, TC không nêu người bấm giờ được lệch bao nhiêu | Tệp quan sát phải có giờ loa tới 0,1 giây, độ lệch cho phép đang là 0. Có số thì đổi ở `AlarmLog.SIREN_TOLERANCE` |
| TCEVT_032 | Bước 6 không nêu camera về Online trong bao lâu | 60 giây, như TCWALL_014. Đề xuất ghi vào TC |
| TCEVT_035 | Không nêu event phải hiện trong bao lâu sau khi phát tình huống | 60 giây, bằng hạn báo mất kết nối camera. Đề xuất ghi vào TC |

## Lấy từ nhánh `fix/tcevt-assertions22` (`4a1ba4d`)

Lấy ý và viết lại theo TC mới: kiểm 3 icon ở cột Actions (013), đơn vị ở dòng đếm và nút « ‹ mờ (001), mép cửa sổ 1 giờ (003), không có Low khi lọc New (005), HTTP/1.1 khi đọc bằng chứng (034).

Bỏ:

- Đọc giờ in trên video bằng OCR: cần cài Tesseract, thiếu thì chặn cả các bước trước. 027 vẫn `partial`.
- Box theo bộ lọc, bắt response summary theo bộ lọc, đối chứng event New quá hạn: TC đã đổi.
- Cách dò phần phân tích AI theo khối DOM: phụ thuộc cấu trúc chưa xác nhận, giữ cách đọc theo nhãn dev cung cấp.
- `EventFixtures` riêng và phần siết 007–012, 019, 030: các ca này không đổi trong bản 21:38.
- Phần mobile: ca đã bỏ.

## Liên quan module khác

- TCROLE_013 còn dùng `EventResponseSpec.summary` và `Summary`. Chữ ký giữ nguyên. Khi dev đổi tên trường summary thì ca này đổi theo, sau đó xóa được `summary`.
- `AlarmLog` dùng lại được cho TCUSER_024, TCVEH_059, 060, TCINS_014. `AlarmReport` của TCINS_008 chỉ ghi giờ bật, chưa kiểm loa tự tắt. Hai lớp có cùng hàm đọc chữ có dấu và không dấu, nên gộp khi sửa TCINS.
- `EventSourceLogPage` đọc Access Log của PPE theo tên cột. Khi TCPPE có page riêng thì chuyển sang page đó.

## Muốn reviewer soi kỹ

- `EventsPage.controls`, `alarmControls`: cách bỏ số, mã event khỏi tên nút, và 4 nút của danh sách event được phép mới hiện (`EVENT_CONTROLS`).
- `EventsPage.closeNotices`: bấm bằng `button.click()` trên phần tử đã đọc, vì thông báo có thể tự đóng giữa chừng làm vị trí các nút đổi.
- TCEVT_016, 029: lần đổi Status cuối nằm trong `watchRate`, hạn 5 giây tính từ lúc bấm.
- `AlarmLog`: giờ publish chỉ có tới giây nên các mốc bật, tắt so theo giây. Chỉ độ dài của loa tính phần mười giây.
- `EventAlarmTest.TCEVT_032`: thứ tự yêu cầu cắm lại dây trong `finally` và phần báo Blocked khi thiếu người quan sát.
- `closedToday`: đọc toàn bộ event Resolved và False Positive, mỗi lượt 500 dòng. Web nhiều dữ liệu có thể chậm.
- Locator mới chưa đối chiếu DOM thật: lớp icon cột Actions, chấm đỏ trên chuông, khung bằng chứng khi hết ảnh, bảng Access Log của PPE.

## Đã xử lý review

Lượt 3, `REVIEW_TCEVT_TC2138.md` tại `cecda03`: Đạt, 3 lỗi Thấp. Sửa ở `fff2061` trên `sua/loi-thap-dot1-tc2138`, chờ review.

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R20 | Sửa | Nút có mã event của lượt luôn được xét chữ còn lại sau khi bỏ mã, dù có giờ hoặc ngày. Icon không xét, vì dòng của chính event đó có thể có icon còi. Bài `eventRowsAreNotAlarmControls` thêm nút "Turn off alarm" có mã và giờ, và dòng của chính event |
| R21 | Chưa sửa | Chờ người dùng trả lời Q119 |
| R22 | Sửa | Bấm nút View trong thông báo ở bài `noticesAreClosedWithoutTouchingOtherControls` thì trang bị xóa và bài Fail |

Lượt 2, `REVIEW_TCEVT_TC2138.md` tại `3b2d6c6`. Mọi mục sửa trong `b0c2e4d`.

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R13 | Sửa | TCEVT_013 kiểm box đang là tỷ lệ đã đóng trước khi bấm X. Bài `boxMustMoveFromTheRateBeforeTheLastChange`, `boxIsTimedFromTheLastChange` cho hàm dùng chung |
| R14 | Sửa | TCEVT_004 chờ box bằng tỷ lệ ở giữa bước 5 rồi mới bấm X lần cuối. Cùng hàm với R13 |
| R15 | Sửa | Nút có giờ hoặc ngày trong chữ bỏ qua lớp từ khóa và icon, vẫn xét nút mới. Bài `eventRowsAreNotAlarmControls` |
| R16 | Sửa | Theo cách reviewer đã thử. Thêm `warning`, `acknowledge`, `tắt âm`. Gom mọi nơi rồi mới so. Bài `onlyTheCloseButtonOfANoticeIsLeftForTheObserver`, `noticesAreClosedWithoutTouchingOtherControls` |
| R17 | Sửa | Nhận tệp cắm dây sau 60 giây mà camera đã Online thì Blocked |
| R18 | Sửa | Thêm khóa độ trễ của loa, TCEVT_036 ghi số này ra log. Chưa khai thì giữ cách cũ, câu Blocked nêu số cần khai thay cho "cần chạy lại". Bài `secondEventIsPublishedWhileTheSirenSounds` |
| R19 | Sửa | Bỏ mốc `17:00:00Z`, đổi sang UTC thì bài Fail |
| R6 | Sửa phần còn lại | Dòng `loa` thiếu phần mười giây thì không nhận. Bài `unusableTextIsRejected`. Độ lệch cho phép vẫn là 0, chờ chốt Q109 |

R17 và luồng của 003, 004, 013, 016, 029, 032, 033, 037 cần web hoặc người thao tác nên chưa có bài offline cho cả ca, mới biên dịch và dry-run.

Rà các ca khác có giá trị mong đợi trùng giá trị đang hiện:

| Ca | Kết quả |
|---|---|
| 016 | Sửa. Kiểm box sau lượt Resolved trước khi đổi nhóm còn lại sang False Positive |
| 029 | Sửa. Xem mục "Cách kiểm" |
| 003 bước 7 | Sửa. Blocked khi bộ lọc không loại event nào của hôm nay |
| 032 bước 6 | Sửa. "Về Online" chỉ có nghĩa khi camera đã báo mất kết nối, nên thêm kiểm ở bước 1 |
| 014 bước 8 | Chỉ báo, ca thuộc nhóm Không đổi. API trả Resolved trùng với bước 2, nên PATCH của bước 4 và 6 không được lưu vẫn Pass. Đề xuất đọc API thêm sau bước 4 |
| Các ca còn lại | Không thấy lỗi kiểu này |

Lượt 1, `REVIEW_TCEVT_TC2138.md` tại `aa8ff74`. Mọi mục sửa trong `b4e1d03`.

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1 | Sửa | `lightUntil` báo Fail khi đèn tắt muộn hơn 10 giây, kèm số giây. Bài `lightThatGoesOffTooLateIsReported` |
| R2 | Sửa | So danh sách nút lúc đèn tắt với lúc đèn sáng, giữ từ khóa làm lớp phụ và thêm các chữ reviewer nêu. Nút không có chữ nhận theo icon hoặc hình vẽ. Bước 2 lỗi thì ca vẫn mở event để đèn tắt trước lượt sau. Bài `controlsAddedWhileTheLightIsOnAreFound`, `alarmControlsAreFoundByTextOrIcon` |
| R3 | Sửa | `observeSave` chờ cả chữ thành công lẫn chữ lỗi của lần lưu trước tắt. Bài `saveReportIgnoresTheTextOfTheEarlierSave` |
| R4 | Sửa | TCEVT_029 gọi `rateMoves` và `finishWithBlockers` |
| R5 | Sửa | Nhận nút, liên kết chỉ có icon `lucide-download`. Bài `downloadControlConfidenceAndEvidenceTextAreRead` |
| R6 | Sửa một phần | Loa ghi tới 0,1 giây, hướng dẫn trong tệp ready đã đổi. Độ lệch cho phép vẫn là 0, chờ chốt Q109. Bài `tenthsCountForTheSirenLengthOnly` |
| R7 | Sửa | Kết nối broker trước khi gọi người quan sát ở 033, 036, 037 |
| R8 | Sửa | TCEVT_032 kiểm camera về Online trước, chờ tệp quan sát sau |
| R9 | Sửa | Đọc `managementCameras`, `reportedStatus`, không phân biệt hoa thường |
| R10 | Sửa | TCEVT_013 bước 6 so box với đúng tỷ lệ tính được |
| R11 | Sửa | `closedToday`, `filteredToday` bỏ mức Low, ghi log số event Low API trả về. Bài `lowEventsAreLeftOut` |
| R12 | Sửa | TCEVT_035 yêu cầu nối lại camera trong `onTeardown`, đăng ký trước khi yêu cầu ngắt |
| Việc nhỏ | Sửa | Bỏ các dòng trống liền nhau trong `EventsPage.kt` |

R4, R7, R8, R9, R10, R12 nằm ở luồng của ca cần web hoặc người thao tác nên chưa có bài offline, mới biên dịch và dry-run.
