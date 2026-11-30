# TCNAV (Navigation) — bản online sheet Swine Farm TestCases, 30/11/2026

Cột B–I của 19 TC TCNAV_001–019. Chưa TC nào có kết quả ROUND 1. Nguồn chính vẫn là sheet online; tải lại khi TC đổi.

## TCNAV_001 · Happy Case · Windows

**Test Scenario:** Xác minh khi đã đăng nhập, mở trực tiếp đường dẫn của từng trang ở tab mới thì vào đúng trang đó và giữ đúng đường dẫn.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; web ở chế độ EN (nút "EN" đang chọn; tự động: đặt Local Storage cpf_lang = "en").

**Data input:**

- Đường dẫn: <URL web>/events; /camera-wall; /camera-management; /users; /applications/faceid-access-control.

**Steps:**

1. Mở tab mới của Chrome.
2. Nhấn F12, chọn tab Network và lọc Fetch/XHR.
3. Ở tab đó, dán <URL web>/events vào thanh địa chỉ và nhấn Enter.
4. Ở cùng tab, dán <URL web>/camera-wall và nhấn Enter.
5. Dán <URL web>/camera-management và nhấn Enter.
6. Dán <URL web>/users và nhấn Enter.
7. Dán <URL web>/applications/faceid-access-control và nhấn Enter.
8. Chọn tab Console của DevTools.

**Expected result:**

1. Tab mới mở, trang trống.
2. DevTools mở ở tab Network, danh sách request trống.
3. AI Events mở trực tiếp trong tối đa 10 giây, không đi qua trang đăng nhập, không dừng ở Dashboard; thanh địa chỉ giữ /events; mục sidebar "AI Events" có nền xanh; tab Network có request GET /api/events trả 200 và không có request POST /api/auth/login (dùng lại phiên đang có).
4. Camera Wall mở trong tối đa 10 giây; thanh địa chỉ giữ /camera-wall; mục sidebar "Camera Wall" có nền xanh.
5. Camera Management mở trong tối đa 10 giây; thanh địa chỉ giữ /camera-management; mục sidebar "Camera Management" có nền xanh.
6. User Management mở trong tối đa 10 giây; thanh địa chỉ giữ /users; mục sidebar "User Management" có nền xanh.
7. Trang FaceID Access Control mở trong tối đa 10 giây; thanh địa chỉ giữ /applications/faceid-access-control; mục sidebar "FaceID Access Control" có nền xanh.
8. Console không có lỗi đỏ do mở trực tiếp các đường dẫn trên.

## TCNAV_002 · Happy Case · Windows

**Test Scenario:** Xác minh nhấn F5 ở bất kỳ trang nào thì web tải lại đúng trang đang mở, không về Dashboard hay trang đăng nhập.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; web ở chế độ EN (nút "EN" đang chọn; tự động: đặt Local Storage cpf_lang = "en").
- AI Events có ít nhất 1 event.
- Cách dựng dữ liệu: publish payload Seed ở Data input bằng MQTTX trước khi chạy (event "TCNAV F5 seed <mã chạy>").
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> (1 camera đang có trên web).
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Seed: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV F5 seed <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}

**Steps:**

1. Mở AI Events rồi nhấn F5.
2. Bấm icon mắt ở dòng "TCNAV F5 seed <mã chạy>" và ghi lại mã sự kiện.
3. Nhấn F12, chọn tab Network và lọc Fetch/XHR.
4. Nhấn F5 ở trang chi tiết.
5. Mở User Management rồi nhấn Ctrl + Shift + R.
6. Mở Camera Wall rồi nhấn F5.
7. Mở FaceID Access Control rồi nhấn F5.

**Expected result:**

1. Trang tải lại trong tối đa 10 giây và vẫn là AI Events (/events); mục "AI Events" có nền xanh; không về Dashboard hay trang đăng nhập.
2. Trang chi tiết mở tại /events/<id> trong tối đa 10 giây, tiêu đề có mã sự kiện đã ghi.
3. DevTools mở ở tab Network, đang ghi request.
4. Trang chi tiết tải lại trong tối đa 10 giây, đúng event (cùng mã sự kiện, cùng <id> trên thanh địa chỉ); không về danh sách; tab Network có request GET /api/events/<id> trả 200 và không có request POST /api/auth/login.
5. Trang tải lại trong tối đa 10 giây và vẫn là User Management (/users) ở trạng thái đã đăng nhập.
6. Trang tải lại trong tối đa 10 giây và vẫn là Camera Wall (/camera-wall); các ô camera tải lại, không báo lỗi.
7. Trang tải lại trong tối đa 10 giây và vẫn ở /applications/faceid-access-control; mục "FaceID Access Control" có nền xanh.

## TCNAV_003 · Edge Case · Windows

**Test Scenario:** Xác minh đường dẫn trang chi tiết sự kiện (/events/<id>) chép sang tab mới thì mở đúng event đó.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; web ở chế độ EN (nút "EN" đang chọn; tự động: đặt Local Storage cpf_lang = "en").
- Cách dựng dữ liệu: publish payload Link 1 rồi payload Link 2 ở Data input bằng MQTTX trước khi chạy (event "TCNAV link 1 <mã chạy>" là dòng thứ 2 của bảng).
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> (1 camera đang có trên web).
- Token <token System Admin>: chép giá trị khóa cpf_token ở DevTools > Application > Local Storage của <URL web> sau khi đăng nhập.
- Máy test đã cài Postman.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Link 1: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV link 1 <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Payload Link 2: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV link 2 <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events?limit=50, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Mở AI Events, bấm mã sự kiện ở dòng "TCNAV link 1 <mã chạy>" (dòng thứ 2 của bảng).
2. Chép toàn bộ đường dẫn trên thanh địa chỉ.
3. Mở tab mới, dán đường dẫn vừa chép và nhấn Enter.
4. Quan sát sidebar ở tab mới.
5. Bấm nút ← ở đầu trang chi tiết của tab mới.
6. Trong Postman, gửi request GET /api/events ở Data input.

**Expected result:**

