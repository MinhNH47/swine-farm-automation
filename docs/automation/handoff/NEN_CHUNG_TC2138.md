# NEN_CHUNG_TC2138 — Phần dùng chung theo Testcases 21:38 ngày 25/12/2026

Ngày: 25/12/2026 · Nhánh `fix/nen-chung-tc2138` từ `6863c25` · Code `a414db7`

## Đã đổi

| Phần | File, hàm | Trước → sau |
| --- | --- | --- |
| Rửa xe | `tests/vehicle/VehiclePassSupport.kt` | `WASHED` ghi từng mặt xe → "Rửa sơ bộ đạt (tuân thủ rửa xung quanh xe)". `MISSED_SIDE`, `MISSED_BACK` → `NOT_WASHED` |
| Rửa xe | `tests/vehicle/VehiclePassTest.kt` | TCVEH_015, 017 dùng `NOT_WASHED`. Các bước khác giữ nguyên |
| Mức event | `data/model/EventPayload.kt` | Thêm `EventPayload.SEVERITIES` và `require`: mức khác Critical, High, Medium, Low thì báo lỗi ngay khi tạo payload, kể cả qua `copy` |
| Mức event | `tests/support/EventPayloadTest.kt` | 2 bài offline mới |
| Box AI Events | `pages/events/EventsPage.kt` | Bỏ `NEW_EVENTS`, mở `RATE_EN` ("False Positive Rate") |
| Box AI Events | `tests/uxui/PaletteUxUiTest.kt` | TCUXUI_026 bước 3 đo box "False Positive Rate" thay box "New Events" |

Rà và giữ nguyên:

- **Token System Admin.** `AuthApiClient.loginSystemAdmin` đã là chỗ duy nhất để thêm bước nhập mã MFA phía API. `systemAdminToken`, `AppTest.tokenOf`, `InstallationTest.apiLogin`, `LoginSessionTest.accountDirectory` đều đi qua đó. Không còn chỗ nào lấy token System Admin để chuẩn bị dữ liệu bằng đường khác. Chưa thêm hàm nhập mã vì chưa có endpoint, tên trường.
- **Mốc 5 giây.** Không có mốc 3 giây nào cho mở trang hoặc bảng 50 dòng trong code. Trong TC, mốc 5 giây cho việc này có ở TCPERF_001, 003, 009 (chưa có test) và TCUXUI_007 bước 2, code đã dùng 5 giây (`LayoutUxUiTest.kt:480`). Chưa tạo hằng chung vì chưa có nơi gọi. Mốc 3 giây cho pipeline chỉ có ở TCPERF_002, cũng chưa có test.
- **"Warning".** Không có payload, factory hay hàm đọc nào dùng mức này. Các chữ còn lại là log console, `warningEvents`, cảnh báo tài nguyên Edge, icon và TCDASH_026 kiểm "không có nhóm Warning" theo TC.

Các mốc 3 giây đang có, đều không phải mở trang hay bảng:

| Chỗ | Dùng để |
| --- | --- |
| `NavBarPage.kt:304`, `310` | Thu gọn, mở rộng sidebar |
| `AccessTestSupport.kt:175` | Theo dõi không có file tải về |
| `LayoutUxUiTest.kt:431`, `444` | Màu menu chuyển xong |
| `EdgeMobileTest.kt:75`, `78`, `EdgeScenario.kt:92`, `110`, `EdgeServiceTest.kt:37`, `215` | Biểu đồ vừa khung, nhịp lấy dữ liệu, theo dõi không có dữ liệu |
| `FaceTestSupport.kt:262`, `VehicleTestSupport.kt:263` | Pipeline đã tắt không tự chạy lại |
| `LanguageContentTest.kt:572` | Theo dõi event Low không hiện |
| `NavigationConfirmationTest.kt:338` | Status đổi "tức thì" |
| `EventDetailTest.kt:183` | P95 xử lý, TCEVT_026 vẫn ghi 3 giây |
| `PlaybackVideoTest.kt:279` | Ngừng bấm ít nhất 3 giây |
| `CompatibilityTest.kt:337` | Video phát tiếp sau khi kéo |

## Phiên module dùng

- Token: `tokenOf()`, `tokenOf(role)`. Cần cả phản hồi đăng nhập thì `AuthApiClient.loginSystemAdmin`. Không gọi `login` hay `token` cho System Admin, trừ TC kiểm chính việc đăng nhập.
- Event: `TestDataFactory.eventPayload` hoặc `EventFixtures.publish` với 4 mức trên. Không chép lại danh sách mức, dùng `EventPayload.SEVERITIES`.
- Lượt xe: `WASHED`, `NOT_WASHED`, `SPRAYED`, `ISOLATED`, `FULL_PASS` trong `VehiclePassSupport`.
- Box AI Events có nhãn chốt trong TC: `EventsPage.RATE_EN`. Ba box đầu chưa có nhãn chốt.

## Để lại cho module

