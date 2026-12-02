# TCLOG_N1 — Login & Session

Ngày 01/12/2026 · Đọc Testcases lúc 17:26 ICT · Đọc lại lúc 17:36 ICT, nội dung A–I của N1 giữ nguyên.

## Testcase

Header ở dòng 29, module ở dòng 41–73, dòng 45 trống. Phạm vi N1 là `Testcases!A41:I48`.

| TC_ID | Dòng | Kịch bản |
|---|---:|---|
| TCLOG_001 | 41 | Giao diện đăng nhập EN |
| TCLOG_002 | 42 | Đổi sang VI và về EN |
| TCLOG_003 | 43 | Đăng nhập đúng bằng nút Sign In |
| TCLOG_004 | 44 | Đăng nhập bằng Enter và đếm POST |
| TCLOG_005 | 46 | Username viết HOA, có khoảng trắng đầu cuối |
| TCLOG_006 | 47 | Sai mật khẩu, màu và nội dung lỗi EN/VI |
| TCLOG_007 | 48 | Tài khoản chưa có và sai mật khẩu cho cùng phản hồi |

Nguồn triển khai là Testcases online, đối chiếu thêm `03 Requirement` dòng 3–18 và `05 Ghi chú dev - API` ô B2 của Review UI v2 online. Mã và dòng N1 khớp với prompt tại `dde8ad8`.

## Phạm vi diff

Commit nền `dde8ad8` trên `master`, nhánh `tclog-n1` trong `D:\Java\Project\SwineFarm-review`. Phạm vi review lấy bằng `git diff dde8ad8..tclog-n1`.

| File | Nội dung |
|---|---|
| `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/login/LoginSessionTest.kt` | Bảy ca Playwright/JUnit, mỗi ca có đúng TC_ID, tên từ cột E, tag loại ca và tag Windows. |
| `pages/src/main/kotlin/com/nextrobotics/swinefarm/pages/common/LoginPage.kt` | Thao tác click/Enter, đo UI, đọc trạng thái local storage, thu phản hồi cho đúng POST đăng nhập. Mật khẩu trong ô chỉ được đo độ dài hoặc so sánh trong trình duyệt. |
| `core/src/main/kotlin/com/nextrobotics/swinefarm/core/utils/NetworkRecorder.kt` | Ghi phương thức, path, loại tài nguyên từ sự kiện Playwright `onRequest`. |
| `core/src/main/kotlin/com/nextrobotics/swinefarm/core/base/BaseTest.kt` | Truy cập sự kiện request bắt đầu và cho TCLOG tắt screenshot khi lỗi. |
| `api/src/main/kotlin/com/nextrobotics/swinefarm/api/client/UserApiClient.kt` | Đọc bản ghi tài khoản và kiểm tra dấu hiệu phân trang trong GET /api/users. |
| `api/src/main/kotlin/com/nextrobotics/swinefarm/api/spec/LoginResponseSpec.kt` | Kiểm token, trường password, chuỗi giống hash, và detail trong JSON. |
| `data/src/main/kotlin/com/nextrobotics/swinefarm/data/fixture/LoginNegativeData.kt` | Dữ liệu cố ý bị từ chối từ TCLOG_006–007. |
| `docs/automation/handoff/TCLOG_N1.md` | Bàn giao kết quả và các điểm cần review. |

Các thay đổi TCUXUI có sẵn trong worktree được giữ nguyên ngoài commit TCLOG.

## Lệnh chạy

```bat
gradlew.bat :tests:test --tests "*LoginSessionTest" -PincludeTags=TCLOG -PSF_TRACE=false -PSF_RECORD_VIDEO=false -PSF_HEADLESS=true --offline
```

`--offline` dùng cache Gradle cho dependency. Chromium vẫn truy cập web test theo cấu hình. Báo cáo Gradle tại `tests/build/reports/tests/test/index.html`.

## Kết quả ChatGPT chạy

