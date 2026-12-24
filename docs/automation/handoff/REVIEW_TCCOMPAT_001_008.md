# Review TCCOMPAT_001_008

Commit 61f3931 · Nền 7041940 · Ngày 24/12/2026 · Kết luận **Cần sửa**

## Kết quả chạy

Đọc độc lập Testcases A28, A547:A556, A548:I555. Đủ 8 mã, hàm, tag, tiền tố DisplayName khớp từng ca, đều Happy Case. Đối chiếu GEN-04/19, NAV-SHELL-05/11/20 và lịch sử đến 188. SRS v0.3 mục khả dụng hẹp hơn ma trận hồi quy, Q02 và Q03 chờ chốt. Không chạy QA theo prompt. 0/26 lượt, chưa đo build, trình duyệt, viewport, thiết bị thật, codec hay DOM.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
|001|Chưa chạy|—|—|Login, 12 mục, Console, VI/EN, sidebar, logout|
|002|Chưa chạy|—|—|Live, khung lớn, Playback, ảnh và video|
|003|Chưa chạy|—|—|CSV, ZIP, Validate, Clear, 3 Export|
|004,006|Chưa chạy|—|—|12 route, cuộn, hủy thêm, 2 hộp PPE|
|005|Chưa chạy|—|—|Khối, bảng, cột AI, lưới, thu sidebar|
|007,008|Chưa chạy|—|—|Menu dọc, live, video, ngang, reload|

Worktree SF24compat-review. Diff check và compile đạt. CompatibilityConfigTest và TableFileTest 6/6 đạt. Dry-run nhóm và toàn nhánh đều thu đủ 8 mã. Secret scan đạt. Đã rà cách chọn engine, channel, executable, chặn máy sai, persistent context và tắt captureSessionArtifacts. Firefox của Playwright và mô phỏng mobile cần đối chứng riêng.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả và cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|
|R1|Trung bình|Luồng|CompatibilityTest.kt:79|H1 CP Swine Farm System không chứa Dashboard. Cả 8 ca dừng sau login. AI Event Inbox cũng khác AI Events.|Dùng heading thật theo page.|
|R2|Cao|Logic|CompatibilityPage.kt:22,34|Chỉ còn 1 h2 vẫn nhận đủ nội dung. Mất hàng box hay bảng vẫn qua every trên tập rỗng.|Bắt tín hiệu và khối bắt buộc theo trang.|
|R3|Cao|Logic|CompatibilityPage.kt:87|Nếu chỉ có lớp phủ fixed inset-0 và panel con tràn, đo lớp phủ vẫn vừa màn hình.|Đo panel thật, giới hạn nút trong panel.|
|R4|Trung bình|Luồng|CompatibilityTest.kt:302|Nhãn có hậu tố trạng thái không bằng SLOT cấu hình.|Tách như PlaybackCalendarTest dòng 48.|
|R5|Cao|Logic|CompatibilityFiles.kt:108|Cột giờ sai nhưng cột khác đúng định dạng vẫn qua.|Chọn cột thời gian theo header.|
|R6|Cao|Logic|CompatibilityPage.kt:51|Nút bị che giữa trang dài hơn hai màn hình không được đo ở đầu hay cuối.|Cuộn từng đoạn và kiểm ở mỗi vị trí.|

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận | Lý do |
|---|---|---|---|
|001–008|Chưa QA|Lỗi test tĩnh|R1 chung, R2 điều hướng và 005, R3 hộp ở 004/006–008, R4 ở 002, R5 ở 003, R6 ở 004/006. Chưa kết luận sản phẩm.|

## Đề xuất thêm vào PLAYBOOK

So nhãn menu và tiêu đề nội dung độc lập. Với trang dài phải đo cả vùng giữa khi cuộn.

## Việc tiếp theo cho ChatGPT

Sửa R1–R6 và chuyển hash mới để review lại offline.
