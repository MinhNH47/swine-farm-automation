# TCFACE_TC2138 — FaceID Access Control theo Testcases 21:38 ngày 25/12/2026

Ngày: 27/12/2026 · Mốc TC: 21:38 · Dòng sheet: 354–399 (TCFACE_NNN ở dòng NNN + 353)

Nhánh `sua/tcface-tc2138` từ `integration/automation` `e03a20d`, đã gộp `b08babd` (có TCROLE, TCEDG, lỗi Thấp đợt 1) ở `a5a5a6a`. Code `68c0054`, `7704a35`, `416fdec`, `e85ce97`, `9e7bb59`, `4d68b59`, `76a70c4`, `6f753bf`, `e1b5fb0`, `90fe412`, `c5e32f3`. Sửa sau review lượt 1 (`3a8e6b8`, Cần sửa): `253da32`, `1a04758`, `f6b0af4`, `6dfd459`. Chưa chạy trên web, chờ review lượt 2.

## Đã xử lý review lượt 1

| Mã | Cách sửa | Bài offline | Commit |
| --- | --- | --- | --- |
| R1 | `LeftoverProfiles` lấy tên cần khóa từ API, chỉ giữ tên ca này đã tạo và có mã chạy. Mỗi tên: tìm, bảng phải còn đúng một dòng tên đó, rồi bấm trong dòng còn ghi đúng User ID và Full Name. Tìm lỗi, ra trống hoặc còn dòng cũ thì không bấm. Cuối cùng đọc lại API, còn hồ sơ chưa khóa thì ca Fail và nêu tên cần khóa tay. Thiếu `EN_LOCK` thì log ghi rõ hồ sơ còn Active và mang khuôn mặt người test. Icon bút cũng bấm theo dòng như vậy. Không còn chỗ nào trong TCFACE lấy danh sách cần ghi từ các dòng đang hiện | `LeftoverProfilesOfflineTest`, 6 bài: dòng cũ, bảng trống, API lỗi, API còn Active, tên của lượt chạy khác, bảng đổi dòng trước khi bấm | `253da32`, `6dfd459` |
| R2 | 041 mở lại hồ sơ sửa ở đầu ca nếu đang khóa, cuối ca khóa lại, đều cần `EN_LOCK`. Thiếu khóa này thì log nhắc khóa tay. `EDIT_PROFILE_NAME` trùng `EXPIRED_PROFILE_NAME`, `PROFILE_NAME`, `PERSON_A`, `PERSON_C`, hoặc `EDIT_PROFILE_NAME`, `EXPIRED_PROFILE_NAME` còn trống, thì Blocked trước khi đổi. 042 cũng kiểm không trùng hồ sơ sửa | `seesSharedFixtures` | `f6b0af4` |
| R3 | 028, 035, 036 khóa hồ sơ ở cuối ca như các ca khác khi có `EN_LOCK`. `.env.example` ghi người trong ảnh phải khác A, B, C, H. Test không nhận ra được người trong ảnh nên phần này người chuẩn bị ảnh phải kiểm | Dùng chung bài của R1 | `253da32` |
| R4 | 046 đọc vùng của `CAMERA_ID` trước để chắc `ROI_FIELDS` đúng; không đọc được, hoặc hai camera trùng nhau, thì Blocked ở bước 1. API trả vùng ô nhỏ thì vẫn kiểm bước 2–5 rồi dừng trước khi vẽ. Đã bấm lưu mà chưa đọc thấy vùng thì phần trả lại vẫn nhờ dev xóa | `wrongRoiFieldsStopBeforeDrawing` | `1a04758` |
| R5 | `PanelPage.withoutValue` chép nguyên từ `fix/tcveh-tc25`. `FaceProfilesPage.searchFor`, `typeEdit` dùng hàm này. Lỗi khi bấm trong dòng hồ sơ cũng được thay, vì locator có tên | `fillErrorsHideTheName` | `253da32` |
| R6 | 038 không lọc "Active" nữa, đọc màu nhãn Active, Disabled ở danh sách "All Status". Lọc "Disabled" thì đọc hết các trang, số hồ sơ so với API. Hồ sơ quá hạn không tính vào hai phép so; ca dừng ở Blocked, ghi web đang xếp hồ sơ Expired ở đâu, tới khi chốt Q130 | `countsLockedProfiles` | `f6b0af4` |
| R7 | 030 đăng ký trả lại Full Name trước khi gửi request, ghi tên mới vào danh sách cần gỡ và chỉ bỏ ra khi API xác nhận không có | Không có, cần web | `f6b0af4` |
| R8 | `arrival` nhận hạn theo ca: 5 giây cho 011, 046. 012, 019, 042, 043, 045 chờ tối đa 30 giây vì TC không đặt hạn cho lượt. Event của 042, 043 vẫn hạn 5 giây, đo riêng trên API nên lượt hiện muộn không làm event thành trễ. 012 không còn đòi Access Log ở tab thứ hai tự làm mới | `limitBelongsToTheCase`, `eventIsTimedOnItsOwn`, `eventsAreAskedAtAPace` | `1a04758` |
| R9 | 044 cần hồ sơ mẫu Active, không thì Blocked ở bước 1. 015 đọc lại 3 dòng đầu ngay trước khi gọi API. 046 lấy mốc bước 8 bằng `recentScreen`. 019 so mức Medium cả trên bảng AI Events. `keepActive` theo dõi thêm 5 giây để thấy lệnh khóa lưu muộn | Không có, cần web | `1a04758`, `f6b0af4` |
| R10 | Thêm `SF_TCFACE_NO_ZONE_CAMERA_ID` vào `SharedCameras.ID_KEYS` | `SharedCamerasOfflineTest` | `a5a5a6a` |

