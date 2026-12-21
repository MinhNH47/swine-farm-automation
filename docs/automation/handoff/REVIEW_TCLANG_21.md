# Review TCLANG_21
Commit aa65b29 · 21/12/2026 · Đạt về code trong phạm vi thay đổi, chưa xác nhận web.

## Kết quả chạy
| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCLANG_001–025 | Dry-run | — | — | XML 25 ca, tất cả bỏ qua thực thi. Build và secretScan đạt với cấu hình 4 khóa. |

Worktree SF21review, Gradle offline theo lệnh bàn giao. Đối chiếu Testcases A141:I151. 015, 019–020 chờ quyền trước khi so 12 mục theo NAV-SHELL-05. Giữ partial về bố cục 019–020. 017 giữ điều kiện kiểm dữ liệu. 016 chọn 7 ngày theo DASH-HOME-18 để có trục ngày, hover Camera Health cùng mốc VI/EN thay vì đọc legend. 025 đủ 11 bước, kiểm qua sidebarIn, selected, userDirectory, loginIn gồm tên, quyền, nút VI, đổi lại EN và xóa token. Không phát sinh lưu dữ liệu nhạy cảm.

## Lỗi
Không phát hiện lỗi chặn trong diff. Cần xác minh nhãn chọn theo ngày H142 và tooltip chỉ có một tỷ lệ trực tuyến khi chạy web.

## Phân loại TC lỗi
Không kết luận Pass hoặc Fail nghiệp vụ qua dry-run.

## Đề xuất thêm vào PLAYBOOK
Kiểm tra mốc hover ở cả hai ngôn ngữ với dữ liệu có ngày trống.

## Việc tiếp theo cho ChatGPT
Xác nhận quyền đọc danh sách tài khoản của Farm Manager và dữ liệu Pigpro trước khi chạy QA. Kiểm biên dịch lại với thay đổi DashboardPage của TCDASH.
