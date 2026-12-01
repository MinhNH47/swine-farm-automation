# TCUXUI_N1 — Layout UX / UI, nhóm 1 (TCUXUI_001–012)

Ngày: 01/12/2026 · Đọc sheet lúc: 10:33 · Dòng sheet: 72–83 (tab Testcases)

Lượt review đầu tiên: code viết trước khi có quy trình bàn giao, nên **review toàn bộ source** (`core`, `pages`, `api`, `data`, `tests`), không chỉ diff.

## Testcase (chép nguyên cột B–I từ sheet)

Cột B–D giống nhau ở cả 12 TC: Feature Module = `Layout UX / UI`, OS = `Windows`. Scenario Type ghi ở từng TC.

Pre-condition chung (TC nào khác thì ghi riêng):

```
- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Chrome bản mới nhất, zoom 100%, cửa sổ phóng to (automation: viewport 1440×900).
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; web ở chế độ EN (nút "EN" đang chọn); automation: context trình duyệt mới, đăng nhập qua <URL web>/login.
```

### TCUXUI_001 · Happy Case
**Test Scenario:** Xác minh sidebar hiện đủ 13 mục đúng thứ tự: 8 mục menu chính và 5 mục của nhóm "APPLICATIONS", mỗi mục có icon.
**Pre-condition:** chung.
**Data input:**
```
- 8 mục menu chính theo thứ tự: "Dashboard", "AI Events", "Camera Wall", "Camera Playback", "Camera Management", "Edge Devices", "AI Model Library", "User Management".
- Nhãn nhóm: "APPLICATIONS".
- 5 mục của nhóm theo thứ tự: "FaceID Access Control", "Face Monitoring", "Vehicle Access Control", "Pig Counting", "PPE Compliance".
```
**Steps:**
```
1. Bấm mục sidebar "Dashboard" (/) và quan sát sidebar bên trái từ trên xuống.
2. Quan sát icon của 8 mục menu chính.
3. Quan sát phần dưới mục "User Management".
4. Quan sát các mục dưới nhãn "APPLICATIONS".
5. Đếm tổng số mục menu bấm được trên sidebar.
```
**Expected result:**
```
1. Sidebar hiện đủ 8 mục menu chính đúng thứ tự: "Dashboard", "AI Events", "Camera Wall", "Camera Playback", "Camera Management", "Edge Devices", "AI Model Library", "User Management"; không thừa, không thiếu mục.
2. Mỗi mục có 1 icon ở bên trái chữ; không mục nào thiếu icon hay hiện ô vuông thay icon.
3. Có nhãn nhóm "APPLICATIONS" chữ in hoa màu xám nằm dưới mục "User Management".
4. Có đủ 5 mục đúng thứ tự: "FaceID Access Control", "Face Monitoring", "Vehicle Access Control", "Pig Counting", "PPE Compliance"; "PPE Compliance" ở cuối nhóm; mỗi mục có icon bên trái.
5. Tổng cộng 13 mục (8 + 5); không có mục cũ nào khác; chữ các mục không bị cắt, không xuống dòng đè lên nhau.
```

### TCUXUI_002 · Happy Case
**Test Scenario:** Xác minh bố cục chung sau đăng nhập: sidebar cố định 256 px, header trắng 64 px chỉ có chuông, vùng nội dung nền xám nhạt chứa tiêu đề trang.
**Pre-condition:** chung, thêm:
```
- Cửa sổ Chrome rộng 1440 px (đặt bằng DevTools > Toggle device toolbar > Responsive 1440 × 900 nếu màn hình khác cỡ; automation: viewport 1440×900).
- DevTools (F12) mở sẵn, dùng công cụ Inspect và tab Computed.
```
**Data input:**
```
- Mã màu: sidebar #0F172B; header #FFFFFF, kẻ dưới #E5E7EB; nền vùng nội dung #F9FAFB.
```
**Steps:**
```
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
```
**Expected result:**
```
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
```

