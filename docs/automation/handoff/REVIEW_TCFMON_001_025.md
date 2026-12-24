# Review TCFMON_001–025
Commit 62827c80b3106c9d494abe3641e65a58c205fd51 · nền 1ffaa52 · 24/12/2026 · **Cần sửa**

## Kết quả chạy

Đọc độc lập Testcases A28, A421:A447 và A422:I446, Review UI v2 tab 01, 02, 03 (437–472), 05 và 06 từ 188. So tên hàm, tag mã và loại, tiền tố DisplayName, XML Gradle với 25 mã live. Không thiếu, dư, trùng hay bị lọc. Đủ 15 HappyCase, 3 AccuracyAcceptanceCase, 3 E2ECase, 2 EdgeCase, 2 SecurityPermissionCase.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCFMON_001–025 | Dry-run nhóm 28 | Dry-run toàn bộ 445 | — | Cả hai có 25 mã, không chạy QA |
| MonitoringOfflineTest | 3/3 đạt | — | — | Nửa đêm VN, cùng giây, hơn 100 lượt, cửa sổ đầy, sai service, thiếu trường, vùng rỗng |

git diff --check, :tests:compileTestKotlin, :tests:secretScan đạt. Các lượt dry-run đều thành công. Không mở camera hay ghi dữ liệu. Client tách Monitoring, không gửi request ghi. Tắt captureSessionArtifacts, không thấy đưa dữ liệu người vào assertion mới. Không có bằng chứng hoàn nguyên trên QA.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện bằng lập luận | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Logic | RecognitionTest.kt:58–80 | 019, 008, 014 có thể nhận dòng cũ trong 5 giây | Dòng cũ cùng tên và loại đứng đầu. Box và badge tăng ở giây 2, dòng mới tới giây 7 trước xác nhận. seen vẫn là giây 2 | Lưu thời điểm theo khóa đủ giờ, người, loại và camera khi có. Chỉ nhận mẫu khớp API mới trong hạn |
| R2 | Trung bình | Luồng | RecognitionTest.kt:132–144 | 014 đọc mốc UI sau phát yêu cầu | Người vào ngay khi nhận yêu cầu | Lấy mốc trước checkpoint và kiểm liên tục tới trước bước 4 |
| R3 | Trung bình | Logic | AccessLogTest.kt:109 | 018 dùng số dòng đang hiện như tổng | Camera có hơn 100 lượt, bảng giới hạn 100 | Kiểm đủ dữ liệu trước khi so hoặc Blocked nếu chưa có phân trang |
| R4 | Trung bình | Logic | ActiveZoneTest.kt:79–91 | 010 chưa chứng minh Save mờ và hai cạnh nối thay đổi | Nút khóa nhưng đậm, chỉ một đỉnh sai thay đổi | Đo dimmed và so tọa độ đa giác trước sau hoặc hạ partial |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review | Lý do |
|---|---|---|---|
| 001–003, 009, 016 | Đủ khi có fixture | Chưa chạy | Cần DOM, schema và dữ liệu chuẩn |
| 010, 019 | Đủ khi có fixture | Lỗi test | R4, R1 |
| 008, 014, 018 | Partial | Lỗi test và thiếu đối chứng | R1–R3, ảnh, khung xử lý và lọc ngày |
| 004–007, 011–013, 015, 017, 020–025 | Partial | Đồng ý giới hạn | Đối chứng camera, Start/Stop, lưu và phục hồi, quyền 403, hồ sơ, ảnh, phân trang, lưu trữ, thiết bị thật |

Đã so E–I với phạm vi từng mã ở mẫu A. Không quy lỗi sản phẩm khi chưa chạy. 005 chưa đóng tab hay thử Stop, 012 chưa chứng minh hiệu lực ngay sau lưu, 014 chưa có nguồn đếm khung. 015 và 023 chưa có bằng chứng 403. 022 cần đối chứng lịch sử từng lượt và ảnh.

## Đề xuất thêm vào PLAYBOOK

Gắn mốc quan sát UI với khóa lượt. Không dùng riêng tên người và mức tăng box để đo thời hạn.

## Việc tiếp theo cho ChatGPT

Sửa R1–R4 rồi chuyển hash mới để kiểm lại offline.
