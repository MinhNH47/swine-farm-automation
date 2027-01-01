# TCCOMPAT — Compatibility
25/12/2026 · Đối chiếu lại lúc 10:57 ICT · Nhánh `tccompat` từ `7041940`.

## Testcase

01/01/2027 · Dòng Testcases A562–567 chỉ còn TCCOMPAT_001–006. Hai ca giả lập 007/008 đã rút khỏi code và bộ lọc chạy. Phần bàn giao và kết quả bên dưới là lịch sử của mốc 25/12/2026. Xem [bàn giao TC01B](TC01B.md).

Testcases live A28, A565:A574, A566:I573. TCCOMPAT_001–008 lần lượt dòng 566–573, Happy Case. Hai biên TCPPE_026 và TCPERF_001. Đủ 8 hàm, tag, tiền tố DisplayName và ID Gradle, không đổi mã.

Review UI v2 tab 01, 02 GEN-04/19, 03 NAV-SHELL-05/11/20, 05 và 06 từ dòng 188. SRS v0.3 giới hạn LAN trên máy tính và TV. Giữ hồi quy theo sheet. Q02 chờ quyết định mobile, Q03 chờ quyết định trình duyệt và phiên bản Windows bắt buộc. Không có Req ID COMPAT riêng.

Ngày 25/12, cột A dịch từ 548–555 đến 566–573, giữ nguyên mã. Lấy F–I live thay cho prompt cũ và GEN-19 chưa đồng bộ. 001–003 chỉ còn WIN10_CHROME, WIN10_EDGE, WIN11_EDGE, channel chrome/msedge. 002 xem ảnh, tua giữa video và kiểm sự kiện seeked cùng tiến triển phát. 003 tải mẫu Vehicle và xuất PDF phiên đếm, bỏ xuất ba nhật ký. Không chuyển kết quả cũ sang kịch bản mới. Không sửa sheet.

## File đã thêm hoặc sửa
- core/config, driver/DriverManager và base/BaseTest thêm BrowserTarget theo phiên, không thay mặc định phiên thường, thêm Firefox.
- pages/common/CompatibilityPage, NavBarPage, camera/CameraWallPage và CameraWizardPage đo bố cục, chạm, đọc biểu mẫu. Đối chiếu nhãn với tcppe 30a0dd7 và tcfmon 990741f.
- Dùng lại nguyên bản PanelPage, AccessLogPage, BatchUploadPage, FaceLogPage từ tcface 84e26f6. SampleFiles, TableFile và TableFileTest từ tcpig b732900. PigCountingHistoryPage theo cập nhật ea89f8f với thao tác video mobile. Kiểm lại tcpig 4934fd8 và integration 1486aaa, dùng FaceBatchPage từ 1486aaa. Khi tích hợp giữ một bản dùng chung, đối chiếu CompatibilityProfileClient với FaceApiClient.profiles trên nền mới.
- api/client/CompatibilityProfileClient, api/spec/CompatibilityProfileSpec chỉ đọc danh sách hồ sơ. tests/compat chứa 8 ca, ma trận và kiểm file. tests/support/CompatibilityConfigTest kiểm offline. ConfirmationPdf và ConfirmationPdfTest dùng PDFBox 3.0.6 (tests/build.gradle.kts) để đọc PDF trong bộ nhớ. Cấu hình mẫu ở `.env.example`.

## Lệnh chạy
Kiểm offline với Gradle --offline, ENV_FILE trỏ về cấu hình gốc qua EnvConfig. Dùng riêng QA đã được cho phép, lịch PB-012, System Admin, SF_TCCOMPAT_QA=true, SF_HEADLESS=false. Để mặc định tắt. IT kiểm bản mới nhất, zoom 100%, phóng to, màn hình vật lý và build. Viewport CSS không xác nhận màn hình thật. Ma trận 7 tổ hợp cũ chỉ dùng kiểm cấu hình offline, không cho chọn Firefox và Cốc Cốc khi chạy 001–003. Android Chromium và iOS WebKit đều là giả lập.

Chạy riêng mỗi dòng sau trong PowerShell khi được phép. Chrome và Edge dùng channel chrome và msedge. Không cài trình duyệt trong test.

```powershell
$env:SF_TCCOMPAT_TARGET='WIN10_CHROME'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
$env:SF_TCCOMPAT_TARGET='WIN10_EDGE'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
$env:SF_TCCOMPAT_TARGET='WIN11_EDGE'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
# Trên máy tương ứng chọn WIN10_CHROME hoặc WIN11_CHROME
$env:SF_TCCOMPAT_TARGET='WIN11_CHROME'
.\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_004" --tests "*CompatibilityTest.TCCOMPAT_005" --tests "*CompatibilityTest.TCCOMPAT_006"
```

