# TC25_INS_DASH_CPB_VEH — 7 TC sửa theo Testcases ngày 25/12/2026

Ngày: 25/12/2026 · Đọc sheet lúc: 16:57 (đọc lại sau khi sửa code, nội dung khớp) · Mốc TC: 16:30 ngày 25/12/2026 · Nhánh `fix/tc25-ins-dash-cpb-veh` từ `3df209b` · Code `b5bff04`, sửa sau review lượt 1 `1a8306e`, sau lượt 2 `6b95724` (gồm TCVEH_017 theo F450 mới)

## Testcase

Đọc A–I trên Testcases, cột A khớp cả 7 mã: TCINS_008 dòng 36, TCINS_010 dòng 38, TCINS_011 dòng 39, TCDASH_026 dòng 167, TCCPB_010 dòng 247, TCVEH_017 dòng 450, TCVEH_020 dòng 453. Lúc 17:18 đọc lại TCVEH_017 sau khi F450 thêm Pre-condition dừng camera khác, và đọc thêm TCVEH_002 dòng 435, TCVEH_018 dòng 451, TCVEH_029 dòng 462 cho ô "Unknown Plates". Tập TC_ID của dự án không đổi (477).

| TC_ID | Lệch so với TC | Đã sửa |
|---|---|---|
| TCINS_008 | Code theo bản 9 bước, thiếu bước 6 quan sát loa và đèn | Thêm mốc `alarm-observed` ghi riêng kết quả loa và đèn: không bật hoặc quá 5 giây là Fail, chưa có xác nhận đủ hoặc giờ bật trước event là Blocked. Bước 7–10 đánh số lại theo TC |
| TCINS_010 | Code ghi 29/37 camera, bảng gán AI cũ và chỉ có 8–9 mã | Kiểm 30/38 camera, bảng gán đủ mọi mã theo cột G, so trên bảng Camera Management và API `aiModels`. Camera nào còn nhãn "No AI" là Fail. Thiếu tên AI service của rửa xe, cách ly thì vẫn kiểm hết hai trại, so số AI service và các tên đã biết, cuối ca mới Blocked và nêu khóa thiếu |
| TCINS_011 | Dùng chung `inventory()` nên cũng đòi 29/37 | Nhận 30/38 camera. 12 bước đã khớp, giữ nguyên. Không cần tên AI service |
| TCDASH_026 | Bước 1 coi 6 tháng là mặc định; bước 2, 5 chưa kiểm số camera ngoại tuyến | Chọn "6 months" rồi mới kiểm 6 nhãn tháng. Tooltip phải có số camera ngoại tuyến, bước 5 từ 1 trở lên. Request bước 7 đã là `range=30d`, giữ nguyên |
| TCCPB_010 | Blocked khi ngày còn hạn cùng tháng hiện tại | Bỏ điều kiện này. Kiểm lịch ở đúng tháng tại bước 7, 9. Nút › chỉ kiểm hết mờ khi ngày còn hạn ở tháng trước |
| TCVEH_017 | Bước 5 đo box "New Events" không còn trong TC; lời nhắn lượt 2 không nêu bỏ phun bên hông | Đo 4 box ở AI Events, cùng quy tắc với 020 (Pre-condition ở F450). Lời nhắn cho dev theo cột G, có yêu cầu dừng camera khác |
| TCVEH_002 | Bước 4 đếm lượt chưa đăng ký cho "Unknown Plates" | Đếm lượt có biển số "Unknown". API có lượt trống biển số thì ghi blocker |
| TCVEH_018 | Bước 5 đòi "Unknown Plates" tăng 1, không kiểm "Denied Entries" | "Denied Entries" tăng 1, "Unknown Plates" không tăng |
| TCVEH_020 | Bước 4 đo box "New Events"; bước 3, 7 báo Fail sai khi có event khác hoặc API trả event Low | Đo 4 box. Event ở khu vực từ lúc phát lượt là của lượt dù không ghi biển số. Bước 7 chỉ xét mức Critical, High, Medium |

## File đã thêm hoặc sửa

