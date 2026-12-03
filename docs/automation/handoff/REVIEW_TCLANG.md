# Review TCLANG

Kết luận cuối **Đạt đối với code automation** tại commit `c535d5564a085fe2df4231f32f3266b8f18edab8`. Kết quả trên web test là **7 Pass · 11 Fail · 0 Skip · 6 Blocked**. Các ca Fail và điều kiện để chạy các bước còn chờ được ghi theo từng lượt dưới đây.

## Lượt 1

Commit `8e8d3a39d585619e8ebf19f775664f7ac69fe86a` · Ngày 03/12/2026 · Kết luận **Cần sửa**

## Đối chiếu Testcases

Đọc Google Sheets độc lập, dò `Testcases!A1:A573` rồi lấy `Testcases!A126:I149`. Đọc lại lúc 10:03:55 GMT+7 ngày 03/12/2026. Header dòng 29 và dữ liệu A–I của 24 ca nhất quán giữa hai lượt đọc. Checkout đúng hash ở worktree review riêng. `git diff --check` đạt.

| TC_ID | Đối chiếu bước, dữ liệu và Expected |
|---|---|
| TCLANG_001 | Bước 1–5 ghi Network từ mốc trống, đổi VI, so Dashboard cùng document, 4 giá trị và storage. Bước 6–10 mở, đóng chuông rồi kiểm cặp nhãn EN và storage. |
| TCLANG_002 | Bước 1 dùng seed Warning của ca, đúng PPE và khu vực, mở theo mô tả. Bước 2–5 kiểm đường dẫn, mã event, khối thông tin, menu active và số dòng user. Bước 6–7 so token trong bộ nhớ và gọi GET users. |
| TCLANG_003 | Bước 1/6 kiểm Console. Bước 2–5 ghi 20 click, chỉ thị màu, request, document và storage. Bước 7 đưa về EN. Chọn bắt đầu EN để click thứ 20 kết thúc VI theo Expected. Theo dõi nền xanh còn điểm R12. |
| TCLANG_004 | Bước 1–4 dùng cùng hồ sơ cho hai tài khoản và kiểm storage VI. Bước 5–8 tách context mới, theo dõi mặc định EN và cách ly. Điều kiện fixture vai trò cần R7. |
| TCLANG_005 | Bước 1–4 giữ VI sau điều hướng, F5 và Camera Management, quan sát nhãn EN xuất hiện sớm. Bước 5 mở tab cùng hồ sơ. Bước 6 khởi động lại tiến trình Chrome cùng profile, kiểm phiên và storage. Bước 7–9 chuyển EN và reload. |
| TCLANG_006 | Bước 1–5 thực hiện Dashboard, AI Events, F5, logout và đọc dấu hiệu token mất cùng cpf_lang VI. Bước 6–8 bắt POST thật, không lưu body, kiểm status và hai tên trường, thời gian và Dashboard VI từ lần vẽ đầu. Bước 9 trở lại EN. R5 đề nghị thu hẹp đầu ra lỗi. |
| TCLANG_007 | Bước 1–2 mở hai tab đang tồn tại trong cùng context và kiểm tự đổi VI trên tab B, giữ document. Bước 3–7 quy định F5 riêng ở bước 3, đổi EN ở B và kiểm A tự đổi cùng storage. |
| TCLANG_008 | Bước 1–2 context trắng với locale vi-VN vẫn mở form EN. Bước 3–5 giữ EN sau login, màu nút, nhãn sidebar và chuông. Bước 6 mở đúng ba đường dẫn EN. |
| TCLANG_009 | Bước 1–4 đặt VI, xóa đúng cpf_lang, reload trở lại EN và so phiên. Bước 5–6 GET unread-count 200 bằng token ban đầu rồi logout về EN. Init script không ghi lại khóa đã xóa. |
| TCLANG_010 | Bước 1–4 đặt VI rồi store fr, reload với giới hạn 10 giây và giữ giá trị. Bước 5–11 kiểm EN, thử lại fr từ EN, rồi trả về vi/en qua nút UI. |
| TCLANG_011 | Bước 1–4 dùng context sạch, đổi VI trên login, giữ document và storage qua F5. Bước 5–7 vào Dashboard VI, đổi sidebar EN, logout nhìn thấy EN. |
| TCLANG_012 | Bước 1–3 đối chiếu tiêu đề sản phẩm, phụ đề và các thuật ngữ FaceID/PPE. Bước 4 kiểm hai nút, cần thu hẹp locator vào khối thiết lập. Bước 5–6 kiểm thương hiệu khi logout và đổi EN. Xem R11. |
| TCLANG_013 | Bước 1–2 publish bốn mức và kiểm New. Bước 3–7 đối chiếu dropdown, màu và trạng thái trên bốn dòng, lọc Critical. Bước 8–10 GET limit 50, đối chiếu mức, đặt lại và đưa EN. Xem R8. |
| TCLANG_014 | Bước 1–3 dùng seed High, PPE và mô tả nguyên văn cùng cột VI. Bước 3–4 lấy danh mục VI do dev cung cấp. Bước 5–7 kiểm mô tả trong chuông, EN và API. Xem R8. |
| TCLANG_015 | Bước 1–4 đối chiếu nhãn, placeholder, footer, vị trí và thứ tự/icon của 13 mục. Bước 5–9 dùng seed Warning, so đóng/mở chuông, tổng và thứ tự với GET recent rồi về EN. Xem R4, R11, R13. |
| TCLANG_016 | Dựng đúng seed, đổi riêng dòng seed sang Resolved. Bước 1–3 đối chiếu thời gian bảng và chuông. Bước 4–5 đối chiếu biểu đồ theo ngôn ngữ. Bước 6 so summary HTTP 200 và tỷ lệ. Xem R1, R10. |
| TCLANG_017 | Kiểm fixture ≥ 1.000 qua GET trước khi chạy. Bước 1–3 kiểm format tổng và đối chiếu API. Bước 4–5 kiểm bốn box rồi trả EN. Xem R2 về đơn vị tiếng Anh. |
| TCLANG_018 | Bước 1–4 tìm camera theo tên và khu vực sheet, giữ giá trị và thẻ System Admin qua VI. Bước 5–7 kiểm tên/email, GET camera và quay lại EN. Xem R3 về trường email. |
| TCLANG_019 | Bước 1–6 duyệt 13 route đã nêu, chụp lỗi Console, dò khóa dịch, dropdown/hộp và cuộn ngang. Bước 7 trả EN. Sheet cần tên trang thứ 14. Xem R6 về các tab và vùng lọc. |
| TCLANG_020 | Phạm vi bước 1–6 tương tự 019 ở EN. Sheet cần tên trang thứ 14. Xem R6. |
| TCLANG_021 | Android Chromium 390×844, tap theo bước 1–10. Kiểm login mặc định, drawer và VI, F5, chuông vừa ngang, logout và login EN. |
| TCLANG_022 | iOS WebKit 390×844, cùng luồng bước 1–10 với 021. |
| TCLANG_023 | Android Chromium 390×844 và 844×390. Bước 1–8 mở drawer, kiểm 13 mục, 4 box, cuộn và mở AI Events/User Management. Bước 9–12 xoay, mở drawer, cuộn thẻ, đổi EN và xoay dọc. Xem R9. |
| TCLANG_024 | iOS WebKit với hai viewport và 12 bước tương ứng 023. Xem R9. |

