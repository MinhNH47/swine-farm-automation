# Review TC2812

Commit `8fc71f22d8b45a1ddfbcca6a9c16be78b34eb8ff` · Ngày 29/12/2026 · **Kết luận Cần sửa**

Có 8 lỗi Cao, 5 Trung bình và 1 Thấp. Ưu tiên R1 trước khi cho TCROLE_004 chạy trên môi trường có dữ liệu. Khi đường dẫn xóa sai, bước 9 vẫn có thể tác động bản ghi khác trùng ID dù bước 6 đã bị chặn.

## Phạm vi và nguồn

- Kiểm độc lập `fcbfce1a..8fc71f22` của `cap-nhat-tc-2812` trong worktree `D:/Java/Project/SF28-review` trên nhánh `review/tc2812-8fc71f22`. Diff gồm 15 commit, 63 file.
- Dùng `PROMPT_CODEX_2812.md` và bản Testcases chốt 15:24 ngày 28/12 tại `docs/automation/handoff/doi_tc/ban_1524/` trong worktree gốc. Đối chiếu `tc_281226.md` và `doi_tc_281226.md` với [A](TC2812_A.md) 11 ca, [B](TC2812_B.md) 13 ca, [C](TC2812_C.md) 10 ca. Cả 34 hash TC và 34 vị trí file, dòng đều khớp. Không truy cập Sheet live trong lượt offline.
- Tập 488 hàm TC_ID của bản gốc và bản giao giống nhau. Trong phạm vi không có mã thiếu, dư hay trùng. Khớp tên hàm, tag mã, loại kịch bản và DisplayName theo Test Scenario của 34 ca. TCDASH_030 nhận AccuracyAcceptanceCase từ lớp. BUG-101, BUG-067 gắn ở TCDASH_030 và BUG-042 ở TCUSER_019, TCROLE_004.
- Kiểm trên **bản cuối**. Số bài offline 353, 359 và 365 trong A, B, C là các mốc lũy kế do phía code ghi. Không cộng ba mốc hoặc coi chúng là ba lần review độc lập.

## Kết quả chạy

- Chạy qua Git Bash và `SF_tools/scripts/gradle1.sh` tại worktree review. `build -x test` đạt. Hai lượt `:tests:test --rerun` lọc theo `split.js` gồm các lớp offline, loại ServerCheckTest và SurveyTest khỏi thực thi. Đạt **189 + 176 = 365/365**, 0 lỗi và 0 bỏ qua.
- Tất cả lượt phát hiện TC dùng `--init-script .../dry.gradle :tests:test --rerun`. Lọc lần lượt các gói của A, B, C rồi toàn dự án. Chạy riêng toàn dự án với `-PincludeTags=manual` vẫn dùng dry.gradle. Phân nhóm phần manual theo XML và `count.js`.
- `git diff --check fcbfce1a..8fc71f22` sạch. `:tests:secretScan` đạt với 4 khóa sau các lượt kiểm và trước commit báo cáo. Không chạy web QA, không gửi request tới QA, không SSH.

| Phạm vi | Bài mặc định | TC_ID mặc định | Bài manual | TC_ID manual | Mã trùng |
|---|---:|---:|---:|---:|---:|
| A · installation, dashboard, events | 145 | 85 | 5 | 5 | 0 |
| B · user, role, login | 84 | 63 | 9 | 9 | 0 |
| C · playback, camera, face, pig | 233 | 118 | 4 | 4 | 0 |
| Toàn dự án | 833 | 468 | 22 | 20 | 0 |

Trong XML, 488 mã duy nhất khớp toàn bộ tập hàm. **34/34 mã bàn giao được phát hiện**, gồm 26 mặc định và 8 manual. Dry-run ghi skipped cho toàn bộ bài, chưa có kết quả hành vi web. H/I là số bước và số dòng Expected trong bản chốt. Lần 1 ghi nhóm phát hiện, không có lượt chạy lại TC trên web.

