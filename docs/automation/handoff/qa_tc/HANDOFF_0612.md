# Bàn giao topic Swine Farm QA (06/12/2026): viết tiếp TC module TCCPB

Đọc file này trước, rồi nạp skill swine-farm-qa và đọc KB tab 0 (outline). File này thay HANDOFF_3011.md.

## 0. Lệnh mở topic mới

1. Nạp skill `swine-farm-qa`; mở câu trả lời đầu bằng dòng xác nhận skill.
2. Đọc file này; đọc KB tab 0 bằng outline, chỉ đọc mục Việc chờ và dòng cuối Nhật ký.
3. Đọc KB tab 4.7 Camera Playback (node `77a48902-3b73`).
4. Đọc Review v2 sheet `03 Requirement` dòng 127–142 (CPB-PLAY) và sheet `05 Ghi chú dev - API` dòng có CPB hoặc /api/cameras.
5. Đọc Testcases `A230:I240`; xác nhận dòng 234 = TCWALL_016, dòng 235 = TCFACE_001.
6. Viết TCCPB theo mục 3 bằng script sinh JSON (mẫu: `tcwall_mau_sinh_TC.py`), chạy kiểm mục 4.
7. Chèn 13 hàng bằng `insert_dimension` (sheetId 737996588, ROWS, startIndex 234, endIndex 247, inheritFromBefore true); ghi B–I dòng 235–247 theo khối 4 dòng.
8. Đọc lại `A233:I250`, so với JSON; ghi KB tab 0 (Việc chờ, Nhật ký 1 dòng) và tab 4.7.
9. Báo Rin: TC đã ghi, điểm viết "theo dev cung cấp", câu hỏi mới, việc cần dev.

## 1. Nguồn

