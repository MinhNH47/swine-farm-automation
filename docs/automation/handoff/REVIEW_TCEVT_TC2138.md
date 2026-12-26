# Review TCEVT_TC2138
Lượt 3: 3d1f2b7 (code b0c2e4d) · Ngày: 26/12/2026 · Kết luận: **Đạt**, còn R20 đến R22 mức Thấp, không chặn gộp. Xem [Lượt 3](#lượt-3)

Lượt 2: 669cbae (code b4e1d03) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**, còn R13, R14. Xem [Lượt 2](#lượt-2)

Lượt 1: adcffb7 (code 428fbeb, nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

Đọc diff và `tc/TCEVT.md` trước, đọc bàn giao sau. Chưa chạy ca nào trên web, chưa gửi request tới QA. Không có lỗi mức Cao. Năm lỗi Trung bình R1 đến R5 cần sửa trước khi gộp: bốn lỗi làm ca Pass khi web sai, một lỗi làm ca Fail khi web đúng.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 17 lớp offline, `--rerun` | 85/85 Pass, 0 Skip |
| Dry-run TCEVT kèm `manual` | 38 bài, 38 mã, không trùng |
| Dry-run toàn dự án | 556 bài, 471 mã, không trùng |
| `git diff --check` trên `6f9678d..adcffb7` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Làm hỏng 10 chỗ cùng lúc trên bản clone tạm, chạy `AlarmLogTest` và `EventMarkupTest`: 10 bài phụ trách các chỗ đó đều Fail, 5 bài còn lại Pass.

| Phần làm hỏng | Bài Fail |
| --- | --- |
| Hạn bật 5 thành 6 giây | `limitsAreMeasuredFromThePublishedSecond` |
| Loa tối đa 5 thành 6 giây | `sirenLengthAndRepeatAreChecked` |
| Bỏ qua đèn tắt sớm dưới 60 giây | `lightMustStayOnUntilTheEventIsHandled` |
| Tính cả giờ bật trùng giây publish là bật từ trước | `deviceThatWasAlreadyOnIsEarly` |
| Nhận giờ ở tương lai | `unusableTextIsRejected` |
| Bỏ mốc cuối của khoảng loa phát | `periodCoversItsOwnEnds` |
| Chặn cả request GET | `blockedSavesFailWhileReadsStillWork` |
| Coi mọi chữ có "saved" là thành công | `successTextIsNotConfusedWithFailure` |
| Lấy chấm của dòng đầu thay cho đúng event | `dotIsReadFromTheRowOfTheEvent` |
| Bỏ phần nhận theo icon | `alarmControlsAreFoundByTextOrIcon` |

## Lỗi

Đường dẫn rút gọn: `events/`, `support/` nằm trong `tests/`, `pages/` là package `pages.events`.

| Mã | Mức | Loại | file:dòng | Mô tả | Tình huống sai | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Logic | `support/AlarmLog.kt:38`, dùng ở TCEVT_032, 033, 036, 037 | `lightUntil` chỉ kiểm đèn không tắt trước lúc mở hoặc xử lý event, không có mốc muộn nhất. Người quan sát có 10 phút để ghi tệp | Mở event lúc 21:15:40 nhưng web không tắt đèn, bộ hẹn giờ của đèn tắt lúc 21:24:00. Người quan sát chờ đèn tắt rồi ghi `den = 21:14:33 -> 21:24:00`. Đã thử: `lightUntil` trả null, bước "đèn tắt" Pass | Thêm hạn sau `handled`. Test đang giữ trang 10 giây (`LIGHT_OFF_WATCH`) nên dùng 10 giây tới khi TC có số. Tắt muộn hơn thì Fail và nêu số giây. Thêm bài offline cho trường hợp này |
| R2 | Trung bình | Logic | `pages/EventsPage.kt:537`, `655`, dùng ở TCEVT_033 bước 2 | `alarmControls` chỉ bắt theo danh sách từ khóa. Nút mang tên khác hoặc nút chỉ có icon lạ thì kết quả rỗng và ca Pass | Đã thử trên trang giả, đều trả rỗng: "Turn off alert", "Stop alert", "Stop sound", "Unmute", "Turn off warning", "Horn", "Tắt cảnh báo", "Dừng báo động", "Tắt âm", "Dừng loa", nút chỉ có icon `lucide-megaphone-off`, nút icon không tên | Ghi danh sách nút của header, hộp chuông, Dashboard, AI Events lúc đèn đang tắt (trước bước 1), so với lúc đèn đang sáng. Nút mới xuất hiện thì Fail và in tên. Giữ từ khóa làm lớp thứ hai, thêm `alert`, `sound`, `unmute`, `horn`, `loa`, `cảnh báo`, `báo động`. Nút không có chữ, title, aria-label cũng phải vào danh sách |
| R3 | Trung bình | Chạy | `events/EventDetailTest.kt:395`–`399`, `427`–`435` | TCEVT_038 lưu Ghi chú 1 thành công ở bước 2 rồi bấm Resolve ngay ở bước 4. `failSave` chờ chữ lỗi cũ biến mất nhưng không chờ chữ thành công cũ | Web hiện "Note saved" trong 4 giây sau bước 2. Lần đọc đầu của bước 4 thấy chữ đó, ca Fail "web không báo thành công" dù web làm đúng. Đã thử trên trang giả: `successVisible` trả true ngay | Trước khi gọi `save()`, chờ `successVisible()` thành false trong 5 giây. Còn hiện thì ghi blocker như đang làm với chữ lỗi |
| R4 | Trung bình | Logic | `events/EventDetailTest.kt:264`–`289` | TCEVT_029 bước 7 không gọi `rateMoves`. Tỷ lệ trước và sau trùng nhau thì box đứng yên vẫn Pass. Bàn giao và PB-105 ghi trường hợp này là Blocked, 013 và 016 đã làm vậy | Hôm nay có 1 Resolved, 0 False Positive. Tỷ lệ là 0.0% trước và sau ca, nên tab 1 không cập nhật box vẫn Pass. Ca này chỉ thêm 1 Resolved nên gặp thường xuyên khi chạy lại trong ngày | Giữ `before`, gọi `rateMoves(7, before, expected)` và `finishWithBlockers()` |
| R5 | Trung bình | Logic | `pages/EventDetailPage.kt:219`, dùng ở TCEVT_027 bước 2, 4 | `downloadControlVisible` tìm theo `a[download]` và tên nút. Nút tải chỉ có icon, không có title thì không bắt được. `AccessLogPage.downloadButton` trong cùng dự án lại nhận nút tải bằng `svg.lucide-download` | Đặt `<button><svg class="lucide lucide-download"></svg></button>` cạnh video: hàm trả false, bước "không có nút tải clip" Pass | Thêm `button:has(svg.lucide-download), a:has(svg.lucide-download)` vào locator, thêm bài offline |
| R6 | Thấp | Logic | `support/AlarmLog.kt:58`, `62` | Giờ ghi tới giây nên độ dài loa sai tới gần 1 giây ở cả hai đầu. Hướng dẫn không nói được ghi phần lẻ, dù code đọc được | Loa phát từ 32,0 tới 37,9 giây (5,9 giây) ghi thành `32 -> 37`, tính là 5 giây, Pass. Loa phát 2,1 giây từ 32,95 ghi thành `32 -> 35`, cũng Pass | Yêu cầu giờ của loa ghi tới phần mười giây, hoặc thêm số giây bấm đồng hồ. TC đã có người bấm giờ. Đèn giữ tới giây |
| R7 | Thấp | Chạy | `events/EventAlarmTest.kt:104`, `145`, `179` | Broker chỉ được kết nối ở lần publish đầu, sau khi `seed.time` đã chốt và sau khi người quan sát đã vào vị trí | Kết nối mất 1 giây thì hạn 5 giây của lượt đầu chỉ còn 4. Broker lỗi thì người quan sát đứng chờ rồi ca mới Blocked | Gọi `broker(1)` trước `observerReady(1)` như TCEVT_003, 020 |
| R8 | Thấp | Logic | `events/EventAlarmTest.kt:55`–`76` | Phần "về Online trong 60 giây" của TCEVT_032 chạy sau `readLog`, có thể chờ tới 10 phút | Camera mất 4 phút mới về Online, người quan sát gửi tệp sau 5 phút: bước 6 vẫn Pass với câu "trong 60 giây" | Kiểm camera về Online trước, đọc tệp quan sát sau |
| R9 | Thấp | Logic | `events/EventAlarmTest.kt:287`–`290` | `cameraStatus` chỉ đọc trường `status` và so đúng chữ "Online". Contract trong TC là `cameraStatus: online` | Web đổi theo contract thì TCEVT_032 luôn Blocked ở bước 1 với lý do camera chưa Online | Dùng `CameraListSpec.managementCameras(result)`, `reportedStatus.equals(ONLINE, true)` như `InstallationTest`, `PigSupport` |
| R10 | Thấp | Logic | `events/EventsActionsTest.kt:45` | TCEVT_013 bước 6 chỉ kiểm box khác giá trị cũ, dù đã tính được giá trị đúng | Box cập nhật trễ do lần bấm tick ở bước 5 cũng làm giá trị đổi, che việc box chưa nhận lần bấm X | So với `closed.plus(resolved = 0, falsePositive = 1).rate` |
| R11 | Thấp | Logic | `events/EventsTestSupport.kt:268` | `closedToday` đếm mọi event trong API, không loại mức Low. PB-093 yêu cầu lọc Low vì API có thể trả mức này dù web không hiện | API trả thêm event Low đã đóng thì số đếm lớn hơn box, 004, 016, 029 Fail và báo nhầm là công thức sai | Gặp Low thì nêu riêng là API trả mức Low, tính tỷ lệ trên 3 mức còn lại |
| R12 | Thấp | Luồng | `events/EventSituationTest.kt:40`–`63` | TCEVT_035 yêu cầu ngắt 1 camera ở tình huống 3 nhưng không yêu cầu nối lại | Chạy xong camera vẫn Offline, các ca đếm camera của module khác chạy sau bị lệch | Thêm yêu cầu nối lại vào `onTeardown`, như TCEVT_032 đang làm trong `finally` |

Hai việc nhỏ làm cùng lúc: `EventsPage.kt` còn hai dòng trống liền nhau ở chỗ đã bỏ `tapResolved`. `AlarmLog.plain` chép lại hàm của `AlarmReport`, bàn giao đã hẹn gộp khi sửa TCINS, chấp nhận được.

## Các điểm được yêu cầu soi

| Điểm | Kết quả |
| --- | --- |
| TCEVT_027, dung sai ±5 giây | Đúng TC. Bước 4 bản 21:38 đổi "lệch tối đa 2 giây" thành "lệch tối đa 5 giây". Số này nói về giờ in trên hình, code mới so giờ ở lớp phủ. Ca có tag `partial`, lớp phủ được so đúng từng giây ở TCEVT_023 bước 4 |
| "Hôm nay" theo giờ Việt Nam | Đúng. `startedOn` và giờ của event đều quy về `VN_ZONE`. Qua 00:00 trong lúc chạy thì 003, 004, 013, 016, 020, 029 là Blocked trước khi so |
| Công thức tỷ lệ | Đúng. False Positive chia cho Resolved cộng False Positive, 1 chữ số thập phân, làm tròn nửa lên, mẫu số 0 là "—" |
| Event của camera khác | TC yêu cầu dừng pipeline, code chặn bằng `SF_TCEVT_ISOLATED_FEED`. Có event lạ chen vào thì 003, 013, 020 Fail chứ không Pass, đúng cách nêu ở PB-093 |
| TCEVT_013 | Code và bàn giao khớp nhau, trùng Q99: đọc `newEvents` trước bước 5, so giảm 2 ở bước 8. Còn R10 |
| Tệp ghi loa, đèn | Thiếu dòng, sai dạng, sai thứ tự giờ, giờ ở tương lai: không nhận, cảnh báo ngay, quá 10 phút là Blocked. Chép nhầm kết quả lượt trước: Fail hoặc Blocked. Ghi chậm: R1. Độ chính xác: R6 |
| `alarmControls` khi trang chưa tải xong | Header và AI Events đã tải trước lúc kiểm. Dashboard chỉ chờ tiêu đề rồi theo dõi 1,5 giây. Khi sửa R2 nên chờ `waitForApiQuiet` ở Dashboard |
| `closedToday` phân trang | Đủ. Mỗi lượt 500 dòng, kiểm offset, limit, số phần tử từng trang, tổng không đổi và mã không trùng. Không giới hạn thời gian, nhưng mọi lần gọi đều nằm ngoài khoảng đo 5 giây nên không làm lệch kết quả. Web nhiều event thì chậm |
| Phần dùng chung | `BellPanel.dotColor` giữ nguyên hành vi, TCUXUI gọi như cũ. `EventResponseSpec.summary` không đổi, TCROLE_013 gọi `summary()` không tham số. TCLANG, TCDASH không gọi hàm nào bị đổi |

## Phạm vi sửa

- 38 mã đều có đúng một test. DisplayName khớp Test Scenario và tag loại khớp cột C ở cả 38 ca.
- 17 ca "Không đổi" giữ nguyên từng dòng. TCEVT_020 đổi qua hàm `realtimeEvent`.
- Hai ca mobile cũ và các hàm chỉ chúng dùng đã gỡ hết, không còn nơi gọi.
- Tác giả, nội dung commit đúng quy định. Không có URL, mật khẩu, mã yêu cầu trong diff.

## Gộp với nhánh khác

Gộp thử trên bản clone tạm. Bản gộp TCEVT với TCNAV, TCDASH, TCCAM ở các hash trong bảng biên dịch đạt. Hai nhánh TCDASH, TCCAM còn đang có commit mới.

| Nhánh | Kết quả |
| --- | --- |
| `sua/tcnav-tc2138` (529f419) | Xung đột ở `PLAYBOOK.md`: hai bên cùng thêm vào cuối file, mã không trùng (PB-100 đến 102, PB-105 đến 108), giữ cả hai. `EventsPage.kt` tự gộp được. `NavigationMobileTest` bị gỡ, không ảnh hưởng TCEVT |
| `sua/tcdash-tc2138` (6420ccb) | Không xung đột với TCEVT. Từ 9afb370 xung đột ở `PLAYBOOK.md`, `TONG_HOP_AUTOMATION.md`, code vẫn tự gộp được |
| `sua/tccam-tc2138` (8cc8d2a) | Không xung đột với TCEVT. Từ 403da02 xung đột ở `PLAYBOOK.md`, code vẫn tự gộp được |
| `fix/tcveh-tc25` (fe696bc) | Không xung đột. Bản gộp không còn chỗ gọi hàm đã xóa |
| `tcppe` (30a0dd7) | Xung đột ở `.env.example`, `FacePlacementZonePage.kt`, `VehicleTestSupport.kt` và tài liệu. Các file Kotlin này TCEVT không sửa, là lệch sẵn giữa `tcppe` và nhánh tích hợp. `LanguageMobileTest` trên `tcppe` còn gọi `summaryLabelsFit`: bản gộp tự gỡ file này, nếu người gộp giữ lại thì build lỗi |

Ngoài phạm vi: `sua/tcnav-tc2138` và `sua/tcdash-tc2138` xung đột với nhau ở `CameraListSpec.kt`.

## Cần xem trên web

- Lớp icon ở cột Actions, chấm đỏ trên chuông, khung bằng chứng khi hết ảnh, bảng Access Log của PPE.
- Chữ web báo khi lưu thành công. `successVisible` nhận "success", "Note saved", "thành công", chưa nhận dạng "Note updated".
- `GET /api/events` có nhận `limit=500` không, và có trả event Low không.

Không có lệch mới giữa web và TC vì chưa chạy web.

## Câu hỏi

Bốn câu trong bàn giao hợp lý. Đề xuất cho câu đèn tắt: TC ghi tối đa 5 giây sau khi mở hoặc xử lý event. Trong lúc chờ, code dùng 10 giây như R1. Câu mới:

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCEVT_033, 036, 037 | Số "3 đến 5 giây" của loa đo với sai số bao nhiêu khi người bấm giờ? | Ghi kết quả tới 0,1 giây, chấp nhận lệch 0,5 giây do người bấm |

## Đề xuất thêm vào PLAYBOOK

- Kiểm "không có nút X" thì so danh sách nút trước và sau khi điều kiện xảy ra. Tìm theo từ khóa chỉ là lớp phụ, vì nút mang tên khác sẽ lọt.
- Kết quả "tắt" do người quan sát ghi phải có hạn muộn nhất, nếu không thiết bị tắt vì lý do khác vẫn đạt.

## Việc tiếp theo

Sửa R1 đến R5 trước, làm R7 đến R10 cùng lượt vì sửa ngắn. R6, R11, R12 sửa được thì sửa, chưa sửa thì ghi lý do vào bàn giao. Gửi commit mới để kiểm lượt 2.

## Lượt 2

Commit: 669cbae (code b4e1d03) · So với adcffb7 · Kết luận: **Cần sửa**

R1 đến R12 đã sửa đúng lỗi đã nêu, R6 còn chờ Q109. Còn hai lỗi Trung bình cùng một kiểu: box "False Positive Rate" đứng yên mà ca vẫn Pass. R13 phát sinh từ cách sửa R10, đề xuất ở lượt 1 thiếu trường hợp này. R14 có từ bản trước, lượt 1 bỏ sót.

### Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 18 lớp offline, `--rerun` | 92/92 Pass, 0 Skip |
| Dry-run TCEVT kèm `manual` | 38 bài, 38 mã, không trùng |
| Dry-run toàn dự án | 563 bài, 471 mã, không trùng |
| `git diff --check` trên `adcffb7..669cbae` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Các ca cần web được chạy thêm trên bản clone tạm với một trang giả ở 127.0.0.1. Bản clone chỉ thay phần đăng nhập, lấy token, gửi MQTT và giờ chờ người thao tác, thân các ca TCEVT giữ nguyên. Trang giả đóng luôn vai người thao tác: đọc tệp ready, ghi tệp confirmed. Không có request nào tới QA. Đã xóa bản clone.

Làm hỏng 8 chỗ vừa sửa trên bản clone, 7 chỗ có bài offline Fail. Chỗ lọt là R19.

### Kiểm R1 đến R12

| Mã | Kết quả | Cách kiểm |
| --- | --- | --- |
| R1 | Hết | Tắt sau 10 giây đạt, sau 11 giây báo "tắt sau 11 giây". Đổi hạn thành 11 thì bài offline Fail |
| R2 | Hết | Trang giả hiện nút "Turn off warning" lúc đèn sáng: 033 Fail ở bước 2, in đúng tên nút, vẫn mở event để đèn tắt và chạy tiếp lượt 2. Còn R15, R16 |
| R3 | Hết | Bỏ phần chờ chữ cũ thì `saveReportIgnoresTheTextOfTheEarlierSave` Fail |
| R4 | Hết | Trang giả có 1 Resolved, 0 False Positive, box đứng yên: 029 Blocked "0.0% cả trước và sau". 100.0% sang 50.0%: box đúng thì Pass, box đứng yên thì Fail |
| R5 | Hết | Nút và liên kết chỉ có icon đều bị bắt |
| R6 | Một phần | Ghi tới 0,1 giây thì 2,1 và 5,9 giây đều Fail. Tệp ghi `32 -> 37` không có phần lẻ vẫn được nhận, nên người quan sát quên phần lẻ thì sai số cũ còn nguyên. Nên bắt buộc phần lẻ ở dòng `loa` |
| R7 | Hết | Ở 033, 036, 037, broker kết nối trước khi có tệp `san-sang-quan-sat.ready` |
| R8 | Hết | Camera về sau 75 giây, tệp quan sát gửi muộn 60 giây: 032 Fail ở bước 6. Còn R17 |
| R9 | Hết | API trả `cameraStatus: online` thì 032 chạy đủ và Pass |
| R10 | Hết lỗi cũ, thêm R13 | Tỷ lệ 66.7% phải thành 60.0% mà box đứng yên thì 013 Fail |
| R11 | Hết | Bỏ phần lọc Low thì `lowEventsAreLeftOut` Fail |
| R12 | Hết | 035 Fail ở nhóm High: vẫn có yêu cầu nối lại camera. Fail ở tình huống 1, chưa ngắt camera: không có yêu cầu. Người thao tác không xác nhận thì ca vẫn kết thúc, giữ lỗi chính |

### Lỗi mới

| Mã | Mức | Loại | file:dòng | Mô tả | Tình huống sai | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R13 | Trung bình | Logic | `events/EventsActionsTest.kt:40`–`47` | TCEVT_013 bước 6 chỉ chờ box bằng tỷ lệ đúng. `rateMoves` so hai tỷ lệ tính từ API, không so số box đang hiện trước lúc bấm X | Hôm nay có 1 Resolved, 1 False Positive. Box đứng yên ở 50.0% suốt ca, tỷ lệ đúng sau bước 6 cũng là 50.0%. Đã chạy: bản mới Pass, bản adcffb7 Fail. Gặp ngay khi chạy lại riêng ca này lần thứ hai trong ngày | Sau dòng 41 thêm kiểm box đang là `closed.rate`. Bước 5 đã chờ 5 giây nên box phải nhận xong lần bấm tick. Đã thử: box đứng yên thì Fail, box đúng thì Pass |
| R14 | Trung bình | Logic | `events/EventsListTest.kt:210`–`217` | TCEVT_004 cùng kiểu R13. `rateMoves` so tỷ lệ ở giữa bước 5 với tỷ lệ cuối, không so với box lúc đầu | Hôm nay có 1 Resolved, 2 False Positive. Box đứng yên ở 66.7%, tỷ lệ đúng cuối ca cũng là 66.7% (2 và 4). Đã chạy với `SF_TCEVT_TODAY_QUERY` có giá trị: Pass. Gặp ngay ở lần chạy riêng thứ hai trong ngày | Trước lần bấm X cuối, chờ box bằng `before.plus(resolved = 1, falsePositive = 1).rate` trong 5 giây. Đã thử: box đứng yên thì Fail, box đúng thì Pass |
| R15 | Thấp | Chạy | `pages/EventsPage.kt:573`–`576`, `688` | Lớp từ khóa xét cả dòng event cũ khi dòng đó là nút. Từ khóa `loa`, `alert`, `cảnh báo` mới thêm dễ trùng mô tả event. `DashboardPage` nhận dòng Live là `a`, `button` hoặc `cursor-pointer`, chưa biết web dùng loại nào | Dashboard có dòng cũ "TCEVT loa den C …" của TCEVT_036 ở dạng `button`. Đã chạy: 033 Fail ở Dashboard dù web không có nút tắt đèn. Dòng dạng `a` tới `/events/` thì không bị | Nút có giờ `hh:mm:ss` hoặc ngày `dd/mm/yyyy` trong chữ là dòng event, bỏ qua lớp từ khóa. Vẫn giữ phần so nút mới |
| R16 | Thấp | Chạy | `pages/EventsPage.kt:573`, `events/EventAlarmTest.kt:123` | Thông báo nổi có nút đóng làm 033 Fail nhầm | Đã chạy: "Close lucide-x" bị tính là nút mới | Xem mục dưới |
| R17 | Thấp | Logic | `events/EventAlarmTest.kt:58`–`66` | TCEVT_032 bước 6: người thao tác ghi tệp muộn hơn 60 giây sau lúc cắm thì code chỉ đọc trạng thái hiện tại | Cắm lại, camera về sau 70 giây, tệp ghi sau 75 giây. Đã chạy: Pass với câu "trong 60 giây" | Đọc được tệp khi đã quá 60 giây kể từ lúc cắm thì Blocked. `verifyCameraRecovery` trong `AppTest` cũng không cho Pass ở trường hợp này |
| R18 | Thấp | Chạy | `events/EventAlarmTest.kt:195`–`198`, `215` | TCEVT_037 publish event 2 ngay khi event 1 vào API, coi lúc đó loa đã phát. Loa phát chậm hơn API thì ca Blocked, chạy lại vẫn vậy | Trang giả cho loa phát 0,7 giây sau khi event vào API: Blocked "không đến đúng lúc loa đang phát" | Đo độ trễ của loa ở lượt chạy TCEVT_036 rồi chờ thêm đúng khoảng đó trước khi publish event 2. Bỏ câu "cần chạy lại" nếu chưa đổi thời điểm publish |
| R19 | Thấp | Bài offline | `support/ClosedTodayTest.kt:23`–`28` | Bài kiểm ngày Việt Nam không phát hiện sai múi giờ | Đổi `VN_ZONE` thành UTC, bài vẫn Pass vì cả hai cách đều đếm được 2 | Bỏ mốc `17:00:00Z`: giờ Việt Nam đếm 2, UTC đếm 1 |

### Nút đóng của thông báo nổi ở TCEVT_033

Chưa có tài liệu nào ghi web tự hiện thông báo nổi khi event tới, nên đây là rủi ro, chưa phải lỗi đã gặp. Khi có, tên nút không đủ để kết luận: "Close" có thể chỉ đóng thông báo, cũng có thể tắt luôn đèn. Người quan sát đang ghi giờ đèn tắt nên dùng kết quả đó để phân biệt:

1. Nút nằm trong thông báo (`role=status`, `role=alert`, `aria-live`, lớp `toast`) và mang tên Close, Dismiss, Đóng, × hoặc chỉ có icon `lucide-x`: bấm đóng, chờ hết `LIGHT_OFF_LIMIT`, rồi mới mở event ở bước 3.
2. Mọi nút mới khác, kể cả nút khác trong cùng thông báo: Fail như đang làm.
3. Bấm đóng mà đèn tắt thì `lightUntil` báo tắt trước lúc mở event, ca Fail.

Đã thử trên trang giả:

| Trang giả | Kết quả |
| --- | --- |
| Thông báo có nút Close, bấm đóng thì đèn vẫn sáng | Pass |
| Nút Close làm đèn tắt | Fail, "tắt trước đó 18 giây" |
| Có thông báo và có nút "Turn off warning" | Fail, in tên nút |

Hai việc nhỏ cùng chỗ:

- Nút không mang từ khóa mà có sẵn cả lúc đèn tắt vẫn lọt, ví dụ "Tắt âm", "Turn off warning", "Acknowledge". Thêm `warning`, `acknowledge`, `tắt âm` vào `ALARM_TEXT`.
- Bước 2 dừng ở nơi đầu tiên có nút lạ, Dashboard không được xét. Gom kết quả của cả ba nơi rồi mới so.

### R1, R6: hằng số chờ Q101, Q109

Mỗi số chỉ có một chỗ. Hạn 10 giây ở `AlarmLog.LIGHT_OFF_LIMIT`, thời gian giữ trang của 033, 036, 037, 032 đọc lại hằng này. Độ lệch 0 ở `AlarmLog.SIREN_TOLERANCE`. `ALARM_WATCH` cũng là 10 giây nhưng là thời gian chờ loa phát rồi tắt, không phải hạn này. `AlarmLogTest` ghi giá trị mẫu theo hạn 10 giây, đổi hằng thì sửa bài này.

Hạn đèn tắt tính từ lúc bắt đầu mở trang, trang được phép tải tới 10 giây. Khi Q101 chốt 5 giây thì cần chốt luôn mốc bắt đầu: lúc bấm mở hay lúc trang đã hiện.

### Thay đổi ngoài R1–R12

- Không có. Phần sửa nằm trong 12 file Kotlin và 4 file tài liệu của TCEVT. Thân ca chỉ đổi ở 013, 029, 032, 033, 036, 037. DisplayName và tag của 38 ca giữ nguyên.
- Expected không bị nới. Giờ bật loa, đèn nay so theo giây chẵn vì giờ publish chỉ có tới giây, nên loa bật sau 5,9 giây vẫn tính là trong 5 giây. Trước đó tệp chỉ yêu cầu ghi tới giây nên kết quả như nhau. Muốn chặt hơn thì giữ thêm giờ publish có phần lẻ trong `Seed`.
- `filteredToday` đếm phần tử thay cho đọc `total`. `allServerItems` đã so số phần tử với `total` nên không bỏ kiểm nào.
- Commit đúng quy định, không có URL, mật khẩu, mã yêu cầu.

### Gộp với nhánh khác

Không nhánh nào xung đột ở file code. PB-105 đến PB-109 không trùng mã với nhánh nào trong bảng.

| Nhánh | Kết quả |
| --- | --- |
| `integration/automation` (a61dbeb, đã có TCNAV) | Xung đột ở `PLAYBOOK.md`, giữ cả hai phần. Bản gộp thử biên dịch đạt |
| `sua/tcdash-tc2138` (f9836eb), `sua/tccpb-tc2138` (b967144) | Xung đột ở `PLAYBOOK.md`, `TONG_HOP_AUTOMATION.md`. Chưa biên dịch bản gộp |
| `sua/tccam-tc2138` (403da02) | Xung đột ở `PLAYBOOK.md`. Chưa biên dịch bản gộp |
| `sua/tcuser-tc2138` (556965f) | Không xung đột. Chưa biên dịch bản gộp |

### Cần xem trên web

- Dòng Live ở Dashboard là `a` hay `button`, có thông báo nổi khi event tới không.
- Dashboard có gọi API liên tục không. Nếu không lúc nào yên 1 giây thì 033 Blocked ngay từ bước 1.

### Câu hỏi

Không có câu mới ngoài mốc bắt đầu tính hạn đèn tắt, gộp vào Q101: đề xuất tính từ lúc trang chi tiết hiện hoặc Status của dòng đổi.

### Việc tiếp theo

Sửa R13, R14, kèm R15 đến R19 vì đều ngắn. Lượt 3 chỉ cần kiểm phần sửa này.

## Lượt 3

Commit: 3d1f2b7 (code b0c2e4d) · So với 0a8066d · Kết luận: **Đạt**

R13 đến R19 và phần còn lại của R6 đã hết. Không còn lỗi Cao hoặc Trung bình. Ba mục mới R20, R21, R22 đều mức Thấp, không chặn gộp.

### Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 21 lớp offline, `--rerun` | 115/115 Pass, 0 Skip. `LanguageMarkupTest.bothSolidIsReported` Pass ngay lần đầu |
| Dry-run TCEVT kèm `manual` | 38 bài, 38 mã, không trùng |
| Dry-run toàn dự án | 582 bài, 467 mã, không trùng |
| `git diff --check` trên `0a8066d..3d1f2b7` | Đạt |
| DisplayName, tag của 38 ca so với `tc/TCEVT.md` | Khớp 38/38 |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Các ca cần web chạy trên bản clone tạm với trang giả ở 127.0.0.1 như lượt 2. Bản clone chỉ thay phần đăng nhập, lấy token, gửi MQTT, giờ chờ người thao tác. Riêng TCEVT_032 rút thời gian theo dõi sau khi rút dây từ 70 còn 12 giây. Không có request nào tới QA. Đã xóa bản clone, không còn tiến trình nào chạy.

Làm hỏng 9 chỗ vừa sửa trên bản clone, 8 chỗ có bài offline Fail. Chỗ lọt là R22.

### Kiểm R13 đến R19, R6

| Mã | Kết quả | Cách kiểm |
| --- | --- | --- |
| R13 | Hết | 1 Resolved, 1 False Positive. Box đứng yên ở 50.0%: 013 Fail, "đang là 50.0%, cần 33.3%". Box đúng: Pass |
| R14 | Hết | 1 Resolved, 2 False Positive, có `SF_TCEVT_TODAY_QUERY`. Box đứng yên ở 66.7%: 004 Fail, "cần 60.0%". Box đúng: Pass, kể cả khi hôm nay chưa đóng event nào |
| R15 | Hết | Dashboard có dòng cũ "TCEVT loa den C …" dạng `button`: 033 Pass. Còn R20 |
| R16 | Hết | Thông báo có nút Close, đóng xong đèn vẫn sáng: 033 Pass. Nút Close làm đèn tắt: Fail, "tắt trước đó 11 giây". Thêm nút "Turn off warning": Fail, nêu tên nút ở cả ba nơi |
| R17 | Hết | Camera về sau 70 giây, tệp gửi sau 75 giây: 032 Blocked ở bước 6, nêu đúng lý do |
| R18 | Hết | Loa phát 0,7 giây sau publish, khai độ trễ 1.2: 037 Pass. Dòng log ghi độ trễ có ở mỗi lượt báo |
| R19 | Hết | Đổi sang UTC thì `onlyEventsOfTheVietnamDayAreCounted` Fail |
| R6 | Hết phần code | `loa` thiếu phần mười giây ở một hoặc cả hai đầu đều không được nhận. Độ lệch cho phép vẫn chờ Q109 |

### Lỗi mới

| Mã | Mức | Loại | file:dòng | Mô tả | Tình huống sai | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R20 | Thấp, không chặn gộp | Logic | `pages/EventsPage.kt:568`–`570` | Nút mới có đủ mã event của lượt và giờ hoặc ngày thì lọt cả hai lớp: có mã nên không tính là nút mới, có giờ nên bị coi là dòng event | Lúc đèn sáng hiện nút "Turn off alarm TCEVT den 1 … 26/12/2026 21:14:30". Đã chạy `alarmControls`: danh sách rỗng | Nút có mã event của lượt vẫn xét chữ sau khi bỏ mã, dù có giờ. Đã thử: bắt được nút trên, dòng event mới không bị báo nhầm, 10 bài `EventMarkupTest` vẫn Pass |
| R21 | Thấp, không chặn gộp | Logic | `events/EventsActionsTest.kt:71`, `77` | TCEVT_014 chỉ đọc API ở bước 8. Kết quả mong đợi là Resolved, trùng với Status đã lưu từ bước 2 | Web hiện "False Positive" rồi "Resolved" nhưng máy chủ không lưu bước 4, hoặc không lưu cả bước 4 và 6. Đã chạy: Pass cả hai | Sau bước 4 thêm `assertEventStatus(4, seed, FALSE_POSITIVE)`. Đã thử: không lưu thì Fail ở bước 4, lưu đúng thì Pass |
| R22 | Thấp, không chặn gộp | Bài offline | `events/EventMarkupTest.kt:71`–`79` | `noticesAreClosedWithoutTouchingOtherControls` không phát hiện việc bấm nhầm nút khác trong cùng thông báo, vì nút View ở bài này bấm vào không có hậu quả | Bỏ phần lọc `closesNotice` trong `closeNotices`, bài vẫn Pass | Cho nút View cùng `onclick` xóa trang như nút Close nằm ngoài thông báo |

### Nút tắt loa, đèn có kèm giờ hoặc ngày

| Nút | `alarmControls` |
| --- | --- |
| Mới hiện, có giờ, không có mã event | Bắt được, vì là nút mới |
| Mới hiện, có mã event, không có giờ | Bắt được, vì có từ khóa |
| Mới hiện, có cả mã event và giờ | Lọt, R20 |
| Có sẵn từ lúc đèn tắt, kèm ngày, ví dụ "Mute siren 25/12/2026" | Lọt. Chữ không phân biệt được với dòng event cũ, nên chấp nhận |
| Có sẵn từ lúc đèn tắt, không có giờ | Bắt được |

Mẫu giờ `hh:mm:ss` và ngày `dd/mm/yyyy` khớp dạng TC quy định cho dòng event ở TCDASH và TCEVT.

### TCEVT_014

| Bước | Expected | Code |
| --- | --- | --- |
| 2, 4, 6 | Status đổi | Đọc Status của dòng trên bảng, không đọc API |
| 3 | Tick opacity 0.4, bấm không đổi, không có PATCH | Đủ |
| 5 | X opacity 0.4, bấm không đổi | Đủ |
| 7 | Không có mục trả về New | Tìm chữ "Reset" ở cột Actions và mục "Reset to New" ở menu chuột phải |
| 8 | API 200, Resolved | Đủ, nhưng không cho biết bước 4 và 6 có được lưu |

Code làm đúng chữ của TC, người chạy tay theo TC cũng không thấy lỗi này. Để mức Thấp vì hai phần của tình huống đã có ca khác kiểm: 013 đọc API sau khi bấm tick và X ở bảng, 029 kiểm Resolved, False Positive, Resolved ở trang chi tiết bằng tab thứ hai và API. Trường hợp còn hở chỉ là bấm ở bảng trên event đã đóng mà không lưu. Chỉ bước 6 không lưu thì ca đã Fail đúng ở bước 8.

### Thay đổi ngoài danh sách

| Chỗ sửa | Kết quả |
| --- | --- |
| 016 bước 7 | Đúng TC. 1 Resolved, 2 False Positive, box đúng: Pass. Box đứng yên: Fail. Tỷ lệ đầu và cuối trùng nhau thì Blocked như thiết kế |
| 029 bước 5, 7 | Kiểm thêm dòng ở tab 1 sau bước 5, thuộc phần "danh sách và box ở tab khác cập nhật không cần F5" của kịch bản. Box đúng: Pass. Box đứng yên: Fail. Hạn 5 giây nay tính từ lúc bấm Resolve ở bước 6, chặt hơn mốc chuyển tab ở bước 7 nhưng cùng cách tính với 013 và 004 |
| 003 bước 7 | Blocked khi mọi event hôm nay đều khớp bộ lọc. Đúng, vì lúc đó box theo ngày và theo bộ lọc ra cùng số. Đọc code, chưa chạy trên trang giả |
| 032 bước 1 | Đúng Expected "Camera test mất kết nối". API vẫn báo Online: Fail ở bước 1, vẫn yêu cầu cắm lại dây |
| `SF_TCEVT_SIREN_DELAY_SECONDS` | Chỉ đổi giờ publish event 2, không đổi điều kiện Pass. Khai sai dạng hoặc ngoài 0 đến 5 thì Blocked. Không khai thì giữ cách cũ |

Expected không bị nới ở ca nào. So với 0a8066d, thân ca chỉ đổi ở 003, 004, 013, 016, 029, 032, 033, 037. DisplayName và tag giữ nguyên. Commit đúng quy định, không có URL, mật khẩu.

### Gộp với `integration/automation`

`integration/automation` nay ở `4356d5c`, đã có TCDASH. Gộp thử với 3d1f2b7: xung đột ở `PLAYBOOK.md` và `TONG_HOP_AUTOMATION.md`, giữ cả hai phần. File code không xung đột. Bản gộp thử biên dịch đạt, 28 bài offline của TCEVT và 30 bài của TCDASH Pass. PB-105 đến PB-109 không trùng mã.

Nhánh `sua/tccam-tc2138` (fbd106b), `sua/tccpb-tc2138` (f3958da), `sua/tcuser-tc2138` (cbdde69) cũng chỉ xung đột ở hai file tài liệu đó, chưa biên dịch bản gộp.

### Cần xem trên web

Như lượt 2: dòng Live ở Dashboard là `a` hay `button`, có thông báo nổi khi event tới không, Dashboard có lúc nào yên API 1 giây không.

### Câu hỏi

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCEVT_014 | Bước 8 chỉ đọc API một lần ở cuối, nên không biết lần đổi sang False Positive có được lưu | Thêm vào bước 4: gửi request ở Data input, API trả status False Positive |

### Việc tiếp theo

Gộp được. R20, R21, R22 mỗi mục sửa một hai dòng, nên làm cùng lượt sửa TCEVT kế tiếp, trước lần chạy web đầu tiên của 014 và 033.
