# Review TC01A

Lượt 1 · Commit `4a942f6a66a83b18ad99646eda16d9c19e6e5669` · 01/01/2027 · **Cần sửa**.

Đọc độc lập Testcases live tại các vùng `A577:I583`, `A530:I536`, `A183:I183`, `A402:I403`. Sheet báo lần sửa gần nhất 29/12/2026 lúc 15:14 ICT. Kiểm 17 mã trên worktree `review/acc-pig-dash-face-0101`. Tên hàm, tiền tố DisplayName, tag mã, Scenario Type khớp đủ 17 mã. Phạm vi chạy kiểm là mã nguồn và bộ kiểm offline.

## Kết quả chạy

| Kiểm | Lượt 1 | Ghi chú |
|---|---|---|
| Build | Đạt | `build -x test` |
| Offline trọng tâm | 79/79 đạt | 9 lớp theo TC01A. 0 lỗi, 0 bỏ qua. |
| Dry-run | Thu đủ 17/17 mã | 16 mã manual, TCPIG_031 trong mặc định. |
| `git diff --check` và `:tests:secretScan` | Đạt | Quét 4 khóa trên worktree review. |
| Chạy nghiệp vụ | Chưa chạy | Cần dữ liệu nghiệm thu và lịch phối hợp tại trại. |

## Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Logic | `AccuracyAcceptanceTest.kt:79` | TCACC_002 loại lượt không kết luận khỏi mẫu bằng `concluded`, trong khi G578 lấy tỉ lệ theo tổng lượt đã lên kế hoạch. | Đối chiếu tĩnh. Bổ sung lượt kết luận để bù lượt Unknown thì test vẫn có thể đủ số mẫu. | Buộc cỡ mẫu gốc và xử lý lượt không kết luận theo Expected. |
| R2 | Cao | Logic | `AccuracyAcceptanceTest.kt:114` | TCACC_003 chỉ kiểm có hoặc không có event trên các lượt đúng. Có thể bỏ sót event sai của người đã đăng ký ở lượt thử khác. | Đối chiếu tĩnh. Một lượt Approved đúng, một lượt sai phát event của cùng người vẫn có thể đạt. | Đối chiếu event với toàn bộ các lượt thuộc bước 4. |
| R3 | Trung bình | Luồng | `DashboardBiosecurityTest.kt:125` | TCDASH_040 có thể chuyển sang reload ngay khi box về 0 sau nửa đêm. H183 yêu cầu để trang mở tới 00:01 trước khi reload. | Đối chiếu tĩnh. Box về 0 lúc 00:00 thì điều kiện đợi lập tức đạt. | Giữ cùng document tới mốc 00:01 và kiểm giá trị trước khi reload. |
| R4 | Trung bình | Logic | `FaceEdgePassTest.kt:138` | Bước mở chứng cứ yêu cầu ảnh. Helper chung coi metadata video tải được là đủ. | Đối chiếu tĩnh. Hộp của đúng dòng chỉ có video là có thể đạt. | Kiểm ảnh hiển thị và đã giải mã trong hộp của đúng dòng. |
| R5 | Cao | Luồng | `PigFieldSessionTest.kt:184`, `:190` | UI Start và POST ở nhánh Offline có thể tạo phiên khi có lỗi sản phẩm. Attempt hoàn nguyên chỉ đăng ký ở bước 7, sau hai thao tác. | Đối chiếu tĩnh. API tạo phiên thay vì từ chối thì ca dừng sau khi thiết bị nối lại, bỏ sót phiên thử. | Đăng ký Attempt trước thao tác âm và kết thúc Attempt nếu đã xác minh không có phiên. |

## Phân loại TC lỗi

| Module | Mã liên quan | Review | Lý do |
|---|---|---|---|
| TCACC | TCACC_002, TCACC_003 | Cần sửa | Logic lấy mẫu và đối chiếu event, R1 và R2. |
| TCPIG | TCPIG_032 | Cần sửa | Hoàn nguyên khi sản phẩm xử lý sai, R5. |
| TCDASH | TCDASH_040 | Cần sửa | Giữ nguyên trang đến mốc 00:01, R3. |
| TCFACE | TCFACE_047, TCFACE_048 | Cần sửa | Checkpoint bằng chứng phải xác minh ảnh, R4. |

