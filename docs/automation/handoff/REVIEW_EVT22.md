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
