# Review TCWALL_TC2138
Commit: 93cb5fb (code cd1920f, 97516ac, ab1cfb5, 03afccc, nền 3d1c87c) · Ngày: 27/12/2026 · Kết luận: **Cần sửa**

Đọc diff và Testcases trước, đọc bàn giao sau. TC lấy từ `tc/TCWALL.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA. Không có lỗi Cao. Có 3 lỗi Trung bình (R1–R3) và 8 lỗi Thấp. R1 và R3 có từ trước lượt sửa này, nằm trong hàm dùng chung mà 014, 016 mới dùng hoặc 010 dùng lại.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test --rerun-tasks` | Đạt |
| Mọi lớp offline (49 lớp), `--rerun` | 354/354 Pass, 0 Skip |
| Dry-run `-PincludeTags=TCWALL` | 13 TC_ID. Thêm 3 ca `manual` 014, 015, 016 là đủ 16, không trùng |
| Dry-run toàn dự án | 818 bài, 464 TC_ID mặc định và 23 TC_ID `manual`, không trùng |
| `git diff --check` trên `3d1c87c..93cb5fb` và `b8fda57..93cb5fb` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với `integration/automation` `3d1c87c` | Không xung đột, nhánh đã chứa sẵn commit này |

Số liệu khớp bàn giao. Tên hàm, tag, mã trong DisplayName và Scenario Type của 16 ca khớp TC. 016, 017 cũ (điện thoại) đã gỡ hết. Thân hàm của 11 ca Không đổi giống hệt `b8fda57`.

008, 010, 014, 016 đã chạy trọn thân ca trên bản clone tạm, với web, người thao tác và broker MQTT giả trên máy, dữ liệu tự đặt. "Đọc một lệnh" là bản clone đã đổi `alertIs` sang đọc nhãn Alert và viền bằng một lệnh, để tách riêng nguyên nhân của R1. Các dòng 014, 016 còn lại và dòng 010 mức High cũng chạy với bản đọc một lệnh.

| Tình huống | Kết quả |
| --- | --- |
| 014, 016, 008, web giả đúng TC, code nguyên bản | Cả ba Fail sai ở bước chờ ô hết Alert (bước 8, 8, 9) vì R1. Web giả đã bỏ Alert sau 0,5 giây |
| Như trên, đọc một lệnh | 008, 014 Pass 1/1, 016 Pass 2/2 |
| 010, web giả đúng TC, code nguyên bản | Pass. Phiên đếm về "Cancelled", ba event Medium được xử lý qua API |
| 010, event của người đeo khẩu trang là High | Fail ở bước 2. Người vẫn được nhờ rời vùng, event được xử lý, phiên đếm bị hủy |
| 010, giờ event chậm 60 giây so với máy chạy test | Fail sai ở bước 2, event còn New (R3) |
| 008, giờ event chậm 3 giây, đọc một lệnh | Fail sai ở bước 8, event High còn New, log không cảnh báo (R3) |
| 016, có 2 event, event sau cách 1,5 giây | Fail ở bước 5, đúng. Hình vẫn được trả lại, cả hai event được xử lý |
| 016, event thứ hai tới sau 9 giây | Pass, không phát hiện (R5) |
| 016, event mức Medium | Fail ở bước 5, đúng. Hình được trả lại, event được xử lý |
| 014, API đổi mà web không đổi | Fail ở bước 4, đúng. Vẫn yêu cầu cắm lại dây, event được xử lý qua API |
| 014, không có event nào | Fail ở bước 7, đúng |
| 014, camera Offline 1,5 giây sau khi rút dây | Blocked 2/2 lần ở bước 3 dù web đúng (R6) |

## Lỗi

"Đã dựng lại" là chạy với web giả ở bản clone tạm. "Chỉ đọc code" là chưa dựng lại.

