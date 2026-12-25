# Review TC25_INS_DASH_CPB_VEH

Commit: code `b5bff04`, tài liệu `04a964b`, nền `3df209b` · Ngày: 25/12/2026 · Kết luận lượt 1: **Cần sửa** (R1, R2) · Kết luận lượt 2: **Đạt ở mức code, riêng TCVEH_017 chờ lượt 3** · Kết luận lượt 3: **Đạt ở mức code**, xem cuối file

Phạm vi: TCINS_008, 010, 011, TCDASH_026, TCCPB_010, TCVEH_017, 020. Đọc live Testcases A–I, cột A khớp dòng 36, 38, 39, 167, 247, 450, 453. Đọc thêm cột G của các ca dùng chung lời nhắn `WASHED`, và TCEVT_001, 003 để biết cách đếm 4 box.

## Kết quả chạy

Không chạy trên web, không gửi request tới QA. Cả 7 TC **Chưa chạy**.

| Kiểm | Kết quả |
|---|---|
| Biên dịch | Đạt |
| Bài offline: EventBoardTest 6, InstallationFixturesTest 3, ZoneGeometryTest 3, MonitoringOfflineTest 4, TableFileTest 3, PigHistorySpecTest 7, SecretCaseMatchingTest 3 | 29/29 đạt |
| Dry-run 7 TC | Đủ 7, mỗi mã một lần |
| Dry-run toàn dự án | 507 bài, 475 TC_ID, không trùng |
| Hàm TC_ID trong code so với `3df209b` | 477 mã ở cả hai bản, không trùng |
| `git diff --check 3df209b..04a964b` | Đạt |
| `:tests:secretScan` | Đạt |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Logic, lỗi mới | `InstallationFarmTest.kt:80-84, 425-429` (TCINS_008 bước 6) | Tệp `alarm-observed.confirmed` chỉ có một mốc giờ, dùng cho cả "đã bật" lẫn "dừng quan sát vì không bật". Test chỉ phân biệt bằng số giây nên loa hoặc đèn hỏng vẫn có thể ra Đạt. | TC yêu cầu quan sát đúng 5 giây. Event 21:00:00, loa không kêu, người quan sát dừng và ghi 21:00:05. Hiệu số 5 giây, điều kiện `<= 5` đúng, bước 6 Đạt. Giờ ghi tới giây nên dừng ở 5,9 giây cũng có thể ra 5. | Tách kết quả khỏi giờ, ví dụ thêm mốc riêng cho trường hợp thiếu loa hoặc đèn, có mốc đó là Fail. Cách nhỏ nhất: lời nhắn yêu cầu khi thiếu thì ghi giờ muộn hơn event ít nhất 30 giây. Nhắc hai người dùng cùng nguồn giờ. |
| R2 | Trung bình | Logic, lỗi mới | `VehiclePassSupport.kt:312-320`; `VehiclePassTest.kt:322-325, 330, 339` (TCVEH_020 bước 3, 4, 6, 7) | Event ở camera của chính khu vực đang phát lượt, không ghi biển số, bị coi là "event khác". Ca dừng Blocked và nhắc dev tắt pipeline của camera khác. Pre-condition của 020 đã bảo đảm không có event nào khác, nên event này chỉ có thể do lượt vừa phát. Đây đúng là lỗi TC cần bắt. | Lượt 1 đạt nhưng web sinh event Medium ở camera cách ly, nội dung không có biển số, chuông hiện 1. `badge <= otherEvents.size` là 1 <= 1 nên bước 3 qua, sau đó `requireNoOtherEvent` ra Blocked. | Ở 020, event mức Critical, High, Medium tại camera hoặc Zone của khu vực, có giờ từ `pass.since`, tính là của lượt và Fail. Chỉ Blocked khi event ở camera ngoài khu vực. Dùng chung điều kiện `sameArea` của `assertNoEvent`, thêm bài offline. |
| R3 | Thấp | Logic, lỗi mới | `EventBoard.kt:45`, `VehiclePassSupport.kt:301-309` (TCVEH_017 bước 5) | Trường hợp như R2 chỉ ghi blocker. Không ra Đạt, ca vẫn chạy tiếp, và bước 9 bắt buộc event có biển số nên web không bao giờ ghi biển số thì ca vẫn Fail. Phần còn sót là event của lượt đạt thiếu biển số trong khi event của lượt 2 có. | Lượt 1 sinh event Medium ở camera khu vực, không có biển số; lượt 2 sinh event Critical có biển số. Ca kết thúc Blocked. | Đối chiếu nhật ký theo `areaId`: từ `pass.since` tới lúc đọc chỉ có một dòng của lượt này và event thuộc loại của Vehicle Access Control tại camera khu vực thì Fail. Có lượt khác hoặc event loại khác thì giữ Blocked. |
| R4 | Thấp | Luồng, lỗi mới | `InstallationFarmTest.kt:195-197` (`auditFarm`, TCINS_010) | Tên AI service của rửa xe, cách ly được đòi trước khi đăng nhập. Thiếu tên thì Blocked ngay, chưa kiểm được Total Cameras 30/38 của bước 1. | Bỏ trống `SF_TCINS_WASH_SERVICE`: ca dừng, lỗi thiếu camera ở bước 1 không lộ ra. | Kiểm tổng số và số dòng của bước 1 trước, đọc tên AI service khi vào bước 2. |
| R5 | Thấp | Dữ liệu, có sẵn, ngoài phạm vi | `VehiclePassSupport.kt:337` (`MISSED`, TCVEH_015) | Lời nhắn cho dev chọn 1 vùng bất kỳ, gồm cả bánh xe. Cột G hiện tại: bỏ phun mặt sau xe, các mặt cần phun là mặt trước, 2 bên, mặt sau. | Dev chỉ bỏ phun bánh xe: theo TC lượt vẫn đạt, test báo Fail sai. | Đổi lời nhắn theo cột G khi sửa 015. |

