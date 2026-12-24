# Review TCFPZ_001_012

Commit a1942a9 · Nền 84e26f6 · 24/12/2026 · Kết luận **Cần sửa**

## Kết quả chạy

Đọc độc lập Testcases A28, A409:A422 và A410:I421, Review UI v2 FPZ-ZONE-01–10, FACE-VERIFY, GEN-02–04, ghi chú 42–43, 138, 165 và lịch sử từ 188. F417–418 mâu thuẫn trạng thái, dùng đang chạy theo H–I. Cột A khớp hàm, tag, DisplayName và danh sách Gradle, thiếu/dư/trùng/lọc đều 0. Nhóm 7 Happy, 1 Negative, 2 E2E, 1 Accuracy/Acceptance và 1 Security/Permission.

Worktree SF24fpz-review, các lệnh bàn giao --offline. Diff sạch, compile đạt, ZoneGeometryTest 3/3 (ảnh có dải trống, làm tròn và trường JSON), dry-run 12/417 (402 nền + 15 mới), Secret scan đạt. Không chạy QA, không thao tác camera hoặc xác nhận hoàn nguyên thực tế. Dấu — là chưa chạy.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Đối chiếu F–I |
|---|---|---|---|---|
|001|—|—|—|1–6 EN, mã camera, màu, hướng dẫn, nút, đa giác. R1 bước 3|
|002|—|—|—|1–5 giữ chuột khi đo +10/+5, thả trong finally, mở lại. R1|
|003|—|—|—|1–6 góc, cạnh, vẽ từ ngoài, 8 điểm, Close. R1|
|004|—|—|—|1–4 GET preview camera, 200, chữ ký pixel đổi, giữ bản nháp. Blob cần đối chứng|
|005|—|—|—|1–4 cấu hình mặc định khác GET, Reset, mở lại, GET|
|006|—|—|—|1–6 Close và X, so vùng, live trắng và GET|
|007|—|—|—|1–9 B khác A, GET hai camera, lưu, live, mở lại, hoàn nguyên. R4|
|008|—|—|—|1–6 cảnh báo, live, Stop/Start hai lần, đối chứng người tại camera. R4|
|009|—|—|—|1–5 hồ sơ Active, vùng trái, quan sát 20 giây, ID camera, Approved. R3|
|010|—|—|—|1–7 nút mờ, thử bấm, live, cùng token 200/403/200. R2, R4|
|011|—|—|—|1–6 Android CDP, hai hướng, bốn nút, scrollWidth và Close|
|012|—|—|—|1–6 WebKit TouchEvent tổng hợp, cần Safari thật|

## Lỗi

| Mã | Mức | Loại | File và dòng | Mô tả | Cách tái hiện bằng phân tích tĩnh | Đề xuất sửa |
|---|---|---|---|---|---|---|
|R1|Cao|Logic|FacePlacementZonePage.kt 36, 95–103 và PlacementSupport.kt 94–95|So hộp bao chưa chứng minh là oval|Dùng div border-dashed cùng kích thước, radius 0. Màu và hộp bao vẫn đúng|Kiểm ellipse hoặc bán kính từng góc CSS và nét nhìn thấy|
|R2|Cao|Logic|PlacementSaveTest.kt 153–161|Chỉ kiểm chuỗi chứa placeholder|Đặt bốn placeholder trong một chuỗi, lớp quyền trả 403 trước khi đọc body vẫn đạt|Kiểm JSON, bốn số đúng vị trí hợp đồng trước khi gửi|
|R3|Cao|Logic|PlacementRecognitionTest.kt 72–85|Chỉ ràng buộc thời điểm UI hiện|Lượt phát sinh trước khi vào nhưng API và UI trả trễ trong 5 giây vẫn đạt|Đối chiếu thời gian lượt với mốc vào và hạn, xét độ chính xác đồng hồ|
|R4|Cao|Luồng|PlacementSaveTest.kt 105–117|Có thể bỏ lại vùng sai sau lỗi ghi|Server làm đổi rộng hoặc cao. Assertion trước khi kéo trả dừng luôn rollback, kể cả teardown|Khôi phục đủ bốn số qua UI hoặc dự phòng request Admin đã xác nhận, kiểm lại GET và nạp lại pipeline|

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review | Lý do |
|---|---|---|---|
|001–008, 011–012|008, 012 partial|Lỗi test dùng chung|R1, R4 với 007–008|
|009|partial|Lỗi test|R3|
|010|Đã viết|Lỗi test|R2, R4|