## Kết quả chạy

Khung dùng tài khoản và fixture theo PB-012 là 10:08:20–10:15:48 GMT+7 ngày 03/12/2026, từ test bắt đầu đến test kết thúc trong Allure.

Compile `:tests:compileTestKotlin --no-build-cache --rerun` đạt. Chạy tuần tự `LanguageSessionTest`, `LanguageContentTest`, `LanguageMobileTest` với `-PincludeTags=TCLANG -PSF_HEADLESS=true --rerun`. Hai lượt sau dùng `--tests` theo từng method Fail của lượt nhóm, trong hai lần thực thi riêng và cùng một worker tuần tự. Nhóm và lượt retry đều kết thúc trước khi worktree code dùng lại tài khoản chung theo PB-012.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCLANG_001 | Pass | — | — | VI/EN, bốn box, document, Network và chuông. |
| TCLANG_002 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho bước 1. |
| TCLANG_003 | Fail | Fail | Fail | Bước 1 có lỗi Console trước các click. |
| TCLANG_004 | Fail | Fail | Fail | Bước 3 họ tên và vai trò trên thẻ chưa đúng kỳ vọng Operator. |
| TCLANG_005 | Pass | — | — | Reload, tab và mở lại cùng hồ sơ Chrome. |
| TCLANG_006 | Pass | — | — | POST 200, hai tên trường, giữ VI qua logout/login. |
| TCLANG_007 | Fail | Fail | Fail | Bước 2 tab B không tự sang VI. |
| TCLANG_008 | Pass | — | — | Context locale vi-VN và web mặc định EN. |
| TCLANG_009 | Pass | — | — | Xóa cpf_lang, reload EN, GET 200 bằng phiên cũ. |
| TCLANG_010 | Fail | Fail | Fail | Bước 3 F5 với cpf_lang=fr không giữ VI. |
| TCLANG_011 | Pass | — | — | Nút VI lúc login dùng chung storage với sidebar. |
| TCLANG_012 | Fail | Fail | Fail | Bước 4 thiếu hai nút pipeline khi vào FaceID. |
| TCLANG_013 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho bước 1. |
| TCLANG_014 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho bước 1. Còn cần danh mục VI. |
| TCLANG_015 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho pre-condition bước 5. |
| TCLANG_016 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho pre-condition bước 1. |
| TCLANG_017 | Fail | Fail | Fail | Bước 1–2 thiếu đơn vị EN và VI. Bước 3 total khớp API. |
| TCLANG_018 | Blocked | — | — | Thiếu fixture camera đúng tên và khu vực ở bước 1. |
| TCLANG_019 | Fail | Fail | Fail | Bước 1 và 6 có lỗi Console. |
| TCLANG_020 | Fail | Fail | Fail | Bước 1 và 6 có lỗi Console. |
| TCLANG_021 | Fail | Fail | Fail | Bước 5 drawer không tự đóng khi chạm Dashboard. |
| TCLANG_022 | Fail | Fail | Fail | Bước 5 drawer không tự đóng khi chạm Dashboard. |
| TCLANG_023 | Fail | Fail | Fail | Bước 3 drawer không tự đóng khi chạm Dashboard. |
| TCLANG_024 | Fail | Fail | Fail | Bước 3 drawer không tự đóng khi chạm Dashboard. |

