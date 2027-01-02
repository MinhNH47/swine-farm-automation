# Review WAVE1

Kết luận mới nhất **Đạt review code và kiểm offline** trên `dd8c9249`. Nghiệm thu web QA chờ hợp đồng và fixture được cấp.

Commit kiểm tra `59dfc333` · 01/01/2027 ICT · Kết luận vòng 1 **Cần sửa**

Đọc độc lập A–I ở các dòng 290–291, 355, 531, 589 và 591–593. Đọc lại sau khi nhận commit, nội dung tám dòng khớp lần đầu. Sheet sửa lần cuối ngày 29/12/2026 lúc 15:14 ICT. Mỗi mã có đúng một hàm và tag TC_ID, cùng tiền tố DisplayName. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588)

## Kết quả chạy vòng 1

| TC_ID | Dry-run | Kiểm chặn origin | Web QA |
| --- | --- | --- | --- |
| TCCAM_035 | Phát hiện | Blocked | Chưa chạy |
| TCCAM_036 | Phát hiện | Blocked | Chưa chạy |
| TCPIG_027 | Phát hiện | Blocked | Chưa chạy |
| TCROLE_014 | Phát hiện | Blocked | Chưa chạy |
| TCSEC_006 | Phát hiện | Blocked | Chưa chạy |
| TCSEC_008 | Phát hiện | Blocked | Chưa chạy |
| TCSEC_009 | Phát hiện | Blocked | Chưa chạy |
| TCSEC_010 | Phát hiện | Blocked | Chưa chạy |

Build đạt. 45/45 bài offline thuộc 9 lớp đạt, 0 lỗi, 0 bỏ qua. Dry-run nhận đúng 8 mã. Khi chạy tag `wave1` với `SF_WAVE1_QA_ORIGIN=review-disabled` và `SF_URL=review-disabled`, XML ghi 8 Blocked tại kiểm origin, 0 Pass, 0 Fail, 0 lỗi. Kiểm origin chạy trước kiểm máy chủ và trước khi mở Playwright. `:tests:secretScan` đạt sau build và từng lượt kiểm.

## Lỗi vòng 1

| Mã | Mức | Loại | Vị trí trên `59dfc333` | Mô tả và cách kiểm | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- |
| R1 | Cao | Luồng | `CameraAiShutdownTest.kt:86` | TCCAM_036 mở tab trống và lấy token từ page object dùng tab hiện tại. Đọc localStorage của about:blank làm ca dừng trước khi chọn event. | Giữ token từ tab đã đăng nhập trước khi mở tab mới. Dùng cùng token để đọc metadata bản ghi. |
| R2 | Cao | Logic | `CameraAiShutdownTest.kt:66` | TCCAM_035 chấp nhận mọi Total Cameras lớn hơn 0. Bộ đếm loại sai camera QA ở cả trước và sau vẫn có thể đạt. | Đối chiếu T0 với danh sách camera đầy đủ có mã QA, theo cách đang dùng trong TCWALL_015. |
| R3 | Trung bình | Logic | `EvidenceMediaPage.kt:71` | TCSEC_006 coi ảnh bất kỳ sau điều hướng là file bằng chứng. Khi app đưa về trang đăng nhập có logo CP, ca có thể Fail sai. | Quan sát đúng nguồn media đang kiểm cùng trạng thái phản hồi. |
| R4 | Cao | Luồng và logic | `AuditLogTest.kt:163` | TCSEC_008 dùng API thay thao tác ở cửa sổ tại bước 2–5 và 8. Hợp đồng cấu hình có thể chọn request không thay đổi dữ liệu và chưa buộc kiểm trạng thái riêng từng thao tác. | Dùng Page Object cho các bước UI, kiểm từng thay đổi đã lưu, mỗi phiên đếm có ID riêng và đúng trạng thái, rồi đối chiếu nhật ký. |
| R5 | Cao | Luồng | `AuditLogTest.kt:144` | TCSEC_008 đọc trước khi hoàn nguyên. Nếu GET lỗi sau khi dữ liệu đã đổi, callback có thể kết thúc trước khi gửi yêu cầu khôi phục. | Dùng snapshot ban đầu và cơ chế retry khôi phục hiện có. Kiểm lại trạng thái khi bước chính thất bại. |
| R6 | Trung bình | Logic | `AuditLogTest.kt:207` | TCSEC_008 đợi theo số dòng và đọc trang hiện tại. Dòng cũ hoặc phân trang có thể làm kiểm thất bại khi chưa đọc đủ 20 dòng mới. | Đợi theo thao tác thực tế, đọc đủ phạm vi liên quan của UI và API. |
| R7 | Cao | Logic | `AuditAccessTest.kt:105` | TCSEC_010 chưa xác nhận rõ trường hợp giao diện không có chi tiết. Bộ mã 403/404/405 dùng chung có thể chấp nhận 404 của đường dẫn sai. Phản hồi bất ngờ chặn bước GET kiểm trạng thái. | Khóa theo hợp đồng route, trạng thái và dữ liệu fixture. Nếu phản hồi bất ngờ, dừng gửi lệnh ghi tiếp và đọc lại fixture. |
| R8 | Trung bình | Logic | `AcceptanceDocuments.kt:29` | TCROLE_014 so 12 dòng UI của ma trận với báo cáo, nhưng chưa nối các dòng đó với 12 kỳ vọng dùng khi chạy UI. | Dùng cùng kỳ vọng cho nội dung trong tài liệu và kiểm trực tiếp, hoặc đối chiếu nội dung đã ký với ma trận cố định trước khi mở UI. |