### TCUXUI_003 · Happy Case
**Test Scenario:** Xác minh đầu sidebar có logo, tên sản phẩm "CP Swine Farm System" 2 dòng chữ trắng đậm, nút thu gọn sát mép phải và tên sản phẩm giữ nguyên ở EN và VI.
**Pre-condition:** chung.
**Data input:**
```
- Tên sản phẩm: "CP Swine Farm System"; chữ trắng #FFFFFF, đậm hơn chữ mục menu.
```
**Steps:**
```
1. Bấm mục sidebar "Dashboard" (/) và quan sát đầu sidebar.
2. Nhấn F12, dùng Inspect chọn chữ tên sản phẩm ở đầu sidebar và xem tab Computed.
3. Dùng Inspect chọn chữ mục "Dashboard" trên sidebar.
4. Quan sát mép phải của đầu sidebar.
5. Chọn tab Network, gõ /api/ vào ô lọc.
6. Bấm nút "VI" ở công tắc ngôn ngữ dưới đầu sidebar.
7. Bấm nút "EN".
```
**Expected result:**
```
1. Logo nằm bên trái; bên phải logo là tên sản phẩm "CP Swine Farm System" xếp 2 dòng, chữ trắng, đậm; không còn chữ "SW Command Center".
2. color #FFFFFF; ghi lại giá trị font-weight.
3. font-weight của chữ mục "Dashboard" nhỏ hơn font-weight của tên sản phẩm (tên sản phẩm đậm hơn).
4. Có nút thu gọn sidebar (icon khung có mũi tên trái) sát mép phải, cùng hàng với logo và tên sản phẩm.
5. Tab Network chỉ hiện request có /api/ trong đường dẫn.
6. Các mục menu chuyển sang tiếng Việt; tên sản phẩm ở đầu sidebar vẫn là "CP Swine Farm System", không bị dịch. Tab Network không có request mới tới /api/ (chuyển ngôn ngữ không gọi API).
7. Các mục menu trở lại tiếng Anh; tên sản phẩm vẫn là "CP Swine Farm System"; bố cục đầu sidebar không đổi. Tab Network vẫn không có request mới tới /api/.
```

### TCUXUI_004 · Happy Case
**Test Scenario:** Xác minh công tắc "EN" / "VI" nằm ngay dưới đầu sidebar, phía trên đường kẻ ngăn menu, và nút đang chọn có nền xanh chữ trắng.
**Pre-condition:** chung.
**Data input:**
```
- Mã màu nút đang chọn: nền #155DFC, chữ #FFFFFF.
```
**Steps:**
```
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
```
**Expected result:**
```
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
```

### TCUXUI_005 · Happy Case
**Test Scenario:** Xác minh ở chế độ VI, sidebar hiện đủ 13 mục đúng tên tiếng Việt và đúng thứ tự.
**Pre-condition:** 2 dòng đầu như chung; dòng trạng thái đầu khác:
```
- Trạng thái đầu: đã đăng nhập bằng <Username System Admin>; đã chọn "VI" ở công tắc ngôn ngữ (khóa cpf_lang = "vi"); automation: context trình duyệt mới, đăng nhập rồi bấm nút "VI".
```
**Data input:**
```
- 8 mục menu chính: "Bảng điều khiển", "Sự kiện AI", "Màn hình camera", "Xem lại camera", "Quản lý camera", "Thiết bị Edge", "Thư viện mô hình AI", "Quản lý người dùng".
- Nhãn nhóm: "ỨNG DỤNG".
- 5 mục của nhóm: "Kiểm soát FaceID", "Giám sát khuôn mặt", "Kiểm soát xe", "Đếm heo", "Tuân thủ PPE".
```
**Steps:**
```
1. Bấm mục sidebar "Bảng điều khiển" (/) và quan sát 8 mục menu chính.
2. Quan sát nhãn nhóm dưới mục "Quản lý người dùng".
3. Quan sát 5 mục của nhóm.
4. Quan sát độ dài chữ của các mục.
5. Nhấn F12, chọn tab Network, gõ /api/ vào ô lọc.
6. Bấm nút "EN" để trả web về chế độ EN.
```
**Expected result:**
```
1. Đúng thứ tự và đúng chữ: "Bảng điều khiển", "Sự kiện AI", "Màn hình camera", "Xem lại camera", "Quản lý camera", "Thiết bị Edge", "Thư viện mô hình AI", "Quản lý người dùng"; mỗi mục có icon bên trái.
2. Nhãn nhóm là "ỨNG DỤNG", chữ in hoa màu xám.
3. Đúng thứ tự và đúng chữ: "Kiểm soát FaceID", "Giám sát khuôn mặt", "Kiểm soát xe", "Đếm heo", "Tuân thủ PPE"; "Tuân thủ PPE" ở cuối nhóm.
4. Không mục nào còn chữ tiếng Anh ngoài thuật ngữ (FaceID, PPE, AI, Edge, camera); chữ không bị cắt, không tràn khỏi sidebar 256 px.
5. Tab Network chỉ hiện request có /api/ trong đường dẫn.
6. Sidebar trở lại 13 mục tiếng Anh, "Dashboard" ở đầu. Tab Network không có request mới tới /api/ khi đổi ngôn ngữ.
```

