# Review TCLOG theo Testcases live ngày 18/12/2026

Commit code `4bad77e` trên nhánh `fix/tclog-live`. **Kết luận Cần sửa** đối với toàn bộ phạm vi TCLOG. Các thay đổi được giao cho 019, 024, 031 và thông báo chuyển hướng đạt đối chiếu tĩnh. Các lệch luồng và phần kiểm chưa đủ được ghi ở dưới.

## Nguồn và cách kiểm

Đọc độc lập cột A, xác nhận header ở A28 và TCLOG_001–032 ở A40:A71. Đọc A40:I71 và đối chiếu Steps, Expected, Data input với mã. Có 32/32 mã khớp tên hàm, tag TC_ID, loại ca, hệ điều hành và tiền tố DisplayName. Thiếu 0, dư 0, trùng 0. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A40:I71)

## Kết quả kiểm chứng

| Lệnh hoặc phạm vi | Kết quả |
|---|---|
| `:tests:compileTestKotlin` | Đạt. |
| Dry-run lớp `LoginSessionTest` với tag `TCLOG` | Đủ 30 mã, 30 skip mô phỏng. Hai ca manual được loại khỏi lượt mặc định. |
| Dry-run lớp `LoginSessionTest` với tag `TCLOG,manual` | Đủ 32 mã, 32 skip mô phỏng. |
| `:tests:secretScan` trên ứng viên | Đạt với 4 khóa sau mỗi dry-run và ở lượt quét chạy riêng. |
| Kết quả nghiệp vụ trên web test | Chưa chạy ở lượt review này. Dry-run xác nhận danh sách test, các kết quả skip trong XML là mô phỏng. |

Gradle 9.3.0 chạy offline trong worktree review riêng. Tắt trace và video cho lượt kiểm.

## Kiểm các thay đổi

| Hạng mục | Kết quả đối chiếu |
|---|---|
| TCLOG_019 · H58:I58 bước 7, 9, 11 | Tính 10 giây từ khi quay lại tab A. Gắn watcher trước khi F5 tab B. Bước 11 tính 10 giây từ lúc submit và kiểm đích `/events`, chuông, form và phiên mới. |
| TCLOG_024 · H63:I63 bước 4–6 | Kích hoạt tab 1, 2, 3 trước các thao tác tương ứng. Recorder gắn ở tab 2 trước khi mở AI Events và kiểm request mới từ mốc chuyển sang tab 2. Các mốc về `/login` lần lượt là 10, 5 và 10 giây. |
| TCLOG_031 · G70:I70 bước 2, 7 | So nguyên văn giá trị có hai khoảng trắng mỗi đầu và kiểm không có lỗi riêng ở Username. Đo hạn 10 giây từ khi bấm logout, sau đó kiểm đã xóa khóa `cpf_token`. |
| Bảo mật thông báo lỗi | Đích điều hướng lấy từ hằng đường dẫn của test. Message chỉ ghi các cờ liên quan form, token và đường dẫn hiện tại có phải `/login`. |
| Tổ chức mã | Dùng chung helper đăng nhập, logout và các API chuyển tab, quan sát mạng đang có. Diff Kotlin chỉ ở `LoginSessionTest.kt`. |

## Lệch và giới hạn còn mở

| TC_ID | Ô nguồn | Phân loại | Điểm còn thiếu |
|---|---|---|---|
| 009, 011 | H48, H50 | Lệch luồng automation | Các lần nhập sau mở lại `/login` và nhập lại Username. Sheet đổi riêng Password trên cùng form. |
| 012–014 | H51:H53 | Lệch luồng automation | `rejectUsername` mở lại form và điền cả hai ô cho mỗi biến thể. Sheet giữ Password và đổi Username trên cùng form. Giữ kiểm đúng một POST ở các biên hợp lệ khi thay luồng. |
| 016 | H55 bước 5–6 | Lệch luồng automation | Nhánh Username toàn khoảng trắng mở lại trang, trong khi sheet thực hiện tiếp trên form sau lần từ chối đầu. Cần xác nhận dấu hiệu của lần submit mới khi hai nhánh cùng có thể hiện lại một thông báo. |
| 019 | I58 bước 7, 12 | Thiếu bằng chứng nghiệp vụ | Bước 7 kiểm sidebar và chuông đã ẩn, chưa xác nhận riêng bảng sự kiện hoặc số liệu Dashboard sau khi về `/login`. Ca vẫn chạy riêng sau khi dev xác nhận TTL, và bước 12 cần dev xác nhận hoàn nguyên. |
| 025 | I64 bước 6, 9 | Giới hạn độ phủ | HTTPS cần kiểm trên đích HTTPS. Cờ Console hiện dò giá trị mật khẩu, nên chưa xác nhận được trường hợp body đăng nhập được in với giá trị đã che. |
| 026 | H65:I65 | Partial · R2 | Giữ kết quả từng nhánh đã triển khai. Bước 2–5 và Request 1–2 còn thiếu phạm vi. |
| 032 | F71, H71:I71 | Partial theo sheet | Automation kiểm bước 7 sau khi tạo phiên và logout. Bước 1–6 của Chrome Password Manager cần bằng chứng kiểm tay. |

