# Review TCNAV_TC2138
Lượt 2: 3ee0efc · Ngày: 26/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline, xem [Lượt 2](#lượt-2)

Lượt 1: 529f419 (nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

Đọc diff và Testcases trước, đọc bàn giao sau. TC lấy từ `tc/TCNAV.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA. Hai lỗi phải sửa đều ở TCNAV_013: ca có thể Pass khi API vẫn cho xóa, và có thể gửi đủ 5 lệnh DELETE rồi mới báo thiếu cấu hình. 14 ca còn lại không có lỗi mức Cao hoặc Trung bình.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 16 lớp offline | 74/74 Pass, 0 Skip |
| Dry-run TCNAV | 15 ca, đủ 15 mã, không thiếu, dư, trùng. Tên hàm, tag, DisplayName, loại kịch bản khớp cột C |
| Dry-run toàn dự án | 542 bài, 468 TC_ID, không trùng mã |
| `git diff --check` trên `6f9678d..529f419` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Thử `targets()` và `sendDeletes()` của TCNAV_013 trên bản clone tạm, với server giả ở `127.0.0.1` và tài khoản giả:

| Tình huống | Số DELETE đã gửi | Kết quả của ca | Đánh giá |
| --- | --- | --- | --- |
| Đủ cấu hình, server từ chối bằng 404 | 5 | Pass | Đúng |
| Thiếu `SF_TCNAV_DELETE_DISPOSABLE` hoặc để `false` | 0 | Blocked | Đúng |
| Thiếu `SF_CAM_QA_ORIGIN`, hoặc khác `SF_URL` | 0 | Blocked | Đúng |
| Thiếu một mã bản ghi, mã không có trong API, camera dùng chung | 0 | Blocked | Đúng |
| Lệnh đầu trả 204 | 1 | Fail | Đúng, dừng ngay |
| Lệnh đầu trả 307 sang máy khác | 5 | Fail | Không đi theo chuyển hướng. Vẫn gửi tiếp, xem R3 |
| Lệnh đầu trả 500 | 5 | Fail | Vẫn gửi tiếp, xem R3 |
| Thiếu `SF_TCNAV_DELETE_STATUS` | 5 | Blocked | Sai, xem R2 |
| Sai chính tả đường dẫn camera, đường dẫn thật trả 204 | 5 | **Pass** | Sai, xem R1 |
| Đảo đường dẫn camera và tài khoản, hai đường dẫn thật trả 204 | 5 | **Pass** | Sai, xem R1 |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Cao | Logic | `NavigationDeleteTest.kt:220-232`, `196-209` | Đường dẫn DELETE chỉ được kiểm dạng `/api/.../{id}` và 5 đường dẫn khác nhau. Đường dẫn sai hoặc đảo chỗ cho 404, 404 nằm trong `REFUSED`, bước 4 và 5 thấy bản ghi còn nguyên nên cả ca Pass dù API thật vẫn cho xóa. Xếp Cao theo README (test pass sai), điều kiện xảy ra là giá trị trong cấu hình bị gõ sai | Đặt `SF_TCNAV_API_DELETE_CAMERA=/api/camera/{id}`, `SF_TCNAV_DELETE_STATUS` ghi 404. Server trả 204 cho `DELETE /api/cameras/<id>`. Ca Pass | Trước khi gửi, chứng minh từng đường dẫn trỏ đúng loại bản ghi: phần trước `/{id}` phải trả 200 với GET và danh sách có mã bản ghi, hoặc bằng đường dẫn danh sách mà client đang dùng cho loại đó. Không chứng minh được thì `blocked`. Thêm bài offline cho đường dẫn sai và đường dẫn đảo chỗ |
| R2 | Trung bình | Luồng | `NavigationDeleteTest.kt:223`, `208` | `missing` không có `STATUS_KEY`. Thiếu khóa này thì ca vẫn gửi 5 lệnh DELETE rồi mới Blocked ở `assertDevText`. Lệnh không hoàn tác được bị gửi mà không có kết quả, lần sau phải gửi lại. Trái với yêu cầu thiếu cấu hình thì không gửi gì, và với câu "Thiếu khóa của bước 3 thì TCNAV_013 vẫn chạy đủ bước 1, 2" trong bàn giao | Đủ mọi khóa trừ `SF_TCNAV_DELETE_STATUS`: server nhận 5 DELETE, ca Blocked | Thêm `STATUS_KEY` vào `missing`. Trước khi gửi, kiểm khóa có đúng 5 giá trị và mọi giá trị thuộc 403, 404, 405 |
| R3 | Thấp | Luồng | `NavigationDeleteTest.kt:202` | Vòng gửi chỉ dừng khi nhận 2xx. Mã 5xx hoặc 3xx không cho biết bản ghi còn hay mất, ca chắc chắn Fail nhưng vẫn gửi tiếp vào các bản ghi còn lại | Lệnh đầu trả 500: server nhận đủ 5 DELETE | `if (result.status !in REFUSED) break` |
| R4 | Thấp | Logic | `NavigationConfirmationTest.kt:253`, `66` | `isConsequence` nhận mọi dòng có dấu cách mà không phải nhãn đã biết. Tiêu đề "TÁC ĐỘNG" hoặc chữ "Đang chạy" cũng đủ để Pass ý "có câu nêu hậu quả" | Hộp có tiêu đề "TÁC ĐỘNG" nhưng không có câu bên dưới: bước 3 vẫn Pass | Loại `IMPACT` và chữ trạng thái khỏi các dòng được nhận. Khi có câu chốt thì so nguyên văn |
| R5 | Thấp | Trình bày | `RecordDeleteClient.kt:10-18`, `UserApiClient.kt:16-24` | Hai client có cùng cách kiểm mẫu đường dẫn và gửi DELETE, chỉ khác `{id}` và `{userId}`. AGENTS.md yêu cầu không viết bản thứ 2 | So hai file | Tách một hàm kiểm mẫu dùng chung, nhận tên chỗ trống |

Khi sửa R1, R2, giữ thứ tự hiện có: mọi kiểm tra cấu hình xong hết rồi mới gửi lệnh đầu tiên.

## Các điểm được giao xem kỹ

**TCNAV_013.** Chỉ gửi khi có cờ bỏ được, máy QA khai báo trùng `SF_URL`, đủ mã và đường dẫn, bản ghi có trong API và hiện trên bảng. Client không đi theo chuyển hướng. Mã được chấp nhận là 403, 404, 405, đúng bước 3 của TC. 2xx, 3xx, 401, 5xx đều Fail. Còn R1, R2, R3.

**TCNAV_012: không có đường nào bấm nút xác nhận.** Ca chỉ gọi `openRestartConfirmation`, `clickBackdrop`, `cancel`. `cancel` tìm nút theo đúng chữ Huỷ, Hủy hoặc Cancel. Lỗi giữa chừng thì khối `finally` cũng bấm Huỷ. Cuối bước 5 kiểm không có POST nào tới dịch vụ.

**TCNAV_004, 006.** Dùng Farm Manager. Ca 006 xóa lịch sử request trước khi gửi form, sau đó yêu cầu về `/users` và không đi qua `/`. Có so token mới với token cũ và kiểm token cũ trả 401.

**TCNAV_009.** Khối Live so với `dd/MM/yyyy` và `HH:mm:ss`, đúng Expected 2. Mọi nơi khác gọi `TimeText.vietnamLines` đều dùng một tham số, tức là giá trị mặc định `live = false` trước đây, nên kết quả không đổi.

**TCNAV_015.** Thân ca giữ nguyên từng dòng. `containerState` vẫn đọc cùng API, yêu cầu 200, có container và trạng thái đang chạy. Thay đổi chỉ là tách `readServices`.

**Ca Không đổi và Kiểm chuẩn bị.** Thân các ca 001 tới 003, 005, 007, 008, 010, 011, 014 giữ nguyên. Bàn giao có lý do cho 005 và 008.

**Ca đã gỡ.** Test cũ của 013 và 016 tới 019 không còn. Không còn hàm chết sau khi gỡ.

**`Markup.kt`.** `withPigMarkup` giữ hành vi cũ, 3 bài `PigMarkupTest` Pass.

## Ảnh hưởng khi gộp nhánh khác

Đã gộp thử trên bản clone với `sua/tccam-tc2138` (2550cb1), `fix/tcveh-tc25` (fe696bc), `sua/tcevt-tc2138` (adcffb7), `sua/tcdash-tc2138` (6420ccb). Cây gộp biên dịch qua cả phần test. Không nhánh nào trong bốn nhánh này còn gọi các hàm đã xóa ở ngoài thư mục `nav`.

| Nhánh | Xung đột với 529f419 | Cách xử lý |
| --- | --- | --- |
| `fix/tcveh-tc25` | Không | |
| `sua/tccam-tc2138` | Không | |
| `sua/tcevt-tc2138` | `PLAYBOOK.md` | Giữ cả hai phần. Mã PB không trùng: TCNAV dùng 100 tới 102, TCEVT dùng 105 tới 108 |
| `sua/tcdash-tc2138` | `CameraListSpec.kt` | Hai bên xóa hai hàm cạnh nhau. Xóa cả `containsFixture` và `containsCameraIdField` |
| `tcppe` (30a0dd7) | `Markup.kt` | Hai bên cùng tạo file. Bản của TCPPE là `onMarkup`, có viewport 1440×900 và timeout 3 giây, dùng ở `PpeMarkupOfflineTest`. Chỉ lấy một bên thì test của bên kia không biên dịch. Gộp thành một hàm, giữ viewport và timeout của TCPPE |

`tcppe` còn xung đột ở `.env.example`, ba file tài liệu, `FacePlacementZonePage.kt`, `VehicleTestSupport.kt`. Các xung đột này đã có với `6f9678d`, không do đợt này. Nơi gọi cũ của `mobileSidebarOverlaysContent` trên `tcppe` nằm trong các ca mà nhánh tích hợp đã xóa.

`EventMarkup.kt` của TCEVT là bản thứ ba của cách dựng trang giả. Sau khi gộp nên đưa về `withMarkup` có thêm tham số.

## Phân loại TC lỗi

Không có, vì chưa chạy trên web. Bàn giao nêu ba điểm web có khả năng lệch TC: 013 bước 1, 2; 009 bước 2; 006 bước 5. Expected trong code đang giữ theo TC.

## Chờ người phụ trách QA chốt

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCNAV_012 | Câu hậu quả tiếng Việt trong hộp khởi động lại dịch vụ AI là gì? TC chỉ ghi "có câu nêu hậu quả" | Ghi nguyên văn vào Data input để test so đúng chữ |
| TCNAV_012, 013 | Q05, Q21 trong `CAN_RIN_CHOT.md` còn dẫn hai mã này theo nội dung cũ | Bỏ mã TCNAV khỏi hai câu hỏi đó |
| TCNAV_013 | Cần dev cung cấp 5 đường dẫn DELETE, mã từ chối và 5 bản ghi bỏ được | Hỏi người dùng trước lần chạy đầu |

## Đề xuất thêm vào PLAYBOOK

- Test gửi lệnh không hoàn tác được: kiểm mọi khóa, kể cả khóa chứa kết quả mong đợi, trước lệnh đầu tiên.
- Khi 404 được tính là "từ chối", phải chứng minh đường dẫn đúng trước. Đường dẫn sai cũng cho 404.

## Việc tiếp theo

1. Phiên viết TCNAV sửa R1, R2, thêm bài offline. Nên sửa luôn R3 vì cùng một chỗ.
2. R4, R5 sửa cùng lượt hoặc ghi lý do để lại.
3. Review lượt 2 trên commit mới. Chưa chạy TCNAV_013 trên web trước khi R1, R2 xong.

## Lượt 2

Commit: 3ee0efc (`0a82a2a`, `bc164f5`, `3b75e40`, `3ee0efc`) · Ngày: 26/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline

R1 tới R5 đã hết. Còn 4 lỗi mức Thấp, không chặn việc gộp. Nên sửa R6, R7, R8 trước khi TCCAM_013, 016, 017 và TCROLE_002 dùng `RefusedDeletes`, vì ba lỗi này nằm ở phần gửi lệnh xóa. Vẫn chưa chạy ca nào trên web, chưa gửi request tới QA.

### Kết quả chạy lượt 2

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 18 lớp offline, `--rerun` | 87/87 Pass, 0 Skip |
| Dry-run TCNAV | 15 ca, 15 mã, không trùng |
| Dry-run toàn dự án | 555 bài, 468 TC_ID, không trùng mã |
| `git diff --check` trên `529f419..3ee0efc` và `6f9678d..3ee0efc` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

### Lỗi lượt 1

Đã tái hiện trên bản clone tạm, server giả ở `127.0.0.1`, tài khoản giả. Chạy `checkDeleteRequests` tới trước bước đọc giao diện, rồi chạy riêng chuỗi `target`, `prepare`, `sendAll` của ca.

| Mã | Tình huống | DELETE đã gửi | Kết quả | Đánh giá |
| --- | --- | --- | --- | --- |
| R1 | Gõ sai đường dẫn camera, đường dẫn thật trả 204 | 0 | Blocked, nêu đúng khóa | Hết |
| R1 | Đảo đường dẫn camera và tài khoản, cả hai trả 204 | 0 | Blocked, nêu đúng hai khóa | Hết |
| R1 | Camera trỏ sang `/api/events/{id}`, API camera có trường `id` | 0 | Blocked | Hết |
| R2 | Thiếu `SF_TCNAV_DELETE_STATUS`, thiếu một mã, có mã 200 | 0 | Blocked, chưa gọi API | Hết |
| R3 | Lệnh đầu trả 204, 307, 401, 500 hoặc đứt mạng | 1 | Fail, dừng ngay | Hết |
| R3 | Lệnh thứ ba trả 500 | 3 | Fail, dừng ngay | Hết |
| R4 | Chỉ có "TÁC ĐỘNG", "Tác động:", "Đang chạy" | | Không được tính là câu hậu quả | Hết |
| R5 | `RecordPath` dùng chung cho hai client | | `UserApiClient` giữ thông báo và mẫu cũ, `SecurityHelperOfflineTest` Pass | Hết |

Các điều kiện cũ vẫn chặn đủ, 0 lệnh: thiếu hoặc tắt cờ bỏ được, thiếu máy QA, máy QA khác `SF_URL`, mã không có trong API, camera dùng chung.

### Lỗi mới

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R6 | Thấp | Logic | `RefusedDeletes.kt:75-80`, `RecordIdentity.kt:22-25`, `NavigationDeleteTest.kt:218` | Danh sách loại khác vẫn được nhận là bằng chứng khi dòng của nó có cùng trường chứa mã và cùng giá trị riêng. Phép kiểm 5 đường dẫn khác nhau đã bị bỏ. Camera thiếu IP thì giá trị riêng chỉ còn tên mà test không báo. Xếp Thấp vì cần đủ bốn điều kiện: khóa camera trỏ nhầm sang event, API camera chỉ trả `cameraId` không trả `id`, camera không có IP, event có tên camera ở cấp ngoài cùng | Camera `{"cameraId":"C9","name":"Cam 9"}`, event `{"id":"E9","cameraId":"C9","cameraName":"Cam 9"}`, khóa camera là `/api/events/{id}`: gửi 5 lệnh, bước 3 Pass. Thêm IP cho camera thì Blocked | Trong `prepare`, Blocked khi hai khóa khác nhau có cùng đường dẫn. Trong `matches`, loại dòng có trường `id` khác mã đang tìm. Camera thiếu tên hoặc IP thì Blocked |
| R7 | Thấp | Logic | `NavigationDeleteTest.kt:241-265` | `faceTarget` lấy trang đầu tiên có đúng một dòng chứa mã ở bất kỳ trường nào. Bản trước tìm trên mọi trang rồi mới yêu cầu duy nhất. Mã trùng giá trị trường khác thì ca đọc nhầm hồ sơ ở bước 4, hồ sơ bị gửi lệnh xóa không được kiểm | Mã 7 ở trang 2, trang 1 có một hồ sơ mang cổng 7: ca lấy hồ sơ của trang 1, gửi lệnh vào `/7`, bước 3 Pass | Ưu tiên dòng có trường `id` bằng mã. Không có trường `id` thì yêu cầu duy nhất trên mọi trang |
| R8 | Thấp | Luồng | `RefusedDeletes.kt:56-72` | `prepare` nhận `origin` bất kỳ. Chú thích của lớp ghi mọi điều kiện được kiểm trong `prepare`, nhưng máy QA chỉ được kiểm khi nơi gọi lấy từ `qaOrigin()`. TCNAV_013 đang gọi đúng. Ca mới truyền nhầm thì token và lệnh DELETE sang máy khác | Gọi `prepare` với địa chỉ của server giả thứ hai: 4 lệnh DELETE tới server đó | Trong `prepare`, Blocked khi `origin` khác `SF_CAM_QA_ORIGIN` hoặc `SF_URL`. Bài offline đặt hai khóa này theo server giả |
| R9 | Thấp | Tài liệu | `TCNAV_TC2138.md:75` | Bàn giao ghi `SF_TCFACE_PROFILE_FIELDS` là tên trường User ID. Code nay cần đủ 11 tên trường, thiếu thì cả bước 3 Blocked | Khai một tên trường: Blocked "cần 11 tên trường" | Ghi rõ đủ 11 tên theo thứ tự trong `.env.example` |

### `RefusedDeletes` khi module khác dùng

**Đường gửi DELETE.** `sendAll` chỉ gọi được từ kết quả của `prepare`. Trong `prepare` không có đường nào bỏ qua cờ bỏ được, dạng đường dẫn, mã từ chối hay bước chứng minh. Còn hai chỗ hở là R6 và R8.

**GET để chứng minh.** Chỉ gửi GET danh sách và GET một bản ghi, không đi theo chuyển hướng, không gửi body. Cách này chỉ an toàn khi API không ghi dữ liệu lúc nhận GET.

**Lộ thông tin.** Đã tìm token và mật khẩu giả trong toàn bộ log và thông báo của lượt thử, kể cả khi đứt mạng: không có. Thông báo chỉ nêu tên khóa, loại bản ghi, mã HTTP, đường dẫn. Đường dẫn có mã bản ghi.

**API hợp lệ mà vẫn Blocked.** Cả bốn trường hợp đều gửi 0 lệnh:

| Trường hợp | Cách tránh |
| --- | --- |
| `known` lấy trước khi ca đổi tên camera, tên mới không khớp | TCCAM_017, TCROLE_002 đổi tên trước bước xóa. Gọi `prepare` trước khi đổi tên, tới bước xóa mới gọi `sendAll`, hoặc đọc lại `known` ngay trước `prepare` |
| Danh sách phân trang không có bản ghi và API không có GET một bản ghi | Truyền `listQuery`, với camera là `limit=500` |
| Chi tiết bọc trong `data` và lớp ngoài có trường `id` riêng | Hiếm. Gặp thì sửa `isDetailIn` để xét thêm lớp trong |
| Event không có tiêu đề | Chọn event thử có tiêu đề |

**Việc nơi gọi phải tự làm.** Lấy `origin` từ `qaOrigin()`, chặn camera dùng chung (`SHARED_CAMERAS`), và đặt lệnh trong `independently` hoặc có bước trả lại dữ liệu, vì `prepare` dừng ca ngay khi Blocked.

**Bài offline.** Đã làm hỏng từng phần trên bản clone:

| Phần làm hỏng | Kết quả |
| --- | --- |
| Bỏ bước chứng minh đường dẫn | 5 bài Fail |
| Bỏ phần dừng khi gặp mã lạ | 1 bài Fail |
| Bỏ kiểm cờ bỏ được | 1 bài Fail |
| Bỏ kiểm số lượng mã từ chối | 1 bài Fail |
| Bỏ so giá trị riêng | 1 bài Fail |
| Bỏ so trường chứa mã | 1 bài Fail |
| Bỏ so nhãn, hoặc hạ ngưỡng 5 tiếng xuống 2 | 1 bài Fail mỗi lần |
| Bỏ điều kiện GET danh sách trả 200 | Vẫn Pass, chưa có bài giữ điều kiện này |

### Ngưỡng 5 tiếng của câu hậu quả

Chấp nhận được trong lúc chờ Q100. Theo TCEDG, hộp của dịch vụ AI chỉ có tiêu đề, tên container, câu cảnh báo, dòng hướng dẫn gõ tên và hai nút. Bốn loại chữ ngoài câu cảnh báo đều bị loại, nên với hộp này ca chỉ Pass khi có thêm một câu.

| Khả năng | Ví dụ đã thử |
| --- | --- |
| Fail sai: câu dưới 5 tiếng | "Mất AI khoảng 30s." |
| Fail sai: câu có tên container | "ai_camera_ppe sẽ dừng xử lý khoảng 30 giây." |
| Pass sai: dòng ghép nhiều nhãn | "Dịch vụ AI · Đang chạy · 3 ngày" |
| Pass sai: câu không nói về hậu quả | "Bạn có chắc muốn khởi động lại?" |

Câu tiếng Anh trong TCEDG dài 11 từ, bản dịch đủ nghĩa khó ngắn hơn 5 tiếng. Khi Q100 có câu trả lời thì so nguyên văn và bỏ `isConsequence`.

### Thay đổi ngoài R1 tới R5

Không có thay đổi nào ngoài phạm vi sửa. Ba điểm đi kèm R1 cần biết:

- Cách đọc 5 bản ghi trong `NavigationDeleteTest` được viết lại để lấy giá trị riêng. Phần này sinh ra R7.
- Phép kiểm 5 đường dẫn khác nhau bị bỏ, xem R6.
- Bước 3 nay báo lỗi ở lệnh sai đầu tiên, không gom. Đúng với việc dừng gửi.

Các ca khác của TCNAV không đổi. `.env.example` chỉ đổi chú thích.

### Khi gộp

Đã gộp thử 3ee0efc với tccam (403da02), tcveh (fe696bc), tcevt (b4e1d03), tcdash (9afb370), tccpb (3b872c8). Cây gộp biên dịch qua cả phần test.

- `sua/tccam-tc2138`: `RecordDeleteClient.kt` xung đột vì hai bên cùng tạo file. Lấy bản của TCNAV, code TCCAM vẫn biên dịch. `sendDelete` của TCCAM gửi thẳng, chưa qua `RefusedDeletes`, nên R1 còn tồn tại ở đó cho tới khi chuyển sang hàm chung.
- `sua/tcdash-tc2138`: `CameraListSpec.kt` như lượt 1.
- Còn lại là xung đột tài liệu, giữ cả hai phần.

### Việc tiếp theo

1. Sửa R6, R7, R8, R9, kèm bài offline cho R6 và R8. Phần này nhỏ, có thể làm trước khi gộp hoặc cùng lúc chuyển TCCAM.
2. TCCAM_013, 016, 017 và TCROLE_002 chuyển sang `RefusedDeletes` trước lần chạy đầu trên web.
3. Hỏi người dùng trước lần chạy đầu của TCNAV_013.
