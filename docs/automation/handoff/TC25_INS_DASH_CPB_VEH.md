# TC25_INS_DASH_CPB_VEH — 7 TC sửa theo Testcases ngày 25/12/2026

Ngày: 25/12/2026 · Đọc sheet lúc: 16:57 (đọc lại sau khi sửa code, nội dung khớp) · Mốc TC: 16:30 ngày 25/12/2026 · Nhánh `fix/tc25-ins-dash-cpb-veh` từ `3df209b` · Code `b5bff04`

## Testcase

Đọc A–I trên Testcases, cột A khớp cả 7 mã: TCINS_008 dòng 36, TCINS_010 dòng 38, TCINS_011 dòng 39, TCDASH_026 dòng 167, TCCPB_010 dòng 247, TCVEH_017 dòng 450, TCVEH_020 dòng 453. Tập TC_ID của dự án không đổi (477).

| TC_ID | Lệch so với TC | Đã sửa |
|---|---|---|
| TCINS_008 | Code theo bản 9 bước, thiếu bước 6 quan sát loa và đèn | Thêm mốc `alarm-observed`: quá 5 giây sau event là Fail, chưa có xác nhận hoặc giờ quan sát trước event là Blocked. Bước 7–10 đánh số lại theo TC |
| TCINS_010 | Code ghi 29/37 camera, bảng gán AI cũ và chỉ có 8–9 mã | Kiểm 30/38 camera, bảng gán đủ mọi mã theo cột G, so trên bảng Camera Management và API `aiModels`. Camera nào còn nhãn "No AI" là Fail |
| TCINS_011 | Dùng chung `inventory()` nên cũng đòi 29/37 | Nhận 30/38 camera. 12 bước đã khớp, giữ nguyên. Không cần tên AI service |
| TCDASH_026 | Bước 1 coi 6 tháng là mặc định; bước 2, 5 chưa kiểm số camera ngoại tuyến | Chọn "6 months" rồi mới kiểm 6 nhãn tháng. Tooltip phải có số camera ngoại tuyến, bước 5 từ 1 trở lên. Request bước 7 đã là `range=30d`, giữ nguyên |
| TCCPB_010 | Blocked khi ngày còn hạn cùng tháng hiện tại | Bỏ điều kiện này. Kiểm lịch ở đúng tháng tại bước 7, 9. Nút › chỉ kiểm hết mờ khi ngày còn hạn ở tháng trước |
| TCVEH_017 | Bước 5 đo box "New Events" không còn trong TC; lời nhắn lượt 2 không nêu bỏ phun bên hông | Đo 4 box ở AI Events, lời nhắn cho dev theo cột G |
| TCVEH_020 | Bước 4 đo box "New Events"; bước 3, 7 báo Fail sai khi có event khác hoặc API trả event Low | Đo 4 box, tách event khác, bước 7 chỉ xét mức Critical, High, Medium |

## File đã thêm hoặc sửa

- `installation/InstallationFixtures.kt`, `InstallationFarmTest.kt`: bảng gán, số camera, bước loa và đèn.
- `installation/InstallationFixturesTest.kt`: bài offline cho bảng gán và số camera.
- `dashboard/DashboardOverviewTest.kt`, `playback/PlaybackCalendarTest.kt`: chỉ sửa ca 026 và 010.
- `vehicle/EventBoard.kt`: so 4 box trước và sau lượt xe. `vehicle/EventBoardTest.kt`: bài offline.
- `vehicle/VehiclePassSupport.kt`, `VehiclePassTest.kt`: đọc 4 box bằng `EventsPage.summaryValues`, `falsePositiveRate` có sẵn; xóa `newEvents`.
- `.env.example`: thêm `SF_TCINS_WASH_SERVICE`, `SF_TCINS_ISOLATION_SERVICE`.

Không sửa page object, `AppTest`, `AuthApiClient`.

## Cách tách event khác khi đo 4 box (TCVEH_017, 020)

