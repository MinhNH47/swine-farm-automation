# Review TCDASH_001–036

## Lượt 1

Commit `5e6f2d2f47268c8a47684a7979b2914fc0dbfde6` · Ngày 03/12/2026 · Kết luận **Cần sửa**

### Đối chiếu Testcases

Dò cột A độc lập, xác nhận header dòng 29 và đọc `Testcases!A150:I185`. Lượt đọc lúc 10:18 và 14:36:34 GMT+7 cho cùng nội dung hiển thị A–I. Testcases là căn cứ cho bốn box, ngưỡng camera từ lúc ngắt và chữ EN của 036. [Swine Farm TestCases](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A150:I185)

| TC_ID | Đối chiếu bước, dữ liệu và Expected |
|---|---|
| 001 | Bước 1–6 kiểm route, tiêu đề, header và thứ tự; chỉ kiểm ngang/dọc từng phần, cần bổ sung hình học cùng hàng (R3). Bước 7–9 đọc Console và response chính từ reload, giữ nguyên tám tên khóa trong sheet. |
| 002 | Hai seed PPE Critical/High đúng G151. Bước 1–7 kiểm nhãn, note, Live, badge và legend. Bước 8 dò chữ giao diện trong vùng nội dung, cần fixture phiên heo để xác nhận legend. |
| 003 | Hai seed đúng G152. Bước 1–9 so bốn số, số Live, chú thích và ngày giữa EN/VI; bước 10 cần loại polling định kỳ (R4); bước 11 trả EN. |
| 004 | Bước 1–5 đi từ Dashboard sang Camera Management, Camera Wall, rồi hai GET. Assertion cố ý kiểm trường literal `cameraStatus`. |
| 005 | Bước 1–5 đọc box, đếm dòng và so hai GET, giữ `cameraStatus` theo I154. |
| 006 | Bước 1 đọc A/B và C. Bước 2–8 phụ thuộc dev ngắt/nối lại camera, đo từ lúc ngắt, API Online trong hai phút và UI phục hồi trong năm giây. |
| 007 | Bước 1–8 so từng delta sau bốn severity, giữ dashboard mở và so API; kiểm giới hạn theo R2. |
| 008 | Bước 1–8 publish đúng A/B, đổi trạng thái riêng từng seed, kiểm delta UI và API. Cần xác nhận thao tác đã đổi trạng thái từ New và Resolve không hiện hộp. |
| 009 | Bước 1–9 dùng đúng ba mốc D−7/D−6 với offset +07 và UTC, kiểm tổng và giữ cả ba bản ghi All time. |
| 010 | Bước 1–6 lấy tổng, mở bảng, đối chiếu phiên đã lưu theo stopTime và tổng API; cần đọc đúng cột bảng (R17) và danh sách dev. |
| 011 | Bước 1–6 đối chiếu S1–S4, chiều, saved, stopTime và tổng. Thiếu chứng minh S3 bắt đầu vào cuối D−7 (R11). |
| 012 | Bước 1–4 kiểm nhóm dấu phẩy và nguyên văn chuỗi EN/VI, đối chiếu API và trả EN. |
| 013 | Bước 1–6 đọc bảy tick, một đường và bảy tooltip. Nguồn xác nhận fixture và kiểm đường qua ngày rỗng cần R9. |
| 014 | Bước 1–9 đúng trình tự F5, Info, False Positive và Resolved. High và Critical đang đảo Event Type (R6); cần đối chiếu chuyển độ cao điểm bước 5. |
| 015 | Bước 1–7 dùng đúng năm mốc G164, so ba ngày đổi, bốn ngày giữ nguyên và API. |
| 016 | Bước 1–11 triển khai cửa sổ qua 00:00, giữ document, dịch bảy ngày, sinh event mới và F5 cuối. Chờ khung giờ thực và nguồn event cô lập. |
| 017 | Bước 1–6 seed hai dòng, kiểm chấm đỏ, số đếm, API và route nền xanh. Bước 6 còn thiếu chứng minh All time và dòng dữ liệu không lọc (R8). |
| 018 | Bước 1–7 seed bốn mức, khoảng chờ năm giây, kiểm đầu danh sách, trạng thái, thời gian và API. |
| 019 | Bước 1–7 dùng mốc 24h05/23h55, kiểm delta và thời gian dòng UI; áp dụng hạn R2. |
| 020 | Bước 1–7 dùng mốc 23h58, kiểm tự rời trong ba phút, vẫn đếm ở box và còn New ở bảng. |
| 021 | Bước 1–7 hai lần đổi Status, hai lần quay về Dashboard, kiểm Live/box và API. Cần xác nhận trạng thái trước click. |
| 022 | Bước 1–7 dùng 15 seed có thứ tự, đo chiều cao và vị trí hàng 3, cuộn nội bộ, số đếm và API. |
| 023 | Bước 1–6 kiểm icon, zone, ngày giờ, hai màu của ba badge, route chi tiết và ID API. |
| 024 | Bước 1–5 kiểm tổng, thứ tự, số, màu, phần trăm và API. Kết quả SVG không đọc được cần rà locator (R18). |
| 025 | Bước 1–11 lấy min(10, K), ngày giờ, trục tung, tooltip và Counting History. Những kiểm tra màu/cột/gate và cột dữ liệu còn thiếu theo R10/R17. |
| 026 | Bước 1–8 có cửa sổ dev lưu 10 phút, F5 và kiểm cột cũ/mới. Cần xác nhận phiên mới có trong baseline chưa lưu và count khác 0 (R11). |
| 027 | Bước 1–8 dựng ba event riêng cho box, Live, trend; cần bảo đảm ts khác nhau (R7) và hạn (R2). |
| 028 | Bước 1–10 hai tab cùng phiên, wizard thêm đúng mã test, đối chiếu trạng thái và dọn trong finally. Rà quyền sở hữu fixture trước xóa và artifact ở R1/R14. |
| 029 | Bước 1–8 có guard môi trường rỗng, bốn box, Live, heo, camera, API và VI. Kiểm tooltip zero cần R15. |
| 030 | Bước 1–9 chặn chính GET Dashboard và tháo chặn trong finally. Bước 5 còn thiếu empty-state biểu đồ heo (R5). |
| 031 | Bước 1–7 seed đúng dòng, login Operator, đi chi tiết, dùng token trong bộ nhớ và kiểm hai 401. Thiếu fixture để chạy quyền thực tế. |
| 032 | Bước 1–9 Android Chromium 390×844, tap tooltip, vùng cuộn và đổi viewport. Chưa đủ kiểm chi tiết hình học và tooltip (R12). |
| 033 | Cùng bước và Expected như 032 qua iOS WebKit. Cần chạy lại trên Safari iOS thật cho thao tác vật lý. |
| 034 | Bước 1–11 Android Chromium dùng MQTT, kiểm delta, vào chi tiết, drawer, VI/EN và route. Thiếu kiểm ngày giờ đầy đủ ở bước 3 (R13). |
| 035 | Cùng bước và Expected như 034 qua iOS WebKit. |
| 036 | Bước 1–6 kiểm 0 → 1 và literal EN/VI, bước 7 chờ reset. Cần quản lý fixture rỗng và reset kể cả khi một assertion lỗi (R16). |

