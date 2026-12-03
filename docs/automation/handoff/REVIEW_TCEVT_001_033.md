# Review TCEVT_001–033

## Lượt 1

Commit `36d15c3b63af2ba91523662ad579f8a3a5f66ecc` · Ngày 03/12/2026 · Kết luận **Cần sửa**

### Đối chiếu Testcases

Dò độc lập `Testcases!A1:A606` và xác nhận header A29, TCEVT_001–033 ở A186:A218. Đọc phạm vi A186:I218 lúc 22:55:54 và 23:19:37 GMT+7. Hai lượt cho cùng nội dung ở cả 33 hàng. Đối chiếu sáu loại ở G191/I191 với bàn giao TCLANG và ghi nhận không có lệch phạm vi. [Testcases A186:I218](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A186:I218)

| TC_ID | Đối chiếu bước, dữ liệu và Expected |
|---|---|
| 001 | E1 PPE Warning. Bước 1–2 có MQTT, route và màu sidebar/badge. Bước 3–7 có nhãn, màu, 11 cột và điều khiển. Thiếu kiểm tương quan vị trí trong các hàng và kiểm kiểu icon theo R5. Bước 8–9 so danh sách và summary với UI. |
| 002 | Bước 1–8 kiểm chuyển VI, giữ document, box, dropdown, cột và dòng đếm. Bước 9 kiểm hai lần chuyển và quan sát Network. Thiếu kiểm đủ chữ UI sau hai lần chuyển và cần loại polling nền theo R1. |
| 003 | Bước 1 lấy baseline. Bước 2–5 dựng bốn mức đúng thứ tự, so delta và đổi E1. Bước 6–8 lọc giờ/mức Info, giữ summary và đối chiếu API. |
| 004 | Bước 1–6 đúng ba E Disinfection Warning, New, một Resolved/hai False Positive, hai tổng trước và sau. Bước 7–8 so tỷ lệ một chữ số với API. Điểm bắt đầu đo 5 giây còn muộn theo R2. |
| 005 | Bước 1–3 dựng bốn mức, đổi E2 và kiểm tập Severity. Bước 4–9 so request, dòng API/UI và các fixture theo Critical, False Positive, New. |
| 006 | Bước 1–4 khung mở/gọn, hai màu và sáu loại. Bước 5–8 GET cameras, so Zone/Camera và màu khi đóng. Số lượng thực tế của các dropdown và bản sao lựa chọn cần R5. |
| 007 | Bước 1 đúng bốn E trên hai camera/khu vực. Bước 2–6 cơ chế giao các bộ lọc và fixture tương ứng. Bước 7 GET PPE Warning phải có E1/E4. H192 không có bước chọn Status dù tiêu đề nêu Status. |
| 008 | Bước 1 dùng bảy offset theo G193 với timestamp +07. Bước 2–7 giữ bảy fixture All time và kiểm từng tập gồm/exclude qua bốn biên rồi khôi phục. |
| 009 | Bước 1–3 vào trang 2, chọn hai rồi sáu điều kiện và kiểm trang 1. Bước 4–6 kiểm mặc định và 50 mã/total. Cần chứng minh request Reset bỏ hết các điều kiện ở bước 4 theo R7. |
| 010 | Bước 1–3 đối chiếu thứ tự 50 mã từng trang và giao rỗng. Bước 4–6 xác nhận Warning và sort Severity đưa về offset 0, rồi kiểm lại tổng không lọc. |
| 011 | Ba E theo G196, thời điểm riêng để giữ thứ tự mặc định. Bước 2–9 có năm lựa chọn, so request và thứ tự UI/API, lọc Critical và đếm. R3 yêu cầu kiểm toàn bộ cấu trúc/tập bản ghi khi phân trang API. |
| 012 | E1 High có ghi chú bốn dòng và E2 Warning trống. Bước 2–5 kiểm mã, font/màu, icon, thời gian hai dòng và hai dòng ghi chú. Bước 6 so mã/mức/loại/camera/giờ/note với GET detail. |
| 013 | Bước 1–4 hai E New, baseline, ba icon và tooltip. Bước 5–8 xác nhận hai trạng thái, không hộp thoại, delta box/tỷ lệ/tổng và API. |
| 014 | Bước 1–6 đổi riêng E1 Resolved ↔ False Positive, màu mờ, thao tác vô hiệu và không PATCH bước 3. Bước 7 kiểm điều khiển/context menu, bước 8 xác nhận status qua API. |
| 015 | Bước 1–5 tạo 50 fixture đủ nhận diện để chọn 2 rồi cả 50 an toàn, kiểm màu và số chọn. Bước 6–8 xác nhận trang 2, chi tiết hàng 3 và Back bỏ chọn. Gate kiểm toàn trang thuộc lượt trước khi chọn đầu cột. |
| 016 | Bước 1–3 có bốn E và tách hai tập chọn; thử nút mờ trước khi chọn. Bước 4–8 xác nhận đúng hai nhóm status, bỏ chọn Resolve, box trong 5 giây và API. |
| 017 | Bước 1–7 có điều kiện 301 event, đúng 5 số trang, màu, bốn nút, chuyển trang biên, phần dư và API trang cuối. |
| 018 | Bước 1–5 chạy limit 0/501/500, severity Medium, POST đúng hai thuộc tính, kiểm 405 và tổng trước sau. |
| 019 | Bước 1–5 đúng Warning + Zone + trang 2, mở hai ID khác nhau bằng mắt/mã và kiểm giữ điều kiện sau mũi tên/Back. Nếu đúng 51 Warning qua được bước 1 nhưng cần thêm một event cho bước 4. |
| 020 | Bước 1 lấy baseline. Bước 2–5 gửi PPE Critical và Pig Counting Warning, đo từ publish, giữ document và kiểm dòng đầu + delta. |
| 021 | Bước 1 nhận diện E1 qua API. Bước 2–5 Operator thử nút vô hiệu và xem nội dung. Bước 6–8 PATCH riêng E1 bằng hai token, xác nhận 403/200 và dữ liệu sau tải lại. |
| 022 | Bước 1 có gate môi trường rỗng riêng. Bước 2–5 kiểm 0/—, bảng và hai hợp đồng API rỗng. |
| 023 | Bước 1–3 Critical E1, mở đúng ID và kiểm cột. Bước 4–7 có overlay giờ/màu, bốn trường, Timeline và thao tác. Thiếu một số kiểm hình học, icon có ngữ nghĩa và style nút theo R6. Bước 8 so API. |
| 024 | Bước 1–7 dùng Critical E1, chuyển VI giữ document, kiểm tiếng Việt ở video, thông tin, Timeline, thao tác và mở form ghi chú. |
| 025 | Bước 1–4 dùng Face Recognition High E1 và đối chiếu bảng/chi tiết. Bước 5–6 có cấu hình hai nhãn và hai trường API timing. Cần fixture có trường vắng để kiểm dấu — ở bước 4 theo R6. |
| 026 | Bước 1–3 yêu cầu file từ pipeline thật, 100 ID khác nhau, Last Hour, ba event kiểm cả thời gian UI và dữ liệu xuất. Bước 4–5 lấy phần tử thứ 95, kiểm 3 và 5 giây. |
| 027 | Bước 1–5 yêu cầu ID video thật, m:ss > 15 giây, phát trong khung, chờ ended và so duration ±1, đối chiếu link API. Kiểm popup thoáng qua và hợp đồng mở link còn R8. |
| 028 | Hai E PPE Critical. Bước 2–3 ba mốc, ngày giờ, mô tả và màu. Bước 4–7 đổi hai trạng thái trên hai fixture và kiểm mốc cuối không còn chờ xử lý. |
| 029 | Bước 1–8 E1 Disinfection High, hai tab, Resolve → False Positive → Resolve, màu/nút chi tiết, delta không F5 và PATCH đã phản ánh vào GET. |
| 030 | Bước 1–5 E1 PPE Warning, nội dung ghi chú đúng G215, focus viền, Hủy/Lưu. Bước 6–9 bảng hai dòng, hai lần sửa ở Resolved và False Positive, API còn đủ ba dòng. |
| 031 | Bước 1–4 dùng đúng mã không tồn tại, giữ layout, kiểm thông báo/khối ẩn, API 404 và quay danh sách. Probe riêng xác định lỗi sản phẩm ở bước 2. |
| 032 | Bước 1–8 Android Chromium, 390×844 → 844×390, đúng seed, cuộn bảng nội bộ, tap xử lý và mở chi tiết. Kiểm chữ chồng lúc ngang còn R4. |
| 033 | Cùng các bước như 032 qua iOS WebKit, đúng fixture phân biệt iOS. Kiểm chữ chồng lúc ngang còn R4. |

