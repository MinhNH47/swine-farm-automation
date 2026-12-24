# Review TCFACE_001_046
Lượt mới nhất: [lượt 6](#lượt-6), commit `c7db0a6`, 24/12/2026, **Đạt** về code, chưa chạy trên web. Phần dưới đây là nội dung lượt 1, tiếp theo là [lượt 2](#lượt-2), [lượt 3](#lượt-3), [lượt 4](#lượt-4), [lượt 5](#lượt-5).

Commit: `ef9823c` (code `6e4b245`, gốc `456a521`) · Ngày: 24/12/2026 · Kết luận: **Cần sửa**

Lượt 1. Đọc độc lập `A364:I409` tab Testcases, Review UI v2 (tab 02, 03, 05, 07) và toàn bộ diff. Chưa chạy ca nào trên web vì chưa có yêu cầu, nên lỗi dưới đây suy ra từ code, chưa tái hiện trên trình duyệt. Có 3 lỗi Cao, 5 lỗi Trung bình, 13 lỗi Thấp.

## Kết quả chạy

| Kiểm tra | Kết quả |
|---|---|
| `git diff --check 456a521 ef9823c` | Đạt, exit 0 |
| `:tests:compileTestKotlin` | Đạt |
| Dry-run `*tests.face*` | Đạt, 46 ca |
| Dry-run toàn project | Đạt, 402 ca = 353 cũ + 46 TCFACE + 3 `TableFileTest`. Không mất tên hàm test cũ nào |
| `:tests:test --tests "*TableFileTest"` | 3/3 đạt, dữ liệu giả, không mở web |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| Đối chiếu TC_ID với cột A | 46/46, không thiếu, dư, trùng. Dòng 364–409 không dịch |
| Tên hàm, tag, DisplayName, cột C | Khớp 46/46: 24 Happy, 3 Accuracy, 4 E2E, 5 Security, 2 Edge, 7 Negative, 1 Recovery |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCFACE_001–046 | Không chạy | Không chạy | Không chạy | Chờ yêu cầu chạy trên web |

## Lỗi

Đường dẫn: test ở `tests/face`, page ở `pages/face`, trừ khi ghi khác.

| Mã | Mức | Loại | file:dòng | TC | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|---|
| R1 | Cao | Logic | `FaceBatchTest.kt:284-285`; `FaceRecordSupport.kt:240` | 035 bước 4 | Kiểm "kèm nội dung lỗi" bằng cách tìm một ô không nằm trong dữ liệu đã nhập. Tập `input` thiếu Department và Phone, là 2 cột mà `attachBatch` có ghi. | Báo cáo chép lại 10 cột của dòng lỗi, cột lỗi trống: ô Department dài hơn 3 ký tự và không có trong `input`, ca vẫn đạt. | Đọc cột lỗi theo tên cột, hoặc yêu cầu lỗi của dòng 4 chứa đường dẫn ảnh, dòng 5, 6 chứa userId ở ô khác ô dữ liệu. Tối thiểu thêm 2 giá trị thiếu vào `input`. |
| R2 | Cao | Logic | `FaceVerificationPage.kt:133`; `FacePassTest.kt:56-60` | 009 bước 5 | `faceBoxes` chỉ đếm `svg rect`, `svg polygon` và class có chữ "bounding", "bbox". Khung vẽ bằng `div` có viền, `canvas`, `svg path` hoặc vẽ sẵn trong luồng video không được đếm. | Web vẽ khung quanh mặt bằng `div` có class `absolute border-2`: `drawn` bằng 0, ca kết luận Đạt. Đây là điều chính TC cần kiểm. | Đếm mọi phần tử có viền nằm trên video, trừ hình bầu dục, nhãn và mã camera. Có `canvas` hoặc khung nằm trong luồng thì không kết luận được từ DOM: ghi `block` xem tay và bàn giao 009 là partial. |
| R3 | Cao | Logic | `FaceBatchTest.kt:252` | 035 bước 3 | Với dòng trùng hồ sơ đã có, ca chỉ đếm còn một hồ sơ mang mã đó. Upload ghi đè lên hồ sơ `PROFILE_ID` cũng cho đúng một hồ sơ. | API Upload nhận cả dòng 6 và cập nhật hồ sơ cũ bằng ảnh chụp màn hình điện thoại: ca vẫn đạt, hồ sơ dùng chung cho 034, 038, 040, 044–046 đã hỏng. | Chép JSON hồ sơ trước khi Upload và so lại như 034 đã làm (`:169`, `:190`). Kiểm thêm B4 chưa có hồ sơ sau lần Upload đầu. |
| R4 | Trung bình | Logic | `FaceProfilesTest.kt:277, 284` | 041 bước 3 | "Không lưu" chỉ kiểm hồ sơ còn Full Name cũ. Ở bước 3 Full Name đã nhập lại y cũ, nên điều kiện này luôn đúng. | Web báo lỗi ở ô ngày nhưng vẫn ghi 2 ngày sai: bước 3 đạt, bước 4 xóa ngày nên mất dấu. | So toàn bộ JSON hồ sơ trước và sau mỗi lần Save bị từ chối. |
| R5 | Trung bình | Logic | `FaceLogTest.kt:393, 424` | 020 bước 3, 5 | Kết luận vắng mặt khi có thể chưa đọc hết. Bước 3 chỉ xem trang đầu của bảng 50 dòng. Bước 5 bỏ qua kiểm đủ dòng khi response không có trường tổng, trong khi request giới hạn 100. | Ngày của L181 có hơn 50 lượt và L181 ở trang 2: bước 3 đạt. API không trả tổng và L181 ngoài 100 lượt đầu: bước 5 đạt. | Bước 3 so chân bảng với số dòng đang hiện, còn trang sau thì lật tiếp hoặc Blocked. Bước 5 thiếu trường tổng và nhận đủ giới hạn thì Blocked. |
| R6 | Trung bình | Logic | `FaceBatchTest.kt:35-36`; `pages/common/PanelPage.kt:94` | 031 bước 2 | `chips` tra từng chữ theo danh sách kỳ vọng nên thứ tự trả về luôn đúng. Ca không kiểm vị trí chip và dấu "›" mà Expected nêu. | Web xếp "Upload" lên đầu hoặc bỏ dấu "›": ca vẫn đạt. | Dùng `chipBoxes`, `chipSeparators` như 004 (`FaceVerificationTest.kt:149, 154`). Hai hàm này đang ở `FaceVerificationPage`, cần chuyển lên lớp chung. |
| R7 | Trung bình | Luồng | `FaceProfilesTest.kt:195-215`; `FaceBatchTest.kt:167` | 040, 034 | 040 sửa Full Name trên hồ sơ dùng chung rồi bấm Cancel nhưng không đăng ký trả lại và không gọi `qaOrigin()`. 034 gửi file lên Validate mà cũng không gọi `qaOrigin()`. | Cancel lại lưu, đúng lỗi TC muốn bắt: 040 Fail và hồ sơ `PROFILE_ID` mang tên tạm cho các ca sau. | Gọi `qaOrigin()` ở đầu 2 ca. Ở 040 gọi `keepProfile` với Full Name trước khi gõ. |
| R8 | Trung bình | Luồng | `FaceRegistrationTest.kt:219-326, 378, 420`; `FaceBatchTest.kt:228, 258, 312`; bàn giao, mục "Điểm lệch" | 026–030, 035, 036 | FACE-REG-16 ghi khuôn mặt đã có ở hồ sơ khác thì không lưu, API 409. 028 bước 6 kỳ vọng ngược lại: cùng khuôn mặt, khác User ID thì tạo hồ sơ mới. Bàn giao không nêu điểm lệch này. Các ca 026–030 đều đăng ký cùng người A, hồ sơ lại không xóa được. 035 dùng 6 mã nhưng không kiểm đủ 6 ảnh khác nhau. | Web theo FACE-REG-16: ca đầu lưu được, các ca sau và mọi lượt chạy lại nhận 409, báo Fail như lỗi sản phẩm. `IMAGE_DIR` có 3 ảnh `person`: 3 dòng nộp lại dùng đúng 3 ảnh đã đăng ký. | Ghi vào danh sách lệch để Rin chốt (Q1), giữ Expected của Testcases. Trong lúc chờ, `approvedImages` Blocked khi thiếu ảnh khác nhau, bàn giao nêu cần bao nhiêu người, bao nhiêu ảnh mỗi lượt. |
| R9 | Thấp | Logic | `FaceBatchPage.kt:64-69` | 031 bước 6 | `columnsUnder` bỏ mọi tên không nằm trong danh sách biết trước, nên cột thừa không bị phát hiện. | Trang ghi thêm cột "email": ca vẫn đạt. | Trả mọi thẻ tên cột dưới tiêu đề nhóm. |
| R10 | Thấp | Logic | `FaceRegistrationPage.kt:46-48` | 022 bước 2 | 3 tab con đọc theo thứ tự enum nên không kiểm được thứ tự trên trang. Module xe cũng viết như vậy. | Web đổi chỗ 2 tab con: ca vẫn đạt. | Đọc nút theo thứ tự DOM như `FaceLogPage.subTabs`. |
| R11 | Thấp | Logic | `FaceRegistrationTest.kt:133, 158` | 024 bước 3, 6 | `assertFalse(submit()?.enabled == true)` đạt cả khi nút Register FaceID không có trên trang. | Nút bị ẩn thay vì mờ: ca vẫn đạt. | `assertNotNull` trước, rồi kiểm mờ và khóa. |
| R12 | Thấp | Luồng | `FacePipelineTest.kt:131-142` | 010 bước 7 | Điều kiện "5 lượt trong hôm nay" nằm trong hàm trả về sớm khi thiếu `LOG_FIELDS`. | Thiếu `LOG_FIELDS`, có lượt hôm qua trong 5 dòng: bước 7 Fail thay vì Blocked. | Kiểm điều kiện này trước bước 7, không phụ thuộc `LOG_FIELDS`. |
| R13 | Thấp | Logic | `FaceLogTest.kt:350` | 019 bước 4 | Ô tìm khớp một phần nhưng ca đòi mọi dòng có đúng một tên. | Có hai người, tên người này chứa tên người kia: Fail sai. | Kiểm mọi tên chứa chữ đã tìm, có ít nhất một dòng đúng tên. |
| R14 | Thấp | Logic | `support/TableFile.kt`, `support/SampleFiles.kt` hàm đọc CSV | 019, 043 | CSV đọc theo UTF-8 và bỏ BOM, nên chưa chứng minh mở bằng Excel không lỗi font. Đã chấp nhận xem tay ở TCVEH_029, nhưng bàn giao TCFACE không ghi. | File thiếu BOM: ca vẫn đạt. | Ghi "mở bằng Excel: xem tay" vào bàn giao cho 019, 043. |
| R15 | Thấp | Bảo mật | `support/AccessTestSupport.kt:147-150` | 021 bước 5 | Khi web vẫn gửi request tải, thông báo Fail in path request. Tên file ảnh có mã người dùng theo mẫu ở tab 05. | Operator bấm icon tải và web gửi request: mã người trong lượt thật vào báo cáo. | Chỉ in số request hoặc phần path trước tên file. |
| R16 | Thấp | Luồng | `FaceLogTest.kt:441-443` | 021 | Thiếu lượt có ảnh hoặc lượt Unknown thì dừng cả ca, dù bước 3, 6, 7 không cần hai lượt này. | Đầu ngày chưa có lượt Unknown: không kiểm được quyền Export. | Dùng `block()` cho bước 2, 4, 5, 8 rồi chạy tiếp các bước còn lại. |
| R17 | Thấp | Logic | `FaceRegistrationTest.kt:297, 326-327` | 028 | Hồ sơ gốc được test thêm 2 ngày hiệu lực, lần 2 để trống và đòi API trống ngày. TC không nêu ngày ở cả hai lần. Chưa chắc web xóa hay giữ ngày cũ khi ghi đè với ô trống. | Web giữ ngày cũ khi ô trống: Fail ở bước 7 vì giả định của test. | Để trống ngày ở hồ sơ gốc, hoặc ghi giả định này vào bàn giao. |
| R18 | Thấp | Chạy | `FaceBatchTest.kt:141, 144` | 033 bước 2, 3 | `fileFrame(tên file)` phải null. Chưa chắc thông báo lỗi có nêu tên file không; nếu có thì Fail sai. Thiếu khóa chữ lỗi thì đọc ngay, không chờ web xử lý file. | Web báo "users.pdf is not supported". | Chỉ tìm tên file trong 2 ô file, có chờ ổn định. |
| R19 | Thấp | Luồng | `FaceLogPage.kt:18-42, 91-99`; `FaceProfilesPage.kt:31-45, 98-104` | — | Hai page viết trùng phần đếm chân bảng, kiểu tiêu đề cột, icon và bề rộng ô tìm. AGENTS.md yêu cầu không viết bản thứ hai. `FaceProfilesPage.waitForTable` (`:37`) không có nơi gọi. | Đọc code. | Đưa phần trùng lên `PanelPage`, xóa `waitForTable` ở `FaceProfilesPage`. |
| R20 | Thấp | Luồng | Bàn giao, bảng Testcase và mục "File đã thêm" | 003, 008, 011–013, 017 | 003 ghi "dưới 200 lượt", code dùng `LOG_LIMIT = 100` (`FaceTestSupport.kt:249`). 017 thiếu `API_LOG_DAY` thì thiếu cả bước 4, không chỉ bước 6. 008, 011–013 không nêu `START_SECONDS`. Các ca gọi `qaOrigin()` không nêu `SF_CAM_QA_ORIGIN`. Có 8 lớp test, bàn giao ghi 7. | So bàn giao với code. | Sửa số liệu và cột Fixture. |
| R21 | Thấp | Luồng | Bàn giao, mục "Điểm lệch" | 008, 031, 032 | Dòng 031, 032 nêu tab 05 ghi 11 cột, nhưng cũng tab 05 có dòng sau (câu 679, 673) đổi file mẫu: thêm department, bỏ address, idNumber, tức 10 cột như Testcases và FACE-BULK-04, 05. Ngược lại thiếu GEN-21: bật, tắt pipeline có hiệu lực trong tối đa 3 giây, còn 008 dùng thời gian tối đa do dev cung cấp. | Đọc tab 02, 05. | Bỏ hoặc sửa dòng 031, 032. Thêm dòng 008 với GEN-21 (Q2). |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| TCFACE_001–046 | Chưa chạy | Chưa chạy | Chưa có kết quả trên web để phân loại |

## Đã kiểm, không thấy lỗi

- **Tách từ module xe.** So từng dòng bị bỏ với code mới ở `pages/common`, `tests/support`: locator, thời gian chờ và assertion của TCVEH giữ nguyên. `CameraFlowSupport` chỉ chuyển `qaOrigin`, `browserToken`, `observeWithin` sang `AppTest`; `qaOrigin` nay chỉ nhận http, https. Chưa chạy lại TCVEH, TCCAM trên web.
- **Pipeline.** Chỉ bật, tắt khi có `PIPELINE_DEDICATED` và đúng origin QA. Việc trả lại đăng ký trước khi bấm, chạy cả khi ca lỗi và trước khi đóng phiên.
- **029.** Đăng ký bật lại dịch vụ trước khi nhờ dev dừng. Test không tự dừng dịch vụ.
- **011, 012.** 5 giây tính từ mốc người vào hình, có kiểm ghi lặp và đối chiếu hai màn hình.
- **Dữ liệu người thật.** Mọi ca TCFACE tắt screenshot, trace, video. Tên, số điện thoại so bằng `assertSame`, không in giá trị. File tạm ở `@TempDir`, file tải về được xóa. Client không có DELETE.
- **Quy tắc code.** `tests/face` không import Playwright, không có `Thread.sleep`, `println`, `!!` của Kotlin, URL viết cứng. Page không chứa assertion. Page FaceID có một hàm không ai gọi, xem R19.
- **Cấu hình.** 63 khóa `SF_TCFACE_*` trong `.env.example` khớp đúng tập khóa code dùng, giá trị trống.
- **Bàn giao.** 46 vị trí file:dòng đúng. Mọi Req ID FACE-* đã dẫn đều có ở tab 03. FACE-VERIFY-08 và FACE-PROFILE-09 chưa được dẫn ở TC nào. `FaceRoiSpec` giống bản ở nhánh `tcrole`.
- **045, 046.** Kết thúc Pass khi giả lập đạt dù bàn giao ghi partial, giống cách làm của `VehicleMobileTest`. Khi báo kết quả cần ghi rõ là giả lập.

## Chưa kiểm được

- Chưa có Pass, Fail trên web, chưa phân biệt được flaky. Mọi locator dựa trên nhãn của Testcases, chưa đối chiếu DOM thật.
- Tên trường API, bộ giá trị camera-state và các request do dev cung cấp.
- 046: chưa chắc WebKit trên Windows phát được luồng camera. Không phát được thì phân loại lỗi môi trường.

## Cần Rin chốt

| Mã | Nội dung |
|---|---|
| Q1 | Cùng khuôn mặt, khác User ID: Testcases 028 bước 6 tạo hồ sơ mới, FACE-REG-16 (chốt theo TaskHub CSF-28, CSF-89) không lưu và trả 409. Kết quả chốt quyết định cả cách chạy 026–030, 035, 036. |
| Q2 | 008: thời gian bật, tắt pipeline theo số dev cung cấp (Testcases) hay tối đa 3 giây (GEN-21). |
| Q3 | Các điểm trong mục "Điểm lệch cần Rin chốt" của bàn giao vẫn chờ, trừ dòng 031, 032 (xem R21). |

## Đề xuất thêm vào PLAYBOOK

- Kiểm "không lưu" hoặc "không ghi đè" bằng cách so toàn bộ bản ghi trước và sau. Đếm bản ghi hoặc xem một trường không đổi thì không đủ.
- Hàm đọc tra theo danh sách kỳ vọng không kiểm được thứ tự và phần tử thừa. Cần đọc theo DOM hoặc so vị trí.
- Khi kết luận không có phần tử trên trang, liệt kê các cách web có thể vẽ nó. Không nhận biết được hết thì ghi xem tay.

## Việc tiếp theo cho topic code

Sửa R1–R3 (đạt sai), rồi R4–R8. R9–R21 sửa hoặc ghi lý do không sửa vào bảng "Đã xử lý review". Chạy lại compile, dry-run, secretScan rồi gửi commit mới. Chưa chạy 034, 035, 040 trên web trước khi sửa R3, R7. Chưa chạy 026–030, 035, 036 trước khi chốt Q1, vì mỗi lượt để lại hồ sơ không xóa được.

## Lượt 2

Commit: `d225382` (code `2dd2a97`) · Ngày: 24/12/2026 · Kết luận: **Cần sửa**

Đọc diff `ef9823c..d225382` và đọc lại các ca có thay đổi theo Testcases. 21 lỗi lượt 1 đã xử lý xong 20, R18 mới xong một phần. Còn 1 lỗi Cao (R22) và 1 lỗi Trung bình (R23), đều ở phần chọn file hàng loạt. Đoạn code của R22 có từ lượt 1 và lượt 1 đã bỏ sót. Chưa chạy ca nào trên web.

### Kết quả chạy lượt 2

| Kiểm tra | Kết quả |
|---|---|
| `git diff --check` từ `456a521` và từ `ef9823c` đến `d225382` | Đạt, exit 0 |
| `:tests:compileTestKotlin` | Đạt |
| Dry-run `*tests.face*` | Đạt, 46 ca |
| Dry-run toàn project | Đạt, 402 ca |
| `:tests:test --tests "*TableFileTest"` | 3/3 đạt |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| Đối chiếu TC_ID với cột A, đọc lại `A363:A410` | 46/46, dòng 364–409 không dịch |
| Tên hàm, tag, DisplayName, cột C | Khớp 46/46 |
| file:dòng trong bàn giao | Đúng 46/46 |
| Khóa `SF_TCFACE_*` | 63 khóa, code và `.env.example` khớp nhau |
| Page object trên HTML giả, chạy Chromium | Kiểm `faceBoxes`, `waitForFile`, `holdsFile`, `fileFrame`, thứ tự chip, `columnsUnder`, `subTabs`. File thử đã xóa. HTML dựng theo chữ của Testcases, không phải DOM thật |

### Trạng thái R1–R21

| Mã | Trạng thái | Bằng chứng trên code |
|---|---|---|
| R1 | Đã sửa | `assertReport` lấy đủ 10 ô đã nộp và đòi một ô khác chứa đường dẫn ảnh hoặc userId, đúng FACE-BULK-11 |
| R2 | Đã sửa | `faceBoxes` đếm được khung `div`, `div` có chữ, bo góc nhỏ và `svg rect`, không đếm hình bầu dục và nhãn. 009 luôn Blocked chờ xem tay. Kiểu khung còn sót ở R25 |
| R3 | Đã sửa | 035 so toàn bộ JSON của hồ sơ trùng trước và sau Upload, kiểm dòng thiếu ảnh không được đăng ký |
| R4 | Đã sửa | 041 so toàn bộ JSON sau mỗi lần Save bị từ chối |
| R5 | Đã sửa | `findOnPages` đọc từng trang và so với tổng ở chân bảng, `assertStored` Blocked khi API trả thiếu lượt. Vòng lặp chưa có giới hạn, xem R24 |
| R6 | Đã sửa | `assertChips` so vị trí và dấu "›" cho 004, 031. HTML giả đảo thứ tự chip cho tọa độ ngược |
| R7 | Đã sửa | 034, 040 gọi `qaOrigin()`. 040 đăng ký trả lại trước khi gõ và so JSON sau Cancel |
| R8 | Đã sửa | Thiếu ảnh khác nhau thì Blocked, 035 dùng ảnh 1–6, 036 dùng ảnh 7–8. Bàn giao có Q1 và số người, số ảnh cần có |
| R9 | Đã sửa | `columnsUnder` trả cả tên lạ, HTML giả thêm cột `email` thì đọc được |
| R10 | Đã sửa | `subTabs` đọc theo thứ tự trên trang |
| R11 | Đã sửa | `assertRegisterLocked` đòi nút phải có, đúng nền mờ và khóa |
| R12 | Đã sửa | Thiếu `LOG_FIELDS` mà bước 7 lệch thì Blocked |
| R13 | Đã sửa | Mọi dòng khớp chữ đã tìm và có dòng đúng tên |
| R14 | Đã sửa | Bàn giao ghi 019, 043 xem tay bằng Excel, partial |
| R15 | Đã sửa | Thông báo chỉ in thư mục của request |
| R16 | Đã sửa | 021 ghi Blocked từng phần, các bước 3, 6, 7 vẫn chạy |
| R17 | Đã sửa | Hồ sơ gốc của 028 để trống ngày |
| R18 | Sửa một phần | Thông báo lỗi có tên file không còn gây Fail sai. `holdsFile` chưa có chỗ nào chứng minh nó thấy được file đã nhận, xem R23 |
| R19 | Đã sửa | Phần trùng nằm ở `PanelPage`, `waitForTable` đã xóa. Diff không đụng page và test của trang xe, `AccessLogPage` chỉ bỏ khai báo đã chuyển đi |
| R20 | Đã sửa | Số liệu, `START_SECONDS`, `SF_CAM_QA_ORIGIN`, 8 lớp test đã đúng |
| R21 | Đã sửa | Bỏ dòng 031, 032, thêm Q2 cho 008 |

### Lỗi mới

Test ở `tests/face`, page ở `pages/face`, trừ khi ghi khác.

| Mã | Mức | Loại | file:dòng | TC | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|---|
| R22 | Cao | Logic | `FaceMobileTest.kt:87, 115`; `FaceBatchTest.kt:146, 149`; `pages/common/BatchUploadPage.kt:37` | 045, 046 bước 6; 033 bước 4, 5 | `waitForFile` tìm tên file trong cả trang. Vùng thả file luôn ghi "Accepts: face_images.zip, users_faceid.csv, users_faceid.xlsx" (Testcases 031 bước 3), trùng đúng tên file mà test chọn. Assertion "chọn được file" vì vậy đúng cả khi web không nhận file. | HTML giả có dòng "Accepts…", chưa chọn file: `waitForFile("users_faceid.csv")` trả true. Trên điện thoại web không nhận file, 045, 046 vẫn qua bước 6. | Chỉ tìm trong 2 ô file, như `holdsFile`. 045, 046 có thể dùng tên file khác, ví dụ kèm mã chạy. |
| R23 | Trung bình | Logic | `pages/common/BatchUploadPage.kt:30-34`; `FaceBatchPage.kt:50-54`; `FaceBatchTest.kt:141, 144, 153-154, 159` | 033 bước 2, 3, 5, 6 | `fileFrame` và `fileFrameHasIcon` lấy phần tử đầu tiên có tên file, tức dòng "Accepts…" khi vùng thả còn hiện. Bước 5 so màu của vùng thả thay vì ô file nên Fail sai. `holdsFile` chỉ được dùng để khẳng định không có file, nên nếu tìm sai chỗ thì bước 2, 3, 6 vẫn đạt. Chưa chắc web thật có ẩn vùng thả sau khi chọn file không. | HTML giả đã nhận 2 file, ô nền #F0FDF4: `fileFrame` trả nền trong suốt, viền #D1D5DC của vùng thả. HTML giả đặt `input[type=file]` trong vùng thả, chưa chọn file: `holdsFile` trả true, bước 6 sẽ Fail sai. | Viết một locator cho ô file theo nhãn, không chứa vùng thả, dùng chung cho cả 4 hàm. Ở bước 5 thêm khẳng định `holdsFile` là true với cả 2 file. |
| R24 | Thấp | Chạy | `FaceLogTest.kt:410-419` | 020 bước 2, 3 | `while (true)` chỉ dừng khi trang trống hoặc nút Next khóa. Project không đặt timeout cho ca. | Web không khóa Next ở trang cuối, hoặc bấm Next không chuyển trang: ca chạy mãi, chặn cả lượt chạy. | Dừng khi `seen` đạt tổng ở chân bảng, hoặc khi trang mới giống trang trước. |
| R25 | Thấp | Logic | `FaceVerificationPage.kt:196-215` | 009 bước 5 | `faceBoxes` không đếm khung vẽ bằng `box-shadow` (class `ring-*` của Tailwind) và khung ghép từ các thanh `div` mảnh. Chưa gây đạt sai vì 009 luôn Blocked chờ xem tay. | HTML giả: hai kiểu khung này trả 0. | Đếm thêm `box-shadow`, hoặc ghi 2 kiểu này vào phần xem tay. |

### Góp ý

- 019, 043 kết thúc Pass dù bàn giao ghi partial. Khi báo kết quả cần nói rõ phần mở bằng Excel chưa kiểm.
- 021 bước 6: hệ thống chưa có lượt nào thì báo Fail, nên là Blocked vì thiếu dữ liệu.
- 020 bước 5: API trả danh sách trống nhưng trường tổng lớn hơn 0 thì `assertStored` vẫn kết luận không còn lượt.

### Điểm chờ Rin chốt

- **Q1** không chặn kết luận về code: code theo Testcases và bàn giao đã nêu điểm lệch. Q1 chặn việc chạy 026–030, 035, 036, vì hồ sơ tạo ra không xóa được.
- **Q2** không chặn kết luận về code: 008 dùng số giây lấy từ cấu hình.

### Chưa kiểm được

- Chưa có Pass, Fail trên web, chưa biết ca nào flaky. Locator chưa đối chiếu DOM thật.
- Trang xe chỉ kiểm bằng compile, dry-run và đọc diff. Chưa rà R22, R23 cho TCVEH dù `waitForFile`, `fileFrame` là hàm dùng chung.
- Tên trường API và request do dev cung cấp.

### Việc tiếp theo cho topic code

Sửa R22, R23. R24, R25 sửa hoặc ghi lý do không sửa. Khi sửa hàm ở `BatchUploadPage` cần giữ hành vi của TCVEH. Chạy lại compile, dry-run, secretScan rồi gửi commit mới.

## Lượt 3

Commit: `84e26f6` (code `8c503ef`) · Ngày: 24/12/2026 · Kết luận: **Đạt** về code

Đọc diff `d225382..84e26f6`, thử lại page object trên HTML giả. Không còn lỗi Cao hoặc Trung bình. Có 2 lỗi Thấp mới (R26, R27), cả hai chỉ có thể làm 033, 034–036, 045, 046 Fail sai, không gây đạt sai. Chưa chạy ca nào trên web, nên Đạt ở đây không phải Pass nghiệp vụ.

### Kết quả chạy lượt 3

| Kiểm tra | Kết quả |
|---|---|
| `git diff --check` từ `456a521` và từ `d225382` đến `84e26f6` | Đạt, exit 0 |
| `:tests:compileTestKotlin` | Đạt, không có cảnh báo |
| Dry-run `*tests.face*` | Đạt, 46 ca |
| Dry-run toàn project | Đạt, 402 ca |
| `:tests:test --tests "*TableFileTest"` | 3/3 đạt |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| Đối chiếu TC_ID với cột A, đọc lại `A363:A410` | 46/46, dòng 364–409 không dịch |
| Tên hàm, tag, DisplayName, cột C; file:dòng trong bàn giao | Khớp 46/46 |
| Khóa `SF_TCFACE_*` | 63 khóa, code và `.env.example` khớp nhau |
| Page object trên HTML giả, chạy Chromium | 14 cách dựng 2 ô file, 1 ô file trang xe, 9 kiểu khung trên video. File thử đã xóa |

### Trạng thái các mã còn mở ở lượt 2

R1–R17, R19–R21 đã đóng ở lượt 2, diff lần này không làm hỏng lại.

| Mã | Trạng thái | Bằng chứng |
|---|---|---|
| R18 | Đã sửa | `holdsFile` dùng chung `fileName` với `waitForFile`. Bước 4, 5 của 033 khẳng định thấy file nên là đối chứng cho bước 2, 3, 6 |
| R22 | Đã sửa | HTML giả có dòng "Accepts…", chưa chọn file: cả 2 tên file đều trả false. Tên file trong bảng xem trước hoặc nằm nhầm ô cũng trả false. Mọi nơi gọi (033, `attachBatch` của 034–036, 045, 046) đi qua hàm mới |
| R23 | Đã sửa | Đã chọn file, vùng thả còn hiện: `fileFrame` đọc đúng nền #F0FDF4, viền #05DF72, chữ #008236 của ô file. `input[type=file]` nằm trong vùng thả không còn gây nhận nhầm |
| R24 | Đã sửa | `findOnPages` dừng khi bảng không đổi sau khi bấm Next, thiếu dòng so với tổng thì Blocked. Có dòng mà chân bảng không ghi tổng thì Blocked. Bảng rỗng và tổng lớn hơn 0 thì Blocked |
| R25 | Đã sửa phần `box-shadow` | HTML giả: `ring` thường, `ring` nhiều lớp của Tailwind, màu `oklch`, `inset` đều trả 1. Bóng đổ thường và ring trong suốt trả 0. Khung ghép từ thanh mảnh để xem tay, chấp nhận vì 009 luôn Blocked chờ xem tay |

**Trang xe.** `BatchUploadPage.fileName` bản mặc định là đúng biểu thức cũ, `VehicleBatchPage` không ghi đè. Hành vi TCVEH giữ nguyên theo code, compile và dry-run.

### Lỗi mới

| Mã | Mức | Loại | file:dòng | TC | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|---|
| R26 | Thấp | Logic | `pages/face/FaceBatchPage.kt:90` | 033 bước 2, 3 | Phần đuôi của biểu thức nhận mọi chữ sau dấu `(`, `-`, `·`, `\|` hoặc chữ số. Câu báo lỗi trong ô file mở đầu bằng tên file kèm dung lượng bị coi là file đã nhận, trái với mô tả của hàm. Chữ lỗi thật do dev cung cấp, chưa biết. | HTML giả, ô ZIP có câu "face_images_25MB.zip (25 MB) exceeds 20 MB": `holdsFile` trả true, bước 3 Fail sai. | Chỉ nhận đuôi là dung lượng, ví dụ `(25 MB)`, rồi hết dòng. |
| R27 | Thấp | Luồng | `pages/face/FaceBatchPage.kt:94-95`; bàn giao, đoạn cuối | 033–036, 045, 046 | `fileSlot` dừng ở khối không có chữ "Accepts:". Ô file có dòng "Accepts:" riêng thì chỉ còn lại nhãn, không thấy tên file. Bàn giao mới ghi giả định về nhãn, chưa ghi giả định này. | HTML giả, mỗi ô có thêm "Accepts: .csv, .xlsx": `holdsFile` trả false dù đã nhận file. | Loại khối chứa cả dòng "Accepts: face_images.zip…", hoặc ghi thêm vào giả định. |

### Điểm chờ Rin chốt

Q1, Q2 như lượt 2, không chặn kết luận về code. Q1 vẫn chặn việc chạy 026–030, 035, 036.

### Chưa kiểm được

- Chưa có Pass, Fail trên web, chưa biết ca nào flaky.
- Cấu trúc thật của 2 ô file. HTML giả đặt 2 nhãn và 2 ô làm anh em trong cùng lưới thì tên file không được tìm thấy, ca Fail sai. Bàn giao đã ghi giả định này. Lần chạy web đầu tiên nên bắt đầu bằng 033 để xác nhận locator, vì ca này không tạo hồ sơ.
- `findOnPages` kiểm bằng đọc code, chưa thử trên bảng giả nhiều trang.
- Tên trường API và request do dev cung cấp. TCVEH chưa chạy lại trên web sau khi tách phần dùng chung.

### Việc tiếp theo cho topic code

R26, R27 có thể sửa khi đã thấy DOM thật ở lần chạy 033 đầu tiên. Không cần thêm lượt review trước khi chạy trên web.

## Lượt 4

Commit: `ccba369` (code `f8d86f2`) · Ngày: 24/12/2026 · Kết luận: **Đạt** về code

Phạm vi: R26, R27, diff `84e26f6..ccba369` và mọi nơi gọi `fileName`. Hai mã đã sửa đúng tình huống nêu ở lượt 3. Có 3 lỗi Thấp mới. R28 có thể gây đạt sai ở 045, 046 bước 6, nhưng chỉ khi web ghi sẵn tên file mẫu trong thẻ riêng ở cạnh ô file. Lý do giữ mức Thấp ghi ở dưới bảng. Chưa chạy ca nào trên web.

### Kết quả chạy lượt 4

| Kiểm tra | Kết quả |
|---|---|
| `git diff --check` từ `456a521` và từ `84e26f6` đến `ccba369` | Đạt, exit 0 |
| `:tests:compileTestKotlin` | Đạt, không có cảnh báo |
| Dry-run `*tests.face*` | Đạt, 46 ca |
| Dry-run toàn project | Đạt, 402 ca |
| `:tests:test --tests "*TableFileTest"` | 3/3 đạt |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| TC_ID, cột C đọc lại từ sheet `A363:C410`; tên hàm, tag, DisplayName; file:dòng trong bàn giao | Khớp 46/46 |
| Steps, Expected của 031–036, 045, 046 đọc lại từ sheet | Khớp kịch bản đang code |
| Page object trên HTML giả, chạy Chromium | 142 phép so, 119 đúng như mong đợi, 23 lệch. Các phép lệch nằm ở R28, R29. Bộ này tự dựng, khác bộ 96 phép so ghi trong bàn giao; bộ đó không commit nên chưa kiểm lại được. File thử đã xóa |

### Trạng thái R26, R27

| Mã | Trạng thái | Bằng chứng |
|---|---|---|
| R26 | Đã sửa | Nhận tên file đứng một mình hoặc kèm `(1.2 KB)`, `· 12 KB`, `\| 12 KB`, `- 12 KB`, `(1,234 bytes)`, `(1.2 MiB)`. Không nhận 13 cách ghi câu lỗi liền chữ, gồm "(25 MB) exceeds 20 MB", "(25 MB > 20 MB)", "- 25 MB. Max 20 MB", có `<br>` hoặc `span` ở phần sau. Tên file nằm riêng trong thẻ thì còn sót, xem R29 |
| R27 | Đã sửa | Ô file có dòng "Accepts: .csv, .xlsx" riêng: đã chọn thì thấy, đúng màu và icon, chưa chọn thì không thấy. Vùng thả đúng chữ như Testcases, kể cả tách thẻ, xuống dòng, dùng `&nbsp;`, đặt trước, sau, giữa 2 ô hoặc chung khối với một ô: không bị tính là đã nhận |

**Trang xe.** Diff không đụng `BatchUploadPage`, `VehicleBatchPage` và thư mục `tests`. Bản mặc định vẫn tìm cả trang, hành vi TCVEH không đổi.

### Lỗi mới

| Mã | Mức | Loại | file:dòng | TC | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|---|
| R28 | Thấp | Logic | `pages/face/FaceBatchPage.kt:97-98`; `tests/face/FaceMobileTest.kt:87, 115` | 045, 046 bước 6; 033 bước 4, 6 | Vùng thả nay nhận theo đúng cả dòng chữ. Web ghi khác thứ tự hoặc dấu, tách tên file thành thẻ riêng và đặt vùng thả chung khối với đúng một ô thì tên ghi sẵn bị tính là file đã nhận. Dòng gợi ý trong ô có tên file ở thẻ riêng cũng vậy. Bản `84e26f6` không gặp vì loại mọi khối có "Accepts:". | HTML giả, chưa chọn file: ô CSV có `Accepts: <code>users_faceid.csv</code>`, `holdsFile("users_faceid.csv")` trả true. | 045, 046 dùng tên file có mã chạy, như `attachBatch`. Cách này hết đạt sai dù web dựng thế nào. |
| R29 | Thấp | Logic | `pages/face/FaceBatchPage.kt:90, 120` | 033 bước 2, 3; 033–036, 045, 046 | Câu lỗi trong ô file bọc tên file bằng thẻ riêng vẫn bị coi là đã nhận, gây Fail sai. Dung lượng ghi kiểu `– 12 KB`, `[12 KB]`, `/ 12 KB`, `(12 KB, 1 row)`, `12 KB / 20 MB` trong cùng thẻ thì không thấy file, cũng Fail sai. Bàn giao chưa ghi trường hợp câu lỗi. | HTML giả, ô ZIP có `<b>face_images_25MB.zip</b> exceeds 20 MB`: `holdsFile` trả true. | Đợi DOM thật ở lần chạy 033 đầu tiên rồi chỉnh. Ghi thêm vào phần giả định. |
| R30 | Thấp | Luồng | Bàn giao `TCFACE_001_046.md:220, 223` | — | Dòng "Accepts:" thuộc TCFACE_031 bước 3, bàn giao ghi TCFACE_032. Phần tích hợp ghi "chỉ cần gộp `tcface` vào", nhưng gộp vào `tcfpz` hay `tcfmon` đều xung đột ở `PLAYBOOK.md`, mục PB-077. `tcrole` cũng đã chứa `84e26f6`, chưa có `f8d86f2` mà không được nhắc. | `git merge-tree --write-tree tcfpz ccba369`, tương tự với `tcfmon`, `tcrole`. | Sửa mã TC. Ghi: giữ PB-077 bản mới của `tcface` và giữ các mục PB từ 078 của nhánh kia. Thêm `tcrole`. |

**Vì sao R28 ở mức Thấp.** Cấu trúc gây lỗi khác chữ vùng thả mà Testcases 031 mô tả, hoặc cần một dòng gợi ý mà Testcases không nêu. Nếu web có tên file ghi sẵn cạnh ô thì 033 bước 6 sẽ Fail, vì sau Clear Upload tên file vẫn còn. 034–036 dùng tên file có mã chạy nên không bị. Vì vậy chưa nhận Pass của 045, 046 bước 6 trước khi 033 qua bước 6 trên cùng bản web, trừ khi đã sửa R28.

### Bàn giao

Đúng: hash `f8d86f2`, `2360928`; `origin/tcface` đang ở `84e26f6`; `tcfpz`, `tcfmon` tách từ `84e26f6`, chưa có `f8d86f2` và không sửa `FaceBatchPage.kt`. Phần cần sửa nằm ở R30.

### Điểm chờ Rin chốt

Q1, Q2 như các lượt trước, không chặn kết luận về code. Q1 vẫn chặn việc chạy 026–030, 035, 036.

### Chưa kiểm được

- Chưa có Pass, Fail trên web, chưa biết ca nào flaky. Cấu trúc thật của 2 ô file, vùng thả và chữ báo lỗi chưa biết.
- TCVEH chưa chạy lại trên web sau khi tách phần dùng chung.

### Việc tiếp theo cho topic code

Nên sửa R28 trước khi chạy 045, 046, vì chỉ cần đổi tên file. R29 chỉnh theo DOM thật. R30 sửa ở lần cập nhật bàn giao kế tiếp.

## Lượt 5

Commit: `39e61c0` (code `518d4c6`) · Ngày: 24/12/2026 · Kết luận: **Đạt** về code

Phạm vi: R28, R30 và phần ghi về R29, diff `ccba369..39e61c0`. R28 đã sửa, R30 sửa gần đủ. Có 2 lỗi Thấp mới, không chặn. Chưa chạy ca nào trên web.

### Kết quả chạy lượt 5

| Kiểm tra | Kết quả |
|---|---|
| `git diff --check` từ `456a521` và từ `ccba369` đến `39e61c0` | Đạt, exit 0 |
| `:tests:compileTestKotlin` | Đạt, không có cảnh báo |
| Dry-run `*tests.face*` | Đạt, 46 ca |
| Dry-run toàn project | Đạt, 402 ca |
| `:tests:test --tests "*TableFileTest"` | 3/3 đạt |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| Tên hàm, tag, DisplayName, cột C (theo sheet đọc ở lượt 4); file:dòng trong bàn giao | Khớp 46/46 |
| Page object trên HTML giả, chạy Chromium, màn 390×844 | 7 trường hợp cho tên file có mã chạy, 6 đúng, 1 lệch ở R31. File thử đã xóa |
| `git merge-tree --write-tree`, chỉ tính kết quả gộp, không gộp thật | Xem R30, R32 |

### Trạng thái R28–R30

| Mã | Trạng thái | Bằng chứng |
|---|---|---|
| R28 | Đã sửa | 045, 046 chọn `users_<runId>.csv`, `runId` có dạng `yyyyMMddHHmmss` nên không trùng chữ in sẵn. HTML giả từng gây đạt sai ở lượt 4 (gợi ý hoặc vùng thả tách thẻ) nay trả false khi chưa chọn, trả true khi ô hiện tên file, có hoặc không kèm dung lượng. Bước 6 vẫn kiểm "chọn file được", bố cục xếp dọc và không cuộn ngang. `CSV_NAME` đã xóa, không còn nơi dùng |
| R29 | Để lại có chủ đích, chấp nhận | Bàn giao đã ghi giả định về câu báo lỗi và chữ đi kèm tên file. Câu "Chỉ gây Fail sai" chưa đúng hết, xem R31 |
| R30 | Đã sửa, còn thiếu một ý | Đúng TCFACE_031 bước 3. `tcfpz`, `tcfmon`, `tcrole` có `84e26f6`, chưa có `f8d86f2`, `518d4c6`. Gộp từng nhánh này với `integration/automation` (`166ed3a`) chỉ xung đột ở `PLAYBOOK.md`, `TONG_HOP_AUTOMATION.md`, code không xung đột. `tccompat` có `FaceBatchPage.kt` trùng từng byte với bản `84e26f6` và xung đột ở file này. Phần còn thiếu ở R32 |

### Lỗi mới

| Mã | Mức | Loại | file:dòng | TC | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|---|
| R31 | Thấp | Logic | `tests/face/FaceMobileTest.kt:86-89`; `pages/face/FaceBatchPage.kt:90`; bàn giao, dòng R29 | 045, 046 bước 6 | Web từ chối file và báo lỗi ngay trong ô, tên file bọc thẻ riêng, thì bước 6 vẫn đạt. Vì vậy R29 không chỉ gây Fail sai. Cần đủ cả hai điều kiện nên giữ mức Thấp. 033 không bị vì bước 5 còn kiểm màu ô và nút Validate File. Lượt 4 cũng đã ghi thiếu ý này. | HTML giả, ô CSV có `<b>users_<mã chạy>.csv</b> is empty`: `waitForFile` trả true. | Sau `waitForFile`, kiểm thêm nền ô bằng `fileFrame` là #F0FDF4 như 033. Hoặc sửa câu trong bàn giao. |
| R32 | Thấp | Luồng | Bàn giao `TCFACE_001_046.md:4` và đoạn "Khi tích hợp" | — | Dòng 4 ghi "Đã push tới `84e26f6`… Chưa merge", nhưng `integration/automation` đã gộp `ccba369` và đã push ở `166ed3a`. Phần `tccompat` thiếu xung đột ở `.env.example`. Nhánh này cũng dùng mã PB-069 cho nội dung khác PB-069 của `tcface`. | `git merge-base --is-ancestor ccba369 origin/integration/automation`; `git merge-tree --write-tree tccompat 39e61c0`. | Cập nhật dòng 4. Ghi thêm: `.env.example` giữ khóa của cả hai bên, đổi mã PB-069 của `tccompat`. |

### Điểm chờ Rin chốt

Q1, Q2 như các lượt trước, không chặn kết luận về code. Q1 vẫn chặn việc chạy 026–030, 035, 036.

### Chưa kiểm được

- Chưa có Pass, Fail trên web. DOM thật của 2 ô file, vùng thả và câu báo lỗi chưa biết.
- Chưa compile bản gộp của các nhánh, chỉ xem xung đột văn bản.

### Việc tiếp theo cho topic code

R31, R32 sửa ở lần cập nhật kế tiếp, không cần giữ lại bản này. Bản trên `integration/automation` còn thiếu `518d4c6`, nên gộp trước khi chạy 045, 046.

## Lượt 6

Commit: `c7db0a6` (code `7232c08`) · Ngày: 24/12/2026 · Kết luận: **Đạt** về code

Phạm vi: R31, R32, diff `39e61c0..c7db0a6`. Cả hai đã sửa. Có 1 lỗi Thấp mới về thời điểm đọc màu, chưa chắc xảy ra trên web thật. Chưa chạy ca nào trên web.

### Kết quả chạy lượt 6

| Kiểm tra | Kết quả |
|---|---|
| `git diff --check` từ `456a521` và từ `39e61c0` đến `c7db0a6` | Đạt, exit 0 |
| `:tests:compileTestKotlin` | Đạt, không có cảnh báo |
| Dry-run `*tests.face*` | Đạt, 46 ca |
| Dry-run toàn project | Đạt, 402 ca |
| `:tests:test --tests "*TableFileTest"` | 3/3 đạt |
| `:tests:secretScan` | Đạt, 4 khóa mật khẩu, không thấy rò rỉ |
| file:dòng trong bàn giao | Đúng 46/46. Diff không đổi tên hàm, tag, DisplayName |
| `assertPaint`, `FILE_ACCEPTED` thật trên HTML giả, chạy Chromium, màn 390×844 | 7/7 trường hợp đúng như mong đợi, thêm 1 trường hợp đổi màu có hiệu ứng ở R33. File thử đã xóa |

### Trạng thái R31, R32

| Mã | Trạng thái | Bằng chứng |
|---|---|---|
| R31 | Đã sửa | Câu lỗi bọc tên file bằng thẻ riêng, nằm dưới ô, trong ô xám hoặc trong khung đỏ: bước 6 Fail. Ô đã nhận file, có hoặc không kèm dung lượng: đạt. Tên file hiện ở ô chưa đổi sang màu đã nhận: Fail. `FILE_ACCEPTED` chuyển lên `FaceRecordSupport`, cùng 3 giá trị theo Testcases 033 bước 5, chỉ còn một bản. Thân hàm 033 không đổi. Câu "Chỉ gây Fail sai" ở dòng R29 của bàn giao nay đúng |
| R32 | Đã sửa | Dòng đầu bàn giao khớp git: `origin/integration/automation` ở `166ed3a`, chứa `ccba369`, chưa chứa `518d4c6`; `origin/tcface` ở `84e26f6`. `tccompat` xung đột ở `FaceBatchPage.kt`, `.env.example`, `PLAYBOOK.md` và trùng mã PB-069, đúng như bàn giao ghi |

### Lỗi mới

| Mã | Mức | Loại | file:dòng | TC | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|---|
| R33 | Thấp | Chạy | `tests/face/FaceMobileTest.kt:90`; `tests/face/FaceBatchTest.kt:153` | 045, 046 bước 6; 033 bước 5 | Màu ô được đọc một lần ngay khi tên file hiện. Nếu web đổi màu có hiệu ứng thì đọc trúng màu giữa chừng và Fail sai, lúc được lúc không. Chưa chắc web có hiệu ứng này nên để mức Thấp. Ở 033 cách đọc này có từ trước. | HTML giả, ô có `transition: all .15s`: đọc ngay thì Fail, sau 400 ms thì đạt. | Chờ nền ô thành #F0FDF4 bằng `face.waitUntil` rồi mới gọi `assertPaint`. |

### Điểm chờ Rin chốt

Q1, Q2 như các lượt trước, không chặn kết luận về code. Q1 vẫn chặn việc chạy 026–030, 035, 036.

### Chưa kiểm được

Chưa có Pass, Fail trên web. DOM thật của 2 ô file và câu báo lỗi chưa biết. Chưa compile bản gộp của các nhánh.

### Việc tiếp theo cho topic code

R33 không chặn. Có thể sửa luôn, hoặc xem lại nếu 033, 045, 046 Fail ở màu ô file trong lần chạy web đầu tiên. `integration/automation` cần gộp thêm `518d4c6`, `7232c08` trước khi chạy 045, 046.
