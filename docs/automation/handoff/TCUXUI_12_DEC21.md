# TCUXUI — sidebar 12 mục theo ảnh 21/12/2026

REQ-TCUXUI-20261221-101934 · Testcases đọc và kiểm lại từ 10:20 đến 10:24 ICT ngày 21/12/2026. Nhánh fix/sidebar-12-dec21 từ cc74f8f. Thay thế yêu cầu 13 mục của lần bàn giao trước.

## Testcase

| TC_ID | Dòng Testcases | Req ID | Thay đổi |
| --- | --- | --- | --- |
| TCUXUI_001, 005 | 72, 76 | NAV-SHELL-05/06 | 13 → 12 mục đúng thứ tự EN/VI, bỏ ngoại lệ vị trí mục thứ 13 |
| TCUXUI_003 | 74 | NAV-SHELL-05/06 | Chỉ sửa code so danh sách khi đổi ngôn ngữ |
| TCUXUI_008 | 79 | NAV-SHELL-07 | Bỏ lần bấm Đánh giá hệ thống, chuyển bước 5–7 thành 4–6, giữ cả 12 đích |
| TCUXUI_011, 012, 033 | 82, 83, 104 | NAV-SHELL-11/12 | 13 → 12 icon và nhãn. Giữ các yêu cầu về độ rộng, F5, Reload, tab mới và đăng nhập lại |

Rà A29:I574 trước và sau khi ghi, 546 TC thuộc 23 module. Chỉ sửa 17 ô của 6 TC, không đổi TC_ID hoặc kết quả các vòng cũ. TCUXUI_006 đúng 1 active + 11 inactive. TCUXUI_025, 029, 030, 034, 035 đã đúng 12. Đối chiếu thêm TCINS_009, TCLANG_015/019/020/023/024, TCCOMPAT_001/007/008 và TCSEC_007. Giữ 13 dịch vụ Edge và 13 cột nhật ký xe. Đã đồng bộ 18 ô Review UI v2, xem requirements/CHANGELOG.md và 06 dòng 187. Không xóa chức năng EVAL-SYS ngoài sidebar.

## File đã thêm hoặc sửa

- NavBarPage.kt giữ MENU_EN và MENU_VI đúng 7 + 5, bỏ path của MenuItem và hằng dùng riêng để nhận diện mục thứ 13. Không thay đổi API typography.
- LayoutUxUiTest.kt so chính xác toàn bộ danh sách. Giữ kiểm trạng thái link và nhãn nhóm nằm giữa User Management và FaceID. Bỏ SidebarMenu.kt và lượt đổi ngôn ngữ phụ.
- Cập nhật PLAYBOOK, TRANG_THAI, TONG_HOP_AUTOMATION, requirements/CHANGELOG và handoff/TCUXUI.

## Lệnh chạy

```
gradlew.bat --offline :tests:compileTestKotlin :tests:test --test-dry-run :tests:secretScan
```

## Kết quả topic code chạy

| Phạm vi | Kết quả | Ghi chú |
| --- | --- | --- |
| Toàn project, bộ lọc mặc định | Compile, dry-run và secretScan đạt | 240 mã TC_ID, gồm 36 TCUXUI. Không chạy nghiệp vụ. |

## Muốn reviewer soi kỹ

Kiểm tính đầy đủ của 7 + 5, thứ tự đúng ảnh, không lọc bỏ mục lạ để pass. Rà đánh số bước 008 và tác động đến 003, 006, 025, mobile. Chỉ kiểm offline.

## Đã xử lý review

Review độc lập Đạt trên code `eabf432`, commit review `2d3f05c` ở nhánh `review/sidebar-12-dec21`. Đọc bằng `git show 2d3f05c:docs/automation/handoff/REVIEW_TCUXUI_12_DEC21.md`. Cả hai lượt kiểm offline với HTML giả lập đều khớp danh sách EN/VI, badge, nhãn nhóm, trạng thái bấm và phát hiện thiếu, trùng, sai thứ tự, mục dư. Chưa chạy nghiệp vụ.
