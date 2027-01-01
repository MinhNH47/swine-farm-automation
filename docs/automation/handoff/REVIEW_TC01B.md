# Review TC01B

Lượt 1 · Commit `ce90a1f671ac583b44a5d68f33312821354e0ff2` · 01/01/2027 · **Cần sửa** TCROLE_014.

Đọc độc lập Testcases live tại `A40:I43`, `A70:I73`, `A290:I291`, `A355:I355`, `A587:I587`, `A589:I593`. Cột A tại 562–567 còn TCCOMPAT_001–006 và dòng 568 là TCPERF_001. Sheet báo lần sửa gần nhất 29/12/2026 lúc 15:14 ICT. Kiểm trên worktree `review/ins-log-cam-role-sec-0101`. Tên hàm, tiền tố DisplayName, tag mã và Scenario Type khớp 17 mã mới, không thiếu, dư hoặc trùng. Sáu mã TCCOMPAT giữ lại có đúng tên hàm, tiền tố và tag mã.

## Kết quả chạy

| Kiểm | Lượt 1 | Ghi chú |
|---|---|---|
| Build | Đạt | `build -x test` |
| Offline trọng tâm | 43/43 đạt | Tám lớp theo TC01B, 0 lỗi và 0 bỏ qua. |
| Dry-run | Thu đúng 23 mã | Gồm 17 mã mới và TCCOMPAT_001–006, không còn 007/008. |
| `git diff --check` và `:tests:secretScan` | Đạt | Quét 4 khóa trên worktree review. |
| Chạy nghiệp vụ | Chưa chạy | Chờ minh chứng, tài khoản, hợp đồng và môi trường nghiệm thu. |

## Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Luồng | `RoleAcceptanceTest.kt:92`, `:99`, `:110` | TCROLE_014 lấy token của System Admin, đăng xuất trước khi mở phiên Farm Manager, rồi dùng lại token cũ ở bước 10. TCLOG_022 xác định đăng xuất thu hồi token trên server và API trả 401. | Đối chiếu tĩnh với `LoginSessionTest.kt:773`–`:785`. Nếu logout hoạt động đúng, token bước 10 không còn dùng được và ca báo lỗi sai. | Lấy dữ liệu API khi phiên System Admin còn hiệu lực. Đối chiếu ma trận ở bước 10 và ghi rõ thời điểm thu chứng cứ để vẫn giữ mỗi nhóm một lần đăng nhập. |

## Phân loại TC lỗi

| Module | Kết luận code và offline | Điều kiện xác minh nghiệp vụ |
|---|---|---|
| TCINS | Đạt | Hai mạng trại, mốc ngắt Internet, vận hành thiết bị và hồ sơ bàn giao. Các thao tác thủ công cần biên bản theo lần chạy. |
| TCLOG | Đạt | Màn MFA, mã hợp lệ do chủ tài khoản tự nhập, kết quả API đã lọc, mạng LAN cô lập. TCLOG_030 thuộc nhóm mặc định. |
| TCCAM | Đạt | Hai camera QA riêng, bản ghi và event đúng camera. Test giữ và khôi phục tập service của camera. |
| TCROLE | Cần sửa | R1 dùng token đã thu hồi. Cần báo cáo ma trận ký và dữ liệu UI/API đúng quyền cho lượt nghiệp vụ. |
| TCSEC | Đạt cho phần kiểm phòng thủ và hồ sơ offline | TCSEC_004 **Blocked** ở yêu cầu tác động chuỗi gốc. TCSEC_006/007 đối chứng biên nhận và báo cáo đã cấp. TCSEC_008/010 đối chiếu nhật ký và biên nhận; TCSEC_009 gọi hợp đồng đọc được dev cấp khi chạy nghiệp vụ. |
| TCCOMPAT | Đạt phần bỏ mã | Đã bỏ 007/008 và nhánh mobile chỉ có hai ca đó dùng. Sáu mã Windows còn được phát hiện. |

