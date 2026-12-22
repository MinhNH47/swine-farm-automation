# CAM22 — Camera Wall, Playback và Management

22/12/2026 · Testcases A227:I292 đọc lại khoảng 14:26 UTC+7 · Review UI v2, lịch sử dòng 188. Nền d8e39fe, nhánh fix/cam22.

## Testcase

|Dòng|TC_ID|Req ID|Code tại bàn giao|Kịch bản|
|---|---|---|---|---|
|227|TCWALL_001|WALL-LIVE-01/02/03/04/05/07/08|Rà lại · CameraWallTest.kt:53|Xác minh bố cục Camera Wall ở chế độ EN dạng lưới|
|228|TCWALL_002|WALL-LIVE-18|Rà lại · CameraWallTest.kt:112|Xác minh chữ tiếng Việt của Camera Wall|
|229|TCWALL_003|WALL-LIVE-06|Rà lại · CameraWallTest.kt:168|Xác minh cách đếm 4 box|
|230|TCWALL_004|WALL-LIVE-03/16|Rà lại · CameraWallTest.kt:217|Xác minh dropdown lọc "All Cameras", "With Alerts", "Offline Only" lọc đúng số ô bằng số box và áp cho cả dạng lưới, dạng danh sách|
|231|TCWALL_005|WALL-LIVE-04|Rà lại · CameraWallTest.kt:264|Xác minh 2 nút chế độ xem lưới và danh sách|
|232|TCWALL_006|WALL-LIVE-08|Rà lại · CameraWallTest.kt:293|Xác minh ô camera Online|
|233|TCWALL_007|WALL-LIVE-10|Rà lại · CameraWallTest.kt:336|Xác minh ô camera Offline|
|234|TCWALL_008|WALL-LIVE-09/12|Chưa có auto|Xác minh ô camera có event mức High chưa xử lý (người vi phạm PPE) bật nhãn Alert, viền đỏ, box "With Alerts" tăng; Alert giữ khi người đã ra khỏi ROI và tắt khi event được đổi sang Resolved; chỉ sinh 1 event|
|235|TCWALL_009|WALL-LIVE-12|Chưa có auto|Xác minh Alert bật theo event mức Critical, High chưa xử lý|
|236|TCWALL_010|WALL-LIVE-12|Chưa có auto|Xác minh event mức Medium, Low không bật Alert trên ô camera|
|237|TCWALL_011|WALL-LIVE-13|Thêm · CameraWallTest.kt:383|Xác minh khung xem lớn mở từ nút phóng to (dạng lưới) và icon mắt (dạng danh sách)|
|238|TCWALL_012|WALL-LIVE-14|Thêm · CameraWallTest.kt:402|Xác minh đóng khung xem lớn bằng nút X, bấm ra ngoài khung và phím Esc; sau khi đóng về đúng chế độ xem và bộ lọc trước đó|
|239|TCWALL_013|WALL-LIVE-15/16|Thêm · CameraWallTest.kt:427|Xác minh dạng danh sách|
|240|TCWALL_014|WALL-LIVE-17|Thêm · CameraWallTest.kt:468|Xác minh camera mất kết nối được phát hiện trong tối đa 30 giây rồi chuyển OFFLINE ở ô, box, danh sách trong tối đa 5 giây, không cần F5; cắm lại mạng thì camera tự kết nối trong tối đa 60 giây|
|241|TCWALL_015|WALL-LIVE-17|Chưa có auto|Xác minh camera mới thêm ở Camera Management hiện trên Camera Wall dạng hình trực tiếp không kèm cảnh báo AI, "Total Cameras" tăng 1 khớp Dashboard; xóa camera thì ô mất|
|242|TCWALL_016|WALL-LIVE-18|Thêm · CameraWallTest.kt:458|Xác minh Camera Wall trên Android (Chrome) màn dọc và ngang|
|243|TCWALL_017|WALL-LIVE-18|Thêm · CameraWallTest.kt:463|Xác minh Camera Wall trên iOS (Safari) màn dọc và ngang|
|244|TCCPB_001|CPB-PLAY-01/02/12|Rà lại · PlaybackLayoutTest.kt:27|Xác minh bố cục Camera Playback ở chế độ EN khi chưa chọn camera|
|245|TCCPB_002|CPB-PLAY-20|Rà lại · PlaybackLayoutTest.kt:65|Xác minh chữ tiếng Việt của Camera Playback|
|246|TCCPB_003|CPB-PLAY-03|Rà lại · PlaybackLayoutTest.kt:112|Xác minh khối Camera chọn khu vực rồi camera|
|247|TCCPB_004|CPB-PLAY-17|Rà lại · PlaybackCalendarTest.kt:25|Xác minh Dòng thời gian của ngày hôm nay sau khi chọn camera|
|248|TCCPB_005|CPB-PLAY-14|Rà lại · PlaybackVideoTest.kt:29|Xác minh bấm ô có bản ghi thì phát đoạn từ đầu trong tối đa 10 giây|
|249|TCCPB_006|CPB-PLAY-15|Rà lại · PlaybackVideoTest.kt:64|Xác minh nút điều khiển khi đang phát|
|250|TCCPB_007|CPB-PLAY-16|Rà lại · PlaybackVideoTest.kt:132|Xác minh tua tới, tua lùi theo số lần bấm liên tiếp (+10, +20, +30, rồi +30 giây mỗi lần)|
|251|TCCPB_008|CPB-PLAY-18|Rà lại · PlaybackVideoTest.kt:161|Xác minh Dòng thời gian khi có đoạn ghi thiếu|
|252|TCCPB_009|CPB-PLAY-09|Rà lại · PlaybackCalendarTest.kt:71|Xác minh khối Ngày|
|253|TCCPB_010|CPB-PLAY-10/19|Rà lại · PlaybackCalendarTest.kt:114|Xác minh lịch chỉ cho chọn ngày trong thời hạn lưu 30 ngày|
|254|TCCPB_011|CPB-PLAY-11|Rà lại · PlaybackCalendarTest.kt:168|Xác minh ngày chọn được nhưng camera không có bản ghi thì khung phát hiện "No recordings for this camera on this day|
|255|TCCPB_012|CPB-PLAY-20|Rà lại · PlaybackMobileTest.kt:20|Xác minh Camera Playback trên Android (Chrome) màn dọc và ngang|
|256|TCCPB_013|CPB-PLAY-20|Rà lại · PlaybackMobileTest.kt:27|Xác minh Camera Playback trên iOS (Safari) màn dọc và ngang|
|257|TCCAM_001|CAM-LIST-01–09|Rà lại · CameraManagementTest.kt:46|Xác minh bố cục Camera Management ở chế độ EN|
|258|TCCAM_002|CAM-LIST-28|Rà lại · CameraManagementTest.kt:93|Xác minh chữ tiếng Việt của Camera Management|
|259|TCCAM_003|CAM-LIST-05|Rà lại · CameraManagementTest.kt:194|Xác minh cách đếm 4 box|
|260|TCCAM_004|CAM-LIST-06/07|Rà lại · CameraManagementTest.kt:249|Xác minh 3 bộ lọc khu vực, loại (giao thức), trạng thái lọc kết hợp với nhau, dòng đếm cập nhật theo kết quả và nút đặt lại đưa cả 3 về tất cả|
|261|TCCAM_005|CAM-LIST-10–13|Rà lại · CameraManagementTest.kt:331|Xác minh cột Camera (tên, mã chữ đơn cách), Zone (khu vực, vị trí lắp đặt), Camera IP (IP|
|262|TCCAM_006|CAM-LIST-14|Rà lại · CameraManagementTest.kt:438|Xác minh cột Authenticated chỉ có 3 nhãn "Authenticated", "No Auth", "Unassigned" đúng mã màu, không có nhãn lỗi xác thực; khớp authStatus của API|
|263|TCCAM_007|CAM-LIST-15|Rà lại · CameraManagementTest.kt:479|Xác minh cột Camera Status chỉ có "Online" (tick xanh) và "Offline" (dấu x đỏ) đúng mã màu, không có trạng thái lỗi media server; khớp API|
|264|TCCAM_008|CAM-LIST-16/17|Rà lại · CameraManagementTest.kt:529|Xác minh cột Edge Device (tên máy Edge, chưa gán chữ xám nhạt) và AI Models (mỗi mô hình 1 nhãn tím, tên "Pig Counting", "No AI" khi không có mô hình)|
|265|TCCAM_009|CAM-LIST-18–19|Thêm · CameraManagementTest.kt:679|Xác minh cột Pipeline|
|266|TCCAM_010|CAM-LIST-19|Chưa có auto|Xác minh nút ▷ bật, □ dừng, ↻ khởi động lại pipeline đổi trạng thái thật của đúng service trên đúng camera, nhãn và nút cập nhật theo kết quả|
|267|TCCAM_011|CAM-LIST-20|Thêm · CameraManagementTest.kt:609|Xác minh cột "Actions" có 3 icon theo thứ tự xem, cấu hình, xóa đúng màu; icon mắt mở hộp chi tiết, icon bánh răng mở hộp sửa camera, icon thùng rác mở hộp xác nhận xóa|
|268|TCCAM_012|CAM-LIST-21/22|Thêm · CameraManagementTest.kt:728|Xác minh hộp chi tiết camera mở từ icon mắt|
|269|TCCAM_013|CAM-LIST-23|Chưa có auto|Xác minh xóa camera|
|270|TCCAM_014|CAM-LIST-24|Thêm · CameraManagementTest.kt:649|Xác minh bảng camera phân trang 50 camera mỗi trang khi có từ 51 camera|
|271|TCCAM_015|CAM-LIST-25|Thêm · CameraManagementTest.kt:992|Xác minh camera mất kết nối được phát hiện trong tối đa 30 giây rồi chuyển Offline ở bảng, box trong tối đa 5 giây, không cần F5; cắm lại mạng thì camera tự kết nối trong tối đa 60 giây; nút "Refresh All" tải lại đúng số|
|272|TCCAM_016|CAM-LIST-26|Chưa có auto|Xác minh Operator thấy nút thêm, sửa camera và nút pipeline nhưng không thao tác được, không thấy icon xóa camera, API trả 403; vẫn xem được danh sách và hộp chi tiết|
|273|TCCAM_017|CAM-LIST-26|Chưa có auto|Xác minh Pigpro (có quyền quản lý camera và xử lý sự kiện theo mặc định) mở được hộp thêm camera, sửa được camera và dừng, bật được pipeline, nhưng không thấy icon xóa camera và API xóa camera trả 403|
|274|TCCAM_018|CAM-ADD-01–05|Chưa có auto|Xác minh hộp thêm camera|
|275|TCCAM_019|CAM-ADD-06|Thêm · CameraManagementTest.kt:826|Xác minh bước 1 thêm camera|
|276|TCCAM_020|CAM-ADD-07|Thêm · CameraManagementTest.kt:854|Xác minh nút dưới hộp thêm camera|
|277|TCCAM_021|CAM-ADD-08–11|Thêm · CameraManagementTest.kt:883|Xác minh bước 2 thêm camera|
|278|TCCAM_022|CAM-ADD-10/11|Thêm · CameraManagementTest.kt:928|Xác minh bước 2 thêm camera kiểm định dạng IPv4 và kiểm trùng|
|279|TCCAM_023|CAM-ADD-14–16|Chưa có auto|Xác minh bước 3 thêm camera|
|280|TCCAM_024|CAM-ADD-16|Chưa có auto|Xác minh 2 nút "Test Authentications", "Test Stream" ở bước 3 (Authentications) lỗi thì hiện khung lỗi ghi loại lỗi (sai tài khoản, không kết nối được camera) và nút "Add Camera & Deploy to Edge" ở bước 5 (Confirm) bị khóa, không thêm được camera|
|281|TCCAM_025|CAM-ADD-17–18|Chưa có auto|Xác minh bước 4 thêm camera|
|282|TCCAM_026|CAM-ADD-19–21|Chưa có auto|Xác minh bước 5 thêm camera sau khi 2 lần kiểm tra đạt|
|283|TCCAM_027|CAM-ADD-22|Chưa có auto|Xác minh thêm camera|
|284|TCCAM_028|CAM-EDIT-01–05|Chưa có auto|Xác minh hộp sửa camera mở từ icon bánh răng|
|285|TCCAM_029|CAM-EDIT-08/09|Chưa có auto|Xác minh bước 3 sửa camera|
|286|TCCAM_030|CAM-EDIT-08/12|Chưa có auto|Xác minh sửa camera ở bước 3|
|287|TCCAM_031|CAM-EDIT-10/12|Chưa có auto|Xác minh sửa camera|
|288|TCCAM_032|CAM-EDIT-11|Thêm · CameraManagementTest.kt:953|Xác minh sửa camera|
|289|TCCAM_033|CAM-EDIT-15|Chưa có auto|Xác minh đổi IP camera sang IP không có camera thì camera chuyển Offline ở Camera Management, Camera Wall, Dashboard; sửa lại IP đúng và kiểm tra luồng thành công thì về Online|
|290|TCCAM_034|CAM-LIST-14/16/18|Thêm · CameraManagementTest.kt:774|Xác minh camera chưa gán Edge|
|291|TCCAM_035|CAM-LIST-28|Thêm · CameraManagementTest.kt:669|Xác minh Camera Management trên Android (Chrome) màn dọc và ngang|
|292|TCCAM_036|CAM-LIST-28|Thêm · CameraManagementTest.kt:674|Xác minh Camera Management trên iOS (Safari) màn dọc và ngang|

## Thay đổi và dữ liệu

- NAV-SHELL-05/11/20. AppTest.assertAdminMenu đối chiếu 12 nhãn EN đúng thứ tự ở màn desktop System Admin. TCUXUI kiểm nhóm. Kiểm mobile bằng giả lập, cần đối chứng thiết bị thật.
- WALL dùng CameraWallPage kiểm Active và tam giác, khung lớn, đóng và bảng. WALL_014 và CAM_015 dùng chung verifyCameraRecovery và SF_CAMERA_CHECKPOINTS để đồng bộ với người thao tác ngắt và nối lại camera.
- CPB_003 đối chiếu khu vực theo danh sách quản lý qua các trang. CPB_006 kiểm tải, giải mã clip và so mẫu hình. Khác thời điểm lấy mẫu cần đối chiếu clip thật. CPB_010 kiểm lịch UTC+7 trong 30 ngày, dữ liệu 3 ngày của từng camera vẫn là điều kiện riêng.
- CAM dùng CameraListSpec, CameraManagementPage và CameraWizardPage. Kiểm tổng số camera độc lập chỉ số event, camera chưa gán Edge, trạng thái pipeline, phân trang, chi tiết, tên và IPv4. Cần bộ dữ liệu SF_CAM_* (gồm 5 trạng thái mẫu, nhãn EN, IP thử, tên, hãng, camera sửa và trên 50 camera cho phân trang).
- Còn 19 ca ngoài phạm vi code. WALL_008–010 cần sự kiện New High/Critical và đối chứng Medium/Low, 015 cần thêm camera. CAM_010/013 cần thao tác pipeline và xóa có hoàn nguyên, 016/017 cần Operator và Pigpro kiểm ẩn xóa và API 403. CAM_018/023–031/033 còn luồng wizard, gồm điều kiện khóa thêm trước hai lần kiểm tra ở 027.

## Kết quả

Gradle offline :tests:test --test-dry-run cho tests.camera, tests.wall, tests.playback thu 21 + 13 + 13 ca. :tests:secretScan đạt. Chưa chạy QA. Cần xác minh DOM, API, fixture, trình duyệt và phần cứng trước khi kết luận từng Expected.
