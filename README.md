# CP Swine Farm System – automation

Test automation cho web CP Swine Farm System.
Ngôn ngữ: Kotlin. Thư viện: Playwright for Java, JUnit 6. Build: Gradle Kotlin DSL, JDK 25.

## Cài đặt lần đầu

1. Cài JDK 25. IntelliJ: File → Project Structure → SDK.
2. Cài trình duyệt cho Playwright (Chromium, WebKit):
   ```
   gradlew.bat :tests:installBrowsers
   ```
3. Tạo file `.env` ở thư mục gốc từ file mẫu, rồi điền URL và tài khoản 4 nhóm quyền:
   ```
   copy .env.example .env
   ```
   File `.env` nằm trong `.gitignore`, không commit.

Thứ tự đọc cấu hình: System property (`-PSF_...`) → biến môi trường → `.env` → mặc định.
Mật khẩu (`*_PASS`) không nhận qua `-P` để không lưu trong lịch sử lệnh; chỉ khai báo trong `.env` hoặc biến môi trường.

## Chạy

| Việc | Lệnh |
|---|---|
| Compile, không chạy test | `gradlew.bat build -x test` |
| 1 TC, hiện trình duyệt | `gradlew.bat :tests:test --tests "*LayoutUxUiTest.TCUXUI_002" -PSF_HEADLESS=false -PSF_SLOW_MO_MS=300` |
| Cả module theo tag | `gradlew.bat :tests:test -PincludeTags=TCUXUI` |
| Nhiều tag | `gradlew.bat :tests:test -PincludeTags=TCUXUI_001,TCUXUI_002` |
| Tra locator bằng Playwright codegen | `gradlew.bat :tests:codegen` (URL khác: `-PSF_URL=http://...`) |

Test gắn `@Tag("manual")` bị loại mặc định; muốn chạy thì thêm `manual` vào `-PincludeTags`.

## Kết quả

- Báo cáo HTML: `tests/build/reports/tests/test/index.html`
- Trace khi test lỗi: `reports/traces/<TC_ID>.zip`, mở bằng `npx playwright show-trace <file>` hoặc https://trace.playwright.dev.
  Mật khẩu (`*_PASS`) được che khi lưu; trace vẫn có thể chứa token phiên đăng nhập và dữ liệu trên trang: chỉ gửi cho người cần xem, không đính kèm vào kênh công khai.
- Ảnh chụp khi lỗi: `reports/screenshots/`
- Allure: test ghi dữ liệu vào `reports/allure-results` (cộng dồn qua các lần chạy; xóa thư mục này trước khi chạy nếu chỉ muốn xem 1 lần chạy).
  - Dựng report HTML: `gradlew.bat :tests:allureReport` → `tests/build/reports/allure-report/allureReport/index.html`
  - Dựng và mở trình duyệt: `gradlew.bat :tests:allureServe`

## Cấu trúc

Xem `structure.md`. Quy ước viết test: `AGENTS.md` (Claude nạp qua `CLAUDE.md`). Tiến độ, việc đang chờ: `docs/automation/TRANG_THAI.md`.
