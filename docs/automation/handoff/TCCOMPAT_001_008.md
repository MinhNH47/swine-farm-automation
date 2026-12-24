# TCCOMPAT — Compatibility
24/12/2026 · Đối chiếu lại lúc 22:20 ICT · Nhánh `tccompat` từ `7041940`.

## Testcase
Testcases live A28, A547:A556, A548:I555. TCCOMPAT_001–008 lần lượt dòng 548–555, Happy Case. Hai biên TCPPE_024 và TCPERF_001. Đủ 8 hàm, tag, tiền tố DisplayName và ID Gradle, không đổi mã.

Review UI v2 tab 01, 02 GEN-04/19, 03 NAV-SHELL-05/11/20, 05 và 06 từ dòng 188. SRS v0.3 giới hạn LAN trên máy tính và TV. Giữ hồi quy theo sheet. Q02 chờ quyết định mobile, Q03 chờ quyết định trình duyệt và phiên bản Windows bắt buộc. Không có Req ID COMPAT riêng.

## File đã thêm hoặc sửa
- core/config, driver/DriverManager và base/BaseTest thêm BrowserTarget theo phiên, không thay mặc định phiên thường, thêm Firefox.
- pages/common/CompatibilityPage, NavBarPage, camera/CameraWallPage và CameraWizardPage đo bố cục, chạm, giải mã. Chưa có nhánh tcppe. Kiểm tcfmon 990741f.
- Dùng lại nguyên bản PanelPage, AccessLogPage, BatchUploadPage, FaceBatchPage, FaceLogPage từ tcface 84e26f6. SampleFiles, TableFile và TableFileTest từ tcpig b732900. PigCountingHistoryPage theo cập nhật ea89f8f với thao tác video mobile. Khi tích hợp giữ một bản dùng chung.
- api/client/CompatibilityProfileClient, api/spec/CompatibilityProfileSpec chỉ đọc danh sách hồ sơ. tests/compat chứa 8 ca, ma trận và kiểm file. tests/support/CompatibilityConfigTest kiểm offline. Cấu hình mẫu ở `.env.example`.

## Lệnh chạy
Kiểm offline với Gradle --offline, ENV_FILE trỏ về cấu hình gốc qua EnvConfig. Dùng riêng QA đã được cho phép, lịch PB-012, System Admin, SF_TCCOMPAT_QA=true, SF_HEADLESS=false. Để mặc định tắt. IT kiểm bản mới nhất, zoom 100%, phóng to, màn hình vật lý và build. Viewport CSS không xác nhận màn hình thật. Playwright Firefox cần đối chứng Firefox phát hành. Android Chromium và iOS WebKit đều là giả lập.

Chạy riêng mỗi dòng sau trong PowerShell khi được phép. Khai báo SF_TCCOMPAT_CHROME_EXE hoặc SF_TCCOMPAT_COCCOC_EXE là đường dẫn tuyệt đối binary đúng sản phẩm. Edge dùng channel msedge. Không cài trình duyệt trong test.

```powershell
$env:SF_TCCOMPAT_TARGET='WIN10_CHROME'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
$env:SF_TCCOMPAT_TARGET='WIN10_EDGE'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
$env:SF_TCCOMPAT_TARGET='WIN10_FIREFOX'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
$env:SF_TCCOMPAT_TARGET='WIN10_COCCOC'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
$env:SF_TCCOMPAT_TARGET='WIN11_EDGE'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
$env:SF_TCCOMPAT_TARGET='WIN11_FIREFOX'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
$env:SF_TCCOMPAT_TARGET='WIN11_COCCOC'; .\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_001" --tests "*CompatibilityTest.TCCOMPAT_002" --tests "*CompatibilityTest.TCCOMPAT_003"
# Trên máy tương ứng chọn WIN10_CHROME hoặc WIN11_CHROME
$env:SF_TCCOMPAT_TARGET='WIN11_CHROME'
.\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_004" --tests "*CompatibilityTest.TCCOMPAT_005" --tests "*CompatibilityTest.TCCOMPAT_006"
.\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_007"
.\gradlew.bat :tests:test --rerun-tasks --tests "*CompatibilityTest.TCCOMPAT_008"
```

Dev chuẩn bị các khóa sau, đều có tiền tố SF_TCCOMPAT_ và chỉ chứa dữ liệu QA.
- CAMERA_NAME (nhãn duy nhất ở Wall), CAMERA_ID (cùng camera Online ở Playback), SLOT (nhãn HH:mm–HH:mm, bắt đầu trong giờ qua hôm nay), PPE (nhãn camera Online). Có ảnh Photo ở trang đầu FaceID và phiên có video đã lưu.
- FIXTURES là thư mục ngoài repo chứa chrome11.csv lấy từ Chrome Windows 11 cùng bản ứng dụng, input.csv cùng header với 3 dòng hợp lệ và images.zip tương ứng. Thay userId bằng QA + thời điểm + số dòng. PROFILE_FIELD theo schema GET profiles. Không bấm Upload.
- FACE_TEXT, VEHICLE_TEXT là hai mẫu tiếng Việt có dấu phải có trong nhật ký hiện tại. Tắt capture toàn phiên. Không lưu file xuất, chỉ dùng ảnh thử được phép.

## Kết quả topic code chạy
Compile và diff đạt. 6/6 kiểm offline CompatibilityConfigTest và TableFileTest đạt. Dry-run *tests.compat* thu 8, toàn nhánh 367 (358 TC_ID và 9 kiểm khác). Secret scan đạt. Không chạy QA, chưa có Pass/Fail/Blocked.

| TC_ID | OS và build | Sản phẩm, phiên bản, engine | Viewport và hướng | Máy thật hoặc giả lập | Bước đã kiểm | Kết quả và phần còn thiếu |
|---|---|---|---|---|---|---|
|001–003|Win10/11 chưa đo|7 tổ hợp nêu trên, chưa đo|1440×900|PC|0|0/21, thiếu đối chứng Chrome 11|
|004–006|Windows chưa đo|Chrome Chromium|1366×768, 1920×1080, 1440×900|PC|0|0/3|
|007|Android|Chromium|390×844 → 844×390|giả lập|0|0/1, cần Chrome thật|
|008|iOS|WebKit|390×844 → 844×390|giả lập|0|0/1, cần Safari thật|

## Muốn reviewer soi kỹ
Kiểm chọn engine, chặn sai máy, các locator PPE, tiêu đề và bố cục, điều kiện thiếu fixture và dữ liệu nhạy cảm. Chưa xác nhận DOM hoặc codec trên web.

## Đã xử lý review
Chờ kiểm commit bàn giao.
