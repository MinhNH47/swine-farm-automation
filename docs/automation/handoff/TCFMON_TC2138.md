# TCFMON_TC2138 — Face Monitoring theo Testcases 21:38 ngày 25/12/2026

Ngày: 27/12/2026 · Mốc TC: 21:38 · Dòng sheet: 410–434 (TCFMON_NNN ở dòng NNN + 409)

Nhánh `sua/tcfmon-tc2138` từ `integration/automation` `ba17d1e`. Code `18d1822`, `e1f6eb4`, `a91ddf4`, `85e62d1`, `7d44cb8`, `3a397a8a`. Chưa chạy trên web, chưa review.

## Testcase

25 ca, TCFMON_001–025. Đọc từ `tc/TCFMON.md` và `doi_tc/TCFMON.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 018, 021 cũ | Gỡ | `AccessLogTest` | Xong | Lọc và Export nhật ký đã bỏ |
| 024, 025 cũ | Gỡ | `MobileTest` (xóa file) | Xong | TC điện thoại đã bỏ |
| 003 | Sửa | `LiveTest` | Xong | Registered đếm Approved, Strangers đếm Denied, không xác định chỉ nằm trong Sightings Today |
| 005 | Sửa | `PipelineTest` | Xong | Bật, F5, rời trang, đóng tab mở lại, tắt. Chưa có bước nào kiểm "ghi nhật ký" ở tiêu đề |
| 007 | Sửa | `RecognitionTest` | Xong | 3 Loại, khớp API và Access Log, Refresh gửi đúng service và camera |
| 008 | Sửa | `RecognitionTest` | Xong | Approved không event, Denied event Critical, Unknown event Medium. Box tăng 5, 2, 2 |
| 009 | Sửa | `ActiveZoneTest` | Xong | Không còn ô điểm neo, số khung. Vùng khớp API |
| 013 | Sửa | `WithoutZoneTest` | Xong | Chưa vẽ vùng thì giám sát toàn khung hình |
| 016, 017, 020, 022, 023 | Sửa | `AccessLogTest` | Xong | Không còn Export, bộ lọc. 3 Kết quả, đọc nhật ký từng trang, ảnh giữ 180 ngày còn dòng nhật ký thì giữ |
| 018 | Viết mới | `LogPagingTest` | Xong | Quá 100 lượt, trang 3 từ lượt 101 |
| 021 | Viết mới | `LogPagingTest` | Xong, bước 1 có câu hỏi | Đủ mọi trang, từng trang khớp API |
| 024 | Viết mới | `DeniedPassTest` | Xong | Hồ sơ hết hạn, đã khóa ra Denied, event Critical |
| 025 | Viết mới | `DeniedPassTest` | Xong | Người lạ đứng 30 giây chỉ có 1 lượt và 1 event |
| 001, 002, 004, 006, 010, 011, 012, 015 | Không đổi | | Giữ nguyên | Thân hàm giống hệt `ba17d1e` |
| 014, 019 | Không đổi | `RecognitionTest` | Sửa 1 dòng mỗi ca | Xem mục Ca không đổi có sửa |

"Xong" là đủ bước trong code, vẫn chờ khóa cấu hình ở mục Còn thiếu để chạy.

Sáu ca Không đổi vẫn dừng Blocked ở bước giữa như bản cũ: 004, 006, 011, 012, 014, 015. Phần còn thiếu của chúng ghi ở [bàn giao cũ](TCFMON_001_025.md).

Mã 018, 021, 024, 025 mang nghĩa mới, đã ghi ở `requirements/RESULT_MAPPING.md`.

### Ca không đổi có sửa

- 014: hộp Active zone không còn ô số khung nên điều kiện 3 khung đọc từ API.
- 019: bước 1 chỉ yêu cầu ghi được badge. Bản cũ đòi badge bằng Sightings Today, sai khi nhật ký có nhiều ngày.
- 014, 019 gọi `pass(...)`, nay nằm ở `PassSupport`. Hạn 5 giây không kết luận được do lệch đồng hồ thì Blocked, không Pass.
- 006, 010, 011, 012, 015 dùng page đã sửa (`ActiveZonePage`, `MonitoringVideoPage`). Thân hàm giữ nguyên.

## File đã thêm hoặc sửa

- `tests/fmon/PassSupport.kt`: người thật đi qua camera. Đọc trang liên tục trong lúc chờ tệp confirmed, đếm lượt mới trên trang và API, kết luận hạn 5 giây có tính sai số đồng hồ 2 giây.
- `tests/fmon/PassEventSupport.kt`: event mới của camera so với id có trước lượt đầu tiên.
- `tests/fmon/PipelineSupport.kt`, `MonitoringRestore.kt`: bật, tắt pipeline, xóa và vẽ lại vùng, trả lại bằng `onTeardown`.
- `tests/fmon/LogSupport.kt`, `MonitoringLogWalk.kt`: đọc Access Log từng trang, so từng trang với API.
- `tests/fmon/LogPagingTest.kt`, `DeniedPassTest.kt`, `WithoutZoneTest.kt`: ca mới và 013.
- 4 lớp offline `Monitoring*OfflineTest`.
- `api/client/MonitoringClient.kt`, `api/spec/MonitoringSpec.kt`, `pages/fmon/*`, `.env.example`.

Phần module khác cũng dùng, chỉ thêm, hành vi cũ giữ nguyên:

| File | Phần thêm |
| --- | --- |
| `pages/face/FacePlacementZonePage.kt` | Tham số `heading`, mặc định là tiêu đề cũ |
| `pages/events/EventDetailPage.kt` | `waitForEvidenceImage` |

Hàm và khóa đã xóa: mục 6 của `TRANG_THAI.md`.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCFMON
gradlew.bat :tests:test --tests "*Monitoring*OfflineTest"
```

## Còn thiếu để chạy

Tên khóa bỏ tiền tố `SF_TCFMON_` trừ khi ghi đủ. Ý nghĩa và thứ tự giá trị nằm ở `.env.example`.

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| Mọi ca | `SF_CAM_QA_ORIGIN` | Đúng máy QA |
| 004–015, 019, 022, 024, 025 | `CAMERA_ID` | Camera Online gán Face Monitoring, đã có vùng |
| 005, 013 | `PIPELINE_DEDICATED`, `START_SECONDS` | Camera dành riêng cho test (Q55), thời gian khởi động tối đa |
| 008, 013, 014, 019, 024, 025 | `CHECKPOINT_DIR` | Người đứng trước camera, phối hợp qua tệp ready và confirmed |
| 008, 013, 014, 017, 019 | `PERSON_A` | Họ tên trong hồ sơ của người A |
| 003, 007, 008, 013, 014, 017–022, 024, 025 | `TYPES`, `LOG_FIELDS`; thêm `API_TYPES` khi API trả chữ khác web | 3 nhãn Loại, tên trường nhật ký |
| 001, 003 | `SUMMARY_FIELDS` | Tên 4 số của API summary |
| 021 | `DATE_PARAM`, `OFFSET_PARAM` | Tham số ngày và vị trí bắt đầu trang. 022 cần `DATE_PARAM`. 003, 022 cần `OFFSET_PARAM` khi quá 100 lượt, 018 chỉ cần khi có hai dòng giống hệt |
| 008, 017 | `STRANGER_REASON`; 008 thêm `MASK_REASON`, 017 thêm `UNKNOWN_REASONS` | Chữ lý do |
| 024 | `DENIED_REASONS` | Lý do của hồ sơ đã khóa và hết hạn |
| 007 / 017 | `UNCLEAR_RECENT_COLORS` / `UNCLEAR_LOG_COLORS` | Màu của Loại không xác định |
| 016, 020 | `COLUMNS`, `EVIDENCE_TITLE` | Chỉ cần khi web hiện khác chữ của TC |
| 007, 008, 017, 025 | `UNKNOWN_PERSON` | Chỉ cần khi web không ghi "Unknown Face" hoặc "—" |
| 022 | `RETENTION_CONFIRMED`, `L179_TIME`, `L181_TIME`, `API_EVIDENCE`, `PHOTO_P179`, `PHOTO_P181`, `PHOTO_GONE`, `PHOTO_GONE_CODE` | Lượt và ảnh dev dựng quanh mốc 180 ngày |
| 010 | `PREVIEW` | Request tải khung hình mới |
| 015, 023 | Operator đúng quyền mặc định, `SF_TCUSER_API_PERMISSIONS` | Bảng 11 quyền |

024 cần người H có hồ sơ hết hạn, người K có hồ sơ đã khóa. 018 cần hơn 100 lượt, 021 cần hơn 100 lượt trong ngày chạy và một người có tên tiếng Việt có dấu.

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 005 | Bật rồi tắt pipeline | Tắt bằng phiên Admin riêng, chờ API xác nhận |
| 013 | Xóa vùng hoạt động, bật pipeline, vẽ vùng nửa trái | Tắt pipeline, vẽ lại vùng ban đầu, chờ API khớp trong 1 % khung hình |
| 008, 013, 014, 019, 024, 025 | Lượt thật và event thật trong nhật ký | Không xóa được |

013 đọc vùng đang lưu trước lần đổi đầu tiên. Không đọc đủ đỉnh, tên trường khai sai, vùng trong hộp khác API, hoặc điểm neo và số khung khác mặc định thì Blocked, không xóa vùng. Tọa độ ban đầu được ghi vào log để vẽ lại bằng tay nếu phần trả lại lỗi.

Cần hỏi người dùng trước lần chạy đầu của 005 và 013.

## Web lệch TC

Chưa chạy web nên chưa có lệch nào được xác nhận. Expected giữ theo TC. Chữ của cột kết quả, cột bằng chứng và tiêu đề hộp ảnh mà web hiện khác TC thì Blocked nêu tên khóa, để dev xác nhận.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 33 lớp offline của dự án | 207/207 Pass, 0 Skip, tại `85e62d1`. `7d44cb8`, `3a397a8a` chỉ sửa chú thích và lớp cần web, đã chạy lại 24 bài của TCFMON, đạt hết |
| Dry-run TCFMON | 25 ca, đủ 25 mã của `tc/TCFMON.md`, không thiếu, dư, trùng. Tên hàm, tag, DisplayName, loại kịch bản khớp |
| Dry-run toàn dự án | 684 bài, 477 mã, không trùng, tại `3a397a8a` |
| Cố ý làm hỏng 4 phép kiểm (đếm dòng mới, hạn 5 giây, chờ lệnh cuối khi trả lại, đo vùng nét đứt) | 5 bài offline Fail như mong đợi, đã trả lại |
| Gộp thử với `integration/automation` `b8fda57`, xuất ra thư mục tạm rồi compile | Không xung đột, compile đạt tại `7d44cb8`. Chưa gộp nhánh nào |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

Bật, tắt pipeline, vẽ vùng, lượt của người thật và event chưa có bài offline chạy trọn luồng, chỉ các hàm tính bên trong có.

## Muốn reviewer soi kỹ

- `observePass`: số dòng mới được đếm từ phần đứng trên danh sách cũ, vì khối nhận dạng gần đây chỉ giữ 5 dòng. Lượt ghi lặp được theo dõi thêm 5 giây sau khi người đó rời đi.
- Hạn 5 giây: tới 3 giây thì đạt, quá 7 giây thì Fail, ở giữa thì Blocked vì mốc vào vùng do người ghi.
- `putBack`: chờ lệnh cuối có kết quả rồi mới so với trạng thái đầu. Không đọc được API thì báo lỗi, không ghi đè.
- 013: vùng chỉ được coi là đã xóa khi trước đó đã đọc được vùng bằng cùng tên trường.
- 008, 024, 025: event nhận theo id mới, đúng camera, cách lượt tối đa 2 giây. Event thừa của camera cũng là Fail.
- Ca chạy qua 0 giờ thì các box đếm lại từ đầu, nên phần so box là Blocked, không Fail.
- 005, 013: phần kiểm trước lần đổi đầu tiên vẫn chạy khi chưa có cờ `PIPELINE_DEDICATED`.
- `whileSteady`: đang so mà có lượt mới hoặc qua 0 giờ thì đọc lại, tối đa 3 lần. Số không đổi thì lỗi được giữ nguyên.
- 018, 021: hai dòng giống hệt chỉ là lặp khi nhiều hơn số lượt đó trên API.
- 020: tên file ảnh được phép lệch thời điểm của lượt tối đa 1 phút.
- Thông báo lỗi không in tên người và nội dung dòng.

## Câu hỏi

| TC_ID | Hỏi | Đề xuất | Bước vướng |
| --- | --- | --- | --- |
| TCFMON_021 | Bước 1 ghi badge là tổng số lượt trong ngày, còn 016 và 018 ghi badge là tổng số lượt của nhật ký. Badge đếm phạm vi nào? | Giữ tổng của nhật ký, sửa câu chữ bước 1 và 3 của 021 | Web đếm mọi ngày thì bước 1 Blocked và bước 3 không so được với lượt đầu ngày. Các bước khác vẫn chạy |
| TCFMON_005 | Tiêu đề nêu "ghi nhật ký" nhưng không bước nào kiểm. Có thêm bước cho người đi qua không? | Bỏ phần đó khỏi tiêu đề, vì 008 đã kiểm | Không vướng |

## Khi gộp

- `TCDASH_031` gọi `devTexts(2, "SF_TCFMON_TYPES", …, 2)` nên cần 3 nhãn thay cho 2. Đầu mối đã nhận sửa sau khi gộp nhánh này.
- `FacePlacementZonePage` có thêm tham số `heading`, giống hệt phần TCCAM đã gộp. TCFPZ và TCPPE cũng sửa file này, cần giữ tham số đó.
- `ActiveZonePage` giữ cả `drawnZone` của TCCAM và `corners`, `fieldCount`, `isBelowButtons` của nhánh này. Git tự gộp được với `b8fda57`. Nhánh TCPPE cũng thêm tham số `name`, `tab`.
- `putBack` ở `MonitoringRestore.kt` làm cùng việc với `restoreState` trong `StateRestore.kt` của TCCAM. Sau khi gộp nên dùng một bản.
- `MonitoringLogWalk` giống `FaceLogWalk` của TCFACE về cách đọc từng trang. Hộp ảnh bằng chứng cũng dùng chung bố cục.
- `PLAYBOOK.md`, `TRANG_THAI.md`, `TONG_HOP_AUTOMATION.md` có thể xung đột vì các nhánh cùng thêm mục ở một chỗ. Giữ cả hai phần.