1. Trang chi tiết mở tại /events/<id> trong tối đa 10 giây; tiêu đề có đúng mã sự kiện vừa bấm.
2. Đường dẫn chép được có dạng <URL web>/events/<id>.
3. Tab mới mở thẳng trang chi tiết của đúng event đó trong tối đa 10 giây: mã sự kiện, mức, trạng thái, camera, thời điểm phát hiện giống tab cũ; không mở danh sách hay event khác.
4. Mục "AI Events" có nền xanh.
5. Web về danh sách AI Events (/events) trong tối đa 10 giây.
6. API trả 200; items có phần tử có mã event (tên trường theo dev cung cấp) bằng <id> trên đường dẫn đã chép, với mô tả phát hiện (tên trường theo dev cung cấp) "TCNAV link 1 <mã chạy>", mức và trạng thái khớp trang chi tiết (tên trường mức, trạng thái theo dev cung cấp).

## TCNAV_004 · Happy Case · Windows

**Test Scenario:** Xác minh khi chưa đăng nhập mà mở 1 đường dẫn trong web thì web về trang đăng nhập, đăng nhập xong vào Dashboard (/), không quay lại đường dẫn đó.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Chưa đăng nhập; dùng cửa sổ ẩn danh mới để trình duyệt chưa chọn ngôn ngữ (web mở ở chế độ EN).
- Có tài khoản System Admin do dev cấp: <Username System Admin> (email), <Password System Admin>.
- Máy test đã cài Postman.

**Data input:**

- <Username System Admin>, <Password System Admin>.
- Đường dẫn: <URL web>/camera-management.
- Request POST <URL web>/api/auth/login, body raw JSON (Content-Type: application/json): {"username": "<Username System Admin>", "password": "<Password System Admin>"}.
- Request GET <URL web>/api/cameras?limit=500, không có header Authorization.

**Steps:**

1. Mở cửa sổ ẩn danh Chrome, truy cập <URL web>/camera-management.
2. Trong Postman, gửi request GET /api/cameras không có header Authorization ở Data input.
3. Nhập <Username System Admin> vào ô "Username" và <Password System Admin> vào ô "Password".
4. Bấm "Sign In".
5. Trong Postman, gửi request POST /api/auth/login ở Data input.

**Expected result:**

1. Web chuyển về trang đăng nhập trong tối đa 10 giây; không hiện danh sách camera.
2. API trả 401; body không có danh sách camera.
3. Ô "Username" hiện đúng email, ô "Password" có dữ liệu dạng che.
4. Đăng nhập thành công và web mở Dashboard: thanh địa chỉ là <URL web>/ trong tối đa 10 giây; mục "Dashboard" có nền xanh; không quay lại Camera Management (/camera-management).
5. API trả 200; body có token khác rỗng.

## TCNAV_005 · Edge Case · Windows

**Test Scenario:** Xác minh đường dẫn sâu (trang chi tiết sự kiện, trang AI service) mở lúc chưa đăng nhập hoặc sau khi đăng xuất thì web về trang đăng nhập, đăng nhập xong vào Dashboard (/), không quay lại đường dẫn đó.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Có tài khoản System Admin do dev cấp: <Username System Admin> (email), <Password System Admin>.
- Cách dựng dữ liệu: publish payload Seed ở Data input bằng MQTTX, rồi ở 1 phiên đăng nhập khác gửi GET /api/events?limit=50 với <token System Admin> để lấy id của event "TCNAV deep seed <mã chạy>", gọi là <id event seed>.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> (1 camera đang có trên web).
- Token <token System Admin>: chép cpf_token từ 1 cửa sổ Chrome thường đã đăng nhập System Admin (DevTools > Application > Local Storage).
- Máy test đã cài Postman.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- <Username System Admin>, <Password System Admin>.
- Đường dẫn 1: <URL web>/events/<id event seed>.
- Đường dẫn 2: <URL web>/applications/faceid-access-control.
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Seed: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV deep seed <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events?limit=50, không có header Authorization.
- Request lấy id event seed: GET <URL web>/api/events?limit=50, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Mở cửa sổ ẩn danh Chrome, truy cập đường dẫn 1.
2. Trong Postman, gửi request GET /api/events không có header Authorization ở Data input.
3. Đăng nhập tại /login bằng <Username System Admin> / <Password System Admin> (ô "Username", ô "Password", nút "Sign In").
4. Bấm icon đăng xuất ở thẻ tài khoản.
5. Truy cập đường dẫn 2 trên cùng cửa sổ.
6. Đăng nhập tại /login bằng <Username System Admin> / <Password System Admin> (ô "Username", ô "Password", nút "Sign In").

**Expected result:**

1. Web chuyển về trang đăng nhập trong tối đa 10 giây; không hiện thông tin event.
2. API trả 401; body không có danh sách event.
3. Đăng nhập thành công và web mở Dashboard (thanh địa chỉ <URL web>/) trong tối đa 10 giây; không quay lại trang chi tiết /events/<id event seed> hay danh sách AI Events.
4. Web về trang đăng nhập (/login) trong tối đa 10 giây.
5. Web hiện trang đăng nhập trong tối đa 10 giây; không hiện trang FaceID Access Control.
6. Đăng nhập thành công và web mở Dashboard (thanh địa chỉ <URL web>/) trong tối đa 10 giây; mục "Dashboard" có nền xanh; không quay lại /applications/faceid-access-control.

## TCNAV_006 · Recovery Case · Windows

**Test Scenario:** Xác minh khi phiên hết hạn lúc đang mở 1 trang, web về trang đăng nhập và đăng nhập lại xong vào Dashboard (/), không quay lại trang đang mở.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Có tài khoản System Admin do dev cấp: <Username System Admin> (email), <Password System Admin>.
- Máy test đã cài Postman.
- Dev đã cấu hình thời hạn phiên rút ngắn trên môi trường test (<thời hạn phiên test>, gọi là T, ví dụ 5 phút) và cho QA biết T; automation chờ T + 1 phút.

**Data input:**

- <Username System Admin>, <Password System Admin>.
- <thời hạn phiên test> (T) do dev cung cấp.
- Request GET <URL web>/api/events/unread-count, header Authorization: Bearer <token phiên cũ>.
- Request POST <URL web>/api/auth/login, body raw JSON (Content-Type: application/json): {"username": "<Username System Admin>", "password": "<Password System Admin>"}.

**Steps:**

1. Đăng nhập tại /login bằng <Username System Admin> / <Password System Admin>, ghi lại giờ đăng nhập và chép cpf_token ở DevTools > Application > Local Storage (gọi là <token phiên cũ>).
2. Mở User Management và chờ T + 1 phút kể từ giờ đăng nhập.
3. Nhấn F5.
4. Trong Postman, gửi request GET /api/events/unread-count ở Data input.
5. Trên trang đăng nhập, đăng nhập tại /login bằng <Username System Admin> / <Password System Admin> (ô "Username", ô "Password", nút "Sign In").
6. Trong Postman, gửi request POST /api/auth/login ở Data input.

