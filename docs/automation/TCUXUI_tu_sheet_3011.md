# TCUXUI (Layout UX / UI) — bản online sheet Swine Farm TestCases, 30/11/2026

Cột B–I của 32 TC TCUXUI_001–032. TCUXUI_001 đã test ROUND 1: Passed. Nguồn chính vẫn là sheet online; tải lại khi TC đổi.

## TCUXUI_001 · Happy Case · Windows

**Test Scenario:** Xác minh sidebar hiện đủ 13 mục đúng thứ tự: 8 mục menu chính và 5 mục của nhóm "APPLICATIONS", mỗi mục có icon.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.

**Data input:**

- 8 mục menu chính theo thứ tự: "Dashboard", "AI Events", "Camera Wall", "Camera Playback", "Camera Management", "Edge Devices", "AI Model Library", "User Management".
- Nhãn nhóm: "APPLICATIONS".
- 5 mục của nhóm theo thứ tự: "FaceID Access Control", "Face Monitoring", "Vehicle Access Control", "Pig Counting", "PPE Compliance".

**Steps:**

1. Bấm mục sidebar "Dashboard" (/) và quan sát sidebar bên trái từ trên xuống.
2. Quan sát icon của 8 mục menu chính.
3. Quan sát phần dưới mục "User Management".
4. Quan sát các mục dưới nhãn "APPLICATIONS".
5. Đếm tổng số mục menu bấm được trên sidebar.

**Expected result:**

1. Sidebar hiện đủ 8 mục menu chính đúng thứ tự: "Dashboard", "AI Events", "Camera Wall", "Camera Playback", "Camera Management", "Edge Devices", "AI Model Library", "User Management"; không thừa, không thiếu mục.
2. Mỗi mục có 1 icon ở bên trái chữ; không mục nào thiếu icon hay hiện ô vuông thay icon.
3. Có nhãn nhóm "APPLICATIONS" chữ in hoa màu xám nằm dưới mục "User Management".
4. Có đủ 5 mục đúng thứ tự: "FaceID Access Control", "Face Monitoring", "Vehicle Access Control", "Pig Counting", "PPE Compliance"; "PPE Compliance" ở cuối nhóm; mỗi mục có icon bên trái.
5. Tổng cộng 13 mục (8 + 5); không có mục cũ nào khác; chữ các mục không bị cắt, không xuống dòng đè lên nhau.

## TCUXUI_002 · Happy Case · Windows

**Test Scenario:** Xác minh bố cục chung sau đăng nhập: sidebar cố định 256 px, header trắng 64 px chỉ có chuông, vùng nội dung nền xám nhạt chứa tiêu đề trang.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Cửa sổ Chrome rộng 1440 px (đặt bằng DevTools > Toggle device toolbar > Responsive 1440 × 900 nếu màn hình khác cỡ; automation: viewport 1440×900).
- DevTools (F12) mở sẵn, dùng công cụ Inspect và tab Computed.

**Data input:**

- Mã màu: sidebar #0F172B; header #FFFFFF, kẻ dưới #E5E7EB; nền vùng nội dung #F9FAFB.

**Steps:**

1. Bấm mục sidebar "Dashboard" (/).
2. Dùng Inspect chọn khối sidebar.
3. Cuộn vùng nội dung của Dashboard xuống cuối trang.
4. Dùng Inspect chọn khối header.
5. Quan sát nội dung trong header.
6. Dùng Inspect chọn vùng nội dung.
7. Bấm mục sidebar "AI Events" (/events).
8. Dùng Inspect chọn khối sidebar rồi khối header.
9. Bấm mục sidebar "Camera Management" (/camera-management).
10. Dùng Inspect chọn khối sidebar rồi khối header.

**Expected result:**

1. Dashboard mở tại <URL web>/.
2. Sidebar nằm sát mép trái, Computed width 256 px, cao bằng chiều cao cửa sổ; background-color #0F172B.
3. Sidebar và header đứng yên (cố định), chỉ vùng nội dung cuộn; không xuất hiện thanh cuộn ngang.
4. Header nằm phía trên vùng nội dung, bên phải sidebar, Computed height 64 px; background-color #FFFFFF; border-bottom 1 px màu #E5E7EB.
5. Header chỉ có icon chuông ở góc phải; không có tiêu đề trang, ô tìm kiếm, avatar hay nút khác.
6. Vùng nội dung bắt đầu từ x = 256, background-color #F9FAFB; tiêu đề trang ("CP Swine Farm System") và phụ đề "Farm Monitoring Overview" nằm trong vùng nội dung, không nằm trong header.
7. AI Events mở tại <URL web>/events.
8. AI Events giữ cùng bố cục: sidebar width 256 px, header height 64 px chỉ có chuông, tiêu đề trang nằm trong vùng nội dung.
9. Camera Management mở tại <URL web>/camera-management.
10. Camera Management giữ cùng bố cục: sidebar width 256 px, header height 64 px chỉ có chuông; Console không có lỗi đỏ.

## TCUXUI_003 · Happy Case · Windows

**Test Scenario:** Xác minh đầu sidebar có logo, tên sản phẩm "CP Swine Farm System" 2 dòng chữ trắng đậm, nút thu gọn sát mép phải và tên sản phẩm giữ nguyên ở EN và VI.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.

**Data input:**

- Tên sản phẩm: "CP Swine Farm System"; chữ trắng #FFFFFF, đậm hơn chữ mục menu.

**Steps:**

1. Bấm mục sidebar "Dashboard" (/) và quan sát đầu sidebar.
2. Nhấn F12, dùng Inspect chọn chữ tên sản phẩm ở đầu sidebar và xem tab Computed.
3. Dùng Inspect chọn chữ mục "Dashboard" trên sidebar.
4. Quan sát mép phải của đầu sidebar.
5. Chọn tab Network, gõ /api/ vào ô lọc.
6. Bấm nút "VI" ở công tắc ngôn ngữ dưới đầu sidebar.
7. Bấm nút "EN".

**Expected result:**

1. Logo nằm bên trái; bên phải logo là tên sản phẩm "CP Swine Farm System" xếp 2 dòng, chữ trắng, đậm; không còn chữ "SW Command Center".
2. color #FFFFFF; ghi lại giá trị font-weight.
3. font-weight của chữ mục "Dashboard" nhỏ hơn font-weight của tên sản phẩm (tên sản phẩm đậm hơn).
4. Có nút thu gọn sidebar (icon khung có mũi tên trái) sát mép phải, cùng hàng với logo và tên sản phẩm.
5. Tab Network chỉ hiện request có /api/ trong đường dẫn.
6. Các mục menu chuyển sang tiếng Việt; tên sản phẩm ở đầu sidebar vẫn là "CP Swine Farm System", không bị dịch. Tab Network không có request mới tới /api/ (chuyển ngôn ngữ không gọi API).
7. Các mục menu trở lại tiếng Anh; tên sản phẩm vẫn là "CP Swine Farm System"; bố cục đầu sidebar không đổi. Tab Network vẫn không có request mới tới /api/.

## TCUXUI_004 · Happy Case · Windows

**Test Scenario:** Xác minh công tắc "EN" / "VI" nằm ngay dưới đầu sidebar, phía trên đường kẻ ngăn menu, và nút đang chọn có nền xanh chữ trắng.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.

**Data input:**

- Mã màu nút đang chọn: nền #155DFC, chữ #FFFFFF.

**Steps:**

1. Bấm mục sidebar "Dashboard" (/) và quan sát khu vực ngay dưới đầu sidebar.
2. Nhấn F12, dùng Inspect chọn nút "EN" và xem tab Computed.
3. Dùng Inspect chọn nút "VI".
4. Chọn tab Network, gõ /api/ vào ô lọc.
5. Bấm nút "VI".
6. Dùng Inspect chọn nút "VI".
7. Dùng Inspect chọn nút "EN".
8. Bấm nút "EN".
9. Bấm mục sidebar "AI Events" (/events).
10. Bấm mục sidebar "User Management" (/users).

**Expected result:**

1. Có công tắc gồm 2 nút "EN" và "VI" nằm ngang nhau, ngay dưới đầu sidebar và phía trên đường kẻ ngăn với menu.
2. Nút "EN" (đang chọn) có background-color #155DFC, chữ #FFFFFF.
3. Nút "VI" (chưa chọn) không có nền xanh: chữ màu xám trên nền tối của sidebar.
4. Tab Network chỉ hiện request có /api/ trong đường dẫn.
5. Nút "VI" chuyển thành nút đang chọn; công tắc giữ nguyên vị trí; tab Network không có request mới tới /api/.
6. Nút "VI" có background-color #155DFC, chữ #FFFFFF.
7. Nút "EN" chữ xám trên nền tối, không có nền xanh.
8. Nút "EN" trở lại nền #155DFC, chữ #FFFFFF; nút "VI" trở lại chữ xám.
9. Công tắc "EN" / "VI" ở cùng vị trí, "EN" vẫn là nút nền xanh.
10. Công tắc "EN" / "VI" ở cùng vị trí, "EN" vẫn là nút nền xanh.

