# Review CAM_COMPLETE22

Commit: 1d791855e22c1f2204ae7dda3b3c075767f26f1f · Ngày: 22/12/2026 · Kết luận: Cần sửa

## Lượt 1

Worktree review tách từ c4d1143210e3ed000b5c6091b769c7cd236fa390. Dò độc lập cột A, xác nhận header A28, TCCAM_001–036 ở A257:A292, TCCPB_013 ở A256 và TCEDG_001 ở A293. Đọc A257:I292 và đọc lại lúc 20:59:59 GMT+7. Nội dung khớp. Đọc các dòng CAM trong Review UI v2, gồm 02 Quy tắc chung, 03 Requirement dòng 156–226, 04 Thành phần bỏ, 05 Ghi chú dev, 06 Lịch sử dòng 188 và 07 Câu hỏi. Dòng 188, CAM-ADD-21/22 và I283 chốt khóa nút thêm cho đến khi cả hai kiểm tra đạt. Ghi chú cũ ở tab 05 dòng 27, 133 trái với quy tắc này. Baseline không có TCWALL_015. Có CameraWizardPage và AppTest.verifyCameraRecovery để dùng chung. [Testcases A257:I292](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A257:I292) · [Review UI v2 dòng 188](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=763434593&range=A188:E188)

## Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCCAM_001–036 | Chưa chạy | — | — | Phạm vi Rin giao là viết code và review tĩnh. |

Compile offline đạt. Secret scan offline đạt với 0 giá trị mật khẩu cấu hình. Worktree không có .env và lần quét kiểm quy tắc code và file Git. git diff --check sạch. Đối chiếu tĩnh đủ 36 hàm @Test, 36 tag TC_ID, 36 tiền tố DisplayName và scenario tag theo cột C. Không có mã thiếu, dư hoặc trùng. Ba lớp có tag TCCAM. TCCAM_001 giữ assertAdminMenu cho System Admin. TCCAM_015 giữ AppTest.verifyCameraRecovery. Kiểm diff không có thay đổi test TCWALL hoặc TCCPB. Không chạy test, dry-run, trình duyệt, API ứng dụng, QA hay production.

### Đối chiếu phạm vi