| Module | TC_ID | File, dòng | Việc |
| --- | --- | --- | --- |
| TCEVT | 001, 022 | `EventsTestSupport.kt:204`, `EventsListTest.kt:42`, `EventsActionsTest.kt:288` | Bỏ "New Events" trong `BOXES_EN`. Nhãn 3 box đầu do dev cung cấp |
| TCEVT | 002 | `EventsListTest.kt:99`, `542` | Bỏ "Sự kiện mới" trong `BOXES_VI`, nhãn VI do dev cung cấp |
| TCEVT | 001, 003, 022 | `EventsTestSupport.kt:156`, `EventsListTest.kt:79`, `194`, `196`, `EventsActionsTest.kt:293` | Box đếm event hôm nay với mọi Status, không theo bộ lọc. Tên trường API của 3 box đầu do dev cung cấp |
| TCEVT | 013 | `EventsActionsTest.kt:36`, `38` | Box 1 vẫn là N0 sau khi đổi Status. Code đang chờ `n - 1`, `n - 2`. Dòng 42 xem mục Câu hỏi |
| TCEVT | 016, 029 | `EventsActionsTest.kt:118`, `133`, `EventDetailTest.kt:258`, `276` | TC mới ghi P0 của box "False Positive Rate". Code đang chờ box 1 giảm |
| TCROLE | 013 | `RoleApiTest.kt:101` | Dùng `EventResponseSpec.summary`, cần `newEvents`. TCEVT đổi tên trường thì ca này đổi theo |
| TCVEH | 015 | `VehiclePassTest.kt:123`, `134` | Sửa DisplayName và mô tả còn ghi thiếu một mặt, thiếu vùng phun. Bước 3 kiểm 1 kết quả chung |
| TCVEH | 017 | `VehiclePassTest.kt:177` | So lại Pre-condition, Data input mới |
| TCVEH | 061 | Viết mới | Kết quả "không xác định": thêm hằng cạnh `NOT_WASHED` và giá trị cho `Outcome` khi viết ca |
| TCDASH | 040 | Viết mới | Cần `WASHED`, `NOT_WASHED` và cách phát lượt của `VehiclePassSupport`. Chuyển phần cần dùng sang `tests/support`, không chép. Làm sau khi gộp `fix/tcveh-tc25` |
| TCNAV | 004, 006 | `NavigationTest.kt:204`, `278` | TC mới dùng Farm Manager. `checkApiLogin` (460) kiểm chính request đăng nhập nên vẫn gọi `login` |
| TCCOMPAT | 002 | `CompatibilityTest.kt:337` | Mốc 3 giây sau khi kéo video không có trong TC, đối chiếu lại khi sửa |
| TCPERF | 001, 003, 009 | Viết mới | Đặt mốc 5 giây trong module, chuyển sang phần chung khi module khác cần |
| TCSEC | 003 | Sửa test | TC nay dùng Farm Manager, nên ca này không còn thuộc nhóm phải sửa khi có MFA |
| TCPERF | 002 | Viết mới | Mốc 3 giây cho bật, tắt pipeline. Không dùng `START_LIMIT` 30 giây của TCROLE |

Khi web có MFA, ngoài `loginSystemAdmin` còn phần đăng nhập qua giao diện:

- `LoginPage.loginAndWait`, gồm cả `AppTest.loginAs` và `newSecondSession`.
- Các chỗ tự điền form bằng System Admin: `CompatibilityTest.kt:70`, `InstallationTest.kt:123`, `InstallationApplicationTest.kt:149`, `NavigationTest.kt:216`, `445`, `PasswordExposureTest.kt:33`, các ca đăng nhập của TCLOG.
- `PasswordExposureTest.kt:48` (TCSEC_003) gửi thẳng `login` vì kiểm phản hồi của request đó.

## TC "Không đổi" bị ảnh hưởng

TCUXUI_026. TC ghi "chọn 1 box số liệu ở hàng box" nên đổi box vẫn đúng TC. Giữ box "New Events" thì ca Fail vì web mới không còn box này.

## Câu hỏi

| TC_ID | Hỏi | Đề xuất |
| --- | --- | --- |
| TCEVT_013 | Bước 8 ghi `newEvents` = N0 − 2, nhưng N0 nay là số event hôm nay với mọi Status. Hai số chỉ khớp khi mọi event hôm nay đang New | Đọc `newEvents` trước bước 5, sau bước 6 so giảm 2. Hoặc bỏ dòng này nếu API đổi sang đếm event hôm nay |

## Kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 15 lớp offline | 70/70 Pass (trước 68, thêm 2) |
| Thêm "Warning" vào `SEVERITIES` rồi chạy `EventPayloadTest` | Fail đúng bài `otherSeveritiesAreRejected`, đã trả lại |
| Dry-run toàn dự án | 542 bài, 472 mã, không trùng (trước 540) |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |
| Gộp thử với `fix/tcveh-tc25` (`git merge-tree`) | Không xung đột, không còn chỗ gọi `MISSED_SIDE`, `MISSED_BACK`. Chưa build bản gộp |

Chưa chạy trên web. TC đọc từ `tc/` và `doi_tc/` trong thư mục này, không đọc lại sheet.
