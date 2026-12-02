# Review TCNAV_N2_N4

Commit `f3a97a197edf87eca5f03ceae4f199e64d607f9c` · Ngày 02/12/2026 · Kết luận **Cần sửa**

## Đối chiếu Testcases

Đọc độc lập Google Sheets lúc 23:34 và đọc lại lúc 23:55 (GMT+7) khi checkout commit bàn giao. `Testcases!A1:A573` xác nhận header dòng 29 và toàn module dòng 107–125. `Testcases!A107:I125` trùng giữa hai lần đọc. Phạm vi review 009–019 ở dòng 115–125.

| TC_ID | Đối chiếu bước và Expected |
|---|---|
| TCNAV_009 | Hai payload đúng tên, mức và mốc giờ. Kiểm hai dòng Live và cột Time, thời gian chi tiết và khung video, chuông, đổi VI rồi EN, API limit 50 đối chiếu thời điểm publish. Vị trí thời gian bên phải dòng chuông còn thiếu (R3). |
| TCNAV_010 | Hai timestamp giữ nguyên UTC và GMT+7, kiểm qua ngày mới, số 0 đầu, thứ tự Most Recent và GET limit 50. Nhánh xác nhận All time khi thiếu dropdown còn có thể pass sai (R1). API không có offset cần xác nhận với dev là giờ Việt Nam. |
| TCNAV_011 | Seed đúng lượt, ghi giờ và mã event ở +07, chuyển context giữ phiên trong bộ nhớ, xác nhận +09, reload, kiểm cùng event, chuông và API, rồi +07 và reload lần nữa. |
| TCNAV_012 | Mở đúng fixture camera, Tổng camera, xác nhận giữa màn và lớp phủ, kiểm tiêu đề/câu hậu quả, viền và vị trí nút, kiểm hai mã màu, bấm ngoài và Hủy, GET 200 giữ danh tính camera. Tiêu chí literal cameraId đúng sheet và Fail trên môi trường. |
| TCNAV_013 | Bước 1–3 đã kiểm hai số đếm, mở đúng hộp, vẫn thấy camera trên UI và trong GET. Dừng ở bước 4 trước Xóa rồi Hủy hộp. Bước 4–7 cần xác nhận fixture được phép xóa và hợp đồng POST phục hồi. |
| TCNAV_014 | Hai seed tách riêng, actor chọn theo đúng mô tả có mã lượt chạy. Kiểm Resolved/False Positive, quan sát hộp và overlay, chi tiết và API đối chiếu hai trạng thái. Bổ sung trạng thái trước click để chứng minh có thay đổi (R6). |
| TCNAV_015 | Có phần mở service theo fixture, kiểm nội dung/nhập sai hoa và thiếu ký tự, khớp đúng, Hủy, mở lại và đóng X hoặc Hủy. Bước 3–4 thiếu kiểm nút mờ (R4). Cần GET và schema S0/R0 trước/sau để chứng minh không restart. Không có thao tác click nút restart trong hộp. |
| TCNAV_016 | Android Chromium đúng viewport và seed. Mở trực tiếp, reload, kiểm phiên/sidebar/overflow, API limit 1 và dòng đầu, 404 dọc/ngang, nút quay về Dashboard. Cần đọc đúng items[0] và kiểm thông điệp 404 (R2, R5). |
| TCNAV_017 | WebKit iOS đúng profile, seed riêng; cùng các bước và Expected 016 (R2, R5). |
| TCNAV_018 | Android Chromium, locale VI, seed đúng camera; sidebar phủ, camera table và cuộn trong bảng, xác nhận giữa màn, xoay hai chiều, Hủy, GET giữ camera, rồi kiểm sidebar và hai dòng thời gian Sự kiện AI. |
| TCNAV_019 | WebKit iOS, locale VI, seed riêng; cùng các bước và Expected 018. |

## Kết quả chạy

Worktree review ở đúng commit detached. Compile `:tests:compileTestKotlin --rerun --no-build-cache` và `git diff --check` đạt. Chạy ba class `NavigationTimeTest`, `NavigationConfirmationTest`, `NavigationMobileTest` với tag TCNAV và Chrome headless hoặc profile thiết bị tương ứng. Lượt nhóm có **0 Pass · 1 Fail · 0 Skip · 10 Blocked**. Chạy thêm hai lần TCNAV_012 với `--tests` và `--rerun`.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCNAV_009 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_010 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_011 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_012 | Fail | Fail | Fail | Bước 1–6 qua. GET bước 7 trả 200, camera vẫn có, thiếu trường literal `cameraId`. |
| TCNAV_013 | Blocked | — | — | Bước 1–3 qua. Cần fixture được phép xóa và request tạo lại đã xác nhận cho bước 4–7. Hộp được Hủy. |
| TCNAV_014 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_015 | Blocked | — | — | Thiếu `SF_TEST_EDGE_SERVICE_NAME` và điều kiện dịch vụ/container ở sheet. |
| TCNAV_016 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_017 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_018 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_019 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |

Các lượt test hoàn tất nối tiếp sau worktree code (PB-012). JUnit ghi Blocked dưới dạng skipped vì điều kiện chạy. Secret scan tự động và standalone trước commit đều đạt với 4 khóa. Phiên TCNAV tắt screenshot, video và trace. Report do lượt review tạo là JSON. Không thấy giá trị token, mật khẩu, cấu hình camera hay body xác thực được ghi trong diff mới. Đổi múi giờ giữ storage state ở bộ nhớ.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Logic | `EventsPage.kt:45–52` | Nhánh thiếu select All time trả true nếu selector date inputs rỗng. Đây không phải tín hiệu UI xác nhận khoảng All time. | Trang có bộ lọc thời gian tùy chỉnh đang giới hạn hoặc bộ lọc mặc định ngoài date inputs. `all()` trên danh sách rỗng trả true. | Đọc hoặc đặt đúng trạng thái All time từ control/contract hiện có. Nếu không có tín hiệu thực tế, báo rõ điểm thiếu theo sheet. |
| R2 | Cao | Logic | `NavEventSpec.kt:17` | Bước 3 của 016/017 cần đúng `items[0]`. Helper dùng parser fallback lấy mảng khác và lọc bỏ phần tử không phải object trước khi lấy đầu. | Response `items` bắt đầu bằng null rồi đến một object giống dòng UI. Assertion có thể chấp nhận object ở index 1. | Đọc đúng key `items`, giữ nguyên vị trí index 0, bác phần tử sai kiểu. |
| R3 | Trung bình | Logic | `EventBellPage.kt:16–17`, `NavigationTimeTest.kt:55` | 009 bước 5 yêu cầu thời gian nằm bên phải dòng chuông. Helper đọc hai dòng text theo tổ tiên DOM nhưng chưa kiểm vị trí. | Dời nhóm ngày giờ sang bên trái mô tả; hai chuỗi ngày giờ giữ nguyên nên test vẫn đạt. | Lấy box của cụm thời gian và nội dung trong cùng dòng. Kiểm thời gian nằm bên phải ở 009, giữ kiểm văn bản của 011. |
| R4 | Trung bình | Logic | `NavigationConfirmationTest.kt:246–250` | Bước 3 và 4 của 015 chỉ kiểm disabled và hint. Sheet yêu cầu nút vẫn mờ khi nhập sai. | Lỗi CSS làm nút hết mờ ở trạng thái mismatch nhưng thuộc tính disabled vẫn đúng. | Gọi thêm kiểm `actionLooksDisabled` cho hai bước mismatch. |
| R5 | Trung bình | Logic | `NavigationMobileTest.kt:89–99` | Heading riêng dạng `404` có thể đủ qua bước 4 dù nội dung không báo không tìm thấy trang. | Một route hiển thị heading `404` và nút Dashboard, không có thông báo. | Kiểm thông báo không tìm thấy bằng locator của NotFoundPage trong thời hạn bước 4. |
| R6 | Trung bình | Logic | `NavigationConfirmationTest.kt:121–129` | Bước 2–3 chỉ quan sát trạng thái đích sau click. | Seed đã mang trạng thái đích và thao tác click không đổi gì. Assertion có thể đạt. | Xác nhận trạng thái ban đầu hiện hữu và khác đích trước thao tác của từng seed. |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| TCNAV_012 | API dùng `id`, sheet yêu cầu `cameraId` | Fail do lệch hợp đồng API và Expected | Ba lượt đều Fail ở cùng assertion literal. Điều kiện nhận diện camera đã qua bước 7. Rin/dev cần chốt tên field chính thức. |
| TCNAV_013 | Thiếu hợp đồng phục hồi và fixture xóa | Blocked, kiểm được bước 1–3 | Dừng trước thao tác xóa. Fixture cần được phép xóa và được phục hồi bằng POST đã xác nhận. |
| TCNAV_015 | Thiếu fixture service/container và GET | Blocked | Chưa có dữ liệu đủ để xác minh S0/R0. Code chỉ mở hộp theo fixture và đóng bằng X/Hủy. |
| TCNAV_009–011, 014, 016–019 | Thiếu camera seed | Blocked do môi trường | Thiếu `SF_CAMERA_ID`. Các điểm R1–R6 nhận diện trong review tĩnh. |

## Đề xuất thêm vào PLAYBOOK

- Khi Expected yêu cầu index cụ thể trong mảng API, giữ nguyên vị trí và key qua bước parse.
- Kiểm ngày giờ hai dòng bằng nội dung, bổ sung hình học khi sheet ghi vị trí bên phải hoặc yêu cầu chữ vừa khung.

