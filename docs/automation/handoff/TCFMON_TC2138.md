# TCFMON_TC2138 — Face Monitoring theo Testcases 21:38 ngày 25/12/2026

Ngày: 27/12/2026 · Mốc TC: 21:38 · Dòng sheet: 410–434 (TCFMON_NNN ở dòng NNN + 409)

Nhánh `sua/tcfmon-tc2138` từ `integration/automation` `ba17d1e`. Code `18d1822`, `e1f6eb4`, `a91ddf4`, `85e62d1`, `7d44cb8`, `3a397a8a`. Chưa chạy trên web.

Review lượt 1 (`5c7a629e`) kết luận Cần sửa. Đã gộp `integration/automation` `3d1c87c` ở `cefd74e5`, sửa R1–R13 và viết tiếp 6 ca ở `4344c663`, `407ea575`, `77b76232`. Chờ review lượt 2.

## Sửa theo review lượt 1

| Mã | Cách sửa | Commit |
| --- | --- | --- |
| R1 | `MonitoringPage.isWatching()` hỏi khung xanh bằng một lệnh, dùng ở mọi chỗ chờ khung hiện hay mất. `runningFrame()` chỉ còn dùng để đọc khung đang đứng yên. `outlineBox()` và `dashed()` gộp thành `outline()`, đọc trong một lệnh | `4344c663` |
| R2 | `openZone` chờ request đọc vùng của hộp trả xong và các đỉnh đứng yên rồi mới đếm, bấm Clear zone, vẽ. Phần trả vùng gốc dùng chung hàm này | `4344c663` |
| R3 | Điểm bấm ở mép ảnh lùi vào trong 1 px. `originalZone` vẽ thử lại vùng gốc khi chưa lưu gì, không vẽ được đủ đỉnh, đúng chỗ thì Blocked trước lần đổi đầu tiên. Trả vùng xong đọc lại API, so trong 1 % khung hình | `4344c663` |
| R4 | Chữ và màu của 2 cột nhãn đọc trong một lệnh (`labels()`), icon mắt cũng vậy (`eyes()`). Phần đọc nhiều lệnh của 007, 008, 017, 018, 020, 022, 023, 024 chạy trong `whileSteady` | `407ea575` |
| R5 | Badge khác tổng mà bằng đúng số lượt trong ngày thì 016, 018, 021 Blocked phần đó và nêu Q134. Lệch kiểu khác vẫn Fail | `407ea575` |
| R6 | 003: ngày chưa có lượt nào thì Blocked, thiếu một trong 3 Loại thì ghi log | `407ea575` |
| R7 | Chỉ event mới của camera phải đủ trường. `SF_TCFMON_EVENT_TYPES` lọc event của Face Monitoring. Chưa khai mà phần thừa là trọn một loại event khác thì Blocked nêu khóa này, thừa cùng loại vẫn Fail. Event lệch lượt quá 2 giây chỉ ghi log | `407ea575` |
| R8 | Lượt không phải Approved so giờ và Loại, bỏ tên | `407ea575` |
| R9 | 020 bước 5: lượt còn hạn lưu ảnh, không có ảnh mà thiếu icon mờ thì Fail | `407ea575` |
| R10 | Đóng hộp ảnh: nhận trang giữ nguyên, hoặc dời đúng số lượt mới | `407ea575` |
| R11 | 013 gặp API 404 thì Blocked. 007 bước 6: đọc hết 40 trang chưa đủ 5 lượt của camera thì Blocked | `4344c663`, `407ea575` |
| R12 | 004, 011, 012 viết tiếp, bỏ lý do cũ | `77b76232` |
| R13 | Bỏ `putBack` và `MonitoringRestore.kt`, dùng `restoreState` của TCCAM | `4344c663` |

