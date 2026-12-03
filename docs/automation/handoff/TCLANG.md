# TCLANG — Ngôn ngữ EN và VI

Ngày 03/12/2026 · Đọc sheet khoảng 09:42 GMT+7 · Header dòng 29 · Dòng 126–149

## Testcase

Nguồn [Swine Farm TestCases, tab Testcases](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588). Đọc A1:A573 để xác nhận vị trí, sau đó đọc A126:I149.

| Nhóm | TC_ID | Dòng |
|---|---|---|
| Ngôn ngữ, lưu trữ và phiên | TCLANG_001–011 | 126–136 |
| Bản dịch, định dạng và bố cục | TCLANG_012–020 | 137–145 |
| Android Chromium và iOS WebKit | TCLANG_021–024 | 146–149 |

## File đã thêm hoặc sửa

- `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/lang` chứa ba class test và lớp hỗ trợ chung.
- `core/base`, `core/driver/DriverManager.kt`, `core/config/BrowserConfig.kt`, `core/utils/ConsoleCollector.kt` hỗ trợ hồ sơ Chrome, context độc lập, storage và Console.
- `pages/common`, `pages/events/EventsPage.kt`, `pages/camera/CameraManagementPage.kt` bổ sung thao tác và quan sát theo bước UI.
- `api/client/EventApiClient.kt` thêm GET thống kê. `api/spec/LanguageResponseSpec.kt` đọc các trường dùng trong nhóm bản dịch, định dạng.
- `docs/automation/PLAYBOOK.md` và `TRANG_THAI.md` ghi kết quả, fixture và bài học.

## Lệnh chạy

Chạy tuần tự theo PB-012 khi dùng tài khoản System Admin chung. Đặt fixture qua cấu hình sẵn có. Chạy từ gốc worktree.

```powershell
.\gradlew.bat :tests:compileTestKotlin
.\gradlew.bat :tests:test --tests '*LanguageSessionTest' -PSF_HEADLESS=true --rerun
.\gradlew.bat :tests:test --tests '*LanguageContentTest' -PSF_HEADLESS=true --rerun
.\gradlew.bat :tests:test --tests '*LanguageMobileTest' -PSF_HEADLESS=true --rerun
.\gradlew.bat :tests:secretScan
```

Cả module chạy được bằng `-PincludeTags=TCLANG` hoặc `--tests 'com.nextrobotics.swinefarm.tests.lang.*'`. Ca riêng dùng tên method hoặc tag TC_ID. JUnit hiển thị ca `Blocked` dưới số liệu `SKIPPED` do dùng test abortion có ghi bước.

## Kết quả topic code chạy

Compile đạt. Ba nhóm chạy headless nối tiếp. Secret scan đạt 4 khóa.

| Nhóm | Pass | Fail | Skip | Blocked |
|---|---:|---:|---:|---:|
| 001–011 | 6 | 4 | 0 | 1 |
| 012–020 | 0 | 4 | 0 | 5 |
| 021–024 | 0 | 4 | 0 | 0 |
| Tổng | 6 | 12 | 0 | 6 |

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| 001, 005, 006, 008, 009, 011 | Pass | 005 dùng hồ sơ lưu trên đĩa. 006 đạt HTTP 200 và hai tên khóa. |
| 002 | Blocked | Pre-condition bước 1 thiếu `SF_CAMERA_ID`. |
| 003 | Fail | Bước 1 có lỗi Console đỏ. Khảo sát ghi HTTP 404 khi vào web. |
| 004 | Fail | Bước 3 thẻ tài khoản có họ tên khác bản ghi Operator và vai trò VI là “Cán bộ ATSH”. |
| 007 | Fail | Bước 2 tab B chưa tự sang VI. |
| 010 | Fail | Bước 3 tải lại với `fr` không giữ Dashboard VI. |
| 012 | Fail | Bước 4 có tiêu đề FaceID VI. Hai nút pipeline không còn hiển thị khi trang đã tải. |
| 013–014 | Blocked | Bước 1 thiếu `SF_CAMERA_ID`. 014 bước 3–4 cần bộ tên VI đã chốt. |
| 015 | Blocked | Pre-condition cho bước 5 thiếu `SF_CAMERA_ID` để dựng dòng chuông. |
| 016 | Blocked | Pre-condition bước 1 thiếu `SF_CAMERA_ID` để dựng event Resolved. |
| 017 | Fail | Bước 1–2 dòng đếm có dấu phẩy, thiếu đơn vị ở cả EN và VI. Bước 3 đối chiếu total đạt. |
| 018 | Blocked | Bước 1 chưa có camera “Cổng Gate 01 test” trong khu vực “Văn phòng”. |
| 019–020 | Fail | Bước 1 và 6 có lỗi Console. Thiếu tên trang thứ 14 ở bước 3. |
| 021–022 | Fail | Bước 5 drawer không tự đóng khi chạm Dashboard đang mở. |
| 023–024 | Fail | Bước 3 drawer không tự đóng khi chạm Dashboard đang mở. |

## Muốn reviewer soi kỹ

- 005 đóng và mở lại tiến trình Chrome trên cùng hồ sơ tạm. 007 giữ hai tab cùng context đang mở. 008 đặt locale Chromium thành vi-VN ở context trống. 009 dùng context không chèn lại `cpf_lang`.
- 006 kiểm payload POST login bằng tên khóa và HTTP status. TCLANG tắt ghi trace, video và ảnh.
- 003 thực hiện 20 lần bấm xen kẽ, bắt đầu EN và kết thúc VI. Sheet đồng thời nêu bắt đầu VI. Rin cần chốt ưu tiên số lần hay nút đầu tiên.
- 019–020 giới hạn tự động theo sheet ở Console, mã khóa dịch, `undefined` và cuộn ngang toàn trang. Hộp thêm mới chỉ mở và đóng. Rà chữ, cắt chữ và chồng bố cục bằng mắt vẫn thuộc lượt tay. Sheet nêu 14 trang nhưng chỉ liệt kê 13 tên. Ca báo Blocked bước 3 nếu phần chạy được đều đạt.
- 002, 013–016 dùng camera fixture `SF_CAMERA_ID`, broker `SF_MQTT_HOST`, farm `SF_FARM_ID`. 014 cần thêm 6 tên VI từ dev theo thứ tự Face Recognition, PPE, LPR, Disinfection, Pig Counting, Camera Offline, cấu hình `SF_TCLANG_EVENT_TYPES_VI` phân tách bằng `|`.
- 017 dùng dữ liệu sẵn có xác nhận qua GET, yêu cầu ít nhất 1.000 event. Rin cần chốt chữ đơn vị EN. 018 cần camera fixture đúng tên và khu vực trên sheet.
- 021–024 chạy giả lập 390×844 và 844×390. Hàng chạy tay trên thiết bị thật và lượt HTTPS trong mạng trại theo sheet cần điều kiện tương ứng.

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