**Expected result:**

1. Đăng nhập thành công; chép được token của phiên.
2. Trong lúc chờ, trang User Management vẫn hiển thị.
3. Web chuyển về trang đăng nhập vì phiên đã hết hạn; không hiện danh sách người dùng.
4. API trả 401 với <token phiên cũ>.
5. Đăng nhập thành công và web mở Dashboard (thanh địa chỉ <URL web>/) trong tối đa 10 giây; không quay lại User Management (/users).
6. API trả 200; body có token mới khác rỗng, khác <token phiên cũ>.

## TCNAV_007 · Negative Case · Windows

**Test Scenario:** Xác minh mở đường dẫn không có trong web khi đã đăng nhập thì hiện trang 404 báo không tìm thấy trang và có nút về Dashboard.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; web ở chế độ EN (nút "EN" đang chọn; tự động: đặt Local Storage cpf_lang = "en").

**Data input:**

- Đường dẫn không tồn tại: <URL web>/abc.

**Steps:**

1. Nhấn F12, chọn tab Network và lọc Fetch/XHR.
2. Dán <URL web>/abc vào thanh địa chỉ và nhấn Enter.
3. Quan sát trang 404.
4. Quan sát danh sách request ở tab Network.
5. Chọn tab Console và quan sát thanh địa chỉ.
6. Bấm nút (hoặc link) về Dashboard trên trang 404.

**Expected result:**

1. DevTools mở ở tab Network, danh sách request trống.
2. Web hiện trang 404 báo không tìm thấy trang (nội dung chữ theo dev cung cấp); không hiện trang trắng, không hiện lỗi kỹ thuật hay stack trace; không tự chuyển về Dashboard hay trang đăng nhập.
3. Trang có nút (hoặc link) về Dashboard nhìn thấy được mà không cần cuộn; chữ trên trang theo ngôn ngữ đang chọn (EN).
4. Không có request /api nào trả 404 hoặc 5xx do mở /abc: trang 404 do web tự hiện phía trình duyệt.
5. Thanh địa chỉ vẫn là <URL web>/abc; Console không có lỗi JavaScript chưa xử lý.
6. Web mở Dashboard (/), ở trạng thái đã đăng nhập; mục "Dashboard" có nền xanh.

## TCNAV_008 · Edge Case · Windows

**Test Scenario:** Xác minh trang 404 hiện đúng với đường dẫn sai nhiều cấp, giữ nguyên khi nhấn F5; đường dẫn sai mở lúc chưa đăng nhập thì về trang đăng nhập và đăng nhập xong vào Dashboard (/).

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Có tài khoản System Admin do dev cấp: <Username System Admin> (email), <Password System Admin>.
- Máy test đã cài Postman.

**Data input:**

- <Username System Admin>, <Password System Admin>.
- Đường dẫn không tồn tại: <URL web>/abc/def/123; <URL web>/events-old; <URL web>/khong-co-trang.
- Request GET <URL web>/api/events/unread-count, không có header Authorization.

**Steps:**

1. Đăng nhập tại /login bằng <Username System Admin> / <Password System Admin> (ô "Username", ô "Password", nút "Sign In").
2. Truy cập <URL web>/abc/def/123.
3. Nhấn F5.
4. Truy cập <URL web>/events-old.
5. Bấm nút về Dashboard.
6. Bấm icon đăng xuất ở thẻ tài khoản.
7. Nhấn F12, mở Application > Local Storage của <URL web> và xem khóa cpf_token.
8. Trong Postman, gửi request GET /api/events/unread-count không có header Authorization ở Data input.
9. Khi chưa đăng nhập, truy cập <URL web>/khong-co-trang.
10. Đăng nhập tại /login bằng <Username System Admin> / <Password System Admin> (ô "Username", ô "Password", nút "Sign In").
11. Truy cập <URL web>/khong-co-trang.
12. Bấm nút về Dashboard.

**Expected result:**

1. Đăng nhập thành công, vào Dashboard.
2. Web hiện trang 404 báo không tìm thấy trang, có nút về Dashboard; không hiện trang trắng.
3. Trang 404 tải lại và vẫn là trang 404 của đường dẫn đó; không về Dashboard.
4. Web hiện trang 404; không mở nhầm trang AI Events.
5. Web mở Dashboard (/).
6. Web về trang đăng nhập.
7. Không có khóa cpf_token hoặc giá trị rỗng: web ở trạng thái chưa đăng nhập.
8. API trả 401; body không có số chưa đọc.
9. Web hiện trang đăng nhập, không hiện dữ liệu nào.
10. Đăng nhập thành công và web mở Dashboard (thanh địa chỉ <URL web>/), không quay lại /khong-co-trang.
11. Web hiện trang 404 của đường dẫn /khong-co-trang, có nút về Dashboard.
12. Web mở Dashboard (/).

## TCNAV_009 · Happy Case · Windows

**Test Scenario:** Xác minh ô thời gian trên web hiện ngày dạng dd/mm/yyyy ở dòng trên và giờ hh:mm:ss (24 giờ) ở dòng dưới, theo giờ Việt Nam; riêng khối Live hiện giờ hh:mm, không giây.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; web ở chế độ EN (nút "EN" đang chọn; tự động: đặt Local Storage cpf_lang = "en").
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> (1 camera đang có trên web).
- Token <token System Admin>: chép giá trị khóa cpf_token ở DevTools > Application > Local Storage của <URL web> sau khi đăng nhập.
- Máy test đã cài Postman.
- Gọi ngày chạy test là ngày D.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload 24h: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV gio 24h <mã chạy>","ts":"<ngày D − 1>T15:07:09+07:00"} (giờ buổi chiều của ngày hôm trước).
- Payload Live: {"eventType":"PPE","severity":"High","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV gio live <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"} (ghi lại giá trị ts đã dùng).
- Request GET <URL web>/api/events?limit=50, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish payload 24h rồi payload Live ở Data input.
2. Mở Dashboard và quan sát dòng "TCNAV gio live <mã chạy>" trong khối "Critical Events — Live".
3. Mở AI Events và quan sát cột "Time" của dòng "TCNAV gio 24h <mã chạy>".
4. Bấm icon mắt ở dòng đó và quan sát mục "Detected At" cùng góc trên phải khung video.
5. Bấm icon chuông và tìm dòng "TCNAV gio 24h <mã chạy>".
6. Bấm nút "VI" ở công tắc ngôn ngữ và quan sát lại ô thời gian ở trang đang mở.
7. Bấm nút "EN".
8. Trong Postman, gửi request GET /api/events ở Data input.