## Đối chiếu từng ca

Tên hàm, tag TC_ID, tiền tố DisplayName và Scenario Type khớp ở cả 7 ca.

- **TCINS_008**: các bước 1–5, 7–10 khớp, số bước trong thông báo đã theo bản 10 bước. Bước 6: thiếu xác nhận là Blocked, quá 5 giây là Fail, quan sát trước event là Blocked. Còn R1.
- **TCINS_010**: so từng mã với cột G. TC1 22 analog, 7 IP, 1 FaceID, tổng 30, PPE 20. TC2 30 analog, 7 IP, 1 FaceID, tổng 38, PPE 28. Không mã nào thiếu, dư hoặc gán sai. So AI service ở cả bảng Camera Management và `aiModels`, bắt được gán trùng và nhãn "No AI" còn sót.
- **TCINS_011**: dùng chung `readInventory`, nhận 30/38. Bỏ kiểm `models.isNotEmpty()` không làm mất phép kiểm vì mọi mã trong bảng gán đều có AI service. 12 bước khớp.
- **TCDASH_026**: chọn "6 months" trước khi kiểm 6 nhãn. Lỗi ở bước 1–7 ném ra trước `blocked(7)` nên không bị che, trừ các bước sau một fixture còn thiếu. `restoreWeekAfter` trả bộ lọc về "7 days" cả khi lỗi, chạy trước `blocked(7)`. Tooltip có nhiều hơn một số thì bước 5 chưa kiểm được "từ 1 trở lên", lý do Blocked cuối ca đã nêu nhãn còn thiếu.
- **TCCPB_010**: điều kiện ngày 2 tới ngày áp chót đúng nguyên văn Pre-condition, không chặn thừa. Ngày 30 của tháng 31 ngày: D−29 là ngày 1 cùng tháng, không bấm ‹, D−31 lùi 1 tháng. Ngày 02/03 năm thường: D−29 là 01/02, D−31 là 30/01, lùi 2 tháng, `navigateCalendarTo` hỗ trợ tới 2 tháng. Ngày 31 và ngày cuối tháng bị loại theo TC. D−31 không bao giờ cùng tháng hiện tại.
- **TCVEH_017**: lời nhắn lượt 2 khớp cột G. Bước 5 còn R3.
- **TCVEH_020**: bước 7 chỉ xét Critical, High, Medium cho lượt 1, khớp cột I. Còn R2.

## Phép đo 4 box

- Event khác đến giữa chừng: box tăng đúng bằng số event khác theo mức và ngày thì không Fail, tăng nhiều hơn thì Fail. Box được đọc trước danh sách API và phải đứng yên 5 giây, nên độ trễ của box ra Blocked, không ra Đạt.
- Event Low không vào box theo TCEVT_003, code bỏ Low khỏi số mong đợi là đúng. Box vẫn tăng vì Low thì Fail đúng.
- Tỉ lệ báo động giả: theo TCEVT_003, event mới không làm đổi tỉ lệ, chỉ đổi khi event đổi trạng thái. Tỉ lệ tăng mà tổng Resolved và False Positive giữ nguyên thì Fail, tổng đổi thì Blocked. Hợp lý.
- Qua 00:00: `today` đọc lại mỗi lần, so ngày của hai lần đọc rồi ra Blocked cho phần box. Event có biển số của lượt vẫn Fail.

