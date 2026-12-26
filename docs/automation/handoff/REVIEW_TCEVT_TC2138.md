# Review TCEVT_TC2138
Commit: adcffb7 (code 428fbeb, nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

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