### Kết quả chạy

Checkout detached đúng hash trong worktree review. `git diff --check` và `:tests:compileTestKotlin --rerun --no-build-cache` đạt. Lượt nhóm chạy `:tests:test -PincludeTags=TCDASH -PSF_HEADLESS=true -PSF_TRACE=false -PSF_RECORD_VIDEO=false --rerun`. Hai lượt chạy lại dùng `--tests` cho đúng sáu method Fail. Không trùng lượt test của worktree code.

| Lượt | Khung GMT+7 | Tài nguyên |
|---|---|---|
| Nhóm | 14:43:58–14:45:17 | Tài khoản test. Các guard chặn publish MQTT, thay đổi camera và lưu phiên heo khi thiếu fixture/lịch. |
| Chạy lại 1 | 14:46:30–14:46:59 | Cùng tài khoản test, sáu ca Fail. |
| Chạy lại 2 | 14:47:57–14:48:24 | Cùng tài khoản test, sáu ca Fail. |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001 | Fail | Fail | Fail | Bước 7 có lỗi Console; bước 9 GET 200 thiếu bốn khóa mức gốc. |
| 002, 003 | Blocked | — | — | Dữ liệu cho bước 5/6 thiếu cấu hình camera MQTT. Cần fixture phiên đã lưu để kiểm legend. |
| 004, 005 | Fail | Fail | Fail | Bước 5 GET cameras 200, bản ghi không có trường `cameraStatus` theo sheet. |
| 006 | Blocked | — | — | Bước 1 đọc baseline; dev ngắt/nối camera test để kiểm 2–8. |
| 007–009 | Blocked | — | — | Bước 2 cần camera MQTT và lịch cô lập event. |
| 010, 011 | Blocked | — | — | Điều kiện bước 4/2 cần schema saved, danh sách fixture, riêng 011 cần S1–S4. |
| 012 | Blocked | — | — | Bước 1 thiếu fixture tổng nhập ≥1.000, tổng xuất <1.000. |
| 013 | Blocked | — | — | Bước 3 không quan sát được đồng thời ngày có event và ngày rỗng; cần xác nhận fixture qua nguồn độc lập. |
| 014, 015 | Blocked | — | — | Bước 2 cần camera MQTT và lịch cô lập. 014 cần Event Type khác PPE. |
| 016 | Blocked | — | — | Bước 1 cần lịch 23:55–00:05 giờ Việt Nam, cùng nguồn thời gian web/API. |
| 017 | Blocked | — | — | Bước 1 cần camera MQTT. |
| 018–020 | Blocked | — | — | Bước 2 cần camera MQTT và lịch cô lập. |
| 021, 023 | Blocked | — | — | Bước 1 cần camera MQTT; 021 cần lịch cô lập. |
| 022 | Blocked | — | — | Bước 2 cần camera MQTT và đủ không gian dữ liệu cho 15 seed. |
| 024 | Fail | Fail | Fail | Bước 2 Offline đứng trước Online. Locator cung trả tập rỗng. |
| 025 | Blocked | — | — | Bước 1 cần schema và tối thiểu ba phiên đã lưu có cả hai chiều. |
| 026 | Blocked | — | — | Bước 1 cần schema và fixture phiên; bước 3 dev lưu phiên thứ 11 trong 10 phút để chạy 4–8. |
| 027 | Blocked | — | — | Bước 2 cần camera MQTT và lịch cô lập event. |
| 028 | Blocked | — | — | Bước 2 cần camera đúng fixture và lịch thêm/xóa riêng; bước 2–10 chưa chạy. |
| 029 | Blocked | — | — | Bước 1 cần môi trường riêng không camera/event/phiên; bước 5 cần chữ empty theo dev. |
| 030 | Blocked | — | — | Bước 1 cần camera và event được đếm trong bảy ngày. |
| 031 | Blocked | — | — | Dữ liệu bước 3 thiếu camera MQTT. |
| 032, 033 | Fail | Fail | Fail | Bước 3 không đạt phép kiểm bốn panel xếp dọc. Bước 4–9 chưa đến. |
| 034, 035 | Blocked | — | — | Bước 2 cần camera MQTT và lịch cô lập. |
| 036 | Blocked | — | — | Bước 1 cần môi trường riêng rỗng event có camera, bước 7 cần dev reset và xác minh GET. |

