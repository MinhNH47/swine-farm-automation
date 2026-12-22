<!-- File luật chung cho mọi agent (ChatGPT đọc trực tiếp, Claude nạp qua CLAUDE.md). Chỉ sửa luật chung ở đây. -->

## Bắt đầu topic, phiên mới
- Khi Rin yêu cầu review tiến độ hoặc báo cáo kết quả automation, lấy số ca, nhánh, kết luận và kết quả chạy từ `docs/automation/TONG_HOP_AUTOMATION.md`. Khi có hash mới hoặc thiếu dữ liệu, chỉ đối chiếu bàn giao và diff của module liên quan. Review code mới vẫn theo quy trình độc lập bên dưới.
- Đọc `docs/automation/TRANG_THAI.md` (tiến độ, kết quả test, việc đang chờ, hàm đã xóa cần khôi phục), rồi `docs/automation/PLAYBOOK.md`.
- Với Testcases hoặc Review UI, theo mục “Đồng bộ thay đổi giữa IntelliJ và app chat” để lấy phần mới của module từ mốc bàn giao trước.

## Phân vai
- Mỗi yêu cầu viết automation TC cho một module dùng đúng hai agent, một agent code và một agent review độc lập.
  - **Agent code** đọc Testcases trên Google Sheet, viết và sửa code, chạy kiểm, cập nhật `docs/automation/PLAYBOOK.md`, `docs/automation/TRANG_THAI.md` và bàn giao theo mẫu A tại `docs/automation/handoff/<MÃ_NHÓM>.md`. Chạy `:tests:secretScan` trước khi commit code và bàn giao trên nhánh module.
  - **Agent review** đọc sheet độc lập, kiểm đúng commit bàn giao trên worktree riêng, đối chiếu từng bước, dữ liệu và Expected. Rà code smell, boilerplate, luồng thực thi, logic assertion và bảo mật. Chạy test kiểm chứng và `:tests:secretScan`, phân loại lỗi, ghi kết luận Đạt hoặc Cần sửa trong `docs/automation/handoff/REVIEW_<MÃ_NHÓM>.md` theo mẫu B. Chỉ sửa và commit file REVIEW.
- Mỗi agent dùng worktree riêng. Agent review chạy Gradle ở worktree review sau khi agent code bàn giao commit. Xếp lịch riêng các lượt test dùng chung dữ liệu tài khoản (PB-012).
- Khi kết luận Cần sửa, agent code xử lý hoặc ghi rõ điểm còn vướng rồi chuyển commit mới cho agent review. Báo hash code, hash review, kết quả kiểm chứng và các mục cần người dùng chốt. Push khi người dùng yêu cầu.
- Khi bàn giao code, có kết luận review mới hoặc tích hợp nhánh, đầu mối bàn giao cập nhật dòng module trong `docs/automation/TONG_HOP_AUTOMATION.md` từ bằng chứng của lượt đó.
- Quy trình bàn giao, mẫu file và checklist review: `docs/automation/handoff/README.md`.

## Công nghệ
- Kotlin, Playwright for Java + JUnit 6, build bằng Gradle Kotlin DSL.
- Assertion: ưu tiên JUnit 6 (`org.junit.jupiter.api.Assertions`); chỉ dùng AssertJ khi JUnit 6 không đáp ứng được (so sánh collection, object phức tạp…), lúc đó mới thêm dependency `assertj-core`.
- Bài học đã rút ra khi viết và chạy test: `docs/automation/PLAYBOOK.md` (mã PB-xxx).

## Sidebar đã chốt ngày 21/12/2026
- REQ-TCUXUI-20261221-101934, NAV-SHELL-05/11/20. System Admin có đúng 12 mục (7 chính + 5 ứng dụng), không có Đánh giá hệ thống, Restricted Zone hay AI Model Library. Dùng NavBarPage.MENU_EN, MENU_VI và ADMIN_MENU_COUNT. Các role khác theo phân quyền riêng.
- Khi thêm module hoặc sửa điều hướng, kiểm thứ tự, nhóm và nhãn theo Testcases live. Không áp lại yêu cầu 13 mục trong lịch sử. Nếu thay đổi đã chốt, cập nhật đồng thời TCINS, TCUXUI, TCLANG và rà nơi gọi ở TCLOG, TCNAV, TCDASH.