Lượt nhóm có **6 Pass · 12 Fail · 0 Skip · 6 Blocked**. Cả 12 ca Fail lặp tại cùng bước trong hai lượt chạy lại. JUnit ghi ca Blocked dưới skipped do điều kiện dữ liệu. Compile, năm lần quét tự động và lần quét độc lập đều đạt với 4 khóa. Module tắt lưu ảnh, video và trace. Chỉ đối chiếu mật khẩu qua SecretScan và kiểm metadata trong 006. Không thấy giá trị xác thực trong báo cáo review.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Logic | `DashboardPage.kt:27–28` | Dữ liệu tick được lọc bằng regex trước khi test 016 kiểm format. | Một tick có tên tháng và các tick còn lại vẫn đúng dd/mm. | Trả mọi tick thực để test bắt được từng giá trị sai. |
| R2 | Cao | Logic | `LanguageContentTest.kt:280–281` | Bước 1 của 017 chỉ yêu cầu hậu tố có chữ. | Dòng EN kết thúc bằng “sự kiện” vẫn đạt assertion đơn vị. | Kiểm đơn vị đã chốt hoặc ghi Blocked cho giá trị chính xác chưa có, vẫn giữ kiểm format và API. |
| R3 | Cao | Logic | `LanguageContentTest.kt:317–318` | 018 chấp nhận email UI khớp bất kỳ identifier, gồm username. | API có username dạng email khác giá trị email, UI dùng username ở cột email. | So email với trường email của cùng bản ghi. |
| R4 | Trung bình | Logic | `LanguageContentTest.kt:163–164`, `LoginPage.kt:231–234` | 015 dùng sameBox, bắt cả kích thước trùng và bỏ vị trí hai nhãn input. | Bản dịch dài hơn ở cùng vị trí vẫn bị Fail, hoặc nhãn đổi vị trí mà input giữ nguyên vẫn Pass. | Đối chiếu neo bố cục tương ứng và vị trí nhãn, cho kích thước phần tử thích ứng. |
| R5 | Trung bình | Bảo mật | `LanguageSessionTest.kt:261`, `LoginPage.kt:59` | Test chỉ lấy metadata nhưng thông báo assertion có thể in mọi tên trường phát sinh. Lỗi Playwright khi fill username có thể kèm giá trị. | Mô phỏng payload với tên khóa bất thường hoặc ô username lỗi trong lúc fill. | Giữ status và kiểm hai tên khóa bằng kết quả boolean. Giữ thông báo fill có kiểm soát. |
| R6 | Cao | Logic | `LanguageContentTest.kt:345–394`, `LayoutPage.kt:181` | 019/020 chưa duyệt nội dung các tab, chỉ quét select tức thời đang mở sẵn. | Tạo lỗi dịch hoặc scroll ngang ở tab không mặc định, hoặc ở một bộ lọc đang thu gọn. | Duyệt các tab hiển thị, mở panel lọc cần kiểm và kiểm cả lựa chọn. |
| R7 | Trung bình | Luồng | `LanguageSessionTest.kt:151–168` | 004 tìm được tên tài khoản từ API nhưng chưa xác định fixture thực sự được gán Operator. | Cấu hình user có tên trong danh sách và vai trò khác Operator. | Đối chiếu role API trước. Phân loại thiếu fixture Operator riêng với UI sai vai trò khi API đúng. |
| R8 | Trung bình | Logic | `LanguageContentTest.kt:92,131` | Đổi danh sách lựa chọn sang set làm mất mục trùng. | Dropdown ở 013 hoặc 014 lặp một lựa chọn đúng. | So cả số lựa chọn và tập giá trị kỳ vọng hoặc so danh sách nếu có thứ tự hợp đồng. |
| R9 | Trung bình | Logic | `DashboardPage.kt:46–55`, `LanguageMobileTest.kt:127–129` | 023/024 có thể Pass hình học metric khi thiếu số, và chỉ kiểm nút logout hiển thị theo DOM. | Bỏ số khỏi box hoặc để logout nằm ngoài viewport sau scroll. | Bắt buộc có số thật trước khi so hình học. Sau cuộn kiểm bounds thẻ/nút trong drawer và viewport. |
| R10 | Cao | Logic | `LanguageContentTest.kt:217,223` | 016 lấy tỷ lệ theo index 3 thay vì thẻ False Positive Rate. | Đổi thứ tự thẻ, thẻ khác có cùng tỷ lệ, thẻ False Positive Rate hiện sai. | Đọc theo nhãn EN/VI hoặc danh tính thẻ ổn định. |
| R11 | Trung bình | Logic | `LanguageContentTest.kt:42,415` | 012 nhận nút pipeline toàn trang và dòng bản quyền ở bất kỳ nơi nào trong body. | Hai nút nằm ngoài khối thiết lập, hoặc bản quyền nằm trong nội dung thay vì footer. | Giới hạn locator vào khối thiết lập và footer. Kiểm nút sau khi dữ liệu tải ổn định nếu có tín hiệu. |
| R12 | Trung bình | Logic | `NavBarPage.kt:75–83` | 003 gắn cờ nền xanh đôi bằng chuỗi CSS trùng tuyệt đối với màu EN ban đầu. | Cả hai nút là các sắc xanh khác nhau hoặc cùng ở đoạn màu xanh trong transition. | Mẫu từ trạng thái hiển thị bằng phép nhận diện xanh có dung sai xác định. |
| R13 | Trung bình | Logic | `EventBellPage.kt:24–29` | Tổng 015 lấy dòng giống số đầu tiên rồi bỏ dấu +. | Một bản hiện 99+ và một bản hiện 99, hoặc đọc nhầm dòng số trong danh sách. | Lấy phần tổng trong header và giữ nguyên ký hiệu. Lấy các ID event đang hiển thị theo thứ tự. |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| 002, 013–016 | Thiếu cấu hình fixture | Blocked dữ liệu | Thiếu `SF_CAMERA_ID` cho seed. Ca 014 còn chờ tên VI. Các điểm assertion tĩnh ở bảng Lỗi. |
| 003 | Console đỏ | Fail môi trường/sản phẩm | Assertion bước 1 ghi lỗi đỏ trước thao tác đổi ngôn ngữ. R12 là điểm coverage riêng. |
| 004 | Thẻ tài khoản sai họ tên/vai trò | Fail ở bước 3, cần xác minh fixture | Hiện tượng lặp lại. R7 yêu cầu xác nhận role nguồn trước khi kết luận UI. |
| 007 | Tab B không tự đổi ngôn ngữ | Fail sản phẩm | Hai tab cùng context và tab B giữ nguyên document, không có bản dịch VI trong thời hạn bước 2. |
| 010 | F5 sau giá trị fr không giữ Dashboard VI | Fail sản phẩm hoặc lệch đặc tả | Bước 3 cần giữ VI theo sheet. Test không sửa fr khi reload. |
| 012 | Thiếu hai nút pipeline sau khi mở FaceID | Fail tại giao diện, chờ tình trạng pipeline | Tiêu đề VI đúng. Cần đối chiếu quyền và dịch vụ của fixture trước khi quy lỗi sản phẩm. R11 thu hẹp locator. |
| 017 | Thiếu đơn vị ở dòng đếm | Fail hiển thị/contract | Tổng có dấu phẩy và khớp API. Bước 1–2 thiếu đơn vị. Rin/dev cần chốt chữ EN. |
| 018 | Thiếu camera tên hỗn hợp | Blocked dữ liệu | Không thấy fixture đúng tên và khu vực. |
| 019–020 | Console có lỗi, trang 14 chưa rõ | Fail môi trường/sản phẩm và phạm vi chưa đủ | Lỗi ở bước 1/6, chưa tới điểm Blocked tên trang 14. R6 là điểm coverage riêng. |
| 021–024 | Drawer không tự thu khi chọn Dashboard đang mở | Fail sản phẩm | Cả Android Chromium và iOS WebKit giữ drawer ở bước 5 của 021/022 và bước 3 của 023/024. |

