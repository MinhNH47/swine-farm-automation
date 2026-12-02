<!-- File luật chung cho mọi agent (ChatGPT đọc trực tiếp, Claude nạp qua CLAUDE.md). Chỉ sửa luật chung ở đây. -->

## Bắt đầu topic, phiên mới
- Đọc `docs/automation/TRANG_THAI.md` (tiến độ, kết quả test, việc đang chờ, hàm đã xóa cần khôi phục), rồi `docs/automation/PLAYBOOK.md`.

## Phân vai
- Từ 02/12/2026 mỗi module có 2 topic:
  - **Topic code — ChatGPT**: đọc TC trên Google Sheet, viết và sửa code, chạy thử, viết file bàn giao `docs/automation/handoff/<MÃ_NHÓM>.md` (mẫu A), commit trên nhánh của module (không push), giữ `docs/automation/PLAYBOOK.md` và `docs/automation/TRANG_THAI.md`.
  - **Topic review — Claude**: review commit được báo (bảo mật, luồng code, logic, đối chiếu từng bước với sheet), chạy test kiểm chứng, phân loại TC lỗi, kết luận Đạt / Cần sửa và giao việc tiếp theo trong `docs/automation/handoff/REVIEW_<MÃ_NHÓM>.md` (mẫu B). Không sửa code của topic code; chỉ commit file REVIEW. Đề xuất cho PLAYBOOK ghi trong file REVIEW.
- Tạm thời từ 02/12/2026 (Claude nghỉ): ChatGPT làm cả topic code và topic review theo `docs/automation/handoff/PROMPT_CHATGPT_SOLO.md`, vẫn tách bước code và bước review.
- Mỗi topic dùng 1 worktree riêng. Topic review không checkout, không chạy Gradle trong worktree của topic code đang làm dở (chạy kiểm ở worktree hoặc bản clone riêng).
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

## Nguồn requirement (Review UI v2)
- File đang dùng: Google Sheet [Review_UI_v2_Swine_Farm](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit), spreadsheetId `1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s` (chuyển từ xlsx ngày 01/12/2026). Đọc bằng Google Sheets `get_values`.
  - Đọc các sheet: 01 Danh mục màn hình, 02 Quy tắc chung, 03 Requirement (theo Req ID), 05 Ghi chú dev - API, 07 Câu hỏi.
- Không dùng làm requirement:
  - bản xlsx cũ `Review_UI_v2_Swine_Farm.xlsx` (Drive fileId `1tvDoMs47i6tk_q1E2Z_IC0McvFoBwFLR`), chỉ còn để lưu trữ;
  - file "Tổng hợp Review UI Swine Farm_v1" (`14r23krnH4mYZ4v5rGGhqsIsfEZG7BiB6FNJ1dlqFzvk`, Sheet1): không đọc, không đồng bộ vào.
- Testcases là requirement chốt. Review UI v2 lệch Testcases thì sửa Review UI v2 theo Testcases.

## Sửa trực tiếp trên sheet (Testcases, Review UI v2)
- Từ 01/12/2026 sửa thẳng trên Google Sheet, không xuất CSV đề xuất (thư mục `requirements/sync/` chỉ còn lịch sử).
- Trước khi ghi: đọc lại ô, so với nội dung đã đối chiếu; ô đã đổi thì dừng, báo người dùng.
- Ghi bằng `update_values`, hoặc `update_spreadsheet` (`updateCells`, `fields: userEnteredValue` để giữ định dạng). Sau khi ghi, đọc lại từng ô.
- Ghi mỗi lần sửa vào `docs/automation/requirements/CHANGELOG.md` (ô, trước → sau, lý do).
- Điểm cần người dùng chốt (đổi nghĩa requirement, bỏ hoặc thêm TC) thì hỏi trước, không tự ghi.

## Chạy test
- Chạy 1 class: `gradlew.bat :tests:test --tests "*LayoutUxUiTest"`; 1 TC: `--tests "*LayoutUxUiTest.TCUXUI_001"`.
- Cấu hình lấy từ `.env` ở gốc project (mẫu: `.env.example`). Báo cáo ghi vào `reports/`.
- Report Allure HTML: `gradlew.bat :tests:allureReport` → `tests/build/reports/allure-report/allureReport/index.html`.

