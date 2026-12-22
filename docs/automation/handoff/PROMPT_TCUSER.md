# Prompt automation TCUSER – User Management

Soạn ngày 22/12/2026 từ Testcases `A318:I348`, Review UI v2 (tab 02, 03, 05, 06, 08) và code tại `c4d1143`. Dán toàn bộ phần dưới đường kẻ vào session code.

---

Tiếp tục automation CP Swine Farm trên project SwineFarm trong IntelliJ. Module: **TCUSER – User Management**, TCUSER_001–031, 31 TC, chưa có code.

## 1. Đọc trước

- `AGENTS.md`, `docs/automation/TRANG_THAI.md`, `PLAYBOOK.md`, `TONG_HOP_AUTOMATION.md`, `requirements/CHANGELOG.md`, `handoff/README.md`.
- `handoff/CAM22.md`, `REVIEW_CAM22.md`, `REVIEW_INTEGRATION22.md` để theo cách bàn giao gần nhất.
- PLAYBOOK cần áp dụng: PB-002, 012, 013, 015, 016, 017, 018, 020, 025, 028, 032, 033, 035, 039, 042.
- [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit): dò cột A tìm TCUSER (ngày 22/12 ở dòng 318–348), đọc A–I. Đây là nguồn chốt.
- [Review UI v2](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit): tab 02 (GEN-02, 03, 04, 07, 12), 03 (USER-LIST-01–27, USER-GROUP-01–16), 04, 05 (dòng USER-LIST, USER-GROUP), 06 (dòng 188 và mới hơn), 07, 08.

## 2. Nhánh và worktree

- Nền: `integration/automation`, mốc `c4d1143`. Kiểm tra commit mới nhất và working tree thực tế trước khi tách nhánh.
- Nhánh `tcuser`, worktree `D:\Java\Project\SF22user`. Agent review dùng worktree riêng `D:\Java\Project\SF22user-review`.
- `D:\Java\Project\SwineFarm` đang có thay đổi chưa commit của session khác, gồm `BaseTest.kt`, `LoginPage.kt`, `LoginSessionTest.kt`, `PLAYBOOK.md`, `TRANG_THAI.md`, `TONG_HOP_AUTOMATION.md`. Giữ nguyên, không stash, không commit hộ.

## 3. Quy tắc chung

1. Dùng đúng hai agent, code và review độc lập, theo `AGENTS.md`.
2. Đối chiếu từng Pre-condition, Data input, Steps, Expected với test. Mỗi bước có Expected phải có assertion, thông báo bắt đầu bằng "Bước N:".
3. Tên hàm, `@Tag`, tiền tố `@DisplayName` đúng TC_ID ở cột A. Thêm tag theo Scenario Type.
4. Không tạo placeholder để tăng số lượng. TC làm được một phần thì gắn `partial` và ghi rõ bước còn thiếu.
5. Test không gọi `Page`, `Locator`. Page Object không chứa assertion. Không `Thread.sleep`, `println`, `!!`.
6. Không truy cập production. Không đọc `.env`. Không hardcode URL, tài khoản, mật khẩu.
7. Chỉ thay đổi dữ liệu trên QA, có fixture riêng và hoàn nguyên kể cả khi test lỗi giữa chừng.
8. Commit trên nhánh `tcuser`. Chưa merge, chưa push, chưa sửa Google Sheets.
9. Chỉ ghi Pass cho test đã thực sự chạy thành công. Compile và dry-run ghi riêng.

## 4. Phạm vi 31 TC

