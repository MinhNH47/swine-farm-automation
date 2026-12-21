# Rà source sidebar 12 mục

21/12/2026 · Đọc Testcases lúc 14:17–14:18 ICT · Nhánh fix/sidebar-12-dec21 sau e47cf8f · REQ-TCUXUI-20261221-101934

## Testcase

| Mã | Dòng | Phần sửa |
| --- | --- | --- |
| TCINS_007 | 35 | So đủ 12 tên EN đúng thứ tự sau khi tải quyền. Duyệt 11 mục ở bước 5, Camera Wall riêng ở bước 6. Dùng lại visitSidebar từ fix/tcins17 để chờ tiêu đề mới khi nhãn khác tiêu đề, giữ kiểm path và thời hạn 10 giây. |
| TCINS_009 | 37 | Chờ quyền rồi dùng chung phép so 12 mục tại bước 5. |
| TCUXUI_006 | 77 | So cả 12 trước khi kiểm màu 11 mục còn lại, tránh bỏ sót User Management sai vị trí. |

## File đã thêm hoặc sửa

- InstallationApplicationTest.kt và LayoutUxUiTest.kt. Giữ MENU_EN, MENU_VI trong NavBarPage, 7 mục chính + 5 ứng dụng. Không thay đổi Testcases.
- Cập nhật PLAYBOOK, TRANG_THAI, TONG_HOP_AUTOMATION và bàn giao này. Rà source hiện hành gồm 125 tệp Kotlin, 7 tệp Gradle Kotlin, script và tài nguyên. Các bản lịch sử ở worktree khác không phải bản tích hợp.

## Lệnh chạy

```
gradlew.bat --offline :tests:compileTestKotlin :tests:test --test-dry-run :tests:secretScan
```

## Kết quả topic code chạy

Compile, dry-run nhận 240 mã gồm cả 3 mã trên, secretScan đạt. Không chạy nghiệp vụ.

## Muốn reviewer soi kỹ

Kiểm bước 5–6, đủ 11 + Camera Wall, đúng thứ tự 12 mục và trường hợp nhãn khác tiêu đề. Không chạy nghiệp vụ.

## Đã xử lý review

Đạt trên 31d6308, commit review 237af95. Compile, dry-run 240 mã và secretScan đạt. TCINS_007 so với href đối với route chưa có chuẩn độc lập. Chưa chạy web.