## Lời nhắn WASHED

TCVEH_003, 013, 014, 016, 017, 018, 020, 028 đều ghi ở cột G "rửa sơ bộ đạt (phun đủ mặt trước, 2 bên, mặt sau)". Lời nhắn mới khớp cả 8 ca, không đổi phép kiểm nào.

## Bảo mật và quy ước

Code thêm mới không có tên người, mã yêu cầu, URL, IP, mật khẩu hay token. Hai biến mới trong `.env.example` để trống. `newEvents` đã xóa, `EventsPage.NEW_EVENTS` còn nơi dùng ở TCUXUI. Test không gọi `Page`, `Locator` trực tiếp ở phần sửa, không có `Thread.sleep`. TCINS lấy token qua `loginSystemAdmin` dùng chung.

## Phân loại TC lỗi

Chưa có lượt chạy trên web nên không có TC lỗi để phân loại.

## Đề xuất thêm vào PLAYBOOK

- Xác nhận của người quan sát phải tách kết quả (có, không) khỏi giờ. Chỉ nhận giờ thì lần quan sát không đạt có thể bị hiểu là đạt.
- Khi Pre-condition bảo đảm không có event khác, event tại camera của khu vực là của lượt vừa phát, không ghi Blocked.

## Điểm cần người phụ trách QA chốt

- TCVEH_017 không yêu cầu dừng camera khác như 020. Có thêm Pre-condition này không? Có thì bước 5 kết luận được như 020, không cần đối chiếu thêm.

## Việc tiếp theo cho topic code

1. Sửa R1: tách kết quả quan sát loa, đèn khỏi mốc giờ.
2. Sửa R2: ở TCVEH_020, event tại khu vực đang phát lượt là Fail. Thêm bài offline.
3. R3, R4 nên sửa cùng lượt. R5 để khi làm TCVEH_015.
4. Chạy lại biên dịch, bài offline, dry-run và secretScan, rồi gửi hash mới.

# Lượt 2

Commit: code `1a8306e`, tài liệu `e11f5a0`, `9e1f33b` · So với `04a964b` · Ngày: 25/12/2026 · Kết luận: **Đạt ở mức code, riêng TCVEH_017 chờ lượt 3**

Đọc lại live A–I: TCINS_008 dòng 36, TCINS_010 dòng 38, TCVEH_015 dòng 448, TCVEH_017 dòng 450, TCVEH_020 dòng 453. Cột A khớp.

## Kết quả chạy

Không chạy trên web. 7 TC và TCVEH_015 **Chưa chạy**.

| Kiểm | Kết quả |
|---|---|
| Biên dịch lại `:tests:compileTestKotlin` | Đạt, không có cảnh báo |
| Bài offline: AlarmReportTest 6, EventBoardTest 9, InstallationFixturesTest 3, ZoneGeometryTest 3, MonitoringOfflineTest 4, TableFileTest 3, PigHistorySpecTest 7, SecretCaseMatchingTest 3 | 38/38 đạt |
| Dry-run 7 TC và TCVEH_015 | Đủ 8, mỗi mã một lần |
| Dry-run toàn dự án | 516 bài, 475 TC_ID, không trùng |
| Tập TC_ID trong code so với `3df209b` | Giống hệt |
| `git diff --check 3df209b..9e1f33b` | Đạt |
| `:tests:secretScan`, 4 khóa | Đạt |

## Các lỗi lượt 1

| Mã | Kết quả | Bằng chứng |
|---|---|---|
| R1 | Đã sửa | Gọi thẳng `AlarmReport` với từng dạng tệp, xem bảng dưới. Loa hoặc đèn hỏng không còn ra Đạt |
| R2 | Đã sửa | Event Critical, High, Medium ở khu vực, không ghi biển số, giờ từ lúc phát: tính là của lượt, bước 3, 4 Fail. Event ở camera ngoài khu vực: Blocked, và chỉ dừng sau khi đã xét event của lượt. Bước 7 loại event có biển số lượt 2 trước khi xét phần còn lại nên không Fail sai |
| R3 | TC đổi sau commit, kiểm lại ở lượt 3 | F450 live đã thêm Pre-condition không có event nào khác, dev tạm dừng pipeline AI của các camera khác, giống TCVEH_020. Code tại `9e1f33b` còn đối chiếu `SF_TCVEH_EVENT_TYPES` và nhật ký theo Pre-condition cũ |
| R4 | Đã sửa cho bước 1, 2 | Thiếu tên AI service vẫn kiểm tổng số, mã camera, IP, Zone, Edge, trạng thái và nhãn "No AI" rồi mới Blocked. Lỗi ở các phần đó ném ra trước nên không bị che. Phần còn lại xem R7 |
| R5 | Đã sửa | Lời nhắn "bỏ phun mặt sau xe, vẫn phun mặt trước, 2 bên" khớp cột G. Không còn nơi gọi `MISSED` |