| Mục | Vị trí |
|---|---|
| Skill | `swine-farm-qa` (TC manual, Review, KB); `swine-farm-automation` (Kotlin + Playwright for Java + JUnit 6) |
| KB | Claude Docs project `43a8ab53-55ff-4f2e-832b-bf79a46ba51c` (https://claude.ai/artifact/9MaZiMVjJMnyr8qtGTVepb). Tab 0 node `4811e5db-4137`, tab 1 `3887ac09-b28b`, tab 4.7 CPB `77a48902-3b73`. Bảng Nhật ký tab 0: id `mcg3ddee996.32687` (insert hàng 3 ô: Ngày, Nội dung, Người) |
| Testcases | Google Sheet `1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k`, tab `Testcases` sheetId/gid `737996588`. Header dòng 29. A là công thức mảng (không ghi), B–I ghi, J–Q công thức, R–Y kết quả ROUND 1 (không ghi) |
| Review UI v2 | Google Sheet `1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s` (sửa trực tiếp được; agent Claude, ChatGPT trong IntelliJ của Rin cũng sửa cùng file: đọc lại ô ngay trước khi ghi). gid: 07 Câu hỏi 2027370028, 08 Cần dev chỉnh 1170995258, 05 Ghi chú dev - API 177512251, 03 Requirement 175898624, 02 Quy tắc chung 1663699837, 00 Hướng dẫn 2135275600, 01 Danh mục màn hình 62981430, 04 Thành phần bỏ 1929554076, 06 Lịch sử thay đổi 763434593 |
| Web test | <URL web> (Rin tự đăng nhập; chỉ đọc; hỏi Rin trước mọi thao tác tạo, sửa, xóa, Start, Export, Deploy, Restart) |
| MQTT test | <địa chỉ MQTT>, port 1883, topic `sfcc/farm/farm-01/ai/events`, QoS 1, tắt Retain |
| Automation | D:\Java\Project\SwineFarm (thư mục SwineFarm kết nối với Cowork; AGENTS.md đã có link Review mới) |

Mẹo đọc sheet: `get_values` với range có mốc dòng cụ thể (A1:A200 có thể bị cắt, không đếm dòng theo kết quả bị cắt). Ô dài: in theo khối 4–8 dòng.

## 2. Trạng thái 06/12/2026

- **Testcases**: module 0–5 (INS, LOG, UXUI, NAV, LANG, DASH) dòng 30–185; TCEVT_001–033 dòng 186–218; TCWALL_001–016 dòng 219–234; TCFACE_001 dòng 235, TCVEH_001 dòng 236 (2 TC lẻ viết theo câu 840, 841). Rin đang test ROUND 1: TC có kết quả ở R giữ nguyên B–I.
- **Ghi trực tiếp** (Rin 03/12): sửa thẳng trên sheet Testcases và Review, không giao CSV, xlsx.
- **Review v2**: đã áp câu 840–842. Câu đóng gần nhất: 826 (Alert theo người vi phạm trong ROI), 827 (TCCPB đủ requirement bằng UI), 828 (mốc Timeline theo nút Resolve/False Positive), 829 (TCEVT đánh số từ 001).
- **Rin chưa trả lời**: 843 (quyền xoá dữ liệu đăng ký), 844 (ô tick Đang hiệu lực xe), 821, 834 (UI 2 box Dashboard mới), 835, 839 (URL web chính thức), 696, 790, 795, 646, 654, 662, 683, 684, 685, 718. Chi tiết: KB tab 1, sheet 07.
- **TCWALL và TCEVT** chờ Rin soát; chữ EN chưa có ghi "theo dev cung cấp".

## 3. Module kế tiếp: TCCPB (Camera Playback)

Feature Module (cột B): `Camera Playback`. Route `/playback` (sheet 01, câu 756); mở trang qua mục sidebar ở TC đầu để kiểm route.

### 3.1 Requirement (sheet 03 dòng 128–142, 15 dòng)

| Req | Nội dung chính |
|---|---|
| CPB-PLAY-01 | Đầu trang: icon phim #155DFC; VI "Xem lại camera", "Xem lại hình đã ghi theo dòng thời gian 24 giờ, mỗi đoạn 30 phút theo khung giờ"; EN "Camera Playback", "Review recorded footage in 30-minute segments" |
| 02 | Cột trái 2 khối: Camera, Ngày (khối Lưu bản ghi đã bỏ 27/11: mọi camera tự ghi). Cột phải: khung phát, dưới là Dòng thời gian |
| 03 | Khối "CAMERA": dropdown "Khu vực" rồi "Camera" (hiện "<mã camera> · <tên camera>"), danh sách theo khu vực, lấy từ Quản lý camera; không có ô Trang trại. EN chưa có |
| 09 | Khối Ngày: "NGÀY: dd/mm/yyyy", lịch "Tháng <m> <yyyy>", nút ‹ ›, tuần bắt đầu CN, ngày chọn nền #155DFC chữ trắng, ghi chú "Bản ghi được giữ 72 giờ. Giờ hiển thị theo giờ Việt Nam (UTC+7)." EN chưa có |
| 10 | Chỉ chọn được ngày trong 72 giờ gần nhất tính cả hôm nay (ví dụ hôm nay 03/11: chọn được 1, 2, 3); ngày tương lai, quá hạn mờ #D1D5DC, không bấm được; › mờ ở tháng hiện tại |
| 11 | Ngày chọn được nhưng camera không có bản ghi: VI "Camera này không có bản ghi trong ngày đã chọn.", EN "No recordings for this camera on this day." |
| 12 | Chưa chọn camera: VI "Chọn camera để xem bản ghi.", EN "Select a camera to see its recordings" |
| 13 | Đã chọn camera, chưa chọn đoạn: "Bấm một đoạn trên dòng thời gian để phát", "Chọn một đoạn 30 phút để phát"; chưa có thanh tiến độ, nút điều khiển |
| 14 | Đang phát: "Đang phát dd/mm/yyyy · hh:mm–hh:mm"; góc trên trái video "dd/mm/yyyy hh:mm:ss" (UTC+7); góc trên phải tốc độ; thanh tiến độ 30 phút, mốc 5 phút; đã phát #155DFC, đã tải #8EC5FF, còn lại #BEDBFF |
| 15 | Nút: đoạn trước, tua lùi, phát/tạm dừng (tròn #155DFC), tua tới, đoạn sau; "06:42:15 / 07:00:00"; "Tốc độ" 0.5×, 1×, 1.5×, 2× (đang chọn nền #155DFC chữ trắng); toàn màn hình; không có tải xuống |
| 16 | Tua theo lần bấm liên tiếp: ±10, ±20, ±30, từ lần 4 mỗi lần ±30 giây; nhãn cam trên nút, vòng tròn cam + nhãn giờ và tổng giây trên thanh, dòng báo trên video; chỉ tải lại khi ngừng bấm; tua lùi dấu −. Ví dụ 06:42:15 bấm tới 3 lần → 06:43:15, lần 4 → 06:43:45 |
| 17 | "DÒNG THỜI GIAN · dd/mm/yyyy"; chú thích Có bản ghi #2B7FFF, Không có bản ghi #E5E7EB, Đang phát #193CB8, Chưa tới (viền nét đứt); 48 ô, mốc 2 giờ; vạch đỏ #FB2C36 nhãn giờ hiện tại; câu giải thích; "<n> đoạn có bản ghi" |
| 18 | Bấm ô có bản ghi phát từ đầu đoạn; ô Không có bản ghi, Chưa tới không phát; rê chuột hiện "11:00–11:30 · có bản ghi 11:10–11:30"; đoạn ghi thiếu phát được phần đã ghi |
| 19 | Luôn ghi hình, không công tắc; tự xoá sau 72 giờ; UTC+7; không gồm video bằng chứng AI |
| 20 | Điện thoại: khối xếp dọc, video và dòng thời gian vừa bề ngang, trang không cuộn ngang |

Quyết định đã chốt: câu 756 (không có API phát video, URL video lấy từ database: không có bước API cho đoạn ghi), 827 (viết đủ requirement bằng UI), 621 (tua theo lần bấm), 622 (chữ VI cho 2 thông báo: Claude đề xuất, Rin nhắn dev), 27/11 (bỏ Lưu bản ghi).

### 3.2 Danh sách TC (13 TC, dòng 235–247)

| TC | Scenario | Phủ | Ý chính | Dữ liệu |
|---|---|---|---|---|
| TCCPB_001 | Happy, Windows | 01, 02, 12 | Bố cục EN khi chưa chọn camera: icon, tiêu đề, phụ đề, 2 khối trái, khung phát "Select a camera to see its recordings"; không có khối Lưu bản ghi, công tắc ghi | Không |
| 002 | Happy, Windows | 01, 03, 09, 11, 12, 13, 17 | Chữ VI: tiêu đề, phụ đề, khối, lịch "Tháng m yyyy", "CN"…"T7", ghi chú 72 giờ, chú thích, câu giải thích, 2 thông báo; Network không có request /api khi đổi ngôn ngữ | Camera ghi liên tục |
| 003 | Happy, Windows | 03 | Chọn Khu vực rồi Camera; danh sách theo khu vực khớp Camera Management và API; hiện "<mã camera> · <tên camera>"; không có ô Trang trại | Camera ở ≥2 khu vực; GET /api/cameras (kiểm tham số ở sheet 05) |
| 004 | Happy, Windows | 13, 17 | Chọn camera, hôm nay: 48 ô, 4 chú thích + mã màu (Computed), mốc 2 giờ, vạch đỏ giờ hiện tại, ô Chưa tới nét đứt, số đoạn có bản ghi khớp số ô xanh; khung phát hướng dẫn chọn đoạn | Camera ghi liên tục từ 00:00 |
| 005 | Happy, Windows | 14, 18 | Bấm ô có bản ghi: phát từ đầu đoạn ≤10 giây, đầu khung "Playing…" (chữ EN theo dev), giờ góc video UTC+7 khớp máy test, thanh tiến độ 3 màu, ô đổi Đang phát | Camera ghi liên tục |
| 006 | Happy, Windows | 15 | Tạm dừng, phát, đoạn trước, đoạn sau, 4 tốc độ (hiện góc video, nút đang chọn nền #155DFC), toàn màn hình (Esc thoát); không có nút tải xuống | Như 005 |
| 007 | Edge, Windows | 16 | Tua tới 4 lần liên tiếp: +10, +20, +30, +30 giây (06:42:15 → 06:43:45 theo ví dụ), nhãn cam, vòng tròn cam, dòng báo; video chỉ tải lại khi ngừng bấm (Network); tua lùi dấu − | Đang phát 1 đoạn |
| 008 | Edge, Windows | 18 | Ô Không có bản ghi và Chưa tới không phát; rê chuột hiện khung giờ và phần có bản ghi; đoạn ghi thiếu phát được phần đã ghi | Dev tạo khoảng không ghi trong 1 đoạn (ví dụ 11:00–11:10) |
| 009 | Happy, Windows | 09 | "NGÀY: dd/mm/yyyy" theo ngày chọn, tuần bắt đầu Sun/CN, ngày chọn nền #155DFC chữ trắng, ghi chú 72 giờ; đổi ngày thì Dòng thời gian, tiêu đề đổi theo | Camera có bản ghi ≥3 ngày |
| 010 | Edge, Windows | 10 | Chỉ hôm nay và 2 ngày trước bấm được; tương lai và quá hạn mờ #D1D5DC, bấm không đổi; › mờ ở tháng hiện tại; ‹ sang tháng trước | Như 009 |
| 011 | Negative, Windows | 11 | Ngày chọn được nhưng camera không có bản ghi → "No recordings for this camera on this day."; Dòng thời gian không có ô xanh | Camera không có bản ghi trong 1 ngày còn hạn (xem 3.3 mục 1) |
| 012 | Happy, Android | 20 | Dọc, ngang: khối xếp dọc, chọn camera, ngày, đoạn, phát được; video và Dòng thời gian vừa bề ngang; lệnh Console trả true | Camera ghi liên tục |
| 013 | Happy, iOS | 20 | Như 012 trên Safari | Như 012 |

CPB-19 phần tự xoá 72 giờ và không gồm video bằng chứng: không kiểm được trên UI, không có API; không viết TC, ghi KB tab 4.7 (đề xuất dev xác nhận cấu hình, đưa vào TCPERF).

### 3.3 Điểm mở cần ghi KB tab 1 và sheet 07 (câu mới đánh số từ 845)

1. CPB-PLAY-11 ví dụ dữ liệu "Camera tắt ghi hình cả ngày" lệch CPB-19 (luôn ghi, không công tắc). Đề xuất: dữ liệu là camera Offline suốt 1 ngày còn hạn (dev cung cấp); sửa cột Dữ liệu của CPB-PLAY-11.
2. CPB-PLAY-10 "72 giờ tính cả hôm nay" và ví dụ "chọn được 1, 2, 3": viết theo ví dụ (hôm nay và 2 ngày trước).
3. Chữ EN chưa có (03, 09, 13–17) và chữ tua lùi: Expected ghi "theo dev cung cấp".

### 3.4 Việc cần dev cho TCCPB

1. Camera ghi liên tục ≥3 ngày; 1 camera có khoảng không ghi trong 1 đoạn; 1 camera không có bản ghi trong 1 ngày còn hạn.
2. Camera ở ≥2 khu vực.
3. Chữ EN các khối, khung phát, Dòng thời gian, dòng báo tua.

## 4. Quy tắc viết TC (tóm tắt; đầy đủ ở skill mục 6)

- B–I: Feature Module, Scenario Type, OS, Test Scenario (mở bằng "Xác minh"), Pre-condition, Data input (mỗi dòng mở bằng "- ", không có thì "- N/A"), Steps ("1. ", liên tục, ≤12, mỗi bước 1 hành động), Expected (số dòng = số bước, dòng N mở "N. ", máy kiểm được: URL, chữ trong ngoặc kép, mã hex/rgb Computed, số đếm, mã HTTP, ngưỡng giây).
- Pre-condition chuẩn (chép từ hằng trong `tcwall_mau_sinh_TC.py`): WEB, CHR, LOGIN, TOK, PM; điện thoại thay CHR bằng dòng thiết bị + viewport 390×844 dọc, 844×390 ngang; lệnh Console `document.documentElement.scrollWidth <= window.innerWidth`.
- Biến: `<URL web>`, `<Username System Admin>`, `<Password System Admin>`, `<token System Admin>`, `<mã camera …>`, `<mã chạy>`, `<giờ chạy>`. Việc máy không tự làm: "Bước thủ công: …" ở Pre-condition.
- Bước API: "Trong Postman, gửi request ở Data input." → "API trả 200; …"; endpoint chỉ lấy từ sheet 05; tên trường chưa có thì "tên trường theo dev cung cấp". Ngưỡng: trang ≤10 giây, video ≤10 giây, tự cập nhật ≤5 giây, camera Online lại <2 phút.
- TC ở chế độ EN, trừ TC chữ VI; chữ EN chưa có: "theo dev cung cấp".
- Trong B–I không ghi: số câu, "đáp án", "đề xuất", tên Rin, KB, Review, Req ID, mã GEN, số dòng sheet, ZeroTier, VPN, câu nhận xét quy trình (chữ UI trong ngoặc kép được miễn). Không dùng các cụm nhấn mạnh và giọng ra lệnh đã cấm; viết "tức thì".
- TC đổi dữ liệu có bước cuối trả môi trường về trạng thái đầu.
- Kiểm trước khi ghi: Scenario "Xác minh", tiền tố "- ", đánh số, số dòng Expected = Steps, cụm cấm ngoài ngoặc kép, ô không mở bằng "=", "+", "@", dẫn chiếu TC_ID tồn tại.

## 5. File trong gói

| File | Dùng cho |
|---|---|
| HANDOFF_0612.md | File này |
| tcwall_mau_sinh_TC.py | Mẫu script sinh TC (hằng Pre-condition, hàm `tc()`, cặp TC điện thoại); đổi B thành "Camera Playback", đường dẫn đầu ra |
| tcevt_mau_sinh_TC.py | Mẫu có MQTT payload, `<mã chạy>` |
| Ke_hoach_TC_module6-8.md | Kế hoạch gốc 21/11 (TCCPB_012–014 Lưu bản ghi đã bỏ; mục 2, 4 còn dùng tra lệch, việc dev) |