### Kết quả chạy

Checkout detached đúng hash, `git diff --check` và `:tests:compileTestKotlin --rerun --no-build-cache` đạt. Chạy bốn class nối tiếp với `--tests '*<class>' --rerun`, headless, tắt trace và video. Chạy lại đúng bốn method Fail trong hai lượt. JUnit ghi Blocked dưới dạng skipped, đếm riêng theo thông báo abortion. Không có publish thành công, không bấm chuông, không đổi trạng thái hoặc ghi chú. POST validation trả 405 và tổng trước sau bằng nhau.

| Lượt | GMT+7 | Phạm vi |
|---|---|---|
| 001–012 | 23:19:57–23:20:46 | Tài khoản System Admin và MQTT CONNECT. |
| 013–022 | 23:20:46–23:21:24 | Tài khoản System Admin, MQTT CONNECT và POST validation 405. |
| 023–031 | 23:21:24–23:22:05 | Tài khoản System Admin và MQTT CONNECT. |
| 032–033 | 23:22:05–23:22:19 | Cùng tài khoản test, Chromium/WebKit và MQTT CONNECT. |
| Chạy lại 1 | 23:22:57–23:23:36 | 002, 018, 019, 031. |
| Chạy lại 2 | 23:23:36–23:24:14 | 002, 018, 019, 031. |
| Probe 031 | 23:24:30–23:24:43 và 23:25:21–23:25:32 | Tài khoản System Admin, GET chi tiết và kiểm nội dung bằng cùng profile Chromium. |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001, 005, 008, 012, 014, 021, 023–025, 028, 030, 032–033 | Blocked | — | — | Bước 1 MQTT CONNECT thất bại sau xác minh camera. Cần broker nhận kết nối. 021 cần quyền Operator/Farm Manager, 025 còn cần hợp đồng thời gian và fixture cho dấu —. |
| 002 | Fail | Fail | Fail | Bước 3 phụ đề VI khác; 6 mục đầu “Toàn bộ” thay cho “Tất cả thời gian”; 8 dòng đếm thiếu “sự kiện”. |
| 003, 020 | Blocked | — | — | Thiếu cô lập pipeline cho bước 2. Cần dev xác nhận và broker hoạt động. |
| 004, 013, 016, 029 | Blocked | — | — | Thiếu cô lập pipeline cho bước 1. Cần dev xác nhận và broker hoạt động. |
| 006, 009, 010, 017 | Pass | — | — | 006 danh mục hiện cùng sáu loại EN. |
| 007, 011 | Blocked | — | — | Bước 1 cần camera thứ hai khác khu vực và broker hoạt động. |
| 015 | Blocked | — | — | Cho bước 2 cần cô lập pipeline và broker để seed 50 fixture vào toàn trang đầu, đồng thời có ít nhất 51 event chung. |
| 018 | Fail | Fail | Fail | Bước 3 severity Medium trả HTTP 200, Expected 422. |
| 019 | Fail | Fail | Fail | Bước 3 quay lại bằng ← mất ít nhất một điều kiện đang xem. Bước 4–5 chưa tới. |
| 022 | Blocked | — | — | Bước 1 cần môi trường DB rỗng riêng. |
| 026 | Blocked | — | — | Bước 1 thiếu mẫu 100 event do pipeline AI thật tạo ở Last Hour và hai nhãn UI thời gian. |
| 027 | Blocked | — | — | Bước 1 thiếu ID video bằng chứng >15 giây từ Disinfection/Pig Counting và cần xác nhận trường chứa URL. |
| 031 | Fail | Fail | Fail | Bước 2 thiếu thông báo. Probe GET 404, vùng chi tiết chỉ có tiêu đề mã và “Evidence Overview”, video và khối thao tác đều ẩn. |

