# EVT_ASSERTIONS22 — Rà Expected của AI Events

23/12/2026 · Nhánh `fix/tcevt-assertions22` từ `456a521b3635c9f4a87b7c474e93b48a16179698`.

## Testcase và căn cứ

Cột A của Testcases live có header ở dòng 28. Đọc A193:I226 cho TCEVT_001–034 và A234:I236 cho bàn giao TCWALL. Đối chiếu với EVT22, REVIEW_EVT22, REVIEW_INTEGRATION22, Review UI v2 mục 06 dòng 188 và EVT-DETAIL-04/05/06 tại mục 03 dòng 102–104.

| TC_ID | Dòng | Assertion có trong code hoặc điểm còn chờ |
|---|---:|---|
| 001 | 193 | Điều hướng 10 giây, nền/chữ/icon sidebar, 4 box, cả 11 cột và màu, dòng đếm có đơn vị EN, bulk và phân trang mờ, đối chiếu API. Cần fixture mới nhất đúng lượt. |
| 002 | 194 | Đối chiếu chữ, cột, dropdown, tùy chọn ngày/sort, không tạo document mới hay tăng request vì chuyển EN/VI. |
| 003 | 195 | Critical + High, Medium riêng, Low không hiện, 5 giây từ lượt gửi Low. Đếm toàn bộ kết quả theo camera và một giờ, đối chiếu tỷ lệ và response summary của UI với GET riêng. Cần nguồn cô lập. |
| 004 | 196 | Xác nhận All time trước khi đối chiếu Resolved/False Positive. Kiểm phần trăm sau hai nút X và GET summary. Cần bộ dữ liệu cho thấy thay đổi sau làm tròn. |
| 005 | 197 | Kiểm đủ 4 severity, 3 status, GET lọc và tổng. Low có ACK MQTT và vắng trên bảng New. Xác nhận ingest Low riêng cần nhật ký pipeline hoặc nguồn dev được cấp. |
| 006 | 198 | 4 dropdown, 6 loại, thuộc tính màu bật/tắt và danh sách camera/khu vực theo API. |
| 007 | 199 | Xác nhận cả bốn fixture hiện trước khi lọc để phép loại E2 có ý nghĩa. Kiểm miễn lọt theo loại, zone, camera và API. |
| 008 | 200 | Kiểm đủ bảy mốc nằm hai phía biên Time Range theo giờ VN. Cần giữ được event lịch sử của lượt để kiểm và dọn. |
| 009 | 201 | Kiểm đặt lại bộ lọc, offset 0, sort mặc định, thứ tự và tổng theo API. |
| 010 | 202 | Kiểm phân trang độc lập với 120 event, không trùng ID, reset offset khi lọc và sort. |
| 011 | 203 | Xác minh Most recent theo toàn bộ thời điểm từ API, Critical → High → Medium, sort A–Z ba cột, đếm Critical trên toàn kết quả. Cần hai camera và ba fixture mới nhất. |
| 012 | 204 | Đối chiếu mã, nhãn, icon camera, mô tả, thời gian, chữ phụ ở dòng giờ, ghi chú 2 dòng và API. |
| 013 | 205 | Kiểm tên và SVG của ba icon, tooltip, đổi trạng thái, box và tỷ lệ. Cần xác nhận lớp SVG trên fixture QA. |
| 014 | 206 | Kiểm nút vô hiệu, opacity, không PATCH, luân phiên hai trạng thái và GET cuối. |
| 015 | 207 | Chỉ chọn toàn trang khi 50 dòng đúng marker lượt chạy. Kiểm checkbox, màu, đếm, trang 2, back. |
| 016 | 208 | Hai lượt bulk chỉ trên ID fixture đã chọn, kiểm trạng thái, bỏ chọn, cập nhật box trong 5 giây, GET. |
| 017 | 209 | Bắt offset trang trước/trang cuối, biên ít nhất 301 event và số dòng/trang. |
| 018 | 210 | Kiểm tham số sai, ngưỡng 500, Extreme 422, POST Medium 405 và tổng không đổi. |
| 019 | 211 | Hai cách mở chi tiết và hai lối quay về giữ điều kiện. Cần đủ 52 Medium để thao tác dòng thứ hai trang 2. |
| 020 | 212 | Đo từ publish tới đầu bảng, box và tổng trong 5 giây. Cần nguồn cô lập để đếm delta. |
| 021 | 213 | Operator chỉ thấy mắt, ẩn đổi trạng thái ở row/bulk/detail, không có thao tác Note khả dụng. Operator PATCH 403, Farm Manager PATCH 200, kiểm trạng thái sau tải lại. |
| 022 | 214 | Cần môi trường riêng rỗng. Kiểm ba box 0, tỷ lệ —, tổng/rows/bulk và literal summary theo sheet. |
| 023 | 215 | Cột trái/phải, REC, thời lượng, bốn mục và các cặp nhãn/giá trị trong khối phân tích AI, so độ tin cậy với giá trị API và đơn vị dev xác nhận. Xem kết quả khảo sát phía dưới. |
| 024 | 216 | Đổi VI trên chi tiết, từ ngữ, timeline, trạng thái và mở editor. |
| 025 | 217 | Đối chiếu dòng, API, giá trị dấu — và hai đại lượng thời gian. Cần fixture thiếu trường và hợp đồng nhãn/JSON. |
| 026 | 218 | Tính P95 trên 100 ID thật trong cửa sổ Last hour. Cần CSV từ AI pipeline. |
| 027 | 219 | Clip ≤15 giây, phát thực trong khung, không popup/download, phát đến hết, giờ OCR từ pixel thật so với thời điểm GET chi tiết ±2 giây. |
| 028 | 220 | Ba mốc và giờ phát hiện, màu nối/chấm, trạng thái sau Resolve và False Positive. |
| 029 | 221 | Đổi trạng thái, màu, đồng bộ hai tab và đối chiếu GET. Cần nguồn cô lập. |
| 030 | 222 | Ghi chú nhiều dòng, hai nút bên dưới và Save là nút chính. Kiểm Cancel, lưu/sửa qua trạng thái, danh sách và API. |
| 031 | 223 | GET 404, nội dung UI không lỗi kỹ thuật, điều hướng về danh sách. |
| 032 | 224 | Android Chromium, đo hạn mở danh sách và header mobile 10 giây, cuộn thật vùng overflow qua DOM, thao tác trạng thái và chi tiết sau xoay. Gesture tay trên thiết bị thật chưa đo. |
| 033 | 225 | iOS WebKit, cùng phép kiểm 032 trên profile iOS. Gesture tay trên thiết bị thật chưa đo. |
| 034 | 226 | E179 còn xem/phát/tải. Xác minh E181 Resolved theo bản chụp trước dọn, GET ảnh/video và detail đều 404 sau dọn. Đối chứng New cùng tuổi vẫn có đúng ảnh/clip theo EVT-DETAIL-05. |