## Đề xuất thêm vào PLAYBOOK

- Khi kiểm định dạng, gom nguyên dữ liệu hiển thị trước khi áp kỳ vọng để phần tử định dạng sai vẫn được đưa vào assertion.
- Dùng đúng trường dữ liệu khi đối chiếu UI với API. Không thay bằng tập identifier tiện dụng nếu Expected chỉ rõ email.
- Kiểm vị trí văn bản đa ngôn ngữ theo liên kết với nhãn và khối. Phần tử có thể cần tăng kích thước khi bản dịch dài hơn.

## Việc tiếp theo

Sửa R1–R13 và bàn giao hash mới. Cần Rin/dev cấp camera MQTT, fixture camera tên hỗn hợp, bộ tên loại event VI và đơn vị EN ở dòng đếm. Chốt thứ tự click của 003, tên trang thứ 14 của 019/020 và tình trạng fixture Operator/pipeline. Các ca mobile còn lượt thiết bị thật và lượt HTTPS theo sheet.

## Lượt 2

Commit `80b7f63d9cf78de7b0b4be8071a42f2cf73d402f` · Ngày 03/12/2026 · Kết luận **Cần sửa R14–R15**

Đọc lại độc lập cột A và phạm vi A126:I149 lúc 10:27:02 GMT+7. Header và giá trị trùng lượt 1. Checkout detached đúng hash. Compile và `git diff --check` đạt. Chạy 3 nhóm headless theo lệnh bàn giao, sau đó 2 lượt độc lập với từng bộ lọc method Fail. Khung PB-012 là 10:25:52–10:32:57 GMT+7 theo thời điểm test đầu và cuối trong Allure. Secret scan tự động và standalone đều đạt với 4 khóa.

### Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCLANG_001 | Pass | — | — | — |
| TCLANG_002 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho bước 1. |
| TCLANG_003 | Fail | Fail | Fail | Bước 3 bắt được hai nền xanh trong lúc chuyển màu. |
| TCLANG_004 | Fail | Fail | Fail | Bước 3 thẻ khác họ tên và role VI kỳ vọng, sau khi GET users đã xác nhận đúng fixture Operator. |
| TCLANG_005 | Pass | — | — | — |
| TCLANG_006 | Pass | — | — | — |
| TCLANG_007 | Fail | Fail | Fail | Bước 2 tab B không tự chuyển VI. |
| TCLANG_008 | Pass | — | — | — |
| TCLANG_009 | Pass | — | — | — |
| TCLANG_010 | Fail | Fail | Fail | Bước 3 với fr, reload không giữ Dashboard VI. |
| TCLANG_011 | Pass | — | — | — |
| TCLANG_012 | Pass | — | — | Tab Xác minh khuôn mặt và hai nút pipeline trong khối thiết lập. |
| TCLANG_013 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho bước 1. |
| TCLANG_014 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho bước 1. |
| TCLANG_015 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho bước 5. |
| TCLANG_016 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho bước 1. |
| TCLANG_017 | Fail | Fail | Fail | Bước 1–2 thiếu đơn vị EN và VI. GET total khớp ở bước 3. |
| TCLANG_018 | Blocked | — | — | Bước 1 thiếu camera fixture đúng tên và khu vực. |
| TCLANG_019 | Fail | Fail | Fail | Bước 1 và 6 có lỗi Console. Đã duyệt 13 trang có tên và các tab ứng dụng. Còn thiếu tên trang 14. |
| TCLANG_020 | Fail | Fail | Fail | Bước 1 và 6 có lỗi Console. Đã duyệt 13 trang có tên và các tab ứng dụng. Còn thiếu tên trang 14. |
| TCLANG_021 | Fail | Fail | Fail | Lượt nhóm dừng ở login bước 2. Cả hai lần retry tới bước 5 và drawer chưa đóng. |
| TCLANG_022 | Fail | Fail | Fail | Bước 5 drawer không tự đóng khi chạm Dashboard. |
| TCLANG_023 | Fail | Fail | Fail | Lượt nhóm và retry đầu dừng ở drawer bước 3. Retry hai dừng ở login bước 1. |
| TCLANG_024 | Fail | Fail | Fail | Bước 3 drawer không tự đóng khi chạm Dashboard. |