## Phân loại TC lỗi vòng 1

| TC_ID | Phân loại | Ghi chú |
| --- | --- | --- |
| TCCAM_035, TCCAM_036, TCSEC_006, TCSEC_008, TCSEC_010, TCROLE_014 | Lỗi test hoặc thiếu đối chiếu requirement | Chi tiết R1–R8, phát hiện bằng review code. |
| TCPIG_027, TCSEC_009 | Chưa có kết quả sản phẩm | Chờ fixture và hợp đồng. TCPIG_027 cần xác nhận đủ trường nguồn phiên và bố cục mẫu CP. |
| Cả tám mã | Blocked ở lượt kiểm cấu hình | Cố ý đặt origin không hợp lệ để kiểm việc dừng trước truy cập web. |

## Đề xuất cho PLAYBOOK

- Giữ tham chiếu tab đã đăng nhập hoặc đọc token từ đúng phiên trước khi mở tab trống.
- Khi kiểm quyền truy cập bằng chứng, nhận dạng media cụ thể. Kiểm riêng nhánh về trang đăng nhập có ảnh giao diện.

## Việc tiếp theo

Kiểm R1–R8 trên commit tiếp theo. Cấu hình còn chờ gồm tài khoản QA và luồng xác thực chuẩn, hồ sơ đã ký và báo cáo ROLE, camera và phương thức nhận dạng media, mẫu CP và hợp đồng biểu mẫu, schema nhật ký và môi trường cô lập cho thao tác có ghi.

## Vòng 2 · 02/01/2027 ICT

Commit kiểm tra `1d6a39c2` · Kết luận **Cần sửa**

Đọc lại tám dòng A–I. Testcases vẫn khớp vòng 1. Build đạt. 57/57 kiểm offline thuộc 12 lớp đạt, gồm 6 bài mới về tài liệu, media, trang nhật ký và thời gian. Dry-run nhận đúng 8 mã. Lượt kiểm riêng với hai giá trị origin không hợp lệ ghi 8 Blocked trước khi truy cập web, 0 Pass, 0 Fail, 0 lỗi. `:tests:secretScan` đạt sau build và từng lượt kiểm.

