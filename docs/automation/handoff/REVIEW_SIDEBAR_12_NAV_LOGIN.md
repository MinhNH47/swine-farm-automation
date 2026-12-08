# Review SIDEBAR_12_NAV_LOGIN

Commit `749be7406e0760ecb0fae263ee99ec1c2ed73cb2` · Ngày 08/12/2026 · Kết luận **Đạt về automation**

## Đối chiếu nguồn và code

Dò độc lập cột A xác nhận header ở dòng 29, TCUXUI ở 72–106, TCNAV ở 107–125 và TCLANG ở 126–149. Đọc A–I các ca đổi và các ca gọi chung helper, rồi đọc lại khi nhận hash. Tất cả ô đã đối chiếu giữ nguyên. So repo trước và sau sửa, đủ 78/78 mã, mỗi mã xuất hiện một lần và khớp tên hàm, tag cùng tiền tố DisplayName. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588)

| Phạm vi | Kiểm tra độc lập |
|---|---|
| Sidebar EN/VI | Danh sách dùng chung có 7 mục chính, 5 ứng dụng. TCUXUI_001 và 005 kiểm đúng thứ tự, icon và nhãn nhóm. 003 kiểm toàn bộ menu khi đổi ngôn ngữ. 006 kiểm đúng một mục active và 11 mục chữ xám. 008 mở 12 đích, giữ các bước shell, Network và Console. Cập nhật các phép kiểm trạng thái 011–012, 025, 029–030 và 033–035. |
| TCLANG | Những ca thao tác User Management, FaceID và PPE đã dùng tên mục đúng. Đối chiếu 003, 007, 015, 023–024 và các caller khác. 019–020 duyệt đúng 12 trang đã nêu, kiểm các tab của 5 ứng dụng, 3 màn hình ở bước 4 và Console. Mục thừa được ghi khi kết luận sau khi đã duyệt. Bỏ điểm dừng trang thứ 14. Thao tác rà chữ và tràn chữ bằng mắt vẫn theo F144–F145. |
| TCNAV_004 | Bước 1–3 giữ form bảo vệ, GET không token và dữ liệu ô điền. Bước 4 chờ `/camera-management` và bảng Camera trong 10 giây, kiểm mục tô xanh và thông báo lỗi. Bước 5 giữ POST và token khác rỗng. |
| TCNAV_005 | Bước 1–3 dùng ID từ event Seed đúng mô tả, kiểm form bảo vệ, GET 401, route chi tiết và AI Events tô xanh. Bước 4–6 đăng xuất, mở FaceID khi chưa đăng nhập, kiểm về đúng `/applications/faceid-access-control` và mục tô xanh sau Sign In. |
| TCNAV_006 và 008 | Giữ các đích Dashboard cho phiên hết hạn và đường dẫn sai theo I112 và I114. 008 bước 1 đã vào Dashboard ở lượt live. 006 chờ fixture thời hạn phiên. |
| Ngoài sidebar | Danh sách thay đổi không chạm hộp Thêm/Sửa camera. Mục “Mô hình AI” của hộp này vẫn thuộc quy trình camera theo lịch sử ngày 07/12. [Review UI v2, dòng 133](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=763434593&range=A133:E133) |

## Kết quả chạy

Checkout detached đúng commit trên worktree review. Compile và `git diff --check` đạt. Dry run theo ba package và tag, gồm `manual`, nhận 35 TCUXUI, 19 TCNAV và 24 TCLANG. Desktop Chrome headless, viewport 1440×900, mobile theo tag Chromium/WebKit. Các lượt dùng tài khoản chung nối tiếp code theo PB-012. Trình chạy nạp tệp cấu hình gốc qua EnvConfig và init script cục bộ.