### TCUXUI_006 · Happy Case
**Test Scenario:** Xác minh bấm 1 mục trên sidebar mở đúng trang và chỉ mục của trang đang mở được tô nền xanh, chữ và icon trắng, bo góc.
**Pre-condition:** chung.
**Data input:**
```
- Mã màu: mục đang mở nền #155DFC, chữ và icon #FFFFFF; mục khác chữ #CAD5E2.
- Đường dẫn: "Dashboard" → /; "AI Events" → /events; "User Management" → /users.
```
**Steps:**
```
1. Bấm mục sidebar "Dashboard".
2. Nhấn F12, dùng Inspect chọn mục "Dashboard" rồi chọn mục "AI Events".
3. Bấm mục sidebar "AI Events".
4. Bấm mục sidebar "User Management".
5. Đếm số mục có nền xanh trên sidebar.
```
**Expected result:**
```
1. Dashboard mở, thanh địa chỉ là <URL web>/; mục "Dashboard" có nền xanh, chữ và icon trắng, 4 góc bo tròn.
2. Mục "Dashboard": background-color #155DFC, chữ #FFFFFF, border-radius lớn hơn 0 px. Mục "AI Events": không có nền xanh, chữ #CAD5E2.
3. AI Events mở, thanh địa chỉ là <URL web>/events; nền xanh chuyển sang mục "AI Events"; mục "Dashboard" trở về chữ #CAD5E2, không còn nền xanh.
4. User Management mở, thanh địa chỉ là <URL web>/users; chỉ mục "User Management" có nền xanh.
5. Đúng 1 mục có nền xanh; 12 mục còn lại chữ xám nhạt, không mục nào giữ nền xanh của trang trước.
```

### TCUXUI_007 · Edge Case
**Test Scenario:** Xác minh khi mở trang chi tiết sự kiện (/events/<id>), mục cha "AI Events" trên sidebar vẫn được tô nền xanh.
**Pre-condition:** chung, thêm:
```
- AI Events có ít nhất 1 event; chưa có thì publish payload ở Data input bằng MQTTX (broker mqtt://192.168.88.234, port 1883; sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
```
**Data input:**
```
- 1 event bất kỳ trong bảng AI Events.
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload dựng dữ liệu (khi cần): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI chi tiet <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/<id>, header Authorization: Bearer <token System Admin> (<id> là mã trên thanh địa chỉ của trang chi tiết event).
```
**Steps:**
```
1. Bấm mục sidebar "AI Events".
2. Bấm icon mắt ở dòng event đầu bảng.
3. Quan sát sidebar ở trang chi tiết.
4. Trong Postman, gửi request GET /api/events/<id> ở Data input.
```
**Expected result:**
```
1. AI Events mở tại /events; mục "AI Events" có nền xanh.
2. Trang chi tiết mở trong tối đa 5 giây, thanh địa chỉ dạng <URL web>/events/<id>; nút ← ở đầu trang.
3. Mục "AI Events" vẫn có nền xanh, chữ và icon trắng; không mục nào khác có nền xanh; sidebar không rơi vào trạng thái không tô mục nào.
4. API trả 200; body là chi tiết của event có mã trùng <id> trên thanh địa chỉ (tên trường mã theo dev cung cấp).
```