## Bảo mật
- Không đọc, in, chép hay trích nội dung `.env`; test tự nạp file này qua `EnvConfig`.
- Mật khẩu (`*_PASS`) chỉ khai báo trong `.env` hoặc biến môi trường, không truyền qua `-P`, không ghi vào log, message assertion, `@DisplayName`, Allure attachment, screenshot, video. Trace chỉ lưu qua `BrowserConfig.stopTracing` (tự che `*_PASS`, PB-015).
- Không commit `.env`, `reports/`, trace, video.
- **Bước quét lộ mật khẩu** `gradlew.bat :tests:secretScan` (`core/tools/SecretScan`): tự chạy sau mỗi lần `:tests:test`, có vi phạm thì build lỗi. Chạy thêm 1 lần trước mỗi commit; phải ra "Secret scan: đạt". Quét:
  - giá trị mọi `*_PASS` (nguyên văn, escape JSON, mã hóa URL) trong mọi file git có thể commit, `reports/` (cả trong zip trace), kết quả test của Gradle;
  - file cấm bị git theo dõi (`.env`, `reports/`, `*.zip`, `*.webm`); khóa `*_PASS` có giá trị trong `.env.example`;
  - code Kotlin chèn mật khẩu vào chuỗi (`"${c.password}"`), đưa mật khẩu vào `log`/`println`, viết cứng URL hoặc IP, bật cứng `setIgnoreHTTPSErrors(true)`.
- Kết quả quét chỉ nêu file, dòng, tên khóa. Báo vi phạm: xóa file kết quả bị lộ, sửa nguồn rò rỉ, chạy lại tới khi đạt.

## Chất lượng code (mọi module)
- Dùng lại hàm sẵn có, không viết bản thứ 2:
  - chờ: `BasePage.waitUntil`, `waitForPath`, `appears`, `waitForUrlPath` (PB-002); không `Thread.sleep`, không tự bắt `TimeoutError` trong test;
  - màu: `CssColor.Rgba.matches(hex)` khi TC có mã; `isRed`, `isGray`, `isDark`, `isBlue` khi TC chỉ nêu tên màu;
  - vị trí, kích thước: `tests/support/Boxes.kt` (`near`, `sameBox`, `below`, `leftOf`, `sameRow`); màu theo mã: `AppTest.assertColor`;
  - API: client trong `api/client` chỉ gọi endpoint; đọc JSON trong `api/spec` (`ResponseSpec`, `LoginResponseSpec`, `UserListSpec`, `JsonFields`); token qua `AppTest.tokenOf`, danh sách tài khoản qua `AppTest.userDirectory`;
  - lỗi mạng của API: `BaseApiClient` đã đổi thành thông báo chỉ có method và path, test không bọc thêm `try/catch`.
- Không để code chết: hàm, tham số, import không ai dùng thì xóa (ghi vào `TRANG_THAI.md` mục 6 nếu TC sau cần).
- Không `println`; ghi log bằng `log` của `BaseTest` với placeholder `{}`.
- Null: dùng `org.junit.jupiter.api.assertNotNull` (bản Kotlin, smart cast) thay cho cặp `assertNotNull` + `requireNotNull` hay `!!`.
- `assertAll` chỉ dùng khi gom từ 2 assertion; 1 assertion thì viết thẳng, thông báo bắt đầu bằng "Bước N:".
- Page object: `locator.isVisible` đã trả false khi không có phần tử, không viết thêm `count() > 0 &&`; locator dùng 2 lần trở lên thì tách hàm private.
- Hằng số, chuỗi của TC (màu, nhãn, path) đặt trong `companion object` của page hoặc test, không lặp chuỗi.

## Git (áp dụng cho Claude và ChatGPT/Codex)
- Commit message (tiêu đề, thân, trailer) và mô tả PR không ghi công hay nhắc tới AI: không có dòng `Co-Authored-By`, `Generated with …`, `Signed-off-by` của agent; không nhắc tên Claude, ChatGPT, Codex, Anthropic, OpenAI.
- Tác giả, người commit là tài khoản git đã cấu hình trên máy (`git config user.name`, `user.email`); không đổi, không truyền `--author`.
- Commit message chỉ mô tả thay đổi trong code, tài liệu (ví dụ "Automate TCLOG_008–016", "Fix sidebar wait in TCUXUI_012"), không ghi ai viết hay ai review.
- Không dùng đại từ nhân xưng (tôi, mình, chúng tôi, I, we): bỏ chủ ngữ, chỉ giữ hành động. Ví dụ "Tôi commit code" → "Commit code".
- Quy định này chỉ áp cho commit (message, tác giả, file IDE của công cụ AI). Phần phân công Claude / ChatGPT trong tài liệu giữ nguyên.
- Hook `commit-msg`, `pre-push` trong `.git/hooks` (chung cho mọi worktree) từ chối commit, push vi phạm.

## Không được làm
- Không hardcode URL/credential trong test file
- Không gọi trực tiếp Playwright (`Page`, `Locator`) từ test class (phải qua Page Object)