Lượt nhóm **4 Pass · 4 Fail · 0 Skip · 25 Blocked**. Hai lượt chạy lại tái hiện cả bốn Fail. Secret scan sau từng lượt và trước commit review đạt, 4 khóa, không có rò rỉ.

### Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả và cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|
| R1 | Trung bình | Logic | `EventsListTest.kt:88` | I187.9 đổi EN → VI nhưng bước 9 chỉ nhận biết heading và cột, có thể bỏ sót chữ EN lọt vào các vùng khác. Request nền có thể bị gán cho lần đổi ngôn ngữ. | Kiểm các nhãn hiển thị trong cả hai lần chuyển và phân biệt polling đang có trước khi chuyển. |
| R2 | Cao | Logic | `EventsListTest.kt:150` | I189.7 tối đa 5 giây sau lần bấm X thứ hai. Đồng hồ bắt đầu sau khi đã chờ Status, có thể chấp nhận cập nhật trễ. | Đo từ thao tác X cuối và kiểm tỷ lệ thay đổi so với baseline. |
| R3 | Cao | Logic | `EventsListTest.kt:418` | I196.4–8 kiểm toàn kết quả. Helper ghép trang không kiểm thiếu/trùng ID, sai offset hoặc số dòng, bỏ severity null và thay trường sort khác thiếu bằng rỗng. | Kiểm cấu trúc từng trang, tổng, kích thước, ID duy nhất và trường dữ liệu trước khi so thứ tự. |
| R4 | Trung bình | Logic | `EventDetailPage.kt:200` | I217/I218 bước 7 yêu cầu chữ không chồng. So containment theo chiều ngang vẫn đạt khi hai vùng chữ nằm đè lên nhau. | Đo vùng chữ hiển thị và tương quan các khối khi xoay, giữ vùng overlay video có chủ đích. |
| R5 | Trung bình | Logic | `EventsListTest.kt:31`, `EventsListTest.kt:200` | I186.3–7 thiếu chứng minh vị trí hai phía, một phần thứ tự/icon/kiểu header. I191.2,6–7 so chứa hoặc tập hợp cho phép số control sai hoặc lặp option. | Đo các hàng bằng helper hình học và so đủ màu/kiểu, nhóm icon và số lượng option. |
| R6 | Trung bình | Logic | `EventDetailTest.kt:33`, `EventDetailTest.kt:100` | I208.4–7 chưa xác nhận nút play tròn giữa khung, vị trí overlay, các icon thông tin và style nút chính. I210.4 thiếu phép kiểm dấu — với giá trị không có. | Kiểm hình học, icon và style. Bổ sung fixture thiếu giá trị hoặc gate riêng bước 4 cho phần này. |
| R7 | Cao | Logic | `EventsTestSupport.kt:148`, `EventsListTest.kt:302`, `EventsPage.kt:405` | Helper có thể nhận GET nền trong cửa sổ thao tác, ID null không được loại, và I194.4 chỉ kiểm offset sau Reset. | Ghép GET theo điều kiện đang chọn và bỏ điều kiện sau Reset, kiểm ID và kết quả response. Dọn hàm EventResponseSpec.limit chưa có caller. |
| R8 | Trung bình | Logic | `EventDetailTest.kt:152`, `EventDetailPage.kt:185` | I212.3 chỉ kiểm tổng tab tại một thời điểm nên có thể bỏ sót popup xuất hiện thoáng qua. I212.5 cần chứng minh link mở được, phép so currentSrc với URL có thể sai nếu trình phát dùng blob hoặc qua redirect. | Theo dõi popup trong toàn cửa sổ. Quan sát response media mở link API theo hợp đồng stream được xác nhận. |