**Expected result:**

1. MQTTX báo publish thành công cả 2 lần.
2. Dòng event hiện ngày dạng dd/mm/yyyy ở dòng trên và giờ dạng hh:mm (24 giờ, không có giây) ở dòng dưới, khớp giờ publish đã ghi theo giờ Việt Nam.
3. Ô thời gian có 2 dòng: dòng trên là ngày D trừ 1 dạng dd/mm/yyyy (2 chữ số ngày, 2 chữ số tháng, 4 chữ số năm, ngăn bằng "/"); dòng dưới là "15:07:09"; không có AM/PM, không hiện "3:07:09", không có chữ T hay múi giờ.
4. Ngày và giờ của event hiện cùng dạng dd/mm/yyyy và 15:07:09 (24 giờ), khớp cột "Time" ở danh sách.
5. Bên phải dòng: ngày dd/mm/yyyy ở dòng trên, "15:07:09" ở dòng dưới.
6. Hộp chuông đóng lại; ở chế độ VI, ngày giờ giữ nguyên dạng dd/mm/yyyy và hh:mm:ss, cùng giá trị.
7. Trang trở lại tiếng Anh; ngày giờ không đổi.
8. API trả 200; event "TCNAV gio 24h <mã chạy>" trong items có trường thời gian (tên theo dev cung cấp) ứng với 15:07:09 ngày D trừ 1 theo giờ Việt Nam (GMT+7), khớp giá trị trên web.

## TCNAV_010 · Edge Case · Windows