Dev chuẩn bị các khóa sau, đều có tiền tố SF_TCCOMPAT_ và chỉ chứa dữ liệu QA.
- CAMERA_NAME (nhãn duy nhất ở Wall), CAMERA_ID (cùng camera Online ở Playback), SLOT (nhãn HH:mm–HH:mm, bắt đầu trong giờ qua hôm nay), PPE_ZONE và PPE (tên khu vực và nhãn đầy đủ camera Online). Có ảnh Photo ở trang đầu FaceID và phiên có video đã lưu.
- FIXTURES là thư mục ngoài repo chứa chrome11.csv lấy từ Chrome Windows 11 cùng bản ứng dụng, input.csv cùng header với 3 dòng hợp lệ và images.zip tương ứng. Thay userId bằng QA + thời điểm + số dòng. PROFILE_FIELD theo schema GET profiles. Không bấm Upload.
- vehicle11.csv nằm cùng thư mục đối chứng, là mẫu Vehicle trên Chrome Windows 11.
- FORM_BUTTONS gồm nhãn các nút mở hồ sơ đã ký theo thứ tự, phân cách bằng |. PDF_BUTTON là nhãn nút xuất. FORM_VALUES là selector CSS các giá trị riêng của biểu mẫu theo dev (tối thiểu ba trường, gồm mã phiên, tài xế, kết quả đếm), FORM_DRIVER trỏ riêng tên tài xế. FORM_SIGNATURES trỏ hai ảnh hoặc canvas chữ ký theo thứ tự. Chỉ nhận hình đọc được trong cùng origin.
- PDF_REGIONS gồm hai vùng chỉ có chữ ký theo thứ tự web, dạng trang,x,y,rộng,cao|trang,x,y,rộng,cao. Trang từ 1, đơn vị point, gốc trên trái. So nội dung lớp chữ PDF với các giá trị web sau chuẩn hóa khoảng trắng và Unicode. So nét mực trên lưới 32×16, ngưỡng giao/hợp 70% là giả định kỹ thuật cần hiệu chỉnh bằng mẫu thật, không xác thực danh tính người ký. Cần dev xác nhận selector, vùng và PDF có lớp chữ. Thiếu cấu hình ghi Blocked. Tắt capture toàn phiên. Không lưu file xuất, chỉ dùng ảnh thử được phép.

## Kết quả topic code chạy
Compile và diff đạt. 7/7 kiểm offline CompatibilityConfigTest, TableFileTest và ConfirmationPdfTest đạt. Dry-run *tests.compat* thu 8, toàn nhánh 368 (358 TC_ID và 10 kiểm khác). Secret scan đạt. Không chạy QA, chưa có Pass/Fail/Blocked.

| TC_ID | OS và build | Sản phẩm, phiên bản, engine | Viewport và hướng | Máy thật hoặc giả lập | Bước đã kiểm | Kết quả và phần còn thiếu |
|---|---|---|---|---|---|---|
|001–003|Win10/11 chưa đo|3 tổ hợp nêu trên, chưa đo|1440×900|PC|0|0/9, thiếu đối chứng Chrome 11|
|004–006|Windows chưa đo|Chrome Chromium|1366×768, 1920×1080, 1440×900|PC|0|0/3|
|007|Android|Chromium|390×844 → 844×390|giả lập|0|0/1, cần Chrome thật|
|008|iOS|WebKit|390×844 → 844×390|giả lập|0|0/1, cần Safari thật|

## Muốn reviewer soi kỹ
Kiểm chọn engine, chặn sai máy, các locator PPE, tiêu đề và bố cục, điều kiện thiếu fixture và dữ liệu nhạy cảm. Chưa xác nhận DOM hoặc codec trên web.

## Đã xử lý review
Vòng 2 ngày 25/12/2026 · Code a6f65e5, review d827e95 trên review/tccompat-r2 Đạt ở mức code và kiểm offline. Hai worktree đều đạt compile, 7/7 kiểm offline, dry-run 8 và 368, secretScan. QA 0/14. Khi chạy thật cần đối chứng thao tác kéo thanh thời gian, font tiếng Việt và vị trí các trường trên PDF. Phép so lớp chữ và hai vùng chữ ký chưa xác minh đầy đủ cách hiển thị.

Vòng 1 tại 61f3931, review a501f10 Cần sửa.

| Mã | Xử lý vòng 2 |
|---|---|
| R1 | Dùng H1 riêng cho Dashboard, AI Event Inbox và Pig Counting Application. |
| R2 | Kiểm khối theo từng màn và buộc hàng box, bảng trên các trang tương ứng. |
| R3 | Đo panel trong overlay và giới hạn Close trong hộp. |
| R4 | Bỏ phần trạng thái của nhãn slot trước khi đối chiếu. |
| R5 | Bước 4 của 003 đổi sang mẫu Vehicle, bỏ kiểm cột giờ Access Log. |
| R6 | Đo chữ và nút ở mỗi đoạn cuộn 70% chiều cao vùng nội dung. |