### TCUXUI_008 · E2E Case
**Test Scenario:** Xác minh cả 13 mục trên sidebar đều mở được trang của mình và mục vừa bấm được tô nền xanh.
**Pre-condition:** chung, thêm:
```
- Mở "Edge Devices" từ sidebar và ghi đường dẫn vào Actual result, không kiểm URL.
```
**Data input:**
```
- Đường dẫn đã biết: "Dashboard" → /; "AI Events" → /events; "Camera Wall" → /camera-wall; "Camera Playback" → /playback; "Camera Management" → /camera-management; "User Management" → /users; "FaceID Access Control" → /applications/faceid-access-control.
```
**Steps:**
```
1. Nhấn F12, chọn tab Network, tích Preserve log, chọn bộ lọc Doc.
2. Bấm lần lượt 8 mục menu chính từ "Dashboard" tới "User Management", chờ mỗi trang tối đa 10 giây.
3. Bấm lần lượt 5 mục của nhóm "APPLICATIONS" từ "FaceID Access Control" tới "PPE Compliance".
4. Quan sát sidebar, header sau mỗi lần chuyển trang.
5. Xem bảng Network (bộ lọc Doc) sau khi đã mở đủ 13 mục.
6. Chọn tab Console.
```
**Expected result:**
```
1. DevTools mở ở tab Network, bảng đang lọc loại document.
2. Mỗi lần bấm, thanh địa chỉ đổi sang đường dẫn của mục (đường dẫn đã biết khớp Data input; đường dẫn của "Edge Devices" ghi vào Actual result) và trang hiện tiêu đề trong tối đa 10 giây; mục vừa bấm có nền xanh; không trang nào trắng, không trang nào hiện 404.
3. Mỗi lần bấm, thanh địa chỉ đổi sang đường dẫn của mục và trang AI service hiện tiêu đề trong tối đa 10 giây; "FaceID Access Control" mở /applications/faceid-access-control; mục vừa bấm có nền xanh.
4. Sidebar, công tắc "EN" / "VI", chuông và thẻ tài khoản hiện ở mọi trang, không nhấp nháy mất rồi hiện lại.
5. Không có request document mới phát sinh khi chuyển mục: web không tải lại toàn trang.
6. Console không có lỗi đỏ phát sinh do chuyển trang.
```

### TCUXUI_009 · Happy Case
**Test Scenario:** Xác minh mục "AI Events" trên sidebar không có ô số đỏ, kể cả khi chuông đang có số chưa đọc.
**Pre-condition:** chung, thêm:
```
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- Automation publish bằng client MQTT bất kỳ (ví dụ mosquitto_pub) với cùng host, topic, QoS, payload ở Data input.
- <farmId> = farm-01; dev cung cấp <mã camera> của 1 camera đang có trên web.
- <token System Admin>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản System Admin (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
- Máy test đã cài Postman.
- <mã chạy>: chuỗi duy nhất cho mỗi lần chạy, dạng yyyymmddhhmmss (ví dụ 20261116143005); mọi detectedObject ở Data input nối thêm 1 khoảng trắng và <mã chạy>; dòng "TCUXUI …" nêu ở Steps, Expected là dòng có cả chữ đó và <mã chạy>.
- Cô lập dữ liệu (bước thủ công): trong lúc chạy không có event nào ngoài event TC publish; dev tạm dừng pipeline AI của các camera thật trên web test và bật lại sau khi chạy.
```
**Data input:**
```
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCUXUI so do <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token System Admin>.
```
**Steps:**
```
1. Trong MQTTX, publish payload ở Data input.
2. Quan sát chuông ở header trong 5 giây.
3. Quan sát mục "AI Events" trên sidebar.
4. Bấm nút thu gọn sidebar và quan sát icon của mục AI Events.
5. Bấm nút mở rộng sidebar.
6. Bấm mục "AI Events".
7. Trong Postman, gửi request GET /api/events/unread-count ở Data input.
```
**Expected result:**
```
1. MQTTX báo publish thành công.
2. Chuông có ô tròn đỏ với số chưa đọc từ 1 trở lên.
3. Mục "AI Events" chỉ có icon và chữ; không có ô số đỏ, chấm đỏ hay nhãn số nào cạnh mục.
4. Sidebar thu thành thanh icon; icon AI Events không có số hay chấm đỏ.
5. Sidebar mở rộng lại; mục "AI Events" vẫn không có ô số đỏ.
6. AI Events mở; mục "AI Events" (đang tô nền xanh) vẫn không có ô số đỏ.
7. API trả 200; body {"count": N} với N bằng số trên chuông (từ 1 trở lên), trong khi sidebar không hiện số này.
```