| Mã | Mức | Loại | file:dòng | Mô tả | Bằng chứng | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Fail sai | `CameraWallPage.kt:90-99`, `WallAlertSupport.kt:59`; nơi chờ: `CameraWallRecoveryTest.kt:171`, `CameraWallAlertTest.kt:103`, `156` | `alertStyle` thấy nhãn Alert rồi mới đọc vị trí, tam giác, màu bằng nhiều lệnh. Nhãn mất giữa chừng thì lệnh kế tiếp chờ đủ 10 giây rồi ném `TimeoutError`, `waitUntil` hiểu là hết giờ và trả false. 008 bước 9, 009 bước 7, 014 bước 8, 016 bước 8 đều chờ đúng lúc nhãn mất nên Fail dù web đã bỏ Alert đúng hạn | Đã dựng lại: 008, 014, 016 mỗi ca Fail 1/1 lần. Riêng hàm chờ trả false 18/30 lần, mỗi lần mất khoảng 11 giây. Đọc một lệnh thì 0/30, và ba ca đều Pass | Đọc có nhãn Alert và có viền đỏ của ô bằng một `evaluate`, dùng cho mọi chỗ chờ. Giữ `alertStyle` cho 008 bước 3, 4, là lúc nhãn đang đứng yên. Thêm bài offline: nhãn mất ngẫu nhiên trong lúc chờ |
| R2 | Trung bình | Dữ liệu, Fail sai | `EventsPage.kt:251-260`, gọi từ `WallAlertSupport.kt:109` | `changeStatusById` tìm dòng theo mã rồi giữ số thứ tự dòng để bấm. Event mới chèn lên đầu bảng trong lúc đó thì nút tick được bấm ở dòng khác: event của người khác thành Resolved, event của ca vẫn New. 014, 016 không yêu cầu môi trường riêng như 008–010, và danh sách tự thêm event mới không cần F5 (theo TCEVT) | Đã dựng lại: bảng 50 dòng, một event của camera khác tới trong vòng 1 giây kể từ lúc gọi. Bấm nhầm 2/12 lần. Khoảng hở 0,32–0,37 giây mỗi lần bấm. Xếp Trung bình vì cần có event khác tới đúng khoảng đó | Định vị dòng theo link có mã event (`tr` chứa `a[href$="/<id>"]`) rồi bấm nút trong dòng đó, Playwright tự tìm lại dòng lúc bấm. `clickViewById` cùng cách viết, sửa cùng lúc |
| R3 | Trung bình | Fail sai, dọn dữ liệu | `CameraWallAlertTest.kt:340-347`, `349-358`, `421-429`; nơi gọi: dòng 97–98, 132, 205, 224, 237 | `fresh` bỏ event có giờ trước mốc của máy chạy test hoặc của người thao tác. Giờ event do hệ thống khác ghi, chậm hơn thì event thật bị bỏ sót, ca Fail và phần dọn cũng không thấy event. 010 chỉ sai khi độ lệch lớn hơn thời gian từ lúc nhờ tới lúc có event. 008 so với đúng giờ người vào vùng nên lệch 2–3 giây là sai. Trái với PB-117 | Đã dựng lại: 010 lệch 60 giây, 008 lệch 3 giây. 008 để lại event High còn New mà log không cảnh báo, lượt sau sẽ Blocked ở bước 1 | Bỏ lọc giờ, chỉ dùng mã event có trước như 014, 016 đang làm. Camera của 008–010 là camera riêng nên mã là đủ. Bỏ `timeWithin` ở 008, vì hạn 5 giây đã đo bằng `awaitAlert`. `cleanPhysicalHigh` không thấy event thì ghi cảnh báo |
| R4 | Thấp | Đo thời gian | `CameraRecovery.kt`, `InstallationCheckpoints.confirmation` | Giờ rút, cắm dây ghi theo đồng hồ của người thao tác, code so thẳng với đồng hồ máy chạy test. Lệch bao nhiêu thì phép đo sai bấy nhiêu. PB-138 đã yêu cầu đo độ lệch trước, module edge có `ClockOffset`. Có sẵn từ TCCAM_015, chỉ sai khi camera đổi trạng thái gần hạn | Đã dựng lại, hạn 4 giây. Đồng hồ nhanh 3 giây, camera về sau 6 giây: Pass sai. Chậm 0,9 giây, camera về sau 3,4 giây: Fail sai | Tệp `.ready` ghi giờ hiện tại của máy chạy test và yêu cầu chỉnh theo giờ đó. Hoặc so giờ trong tệp với giờ sửa tệp, giờ trong tệp muộn hơn thì Blocked |
| R5 | Thấp | Pass sai | `CameraWallRecoveryTest.kt:148-152`, `166-169` | 016 bước 5 "đúng 1 event" chỉ theo dõi thêm 5 giây. Event trùng tới sau đó vẫn được bấm tick ở bước 8 mà ca không báo | Đã dựng lại: event thứ hai tới sau 9 giây, ca Pass | Ở bước 8 kiểm lại số event mới vẫn là 1 trước khi bấm. 014 không cần vì TC không nêu số lượng |
| R6 | Thấp | Blocked khi web đúng | `CameraRecovery.kt:172-177` | Camera đổi trạng thái sớm hơn 2 giây sau thao tác thì giờ thao tác nằm giữa hai lần đọc API, ca Blocked "hãy chạy lại". Web phản ứng nhanh thì chạy lại vẫn Blocked. Dễ gặp ở 016 bước 7, vì RTSP còn giữ nên có hình lại là Online ngay | Đã dựng lại ở 014 bước 3: camera Offline sau 1,5 giây, Blocked 2/2 | Đọc API mỗi 0,5 giây trong lúc chờ xác nhận. Hoặc: API còn trạng thái cũ sau lúc gửi yêu cầu, và từ lúc gửi tới lúc API đổi vẫn trong hạn, thì tính là đạt |
| R7 | Thấp | Blocked che lỗi | `CameraWallAlertTest.kt:61-71`, `123`, `138`, `403` | 008, 009 còn dọn bằng `AutoCloseable.use`. Thân ca Blocked mà dọn lỗi thì ca vẫn báo Blocked, lỗi dọn chỉ nằm trong suppressed (PB-168). Lượt sau phát hiện được nhờ bước 1 kiểm event High, Critical còn New | Chỉ đọc code | Nên sửa ngay trong module này, ở commit riêng: R3 đã phải sửa phần dọn của 008. Chỉ đổi sang `onTeardown`, không đổi bước hay assertion |
| R8 | Thấp | Log | `CameraWallAlertTest.kt:213` | Nhãn dọn dữ liệu mang biển số, log có "Trả lại: event của xe 72B-2xxxx". Biển do ca tự sinh, không phải của người thật | Đã thấy trong log khi chạy 010 | Đổi thành "event của xe chưa đăng ký" |
| R9 | Thấp | Fail sai | `WallAlertSupport.kt:64-87` | `eventWindow` đọc nhiều trang và Fail nếu tổng số đổi giữa hai trang. Hàm được gọi liên tục đúng lúc chờ event mới. Chỉ xảy ra khi camera có hơn 50 event cùng loại | Chỉ đọc code | Trong vòng chờ, tổng đổi giữa chừng thì đọc lại từ đầu, không Fail |
| R10 | Thấp | Đo thời gian | `CameraWallLifecycleTest.kt:47-64` | 015 bước 4 tính 10 giây từ sau khi bước 3 đạt. Total Cameras hiện sau 9 giây rồi hình lên sau 9 giây nữa thì vẫn Pass. TC không nói rõ mốc bắt đầu | Chỉ đọc code | Ghi log thời gian từ lúc bấm nút thêm tới lúc có hình. Hỏi mốc cùng Q136 |
| R11 | Thấp | Log | `CameraRecovery.kt:117-126` | Log có thời gian API đổi nhưng không có thời gian giao diện đổi. Q136 chốt 5 giây thì kết quả đã chạy của 016 bước 7 không xem lại được | Chỉ đọc code | Ghi log số giây từ lúc API đổi tới lúc giao diện theo kịp. Làm tương tự ở 015 bước 3 |

