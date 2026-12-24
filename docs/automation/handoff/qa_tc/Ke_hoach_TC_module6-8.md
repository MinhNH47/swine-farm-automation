# Kế hoạch viết TC: TCEVT, TCWALL, TCCPB (21/11/2026)

Nguồn: review_m68.json (sheet 03 dòng 58–145, 05, 01, 02, 07 tới câu 825, 08), decisions.md, brief.md, tc_module0-5.json, KB tab 4.5, 4.6, 4.7 (phần Review v2 và đáp án 11–13/11), tab 5 (TC đã test), src3/tc_now.xlsx (sheet Testcases hiện chỉ có module 0–5, dòng cuối 183 = TCDASH_036).

Tổng dự kiến: TCEVT 31 Windows + 2 điện thoại = 33; TCWALL 14 + 2 = 16; TCCPB 14 + 2 = 16. Cộng 65 TC.

Quy ước chung cho cả 3 module:
- Pre-condition, MQTT, token, `<mã chạy>`, `<mã camera>` theo mẫu TCNAV_014, TCDASH_025 (topic sfcc/farm/farm-01/ai/events, QoS 1, tắt Retain; detectedObject riêng từng TC, kết thúc bằng `<mã chạy>`; event để lại trên môi trường, câu 793).
- Bước API: "Trong Postman, gửi request … ở Data input" → Expected "API trả 200; …". Tên trường JSON chưa có thì "tên trường theo dev cung cấp" (câu 787).
- Chờ: trang ≤10 giây, tile phát hình ≤10 giây, tự cập nhật ≤5 giây, camera báo Online lại <2 phút (câu 784, 811).
- Không lặp phạm vi đã có: hộp xác nhận không hiện khi đổi Status (TCNAV_014), màu nhãn mức và trạng thái (TCUXUI_028), nhãn mức VI và dropdown Mức độ VI (TCLANG_012), tên loại sự kiện VI (TCLANG_013), dấu "," và "." (TCLANG_015, 016), deep link chi tiết (TCNAV_003), sidebar tô mục cha (TCUXUI_007), không số đỏ ở mục AI Events (TCUXUI_009), hộp tắt lưu bản ghi trong form Sửa camera (TCNAV_015). TC mới chỉ dẫn chiếu, không kiểm lại chi tiết.
- Điện thoại: cặp Android (Chrome) + iOS (Safari), viewport 390×844 và 844×390; kiểm không cuộn ngang bằng document.documentElement.scrollWidth ≤ bề ngang viewport (câu 760). Màn ngang còn chờ câu 825 (đề xuất mặc định: cuộn ngang ở màn ngang là lỗi).

## 1. Danh sách TC đề xuất

Cột "Bước" là số bước ước tính (tối đa 12). "Dữ liệu" là cách dựng; "API" là bước kiểm, nguồn ghi trong ngoặc.

### 1.1 TCEVT (AI Events: EVT-LIST, EVT-DETAIL)

