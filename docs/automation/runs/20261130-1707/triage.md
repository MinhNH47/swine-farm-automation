# Triage – TCUXUI nhóm 1 (30/11/2026)

Nguồn: `tests/build/test-results/test/*.xml`, `reports/screenshots/`, `reports/traces/<TC_ID>.zip`, aria snapshot `snapshot.md`, `snapshot-events.md`.

## Cụm lỗi

### C1 · L-LOC · TCUXUI_001–008, 010–012 (lần 1)
- Bằng chứng: TimeoutError 10 s khi chờ `getByRole(NAVIGATION).getByRole(LINK, name=/^\QDashboard\E(\s+\d+\+?)?$/)`; ảnh chụp lúc lỗi cho thấy sidebar đã hiện đủ.
- Nguyên nhân: `Pattern.quote` sinh `\Q…\E`; Playwright chuyển regex sang JavaScript, nơi `\Q…\E` không có nghĩa.
- Sửa: thêm `core/utils/TextMatch` (escape theo cú pháp chung Java/JS); `NavBarPage.menuItem`, `languageButton` dùng `TextMatch`.
- Kiểm: lần 2 không còn TimeoutError locator. **Giữ.**

### C2 · L-WAIT · TCUXUI_010 (lần 1)
- Bằng chứng: Bước 1 "Header không có chuông" ngay sau khi URL rời /login.
- Nguyên nhân: kiểm chuông trước khi SPA vẽ xong header; TC cho phép tối đa 10 giây.
- Sửa: `LayoutPage.waitForBell(10 s)`; `AppTest.loginAs` chờ sidebar hiện.
- Kiểm: lần 2 Bước 1 qua. **Giữ.**

### C3 · L-HARNESS · mọi TC đọc màu (lần 2)
- Bằng chứng: `TypeError: object is not iterable` ở mọi lệnh đọc màu.
- Nguyên nhân: `CssColor.of` viết hàm JS `([e, prop]) => …` trong khi `Locator.evaluate` truyền `(phần tử, tham số)`.
- Sửa: `(e, prop) => …`, truyền tên thuộc tính trực tiếp.
- Kiểm: lần 3: 4 Pass, hết TypeError. **Giữ.**

### C4 · L-HARNESS · TCUXUI_001, 004, 005, 010 (lần 3)
- Bằng chứng: "Màu nhãn nhóm: #62748E (oklch 0.554 0.046 257)", "Chữ nút VI: #90A1B9".
- Nguyên nhân: hàm `isGray` của test yêu cầu chênh lệch kênh ≤ 40; màu slate của Tailwind (xám ánh xanh) chênh 41–44. TC chỉ ghi "màu xám", không có mã hex.
- Sửa: `isGray` theo HSL: độ bão hòa ≤ 25%, độ sáng 30–90% (#62748E: 18%, #90A1B9: 23%). Expected không đổi.
- Kiểm: lần 4: 001, 004, 005 Pass; 010 hết lỗi màu dòng 2. **Giữ.**

### C5 · L-WAIT · TCUXUI_008 (lần 3, 4)
- Bằng chứng: "Face Monitoring: nền #165CF9 (a=251, oklab … / 0.98), mục có nền xanh: [Face Monitoring]"; lần 3 cùng hiện tượng ở "Camera Management".
- Nguyên nhân: mục menu có hiệu ứng chuyển màu nền; đọc màu giữa chừng.
- Sửa: `NavBarPage.clickMenu` chờ tối đa 2 s cho nền mục vừa bấm chuyển xong (không khẳng định; test vẫn tự kiểm màu).
- Kiểm: lần 5 TCUXUI_008 Pass; không TC nào từ Pass thành Fail. **Giữ.**

### C6 · P-BUG · TCUXUI_002 Bước 4
- Bằng chứng: header (phần tử cha của nút chuông rộng ≥ nửa viewport) cao 61 px; vùng nội dung bắt đầu ở y = 61 (`snapshot-events.md`).
- Expected: Computed height 64 px. Actual: 61 px. Bước 5–10 chưa chạy tới.

### C7 · P-BUG + L-DATA · TCUXUI_010 Bước 3
- Bằng chứng: đăng nhập bằng tài khoản Farm Manager (khác tài khoản System Admin), thẻ hiện "Admin User" / "Biosecurity Officer". `GET /api/users` bằng token Farm Manager: bản ghi của tài khoản này có `name = "Farm Manager"`, `role = "Farm Manager"`; không có bản ghi họ tên "Hoàng Thu Hà".
- P-BUG: thẻ tài khoản không hiện thông tin tài khoản đang đăng nhập (chữ cố định "Admin User" / "Biosecurity Officer"; "Biosecurity Officer" là bản tiếng Anh của chữ mẫu "Cán bộ ATSH").
- L-DATA: Pre-condition "tài khoản Farm Manager họ và tên Hoàng Thu Hà" chưa có trên web test (cần đổi tên hoặc tạo tài khoản; thao tác ghi dữ liệu, chờ duyệt).
- Bước 4–7 chưa chạy tới.

### C8 · P-BUG · TCUXUI_012 Bước 5
- Bằng chứng: sau F5 ở /users sidebar rộng 64 px; localStorage có khóa `cpf_sidebar_collapsed` (snapshot).
- Expected: trang tải lại, sidebar về mở rộng (256 px). Actual: vẫn thu gọn. Bước 6–10 chưa chạy tới.

## Quan sát cho nhóm sau

- Mục "AI Events" trên sidebar hiện số chưa đọc ("AI Events 1039") trong snapshot: TCUXUI_009 nhiều khả năng Fail khi chạy.
- Logo có alt "SW Command Center" (không phải chữ hiển thị; TCUXUI_003 kiểm chữ hiển thị nên Pass).
- Mỗi dòng trong hộp chuông là link `/events/<id>` (liên quan TCUXUI_019 "bấm dòng không chuyển trang").
- Bấm chuông đánh dấu đã đọc toàn bộ event (số 1039 về 0 trong lần khảo sát).
- Web test đang nhận event thật vài giây một lần ("Unrecognised person"): TC đếm số chưa đọc cần cô lập dữ liệu.
