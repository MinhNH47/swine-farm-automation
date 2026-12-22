# Review EDGE22
Commit 2eb6d28 · 22/12/2026 · Đạt về code trong phạm vi bàn giao. Chưa chạy web hoặc điều khiển thiết bị.

## Kết quả chạy
| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCEDG_001–025 | Dry-run | — | — | Gradle --offline :tests:test --test-dry-run với *tests.edge.*. Compile, git diff --check và secretScan 4 khóa đạt. |

Đọc Testcases A293:I317 và EDG-OVERVIEW, EDG-SERVICE, EDG-RESOURCE. Đủ 25 hàm, mã tag, DisplayName tương ứng. 001–010 đối chiếu Overview, ngưỡng, cảnh báo, vai trò và checkpoint. 011–017 dịch vụ, xác nhận và log. 018–021 số liệu, quyền và mobile. Số 13 tại Services là số container. Quy tắc 12 mục chỉ áp cho sidebar System Admin, không áp cho Operator hay các dịch vụ.

## Lỗi
Không thấy lỗi chặn trong diff cuối. TCEDG_022 hủy tám hộp thoại, đối chiếu trạng thái và kiểm IMPACT từng dịch vụ qua cấu hình. Thiếu chuẩn thì chặn. 023 giữ request khi reload, kiểm khung chờ và chữ ẩn. 024 gỡ route trong finally, kiểm giữ dữ liệu, khôi phục sau 10 giây và retry 5 giây. 025 yêu cầu máy cô lập, trả về NORMAL trong finally, đăng nhập từ form 401 đang hiện. Không dùng nội dung lỗi API làm log.

## Phân loại TC lỗi
Chưa kết luận lỗi sản phẩm. CPU và tải máy thật có thể làm thay đổi giá trị khi tự refresh, cần xác minh mốc đọc lại ở bước cuối 023–024. Giữ request 8 giây là mô phỏng cho riêng API Overview.

## Đề xuất thêm vào PLAYBOOK
Tách fixture kiểm lỗi API khỏi tác vụ khác và xác nhận trạng thái khôi phục, kể cả khi checkpoint dừng sớm.

## Việc tiếp theo cho ChatGPT
Chốt nội dung IMPACT và lịch kiểm máy QA cô lập, kiểm lại cả ba trạng thái 500, 403 và 401.

## Rà lại theo SRS ngày 22/12/2026

Commit a6f4743 · Đạt phần code đã sửa. Đối chiếu Testcases A293:I317 sau lần cập nhật 14:18 ICT và thay đổi ở dòng 188.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCEDG_001–025 | dry-run 25/25 | — | — | Build offline worktree SF22audit, XML đủ 25 mã riêng, secretScan đạt với 4 khóa. |

- TCEDG_010 ở EdgeServiceTest kiểm riêng Farm Manager, Pigpro, Operator. Chặn hiển thị menu và dữ liệu khi vào thẳng, xác nhận phiên, kiểm 403 API số liệu, restart và nhật ký. Chỉ System Admin vào Overview. Số 13 ở 011 là số dịch vụ.
- TCEDG_018 ở EdgeResourceTest kiểm mô tả ghi hình 30 ngày, loại chữ backup. 006–008 vẫn giữ ngưỡng hiển thị theo sheet.
- Không thấy lỗi chặn mới. Chưa chạy QA, restart hay giả lập tải. Chưa có kết quả Pass/Fail nghiệp vụ. Cần kiểm thông điệp từ chối, nhãn EN, 022 và checkpoint trên QA cô lập theo PB-012.