| TC_ID | Dòng | Đối chiếu đọc từ code |
|---|---:|---|
| TCCAM_001 | 257 | Tên, nhãn, màu, thời hạn trang và sidebar. R10 về ô tìm kiếm. |
| TCCAM_002 | 258 | Đổi EN/VI, giữ document, Network, mở chi tiết và Hủy xóa. |
| TCCAM_003 | 259 | Tổng, Online/Offline, AI, Dashboard và camera chưa Edge qua các trang. |
| TCCAM_004 | 260 | Giá trị từng bộ lọc, ID qua các trang, API và reset. |
| TCCAM_005 | 261 | Danh tính, vị trí, IP/cổng, kênh NVR và trường password. |
| TCCAM_006 | 262 | Ba nhãn, màu và authStatus. |
| TCCAM_007 | 263 | Hai trạng thái, icon, màu, bộ lọc, API và rà media server. |
| TCCAM_008 | 264 | Edge, AI Models, tên, số lượng và dữ liệu API. |
| TCCAM_009 | 265 | Màu và nút theo service. R1/R2 về locator. |
| TCCAM_010 | 266 | Bật, dừng, restart và hoàn nguyên. R1/R2/R4/R6. |
| TCCAM_011 | 267 | Thứ tự và màu icon, mở xem/sửa, Hủy xóa. |
| TCCAM_012 | 268 | 12 nhãn, mô hình, pipeline, chi tiết Offline và API. |
| TCCAM_013 | 269 | Tạo camera sở hữu riêng, kiểm xác nhận/Hủy/Xóa, so bộ đếm. R1/R6/R9. |
| TCCAM_014 | 270 | 50 dòng trang đầu, tập mã trang kế, tổng API. |
| TCCAM_015 | 271 | Checkpoint 30/60 giây và 5 giây UI. Ba cột sau Refresh phụ thuộc R1/R2. |
| TCCAM_016 | 272 | Operator UI và ba HTTP 403 trên camera dùng một lần. R1/R2/R9. |
| TCCAM_017 | 273 | Pigpro thêm, sửa, dừng/bật, xóa 403 bằng token riêng. R1/R2/R6/R9. |
| TCCAM_018 | 274 | Bước 1, thanh 5 bước, màu, khu vực và Edge. R1/R7. |
| TCCAM_019 | 275 | Mã trùng bị chặn, tên trùng vẫn đi tiếp, đóng nháp. |
| TCCAM_020 | 276 | Quay lại giữ nháp, Hủy và mở form mới. |
| TCCAM_021 | 277 | Giao thức, cổng và trường NVR. Locator trường theo nhãn thuộc R1. |
| TCCAM_022 | 278 | Sai IPv4 và trùng IP/cổng, kênh NVR. Locator trường theo nhãn thuộc R1. |
| TCCAM_023 | 279 | Basic Auth/No Auth, kiểu password, hai phép kiểm và màu khung. |
| TCCAM_024 | 280 | Lỗi thông tin xác thực, lỗi luồng và địa chỉ chưa có thiết bị. Khóa nút theo R5. |
| TCCAM_025 | 281 | Năm thẻ AI, màu và năm ô pipeline. R1 về locator thẻ. |
| TCCAM_026 | 282 | Tóm tắt, mật khẩu che, AI và màu hai kết quả. R1/R5. |
| TCCAM_027 | 283 | Khóa với 0/1 kiểm tra đạt, thêm, cập nhật ba nơi, xóa. R1/R2/R5/R6/R9. |
| TCCAM_028 | 284 | Điền sẵn giá trị, khóa mã, placeholder, Edge và API. R1. |
| TCCAM_029 | 285 | Xác thực dùng thông tin cũ khi để trống, thử giá trị khác và đóng. R1. |
| TCCAM_030 | 286 | Lưu trống, lưu mật khẩu thử, API không lộ và hoàn nguyên. R1/R3. |
| TCCAM_031 | 287 | Hủy, lưu tên và AI, Wall cùng phiên, hoàn nguyên. R1/R6/R7. |
| TCCAM_032 | 288 | Để trống/trùng tên, sai/trùng IP, đóng chưa lưu và đối chiếu API. |
| TCCAM_033 | 289 | Lưu IP trống, trạng thái ba trang, khôi phục IP và kiểm luồng. R1/R6. |
| TCCAM_034 | 290 | Edge chưa gán, Pipeline không có nút, tính vào tổng. |
| TCCAM_035 | 291 | Android giả lập, cuộn vùng bảng, bốn hộp và xoay viewport. |
| TCCAM_036 | 292 | iOS giả lập, cuộn vùng bảng, bốn hộp và xoay viewport. |

## Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Chạy | CameraManagementPage.kt:213–215, CameraWizardPage.kt:84, 254–257 | Locator cho mã camera và tên trường dùng Pattern.quote. Playwright chuyển regex sang JavaScript nên escape Java không khớp, đã ghi ở PB-006. Locator thẻ AI lại dùng một locator con bắt đầu từ dialog trong bộ lọc has, khiến Playwright tìm dialog bên trong thẻ. | Rà locator cho mã mẫu, label và một thẻ AI thông thường. | Dùng locator text chính xác hoặc TextMatch.escape. Bộ lọc has của thẻ dùng locator nhãn tương đối. |
| R2 | Cao | Bảo mật/Luồng | CameraManagementPage.kt:176–189, 234–241 | Hàng service là ancestor gần nhất có nút bất kỳ. Nếu service đích thiếu nút, ancestor chung có thể chứa nút của service khác. Phép ghép nhãn cũng có thể lấy trạng thái của service bên cạnh. | Mô hình DOM gồm hai service chung cột, service A không có nút, service B có nút dừng. | Xác định phần tử đại diện đúng một service theo cấu trúc hoặc định danh. Xác minh duy nhất trước khi đọc/click. Chặn thao tác nếu locator vượt khỏi hàng service. |
| R3 | Cao | Bảo mật/Luồng | CameraWizardTest.kt:312–328 | 030 lưu lần đầu với hai ô trống trước khi đăng ký hoàn nguyên. Nếu web có lỗi lưu trống làm mất thông tin xác thực, assertion ở lần kiểm tiếp theo dừng test và thông tin đã lưu vẫn sai. | Giả định Save trống ghi đè credential, phép xác thực bước 3 thất bại. | Đăng ký hoàn nguyên trước lần Save đầu tiên và giữ trong suốt các phép kiểm. Xác minh thông tin hợp lệ từ môi trường trước khi ghi và dùng nó để phục hồi khi Save có thể đã gửi. |
| R4 | Cao | Logic | CameraLifecycleTest.kt:34–43, 46–58, 67–78 | 010 lấy camera chạy từ SF_CAM_ONLINE_ID dùng chung với ca đọc. Origin QA và state running chưa xác nhận đó là service dành riêng để thao tác. Bước restart có thể qua khi POST được chấp nhận mà service vẫn Running liên tục. | Đưa camera dùng chung vào biến Online hoặc để server trả 2xx cho restart nhưng không thay thế tiến trình. | Yêu cầu fixture/service riêng được xác nhận cho 010. So tín hiệu restart thực như thời điểm hoặc bộ đếm do dev cung cấp, hoặc tín hiệu vòng đời có thể quan sát trước và sau. Giữ kiểm đúng service và hoàn nguyên. |
| R5 | Cao | Logic | CameraWizardTest.kt:124–135, 187–217, CameraLifecycleTest.kt:222–250, CameraWizardPage.kt:241, 254–255 | Kiểm hai dòng kết quả bằng danh sách label và locator first. Khi hai dòng dùng chung một nhãn Pending/Failed, chỉ một dòng vẫn thỏa all. 024 chỉ phủ định isEnabled tổng hợp, trong khi I280 đòi nút có disabled. 026 cũng có thể đọc hai kiểu màu từ cùng một dòng. | Hai giá trị cấu hình cùng là Not Tested và UI chỉ còn một dòng kết quả. | Tách dòng xác thực và dòng kiểm luồng theo nhãn cấu trúc. Kiểm trạng thái từng dòng, sự hiện diện và thuộc tính disabled của nút ở cả các trạng thái cần khóa. |
| R6 | Trung bình | Logic | CameraLifecycleTest.kt:120–127, 252–263, 279–282, 344–351, 394–419, 432–438 | Một số mốc 5 giây bắt đầu sau click hoặc cả lần chờ đóng hộp. Ngân sách đã hết vẫn được đưa về 1 ms ở 027/031/033. Trạng thái xuất hiện ngoài hạn có thể qua. | Cho Save/POST mất hơn hạn nhưng UI đúng ngay khi lời gọi trả về. | Dùng một deadline monotonic từ thao tác, kiểm phần còn lại dương và xác nhận lúc quan sát nằm trong deadline cho từng Expected có hạn. |
| R7 | Trung bình | Logic | CameraWizardTest.kt:37–66, CameraLifecycleTest.kt:317–325 | 018 mới so trục X của nhãn, chưa kiểm ba hàng thật, hai trường tràn hết hàng, loại ô khu vực/nhà cung cấp và dấu * của bốn trường bằng cấu trúc. 031 bước 4 mới so có label và text AI, chưa xác nhận hai cột, giá trị tóm tắt, dấu gạch, màu tím và đủ nút trước/hủy/lưu. | Bố cục lệch hàng hoặc một cột danh sách vẫn chứa mọi label hiện tại. | Bổ sung cấu trúc theo E274–I274 và I287, dùng cùng helper hình học và đọc dữ liệu Summary. |
| R8 | Trung bình | Tài liệu | CAM_COMPLETE22.md:34–46 | Cột fixture lệch từ 024 đến 036. 024 ghi nhãn pipeline của 025, 027 ghi camera sửa của 028, 033 ghi camera chưa gán của 034. 036 ghi undefined. | So cột fixture với cột F/G và biến dùng trong từng hàm. | Sửa từng dòng đúng phạm vi, gồm IP trống và lỗi cho 024, RTSP/user trùng cho 027, camera sửa và IP trống cho 033, giả lập iOS cho 036. |
| R9 | Trung bình | Logic/Luồng | CameraFlowSupport.kt:135–174, CameraLifecycleTest.kt:139–175, 181–210 | Vai Operator/Pigpro dùng phiên riêng và target dùng một lần, đúng hướng. Tuy nhiên hậu kiểm sở hữu xem danh sách GET 200 không đúng schema thành tập rỗng, khi đó cleanup tuyên bố đã mất hoặc return mà không chứng minh camera đã được xóa. | Sau Save hoặc DELETE, GET trả 200 nhưng thiếu collection camera. | Chỉ xác nhận vắng mặt từ danh sách hợp lệ, đủ phạm vi. Ghi rõ cleanup thất bại khi không đọc được danh sách. Duy trì đối chiếu ID/IP và quyền hạn hiện có. |
| R10 | Thấp | Logic | CameraManagementPage.kt:79–80, CameraWizardPage.kt:141, 148, 152 | 001 bỏ lọc input chung và chỉ tìm type search, role searchbox hoặc placeholder có Search. Ô tìm kiếm kiểu textbox có label hoặc placeholder khác vẫn có thể lọt. Ba helper Wizard mới chưa có caller. 013 và 018 thêm hai probe overlay giống nhau, probe chấp nhận màu nền sáng và lớp phía sau trang. | Cho Camera Management một ô tìm bằng textbox thường hoặc dialog có lớp phủ màu sáng ở phía sau nội dung. | Giữ kiểm tra ô tìm kiếm đủ nghĩa theo 001. Dùng lại kiểm tra lớp phủ, độ tối, vị trí và viền của ConfirmDialogPage khi phù hợp. Tận dụng hoặc bỏ helper chưa dùng. |