| Đợt | TC_ID | Nội dung | Req ID |
|---|---|---|---|
| 1. Hiển thị, lọc, quyền xem | 001 | Bố cục EN | USER-LIST-01, 02, 03, 05, 07, 08 |
| | 002 | Chữ VI, đổi ngôn ngữ không gọi `/api` | USER-LIST-01, 03, 05, 07, 08, 14, 23; USER-GROUP-01, 02, 04, 05; GEN-03 |
| | 003 | Số ở tab, box, bảng khớp API | USER-LIST-02, 04, 09 |
| | 004 | Tìm, lọc kết hợp, đặt lại | USER-LIST-06 |
| | 005 | Khung nhóm đang đăng nhập, 4 role | USER-LIST-07, 12 |
| | 007 | Cột thao tác của Farm Manager | USER-LIST-11, 13 |
| | 009 | Hộp xem chỉ đọc | USER-LIST-13 |
| | 010, 011 | Hộp thêm, ô nhóm quyền theo role | USER-LIST-14, 15 |
| | 012 | Bỏ trống ô khi tạo | USER-LIST-16 |
| | 019 | Hộp xác nhận xóa, chỉ hủy | USER-LIST-23; GEN-12 |
| | 022, 023 | Tab nhóm quyền, số người dùng | USER-GROUP-01, 02, 03, 04 |
| | 024, 025 | Bảng quyền, hộp chỉnh sửa quyền | USER-GROUP-05, 06, 07, 09, 10, 11 |
| 2. Tài khoản tạm | 006 | Đăng nhập cuối | USER-LIST-10 |
| | 008 | Pigpro, Operator và API 403 | USER-LIST-11, 12 |
| | 013, 014, 015 | Email trùng, email sai, mật khẩu sai | USER-LIST-17, 18, 19 |
| | 016, 017 | Tạo, hủy tạo | USER-LIST-20, 21 |
| | 018 | Sửa người dùng | USER-LIST-22 |
| | 020 | Xóa, phiên đang mở nhận 401 | USER-LIST-24 |
| | 021 | Đổi nhóm của tài khoản đang đăng nhập | USER-LIST-25 |
| 3. Đổi quyền nhóm | 026 | Operator khóa ở "Không", System Admin cố định | USER-GROUP-12, 15 |
| | 027 | Lưu, hủy quyền nhóm | USER-GROUP-13 |
| | 028 | Quyền mới áp cho phiên đang mở | USER-GROUP-14 |
| | 029 | Farm Manager không sửa được quyền | USER-GROUP-09 |
| 4. Điện thoại | 030, 031 | Android, iOS, màn dọc và ngang | USER-LIST-26; USER-GROUP-16 |

USER-LIST-27 (mở khóa, tạm ngưng, đổi mật khẩu) chưa có TC. Ghi vào báo cáo, không tự thêm TC.

Làm theo thứ tự đợt. Mỗi đợt compile, dry-run và `secretScan` đạt rồi mới sang đợt sau.

## 5. Thiết kế code

Dùng lại:

- `AppTest`: `loginAs`, `newSecondSession`, `tokenOf`, `userDirectory`, `assertColor`, `assertAdminMenu`.
- `NavBarPage.USER_MANAGEMENT_EN`, `USER_MANAGEMENT_VI`; `ConfirmDialogPage` cho hộp xóa; `LoginPage`, `Boxes.kt`, `BasePage.waitUntil`, `appears`.
- `UserApiClient`, `UserListSpec`, `CameraManagementPage` (cho TCUSER_028).

Session này chịu trách nhiệm chính, tạo mới hoặc mở rộng:

- `pages/user/UserManagementPage.kt`: đầu trang, tab, box, thanh lọc, bảng, icon thao tác.
- `pages/user/UserFormPage.kt`: hộp thêm, sửa, xem.
- `pages/user/PermissionGroupsPage.kt`: 4 thẻ, bảng quyền, hộp chỉnh sửa quyền.
- `UserApiClient`, client và spec cho `GET /api/permission-groups`.
- `UserListSpec`: thêm `lastLogin`, trạng thái, id. Trường mới có giá trị mặc định để TCLOG, TCINS, TCLANG, TCUXUI không đổi hành vi.
- `tests/user/`: các class theo đợt và `UserTestSupport.kt` chứa fixture.

Trước khi sửa file dùng chung, dò mọi nơi gọi và xem nhánh `fix/tccam-complete22`:

- `BaseApiClient` hiện chỉ có `get`, `post`, `patch`. Nếu cần `delete`, `put` thì kiểm tra session TCCAM đã thêm chưa để dùng cùng chữ ký.
- `CameraManagementPage` do session TCCAM giữ. Thiếu hàm cho TCUSER_028 thì ghi yêu cầu vào bàn giao, tránh sửa song song.