1. Trước lượt, đọc danh sách event, 4 box, tổng event Resolved và False Positive khi các số đứng yên 5 giây. Đọc lại như vậy sau lượt.
2. Fail khi có event của biển số trong danh sách, khi box tăng nhiều hơn số event khác vừa đến (theo mức và ngày), hoặc khi tỉ lệ báo động giả tăng mà không event nào đổi trạng thái.
3. Blocked khi không kết luận được: event ở camera của khu vực nhưng không ghi biển số, qua 00:00, event mới lấp hết trang API, box chưa cộng đủ event khác.
4. 017 chấp nhận event của camera khác nếu đủ căn cứ. 020 cần không có event nào khác theo Pre-condition, nên có event khác là Blocked.

## Cấu hình và phối hợp khi chạy

- `INVENTORY_JSON` của mỗi trại phải đủ 30 (TC1) hoặc 38 (TC2) mã camera CP. Không còn dùng `aiModels` trong file này (có thì bỏ qua), bảng gán nằm trong code theo Testcases.
- 008: ngay trước khi tạo event, chương trình tạo thêm `alarm-observed.ready`. Người ở phòng bảo vệ ghi giờ cả loa phát và đèn sáng vào `alarm-observed.confirmed`. Quá 5 giây sau event vẫn thiếu loa hoặc đèn thì ghi giờ lúc dừng quan sát.

## Lệnh chạy

gradlew.bat :tests:test --tests "*.TCINS_008" --tests "*.TCINS_010" --tests "*.TCINS_011" --tests "*.TCDASH_026" --tests "*.TCCPB_010" --tests "*.TCVEH_017" --tests "*.TCVEH_020"

## Kết quả topic code chạy

Chưa chạy ca nào trên web hoặc tại trại.

| Kiểm | Kết quả |
|---|---|
| Compile | Đạt |
| Bài offline `EventBoardTest`, `InstallationFixturesTest`, `ZoneGeometryTest`, `MonitoringOfflineTest` | 16/16 đạt |
| Dry-run 7 TC | Đủ 7, mỗi mã một lần |
| Dry-run toàn dự án | 507 bài, 475 TC_ID, không trùng. TCLOG_018/019 mang tag manual nên không nằm trong lượt mặc định |
| Tập TC_ID so với `3df209b` | Giống hệt, 477 mã |
| `git diff --check`, `:tests:secretScan` | Đạt |

## Còn thiếu để chạy

| TC_ID | Thiếu |
|---|---|
| TCINS_008, 010, 011 | Web chính thức của từng trại, tài khoản, người phối hợp. Màn nhập mã MFA chưa có trên web nên chưa đăng nhập được bằng giao diện khi MFA bật |
| TCINS_010 | Tên AI service của rửa xe và cách ly, danh sách camera CP kèm mã trên web |
| TCDASH_026 | Nhãn 30 ngày, ngày có camera ngoại tuyến, số giây online, tên trường theo mốc của API và nhãn số camera ngoại tuyến. Thiếu tên trường nên ca vẫn kết thúc Blocked ở bước 7 |
| TCCPB_010 | Camera ghi liên tục 3 ngày. Chạy từ ngày 2 tới ngày áp chót của tháng |
| TCVEH_017, 020 | Khu vực đủ camera các bước, dev phát lượt xe, chữ và tên trường do dev cung cấp. 020 cần dev dừng pipeline của camera khác |

## Muốn reviewer soi kỹ

- `EventBoard.changeTo`: ranh giới giữa Fail và Blocked. Event của lượt đạt mà không ghi biển số chỉ ra Blocked.
- TCDASH_026: tooltip có nhiều hơn một số ngoài mốc và tỉ lệ thì chưa biết số nào là camera ngoại tuyến, nên bước 5 chưa so được từ 1 trở lên.
- Lời nhắn `WASHED` dùng chung cho 003, 013, 014, 016, 017, 018, 020, 028 đổi thành "phun đủ mặt trước, 2 bên, mặt sau" theo cột G. Chỉ là chữ gửi dev, không đổi phép kiểm.
- TCVEH_015 ngoài phạm vi: lời nhắn `MISSED` còn chung chung, TC ghi bỏ phun mặt sau xe.

## Đã xử lý review (điền ở các vòng sau)

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
