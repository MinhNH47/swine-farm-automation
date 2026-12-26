# Review TCCOMPAT_001_008

Commit a6f65e5 · Nền 7041940 · Ngày 25/12/2026 · Kết luận **Đạt ở mức code và kiểm offline**

## Kết quả chạy

Đọc độc lập Testcases A28, A565:A574 và A566:I573 giữa TCPPE_026 và TCPERF_001. Mã, tên hàm, tag, DisplayName và danh sách Gradle đủ 8/8, không thiếu, dư, trùng. So E–I với bản ngày 25/12. Ma trận live 001–003 có 3 tổ hợp, dùng channel chrome trên Windows 10 và msedge trên Windows 10/11. Bộ kiểm cấu hình lịch sử vẫn có 7 tổ hợp, không cho chọn Firefox hoặc Cốc Cốc khi chạy live.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Đối chiếu mã |
|---|---|---|---|---|
|001|Chưa QA|—|—|Login và chuyển 12 trang trong 10 giây mỗi bước, Console, VI/EN, sidebar, logout|
|002|Chưa QA|—|—|Live, khung lớn, playback, xem ảnh, phát video và kéo đến giữa, kiểm seeked rồi phát tiếp|
|003|Chưa QA|—|—|CSV/ZIP FaceID, Validate, Clear, kiểm hồ sơ, mẫu Vehicle đối chứng Chrome 11, xuất PDF và so hai chữ ký|
|004,006|Chưa QA|—|—|12 route, cuộn, hủy thêm, hộp Uniform colours và Work zone|
|005|Chưa QA|—|—|Khối, bảng, cột AI, ô lưới và chiều rộng sau thu sidebar|
|007,008|Chưa QA|—|—|Điều hướng 12 trang hai hướng, live, video, reload, profile cảm ứng giả lập|

Worktree SF24compat-review trên review/tccompat-r2. git diff --check và compile đạt. Chạy Gradle --offline với CompatibilityConfigTest 3/3, TableFileTest 3/3, ConfirmationPdfTest 1/1. Dry-run riêng thu 8, chung thu 368 gồm đủ 8 ca. Secret scan đạt. Đã rà đường chọn trình duyệt và kiểm Windows, profile, tắt lưu phiên nhạy cảm, dọn file tạm. 0/14 lượt QA theo prompt. Chưa có bằng chứng về trình duyệt khởi chạy, build, thiết bị thật, DOM, codec hay file của ứng dụng.

## Lỗi và phân loại TC

| Mã vòng trước | TC_ID | Xác nhận |
|---|---|---|
|R1, R2|001–008|Đã tách tiêu đề và kiểm khối chính theo trang. 005 yêu cầu có hàng box và bảng ở nhóm tương ứng.|
|R3, R6|004,006–008|Đã chọn panel thay cho lớp phủ khi thiếu role dialog. 004/006 kiểm từng đoạn khi cuộn.|
|R4|002|Đã tách hậu tố trước khi so nhãn đoạn ghi.|
|R5|003|Hết phạm vi theo thay đổi H–I. Thay ba export nhật ký bằng mẫu Vehicle và PDF xác nhận phiên đếm.|

Chưa phát hiện lỗi chặn mới trong phạm vi offline. Không phân loại lỗi sản phẩm.

## Đề xuất thêm vào PLAYBOOK

Tách kết quả so lớp chữ PDF và nét ký khỏi kiểm trực quan font và vị trí trường. Cần xác nhận selector bao phủ đủ trường, tọa độ hai vùng chữ ký cùng ngưỡng 70% trên mẫu QA thật. Kiểm offline dùng mẫu tổng hợp, đã thử sai dấu, đổi thứ tự và thiếu một chữ ký.

## Việc tiếp theo cho ChatGPT

Khi Rin cho phép, xác minh locator và thao tác kéo trên từng trình duyệt, đối chứng mẫu CSV và PDF với dev và chạy theo từng môi trường. Q02 và Q03 chờ chốt nghiệm thu.

---

## Lịch sử vòng 1 tại a501f10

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
