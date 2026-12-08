# SIDEBAR_12_NAV_LOGIN — Sidebar và đường dẫn sau đăng nhập

Ngày 08/12/2026 · Đọc sheet từ 10:07 đến 10:27 GMT+7 · Header dòng 29 · Nhánh `fix/sidebar-login-expectations` từ `cb72154`

## Testcase

Đối chiếu cột A trước khi đọc A–I. Sidebar có 7 mục chính và 5 ứng dụng theo thay đổi ngày 07/12. Bước “Mô hình AI” trong hộp Thêm / Sửa camera vẫn thuộc quy trình camera. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588) · [Review UI v2, lịch sử dòng 133](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=763434593&range=A133:E133)

| Nhóm chạy | TC_ID | Dòng Testcases |
|---|---|---|
| UXUI desktop | 001, 003–006, 008, 011–012, 025, 033 | 72, 74–77, 79, 82–83, 96, 104 |
| UXUI mobile | 029–030, 034–035 | 100–101, 105–106 |
| Language phiên | 001–003, 005–008 | 126–128, 130–133 |
| Language nội dung | 012, 015, 018–020 | 137, 140, 143–145 |
| Language mobile | 021–024 | 146–149 |
| Điều hướng | 004–005, 008 | 110–111, 114 |

TCNAV_008 kiểm hồi quy nhánh đăng nhập về Dashboard ở bước 1. TCNAV_006 dùng cùng nhánh Dashboard cho ca hết hạn phiên.

## File đã thêm hoặc sửa

- `NavBarPage.kt` dùng chung danh sách EN/VI 12 mục và ranh giới 7 mục chính. Các thao tác đi đến màn hình cụ thể dùng tên menu.
- `LayoutUxUiTest.kt` và `MobileUxUiTest.kt` đối chiếu đúng số, thứ tự và trạng thái menu. 008 mở 12 đích rồi đối chiếu sidebar. 006 kiểm đúng 11 mục còn lại có chữ xám.
- `LanguageSessionTest.kt`, `LanguageContentTest.kt` và `LanguageMobileTest.kt` cập nhật đích User Management, FaceID và PPE. 019–020 vẫn duyệt 7 trang chính, 5 ứng dụng cùng các tab, dropdown, hộp thêm mới, cuộn ngang và Console. Giữ tag `partial` cho phần rà chữ và bố cục bằng mắt theo F144/F145.
- `NavigationTest.kt` dùng chung thao tác gửi form và chờ đích trong 10 giây. 004 kiểm route Camera Management và bảng hiện. 005 kiểm route có ID của event Seed và route FaceID Access Control, cùng mục tô xanh. 006 và 008 vẫn kiểm Dashboard khi sheet yêu cầu.
- `CameraManagementPage.kt` nhận diện bảng có cột Camera và thông báo lỗi hiện trên màn hình. `PLAYBOOK.md` và `TRANG_THAI.md` ghi lại thay đổi và bằng chứng chạy.

## Lệnh chạy

```powershell
.\gradlew.bat :tests:compileTestKotlin
.\gradlew.bat :tests:test --tests "*TCNAV_004" --tests "*TCNAV_005"
.\gradlew.bat :tests:test --tests "*TCLANG_019" --tests "*TCLANG_020"
.\gradlew.bat :tests:test --test-dry-run "-PincludeTags=TCUXUI,TCNAV,TCLANG,manual" --tests "com.nextrobotics.swinefarm.tests.uxui.*" --tests "com.nextrobotics.swinefarm.tests.lang.*" --tests "com.nextrobotics.swinefarm.tests.nav.*"
.\gradlew.bat :tests:secretScan
```

Lượt kiểm dùng bộ lọc `--tests "*TC_ID"` cho từng ID trong các nhóm trên. Desktop chạy Chrome headless, mobile dùng Chromium hoặc WebKit theo tag. Các nhóm dùng môi trường và tài khoản chung nối tiếp theo PB-012.

## Kết quả topic code chạy

Compile đạt. Dry-run phát hiện đủ 78 TC của ba module, kể cả ca có tag `manual`. Đối chiếu mã với cột A và các hàm, tag, DisplayName tại điểm gốc và sau sửa. Giữ đủ 78 mã, mỗi mã xuất hiện một lần. Secret scan đạt với 4 khóa mật khẩu.

