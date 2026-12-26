# Review NEN_CHUNG_TC2138
Commit: adcad48 (code a414db7, nền 6863c25) · Ngày: 25/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline

Đọc diff và Testcases trước, đọc bàn giao sau. TC lấy từ `tc/` và `doi_tc/` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA. Bốn lỗi dưới đây đều mức Thấp, nằm ở tài liệu, không chặn việc gộp.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt. Phần biên dịch lấy từ cache |
| 15 lớp offline, `--rerun` | 70/70 Pass, 0 Skip |
| Dry-run toàn dự án | 542 bài, 472 TC_ID, không trùng mã |
| `git diff --check` trên `6863c25..adcad48` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Thử làm hỏng `EventPayload` trên bản clone tạm, chạy `EventPayloadTest`:

| Phần làm hỏng | Kết quả |
| --- | --- |
| Bỏ `require` | `otherSeveritiesAreRejected` Fail |
| Bỏ "Low" khỏi `SEVERITIES` | `fourSeveritiesReachTheJson` Fail |
| So không phân biệt hoa thường | `otherSeveritiesAreRejected` Fail |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Thấp | Tài liệu | `PLAYBOOK.md:209`, `212`, `243`, `246` | Hai lần gộp để lại mã bài học trùng. PB-080 có hai bản cùng nội dung, khác phạm vi. PB-081 là hai bài khác nhau: chọn engine của TCCOMPAT và kiểm token của TCSEC. Bài của TCCOMPAT còn nằm dưới mục "Chạy Gradle" | Tìm `[PB-081]`: ra 2 bài, không biết chỗ dẫn mã nói bài nào | Bỏ dòng 209, giữ dòng 212 vì hàm nay ở `BlockerTest`. Đổi PB-081 của TCCOMPAT sang mã chưa dùng và đặt dưới mục TCCOMPAT |
| R2 | Thấp | Tài liệu | `NEN_CHUNG_TC2138.md`, mục "Mốc 5 giây" | Bàn giao ghi mốc 5 giây cho mở trang chỉ có ở TCPERF_001, 003, 009. TCUXUI_007 bước 2 cũng ghi "Trang chi tiết mở trong tối đa 5 giây". Code đã đúng: `LayoutUxUiTest.kt:480` dùng `EventsPage.DETAIL_TIMEOUT_MS`, tối đa 5 giây | Đọc TCUXUI_007, Expected 2 | Thêm TCUXUI_007 vào câu đó, ghi là code đã đạt |
| R3 | Thấp | Tài liệu | `TRANG_THAI.md:280`, `283`; `TONG_HOP_AUTOMATION.md:100`, `189` | Sau khi gộp, dòng TCCOMPAT vẫn ghi "review Cần sửa, chưa tích hợp", dù review tại `a6f65e5` đã Đạt và nhánh đã vào `03897cf`. Dòng TCSEC chưa ghi đã gộp ở `6863c25` | Đọc bảng tổng hợp để báo tiến độ thì ra trạng thái sai | Cập nhật theo hai lần gộp và kết luận review mới nhất |
| R4 | Thấp | Tài liệu | `NEN_CHUNG_TC2138.md`, mục "Khi web có MFA" và "Để lại cho module" | Bàn giao xếp `PasswordExposureTest.kt:33`, `48` vào chỗ đăng nhập System Admin cần sửa khi có MFA. TCSEC_003 nay dùng Farm Manager cho cả giao diện, Request 1 và Request 2. Bảng để lại cho module không có dòng này | So Pre-condition, Data input của TCSEC_003 với `credentialsOf(Role.SYSTEM_ADMIN)` trong test | Thêm dòng TCSEC_003: đổi sang Farm Manager, khi đó không cần bước MFA. `CAP_NHAT_CODE.md` đã giao việc sửa ca này cho phiên TCSEC |

## Bốn yêu cầu của phần dùng chung

**Token System Admin: đồng ý không cần sửa code.** `AuthApiClient.loginSystemAdmin` là chỗ tách riêng cho bước MFA. `systemAdminToken`, `AppTest.tokenOf`, `DashboardEventsTest.kt:368`, `InstallationTest.kt:139`, `LoginSessionTest.kt:530` đều đi qua đó. Các chỗ còn gọi `login` hoặc `token`:

| Chỗ | Vì sao chấp nhận |
| --- | --- |
| `LoginSessionTest.loginApi` | Kiểm chính request đăng nhập: Farm Manager, hai Operator hoặc thông tin sai phải bị từ chối |
| `NavigationTest.kt:461` (TCNAV_004, 006) | Kiểm phản hồi của request. TCNAV_006 mới dùng Farm Manager, phiên TCNAV đổi tài khoản |
| `PasswordExposureTest.kt:48` (TCSEC_003) | Kiểm phản hồi của request. Xem R4 |
| `RolePermissionTest.kt:352` | Tài khoản Pigpro |

Token đọc từ `cpf_token` là của phiên giao diện, phụ thuộc `LoginPage.loginAndWait`. Bàn giao đã ghi phần này.

