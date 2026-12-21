# TCINS, TCLOG, TCUXUI và TCNAV · 21/12/2026

Đọc Testcases live lúc 16 giờ 47–49 ICT, nhánh fix/shared21 từ 372be2f.

## Testcase và file sửa

- TCINS_007/009 (35, 37), TCUXUI_001 (72). NAV-SHELL-05/11/20. NavBarPage.kt cung cấp ADMIN_MENU_COUNT độc lập với MENU_EN. InstallationApplicationTest.kt và LayoutUxUiTest.kt kiểm số lượng lẫn thứ tự. AGENTS.md ghi mốc 12 mục. Các ca 005/006/008/011/012/033 và TCINS_006/008 giữ kiểm riêng. TCUXUI_036 đã có, thiếu token GEN-14 thì không tính đạt.
- TCLOG_008 (47), LOG-LOGIN-08/17. LoginSessionTest.kt kiểm đúng một POST từ UI trước một lần gọi API. SF_INVALID_LOGIN_STATUS là mã 4xx sai mật khẩu do dev cung cấp, không dùng 429. Thiếu cấu hình thì dừng trước khi thử sai. TCLOG_006/007 giữ 3/2 lần sai của tài khoản thật. Cần xác nhận bộ đếm bằng 0 trước từng ca và lịch PB-012.
- TCNAV_015 (122), EDG-SERVICE-03/09–11. NavigationConfirmationTest.kt đối chiếu tên và mã cùng dòng, loại fixture AI vì không có TÁC ĐỘNG. Giữ thông báo theo G122 dù EDG-SERVICE-10 dùng câu ngắn hơn. Cần dev chỉ định dịch vụ đang chạy và trường API. Không thao tác restart. Giữ TCNAV_006 về / sau F5, TCNAV_009 kiểm giờ Live.

## Kiểm chứng

Chạy gradlew.bat --offline :tests:test --test-dry-run với bốn bộ lọc *tests.installation.*, *tests.login.*, *tests.nav.*, *tests.uxui.* và :tests:secretScan. XML thu 11 + 30 + 19 + 36 = 96 ca. Hai ca login manual ngoài lượt mặc định. Chưa chạy nghiệp vụ vì chưa xác nhận QA và fixture. Không đọc hay sao chép bí mật.

## Cần review

Đối chiếu F47, H47, I47, G122, I122 và thứ tự sidebar. Kiểm đúng commit trong worktree riêng.
