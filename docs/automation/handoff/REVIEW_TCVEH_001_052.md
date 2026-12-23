# Review TCVEH_001_052
Lượt mới nhất: [lượt 3](#lượt-3), commit `40237d8`, 22/12/2026, **Đạt** về code, chưa chạy trên web. Phần dưới đây là nội dung lượt 1.

Commit: `1c15d7c` (code `94134c0`, gốc `500185d`) · Ngày: 22/12/2026 · Kết luận: **Cần sửa**

Đọc độc lập `A447:I498` tab Testcases và toàn bộ diff. Chưa chạy ca nào trên web vì chưa có yêu cầu chạy, nên các lỗi dưới đây suy ra từ code, chưa tái hiện trên trình duyệt. 52 mã khớp cột A. Tên hàm, tag TC_ID, tag loại kịch bản và tiền tố DisplayName khớp nhau.

## Kết quả chạy

| Kiểm tra | Kết quả |
|---|---|
| `clean compileTestKotlin --no-build-cache --rerun-tasks` | Đạt, exit 0, không có cảnh báo |
| Dry-run `*tests.vehicle*` | Đạt, exit 0, 52 mã, mỗi mã một lần |
| Dry-run toàn project | Đạt, exit 0, 338 ca |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| `git diff --check 500185d 1c15d7c` | Đạt, exit 0 |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCVEH_001–052 | Không chạy | Không chạy | Không chạy | Chờ yêu cầu chạy trên web |

## Lỗi

Viết tắt: `VTS` = VehicleTestSupport.kt, `VPS` = VehiclePassSupport.kt.

| Mã | Mức | Loại | file:dòng | TC | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|---|
| R1 | Cao | Luồng | `VTS:333-340` | 009, 010, 019, 023, 024, 051, 052 | `keepStopped` chỉ hỏi trạng thái một lần. Pipeline đang khởi động bị xem là đã dừng, nên có thể chạy tiếp sau khi test kết thúc. | 009 bước 1: web vẫn nhận Start cho camera chưa có vùng, `assertDevShown` fail ngay ở `VehiclePipelineTest.kt:140`. Teardown đọc "chưa chạy" rồi thoát, sau đó pipeline mới lên. 024 bước 5 (`:378`) cũng vậy nếu API nhận lệnh của Operator. | Khi test đã phát lệnh Start, theo dõi tới hết `startLimit`, thấy chạy thì tắt và xác nhận đã dừng ổn định. |
| R2 | Cao | Logic | `VehicleLogSpec.kt:58-63` | Mọi ca dùng `gateOf`, `waitRunning`, `keepStopped` | `isRunning` trả false với mọi chữ khác "running". Giá trị chưa biết không thành Blocked như KDoc mô tả. | API trả "starting" hoặc "active": `gateOf` coi khu vực chưa chạy, test đổi cấu hình khu vực đang chạy, còn teardown bỏ qua. | Khai báo tập giá trị đang chạy và đã dừng, giá trị khác trả null để thành Blocked. |
| R3 | Cao | Logic | `VPS:118, 192`; `VehiclePassTest.kt:61, 77, 262, 323` | 013–018, 020, 028 | UI chỉ được so biển số hoặc thời lượng, không so mốc giờ. Dòng hay khối của lượt trước cùng biển vẫn thỏa điều kiện. | 013–016, 020 dùng chung một xe; 017, 018 có hai lượt cùng biển. Recent results còn lượt cũ và không cập nhật thì `assertRecent` vẫn đạt "trong 5 giây". `topRow` có thể đọc dòng cũ rồi báo lỗi sai. | So giờ của dòng UI với `entryOf(...).time`. Với khối không có giờ, chụp trạng thái trước lượt và yêu cầu có thay đổi. |
| R4 | Cao | Logic | `VPS:97-98` | Mọi ca dùng `within5s` | Tệp confirmed đến sau hạn 5 giây vẫn được chờ thêm 1 giây, nên web chậm vẫn đạt. | Xe xong lúc T, web hiện lúc T+20 giây, tệp ghi giờ T nhưng tới lúc T+30 giây: điều kiện đúng ngay và ca đạt. | Theo dõi UI từ trước khi chờ tệp và ghi giờ thấy thay đổi. Cách đơn giản hơn: tệp tới quá hạn thì Blocked bước đo thời gian. |
| R5 | Cao | Logic | `VehicleRecordTest.kt:324-327` | 047 | Bước 6 nhận mọi mã 400–499, trong khi endpoint PATCH chưa được dev xác nhận. | Endpoint sai trả 404 hoặc 405, biển số không đổi, ca vẫn đạt dù chưa kiểm được quy tắc cấm đổi biển số. | Lấy endpoint từ request Save ở bước 4 hoặc cấu hình của dev. Không nhận 401, 404, 405. |
| R6 | Trung bình | Luồng | `VTS:300-313, 337` | Các ca có teardown trên khu vực | Teardown đọc Zone và bấm nút tắt khi trang có thể chưa nạp xong trạng thái chạy. `press` dùng force nên bấm nút còn mờ không báo lỗi. | Pipeline đang chạy nên Zone khóa. `selectedZone()` đọc giá trị ban đầu, `chooseZone` chờ tới timeout và pipeline không được tắt. | Chờ khu vực được khôi phục và nút tắt bấm được rồi mới thao tác. |
| R7 | Trung bình | Luồng | `VehiclePipelineTest.kt:338-362`; `VTS:343` | 024 | Không đọc `startLimit()` ở đầu ca. Thiếu `SF_TCVEH_START_SECONDS` thì teardown dừng sau khi đã bấm tắt, không xác nhận được kết quả. | Để trống biến, pipeline đang chạy lúc teardown. | Gọi `startLimit()` ở điều kiện đầu ca như 009, 010. |
| R8 | Trung bình | Luồng | `VehicleRecordTest.kt:153, 172` | 041 | `SF_TCVEH_EN_POLICIES` chỉ được kiểm sau khi đã đăng ký 3 xe. Bàn giao cũng không ghi biến này cho 041. | Để trống biến: mỗi lượt chạy thêm 3 xe vào danh sách rồi mới Blocked. | Đọc biến ở đầu ca như 042 và bổ sung vào bàn giao. |
| R9 | Trung bình | Logic | `VehicleGatePage.kt:265-277`; `VehicleVerificationTest.kt:331` | 021 | `waitForResponse` khớp mọi response `/log`, kể cả request tự cập nhật. | Nút Refresh hỏng nhưng poll trả về trong lúc chờ: ca đạt. Poll không có areaId trả về trước: ca fail sai. | Bắt request phát ngay sau click rồi lấy response của chính request đó (PB-051). |
| R10 | Trung bình | Logic | `RegisteredVehiclesTest.kt:65-70` | 043 | `blocked()` nằm trong `assertAll`, nên thiếu dữ liệu bị gom thành Fail. | Trang đầu không có xe thuộc Danh sách cho phép. | Kiểm điều kiện trước `assertAll` hoặc dùng `block()`. Rà cả các hàm có thể gọi `blocked` bên trong `assertAll`. |
| R11 | Trung bình | Luồng | `VehicleVerificationTest.kt:416, 426-428` | 031 | Ca cho phép pipeline đang chạy nhưng vẫn gọi `chooseZone`, trong khi Zone bị khóa. Bước tick bị bỏ qua mà vẫn kiểm chữ "1/3". | Chạy ca khi khu vực đang bật pipeline. | Chỉ chọn khi khác khu vực, như `openFlow`, hoặc yêu cầu khu vực chưa chạy. |
| R12 | Trung bình | Chạy | `VTS:262-265` | 009, 023, 035 | `assertDevShown` đọc ngay, không chờ. Thông báo sau thao tác có thể chưa hiện, hoặc toast đã tắt. | 009 `:140` đọc ngay sau click. 035 `:44` đọc sau khi chờ server và chờ form trống. | Chờ thông báo ngay sau thao tác. Tìm cả toast ngoài khối nội dung. |
| R13 | Trung bình | Logic | `VehicleRecordTest.kt:260-271` | 041, 042 | Bước 6 không so chính sách, cổng, Valid from và số điện thoại với file. | API lưu sai cổng hoặc chính sách, ca vẫn qua bước 6. `Vehicle.accessPolicy` (`VehicleWhitelistSpec.kt:16`) chưa có nơi dùng. | So đủ các trường của dòng CSV. |
| R14 | Trung bình | Logic | `VehicleLogSpec.kt:41` | 002, 021 | `registered` và `whitelisted` bị coi là một. | Xe hết hạn đã đăng ký nhưng `whitelisted=false`, API không có `registered`: bị đếm là chưa đăng ký. | Chỉ dùng trường đăng ký. Chỉ có `whitelisted` thì Blocked hoặc tra theo biển số. |
| R15 | Trung bình | Logic | `VehicleVerificationTest.kt:393-397` | 022 | Chưa kiểm màu vùng thuật toán `#10B981` và nhãn `#009966` có trong Data input. Bàn giao không nêu phần thiếu này. | Vùng thuật toán vẽ sai màu, ca vẫn đạt. | Thêm assertion màu, hoặc ghi rõ phần chưa kiểm và lý do. |
| R16 | Trung bình | Logic | `VPS:102-110` | Các ca đợt 4 | Biển số được so nguyên văn. Lượt không đọc được giờ bị loại, rồi ca báo Fail "lượt được ghi". | API trả biển bỏ dấu gạch, hoặc tên trường giờ khác bốn tên đang khai báo. | Dùng `samePlate`. Có lượt cùng biển nhưng thiếu giờ thì Blocked. |

## Góp ý nhỏ

- `VehiclePipelineTest.kt:157, 204`: `\b1\b`, `\b2\b` khớp cả số trong mã camera dạng `CAM-1`. Nên bỏ mã camera khỏi chuỗi trước khi tìm số lượng.
- `VehiclePipelineTest.kt:311`: so bằng `toSet` theo loại và số đỉnh nên mất vùng trùng. Nên so danh sách kèm tọa độ, tên.
- `VehicleRecordTest.kt:291-302`: lỗi còn lại từ bước 2 có thể thỏa bước 3 (PB-057).
- 033, 034: kết quả request ghi khi gửi form bị từ chối chưa được dùng để khẳng định.
- 017: chưa chọn lại khu vực sau khi quay lại trang, khác 020.
- 013–018 gọi log với limit 200, sheet ghi limit 5.
- 039: kiểm tên file `vehicles.pdf` sẽ fail sai nếu thông báo từ chối có nêu tên file.
- 029: CSV được bỏ BOM khi đọc nên chưa chứng minh được file mở đúng trong Excel.
- `VehicleGatePage.kt:102`: KDoc mô tả thao tác tick nhưng nằm trên `textColorInCamera`.
- `VehiclePanelPage.kt:26`: `pressEscape` của trang xe không có nơi gọi, nên xóa.
- `SampleFiles.kt`: chuỗi namespace OOXML được ghép để qua bước quét URL. Nên khai báo ngoại lệ trong SecretScan.

## Giả định DOM, API cần kiểm khi chạy thật

- `content()` lấy tổ tiên bậc ba của h1. Nếu cấu trúc khác, nhiều locator sẽ lệch.
- `VehicleGatePage.kt:316-318`, 010 bước 3: nếu có `div` bao chung danh sách camera và mục Per camera, `perCamera(third)` khác null và ca fail sai.
- `VehicleGatePage.kt:100`, 010 bước 6–7: `setChecked` ném lỗi nếu web chỉ đổi ô tick sau khi pipeline cập nhật.
- Tên trường của log, whitelist, camera-state, vehicle-zones. Camera-state có dùng được cho camera rửa và cách ly hay không.
- Nội dung event có chứa biển số.
- Các nhãn viết cứng ở 008, 032, 035, 037 mà sheet ghi "theo dev cung cấp". Nhãn khác sẽ thành Fail thay vì Blocked.
- 031 bước 6 có thể bắt nhầm request tự cập nhật khi kiểm đổi ngôn ngữ không gọi API.

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| TCVEH_001–052 | Chưa chạy | Chưa chạy | Chưa có kết quả trên web để phân loại |

## Đã xem, không thấy lỗi

- Thay đổi ở `BaseApiClient`, `BasePage`, `EdgeServicesPage`, `InstallationCheckpoints`, `BlockerTest`, `UserTestSupport` giữ hành vi cũ khi đọc code. Chưa chạy lại các module cũ.
- Trong phần code xe không có `Thread.sleep`, `println`, `!!`, URL hay IP viết cứng, gọi Playwright từ test, assertion trong page object, DELETE whitelist hoặc MQTT giả lượt xe.

## Đề xuất thêm vào PLAYBOOK

- Teardown sau lệnh Start cần theo dõi hết thời gian khởi động, vì một lần đọc "chưa chạy" không chứng minh pipeline đã dừng.
- Khi đo thời gian từ mốc do người khác xác nhận, theo dõi UI trước lúc nhận xác nhận. Xác nhận đến muộn thì không kết luận Đạt.
- Lượt dùng lại biển số cần so cả mốc giờ trên UI, không chỉ trên API.

## Việc tiếp theo cho topic code

Sửa theo thứ tự R1, R2, R6, R7 (an toàn môi trường), R3, R4, R5 (đạt sai), rồi R8–R16. Cập nhật bàn giao cho R8 và R15, chạy lại compile, dry-run, secretScan rồi gửi commit mới để review lại. Chưa chạy các ca có bật pipeline trên web trước khi sửa R1, R2, R6.

## Lượt 2

Commit: `e16b1c3` (code sửa `0a4adb4`) · Ngày: 22/12/2026 · Kết luận: **Cần sửa**

Đọc `git diff 4dd127e e16b1c3` và kiểm lại từng tình huống trên code. 16 lỗi lượt 1 đã xử lý. Bản sửa còn hai lỗi Trung bình và một lỗi Thấp. Chưa chạy ca nào trên web.

### Kết quả chạy lượt 2

| Kiểm tra | Kết quả |
|---|---|
| `clean compileTestKotlin --no-build-cache --rerun-tasks` | Đạt, exit 0, không có cảnh báo |
| Dry-run `*tests.vehicle*` | Đạt, exit 0, 52 mã, mỗi mã một lần |
| Dry-run toàn project | Đạt, exit 0, 338 ca |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| `git diff --check` từ `4dd127e` và từ `500185d` | Đạt, exit 0 |

### Trạng thái R1–R16

| Mã | Trạng thái | Bằng chứng trên code |
|---|---|---|
| R1 | Đã xử lý | `keepStopped` theo dõi tới hết hạn của lệnh bật cuối. Mọi lệnh bật trên khu vực thật đều qua `issueStart`. Còn trường hợp giá trị lạ, xem R17 |
| R2 | Đã xử lý | `pipelineState` có ba nhóm giá trị, giá trị khác thành Blocked |
| R3 | Đã xử lý | Nhật ký và Recent results so cả giờ. Khối không có giờ được kiểm trước khi phát. Còn khe hở về thời điểm kiểm, xem R18 |
| R4 | Đã xử lý | `assertLive` dùng một hạn chung, quá hạn thì Blocked phần đo |
| R5 | Đã xử lý | Dùng path của nút Save, chỉ khi là PATCH. Bỏ 401, 404, 405 |
| R6 | Đã xử lý | `showZone` chờ khôi phục khu vực, teardown chờ nút bấm được |
| R7 | Đã xử lý | 024 gọi `startLimit()` ở đầu |
| R8 | Đã xử lý | 041 đọc nhãn chính sách trước khi tạo file, bàn giao đã bổ sung |
| R9 | Đã xử lý | Bắt request trong 1 giây sau click, làm hai lần. Request tự cập nhật cách 5 giây khó trùng cả hai lần |
| R10 | Đã xử lý | Điều kiện dữ liệu nằm ngoài `assertAll`. Các lời gọi API trong `assertAll` xem ở góp ý |
| R11 | Đã xử lý | Khu vực đang chạy thì không chọn lại Zone, bước 3 ghi Blocked |
| R12 | Đã xử lý | Chờ chữ hiện và tìm trên cả trang. 035 đọc thông báo ngay sau khi bấm |
| R13 | Đã xử lý | So cổng, điện thoại, Valid from và nhóm chính sách. Thiếu trường thì Blocked |
| R14 | Đã xử lý | Chỉ dùng trường đăng ký |
| R15 | Đã xử lý | Kiểm màu đỉnh, viền và nhãn. Cách chờ vùng khép xem R19 |
| R16 | Đã xử lý | API so biển bỏ dấu, lượt thiếu giờ thì Blocked |

### Lỗi mới

| Mã | Mức | Loại | file:dòng | TC | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|---|
| R17 | Trung bình | Luồng | `VehicleTestSupport.kt:360-369`, `showZone` | 009, 010, 019, 023, 024, 051, 052 | Teardown dùng chung `pipeline()`, hàm này dừng bằng `blocked` khi gặp giá trị lạ. Teardown thoát trước khi bấm tắt, nên pipeline test đã bật vẫn chạy. Lỗi có hiện trong báo cáo nhưng môi trường không được trả lại. | Khu vực ban đầu là "stopped". Sau Start, API trả "active" hoặc "error": test Blocked, teardown đọc lại cùng giá trị và dừng ngay. | Trong teardown, coi mọi giá trị khác STOPPED, kể cả chưa nhận ra, là cần tắt. Vẫn mở trang, bấm tắt, rồi mới báo giá trị lạ. `showZone` cũng không được dừng vì giá trị lạ khi đang trả lại môi trường. |
| R18 | Trung bình | Logic | `VehiclePassSupport.kt:90-101` | 003, 013–020 | Điều kiện "còn sai trước khi phát lượt" được đọc một lần, ngay sau khi 5 box có số. Khối kết quả biển số có thể chưa tải xong lúc đó. | Trang vừa mở, khối biển số còn trống nên qua kiểm trước. Kết quả lượt cũ của cùng xe hiện ra trong lúc chờ dev. `assertLive` thấy đúng ngay: 013 bước 3, 020 bước 2 đạt dù lượt mới chưa lên màn hình. | Chờ khối biển số ổn định (có biển số hoặc câu "No recognition result yet") trước khi kiểm. Kiểm lại ngay sau khi ghi tệp ready, trước khi dev phát lượt. |
| R19 | Thấp | Chạy | `VehicleVerificationTest.kt:408` | 022 | Chờ đúng 2 `polygon`, trong khi vùng phương tiện chỉ còn 2 đỉnh sau bước 5. | Web không vẽ `polygon` cho vùng 2 đỉnh: chỉ có 1 hình và ca fail sai, dù vùng thuật toán đã khép đúng. Bước này do bản sửa thêm, TC không có. | Chờ có hình mang màu viền `#10B981` rồi kiểm chính hình đó, không phụ thuộc tổng số hình. |

### Góp ý lượt 2

- 047 bước 6: PATCH chỉ gửi biển số. Nếu API đòi đủ trường và trả 400 vì thiếu trường khác, ca vẫn đạt. Khi chạy thật nên xem body lỗi có nói về biển số không, hoặc gửi lại body của Save và chỉ đổi biển.
- 041, 042 bước 6: cổng so với giá trị trong file. API trả mã cổng thay vì tên thì ca fail sai.
- Trong `assertAll` vẫn còn lời gọi có thể Blocked, như `whitelist(5)` ở 043, 047 và `waitRunning` ở 010. API phân trang hoặc trả giá trị lạ sẽ thành Fail.
- 021: API không có trường đăng ký và xe chưa đăng ký có compliance "Failed" thì ca chờ nhãn đỏ. Nên Blocked mỗi khi `registered` là null.
- 013–016, 020 dùng chung một xe, nên chạy liền nhau sẽ Blocked nếu không có xe khác xen giữa. Cần ghi rõ thứ tự phát cho dev.

Các góp ý lượt 1 không sửa đều có lý do chấp nhận được: `limit=200` cần để tìm lượt theo giờ, Excel kiểm tay, 033 và 034 đã kiểm danh sách xe, SecretScan là file dùng chung. Riêng 047 bước 3 vẫn là điểm phải xem ở lượt chạy đầu.

### Chưa kiểm được

- Chưa có Pass, Fail trên web và chưa phân biệt được flaky.
- Giả định DOM, API của lượt 1 vẫn còn. Thêm: bộ giá trị camera-state, thứ tự `circle` và `polygon` trong khung vẽ, `polygon` của vùng 2 đỉnh, phương thức của nút Save, giờ trên Recent results có trùng giờ API không.

### Việc tiếp theo cho topic code

Sửa R17 trước khi chạy ca có bật pipeline, R18 trước khi chạy đợt 4, R19 trước khi chạy 022. Các ca không bật pipeline ở đợt 1, 2 không bị ba lỗi này chặn, trừ 022.

## Lượt 3

Commit: `40237d8` (code sửa `095aad5`) · Ngày: 22/12/2026 · Kết luận: **Đạt** về code, chưa có kết quả chạy trên web.

Đọc `git diff db011c2 40237d8` và kiểm lại từng tình huống trên code. R17–R19 đã xử lý, không thấy lỗi mới phải sửa trước khi chạy.

| Kiểm tra | Kết quả |
|---|---|
| `clean compileTestKotlin --no-build-cache --rerun-tasks` | Đạt, exit 0, không có cảnh báo |
| Dry-run `*tests.vehicle*` | Đạt, exit 0, 52 mã, mỗi mã một lần |
| Dry-run toàn project | Đạt, exit 0, 338 ca |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| `git diff --check` từ `db011c2` và từ `500185d` | Đạt, exit 0 |

| Mã | Trạng thái | Bằng chứng trên code |
|---|---|---|
| R17 | Đã xử lý | `allStopped` trả false với trạng thái lạ và API lỗi, không dừng bằng `blocked`. `keepStopped`, `showZone` dùng hàm này nên teardown vẫn mở trang, bấm tắt rồi mới báo lỗi |
| R18 | Đã xử lý theo đề xuất lượt 2 | Chờ khối biển số có biển, có khối chưa đăng ký hoặc có câu "No recognition result yet", rồi kiểm trước và sau khi ghi tệp ready. 013 các giai đoạn sau, 017 và 018 lượt hai vẫn qua được bước chờ. 028 ở tab nhật ký nên bỏ qua bước chờ và so dòng theo giờ |
| R19 | Đã xử lý | Tìm vùng thuật toán theo viền `#10B981`, không phụ thuộc số hình |

### Cần xem ở lượt chạy đầu

- R18: nếu web hiện sẵn "No recognition result yet" trong lúc còn tải, cả hai lần kiểm trước đều có thể chạy trước khi kết quả cũ hiện ra. Hai lần này chỉ cách nhau rất ngắn, nên 013 bước 3 và 020 bước 2 vẫn có thể nhận kết quả cũ. Trước khi tin kết quả đợt 4, mở lại trang ở khu vực đã có lượt và xem câu này có hiện trước kết quả không. Nếu có, đối chiếu lượt mới nhất trên API trước khi phát lượt.
- Lần kiểm sau khi ghi tệp ready mà Blocked thì tệp ready vẫn còn, dev có thể phát lượt cho ca đã dừng. Dev nên xem log của ca trước khi phát.
- Các góp ý lượt 2 còn để lại (047 bước 6, 041 và 042 khi API trả mã cổng, lời gọi có thể Blocked trong `assertAll`) phụ thuộc response thật. 021 và thứ tự phát lượt đã sửa.
- Giả định DOM, API của lượt 1 và lượt 2 chưa được kiểm chứng. Pass, Fail và flaky chỉ biết sau khi chạy.