Toàn bộ tên hàm, tag mã, Scenario Type và DisplayName lấy theo phạm vi live. Ghi nhận tên khóa API literal của sheet riêng với dữ liệu QA.

## File đã thêm hoặc sửa

- `EventsPage.kt`, `EventDetailPage.kt` đọc DOM, SVG, kiểu chữ, trạng thái thao tác, filter của summary và pixel đã giải mã.
- `EventsTestSupport.kt` và bốn class `Events*Test`/`EventDetailTest` dùng fixture theo lượt. `BurnedVideoClock.kt` đọc giờ bằng OCR local.
- `EventFixtures.kt` đặt ở `tests/support`; `MqttEventPublisher.kt` kiểm PUBACK QoS 1; `EventEvidenceClient.kt` dùng HTTP/1.1 ở QA HTTP, tải cùng origin và không theo redirect.
- `.env.example`, `PLAYBOOK.md`, `TRANG_THAI.md`, `TONG_HOP_AUTOMATION.md` ghi cấu hình và trạng thái. Phạm vi thay đổi Page Object chỉ ở Events.

## Fixture và điều kiện chạy lại

- **006** · G198 và G140 của TCLANG_014 cùng chốt sáu loại EN theo thứ tự Face Recognition, PPE, LPR, Disinfection, Pig Counting, Camera Offline. Cả hai cùng phạm vi. Lượt QA dừng tại bước 2 nên chưa xác minh dropdown thực tế ở bước 4.
- **023** · Hai probe chỉ đọc qua tài khoản System Admin lúc 22:05:41–22:05:55 và 22:06:42–22:06:57 GMT+7. QA trả một PPE Critical trong cửa sổ 20 item truy vấn; mẫu này có khóa `aiConfidence` nhưng không có điểm dạng số. DOM chỉ xác nhận được H3 Event information, chưa xác nhận được nhãn và các cặp giá trị của Phân tích AI. Cần broker hoạt động và QA ingest lưu điểm thực cho đúng event PPE Critical vừa publish theo payload G215. Cần dev xác nhận selector của riêng khối phân tích AI (`SF_TCEVT_AI_SECTION_SELECTOR`), nhãn khối, ba nhãn trường, tên trường API và đơn vị. Bước 5 kiểm ba cặp DOM trong khối này, sau khi đã kiểm Timeline, thao tác và API. Khi DOM lệch cấu hình đã xác nhận, assertion bước 5 Fail. Summary thực tế trả `critical` và `medium`, I195/I214 vẫn nêu `criticalEvents` và `warningEvents`.
- **027** · Cần event PPE hoặc Disinfection do AI thật sinh, clip cùng origin hoặc có CORS cho phép canvas, và giờ ghi HH:mm:ss trong pixel. Đặt `SF_TCEVT_FRAME_CLOCK_CROP` theo tỷ lệ `x,y,w,h`, `SF_TCEVT_FRAME_DETECTION_SECONDS` theo vị trí frame do dev xác nhận độc lập, và `SF_TCEVT_TESSERACT` trỏ tới trình OCR local. Không ghi PNG hoặc nội dung clip ra disk. Nếu clip có sẵn, các bước phát, thời lượng và nguồn API vẫn được kiểm khi thiếu OCR. Khi canvas tainted, quá cửa sổ lấy mẫu 0,5 giây hoặc OCR không đọc được, phần giờ ghi ở bước 4 Blocked. Khi đọc được giờ khác timestamp API quá 2 giây, bước 4 Fail.
- **034** · Dev chuẩn bị dữ liệu ở QA và xác nhận đã hoàn thành tác vụ dọn theo ngày Việt Nam. Tệp `SF_TCEVT_RETENTION_WITNESS` có `capturedAt`, `cleanedAt` dạng ISO-8601 có offset, và đối tượng `expired` gồm `id`, `ts`, `status`, `image`, `video` lấy từ event E181 lúc còn truy cập được. Dùng `Resolved` đúng G226. Thêm `unclosed` cùng cấu trúc cho event New 181 ngày, dùng ID đó ở `SF_TCEVT_181_NEW_ID`. Cấu hình độc lập E179 và tên trường ảnh/clip. So ngày 179/181 với ngày hoàn tất dọn và kiểm trước/sau theo cùng ID. Nếu thiếu đối chứng New, bước 8 của sheet vẫn kiểm GET 404 của E181 trước khi báo Blocked ở đối chứng SRS. Test 034 chỉ đọc.

