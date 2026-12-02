# Prompt cho ChatGPT — tự code và tự review (từ 02/12/2026, trong lúc Claude tạm nghỉ)

Tuần này ChatGPT làm cả topic code và topic review. Vẫn giữ 2 bước tách biệt: code xong, commit, rồi review lại chính commit đó như một reviewer độc lập, ở worktree khác.

## 1. Đọc trước khi làm
- `AGENTS.md`: quy tắc chung, đặc biệt mục **Bảo mật**, **Chất lượng code**, **Git**, **Sửa trực tiếp trên sheet**.
- `docs/automation/TRANG_THAI.md`, `docs/automation/PLAYBOOK.md`.
- `docs/automation/handoff/README.md`: mẫu A (bàn giao), mẫu B (REVIEW), checklist review.
- `docs/automation/handoff/REVIEW_TCLOG_N1_N5.md` mục "Lượt 2": việc TCLOG còn mở.
- `docs/automation/requirements/TCLOG.md`, `CHANGELOG.md`: requirement đã chốt, điểm còn mở.

## 2. Thư mục làm việc (cùng 1 repo git)
| Worktree | Dùng cho | Trạng thái 02/12/2026 |
|---|---|---|
| `D:\Java\Project\SwineFarm` | topic code TCUXUI | nhánh `master`; code TCUXUI đang làm dở, chưa commit (BellPanel, CameraApiClient, EventResponseSpec, LayoutPage, NavBarPage, EventsPage, `pages/camera/`, `EventUxUiSupport.kt`) |
| `D:\Java\Project\SwineFarm-review` | topic code TCLOG | nhánh `tclog-n2-n5`, commit `af91745` |
| `D:\Java\Project\SwineFarm-claude` | review và chạy kiểm | detached; `.env` là hard link tới `.env` gốc (mật khẩu mới) |

- Review luôn ở `SwineFarm-claude`: `git checkout --detach <hash>`. Không checkout, không chạy Gradle trong worktree của topic code đang làm dở.
- Code TCUXUI: trước commit đầu tiên, tạo nhánh riêng ngay trong worktree đang làm: `git switch -c tcuxui` (giữ nguyên thay đổi chưa commit); không commit thẳng vào `master`.
- `.env`: không đọc, in, chép. Rin tự chép `.env` mới sang `SwineFarm-review` (hiện ở đó còn mật khẩu cũ).

## 3. Vòng làm việc mỗi nhóm TC
1. **Code:** đọc TC trên sheet (cách đọc ở `AGENTS.md`, Test structure), viết code, chạy thử, viết `handoff/<MÃ_NHÓM>.md` theo mẫu A, chạy `:tests:secretScan`, commit code + bàn giao chung 1 commit.
2. **Review (bước riêng):** ở `SwineFarm-claude` checkout commit vừa làm; đọc lại sheet (không dựa vào trí nhớ lúc code); đối chiếu **từng bước, từng Expected, từng dữ liệu** với code; chạy `:tests:compileTestKotlin`, test của nhóm, `:tests:secretScan`; TC lỗi chạy lại 2 lần; ghi `handoff/REVIEW_<MÃ_NHÓM>.md` theo mẫu B, kết luận Đạt / Cần sửa.
3. Cần sửa: quay lại bước 1, review lượt mới ghi thêm mục "Lượt N" trong cùng file REVIEW. Không hạ mức lỗi Cao để cho qua; mục nào không tự gỡ được thì ghi rõ và hỏi Rin.
4. Đạt và `secretScan` đạt: báo Rin kèm hash. Chỉ push khi Rin yêu cầu (xem mục 5).