### Phân loại TC lỗi

| TC_ID | Phân loại bàn giao | Review xác nhận | Lý do |
|---|---|---|---|
| 002 | Sản phẩm | Sản phẩm ở bước 3, 6, 8. R1 riêng về độ phủ bước 9. | Kết quả lặp lại trên cùng hash. |
| 018 | Sản phẩm | Sản phẩm bước 3. | Tham số Medium đúng G203, API trả 200 ở ba lần. |
| 019 | Sản phẩm | Sản phẩm bước 3. | Bước 1–2 xác nhận filter/sort/page và đúng chi tiết, ← quay lại làm mất trạng thái quan sát được. |
| 031 | Sản phẩm hoặc locator | Sản phẩm bước 2. | GET 404 và render khung tiêu đề, thiếu nội dung thông báo. Probe theo vùng cha của tiêu đề cũng không có thông báo thay thế. |

### Đề xuất thêm vào PLAYBOOK

- Khi Expected yêu cầu sắp xếp toàn tập phân trang, kiểm ID duy nhất, tổng và số dòng từng trang trước khi so comparator trên toàn bộ trường dữ liệu theo đúng thứ tự trang.

### Việc tiếp theo cho ChatGPT

Xử lý R1–R8 và chuyển hash mới để đối chiếu lại. Giữ nguyên Expected của bốn lỗi sản phẩm và ghi điều kiện fixture trong bàn giao. Thực hiện lượt code và review nối tiếp theo PB-012.