| Phần | TC_ID | Hash TC | H/I | Lần 1 | Lần 2 | Lần 3 | Đối chiếu E–I |
|---|---|---|---|---|---|---|---|
| A | TCINS_008 | 54ce32bd | 10/10 | mặc định | — | — | Internet, loa đèn, event và API. R5 về ảnh và clip. |
| A | TCINS_010 | 76cfba83 | 10/10 | mặc định | — | — | Đối chiếu kiểm kê 30 và 38 camera, tên, vùng, Edge, dịch vụ và hạn phát từng ô 10 giây. |
| A | TCDASH_002 | c09f2ef4 | 10/10 | mặc định | — | — | Nhãn EN, 18 chuỗi VI bị cấm và thời gian. R13 về tác động MQTT. |
| A | TCDASH_003 | f18d7c3e | 11/11 | mặc định | — | — | Đổi EN–VI–EN, số, dấu thập phân và request. R13 về tác động MQTT. |
| A | TCDASH_025 | dcfc7f08 | 6/6 | mặc định | — | — | Kiểm High tại bảng High, chuông, AI Events và loại khỏi Live. Kiểm chi tiết Critical. |
| A | TCDASH_030 | f44d0e26 | 7/7 | mặc định | — | — | Ba lượt PPE, biểu đồ, màu và tỷ lệ. R6 về đối chiếu nhật ký. |
| A | TCDASH_042 | 538d1daa | 7/7 | mặc định | — | — | Cặp IP và analog, hai sự kiện và phục hồi kết nối. |
| A | TCEVT_026 | eb5c94a6 | 5/5 | mặc định | — | — | Hai CSV, 3 + 3 chi tiết, P95 3 giây, 5 giây và 60%. R7, R8. |
| A | TCEVT_027 | 955e4c20 | 5/5 | mặc định | — | — | Phát hết clip 15–30 giây, đồng hồ và nguồn API. R5 về điều kiện bỏ qua. |
| A | TCEVT_034 | 2f5ec038 | 8/8 | mặc định | — | — | Hai nhánh chỉ ảnh hoặc có video, ngày 179 và 181 cùng dữ liệu còn giữ. |
| A | TCEVT_035 | f367d200 | 7/7 | manual | — | — | Năm tình huống loại số 3. Kiểm Low ở bước 5–7. R9 về xác nhận nội dung. |
| B | TCUSER_002 | ba8d7d20 | 7/7 | mặc định | — | — | Ngôn ngữ, lọc, icon và thẻ quyền. R4 về nút trên dòng quản trị. |
| B | TCUSER_006 | 8d6cdcc0 | 6/6 | manual | — | — | Đổi lần đầu, so lastLogin. R11 về đóng cửa sổ. |
| B | TCUSER_014 | 1dd6eb21 | 6/6 | mặc định | — | — | Email sai, chuyển chữ thường, xác minh UI và API trước khi xóa. |
| B | TCUSER_015 | 9dd614b7 | 7/7 | mặc định | — | — | Hai biên 8 và 32 ký tự, từ chối dữ liệu sai, dọn hai tài khoản. |
| B | TCUSER_016 | 8c3cab84 | 6/6 | mặc định | — | — | T0, dòng mới và API. R2 về bước 5. |
| B | TCUSER_018 | 4c319eb0 | 7/7 | manual | — | — | Sửa tên, đổi nhóm, giữ mật khẩu khởi tạo và xóa theo ID. |
| B | TCUSER_019 | 920e523a | 12/12 | mặc định | — | — | Ba lệnh xóa bị cấm, bốn lệnh khóa, thu hồi phiên, Request 5 và nhật ký. R4. |
| B | TCUSER_020 | a6e93e05 | 7/7 | manual | — | — | API thu hồi phiên, giao diện và đăng nhập lại. R3 về mật khẩu cũ. |
| B | TCUSER_021 | 9ebba048 | 6/6 | manual | — | — | Thử sửa chính mình, hạ nhóm, kiểm 403, tải lại và dọn tài khoản. |
| B | TCUSER_024 | 375b9097 | 7/7 | mặc định | — | — | 12 quyền trên VI, EN và API, quyền xóa chỉ dành cho System Admin. |
| B | TCROLE_004 | e014bb65 | 10/10 | mặc định | — | — | 403 cho ba nhóm dưới, 2xx cho hai lần xóa. R1 chặn chạy thật. |
| B | TCROLE_009 | c11a9d1c | 9/9 | mặc định | — | — | Đổi và trả quyền Pigpro, kiểm trạng thái nút rồi xóa Operator qua UI. |
| B | TCLOG_033 | fed4e699 | 7/7 | manual | — | — | Chặn truy cập trước đổi, thử sai và đúng, đăng nhập lại, từ chối mật khẩu khởi tạo rồi xóa. |
| C | TCCPB_014 | 507e30b2 | 8/8 | manual | — | — | Tách t2, Online và t4. Kiểm R19, R22 của review trước. Xem ghi chú về mốc t2. |
| C | TCCPB_016 | 506c870b | 6/6 | manual | — | — | Chọn cặp như Dashboard, 4 mốc trong 7 ngày, mỗi mốc lệch tối đa 5 giây. |
| C | TCCAM_024 | af1c0241 | 11/11 | mặc định | — | — | 11 bước, lỗi xác thực, mất kết nối và sai luồng, kiểm disabled hai lần. Không bấm tạo. |
| C | TCCAM_037 | 90654d05 | 5/5 | mặc định | — | — | Cờ xác nhận mẫu 10 phút, chạy song song, tách vùng, phục hồi pipeline. |
| C | TCFACE_010 | d4d5e66a | 7/7 | mặc định | — | — | 5 dòng gần nhất, chữ Unknown, màu Approved và Denied, tải lại, API và nhật ký. |
| C | TCFACE_011 | 09a87d95 | 8/8 | mặc định | — | — | Pipeline đang chạy, bốn lượt qua cổng và box. R12 về lý do. |
| C | TCFACE_012 | f5c59ff0 | 7/7 | mặc định | — | — | Ba lượt, ảnh, lý do và mức Medium/Critical theo giờ trên UI và API. |
| C | TCFACE_016 | 1b9b5245 | 4/4 | mặc định | — | — | 3 nhãn, hai màu quy định và kiểm alpha nền, viền Unknown cùng 5 dòng API. |
| C | TCPIG_006 | 7fe4cee8 | 5/5 | mặc định | — | — | Hai camera, đúng mẫu và 0, tối đa 3 lượt, kiểm Cancelled và camera rảnh. |
| C | TCPIG_009 | e52115da | 8/8 | mặc định | — | — | Mẫu cộng 5, tự lưu, −5, lý do, lịch sử, tổng và High/New. R10 về thử lại. |

