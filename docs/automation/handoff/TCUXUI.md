# TCUXUI — lịch sử sidebar desktop 13 mục

> Đã thay thế bằng [sidebar 12 mục](TCUXUI_12_DEC21.md) theo ảnh Rin chốt ngày 21/12/2026. Các điểm chờ liên quan mục thứ 13 bên dưới đã đóng.

Ngày 21/12/2026 · Đọc Testcases A72:I107 lúc 09:36 ICT · fix/tcuxui-menu13 từ d7c9352.

## Testcase

| Req ID | TC_ID live = code | Dòng | Trước → sau | File và dòng |
| --- | --- | --- | --- | --- |
| NAV-SHELL-05/06 | TCUXUI_001, 003, 005 | 72, 74, 76 | 12 nhãn → kiểm 13, đúng một Đánh giá hệ thống, so 7 + 5 sau khi tách, icon và đổi ngôn ngữ | LayoutUxUiTest.kt 76, 199, 345 và SidebarMenu.kt 9 |
| NAV-SHELL-07, EVAL-SYS-01 | TCUXUI_008 | 79 | 12 lượt → mở thêm trang đánh giá, kiểm active, nội dung, tiêu đề VI và ghi path thực tế | LayoutUxUiTest.kt 509, 921 |
| NAV-SHELL-11/12 | TCUXUI_011, 012, 033 | 82, 83, 104 | 12 → 13 nhãn, đối chiếu thứ tự khi thu gọn và mở lại, giữ kỳ vọng mặc định 256 px | LayoutUxUiTest.kt 666, 759, 855, 897 |

## File đã thêm hoặc sửa

- NavBarPage.kt 26, 135, 370, 486 thêm MenuItem.path từ link cùng lần đọc, hằng EVALUATION_VI, chờ ngôn ngữ theo tên Dashboard. Giữ clickMenu, menuBackground, languageButtonBackground, ACTIVE_BG và MENU_EN/VI (12 nhãn có thứ tự cố định). Không đổi LayoutPage, EventsPage, EventDetailPage và EventUxUiSupport.
- SidebarMenu.kt và LayoutUxUiTest.kt như bảng trên. Chưa có chuẩn nhãn EN, nhóm, vị trí, hình icon hay route. Dùng nhãn VI đã chốt để nhận diện link duy nhất, đối chiếu cùng pathname khi chuyển EN. Không chốt URL từ DOM. Nếu dev dùng route riêng theo ngôn ngữ cần đối chiếu lại. Không chấp nhận AI Model Library hoặc Restricted Zone ở cả hai ngôn ngữ.
- Cập nhật PLAYBOOK, TRANG_THAI và TONG_HOP_AUTOMATION.

## Lệnh chạy

```
gradlew.bat --offline :tests:compileTestKotlin :tests:test --test-dry-run --tests "*UxUiTest" :tests:secretScan
```

## Kết quả topic code chạy

| TC_ID | Kết quả | Ghi chú |
| --- | --- | --- |
| TCUXUI_001–035 | Compile và dry-run đạt | 35 mã duy nhất, khớp hàm, tag, tiền tố DisplayName và loại ca. 036 chưa có hàm ở mốc sidebar. [Bàn giao typography riêng](TCUXUI_036.md) trên feat/tcuxui-036, code `c2363e9`, review Đạt `35b84e4`. |
| 7 mã trong bảng | Chưa chạy nghiệp vụ theo yêu cầu | 41 fixture offline qua init script tạm kiểm helper đã biên dịch. 26 vị trí EN/VI hợp lệ và 15 ca âm. Secret scan đạt. |

## Muốn reviewer soi kỹ

- Kiểm thứ tự, liên kết EN/VI, ảnh hưởng đổi ngôn ngữ và thời gian chờ mở trang. Hai thao tác F5/Reload dùng chung reload() như trước. Chưa xác minh web thực tế.
- Chờ chốt I77 (006 còn 11 mục khác), E96/H96/I96 (025), E100/I100, E101/I101 (029/030), I105/I106 (034/035) còn 12 trong khi NAV-SHELL-20 ghi 13. Giữ nguyên nghĩa, không ghi sheet. Rà phụ thuộc TCINS_009 và TCLANG_015,019–020,023–024, không sửa chéo.
- TCDASH chỉ kiểm hồi quy khi bản tích hợp chứa commit đã review Đạt. Không tự tích hợp.

## Đã xử lý review

Vòng 1 trên 0c92db8, review 6f0e726 kết luận Cần sửa. R1 đã kiểm menuIsAvailable cho đủ 13 mục EN. R2 đã kiểm nhãn nhóm nằm giữa User Management và FaceID ở EN/VI. Compile, dry-run 35 mã, 41 fixture và secretScan đạt sau sửa. Vòng 2 **Đạt** trên code `ae11bf2`, commit review `33cf2d3` trên `review/tcuxui-menu13-v2`. Xem cả hai vòng bằng `git show 33cf2d3:docs/automation/handoff/REVIEW_TCUXUI.md`.

## Bàn giao TCDASH

- Nhánh code `fix/tcuxui-menu13` từ `d7c9352`, lần lượt `0c92db8` và `ae11bf2`. Chưa tích hợp. Không lấy riêng bản sửa vòng 2 nếu chưa có vòng 1.
- Sau review, agent code kiểm thêm 12 assertion trên HTML giả lập bằng Playwright Chromium offline ở EN và VI. Đã kiểm đọc path, link bật, pointer-events none, aria-disabled và vị trí nhãn đúng/sai so với FaceID. Đạt 12/12, tách biệt với 41/41 fixture danh sách. Script tạm ở máy chạy, không đóng gói cùng module. Chưa có kết quả trên web QA.
- Đã đối chiếu TCUXUI_014/015/019/022, GEN-07.17/18, NAV-SHELL-14/15 và lịch sử dòng 179. Giữ `869cda4` cho chuông với Critical, High, Medium trong 7 ngày lịch giờ Việt Nam, loại Low. API recent loại False Positive, hộp chuông giữ dòng đã hiện và số chưa đọc giảm. NAV-SHELL-15 còn tên cũ Cảnh báo. Không thay bộ lọc.