## 6. Fixture tài khoản tạm (đợt 2)

- Theo PB-016: test tự tạo tài khoản và xóa trong teardown. Teardown xóa đúng email do test tạo, không xóa theo chuỗi tìm gần đúng, và đọc lại `GET /api/users` để xác nhận đã mất.
- `runId` dùng chung cho cả lượt chạy, trong khi TCUSER_006, 016, 017, 018, 020 cùng mẫu email `tcuser<mã chạy>@…`. Sinh mã riêng cho từng TC, dạng `yyyyMMddHHmmss`, không trùng trong cùng lượt.
- Giữ phần trước @ trong 6–30 ký tự, chỉ `a–z`, `0–9` và dấu chấm.
- Mật khẩu tài khoản tạm sinh lúc chạy, đúng quy tắc của TC. Các chuỗi mật khẩu ở TCUSER_015 là dữ liệu kiểm validation, giữ nguyên văn theo Data input. Ghi khác biệt này vào bàn giao.
- Không đưa mật khẩu và token vào log, assertion, `@DisplayName`, Allure. Tắt ảnh, video ở TC nhập mật khẩu tạm theo PB-020, PB-039. `TraceRedactor` và `secretScan` nhận diện theo `*_PASS`, nên phải kiểm riêng mật khẩu sinh lúc chạy và tắt trace nếu chưa che được.
- TCUSER_012, 013, 014, 015, 017 kỳ vọng không tạo tài khoản. Vẫn đăng ký dọn dẹp phòng khi web tạo nhầm.
- Chưa có endpoint tạo, xóa thì tạo và dọn qua UI bằng System Admin. Không đoán endpoint.

## 7. Bảo vệ dữ liệu dùng chung

- Không đổi, không xóa 4 tài khoản trong `.env`. TCUSER_002, 019, 030, 031 mở hộp xóa ở dòng Operator thật nên chỉ được hủy.
- TCUSER_007 bấm icon đang khóa ở dòng System Admin và dòng của mình. Nếu hộp vẫn mở thì báo Fail, đóng bằng Hủy, không xác nhận.
- TCUSER_008 gửi request xóa bằng token Pigpro. Nếu API không chặn, tài khoản Operator dùng chung sẽ mất. Dùng Operator tạm làm đích cho request xóa và ghi rõ khác biệt so với Data input.
- TCUSER_008, 021, 028 gửi request thêm và kỳ vọng 403. Nếu request được chấp nhận thì báo Fail và dọn bản ghi vừa sinh.
- TCUSER_026, 027, 028, 029 đụng quyền của cả nhóm. Trước test đọc `GET /api/permission-groups` làm mốc, teardown trả về đúng mốc và đọc lại để xác nhận. Quyền không ở mặc định thì báo Blocked, không tự đặt lại.
- Chưa có endpoint sửa quyền thì không gửi thử request đoán ở TCUSER_026 và 029. Ghi `partial`, nêu bước còn thiếu.
- Đợt 3 chạy riêng, không cùng lúc với TCCAM_016, 017, TCROLE hoặc TC dùng Pigpro, Operator. Đợt 2 không chạy cùng session khác có thêm, xóa tài khoản vì TC so `Total Users` trước và sau. Ghi giờ bắt đầu, kết thúc theo PB-035.

## 8. Điểm cần xử lý theo requirement hiện tại