## TCUXUI_005 · Happy Case · Windows

**Test Scenario:** Xác minh ở chế độ VI, sidebar hiện đủ 13 mục đúng tên tiếng Việt và đúng thứ tự.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; đã chọn "VI" ở công tắc ngôn ngữ (khóa cpf_lang = "vi"); automation: context trình duyệt mới, đăng nhập rồi bấm nút "VI".

**Data input:**

- 8 mục menu chính: "Bảng điều khiển", "Sự kiện AI", "Màn hình camera", "Xem lại camera", "Quản lý camera", "Thiết bị Edge", "Thư viện mô hình AI", "Quản lý người dùng".
- Nhãn nhóm: "ỨNG DỤNG".
- 5 mục của nhóm: "Kiểm soát FaceID", "Giám sát khuôn mặt", "Kiểm soát xe", "Đếm heo", "Tuân thủ PPE".

**Steps:**

1. Bấm mục sidebar "Bảng điều khiển" (/) và quan sát 8 mục menu chính.
2. Quan sát nhãn nhóm dưới mục "Quản lý người dùng".
3. Quan sát 5 mục của nhóm.
4. Quan sát độ dài chữ của các mục.
5. Nhấn F12, chọn tab Network, gõ /api/ vào ô lọc.
6. Bấm nút "EN" để trả web về chế độ EN.

**Expected result:**

1. Đúng thứ tự và đúng chữ: "Bảng điều khiển", "Sự kiện AI", "Màn hình camera", "Xem lại camera", "Quản lý camera", "Thiết bị Edge", "Thư viện mô hình AI", "Quản lý người dùng"; mỗi mục có icon bên trái.
2. Nhãn nhóm là "ỨNG DỤNG", chữ in hoa màu xám.
3. Đúng thứ tự và đúng chữ: "Kiểm soát FaceID", "Giám sát khuôn mặt", "Kiểm soát xe", "Đếm heo", "Tuân thủ PPE"; "Tuân thủ PPE" ở cuối nhóm.
4. Không mục nào còn chữ tiếng Anh ngoài thuật ngữ (FaceID, PPE, AI, Edge, camera); chữ không bị cắt, không tràn khỏi sidebar 256 px.
5. Tab Network chỉ hiện request có /api/ trong đường dẫn.
6. Sidebar trở lại 13 mục tiếng Anh, "Dashboard" ở đầu. Tab Network không có request mới tới /api/ khi đổi ngôn ngữ.

## TCUXUI_006 · Happy Case · Windows

**Test Scenario:** Xác minh bấm 1 mục trên sidebar mở đúng trang và chỉ mục của trang đang mở được tô nền xanh, chữ và icon trắng, bo góc.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.

**Data input:**

- Mã màu: mục đang mở nền #155DFC, chữ và icon #FFFFFF; mục khác chữ #CAD5E2.
- Đường dẫn: "Dashboard" → /; "AI Events" → /events; "User Management" → /users.

**Steps:**

1. Bấm mục sidebar "Dashboard".
2. Nhấn F12, dùng Inspect chọn mục "Dashboard" rồi chọn mục "AI Events".
3. Bấm mục sidebar "AI Events".
4. Bấm mục sidebar "User Management".
5. Đếm số mục có nền xanh trên sidebar.

**Expected result:**

1. Dashboard mở, thanh địa chỉ là <URL web>/; mục "Dashboard" có nền xanh, chữ và icon trắng, 4 góc bo tròn.
2. Mục "Dashboard": background-color #155DFC, chữ #FFFFFF, border-radius lớn hơn 0 px. Mục "AI Events": không có nền xanh, chữ #CAD5E2.
3. AI Events mở, thanh địa chỉ là <URL web>/events; nền xanh chuyển sang mục "AI Events"; mục "Dashboard" trở về chữ #CAD5E2, không còn nền xanh.
4. User Management mở, thanh địa chỉ là <URL web>/users; chỉ mục "User Management" có nền xanh.
5. Đúng 1 mục có nền xanh; 12 mục còn lại chữ xám nhạt, không mục nào giữ nền xanh của trang trước.

## TCUXUI_007 · Edge Case · Windows

