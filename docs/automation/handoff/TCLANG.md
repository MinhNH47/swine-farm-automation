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
| 012–020 | 1 | 3 | 0 | 5 |
| 021–024 | 0 | 4 | 0 | 0 |
| Tổng | 7 | 11 | 0 | 6 |

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| 001, 005, 006, 008, 009, 011 | Pass | 005 dùng hồ sơ lưu trên đĩa. 006 đạt HTTP 200 và hai tên khóa. |
| 002 | Blocked | Pre-condition bước 1 thiếu `SF_CAMERA_ID`. |
| 003 | Fail | Bước 3 ghi được frame có cả hai nền thuộc nhóm xanh trong lúc chuyển màu. Lượt ban đầu còn ghi Console 404 ở bước 1. |
| 004 | Fail | Bước 3 thẻ tài khoản có họ tên khác bản ghi Operator và vai trò VI là “Cán bộ ATSH”. |
| 007 | Fail | Bước 2 tab B chưa tự sang VI. |
| 010 | Fail | Bước 3 tải lại với `fr` không giữ Dashboard VI. |
| 012 | Pass | Bước 4 chọn tab Xác minh khuôn mặt, thấy đúng hai nút trong khối thiết lập. Bước 5–6 đối chiếu chân trang login ở cả hai ngôn ngữ. |
| 013–014 | Blocked | Bước 1 thiếu `SF_CAMERA_ID`. 014 bước 3–4 cần bộ tên VI đã chốt. |
| 015 | Blocked | Pre-condition cho bước 5 thiếu `SF_CAMERA_ID` để dựng dòng chuông. |
| 016 | Blocked | Pre-condition bước 1 thiếu `SF_CAMERA_ID` để dựng event Resolved. |
| 017 | Fail | Bước 1–2 dòng đếm có dấu phẩy, thiếu đơn vị ở cả EN và VI. Bước 3 đối chiếu total đạt. |
| 018 | Blocked | Bước 1 chưa có camera “Cổng Gate 01 test” trong khu vực “Văn phòng”. |
| 019–020 | Fail | Bước 1 và 6 có lỗi Console. Đã duyệt 13 trang, các tab ứng dụng, dropdown và hộp thêm mới. Thiếu tên trang thứ 14 ở bước 3. |
| 021–022 | Fail | Lượt cuối ghi bước 5 drawer không tự đóng khi chạm Dashboard đang mở. Một lượt 021 dừng sớm ở bước đăng nhập, lượt chạy lại vào được. |
| 023–024 | Fail | Bước 3 drawer không tự đóng khi chạm Dashboard đang mở. |

## Bàn giao tích hợp

Bản code cuối là commit cha của commit chỉ thêm `REVIEW_TCLANG.md`. Trên `tclang`, đọc hai hash bằng Git.

```powershell
$reviewHash = git log -1 --format='%H' tclang -- docs/automation/handoff/REVIEW_TCLANG.md
$codeHash = git show -s --format='%P' $reviewHash
```

### Điều phối PB-012

Báo giờ bắt đầu và kết thúc theo GMT+7 trong kênh điều phối và ghi lại trong bàn giao của lượt chạy. Chạy nối tiếp với hai module còn lại khi dùng tài khoản chung, bấm chuông hoặc đổi dữ liệu. Nhóm TCLANG dùng System Admin, 004 còn dùng Operator. Các ca 001, 008, 014–016, 021–022 có thao tác chuông theo kịch bản. 002, 013–016 có publish MQTT và 016 đổi trạng thái riêng event seed. 017 đọc bộ dữ liệu sẵn có có từ 1.000 event trở lên.

| Lượt code | Khung GMT+7 ngày 03/12/2026 | Tài nguyên |
|---|---|---|
| Chạy từng nhóm lượt đầu và khảo sát | 09:52:38–10:00:29 | System Admin, Operator, chuông |
| Ba nhóm và chạy lại nhóm phiên | 10:02:19–10:06:55 | System Admin, Operator, chuông |
| Ba nhóm sau sửa review và kiểm bổ sung | 10:16:19–10:24:50 | System Admin, Operator, chuông |
| Kiểm lại TCLANG_001 sau R14 | 15:15:49–15:16:03 | System Admin, chuông. Pass, compile và secretScan đạt. |

