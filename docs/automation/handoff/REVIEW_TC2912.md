# Review TC2912

## Lượt 1 · 29/12/2026 · Cần sửa

Code `faae09a1` trên `cap-nhat-tc-2812`. Review độc lập tại `SF29-review`, từ `42ccfae8`. Đọc lại [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588), cột A–I của 34 mã TC2812 A/B/C. So với bản 15:24 ngày 28/12, tám mã đổi E–I. Các dòng 36, 146, 331 chỉ đổi F. Các dòng 38, 185, 253, 292, 365 đổi bước và kết quả. Cả 34 mã có đúng một hàm, tag mã và tiền tố DisplayName, đúng loại kịch bản, gồm tag cấp lớp ở TCDASH_030.

### Kết quả chạy

Chỉ chạy offline. Không gửi request tới QA, không thao tác trên camera, tài khoản, broker hay trại. Bảng ghi phạm vi đối chiếu code, không phải kết quả chạy web.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
| --- | --- | --- | --- | --- |
| TCINS_010 | Rà code | — | — | Bước 3 và 9 đối chiếu từng mã CP, webId, ID khung và mốc giờ gửi/hiện trong lượt. Ngưỡng 10 giây tính riêng, camera hỏng được miễn. Phụ thuộc đầu dò đã đồng bộ đồng hồ. |
| TCDASH_042 | R1 | — | — | Hai camera cùng phải về Online và phát hình trong 120 giây. Hai ô Dashboard tính 5 giây từ lúc API Online, không chờ Wall. |
| TCCPB_014 | R1 | — | — | Các bước 1–4 lấy t2 theo thao tác cắm dây ở H và I. Cột G vẫn dùng giờ Online. Không đổi sheet. |
| TCCAM_037 | Rà code | — | — | Bước 5 trả vùng, đọc lại rồi mới GET. Teardown đăng ký trước khi sửa và giữ kiểm tra vùng hiện có trước khi ghi. |
| TCFACE_010 | Rà code | — | — | Lọc CAMERA qua nhiều trang, lấy 5 lượt đầu đúng camera rồi so thứ tự tên, giờ, kết quả. Không phụ thuộc ô tìm. |
| TCDASH_003 | Rà code | — | — | Yêu cầu SF_DASH_ISOLATED trước khi phát event. Cần lượt chạy riêng. |
| TCINS_008, TCUSER_019 | Chờ dev | — | — | F ghi MFA hợp lệ trên LAN. Cần màn nhập và API do dev cung cấp, chưa chứng minh đăng nhập MFA. |

Rà lại `8fc71f22..42ccfae8` theo `bf33f031`. R1 kiểm đúng ID, email và nhóm ở GET chi tiết trước từng DELETE, chặn bước 9 nếu bước 6 chưa xong. R2–R4 và R11 sửa đổi mật khẩu lần đầu, kiểm đúng mật khẩu cũ trước reset, kiểm mọi nút xóa trên dòng quản trị và đóng cửa sổ phụ. R5–R9 kiểm ảnh/clip theo API, so ba trạng thái PPE cùng khoảng đo, gắn mẫu event với đợt 72 giờ, đo các nguồn độc lập, nhận cả xác nhận sai tình huống. R10 kiểm từng phiên đếm trước khi thử lại. R12 tách lý do Unknown. R13–R14 đã cập nhật bàn giao A. Không phát hiện lại các lỗi trên trong phạm vi rà diff. Không thấy thêm lời gọi Page/Locator trực tiếp trong test, lưu bí mật hoặc assertion trong page object.

`build -x test`, `git diff --check` và `:tests:secretScan` đạt. `:tests:test --rerun` đạt 134/134, không lỗi hoặc bỏ qua. Bảy lớp theo bàn giao đạt 69 bài. Năm lớp bổ sung gồm EventMarkupTest 13, EventSamplesTest 6, PigHistorySpecTest 10, RefusedDeletesOfflineTest 18, UserHelperOfflineTest 18.

### Lỗi

| Mã | Mức | Loại | File và dòng | Mô tả | Cách tái hiện | Đề xuất |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Logic | WallRecovery.kt:43–61 | Ngừng lấy mẫu ngay khi thấy chuyển động lần đầu trước khi biết giờ cắm dây. Khi mốc đó quá sớm, xóa mẫu rồi có thể báo Fail dù không còn thời gian đo. | Sau khi API báo mất kết nối, bộ đệm còn phát hai khung. Cắm dây và có hình lại đúng hạn nhưng xác nhận đến sau 120 giây. Mẫu sớm bị loại, mẫu đúng không được lưu. Tương tự, khi chỉ bắt đầu quan sát Dashboard sau hạn, không đủ mốc để xác định trễ. | Giữ mẫu qua lúc chờ xác nhận, chọn bằng chứng sau mốc nối lại, phân biệt mất hình thật và thiếu dữ liệu. Kiểm offline mốc sát hạn và xác nhận tới trễ. |

### Phân loại TC lỗi

| TC_ID | Topic code | Review | Lý do |
| --- | --- | --- | --- |
| TCDASH_042, TCCPB_014 | Chưa chạy web | Lỗi test | R1 do cách lưu và phân loại mẫu. Không quy lỗi sản phẩm. |

### Đề xuất thêm vào PLAYBOOK

Khi thao tác được xác nhận sau khi thiết bị đã đổi trạng thái, giữ mẫu có giờ quan sát cho tới lúc đối chiếu với giờ thao tác.

### Việc tiếp theo cho ChatGPT

Sửa R1, thêm kiểm thử biên và gửi lại commit. Chưa chạy web.

## Lượt 2 · 29/12/2026 · Đạt ở mức code và offline

Code `f812305d`. Worktree review sạch, fast-forward từ `faae09a1` tới đúng commit sửa R1. Đọc lại Testcases lúc 20:20 (GMT+7). Cả 34 mã đều giữ nguyên dòng và nội dung A–I so với lượt 1.

### Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
| --- | --- | --- | --- | --- |
| TCDASH_042, TCCPB_014 | Đạt offline | — | — | R1 đã sửa. Mẫu khung đệm trước mốc nối lại không che mẫu thật ở giây 116 và 120. Mẫu quá muộn thiếu bằng chứng trả về chưa thể kết luận. Nếu còn Offline sau hạn rồi mới có hình, kết quả là Fail. |
| Sáu mã còn lại | Rà diff | — | — | Không đổi nội dung TC ở lượt này. Hàm chờ checkpoint dùng mặc định không lấy mẫu với lượt không theo dõi Wall. |

`build -x test`, `git diff --check` và `:tests:secretScan` đạt. `:tests:test --rerun` đạt 60/60 bài offline, không lỗi hoặc bỏ qua. WallRecoveryOfflineTest 5, PlaybackOperatorOfflineTest 21, DashboardReadingsTest 19, ActionTimeOfflineTest 4, CameraRecoveryOfflineTest 11. Không cộng dồn với lượt 1.

### Lỗi và phân loại TC lỗi

R1 đã đóng. Không phát hiện thêm lỗi trong phạm vi sửa. Kết luận giới hạn ở code và kiểm thử offline, chưa xác minh trên web hoặc thiết bị thật.

### Đề xuất thêm vào PLAYBOOK

Giữ hướng dẫn R1 về mốc nối mạng, không bổ sung quy tắc mới.

### Việc tiếp theo cho ChatGPT

Có thể tích hợp nhóm này. Trước khi chạy thật cần chốt MFA, đồng bộ đầu dò khung hình ở cả hai trại, xác nhận t2 trong Data input của TCCPB_014 và bố trí lượt chạy riêng theo PB-012.
