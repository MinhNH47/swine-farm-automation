# TCLOG · Đối chiếu Testcases ngày 18/12/2026

Nhánh `fix/tclog-live` từ `d7c9352`. Đọc `Testcases!A40:I71` lúc 09:25 ngày 18/12/2026 giờ Việt Nam. Header `TC_ID` ở dòng 28, 32 ca TCLOG_001–032. Tên hàm, tag, tiền tố DisplayName và Scenario Type đều khớp sheet. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588)

## Thay đổi trong LoginSessionTest

| TC_ID | Ô nguồn | Thay đổi |
|---|---|---|
| TCLOG_019 | H58:I58 | Bước 7 đo mốc 10 giây khi quay về tab A. Bước 9 gắn watcher trước F5 trên tab B. Bước 11 dùng chung luồng kiểm đăng nhập và xác nhận vào lại `/events` trong 10 giây. |
| TCLOG_024 | H63:I63 | Bước 4–6 chuyển đúng ba tab. Bước 5 theo dõi request danh sách event của riêng tab 2. Đo thời hạn 10/5/10 giây từ thao tác tương ứng. |
| TCLOG_031 | G70:I70 | Bước 2 so chính xác Username có hai khoảng trắng ở mỗi đầu, kiểm lỗi riêng ở ô. Bước 7 đo thời hạn 10 giây từ lúc bấm logout. |

Thông báo chuyển hướng thất bại ghi đường dẫn đích cố định và cờ đang ở trang đăng nhập, có form, có token. Đường dẫn thực tế có thể mang thông tin nhạy cảm nếu ứng dụng lỗi, nên chỉ kiểm nó trong bộ nhớ.

## Kết quả code

| Kiểm chứng | Kết quả |
|---|---|
| `:tests:compileTestKotlin` | Đạt. Có hai cảnh báo Kotlin ở `LanguageContentTest.kt` ngoài phạm vi diff. |
| `:tests:test --tests "*LoginSessionTest" --test-dry-run` | Đủ 30 mã với `-PincludeTags=TCLOG`, đủ 32 khi thêm `manual`. Không có mã thiếu, dư hoặc trùng. |
| `:tests:secretScan` | Đạt, quét 4 khóa mật khẩu. |
| Nghiệp vụ trên web test | Chờ mạng test. Lượt môi trường trước bị `ERR_NETWORK_ACCESS_DENIED`. Dry-run chỉ xác nhận danh sách ca. |

Dùng Gradle 9.3.0 cục bộ với `--offline`, `-Pkotlin.compiler.execution.strategy=in-process`, `-PSF_TRACE=false` và `-PSF_RECORD_VIDEO=false` cho lượt kiểm.

## Điểm còn mở

- TCLOG_009, 011–014 và 016 cần đổi dữ liệu giữa các lượt ngay trên cùng form theo cột H. Code hiện mở lại form để mỗi lượt có trạng thái báo lỗi mới. Cần kiểm chứng dấu hiệu xác thực của lần submit kế tiếp trên web test trước khi bỏ bước mở lại. Các nhánh mà Expected chỉ yêu cầu lỗi UI có thể không phát POST.
- TCLOG_018 và 019 cần điều kiện chạy `manual`. TCLOG_019 bước 12 cần dev hoàn nguyên TTL và xác nhận thời điểm.
- TCLOG_026 còn `partial` theo R2. TCLOG_032 còn `partial`, automation chọn bước 7. Chrome Password Manager ở bước 1–6 vẫn cần kiểm tay.

## Muốn reviewer soi kỹ

- Ghim đúng tab của bộ ghi mạng ở TCLOG_024, mốc 10 giây khi quay lại tab A ở TCLOG_019 và chuỗi nguyên văn ngay sau khi nhập ở TCLOG_031.
