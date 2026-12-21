# Review TCUXUI

## Vòng 1 · 21/12/2026 · 0c92db8258d05013b84038f286e9e288c449ebc5 · Cần sửa

Đọc độc lập Testcases A72:I107 lúc 09:44 ICT và Review UI v2 NAV-SHELL-05/06/07/11/12/20/22. Đối chiếu cả bảy mã, tag, DisplayName, dữ liệu, bước và Expected với diff và helper. Giữ nguyên API dùng bởi TCDASH. Không có thay đổi bí mật, URL, tài khoản hay fixture web.

### Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
| --- | --- | --- | --- | --- |
| TCUXUI_001, 003, 005, 008, 011, 012, 033 | Dry-run | — | — | 35 mã được phát hiện toàn module, 7/7 trong phạm vi. Không chạy nghiệp vụ theo yêu cầu. |

Compile, diff --check, secretScan đạt. Task menuOffline từ init script tạm kiểm 41/41 fixture cho SidebarMenu.kt, gồm các vị trí EN/VI, thiếu, trùng, sai thứ tự, sai đường dẫn và tên đã loại. Fixture không đo hình học và khả năng bấm.

### Lỗi

| Mã | Mức | Loại | File và dòng | Mô tả, cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- |
| R1 | Cao | Logic | LayoutUxUiTest.kt 81–117 | TCUXUI_001 H72 bước 5 đếm mục bấm được. Link có icon, đúng tên và href nhưng pointer-events none vẫn vào danh sách 13. | Kiểm menuIsAvailable trên cả 13 link sau khi về EN. |
| R2 | Cao | Logic | LayoutUxUiTest.kt 96–110, 360–372 | TCUXUI_001/005 đặt nhãn APPLICATIONS hoặc ỨNG DỤNG giữa FaceID và Face Monitoring vẫn qua vì chỉ so nhãn dưới User Management và tách theo index. | Kiểm thêm FaceID nằm dưới nhãn ở cả hai ngôn ngữ, giữ vị trí mục mới tự do. |

### Phân loại TC lỗi

TCUXUI_001/005 có lỗ hổng assertion qua rà soát tĩnh. Chưa có kết quả web để phân loại lỗi sản phẩm. Các ca khác trong phạm vi không có phát hiện chặn. Nhãn EN và vị trí cụ thể chưa chốt. Việc nhận diện qua cùng pathname khi đổi ngôn ngữ là giả định cần xác minh trên QA.

### Đề xuất thêm vào PLAYBOOK

Gộp hai mục PB-042. Kiểm ranh giới nhóm qua vị trí nhãn ngoài thứ tự các link.

### Việc tiếp theo cho ChatGPT

Sửa R1 và R2 rồi gửi hash mới để kiểm lại. Chưa tích hợp hoặc chạy hồi quy TCDASH.

## Vòng 2 · 21/12/2026 · ae11bf2438818524b4f55530614fbdc048cde0c4 · Đạt

Đọc lại Testcases A72:I107 lúc 09:45 ICT. Cả 7 dòng thuộc phạm vi giữ nguyên A–I so với vòng 1. Rà diff từ 0c92db8, không còn phát hiện chặn bàn giao code sidebar.

### Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
| --- | --- | --- | --- | --- |
| TCUXUI_001, 003, 005, 008, 011, 012, 033 | Dry-run | — | — | Thu thập đủ 7 ca trong 35 mã TCUXUI. Không chạy web theo yêu cầu. |

Compile, git diff --check, 41/41 fixture offline của helper và secretScan đạt trên hash vòng 2. Chạy Gradle offline với :tests:compileTestKotlin :tests:test --test-dry-run --tests "*UxUiTest" :tests:menuOffline :tests:secretScan và init script tạm menu13-offline.gradle.

### Lỗi và phân loại

- R1 đã sửa tại LayoutUxUiTest.kt dòng 118. TCUXUI_001 kiểm cả 13 mục qua menuIsAvailable, gồm trạng thái hiển thị, enabled, pointer-events và opacity.
- R2 đã sửa tại LayoutUxUiTest.kt dòng 103 và 368. So hai biên User Management và FaceID bằng below ở EN và VI. Không ràng buộc vị trí Đánh giá hệ thống.
- Hai sửa đổi trên đã rà tĩnh. Các fixture chỉ kiểm danh sách, chưa đo DOM, màu, khả năng bấm hay điều hướng thật.

### Đề xuất thêm vào PLAYBOOK

Đã gộp PB-042. Không có đề xuất thêm.

### Việc tiếp theo cho ChatGPT

Bàn giao riêng commit đã review. TCDASH chỉ chạy hồi quy khi bản tích hợp chứa thay đổi này và được phép chạy QA. Giữ các điểm chưa chốt trong TCUXUI.md.