## Các điểm được yêu cầu soi

| Điểm | Nhận xét |
| --- | --- |
| R14–R16 của TCCAM | Đã hết. API lỗi, thiếu camera, trạng thái lạ thì `cameraReached` ném lỗi, không bị coi là "chưa đổi". Lần đọc lúc hết hạn trễ từ 1 giây trở lên dùng giờ thật. `CameraApiClient.remove` đã xóa |
| `cameraReached`, `onChange`, `outage` với nơi gọi cũ | TCCAM_015 giữ nguyên số bước, hạn 60 giây, 5 giây và nội dung nhờ. Khác duy nhất là R14 |
| Đo thời gian khi API chậm, lỗi lẻ, hỏng tới hết hạn, giờ ghi muộn | Có bài offline cho từng trường hợp, đều Pass. Camera đổi trễ hạn dưới 1 giây vẫn Pass, đúng theo đề xuất R15. Còn R4, R6 |
| 014, 016: thứ tự bước, hạn 5 giây | Đủ bước 1–8. 5 giây chỉ áp ở 014 bước 4, 7, 8 và 016 bước 4. 016 bước 7, 8 dùng 10 giây chờ chung |
| 014, 016 dừng giữa chừng | Luôn yêu cầu cắm lại dây hoặc trả hình. Event còn New được xử lý theo mã event. Thiếu khóa, thư mục hay camera thì Blocked trước yêu cầu đầu tiên |
| 010: dọn khi lỗi | Có, chạy ở `@AfterEach`: xử lý event, hủy phiên đếm. Còn R3 |
| 008, 009: hàm phụ đã chuyển | Giữ hành vi. Khác hai chỗ, đều có lợi: chờ bộ lọc "All time" hiện rồi mới chọn, `fresh` nhận thêm trường hợp mọi mức |
| 015 | Không còn thao tác xóa. Dev chưa gỡ thì ca Fail, câu lỗi có mã camera. Fail giữa chừng vẫn nhờ gỡ. TCCAM_027 chỉ đổi câu thông báo |
| 003 | So With Alerts với cờ `alert` của API và với Total. Không còn so với Online |
| "● LIVE", "OFFLINE", "No Signal" | Cũng đọc hai lệnh nhưng khoảng hở rất nhỏ: đổi trạng thái 60 lần, không lần nào dừng sớm. Không tính là lỗi. Sửa R1 thì nên đọc cùng một lệnh |
| Alert nháy lên rồi tắt trong lúc kiểm "giữ nguyên" | Không bị bỏ sót: nháy 150, 300, 600, 1.200 ms, mỗi mức 10 lần, đều bị bắt |
| Bấm xong đọc ngay, Pass khi chưa kiểm | Không thấy. Ca chờ API trả Resolved, không dựa vào nút mờ |
| Gắn `manual`, `SF_TCWALL_ISOLATED` | 014–016 gắn `manual` giống TCEDG, TCCPB, TCEVT, TCLOG. 008–010 thiếu cờ thì Blocked trước đăng nhập, chưa tạo event nào |
| Q136, Q137, Q138 | Trong lúc chờ không Pass sai. Q136: giao diện chậm hơn 10 giây thì Fail, xem R10, R11. Q137: thiếu số giây thì 016 Blocked trước khi nhờ dev. Q138: event chỉ được xử lý ở phần dọn, không tính vào kết quả bước 10 |

## Phân loại TC lỗi

Chưa có lượt chạy web nên chưa có TC lỗi cần phân loại.

## Đề xuất thêm vào PLAYBOOK

- Chờ một nhãn mất thì đọc cả ô bằng một lệnh, hoặc chỉ hỏi nhãn có hiện không. Hàm đọc nhiều lệnh sẽ chờ 10 giây khi nhãn mất giữa chừng và `waitUntil` trả false. Gặp ở TCFMON và TCWALL.
- Bấm nút ở một dòng của bảng tự thêm dòng mới thì định vị dòng theo mã, không theo số thứ tự.

## Việc tiếp theo cho phiên viết code

1. Sửa R1, R2, R3, kèm bài offline cho R1 và R2.
2. R5, R7, R8 sửa cùng lượt vì nằm ngay cạnh. R4, R6, R9–R11 làm được thì làm, không chặn gộp.
3. Chạy lại bài offline, dry-run, `secretScan` rồi báo commit mới.