## Lượt 2

Commit `8b852c225a7f54723a5a9d2c1854f4b92ae12603` · Ngày 03/12/2026 · Kết luận **Đạt**

Checkout detached đúng hash code và đối chiếu lại A186:I218 lúc 23:31:18 GMT+7. Nội dung khớp lượt 1. `git diff --check` và `:tests:compileTestKotlin --rerun --no-build-cache` đạt. Dry run qua package `com.nextrobotics.swinefarm.tests.events.*` và `-PincludeTags=TCEVT` nhận đủ cùng 33 ID duy nhất. Tên method, DisplayName và tag TC_ID/Scenario Type khớp sheet. Hai tag thiết bị chọn Android Chromium và iOS WebKit.

### Xác nhận xử lý review

| Mã | Kết quả | Đối chiếu |
|---|---|---|
| R1 | Đạt | 002 kiểm trạng thái EN và VI của cột, bộ lọc, nhãn, nút và đối chiếu số request với hai cửa sổ đứng yên. Ba lượt chỉ còn lỗi chữ ở bước 3, 6, 8. |
| R2 | Đạt | 004 tính từ trước lần bấm X cuối và yêu cầu tỷ lệ mới khác giá trị trước đó. Lượt chạy lại cần fixture để hai tỷ lệ trước/sau khác nhau khi làm tròn một chữ số thập phân. |
| R3 | Đạt | 011 so offset/limit, tổng ổn định, kích thước từng trang, ID duy nhất và giá trị trường sort đủ trên toàn bộ tập. Cần camera thứ hai và broker để xác minh live. |
| R4 | Đạt | 032–033 so giao nhau các vùng chữ render sau khi xoay 844×390, cùng phép kiểm khung và chiều rộng trang. Cần broker để thực thi đến bước 7. |
| R5 | Đạt | 001 đo vị trí, thứ tự, icon điều khiển và kiểu các tiêu đề. 006 kiểm bốn dropdown nâng cao và các lựa chọn duy nhất theo GET camera. 006 Pass. |
| R6 | Đạt | 023 đo overlay, nút phát tròn, icon thông tin và nút chính. 025 xác minh trường vắng từ event chỉ đọc trước khi kiểm dấu “—”. Cần broker và fixture/field bổ sung của 025 theo bàn giao. |
| R7 | Đạt | Giới hạn GET được nhận theo chữ ký query, kiểm ID/tham số lọc trong response và kiểm các điều kiện bị xóa khi Reset. 009, 010 và 017 Pass qua helper cập nhật. |
| R8 | Đạt | 027 nghe tạo tab và download suốt lượt, ghi các response media thành công cùng chuỗi chuyển hướng. Cần ID video thật và trường URL xác nhận để kiểm live. |