| ID | Tên ngắn | Scenario | Req phủ | Dữ liệu | API kiểm | Bước |
|---|---|---|---|---|---|---|
| TCEVT_001 | Xác minh bố cục Hộp thư sự kiện AI ở EN: tiêu đề, phụ đề, 4 box đúng thứ tự và màu số, hàng bộ lọc, dòng đếm, Sắp xếp, 11 cột, thanh hàng loạt, phân trang; mục AI Events không có số đỏ | Happy | LIST-01, 02, 03, 06, 15, 17, 22, 23 | MQTT 1 event seed | GET /api/events?limit=50; GET /api/events/summary (decisions) | 8 |
| TCEVT_002 | Xác minh chữ tiếng Việt của trang danh sách (tiêu đề, phụ đề, box, 2 dropdown, Lọc, Đặt lại, 4 dropdown thêm, Khoảng thời gian, Sắp xếp, cột, Thao tác hàng loạt) | Happy | LIST-02, 03, 06, 08, 09, 12, 15, 16, 17, 22 | Đặt cpf_lang = "vi"; dữ liệu có sẵn | Không (đổi ngôn ngữ không gọi /api, câu 792) | 8 |
| TCEVT_003 | Xác minh cách đếm 4 box: Sự kiện mới = Critical, High, Warning còn New; Nghiêm trọng, Cảnh báo đếm mọi Status; Info không vào box; lọc 24 giờ qua thì box không đổi | Happy | LIST-04 | MQTT 4 event (Critical, High, Warning, Info); bấm tick event Critical; chọn 24 giờ qua | GET /api/events/summary newEvents, criticalEvents, warningEvents (decisions) | 9 |
| TCEVT_004 | Xác minh Tỷ lệ báo động giả = FP / (Resolved + FP), 1 chữ số thập phân, cập nhật khi đánh FP | Edge | LIST-05 | MQTT 3 event Warning; 1 tick, 2 X; R, F lấy từ total của API trước và sau | GET /api/events?status=Resolved&limit=1, ?status=False Positive&limit=1 (total); GET /api/events/summary falsePositiveRate | 9 |
| TCEVT_005 | Xác minh dropdown Mức độ (Tất cả + 4 mức) và Trạng thái (Tất cả + 3 trạng thái, không In Progress) lọc đúng ở server | Happy | LIST-07, 08 | MQTT 4 event 4 mức; 1 đổi Resolved, 1 đổi FP | GET /api/events?severity=Critical; ?status=False Positive: total bằng dòng đếm | 9 |
| TCEVT_006 | Xác minh nút "Lọc" mở và thu gọn hàng 4 dropdown có nhãn, nền #EFF6FF chữ #1447E6 khi mở; Loại sự kiện có Tất cả + 6 loại (bỏ Restricted Zone); Khu vực, Camera đủ theo Quản lý camera | Happy | LIST-09, 10, 11 | Camera có sẵn | GET /api/cameras?limit=500 (sheet 05 dòng 20) | 8 |
| TCEVT_007 | Xác minh lọc Loại sự kiện, Khu vực, Camera và kết hợp với Mức độ, Trạng thái cho đúng dòng | Happy | LIST-10, 11, 14 | MQTT 4 event khác eventType, zone, cameraId (2 camera) | GET /api/events?eventType=…&areaId=…&camera=… (decisions; giá trị areaId theo dev) | 10 |
| TCEVT_008 | Xác minh Khoảng thời gian: mặc định Tất cả thời gian; 1 giờ, 24 giờ, 7 ngày, 30 ngày qua tính theo giờ Việt Nam ở 2 phía biên | Edge | LIST-12 | MQTT 7 event ts lùi: −50 ph, −70 ph, −23 g 50, −24 g 10, −6 ngày 23 g, −29 ngày 23 g, −31 ngày | GET /api/events?timeRange=… (decisions; giá trị theo dev) | 10 |
| TCEVT_009 | Xác minh "Đặt lại" đưa 6 bộ lọc về Tất cả…, Khoảng thời gian về mặc định, bảng về trang 1 | Happy | LIST-13 | ≥51 event có sẵn | GET /api/events?limit=50&offset=0 | 7 |
| TCEVT_010 | Xác minh đang ở trang 2 mà đổi bộ lọc thì bảng về trang 1; trang 1 và trang 2 không lặp, không sót dòng | Edge | LIST-14, 23 | ≥120 event (có sẵn hoặc script dev) | GET /api/events?limit=50&offset=0 và offset=50: so mã event | 9 |
| TCEVT_011 | Xác minh dòng đếm "<từ>–<đến> / <tổng> sự kiện" theo kết quả lọc và 5 lựa chọn Sắp xếp (mặc định Most recent) chạy ở server trên toàn kết quả | Happy | LIST-15, 16 | MQTT 5 event khác mức, khu vực, loại, camera | GET /api/events?sort=… (giá trị sort theo dev, câu 787) | 11 |
| TCEVT_012 | Xác minh ô dữ liệu: mã sự kiện đơn cách #155DFC, icon camera trước mã camera, Phát hiện nguyên văn, Thời gian 2 dòng (GEN-01), Ghi chú tối đa 2 dòng hoặc "—" | Happy | LIST-18 | MQTT 2 event: 1 có "note" 4 dòng, 1 không note (câu 796) | GET /api/events/{id} (decisions) | 7 |
| TCEVT_013 | Xác minh icon tick, X đổi Status tức thì; cột Trạng thái, 4 box, dòng đếm cập nhật không F5; dòng không có nút sửa | Happy | LIST-19 | MQTT 2 event Warning | GET /api/events/{id}; GET /api/events/summary | 8 |
| TCEVT_014 | Xác minh nút theo trạng thái: Resolved thì tick mờ 0.4, không bấm được; FP thì X mờ; bấm nút còn lại đổi qua lại; không có cách trả về New | Edge | LIST-20, 19 | MQTT 2 event | GET /api/events/{id} | 9 |
| TCEVT_015 | Xác minh chọn dòng: ô từng dòng, ô tiêu đề chọn 50 dòng của trang, nền #EFF6FF 0.5, ô chọn #2563EB, "· n selected" #155DFC; icon mắt vẫn bấm được, mở chi tiết thì bỏ chọn | Happy | LIST-21, 15 | ≥51 event | Không | 9 |
| TCEVT_016 | Xác minh thanh hàng loạt: chưa chọn thì 2 nút mờ; chọn 2 dòng rồi "Resolve Selected"; chọn 2 dòng khác rồi "Mark as False Positive"; box cập nhật | Happy | LIST-22, 19 | MQTT 4 event | GET /api/events?limit=50 (status 4 event); endpoint hàng loạt dev cung cấp (không gọi trực tiếp) | 9 |
| TCEVT_017 | Xác minh phân trang: 50 dòng mỗi trang, tối đa 5 số trang, trang hiện tại nền #155DFC, « ‹ mờ ở trang đầu, › » mờ ở trang cuối | Happy | LIST-23 | Tổng ≥301 event (script dev) | GET /api/events?limit=50&offset=… (total, decisions) | 9 |
| TCEVT_018 | Xác minh API danh sách trả 422 với limit 0, limit 501, severity lạ; POST /api/events trả 405 | Negative | LIST-23 (phân trang server) | Không | GET /api/events?limit=0, 501, severity=Medium (422, sheet 05 dòng 11); POST /api/events (405, decisions) | 5 |
| TCEVT_019 | Xác minh mở chi tiết bằng icon mắt và bằng mã sự kiện; quay lại bằng ← và nút Back giữ bộ lọc, sắp xếp, trang đang xem | Happy | LIST-24 | ≥51 event | Không | 9 |
| TCEVT_020 | Xác minh event mới vào danh sách, box, dòng đếm trong ≤5 giây không F5 | Performance | LIST-25 | MQTT 2 event, đồng hồ; dev tạm dừng pipeline AI (câu 794) | GET /api/events/summary | 7 |
| TCEVT_021 | Xác minh Operator xem được danh sách và chi tiết; tick, X, 2 nút hàng loạt, Xử lý, Báo động giả, Ghi chú hiện nhưng không bấm được; PATCH bằng token Operator trả 403, Farm Manager trả 200 | Security/Permission | LIST-26, DETAIL-17 | MQTT 1 event; tài khoản Operator, Farm Manager tạo bằng UI (câu 790) | PATCH /api/events/{id} token Operator → 403, token Farm Manager → 200 (decisions, sheet 05 dòng 16) | 10 |
| TCEVT_022 | Xác minh khi chưa có event: 3 box 0, Tỷ lệ báo động giả "—", dòng đếm 0 sự kiện, bảng trống | Edge | LIST-27, 05 | Dev dựng database rỗng và khôi phục sau TC (như TCDASH_034) | GET /api/events/summary (falsePositiveRate null, sheet 05 dòng 12) | 5 |
| TCEVT_023 | Xác minh bố cục chi tiết event New ở EN: ←, tiêu đề, "Evidence Overview", 2 cột, khung video (#111827, "● RECORDING" #E7000B, ngày giờ, nút phát, "Click to play video evidence", "Duration"), khối thông tin 4 mục, Timeline, 3 nút, Ghi chú trống | Happy | DETAIL-01, 02, 03, 06, 09, 10, 14 | MQTT 1 event Critical | GET /api/events/{id} | 8 |
| TCEVT_024 | Xác minh chữ tiếng Việt trang chi tiết theo danh sách Việt hóa (sheet 08 mục 1–5) | Happy | DETAIL-01, 03, 06, 09, 10, 11, 14, 15 | Event của TCEVT_023 (MQTT riêng), cpf_lang = "vi" | Không | 7 |
| TCEVT_025 | Xác minh Mức độ, Trạng thái, Camera, thời điểm phát hiện khớp dòng danh sách và API; mục không áp dụng "—"; không có AI Confidence; có 2 mục thời gian xử lý, phản hồi (giây) | Happy | DETAIL-07, 08 | MQTT 1 event (ts biết trước) | GET /api/events/{id} (tên trường 2 mốc theo dev) | 7 |
| TCEVT_026 | Xác minh P95 thời gian xử lý ≤3 giây và thời gian phản hồi cảnh báo ≤5 giây trên 100 event | Performance | DETAIL-08 | 100 event do AI pipeline thật sinh (MQTT không có timestamp frame); dev xuất 100 giá trị | Endpoint xuất dev cung cấp (sheet 05 dòng 17) | 5 |
| TCEVT_027 | Xác minh nút phát phát video bằng chứng trong khung, thời lượng hiển thị bằng độ dài video, video dài hơn 15 giây vẫn phát đủ | Happy | DETAIL-04 | Event AI thật có video >15 giây (Disinfection hoặc Pig Counting), dev cung cấp | GET /api/events/{id} (link video, decisions) | 6 |
| TCEVT_028 | Xác minh Event Timeline: 3 mốc nối vạch #D1D5DC, chấm #E7000B, #F54900, #99A1AF; giờ mốc phát hiện bằng thời điểm phát hiện | Happy | DETAIL-09 | MQTT 1 event | GET /api/events/{id} (mốc Timeline) | 6 |
| TCEVT_029 | Xác minh đổi Status ở chi tiết: "Resolve" → nút "Resolved" nền #00A63E; "False Positive" → FP; bấm lại "Resolve"; không có "Reset to New"; danh sách, box ở tab khác cập nhật không F5 | Happy | DETAIL-10, 11, 12, 13 | MQTT 1 event; tab 2 mở danh sách | GET /api/events/{id}; GET /api/events/summary | 10 |
| TCEVT_030 | Xác minh Ghi chú: ô nhập viền #2B7FFF, "Hủy" giữ ghi chú cũ, "Lưu ghi chú" hiện ở chi tiết và cột Ghi chú danh sách (2 dòng đầu), sửa được ở Resolved và FP | Happy | DETAIL-14, 15; LIST-18 | MQTT 1 event; ghi chú 3 dòng | GET /api/events/{id} (note) | 11 |
| TCEVT_031 | Xác minh mở /events/EVT-000000000000 hiện thông báo không tìm thấy sự kiện, không trang trắng, API trả 404 | Negative | DETAIL-16 | Không | GET /api/events/EVT-000000000000 → 404 (sheet 05 dòng 18) | 4 |
| TCEVT_032 | Xác minh trên Android (Chrome) dọc, ngang: danh sách co giãn, box xếp lại, bảng cuộn trong khung, trang không cuộn ngang; tick đổi Status; chi tiết xếp dọc, video vừa bề ngang | Happy | LIST-28, DETAIL-18 | MQTT 1 event | GET /api/events/{id} | 10 |
| TCEVT_033 | Như TCEVT_032 trên iOS (Safari) | Happy | LIST-28, DETAIL-18 | MQTT 1 event | GET /api/events/{id} | 10 |

Req không phủ: DETAIL-05 (bằng chứng lưu 180 ngày): không chờ được 180 ngày trong đợt test và không có API dọn theo tuổi file; đề xuất dev xác nhận cấu hình lưu trữ, đưa vào TCPERF hoặc TCINS. LIST-01 phủ ở TCUXUI_009, TCEVT_001 chỉ thêm 1 ý.

### 1.2 TCWALL (Camera Wall: WALL-LIVE, /camera-wall)

| ID | Tên ngắn | Scenario | Req phủ | Dữ liệu | API kiểm | Bước |
|---|---|---|---|---|---|---|
| TCWALL_001 | Xác minh bố cục Camera Wall ở EN dạng lưới: tiêu đề, phụ đề, dropdown "All Cameras", 2 nút chế độ, không có dropdown trang trại; 4 box đúng nhãn, màu số; 4 ô mỗi hàng ở 1440 px; thành phần ô và vị trí chỉ ghi khu vực | Happy | WALL-01, 02, 05, 07 | Camera có sẵn (≥5, có ≥1 Offline) | GET /api/cameras?limit=500 (sheet 05 dòng 20) | 8 |
| TCWALL_002 | Xác minh chữ tiếng Việt: tiêu đề, phụ đề, lọc, box, "● TRỰC TIẾP", "NGOẠI TUYẾN", "Không có tín hiệu", "Cảnh báo", cột danh sách, "Đang cảnh báo", dòng hướng dẫn khung xem lớn | Happy | WALL-01, 03, 05, 08, 09, 10, 13, 15, 16 | cpf_lang = "vi"; có camera Online, Offline (Alert theo câu hỏi Q1) | Không | 9 |
| TCWALL_003 | Xác minh 4 box: Trực tuyến gồm camera có cảnh báo, Tổng = Trực tuyến + Ngoại tuyến, khớp API, Quản lý camera và Dashboard | Happy | WALL-06 | Dữ liệu có sẵn | GET /api/cameras?limit=500; GET /api/dashboard activeCameras, offlineCameras (decisions) | 7 |
| TCWALL_004 | Xác minh dropdown lọc (Tất cả camera, Có cảnh báo, Ngoại tuyến) lọc đúng số ô bằng số box, áp cho cả lưới và danh sách; không có lọc Khu vực | Happy | WALL-03 | ≥1 Offline, ≥1 có cảnh báo (cách dựng theo Q1) | GET /api/cameras?limit=500 | 9 |
| TCWALL_005 | Xác minh 2 nút chế độ xem: nút đang chọn nền trắng trên nhóm #F3F4F6, icon #101828, nút kia #4A5565; đổi dạng giữ bộ lọc | Happy | WALL-04 | Không | Không | 6 |
| TCWALL_006 | Xác minh ô camera Online: nhãn "● LIVE", chấm xanh, hình phát trong ≤10 giây, giờ hh:mm:ss chạy theo giờ Việt Nam, tên camera, khu vực chữ #99A1AF | Happy | WALL-07, 08 | Camera Online | GET /api/cameras (status online) | 7 |
| TCWALL_007 | Xác minh ô camera Offline: "OFFLINE", chấm đỏ, icon mất sóng, "No Signal" #6A7282, giờ "–", không nút phát; không có trạng thái "Lỗi media server" ở ô, cột, bộ lọc | Happy | WALL-10, 11 | Camera Offline (dev để sai RTSP hoặc rút mạng) | GET /api/cameras: chỉ online, offline | 7 |
| TCWALL_008 | Xác minh người vi phạm vào ROI thì ô bật nhãn Alert và viền đỏ, box "With Alerts" +1, cột "Active"; giữ tới khi người ra ROI kể cả khi event đã Resolved; chỉ 1 event; cập nhật ≤5 giây | E2E | WALL-09, 12, 16, 17 | Bước thủ công: người mặc thiếu PPE đi vào, ra ROI của camera PPE đang chạy pipeline (hoặc theo Q1) | GET /api/cameras (trường cảnh báo theo dev); GET /api/events?camera=…&eventType=PPE | 11 |
| TCWALL_009 | Xác minh Alert không bật khi người mặc đủ PPE trong ROI, khi có event Pig Counting, Camera Offline; 2 người vi phạm, 1 người ra thì Alert vẫn bật | Edge | WALL-12 | 2 người thật; MQTT event Pig Counting, Camera Offline cùng cameraId | GET /api/cameras | 10 |
| TCWALL_010 | Xác minh khung xem lớn mở từ nút phóng to (lưới) và icon mắt (danh sách): tên, vị trí, "● LIVE" #05DF72, nút X, "<mã camera> • LIVE", dòng hướng dẫn đóng; hình phát | Happy | WALL-13 | Camera Online | Không | 7 |
| TCWALL_011 | Xác minh đóng khung xem lớn bằng X, bấm ra ngoài, phím Esc; về đúng chế độ xem và bộ lọc trước đó | Edge | WALL-14 | Không | Không | 9 |
| TCWALL_012 | Xác minh dạng danh sách: 5 cột in hoa #6A7282, mã camera đơn cách, Khu vực 2 dòng (không Farm), Trạng thái chỉ Online / Offline, cột With Alerts | Happy | WALL-15, 16 | ≥1 Offline | GET /api/cameras | 6 |
| TCWALL_013 | Xác minh camera mất kết nối tự chuyển OFFLINE ở ô, box, danh sách trong ≤5 giây kể từ lúc API ghi nhận offline, không F5; cắm lại thì Online <2 phút và LIVE ≤5 giây | Recovery | WALL-17, 06 | Bước thủ công: rút, cắm dây mạng camera test | GET /api/cameras lặp mỗi 10 giây | 9 |
| TCWALL_014 | Xác minh camera mới thêm ở Camera Management hiện trên Camera Wall dạng hình thuần, Tổng camera +1 khớp Dashboard; xóa camera thì ô mất | Edge | WALL-06 (KB câu 685) | Thêm camera bằng "Add Camera" (RTSP dev cung cấp), xóa sau TC | GET /api/cameras; GET /api/dashboard | 9 |
| TCWALL_015 | Xác minh trên Android (Chrome) dọc, ngang: lưới giảm số ô mỗi hàng, trang không cuộn ngang, đổi chế độ, khung xem lớn vừa màn hình và đóng được | Happy | WALL-18 | Camera có sẵn | Không | 8 |
| TCWALL_016 | Như TCWALL_015 trên iOS (Safari) | Happy | WALL-18 | Camera có sẵn | Không | 8 |

Req không phủ: không có. WALL-11 phủ bằng kiểm "không có trạng thái Lỗi media server" ở TCWALL_007, 012.

### 1.3 TCCPB (Camera Playback: CPB-PLAY, /playback)

Theo câu 756: không có API phát video, URL video lấy từ database; TC kiểm chọn và phát trên UI, không có bước API cho đoạn ghi. TC đánh dấu (lõi) là phần câu 756 yêu cầu; phần còn lại chờ Q2.

| ID | Tên ngắn | Scenario | Req phủ | Dữ liệu | API kiểm | Bước |
|---|---|---|---|---|---|---|
| TCCPB_001 | Xác minh bố cục ở EN khi chưa chọn camera: icon phim #155DFC, "Camera Playback", phụ đề, 3 khối trái, khung phát "Select a camera to see its recordings" (lõi) | Happy | CPB-01, 02, 12 | Không | Không | 5 |
| TCCPB_002 | Xác minh chữ tiếng Việt: tiêu đề, phụ đề, khối, lịch "Tháng m yyyy", "CN"…"T7", chú thích, câu giải thích, thông báo chưa chọn camera, hộp tắt ghi | Happy | CPB-01, 03, 04, 05, 09, 12, 13, 17 | cpf_lang = "vi" | Không | 8 |
| TCCPB_003 | Xác minh khối Camera: chọn Khu vực rồi Camera, danh sách theo khu vực khớp Quản lý camera, hiện "<mã camera> · <tên camera>", không có ô Trang trại (lõi) | Happy | CPB-03 | Camera ở ≥2 khu vực | GET /api/cameras?limit=500 (sheet 05 dòng 20) | 7 |
| TCCPB_004 | Xác minh chọn camera và hôm nay: Dòng thời gian 48 ô, 4 chú thích, mốc mỗi 2 giờ, vạch đỏ giờ hiện tại, ô Chưa tới nét đứt, số đoạn có bản ghi; khung phát hướng dẫn chọn đoạn (lõi) | Happy | CPB-13, 17 | Camera ghi liên tục từ 00:00 hôm nay | Không | 7 |
| TCCPB_005 | Xác minh bấm ô có bản ghi thì phát từ đầu đoạn trong ≤10 giây; đầu khung "Đang phát dd/mm/yyyy · hh:mm–hh:mm", giờ góc video UTC+7, thanh tiến độ 3 màu, ô đổi Đang phát (lõi) | Happy | CPB-14, 18, 19 | Camera ghi liên tục | Không (câu 756) | 7 |
| TCCPB_006 | Xác minh nút điều khiển: tạm dừng, phát, đoạn trước, đoạn sau, 4 tốc độ (hiện ở góc video), toàn màn hình; không có nút tải xuống | Happy | CPB-15 | Camera ghi liên tục | Không | 9 |
| TCCPB_007 | Xác minh tua theo lần bấm liên tiếp ±10, ±20, ±30, rồi ±30 giây; nhãn cam, vòng tròn cam, dòng báo; video chỉ tải lại khi ngừng bấm; tua lùi dấu − | Edge | CPB-16 | Đang phát 1 đoạn | Không | 8 |
| TCCPB_008 | Xác minh ô Không có bản ghi và Chưa tới không phát; rê chuột hiện khung giờ và phần có bản ghi; đoạn ghi thiếu phát được phần đã ghi | Edge | CPB-18 | Dev tạo khoảng không ghi, ví dụ 11:00–11:10 | Không | 7 |
| TCCPB_009 | Xác minh khối Ngày: "NGÀY: dd/mm/yyyy" theo ngày chọn, lịch tháng, tuần bắt đầu CN, ngày chọn nền #155DFC, ghi chú 72 giờ UTC+7; đổi ngày thì Dòng thời gian đổi theo | Happy | CPB-09 | Camera có bản ghi ≥3 ngày | Không | 6 |
| TCCPB_010 | Xác minh chỉ chọn được hôm nay và 2 ngày trước; ngày tương lai và quá 72 giờ mờ #D1D5DC, không bấm được; › mờ ở tháng hiện tại | Edge | CPB-10, 19 | Như TCCPB_009 | Không | 7 |
| TCCPB_011 | Xác minh ngày chọn được nhưng camera không có bản ghi thì hiện "No recordings for this camera on this day." / "Camera này không có bản ghi trong ngày đã chọn." | Negative | CPB-11 | Camera tắt ghi cả ngày (dev cung cấp) | Không | 5 |
| TCCPB_012 | Xác minh Lưu bản ghi: công tắc, ô trạng thái; tắt mở hộp xác nhận (mã camera ở tiêu đề, 3 ý, "Huỷ", "Tắt ghi hình" #E17100); Huỷ giữ nguyên; Tắt ghi hình đổi trạng thái; bật lại không hộp | Happy | CPB-04, 05, 06 | Camera test đang bật ghi | Không (endpoint bật, tắt dev cung cấp nếu cần) | 9 |
| TCCPB_013 | Xác minh khi tắt ghi: sau ≥35 phút các ô từ lúc tắt là Không có bản ghi, bản ghi cũ vẫn phát, Camera Wall vẫn LIVE; bật lại thì có bản ghi mới | Edge | CPB-07 | Camera test; TC kéo dài khoảng 70 phút | GET /api/cameras (camera vẫn online) | 9 |
| TCCPB_014 | Xác minh Operator thấy công tắc mờ, icon khóa và ghi chú; request bật, tắt bằng token Operator trả 403; vẫn chọn và phát được video | Security/Permission | CPB-08 | Tài khoản Operator (tạo bằng UI); request mẫu chép từ DevTools Network của System Admin | Request bật, tắt lưu bản ghi (endpoint dev cung cấp, sheet 05 dòng 23) token Operator → 403 | 8 |
| TCCPB_015 | Xác minh trên Android (Chrome) dọc, ngang: các khối xếp dọc, chọn camera, ngày, đoạn và phát được; video, Dòng thời gian vừa bề ngang; trang không cuộn ngang | Happy | CPB-20 | Camera ghi liên tục | Không | 8 |
| TCCPB_016 | Như TCCPB_015 trên iOS (Safari) | Happy | CPB-20 | Camera ghi liên tục | Không | 8 |

Req không phủ trọn: CPB-19 chỉ phủ phần giờ UTC+7 (TCCPB_005) và lịch 72 giờ (TCCPB_010); phần "file tự xoá sau 72 giờ" và "không gồm video bằng chứng" không kiểm được trên UI và không có API (câu 756): đề xuất dev xác nhận cấu hình, đưa vào TCPERF.

## 2. Chỗ lệch

| # | Req ID | Trích ngắn | Nguồn lệch | Đề xuất mặc định |
|---|---|---|---|---|
| 1 | EVT-LIST-10, 18 | "tên loại hiện như wireframe (tiếng Anh) ở cả chế độ VI" | Review + KB 4.5 (câu 603) ↔ câu 770 (mới hơn, danh sách giữ tiếng Anh bỏ tên loại sự kiện), decisions.md, TCLANG_013 (Việt hóa, theo dev) | Theo câu 770: tên loại Việt hóa, chữ theo dev cung cấp; "PPE", "LPR" giữ (GEN-03); sửa EVT-LIST-10 |
| 2 | EVT-DETAIL-04 | "không giới hạn 15 giây" | Sheet 05 dòng 19 "tối đa 15 giây" ↔ Review, câu 613, sheet 05 dòng 152 | Theo Review (613); sửa sheet 05 dòng 19 |
| 3 | EVT-LIST-11, 14 | Lọc Khu vực | Sheet 05 dòng 11 ghi cả "zone" và areaId ↔ câu 789 chỉ areaId | Dùng areaId; giá trị theo dev |
| 4 | EVT-LIST-26, DETAIL-17 | "(đề xuất câu 586 b)" cho X, Báo động giả, Ghi chú | Dòng "Đã chốt" nhưng còn chữ "đề xuất" | Theo đề xuất: 3 thao tác dùng quyền Xử lý sự kiện; Operator không có |
| 5 | EVT-DETAIL-09 | Timeline "theo wireframe": "Mobile push notification…", "Awaiting Response" | Câu 612 ↔ KB ý 6 (bỏ Mobile alert); mô tả mốc VI chưa có; mốc cuối khi Resolved, FP chưa rõ | Kiểm tên mốc, giờ, màu; mô tả mốc theo dev cung cấp; mốc cuối ghi Actual result (Q3) |
| 6 | EVT-DETAIL-12 | FP: "Sửa ghi chú hoặc Ghi chú", "nền màu" | Câu 615 "giữ như hiện tại" (web) ↔ Review suy từ 03 #2; chưa có mã màu | "Ghi chú" khi chưa có ghi chú, "Sửa ghi chú" khi đã có; màu nút ghi Actual result (Q3) |
| 7 | EVT-DETAIL-01→16 | Trang chi tiết | Câu 610: "screen này sẽ còn đổi, Rin cấp UI sau"; KB 4.5 giữ "Rin gửi UI chi tiết sau" | Viết theo Review hiện tại (Q3) |
| 8 | EVT-DETAIL-08 | 2 mục thời gian | Wireframe, chữ VI/EN chưa có; sheet 05 dòng 109: web chưa có | Nhãn theo dev cung cấp; TC chạy ra Failed tới khi dev làm |
| 9 | EVT-LIST-02, 06, 13, 15, 17, 19; DETAIL-01, 11, 14, 15, 16; WALL-01, 15; CPB-03→17 | "EN: chưa có" | Review còn trống chữ EN (hoặc VI ở DETAIL-08, 16) | Expected ghi chữ theo dev cung cấp; TC EN kiểm vị trí, nghĩa |
| 10 | EVT-LIST-12 | EN "30 days" | R34 ↔ mẫu "Last 7 days" | Ghi theo dev cung cấp (đề xuất "Last 30 days") |
| 11 | EVT (cả module) | TCEVT_001, 005, 006, 010 đã test (Failed, Passed) | KB tab 5 "TC đã test giữ B–I" ↔ tc_now.xlsx không còn TCEVT | Viết mới từ TCEVT_001 (Q4) |
| 12 | Sheet Hướng dẫn | TCEVT "Escalate", lọc Zone; TCWALL "lọc theo Zone, đổi kiểu lưới" | Hướng dẫn ↔ Review v2 (không Escalate, không lọc Zone, 2 chế độ xem) | Sửa mô tả module ở Hướng dẫn khi giao CSV |
| 13 | WALL-LIVE-12, 09, 03 | "Alert … giữ tới khi không còn người vi phạm trong ROI, không phụ thuộc event đã xử lý" | Review, KB 4.6 (445, 446) ↔ câu 822 "có event violation ở camera nào thì camera đấy hiện alert" | Theo Review; MQTT không dùng để bật Alert (Q1) |
| 14 | WALL-LIVE-06, 11 | Trạng thái chỉ Online / Offline | Sheet 05 dòng 20 (status "lỗi media server"), GEN-07.24 còn màu Lỗi media server | Theo Review (618, 629); sửa sheet 05 dòng 20, GEN-07.24 |
| 15 | WALL-LIVE-06 | "Số camera khớp Quản lý camera" | KB 4.6 đáp án 112: Camera Wall chỉ hiện camera đã gán Edge ↔ câu 630 (Edge: Assigned / Unassigned) | Pre: mọi camera đã gán Edge; nếu có Unassigned thì Tổng camera = số camera Assigned |
| 16 | WALL-LIVE-07 | Giờ hh:mm:ss trên ô | KB 4.6 đáp án 113 (giờ là mock data, để sau) ↔ Review 13/11 | Theo Review (mới hơn) |
| 17 | WALL-LIVE-08, 09, 10, 13, 16 | "TRỰC TIẾP", "NGOẠI TUYẾN", "Cảnh báo", "Đang cảnh báo" (đề xuất) | Câu 620 "Việt hóa hết" ↔ sheet 08 bảng Việt hóa chỉ có "Không có tín hiệu", dòng hướng dẫn | Expected dùng chữ đề xuất; khác thì ghi Actual result |
| 18 | WALL-LIVE-17 | Tự chuyển OFFLINE | Sheet 05 dòng 111 "dev chưa làm"; dòng 110 Esc là bug | Giữ requirement; TC chạy ra Failed |
| 19 | (KB 685) | Camera mới thêm hiện dạng hình thuần | KB 4.6 có, Review chưa có dòng | Thêm 1 dòng WALL-LIVE; TCWALL_014 phủ |
| 20 | CPB-PLAY-01→20 | 20 dòng Đã chốt | decisions.md, câu 756 "chỉ cần test là có thể chọn và phát video" ↔ Review đủ 20 dòng | Q2 |
| 21 | CPB-PLAY-05 | "Tắt lưu bản ghi cho CAM-FaID-01?", "Tắt ghi hình", 3 ý | TCNAV_015 (form Sửa camera): "Tắt lưu bản ghi cho camera này?", "Tắt lưu bản ghi", 1 câu | Mỗi màn theo requirement riêng; Rin xác nhận TCNAV_015 theo CAM-EDIT |
| 22 | CPB-PLAY-10 | "72 giờ gần nhất, tính cả hôm nay" | Ví dụ "Hôm nay 03/11: chọn được 1, 2, 3" ↔ 72 giờ trước có thể rơi vào ngày thứ 4 | Theo ví dụ: hôm nay và 2 ngày trước |
| 23 | CPB-PLAY-16 | Tua lùi | Chữ tua lùi chưa có; wireframe vẽ +30 giây mỗi lần ↔ câu 621 | Kiểm số giây; chữ nhãn theo dev |
| 24 | CPB-PLAY-08, 18, 19 | API danh sách đoạn, API bật/tắt ghi | Sheet 05 dòng 22, 23 ↔ câu 756 "T ko có api phần này" | Không có bước API danh sách đoạn; 403 kiểm bằng request chép từ DevTools |
| 25 | GEN-04 | Màn ngang 844×390 | Câu 824 (web đang cuộn ngang ở màn ngang) ↔ NAV-SHELL-22, câu 760; câu 825 chưa trả lời | Coi cuộn ngang là lỗi (đề xuất câu 825) |

Mục 9 gom nhiều dòng; đếm là 25 chỗ lệch.

## 3. Câu hỏi cần Rin quyết

| # | Câu hỏi | Đề xuất mặc định | TC ảnh hưởng |
|---|---|---|---|
| Q1 | Nhãn Alert trên Camera Wall: bật khi người vi phạm trong ROI (WALL-LIVE-12) hay khi camera có event vi phạm (câu 822)? Tắt khi người ra ROI hay khi event đổi khỏi New? Event giả gửi qua MQTT (cameraId của camera) có bật Alert không? | Theo WALL-LIVE-12: bật khi AI phát hiện người vi phạm trong ROI, tắt khi không còn người vi phạm, không phụ thuộc Status event; TC dùng người thật trước camera PPE; MQTT không dùng để bật Alert | TCWALL_002, 003, 004, 008, 009, 015, 016 |
| Q2 | Camera Playback: câu 756 "chỉ cần test chọn và phát video" có nghĩa chỉ viết TC chọn và phát, hay vẫn kiểm đủ 20 dòng CPB-PLAY (lịch, tua, Lưu bản ghi, quyền) bằng UI, chỉ bỏ bước API? | Kiểm đủ 20 dòng bằng UI, không bước API cho video; nếu chỉ chọn và phát thì giữ TCCPB_001, 003, 004, 005, 015, 016 | TCCPB_002, 006–014 |
| Q3 | Trang chi tiết sự kiện (câu 610 "sẽ còn đổi"): đã có UI mới chưa? Nếu chưa, event Báo động giả hiện nút nào ("Ghi chú" hay "Sửa ghi chú") và màu gì; mốc cuối Timeline khi event Resolved, FP ghi gì? | Viết theo Review hiện tại; FP: nút "Báo động giả" là trạng thái hiện tại, "Ghi chú" khi chưa có ghi chú, "Sửa ghi chú" khi đã có; màu nút và mốc cuối ghi Actual result | TCEVT_023, 024, 028, 029, 030 |
| Q4 | TCEVT_001, 005, 006, 010 đã test (KB tab 5) không còn trên sheet: viết mới từ TCEVT_001 hay giữ 4 TC cũ, đánh số TC mới tiếp theo? | Viết mới từ TCEVT_001; kết quả cũ giữ ở KB làm lịch sử | Toàn bộ TCEVT (ID) |

## 4. Việc cần dev

| # | Việc | TC dùng |
|---|---|---|
| 1 | Script hoặc lệnh dựng ≥301 event test (MQTT hàng loạt) để kiểm phân trang tối đa 5 số trang | TCEVT_009, 010, 015, 017, 019 |
| 2 | Môi trường database rỗng (dựng, khôi phục), dùng chung với TCDASH_027, 034 | TCEVT_022 |
| 3 | Danh sách giá trị tham số: areaId của từng khu vực, timeRange, sort; tên trường JSON của event (mã, mức, trạng thái, mô tả, note, Timeline, link video, 2 mốc thời gian) | TCEVT_003–031 |
| 4 | Endpoint thao tác hàng loạt (Resolve, False Positive) và body PATCH /api/events/{id} | TCEVT_016, 021 |
| 5 | Làm 2 mục thời gian xử lý, phản hồi cảnh báo (sheet 05 dòng 109) và cách xuất 100 giá trị để tính P95 (sheet 05 dòng 17) | TCEVT_025, 026 |
| 6 | Event AI thật có video bằng chứng dài hơn 15 giây (Disinfection hoặc Pig Counting) và 100 event do pipeline thật sinh | TCEVT_026, 027 |
| 7 | Trả 404 cho GET /api/events/{id} không tồn tại; 422 cho tham số sai | TCEVT_018, 031 |
| 8 | Camera Wall: bỏ dropdown trang trại, cột "Farm/Zone", trạng thái "Lỗi media server"; tự chuyển OFFLINE không F5; sửa phím Esc (sheet 05 dòng 110–112, 148–150) | TCWALL_001, 007, 011–013 |
| 9 | Trường cảnh báo của camera trong GET /api/cameras; camera PPE chạy pipeline có ROI để người thật vào, ra | TCWALL_003, 004, 008, 009 |
| 10 | Camera test rút được dây mạng; 1 camera Offline cố định; RTSP camera để thêm mới | TCWALL_007, 013, 014 |
| 11 | Camera ghi liên tục ≥3 ngày; 1 camera có khoảng không ghi trong 1 đoạn (ví dụ 11:00–11:10); 1 camera tắt ghi cả ngày | TCCPB_004–011, 015, 016 |
| 12 | Endpoint bật, tắt Lưu bản ghi (kiểm 403 cho Operator, sheet 05 dòng 23) | TCCPB_014 |
| 13 | Tạm dừng pipeline AI của camera thật khi chạy TC đếm box, tự cập nhật (câu 794) | TCEVT_003, 004, 020 |
| 14 | Tài khoản Operator, Farm Manager: QA tạo bằng UI "Add User" (chưa có API, câu 790) | TCEVT_021, TCCPB_014 |