Lượt nhóm có **7 Pass · 11 Fail · 0 Skip · 6 Blocked**. Cả 11 ca Fail vẫn Fail trong hai lượt chạy lại. Hai lượt trên Android có lỗi đăng nhập sớm ở 021 và 023 như bảng. Hai ca đều tái hiện lỗi drawer ở các lượt chạy tới bước tương ứng. 022 và 024 tái hiện lỗi drawer trên WebKit.

### Kiểm lại R1–R13

| Mã | Kết quả | Bằng chứng |
|---|---|---|
| R1 | Đã sửa | `chartDates` đọc mọi tick hiển thị. Kiểm regex thực hiện trên dữ liệu gốc ở 016. Chờ fixture để chạy bước 4–5. |
| R2 | Đã sửa | 017 kiểm dấu phẩy, tổng và đơn vị hiện hữu trước khi so đơn vị EN được cấp qua `SF_TCLANG_EVENTS_UNIT_EN`. Môi trường vẫn thiếu đơn vị ở bước 1–2. |
| R3 | Đã sửa | 018 so chuỗi email và họ tên cùng bản ghi từ API. Bước 5 chờ fixture camera để chạy tới. |
| R4 | Đã sửa | 015 đối chiếu tọa độ theo neo cho từng nhãn và input, nút, heading và chân trang. Chờ fixture để chạy ca. |
| R5 | Đã sửa | Lỗi fill cả hai trường chỉ nêu tên điều khiển. Kiểm tên khóa bằng boolean và status HTTP. 006 chạy Pass. |
| R6 | Đã sửa | 019/020 duyệt tab của năm ứng dụng có tên, kiểm dropdown thật sau khi mở lọc và chỉ mở/đóng hộp thêm. Tên trang thứ 14 vẫn cần xác nhận. |
| R7 | Đã sửa | 004 xác nhận API trả role Operator trước khi kiểm thẻ. Ca vẫn Fail tại assertion UI ở bước 3. |
| R8 | Đã sửa | Giữ số lựa chọn bên cạnh tập giá trị để bắt mục trùng trong 013/014. Chờ fixture MQTT cho lượt chạy. |
| R9 | Đã sửa | Box Dashboard cần giá trị số hiện hữu và so không đè nhãn. Sau cuộn, kiểm thẻ trong viewport. Runtime mobile dừng sớm ở drawer. |
| R10 | Đã sửa | 016 lấy tỷ lệ theo nhãn thẻ EN và VI đã khảo sát. Chờ fixture MQTT. |
| R11 | Đã sửa | 012 mở tab Xác minh khuôn mặt, kiểm hai nút trong khối thiết lập và xác nhận chân trang. Ca chạy Pass. |
| R12 | Đã sửa | 003 dùng bộ chuyển CSS màu RGBA chung, lấy mẫu cặp nền từng frame. Kiểm phát hiện hai nền xanh đồng thời ở bước 3. |
| R13 | Đã sửa | 015 quy tổng theo header của chuông, giữ dấu cộng. Thứ tự so theo path event. Chờ fixture MQTT. |