**Test Scenario:** Xác minh khi mở trang chi tiết sự kiện (/events/<id>), mục cha "AI Events" trên sidebar vẫn được tô nền xanh.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- AI Events có ít nhất 1 event; chưa có thì publish payload ở Data input bằng MQTTX (broker mqtt://192.168.88.234, port 1883; sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.

**Data input:**

- 1 event bất kỳ trong bảng AI Events.
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload dựng dữ liệu (khi cần): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI chi tiet <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/<id>, header Authorization: Bearer <token System Admin> (<id> là mã trên thanh địa chỉ của trang chi tiết event).

**Steps:**

1. Bấm mục sidebar "AI Events".
2. Bấm icon mắt ở dòng event đầu bảng.
3. Quan sát sidebar ở trang chi tiết.
4. Trong Postman, gửi request GET /api/events/<id> ở Data input.

**Expected result:**

1. AI Events mở tại /events; mục "AI Events" có nền xanh.
2. Trang chi tiết mở trong tối đa 5 giây, thanh địa chỉ dạng <URL web>/events/<id>; nút ← ở đầu trang.
3. Mục "AI Events" vẫn có nền xanh, chữ và icon trắng; không mục nào khác có nền xanh; sidebar không rơi vào trạng thái không tô mục nào.
4. API trả 200; body là chi tiết của event có mã trùng <id> trên thanh địa chỉ (tên trường mã theo dev cung cấp).

## TCUXUI_008 · E2E Case · Windows

**Test Scenario:** Xác minh cả 13 mục trên sidebar đều mở được trang của mình và mục vừa bấm được tô nền xanh.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Mở "Edge Devices" từ sidebar và ghi đường dẫn vào Actual result, không kiểm URL.

**Data input:**

- Đường dẫn đã biết: "Dashboard" → /; "AI Events" → /events; "Camera Wall" → /camera-wall; "Camera Playback" → /playback; "Camera Management" → /camera-management; "User Management" → /users; "FaceID Access Control" → /applications/faceid-access-control.

**Steps:**

1. Nhấn F12, chọn tab Network, tích Preserve log, chọn bộ lọc Doc.
2. Bấm lần lượt 8 mục menu chính từ "Dashboard" tới "User Management", chờ mỗi trang tối đa 10 giây.
3. Bấm lần lượt 5 mục của nhóm "APPLICATIONS" từ "FaceID Access Control" tới "PPE Compliance".
4. Quan sát sidebar, header sau mỗi lần chuyển trang.
5. Xem bảng Network (bộ lọc Doc) sau khi đã mở đủ 13 mục.
6. Chọn tab Console.

**Expected result:**

1. DevTools mở ở tab Network, bảng đang lọc loại document.
2. Mỗi lần bấm, thanh địa chỉ đổi sang đường dẫn của mục (đường dẫn đã biết khớp Data input; đường dẫn của "Edge Devices" ghi vào Actual result) và trang hiện tiêu đề trong tối đa 10 giây; mục vừa bấm có nền xanh; không trang nào trắng, không trang nào hiện 404.
3. Mỗi lần bấm, thanh địa chỉ đổi sang đường dẫn của mục và trang AI service hiện tiêu đề trong tối đa 10 giây; "FaceID Access Control" mở /applications/faceid-access-control; mục vừa bấm có nền xanh.
4. Sidebar, công tắc "EN" / "VI", chuông và thẻ tài khoản hiện ở mọi trang, không nhấp nháy mất rồi hiện lại.
5. Không có request document mới phát sinh khi chuyển mục: web không tải lại toàn trang.
6. Console không có lỗi đỏ phát sinh do chuyển trang.

## TCUXUI_009 · Happy Case · Windows

**Test Scenario:** Xác minh mục "AI Events" trên sidebar không có ô số đỏ, kể cả khi chuông đang có số chưa đọc.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI so do <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish payload ở Data input.
2. Quan sát chuông ở header trong 5 giây.
3. Quan sát mục "AI Events" trên sidebar.
4. Bấm nút thu gọn sidebar và quan sát icon của mục AI Events.
5. Bấm nút mở rộng sidebar.
6. Bấm mục "AI Events".
7. Trong Postman, gửi request GET /api/events/unread-count ở Data input.

**Expected result:**

1. MQTTX báo publish thành công.
2. Chuông có ô tròn đỏ với số chưa đọc từ 1 trở lên.
3. Mục "AI Events" chỉ có icon và chữ; không có ô số đỏ, chấm đỏ hay nhãn số nào cạnh mục.
4. Sidebar thu thành thanh icon; icon AI Events không có số hay chấm đỏ.
5. Sidebar mở rộng lại; mục "AI Events" vẫn không có ô số đỏ.
6. AI Events mở; mục "AI Events" (đang tô nền xanh) vẫn không có ô số đỏ.
7. API trả 200; body {"count": N} với N bằng số trên chuông (từ 1 trở lên), trong khi sidebar không hiện số này.

## TCUXUI_010 · Happy Case · Windows

**Test Scenario:** Xác minh thẻ tài khoản ghim ở đáy sidebar hiện avatar, họ và tên, nhóm quyền của tài khoản đang đăng nhập và icon đăng xuất.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Có tài khoản Farm Manager <Username Farm Manager>, họ và tên Hoàng Thu Hà; chưa có thì System Admin tạo bằng nút "Add User" ở User Management.
- Trạng thái đầu: chưa đăng nhập; Local Storage của <URL web> không có khóa cpf_token, cpf_lang (cửa sổ ẩn danh mới; automation: context trình duyệt mới), nên web mở ở chế độ EN.
- Máy test đã cài Postman.
- <token Farm Manager>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản Farm Manager (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).

**Data input:**

- Username: <Username Farm Manager>; Password: <Password Farm Manager> (họ và tên: Hoàng Thu Hà).
- Request GET <URL web>/api/users, header Authorization: Bearer <token Farm Manager>.

**Steps:**

1. Đăng nhập bằng <Username Farm Manager>, <Password Farm Manager>.
2. Quan sát đáy sidebar.
3. Quan sát nội dung thẻ tài khoản.
4. Bấm mục sidebar "User Management" (/users).
5. Bấm mục sidebar "AI Events" (/events).
6. Nhấn F12, mở Application > Local Storage và chép giá trị cpf_token.
7. Trong Postman, gửi request GET /api/users ở Data input.

**Expected result:**

1. Đăng nhập thành công: thanh địa chỉ là <URL web>/ trong tối đa 10 giây, header có chuông, không còn thẻ đăng nhập.
2. Thẻ tài khoản nằm ở đáy sidebar, phía trên thẻ có 1 đường kẻ ngang ngăn với menu.
3. Bên trái là avatar tròn màu xanh có icon người; dòng 1 là "Hoàng Thu Hà" chữ trắng; dòng 2 là "Farm Manager" chữ xám; icon đăng xuất sát mép phải thẻ; không có chữ mẫu "Quản trị viên", "Cán bộ ATSH".
4. Thẻ tài khoản giữ nguyên vị trí và nội dung như ở Dashboard.
5. Thẻ tài khoản giữ nguyên vị trí và nội dung như ở Dashboard.
6. Khóa cpf_token có giá trị khác rỗng (là <token Farm Manager>).
7. API trả 200; bản ghi có email của tài khoản đang đăng nhập có họ tên "Hoàng Thu Hà" và nhóm Farm Manager, khớp 2 dòng trên thẻ (tên trường theo dev cung cấp); body không có mật khẩu.

## TCUXUI_011 · Happy Case · Windows

**Test Scenario:** Xác minh nút thu gọn đưa sidebar về thanh icon không có chữ, vùng nội dung và header giãn theo, và bấm lại thì sidebar mở rộng như cũ.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.

**Data input:**

- N/A

**Steps:**

1. Bấm mục sidebar "User Management" (/users) ngay sau khi đăng nhập và quan sát sidebar.
2. Nhấn F12, chọn tab Network, gõ /api/ vào ô lọc.
3. Bấm nút thu gọn ở đầu sidebar.
4. Quan sát thanh icon từ trên xuống.
5. Quan sát vùng nội dung và header.
6. Bấm icon "AI Events" trên thanh icon.
7. Bấm nút mở rộng.

**Expected result:**

1. Sidebar mặc định ở trạng thái mở rộng (Computed width 256 px, có chữ các mục).
2. Tab Network chỉ hiện request có /api/ trong đường dẫn.
3. Sidebar thu thành thanh hẹp chỉ có icon; không còn chữ tên sản phẩm, chữ mục menu, nhãn "APPLICATIONS", họ tên ở thẻ tài khoản. Tab Network không có request mới tới /api/ (thu gọn sidebar không gọi API).
4. Có logo CP, nút mở rộng, 2 nút "EN" / "VI" xếp dọc, icon của 13 mục menu theo đúng thứ tự, đường kẻ ngăn nhóm ứng dụng; icon của mục User Management (trang đang mở) có nền xanh.
5. Vùng nội dung và header giãn rộng ra, lấp phần sidebar vừa thu; chuông vẫn ở góc phải header; bảng người dùng không vỡ, không có thanh cuộn ngang.
6. AI Events mở; icon AI Events có nền xanh; sidebar vẫn ở trạng thái thu gọn.
7. Sidebar mở rộng lại, Computed width 256 px, hiện đủ chữ 13 mục, tên sản phẩm, thẻ tài khoản; vùng nội dung và header co lại tương ứng.

## TCUXUI_012 · Edge Case · Windows

**Test Scenario:** Xác minh trạng thái thu gọn của sidebar được giữ khi chuyển trang, còn nhấn F5 hoặc đăng nhập lại thì sidebar về mở rộng.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.

**Data input:**

- Username: <Username System Admin>; Password: <Password System Admin>.

**Steps:**

1. Ở Dashboard, bấm nút thu gọn sidebar.
2. Bấm icon "AI Events" trên thanh icon.
3. Bấm icon "Camera Wall" trên thanh icon.
4. Bấm icon "User Management" trên thanh icon.
5. Nhấn F5 ở User Management.
6. Bấm nút thu gọn sidebar lần nữa.
7. Mở tab 2, truy cập <URL web>.
8. Ở tab 2, bấm icon đăng xuất ở thẻ tài khoản.
9. Quay lại tab 1 và bấm icon "AI Events" trên thanh icon.
10. Ở tab 1, đăng nhập lại bằng <Username System Admin>, <Password System Admin>.

**Expected result:**

1. Sidebar thu thành thanh icon.
2. AI Events mở tại /events; sidebar vẫn thu gọn.
3. Camera Wall mở tại /camera-wall; sidebar vẫn thu gọn.
4. User Management mở tại /users; sidebar vẫn thu gọn.
5. Trang tải lại, vẫn ở <URL web>/users; sidebar trở về trạng thái mở rộng (Computed width 256 px).
6. Sidebar thu thành thanh icon.
7. Tab 2 mở Dashboard ở trạng thái đã đăng nhập.
8. Tab 2 về trang đăng nhập.
9. Tab 1 về <URL web>/login trong tối đa 5 giây vì phiên đã kết thúc.
10. Vào Dashboard, thanh địa chỉ là <URL web>/ trong tối đa 10 giây (không quay lại /events); sidebar ở trạng thái mở rộng (Computed width 256 px), không giữ trạng thái thu gọn của phiên trước.

## TCUXUI_013 · Happy Case · Windows

**Test Scenario:** Xác minh icon chuông xám ở góc phải header và số chưa đọc hiện trong ô tròn đỏ chữ trắng ở góc trên bên phải icon, đúng bằng số của API.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI chuong <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.
- Mã màu: chuông #4A5565; ô số nền #FB2C36, chữ #FFFFFF.

**Steps:**

1. Trong MQTTX, publish payload ở Data input.
2. Quan sát header trong 5 giây.
3. Nhấn F12, dùng Inspect chọn icon chuông và xem tab Computed.
4. Dùng Inspect chọn ô số trên chuông.
5. Trong Postman, gửi request GET /api/events/unread-count ở Data input.

**Expected result:**

1. MQTTX báo publish thành công.
2. Icon chuông nằm ở góc phải header; ở góc trên bên phải icon có ô tròn đỏ chứa số chưa đọc (từ 1 trở lên), số nằm gọn trong ô.
3. Icon chuông màu #4A5565.
4. Ô số có background-color #FB2C36, chữ #FFFFFF, dạng tròn.
5. API trả 200; body {"count": N} với N bằng số đang hiện trên chuông.

## TCUXUI_014 · Happy Case · Windows

**Test Scenario:** Xác minh số chưa đọc trên chuông chỉ đếm event mức Critical, High, Warning, không đếm event mức Info, và về 0 khi bấm chuông.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- Automation thay bước 1, 2 bằng POST <URL web>/api/events/mark-read (body theo dev cung cấp) với <token System Admin> rồi tải lại trang.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Info: {"eventType":"PPE","severity":"Info","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI dem Info <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Payload Warning, High, Critical: như trên, đổi severity lần lượt thành "Warning", "High", "Critical" và detectedObject thành "TCUXUI dem Warning", "TCUXUI dem High", "TCUXUI dem Critical".
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Bấm icon chuông.
2. Nhấn F5.
3. Trong MQTTX, publish payload Info.
4. Quan sát chuông trong 10 giây.
5. Trong MQTTX, publish payload Warning.
6. Trong MQTTX, publish payload High.
7. Trong MQTTX, publish payload Critical.
8. Quan sát chuông trong 5 giây sau lần publish cuối, không nhấn F5.
9. Trong Postman, gửi request GET /api/events/unread-count ở Data input.
10. Bấm mục sidebar "AI Events" (/events).

**Expected result:**

1. Hộp danh sách mở; số chưa đọc về 0, ô tròn đỏ biến mất.
2. Trang tải lại, hộp danh sách đóng; chuông không có ô tròn đỏ.
3. MQTTX báo publish thành công.
4. Chuông vẫn không có ô tròn đỏ; số không tăng vì event mức Info.
5. MQTTX báo publish thành công.
6. MQTTX báo publish thành công.
7. MQTTX báo publish thành công.
8. Chuông hiện ô tròn đỏ với số 3.
9. API trả 200; body là {"count": 3}.
10. Bảng có đủ 4 event vừa publish (có <mã chạy>), kể cả event Info; cả 4 có Status "New".

## TCUXUI_015 · Edge Case · Windows

**Test Scenario:** Xác minh event chưa đọc chuyển sang False Positive thì số chưa đọc trên chuông giảm 1 tức thì, không cần F5, còn dòng event đã hiện trong hộp chuông vẫn giữ nguyên trong hộp.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login. Tài khoản có quyền Xử lý sự kiện (mặc định System Admin).
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- Automation thay bước 1, 2 bằng POST <URL web>/api/events/mark-read (body theo dev cung cấp) với <token System Admin> rồi tải lại trang.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI FP <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.
- Request GET <URL web>/api/events/recent, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Bấm icon chuông.
2. Nhấn F5.
3. Trong MQTTX, publish payload ở Data input.
4. Quan sát chuông trong 5 giây.
5. Bấm mục sidebar "AI Events" (/events), bấm icon X tròn (False Positive) ở dòng event có chuỗi "TCUXUI FP".
6. Quan sát chuông trong 5 giây, không nhấn F5.
7. Bấm icon chuông và tìm event "TCUXUI FP" trong danh sách.
8. Trong Postman, gửi request GET /api/events/unread-count ở Data input.
9. Trong Postman, gửi request GET /api/events/recent ở Data input.

**Expected result:**

1. Hộp danh sách mở; số chưa đọc về 0.
2. Trang tải lại; chuông không có ô tròn đỏ.
3. MQTTX báo publish thành công.
4. Chuông hiện ô tròn đỏ với số 1.
5. Status của dòng đổi sang "False Positive" tức thì, không hiện hộp xác nhận.
6. Ô tròn đỏ trên chuông biến mất trong tối đa 5 giây mà không cần F5: số chưa đọc giảm 1 (từ 1 về 0).
7. Hộp danh sách mở; dòng event "TCUXUI FP" vẫn có trong danh sách (dòng đã hiện trên chuông giữ nguyên).
8. API trả 200; body là {"count": 0}.
9. API trả 200; danh sách recent không có event "TCUXUI FP" (recent loại False Positive); dòng event trong hộp chuông vẫn giữ.

## TCUXUI_016 · Edge Case · Windows

**Test Scenario:** Xác minh chuông chỉ tính event trong 7 ngày gần nhất tính cả hôm nay theo giờ Việt Nam: event của ngày thứ 7 được tính, event cũ hơn 1 ngày không được tính.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- Gọi ngày chạy test là ngày D (giờ Việt Nam).
- Automation thay bước 1, 2 bằng POST <URL web>/api/events/mark-read (body theo dev cung cấp) với <token System Admin> rồi tải lại trang.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload A (ngày thứ 7, tính): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI 7 ngay A <mã chạy>","ts":"<ngày D − 6 ngày>T00:00:30+07:00"}
- Payload B (ngoài 7 ngày, không tính): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI 7 ngay B <mã chạy>","ts":"<ngày D − 7 ngày>T23:59:30+07:00"}
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.
- Request GET <URL web>/api/events/recent, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Bấm icon chuông.
2. Nhấn F5.
3. Trong MQTTX, publish payload B.
4. Quan sát chuông trong 10 giây.
5. Trong MQTTX, publish payload A.
6. Quan sát chuông trong 5 giây.
7. Bấm icon chuông và cuộn tới cuối danh sách.
8. Trong Postman, gửi request GET /api/events/recent ở Data input.
9. Trong Postman, gửi request GET /api/events/unread-count ở Data input.

**Expected result:**

1. Hộp danh sách mở; số chưa đọc về 0.
2. Trang tải lại; chuông không có ô tròn đỏ.
3. MQTTX báo publish thành công.
4. Chuông vẫn không có ô tròn đỏ: event B nằm ngoài 7 ngày nên không được tính.
5. MQTTX báo publish thành công.
6. Chuông hiện ô tròn đỏ với số 1.
7. Danh sách có event "TCUXUI 7 ngay A" (ngày hiện là ngày D trừ 6 ngày, dạng dd/mm/yyyy); không có event "TCUXUI 7 ngay B".
8. API trả 200; danh sách có event A, không có event B; không có event nào có thời gian trước 00:00:00 của ngày D trừ 6 ngày (giờ Việt Nam).
9. API trả 200; body là {"count": 1} (chỉ event A được tính).

## TCUXUI_017 · Security/Permission Case · Windows

**Test Scenario:** Xác minh số chưa đọc trên chuông tính riêng cho từng tài khoản: tài khoản này bấm chuông không làm đổi số của tài khoản khác.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: cửa sổ Chrome thường đăng nhập <Username System Admin>; cửa sổ ẩn danh đăng nhập <Username Farm Manager>; web ở chế độ EN (automation: 2 context trình duyệt riêng).
- Số chưa đọc của cả 2 tài khoản là 0: bấm chuông ở mỗi cửa sổ, hoặc gửi POST <URL web>/api/events/mark-read (body theo dev cung cấp) với token của từng tài khoản.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp). <token Farm Manager>: lấy cùng cách với tài khoản Farm Manager.
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI rieng tai khoan <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request 1: GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.
- Request 2: GET <URL web>/api/events/unread-count, header Authorization: Bearer <token Farm Manager>.
- Request 3: GET <URL web>/api/events/unread-count, không có header Authorization.

**Steps:**

1. Trong MQTTX, publish payload ở Data input.
2. Quan sát chuông ở cả 2 cửa sổ trong 5 giây.
3. Ở cửa sổ của System Admin, bấm icon chuông.
4. Ở cửa sổ của Farm Manager, nhấn F5 và quan sát chuông.
5. Trong Postman, gửi Request 1 (GET /api/events/unread-count, token System Admin) ở Data input.
6. Trong Postman, gửi Request 2 (GET /api/events/unread-count, token Farm Manager) ở Data input.
7. Trong Postman, gửi Request 3 (GET /api/events/unread-count, không token) ở Data input.

**Expected result:**

1. MQTTX báo publish thành công.
2. Chuông của System Admin và chuông của Farm Manager đều hiện số 1.
3. Số chưa đọc của System Admin về 0, ô tròn đỏ biến mất.
4. Chuông của Farm Manager vẫn hiện số 1, không bị về 0 theo System Admin.
5. API trả 200; body là {"count": 0}.
6. API trả 200; body là {"count": 1}.
7. API trả 401; body không có số chưa đọc của tài khoản nào.

## TCUXUI_018 · Edge Case · Windows

**Test Scenario:** Xác minh bấm chuông (đánh dấu đã đọc) không làm đổi Status của event.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload: {"eventType":"PPE","severity":"High","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI giu status <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events?limit=50, header Authorization: Bearer <token System Admin>.
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish payload ở Data input.
2. Bấm mục sidebar "AI Events" (/events) và quan sát dòng event "TCUXUI giu status".
3. Bấm icon chuông.
4. Bấm vào dòng event "TCUXUI giu status" trong hộp.
5. Nhấn F5 ở AI Events và quan sát dòng event.
6. Trong Postman, gửi request GET /api/events ở Data input.
7. Trong Postman, gửi request GET /api/events/unread-count ở Data input.

**Expected result:**

1. MQTTX báo publish thành công.
2. Dòng event có Status "New".
3. Hộp danh sách mở, số chưa đọc về 0; dòng event "TCUXUI giu status" trong hộp ghi trạng thái "New" ở dòng phụ.
4. Web không chuyển trang, không mở hộp khác; trạng thái trên dòng vẫn là "New".
5. Dòng event vẫn có Status "New"; số ở box "New Events" không giảm vì thao tác bấm chuông.
6. API trả 200; event "TCUXUI giu status" trong items có status là "New".
7. API trả 200; body là {"count": 0}.

## TCUXUI_019 · Happy Case · Windows

**Test Scenario:** Xác minh bấm chuông mở hộp danh sách ngay dưới chuông, mới nhất ở trên, giữ cả event đã đọc và event Resolved, bấm 1 dòng không chuyển trang, và bấm lại chuông hoặc bấm ra ngoài hộp thì hộp đóng.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login. Tài khoản có quyền Xử lý sự kiện (mặc định System Admin).
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- 3 payload publish cách nhau 10 giây, ts là giờ lúc publish: severity "Warning" / detectedObject "TCUXUI ds 1"; "High" / "TCUXUI ds 2"; "Critical" / "TCUXUI ds 3"; các trường khác như {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI ds 1 <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}.
- Request GET <URL web>/api/events/recent, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish lần lượt 3 payload ở Data input, cách nhau 10 giây.
2. Bấm mục sidebar "AI Events" (/events).
3. Bấm icon tick (Resolved) ở dòng event "TCUXUI ds 1".
4. Bấm icon chuông.
5. Bấm vào dòng "TCUXUI ds 3".
6. Nhấn F5.
7. Bấm icon chuông.
8. Bấm lại icon chuông.
9. Bấm icon chuông.
10. Bấm vào tiêu đề trang AI Events (bên ngoài hộp).
11. Trong Postman, gửi request GET /api/events/recent ở Data input.

**Expected result:**

1. MQTTX báo publish thành công cả 3 lần.
2. AI Events mở tại <URL web>/events; có 3 dòng event vừa publish.
3. Status của dòng đổi sang "Resolved" tức thì.
4. Hộp danh sách mở ngay dưới chuông, nằm trong màn hình; 3 dòng trên cùng theo thứ tự "TCUXUI ds 3", "TCUXUI ds 2", "TCUXUI ds 1" (mới nhất ở trên); event "TCUXUI ds 1" đã Resolved vẫn có trong danh sách; số chưa đọc về 0.
5. Web không chuyển trang (thanh địa chỉ vẫn là /events), không mở hộp hay trang chi tiết nào; dòng vẫn ở trong danh sách.
6. Trang tải lại; chuông không có ô tròn đỏ.
7. Hộp danh sách mở lại; 3 event đã đọc vẫn còn trong danh sách, đúng thứ tự cũ; chuông không có ô tròn đỏ.
8. Hộp danh sách đóng; web không chuyển trang.
9. Hộp danh sách mở lại ngay dưới chuông.
10. Hộp danh sách đóng; thanh địa chỉ vẫn là /events.
11. API trả 200; danh sách xếp mới nhất trước, 3 event đầu khớp 3 dòng trên hộp; chỉ có mức Critical, High, Warning; không có event Status "False Positive".

## TCUXUI_020 · Happy Case · Windows

**Test Scenario:** Xác minh mỗi dòng trong hộp chuông hiện chấm màu theo mức, tiêu đề (dài thì cắt bằng "…"), dòng phụ "<loại event> · <khu vực> · <trạng thái>" và ngày, giờ ở bên phải.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Critical: {"eventType":"PPE","severity":"Critical","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI tieu de rat dai de kiem cat chu trong hop chuong 0123456789 0123456789 <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}; ghi lại ts đã dùng.
- Payload High và Warning: như trên, đổi severity và detectedObject thành "TCUXUI dong High", "TCUXUI dong Warning".
- Trường của event dùng làm tiêu đề trong hộp chuông: theo dev cung cấp (payload test đặt chuỗi dài ở detectedObject).
- Request GET <URL web>/api/events/recent, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish lần lượt 3 payload Warning, High, Critical ở Data input.
2. Bấm icon chuông.
3. Quan sát chấm màu ở đầu 3 dòng.
4. Quan sát tiêu đề của dòng Critical.
5. Quan sát dòng phụ của 3 dòng.
6. Quan sát phần bên phải của 3 dòng.
7. Trong Postman, gửi request GET /api/events/recent ở Data input.

**Expected result:**

1. MQTTX báo publish thành công cả 3 lần.
2. Hộp danh sách mở; 3 event vừa publish ở 3 dòng trên cùng.
3. Dòng Critical có chấm đỏ, dòng High có chấm cam, dòng Warning có chấm vàng.
4. Tiêu đề event (trường làm tiêu đề theo dev cung cấp) nằm trên 1 dòng, phần vượt bề rộng được cắt và kết thúc bằng "…"; chữ không tràn ra ngoài hộp, không đè lên cột ngày giờ.
5. Dòng phụ có dạng "<loại event> · <khu vực> · <trạng thái>", 3 phần ngăn bằng " · "; loại event, khu vực, trạng thái khớp cột "Event Type", cột khu vực và cột "Status" của cùng event ở AI Events.
6. Bên phải mỗi dòng có ngày dạng dd/mm/yyyy ở dòng trên và giờ dạng hh:mm:ss (24 giờ) ở dòng dưới, khớp ts đã publish theo giờ Việt Nam.
7. API trả 200; 3 event đầu danh sách có mức, loại event, khu vực, trạng thái và thời gian khớp nội dung 3 dòng trên hộp.

## TCUXUI_021 · Happy Case · Windows

**Test Scenario:** Xác minh hộp chuông ở chế độ EN có tiêu đề "Event Violations", số tổng ở góc phải bằng số event mức Critical, High, Warning trong 7 ngày gần nhất, danh sách cuộn trong hộp và nút "View All Events" mở AI Events không lọc sẵn.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- Trong 7 ngày gần nhất có ít nhất 10 event mức Critical, High, Warning (publish thêm bằng MQTTX nếu thiếu).
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Số event Critical, High, Warning trong 7 ngày không vượt số dòng tối đa của GET /api/events/recent (theo dev cung cấp).

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload bổ sung: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI hop chuong <số thứ tự> <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/recent, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Bấm icon chuông.
2. Trong Postman, gửi request GET /api/events/recent ở Data input và đếm số event mức Critical, High, Warning có thời gian trong 7 ngày gần nhất.
3. Lăn chuột trong danh sách của hộp.
4. Quan sát cuối hộp.
5. Bấm nút "View All Events".

**Expected result:**

1. Hộp danh sách mở; đầu hộp bên trái là tiêu đề "Event Violations", góc phải là số tổng.
2. API trả 200; số tổng ở đầu hộp bằng số event đã đếm (mức Critical, High, Warning trong 7 ngày gần nhất tính cả hôm nay theo giờ Việt Nam; không tính event mức Info).
3. Danh sách cuộn bên trong hộp; đầu hộp và nút cuối hộp đứng yên; trang phía sau không cuộn theo; hộp không dài quá màn hình.
4. Cuối hộp có nút chữ xanh "View All Events".
5. Web mở AI Events (/events); 2 dropdown lọc ở giá trị "All Severity" và "All Status", bảng không bị lọc sẵn theo mức hay trạng thái.

## TCUXUI_022 · Happy Case · Windows

**Test Scenario:** Xác minh hộp chuông ở chế độ VI hiện tiêu đề "Sự kiện vi phạm" và nút "Xem tất cả sự kiện".

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; đã chọn "VI" ở công tắc ngôn ngữ (khóa cpf_lang = "vi"); automation: context trình duyệt mới, đăng nhập rồi bấm nút "VI".
- Trong 7 ngày gần nhất có ít nhất 1 event mức Critical, High hoặc Warning; chưa có thì publish payload ở Data input bằng MQTTX (broker mqtt://192.168.88.234, port 1883; sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload dựng dữ liệu (khi cần): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI hop VI <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/recent, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Bấm icon chuông.
2. Quan sát cuối hộp.
3. Quan sát ngày giờ của các dòng.
4. Quan sát dòng phụ của các dòng.
5. Trong Postman, gửi request GET /api/events/recent ở Data input.
6. Bấm nút "Xem tất cả sự kiện".
7. Bấm nút "EN" để trả web về chế độ EN.

**Expected result:**

1. Hộp danh sách mở; tiêu đề đầu hộp là "Sự kiện vi phạm", góc phải vẫn có số tổng.
2. Nút cuối hộp ghi "Xem tất cả sự kiện", chữ xanh; không còn chữ "Event Violations", "View All Events".
3. Ngày vẫn dạng dd/mm/yyyy ở dòng trên, giờ hh:mm:ss ở dòng dưới.
4. Trạng thái và nhãn mức (nếu có trên dòng) hiện tiếng Việt, khớp cột trạng thái và cột mức độ của cùng event ở trang "Sự kiện AI" (mức: "Nghiêm trọng", "Cao", "Cảnh báo").
5. API trả 200; event đầu danh sách trùng dòng đầu trong hộp (cùng thời gian); mức trong API là giá trị EN (Critical, High hoặc Warning) trong khi hộp hiện nhãn VI tương ứng (tên trường theo dev cung cấp).
6. Web mở trang "Sự kiện AI" (/events) với 2 dropdown ở "Tất cả mức độ" và "Tất cả trạng thái".
7. Trang trở lại tiếng Anh; dropdown hiện "All Severity", "All Status".

## TCUXUI_023 · Performance Case · Windows

**Test Scenario:** Xác minh khi có event mới, số chuông và danh sách chuông tự cập nhật trong tối đa 5 giây mà không cần F5.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- Có đồng hồ bấm giây.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload 1: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI realtime 1 <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Payload 2: như payload 1, detectedObject "TCUXUI realtime 2".
- Request GET <URL web>/api/events/recent, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Nhấn F12 và chọn tab Network.
2. Nhấn F5.
3. Gõ stream vào ô lọc của tab Network.
4. Ghi lại số đang hiện trên chuông (N; không có ô đỏ thì N = 0).
5. Trong MQTTX, publish payload 1 và bấm đồng hồ.
6. Quan sát chuông, không nhấn F5, dừng đồng hồ khi số đổi.
7. Bấm icon chuông và giữ hộp danh sách mở.
8. Trong MQTTX, publish payload 2 và bấm đồng hồ.
9. Quan sát hộp danh sách đang mở, không nhấn F5.
10. Trong Postman, gửi request GET /api/events/recent ở Data input.

**Expected result:**

1. DevTools mở ở tab Network.
2. Trang tải lại; tab Network ghi lại request của trang.
3. Có kết nối SSE GET /api/stream/notifications (loại eventsource) đang mở, không bị lỗi.
4. Ghi được số N.
5. MQTTX báo publish thành công.
6. Số trên chuông thành N + 1 trong tối đa 5 giây kể từ lúc publish; trang không tải lại.
7. Hộp danh sách mở; dòng "TCUXUI realtime 1" ở trên cùng.
8. MQTTX báo publish thành công.
9. Dòng "TCUXUI realtime 2" tự hiện ở trên cùng danh sách trong tối đa 5 giây kể từ lúc publish; dòng "TCUXUI realtime 1" xuống vị trí thứ 2.
10. API trả 200; 2 event đầu danh sách là "TCUXUI realtime 2" rồi "TCUXUI realtime 1".

## TCUXUI_024 · Edge Case · Windows

**Test Scenario:** Xác minh khi số chưa đọc bằng 0, ô tròn đỏ trên chuông được ẩn và không hiện số 0.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI ve 0 <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish payload ở Data input.
2. Quan sát chuông trong 5 giây.
3. Bấm icon chuông.
4. Nhấn F5.
5. Bấm mục sidebar "Dashboard" (/).
6. Bấm mục sidebar "Camera Management" (/camera-management).
7. Trong Postman, gửi request GET /api/events/unread-count ở Data input.

**Expected result:**

1. MQTTX báo publish thành công.
2. Chuông có ô tròn đỏ với số từ 1 trở lên.
3. Hộp danh sách mở; ô tròn đỏ trên chuông biến mất hẳn (không có trong DOM hoặc display: none), không còn ô đỏ rỗng và không hiện số "0".
4. Trang tải lại; chuông chỉ có icon xám, không có ô tròn đỏ, không có số "0".
5. Chuông không có ô tròn đỏ.
6. Chuông không có ô tròn đỏ.
7. API trả 200; body là {"count": 0}.

## TCUXUI_025 · Security/Permission Case · Windows

**Test Scenario:** Xác minh mọi nhóm quyền (Farm Manager, Pigpro, Operator, cùng System Admin ở TCUXUI_001) đều thấy đủ 13 mục menu, chuông, thẻ tài khoản và mở được mọi trang.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Có 3 tài khoản ở Data input (Farm Manager, Pigpro, Operator), quyền các nhóm ở giá trị mặc định; chưa có thì System Admin tạo bằng nút "Add User" ở User Management.
- Trạng thái đầu: chưa đăng nhập; Local Storage của <URL web> không có khóa cpf_token, cpf_lang (cửa sổ ẩn danh mới; automation: context trình duyệt mới), nên web mở ở chế độ EN.
- <token Operator>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản Operator (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.

**Data input:**

- Username, Password: <Username Farm Manager>, <Password Farm Manager>; <Username Pigpro>, <Password Pigpro>; <Username Operator>, <Password Operator>.
- Request 1: GET <URL web>/api/events/unread-count, header Authorization: Bearer <token Operator>.

**Steps:**

1. Đăng nhập bằng <Username Farm Manager>, <Password Farm Manager>.
2. Bấm lần lượt cả 13 mục trên sidebar, chờ mỗi trang tối đa 10 giây.
3. Bấm icon đăng xuất ở thẻ tài khoản.
4. Đăng nhập bằng <Username Pigpro>, <Password Pigpro>.
5. Bấm lần lượt cả 13 mục trên sidebar, chờ mỗi trang tối đa 10 giây.
6. Bấm icon đăng xuất ở thẻ tài khoản.
7. Đăng nhập bằng <Username Operator>, <Password Operator>.
8. Bấm lần lượt cả 13 mục trên sidebar, chờ mỗi trang tối đa 10 giây.
9. Bấm mục sidebar "User Management" (/users) và quan sát nút "Add User" ở góc phải đầu trang.
10. Trong Postman, gửi Request 1 (GET /api/events/unread-count, token Operator) ở Data input.

**Expected result:**

1. Đăng nhập thành công: thanh địa chỉ là <URL web>/ trong tối đa 10 giây, header có chuông, không còn thẻ đăng nhập; thẻ tài khoản ghi nhóm quyền "Farm Manager"; sidebar có đủ 13 mục như Data input của TCUXUI_001, không mục nào bị ẩn hay mờ; header có chuông; đáy sidebar có thẻ tài khoản.
2. Cả 14 trang đều mở được với tài khoản Farm Manager; không trang nào báo không có quyền, không trang nào trắng hay 404.
3. Web về <URL web>/login.
4. Đăng nhập thành công: thanh địa chỉ là <URL web>/ trong tối đa 10 giây, header có chuông, không còn thẻ đăng nhập; thẻ tài khoản ghi nhóm quyền "Pigpro"; sidebar có đủ 13 mục như Data input của TCUXUI_001, không mục nào bị ẩn hay mờ; header có chuông; đáy sidebar có thẻ tài khoản.
5. Cả 14 trang đều mở được với tài khoản Pigpro; không trang nào báo không có quyền, không trang nào trắng hay 404.
6. Web về <URL web>/login.
7. Đăng nhập thành công: thanh địa chỉ là <URL web>/ trong tối đa 10 giây, header có chuông, không còn thẻ đăng nhập; thẻ tài khoản ghi nhóm quyền "Operator"; sidebar có đủ 13 mục như Data input của TCUXUI_001, không mục nào bị ẩn hay mờ; header có chuông; đáy sidebar có thẻ tài khoản.
8. Cả 14 trang đều mở được với tài khoản Operator; không trang nào báo không có quyền, không trang nào trắng hay 404.
9. Nút "Add User" vẫn hiện với tài khoản Operator nhưng ở trạng thái không bấm được; bấm thử không mở hộp thêm người dùng.
10. API trả 200 (nhóm Operator đọc được số chuông); body có dạng {"count": N}, N là số chưa đọc của tài khoản Operator.

## TCUXUI_026 · Happy Case · Windows

**Test Scenario:** Xác minh màu nền trang, thẻ, bảng, chữ chính, chữ phụ và chữ mục sidebar đúng mã hex của bảng màu chung.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- AI Events có ít nhất 1 event.
- DevTools (F12) mở sẵn, dùng công cụ Inspect và tab Computed.

**Data input:**

- Nền trang #F9FAFB; nền thẻ, bảng #FFFFFF, viền và kẻ dòng #E5E7EB; chữ chính #101828; chữ phụ #4A5565; tiêu đề cột #6A7282; sidebar #0F172B, chữ mục #CAD5E2.

**Steps:**

1. Bấm mục sidebar "AI Events" (/events).
2. Dùng Inspect chọn vùng nền trang.
3. Dùng Inspect chọn 1 box số liệu ở hàng box.
4. Dùng Inspect chọn tiêu đề trang.
5. Dùng Inspect chọn phụ đề trang.
6. Dùng Inspect chọn ô tiêu đề cột "Event ID".
7. Dùng Inspect chọn 1 dòng dữ liệu của bảng.
8. Dùng Inspect chọn khối sidebar.
9. Dùng Inspect chọn 1 mục menu không được chọn.
10. Bấm mục sidebar "Dashboard" (/).
11. Dùng Inspect chọn vùng nền trang.
12. Dùng Inspect chọn 1 box số liệu.

**Expected result:**

1. AI Events mở tại <URL web>/events.
2. Nền vùng nội dung có background-color #F9FAFB.
3. Box có nền #FFFFFF, viền #E5E7EB.
4. Tiêu đề trang chữ #101828.
5. Phụ đề chữ #4A5565.
6. Tiêu đề cột in hoa, chữ #6A7282 trên nền #F9FAFB.
7. Nền dòng #FFFFFF, đường kẻ giữa các dòng #E5E7EB.
8. Sidebar có background-color #0F172B.
9. Chữ mục menu không được chọn là #CAD5E2.
10. Dashboard mở tại <URL web>/.
11. Nền vùng nội dung #F9FAFB, cùng mã với AI Events.
12. Box nền #FFFFFF, viền #E5E7EB, cùng mã với AI Events.

## TCUXUI_027 · Happy Case · Windows

**Test Scenario:** Xác minh nút chính, nút phụ (viền), nút đỏ và thành phần không bấm được dùng đúng mã màu, độ mờ của bảng màu chung.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
- Camera Management có ít nhất 1 camera; AI Events có ít nhất 1 event và chưa chọn dòng nào.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- DevTools (F12) mở sẵn, dùng công cụ Inspect và tab Computed.

**Data input:**

- Nút chính: nền #155DFC, chữ #FFFFFF. Nút phụ: nền #FFFFFF, chữ #101828, viền #D1D5DC. Nút đỏ: nền #E7000B, chữ #FFFFFF. Thành phần không bấm được: độ mờ 0.4.
- Request GET <URL web>/api/cameras?limit=500, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Bấm mục sidebar "Camera Management" (/camera-management).
2. Dùng Inspect chọn nút "Refresh All".
3. Dùng Inspect chọn nút thêm camera (nút có icon +) ở góc phải đầu trang.
4. Bấm icon thùng rác ở 1 dòng camera.
5. Dùng Inspect chọn nút xóa (nút hành động) trong hộp.
6. Bấm nút hủy trong hộp.
7. Trong Postman, gửi request GET /api/cameras ở Data input.
8. Bấm mục sidebar "AI Events" (/events), không chọn dòng nào.
9. Dùng Inspect chọn nút "Resolve Selected".

**Expected result:**

1. Camera Management mở tại <URL web>/camera-management.
2. Nút "Refresh All" là nút viền: nền #FFFFFF, chữ #101828, viền #D1D5DC.
3. Nút thêm camera là nút chính: nền #155DFC, chữ và icon #FFFFFF.
4. Hộp xác nhận xóa mở giữa màn hình; camera chưa bị xóa.
5. Nút xóa có nền #E7000B, chữ #FFFFFF; nút hủy bên trái là nút viền nền #FFFFFF, viền #D1D5DC.
6. Hộp đóng; camera vẫn còn trong bảng, số ở box "Total Cameras" không đổi.
7. API trả 200; camera vừa mở hộp xóa vẫn có trong items; total (hoặc số phần tử items) bằng số ở box "Total Cameras".
8. AI Events mở tại <URL web>/events; không dòng nào được chọn.
9. Nút "Resolve Selected" và "Mark as False Positive" ở trạng thái không bấm được, opacity 0.4; rê chuột không đổi màu, bấm không có tác dụng.

## TCUXUI_028 · Happy Case · Windows

**Test Scenario:** Xác minh nhãn mức Critical, High, Warning và nhãn trạng thái New, Resolved, False Positive ở AI Events dùng đúng mã màu của bảng màu chung.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login. Tài khoản có quyền Xử lý sự kiện (mặc định System Admin).
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- 3 payload: severity "Critical" / detectedObject "TCUXUI mau C"; "High" / "TCUXUI mau H"; "Warning" / "TCUXUI mau W"; các trường khác như {"eventType":"PPE","severity":"Critical","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI mau C <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}.
- Mức: Critical nền #FFE2E2, chữ #9F0712; High nền #FFEDD4, chữ #9F2D00; Warning nền #FEF9C2, chữ #894B00.
- Trạng thái: New nền #FEF2F2, chữ #C10007; Resolved nền #F0FDF4, chữ #008236; False Positive nền #F9FAFB, chữ #364153.
- Request GET <URL web>/api/events?limit=50, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish lần lượt 3 payload ở Data input.
2. Bấm mục sidebar "AI Events" (/events).
3. Bấm icon tick ở dòng "TCUXUI mau H".
4. Bấm icon X tròn ở dòng "TCUXUI mau W".
5. Nhấn F12, dùng Inspect chọn lần lượt nhãn mức của 3 dòng và xem tab Computed.
6. Dùng Inspect chọn lần lượt nhãn trạng thái của 3 dòng.
7. Dùng Inspect chọn icon tick của dòng "TCUXUI mau H" (đã Resolved).
8. Trong Postman, gửi request GET /api/events ở Data input.

**Expected result:**

1. MQTTX báo publish thành công cả 3 lần.
2. AI Events mở tại <URL web>/events; có 3 dòng event vừa publish.
3. Status của dòng đổi sang "Resolved" tức thì.
4. Status của dòng đổi sang "False Positive" tức thì.
5. Nhãn "Critical": nền #FFE2E2, chữ #9F0712. Nhãn "High": nền #FFEDD4, chữ #9F2D00. Nhãn "Warning": nền #FEF9C2, chữ #894B00.
6. Nhãn "New" (dòng C): nền #FEF2F2, chữ #C10007. Nhãn "Resolved" (dòng H): nền #F0FDF4, chữ #008236. Nhãn "False Positive" (dòng W): nền #F9FAFB, chữ #364153.
7. Icon tick của dòng Resolved ở trạng thái mờ, opacity 0.4, không bấm được.
8. API trả 200; trong items, event "TCUXUI mau C" có status New, "TCUXUI mau H" có status Resolved, "TCUXUI mau W" có status False Positive, khớp nhãn trên bảng.

## TCUXUI_029 · Happy Case · Android

**Test Scenario:** Xác minh trên Android (Chrome) màn dọc, sidebar mặc định ẩn, nút ≡ ở header mở sidebar phủ lên trang, sidebar có đủ 13 mục và tự đóng sau khi chọn 1 mục.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Điện thoại Android thật, trình duyệt Chrome bản mới nhất, vào được URL web; tắt khóa xoay màn hình.
- Viewport tham chiếu cho automation: 390×844 (màn dọc), 844×390 (xoay ngang); test tay dùng điện thoại Android thật.
- Có tài khoản System Admin do dev cấp (Username là email).
- Trạng thái đầu: chưa đăng nhập; Local Storage không có khóa cpf_token, cpf_lang (tab ẩn danh hoặc context trình duyệt mới), web mở ở chế độ EN.

**Data input:**

- Username: <Username System Admin>; Password: <Password System Admin>.
- Kích thước tham chiếu màn dọc: 390 × 844.

**Steps:**

1. Cầm điện thoại dọc, mở Chrome và truy cập <URL web>.
2. Đăng nhập bằng <Username System Admin>, <Password System Admin>.
3. Vuốt trang sang trái, sang phải.
4. Bấm nút ≡ ở header.
5. Cuộn trong sidebar từ trên xuống.
6. Bấm mục "AI Events" trong sidebar.
7. Tải lại trang bằng nút tải lại của Chrome.

**Expected result:**

1. Trang đăng nhập hiện trong bề ngang màn hình, có ô "Username", ô "Password", nút "Sign In"; không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
2. Vào Dashboard; sidebar không hiện; header có nút ≡ và chuông; vùng nội dung rộng hết bề ngang màn hình.
3. Trang không cuộn ngang; không có phần nội dung nào bị cắt ở mép phải (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
4. Sidebar trượt ra và phủ lên trang; nội dung phía sau không bị đẩy lệch hay co hẹp lại.
5. Sidebar có logo, "CP Swine Farm System", công tắc "EN" / "VI", đủ 13 mục đúng thứ tự như Data input của TCUXUI_001, nhãn "APPLICATIONS" và thẻ tài khoản có icon đăng xuất.
6. AI Events mở trong bề ngang màn hình; sidebar tự đóng sau khi chọn mục, không còn phủ trang; trang không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
7. Trang tải lại ở AI Events; sidebar ở trạng thái ẩn mặc định; header vẫn có nút ≡ và chuông.

## TCUXUI_030 · Happy Case · iOS

**Test Scenario:** Xác minh trên iOS (Safari) màn dọc, sidebar mặc định ẩn, nút ≡ ở header mở sidebar phủ lên trang, sidebar có đủ 13 mục và tự đóng sau khi chọn 1 mục.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Điện thoại iOS thật, trình duyệt Safari bản mới nhất, vào được URL web; tắt khóa xoay màn hình.
- Viewport tham chiếu cho automation: 390×844 (màn dọc), 844×390 (xoay ngang); test tay dùng iPhone thật.
- Có tài khoản System Admin do dev cấp (Username là email).
- Trạng thái đầu: chưa đăng nhập; Local Storage không có khóa cpf_token, cpf_lang (tab ẩn danh hoặc context trình duyệt mới), web mở ở chế độ EN.

**Data input:**

- Username: <Username System Admin>; Password: <Password System Admin>.
- Kích thước tham chiếu màn dọc: 390 × 844.

**Steps:**

1. Cầm điện thoại dọc, mở Safari và truy cập <URL web>.
2. Đăng nhập bằng <Username System Admin>, <Password System Admin>.
3. Vuốt trang sang trái, sang phải.
4. Bấm nút ≡ ở header.
5. Cuộn trong sidebar từ trên xuống.
6. Bấm mục "AI Events" trong sidebar.
7. Tải lại trang bằng nút tải lại của Safari.

**Expected result:**

1. Trang đăng nhập hiện trong bề ngang màn hình, có ô "Username", ô "Password", nút "Sign In"; không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
2. Vào Dashboard; sidebar không hiện; header có nút ≡ và chuông; vùng nội dung rộng hết bề ngang màn hình.
3. Trang không cuộn ngang; không có phần nội dung nào bị cắt ở mép phải (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
4. Sidebar trượt ra và phủ lên trang; nội dung phía sau không bị đẩy lệch hay co hẹp lại.
5. Sidebar có logo, "CP Swine Farm System", công tắc "EN" / "VI", đủ 13 mục đúng thứ tự như Data input của TCUXUI_001, nhãn "APPLICATIONS" và thẻ tài khoản có icon đăng xuất.
6. AI Events mở trong bề ngang màn hình; sidebar tự đóng sau khi chọn mục, không còn phủ trang; trang không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
7. Trang tải lại ở AI Events; sidebar ở trạng thái ẩn mặc định; header vẫn có nút ≡ và chuông.

## TCUXUI_031 · Edge Case · Android

**Test Scenario:** Xác minh trên Android (Chrome) khi xoay ngang, sidebar vẫn mặc định ẩn, bố cục và hộp chuông không vỡ, trang không cuộn ngang.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Điện thoại Android thật, trình duyệt Chrome bản mới nhất, vào được URL web; tắt khóa xoay màn hình.
- Viewport tham chiếu cho automation: 390×844 (màn dọc), 844×390 (xoay ngang); test tay dùng điện thoại Android thật.
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin> trên Chrome, đang ở Dashboard (<URL web>/), điện thoại cầm dọc; web ở chế độ EN; automation: context trình duyệt mới, viewport 390×844, đăng nhập qua <URL web>/login.
- Trong 7 ngày gần nhất có ít nhất 1 event mức Critical, High hoặc Warning; chưa có thì publish payload ở Data input bằng MQTTX (broker mqtt://192.168.88.234, port 1883, <farmId> = farm-01; sau bàn giao: host do dev cung cấp; <mã camera> do dev cung cấp).
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.

**Data input:**

- Username: <Username System Admin>; Password: <Password System Admin>.
- Kích thước tham chiếu màn ngang: 844 × 390.
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload dựng dữ liệu (khi cần): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI xoay ngang <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}

**Steps:**

1. Xoay điện thoại sang ngang (automation: đổi viewport sang 844×390).
2. Vuốt trang sang trái, sang phải.
3. Tải lại trang khi đang ở màn ngang.
4. Bấm nút ≡.
5. Bấm mục "Dashboard" trong sidebar.
6. Bấm icon chuông.
7. Xoay điện thoại về dọc.

**Expected result:**

1. Dashboard xếp lại theo màn ngang; sidebar vẫn ẩn; header có nút ≡ và chuông; các khối không chồng lên nhau, chữ không bị cắt.
2. Trang không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
3. Trang tải lại với sidebar ở trạng thái ẩn (không tự hiện sẵn ở màn ngang).
4. Sidebar phủ lên trang; cuộn trong sidebar xem được tới thẻ tài khoản ở đáy.
5. Dashboard mở ở màn ngang, sidebar tự đóng sau khi chọn mục; trang không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
6. Hộp danh sách chuông mở nằm trọn trong màn hình, không tràn mép phải hay mép dưới; danh sách cuộn được trong hộp; thấy được nút "View All Events".
7. Trang trở lại bố cục dọc, sidebar ẩn, không vỡ layout, không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).

## TCUXUI_032 · Edge Case · iOS

**Test Scenario:** Xác minh trên iOS (Safari) khi xoay ngang, sidebar vẫn mặc định ẩn, bố cục và hộp chuông không vỡ, trang không cuộn ngang.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Điện thoại iOS thật, trình duyệt Safari bản mới nhất, vào được URL web; tắt khóa xoay màn hình.
- Viewport tham chiếu cho automation: 390×844 (màn dọc), 844×390 (xoay ngang); test tay dùng iPhone thật.
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin> trên Safari, đang ở Dashboard (<URL web>/), điện thoại cầm dọc; web ở chế độ EN; automation: context trình duyệt mới, viewport 390×844, đăng nhập qua <URL web>/login.
- Trong 7 ngày gần nhất có ít nhất 1 event mức Critical, High hoặc Warning; chưa có thì publish payload ở Data input bằng MQTTX (broker mqtt://192.168.88.234, port 1883, <farmId> = farm-01; sau bàn giao: host do dev cung cấp; <mã camera> do dev cung cấp).
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.

**Data input:**

- Username: <Username System Admin>; Password: <Password System Admin>.
- Kích thước tham chiếu màn ngang: 844 × 390.
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload dựng dữ liệu (khi cần): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI xoay ngang iOS <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}

**Steps:**

1. Xoay điện thoại sang ngang (automation: đổi viewport sang 844×390).
2. Vuốt trang sang trái, sang phải.
3. Tải lại trang khi đang ở màn ngang.
4. Bấm nút ≡.
5. Bấm mục "Dashboard" trong sidebar.
6. Bấm icon chuông.
7. Xoay điện thoại về dọc.

**Expected result:**

1. Dashboard xếp lại theo màn ngang; sidebar vẫn ẩn; header có nút ≡ và chuông; các khối không chồng lên nhau, chữ không bị cắt.
2. Trang không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
3. Trang tải lại với sidebar ở trạng thái ẩn (không tự hiện sẵn ở màn ngang).
4. Sidebar phủ lên trang; cuộn trong sidebar xem được tới thẻ tài khoản ở đáy.
5. Dashboard mở ở màn ngang, sidebar tự đóng sau khi chọn mục; trang không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
6. Hộp danh sách chuông mở nằm trọn trong màn hình, không tràn mép phải hay mép dưới; danh sách cuộn được trong hộp; thấy được nút "View All Events".
7. Trang trở lại bố cục dọc, sidebar ẩn, không vỡ layout, không cuộn ngang (automation: document.documentElement.scrollWidth không lớn hơn bề ngang viewport).