Các dạng tệp `alarm-observed.confirmed` đã thử:

| Dạng | Kết quả |
|---|---|
| `khong-bat` ở một hoặc cả hai dòng | Fail |
| Muộn 5,4 giây, 6 giây | Fail |
| Đúng 5 giây | Đạt |
| Thiếu dòng, trùng dòng, dùng dấu hai chấm, chỉ ghi giờ không có ngày | Chờ tiếp, hết 10 phút thì Blocked |
| Giờ dạng `Z` hoặc múi giờ khác, quy đổi đúng | So đúng theo thời điểm |
| Không ghi múi giờ | Hiểu là giờ Việt Nam |
| Giờ trước event | Blocked. Nếu thiết bị còn lại không bật thì Fail |
| BOM UTF-8, CRLF, dòng trống cuối | Đọc đúng |
| UTF-16 | Không đọc được, chờ rồi Blocked |
| Tệp của lượt chạy trước | Không bị đọc, mỗi lượt có thư mục riêng |

## Còn lại, mức Thấp, không chặn

| Mã | Loại | file:dòng | Mô tả | Đề xuất |
|---|---|---|---|---|
| R6 | Luồng, lỗi mới | `AlarmReport.kt` `parse`, `InstallationFarmTest.kt` TCINS_008 bước 6 | Người quan sát ghi "không bật" có dấu thì tệp bị coi là chưa đủ. Chờ 10 phút rồi Blocked với lý do "thiếu kết quả", trong khi loa hỏng thật. Không ra Đạt sai. | Nhận thêm "không bật", "khong bat". Khi tệp có nội dung mà sai dạng thì ghi log ngay để người quan sát sửa |
| R7 | Luồng, phần còn của R4 | `InstallationFarmTest.kt` `auditFarm`, TCINS_010 | Thiếu tên AI service thì dừng ở bước 2 của TC1, nên chưa kiểm được 38 camera của TC2 ở bước 7 và Camera Wall của cả hai trại. | Có thể hoãn Blocked tới cuối ca. Có đủ tên thì không ảnh hưởng |

## Ngoài phạm vi, có sẵn

- TCVEH_018 bước 5 (dòng 451): TC ghi "Denied Entries" tăng 1, "Unknown Plates" không tăng. `VehiclePassTest.TCVEH_018` đang đòi "Unknown Plates" tăng 1 và không kiểm "Denied Entries", nên web đúng TC sẽ bị Fail sai. Cần sửa ở lượt làm TCVEH_018.
- TCVEH_020 bước 6 và các ca dùng `assertEvent` cần event có biển số. TC yêu cầu tìm event theo biển số nên giữ nguyên.

## Hồi quy

Bảng gán camera, 30/38, TCINS_011, TCDASH_026, TCCPB_010, lời nhắn `WASHED`, phép tính 4 box, tỉ lệ báo động giả và qua 00:00 không đổi so với lượt 1. Phần thêm mới không có tên người, mã yêu cầu, URL, IP, mật khẩu hay token, không có code chết. `SF_TCVEH_EVENT_TYPES` trong `.env.example` để trống.

## Việc tiếp theo

TCVEH_017 chờ commit mới và review lượt 3 trước khi tích hợp nhóm. R6, R7 sửa khi thuận tiện. TCVEH_018 cần đưa vào danh sách sửa của module xe. Sau khi có môi trường, chạy 8 ca trên web rồi mới kết luận Pass.

# Lượt 3

Commit: code `6b95724`, tài liệu `2214c2a` · So với `9e1f33b` · Ngày: 25/12/2026 · Kết luận: **Đạt ở mức code**

Đọc lại live A–I: TCVEH_002 dòng 435, TCVEH_017 dòng 450, TCVEH_018 dòng 451, TCVEH_029 dòng 462. Cột A khớp. Kết luận chỉ gồm 7 ca của nhóm, bước 4 của TCVEH_002 và bước 5 của TCVEH_018.

## Kết quả chạy

Không chạy trên web. Tất cả các ca **Chưa chạy**.