Lượt nhóm **0 Pass · 6 Fail · 0 Skip · 30 Blocked**. JUnit ghi các Blocked dưới dạng skipped. Lượt chạy lại 1 và 2 đều tái hiện sáu Fail. Quét tự động sau test và quét độc lập trước commit báo cáo đều đạt với 4 khóa.

### Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả và cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|
| R1 | Cao | Bảo mật | `DashboardCameraTest.kt:74–81` | Cleanup dùng mã tồn tại để xóa mà chưa chứng minh camera do lượt hiện tại tạo. Bản ghi xuất hiện giữa kiểm trước và submit lỗi có thể bị xóa. | Xác minh bằng chứng tạo thành công cùng danh tính fixture trước khi cleanup. |
| R2 | Cao | Logic | `DashboardTestSupport.kt:103–112` | Hết hạn, `remaining` vẫn trả 1 ms, predicate có thể chấp nhận dữ liệu đã tới trễ. | Dùng deadline monotonic và đối chiếu thời điểm quan sát trong predicate. |
| R3 | Trung bình | Logic | `DashboardOverviewTest.kt:46–48` | Box hoặc panel lệch hàng vẫn đúng tương quan trái/phải. | Kiểm cùng hàng cho bốn box và hai panel mỗi hàng. |
| R4 | Trung bình | Logic | `DashboardOverviewTest.kt:83–92` | Poll định kỳ trong khi duyệt nhãn VI làm Fail trái Expected. | Thuần túy kiểm request liên quan thao tác đổi ngôn ngữ, có căn cứ loại polling. |
| R5 | Trung bình | Logic | `DashboardOverviewTest.kt:235–236` | 030 Pass bước 5 dù chart heo hiển thị empty-state. | Kiểm trạng thái trống của cả Live và chart heo. |
| R6 | Cao | Logic | `DashboardTrendTest.kt:50–52` | G163 quy định High là PPE và Critical thuộc loại 2. Hai payload bị đảo, tổng bước 5 vẫn bằng T+3. | Đổi đúng eventType và giữ Resolve trên dòng High PPE. |
| R7 | Trung bình | Luồng | `DashboardTrendTest.kt:153–159` | Timestamp bị cắt tới giây; hai event bước 2/4 có thể bằng ts, không chứng minh thứ tự. | Đặt hai ts phân biệt và cập nhật theo thứ tự publish. |
| R8 | Trung bình | Logic | `DashboardEventsTest.kt:107–110`, `EventsPage.kt:45–51` | Thiếu selector All time được coi là đúng mặc định. Có thể Pass khi bộ lọc thời gian khác còn hiệu lực. | Xác minh thời gian và dữ liệu không lọc, gồm bản ghi Warning/Info/cũ nếu có. |
| R9 | Cao | Logic | `DashboardTrendTest.kt:26–35` | UI toàn 0 bị phân loại thiếu fixture. Một SVG path vẫn có thể đi qua nhiều đoạn rời. | Xác nhận fixture độc lập và đo điểm zero/đường liên tục. |
| R10 | Trung bình | Logic | `DashboardPigTest.kt:106–114,203–208` | 025 chưa quan sát màu legend/cột, chiều cao theo AI Count, tên cổng có giá trị. | Kiểm màu, scale và giá trị cổng thực tế. |
| R11 | Trung bình | Logic | `PigCountingSpec.kt:7–20`, `DashboardPigTest.kt:61–66,128–150` | Chưa kiểm S3 bắt đầu D−7; 026 không chứng minh mã mới ở baseline chưa lưu với AI Count khác 0 sau lưu. | Đọc giờ bắt đầu và đối chiếu baseline phiên trước khi chờ dev lưu. |
| R12 | Trung bình | Logic | `DashboardMobileTest.kt:60–71,136–142` | 032/033 chưa chứng minh panel rộng toàn khung, không chồng nhãn trục và tooltip có số theo Event Type. Cặp box chưa kiểm cùng hàng. | Đo các panel/nhãn và đọc tooltip, giữ phân biệt thử nghiệm giả lập và thiết bị thật. |
| R13 | Trung bình | Logic | `DashboardMobileTest.kt:101–103` | Dòng ngày sai vẫn Pass khi dòng giờ khớp regex. | So cả hai dòng với timestamp seed và định dạng sheet. |
| R14 | Cao | Bảo mật | `DashboardTestSupport.kt:26`, `CameraWizardPage.kt:41–47` | Tắt screenshot nhưng video còn có thể được bật bằng môi trường khi chạy package/tag. 028 điền thông tin xác thực camera. | Tắt captureSessionArtifacts tại lớp có thông tin xác thực camera. |
| R15 | Cao | Logic | `DashboardOverviewTest.kt:202–203` | Tooltip có total 2 và breakdown 0 vẫn Pass. | Đọc đúng trường Total và kiểm cả bảy giá trị. |
| R16 | Cao | Luồng | `DashboardEventsTest.kt:285–303` | Fixture chưa chứng minh không có event khác mức. Bước reset abort vô điều kiện sau publish và có thể không được nhắc khi assertion 3–6 ném lỗi. | Xác minh nguồn dữ liệu rỗng, đặt lịch reset kể cả khi lỗi và kiểm lại API sau khi reset. |
| R17 | Trung bình | Logic | `DashboardPigTest.kt:196–200` | Có thể lấy Manual Count trùng AI Count kỳ vọng ở ô bất kỳ. | Đọc đúng cột bằng header và so Session ID, Direction, AI Count. |
| R18 | Trung bình | Chạy | `DashboardPage.kt:92–93` | 024 bắt được thứ tự nhóm đảo. Phần so màu trả danh sách cung trống nên chưa quy lỗi màu cho sản phẩm. | Xác minh DOM biểu đồ hiện tại và locator cung trước khi phân loại màu. |

### Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| 001 | Console và thiếu bốn khóa gốc | Sản phẩm/hợp đồng | Cùng bước 7 và 9 qua ba lượt. GET 200 thiếu `activeCameras`, `offlineCameras`, `criticalEvents7d`, `pigInOut` ở mức gốc. |
| 004, 005 | Thiếu `cameraStatus` | Sản phẩm/hợp đồng | Bước 5 lặp tại cùng assertion. Tên trường literal có trong sheet. |
| 024 | Thứ tự; locator màu chưa chắc | Sản phẩm ở thứ tự; kiểm chứng locator ở màu | Actual Offline, Online qua ba lượt. Kết quả màu cung rỗng chưa xác định sản phẩm. |
| 032, 033 | Bốn panel chưa xếp dọc trong giả lập | Cần xác minh hình học và thực tế sản phẩm | Chỉ thấy phép đo thứ tự/cùng trục thất bại ở bước 3 trên hai engine. Cần dung sai phù hợp với bounding box và kiểm trình duyệt trên thiết bị thật. |
| 30 ca Blocked | Fixture/lịch | Blocked với bước ghi ở bảng | Thiếu prerequisite đã nêu. R9 đánh dấu riêng trường hợp suy fixture từ UI. |

### Đề xuất thêm vào PLAYBOOK

- Đo SLA từ mốc được ghi trong sheet, tính cả thời gian chờ broker, browser và đọc phép quan sát cuối.
- Xác minh điều kiện dữ liệu test bằng nguồn độc lập trước khi dùng JUnit assumption, nhất là ca kiểm UI trống.

### Việc tiếp theo

Xử lý R1–R18 và chuyển hash mới để review tiếp. Giữ các Expected literal 001, 004, 005 và 036 trong khi chờ Rin/dev chốt thay đổi hợp đồng. Chỉ chạy các thao tác camera, MQTT, lưu phiên và reset theo lượt đã bố trí.