**Mốc 5 giây: đồng ý không cần sửa code.** Đã tìm `3_000`, `3000`, `3.0`, `ofSeconds(3)` và hằng gián tiếp. Không có mốc 3 giây nào dùng cho mở trang hoặc bảng 50 dòng. Các số 3.0 còn lại là dung sai pixel, nhiệt độ, tỉ lệ màn hình và vị trí video. Bốn ca TCPERF_001, 002, 003, 009 chưa có test, nên chưa cần hằng chung. TCEVT_026 vẫn ghi P95 xử lý 3 giây, giữ `EventDetailTest.kt:183` là đúng.

**Rửa xe: đúng TC.** `WASHED`, `NOT_WASHED` khớp Data input của TCVEH_015, 017. Không còn chỗ nào mô tả từng mặt xe trong dữ liệu phát lượt. DisplayName của TCVEH_015 và mô tả "thiếu vùng phun" ở dòng 134 còn theo TC cũ, đã được để lại cho phiên TCVEH.

**Mức event: đúng TC.** 150 payload trong `tc/` chỉ dùng Critical, High, Medium, Low. Không TC nào cố ý gửi mức sai qua MQTT, nên `require` không chặn nhầm. Mọi chỗ tạo payload trong test đều dùng 4 mức này.

**TCUXUI_026 (nhóm Không đổi): sửa là đúng.** Bước 3 và 12 của TC chỉ ghi "chọn 1 box số liệu". Box "New Events" không còn trong yêu cầu, "False Positive Rate" là nhãn duy nhất có chữ chốt trong TC của hàng box. Màu và viền kiểm như cũ. Cần xem trên web: thẻ này phải có tiêu đề số và viền giống ba thẻ kia thì `LayoutPage.metricStyle` mới tìm thấy.

## Hai lần gộp 03897cf và 6863c25

So từng dòng Kotlin, Gradle và `.env.example` mà mỗi bên thêm với bản gộp. Chỉ có bốn dòng không còn nguyên văn, đều được thay bằng bản kết hợp hai bên: `play()` thành `play(touch)`, `tokenOf` vừa dùng `apiOrigin` vừa đi qua `systemAdminToken`.

| File | Nhận xét |
| --- | --- |
| `LoginResponseSpec.kt` | Giữ mẫu tìm lỗi nội bộ của TCLOG và phần tách `HEX_DIGEST`, `exposesPassword` của TCSEC. Hai lớp offline tương ứng đều Pass |
| `NetworkRecorder.kt` | Đủ logic hai bên, xem mục dưới |
| `AppTest.kt` | Đủ hai bên, không trùng hàm |
| `NavBarPage.kt` | Các hàm mobile đã xóa không quay lại, chỉ thêm `tapMobileMenu` đang được TCCOMPAT dùng |
| `PigCountingHistoryPage.kt` | Đủ hàm hai bên, nơi gọi cũ của `play()` giữ hành vi cũ |
| `.env.example` | Không trùng khóa, không có giá trị thật ở khóa mới |
| `TRANG_THAI.md`, `PLAYBOOK.md` | Không mất nội dung. Xem R1, R3 |

**Có nên gộp hai cách theo dõi request trong `NetworkRecorder` không: chưa cần.** Hai cách trả lời hai câu hỏi khác nhau:

- `pending` tính từ lần `clear()` gần nhất, dùng cho `BlockerTest.settle`. `SecurityHelperOfflineTest` kiểm đúng điều này.
- `pendingApi` không bị `clear()` xóa, dùng cho `waitForApiQuiet`. Gộp thẳng vào `pending` thì request phát trước `clearNetwork()` sẽ bị quên và trang bị coi là đã tải xong quá sớm.

Muốn gộp thì giữ một map không xóa, để `pendingRequests()` lọc theo thời điểm `clear()`. Nên làm thành việc riêng, kèm bài offline cho cả hai trường hợp. Khi đó xem luôn `BlockerTest.waitForQuietNetwork`, vì hàm này chỉ đợi 1 giây không có request mới, không đợi response.

## Ghi chú ngoài phạm vi

- `NavBarPage.mobileSidebarOverlaysContent` không còn nơi gọi từ trước hai lần gộp, sau khi các ca mobile bị bỏ. Phiên TCUXUI xóa khi sửa file này.
- `EventsTestSupport.SEVERITIES` trùng nội dung với `EventPayload.SEVERITIES`. Phiên TCEVT dùng lại hằng chung khi sửa.

## Phân loại TC lỗi

Không có, vì chưa chạy trên web.

## Chờ người phụ trách QA chốt

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCEVT_013 | Đồng ý với câu hỏi trong bàn giao. Bước 5, 6 ghi box 1 vẫn là N0 vì đếm mọi Status, bước 8 lại ghi `newEvents` = N0 − 2. Hai số chỉ khớp khi mọi event hôm nay đang New | Ghi `newEvents` trước bước 5, sau bước 6 kiểm giảm 2 |

## Đề xuất thêm vào PLAYBOOK

- Sau khi gộp nhánh, tìm mã PB trùng: `grep -oE "\[PB-[0-9]+\]" PLAYBOOK.md | sort | uniq -d`. Hiện ra PB-042, PB-066, PB-080, PB-081, trong đó hai mã đầu trùng từ trước.

## Việc tiếp theo

Gộp được `fix/nen-chung-tc2138` và mở phiên module. Sửa R1–R4 trong commit tài liệu kế tiếp, không cần thêm lượt review.