## Lỗi

Các tình huống dưới đây được suy ra từ mã và dữ liệu giả có thể dựng lại. Không gây lỗi trên QA. Mức Cao gồm cả trường hợp test có thể báo đạt sai theo checklist mẫu B.

| Mã | Mức | Loại | File và dòng | Mô tả | Cách tái hiện offline | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Bảo mật | RoleAccountTest.kt:52–53,68–88 · BlockerTest.kt:78–90 · RecordPath.kt:6–8 | TCROLE_004 bước 9 vẫn gửi lệnh xóa bằng quyền quản trị khi bước 6 không xác minh được đường dẫn. `checkedId` kiểm danh sách người dùng, còn `isRemovePath` chỉ kiểm cú pháp. `independently` vẫn chạy khối tiếp theo sau Blocked hoặc lỗi. | Dùng máy chủ giả có hai loại bản ghi trùng ID và cấu hình nhầm đường dẫn sang loại thứ hai. GET ở bước 6 không chứng minh được tài khoản, bước 9 vẫn gọi `remove` sang loại kia. | Buộc từng lệnh xóa phụ thuộc kết quả GET đúng loại, ID và email tại đường dẫn đích, kể cả tài khoản thứ hai. Thiếu bằng chứng thì không gửi, dùng luồng dọn UI có kiểm tra. Bài giả phải đếm 0 lệnh xóa khi cấu hình sai. |
| R2 | Cao | Logic | UserCreateTest.kt:174–179 · AccountTestSupport.kt:181–193 | TCUSER_016 bước 5 chỉ kiểm có màn đổi mật khẩu rồi đóng cửa sổ. | Form hiện đúng nhưng bấm lưu không vào trang chính. Hiện tại không bấm lưu nên lỗi lọt. | Gọi `changeInitial` và kiểm vào trang chính trước khi đóng trong `finally`. |
| R3 | Cao | Logic | UserLifecycleTest.kt:145–172 · AccountTestSupport.kt:187–198 | TCUSER_020 không lưu mật khẩu có hiệu lực ngay trước khi cấp trên đặt lại. Bước 5 dùng lại mật khẩu khởi tạo. | Sau đổi lần đầu, mật khẩu khởi tạo hết hiệu lực. Nếu đặt lại xong cả mật khẩu cũ lẫn mới đều đăng nhập được, bước 5 vẫn thấy khởi tạo bị từ chối. | Bắt buộc đổi lần đầu theo điều kiện đầu, giữ thông tin đăng nhập vừa đổi trong bộ nhớ và kiểm đúng giá trị đó ở bước 5. |
| R4 | Cao | Logic | UserManagementPage.kt:146–161 · UserListTest.kt:95–97 · UserAccessTest.kt:149–156 | TCUSER_002 bước 5 và TCUSER_019 bước 4 dùng `!= true` cho System Admin. Không khớp duy nhất một nút hoặc một dòng trả null giống không có thao tác. | Dựng hai nút xóa cùng bật, hoặc một nút có nhãn Delete và icon khác danh sách cho phép. Cả hai tình huống đều lọt. | Tách phép quan sát mọi điều khiển xóa theo dòng khỏi phép chọn duy nhất nút để bấm. Dùng nhận diện của RemovalControls, kiểm không có nút nào bấm được và kiểm dạng mờ nếu còn nút. Không bấm thử trên quản trị. |
| R5 | Cao | Logic | InstallationFarmTest.kt:349–365 · EventDetailTest.kt:211–216,230–237 · EventDetailPage.kt:96–103 | TCINS_008 bước 9 và TCEVT_027 bước 1 quyết định loại bằng chứng ngay khi một loại xuất hiện. 027 chỉ đọc trường clip API sau khi đã phát xong. | Ảnh hợp lệ xuất hiện trước, video có trong dữ liệu nhưng chưa dựng hoặc không dựng do lỗi. 008 bỏ qua video, 027 báo Blocked như mẫu chỉ ảnh. Đảo thứ tự cũng có thể bỏ qua ảnh hỏng ở 008. | Xác định tập bằng chứng của đúng event trước khi rẽ nhánh, chờ từng loại cần có. Chỉ bỏ qua 027 khi xác nhận nguồn thật sự chỉ có ảnh. Thêm HTML giả tải lệch nhịp hai chiều. |
| R6 | Cao | Logic | DashboardAcceptanceTest.kt:158–164,296–301,320–327 | TCDASH_030 bước 6 so API từ lúc phát với ba giá trị dự kiến. Access Log chỉ đếm Compliant và Violation trong ngày, chưa so số theo trạng thái giữa hai nguồn. | Cho Recent và API đủ ba lượt, bỏ riêng Unknown ở Access Log. Bước 5 vẫn đủ hai tổng, bước 6 vẫn khớp danh sách cố định. | So cùng khoảng dữ liệu, ánh xạ giá trị API sang ba nhãn và so từng số với Access Log, kể cả Unknown. Kiểm thử thiếu đúng một lượt ở một nguồn. |
| R7 | Cao | Logic | EventDetailTest.kt:150–169,189–193,534–543 · EventSamples.kt:21–34 | TCEVT_026 chưa ghép 100 event xử lý với đợt chạy 72 giờ. Hàm kiểm loại chỉ đòi có mặt bốn loại. | Cho bốn loại hợp lệ và 96 event ngoài danh sách hoặc từ tháng trước. Tệp tài nguyên đúng run hiện tại và sáu giá trị UI khớp vẫn đủ qua. | Dùng thời điểm event đối chiếu cửa sổ 72 giờ, kiểm toàn bộ tập loại, đối chiếu mã đợt hoặc xác nhận nguồn pipeline khi dev cung cấp. |
| R8 | Trung bình | Luồng | EventDetailTest.kt:150–152,185–198,605–608 | TCEVT_026 đọc cả hai CSV trước khi vào các khối độc lập. Thiếu một tệp chặn cả phép đo đã đủ dữ liệu. | Tệp xử lý có sáu giá trị trên 3 giây, tệp phản hồi vắng. Test Blocked trước khi thấy P95 vượt ngưỡng. | Tách ba phép đo và đối chiếu chung. Giữ Fail của từng bộ đủ dữ liệu, chỉ Blocked phần thiếu. |
| R9 | Trung bình | Luồng | EventSituationTest.kt:52–65 · EventsTestSupport.kt:91–95 · InstallationCheckpoints.kt:41–46 | TCEVT_035 bước 4 chỉ đọc mốc giờ. Không có cách ghi kết luận bằng chứng sai nội dung. | Người xem thấy sai tình huống, ghi kết quả âm thì bộ đọc giờ không nhận và cuối cùng Blocked. Chỉ ghi giờ hoàn thành lại được chấp nhận. | Theo PB-096, ghi kết quả đúng hoặc sai theo từng ID kèm giờ. Sai phải Fail, thiếu xác nhận mới Blocked. |
| R10 | Cao | Logic | PigSessionTest.kt:227–241,245–289,455–459 | TCPIG_009 bỏ toàn bộ `checkDiscrepancy` khi số đếm lệch mẫu. Lỗi độc lập có thể mất sau lần thử lại, trái PB-202. | Lượt đầu lệch một con đồng thời sai mã lô trên khối tóm tắt, lượt hai hoàn toàn đúng. Ca hiện tại qua vì lượt đầu bỏ kiểm mã lô. | Mọi lượt đều kiểm các trường độc lập và tính nhất quán theo số thực tế. Chỉ thử lại khi lỗi duy nhất là AI đếm sai. Giữ −5 và High/New ở lượt đúng mẫu. |
| R11 | Trung bình | Luồng | UserLifecycleTest.kt:47–50 · LoginPage.kt:168 | TCUSER_006 bước 3 yêu cầu đóng cửa sổ ẩn danh trước F5 ở bước 4. | Sau đổi mật khẩu, cửa sổ vẫn mở trong khi đọc lại lastLogin và xóa tài khoản. | Đóng cửa sổ trong `finally` trước `assertLastLogin`, giữ mốc bấm ban đầu. |
| R12 | Trung bình | Logic | FacePassTest.kt:99–101,149 · FaceTestSupport.kt:327 | TCFACE_011 bước 6 dùng cố định lý do khẩu trang của 012, trong khi Data input 011 để dev xác nhận chữ Unknown. | Dev cung cấp lý do chưa xác định danh tính khác chuỗi của 012. Test 011 báo sai hoặc mặc định đạt khi chưa có chữ chốt. | Lấy chữ của 011 qua cấu hình theo cách đang dùng cho lý do chưa đăng ký, giữ nguyên 012. |
| R13 | Trung bình | Luồng | TC2812_A.md:9–10 · DashboardOverviewTest.kt:88–93,106–111 | Bàn giao ghi Đọc và Đổi ngôn ngữ cho TCDASH_002, 003 nhưng cả hai phát MQTT tạo event. | Theo bảng để chuẩn bị một lượt chỉ đọc sẽ bỏ sót broker và hai event trên mỗi ca. | Ghi rõ điều kiện, tác động tạo High và Critical và lịch chạy riêng khi dùng chung bộ đếm. |
| R14 | Thấp | Luồng | DashboardOverviewTest.kt:272,445 · TC2812_A.md:18–23 | Thiếu chỗ còn cách gọi cũ ngoài phạm vi trong danh sách bàn giao. | Tìm “thời gian hiển thị cảnh báo trung bình” trong `verifyEmptyApi` của TCDASH_034. | Ghi lại vị trí cho đợt sau. Đây là mô tả trường API, không phải nhãn UI của 002 hoặc 003. |

