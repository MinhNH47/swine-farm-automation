# Review TCUXUI_036

Commit c2363e9f04dfe88b326965f3af736c609f9ff758 · 21/12/2026 · **Đạt** phần code có đủ căn cứ. Chưa đánh giá web.

Đọc độc lập Testcases A107:I107 và Review UI v2, 02 Quy tắc chung A15:D15 lúc 10:07 ICT. Đối chiếu diff từ cf3eda4. Một hàm TCUXUI_036, tag mã, HappyCase, Windows, tiền tố DisplayName khớp.

## Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
| --- | --- | --- | --- | --- |
| TCUXUI_036 | Dry-run | — | — | Compile và thu thập 36 mã TCUXUI. Không chạy nghiệp vụ theo yêu cầu. |
| Helper 036 | Đạt offline | — | — | Chrome ngắt mạng, dữ liệu giả, không gọi hàm test. Kiểm cấu hình thiếu, 7 thành phần, 9 biến thể CSS, tiêu đề bảng có và không có dòng, chữ VI cùng font và trộn font. |

Gradle offline với :tests:compileTestKotlin :tests:test --test-dry-run --tests "*UxUiTest" :tests:typographyOffline :tests:secretScan. Task phụ từ init script tạm typo036-offline.gradle. Git diff --check và secretScan đạt.

## Lỗi

Không phát hiện lỗi chặn trong thay đổi này. Không bổ sung thông tin đăng nhập, URL, log hoặc ảnh chứa bí mật. Đã kiểm luồng sau.

- F107 cho phép chạy tùy chọn khi có bảng v2. Thiếu cấu hình làm hủy ca bằng assumption trước loginAs. Không tự sinh giá trị chuẩn từ DOM.
- Bước 1–7 kiểm mở Dashboard trong ngân sách 10 giây, đo CSS của phần tử chứa chữ, so family, size ±1 px, weight và mã màu đúng theo từng bước. Kiểm quan hệ size/weight và đủ 6 thành phần Dashboard.
- Bước 8–9 kiểm trang AI Events, EVENT ID in hoa và CSS. Bước 10–12 kiểm ngôn ngữ sidebar, tiêu đề, màu nút, so tiêu đề VI với Dashboard gồm font Chrome thực dùng. Trả EN trong finally.
- Locator tiêu đề giả định một H1 hiển thị trên trang. Kiểm font và chuỗi có dấu không thay thế kiểm hình dạng từng glyph bằng mắt. Đối chiếu thêm trên QA khi được phép.

## Phân loại TC lỗi

Chưa có kết quả nghiệp vụ. Còn thiếu nguồn Typography_Review_v2.md, ánh xạ TYPO-01 đến TYPO-14 và 19 trường bắt buộc trong typography-v2.properties. Thiếu chuẩn khiến ca Skip, không kết luận sản phẩm.

## Đề xuất thêm vào PLAYBOOK

PB-058 đã ghi nguyên tắc dùng chuẩn độc lập và kiểm font Chrome.

## Việc tiếp theo cho ChatGPT

Bàn giao code riêng. Khi có bảng GEN-14, điền cấu hình từ đúng bảng theo màn hình và kiểm lại trước khi chạy QA.
