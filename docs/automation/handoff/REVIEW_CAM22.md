
# Review CAM22

22/12/2026 · Nhánh review/cam22-srs tại 3990df2, nền d8e39fe. Testcases live A227:I292 sau thay đổi SRS dòng 188.

**Đạt trong phạm vi 47 ca bàn giao ở mức review code và thu thập test.** Còn 19 ca chưa triển khai. Chưa xác nhận kết quả chạy trên web.

## Kết quả chạy

|TC_ID|Lần 1|Lần 2|Lần 3|Ghi chú|
|---|---|---|---|---|
|TCWALL_001–007, 011–014, 016–017|Dry-run 13|—|—|Cần camera và thiết bị thật|
|TCCPB_001–013|Dry-run 13|—|—|Cần dữ liệu ghi và tệp tải thật|
|TCCAM_001–009, 011–012, 014–015, 019–022, 032, 034–036|Dry-run 21|—|—|Cần bộ SF_CAM_* và kiểm API|

Gradle biên dịch, :tests:test --test-dry-run và :tests:secretScan thành công. Đủ hàm, tag ID và tiền tố DisplayName cho 47 mã, không thấy @Disabled trong ba nhóm. git diff --check sạch.

## Lỗi và giới hạn kiểm chứng

- Không phát hiện lỗi chặn tích hợp trong phần thay đổi. NAV-SHELL-05/11/20 dùng assertAdminMenu chung, 12 mục desktop System Admin. Nhóm menu do TCUXUI kiểm riêng.
- TCWALL_014 và TCCAM_015 dùng verifyCameraRecovery. Cần người thao tác ngắt và nối camera theo checkpoint, kiểm mốc 30/60 giây và độ trễ UI.
- TCCPB_006 bước 10, PlaybackVideoTest.kt và CameraPlaybackPage.kt:142–184 kiểm số tệp và mở video. So một khung hình chỉ cung cấp bằng chứng tại thời điểm lấy mẫu. Khi cảnh tĩnh cần đối chiếu thêm dấu giờ và camera. Khi CORS chặn hoặc khung không khớp, test yêu cầu xác minh.
- TCCPB_002/009 kiểm 30 ngày và UTC+7. TCCPB_010 tại PlaybackCalendarTest.kt:113–162 kiểm D−29, D−31 và ngày mai. PlaybackTestSupport.kt:207 hỗ trợ lùi hai tháng. Ngày 30 của tháng có 31 ngày thỏa F253 nhưng D−29 vẫn cùng tháng, nên bước 7 bị chặn. Chạy ngày 2 đến 29, trừ ngày cuối tháng.
- TCCAM_035/036 và TCWALL_016/017 chạy giả lập, cần kiểm thiết bị thật.

## Phân loại TC lỗi

Chưa chạy web nên chưa phân loại lỗi sản phẩm. Thiếu auto TCWALL_008–010, 015 và TCCAM_010, 013, 016–018, 023–031, 033. Chi tiết Req ID theo CAM22.md.

## Đề xuất thêm vào PLAYBOOK

Khi kiểm ngày còn hạn của tháng trước, xác minh cả tháng của D−29 trước khi chuẩn bị fixture.

## Việc tiếp theo cho ChatGPT

Chạy QA với camera có dấu giờ, kiểm quyền Operator/Pigpro, sự kiện và luồng thêm, sửa, xóa có hoàn nguyên. Chốt F253 cho ngày 30 của tháng 31 ngày.