| Ca | Phần viết thêm | Còn chờ |
| --- | --- | --- |
| 004 | Tự tìm camera Online cùng Zone chưa gán Face Monitoring từ `GET /api/cameras` | Zone không có camera như vậy thì Blocked sau khi các bước đã kiểm xong |
| 006 | Vị trí icon, tên, nhãn LIVE; nền và màu chữ của nhãn góc trên trái | Chữ nhãn: `SF_TCFMON_FRAME_LABEL` |
| 011 | Trọn ca, gồm lưu vùng, đối chiếu API và trả vùng gốc | Bước 6: `SF_TCFMON_API_PPE_ZONE` |
| 012 | Trọn ca, đổi vùng khi pipeline đang chạy | Người A tại camera |
| 014 | Bỏ phần dừng ở cuối, dùng chung `observePass`, `assertNoPass` | Người A tại camera |
| 015 | Bấm 2 nút đang khóa, theo dõi hết thời gian khởi động (PB-137), kiểm hai request 403 | `SF_TCFMON_API_START`, `SF_TCFMON_API_SAVE_ZONE` |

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
| 001, 002 | Không đổi | `LiveTest` | Giữ nguyên | |
| 010 | Không đổi | `ActiveZoneTest` | Đổi cách mở hộp, vẽ | Theo R2 |
| 019 | Không đổi | `RecognitionTest` | Sửa 1 dòng | Xem mục Ca không đổi có sửa |
| 004, 006, 011, 012, 014, 015 | Không đổi | `LiveTest`, `PipelineTest`, `ActiveZoneTest`, `RecognitionTest` | Viết tiếp | Bản cũ dừng Blocked ở bước giữa, xem bảng trên |

"Xong" là đủ bước trong code, vẫn chờ khóa cấu hình ở mục Còn thiếu để chạy.

Không còn ca nào luôn dừng Blocked. 006, 011, 015 chỉ Blocked ở bước chờ khóa của dev, sau khi các bước khác đã chạy.

Mã 018, 021, 024, 025 mang nghĩa mới, đã ghi ở `requirements/RESULT_MAPPING.md`.

### Ca không đổi có sửa

- 014: hộp Active zone không còn ô số khung nên điều kiện 3 khung đọc từ API.
- 019: bước 1 chỉ yêu cầu ghi được badge. Bản cũ đòi badge bằng Sightings Today, sai khi nhật ký có nhiều ngày.
- 019 gọi `pass(...)`, nay nằm ở `PassSupport`. Hạn 5 giây không kết luận được do lệch đồng hồ thì Blocked, không Pass.

## File đã thêm hoặc sửa

- `tests/fmon/PassSupport.kt`: người thật đi qua camera. Đọc trang liên tục trong lúc chờ tệp confirmed, đếm lượt mới trên trang và API, kết luận hạn 5 giây có tính sai số đồng hồ 2 giây.
- `tests/fmon/PassEventSupport.kt`: event mới của camera so với id có trước lượt đầu tiên.
- `tests/fmon/PipelineSupport.kt`: bật, tắt pipeline, xóa và vẽ lại vùng, trả lại bằng `onTeardown`.
- `tests/fmon/MonitoringControls.kt`: thao tác tắt pipeline, mở hộp vùng, vẽ, lưu và trả vùng. Không gọi API nên bài offline chạy được trên trang tự viết.
- `tests/fmon/LogSupport.kt`, `MonitoringLogWalk.kt`: đọc Access Log từng trang, so từng trang với API.
- `tests/fmon/LogPagingTest.kt`, `DeniedPassTest.kt`, `WithoutZoneTest.kt`: ca mới và 013.
- 4 lớp offline `Monitoring*OfflineTest`. `MonitoringControlsOfflineTest` chạy `stop`, `openZone`, `draw`, `save` và phần trả vùng với trang giả.
- `api/client/MonitoringClient.kt`, `api/spec/MonitoringSpec.kt`, `pages/fmon/*`, `.env.example`.

Phần module khác cũng dùng, chỉ thêm, hành vi cũ giữ nguyên:

| File | Phần thêm |
| --- | --- |
| `pages/face/FacePlacementZonePage.kt` | Tham số `heading`, mặc định là tiêu đề cũ |
| `pages/events/EventDetailPage.kt` | `waitForEvidenceImage` |
| `core/utils/CssColor.kt` | `resolve`: đổi nhiều giá trị màu trong một lệnh |
| `pages/common/AccessLogPage.kt` | `rowLocators` đổi từ private sang protected |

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
| 005, 011, 012, 013, 015 | `PIPELINE_DEDICATED`; 005, 013, 015 thêm `START_SECONDS` | Camera dành riêng cho test (Q55), thời gian khởi động tối đa |
| 006 | `FRAME_LABEL` | Chữ nhãn góc trên trái video |
| 011 | `API_PPE_ZONE` | Request đọc vùng PPE, camera đã có vùng PPE |
| 015 | `API_START`, `API_SAVE_ZONE` | Hai request gửi bằng token Operator, mong đợi 403 |
| 008, 024, 025 | `EVENT_TYPES` | Chỉ cần khi camera chạy cả dịch vụ AI khác |
| 008, 012, 013, 014, 019, 024, 025 | `CHECKPOINT_DIR` | Người đứng trước camera, phối hợp qua tệp ready và confirmed |
| 008, 012, 013, 014, 017, 019 | `PERSON_A` | Họ tên trong hồ sơ của người A |
| 003, 007, 008, 012, 013, 014, 017–022, 024, 025 | `TYPES`, `LOG_FIELDS`; thêm `API_TYPES` khi API trả chữ khác web | 3 nhãn Loại, tên trường nhật ký |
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