## Dùng lại ở TCWALL_008–010

Trong class TCWALL đã kế thừa AppTest, chạy các bước xác nhận QA origin, broker và farm hiện có, rồi tạo `EventFixtures("TCWALL", runId, targetOrigin = qaOrigin()) { tokenOf() }` cho từng ca. `qaOrigin()` của TCWALL kiểm origin trùng `SF_URL`, nên `tokenOf()` lấy token đúng môi trường. Gọi `close()` ở AfterEach hoặc use. Gọi `verifyCamera(step, cameraId)` để nhận `Camera(id, zone)`. Gọi `publish(step, description, camera, severity, type, time, note)` để nhận Seed có marker riêng. Dùng `awaitId(step, seed, Status.NEW)` cho fixture hiển thị trong Events; dùng `setStatus(step, seed, Status.RESOLVED)` hoặc `FALSE_POSITIVE` cho bước qua API hoặc dọn, còn bước sheet yêu cầu thao tác UI thì dùng ID của fixture cho UI.

| TC | Cách dùng |
|---|---|
| 008 | Hiệu lệnh vào/ra ROI và đếm đúng một High từ PPE dùng hợp đồng/chứng cứ của pipeline thật. Dùng API đọc event và ID theo camera, cửa sổ checkpoint, tập ID trước/sau. Helper MQTT dùng cho fixture thử riêng. |
| 009 | Dùng helper cho Medium Pig Counting, High PPE và Critical PPE. Chờ đúng ba marker và đổi trạng thái của High/Critical theo Steps. Lượt đủ PPE Low có bằng chứng từ dịch vụ PPE, vì Low ẩn ở AI Events. |
| 010 | Dùng helper cho Camera Offline Medium của đúng camera đếm. Face/vehicle/pig dùng chứng cứ dịch vụ và phiên đếm theo checkpoint. |

