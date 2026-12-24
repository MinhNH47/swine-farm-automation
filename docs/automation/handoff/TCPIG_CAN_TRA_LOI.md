# TCPIG · Phiếu trả lời sau khi rà 20 ca partial

24/12/2026 · Nhánh `tcpig` · [Testcases 499–523](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A499:I523) · [Bảng từng bước](TCPIG_001_025.md)

Rin có thể điền trực tiếp cột **Trả lời** hoặc gửi lại từng mã, ví dụ `D01 …`. Nếu chưa có, ghi người phụ trách và thời điểm dự kiến. Chỉ cần bí danh môi trường, mã camera QA và dữ liệu giả. Không ghi mật khẩu, token, cookie, địa chỉ nội bộ, URL ký sẵn hoặc ảnh/video thật vào file này. Các khóa nêu dưới đây bỏ tiền tố `SF_TCPIG_`.

## 1. Ưu tiên gỡ các bước còn thiếu code

| Mã | Ca và bước | Cần dev cung cấp | Trả lời |
|---|---|---|---|
| D01 | 009 · 3–5, 8 | Mẫu JSON đã ẩn dữ liệu của cùng một phiên ngay sau Stop và sau Save. Tên, kiểu, giá trị countStatus, ghi chú, confidence, duration, nguồn giờ dừng. Stop có nhận aiCount từ trình duyệt không? Cách xác nhận AI Count độc lập? | … |
| D02 | 009 · 3–5 | DOM rút gọn của khối tóm tắt hai cột và dòng AI Count chỉ đọc. Nhãn EN độ tin cậy, đơn vị và cách làm tròn, định dạng thời lượng trên 59 phút, vị trí vùng và lớp AI sau Stop. | … |
| D03 | 010 · 6–8, 009 · 9 | Khi không còn phiên trên API, trường nào của dòng AI Events nối được với đúng ID phiên? Cho ví dụ một event Discrepancy hiển thị và một Matched bị ẩn. Cửa sổ đợi phát event là bao lâu? | … |
| D04 | 015 · 1–9 | GET ROI cho camera có vùng và chưa có vùng. Điểm dùng pixel ảnh gốc hay tỷ lệ, thứ tự x/y, kích thước ảnh gốc, vùng ảnh thực khi có dải đen, sai số chấp nhận, DOM SVG/canvas. | … |
| D05 | 015 · 6–9 | Method, đường dẫn tương đối, body và phản hồi lưu ROI, xóa để trả về chưa có vùng, khóa phiên bản nếu có. Cách đọc lại neo, số khung, đỉnh và vùng PPE riêng. Cách xác nhận cấu hình đã áp dụng. | … |
| D06 | 016 · 4–9 | Body hợp lệ của POST tạo phiên và POST dừng theo ID, kiểu direction, khóa ID dùng trong URL, bắt buộc aiCount hay không, response 403. Cách Admin kiểm chứng và dọn nếu Operator bất ngờ ghi được. | … |
| D07 | 023 · 5–6 | Hai request riêng tải video và Export bằng Operator. Method, đường dẫn tương đối, query/body, ID, cách nhận biết response lỗi 403 không chứa file, có redirect hoặc tạo job không? | … |
| D08 | 024–025 · 6–9 | Thiết bị Android Chrome và iOS Safari có thể dùng, phiên bản, đầu mối thiết bị, cách xác nhận tải file, vuốt ngang và xoay thật. Nếu chỉ giả lập, Rin chốt Q02 phía dưới. | … |

## 2. Hợp đồng dùng chung trước khi chạy QA

| Mã | Ca liên quan | Đề nghị xác nhận bằng dữ liệu giả | Trả lời |
|---|---|---|---|
| D09 | 002, 004–016, 017, 019–025 | GET sessions có items, total, offset và limit=200 không? Cách lấy trang sau, múi giờ, sessionId API có bằng CNT-… hiển thị không, direction có đúng in/out? FIELDS gồm bốn tên trường theo thứ tự đã lưu, dự kiến, camera, lô. Cho mỗi trạng thái Running, Stopped chưa lưu, Saved, Cancelled một dòng JSON. | … |
| D10 | 003–016, 022, 024–025 | GET cameras lọc service=counting có trả đủ camera được gán, cameraId, name, zone, status Online và phân trang không? Cung cấp hai bí danh CAMERA, CAMERA2, tên hiển thị, hai Zone, ROI, hướng và quyền sử dụng riêng. | … |
| D11 | 004–014, 016, 022, 024–025 | Cách xác định ID từ response Start, cách tra khi mất phản hồi, hợp đồng Reset, Save và Resume. Admin xử lý thế nào khi đã Stop chưa Save, hai tab cùng camera, phiên mất kết nối hoặc không thể hủy bằng UI? | … |
| D12 | 009, 010, 013 | EVENT_SESSION, trường mã sự kiện và kiểu event thực tế, thời điểm, camera, severity và status. GET events hỗ trợ offset/limit? Cho dữ liệu giả của Pig Counting và Camera Offline. | … |
| D13 | 014–015 | ROI_FIELDS gồm tên ba trường cấp gốc theo thứ tự mảng đỉnh, neo, số khung. BOTTOM_ANCHOR là giá trị API nào? Nếu lồng nhiều cấp, cho mẫu JSON thay vì ép vào ba tên. | … |
| D14 | 017–023 | HTML rút gọn phần heading, tổng, dòng chạy, dòng đã lưu, bộ lọc và phân trang. Ngày nhập dd/mm/yyyy hay input date ISO? Nhãn thực tế cho Status, Date, Camera, Direction, Batch ID, nút CLEAR, FILTER_CAMERA. | … |
| D15 | 020, 023–025 | Cách nối currentSrc, đường dẫn counting/<camera>/<session>.mp4, phiên và file tải. Nếu blob, URL tạm hoặc chuyển mã, mô tả khóa nối. Với bản MP4 cố định, cần SAVED_ID và VIDEO_SHA256 do dev tính từ file gốc QA độc lập, không gửi video. | … |
| D16 | 021 | EXPORT_COLUMNS gồm 10 tên cách nhau bằng dấu gạch đứng theo thứ tự cột UI trừ EVIDENCE. CSV hay XLSX? Cho một dòng giả đầy đủ, một dòng đang chạy và file rỗng dạng mô tả, gồm cách biểu diễn dấu +, dấu gạch, ngày giờ. | … |