## Đề xuất thêm vào PLAYBOOK

Đăng ký hoàn nguyên trước thao tác ghi trong ca từ chối. Khi bước kiểm âm chứng minh không có thay đổi, đánh dấu hoàn tất lượt thử trước khi chuyển sang đối chứng dương.

## Việc tiếp theo cho agent code

Sửa R1–R5 và chuyển commit mới để kiểm lại độc lập.

## Lượt 2 · 01/01/2027

Commit `b05f9c08308f96391f086b2d13e09350b97e6203` · **Cần sửa vế còn lại của R2**.

| Kiểm | Kết quả |
|---|---|
| Build, `git diff --check`, `:tests:secretScan` | Đạt, quét 4 khóa |
| Offline trọng tâm | 58/58 đạt, 0 lỗi và 0 bỏ qua. Gồm kiểm ảnh tải được, ảnh hỏng và đường khôi phục camera. |

| Mục | Kết luận | Bằng chứng |
|---|---|---|
| R1 | Đã sửa | Dùng toàn bộ lượt đã lên kế hoạch của hai nhóm và chặn lượt thiếu quyết định thay vì loại khỏi mẫu. |
| R2 | Sửa một phần | Đã kiểm không có AI event cho người đã đăng ký ở mọi lượt. Kiểm Critical và ảnh cho người lạ còn nằm trong nhóm lượt nhận dạng đúng. I579 bước 4 cần đối chiếu với mọi lượt lạ hợp lệ có record. |
| R3 | Đã sửa | Giữ cùng document đến 00:01, kiểm box về 0 và giữ 0, rồi mới reload. |
| R4 | Đã sửa | Helper chuyên ảnh yêu cầu phần tử thấy được và có kích thước ảnh tự nhiên. Bài offline có ảnh hợp lệ và ảnh hỏng. |
| R5 | Đã sửa | Tạo Attempt trước ngắt camera, kết thúc sau khi API xác nhận không có phiên. Khi bước kiểm âm lỗi, teardown còn nhận diện được phiên của lượt thử để dọn hoặc bàn giao. |
| TCACC_005 | Đạt phần cập nhật | Đếm dòng nguồn từ Counting History và vẫn kiểm mã lô theo đúng mã chạy. |

## Lượt 3 · 01/01/2027

Commit `a1914d22694eed25beb738f4dc4e25b368da3aaa` · **Đạt cho tích hợp ở mức code và offline**.

R2 đã đóng. Với mỗi người phải có ít nhất một nhận dạng đúng. Tách riêng phép kiểm Critical, mã event riêng và ảnh cho mọi lượt lạ hợp lệ đã được AI ghi nhận, kể cả lượt gán sai. Kiểm âm xác nhận phát hiện thiếu mã event, trùng mã, sai mức và thiếu ảnh. Lượt bị bỏ sót hoặc không rõ mặt theo điều kiện mẫu được xử lý riêng.

| Module | Kết luận | Phạm vi cần xác minh khi chạy nghiệp vụ |
|---|---|---|
| TCACC | Đạt | Bộ mẫu dev/CP ở hai trại, nguồn quan sát sản phẩm, thiết bị và lịch nghiệm thu. |
| TCPIG | Đạt | Camera QA, cấu hình mốc tự dừng, endpoint và nhãn biểu mẫu, xác nhận tại trại và PDF thực. |
| TCDASH | Đạt | Nguồn lượt xe cô lập, broker MQTT, contract Dashboard và quan sát qua 00:01 ICT. |
| TCFACE | Đạt | Hai hồ sơ và camera riêng; cửa cổng và ngưỡng khoảng cách do dev xác nhận. |

Build, `git diff --check` và `:tests:secretScan` đạt trên hash cuối. Lớp offline thay đổi đạt 6/6, gồm ca âm mới cho R2. Dry-run thu 17/17 mã, khớp manifest lượt 1. Các lượt offline có phạm vi giao nhau. Chưa chạy web hoặc xác nhận kết quả sản phẩm từ dữ liệu hiện trường.