### TCUXUI_010 · Happy Case
**Test Scenario:** Xác minh thẻ tài khoản ghim ở đáy sidebar hiện avatar, họ và tên, nhóm quyền của tài khoản đang đăng nhập và icon đăng xuất.
**Pre-condition:** 2 dòng đầu như chung; phần còn lại khác:
```
- Có tài khoản Farm Manager <Username Farm Manager>, họ và tên Hoàng Thu Hà; chưa có thì System Admin tạo bằng nút "Add User" ở User Management.
- Trạng thái đầu: chưa đăng nhập; Local Storage của <URL web> không có khóa cpf_token, cpf_lang (cửa sổ ẩn danh mới; automation: context trình duyệt mới), nên web mở ở chế độ EN.
- Máy test đã cài Postman.
- <token Farm Manager>: giá trị khóa cpf_token ở DevTools > Application > Local Storage sau khi đăng nhập bằng tài khoản Farm Manager (automation: lấy token trong phản hồi 200 của POST <URL web>/api/auth/login, tên trường theo dev cung cấp).
```
**Data input:**
```
- Username: <Username Farm Manager>; Password: <Password Farm Manager> (họ và tên: Hoàng Thu Hà).
- Request GET <URL web>/api/users, header Authorization: Bearer <token Farm Manager>.
```
**Steps:**
```
1. Đăng nhập bằng <Username Farm Manager>, <Password Farm Manager>.
2. Quan sát đáy sidebar.
3. Quan sát nội dung thẻ tài khoản.
4. Bấm mục sidebar "User Management" (/users).
5. Bấm mục sidebar "AI Events" (/events).
6. Nhấn F12, mở Application > Local Storage và chép giá trị cpf_token.
7. Trong Postman, gửi request GET /api/users ở Data input.
```
**Expected result:**
```
1. Đăng nhập thành công: thanh địa chỉ là <URL web>/ trong tối đa 10 giây, header có chuông, không còn thẻ đăng nhập.
2. Thẻ tài khoản nằm ở đáy sidebar, phía trên thẻ có 1 đường kẻ ngang ngăn với menu.
3. Bên trái là avatar tròn màu xanh có icon người; dòng 1 là "Hoàng Thu Hà" chữ trắng; dòng 2 là "Farm Manager" chữ xám; icon đăng xuất sát mép phải thẻ; không có chữ mẫu "Quản trị viên", "Cán bộ ATSH".
4. Thẻ tài khoản giữ nguyên vị trí và nội dung như ở Dashboard.
5. Thẻ tài khoản giữ nguyên vị trí và nội dung như ở Dashboard.
6. Khóa cpf_token có giá trị khác rỗng (là <token Farm Manager>).
7. API trả 200; bản ghi có email của tài khoản đang đăng nhập có họ tên "Hoàng Thu Hà" và nhóm Farm Manager, khớp 2 dòng trên thẻ (tên trường theo dev cung cấp); body không có mật khẩu.
```

### TCUXUI_011 · Happy Case
**Test Scenario:** Xác minh nút thu gọn đưa sidebar về thanh icon không có chữ, vùng nội dung và header giãn theo, và bấm lại thì sidebar mở rộng như cũ.
**Pre-condition:** chung.
**Data input:** `- N/A`
**Steps:**
```
1. Bấm mục sidebar "User Management" (/users) ngay sau khi đăng nhập và quan sát sidebar.
2. Nhấn F12, chọn tab Network, gõ /api/ vào ô lọc.
3. Bấm nút thu gọn ở đầu sidebar.
4. Quan sát thanh icon từ trên xuống.
5. Quan sát vùng nội dung và header.
6. Bấm icon "AI Events" trên thanh icon.
7. Bấm nút mở rộng.
```
**Expected result:**
```
1. Sidebar mặc định ở trạng thái mở rộng (Computed width 256 px, có chữ các mục).
2. Tab Network chỉ hiện request có /api/ trong đường dẫn.
3. Sidebar thu thành thanh hẹp chỉ có icon; không còn chữ tên sản phẩm, chữ mục menu, nhãn "APPLICATIONS", họ tên ở thẻ tài khoản. Tab Network không có request mới tới /api/ (thu gọn sidebar không gọi API).
4. Có logo CP, nút mở rộng, 2 nút "EN" / "VI" xếp dọc, icon của 13 mục menu theo đúng thứ tự, đường kẻ ngăn nhóm ứng dụng; icon của mục User Management (trang đang mở) có nền xanh.
5. Vùng nội dung và header giãn rộng ra, lấp phần sidebar vừa thu; chuông vẫn ở góc phải header; bảng người dùng không vỡ, không có thanh cuộn ngang.
6. AI Events mở; icon AI Events có nền xanh; sidebar vẫn ở trạng thái thu gọn.
7. Sidebar mở rộng lại, Computed width 256 px, hiện đủ chữ 13 mục, tên sản phẩm, thẻ tài khoản; vùng nội dung và header co lại tương ứng.
```