**Test Scenario:** Xác minh thời gian được đổi về giờ Việt Nam khi dữ liệu gốc ở UTC (kể cả khi sang ngày mới) và ngày, tháng, giờ 1 chữ số có số 0 đứng đầu, không đảo ngày với tháng.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; web ở chế độ EN (nút "EN" đang chọn; tự động: đặt Local Storage cpf_lang = "en").
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> (1 camera đang có trên web).
- Token <token System Admin>: chép giá trị khóa cpf_token ở DevTools > Application > Local Storage của <URL web> sau khi đăng nhập.
- Máy test đã cài Postman.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload A (UTC, sang ngày mới ở Việt Nam): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV gio UTC <mã chạy>","ts":"2026-03-04T18:30:15Z"}
- Payload B (số 0 đứng đầu): {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV gio so 0 <mã chạy>","ts":"2026-03-05T02:04:06+07:00"}
- Request GET <URL web>/api/events?limit=50, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish payload A rồi payload B.
2. Mở AI Events, để bộ lọc thời gian ở "All time" và tìm dòng "TCNAV gio UTC <mã chạy>".
3. Tìm dòng "TCNAV gio so 0 <mã chạy>".
4. Ở dropdown sắp xếp chọn "Most recent" và so vị trí 2 dòng.
5. Trong Postman, gửi request GET /api/events ở Data input.

**Expected result:**

1. MQTTX báo publish thành công cả 2 lần.
2. Ô thời gian của dòng hiện "05/03/2026" ở dòng trên và "01:30:15" ở dòng dưới (18:30:15 UTC ngày 04/03 đổi sang giờ Việt Nam).
3. Ô thời gian hiện "05/03/2026" và "02:04:06": ngày, tháng, giờ, phút, giây đều đủ 2 chữ số; không hiện "5/3/2026", "03/05/2026" hay "2:4:6".
4. Dòng "TCNAV gio so 0 <mã chạy>" (02:04:06) nằm trên dòng "TCNAV gio UTC <mã chạy>" (01:30:15), đúng thứ tự thời gian theo giờ Việt Nam.
5. API trả 200; 2 event có trường thời gian (tên theo dev cung cấp) ứng với 01:30:15 và 02:04:06 ngày 05/03/2026 theo giờ Việt Nam, khớp giá trị trên web.

## TCNAV_011 · Edge Case · Windows

**Test Scenario:** Xác minh thời gian trên web luôn theo giờ Việt Nam, không đổi theo múi giờ của máy đang xem.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; web ở chế độ EN (nút "EN" đang chọn; tự động: đặt Local Storage cpf_lang = "en").
- Bước thủ công khi test tay: QA đổi múi giờ Windows (cần quyền đổi múi giờ); automation thay bằng giả lập múi giờ của trình duyệt Asia/Tokyo (DevTools > More tools > Sensors > Location > Timezone ID).
- Cách dựng dữ liệu: publish payload Seed ở Data input bằng MQTTX trước khi chạy (event "TCNAV mui gio seed <mã chạy>").
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> (1 camera đang có trên web).
- Token <token System Admin>: chép giá trị khóa cpf_token ở DevTools > Application > Local Storage của <URL web> sau khi đăng nhập.
- Máy test đã cài Postman.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- Múi giờ thử: (UTC+09:00) Osaka, Sapporo, Tokyo.
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Seed: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV mui gio seed <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events?limit=50, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Với Windows ở múi giờ (UTC+07:00) Bangkok, Hanoi, Jakarta, mở AI Events và ghi lại ngày, giờ ở cột "Time" của dòng "TCNAV mui gio seed <mã chạy>" cùng mã sự kiện.
2. Đổi múi giờ của Windows sang (UTC+09:00) Osaka, Sapporo, Tokyo.
3. Nhấn F5 ở AI Events và tìm lại event đã ghi.
4. Bấm icon chuông và quan sát ngày giờ các dòng.
5. Trong Postman, gửi request GET /api/events ở Data input.
6. Đổi múi giờ của Windows về (UTC+07:00) Bangkok, Hanoi, Jakarta và nhấn F5.

**Expected result:**

1. Ghi được ngày dạng dd/mm/yyyy và giờ hh:mm:ss của 1 event.
2. Đồng hồ Windows (hoặc múi giờ giả lập của trình duyệt) là UTC+09:00, nhanh hơn giờ Việt Nam 2 giờ.
3. Ngày, giờ của event vẫn đúng giá trị đã ghi (giờ Việt Nam), không cộng thêm 2 giờ.
4. Ngày giờ trong hộp chuông vẫn theo giờ Việt Nam, khớp cột "Time" của cùng event.
5. API trả 200; trường thời gian (tên theo dev cung cấp) của event "TCNAV mui gio seed <mã chạy>" ứng với đúng ngày giờ đã ghi theo GMT+7: dữ liệu máy chủ không đổi theo múi giờ của máy xem.
6. Đồng hồ Windows về giờ Việt Nam; ngày giờ của event trên web không đổi so với giá trị đã ghi.

## TCNAV_012 · Happy Case · Windows

**Test Scenario:** Xác minh thao tác xóa mở hộp xác nhận dùng chung ở giữa màn hình, cả trang phủ tối, có tiêu đề dạng câu hỏi, câu hậu quả, nút "Hủy" bên trái nút "Xóa" đỏ, và bấm "Hủy" thì không đổi gì.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; đã chọn "VI" ở công tắc ngôn ngữ.
- Camera Management có camera test <tên camera test> (<mã camera test>) do dev thêm sẵn (API thêm camera: endpoint dev cung cấp).
- Token <token System Admin>: chép giá trị khóa cpf_token ở DevTools > Application > Local Storage của <URL web> sau khi đăng nhập.
- Máy test đã cài Postman.
- Cách dựng tự động chế độ VI: trước khi mở web, đặt Local Storage cpf_lang = "vi"; test tay: bấm nút "VI" ở sidebar.

**Data input:**

- <tên camera test>, <mã camera test> do dev cung cấp.
- Chữ trong hộp: "Xoá camera này?", "Camera <tên camera test> (<mã camera test>) sẽ bị xoá. Không thể hoàn tác.", "Hủy", "Xóa".
- Mã màu nút "Xóa": nền #E7000B, chữ #FFFFFF.
- Request GET <URL web>/api/cameras?limit=500, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Mở "Quản lý camera" và ghi lại số ở box "Tổng camera".
2. Bấm icon thùng rác ở dòng camera <mã camera test>.
3. Quan sát nội dung hộp.
4. Nhấn F12, dùng Inspect chọn nút "Xóa" và xem tab Computed.
5. Bấm vào vùng phủ tối bên ngoài hộp.
6. Bấm "Hủy".
7. Trong Postman, gửi request GET /api/cameras ở Data input.

**Expected result:**

1. Trang mở; ghi được số ở box "Tổng camera"; camera test có trong bảng.
2. Hộp xác nhận hiện ở giữa màn hình; cả trang phía sau, kể cả sidebar và header, bị phủ tối; camera chưa bị xóa.
3. Tiêu đề "Xoá camera này?"; câu "Camera <tên camera test> (<mã camera test>) sẽ bị xoá. Không thể hoàn tác."; nút viền "Hủy" nằm bên trái nút "Xóa".
4. Nút "Xóa" có nền #E7000B, chữ #FFFFFF.
5. Hộp vẫn mở, nội dung không đổi; camera test vẫn ở trong bảng.
6. Hộp đóng; camera test vẫn ở trong bảng; số ở box "Tổng camera" bằng số đã ghi.
7. API trả 200; danh sách vẫn có camera test (cameraId bằng <mã camera test>).

## TCNAV_013 · E2E Case · Windows

**Test Scenario:** Xác minh dữ liệu chỉ bị xóa sau khi bấm nút "Xóa" trong hộp xác nhận.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; đã chọn "VI" ở công tắc ngôn ngữ.
- Camera Management có camera test <tên camera test> (<mã camera test>) do dev thêm sẵn, được phép xóa (API thêm camera: endpoint dev cung cấp).
- Token <token System Admin>: chép giá trị khóa cpf_token ở DevTools > Application > Local Storage của <URL web> sau khi đăng nhập.
- Máy test đã cài Postman.
- Cách dựng tự động chế độ VI: trước khi mở web, đặt Local Storage cpf_lang = "vi"; test tay: bấm nút "VI" ở sidebar.

**Data input:**

- <tên camera test>, <mã camera test> do dev cung cấp.
- Request GET <URL web>/api/cameras?limit=500, header Authorization: Bearer <token System Admin>.
- Request tạo lại camera test: method POST, đường dẫn <URL web>/api/... và body JSON theo dev cung cấp, header Authorization: Bearer <token System Admin>; cameraId "<mã camera test>", tên "<tên camera test>".

**Steps:**

1. Mở "Quản lý camera", ghi lại số ở box "Tổng camera" và dòng đếm camera.
2. Bấm icon thùng rác ở dòng camera <mã camera test>.
3. Trong Postman, gửi request GET /api/cameras ở Data input khi hộp còn mở.
4. Bấm "Xóa" trong hộp.
5. Nhấn F5.
6. Trong Postman, gửi lại request GET /api/cameras.
7. Trong Postman, gửi request tạo lại camera test ở Data input.

**Expected result:**

1. Ghi được 2 con số; camera test có trong bảng.
2. Hộp xác nhận "Xoá camera này?" mở, ghi đúng tên và mã camera test; camera vẫn còn trong bảng phía sau.
3. API trả 200; danh sách vẫn có camera <mã camera test> (mở hộp chưa xóa dữ liệu).
4. Hộp đóng; dòng camera test biến mất khỏi bảng mà không cần F5; box "Tổng camera" và dòng đếm giảm 1.
5. Camera test không xuất hiện lại; số ở box "Tổng camera" giữ giá trị đã giảm.
6. API trả 200; danh sách không còn phần tử có cameraId <mã camera test>.
7. API trả mã thành công theo dev cung cấp; sau F5, Camera Management có lại dòng camera <mã camera test> và box "Tổng camera" bằng số đã ghi lúc đầu.

## TCNAV_014 · Happy Case · Windows

**Test Scenario:** Xác minh thao tác đổi trạng thái event (Resolved, False Positive) đổi tức thì và không mở hộp xác nhận.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; web ở chế độ EN (nút "EN" đang chọn; tự động: đặt Local Storage cpf_lang = "en"). Tài khoản có quyền xử lý sự kiện.
- Máy test đã cài MQTTX và kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp).
- <farmId> = farm-01; dev cung cấp <mã camera> (1 camera đang có trên web).
- Token <token System Admin>: chép giá trị khóa cpf_token ở DevTools > Application > Local Storage của <URL web> sau khi đăng nhập.
- Máy test đã cài Postman.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload 1: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV doi tt 1 <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Payload 2: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV doi tt 2 <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/events?limit=50, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Trong MQTTX, publish lần lượt 2 payload ở Data input.
2. Mở AI Events, bấm icon tick ở dòng "TCNAV doi tt 1 <mã chạy>".
3. Bấm icon X tròn ở dòng "TCNAV doi tt 2 <mã chạy>".
4. Bấm icon mắt ở dòng "TCNAV doi tt 1 <mã chạy>".
5. Trong Postman, gửi request GET /api/events ở Data input.

