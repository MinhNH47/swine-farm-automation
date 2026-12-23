# Review EVT_ASSERTIONS22

## Lượt 1

Commit `e9d22106b7dc98853098e73f9554f97b62d89438` · 23/12/2026 · Kết luận **Cần sửa**

### Đối chiếu Testcases

Dò cột A độc lập, xác nhận header dòng 28, 34 TCEVT ở dòng 193–226 và TCWALL_008–010 ở dòng 234–236. Đọc A–I lúc 16:12:58 và 22:21:12 GMT+7. Đối chiếu 34 tên hàm, tag TC_ID, tiền tố DisplayName và Scenario Type. Không thiếu, dư hoặc trùng mã. Phạm vi thay đổi của Page Object ở Events. [Testcases TCEVT](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A193:I226) · [Testcases TCWALL_008–010](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A234:I236)

| TC_ID | Đối chiếu Steps, Data input và Expected |
|---|---|
| 001 | PPE Medium, nhãn/đường dẫn sidebar, bố cục bốn box, 11 tiêu đề và thao tác hàng loạt. Có kiểm đơn vị EN dòng đếm, opacity điều hướng và đối chiếu GET list/summary. |
| 002 | Đổi EN/VI, nhãn/option/tiêu đề cột, document và request API. Bước 3, 6, 8 và kiểm tổng hợp bước 9 Fail trên QA. |
| 003 | Bốn seed PPE, Critical + High đếm chung, Medium riêng, Low vắng trên danh sách. Lấy thời gian trước publish Low, lọc camera và giờ, so UI/GET summary và tập API phân trang. ACK và kết quả list chỉ chứng minh publish/ẩn, xác nhận ingest Low vẫn cần nguồn chuyên biệt. |
| 004 | Ba Disinfection Medium, Resolved/False Positive trước/sau trong All time, tỷ lệ làm tròn và ≤5 giây. Dataset phải cho thấy tỷ lệ hiển thị thay đổi. |
| 005 | Bốn severity, luồng Filter và tổng request A/B, E2 False Positive, ba trạng thái. Low có PUBACK và không vào New, chưa có nguồn xác minh ingest riêng. |
| 006 | Bốn dropdown nâng cao, màu #EFF6FF/#1447E6, sáu loại, dữ liệu camera/khu vực và đóng khung. Dừng bước 2 do nhãn hoặc giá trị mặc định không khớp. |
| 007 | Bốn fixture trên hai khu vực, chứng minh có trước khi lọc. Kiểm kết quả PPE, Medium, Zone, Camera và GET độc lập. Các bước sheet không có thao tác chọn Status. |
| 008 | Bảy timestamp offset VN có trước/sau bốn cửa sổ. Đối chiếu từng tập kèm All time, việc dọn fixture cũ còn R1. |
| 009 | Vào trang 2, chọn 6 bộ lọc và reset, kiểm offset/loại query, 50 ID và tổng. Chọn option theo ý nghĩa khi nhãn khác chữ hoa/thường. |
| 010 | 120 event, hai trang không trùng và đúng API, lọc Medium và sort trả offset 0. Bước 6 cần một tổng không lọc ổn định. |
| 011 | Ba event đúng loại/mức/camera. Thêm so Most recent toàn bộ bằng timestamp và API trang đầu. Bốn kiểu còn lại kiểm thứ tự trên toàn tập, Critical so đếm đầy đủ. |
| 012 | Hai PPE, mã, font/màu, icon camera, hai dòng thời gian, chữ phụ của giờ, hai dòng ghi chú và toàn bộ giá trị theo GET. |
| 013 | Hai PPE, ba tên và SVG mắt/tick/X tròn, tooltip, đổi hai trạng thái, 5 giây và API. |
| 014 | Hai nút opacity 0.4, đổi qua lại Resolved/False Positive, không PATCH khi vô hiệu ở bước 3, không reset New và GET cuối. |
| 015 | Dựng 50 fixture riêng, xác minh tất cả trước click checkbox tiêu đề. Kiểm màu, số chọn, page 2, mắt và Browser Back. |
| 016 | Bốn fixture, kiểm hai nhóm ID trước bulk, trạng thái, bỏ chọn, box trong 5 giây và GET. |
| 017 | Ít nhất 301 event, đúng 5 nút số, biên và phần dư, so offset API. |
| 018 | Limit 0/501/500, severity Extreme, POST Medium 405 và tổng không đổi. Extreme hiện trả 200. |
| 019 | Medium, Zone, trang 2, hai ID khác nhau qua icon/mã, trở về bằng ← và Back. Mất điều kiện ở bước 3, bước 4–5 chưa tới. |
| 020 | PPE Critical và Pig Counting Medium. Hai lần tăng đúng đầu bảng, box và tổng trong cùng hạn. |
| 021 | PPE Medium. Cột Actions chỉ mắt, có thể thiếu checkbox. Kiểm bulk/chi tiết ẩn nút đổi trạng thái và editor không khả dụng. Chỉ PATCH đúng ID bằng Operator và Farm Manager. |
| 022 | Môi trường rỗng riêng, bốn box, table/count/bulk và literal schema summary. |
| 023 | Bố cục EN, REC/màu/thời gian, bốn mục, timeline, thao tác và GET. Giá trị AI so nhãn, điểm API và mô tả fixture. Còn R3 cho nguồn điểm số và phạm vi khối. |
| 024 | Sau đổi VI, kiểm tài liệu, chứng cứ, thông tin, ba mốc và nút ghi chú. |
| 025 | Face Recognition High, bảng, trang chi tiết, fixture chỉ đọc có giá trị vắng và 2 thời gian API. |
| 026 | Last hour, đúng 100 ID pipeline thật và timestamp, đối chiếu 3 giá trị UI, P95 vị trí 95. |
| 027 | Clip PPE/Disinfection ≤15 giây, playback tiến và ended, không tab/download, đọc giờ qua OCR từ canvas video, kiểm link API. Điều kiện OCR thiếu đang ngăn các bước trước theo R4. |
| 028 | Hai PPE Critical, thời điểm, mô tả, màu và cập nhật mốc theo hai trạng thái. |
| 029 | Disinfection High, hai tab, ba lần đổi trên một ID của lượt và kiểm UI cập nhật trong 5 giây. |
| 030 | Ghi chú đúng ba dòng, viền focus, Cancel/Save bên dưới, màu nút chính, cập nhật khi Resolved/False Positive, danh sách hai dòng và GET. |
| 031 | ID cố định không tồn tại, API 404, khung ứng dụng và quay lại bảng. Bước 2 không quan sát được thông báo. |
| 032–033 | Android Chromium/iOS WebKit. Hạn 10 giây danh sách và header mobile, cuộn trong khung, đổi trạng thái chính fixture, kiểm chiều dọc và ngang. Cần đối chứng thao tác tay trên thiết bị thật. |
| 034 | E179 xem/phát/tải, E181 Resolved đúng tuổi có chứng cứ trước dọn và GET 404 sau dọn cho ảnh, clip, event. Đối chứng New quá hạn theo EVT-DETAIL-05. |