| Nhóm | Khung chạy GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| UXUI desktop | 10:22:06–10:22:41, bổ sung 003 lúc 10:26:55–10:27:27 | 1 | 9 | 0 | 0 |
| UXUI mobile | 10:22:41–10:22:59 | 0 | 4 | 0 | 0 |
| Language phiên | 10:22:59–10:23:36 | 4 | 2 | 0 | 1 |
| Language nội dung | 10:23:36–10:24:41, chạy lại 019 lúc 10:26:55–10:27:27 | 1 | 2 | 0 | 2 |
| Language mobile | 10:24:41–10:25:48 | 0 | 4 | 0 | 0 |
| Điều hướng | 10:25:48–10:25:59 | 1 | 1 | 0 | 1 |
| **Tổng 33 ca** | **10:22:06–10:27:27** | **7** | **22** | **0** | **4** |

Lượt chạy đầu dùng môi trường chung từ 10:17:05 đến 10:20:34. Đã kết thúc lượt code lúc 10:27:27 ngày 08/12/2026.

| Kết quả | TC_ID và bước | Quan sát hoặc điều kiện chạy lại |
|---|---|---|
| Pass | TCUXUI_004, TCLANG_001, 005–006, 008, 012, TCNAV_004 | 004 điều hướng về Camera Management, bảng Camera hiện, mục menu tô xanh, không thấy lỗi trên trang. |
| Fail | TCUXUI_001, 005, 011–012 bước 1, 003 bước 6, 006 và 008 bước 5 | Web test còn AI Model Library hoặc Thư viện mô hình AI. 006 thấy 12 mục xám thay vì 11. 008 đã mở được cả 12 đích. |
| Fail | TCUXUI_029–030 bước 5, 034–035 bước 1 | Mobile vẫn có 13 mục, gồm mục Thư viện mô hình AI hoặc AI Model Library. |
| Fail | TCUXUI_025 bước 1 | Tài khoản cấu hình Farm Manager hiện là Biosecurity Officer. Menu thiếu Edge Devices và còn AI Model Library. Chạy lại khi có tài khoản đúng quyền. Chưa đến các lượt Pigpro và Operator. |
| Fail | TCUXUI_033 bước 2 | Sau F5 sidebar vẫn rộng 64px, Expected là mở rộng 256px. |
| Fail | TCLANG_003, 023–024 bước 2 | Sidebar VI còn mục Thư viện mô hình AI. |
| Fail | TCLANG_007 bước 2 | Tab B vẫn ở EN sau khi đổi sang VI ở tab A. |
| Fail | TCLANG_019 bước 1, 2, 6, 7 và TCLANG_020 bước 1, 2, 6 | Đã duyệt 12 trang và các tab ứng dụng. Sidebar thừa một mục, Console ghi lỗi ở Dashboard và trong lượt duyệt. Chạy phần rà tay theo F144/F145. |
| Fail | TCLANG_021 bước 2, TCLANG_022 bước 5 | Lượt cuối 021 dừng ở đăng nhập mobile. Lượt đầu tới bước 5 nhưng drawer vẫn hiện. 022 cũng còn drawer ở bước 5. |
| Fail | TCNAV_008 bước 2 | Bước 1 đã về Dashboard. Trang 404 có lỗi kỹ thuật và thiếu điều khiển về Dashboard. |
| Blocked | TCLANG_002 bước 1, TCLANG_015 bước 5 | Cần fixture MQTT với `SF_CAMERA_ID` để phát sự kiện. |
| Blocked | TCLANG_018 bước 1 | Cần camera `Cổng Gate 01 test` ở khu vực Văn phòng. |
| Blocked | TCNAV_005 tiền điều kiện Seed | Cần `SF_CAMERA_ID` cho event ở các bước 1–3. Kiểm tra riêng 5–6 đã đạt, gồm bảo vệ đường dẫn sau logout rồi quay lại đúng FaceID và tô xanh mục khi đăng nhập. |

## Muốn reviewer soi kỹ

- 004 cần kiểm đúng bảng Camera Management, mục tô xanh và thông báo trên trang sau khi route quay về đúng đích. 005 cần camera Seed để đi trọn hai lượt đăng nhập.
- Với 019–020, đối chiếu đủ 12 trang và các tab ứng dụng. Bước 4 giữ đúng ba màn hình Sự kiện AI, Camera Management và User Management. Phần rà tay vẫn theo sheet.
- Thu số lượng và tên thật của sidebar khi đánh giá lỗi sản phẩm. Web test ngày 08/12 vẫn hiện mục AI Model Library. 025 cần tài khoản Farm Manager đúng quyền để tiếp tục sang các vai trò sau.

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| — | — | Chờ kết luận review độc lập. |