Helper tìm qua các trang API theo offset để nhận diện fixture cũ và ghi nhớ ID đã xác minh. Cleanup lấy lại đúng ID và xác minh camera, loại, mức, marker và mốc giây trước PATCH. Chuyển event MQTT còn New sang Resolved, giữ event đã đóng và không xóa log. Low ẩn không được dò hay PATCH từ danh sách, nên dùng môi trường cô lập và để dev dọn theo marker nếu cần. Khi không xác minh được event được publish, báo marker cần đối chiếu và không PATCH event khác. Nguồn PPE vật lý do TCWALL theo dõi và hoàn nguyên theo ID mà lượt đó nhận diện.

## Lệnh chạy

```powershell
$env:ENV_FILE = 'D:\Java\Project\SwineFarm\.env'
.\gradlew.bat :tests:compileTestKotlin
.\gradlew.bat :tests:test --tests 'com.nextrobotics.swinefarm.tests.events.*'
.\gradlew.bat :tests:test '-PincludeTags=TCEVT'
.\gradlew.bat :tests:secretScan
```

## Kết quả topic code chạy

Lượt nhóm đầu trên QA từ 22:11:24 đến 22:13:47 GMT+7 theo thời điểm suite. Sau khi tách phép tìm dropdown theo ý nghĩa khỏi phép so nhãn literal, lượt chạy lại xác nhận 010 Pass, 019 Fail bước 3 và 009 Pass ở lượt cuối 22:17:17–22:17:30. Lượt package sau khi xử lý review từ 22:25:50 đến 22:28:29 GMT+7 cho kết quả dưới đây. Compile đạt, dry-run theo tag thu đúng 34. Đối chiếu đủ tên hàm, Scenario Type, tag và mô tả E. SecretScan sau từng lượt đạt với 4 khóa.

| Phạm vi | Pass | Fail | Skip | Blocked |
|---|---:|---:|---:|---:|
| 001–012 | 2 | 2 | 0 | 8 |
| 013–022 | 1 | 2 | 0 | 7 |
| 023–031, 034 | 0 | 1 | 0 | 9 |
| 032–033 | 0 | 0 | 0 | 2 |
| Tổng | 3 | 5 | 0 | 26 |

- Pass 009, 010 và 017.
- Fail 002 (phụ đề, thời gian và dòng đếm VI), 006 bước 2 (nhãn/giá trị mặc định), 018 bước 3 (Extreme trả 200), 019 bước 3 (mất trạng thái khi bấm ←), 031 bước 2 (không hiện thông báo không tìm thấy).
- 003/004/013/015/016/020/029 thiếu xác nhận cô lập; 007/011 thiếu camera thứ hai; 022 thiếu môi trường rỗng. 026, 027, 034 dừng bước 1 do thiếu từng fixture. Các ca seed còn lại dừng tại bước 1 vì MQTT CONNECT không thành công. Lượt này không publish thành công hoặc đổi trạng thái event của người khác.
- Kiểm cục bộ Chromium đạt hai probe tách DOM Phân tích AI khỏi phần tử lân cận và đọc PNG của video giải mã dù HTML có lớp phủ. Hai probe này không thay bằng chứng QA cho 023 hoặc OCR trên clip thật.

## Muốn reviewer soi kỹ

Đối chiếu query summary theo bộ lọc, trạng thái Operator, đường lấy pixel rời DOM và mốc độc lập của 027, bằng chứng trước dọn của E181, quyền sở hữu trước cleanup. Rà trường hợp Low không hiện trong API và camera thật theo ba ca Wall.

## Đã xử lý review

Vòng 1 tại `798d264` yêu cầu sửa R1–R4. Đã thêm duyệt trang và kiểm lại ID fixture, truyền QA origin vào cả hai API client, giới hạn DOM bước 5 của 023 trong khối AI đã định danh, và kiểm phát clip với API trong 027 trước khi báo thiếu OCR. 010 giữ so sánh tổng đầu và cuối; nếu GET không lọc độc lập xác nhận tổng đã đổi trong lượt, báo Blocked ở bước 6. [Báo cáo review](REVIEW_EVT_ASSERTIONS22.md)
