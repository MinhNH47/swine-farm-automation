# Review SIDEBAR_12_SOURCE

Commit 31d63081b69ee42b8e1986f627e30c85e9bbf053 từ e47cf8f · 21/12/2026 · **Đạt** phần code.

Đọc độc lập Testcases A35:I35, A37:I37 và A77:I77 lúc 14:20 ICT. Đối chiếu tên hàm, tag mã, loại ca, tiền tố DisplayName, điều kiện, dữ liệu, bước và Expected. Giữ mốc REQ-TCUXUI-20261221-101934.

## Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
| --- | --- | --- | --- | --- |
| TCINS_007 | Dry-run | — | — | Chờ quyền, kiểm đủ 12 tên EN và số đường dẫn. Bước 5 duyệt 11 mục, bước 6 bấm Camera Wall riêng. Giữ kiểm traffic sau các lượt điều hướng. |
| TCINS_009 | Dry-run | — | — | Bước 5 dùng chung adminMenu, so nguyên danh sách đúng G37 nên mục thừa hoặc sai vị trí đều bị phát hiện. Bước 6 vẫn kiểm User Management và Add User. |
| TCUXUI_006 | Dry-run | — | — | Bước 4 xác nhận chỉ User Management active. Bước 5 so nguyên danh sách trước khi kiểm chữ 11 mục còn lại. |

Gradle --offline :tests:compileTestKotlin :tests:test --test-dry-run :tests:secretScan đạt. Thu thập 240 mã theo bộ lọc mặc định, đủ 3 mã trên. Git diff --check và secretScan đạt. Không chạy nghiệp vụ.

## Lỗi

Không phát hiện lỗi chặn trong diff. TCINS_007 dùng cùng ngân sách 10 giây cho click, path và tiêu đề. Kiểm origin, path, 404, từ chối quyền và yêu cầu tiêu đề mới khác tiêu đề cũ khi đổi trang. Dashboard kiểm tên chính xác. I35 không yêu cầu tiêu đề bằng tên menu. Không phát sinh URL hay thông tin đăng nhập viết cứng, không thay cách ghi traffic hoặc mật khẩu.

## Phân loại TC lỗi

Chưa có kết quả nghiệp vụ. Với route chưa có chuẩn độc lập, TCINS_007 dựa trên href và kiểm path sau khi bấm. Cách này không xác nhận bản thân href đã đúng theo thiết kế. Cần xác minh trên QA khi có quyền chạy.

## Đề xuất thêm vào PLAYBOOK

PB-042 đã ghi nguyên tắc kiểm danh sách sau khi tài khoản tải quyền.

## Việc tiếp theo cho ChatGPT

Bàn giao hash code và review riêng. Giữ phạm vi offline theo yêu cầu.