### Kết quả chạy

Checkout detached tại đúng hash từ `456a521`. Compile Kotlin offline và `git diff --check` đạt. Hai dry run theo package và `-PincludeTags=TCEVT` cùng nhận đủ 34 ID. `:tests:secretScan` tự động sau các lượt và riêng trước commit đều đạt với 4 khóa.

| Lượt dùng tài khoản QA | GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| Package TCEVT | 22:19:35–22:21:43 | 2 | 6 | 0 | 26 |
| Lặp 1 cho sáu ca Fail | 22:21:43–22:22:36 | 1 | 5 | 0 | 0 |
| Lặp 2 cho sáu ca Fail | 22:22:36–22:23:28 | 1 | 5 | 0 | 0 |

Các lượt nằm sau thời điểm code nhả lịch PB-012 lúc 22:17:30. Không có MQTT publish thành công hoặc sửa trạng thái/ghi chú. POST validation trả 405 và phép kiểm tổng trước/sau đạt cả ba lần.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 009, 017 | Pass | — | — | Hai ca qua trong package. |
| 002 | Fail | Fail | Fail | 3 phụ đề VI, 6 hiển thị “Toàn bộ”, 8 thiếu “sự kiện”, 9 không đạt kiểm tổng hợp bảng và bộ lọc sau đổi. |
| 006 | Fail | Fail | Fail | Bước 2 không đủ điều kiện nhãn/giá trị mặc định theo sheet. Assertion hiện chưa in nhãn cụ thể lệch. |
| 010 | Fail | Pass | Pass | Lượt package bước 6 trang 1 đúng nhưng tổng tăng từ 22626 lên 22627 trong lượt. |
| 018 | Fail | Fail | Fail | Bước 3 Extreme trả 200, Expected 422. |
| 019 | Fail | Fail | Fail | Bước 3 mất điều kiện khi quay bằng ←. |
| 031 | Fail | Fail | Fail | Bước 2 thiếu thông báo. Các assertion API 404 và trở lại danh sách đạt. |
| 001, 005, 008, 012, 014, 021, 023–025, 028, 030, 032–033 | Blocked | — | — | Bước 1 MQTT CONNECT không thành công. 023 còn cần nhãn và hợp đồng điểm AI. 025 còn cần fixture mục không áp dụng và hai trường thời gian. |
| 003, 015, 020 | Blocked | — | — | Bước 2 cần xác nhận cô lập pipeline. |
| 004, 013, 016, 029 | Blocked | — | — | Bước 1 cần xác nhận cô lập pipeline. |
| 007, 011 | Blocked | — | — | Bước 1 chưa cấp camera thứ hai ở khu vực khác. |
| 022 | Blocked | — | — | Bước 1 cần môi trường database rỗng riêng. |
| 026 | Blocked | — | — | Bước 1 cần 100 event pipeline thật trong Last hour. |
| 027 | Blocked | — | — | Bước 1 cần ID clip PPE/Disinfection có giờ trong pixel. |
| 034 | Blocked | — | — | Bước 1 cần chứng cứ trước dọn và mốc dọn, ID/media E179 và đối chứng New theo SRS. |

### Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Luồng | `EventFixtures.kt:129` | Lookup luôn lấy trang `limit=500, offset=0`. Event cũ vẫn hiển thị qua phân trang UI nhưng teardown có thể không tìm thấy để dọn. | Dựng fixture 31 ngày của 008 với hơn 500 event mới hơn cùng camera, loại và mức. | Duyệt trang có kiểm tiến triển hoặc tra ID đã ghi nhận. Đọc lại cùng ID và kiểm đủ dấu nhận diện trước PATCH. |
| R2 | Trung bình | Luồng | `EventFixtures.kt:22`, `EventFixtures.kt:36` | Helper bàn giao dùng origin mặc định trong camera và event client. WALL_008–010 ràng buộc origin QA và luồng MQTT riêng. Cách gọi được hướng dẫn chưa giữ rõ ràng buộc đó. | So constructor/API trên branch với `CameraWallAlertTest.kt` ở `711c061`. | Nhận origin QA đã xác minh hoặc ràng buộc caller tiếp tục kiểm equality và giữ điều kiện broker/farm hiện có. |
| R3 | Cao | Logic | `EventDetailTest.kt:33`, `EventDetailTest.kt:74`, `EventDetailPage.kt:238` | 023 luôn sinh event mới từ payload không có điểm. Một ID PPE do dev cung cấp riêng không bổ sung được điểm cho event của lượt. Locator cũng có thể leo lên tổ tiên chung chứa cặp nhãn của khối khác. | Sản sinh MQTT không tạo điểm số, hoặc đặt nhãn khối AI và ba cặp khớp ở hai section khác nhau cùng cha. | Chốt hợp đồng ingest có điểm cho đúng event G215. Giới hạn container theo cấu trúc đã xác minh và kiểm các cặp trong đúng khối. |
| R4 | Trung bình | Luồng | `EventDetailTest.kt:213` | Có clip nhưng thiếu OCR/crop/mốc thì ca abort bước 4 trước khi mở clip, bỏ cả phép kiểm đã có dữ liệu. | Cấp `SF_TCEVT_EVIDENCE_ID` hợp lệ, bỏ cấu hình OCR. | Chạy mở, phát, ended và kiểm link với fixture có sẵn. Báo Blocked riêng phần đối chiếu frame-time ở bước 4. |

### Phân loại TC lỗi

| TC_ID | Bàn giao code | Review xác nhận | Lý do |
|---|---|---|---|
| 002 | Fail | Sản phẩm với các sai khác chữ đã quan sát, bước 9 cần chi tiết predicate | Tái hiện giống nhau ba lượt. |
| 006 | Fail | Lệch nhãn mặc định nghiêng về sản phẩm | Tái hiện bước 2 ba lượt. Cần đủ giá trị quan sát để chỉ tên control lệch. |
| 010 | Pass lượt riêng | Dữ liệu QA biến động trong package, Pass cả hai lượt riêng | Bước 6 tổng tăng một bản ghi khi đang chạy. Giữ Expected và chạy với tập ổn định. |
| 018 | Fail | Sản phẩm | Extreme trả 200 cả ba lượt. |
| 019 | Fail | Sản phẩm | Query đầy đủ trước khi vào chi tiết, mất mặc định sau ← cả ba lượt. |
| 031 | Fail | Sản phẩm | API và thao tác về danh sách đúng. Thông báo step 2 vắng cả ba lượt. |

### Đề xuất thêm vào PLAYBOOK

- Với fixture lịch sử, quyết định phạm vi đọc dọn từ tuổi của event hoặc ID đã xác minh. Trước khi ghi, đối chiếu ở detail bằng marker, camera, loại, mức và timestamp của đúng lượt.

### Việc tiếp theo cho ChatGPT

Sửa R1–R4 và bàn giao hash mới để review độc lập. Giữ Expected của các lỗi QA và phân loại 010 theo cả package và lượt chạy lại. Tiếp tục tách bằng chứng PPE thật của TCWALL_008/009 và bằng chứng dịch vụ của TCWALL_010 khỏi MQTT.