## Đã xử lý review lượt 2

R11, R12, R13 (mức Thấp) sửa trên nhánh `sua/tcfpz-tc2138` ở `97f97a26`, cùng lỗi chờ khung xanh mất của 008, 046. Cách sửa và bài offline ghi ở [TCFPZ_TC2138](TCFPZ_TC2138.md).

## Testcase

46 ca, TCFACE_001–046. Đọc từ `tc/TCFACE.md` và `doi_tc/TCFACE.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 016, 017, 019 cũ | Gỡ | `FaceLogTest` | Xong | Tìm, lọc, Export nhật ký đã bỏ |
| 028 cũ | Gỡ | `FaceRegistrationTest` | Xong | User ID do hệ thống sinh nên không còn hộp ghi đè |
| 043 cũ | Gỡ | `FaceProfilesTest` | Xong | Export hồ sơ đã bỏ |
| 045, 046 cũ | Gỡ | `FaceMobileTest` (xóa file) | Xong | TC điện thoại đã bỏ |
| 003 | Sửa | `FaceVerificationTest` | Xong | Cách đếm theo Data input mới |
| 010 | Sửa | `FacePipelineTest` | Xong, bước 7 có câu hỏi | Lượt Unknown không ghi hồ sơ. Ô tìm của Access Log xem mục Câu hỏi |
| 011, 012 | Sửa | `FacePassTest` | Xong | Đeo khẩu trang ra Unknown với lý do "Wearing a face mask", event Medium. Hết hạn, chưa đăng ký ra Denied, event Critical |
| 014, 015, 018, 021 | Sửa | `FaceLogTest` | Xong | Không còn bộ lọc và Export, có cột mã người dùng. Tìm lượt bằng cách đọc từng trang |
| 020 | Sửa | `FaceLogTest` | Xong | Bằng chứng giữ 180 ngày, dòng nhật ký vẫn còn |
| 022, 025, 026, 027, 029, 030 | Sửa | `FaceRegistrationTest` | Xong | Không có ô User ID, cổng để trống được, tìm hồ sơ theo Full Name |
| 031–036 | Sửa | `FaceBatchTest` | Xong | File mẫu 9 cột không có userId, giới hạn 500 dòng và 500 MB, xem lỗi ngay trên trang |
| 037, 038, 039, 040, 041, 044 | Sửa | `FaceProfilesTest` | Xong | Không có Export, bộ lọc chỉ có Active và Disabled, cột thao tác chỉ có sửa và khóa |
| 042 | Sửa | `FaceProfilePassTest` | Xong | Thêm người H qua cổng trước và sau khi gia hạn, event Critical |
| 006 | Kiểm chuẩn bị | `FaceVerificationTest` | Không đổi code | TC chỉ thêm bước mã MFA, theo phần dùng chung |
| 009 | Kiểm chuẩn bị | `FacePassTest` | Xong | Đọc vùng qua `FaceZones`. Camera chưa có vùng riêng thì Blocked ở bước 1 |
| 016 | Viết mới | `FaceLogTest` | Xong | Nhãn trạng thái chỉ có Approved, Denied, Unknown |
| 017 | Viết mới | `FaceLogTest` | Xong | Phân trang 50 dòng |
| 019 | Viết mới | `FaceUnknownPassTest` | Xong | Operator xử lý lượt Unknown ở chi tiết event, Access Log giữ nguyên |
| 028 | Viết mới | `FaceRegistrationTest` | Xong | 5 loại ảnh không đạt đều bị chặn lưu |
| 043 | Viết mới | `FaceProfilePassTest` | Xong | Khóa rồi kích hoạt lại hồ sơ, qua cổng hai lần |
| 045 | Viết mới | `FaceProfilePassTest` | Xong | Đổi họ tên và ảnh, lượt cũ giữ tên và ảnh cũ |
| 046 | Viết mới | `FaceWithoutZoneTest` | Xong, bước 1 có câu hỏi | Chưa vẽ vùng thì nhận diện toàn khung hình |
| 001, 002, 004, 005, 007, 008, 013, 023, 024 | Không đổi | | Giữ nguyên | Thân hàm giống hệt `e03a20d` |

Mã 016, 017, 019, 028, 043, 045, 046 mang nghĩa mới, đã ghi ở `requirements/RESULT_MAPPING.md`.

## File đã thêm hoặc sửa

- `tests/face/FaceProfilePassTest.kt`: 042, 043, 045. `FaceUnknownPassTest.kt`: 019. `FaceWithoutZoneTest.kt`: 046.
- `tests/face/FaceLogWalk.kt`: đọc Access Log từng trang. Chỉ kết luận không có lượt khi đã đọc đủ tổng ở chân bảng, hoặc đã qua khoảng giờ cần tìm.
- `tests/face/SavedProfiles.kt`: so hồ sơ trên API (chưa lưu, lưu trùng, bị đổi, tên trường khai sai), đếm hồ sơ Disabled, tìm khóa khai trùng hồ sơ.
- `tests/face/LeftoverProfiles.kt`: khóa hồ sơ ca đã tạo. `tests/face/LiveChecks.kt`: hạn của lượt mới và của event.
- `tests/face/FaceRecordSupport.kt`: hồ sơ test nhận theo Full Name có mã chạy, khóa và kích hoạt lại, trả lại, báo tên cần gỡ. Nay kế thừa `FacePassSupport`.
- `tests/face/FacePassSupport.kt`: tìm event của một lượt, lượt Denied kèm event Critical.
- `tests/face/FaceLogWalkOfflineTest.kt`, `FaceRecordOfflineTest.kt`, `FacePassOfflineTest.kt`, `LeftoverProfilesOfflineTest.kt`: 30 bài offline.
- `pages/face/*`: `FaceLogPage`, `FaceProfilesPage`, `FaceRegistrationPage`, `FaceBatchPage`, `FaceCapturePage`, `GateDecisionPage`.
- `.env.example`: khóa TCFACE thêm, đổi tên, xóa. Hàm và khóa đã xóa: mục 6 của `TRANG_THAI.md`.

Phần dùng chung chỉ thêm hàm mới, hành vi cũ giữ nguyên:

| File | Hàm |
| --- | --- |
| `tests/support/FaceZones.kt` | `readIfSaved`, `savedIn`, `requireReadable` |
| `tests/support/SharedCameras.kt` | Thêm khóa `SF_TCFACE_NO_ZONE_CAMERA_ID` |
| `pages/common/PanelPage.kt` | `withoutValue`, giống `fix/tcveh-tc25` |
| `tests/support/SampleFiles.kt` | `largeZip`, tách `writeZip` từ `zip` |
| `pages/events/EventsPage.kt` | `clickViewById` |
| `pages/face/ZoneGeometry.kt` | `Zone.isFullFrame` |

`api/spec/FaceRoiSpec.value` không còn nơi gọi nên đã xóa.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCFACE
gradlew.bat :tests:test --tests "*face.*OfflineTest"
```

## Còn thiếu để chạy

Tên khóa bỏ tiền tố `SF_TCFACE_` trừ khi ghi đủ. Ý nghĩa và thứ tự giá trị nằm ở `.env.example`.

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 005–013, 019, 020, 042, 043, 045 | `CAMERA_ID` | Camera FaceID Online, đã lưu vùng đặt mặt |
| 046 | `NO_ZONE_CAMERA_ID` | Camera khác `CAMERA_ID`, chưa lưu vùng nào. Vùng của `CAMERA_ID` phải đọc được qua `ROI_FIELDS` |
| 008, 011, 012, 013, 019, 042, 043, 045, 046 | `PIPELINE_DEDICATED`, `START_SECONDS`, `SF_CAM_QA_ORIGIN` | Camera dành riêng cho test, đúng máy QA (Q55) |
| 009, 011, 012, 019, 024–027, 029, 030, 041–043, 045, 046 | `PEOPLE_READY`, `CHECKPOINT_DIR` | Người đứng trước camera, phối hợp qua tệp ready và confirmed |
| 011, 012, 015, 018, 019, 043, 045, 046 | `PERSON_A`; 012 thêm `PERSON_C` | Full Name trong hồ sơ của người test |
| 009, 046 | `ROI_FIELDS`, `SF_TCFPZ_SCALE` | Đường dẫn trường và đơn vị của vùng |
| 022, 024–027, 029, 030, 041, 045 | `CAPTURE_CAMERA_ID` | Camera chụp ảnh đăng ký |
| 025–030, 035, 036, 045 | `CREATE_PROFILES` | Đồng ý cho test tạo hồ sơ không xóa được |
| 028, 034, 035, 036 | `IMAGE_DIR` | 12 ảnh `person*` của 12 người, 7 ảnh `anh_*`. Người trong ảnh phải khác người test A, B, C, H |
| 038, 040, 044 | `PROFILE_NAME` | Hồ sơ test Active, Full Name bắt đầu bằng "TC ", có Description riêng và đủ 2 ngày |
| 041 | `EDIT_PROFILE_NAME`, `EXPIRED_PROFILE_NAME` | Hồ sơ test chỉ cho ca sửa, ảnh bị thay bằng mặt người A. Phải khác `EXPIRED_PROFILE_NAME`, `PROFILE_NAME`, `PERSON_A`, `PERSON_C` |
| 042 | `EXPIRED_PROFILE_NAME` | Hồ sơ test có ảnh của người H |
| 029 | `SERVICE_DEDICATED` | Dev dừng và bật lại dịch vụ FaceID |
| 020 | `LOG_L179`, `LOG_L181`, `PHOTO_P179`, `PHOTO_P181`, `PHOTO_GONE_CODE`, `API_EVIDENCE`, `API_LOG_DAY` | Lượt và ảnh dev dựng quanh mốc 180 ngày |
| 003, 010, 015, 016, 019, 020, 045 | `LOG_FIELDS`; 003 thêm `SUMMARY_FIELDS` | Tên trường API |
| 010–012, 015, 018, 019, 025–030, 035, 036, 040–043, 045, 046 | `PROFILE_FIELDS`; 041 thêm `IMAGE_FIELD` | Đủ 11 tên trường của API hồ sơ |
| 013 / 030, 044 | `API_START` / `API_EDIT` | Request mà API phải trả 403 |
| 039, 043, 045; phần dọn của 025–030, 035, 036, 041 | `EN_LOCK`, `EN_LOCK_CONFIRM` | Nút khóa và kích hoạt lại. Thiếu `EN_LOCK` thì 043, 045 Blocked trước khi đổi dữ liệu, các ca còn lại vẫn chạy nhưng không khóa được hồ sơ |
| 013, 019, 021, 030, 036, 044 | `SF_TCUSER_API_PERMISSIONS` | Đọc quyền mặc định của Operator, cách của TCROLE |
| Các ca còn lại | Khóa `EN_*`, `EXPIRED_COLORS` | Chữ, màu do dev xác nhận. Thiếu thì chỉ bước đó Blocked |

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 026, 028, 029 | Tạo 1 hồ sơ mỗi ca | Không xóa được. Ghi tên vào log và tệp `profiles-to-remove` để nhờ dev gỡ |
| 027, 030, 036 | Tạo 2 hồ sơ mỗi ca | Như trên |
| 035 | Tạo 10 hồ sơ | Như trên |
| 025 | Đúng TC thì không tạo hồ sơ nào. Web lỗi thì tối đa 1 | Như trên |
| 045 | Tạo 1 hồ sơ, đổi tên và ảnh, khóa ở bước 9. Tạm khóa hồ sơ của người A | Kích hoạt lại hồ sơ của người A, API xác nhận |
| 041 | Sửa hồ sơ test riêng, thay ảnh bằng mặt người A | Trả lại 2 ngày hiệu lực, khóa hồ sơ khi có `EN_LOCK`. Ảnh cũ không trả lại được |
| 042 | Đổi Access Valid To của hồ sơ test | Trả lại ngày cũ |
| 043 | Khóa rồi kích hoạt lại hồ sơ của người A | Về Active, API xác nhận |
| 044, 030 | Gửi request sửa bằng Operator, đúng TC thì 403 | Web lỡ nhận thì trả lại tên cũ |
| 008, 011, 012, 019, 042, 043, 045, 046 | Bật, tắt pipeline | Về trạng thái lúc đầu |
| 046 | Lưu vùng đặt mặt cho camera chưa có vùng | Web không có thao tác xóa vùng, nhờ dev xóa rồi đọc lại API |
| 019 | Lưu quyết định ở 2 event | Không hoàn tác được |

Mọi hồ sơ ca tạo được khóa ở cuối ca khi đã có `EN_LOCK`, vì hồ sơ thừa còn Active làm ca qua cổng sau nhận nhầm tên. Không khóa được thì ca Fail và nêu tên cần khóa tay. Chưa có `EN_LOCK` thì trước khi chạy 010–012, 019, 042, 043, 045, 046 cần gỡ hoặc khóa tay hồ sơ của 026–030, 035, 036 và hồ sơ khai ở `EDIT_PROFILE_NAME` (sau 041). Không ca nào khác dùng hồ sơ `EDIT_PROFILE_NAME`.

Cần hỏi người dùng trước lần chạy đầu của các ca trong bảng này.

## Web lệch TC

Chưa chạy web nên chưa có lệch nào được xác nhận. Expected giữ theo TC. Không ca TCFACE nào gửi lệnh DELETE, 039 và 044 chỉ kiểm trên giao diện, nên không dùng `RefusedDeletes`.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 39 lớp offline của dự án | 261/261 Pass, 0 Skip, tại `6dfd459` |
| Dry-run TCFACE | 46 ca, đủ 46 mã của `tc/TCFACE.md`, không thiếu, dư, trùng. Tên hàm, tag, DisplayName, loại kịch bản khớp |
| Dry-run toàn dự án | 731 bài, 470 mã, không trùng, tại `6dfd459`. Ca cần bật manual không nằm trong số này |
| Cố ý làm hỏng 5 phép kiểm (lưu thất bại, hồ sơ bị đổi, tên trường sai, bấm nút khóa, so ảnh) | Cả 5 bài offline Fail, đã trả lại |
| Cố ý trả lại 3 lỗi của lượt 1 (bấm khi bảng còn dòng khác, bấm theo vị trí dòng, lỗi điền mang tên) | Cả 3 bài offline Fail, đã trả lại |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

## Muốn reviewer soi kỹ

- 042: test tự đặt Access Valid To về hôm qua qua hộp sửa nếu hồ sơ chưa ở ngày đó. TC cho phép cách này ở Pre-condition.
- 042, 043, 045: lượt mới xem ở danh sách nhận dạng gần đây, không ở Access Log, để lỗi tự làm mới của Access Log (TCFACE_011) không làm hỏng ba ca này.
- 042, 043: event được hỏi trên API mỗi 0,5 giây trong lúc chờ người và sau đó, nên lần chờ dài có nhiều request GET. Mốc có event chậm hơn thật tối đa khoảng 0,5 giây.
- `setLocked`: trạng thái phải khác trước khi bấm, tìm lại từ đầu rồi đọc API. Cách tìm đúng một tên và bấm đúng dòng có bài offline, phần chờ web đổi trạng thái thì cần trang thật.
- 012, 019, 042, 043, 045: 30 giây là hạn kỹ thuật để ca không chờ mãi, không phải yêu cầu của TC.
- 038: tới khi chốt Q130 ca luôn kết thúc Blocked nếu mọi phần khác đạt.
- 045: so ảnh bằng dấu vân tay nội dung. Trang không đọc lại được tệp ảnh thì ghi xem tay, không kết luận giống.
- 038: tìm hồ sơ quá hạn theo ngày, không theo nhãn, nên web không đổi nhãn thì Fail.
- 019: người xử lý được so với username hoặc họ tên của Operator, vì TC không nói web ghi cái nào.
- 033: file 501 dòng và ZIP 501 MB do test sinh ở thư mục tạm, chỉ chọn để kiểm, không bấm Upload.
- Thông báo lỗi không in họ tên người test. Chỉ tên do test đặt, có mã chạy, mới được in.

## Câu hỏi

| TC_ID | Hỏi | Đề xuất | Bước vướng |
| --- | --- | --- | --- |
| TCFACE_010 (Q125) | Bước 7 yêu cầu gõ mã camera vào ô tìm của Access Log, trong khi bộ lọc của nhật ký đã bỏ. Ô tìm còn không? | Bỏ ô tìm khỏi bước 7, so theo cột CAMERA | Phần gõ ô tìm Blocked khi web không có ô, 5 lượt vẫn được so |
| TCFACE_046 (Q126) | Camera chưa vẽ vùng mà API trả một vùng nhỏ thì hiểu là vùng mặc định hay lỗi? | Dev xác nhận giá trị API trả khi chưa vẽ vùng | Bước 2–5 vẫn kiểm, ca dừng Blocked trước khi vẽ ở bước 6 |
| TCFACE_026, 027, 029, 030 (Q127) | Hồ sơ tạo từ mặt người A còn Active sau ca. Có thêm bước khóa vào TC như 045 không? | Thêm bước cuối khóa hồ sơ vừa tạo | Không vướng, test tự khóa khi có `EN_LOCK` |
| TCFACE_038 (Q130) | Hồ sơ quá hạn (nhãn "Expired") nằm ở nhóm lọc "Active", "Disabled" hay chỉ thấy khi chọn "All Status"? | Chỉ hiện ở "All Status" | Bước 4 không kết luận phần này, ca Blocked |
| TCFACE_041 (Q131) | Hồ sơ đã thay bằng ảnh người A còn Active sau ca. Có thêm bước khóa vào cuối TC không? | Có, chốt cùng Q127 | Không vướng, test tự khóa khi có `EN_LOCK` |
| TCFACE_028, 035, 036 (Q132) | Người trong ảnh tải lên có phải khác người A, B, C, H không, và có khóa 13 hồ sơ này ở cuối TC không? | Phải khác, ghi vào Pre-condition. Khóa ở cuối ca | Không vướng |

## Khi gộp

- Đã gộp `integration/automation` `b08babd` ở `a5a5a6a`, ba tài liệu xung đột đều giữ cả hai phần.
- Nhánh tích hợp nay ở `b8fda57` (thêm TCCAM, TCCPB), chưa gộp vào đây. Thử bằng `git merge-tree`: chỉ `TRANG_THAI.md` xung đột, giữ cả hai phần.
- `tests/compat/CompatibilityFiles.kt` của TCCOMPAT tìm cột `userId` trong file mẫu và đọc ô xem trước theo vị trí cũ (1 và 8). File mẫu nay không có `userId`, họ tên ở ô 1, trạng thái ở ô 7. Phần này cần phiên TCCOMPAT sửa.
- `assertPageSettled` của TCROLE đã có trên nhánh này. Có thể thay cho phần chờ bảng yên trước khi kết luận "không có" ở 037, 039, 044.
