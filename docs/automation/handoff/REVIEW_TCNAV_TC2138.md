# Review TCNAV_TC2138
Commit: 529f419 (nền 6f9678d) · Ngày: 26/12/2026 · Kết luận: **Cần sửa**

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