Lưu kết quả nghiệp vụ riêng cho từng đích khi có lượt chạy. Khi đối chiếu lại các ca nhập liên tiếp, kiểm tín hiệu của lần submit mới để tránh dùng trạng thái lỗi của lần trước, kể cả với biến thể có thể bị chặn trước khi gửi POST.

## Lượt 2 · `bc05594` · 18/12/2026 14:41 ICT

**Đạt đối với phần sửa trong lượt này.** Quy tắc báo Fail sau ba lượt kiểm kết nối đã có bằng chứng offline. Phạm vi TCLOG đầy đủ vẫn còn các bước partial và chưa có kết quả nghiệp vụ mới trên cấu hình máy chủ hiện tại.

### Kết quả kiểm chứng

Đọc lại Testcases A28:A72 và A40:I71. Header ở dòng 28, nội dung A–I khớp lượt review trước. Đủ 32 mã khớp tên hàm, tag TC_ID, loại ca, hệ điều hành và tiền tố DisplayName. Thiếu 0, dư 0, trùng 0. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A40:I71)

| Phạm vi | Kết quả |
|---|---|
| `:core:test` và `:tests:compileTestKotlin` | 3/3 ServerCheckTest Pass, gồm dừng khi có phản hồi, thất bại sau ba lần và hủy probe quá hạn. Compile đạt. |
| Dry-run lớp `LoginSessionTest` gồm tag `manual` | Đúng 32 mã, 32 skip mô phỏng. |
| Lượt review với đích offline | TCLOG_017 và TCLOG_018 đều Fail sau đúng ba lượt thăm dò, chưa mở Playwright hay chạy nghiệp vụ. |
| Quét mật khẩu | Secret scan đạt với 4 khóa sau dry-run và lượt offline. |
| Lượt code với cấu hình hiện tại | 30 Fail, 0 Skip. Cả 30 ca mặc định dừng ở kiểm kết nối sau ba lần. Hai ca manual nằm ngoài lượt mặc định. Secret scan đạt. |

### Đối chiếu code

| Phạm vi | Kết quả đối chiếu |
|---|---|
| Guard dùng chung | `BaseTest.startSession` kiểm kết nối trước khi mở Playwright và trước bước nghiệp vụ. Mỗi ca tự kiểm tối đa ba lượt, mỗi lượt giới hạn 2 giây. HEAD không gửi thông tin đăng nhập. Phản hồi HTTP kết thúc tiền kiểm để test giữ kiểm tra mã trạng thái. Lỗi bắt tay TLS được chuyển cho phần kiểm chứng chỉ của test. TCINS kiểm theo origin đã chọn. |
| TCLOG_009, 011–014, 016 | Giữ cùng form khi thay dữ liệu. Khi lỗi cũ còn hiện, dùng response 4xx của request bắt đầu trong lượt submit hiện tại hoặc thay đổi của dòng lỗi. Các biên phải POST vẫn kiểm số POST và phản hồi. |
| TCLOG_018–019 | Dùng hạn 10 giây cho điều hướng ở các mốc kiểm. TCLOG_019 kiểm bảng Events và số liệu Dashboard đã ẩn ở tab A sau khi hết phiên. Chạy thực tế hai ca vẫn cần điều kiện manual và xác nhận TTL. |
| TCLOG_021, 023 | Kiểm thứ tự chuyển trong cùng tab rồi mở tab mới, đối chiếu thẻ ở cả hai tab. Kiểm mốc điều hướng/logout của 023 và các đường dẫn đã đi qua sau lần đăng nhập lại. |
| TCLOG_025 | Kiểm thêm cấu trúc body đăng nhập trong Console đã che giá trị và dữ liệu mật khẩu trong response header. Bằng chứng trên đích HTTPS vẫn cần lượt chạy riêng. |

TCLOG_026 tiếp tục `partial` ở bước 2–5 và Request 1–2. TCLOG_032 tiếp tục `partial`, automation kiểm bước 7 và Chrome Password Manager ở bước 1–6 kiểm tay. Những ca Fail ở guard chưa xác nhận hành vi UI/API của kịch bản.