## Đề xuất thêm vào PLAYBOOK

Khi một kịch bản thu chứng cứ API qua token dùng một lần đăng nhập, thu chứng cứ trước khi thực hiện thao tác kết thúc phiên.

## Việc tiếp theo cho agent code

Sửa R1 rồi chuyển hash để kiểm lại độc lập.

## Lượt 2 · 01/01/2027

Commit `188336aa5a0ea6b2fcd07a5eba08e9071e703d66` · R1 đã sửa. Còn R2 về đọc tệp UTF-8.

Bước 10 dùng dữ liệu API lấy sau khi đã xem các điều khiển Admin ở bước 3, lúc phiên System Admin còn hiệu lực. Thứ tự đăng nhập vẫn theo bốn nhóm và mỗi nhóm một lần. Code xác nhận đăng xuất đã xóa token ở trình duyệt và giải quyết ma trận ở bước 10 mà không sử dụng lại token cũ. Build, 8/8 bài offline về quyền và dry-run 23/23 mã đạt.

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R2 | Thấp | Chạy | `HandoverEvidence.kt:91` | Biên nhận UTF-8 có BOM hợp lệ bị từ chối tại khóa đầu tệp. | Kiểm offline TCSEC_004 với biên nhận tổng hợp sinh bằng PowerShell Windows. Tệp có BOM lỗi ở dòng 1. Cùng nội dung không BOM chạy đến chốt Blocked ở bước 3. | Bỏ một BOM ở đầu tệp trước khi phân tích dòng. BOM xuất hiện trong khóa giữa tệp vẫn bị từ chối. |

## Lượt 3 · 01/01/2027

Commit `d4e54b07aba00a43481924a3cd6901905307307d` · **Đạt cho tích hợp ở mức code và offline**.

R1 và R2 đã đóng. Bộ đọc nhận tệp UTF-8 có hoặc không có BOM. Kiểm hồi quy xác nhận BOM đầu tệp hợp lệ và BOM trong khóa giữa tệp vẫn bị từ chối.

| Kiểm | Kết quả |
|---|---|
| Build, `git diff --check`, `:tests:secretScan` | Đạt trên hash cuối, quét 4 khóa. |
| Offline trọng tâm | 47/47 bài qua 9 lớp, 0 lỗi và 0 bỏ qua. |
| TCSEC_004 với biên nhận giả lập có BOM | JUnit báo `TestAbortedException` ở bước 3 sau khi đọc tệp và kiểm chuỗi trơ. Ca giữ trạng thái **Blocked** cho yêu cầu tác động của chuỗi gốc. |
| Dry-run | Thu đúng 23 mã. Có 17 mã nhóm B và TCCOMPAT_001–006. |
| Chạy nghiệp vụ | Chưa chạy web hoặc thiết bị tại trại. |

| Module | Kết luận | Phần cần xác minh tại lượt nghiệm thu |
|---|---|---|
| TCINS | Đạt | Mạng trại, thiết bị và hồ sơ bàn giao theo TC01B. |
| TCLOG | Đạt | Hợp đồng MFA và lượt LAN do chủ tài khoản, IT trại thực hiện. |
| TCCAM | Đạt | Camera QA cô lập, sự kiện và bản ghi theo fixture. |
| TCROLE | Đạt | Ma trận đã ký. Request phần bước 10 được lấy trong phiên Admin sau bước 3, kết quả được đối chiếu ở bước 10. |
| TCSEC | Đạt trong phạm vi phòng thủ và hồ sơ offline | TCSEC_004 còn **Blocked** ở phần tác động của chuỗi gốc. Các ca cần biên bản đã lọc, báo cáo hoặc hợp đồng nhật ký theo TC01B. |
| TCCOMPAT | Đạt phần bỏ mã | Hai mã mobile 007/008 đã bỏ. Sáu mã Windows còn được phát hiện. |
