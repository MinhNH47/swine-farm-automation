
# Review INTEGRATION22

22/12/2026 · review/integration22-srs tại c538d4f. **Đạt trong phạm vi tích hợp**. Đối chiếu cột A Testcases live dòng 193–317 và thay đổi so với 4cef860. Kết quả review từng phần tại 846233e, c39f1d1, 38fd92a.

## Kết quả chạy

|TC_ID|Lần 1|Lần 2|Lần 3|Ghi chú|
|---|---|---|---|---|
|TCEVT_001–034|Dry-run 34|—|—|EventsListTest.kt:28|
|TCEDG_001–025|Dry-run 25|—|—|EdgeOverviewTest.kt:32|
|TCWALL, TCCPB, TCCAM|Dry-run 13 + 13 + 21|—|—|CameraWallTest.kt:55, PlaybackLayoutTest.kt:29, CameraManagementTest.kt:48|

Gradle biên dịch và :tests:test --test-dry-run thu 106/125 mã. So XML với sheet không có mã dư hoặc trùng. :tests:secretScan đạt và git diff --check sạch. Chưa chạy trình duyệt hoặc QA.

## Lỗi

Không phát hiện lỗi tích hợp. AppTest.kt:51–57 chờ quyền System Admin, so số lượng và thứ tự nhãn với NavBarPage.ADMIN_MENU_COUNT và MENU_EN theo NAV-SHELL-05/11/20. TCEVT_001 giữ kiểm tra trước khi đo thời gian chuyển trang. TCEDG_001 kiểm sau khi mở Overview bằng tài khoản System Admin EN. Không áp cho role khác. Các tham chiếu WALL-LIVE cập nhật trong CAM22.md không đổi mã TC hoặc phạm vi chạy.

## Phân loại TC lỗi

19 mã chưa có auto đúng danh sách CAM22, gồm TCWALL_008–010, 015 và TCCAM_010, 013, 016–018, 023–031, 033. Chưa có kết quả lỗi sản phẩm.

## Đề xuất thêm vào PLAYBOOK

Tiếp tục dùng assertAdminMenu cho System Admin desktop EN. TCUXUI kiểm riêng ranh giới 7 mục chính và 5 ứng dụng.

## Việc tiếp theo cho ChatGPT

Chạy QA theo lịch PB-012 và fixture từng module. Theo dõi 19 ca còn thiếu, giới hạn TCCPB_006 và F253 trong REVIEW_CAM22.