- **Khóa tài khoản:** Review tab 03 ghi web ngày 16/12 chưa có tính năng. TCUSER_001, 003 vẫn viết đủ 3 box theo TC. Kiểm lại trên QA, thiếu thì là lỗi sản phẩm, không nới assertion. Tab 08 STT 8 ghi bỏ box "Đã khóa" là nội dung cũ.
- **Màu box đã khóa:** TC ghi theo dev cung cấp, USER-LIST-03 ghi `#E7000B` trên `#FEF2F2`. Kiểm màu đỏ theo TC, ghi mã đo được vào bàn giao.
- **System Admin:** quản lý được mọi nhóm, kể cả System Admin khác. Theo TCUSER_005, 011, 018. Câu chữ VI cũ ở USER-LIST-07 và ý "chỉ nhóm thấp hơn" ở USER-LIST-22 không khớp, liệt kê vào báo cáo.
- **TCUSER_004 bước 6:** TC chỉ nêu trạng thái hoạt động, USER-LIST-06 có thêm "Đã khoá". Kiểm theo TC và ghi điểm lệch.
- **TCUSER_024:** xóa camera chỉ dành cho System Admin, cách hiện chờ dev. Dữ liệu đăng ký xóa là ⊗ ở cả 4 nhóm.
- **Chữ EN "theo dev cung cấp":** không đoán. Theo cách của TCCAM, TCCPB: đặt khóa `SF_TCUSER_EN_*` trong `.env.example`, để trống giá trị. Kiểm phần còn lại của TC và ghi rõ nhãn chưa xác minh.
- **Endpoint chưa có:** thêm, sửa, xóa user, sửa quyền nhóm, thêm camera. Lập một danh sách câu hỏi cho dev, ghi TC nào phụ thuộc.
- **Trạng thái không có quyền:** TCUSER_005, 008, 021 kiểm không có bảng, khung thông tin, nút "Add User". Chờ tín hiệu trang tải xong trước khi kết luận phần tử vắng mặt.
- **TCUSER_020:** kiểm API 401, web về `/login` trong 5 giây và response không kèm `WWW-Authenticate: Basic`. Hộp "Sign in" của trình duyệt không nằm trong DOM.
- **TCUSER_021:** API áp nhóm mới tức thì, giao diện giữ quyền cũ tới khi đăng nhập lại. TCUSER_028 thì ngược lại, giao diện đổi trong 5 giây. Không dùng chung assertion.
- **TCUSER_030, 031:** chạy giả lập, ghi cần đối chứng thiết bị thật.

## 9. Kiểm tra và review

1. Compile, `git diff --check`.
2. `gradlew.bat :tests:test --test-dry-run --tests "*tests.user*"`: đủ 31 mã nếu làm hết, không thiếu, dư, trùng so với cột A.
3. Dry-run toàn dự án để chắc module khác không mất ca. Chạy thật các TC đủ điều kiện, Fail thì chạy lại 2 lần.
4. Sửa `UserListSpec`, `AppTest` hoặc `BaseApiClient` thì kiểm lại các ca TCLOG, TCINS, TCLANG, TCUXUI có gọi tới.
5. `gradlew.bat :tests:secretScan` đạt trước mỗi commit và sau mỗi lượt chạy.
6. Agent review kiểm đúng hash trên worktree riêng, tự đọc sheet, soi kỹ teardown khi lỗi giữa chừng, assertion có thể đạt sai, mật khẩu tạm trong trace và report. Cần sửa thì code sửa rồi review lại.

## 10. Bàn giao

- `handoff/TCUSER_001_031.md` theo mẫu A, `handoff/REVIEW_TCUSER_001_031.md` theo mẫu B.
- Cập nhật PLAYBOOK, TRANG_THAI, TONG_HOP_AUTOMATION trên nhánh `tcuser`. Chỉ thêm phần của TCUSER.
- Ghi các hàm dùng chung cho session TCROLE: fixture tài khoản tạm, đọc và hoàn nguyên quyền nhóm, `PermissionGroupsPage`.

Báo cáo cuối:

| Req ID | TC_ID live | TC_ID code | Thay đổi | File:dòng | Kết quả xác minh | Trạng thái |
|---|---|---|---|---|---|---|

Kèm số TC thêm, partial, blocked; số TC chạy thật Pass, Fail; điều kiện để mở từng TC blocked; câu hỏi cho dev; điểm lệch giữa Testcases và Review UI; hash code và hash review.

Mục tiêu 31/31 TC có automation thực chất nếu đủ requirement. Thiếu fixture hoặc endpoint thì ghi điều kiện Blocked và làm tiếp các TC độc lập.