| Nhóm | Khung GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| TCUXUI desktop | 10:31:13–10:31:51 | 1 | 9 | 0 | 0 |
| TCUXUI mobile | 10:31:51–10:32:09 | 0 | 4 | 0 | 0 |
| TCLANG phiên | 10:32:09–10:32:48 | 4 | 2 | 0 | 1 |
| TCLANG nội dung | 10:32:48–10:33:47 | 1 | 2 | 0 | 2 |
| TCLANG mobile | 10:33:47–10:34:25 | 0 | 4 | 0 | 0 |
| TCNAV 004, 005, 008 | 10:34:25–10:34:39 | 1 | 1 | 0 | 1 |
| **33 ca chính** | **10:31:13–10:34:39** | **7** | **22** | **0** | **4** |
| TCNAV_006 bổ sung | 10:34:39–10:34:48 | 0 | 0 | 0 | 1 |
| Chạy lại 22 Fail lần 2 | 10:34:48–10:36:43 | 0 | 22 | 0 | 0 |
| Chạy lại 22 Fail lần 3 | 10:36:43–10:38:42 | 0 | 22 | 0 | 0 |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCUXUI_004, TCLANG_001, 005–006, 008, 012, TCNAV_004 | Pass | — | — | TCNAV_004 về Camera Management, bảng hiện, mục tô xanh, qua các bước API. |
| TCUXUI_001, 005, 011–012 | Fail | Fail | Fail | Bước 1 thấy mục AIM thừa trong danh sách kỳ vọng. |
| TCUXUI_003 | Fail | Fail | Fail | Bước 6 đổi sang VI và vẫn có Thư viện mô hình AI. |
| TCUXUI_006, 008 | Fail | Fail | Fail | Bước 5. 006 thừa một mục chữ xám. 008 đã mở 12 đích rồi mới bắt mục thừa. |
| TCUXUI_025 | Fail | Fail | Fail | Bước 1 hiện Biosecurity Officer thay cho Farm Manager. Menu thiếu Edge Devices và vẫn có AI Model Library. Chưa đến lượt Pigpro và Operator. |
| TCUXUI_029–030 | Fail | Fail | Fail | Bước 5 drawer còn 13 mục. |
| TCUXUI_033 | Fail | Fail | Fail | Bước 2 sau F5 vẫn thu gọn 64 px, nút Expand sidebar. |
| TCUXUI_034–035 | Fail | Fail | Fail | Bước 1 drawer còn 13 mục. |
| TCLANG_003, 023–024 | Fail | Fail | Fail | Bước 2 sidebar VI còn Thư viện mô hình AI. |
| TCLANG_007 | Fail | Fail | Fail | Bước 2 tab B giữ EN khi tab A chuyển VI. |
| TCLANG_019–020 | Fail | Fail | Fail | Duyệt đủ 12 trang và các tab. Bước 1, 6 có lỗi Console, bước 2 còn AIM, 019 gặp lại mục này ở bước 7. |
| TCLANG_021 | Fail | Fail | Fail | Lượt đầu dừng bước 2 khi đăng nhập mobile. Hai lượt chạy lại đến bước 5, drawer không tự đóng. |
| TCLANG_022 | Fail | Fail | Fail | Bước 5 drawer không tự đóng. |
| TCNAV_008 | Fail | Fail | Fail | Bước 2 trang 404 vẫn có lỗi kỹ thuật và thiếu điều khiển về Dashboard. |
| TCLANG_002, 015 | Blocked | — | — | Bước 1 và 5 tương ứng, cần fixture MQTT cùng `SF_CAMERA_ID`. |
| TCLANG_018 | Blocked | — | — | Bước 1, cần camera “Cổng Gate 01 test” thuộc khu vực Văn phòng. |
| TCNAV_005 | Blocked | — | — | Chưa dựng được event Seed vì thiếu `SF_CAMERA_ID`. Lượt code chạy riêng phần FaceID bước 5–6 đạt. Chạy đủ 005 khi có fixture để kiểm cả đích event lẫn FaceID trong cùng ca. |
| TCNAV_006 | Blocked | — | — | Chờ `SF_SESSION_TTL_MINUTES` khớp môi trường. |

Quét tự động sau các lượt test và `gradlew.bat :tests:secretScan` trước commit đều đạt với bốn khóa mật khẩu.

## Lỗi và phân loại

| Phạm vi | Phân loại review | Bằng chứng |
|---|---|---|
| Sidebar thừa AIM | Lệch requirement trên web test | Tái hiện EN, VI và hai trình duyệt mobile. Các assertion lấy 12 mục trực tiếp từ baseline Testcases mới. |
| 025 | Tài khoản fixture sai vai trò, có lệch menu quan sát được | Cần đúng Farm Manager để kiểm quyền ba vai trò. |
| 033, TCLANG_007, 019–022 và TCNAV_008 | Lỗi sản phẩm ở bước được tái hiện | Kết quả cũ đã có lỗi 404, Console, đồng bộ tab hoặc drawer. 021 có thêm một lần đăng nhập mobile không thành công. |
| Các ca Blocked | Thiếu fixture hoặc cấu hình test | JUnit hiển thị skipped kèm lý do. Cột Blocked giữ riêng các ca này. |

## Việc tiếp theo

Chạy lại nhóm sidebar sau khi web test bỏ mục AIM. Bổ sung camera seed, camera dữ liệu pha ngôn ngữ, tài khoản Farm Manager và TTL test để đi tiếp các bước đã ghi. Phần rà chữ và tràn chữ của TCLANG_019–020 dùng bước thủ công trên sheet.