## 4. Checklist tự review (bổ sung cho checklist trong `handoff/README.md`)
Các lỗi đã gặp ở TCLOG, kiểm lại mỗi lượt:
- **Dữ liệu đúng nguyên văn sheet.** Không tự đổi chuỗi, token giả, email mẫu. Nếu buộc phải đổi, ghi lý do và hỏi Rin; Rin chốt thì sửa sheet.
- **Bước đúng sheet:** cùng tab hay tab mới; bấm menu hay mở URL; thứ tự bước; Expected kiểm đủ (họ tên, nhóm quyền, màu, chữ thông báo nguyên văn).
- **Không bỏ bước bằng tag:** `manual` chỉ cho TC cần người hoặc cấu hình đặc biệt mới chạy được; TC có bước kiểm tay vẫn chạy phần tự động. Không dùng tag `partial` để thay cho việc chưa làm.
- **Bí mật:** mọi chuỗi suy ra từ mật khẩu thật (đổi hoa thường, thêm khoảng trắng) cũng là bí mật; không đưa mật khẩu, token vào message assertion, log, `@DisplayName`, file REVIEW; khi chép dữ liệu sheet vào tài liệu, chạy `secretScan` trước khi commit.
- **Chất lượng:** không viết hàm trùng hàm sẵn có; page object đúng trang (sidebar → `NavBarPage`, header → `LayoutPage`, bảng event → `EventsPage`); không `!!`, không `println`, không `assertAll` 1 phần tử, không code chết.
- **Phân loại lỗi có bằng chứng cụ thể:** nêu đúng lỗi Console (URL, mã HTTP), đúng chữ thông báo web đang hiện, đúng màu đo được; ghi ảnh hưởng bảo mật (Không / Thấp / Cần dev xác nhận).
- Không chạy test cùng lúc với lượt chạy khác khi TC đụng dữ liệu dùng chung của tài khoản (PB-012).

## 5. Việc đang mở, theo thứ tự
1. **TCLOG (worktree `SwineFarm-review`, nhánh `tclog-n2-n5`):**
   - R2: TCLOG_026 thêm nguyên văn chuỗi 1 `' OR '1'='1' --` và chuỗi 2 `<script>alert(1)</script>` của sheet (dòng TCLOG_026, cột G), chạy ở UI (bước 2–5) và Request 1, 2 nguyên văn (bước 9–10), bỏ tag `partial`. Đây là dữ liệu kiểm thử đã chốt, chạy trên web test của dự án. Nếu không làm được, dừng và báo Rin, không thay bằng chuỗi khác.
   - Chuyển 3 hàm public mới của `LayoutPage` lên trên mục `Locator`.
   - R5: sau khi Rin chép `.env` mới sang `SwineFarm-review`, trả dữ liệu 30/31 ký tự của TCLOG_013 về đúng sheet, chạy `secretScan`.
   - Review lượt 3, ghi mục "Lượt 3" vào `REVIEW_TCLOG_N1_N5.md`. Đạt và `secretScan` đạt: push nhánh `tclog-n2-n5` lên `origin` (1 lệnh đẩy cả 2 repo: 47 công ty và 8885 cá nhân), kiểm 2 repo cùng hash bằng `git ls-remote`, báo Rin. Gộp vào `master` chỉ khi Rin yêu cầu.
2. **TCUXUI (worktree `SwineFarm`):** viết lại TCUXUI_009, 010, 012 theo `requirements/TCUXUI_N1.md` (requirement đổi 01/12), rồi TCUXUI_013–035; Rin sẽ cho review lại TCUXUI từ đầu. Code push 1 lần sau khi review Đạt và Rin yêu cầu.
3. **Chờ Rin chốt** (không tự quyết): bỏ qua hay sửa Expected cho TCLOG_001/026 (favicon 404), 006 (màu nền ô lỗi), 016 (chữ thông báo); giữ hay bỏ ý "tự bỏ khoảng trắng đầu, cuối" của Username; đích sau khi đăng nhập lại lúc hết phiên (TCLOG_019 bước 7); tài khoản `SF_OP8_*`, `SF_OP32_*` cho TCLOG_010.

## 6. Git
- Commit message chỉ mô tả thay đổi, không `Co-Authored-By`, không nhắc tên AI, không đại từ nhân xưng ("Commit code", không "Tôi commit code"). Hook `commit-msg`, `pre-push` sẽ chặn nếu vi phạm.
- Commit file theo đường dẫn cụ thể (`git add -- <file>`), không `git add -A` ở worktree có thay đổi của topic khác.
- Không push `master`, không force push, không viết lại lịch sử nếu Rin chưa yêu cầu.

## 7. Báo lại Rin
Ngắn gọn, tiếng Việt: hash, kết luận, bảng TC (Pass / Fail kèm nguyên nhân cụ thể), mục còn chờ Rin chốt.