## 3. Chuỗi EN và dữ liệu chạy

| Mã | Ca | Nội dung cần điền | Trả lời |
|---|---|---|---|
| D17 | 001, 003, 017, 018 | Xác nhận icon dùng Lucide và tên class cho heo, camera, tam giác, tick tròn, X tròn, đồng hồ và tải. Nếu khác, cung cấp SVG hoặc thuộc tính truy cập đã bỏ dữ liệu trại. Các ô chọn dùng select chuẩn hay control tùy biến? | … |
| D18 | 004 | INVALID_MESSAGES theo thứ tự Batch trống, ba khoảng trắng, Expected trống, -5, 2.5, abc. Ngăn cách bằng dấu gạch đứng. Trường hợp trình duyệt chặn nhập ghi “chặn nhập”. ZERO_HINT là nguyên văn dòng dự kiến 0. | … |
| D19 | 005, 007, 009, 013 | AI_TAG, COUNT_HINT cho 50, BUSY, NOTE, SAVE, PAUSED, OFFLINE_WARNING, RESUME. Cho biết lớp AI và ROI dùng SVG, canvas hay overlay khác. | … |
| D20 | 008, 010, 024–025 | STOP_TITLE, STOP_WARNING, STOP_PROMPT, STOP_CONFIRM, CANCEL, RESET_TITLE, RESET_WARNING, RESET_CONFIRM. Dùng {batch} và {count} thay phần động tương ứng. | … |
| D21 | 014, 015 | ROI là tên nút mở. ROI_LABELS gồm 9 phần theo thứ tự tiêu đề, nhãn neo, giá trị đáy, nhãn số khung, câu giải thích, lấy khung mới, bỏ đỉnh cuối, xóa vùng, lưu. Ngăn cách bằng dấu gạch đứng. | … |
| D22 | 020, 023–025 | DOWNLOAD và CLOSE là tên truy cập của hai nút trong hộp. Cách bấm Play và xác định thời lượng chuẩn nếu video có phần đệm. | … |
| D23 | 002, 021 | Có thể chuyển bộ dữ liệu cô lập trên cùng origin QA và giữ phiên đăng nhập không? 002 cần hai chiều đã lưu, một đang chạy, một dừng chưa lưu rồi bộ không có phiên lưu hôm nay. 021 cần bảng có dòng rồi bộ hoàn toàn rỗng. Chỉ chuyển bản dữ liệu thử, không xóa lịch sử. Ai xác nhận empty-snapshot và restore-snapshot, kể cả khi kiểm tra lỗi? Sau khi trả lại, test đối chiếu ID, camera, lô, giờ bắt đầu và các phiên đã lưu. | … |
| D24 | 006, 008–010, 013 | SAMPLE là số heo đối chứng dương, mã video đúng/ngược chiều, hướng, thời điểm bắt đầu và kết thúc, ai phát và xác nhận? Riêng 013 cần camera cho phép ngắt, người trực nối lại nếu test lỗi, đồng hồ đồng bộ và mốc ngắt/nối thực. | … |
| D25 | 016–023 | Operator mặc định đã cấp riêng chưa? Cần phiên đã lưu hôm qua, hôm nay đủ ba dấu Diff, hai chiều, lô LOT Inbound Matched trên cam 1, cam 2 chỉ có lô khác Outbound Discrepancy, một phiên chạy và một phiên có video. | … |
| D26 | Toàn nhóm | Bí danh QA, lịch độc quyền tránh Dashboard và các ca dùng chung camera/event, đầu mối xác nhận CHECKPOINTS và hoàn nguyên. QA_ORIGIN và đường dẫn thật chỉ cấu hình cục bộ. | … |

## 4. Rin hoặc CP chốt nghiệp vụ

Các mục này giữ Expected hiện tại cho đến khi có quyết định. Xem [sổ câu hỏi](../requirements/CAN_RIN_CHOT.md).

| Mã | Điểm cần chốt | Trả lời |
|---|---|---|
| Q02 | 024–025 có bắt buộc thiết bị thật để nghiệm thu không? | … |
| Q12 | 016, 023 giữ hiện nút khóa cho Operator và API 403? | … |
| Q14 | 009, 013 giữ Medium/New theo sheet hay đổi theo SRS High và Critical? | … |
| Q17 | 014–015 chỉ sửa ROI ngoài phiên, thời điểm áp dụng và cách phân biệt với PPE? | … |
| Q40 | 006 giữ 2% từng mẫu đến khi CP chốt nghiệm thu bốn phiên × 100? | … |
| Q41 | 010 Camera và lô được dùng lại ngay? Phiên hủy ẩn khỏi UI, biến mất trên API hay trả Cancelled? | … |
| Q42 | 009, 017–022 có tách xác nhận, đính chính và PDF thành đợt khác? | … |
| Q54, Q58 | Chốt camera được rút, người trực, lịch và bộ mẫu đối chứng đã duyệt. | … |