012, 014 cần vùng đang lưu nằm trọn ở nửa trái khung hình, pipeline đang chạy. 024 cần người H có hồ sơ hết hạn, người K có hồ sơ đã khóa. 018 cần hơn 100 lượt, 021 cần hơn 100 lượt trong ngày chạy và một người có tên tiếng Việt có dấu.

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 005 | Bật rồi tắt pipeline | Tắt bằng phiên Admin riêng, chờ API xác nhận |
| 013 | Xóa vùng hoạt động, bật pipeline, vẽ vùng nửa trái | Tắt pipeline, vẽ lại vùng ban đầu, chờ API khớp trong 1 % khung hình |
| 011 | Lưu vùng mới khi pipeline chưa chạy | Vẽ lại vùng ban đầu, chờ API khớp trong 1 % khung hình |
| 012 | Lưu vùng nửa phải khi pipeline đang chạy | Như 011. Pipeline vẫn chạy như lúc đầu |
| 015 | Bấm Start đang khóa, gửi 2 request bằng token Operator. Web làm đúng thì không có gì đổi | Pipeline lỡ bật thì tắt bằng phiên Admin. Request lưu vùng gửi lại đúng các đỉnh đang lưu |
| 008, 012, 013, 014, 019, 024, 025 | Lượt thật và event thật trong nhật ký | Không xóa được |

011, 012, 013 đọc vùng đang lưu và vẽ thử lại trong hộp trước lần đổi đầu tiên. Không đọc đủ đỉnh, tên trường khai sai, vùng trong hộp khác API, không vẽ lại được như cũ, hoặc điểm neo và số khung khác mặc định thì Blocked, không xóa vùng. Đỉnh gốc nằm đúng mép ảnh được trả về lệch tối đa 1 px. Tọa độ ban đầu được ghi vào log để vẽ lại bằng tay nếu phần trả lại lỗi.

Cần hỏi người dùng trước lần chạy đầu của 005, 011, 012, 013 và 015.

## Web lệch TC

Chưa chạy web nên chưa có lệch nào được xác nhận. Expected giữ theo TC. Chữ của cột kết quả, cột bằng chứng và tiêu đề hộp ảnh mà web hiện khác TC thì Blocked nêu tên khóa, để dev xác nhận.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Mọi lớp offline của dự án | 375/375 Pass, 0 Skip, tại `77b76232` |
| Dry-run TCFMON | 25 ca, đủ 25 mã của `tc/TCFMON.md`, không thiếu, dư, trùng. Tên hàm, tag, DisplayName, loại kịch bản khớp |
| Dry-run toàn dự án | 843 bài, 468 mã, không trùng, tại `77b76232` |
| Lượt đầu: cố ý làm hỏng 4 phép kiểm (đếm dòng mới, hạn 5 giây, chờ lệnh cuối khi trả lại, đo vùng nét đứt) | 5 bài offline Fail như mong đợi, đã trả lại |
| Đưa lại 3 lỗi R1–R3 rồi chạy `MonitoringControlsOfflineTest` | 4/6 bài Fail đúng chỗ lỗi, đã trả lại |
| Cố ý làm hỏng 7 phép kiểm mới (nhãn đọc nhiều lệnh, icon thiếu, giới hạn 40 trang, trang giữ nguyên, event dịch vụ khác, nhãn góc video, vùng PPE) | 7 bài Fail như mong đợi, đã trả lại |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

Lượt của người thật và event chưa có bài offline chạy trọn luồng, chỉ các hàm tính bên trong có. 011, 012, 015 chưa chạy với máy chủ giả.