Các khung lịch sử lấy từ thời điểm log lệnh được tạo và ghi xong. Lượt review ghi giờ ở báo cáo mẫu B.

### Các bước còn chờ

| TC_ID | Bước còn chờ và điều kiện chạy lại |
|---|---|
| 002 | Bước 1–7 cần camera fixture `SF_CAMERA_ID` để dựng và tìm đúng event Seed. |
| 013–014 | Bắt đầu từ bước 1 khi có camera, farm và broker fixture. 014 bước 3–4 cần bộ tên loại VI đã chốt. Bước API dùng đúng bản ghi của lần chạy, xác nhận schema với dev nếu GET khác shape. |
| 015–016 | 015 cần event Warning nhìn thấy ở chuông để kiểm bước 5–8. 016 cần seed riêng chuyển được Resolved để kiểm từ bước 1, và trường `falsePositiveRate` ở bước 6. |
| 018 | Bước 1–7 cần camera “Cổng Gate 01 test” thuộc “Văn phòng”. |
| 003, 004, 007, 010, 017 | Chạy lại khi xử lý các sai lệch đã ghi trong bảng. 003 cần chốt 20 lần bắt đầu EN hay đổi số lần để bắt đầu và kết thúc VI. 017 cần chốt đơn vị EN để cấu hình `SF_TCLANG_EVENTS_UNIT_EN`. |
| 019–020 | Chốt trang thứ 14. Khắc phục lỗi Console và thực hiện phần rà ngôn ngữ, tràn chữ bằng mắt theo sheet. |
| 021–024 | Lỗi drawer dừng 021–022 ở bước 5, 023–024 ở bước 3. Chạy lại từ đầu khi drawer tự đóng đúng, rồi kiểm các bước reload, đăng xuất hoặc xoay ngang/dọc tương ứng. Còn lượt thiết bị thật theo sheet. |

### File chung cần rà khi gộp

| Phạm vi | File và phần cần đối chiếu |
|---|---|
| Vòng đời và browser | `BasePage.kt`, `BaseTest.kt`, `DriverManager.kt`, `BrowserConfig.kt` trong `core`. Context sạch theo locale, profile Chrome lưu trên đĩa, thao tác storage, log và cài engine. |
| Quan sát | `CssColor.kt` và `ConsoleCollector.kt`. Lấy mẫu màu theo frame và đếm cảnh báo thiếu khóa. |
| Page object chung | `LoginPage.kt`, `LayoutPage.kt`, `NavBarPage.kt`, `DashboardPage.kt`, `EventBellPage.kt`. So locator sidebar/chuông, menu mobile, hộp chuông, khung nội dung chứa tab lồng nhau, ô đăng nhập và các box Dashboard. |
| Page object module | `EventsPage.kt`, `CameraManagementPage.kt`. Bảng và lọc sự kiện, box tỷ lệ, nhận diện camera. |
| Helper và API | `MetricCards.kt`, `EventApiClient.kt`, `LanguageResponseSpec.kt`, `UserListSpec.kt`. Đọc giá trị trong box, API summary/recent, total, danh tính camera và trường email. |
| Cấu hình | `SF_CAMERA_ID`, `SF_MQTT_HOST`, `SF_FARM_ID`, cấu hình tài khoản hiện có, `SF_TCLANG_EVENT_TYPES_VI`, `SF_TCLANG_EVENTS_UNIT_EN`. Giá trị chạy do môi trường cung cấp. |
| Tài liệu | `docs/automation/PLAYBOOK.md`, `docs/automation/TRANG_THAI.md`, `docs/automation/handoff/TCLANG.md` và `REVIEW_TCLANG.md`. Giữ mục riêng của từng module khi gộp. |

```powershell
.\gradlew.bat :tests:test --tests 'com.nextrobotics.swinefarm.tests.lang.*' -PSF_HEADLESS=true --rerun
.\gradlew.bat :tests:test -PincludeTags=TCLANG -PSF_HEADLESS=true --rerun
```

Khi Rin yêu cầu push, lấy các đích push của `origin` rồi xác minh ref `refs/heads/tclang` tại cả hai đích khớp HEAD cục bộ. Giữ lịch sử commit khi gom ba nhánh vào worktree tích hợp và chạy lượt kiểm trên bản gộp trước khi bàn giao `integration/automation`.