### TCUXUI_012 · Edge Case
**Test Scenario:** Xác minh trạng thái thu gọn của sidebar được giữ khi chuyển trang, còn nhấn F5 hoặc đăng nhập lại thì sidebar về mở rộng.
**Pre-condition:** chung.
**Data input:**
```
- Username: <Username System Admin>; Password: <Password System Admin>.
```
**Steps:**
```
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
```
**Expected result:**
```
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
```

## File đã thêm hoặc sửa

Lượt đầu nên phạm vi là toàn bộ source:

- `tests/uxui/LayoutUxUiTest.kt`: 12 hàm test TCUXUI_001–012 (TCUXUI_009 gắn `manual`).
- `tests/uxui/SurveyTest.kt`: khảo sát cấu trúc trang (gắn `manual`, không phải TC).
- `tests/support/AppTest.kt`, `RunReport.kt`: lớp cha của test (đăng nhập, token, MQTT), ghi kết quả chạy.
- `pages/common/`: `LoginPage`, `NavBarPage`, `LayoutPage`, `SurveyPage`, `DomProbe`; `pages/events/`: `EventsPage`, `EventDetailPage`.
- `core/`: `BaseTest`, `BasePage`, `DriverManager`, `BrowserConfig`, `EnvConfig`, `CssColor`, `NetworkRecorder`, `TextMatch`, **`TraceRedactor` (mới, che mật khẩu trong trace)**…
- `api/`: `AuthApiClient`, `EventApiClient`, `UserApiClient`, `MqttEventPublisher`, `ResponseSpec`; `data/`: `EventPayload`, `TestDataFactory`.

## Lệnh chạy

```
gradlew.bat :tests:test --tests "*LayoutUxUiTest*" -PincludeTags=TCUXUI
gradlew.bat :tests:allureReport
```

Thêm `-PSF_HEADLESS=false` để xem trình duyệt. TCUXUI_009 gắn `manual` nên bị loại mặc định.

## Kết quả Claude chạy

Chi tiết: `docs/automation/runs/20261201-1035/results.md`. Sau khi sửa TCUXUI_004: **8 Pass · 3 Fail · 1 Skip**.

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| TCUXUI_001, 003, 005, 006, 007, 008, 011 | Pass | |
| TCUXUI_004 | Pass | Lần đầu lỗi bước 5 (đọc màu nút VI khi đang chuyển màu, a=45); đã sửa `NavBarPage.switchLanguage`, pass 2/2 |
| TCUXUI_002 | Fail | Bước 4: header cao 61 px, Expected 64 px |
| TCUXUI_010 | Fail | Bước 3: thẻ tài khoản "Admin User" / "Biosecurity Officer", Expected "Hoàng Thu Hà" / "Farm Manager" |
| TCUXUI_012 | Fail | Bước 5: sau F5 sidebar vẫn thu gọn (64 px), Expected 256 px |
| TCUXUI_009 | Skip | Tag `manual` |

3 TC lỗi giống lần chạy 30/11; Claude phân loại là lỗi sản phẩm / dữ liệu, không sửa test.

## Muốn Codex soi kỹ

- **`core/utils/TraceRedactor.kt` + `BrowserConfig.stopTracing`** (bảo mật): che mật khẩu dạng gốc, escape JSON, mã hóa URL; entry nhị phân bỏ qua khi che nhưng vẫn kiểm; che không hết thì xóa file. Tìm đường mật khẩu còn lọt (dạng mã hóa khác, entry nén, trace ghi ở chỗ khác ngoài `stopTracing`), và rủi ro hỏng trace khi mật khẩu ngắn.
- **Assertion có thể pass sai:** kiểm màu "xám" bằng độ bão hòa HSL ≤ 25% (PB-010), đọc màu qua canvas sai số ±2 (PB-001), kiểm "có icon" của mục menu, đếm "đúng 1 mục nền xanh".
- **Locator theo bố cục** khi web không có thẻ `header`/`main`/`aside` (PB-007): `LayoutPage`, `NavBarPage` tìm header/vùng nội dung bằng hình học; xem có bắt nhầm khối không.
- **Đăng nhập lại và nhiều tab** ở TCUXUI_012 (bước 7–10) và đăng nhập Farm Manager ở TCUXUI_010.
- **Phân loại 3 TC lỗi** ở phần kết quả: Claude cho là lỗi sản phẩm / dữ liệu, không phải lỗi test; kiểm lại assertion có đúng Expected không.

## Đã xử lý review (điền ở các vòng sau)

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
