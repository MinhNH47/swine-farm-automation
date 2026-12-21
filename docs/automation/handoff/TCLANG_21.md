# TCLANG — ngôn ngữ và nhóm quyền

21/12/2026 · Đọc live khoảng 16:47 ICT · fix/lang21 từ 372be2f

## Testcase

Testcases A127:I151. TCLANG_015–017 dòng 141–143, 019–020 dòng 145–146, 023–025 dòng 149–151. Rà NAV-SHELL-05, DASH-HOME-18 và GEN-01.

## File đã thêm hoặc sửa

- LanguageContentTest.kt chờ tải quyền ở 015, 019–020, giữ đúng 12 mục và thứ tự. 017 bỏ kiểm null dư. 016 chọn 7 ngày, so trục ngày và tooltip đúng mốc VI/EN.
- DashboardPage.kt dùng chartTooltip chung với TCDASH. Bỏ helper quét số theo tiêu đề cũ.
- LanguageSessionTest.kt bổ sung 025, xác nhận tên và quyền của hai tài khoản từ API của phiên Farm Manager. Kiểm chuyển VI/EN và đăng xuất trên cùng trình duyệt.
- 023–024 đã kiểm đủ 12 mục. Không đổi. Giữ partial 019–020 cho rà soát bản dịch và bố cục thủ công.

## Lệnh chạy

`gradlew.bat --offline :tests:test --tests "*Language*Test" --test-dry-run :tests:secretScan --max-workers=2`

## Kết quả topic code chạy

| TC_ID | Kết quả | Ghi chú |
| --- | --- | --- |
| TCLANG_001–025 | Thu thập 25/25 | Biên dịch thành công, dry-run bỏ qua thực thi cả 25. Secret scan đạt, 0 khóa. |

## Muốn reviewer soi kỹ

H142 ghi Theo ngày nhưng DASH-HOME-18 chỉ có 7 ngày và 30 ngày chia mốc ngày. Dùng mặc định 7 ngày. Cần kiểm chứng DOM tooltip với mốc có dữ liệu, quyền GET /api/users của Farm Manager và hai tài khoản QA đúng vai trò. Chưa chạy web hoặc API.

## Đã xử lý review

Chờ review độc lập.