## Muốn reviewer soi kỹ

- 005 đóng và mở lại tiến trình Chrome trên cùng hồ sơ tạm. 007 giữ hai tab cùng context đang mở. 008 đặt locale Chromium thành vi-VN ở context trống. 009 dùng context không chèn lại `cpf_lang`.
- 006 kiểm payload POST login bằng tên khóa và HTTP status. TCLANG tắt ghi trace, video và ảnh.
- 003 thực hiện 20 lần bấm xen kẽ, bắt đầu EN và kết thúc VI. Sheet đồng thời nêu bắt đầu VI. Rin cần chốt ưu tiên số lần hay nút đầu tiên.
- 019–020 giới hạn tự động theo sheet ở Console, mã khóa dịch, `undefined` và cuộn ngang toàn trang. Hộp thêm mới chỉ mở và đóng. Rà chữ, cắt chữ và chồng bố cục bằng mắt vẫn thuộc lượt tay. Sheet nêu 14 trang nhưng chỉ liệt kê 13 tên. Ca báo Blocked bước 3 nếu phần chạy được đều đạt.
- 002, 013–016 dùng camera fixture `SF_CAMERA_ID`, broker `SF_MQTT_HOST`, farm `SF_FARM_ID`. 014 cần thêm 6 tên VI từ dev theo thứ tự Face Recognition, PPE, LPR, Disinfection, Pig Counting, Camera Offline, cấu hình `SF_TCLANG_EVENT_TYPES_VI` phân tách bằng `|`.
- 017 dùng dữ liệu sẵn có xác nhận qua GET, yêu cầu ít nhất 1.000 event. Rin cần chốt chữ đơn vị EN để điền `SF_TCLANG_EVENTS_UNIT_EN`. 018 cần camera fixture đúng tên và khu vực trên sheet.
- 021–024 chạy giả lập 390×844 và 844×390. Hàng chạy tay trên thiết bị thật và lượt HTTPS trong mạng trại theo sheet cần điều kiện tương ứng.

## Đã xử lý review

Review lượt 1 ở commit `9f49ed22cca5c524b83ffdccc1f7f009f1d23120`, kiểm bản code `8e8d3a39d585619e8ebf19f775664f7ac69fe86a`. Sau sửa, chạy lại ba nhóm. Chạy bổ sung 012 và 021–024 sau khi xác nhận selector tab và khối thiết lập bằng DOM.

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1, R10 | Sửa | Đọc toàn bộ nhãn trục hoành và tìm tỷ lệ bằng đúng nhãn EN/VI của box. |
| R2 | Sửa | Kiểm sự hiện diện của đơn vị rồi so chính xác đơn vị EN được dev xác nhận. |
| R3 | Sửa | So email UI với đúng trường email API và so họ tên từng dòng. |
| R4 | Sửa | So tọa độ gốc theo từng thành phần, gồm nhãn và ô nhập riêng. |
| R5 | Sửa | Báo kết quả so tập tên khóa bằng boolean, dùng thông báo an toàn khi điền cả hai trường login. |
| R6 | Sửa | Duyệt tab từng ứng dụng theo DOM xác minh, mở lọc nâng cao và kiểm lựa chọn khi đang mở. |
| R7 | Sửa | Xác nhận vai trò Operator từ API trước khi kiểm thẻ UI. |
| R8 | Sửa | Kiểm cả số lựa chọn và tập nhãn để phát hiện trùng. |
| R9 | Sửa | Yêu cầu số Dashboard có hiển thị, kiểm vị trí nhãn và thẻ tài khoản trong viewport. |
| R11 | Sửa | Chọn tab Xác minh khuôn mặt trong bước 4, giới hạn nút pipeline trong khối thiết lập và kiểm bản quyền ở chân trang. |
| R12 | Sửa | Dùng bộ đọc màu CSS và lấy mẫu cặp nền theo từng frame. |
| R13 | Sửa | Đọc tổng trong header chuông, giữ dấu cộng và so thứ tự path event. |
| R14 | Sửa | Chờ đủ bốn giá trị dạng số cho mốc Dashboard trước khi đổi ngôn ngữ. |
| R15 | Sửa | Giữ bảng theo dõi các mục review ở phần Đã xử lý review. |
