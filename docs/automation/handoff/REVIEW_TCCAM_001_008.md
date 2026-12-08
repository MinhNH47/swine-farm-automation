# Review TCCAM_001_008

Commit: 80df87a43ea8872892c490f3a0d01d89ff787781 · Ngày: 08/12/2026 · Kết luận: Cần sửa

## Lượt 1

Worktree review dùng đúng commit trên. Đọc độc lập Testcases lúc 16:16:51 GMT+7. A29 là TC_ID, A249:A256 có đủ TCCAM_001–008, A257 bắt đầu nhóm ngoài phạm vi. Đối chiếu A–I và xác nhận 8/8 tên hàm, tag TC_ID, tiền tố DisplayName. Tag lớp TCCAM và HappyCase áp dụng cho đủ tám ca. Không có mã thiếu, dư hoặc trùng. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A249%3AI256)

## Kết quả chạy

Compile và kiểm diff đạt. Các lượt Chrome headless dùng System Admin nối tiếp, sau lượt code kết thúc 16:34:17 GMT+7. Secret scan tự chạy sau từng lệnh test và đạt, gồm 4 khóa mật khẩu.

| Lượt live | Bắt đầu–kết thúc GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| Package 8 ca | 16:37:15–16:38:03 | 0 | 5 | 0 | 3 |
| Tag TCCAM 8 ca | 16:38:29–16:39:13 | 0 | 5 | 0 | 3 |
| Chạy lại lần 1, 5 ca Fail | 16:39:34–16:40:08 | 0 | 5 | 0 | 0 |
| Chạy lại lần 2, 5 ca Fail | 16:40:08–16:40:40 | 0 | 5 | 0 | 0 |

Package dùng :tests:test --tests "com.nextrobotics.swinefarm.tests.camera.*". Tag dùng :tests:test -PincludeTags=TCCAM. Hai lượt chạy lại chọn từng tên hàm của 001–004, 007 bằng --tests. Các lệnh live dùng -PSF_HEADLESS=true và --rerun. Các ca có assumption abort được ghi Blocked.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCCAM_001 | Fail | Fail | Fail | Bước 5 lỗi locator ở R1. Bước 6 web hiện AUTH, sheet đòi AUTHENTICATED. Chờ dev xác nhận nhãn EN thêm camera ở bước 2 và đặt lại ở bước 5. |
| TCCAM_002 | Fail | Fail | Fail | Bước 4 thiếu nhãn pipeline Không kết nối được dịch vụ ở fixture chưa gán Edge. Bước 6 hai phần câu xác nhận lệch Expected. Bước 7 hộp đóng và dòng Offline còn nguyên. Bước 4–5 chờ đúng Online có Basic Auth, Edge, Pig Counting, mô hình thứ hai và Running. Bước 4 còn chờ No Auth gán Edge và camera gán Edge không AI. |
| TCCAM_003 | Fail | Fail | Fail | Bước 2 API dùng $.items[].status thay cho $.items[].cameraStatus. Dashboard hiển thị khớp tại bước 4–5 trong bốn lượt review. Chưa tái hiện số 0 / 0 ở một lượt code. |
| TCCAM_004 | Fail | Fail | Fail | Bước 3 dropdown có All Types và IP Camera. Qua bước 1–2 và reset bước 7. Khi web phục hồi RTSP, chạy lại bước 3–6 để so mã và dòng đếm với API. Bước 6 dùng $.items[].protocol và cần xác nhận contract trạng thái $.items[].cameraStatus. |
| TCCAM_005 | Blocked | — | — | Bước 1–4, 7 chờ Online đúng tiền điều kiện, có vị trí lắp đặt. Bước 5, 7 chờ NVR có kênh và nhãn EN đã xác nhận. Bước 6 GET 200, kiểm trường password đạt. Không ghi payload. Mốc khảo sát của code thấy $.items[].id, chưa thấy $.items[].cameraId trên dữ liệu có sẵn. Bước 7 còn phải kiểm đường dẫn trên fixture hợp lệ. |
| TCCAM_006 | Blocked | — | — | Bước 1–3 chờ Online/Basic Auth và No Auth đã gán Edge. Bước 4–5 qua các kiểm hiện có. Bước 6 chờ hai fixture trên và dev xác nhận giá trị contract cho chưa gán; API đọc tại $.items[].authStatus. |
| TCCAM_007 | Fail | Fail | Fail | Bước 4 hiện Online only và Offline only, bước 6 đọc $.items[].status thay cho $.items[].cameraStatus. Lần 3 dừng trước kiểm trạng thái vì phiên API thứ hai không lấy được token dù UI đã đăng nhập. Bước 1–2 mới xác minh trạng thái, còn thiếu tiền điều kiện đầy đủ của fixture Online ở F255. |
| TCCAM_008 | Blocked | — | — | Bước 1, 3–4, 6 chờ Online đúng tiền điều kiện. Bước 1 còn chờ nhãn EN chưa gán; bước 2 đã kiểm màu. Bước 5–6 chờ camera gán Edge không AI. |

## Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Chạy | CameraManagementPage.kt:82, 136, 363–364 | Playwright từ chối cờ UNICODE_CASE của Pattern ở cả locator Export và locator kênh NVR. 001 bỏ lỡ kiểm ô tìm kiếm/nút xuất do bước 5 lỗi. 005 sẽ chạm cùng lỗi khi fixture đủ. | Chạy 001. Stack trace chỉ tới hasExportControl. Kiểm cùng cờ ở CHANNEL. | Chỉ dùng cờ Java mà Playwright chuyển được. Chạy lại 001 và kiểm locator kênh với mẫu DOM. |
| R2 | Cao | Logic | CameraManagementTest.kt:454–493, CameraListSpec.kt:31 | 008 kiểm có Pig Counting và nhãn không trùng, nhưng thiếu đối chiếu số phần tử aiModels với số nhãn. Mất một mô hình khác vẫn có thể qua. edgeDevice có nhánh tương thích object.name nhưng thử nghiệm contract chưa phân biệt cấu trúc đó và chuỗi tên Edge theo Expected. | Xét fixture có hai mô hình, UI chỉ render Pig Counting; kiểm hiện hữu vẫn đạt ở bước 3, 4, 6. | So số lượng và dữ liệu mô hình với nhãn. Tách giá trị đọc tương thích khỏi đối chiếu contract edgeDevice, giữ kiểm null tường minh cho chưa gán. |
| R3 | Cao | Logic | CameraManagementTest.kt:411–418, 431–441, 549–556 | 007 nhận bất kỳ bản ghi Online, trong khi F255 định nghĩa Online Basic Auth, có Edge, hai mô hình và service Running. Predicate dùng chung cũng đồng nhất authStatus với kiểu xác thực Basic Auth. Ca 007 không xác nhận fixture Offline còn Offline ở cuối bằng điều kiện fixture riêng. | Với fixture Online hiện hữu chưa gán Edge, L412 vẫn chạy bước 1–2. | Kiểm lại đúng thuộc tính của từng fixture theo F. Với trạng thái thay đổi giữa lượt, phân biệt dữ liệu/môi trường với sai UI bằng đọc cùng danh tính trước và sau. Tiếp tục kiểm các bước trạng thái không phụ thuộc fixture; không thêm điều kiện có hình. |
| R4 | Cao | Logic | CameraManagementTest.kt:525–535, 734–736, CameraManagementPage.kt:145–155 | Kiểm Network sử dụng request bắt đầu và document ở mỗi chiều. Phần tiếng Anh sót chỉ rà một số nhãn. Bỏ cột Edge, nhãn No AI trong cột AI, lựa chọn loại ngoài giá trị đang chọn, và tên thao tác từ aria-label. Regex cũng không khớp Online only/Offline only nếu chúng sót ở VI. | Cho các vị trí bị bỏ qua giữ nguyên EN sau lần đổi cuối. Bước 8 vẫn có thể qua. | Rà đủ nhãn tĩnh và nhãn trạng thái của trang trong VI, gồm các lựa chọn và tên thao tác. Loại đúng các giá trị động/thuật ngữ được sheet cho phép. |
| R5 | Trung bình | Logic | CameraManagementTest.kt:309–322, 355–369, 572–580 | NVR chỉ được xác minh giao thức. Không có kênh đã biết vẫn vào nhánh và Fail tại bước 5 vì thiếu nvrChannel. Kiểm literal thiếu physicalLocation hiện buộc giá trị khác null cả ở camera NVR, dù F253 chỉ đặt sẵn vị trí cho Online. | Cung cấp camera NVR chưa khai kênh hoặc NVR để trống vị trí hợp lệ. | Xác minh có fixture NVR với IP:cổng và kênh đã lưu trước khi dùng. Nếu fixture có kênh mà API dùng tên trường khác, ghi Fail contract và đường dẫn thực tế. So trường tùy chọn theo giá trị đã lưu và cách hiển thị rỗng. |
| R6 | Trung bình | Luồng | CameraManagementTest.kt:195–218, 309, 382, 411, 453, 519–523 | Các API test dùng tokenOf mở phiên login API thứ hai thay cho cpf_token của đúng phiên UI trong sheet. 007 lần 3 dừng ở bước lấy token phiên thứ hai. 002/005/006/008 còn có chỗ đọc fixture trước rồi tái sử dụng snapshot đó cho bước API sau tương tác, có thể lệch thời điểm. | Xem 007 lần 3. Với dữ liệu thay đổi khi quan sát UI, snapshot trước và response tại bước API có thể khác. | Dùng token phiên hiện hành qua helper dùng chung, chỉ giữ trong bộ nhớ. Tách đọc xác nhận tiền điều kiện và response của bước đối chiếu khi sheet yêu cầu sau thao tác. |
| R7 | Trung bình | Logic | CameraManagementTest.kt:68–71, 500–512 | Bước 1 yêu cầu mở trang trong 10 giây, nhưng title và bảng được chờ ngoài ngân sách đo URL. Kiểm vị trí bốn box chỉ so trục X nên chấp nhận các box ở nhiều hàng. | Render trang với URL đổi ngay, bảng hiện sau 10 giây. Hoặc xếp bốn box theo các tọa độ X tăng nhưng lệch hàng. | Dùng một mốc thời gian cho URL, sidebar và tín hiệu trang đã mở. Kiểm sameRow cùng leftOf cho hàng box và thứ tự nút. |
| R8 | Trung bình | Logic | CameraManagementTest.kt:196–225, 237–255, 294–299 | 003 chỉ chứng minh có camera chưa gán trong danh sách API và tổng bằng kích thước danh sách; thiếu đối chiếu camera cụ thể trong danh sách UI. 004 lấy trạng thái đầu làm mặc định dù chỉ xác nhận All Types, nên hai dropdown còn lại có thể trở lại lựa chọn sai nhưng trùng lúc đầu. Snapshot sau thao tác lọc đọc ngay, chưa chờ kết quả cập nhật. | Thử UI chứa dòng khác thay cho camera chưa gán nhưng giữ đúng tổng. Hoặc hai dropdown mở với lựa chọn khu vực/trạng thái cũ và Reset về chính lựa chọn cũ. | Xác minh camera chưa gán trong tập UI, dùng tín hiệu dữ liệu đã tải cho số Dashboard. Xác minh cả ba lựa chọn tất cả thật trước/sau reset và chờ snapshot lọc đúng. |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| 001 | Sản phẩm + nhãn dev | Lỗi test và sản phẩm | Lỗi locator bước 5 tái hiện, cùng lệch header bước 6. |
| 002 | Sản phẩm + dữ liệu | Sản phẩm quan sát được ở phần có fixture, lỗi phạm vi kiểm ở R4 | Fail bước 4 và hai kiểm câu ở bước 6 tái hiện độc lập. Các phần cần camera Running/No Auth/No AI đủ điều kiện còn chờ. |
| 003 | Contract, nghi ngờ chờ Dashboard | API contract, Dashboard chưa tái hiện lỗi ở review | Bước 2 tái hiện ở cả bốn lượt. API Dashboard đọc $.kpi.activeCameras và $.kpi.offlineCameras. |
| 004 | Sản phẩm, tag dừng trước bước 1 | Sản phẩm bước 3, còn R8 | Cả bốn lượt review đi đến dropdown kiểu và thất bại cùng mismatch. |
| 005, 006, 008 | Dữ liệu/nhãn dev | Blocked và có lỗi logic cần sửa | Thiếu fixture đúng điều kiện. R1/R2/R3/R5 ảnh hưởng khả năng chạy nhánh khi fixture đủ. |
| 007 | Sản phẩm/API | Sản phẩm/API trên bước độc lập, fixture và trở ngại phiên ở lần 3 | Hai lệnh nhóm và lần chạy lại đầu tái hiện bước 4, 6. Lần cuối không có bằng chứng UI cho hai bước đó do token. |

## Đề xuất thêm vào PLAYBOOK

- Khi sheet yêu cầu cpf_token sau đăng nhập UI, dùng token của phiên đó cho đối chiếu API. Tắt ghi ảnh, trace và video cho nhóm truy cập token.
- Locator có Pattern chỉ truyền cờ Playwright hỗ trợ. Nhánh có fixture còn Blocked cần kiểm khởi tạo locator bằng mẫu DOM khi có thể.

## Việc tiếp theo cho ChatGPT

Sửa R1–R8 trên tccam. Giữ những assertion đã bắt được lệch sản phẩm, ghi lại các bước còn chờ fixture. Chuyển hash code mới để review đúng commit.
