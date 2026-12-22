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

- Lượt `4bad77e` còn lệch luồng ở TCLOG_009, 011–014 và 016 vì mở lại form giữa các biến thể. Đã xử lý trong mục dưới.
- TCLOG_018 và 019 cần điều kiện chạy `manual`. TCLOG_019 bước 12 cần dev hoàn nguyên TTL và xác nhận thời điểm.
- TCLOG_026 còn `partial` theo R2. TCLOG_032 còn `partial`, automation chọn bước 7. Chrome Password Manager ở bước 1–6 vẫn cần kiểm tay.

## Muốn reviewer soi kỹ

- Ghim đúng tab của bộ ghi mạng ở TCLOG_024, mốc 10 giây khi quay lại tab A ở TCLOG_019 và chuỗi nguyên văn ngay sau khi nhập ở TCLOG_031.

## Xử lý sau review f8e1808

Đọc lại `Testcases!A40:I71` ngày 18/12. Phạm vi vẫn gồm TCLOG_001–032. Diff nghiệp vụ ở `LoginSessionTest.kt` và `LoginPage.kt`.

| Phạm vi | Xử lý |
|---|---|
| TCLOG_009, 011–014, 016 | Mở form một lần. Chỉ thay ô mà bước trên sheet yêu cầu. Khi lỗi cũ đang hiện, chờ chính node lỗi đổi hoặc phản hồi 4xx của request đăng nhập bắt đầu sau khi gắn bộ ghi cho lần submit mới. Các nhánh client-side có thể dùng tín hiệu DOM. Các biên TCLOG_013/014 yêu cầu POST vẫn kiểm đúng một request, status 4xx và phản hồi không có token. |
| TCLOG_018–019 | Đo thời hạn mở trang từ trước khi bấm menu. TCLOG_019 ghi mốc đăng nhập sau khi xác thực và luân phiên menu tới đúng AI Events ở T−1. Bước 7 kiểm riêng KPI Dashboard và bảng AI Events sau khi về trang đăng nhập. |
| TCLOG_021, 023 | TCLOG_021 kiểm cùng tab trước khi tạo tab mới, đối chiếu thẻ tài khoản trên cả hai tab. TCLOG_023 đo 10 giây cho bước 1–2 và theo dõi lịch sử điều hướng từ khi gửi form để kiểm không quay về Camera Management. |
| TCLOG_025 | Bước 9 nhận diện body đăng nhập dạng object hoặc văn bản có cùng cấu trúc chứa hai trường, kể cả khi giá trị đã che. Kiểm thêm header phản hồi trong phạm vi theo dõi. Chỉ đưa cờ vào kết quả. HTTPS còn cần lượt trên đích HTTPS. |

Commit framework `a2a463f` kiểm khả năng truy cập trước khi mở trình duyệt. Mỗi ca gửi HEAD tới origin đang chọn, tối đa 2 giây một lần, đủ ba lần khi cả ba đều thất bại. TCINS kiểm từng origin khi chọn trại. Lượt trên `offline.invalid` xác nhận 241/241 ca thuộc 11 module, gồm manual, Fail đúng sau ba lần kiểm. Lượt unit guard riêng đạt 3/3. Đây là kết quả của guard, chưa chạy nội dung nghiệp vụ.

TCLOG_018–019 vẫn cần điều kiện manual, gồm dev hoàn nguyên TTL ở TCLOG_019 bước 12. Phần thiếu của TCLOG_026 và phần Chrome Password Manager của TCLOG_032 vẫn là `partial`.

Compile Kotlin và dry-run lớp `LoginSessionTest` đạt. Tập ca gồm 30 mã mặc định và 32 mã khi thêm `manual`, khớp cột A. Quét bí mật đạt với 4 khóa. Chờ bằng chứng nghiệp vụ của lượt code mới.

### Kết quả chạy với cấu hình test ngày 18/12/2026

Trên `bc05594`, lệnh `:tests:test -PincludeTags=TCLOG` chạy 30 ca mặc định. JUnit ghi 30 Fail, 0 Skip trong 1,04 giây. Mỗi ca dừng ở bước kiểm tra kết nối sau ba lần thất bại. Không có kết quả nghiệp vụ. TCLOG_018 và 019 không thuộc lượt mặc định. Secret scan đạt với 4 khóa. [Review lượt 2](REVIEW_TCLOG_LIVE_18.md).