## Naming convention
- Mỗi ca automation lấy `TC_ID` từ cột A của tab Testcases live. Tên hàm `@Test` và `@Tag("TC_ID")` phải dùng đúng mã đó. `@DisplayName` bắt đầu bằng cùng mã, sau đó là mô tả tiếng Việt của kịch bản.
- Page object: suffix Page.kt, không chứa assertion

## Test structure
- Nguồn TC: [Swine Farm TestCases — tab Testcases](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588), cột A–I. Mỗi TC_ID có đúng một hàm test trong phạm vi đã bàn giao.
  - spreadsheetId `1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k`; sheet online luôn là bản mới nhất.
  - Khi làm nhóm mới hoặc vị trí dòng đã dịch, dùng cột A để xác định header (`TC_ID`) và dòng đầu/cuối của nhóm. Sau đó chỉ đọc A–I của nhóm cần làm (đọc thêm R–Y nếu cần kết quả ROUND 1). Khi nối tiếp một thay đổi đã có bàn giao, xác nhận TC_ID ở các dòng được chỉ ra và chỉ mở rộng phạm vi khi cần.
  - Cột: A TC_ID, B Feature Module, C Scenario Type, D OS, E Test Scenario, F Pre-condition, G Data input, H Steps, I Expected result.
- Trước bàn giao và khi review, đối chiếu tập TC_ID theo phạm vi với cột A, kiểm mã thiếu, dư hoặc trùng. So tên hàm, tag và tiền tố DisplayName của từng ca, đồng thời đối chiếu kịch bản với E–I. Khi sheet đánh lại mã, dò theo nội dung kịch bản, ghi mã cũ → mã live và cập nhật tên hàm, tag, DisplayName, bộ lọc và bàn giao liên quan. Nếu chỉ đổi số dòng, giữ mã khớp cột A.
- Scenario Type → thêm @Tag("HappyCase") / @Tag("NegativeCase")...
- Khi ghi kết quả lên Testcases, lưu mã lúc chạy, mã hiện tại, ngày, commit automation, phạm vi đã kiểm và dấu vân tay B–I theo [Đối chiếu TC_ID và kết quả](docs/automation/requirements/RESULT_MAPPING.md). Dò lại cột A và đối chiếu kịch bản trước khi ghi. Nếu Steps, Data input hoặc Expected đổi, giữ kết quả cũ trong lịch sử và ghi trạng thái mới khi có bằng chứng cho kịch bản hiện tại.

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
- Sau khi đọc lại khớp, ghi thay đổi vào nhật ký theo quy trình bên dưới (ô, trước → sau, lý do).
- Điểm cần người dùng chốt (đổi nghĩa requirement, bỏ hoặc thêm TC) thì hỏi trước, không tự ghi.

## Đồng bộ thay đổi giữa IntelliJ và app chat

- Claude và ChatGPT dùng chung hai Google Sheet ở trên. Chi tiết thay đổi nằm ở [`docs/automation/requirements/CHANGELOG.md`](docs/automation/requirements/CHANGELOG.md). [Tab 06 Lịch sử thay đổi của Review UI v2](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=763434593) là nơi tra cứu chung khi phiên chat không có repo hoặc repo đang ở bản cũ.
- Phiên sửa giữ một mã thay đổi cho cả quyết định, các ô trên hai sheet và phần viết lại automation nếu có. Đầu mối bàn giao cập nhật cùng mã sau khi đọc lại sheet, commit code và có kết luận review. Ghi rõ phần còn chờ và việc tiếp theo. Phiên app có quyền ghi sheet nhưng thiếu quyền repo ghi `Chờ ghi MD` để phiên IDE bổ sung.
- Phiên tiếp nhận tìm mục mới theo module, TC_ID, Req ID hoặc mã thay đổi kể từ mốc đã đọc. Dùng các địa chỉ ô và ID trong mục đó để đọc đúng phần liên quan trên sheet live. Khi dòng dịch, dò lại ID ở cột A của tab tương ứng. Review vẫn đọc độc lập các TC thuộc phạm vi bàn giao.
- Giữ một phiên ghi cho cùng phạm vi tại một thời điểm. Nếu nội dung đã đổi từ lúc đối chiếu, dừng ghi vào ô xung đột và báo Rin bằng mã thay đổi, ID và ô cụ thể. Xem mẫu ghi và cách nối tiếp trong `CHANGELOG.md`.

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