## Phân loại TC lỗi

Các mục R1–R10 thuộc code hoặc tài liệu, xác định qua đọc source. Chưa phân loại lỗi sản phẩm, dữ liệu hay môi trường qua thực thi. Ca 015 cần người thao tác camera theo checkpoint. Các ca thêm/kiểm pipeline cần RTSP và Edge QA do dev xác nhận. Các ca sửa cần camera riêng, IP trống được xác nhận và thông tin phục hồi. Hai ca quyền cần tài khoản Operator/Pigpro và endpoint chính thức. Các nhãn tiếng Anh và dữ liệu thực tế vẫn là phần chờ.

## Đề xuất thêm vào PLAYBOOK

Đặt hoàn nguyên trước thao tác ghi đầu tiên, kể cả thao tác mà Expected yêu cầu giữ nguyên giá trị. Kiểm khóa xác nhận theo từng dòng kết quả riêng để hai nhãn giống nhau không che thiếu một phép kiểm.

## Việc tiếp theo cho ChatGPT

Sửa R1–R10 theo phạm vi Camera Management. Bàn giao hash mới để review lại code, đối chiếu ID, compile và secretScan offline.

## Lượt 2

Commit: cda57af0de4234697461ecaf5594b8a13ba18a77 · Ngày: 22/12/2026 · Kết luận: Cần sửa R11–R13

Đọc lại Testcases!A257:I292 lúc 21:16:38 GMT+7. Dữ liệu khớp lượt 1. Compile offline và git diff --check đạt. Xác nhận lại đủ 36 mã, scenario tag và tiền tố DisplayName, không dư hoặc trùng. Secret scan offline đạt với 0 giá trị mật khẩu cấu hình, trong phạm vi quy tắc code và file Git.

### Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCCAM_001–036 | Chưa chạy | — | — | Kiểm source và biên dịch offline theo phạm vi Rin giao. |

### Đối chiếu R1–R10

| Mã | Xác minh |
|---|---|
| R1 | Mã và tên trường dùng TextMatch.escape. Locator thẻ AI dùng nhãn tương đối trong thẻ. |
| R2 | Chọn phần tử gần service đích, khóa theo camera, nhãn và inventory, loại các service khác đã biết. Click cần đúng một nút. Chưa xác minh cấu trúc DOM thật. |
| R3 | Kiểm trước thông tin đã lưu và thông tin dùng để hoàn nguyên. Đăng ký khôi phục trước Save trống đầu tiên của 030. |
| R4 | 010 yêu cầu hai ID điều khiển riêng được dev xác nhận, đúng API restart, chỉ dấu vòng đời đổi và API/UI về Running. |
| R5 | Hai trạng thái tóm tắt đọc theo hai nhãn dòng riêng. 024/027 kiểm nút hiện, có thuộc tính disabled và bị khóa. 026 đọc từng nhãn kiểm tra trong đúng dòng. |
| R6 | Mốc Save, Add, Delete và điều khiển pipeline dùng deadline monotonic, kiểm thời điểm đọc trạng thái trong predicate. |
| R7 | 018 đọc loại ô, dấu bắt buộc và hình học. 031 có hai cột, các giá trị, dấu gạch, màu nhãn AI và danh sách nút. Còn R12 cho thứ tự thanh bước và màu dấu tick. |
| R8 | Cột fixture ở CAM_COMPLETE22 024–036 khớp lại mã và phạm vi, đã bỏ undefined. |
| R9 | Preflight tạo và hậu kiểm dọn fixture dùng schema items/total đầy đủ, ID khác rỗng và duy nhất. API lỗi hoặc thiếu trang không được coi là xác nhận đã dọn. |
| R10 | Khôi phục dò input/textbox. Dùng ConfirmDialogPage chung cho lớp phủ tối, căn giữa và viền Hủy. Các helper Wizard không dùng trong lượt 1 đã được bỏ. |