## Việc tiếp theo cho ChatGPT

Sửa R1–R6 và bàn giao commit mới. Giữ đúng contract cameraId của 012 trước khi Rin/dev chốt. Cần `SF_CAMERA_ID` cho các seed, xác nhận timezone của thời gian API không offset, dữ liệu/POST phục hồi camera xóa của 013 và danh tính dịch vụ cùng GET/schema container của 015. Kiểm mobile trên thiết bị thật và web chính thức HTTPS khi có môi trường.

## Lượt 2

Commit `affd6ca048e9aa23091c814ef54deacea1d72b0f` · Ngày 03/12/2026 · Kết luận **Đạt** với các phụ thuộc môi trường và hợp đồng API ghi bên dưới.

Đọc lại `Testcases!A1:A573` và `Testcases!A107:I125` lúc 00:03 (GMT+7). Header, phạm vi và dữ liệu A–I trùng lượt trước. Worktree review checkout detached đúng hash. `:tests:compileTestKotlin --rerun --no-build-cache` và `git diff --check` đạt.

### Kết quả chạy

Chạy đủ 11 ca theo ba class và tag TCNAV. Lượt nhóm có **0 Pass · 1 Fail · 0 Skip · 10 Blocked**. Chạy lại 012 thêm hai lần bằng `--tests` và `--rerun`. Cả ba kết quả 012 cùng thông báo assertion ở bước 7.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCNAV_009 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_010 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. Kiểm control All time của môi trường khi có seed. |
| TCNAV_011 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_012 | Fail | Fail | Fail | Bước 1–6 đạt. GET camera 200 và có đúng camera. Assertion literal `cameraId` ở bước 7 Fail. |
| TCNAV_013 | Blocked | — | — | Bước 1–3 đạt. Chờ fixture được phép xóa và POST phục hồi đã xác nhận. |
| TCNAV_014 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_015 | Blocked | — | — | Thiếu tên fixture dịch vụ/container và GET với schema so S0/R0. |
| TCNAV_016 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_017 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_018 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_019 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |

### Kiểm lại R1–R6

| Mã | Kết quả | Bằng chứng code và giới hạn runtime |
|---|---|---|
| R1 | Đã sửa | 010 yêu cầu dropdown thật và xác nhận option All time đang chọn. Thiếu control làm assertion Fail. Ca chưa đến bước này vì thiếu seed. |
| R2 | Đã sửa | Đọc đúng root `items`, lấy nguyên index 0 và bác kiểu sai, rồi 016–017 mới so với dòng đầu UI. Tìm theo mô tả dùng cùng contract items. |
| R3 | Đã sửa | Hai dòng ngày giờ và mô tả lấy trong cùng mục. 009 so vị trí hai dòng bên phải mô tả; 011 giữ Expected đối chiếu thời gian. Hình học chuông trên môi trường còn chờ seed. |
| R4 | Đã sửa | 015 bước 3–4 giữ kiểm disabled và thêm opacity riêng để đối chiếu trạng thái mờ. Các thao tác đóng vẫn dùng Hủy hoặc nút X. |
| R5 | Đã sửa | 016–017 bước 4 yêu cầu đúng path, heading 404 và thông báo tiếng Anh trong cùng giới hạn 10 giây. |
| R6 | Đã sửa | 014 đọc trạng thái hiện hữu của từng seed, xác nhận khác đích, sau đó click đúng dòng và chờ trạng thái mới. |

Thay đổi mốc camera ở 012–013 chờ số Tổng camera dương cùng fixture trong bảng trước khi mở hộp. Ba lượt 012 đều tới API bước 7 và lượt nhóm 013 tới điểm dừng trước thao tác xóa. Trường hợp 013 chỉ Hủy, 015 không bấm nút xác nhận restart. Phần xóa/khôi phục của 013 và đối chiếu S0/R0 của 015 vẫn Blocked.

`Secret scan: đạt` với 4 khóa sau từng lượt test và khi chạy riêng trước commit review. Lượt chạy chỉ thêm kết quả Allure JSON. Diff mới giữ tính năng tắt capture của TCNAV và giữ storage state trong bộ nhớ. Phân loại 012 là lệch hợp đồng API với sheet. Mười ca còn lại thiếu điều kiện chạy. Không phát hiện lỗi code cần thêm vòng sửa.

### Việc tiếp theo

Rin/dev cần chốt `cameraId` hay `id` cho hợp đồng 012, cấp `SF_CAMERA_ID` cho seed, xác nhận múi giờ trường API không offset, cấp fixture/POST phục hồi cho 013 và fixture dịch vụ/GET/schema cho 015. Khi có điều kiện, chạy đủ các bước trên web test, rồi kiểm mobile trên thiết bị thật và HTTPS mạng trại theo sheet.
