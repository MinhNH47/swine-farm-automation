# TCNAV_N2_N4 — Thời gian, hộp xác nhận và mobile

Ngày 02/12/2026 · Đọc sheet lúc 23:34 (GMT+7) · Dòng sheet 115–125

## Testcase

- Đã đọc cột A tới dòng 573, xác nhận header A29 và toàn module TCNAV_001–019 ở dòng 107–125. Đã đọc A107:I125. Baseline nhánh tcnav e65d32a có TCNAV_001–008.
- Nhóm 2 là TCNAV_009, 010, 011 (115–117). Nhóm 3 là TCNAV_012, 013, 014, 015 (118–121). Nhóm 4 là TCNAV_016, 017, 018, 019 (122–125).
- Chrome Android và Safari iOS giả lập bằng Chromium và WebKit với viewport 390×844 và xoay 844×390. Khảo sát đã xác nhận kích thước thực tế của app và thao tác tap trên hai profile. WebKit trên Windows báo maxTouchPoints bằng 0 trong khảo sát. Test tay thiết bị thật và web chính thức HTTPS cần chạy khi có môi trường.

## File đã thêm hoặc sửa

| Phạm vi | Thay đổi |
|---|---|
| tests/nav/NavigationTimeTest.kt, NavigationConfirmationTest.kt, NavigationMobileTest.kt, NavScenarioTest.kt | 11 ca theo sheet, helper tạo event MQTT có hậu tố mã chạy và chạy API |
| pages/events/EventsPage.kt, EventDetailPage.kt | Xác định cột theo header, đo ngày giờ, đọc phân trang/sắp xếp và thao tác theo đúng dòng seed |
| pages/common/DashboardPage.kt, EventBellPage.kt, VisibleTime.kt | Đọc thời gian Live và chuông theo dòng event, giữ hai dòng thời gian |
| pages/camera/CameraManagementPage.kt, pages/common/ConfirmDialogPage.kt, EdgeServicesPage.kt | Đếm và mở đúng hộp camera, đo hình học/màu/overlay, kiểm nhập xác nhận và thoát khỏi hộp dịch vụ |
| pages/common/LayoutPage.kt, NavBarPage.kt, NotFoundPage.kt | Tap mở sidebar, kiểm backdrop, route 404 và hình học theo viewport |
| api/spec/NavEventSpec.kt, CameraListSpec.kt, core/utils/TimeText.kt | Đối chiếu timestamp/API event và tách kiểm danh tính camera với contract literal cameraId |
| core/base/BasePage.kt, core/driver/DriverManager.kt, tests/support/AppTest.kt | Mở context đổi timezone với phiên trong bộ nhớ và hỗ trợ chờ app shell mobile |
| docs/automation/PLAYBOOK.md, TRANG_THAI.md và file này | Quy tắc và kết quả bàn giao |

## Lệnh chạy

~~~powershell
.\gradlew.bat :tests:compileTestKotlin
.\gradlew.bat :tests:test --tests "*NavigationTimeTest" --tests "*NavigationConfirmationTest" --tests "*NavigationMobileTest" -PincludeTags=TCNAV -PSF_HEADLESS=true
.\gradlew.bat :tests:secretScan
~~~

## Kết quả topic code chạy

Compile đạt. Lượt code lúc 23:53 đã chạy đủ 11 ca theo tag và tên class. **0 Pass · 1 Fail · 0 Skip · 10 Blocked**. JUnit ghi Blocked dưới dạng skipped.

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| TCNAV_009 | Blocked | Thiếu SF_CAMERA_ID để publish 24h và Live. |
| TCNAV_010 | Blocked | Thiếu SF_CAMERA_ID để publish hai mốc UTC và GMT+7. |
| TCNAV_011 | Blocked | Thiếu SF_CAMERA_ID để publish Seed. Khảo sát riêng đã đổi +07 → +09 → +07 và giữ phiên khi tải lại bảng. |
| TCNAV_012 | Fail | Bước 1–6 đạt. GET bước 7 HTTP 200 và có đúng camera ở items[].id. Sheet yêu cầu trường literal cameraId, API hiện chưa trả trường này. |
| TCNAV_013 | Blocked | Bước 1–3 đã thực hiện với camera test và GET đọc được fixture khi hộp mở. Bước 4–7 cần xác nhận camera được phép xóa cùng POST phục hồi, body và mã thành công. Hộp đóng bằng Hủy. |
| TCNAV_014 | Blocked | Thiếu SF_CAMERA_ID để tạo hai event độc lập cho thao tác trạng thái. |
| TCNAV_015 | Blocked | Thiếu tên service/container riêng cho test và GET danh sách container có schema trạng thái, S0, R0. Có code kiểm phần UI 1–9 khi cấu hình tên. |
| TCNAV_016 | Blocked | Thiếu SF_CAMERA_ID để tạo Seed. Android Chromium đã khởi chạy trong khảo sát. |
| TCNAV_017 | Blocked | Thiếu SF_CAMERA_ID để tạo Seed. Safari WebKit đã khởi chạy trong khảo sát. |
| TCNAV_018 | Blocked | Thiếu SF_CAMERA_ID để tạo Seed và chỉ định camera. Khảo sát với camera test đã cấu hình xác nhận hộp mở, xoay, giữ nút, Hủy. |
| TCNAV_019 | Blocked | Thiếu SF_CAMERA_ID để tạo Seed và chỉ định camera. Khảo sát WebKit xác nhận cùng nhóm thao tác UI. |

