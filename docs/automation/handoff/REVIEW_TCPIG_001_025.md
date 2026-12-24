# Review TCPIG_001_025

Commit 88b9af7 · Nền 7041940 · 24/12/2026 · Kết luận **Cần sửa**

Đọc độc lập [Testcases A499:I523](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A499:I523), cột A header 28, biên TCVEH_052 và TCPPE_001. Review UI v2 tab 01, 02, 03 dòng 589–641, 05 dòng 71–81, 120–121, 160–161, 174–175 và 06 từ 188. SRS 3.1.1, M04, M08 và nghiệm thu 4 × 100. Giữ Expected theo sheet tại Q14, Q40, Q41. Không chạy QA.

## Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCPIG_001–025 | dry-run 25 | — | — | Hàm, tag ID, tag cột C và tiền tố DisplayName khớp live. Tag TCPIG kế thừa. Thiếu, dư, trùng, lọc đều 0. |
| PigHistorySpecTest, TableFileTest | 7 đạt | — | — | Qua nửa đêm, ba dấu, cùng lô, chưa lưu, ngưỡng 2%, schema và tệp |
| DashboardPigTest | dry-run 5 | — | — | Giữ API cũ và rows() |
| Toàn bộ | dry-run 385 | — | — | Riêng tests.pig có 29 gồm 4 offline |

Worktree SF24pig-review. git diff --check, :tests:compileTestKotlin, :tests:test --tests "*PigHistorySpecTest" --tests "*TableFileTest", :tests:test --test-dry-run theo ba phạm vi prompt và :tests:secretScan đạt. Tắt trace, ảnh và video. Không tạo phiên, không có dữ liệu cần dọn.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả và tái hiện tĩnh | Đề xuất sửa |
|---|---|---|---|---|---|
| R1 | Cao | Luồng | PigSessionSupport.kt:143 | 006 lỗi khi ở tab 2, 022 lỗi ở History. Vòng dọn dùng tab hiện tại nên bỏ sót phiên tab 1. | Ghi tab cho mỗi lần tạo, về đúng tab và Section, đối chiếu ID trước khi hủy và đọc lại API. |
| R2 | Cao | Logic | PigHistorySpec.kt:24 | stopTime là số, object hoặc chuỗi rỗng bị đọc thành null với saved=false. | Chỉ nhận JSON null khi đang chạy, bổ sung test. |
| R3 | Cao | Logic | PigCountingPage.kt:52, PigSessionTest.kt:96 | 006 nhận 1,5 thành 15 và trừ mốc đầu bất kỳ, số cuối sai vẫn có thể đạt. | Xác thực số nguyên, yêu cầu mốc 0, so số cuối với mẫu độc lập. |
| R4 | Cao | Logic | PigLiveHistoryTest.kt:43 | 022 ô rỗng vẫn khác dấu gạch và đạt. Đọc UI lần đầu sau API. | So giờ dừng với API, theo dõi trước Start hoặc ghi partial. |
| R5 | Cao | Logic | PigHistoryTest.kt:100 | 019 chỉ có phiên đang chạy hôm nay vẫn có thể đạt. Không kiểm hai camera và hai lô theo F. | Kiểm fixture Inbound Matched, Outbound Discrepancy đã lưu. Chặn nếu chưa đọc đủ trang. |
| R6 | Cao | Luồng | PigSetupTest.kt:121 | 011 không xác minh camera rảnh trước Reset. | Loại phiên ngoài phạm vi trước khi nhập và trước Reset. |
| R7 | Trung bình | Logic | PigSessionTest.kt:184 | 009 Matched có Low trên API nhưng không hiện trên UI bị đánh Fail. | Đối chiếu danh sách UI hoặc chặn bước chưa kiểm được. |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review | Lý do |
|---|---|---|---|
| 001–003 | partial | partial | Còn hình icon, số box/tab, hai bộ dữ liệu rỗng và đủ, PPE và viền |
| 004–005 | partial | partial | Chưa theo dõi request lỗi, lớp AI, ROI và dòng dự kiến |
| 006 | đủ code | lỗi test | R1–R3 |
| 007–010 | partial | partial, lỗi test 009 | Thiếu nhãn sau Stop, nội dung và style hộp, tóm tắt, API ghi chú, R7 |
| 011 | đủ code | lỗi test | R6 |
| 012 | đủ code | chưa chạy | F5, rời trang, đăng nhập và đối chiếu phiên. R1–R2 áp dụng cho helper chung |
| 013 | partial | partial | Cần đo từ lúc mất mạng, quan sát đủ 40 giây và UI sự kiện |
| 014–015 | partial | partial | Thiếu neo, 3 khung, khóa khi chạy, lưu và phục hồi bằng API. Không lưu khi chưa đủ hợp đồng |
| 016 | partial | partial | Thiếu thử bấm, phiên Admin đang chạy và POST 403 |
| 017–018 | partial | partial | Còn bộ lọc và hình icon |
| 019 | đủ code | lỗi test | R5 |
| 020–021 | partial | partial | Thiếu đối chứng nội dung video, kiểm thao tác Play thật và hai lượt xuất |
| 022 | đủ code | lỗi test | R1, R4 |
| 023 | partial | partial | Thiếu bấm và hai API 403 |
| 024–025 | partial | partial | Xoay viewport và cuộn lập trình chưa chứng minh thao tác thực |

