<!-- File luật chung cho mọi agent (Codex đọc trực tiếp, Claude nạp qua CLAUDE.md). Chỉ sửa luật chung ở đây. -->

## Bắt đầu topic, phiên mới
- Đọc `docs/automation/TRANG_THAI.md` (tiến độ, kết quả test, việc đang chờ, hàm đã xóa cần khôi phục), rồi `docs/automation/PLAYBOOK.md`.

## Phân vai
- **Claude** đọc TC trên Google Sheet, viết và sửa code, chạy thử, giữ `docs/automation/PLAYBOOK.md` và `docs/automation/TRANG_THAI.md`.
- **Codex (ChatGPT)** quản lý chất lượng và tiến độ: review code của Claude (bảo mật, luồng code, logic), chạy test để kiểm chứng, xác nhận phân loại TC lỗi, kết luận Đạt / Cần sửa và giao việc tiếp theo cho Claude trong file REVIEW. Codex không sửa code, không sửa PLAYBOOK, không commit; đề xuất sửa ghi trong file REVIEW. Prompt khởi động session Codex: `docs/automation/handoff/PROMPT_CODEX.md`.
- Quy trình bàn giao, mẫu file và checklist review: `docs/automation/handoff/README.md`.

## Công nghệ
- Kotlin, Playwright for Java + JUnit 6, build bằng Gradle Kotlin DSL.
- Assertion: ưu tiên JUnit 6 (`org.junit.jupiter.api.Assertions`); chỉ dùng AssertJ khi JUnit 6 không đáp ứng được (so sánh collection, object phức tạp…), lúc đó mới thêm dependency `assertj-core`.
- Bài học đã rút ra khi viết và chạy test: `docs/automation/PLAYBOOK.md` (mã PB-xxx).

## Naming convention
- Test method: method name = TC_ID; `@DisplayName` = TC_ID + mô tả tiếng Việt
- Page object: suffix Page.kt, không chứa assertion

## Test structure
- Nguồn TC: Google Sheet Swine Farm TestCases, tab Testcases, cột B–I; mỗi TC 1 hàm test, @Tag và @DisplayName là TC_ID.
  - spreadsheetId `1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k`; sheet online luôn là bản mới nhất.
  - Đọc `Testcases!A1:A` để tìm dòng header (ô A = `TC_ID`, hiện là dòng 29) và dòng đầu, dòng cuối của module; rồi chỉ đọc `Testcases!A<đầu>:I<cuối>` (thêm tới cột Y nếu cần kết quả ROUND 1 ở R–Y).
  - Cột: A TC_ID, B Feature Module, C Scenario Type, D OS, E Test Scenario, F Pre-condition, G Data input, H Steps, I Expected result.
- Scenario Type → thêm @Tag("HappyCase") / @Tag("NegativeCase")...

## Chạy test
- Chạy 1 class: `gradlew.bat :tests:test --tests "*LayoutUxUiTest"`; 1 TC: `--tests "*LayoutUxUiTest.TCUXUI_001"`.
- Cấu hình lấy từ `.env` ở gốc project (mẫu: `.env.example`). Báo cáo ghi vào `reports/`.
- Report Allure HTML: `gradlew.bat :tests:allureReport` → `tests/build/reports/allure-report/allureReport/index.html`.

## Bảo mật
- Không đọc, in, chép hay trích nội dung `.env`; test tự nạp file này qua `EnvConfig`.
- Mật khẩu (`*_PASS`) chỉ khai báo trong `.env` hoặc biến môi trường, không truyền qua `-P`, không ghi vào log, message assertion, `@DisplayName`, Allure attachment, screenshot, video. Trace chỉ lưu qua `BrowserConfig.stopTracing` (tự che `*_PASS`, PB-015).
- Không commit `.env`, `reports/`, trace, video.

## Không được làm
- Không hardcode URL/credential trong test file
- Không gọi trực tiếp Playwright (`Page`, `Locator`) từ test class (phải qua Page Object)