**Expected result:**

1. MQTTX báo publish thành công cả 2 lần.
2. Status của dòng đổi sang "Resolved" tức thì; không có hộp xác nhận, không có lớp phủ tối nào hiện ra.
3. Status của dòng đổi sang "False Positive" tức thì; không có hộp xác nhận.
4. Trang chi tiết của event mở; nhãn Status là "Resolved"; khối thao tác không có link "Reset to New" / "Đặt lại về Mới".
5. API trả 200; event "TCNAV doi tt 1 <mã chạy>" có status "Resolved", event "TCNAV doi tt 2 <mã chạy>" có status "False Positive".

## TCNAV_015 · Edge Case · Windows

**Test Scenario:** Xác minh hộp xác nhận của thao tác nặng chỉ bật nút hành động khi gõ khớp mã đối tượng, có phân biệt hoa thường, và bấm "Huỷ" thì không đổi gì.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Máy test dùng Chrome bản mới nhất, cửa sổ phóng to, zoom 100%.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin>; đã chọn "VI" ở công tắc ngôn ngữ.
- Dev đã làm xong trang Thiết bị Edge.
- Dev chỉ định 1 dịch vụ đang ở trạng thái "Đang chạy" để mở hộp khởi động lại và cho biết tên container của dịch vụ đó; TC không bấm nút "Khởi động lại".
- Token <token System Admin>: chép giá trị khóa cpf_token ở DevTools > Application > Local Storage của <URL web> sau khi đăng nhập.
- Máy test đã cài Postman.
- Trước khi chạy, gửi request lấy danh sách container ở Data input và ghi lại thời điểm bắt đầu, số lần khởi động lại của <tên container> (gọi là S0, R0).
- Cách dựng tự động chế độ VI: trước khi mở web, đặt Local Storage cpf_lang = "vi"; test tay: bấm nút "VI" ở sidebar.

**Data input:**

- <tên dịch vụ>, <tên container> do dev chỉ định (ví dụ ai_camera_postgres).
- Chữ trong hộp: "Khởi động lại <tên dịch vụ>?", "TÁC ĐỘNG", "Để xác nhận, gõ <tên container> vào ô bên dưới", "Chưa khớp — nút Khởi động lại chỉ bật khi gõ đúng tên container.", "Huỷ", "Khởi động lại".
- Chuỗi viết HOA: <tên container> đổi hết sang chữ hoa (ví dụ "AI_CAMERA_POSTGRES"); chuỗi thiếu: <tên container> bỏ ký tự cuối (ví dụ "ai_camera_postgre").
- Request lấy danh sách container: GET <URL web>/api/... (endpoint dev cung cấp), header Authorization: Bearer <token System Admin>.

**Steps:**

1. Mở "Thiết bị Edge" và chọn tab "Dịch vụ".
2. Bấm icon ↻ ở dòng dịch vụ <tên dịch vụ>.
3. Gõ chuỗi viết HOA ở Data input vào ô nhập.
4. Xóa ô, gõ chuỗi thiếu ở Data input.
5. Gõ thêm ký tự cuối để ô khớp đúng tên container.
6. Bấm "Huỷ".
7. Bấm lại icon ↻ ở dòng dịch vụ <tên dịch vụ>.
8. Gõ <tên container> vào ô nhập.
9. Bấm nút X ở góc hộp (hộp không có nút X thì ghi nhận ở Actual result và đóng bằng "Huỷ").
10. Trong Postman, gửi request lấy danh sách container ở Data input.

**Expected result:**

1. Tab "Dịch vụ" mở; dịch vụ đã chỉ định ở trạng thái "Đang chạy".
2. Hộp xác nhận mở ở giữa màn hình, trang phủ tối: tiêu đề "Khởi động lại <tên dịch vụ>?", khung cảnh báo mức ảnh hưởng, mục "TÁC ĐỘNG", dòng "Để xác nhận, gõ <tên container> vào ô bên dưới", ô nhập trống; nút "Khởi động lại" mờ, không bấm được; dịch vụ chưa khởi động lại.
3. Nút "Khởi động lại" vẫn mờ, không bấm được; dưới ô có dòng "Chưa khớp — nút Khởi động lại chỉ bật khi gõ đúng tên container."
4. Nút "Khởi động lại" vẫn mờ; dòng gợi ý chưa khớp vẫn hiện.
5. Nút "Khởi động lại" chuyển sang bấm được; dòng gợi ý chưa khớp không còn.
6. Hộp đóng; dịch vụ vẫn ở trạng thái "Đang chạy", không bị khởi động lại; web không báo lỗi.
7. Hộp xác nhận mở lại với ô nhập trống, nút "Khởi động lại" mờ.
8. Nút "Khởi động lại" chuyển sang bấm được.
9. Hộp đóng; dịch vụ vẫn ở trạng thái "Đang chạy", không bị khởi động lại.
10. API trả 200; <tên container> có trạng thái đang chạy, thời điểm bắt đầu bằng S0 và số lần khởi động lại bằng R0 (tên trường theo dev cung cấp): container không bị khởi động lại.

## TCNAV_016 · Happy Case · Android

**Test Scenario:** Xác minh trên Android (Chrome), mở trực tiếp đường dẫn và tải lại trang giữ đúng trang, đường dẫn không tồn tại hiện trang 404 vừa màn hình.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Điện thoại Android thật, trình duyệt Chrome bản mới nhất, vào được <URL web>; tắt khóa xoay màn hình.
- Automation giả lập Chrome Android viewport 390×844 (xoay ngang: 844×390); test tay dùng máy thật.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin> trên Chrome; web ở chế độ EN (tự động: đặt Local Storage cpf_lang = "en"); điện thoại cầm dọc.
- Máy tính cùng mạng đã cài Postman; <token System Admin> chép từ khóa cpf_token (DevTools > Application > Local Storage) sau khi đăng nhập System Admin trên Chrome máy tính.
- Cách dựng dữ liệu: publish payload Seed ở Data input bằng MQTTX trước khi chạy (event "TCNAV phone link seed <mã chạy>").
- Máy tính cài MQTTX, kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp); <farmId> = farm-01, dev cung cấp <mã camera>.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- Đường dẫn: <URL web>/events; <URL web>/abc.
- Request GET <URL web>/api/events?limit=1, header Authorization: Bearer <token System Admin>.
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Seed: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV phone link seed <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}