## Đề xuất thêm vào PLAYBOOK

Gắn tab với phiên ngay từ lúc đăng ký dọn. Chỉ JSON null là mốc chưa dừng khi hợp đồng quy định như vậy.

## Việc tiếp theo cho ChatGPT

Sửa R1–R7 và gửi hash mới. Các ca partial tiếp tục Blocked khi thiếu fixture hoặc hợp đồng. Chưa có bằng chứng lỗi sản phẩm.

## Vòng 2 · 24/12/2026 · Đạt trong phạm vi offline

Kiểm đúng 913e0210485632be4de6d58b035ea0c448204492 từ 7041940, so riêng thay đổi sau 88b9af7. Giữ bản review 95670c5 ở trên.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCPIG_001–025 | dry-run 25 | — | — | Cột A, C và danh sách Gradle khớp. Thiếu, dư, trùng, lọc đều 0. |
| Parser, số liệu, tệp | đạt 7/7 | — | — | Kiểm thêm stopTime sai kiểu trong ca hiện có |
| tests.pig, DashboardPigTest, toàn bộ | dry-run 29, 5, 385 | — | — | Đã chạy riêng từng phạm vi |

Chạy lại các lệnh vòng 1 trên review/tcpig-r2. Diff, compile và secretScan đạt. Không QA, chưa kiểm DOM hay hoàn nguyên thật.

### Đối chiếu R1–R7

- R1 đã lưu tab theo từng lần tạo, về đúng tab và Section trước khi hủy, kiểm ID và camera sau khi xử lý. Khi quyền sở hữu không chắc chắn vẫn cần kiểm thủ công.
- R2 từ chối thiếu stopTime và sai kiểu. R3 kiểm mốc 0 hai camera, số nguyên và số cuối với mẫu.
- R4 quan sát History bằng MutationObserver trước Start và Save, dùng performance.now, so giờ dừng từ API, tổng, mã, Diff, trạng thái và document. Khi QA cần kiểm khả năng thay cả nút DOM bảng và ô tổng vì observer giữ tham chiếu ban đầu. Mốc đo ngay trước click có thể bao gồm độ trễ Playwright.
- R5 kiểm dữ liệu hai lô trên hai camera và chặn nếu có trang tiếp chưa đọc. R6 kiểm camera rảnh hai lần trước Reset.
- R7 Matched kiểm vắng trên UI theo mã trả từ API, thiếu liên kết thì Blocked. 013 có thêm kiểm UI nhưng vẫn cần phối hợp tại trại.

### Phân loại và việc tiếp theo

006, 011, 012, 019, 022 đủ luồng để thử với fixture. 20 ca còn lại giữ partial theo bảng trên. Không có lỗi mới chặn bàn giao offline. Cần xác nhận schema, phân trang DOM, camera riêng, mẫu đối chứng, hợp đồng dev và lịch QA trước khi kết luận sản phẩm.

## Vòng 3 · 24/12/2026 · Cần sửa

Commit ea89f8f từ b732900 · review/tcpig-r3. Đọc lại A28, A498:A524 và A499:I523. 25 dòng live giữ nguyên. Không chạy QA, không chuyển dữ liệu hoặc tạo phiên.

### Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCPIG_001–025 | dry-run 25 | — | — | Hàm, tag, cột C, DisplayName và Gradle khớp. Thiếu, dư, trùng, lọc đều 0. |
| PigMarkupTest, PigHistorySpecTest, TableFileTest | 11 đạt | — | — | Có Chromium offline với HTML giả, parser ROI và trường hợp sai định dạng |
| tests.pig, DashboardPigTest, toàn bộ | dry-run 33, 5, 389 | — | — | Diff, compile, secretScan đạt |

### Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả và cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|
| R8 | Cao | Luồng | PigSupport.kt:61 | 002 và 021 đổi bộ dữ liệu qua empty-snapshot và kết thúc ở bộ rỗng, kể cả khi assertion lỗi. | Đăng ký hoàn nguyên trước yêu cầu chuyển, xác nhận đã trả bộ gốc, đối chiếu API. |
| R9 | Cao | Luồng | PigSessionTest.kt:276 | 013 khi bước 2 lỗi, thiếu xác nhận reconnect gây abort trong finally che lỗi ban đầu và không xác nhận đã nối lại. | Lưu lỗi cũ và báo Fail cần can thiệp khi không xác nhận được hoàn nguyên. |
| R10 | Trung bình | Logic | PigHistoryTest.kt:89 | 018 nhận cả Matched làm chiều nếu màu tương ứng do bảng màu chung. Số 1,5 bị đổi thành 15. | Ràng buộc Inbound hoặc Outbound và xác thực định dạng số trước khi bỏ dấu phẩy. |

### Phân loại TC lỗi

- 13 ca bỏ partial. 002, 013, 018, 021 cần sửa như trên. 001, 003–005, 007, 008, 014, 017, 020 đã có kiểm bổ sung về bố cục, dữ liệu, lỗi tại ô, trạng thái, hộp, ROI, bộ lọc và đối chứng video. Cần xác minh locator và hợp đồng khi QA.
- 009, 010, 015, 016, 023, 024, 025 giữ partial. Chưa có đầy đủ tóm tắt và liên kết sự kiện, lưu và phục hồi vùng, API 403 và bằng chứng thao tác trên thiết bị thật. Các ca còn lại giữ phân loại vòng 2.

### Đề xuất thêm vào PLAYBOOK và việc tiếp theo

Đưa cả thay đổi bộ dữ liệu do người hỗ trợ thực hiện vào luồng hoàn nguyên. Sửa R8–R10, chuyển hash kiểm lại trước khi chạy QA.

## Vòng 4 · 24/12/2026 · Đạt trong phạm vi offline

Commit ed27e65e5da7f05d1648543aa13e9e8fbdf92741 · review/tcpig-r4. Kiểm diff so với ea89f8f và b732900. Giữ lịch sử vòng 3 từ 420799a.

### Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCPIG_001–025 | dry-run 25 | — | — | So cột A, C, tên hàm, tag, DisplayName và XML. Thiếu, dư, trùng, lọc đều 0. |
| PigMarkupTest, PigHistorySpecTest, TableFileTest | 13 đạt | — | — | Hai kiểm thử mới cho tình huống lỗi hoàn nguyên |
| tests.pig, DashboardPigTest, toàn bộ | dry-run 35, 5, 391 | — | — | Compile, diff --check và secretScan đạt |

### Lỗi và phân loại

- R8 đã xử lý. 002, 021 yêu cầu trả dữ liệu trong finally, so tập mã, camera, lô, thời điểm bắt đầu và toàn bộ bản ghi đã lưu. Chưa chứng minh thao tác thật của người hỗ trợ.
- R9 đã xử lý. 013 mất xác nhận nối lại không biến lỗi thành Blocked. Giữ nguyên lỗi chính, gắn thêm lỗi hoàn nguyên. Trường hợp bị chặn và hoàn nguyên lỗi được đánh Fail.
- R10 đã xử lý. 018 chỉ nhận Inbound hoặc Outbound, kiểm định dạng số trước khi bỏ dấu phẩy, đối chiếu dấu và trị số Diff.
- 18 ca đủ luồng chờ fixture. 009, 010, 015, 016, 023–025 còn partial như vòng 3. Không chạy QA, không tạo phiên, không có dữ liệu cần hoàn nguyên.

### Đề xuất thêm vào PLAYBOOK và việc tiếp theo

Giữ quy tắc ưu tiên lỗi hoàn nguyên khi ca bị chặn. Kiểm các điều kiện trong TCPIG_CAN_TRA_LOI.md trước khi chạy trên QA.
