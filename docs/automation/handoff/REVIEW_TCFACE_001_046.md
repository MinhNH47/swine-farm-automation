# Review TCFACE_001_046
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