### Kết quả chạy

Dùng cùng thiết lập headless và bốn class như lượt 1. Mỗi lượt chạy lại chọn chính xác bốn ca Fail. Các lượt dùng tài khoản test và kiểm MQTT CONNECT nối tiếp sau lượt code, không có publish thành công, không bấm chuông, không đổi status hoặc note. POST validation 405 và tổng không đổi. Secret scan tự động sau từng lượt và quét riêng trước commit đều đạt, 4 khóa, không có rò rỉ.

| Nhóm | GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| 001–012 | 23:31:08–23:31:59 | 3 | 1 | 0 | 8 |
| 013–022 | 23:31:59–23:32:37 | 1 | 2 | 0 | 7 |
| 023–031 | 23:32:37–23:33:17 | 0 | 1 | 0 | 8 |
| 032–033 | 23:33:17–23:33:30 | 0 | 0 | 0 | 2 |
| **Tổng** | **23:31:08–23:33:30** | **4** | **4** | **0** | **25** |

Chạy lại lần 1 từ 23:33:30 đến 23:34:09 và lần 2 từ 23:34:09 đến 23:34:49 GMT+7.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Phân loại |
|---|---|---|---|---|
| 006, 009, 010, 017 | Pass | — | — | Đạt cả phần có sẵn để chạy. |
| 002 | Fail | Fail | Fail | Sản phẩm. Phụ đề VI khác ở bước 3, “Toàn bộ” ở bước 6, dòng đếm thiếu “sự kiện” ở bước 8. |
| 018 | Fail | Fail | Fail | Sản phẩm. Severity Medium trả 200 ở bước 3. |
| 019 | Fail | Fail | Fail | Sản phẩm. Nút ← mất điều kiện đang xem ở bước 3. Chưa đến bước 4–5. |
| 031 | Fail | Fail | Fail | Sản phẩm. HTTP 404 nhưng trang thiếu thông báo ở bước 2, khớp probe lượt 1. |
| 001, 003–005, 007–008, 011–016, 020–030, 032–033 | Blocked | — | — | Điều kiện và bước đầu dừng khớp bảng lượt 1. |

### Việc còn chờ

- Dev khôi phục broker, cấp camera thứ hai và lịch cô lập pipeline. Các bước cần dữ liệu phía sau vẫn mở. TCEVT_015 chỉ chọn cả trang khi 50 dòng đều thuộc lượt chạy.
- TCEVT_022 cần môi trường rỗng riêng. TCEVT_025 cần event có trường không áp dụng cùng tên nhãn/trường thời gian. TCEVT_026 cần 100 event pipeline AI thật. TCEVT_027 cần clip bằng chứng dài hơn 15 giây và hợp đồng URL.
- Chốt với dev tên trường summary `criticalEvents` và `warningEvents` theo sheet. Web test đang dùng `critical` và `warning`. Giữ Expected gốc cho bốn lỗi sản phẩm tái hiện.