### Lỗi còn lại

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R11 | Trung bình | Logic | CameraLifecycleTest.kt:451–470, CameraWallPage.kt:89–90, 125–126 | Bước 8 của 033 mới tìm chuỗi chứa LIVE, thiếu chấm trạng thái và có thể nhận cả nhãn dài khác Expected. Bước 6 hiện chỉ thấy thông báo Test Stream đạt, chưa quan sát hình ở luồng thử. | Đọc I289. Xét nhãn chứa LIVE thiếu chấm hoặc Test Stream trả khung đạt trong khi chưa có dữ liệu hình. | Tại bước 8, dùng đúng nhãn, tileBadgeDotVisible và có thể dùng playbackPosition hiện có để kiểm hình sau khi lưu, trong cùng hạn 65 giây. Tại bước 6, kiểm hình trong chính preview nếu wizard có dữ liệu media tương ứng. Nếu chưa có, ghi rõ phần thủ công/giới hạn và căn cứ. Camera Wall còn Offline trước khi Save original IP theo CAM-EDIT-15, nên trạng thái hoặc hình của Wall không thay thế bằng chứng của luồng thử trước Save. |
| R12 | Trung bình | Logic | CameraWizardPage.kt:120–124, 156–166, CameraWizardTest.kt:393–401 | 018 so thứ tự bước bằng danh sách mà stepMarks luôn dựng từ Step.entries theo đúng thứ tự đã biết. Đảo vị trí DOM mà vẫn giữ số và nhãn sẽ qua. 023/026 kiểm icon tick hiện nhưng so màu chữ nhãn, nên icon sai màu có thể qua hoặc icon xanh cùng màu chữ khác có thể fail. | Đảo hai nhóm step trong thanh nhưng giữ label và số gốc. Đặt màu chữ label xanh trong khi icon tick xám. | Thu nhóm step theo thứ tự DOM hoặc thứ tự nhìn thấy trong thanh và so với sheet. Đọc màu SVG tick riêng, giữ màu nhãn cho bước 3 của 018. Dùng sameRow khi khẳng định mỗi cặp ô thực sự cùng hàng. |
| R13 | Trung bình | Luồng | CameraWizardPage.kt:32, 285, 322–325, CameraFlowSupport.kt:207–212, CameraWizardTest.kt:257–267 | 028 nhận tiêu đề thực tế theo SF_CAM_EN_EDIT_TITLE nhưng CameraWizardPage.isOpen chỉ tìm tên thêm cố định hoặc regex Edit Camera. Wizard có tiêu đề EN khác do dev cung cấp vẫn đọc được form qua role dialog, song isOpen trả false nên saveEdit có thể xác nhận đóng sớm và nhánh khôi phục có thể bỏ thao tác đóng modal đang che trang. | Dùng tiêu đề dev xác nhận khác mẫu Edit Camera, giữ modal mở sau nút Save. | Nhận đúng tên tiêu đề edit đã xác nhận trong locator, hoặc xác định modal wizard theo cấu trúc scoped riêng. Dùng cùng tín hiệu nhận diện để chờ đóng và khôi phục, giữ hành vi các caller cũ. |

### Phân loại và giới hạn

- 033 bước 6 còn thiếu bằng chứng hình của luồng thử trước khi lưu. Bước 8 có thể kiểm dữ liệu hình của đúng camera bằng helper sẵn có sau khi lưu. Phạm vi này khác với 015, vốn dùng checkpoint ngắt/nối vật lý và chưa có lượt chạy.
- 035–036 đã dùng viewport giả lập đúng cột F và kiểm bảng cuộn nội bộ, hộp thoại, sidebar, thay đổi dọc/ngang. Cử chỉ vuốt và xoay thiết bị thật còn cần đối chứng khi có lịch. Không có lỗi app đã được xác nhận.
- Các luồng dùng camera một lần, gồm hai ca phân quyền, được kiểm về phạm vi ID, phiên và cleanup qua source. Endpoint, fixture, DOM và phản hồi thật vẫn cần xác nhận khi có lịch chạy.

### Đề xuất thêm vào PLAYBOOK

Đọc thứ tự phần tử quan sát được trước khi đối chiếu danh sách Expected. Khi kiểm màu icon, chọn trực tiếp phần tử icon.

### Việc tiếp theo cho ChatGPT

Sửa R11–R13 trong phạm vi code và mô tả chính xác phần còn cần thiết bị hoặc giao diện thực tế. Chuyển hash code mới để kiểm lại offline.