Kotlin biên dịch thành công. Hai lượt chạy đủ bảy ca trong Chromium, gồm lượt xác minh trên code cuối. Tất cả timeout 10 giây tại thao tác mở `/login`, trước assertion chức năng. Hai lần kiểm tra HTTP độc lập tới cùng trang cũng timeout. Gradle ghi `FAILED` vì Playwright ném `TimeoutError`, phân loại QA là **7 Blocked — lỗi môi trường**.

| TC_ID | Kết quả | Bước | Expected | Actual | Phân loại |
|---|---|---:|---|---|---|
| TCLOG_001 | Blocked | 1 | Tải được giao diện đăng nhập EN. | Playwright timeout khi mở `/login`. | Môi trường |
| TCLOG_002 | Blocked | 1 | Form EN mở ở giữa màn hình, hai ô trống. | Playwright timeout khi mở `/login`. | Môi trường |
| TCLOG_003 | Blocked | 1 | Form sẵn sàng để đăng nhập bằng nút. | Playwright timeout khi mở `/login`. | Môi trường |
| TCLOG_004 | Blocked | 1 | Form mở để nhập mật khẩu và nhấn Enter. | Playwright timeout khi mở `/login`. | Môi trường |
| TCLOG_005 | Blocked | 1 | Form mở để nhập Username có khoảng trắng. | Playwright timeout khi mở `/login`. | Môi trường |
| TCLOG_006 | Blocked | 1 | Form mở để thử sai mật khẩu. | Playwright timeout khi mở `/login`. | Môi trường |
| TCLOG_007 | Blocked | 1 | Form mở để đối chiếu hai lần từ chối. | Playwright timeout khi mở `/login`. | Môi trường |

Tên trường token thật, mã HTTP và `detail` của phản hồi từ chối chưa quan sát được. Khi chạy được, log tên trường token và mã HTTP. `detail` ngoài thông báo công khai đã biết được giữ trong bộ nhớ để so A/B.

## Muốn Claude soi kỹ

- Đọc lại tiêu chí đo bố cục ở TCLOG_001 trên giao diện thật. Tọa độ giữa màn hình theo chiều dọc có dung sai 45 px để tính phần chân trang bên dưới thẻ. Kiểm logo dùng màu pixel đỏ/vàng, tỷ lệ ảnh và các góc, cần đối chiếu chữ CP và đường tròn với UI thật.
- Xác nhận nút ngôn ngữ có thuộc tính trạng thái. Khi UI không có thuộc tính, code suy ra nút được chọn từ nền. TCLOG_002 và TCLOG_004 theo dõi thêm 500 ms sau khi UI ổn định để bắt request phát sinh muộn.
- Xác nhận tên trường token và schema thực tế của GET /api/users. TCLOG_007 cần danh sách đầy đủ và phải tìm thấy tài khoản System Admin làm mốc trước khi kết luận email kiểm thử vắng mặt. TCLOG_005 cần tên và role của đúng bản ghi. Lần chạy bị chặn trước khi gọi các API này.
- Trong TCLOG_006 bước 10 và TCLOG_007 bước 7, code chờ response của lần submit vừa thực hiện rồi mới đo lỗi, để tránh chỉ kiểm thông báo đã hiện từ lần trước. So lại thứ tự cập nhật giao diện sau response khi có mạng.
- Cột Expected của N1 khớp nhóm requirement đăng nhập đã đọc. Review UI còn quy định đúng một POST cho thao tác click, trong khi Testcases N1 chỉ yêu cầu đếm POST khi nhấn Enter ở TCLOG_004. TCLOG_003 kiểm click, kết quả UI và API riêng theo sheet.

## Đề xuất thêm vào PLAYBOOK

- Với assertion đếm request, ghi sự kiện `onRequest` trước thao tác và quan sát đến khi giao diện ổn định. Cách này tính được cả request chưa nhận response.