## Phân loại TC lỗi

| TC_ID | Bàn giao | Phân loại review | Lý do |
|---|---|---|---|
| TCINS_008, TCEVT_027 | A, có phân nhánh ảnh và video | Lỗi test | R5. Chưa xác định chắc loại bằng chứng trước khi rẽ nhánh. |
| TCDASH_030 | A, gắn BUG-101 và BUG-067 | Lỗi test | R6 độc lập với lỗi nhãn sản phẩm. |
| TCEVT_026, TCEVT_035 | A, chờ dữ liệu và xác nhận dev | Lỗi test | R7–R9 có thể xảy ra cả khi dữ liệu hoặc quan sát đã đủ cho một phần kết luận. |
| TCROLE_004 | B, gắn BUG-042 | Lỗi test, nguy cơ ghi sai đối tượng | R1 độc lập với lỗi quyền của Farm Manager. |
| TCUSER_002, 006, 016, 019, 020 | B, đã có luồng tài khoản | Lỗi test | R2–R4, R11. Không kết luận hành vi sản phẩm hay BUG-042. |
| TCFACE_011, TCPIG_009 | C, đã sửa điều kiện đầu và lượt thử | Lỗi test | R10, R12. |
| TCDASH_002, 003 | A, mô tả thiếu thao tác | Lỗi bàn giao | R13. R14 thuộc mô tả còn sót ở 034 ngoài phạm vi. |