## Lượt 3

Commit: e4f64ee3cb154c71871f2ef0cb2d4205ff9d711e · Ngày: 23/12/2026 · Kết luận: Đạt trong phạm vi review code

Đọc lại Testcases!A257:I292 và Review UI v2 tab 06 A188:E215 lúc 09:29:29 GMT+7. Hai phạm vi khớp nội dung đã đọc ở các lượt trước. Đã đối chiếu lại 36/36 phương thức, tag TC_ID, tiền tố DisplayName, scenario tag và ba tag lớp TCCAM. Compile offline và git diff --check từ baseline c4d1143 đạt. Secret scan offline đạt phần quy tắc code và file Git với 0 giá trị mật khẩu cấu hình trong worktree review.

### Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCCAM_001–036 | Chưa chạy | — | — | Phạm vi lần này là viết code, đối chiếu tĩnh và compile offline. |

Có 36 ca có code, gồm 33 ca có phạm vi tự động hóa và 3 ca có phần đối chứng thủ công đã ghi rõ. Chưa xác minh fixture live. Không chạy test, dry-run, trình duyệt, API ứng dụng, QA hay production.

### Xác minh sửa lỗi

| Mã | Kết quả review |
|---|---|
| R11 | 033 bước 8 so đúng nhãn LIVE, có chấm. CameraWallPage.playbackPosition chỉ trả vị trí khi video có dữ liệu hình, kích thước, khung đã giải mã và đang phát. Hai vị trí liên tiếp phải tăng. Management, Wall và Dashboard cùng đạt trước deadline 65 giây tính từ lần lưu IP gốc. Bước 6 kiểm kết quả Test Stream trong wizard. Phần hình của luồng thử trước Save chờ hợp đồng preview hoặc đối chứng thủ công. |
| R12 | Thanh wizard đọc các nhãn từ DOM trong cùng thanh bước, so với năm nhãn Expected và đếm bốn dấu phân cách trong thanh. Màu dấu tick lấy từ SVG stroke. Bước 3 của 018 dùng riêng màu số và màu chữ. Ba cặp ô của 018 kiểm cùng hàng trước khi so thứ tự. |
| R13 | Nhận diện wizard bằng panel có cấu trúc Camera Info hoặc tiêu đề xác nhận, bao gồm SF_CAM_EN_EDIT_TITLE. Cùng panel dùng để thao tác và xác nhận hộp đã đóng, giữ đường vào Add hiện có. |

R1–R10 đã đối chiếu ở lượt 2. Diff mới chỉ sửa Page Object Wizard, hai lớp test Camera Management và tài liệu bàn giao. Kiểm sidebar System Admin vẫn dùng assertAdminMenu. 015 giữ AppTest.verifyCameraRecovery. Các test TCWALL và TCCPB giữ nguyên. Các ca phân quyền giữ camera dùng một lần, phiên Operator/Pigpro riêng, kiểm HTTP 403 và hậu kiểm danh sách đầy đủ để dọn fixture.

### Phân loại và phần còn chờ

- **TCCAM_033 bước 6** cần dev chỉ ra phần tử hoặc hợp đồng media xác nhận hình của luồng thử trong wizard trước Save. Code đã kiểm thông báo luồng truy cập được ngay trong wizard và kiểm video của luồng đã lưu ở bước 8.
- **TCCAM_035–036** có giả lập viewport dọc/ngang, kiểm bảng cuộn trong khung và bố cục hộp. Còn đối chứng thao tác vuốt/xoay bằng thiết bị thật.
- Luồng 010 cần hai service QA riêng cùng chỉ dấu restart. 015 cần người thao tác theo checkpoint. Các ca tạo, sửa, xóa và phân quyền cần fixture, nhãn và endpoint chính thức đã mô tả trong CAM_COMPLETE22.md. Chưa có kết luận Pass/Fail/Blocked từ môi trường.
- Không còn mục R1–R13 cần sửa trong phạm vi code đã thống nhất. Không có kết luận lỗi sản phẩm từ kiểm tĩnh.

### Đề xuất thêm vào PLAYBOOK

Quy tắc thu thanh bước theo DOM và kiểm tiến độ video đã được cập nhật trong commit bàn giao.

### Việc tiếp theo cho ChatGPT

Cập nhật TONG_HOP_AUTOMATION.md với 36 mã có code, 3 ca có phần đối chứng thủ công và 36 ca Chưa chạy. Giữ ba mục trên trong hồ sơ để đối chứng khi có lịch chạy QA.