| Kiểm | Kết quả |
|---|---|
| Biên dịch lại `:tests:compileTestKotlin` | Đạt, không có cảnh báo |
| Bài offline: AlarmReportTest 8, EventBoardTest 8, InstallationFixturesTest 4, ZoneGeometryTest 3, MonitoringOfflineTest 4, TableFileTest 3, PigHistorySpecTest 7, SecretCaseMatchingTest 3 | 40/40 đạt |
| Dry-run 7 TC và TCVEH_002, 015, 018 | Đủ 10, mỗi mã một lần |
| Dry-run toàn dự án | 518 bài, 475 TC_ID, không trùng |
| Tập TC_ID trong code so với `3df209b` | Giống hệt, 477 mã |
| `git diff --check 3df209b..2214c2a` | Đạt |
| `:tests:secretScan`, 4 khóa | Đạt |

## Các mục của lượt này

| Mục | Kết quả | Bằng chứng (đọc code và bài offline) |
|---|---|---|
| R3, TCVEH_017 bước 5 | Đã sửa | Dùng `scopeOf` như TCVEH_020, đúng F450 mới. Event của lượt 1 được xét xong trước khi nhờ dev phát lượt 2, nên event Critical của lượt 2 không làm lượt 1 Fail. Event ngoài khu vực, không ghi camera hoặc có giờ trước lượt: ghi blocker, ca chạy tiếp lượt 2 rồi kết thúc Blocked |
| Gỡ `SF_TCVEH_EVENT_TYPES` | Đã sửa | Không còn trong code, `.env.example` và tài liệu, trừ phần lịch sử của file review này. Không còn hàm hay tham số thừa |
| Hồi quy TCVEH_020 | Không đổi kết quả | Bước 3, 4 vẫn xét event của lượt trước rồi mới Blocked vì event khác. Bước 7 vẫn loại event của lượt 2 trước khi xét phần còn lại |
| R6, TCINS_008 | Đã sửa | Có dấu, không dấu, chữ hoa, NFC, NFD, dấu cách hay gạch nối đều nhận là không bật. Tệp sai dạng được cảnh báo ngay, mỗi nội dung một lần. Log chỉ ghi nhãn mốc, không ghi nội dung tệp. Tệp trống thì chờ, không cảnh báo |
| R7, TCINS_010 | Đã sửa | Thiếu một hoặc cả hai tên vẫn kiểm hết hai trại: số AI service, không trùng, có đủ các tên đã biết. Sai thì Fail trước. Blocked chỉ ở cuối ca và nêu đúng khóa thiếu, nên tên chưa biết không thể ra Đạt |
| TCVEH_018 bước 5 | Đúng TC | "Denied Entries" tăng đúng 1. "Unknown Plates" được so với số ở bước 1, sau khi lượt đã có trong API và Recent results |
| TCVEH_002 bước 4 | Đúng TC | Đếm lượt hôm nay có biển "Unknown", không phân biệt hoa thường. Không còn đếm biển chưa đăng ký. API có lượt trống biển số thì ghi blocker, ca không ra Đạt |

## Còn lại, mức Thấp, không chặn

| Mã | Loại | file:dòng | Mô tả | Đề xuất |
|---|---|---|---|---|
| R8 | Thông báo, lỗi mới | `EventBoard.kt` `otherEventNote` | Event khác thiếu camera hoặc giờ thì lý do Blocked ghi "camera null lúc null". Kết luận Blocked vẫn đúng | Ghi "không rõ camera", "không rõ giờ" |

TCVEH_002 dựa vào chữ "Unknown" của TC. Nếu API trả chữ khác cho lượt không đọc được biển thì bước 4 Fail sai, hoặc không phát hiện được khi box cũng đang là 0. Cần đối chiếu giá trị này với response thật trước khi kết luận lần chạy đầu.

## Đã biết, để lượt làm module TCVEH, không tính lỗi lượt này

- TCVEH_029: code vẫn là kịch bản Export nhật ký đã bỏ. TC live là lượt xe biển mờ, Operator nhập lý do và biển số ở chi tiết event. Không dùng kết quả chạy của hàm này cho TCVEH_029 trước khi viết lại.
- TCVEH_018 bước 3: code còn đòi nhãn "Not Whitelisted", TC chỉ có "Not Scheduled". Web đúng TC sẽ bị Fail sai ở bước này, nên chưa kết luận Đạt cho cả ca TCVEH_018.

## Việc tiếp theo

Nhóm có thể tích hợp ở mức code. Không có điểm mới cần người phụ trách QA chốt. Khi có môi trường, chạy các ca trên web rồi mới kết luận Pass.