| Mục | Kiểm lại trên `1d6a39c2` |
| --- | --- |
| R1 | Token lấy từ phiên đăng nhập trước khi mở tab và dùng lại với API bản ghi. |
| R2 | T0 khớp danh sách camera hoàn chỉnh và có đúng mã fixture. |
| R3 | Quan sát URL của chính media. Hồi quy trên máy cục bộ xác nhận logo trang đăng nhập không bị tính là media. |
| R4 | Các thao tác ở bước 2–5 và 8 chạy qua Page Object trong hai phiên đăng nhập. API đối chiếu sau khi lưu. Kiểm riêng hai ID phiên, tự lưu và Cancelled. |
| R5 | Snapshot có trước thay đổi. Callback thử lại và quan sát cửa sổ cập nhật muộn theo cơ chế dùng chung. Cần API dọn QA được dev xác nhận để kiểm thực tế. |
| R6 | UI và API đọc trang trong cửa sổ của lượt, đợi đủ thao tác mới, so trùng ID và chuẩn hóa mốc theo độ chính xác UI. Template phân trang có khóa riêng, giữ cấu hình GET của 009/010. |
| R7 | Kiểm sự hiện diện của chi tiết theo cấu hình, xác nhận payload thay một trường thật, dùng mã từ chối từng nhóm và luôn đọc lại nếu một request thử ghi thất bại. |
| R8 | Kỳ vọng của 12 dòng dùng chung cho tài liệu và phần kiểm UI. Hồi quy xác nhận hai tài liệu cùng ghi sai quyền vẫn bị từ chối. |

### Phát hiện mới

| Mã | Mức | Loại | Vị trí trên `1d6a39c2` | Mô tả | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- |
| R9 | Trung bình | Luồng | `PigConfirmationLiveTest.kt:100` | TCPIG_027 yêu cầu đọc đủ 12 trường nguồn ở cả P1, P3 và P4. Các phiên hợp lệ có thể thiếu trường chỉ có ở P2, chẳng hạn lý do chênh lệch. | Xác minh mã lô và trạng thái cả bốn phiên, lấy đủ 12 trường ở P2. |
| R10 | Cao | Logic | `RoleAcceptanceTest.kt:141` | TCROLE_014 kiểm nút đăng ký FaceID khi form trống. TCFACE_022 yêu cầu nút khóa trong trạng thái này. Ca phân quyền có thể Fail dù nhóm được phép đăng ký khi form hợp lệ. | Chuẩn bị form hợp lệ và ảnh QA được cấp, kiểm nút rồi rời trang mà không lưu. |
| R11 | Trung bình | Luồng | `AuditAccessTest.kt:108` | TCSEC_009 lấy token sau khi mở URL bị từ chối. Chuyển hướng về trang đăng nhập có thể xóa localStorage và làm ca dừng trước kiểm quyền API. | Lấy token ngay khi từng phiên đăng nhập thành công, trước bước mở URL. |

## Vòng 3 · 02/01/2027 ICT

Commit kiểm tra `dd8c9249` · Kết luận **Đạt review code và kiểm offline**

| Mục | Kiểm lại trên `dd8c9249` |
| --- | --- |
| R9 | TCPIG_027 xác minh mã lô, trạng thái và tình trạng biểu mẫu của bốn phiên. Chỉ P2 cần đủ 12 trường nguồn. |
| R10 | TCROLE_014 dùng dữ liệu hợp lệ và ảnh QA đã cấp để kiểm nút FaceID, rồi rời tab. Page Object giới hạn request trong lúc chuẩn bị theo hợp đồng endpoint xác thực ảnh đã được dev xác nhận. |
| R11 | TCSEC_009 giữ token từng nhóm ngay sau đăng nhập và dùng token đó cho GET quyền đọc sau bước kiểm UI. |

- Build đạt. 73/73 kiểm offline trong 13 lớp đạt, gồm hồi quy Wave 1, kiểm trang và dữ liệu hồ sơ FaceID, quyền, camera và nhật ký. XML ghi 0 lỗi, 0 bỏ qua.
- Dry-run phát hiện đúng 8 mã. Lượt đặt hai giá trị origin không hợp lệ có 8 Blocked tại kiểm origin, 0 Pass, 0 Fail, 0 lỗi. Test dừng trước khi kiểm máy chủ và mở trình duyệt cho tám ca này.
- `:tests:secretScan` đạt trên code đã review.
- Cấu hình và nghiệm thu web đang chờ tài liệu hợp đồng cùng fixture QA của dev. Các khóa và điều kiện cần điền nằm trong [bàn giao WAVE1](WAVE1.md). Lượt review chỉ xác nhận code, hành vi offline và điều kiện dừng trước truy cập web.
