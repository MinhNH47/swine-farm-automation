# Review TCVEH_TC2138
Lượt 2: `4039b87`, gộp nhánh tích hợp ở `25a1f5f7` · Ngày: 27/12/2026 · Kết luận: **Cần sửa** (R15, R16, R17), xem [Lượt 2](#lượt-2)

Lượt 1: code `6302145`, bàn giao `d9beb11` (nền `ba17d1e`) · Ngày: 27/12/2026 · Kết luận: **Cần sửa**

TC lấy từ `tc/TCVEH.md` bản 21:38 ngày 25/12, không đọc lại sheet. Không chạy ca nào trên web, không gửi request tới QA. Phạm vi là toàn bộ khác biệt so với `ba17d1e`, gồm 4 commit 001–058 chưa từng được review. Có 1 lỗi mức Cao (R4, TCVEH_058 có thể Pass sai), 4 lỗi Trung bình (R1, R2, R3, R5), 9 lỗi Thấp (R6–R14) không chặn gộp.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 32 lớp offline, chia 3 đợt | 195/195 Pass, 0 Skip |
| Dry-run TCVEH, gồm `manual` | 61 ca, 61 mã, không trùng, chỉ thiếu 054 |
| Dry-run toàn dự án | 679 bài, 484 TC_ID, không trùng mã |
| So tên hàm, tag, DisplayName, Scenario Type với `tc/TCVEH.md` | 61/61 khớp |
| `git diff --check ba17d1e d9beb11` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

R1, R4, R14 đã thử trên bản clone tạm bằng trang HTML tự viết, trình duyệt ngắt mạng, đúng như mô tả ở bảng lỗi. Các lỗi còn lại kết luận từ việc đọc code. Đổi sai 5 chỗ trong `AlarmLog`, `ObserverTable`, `VehicleGateSpec`, `VehicleWhitelistSpec` thì bài offline bắt được 4. Chỗ không bắt được là đổi `<` thành `<=` ở `switchedOn`, vì bài dùng giờ 21:14:32.4 nên chưa thử đúng mốc cuối.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Chạy | `VehiclePassSupport.kt:359-362` | `assertEvent` đã có mã event từ API nhưng lại tìm dòng trên bảng theo tên. `waitForEvent` chờ đúng một phần tử, có hai dòng cùng tên thì Playwright báo strict mode chứ không phải hết giờ, ca Fail sai. Câu lỗi còn kèm tên event, tên có biển số thì lộ biển của xe thật vào báo cáo. Cách tìm này có từ trước, nay thêm 029, 051, 053, 056, 060, 061 dùng | 060 phát hai lượt của cùng một xe, cả hai đều là rời khu cách ly sớm. Web đặt cùng tên cho hai event thì bước 4 luôn Fail. 014–017 dùng chung xe ở `SF_TCVEH_FLOW_PLATE` nên cũng gặp từ ca thứ hai | Tìm dòng theo mã event (`hasEventId`, `rows()` của `EventsPage` đã có mã, mức, trạng thái) |
| R2 | Trung bình | Luồng | `VehiclePassTest.kt:82` | Bước 7 của 013 chỉ nhận xác nhận khi cổng không tự mở. Cổng tự mở thì người trực không xác nhận, 10 phút sau ca ra "Blocked: hết hạn chờ", giống hệt lúc không ai trả lời. Đây là Expected chính của ca, và bước 8–10 cũng không chạy. Trái PB-096. Dòng này có từ trước đợt sửa | Cổng thật tự mở khi xe đạt đủ 3 bước: báo cáo ghi Blocked, không có Fail | Cho người trực ghi kết quả có hoặc không vào tệp như PB-096, "có" thì Fail, không trả lời thì ghi blocker rồi chạy tiếp bước 8–10 |
| R3 | Trung bình | Luồng | `VehicleRecordTest.kt:47, 78, 156, 203` | 035, 037, 041, 042 đăng ký 10 xe không xóa được mà không cần cờ nào. 018, 051 có `SF_TCVEH_DEV_READY`. TCUSER đã có cờ riêng cho dữ liệu không gỡ được (`SF_TCUSER_CREATE_ACCOUNTS`), TCFACE có `SF_TCFACE_CREATE_PROFILES` trên nhánh chờ gộp. Bàn giao dặn hỏi người dùng trước, nhưng lệnh chạy ghi trong bàn giao là `-PincludeTags=TCVEH` | Chạy cả nhóm TCVEH để thử các ca chỉ xem: web có thêm 10 xe | Thêm cờ, ví dụ `SF_TCVEH_CREATE_VEHICLES`, kiểm trong `registerVehicles` và ở đầu 6 ca có đăng ký xe |
| R4 | Cao | Logic | `VehiclePipelineTest.kt:530-532` | Bước 3 của 058 đọc nút bật ngay sau khi bấm và coi nút mờ là đạt. Web mờ nút trong lúc gửi request thì ca không kiểm câu báo mất kết nối nữa. Xếp Cao theo README (test pass sai) vì câu báo là ý chính của ca. Phần API từ chối ở bước 4 vẫn được kiểm | Nút mờ 1,5 giây khi đang gửi rồi bấm lại được, web không báo gì: bước 3 vẫn đạt | Đọc nút trước khi bấm. Nút bấm được thì sau khi bấm phải có câu báo |
| R5 | Trung bình | Luồng | `VehicleAlarmTest.kt:70-88` | 059 không nhờ ai tắt đèn. Lượt 1 không mở được trên web (bước 4 Blocked) nên đèn ở Tiền sát trùng còn sáng khi phát lượt 2. Người quan sát ghi đúng giờ sáng cũ thì phần ở Tiền sát trùng của bước 5 thành Blocked. Hết ca đèn thật vẫn sáng, lời nhắc chỉ có ở bàn giao, câu Blocked và log, ca Fail thì báo cáo không có câu này | Chạy 059 với đèn thật: người ở Tiền sát trùng chỉ được nhờ ghi giờ, không được nhờ tắt đèn | Thu ghi chép lượt 1 xong thì nhờ tắt đèn và chờ xác nhận rồi mới phát lượt 2. Thêm `onTeardown` nhờ tắt đèn ở 3 nơi như 058 nhờ nối lại camera, dùng cho cả 060 khi chưa mở được event |
| R6 | Thấp | Logic | `VehiclePassTest.kt:45` | Bước 4 của 003 đòi 5 box bằng 0 lúc 00:01:05. Xe khác qua cổng sau 00:00 thì box đúng vẫn lớn hơn 0, ca Fail sai | Một xe thật qua cổng lúc 00:00:30 | So với số đếm từ API nhật ký ngày mới, hoặc có lượt mới thì ghi blocker |
| R7 | Thấp | Logic | `VehiclePipelineTest.kt:81-86` | Bước 2 của 008 chưa kiểm dòng giá trị đang áp dụng trước khi lưu, Expected 2 có nêu dòng này | Dòng đang áp dụng trống hoặc sai số lúc mở trang: bước 2 vẫn đạt | Thêm `isApplied(block, original)` |
| R8 | Thấp | Logic | `VehicleVerificationTest.kt:377` | 022 không kiểm `SF_TCVEH_ZONE_COLORS` có đủ 2 màu | Dev chỉ khai 1 màu: chấm vùng cách ly không được so, ca vẫn đạt | Dùng bản `devTexts` có số lượng, truyền 2 |
| R9 | Thấp | Logic | `VehicleLogTest.kt:143` | 027 chọn lượt không phun theo COMPLIANCE "Not Performed". Xe chưa đăng ký mà vẫn phun (lượt 2 của 020) cũng có nhãn này nhưng EVIDENCE là "Video" | Chạy 020 rồi chạy 027: bước 2 Fail sai | Chọn dòng có SPRAYING "N/A" |
| R10 | Thấp | Luồng | `RegisteredVehiclesTest.kt:43-46` | 043 kiểm trang đầu có đủ xe Active, Disabled, Expired trước khi kiểm thanh công cụ và tên cột. Thiếu một loại thì Blocked che lỗi của bước 2, 3 | Danh sách nhiều trang, xe Expired ở trang 2, nút Export còn trên web: ca Blocked, không Fail | Kiểm bước 2, 3 trước |
| R11 | Thấp | Dữ liệu | `VehicleRecordTest.kt:306` | 047 nhập Valid to 01/01/2026 làm ngày sai nhưng không kiểm Valid from của xe ở `SF_TCVEH_EXPIRED_PLATE` | Xe có Valid from 01/06/2025: web lưu đúng quy tắc, ca Fail sai | Blocked ở bước 1 khi Valid from không sau 01/01/2026, ghi điều kiện vào `.env.example` |
| R12 | Thấp | Luồng | `VehicleRecordTest.kt:156-159` | Web đăng ký nhầm dòng lỗi thì 041 chỉ báo số xe mới, log chỉ có 6 biển hợp lệ, nên không có tên xe thừa cần gỡ (PB-125) | Web nhận cả dòng thiếu Vendor | Ghi `file.fresh` vào log trước khi bấm |
| R13 | Thấp | Logic | `VehicleRegistrationTest.kt:184` | Bước 4 của 038 chưa kiểm tiêu đề "Download Template" của khối bên phải | Khối mất tiêu đề: bước 4 vẫn đạt | Dùng `showsHeading` như 032 |
| R14 | Thấp | Luồng | `RegisteredVehiclesPage.kt:115` | `lockButton` là "nút còn lại", chỉ loại nút xóa có icon thùng rác. `setLock` bấm nút này ở 051 và khi trả xe đội xe của 049 | Dòng có nút chữ "Delete", chưa có nút khóa, web xóa không hỏi lại: xe bị xóa | Loại cả nút có chữ hoặc `title` Delete, Xóa như `offersDelete` |

R6–R14 không chặn gộp.

## Nhóm 001–020

Đã đối chiếu từng bước, dữ liệu, Expected của 20 ca. Lỗi: R1, R2, R6, R7.

**Lượt của lần chạy này.** Lượt nhận theo biển số và giờ từ lúc nhờ dev phát, lượt không đọc được biển thì loại thêm các lượt đã có từ trước. Khối trên trang phải chưa đúng điều kiện trước khi phát, nếu không là Blocked. Event của xe khác làm số đếm không kết luận được thì ca ghi Blocked, không Pass.

**Trả trạng thái.** Pipeline, thời gian khử trùng, thời gian cách ly đăng ký việc trả trước lần ghi đầu, chạy cả khi Fail hoặc Blocked, trả xong có chờ và đọc lại API.

## Nhóm 021–031

Lỗi: R8, R9. 029 đúng kịch bản mới: lưu thiếu lý do phải không có request, sau F5 so lại biển số, lý do, người nhập và giờ nhập, nhật ký vẫn là "Unknown" cả trên bảng và API. 030, 031 không còn phần Export.

## Nhóm 032–042

Lỗi: R3, R12, R13. Số xe đăng ký đúng TC: 035 1, 037 1, 041 6, 042 2. Biển do test sinh, đọc danh sách trước khi chọn, ghi log trước khi bấm. Web lỡ nhận dữ liệu sai ở 033, 034 thì ca dừng ngay ở lần đó và nêu id xe, không gửi lặp.

## Nhóm 043–058

Lỗi: R1, R4, R10, R11, R14.

**045.** Lệnh xóa đi qua `RefusedDeletes`: đúng máy QA, có cờ `SF_TCVEH_DELETE_DISPOSABLE`, GET chứng minh đúng xe, xe phải Disabled và không trùng xe của ca khác. Chỉ gửi một lệnh, mã ngoài 403, 404, 405 là Fail, sau đó đọc lại API và bảng.

**058.** Yêu cầu nối lại camera được đăng ký trước khi nhờ ngắt, chạy trước bước tắt pipeline, chạy cả khi Fail. Còn R4.

**Trả dữ liệu.** 046, 047, 049, 051 đăng ký việc trả trước lần ghi đầu. 051 khóa lại xe cả khi Fail.

## Nhóm 059–062

Lỗi: R1 (060), R5 (059). 054 không có code là đúng, đang chờ BA.

**059, 060.** Kết quả loa, đèn do 3 người quan sát ghi qua `AlarmLog`, thiếu ghi chép ở một nơi chỉ Blocked nơi đó. Các phần chạy qua `independently` nên Fail được giữ khi bước 4, 6 của 059 Blocked. Bật trước giây 55 là Fail, giây 55–60 không kết luận, bật muộn quá 5 giây là Fail nên đồng hồ lệch vài giây không cho Pass sai ở chiều muộn.

**062.** Nút lưu được kiểm sau khi đổi số trong ô nên không nhầm với nút mờ vì giá trị chưa đổi. Lỗi ở Farm Manager không che Pigpro. Giá trị lúc đầu trùng Data input thì Blocked.

## Các điểm khác được giao

**Dữ liệu cá nhân.** Không có biển số, tên người thật trong code, DisplayName, bàn giao. Thông báo nêu tên khóa cấu hình thay cho giá trị. Ảnh, video, trace của phiên tắt. Lỗi Playwright khi điền đã thay bằng câu không kèm giá trị. Còn một chỗ là R1.

**Nhóm quyền.** Mọi ca dùng `requireDefaultOperator`, `requireDefaultPermissions` so theo `PermissionMatrix` 11 chức năng. Không còn bộ 6 quyền cũ.

**Phần dùng chung.** `confirm` giữ hạn mặc định 10 phút, `find` chỉ đổi thông báo, `xlsx` cho tệp như cũ, `AlarmLog`, `SharedCameras` chỉ thêm. Nơi gọi của module khác không đổi hành vi.

**Loại lỗi hay gặp.** Không thấy vòng chờ nuốt lỗi, so trang với chính trang thay cho API, hay kết luận "không có" khi trang chưa tải xong. Ngày lấy theo giờ Việt Nam, qua 00:00 thì ghi Blocked. `Regex.escape` chỉ dùng trên chuỗi Kotlin, không dùng cho locator.

**Bước 19.** Ca có việc đều có thay đổi hoặc lý do. Không còn test của kịch bản đã bỏ, không có hai hàm cùng TC_ID, mọi khóa mới trong `.env.example` đều có code đọc.

## Phân loại TC lỗi

Chưa có lượt chạy web nên chưa có TC nào để phân loại. Danh sách ca có thể Fail vì web lệch TC ở bàn giao là dự đoán từ gap ngày 25/11, chưa được kiểm chứng.

## Đề xuất thêm vào PLAYBOOK

- Đã có mã bản ghi từ API thì tìm dòng trên bảng theo mã. Tìm theo tên thì hai bản ghi cùng tên gây strict mode, và câu lỗi mang theo tên. Phạm vi: `assertEvent` của TCVEH.
- Nút tự mờ trong lúc gửi request. Muốn dựa vào trạng thái mờ thì đọc trước khi bấm, hoặc đọc lại khi request đã xong. Phạm vi: TCVEH_058.
- Ca bật đèn hoặc thiết bị thật phải nhờ tắt ở teardown, giống yêu cầu nối lại camera. Phạm vi: TCVEH_059, 060.

## Việc tiếp theo

Sửa theo thứ tự R4, R1, R3, R5, R2 rồi báo commit mới để review lượt 2. R6–R14 sửa cùng lượt hoặc để sau khi gộp. Sau khi thêm cờ ở R3 thì cập nhật `.env.example` và bảng ghi dữ liệu trong bàn giao.

Câu hỏi mới cho TCVEH_013 bước 7: có tín hiệu nào của cổng (API, log) để kiểm "không tự mở cổng" không, hay luôn do người trực quan sát? Đề xuất giữ người quan sát ghi có hoặc không cho tới khi dev cấp tín hiệu.

## Lượt 2

Xem `d9beb11..25a1f5f7`, bỏ phần đến từ `integration/automation`. Code sửa lỗi nằm ở `b7bcf55`, `ddccba6`. Không chạy ca nào trên web, không gửi request tới QA.

### Hai commit gộp

Dựng lại phép gộp bằng `git show --remerge-diff`: `28d79bb` chỉ có xung đột ở `TRANG_THAI.md`, `25a1f5f7` ở `TONG_HOP_AUTOMATION.md`, `TRANG_THAI.md` và `SampleFiles.kt`. Hai commit không sửa thêm gì ngoài chỗ xung đột. Tài liệu giữ đủ dòng của cả hai bên.

`SampleFiles.kt` gỡ đúng: `writeZip` ghi từng tệp bằng `zip.add` của TCVEH rồi gọi `more(zip)` của TCFACE. `xlsx`, `zip` và `largeZip` đi qua hàm này, `heavyXlsx` tự ghi như trước khi gộp.

### Kết quả từng lỗi của lượt 1

| Mã | Kết quả | Bằng chứng |
| --- | --- | --- |
| R4 | Đã sửa | `assertStartStopped` đọc nút trước khi bấm. Thử 10 kiểu trang, bảng ở dưới |
| R1 | Đã sửa | `labelsById` so nguyên `href` của link. Mã `7f` không lẫn với `7f1`, `a7f`. Hai dòng cùng mã thì coi là không có. Câu lỗi chỉ ghi "có đúng 1 dòng của event vừa sinh", không có tên hay biển số. Hàm không lật trang, event ở trang 2 thì Fail như cách tìm cũ |
| R3 | Đã sửa | Đọc từng ca: `requireVehicleCreation()` là dòng đầu tiên của 018, 035, 037, 041, 042, 051, trước cả bước đọc API và mở trang. `registerVehicles` kiểm lại lần nữa. Không còn chỗ nào khác của TCVEH bấm đăng ký mà mong thành công. 033, 034 bấm đăng ký với dữ liệu sai, dừng ngay ở lần web lỡ nhận |
| R5 | Đã sửa | Xem mục 059, 060 ở dưới |
| R2 | Đã sửa | Cổng tự mở thì Fail, chưa trả lời sau 10 phút thì Blocked. Bước 8–10 chạy trước khi chờ câu trả lời. Phần nào Fail thì vẫn giữ được khi phần kia Blocked. Tệp chỉ ghi giờ không được coi là câu trả lời |
| R6 | Đã sửa | Box đọc trước, API đọc sau nên số lượt không ít hơn số box đã đếm. Box giữ số ngày cũ mà vượt số lượt mới thì Fail. Box giữ số ngày cũ mà không vượt thì ca Blocked và ghi rõ cần chạy lại, không Pass |
| R7 | Đã sửa | `isApplied(block, original)` so số nguyên vẹn, 1 không khớp với 10 |
| R8 | Đã sửa | Thiếu hoặc thừa màu thì ghi blocker, không so thiếu |
| R9 | Đã sửa | Chọn dòng SPRAYING "N/A", đúng nghĩa "lượt không phun" của TC. Xe máy và xe chưa đăng ký đều dùng được |
| R10 | Đã sửa | Bước 2, 3, 5 luôn được kiểm. Thiếu xe của trạng thái nào thì chỉ phần nhãn của trạng thái đó Blocked. `openRegistration` đã chờ có dòng nên không kết luận trên bảng trống |
| R11 | Đã sửa | Blocked ở bước 1, trước khi đăng ký trả dữ liệu và trước lần ghi đầu |
| R12 | Đã sửa | Log ghi biển của 4 dòng lỗi trừ dòng trùng biển, trước khi bấm. Còn thiếu dòng trùng biển, xem R18 |
| R13 | Đã sửa | Lý do không dùng `showsHeading` là đúng: hàm này tìm theo chữ, chip đầu tiên có cùng chữ nên khối mất tiêu đề vẫn đạt |
| R14 | Sửa phần lớn | Loại được nút xóa có chữ, `title`, `aria-label`, icon thùng rác. Còn sót vài dạng, xem R17 |

**Kiểu trang đã thử cho R4.** Dùng trang tự viết, trình duyệt ngắt mạng, câu báo được chờ tối đa 6 giây.

| Kiểu trang | Kết quả | Đúng mong đợi |
| --- | --- | --- |
| Nút mờ sẵn bằng `disabled` hoặc `aria-disabled`, không có câu báo | Đạt | Có |
| Bấm được, mờ 1,5 giây lúc gửi, không có câu báo | Fail | Có |
| Bấm được, mờ lúc gửi, câu báo hiện sau 4 giây | Đạt | Có |
| Bấm được, câu báo hiện 1 giây rồi tự tắt | Đạt | Có |
| Bấm được, không có câu báo | Fail | Có |
| Mờ 1 giây lúc tải rồi bấm được, không có câu báo | Fail | Có |
| Nhấp nháy mỗi 0,4 giây rồi mờ hẳn, không có câu báo | Fail | Có, vì có lúc bấm được |
| Mờ 4 giây lúc tải rồi bấm được, không có câu báo | Đạt | Không, nhưng 058 không gặp: bước 1 đã chờ nút bấm được và bước 3 không tải lại trang |

### 059, 060

- **Sau lượt 1.** Ghi chép có loa hoặc đèn "van-bat" thì nhờ tắt ở đúng nơi đó, xác nhận xong mới phát lượt 2. Lượt dừng trước khi có ghi chép thì nhờ cả 3 nơi. Ghi chép mỗi lượt chỉ gồm lượt vừa quan sát nên lần sáng cũ không làm lượt 2 Blocked.
- **Cuối ca.** Việc nhờ tắt được đăng ký trước khi đổi thời gian nên chạy sau cùng, việc trả thời gian không phải đợi. Chạy cả khi ca Fail hoặc Blocked, bỏ qua khi chưa phát lượt nào.
- **Không che lỗi gốc.** Ca đã Fail thì JUnit giữ lỗi gốc, phần trả lại đi kèm. Ca đang Blocked mà không ai xác nhận tắt đèn thì chuyển thành Fail, hợp lý vì thiết bị thật có thể còn bật.
- **Thời gian chờ.** Không ai trả lời từ đầu thì dừng sau 10 phút. Nơi đã không gửi ghi chép thì lượt sau không chờ nữa. Trường hợp xấu nhất, mọi người đều trả lời sát 10 phút, khoảng 95 phút cho 059 và 115 phút cho 060. Dự án không đặt hạn chờ chung cho mỗi ca nên JUnit không ngắt giữa chừng. Mức này chấp nhận được với ca `manual`.

### SharedCameras

Đủ 6 khóa `SF_TCVEH_*_CAMERAS`, cùng tên với khóa mà `gateOf` đọc. Giá trị được tách bằng `|`, bỏ khoảng trắng, so nguyên từng id, không phân biệt hoa thường. Id là phần đầu của id khác không bị nhận nhầm. `SharedCamerasOfflineTest` có kiểm cả ba điều này.

### Lỗi mới

R15–R17 nằm trong code đã có ở `ba17d1e`, không do nhánh này thêm vào. Lượt 1 bỏ sót.

| Mã | Mức | Loại | File:dòng | Vấn đề | Tình huống hỏng | Đề xuất |
| --- | --- | --- | --- | --- | --- | --- |
| R15 | Trung bình | Chạy | `VehicleGatePage.kt:157`, `PanelPage.kt:100`, `VehiclePipelineTest.kt:176` | `runningFrame()` thấy khung xanh rồi mới đọc chữ, màu, icon bằng nhiều lệnh. Khung mất giữa chừng thì Playwright chờ hết 10 giây rồi ném `TimeoutError`, `waitUntil` hiểu là hết giờ và trả false | 009 bước 9: pipeline đã dừng, khung xanh mất đúng, ca vẫn Fail "khung xanh mất, Zone chọn lại được" | Thêm hàm chỉ hỏi khung xanh có đang hiện không bằng một lệnh `isVisible`, dùng ở mọi chỗ chờ mất. Các chỗ khác ở bảng dưới |
| R16 | Trung bình | Logic | `PanelPage.kt:79`, `VehicleGatePage.kt:190, 293, 308` | `havingText(mã)` so trên toàn bộ chữ của khối, Playwright nối chữ các thẻ liền nhau không có khoảng trắng. Tên "Gate cam 1" đứng trước "CAM-1 · 2 zone" thành "Gate cam 1CAM-1 · 2 zone", mã không còn đứng riêng nên không khớp | Trang dựng đúng bố cục TC 005 mà giữa hai thẻ không có khoảng trắng: `camera()`, `perCamera()`, `tile()` đều trả null. Các ca tick camera, mở hộp vẽ vùng hoặc đọc ô video (005, 009–011, 019, 022–024, 028, 031, 051, 058–060) Fail hoặc Blocked dù web đúng | Lọc bằng `setHas(page.getByText(word(mã)))`, so theo từng thẻ. Đã thử: tìm đúng dòng, đúng ô, không lẫn `CAM-1` với `CAM-10`. Thêm bài offline theo bố cục TC 005, 010, 011 |
| R17 | Trung bình | Logic | `VehicleGatePage.kt:205-206` | `isPlaying(mã)` lấy `div` nhỏ nhất có mã rồi tìm video trong đó. TC 011 đặt mã ở thanh dưới, thanh này là `div` riêng thì bên trong không có video | 009 bước 2, 024 bước 2: hình đang hiện mà hàm trả false, ca Fail | Lấy `div` nhỏ nhất có cả mã lẫn `video, img`. Đã thử cùng trang với R16 |
| R18 | Thấp | Luồng | `VehicleRecordTest.kt:164-165` | 041 so tập biển mới nên không thấy trường hợp web nhận lại dòng trùng biển hoặc ghi đè xe đã có | Web ghi đè chủ xe của biển trùng: bước 2 vẫn đạt | So thêm số xe và hồ sơ của biển trùng trước, sau |
| R19 | Thấp | Luồng | `RegisteredVehiclesPage.kt:114-117`, `RegisteredListPage.kt:40` | `lockButton` còn nhận nhầm nút xóa có `title="XÓA HỒ SƠ"` viết hoa có dấu, `title` ở thẻ bao ngoài, `data-tooltip`, icon `lucide-delete`, `fa-trash`, ảnh thùng rác, hoặc không có tên. `pressLock` bấm nút đầu tiên | Nút xóa kiểu này đứng trước nút khóa thì bị bấm. Hộp xác nhận chỉ được bấm theo chữ khóa, mở khóa nên rủi ro nhỏ | Chỉ bấm khi còn đúng một nút, khác một thì Blocked. Dùng lại cách nhận nút xóa của `DeleteControlsPage` |
| R20 | Thấp | Luồng | `VehiclePipelineTest.kt:510` | 058 ngắt camera đầu của khu vực mà không gọi `SharedCameras.keyOf` như TCWALL, TCCPB | Camera này cũng khai cho module khác đang chạy: ca kia Fail vì mất kết nối | Kiểm trước khi nhờ người ngắt |
| R21 | Thấp | Trình bày | `SampleFiles.kt:40-51` | `heavyXlsx` lặp phần ghi tệp đệm của `largeZip` | Không ảnh hưởng kết quả | Gọi qua `writeZip` |

R18–R21 không chặn gộp.

**Giới hạn của R16, R17.** Chưa ca TCVEH nào chạy trên web nên chưa biết web có khoảng trắng giữa các thẻ, thanh dưới có phải `div` hay không. Hai lỗi đã dựng lại trên trang tự viết theo bố cục của TC. Web dùng React thường không có khoảng trắng giữa hai thẻ, vì vậy cần sửa trước lần chạy đầu tiên.

### Chỗ chờ mất mà đọc nhiều lệnh

Trang tự viết, phần tử mất hoặc đổi sau 0,2–0,7 giây, mỗi kiểu 30 lần. Hạn chờ rút còn 6 giây và hạn mỗi lệnh còn 2 giây để đo nhanh, tỷ lệ trên web sẽ khác.

| Chỗ chờ | Trả false sai |
| --- | --- |
| 009 bước 9, `runningFrame() == null` | 10/30 |
| Đối chứng, một lệnh `isVisible` cho cùng khung | 0/30 |
| 041, 048 `clearUpload`, `fileFrame() == null` | 12/30 |
| 022 bước 7, `zoneRows().size` giảm 1 | 2/30 |
| 010 bước 4, `perCamera()?.running == false` | 1/30 |
| `keepStopped`, chờ nút tắt bấm được trong lúc nút đang mất | 1/30 |

- `clearUpload` và 022 chỉ gặp khi web gỡ phần tử sau lúc bấm một nhịp. Web gỡ ngay khi bấm thì không gặp.
- **058 bước 3** theo chiều ngược lại: khung xanh hiện rồi mất giữa lúc đọc thì `waitUntil` trả false và `assertFalse` đạt. Khung hiện 0,3 giây bị bỏ sót 4/30 lần, hiện 1 giây bị bỏ sót 1/30 lần. Bước 5 vẫn kiểm API nên không xếp mức Cao. Sửa cùng R15.
- 059, 060 không chờ phần tử mất. Các bảng xe, nhật ký đọc bằng một lệnh nên không bị.
- Ngoài TCVEH, `FacePassSupport.kt:59`, `FacePipelineTest.kt:69`, `PlacementSaveTest.kt:91` cũng chờ `runningFrame() == null`. Mới đọc code, chưa dựng lại, không thuộc nhánh này.

### Kết quả chạy

| Kiểm tra | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 55 lớp offline, chia 4 nhóm | 372 bài (102, 97, 107, 66), 0 Fail, 0 Skip |
| Dry-run TCVEH gồm `manual` | 61 bài, 61 mã, không trùng. Thiếu 054 là đúng |
| Dry-run toàn dự án | 847 bài, 475 mã, không trùng |
| `git diff --check d9beb11 25a1f5f7` | Sạch |
| `secretScan` | Đạt ở mọi lượt chạy |

Nhánh đã chứa `3d1c87c` nên đây cũng là kết quả gộp thử. Không chạy ca nào trên web.

**Thử làm sai code.** Đổi 8 chỗ trên bản clone tạm: đọc nút sau khi bấm, nới mức so box, bỏ loa khỏi phần còn bật, so `href` theo phần đầu, đảo câu trả lời về cổng, đặt hạn chờ riêng từng nơi, đổi mặc định của cờ đăng ký xe thành true, so ngày bằng nhau là muộn hơn. Bài offline bắt được 7. Chỗ lọt là mặc định của `SF_TCVEH_CREATE_VEHICLES`, vì bài hiện có đặt sẵn "false". Nên thêm bài để trống khóa này.

### Điểm khác giữa web và TC, câu hỏi mới

Không có. Không chạy web nên không ghi nhận điểm khác nào, không có câu hỏi mới cần chốt.

### Đề xuất thêm vào PLAYBOOK

- Chờ phần tử mất thì chỉ hỏi có đang hiện không bằng một lệnh. Hàm đọc chữ, màu bằng nhiều lệnh ném `TimeoutError` khi phần tử mất giữa chừng, `waitUntil` đổi thành false.
- `setHasText` nối chữ các thẻ liền nhau không có khoảng trắng. Tìm khối theo mã đứng riêng thì dùng `setHas(getByText(...))`.

### Việc tiếp theo

Phiên viết sửa R15–R17, thêm bài offline cho khung mất giữa chừng và bố cục TC 005, 010, 011. R18–R21 sửa cùng lượt nếu tiện. Lượt 3 chỉ cần xem phần sửa này. Các mục còn lại của lượt 1 không cần xem lại.