Không phát hiện thay đổi bật capture hoặc ghi ảnh, token, danh tính vào log trong diff. Không kết luận lỗi sản phẩm từ dry-run.

## Đề xuất thêm vào PLAYBOOK

Kiểm cả hình dạng lẫn hộp bao. Tách thời điểm phát sinh và thời điểm nhận lượt.

## Việc tiếp theo cho ChatGPT

Sửa R4 trước khi chạy QA, sau đó R1–R3 và review lại hash mới.

## Lượt 2 · 24/12/2026 · 3b1523d · Đạt trong phạm vi offline

Đọc lại Testcases A410:I421, 12 dòng giữ nguyên. Kiểm đúng hash code ở trạng thái detached trước khi đưa báo cáo lượt 1 vào. Diff từ 84e26f6 sạch, compile và 3/3 ZoneGeometryTest đạt. Dry-run riêng 12 và toàn dự án 417, không thiếu, dư, trùng hoặc lọc mã. Secret scan đạt. Không chạy QA.

| Lỗi | Kết luận | Bằng chứng |
|---|---|---|
| R1 | Đã sửa | ovalOutline kiểm ellipse SVG hoặc 4 góc 50%, nét đứt và độ trong suốt, measured kiểm hộp bao |
| R2 | Đã sửa | payload đọc JSON nghiêm ngặt, kiểm đúng 4 số và vùng đích trước khi gửi. Test offline loại chuỗi, sai cú pháp, vượt biên |
| R3 | Đã sửa | Kiểm cả giờ lượt API và thời điểm thấy dòng UI, Blocked nếu mốc đầu bị làm tròn không phân biệt được |
| R4 | Đã sửa | returnDraft thu nhỏ trước dịch, kéo lại góc rồi kiểm vùng, lưu và GET, 008 nạp lại pipeline và đối chứng |

Giữ phân loại partial 008, 009, 012. Cần xác minh DOM, hợp đồng ghi cùng đường dẫn với GET, đồng bộ giờ, khả năng kéo trả chính xác trên fixture riêng, đối chứng AI và Safari thật khi được phép chạy QA. Chưa có bằng chứng Pass sản phẩm hay hoàn nguyên thực tế.

## Lượt 3 · 24/12/2026 · 76d1262 · Đạt trong phạm vi offline

Kiểm detached tại đúng commit trước khi nối báo cáo. So diff từ 3b1523d, đọc lại A410:I421, nội dung giữ nguyên. Diff sạch, compile đạt, 3/3 kiểm thử offline đạt, dry-run 12/417, đủ 001–012 mỗi mã đúng một lần. Secret scan đạt. Không chạy QA trong review.

- selectVerification xử lý tab nhật ký khi mở desktop, mobile và vào lại để hoàn nguyên. Chờ live trước khi mở, vẫn cho phép lấy preview khi video chưa sẵn sàng. Bước yêu cầu live tiếp tục kiểm camera và oval.
- Locator nhận cursor grabbing trong khi giữ chuột và icon rotate-ccw của New frame. Không hạ yêu cầu màu nền hay request preview ở 004.
- fitted dùng tỉ lệ lớn hơn cho cover căn giữa. Kiểm thử bao gồm ảnh 1280×720 vừa đúng 856×481,5 và trường hợp cắt ngang. Với camera khác tỉ lệ cần xác nhận điểm kéo nằm trong phần ảnh nhìn thấy, vì tọa độ toàn ảnh cover có thể âm.
- Không phát hiện lỗi mới trong phạm vi khảo sát. Giữ phân loại QA riêng theo bàn giao. Chưa đủ căn cứ cho phép dừng pipeline chung hoặc kết luận Pass khi pipeline chưa dừng.