## Muốn reviewer soi kỹ

- `observePass`: số dòng mới được đếm từ phần đứng trên danh sách cũ, vì khối nhận dạng gần đây chỉ giữ 5 dòng. Lượt ghi lặp được theo dõi thêm 5 giây sau khi người đó rời đi.
- Hạn 5 giây: tới 3 giây thì đạt, quá 7 giây thì Fail, ở giữa thì Blocked vì mốc vào vùng do người ghi.
- `openZone`: hộp không gửi request nào trong 1,5 giây thì coi vùng đã có sẵn trên trang. Trước khi mở hộp, test chờ request đọc vùng mà trang đã gửi trả xong.
- 015: request lưu vùng gửi đúng các đỉnh đang lưu nên lỡ web nhận cũng không đổi vùng. 012: 10 giây ở bước 4 tính sau khi người đã rời đi.
- 006: nhãn góc trên trái tìm theo vị trí trong ô video vì chưa có chữ của dev.
- 013: vùng chỉ được coi là đã xóa khi trước đó đã đọc được vùng bằng cùng tên trường.
- 008, 024, 025: event nhận theo id mới, đúng camera, đúng mức, ghép với lượt theo thứ tự thời gian. Event thừa của Face Monitoring là Fail.
- Ca chạy qua 0 giờ thì các box đếm lại từ đầu, nên phần so box là Blocked, không Fail.
- 005, 011, 012, 013, 015: phần kiểm trước lần đổi đầu tiên vẫn chạy khi chưa có cờ `PIPELINE_DEDICATED`.
- `whileSteady`: đang so mà có lượt mới hoặc qua 0 giờ thì đọc lại, tối đa 3 lần. Số không đổi thì lỗi được giữ nguyên.
- 018, 021: hai dòng giống hệt chỉ là lặp khi nhiều hơn số lượt đó trên API.
- 020: tên file ảnh được phép lệch thời điểm của lượt tối đa 1 phút.
- Thông báo lỗi không in tên người và nội dung dòng.

## Câu hỏi

| TC_ID | Hỏi | Đề xuất | Bước vướng |
| --- | --- | --- | --- |
| TCFMON_016, 018, 021 | Q134. Bước 1 của 021 ghi badge là tổng số lượt trong ngày, còn 016 và 018 ghi badge là tổng số lượt của nhật ký. Badge đếm phạm vi nào? | Giữ tổng của nhật ký, sửa câu chữ bước 1 và 3 của 021 | Web đếm theo ngày thì phần badge của 016, 018 Blocked. Web đếm mọi ngày thì bước 1 của 021 Blocked, bước 3 không so được với lượt đầu ngày. Các bước khác vẫn chạy |
| TCFMON_005 | Q135. Tiêu đề nêu "ghi nhật ký" nhưng không bước nào kiểm. Có thêm bước cho người đi qua không? | Bỏ phần đó khỏi tiêu đề, vì 008 đã kiểm | Không vướng |

## Khi gộp

- `TCDASH_031` gọi `devTexts(2, "SF_TCFMON_TYPES", …, 2)` nên cần 3 nhãn thay cho 2. Đầu mối đã nhận sửa sau khi gộp nhánh này.
- Nhánh đã có `3d1c87c`. Lần gộp đó chỉ `TRANG_THAI.md` xung đột, giữ cả hai phần.
- `FacePlacementZonePage` có tham số `heading`, TCFPZ và TCPPE cũng sửa file này. `ActiveZonePage` có thêm `openedBy`, `corners`, `fieldCount`, `isBelowButtons`, TCPPE cũng dùng file này cho hộp Work zone.
- `ActiveZonePage.point` nay lùi điểm ở mép vào trong ảnh 1 px. Điểm không ở mép giữ như cũ.
- `FaceVerificationPage.runningFrame()` cùng lỗi R1, phiên TCFPZ sửa. Nhánh này không đụng file FaceID.
- `MonitoringLogWalk` giống `FaceLogWalk` của TCFACE về cách đọc từng trang. Hộp ảnh bằng chứng cũng dùng chung bố cục.
- `PLAYBOOK.md`, `TRANG_THAI.md`, `TONG_HOP_AUTOMATION.md` có thể xung đột vì các nhánh cùng thêm mục ở một chỗ. Giữ cả hai phần.
