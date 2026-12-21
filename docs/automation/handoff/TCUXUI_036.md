# TCUXUI_036 — Typography

21/12/2026 · Đọc Testcases A107:I107 lúc 09:59 ICT, đối chiếu GEN-14 ở 02 dòng 15. Nhánh feat/tcuxui-036 từ cf3eda4. Chỉ bàn giao phần chênh so với mốc này.

## Testcase

| Req ID | TC_ID live = code | Trước → sau | File và dòng |
| --- | --- | --- | --- |
| GEN-14, DASH-HOME-01 | TCUXUI_036 · Happy Case · Windows | Thiếu hàm → bước 1–7 đo tiêu đề, phụ đề, AI Events, tên sản phẩm, nhãn và số Active Cameras | TypographyUxUiTest.kt 25, TypographyPage.kt 33, NavBarPage.kt 235 |
| GEN-14, EVT-LIST-01/02 | Cùng ca | Bước 8–12 kiểm EVENT ID in hoa, chuyển VI, so CSS và font Chrome thực dùng cho tiêu đề có dấu rồi trả EN | TypographyUxUiTest.kt 55, TypographyPage.kt 60 |
| GEN-14 | Cùng ca | Nạp cấu hình độc lập, sai số size ±1 px, đúng weight, so hex không dung sai | TypographySpec.kt 40, tests/src/test/resources/typography-v2.properties |

## File đã thêm hoặc sửa

Ngoài các file trên, cập nhật PLAYBOOK, TRANG_THAI và TONG_HOP_AUTOMATION. Giữ nguyên LayoutPage, EventsPage, EventDetailPage và EventUxUiSupport. NavBarPage thêm menuTypography và productTypography, dùng lại locator hiện có.

## Phần chưa có chuẩn

Chưa tìm được Typography_Review_v2.md trong thư mục dự án hoặc Drive. Chưa có ánh xạ TYPO-01 đến TYPO-14 theo từng màn hình. Không dùng số đo từ web để đặt chuẩn. Thiếu 19 trường bắt buộc, ca tùy chọn sẽ Skip trước login theo F107 nếu chưa điền đủ.

| Khóa | Thành phần | Cần điền | Màu G107/I107 |
| --- | --- | --- | --- |
| title | CP Swine Farm System trên Dashboard | family, size, weight | #101828 |
| subtitle | Farm Monitoring Overview | size, weight. Font so với title | #4A5565 |
| menu | AI Events chưa chọn | family, size, weight | #CAD5E2 |
| product | CP Swine Farm System ở đầu sidebar | size, weight. Family tùy chọn | #FFFFFF |
| label | Nhãn Active Cameras | family, size, weight | #4A5565 |
| count | Số Active Cameras | family, size, weight | `#00A63E` theo Rin, bổ sung sau review |
| column | Event ID | family, size, weight | #6A7282 |

Tiêu đề Hộp thư sự kiện AI so với Dashboard theo bước 11. Kiểm đúng chuỗi có dấu và các font được Chrome báo cáo, chưa kiểm bằng mắt hình dạng từng glyph. EN dùng AI Event Inbox theo EventsPage.heading và TCLANG vì EVT-LIST-02 chưa chốt tên EN.

## Lệnh chạy

```
gradlew.bat --offline :tests:compileTestKotlin :tests:test --test-dry-run --tests "*UxUiTest" :tests:secretScan
```

## Kết quả topic code chạy

| TC_ID | Kết quả | Ghi chú |
| --- | --- | --- |
| TCUXUI_001–036 | Compile, dry-run 36/36, secretScan đạt | Đối chiếu cột A, tên hàm, tag và tiền tố DisplayName, không thiếu, dư, trùng. |
| TCUXUI_036 | Chưa chạy nghiệp vụ theo yêu cầu | Init script tạm với dữ liệu giả, Chrome offline. Kiểm Skip khi thiếu cấu hình, 7 thành phần, 9 biến thể CSS, bảng có và không có dòng, tiêu đề VI cùng font và trộn font. Không gọi hàm test. |

## Muốn reviewer soi kỹ

Kiểm tính độc lập của cấu hình, dung sai ±1 px, cách so màu, locator chữ, font thực tế ở VI và trả EN. Chỉ compile, dry-run, kiểm offline và secretScan.

## Đã xử lý review

Review độc lập **Đạt** trên `c2363e9`, commit `35b84e4` ở nhánh `review/tcuxui-036`. Xem bằng `git show 35b84e4:docs/automation/handoff/REVIEW_TCUXUI_036.md`. Reviewer xác nhận compile, 36 mã dry-run, kiểm offline và secretScan. Chưa chạy QA. Chờ đúng 5 family, 7 size và 7 weight từ bảng GEN-14.