### Kiểm chứng bổ sung và điểm chờ

- **A.** Ngưỡng 5 và 6 mẫu chậm trong 100 giá trị được kiểm ở EventSamplesTest. Đối chiếu cách tính và 4.320 mốc phút với Measurements và EnduranceTest trên `sua/tcperf-tc2138`. Còn chờ dev chốt tên trường hai CSV và dữ liệu của từng đợt. TCDASH_029 giữ nhãn riêng của xe.
- **B.** CreatedUsers kiểm chưa có email, ghi nhận ID sau tạo và kiểm lại trước khi bấm. Bài HTML giả có đổi thứ tự, lọc trống, email gần giống hoặc trùng và hủy hộp sai. Request 5 của TCUSER_019 được tách riêng, kiểm cờ xác nhận, hai tài khoản riêng, bí danh cấu hình, nhóm, ID và chủ phiên. Thiếu điều kiện thì không gửi. Vẫn cần dev xác nhận hồ sơ phiên, MFA, chữ hộp và cấu trúc nhật ký. Không suy rộng kết quả kiểm Request 5 sang đường xóa của TCROLE_004. Ma trận 12 quyền cần đủ ba dãy cấu hình trước khi dùng chung.
- **C.** TCCPB_014 có sửa R19 và R22 của review cũ. Data input ghi t2 là lúc Online trong khi bước 1, Expected 3 và prompt dùng t2 là lúc cắm dây. Đối chiếu theo cách thứ hai như PB-197, đề nghị đồng bộ câu Data input. Mốc ghi lại trên tooltip đang xét độ phân giải phút. TCCPB_016 và TCDASH_042 cần chạy đủ hai cặp tại từng trại khi được phép. Không kiểm máy Edge hay dữ liệu tại trại.
- **Phạm vi kiểm offline.** Bài DashboardReadingsTest chỉ đối chiếu danh sách ba nhãn PPE với hằng. EventMarkupTest dựng từng loại bằng chứng tĩnh. PigHistorySpecTest kiểm hàm thử lại khi hàm đo ném lỗi. Các bài này vẫn qua nếu bỏ đối chiếu nhật ký, tải clip chậm hoặc không gọi phép kiểm khi số đếm sai. Cần ca âm cho chính luồng tại R5, R6 và R10.
- Không thấy thêm lệnh gọi trực tiếp Page hoặc Locator trong các hàm TC, assertion trong page object, tắt test hay đường lưu trace mới. Có thể tái sử dụng nhận diện thao tác của RemovalControls ở R4 và logic đối chiếu lượt đã có trong DashboardAcceptanceTest ở R6.

## Đề xuất thêm vào PLAYBOOK

- Lệnh ghi phụ thuộc bằng chứng về đối tượng thì đưa việc kiểm đối tượng vào ngay luồng gửi. Một assertion ở khối độc lập trước đó không bảo vệ được khối ghi sau.
- Kiểm thử việc thử lại ở cấp toàn bộ lượt. Dùng một lượt vừa đếm sai vừa sai giao diện rồi một lượt đúng, bảo đảm lỗi giao diện đầu tiên không bị bỏ qua.

## Việc tiếp theo cho ChatGPT

Chặn đường xóa chưa xác minh ở R1, sửa các trường hợp đạt sai R2–R7 và R10 rồi xử lý R8, R9, R11–R14. Bổ sung kiểm thử âm, bàn giao hash mới và review lại offline trước khi cân nhắc chạy QA.
