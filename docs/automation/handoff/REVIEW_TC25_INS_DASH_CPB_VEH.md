# Review TC25_INS_DASH_CPB_VEH

Commit: code `b5bff04`, tài liệu `04a964b`, nền `3df209b` · Ngày: 25/12/2026 · Kết luận: **Cần sửa** (R1, R2)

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