- `installation/InstallationFixtures.kt`, `InstallationFarmTest.kt`: bảng gán, số camera, bước loa và đèn.
- `installation/InstallationFixturesTest.kt`: bài offline cho bảng gán và số camera.
- `dashboard/DashboardOverviewTest.kt`, `playback/PlaybackCalendarTest.kt`: chỉ sửa ca 026 và 010.
- `installation/AlarmReport.kt`: đọc và xét kết quả loa, đèn. `installation/AlarmReportTest.kt`: bài offline.
- `vehicle/EventBoard.kt`: so 4 box trước và sau lượt xe. `vehicle/PassScope.kt`: xét event nào là của lượt. `vehicle/EventBoardTest.kt`: bài offline cho cả hai.
- `vehicle/VehiclePassSupport.kt`, `VehiclePassTest.kt`: đọc 4 box bằng `EventsPage.summaryValues`, `falsePositiveRate` có sẵn; xóa `newEvents`.
- `.env.example`: thêm `SF_TCINS_WASH_SERVICE`, `SF_TCINS_ISOLATION_SERVICE`.

Không sửa page object, `AppTest`, `AuthApiClient`.

## Cách tách event khác khi đo 4 box (TCVEH_017, 020)

1. Trước lượt, đọc danh sách event, 4 box, tổng event Resolved và False Positive khi các số đứng yên 5 giây. Đọc lại như vậy sau lượt.
2. Fail khi có event của lượt trong danh sách, khi box tăng nhiều hơn số event khác vừa đến (theo mức và ngày), hoặc khi tỉ lệ báo động giả tăng mà không event nào đổi trạng thái.
3. Blocked khi không kết luận được: có event không phải của lượt, qua 00:00, event mới lấp hết trang API, box chưa cộng đủ event khác.
4. Cả hai ca có Pre-condition không có event nào khác, dev dừng pipeline của camera khác. Event mức Critical, High, Medium ở camera hoặc Zone của khu vực, giờ từ lúc phát lượt, là của lượt nên Fail. Event ở camera ngoài khu vực hoặc có giờ trước lượt là Blocked.
5. TCVEH_017 xét xong lượt 1 ở bước 5 rồi mới phát lượt 2, nên event Critical của lượt 2 không lẫn vào phần của lượt 1. Có event của camera khác thì ca vẫn chạy tiếp lượt 2 và kết thúc Blocked. TCVEH_020 dừng ngay vì không đo được số chuông.

## Cấu hình và phối hợp khi chạy

- `INVENTORY_JSON` của mỗi trại phải đủ 30 (TC1) hoặc 38 (TC2) mã camera CP. Không còn dùng `aiModels` trong file này (có thì bỏ qua), bảng gán nằm trong code theo Testcases.
- 008: ngay trước khi tạo event, chương trình tạo thêm `alarm-observed.ready`. Người ở phòng bảo vệ quan sát hết 5 giây rồi ghi `alarm-observed.confirmed` đúng 2 dòng, chữ không dấu: `loa = <giờ ISO>` hoặc `loa = khong-bat`, `den = <giờ ISO>` hoặc `den = khong-bat`. Dùng cùng nguồn giờ với người tạo event. Nhận cả "không bật", "khong bat". Tệp thiếu dòng hoặc sai dạng thì chương trình ghi cảnh báo ngay vào log và chờ tệp ghi lại, tối đa 10 phút rồi Blocked.

## Lệnh chạy

gradlew.bat :tests:test --tests "*.TCINS_008" --tests "*.TCINS_010" --tests "*.TCINS_011" --tests "*.TCDASH_026" --tests "*.TCCPB_010" --tests "*.TCVEH_002" --tests "*.TCVEH_015" --tests "*.TCVEH_017" --tests "*.TCVEH_018" --tests "*.TCVEH_020"

## Kết quả topic code chạy

Chưa chạy ca nào trên web hoặc tại trại.

| Kiểm | Kết quả |
|---|---|
| Compile | Đạt |
| Bài offline `AlarmReportTest`, `EventBoardTest`, `InstallationFixturesTest`, `ZoneGeometryTest`, `MonitoringOfflineTest` | 27/27 đạt |
| Dry-run 7 TC và TCVEH_002, 015, 018, 029 | Đủ 11, mỗi mã một lần |
| Dry-run toàn dự án | 518 bài, 475 TC_ID, không trùng. TCLOG_018/019 mang tag manual nên không nằm trong lượt mặc định |
| Tập TC_ID so với `3df209b` | Giống hệt, 477 mã |
| `git diff --check`, `:tests:secretScan` | Đạt |

