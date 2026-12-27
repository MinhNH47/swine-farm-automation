# TCNAV_TC2138 — Navigation & Common theo Testcases 21:38 ngày 25/12/2026

Ngày: 25/12/2026 · Mốc TC: 21:38 · Dòng sheet: 107–121 (TCNAV_NNN ở dòng NNN + 106)

Nhánh `sua/tcnav-tc2138` từ `integration/automation` `6f9678d`. Code `d57c9c1`, `b3ea756`, `b17f1fc`, `cee630e`, `ddb7fcf`, sửa sau review lượt 1 ở `0a82a2a`, `bc164f5`, `3b75e40`. Review lượt 2 Đạt, đã gộp vào `integration/automation` ở `e742f41`. R6 đến R9 của lượt 2 sửa trên `sua/tccam-tc2138` ở `b059227`. Chưa chạy trên web.

## Testcase

15 ca, TCNAV_001–015. Đọc từ `tc/TCNAV.md` và `doi_tc/TCNAV.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 013 cũ | Gỡ | `NavigationConfirmationTest` | Xong | Xóa camera rồi khôi phục, TC đã bỏ |
| 016, 017, 018, 019 | Gỡ | `NavigationMobileTest` (xóa file) | Xong | TC điện thoại đã bỏ |
| 004 | Sửa | `NavigationTest.TCNAV_004` | Xong | Đăng nhập bằng Farm Manager |
| 006 | Sửa | `NavigationTest.TCNAV_006` | Xong | Farm Manager. Bước 5 về lại `/users` trong 10 giây và không đi qua Dashboard |
| 009 | Sửa | `NavigationTimeTest.TCNAV_009` | Xong | Bước 2: khối Live hiện ngày và giờ có giây |
| 012 | Sửa | `NavigationConfirmationTest.TCNAV_012` | Xong | Viết lại từ hộp xóa camera sang hộp khởi động lại dịch vụ AI |
| 005, 008 | Kiểm chuẩn bị | `NavigationTest` | Không đổi code | TC chỉ thêm bước nhập mã MFA. 005 lấy token qua `tokenOf()`, 008 không dùng token |
| 013 | Viết mới | `NavigationDeleteTest.TCNAV_013` | Xong | Không có thao tác xóa ở 6 trang, API từ chối 5 lệnh xóa |
| 001, 002, 003, 007, 010, 011, 014, 015 | Không đổi | | Giữ nguyên | Thân test không sửa. 015 đọc API qua `readServices` tách từ `containerState`, phép kiểm như cũ |

Ba ca 004, 006, 009 đổi thêm DisplayName cho khớp kịch bản mới.

## File đã thêm hoặc sửa

- `tests/nav/NavigationDeleteTest.kt`: TCNAV_013.
- `tests/nav/DeleteControlsMarkupTest.kt`: 4 bài offline cho hàm tìm điều khiển xóa và phép kiểm đường dẫn DELETE.
- `pages/common/DeleteControlsPage.kt`: tìm icon thùng rác, nút, liên kết, lựa chọn xóa đang hiện trên trang hoặc trong hộp. Chỉ trả loại điều khiển.
- `api/client/RecordDeleteClient.kt`: gửi DELETE vào một bản ghi, GET danh sách và GET bản ghi trên cùng đường dẫn `/api/.../{id}`. `ApiCall` vẫn không nhận DELETE.
- `api/client/RecordPath.kt`: kiểm và điền mẫu đường dẫn một bản ghi, dùng chung cho `RecordDeleteClient` và `UserApiClient.remove`. Hành vi của `UserApiClient` như cũ.
- `api/spec/RecordIdentity.kt`: nhận ra một bản ghi trong response khi chưa biết tên trường.
- `tests/support/RefusedDeletes.kt`: phần dùng chung để kiểm API từ chối DELETE, xem mục riêng bên dưới.
- `tests/support/RefusedDeletesOfflineTest.kt`, `tests/nav/RestartDialogTextTest.kt`: 13 bài offline.
- `tests/support/Markup.kt`: hàm mới `withMarkup`. `withPigMarkup` gọi lại hàm này, hành vi như cũ, 3 bài `PigMarkupTest` đạt.
- `core/utils/TimeText.kt`: bỏ tham số `live` và `LIVE_CLOCK`. `pages/events/EventsPage.kt`: bỏ `timeTextFits`. Hai phần này không còn nơi gọi, phiên quản lý đã đồng ý xóa.
- `.env.example`: khóa của 012, 013, và hai khóa của 015 trước đây chưa có trong file mẫu.
- Hàm chết đã xóa: xem mục 6 của `TRANG_THAI.md`.

## Phần dùng chung để kiểm API từ chối DELETE

`tests/support/RefusedDeletes.kt`, dành cho TCNAV_013, TCCAM_013, 016, 017 và TCROLE_002. Không phụ thuộc lớp test nào.

| Tên | Việc |
| --- | --- |
| `DeleteTarget(pathKey, id, known, marks, listQuery)` | Bản ghi thử. `known` là response của API đã biết chắc đúng loại, `marks` là giá trị riêng ngoài mã (tên và IP camera, email, biển số), `listQuery` là tham số để danh sách trả đủ bản ghi |
| `DeleteRequest(who, token, target)` | Một lệnh. Nhiều loại bản ghi với một token, hay một bản ghi với nhiều token đều được |
| `RefusedDeletes.expectedCodes(step, key, count)` | Đọc mã từ chối từ cấu hình. Thiếu, sai số lượng, có mã ngoài 403, 404, 405 thì Blocked |
| `RefusedDeletes.prepare(step, origin, disposableKey, readToken, requests, expected)` | Kiểm máy đích trùng `SF_CAM_QA_ORIGIN` và `SF_URL`, khóa cho phép, dạng đường dẫn, hai loại không chung đường dẫn, rồi GET để chứng minh đường dẫn. Thiếu điều kiện nào thì Blocked nêu tên khóa |
| `SharedCameras.deleteTarget(step, idKey, pathKey, cameras)` | Dựng `DeleteTarget` cho camera. Camera phải có tên và IP trong API, không khai ở khóa camera của ca khác |
| `sendAll()` | Gửi lần lượt, dừng ở mã đầu tiên ngoài nhóm từ chối, rồi so với mã đã khai |

`sendAll()` chỉ gọi được trên kết quả của `prepare`. Ca đã ghi sẵn 403 trong Expected thì truyền `listOf(403)`, không cần `expectedCodes`. `origin` lấy từ `qaOrigin()`.

Đường dẫn được chấp nhận khi GET phần trước `/{id}` trả 200 và danh sách có đúng bản ghi thử, hoặc GET chính bản ghi trả 200 và đúng bản ghi đó. "Đúng bản ghi" là cùng trường chứa mã như ở `known` và có đủ `marks`, chỉ xét cấp ngoài cùng. Dòng có trường `id` khác `id` của bản ghi thử thì không tính. Nhờ vậy event có nhắc mã camera, hay hai loại trùng mã số, không được tính là bằng chứng.

## Lệnh chạy

```
gradlew.bat :tests:test -PincludeTags=TCNAV
gradlew.bat :tests:test --tests "*DeleteControlsMarkupTest"
```

## Còn thiếu để chạy

| TC_ID | Khóa cấu hình | Nội dung |
| --- | --- | --- |
| 004, 006 | `SF_FM_USER`, `SF_FM_PASS` | Tài khoản Farm Manager |
| 006 | `SF_SESSION_TTL_MINUTES` | Thời hạn phiên rút ngắn |
| 002, 003, 005, 009, 010, 011, 014 | `SF_MQTT_HOST`, `SF_CAMERA_ID` | Phát event |
| 012 | `SF_TCNAV_AI_SERVICE`, `SF_TCNAV_AI_CONTAINER` | Dịch vụ AI đang chạy và tên container |
| 012 | `SF_EDGE_STATUS_FIELD`, `SF_EDGE_RUNNING_VALUE` | Trường trạng thái trong `GET /api/system/services`, cần ở bước 6 |
| 013 | `SF_TCNAV_DELETE_*_ID`, `SF_TCNAV_API_DELETE_*` | Mã và đường dẫn DELETE của camera, tài khoản, hồ sơ khuôn mặt, hồ sơ xe, event |
| 013 | `SF_TCNAV_DELETE_STATUS` | Mã từ chối của 5 request, mỗi mã là 403, 404 hoặc 405 |
| 013 | `SF_TCNAV_DELETE_DISPOSABLE`, `SF_CAM_QA_ORIGIN` | Dev xác nhận bản ghi thử bỏ được, đúng máy QA |
| 013 | `SF_TCFACE_PROFILE_FIELDS` | Đủ 11 tên trường của API hồ sơ khuôn mặt, cách nhau bằng dấu `\|`, theo thứ tự: User ID, họ tên, vai trò, cổng, phòng ban, điện thoại, mô tả, hiệu lực từ, hiệu lực đến, trạng thái, cập nhật. Thiếu một tên thì cả bước 3 Blocked |
| 013 | `SF_CAM_NEXT_PAGE_EN` | Nút trang sau, cần khi camera không ở trang đầu |
| 015 | `SF_TEST_EDGE_SERVICE_NAME`, `SF_TEST_EDGE_CONTAINER_NAME` và 3 khóa `SF_EDGE_*` | Dịch vụ nhóm Hạ tầng hoặc Ứng dụng |

Thiếu khóa của bước 3 thì TCNAV_013 vẫn chạy đủ bước 1, 2 trên 6 trang và Fail nếu thấy điều khiển xóa.

Khi web có MFA, 005 và 008 cần thêm bước nhập mã ở `loginTo` vì hai ca tự điền form. Các ca dùng `loginAs` theo phần dùng chung.

## TC có ghi dữ liệu lên web

| TC_ID | Thao tác | Trả lại |
| --- | --- | --- |
| 013 | Gửi 5 lệnh DELETE. Đúng TC thì API từ chối hết. Web lỗi thì bản ghi mất thật | Không tạo lại được. Chỉ dùng bản ghi thử, dừng gửi ngay khi một lệnh được nhận |
| 002, 003, 005, 009, 010, 011, 014 | Phát event thử qua MQTT. 014 đổi Status hai event vừa phát | Event không xóa được, mô tả có mã chạy |

012 và 015 chỉ mở hộp rồi bấm "Huỷ", không bấm "Khởi động lại". 012 kiểm web không gửi POST nào tới dịch vụ.

Cần hỏi người dùng trước lần chạy đầu của 013.

## Web lệch TC

Chưa chạy web nên chưa có lệch mới được xác nhận. Điểm có khả năng lệch, giữ Expected theo TC:

- 013 bước 1, 2: lượt chạy ngày 03/12/2026 còn mở được hộp xóa camera ở Camera Management. Web chưa bỏ nút thì ca Fail.
- 009 bước 2: TC cũ ghi khối Live hiện giờ không có giây. Web chưa đổi thì ca Fail.
- 006 bước 5: TC cũ ghi về Dashboard. Web chưa đổi thì ca Fail.

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 18 lớp offline | 87/87 Pass (nền 70, lượt 1 thêm 4, lượt 2 thêm 13) |
| Dry-run TCNAV | 15 ca, đủ 15 mã của `tc/TCNAV.md`, không thiếu, dư, trùng. Tên hàm, tag, DisplayName, loại kịch bản khớp |
| Dry-run toàn dự án | 555 bài, 468 mã, không trùng (nền 472 mã, gỡ 5 thêm 1) |
| Bỏ lần lượt phần chứng minh đường dẫn, phần dừng gửi, phần kiểm mã từ chối | Bài offline tương ứng Fail, đã trả lại |
| `checkDeleteRequests` của 013 với server giả ở `127.0.0.1`, không nạp `.env` | Gõ sai đường dẫn, đảo camera với tài khoản, trỏ camera sang event, thiếu hoặc sai mã từ chối: đều Blocked, 0 lệnh DELETE. Bài tạm, đã xóa |
| `git diff --check`, `:tests:secretScan` | Đạt, 4 khóa |

## Muốn reviewer soi kỹ

- 013: `DeleteControlsPage` nhận chữ "Delete", "Xóa", "Xoá" và icon có `trash` trong tên. Nút xóa ghi chữ khác, ví dụ "Remove" không kèm icon thùng rác, sẽ không bị thấy.
- 013: mã 404 cũng xuất hiện khi sai đường dẫn. Code chứng minh bản ghi đang có trong API, trên bảng, và đường dẫn dẫn tới đúng bản ghi đó bằng GET. Trường hợp không phát hiện được: API có hai đường dẫn cùng đọc được một loại, dev đưa đường dẫn không phải của lệnh xóa.
- 013: một phần thiếu cấu hình và phần khác có lỗi thì ca phải Fail, không Blocked (`independently` lồng nhau).
- 013: bước 4 so các ô của dòng trước và sau. Camera bỏ cột trạng thái, tài khoản bỏ lần đăng nhập cuối vì hai giá trị này tự đổi.
- 012: TC không ghi nguyên văn câu hậu quả tiếng Việt (Q100). Code kiểm có một dòng từ 5 tiếng trở lên, không phải tiêu đề, nút, "TÁC ĐỘNG", trạng thái, chữ của dòng dịch vụ, tên nhóm, hướng dẫn gõ tên hay dòng báo chưa khớp.
- 012: S0 là dòng "từ dd-mm-yyyy hh:mm" trên bảng, chỉ có tới phút, nên bước 6 so thêm thời điểm bắt đầu trong API trước và sau.
- 006: bước 5 đọc mọi đường dẫn đã đi qua sau khi bấm Sign In. Web ghé qua Dashboard rồi mới về `/users` cũng Fail.

## Câu hỏi

| TC_ID | Hỏi | Đề xuất |
| --- | --- | --- |
| TCNAV_012 | Câu hậu quả tiếng Việt của dịch vụ AI là gì? | Ghi nguyên văn vào Data input của TC, code đổi sang so đúng chữ |
| TCNAV_012, 013 | Hai câu trong danh sách chờ chốt (thao tác xóa camera, trường `cameraId` của API) còn nhắc TCNAV theo nội dung cũ | Bỏ các mã TCNAV khỏi hai câu này vì TC mới không còn xóa camera |

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
| --- | --- | --- |
| R1 | Sửa | `0a82a2a`, `bc164f5`. GET để chứng minh đường dẫn đúng loại bản ghi trước khi gửi, bắt được gõ sai và đảo loại |
| R2 | Sửa | `0a82a2a`, `bc164f5`. Thiếu, sai số lượng hoặc sai mã từ chối thì Blocked trước mọi request |
| R3 | Sửa | `0a82a2a`. Dừng ở mã đầu tiên ngoài 403, 404, 405 |
| R4 | Sửa | `3b75e40`. Nhãn trong hộp không được tính là câu nêu hậu quả. So nguyên văn khi Q100 có câu trả lời |
| R5 | Sửa | `0a82a2a`. `RecordPath` dùng chung cho hai client |
| R6 | Sửa | `b059227`. Dòng có trường `id` khác bản ghi thử không còn là bằng chứng, hai loại chung đường dẫn thì Blocked, camera thiếu tên hoặc IP thì Blocked. Thêm bài offline |
| R7 | Sửa | `b059227`. `faceTarget` tìm trên mọi trang, ưu tiên trường `id`. Không có trường `id` thì phải duy nhất |
| R8 | Sửa | `b059227`. `prepare` tự chặn khi máy đích khác `SF_CAM_QA_ORIGIN` hoặc `SF_URL`. Thêm bài offline |
| R9 | Sửa | Bảng khóa ghi đủ 11 tên trường của `SF_TCFACE_PROFILE_FIELDS` |

## Khi gộp

`sua/tccam-tc2138` có bản cũ của `RecordDeleteClient.kt` nên xung đột add/add. Lấy bản ở nhánh này, `send` và `isRecordPath` giữ nguyên tên và tham số. Tài liệu xung đột thì giữ cả hai phần.