### Điểm phát sinh

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R14 | Trung bình | Logic | `LanguageSessionTest.kt:39`, `MetricCards.kt:9–12` | Helper đọc chỉ số dùng chung chấp nhận dấu gạch ngang, điều kiện mốc của 001 chỉ kiểm khác null. | Bốn ô chỉ hiện placeholder trước và sau đổi ngôn ngữ. Mốc có thể được ghi khi chưa có số. | Chỉ nhận bốn giá trị có dạng số khi chụp mốc của 001. |
| R15 | Thấp | Trình bày | `handoff/TCLANG.md:48–62` | Bảng sửa R1–R13 bị chép lại trong bảng kết quả TC. | Mở phần kết quả topic code. | Giữ bảng đối chiếu R1–R13 trong mục xử lý review. |

## Lượt 3

Commit `c535d5564a085fe2df4231f32f3266b8f18edab8` · Ngày 03/12/2026 · Kết luận **Đạt**

Đọc lại độc lập cột A và A126:I149 lúc 15:16:33 GMT+7. Header dòng 29, TCLANG_001–024 dòng 126–149 và dữ liệu A–I trùng hai lượt trước. Diff từ lượt 2 chỉ đổi điều kiện lấy mốc Dashboard bên trong TCLANG_001 và tài liệu bàn giao, nên giữ kết quả của 23 ca còn lại. Compile và `git diff --check` đạt trên đúng hash cuối. Compile báo hai cảnh báo Kotlin về safe call dư trong 017 tại LanguageContentTest.kt dòng 288 và 293.

| Mã | Kết quả | Bằng chứng |
|---|---|---|
| R14 | Đã sửa | TCLANG_001 chờ cả bốn chuỗi bắt đầu bằng chữ số trước khi lấy mốc. Ca Pass trên hash cuối. |
| R15 | Đã sửa | Bảng kết quả chỉ liệt kê TC. Bảng R1–R15 nằm ở mục Đã xử lý review. Bàn giao có lệnh chạy theo package/tag, các bước đang chờ, lịch PB-012 và danh sách file chung cần rà khi tích hợp. |

Xác nhận không có Gradle Test Executor trước khi test. Giữ cửa sổ tài nguyên PB-012 từ 15:18:20 đến 15:18:47 GMT+7. Gradle chạy từ 15:18:36 đến 15:18:47. Lệnh `:tests:test --tests 'com.nextrobotics.swinefarm.tests.lang.*' -PincludeTags=TCLANG_001 -PSF_HEADLESS=true --rerun` chạy đúng 001 và Pass. Secret scan tự động và lệnh standalone trước commit đều đạt với 4 khóa.

| Nhóm | Pass | Fail | Skip | Blocked |
|---|---:|---:|---:|---:|
| 001–011 | 6 | 4 | 0 | 1 |
| 012–020 | 1 | 3 | 0 | 5 |
| 021–024 | 0 | 4 | 0 | 0 |
| Tổng | 7 | 11 | 0 | 6 |

### Việc cần Rin/dev chốt

- Cấp `SF_CAMERA_ID` cho 002 và 013–016, fixture camera “Cổng Gate 01 test” ở “Văn phòng” cho 018 và sáu tên loại sự kiện VI cho 014.
- Chốt cách đếm click ở 003. Bản chạy ưu tiên đủ 20 lần và kết thúc VI, nên click đầu là EN. Kết quả dual-blue xảy ra trong hiệu ứng chuyển màu.
- Chốt đơn vị EN chính xác cho 017 và tên trang thứ 14 cho 019/020. Hai ca rà 13 trang giữ phạm vi automation theo sheet, gồm Console, khóa dịch, `undefined` và cuộn ngang. Rà chữ và bố cục bằng mắt thuộc lượt tay.
- Xử lý lệch thẻ Operator ở 004, đồng bộ tab ở 007, giữ ngôn ngữ với `fr` ở 010, đơn vị đếm ở 017, Console ở 019/020 và drawer mobile ở 021–024. Chạy mobile trên máy thật và web HTTPS trong mạng trại khi có môi trường.