## Còn thiếu để chạy

| TC_ID | Thiếu |
|---|---|
| TCINS_008, 010, 011 | Web chính thức của từng trại, tài khoản, người phối hợp. Màn nhập mã MFA chưa có trên web nên chưa đăng nhập được bằng giao diện khi MFA bật |
| TCINS_010 | Tên AI service của rửa xe và cách ly, danh sách camera CP kèm mã trên web |
| TCDASH_026 | Nhãn 30 ngày, ngày có camera ngoại tuyến, số giây online, tên trường theo mốc của API và nhãn số camera ngoại tuyến. Thiếu tên trường nên ca vẫn kết thúc Blocked ở bước 7 |
| TCCPB_010 | Camera ghi liên tục 3 ngày. Chạy từ ngày 2 tới ngày áp chót của tháng |
| TCVEH_017, 020 | Khu vực đủ camera các bước, dev phát lượt xe, chữ và tên trường do dev cung cấp. Dev dừng pipeline AI của camera khác trước khi bắt đầu ca |

## Muốn reviewer soi kỹ

- TCVEH_002: "Unknown" là chữ ở cột PLATE theo TC. Tên trường và giá trị trên API theo dev cung cấp, chưa đối chiếu với web.
- TCVEH_020 bước 6 vẫn cần event lượt 2 ghi biển số. Event ở khu vực không ghi biển số sau lượt 2 là Fail ở bước 7.
- TCDASH_026: tooltip có nhiều hơn một số ngoài mốc và tỉ lệ thì chưa biết số nào là camera ngoại tuyến, nên bước 5 chưa so được từ 1 trở lên.
- Lời nhắn `WASHED` dùng chung cho 003, 013, 014, 016, 017, 018, 020, 028 đổi thành "phun đủ mặt trước, 2 bên, mặt sau" theo cột G. Chỉ là chữ gửi dev, không đổi phép kiểm.
- TCVEH_015 (dòng 448): chỉ đổi lời nhắn cho dev thành bỏ phun mặt sau xe theo cột G. Hằng `MISSED` cũ chỉ ca này dùng, đã đổi tên thành `MISSED_BACK`.

## Lệch thấy thêm, chưa sửa

- TCVEH_029: mã này trên Testcases nay là lượt xe biển mờ (ô "Unknown Plates" tăng 1, Operator nhập biển ở event). Code `TCVEH_029` vẫn là Export nhật ký, kịch bản đã bỏ. Không có bước nào về "Unknown Plates" để sửa, cần viết ca mới. Trước khi viết lại, không dùng kết quả chạy của hàm này cho TCVEH_029.
- TCVEH_018 bước 3: code đòi thêm nhãn "Not Whitelisted", TC chỉ còn "Not Scheduled".
- TCVEH_053–058 có trên Testcases, chưa có code.

## Đã xử lý review (điền ở các vòng sau)

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1 | Sửa | `1a8306e`. Kết quả loa và đèn tách khỏi giờ, xem `AlarmReport` |
| R2 | Sửa | `1a8306e`. Event ở khu vực là của lượt, xem `PassScope`. Đã đọc lại Pre-condition live của 020 |
| R3 | Sửa | `6b95724`. F450 có Pre-condition dừng camera khác nên dùng chung quy tắc với 020, bỏ cách đối chiếu loại event và nhật ký ở `1a8306e` |
| R4 | Sửa | `1a8306e`, hoàn tất ở R7 |
| R5 | Sửa | `1a8306e`. Chỉ đổi lời nhắn |
| R6 | Sửa | `6b95724`. Nhận chữ có dấu, không dấu, NFC, NFD. Tệp sai dạng có cảnh báo ngay |
| R7 | Sửa | `6b95724`. Thiếu tên AI service chỉ Blocked sau khi kiểm hết hai trại |
| Ô "Unknown Plates" | Sửa 002, 018 | `6b95724`. 029 cần viết ca mới, xem mục trên |