**Steps:**

1. Nhập <URL web>/events vào thanh địa chỉ của Chrome và mở.
2. Tải lại trang bằng nút tải lại của Chrome.
3. Trên máy tính, trong Postman gửi request GET /api/events ở Data input.
4. Nhập <URL web>/abc vào thanh địa chỉ và mở.
5. Xoay điện thoại sang ngang.
6. Xoay về dọc và bấm nút (hoặc link) về Dashboard.

**Expected result:**

1. AI Events mở trực tiếp trong tối đa 10 giây, ở trạng thái đã đăng nhập; sidebar ẩn; trang không cuộn ngang.
2. Trang tải lại trong tối đa 10 giây và vẫn là AI Events, không về Dashboard hay trang đăng nhập.
3. API trả 200; items[0] là event mới nhất (sort mặc định của GET /api/events là mới nhất trước) và trùng event ở dòng đầu bảng trên điện thoại (cùng mô tả phát hiện, cùng mức, cùng ngày giờ).
4. Trang 404 báo không tìm thấy trang hiện trong tối đa 10 giây, nằm trọn trong bề ngang màn dọc; nút về Dashboard nhìn thấy và bấm được; trang không cuộn ngang.
5. Trang 404 không vỡ layout (không phần tử nào chồng lên nhau hay tràn khỏi khung), nút về Dashboard vẫn thấy được (cuộn dọc nếu cần), không cuộn ngang.
6. Dashboard mở trong tối đa 10 giây, ở trạng thái đã đăng nhập, sidebar ẩn.

## TCNAV_017 · Happy Case · iOS

**Test Scenario:** Xác minh trên iOS (Safari), mở trực tiếp đường dẫn và tải lại trang giữ đúng trang, đường dẫn không tồn tại hiện trang 404 vừa màn hình.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Điện thoại iOS thật, trình duyệt Safari bản mới nhất, vào được <URL web>; tắt khóa xoay màn hình.
- Automation giả lập Safari iOS (WebKit) viewport 390×844 (xoay ngang: 844×390); test tay dùng máy thật.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin> trên Safari; web ở chế độ EN (tự động: đặt Local Storage cpf_lang = "en"); điện thoại cầm dọc.
- Máy tính cùng mạng đã cài Postman; <token System Admin> chép từ khóa cpf_token (DevTools > Application > Local Storage) sau khi đăng nhập System Admin trên Chrome máy tính.
- Cách dựng dữ liệu: publish payload Seed ở Data input bằng MQTTX trước khi chạy (event "TCNAV phone link seed iOS <mã chạy>").
- Máy tính cài MQTTX, kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp); <farmId> = farm-01, dev cung cấp <mã camera>.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- Đường dẫn: <URL web>/events; <URL web>/abc.
- Request GET <URL web>/api/events?limit=1, header Authorization: Bearer <token System Admin>.
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Seed: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV phone link seed iOS <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}

**Steps:**

1. Nhập <URL web>/events vào thanh địa chỉ của Safari và mở.
2. Tải lại trang bằng nút tải lại của Safari.
3. Trên máy tính, trong Postman gửi request GET /api/events ở Data input.
4. Nhập <URL web>/abc vào thanh địa chỉ và mở.
5. Xoay điện thoại sang ngang.
6. Xoay về dọc và bấm nút (hoặc link) về Dashboard.

**Expected result:**

1. AI Events mở trực tiếp trong tối đa 10 giây, ở trạng thái đã đăng nhập; sidebar ẩn; trang không cuộn ngang.
2. Trang tải lại trong tối đa 10 giây và vẫn là AI Events, không về Dashboard hay trang đăng nhập.
3. API trả 200; items[0] là event mới nhất (sort mặc định của GET /api/events là mới nhất trước) và trùng event ở dòng đầu bảng trên điện thoại (cùng mô tả phát hiện, cùng mức, cùng ngày giờ).
4. Trang 404 báo không tìm thấy trang hiện trong tối đa 10 giây, nằm trọn trong bề ngang màn dọc; nút về Dashboard nhìn thấy và bấm được; trang không cuộn ngang.
5. Trang 404 không vỡ layout (không phần tử nào chồng lên nhau hay tràn khỏi khung), nút về Dashboard vẫn thấy được (cuộn dọc nếu cần), không cuộn ngang.
6. Dashboard mở trong tối đa 10 giây, ở trạng thái đã đăng nhập, sidebar ẩn.

## TCNAV_018 · Happy Case · Android

**Test Scenario:** Xác minh trên Android (Chrome), hộp xác nhận xóa vừa màn hình dọc, xoay ngang không vỡ, bấm "Hủy" không đổi gì, và ô thời gian giữ dạng dd/mm/yyyy, hh:mm:ss.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Điện thoại Android thật, trình duyệt Chrome bản mới nhất, vào được <URL web>; tắt khóa xoay màn hình.
- Automation giả lập Chrome Android viewport 390×844 (xoay ngang: 844×390); test tay dùng máy thật.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin> trên Chrome; đã chọn "VI" ở công tắc ngôn ngữ; điện thoại cầm dọc.
- Quản lý camera có camera <mã camera> (dev cung cấp); Sự kiện AI có ít nhất 1 event.
- Cách dựng dữ liệu: publish payload Seed ở Data input bằng MQTTX trước khi chạy (event "TCNAV phone seed <mã chạy>").
- Máy tính cài MQTTX, kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp); <farmId> = farm-01, dev cung cấp <mã camera>.
- Máy tính cùng mạng đã cài Postman; <token System Admin> chép từ khóa cpf_token (DevTools > Application > Local Storage) sau khi đăng nhập System Admin trên Chrome máy tính.
- Cách dựng tự động chế độ VI: trước khi mở web, đặt Local Storage cpf_lang = "vi"; test tay: bấm nút "VI" ở sidebar.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- Chữ trong hộp: "Xoá camera này?", "Hủy", "Xóa".
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Seed: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV phone seed <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/cameras?limit=500, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Bấm nút ≡ ở header.
2. Chạm mục "Quản lý camera".
3. Cuộn bảng tới cột thao tác và bấm icon thùng rác ở dòng camera <mã camera>.
4. Xoay điện thoại sang ngang.
5. Xoay điện thoại về dọc.
6. Bấm "Hủy".
7. Trên máy tính, trong Postman gửi request GET /api/cameras ở Data input.
8. Bấm nút ≡ ở header.
9. Chạm mục "Sự kiện AI" và quan sát cột thời gian của bảng.

