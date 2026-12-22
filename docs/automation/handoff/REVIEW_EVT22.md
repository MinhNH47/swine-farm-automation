# Review EVT22
Commit 1f3ac11 · 22/12/2026 · Đạt về code trong phạm vi bàn giao. Chưa xác minh web.

## Kết quả chạy
| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCEVT_001–034 | Dry-run | — | — | Gradle --offline :tests:test --test-dry-run với *tests.events.*. 34/34 được thu, không thực thi. Compile, git diff --check và secretScan 4 khóa đạt. |

Đọc độc lập Testcases A193:I226, đối chiếu tên hàm, tag, tiền tố DisplayName, dữ liệu, bước và Expected với code. Không thiếu hay trùng mã. 001 dùng danh sách EN 12 mục và hạn từ lúc bấm. 002–012 kiểm summary, bộ lọc và phân trang. 013–022 gồm cập nhật số đếm, quyền Operator và trạng thái rỗng. 023–033 dùng trang chi tiết, mốc 100 mẫu thực, ghi chú, di động. 034 đối chiếu EVT-DETAIL-05, yêu cầu E179 và E181 đã đóng, ngày Việt Nam và tác vụ dọn đã hoàn thành. EventEvidenceClient chỉ nhận cùng origin, không đi theo redirect, không lưu nội dung tệp.

## Lỗi
Không phát hiện lỗi chặn trong diff. Khi tích hợp CAM22, tái sử dụng assertAdminMenu cho 001 để tránh trùng logic. Cần xác minh bản ghi E181 vẫn truy vấn được dù file đã bị xóa.

## Phân loại TC lỗi
Chưa kết luận lỗi sản phẩm. Thiếu dữ liệu MQTT, mẫu P95 hoặc fixture lưu trữ là giới hạn môi trường.

## Đề xuất thêm vào PLAYBOOK
Tách nguồn sự kiện theo PB-012, không dùng event MQTT thay mẫu P95.

## Việc tiếp theo cho ChatGPT
Kiểm lại helper sidebar khi tích hợp. Chạy QA khi đã có fixture và xác nhận nguồn riêng.

## Review SRS ngày 22/12/2026

Commit 82930b5 · Đạt trong phạm vi sửa code. Nguồn Testcases A193:I226 lúc 14:18 ICT, Review UI 06 dòng 188.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCEVT_001–034 | dry-run 34/34 | — | — | Worktree SF22audit, Gradle offline, compile và secretScan 4 khóa đạt. |

- TCEVT_003 kiểm Critical cùng High, ẩn Low và đối chiếu box theo bộ lọc camera và giờ. 005, 010, 011 kiểm lọc và sắp xếp. 021 đối chiếu quyền Operator, không dùng quy tắc 12 menu của System Admin cho Operator.
- 023 đọc phân tích AI từ nhãn cấu hình. 027 kiểm thời lượng dương tối đa 15 giây và so lớp phủ với API. Tag partial còn cần xác nhận giờ ghi trên hình, lớp phủ DOM trước khi phát không chứng minh giờ trong từng khung hình.
- Không phát hiện lỗi chặn mới. Cần QA cô lập, hồ sơ camera, nguồn sự kiện và hai bản ghi 179/181 ngày. Chưa xác nhận nghiệp vụ, chưa chạy web hoặc MQTT. Nên dùng chung assertAdminMenu khi tích hợp với nhóm camera.