Secret scan đạt (4 khóa mật khẩu) sau test và trước commit. Hai worktree dùng lượt chạy nối tiếp. Ảnh, video và trace tắt trong các phiên TCNAV. Khảo sát không publish seed, đổi trạng thái, xóa camera hay restart dịch vụ.

## Muốn reviewer soi kỹ

- 009/011 bấm chuông theo sheet sẽ thay đổi trạng thái chưa đọc của tài khoản test theo PB-012. Xếp lượt chạy nối tiếp với code. Khảo sát chỉ đọc chưa mở chuông. Chi tiết event đang hiện dạng yyyy-MM-dd HH:mm:ss ở khung video và Detected at; assertion của 009 giữ định dạng theo sheet.
- 010 yêu cầu dropdown có All time và xác nhận đã chọn mục đó. Khảo sát UI ở web test ghi nhận bộ lọc mức độ, trạng thái và sort. Chưa thấy All time, cần đối chiếu lại khi có seed. GET limit=50 giữ nguyên theo sheet. API hiện trả time dạng yyyy-MM-dd HH:mm:ss không có offset. Parser quy ước trường này là giờ Việt Nam theo cách đọc hiện có của project và so đúng thời điểm publish.
- 012 phân biệt camera còn tồn tại và contract tên trường. Rin/Dev cần chốt đổi API sang cameraId hay đổi Expected thành id. Camera hiện tại chỉ dùng để mở và Hủy hộp.
- 013 cần fixture được phép xóa và endpoint/body/mã thành công cho phục hồi. 015 cần fixture dịch vụ chạy và GET container để so S0/R0. Các bước có tác động vẫn chờ thông tin dev.
- Android/iOS ở chiều dọc hiện hiển thị danh mục camera dạng thẻ, nằm ngoài bảng mà sheet yêu cầu. Khảo sát không có hàng bảng sự kiện ở mobile. Assertion về bảng và cột Time vẫn theo sheet. Khảo sát mobile dùng camera test chỉ đọc để kiểm hộp và xoay, độc lập với việc chạy trọn ca.
- SF_CAMERA_ID khác với SF_TEST_CAMERA_ID của ca xác nhận camera. Cần Rin/dev cấp hoặc xác nhận camera dùng để phát seed.

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1 | Sửa | TCNAV_010 bước 2 yêu cầu có control All time và xác nhận option thực đã chọn. |
| R2 | Sửa | Đọc trực tiếp mảng items trong NavEventSpec, dùng nguyên vị trí 0 cho 016–017. Lookup theo mô tả cũng dùng root items. |
| R3 | Sửa | Đo bounding box của hai dòng ngày giờ và mô tả trong cùng mục chuông. TCNAV_009 bước 5 kiểm bên phải, 011 giữ đối chiếu văn bản. |
| R4 | Sửa | TCNAV_015 bước 3–4 khẳng định nút còn vô hiệu và opacity thể hiện trạng thái mờ. |
| R5 | Sửa | TCNAV_016–017 bước 4 xác nhận thông báo không tìm thấy tiếng Anh trong cùng hạn 10 giây với heading và đường dẫn. |
| R6 | Sửa | TCNAV_014 đọc trạng thái hiện hữu của từng seed ngay trước click và so khác đích rồi mới kiểm trạng thái sau click. |

### Kiểm sau sửa R1–R6

Review lượt 1 tại `be2dd8e`. Kiểm cục bộ bằng HTML xác nhận có/không có control All time, ngày giờ ở phải/trái. JSON mẫu xác nhận `items[0]` null bị bác và mảng `data` không thay cho `items`. File probe đã xóa.

Lượt đầu ngày 03/12 bắt được số Tổng camera mặc định 0 trước khi tải bảng. Đã sửa 012–013 chờ fixture và bộ đếm tải xong rồi mới lấy mốc. Lượt sau compile đạt, chạy đủ 11 ca với **0 Pass · 1 Fail · 0 Skip · 10 Blocked**. 012 đã đi đến bước 7 và vẫn Fail vì contract `cameraId`. 013 qua 1–3 rồi Blocked theo điều kiện phục hồi. Các ca còn lại giữ lý do Blocked trong bảng. Secret scan đạt 4 khóa.