**Expected result:**

1. Sidebar trượt ra phủ lên trang.
2. Trang "Quản lý camera" mở, sidebar tự đóng; bảng cuộn ngang được bên trong khung bảng, cả trang không cuộn ngang.
3. Hộp xác nhận "Xoá camera này?" hiện giữa màn hình, nằm trọn trong bề ngang màn dọc; thấy đủ tiêu đề, câu hậu quả, nút "Hủy" và nút "Xóa" mà không cần cuộn ngang; trang phía sau phủ tối.
4. Hộp không vỡ layout (không phần tử nào chồng lên nhau hay tràn khỏi khung) khi xoay ngang; 2 nút "Hủy" và "Xóa" vẫn bấm được (cuộn dọc trong hộp nếu cần).
5. Hộp xác nhận vẫn mở, nằm trọn trong bề ngang màn dọc.
6. Hộp đóng; camera <mã camera> vẫn còn trong bảng.
7. API trả 200; danh sách vẫn có camera <mã camera>: bấm "Hủy" không xóa dữ liệu.
8. Sidebar trượt ra phủ lên trang.
9. Sidebar tự đóng; ô thời gian hiện ngày dd/mm/yyyy ở dòng trên, giờ hh:mm:ss (24 giờ) ở dòng dưới; chữ không bị cắt; trang không cuộn ngang.

## TCNAV_019 · Happy Case · iOS

**Test Scenario:** Xác minh trên iOS (Safari), hộp xác nhận xóa vừa màn hình dọc, xoay ngang không vỡ, bấm "Hủy" không đổi gì, và ô thời gian giữ dạng dd/mm/yyyy, hh:mm:ss.

**Pre-condition:**

- Chạy trên web test http://192.168.88.234:3000, sau bàn giao chạy lại trên web chính thức (HTTPS) trong mạng trại.
- Điện thoại iOS thật, trình duyệt Safari bản mới nhất, vào được <URL web>; tắt khóa xoay màn hình.
- Automation giả lập Safari iOS (WebKit) viewport 390×844 (xoay ngang: 844×390); test tay dùng máy thật.
- Đã đăng nhập qua trang /login bằng <Username System Admin> / <Password System Admin> trên Safari; đã chọn "VI" ở công tắc ngôn ngữ; điện thoại cầm dọc.
- Quản lý camera có camera <mã camera> (dev cung cấp); Sự kiện AI có ít nhất 1 event.
- Cách dựng dữ liệu: publish payload Seed ở Data input bằng MQTTX trước khi chạy (event "TCNAV phone seed iOS <mã chạy>").
- Máy tính cài MQTTX, kết nối được broker mqtt://192.168.88.234, port 1883 (sau bàn giao: host do dev cung cấp); <farmId> = farm-01, dev cung cấp <mã camera>.
- Máy tính cùng mạng đã cài Postman; <token System Admin> chép từ khóa cpf_token (DevTools > Application > Local Storage) sau khi đăng nhập System Admin trên Chrome máy tính.
- Cách dựng tự động chế độ VI: trước khi mở web, đặt Local Storage cpf_lang = "vi"; test tay: bấm nút "VI" ở sidebar.
- Gọi <mã chạy> là chuỗi thời điểm bắt đầu chạy TC, dạng yyyymmddhhmmss (ví dụ 20261116143000); mọi detectedObject của lần chạy kết thúc bằng <mã chạy> để dòng của lần chạy này là duy nhất.

**Data input:**

- Chữ trong hộp: "Xoá camera này?", "Hủy", "Xóa".
- MQTTX: topic sfcc/farm/<farmId>/ai/events, QoS 1, tắt Retain.
- Payload Seed: {"eventType":"PPE","severity":"Warning","cameraId":"<mã camera>","zone":"Văn phòng","detectedObject":"TCNAV phone seed iOS <mã chạy>","ts":"<thời điểm chạy, dạng 2026-10-21T09:00:00+07:00>"}
- Request GET <URL web>/api/cameras?limit=500, header Authorization: Bearer <token System Admin>.

**Steps:**

1. Bấm nút ≡ ở header.
2. Chạm mục "Quản lý camera".
3. Cuộn bảng tới cột thao tác và bấm icon thùng rác ở dòng camera <mã camera>.
4. Xoay điện thoại sang ngang.
5. Xoay điện thoại về dọc.
6. Bấm "Hủy".
7. Trên máy tính, trong Postman gửi request GET /api/cameras ở Data input.
8. Bấm nút ≡ ở header.
9. Chạm mục "Sự kiện AI" và quan sát cột thời gian của bảng.

**Expected result:**

1. Sidebar trượt ra phủ lên trang.
2. Trang "Quản lý camera" mở, sidebar tự đóng; bảng cuộn ngang được bên trong khung bảng, cả trang không cuộn ngang.
3. Hộp xác nhận "Xoá camera này?" hiện giữa màn hình, nằm trọn trong bề ngang màn dọc; thấy đủ tiêu đề, câu hậu quả, nút "Hủy" và nút "Xóa" mà không cần cuộn ngang; trang phía sau phủ tối.
4. Hộp không vỡ layout (không phần tử nào chồng lên nhau hay tràn khỏi khung) khi xoay ngang; 2 nút "Hủy" và "Xóa" vẫn bấm được (cuộn dọc trong hộp nếu cần).
5. Hộp xác nhận vẫn mở, nằm trọn trong bề ngang màn dọc.
6. Hộp đóng; camera <mã camera> vẫn còn trong bảng.
7. API trả 200; danh sách vẫn có camera <mã camera>: bấm "Hủy" không xóa dữ liệu.
8. Sidebar trượt ra phủ lên trang.
9. Sidebar tự đóng; ô thời gian hiện ngày dd/mm/yyyy ở dòng trên, giờ hh:mm:ss (24 giờ) ở dòng dưới; chữ không bị cắt; trang không cuộn ngang.
