# Review TCWALL_001–017

23/12/2026 · Nền `456a521b3635c9f4a87b7c474e93b48a16179698` · Code cuối `7aa896d5b0d07e467bd64ab969ac5aa815095f91` · **Đạt review tĩnh**. Cả 17 ca **Chưa chạy**.

## Lượt 1

Code `9dd016589829b71284d70f33600ca8ef29a6aead` · **Cần sửa**. Đọc lại header `A28`, đối chiếu `A226:A244`, rồi đọc `A227:I243`. Có đủ 17 mã duy nhất, khớp `@Test`, tag TC_ID, tiền tố DisplayName, Scenario Type và tag Android/iOS tương ứng. Đọc lại A–I tại bàn giao, nội dung khớp lần đọc đầu. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A227:I243)

Đối chiếu Review UI v2 các tab 02–07. `03 Requirement` có EVT-LIST ở dòng 70–97, EVT-DETAIL ở 99–117, WALL-LIVE ở 119–138 và CAM-ADD ở 188–212. Lịch sử dòng 188 và `WALL-LIVE-12` chốt Alert theo event High/Critical còn New, thay quyết định ROI cũ trong ghi chú dev và câu 826. WALL-LIVE-19/20 nằm ngoài dải 17 TC. [Requirement live](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=175898624) [Lịch sử dòng 188](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=763434593&range=A188:E188)

### Đối chiếu F–I

| Testcases | Req ID | Điểm vào và phạm vi trên commit lượt 1 | Kết quả chạy |
|---|---|---|---|
| 227 · TCWALL_001 | WALL-LIVE-01–05, 07–08, NAV-SHELL-05/11/20 | `CameraWallTest.kt:53`. Giữ hàm. Kiểm 12 mục System Admin đúng thứ tự, route và nền sidebar, tiêu đề/bộ lọc/lưới 1440×900, box, ô mẫu, danh tính chân ô và GET camera. | Chưa chạy |
| 228 · TCWALL_002 | WALL-LIVE-03, 08, 10, 13, 15–16, 18, GEN-03 | `CameraWallTest.kt:112`. Giữ hàm. Kiểm locale VI ở box, grid, modal, bảng, Network theo request start và document qua từng lần đổi. | Chưa chạy |
| 229 · TCWALL_003 | WALL-LIVE-05–06 | `CameraWallTest.kt:168`. Giữ hàm. So số và trạng thái Camera Wall, Management, Dashboard, API; đối chiếu các bất biến tổng. | Chưa chạy |
| 230 · TCWALL_004 | WALL-LIVE-03, 06, 12, 16 | `CameraWallTest.kt:217`. Giữ hàm, locator icon dùng chung thay đổi. Giữ lọc qua Grid/List, tập ID khớp API, With Alerts 0 dòng hợp lệ. | Chưa chạy |
| 231 · TCWALL_005 | WALL-LIVE-04 | `CameraWallTest.kt:264`. Giữ hàm. Kiểm màu icon/nền, Offline Only và document qua hai chế độ. | Chưa chạy |
| 232 · TCWALL_006 | WALL-LIVE-07–08, GEN-01 | `CameraWallTest.kt:293`. Giữ hàm. Kiểm hình đã giải mã và thời gian phát trong 10 giây, tab mới, đồng hồ 5 giây và sai số UTC+7, GET camera. | Chưa chạy |
| 233 · TCWALL_007 | WALL-LIVE-10–11 | `CameraWallTest.kt:336`. Giữ hàm. Kiểm ô Offline, màu, dấu giờ, không Play, không mở modal khi bấm, đọc Console và chỉ hai trạng thái. | Chưa chạy |
| 234 · TCWALL_008 | WALL-LIVE-09, 12, 16–17, EVT-LIST-19/20/25, EVT-DETAIL-13 | `CameraWallAlertTest.kt:56`. Thêm. Checkpoint người thiếu ủng, A0/K0, High New, List Active, giữ Alert sau rời ROI, Resolve và đếm event. R2/R4 cần sửa. | Chưa chạy |
| 235 · TCWALL_009 | WALL-LIVE-09, 12, 16–17, EVT-LIST-07/08/19/20, EVT-DETAIL-13 | `CameraWallAlertTest.kt:112`. Thêm. PPE đủ có bằng chứng Low ngoài bảng, MQTT E1/E2/E3, Medium giữ, High/Critical tính một lần, False Positive/Resolve. R3/R4/R7 cần sửa. | Chưa chạy |
| 236 · TCWALL_010 | WALL-LIVE-08–09, 12, 17, EVT-LIST-07/08/25, GEN-12 | `CameraWallAlertTest.kt:162`. Thêm, kiểm bước 6 còn một phần. Có checkpoint người, xe, heo, chứng cứ Medium, MQTT Camera Offline, Reset đúng lô và xác minh lịch sử. Bằng chứng Low, precondition và cleanup theo R1/R7/R8. | Chưa chạy |
| 237 · TCWALL_011 | WALL-LIVE-13 | `CameraWallTest.kt:383`. Giữ hàm, helper modal thay đổi. Hai điểm mở, hình phát 10 giây, vị trí/color/nhãn/X và hướng dẫn. R9 về metadata. | Chưa chạy |
| 238 · TCWALL_012 | WALL-LIVE-14 | `CameraWallTest.kt:402`. Sửa. X/nền tối/Esc, giữ view/filter và không lỗi Console. | Chưa chạy |
| 239 · TCWALL_013 | WALL-LIVE-15–16 | `CameraWallTest.kt:427`. Sửa. Năm cột và ba nhãn EN theo dev, font mã theo node, dòng địa điểm, mọi ID/trạng thái và icon Alert đúng cờ API. | Chưa chạy |
| 240 · TCWALL_014 | WALL-LIVE-17, GEN-06 | `CameraWallTest.kt:476`. Sửa. Camera riêng, mốc thao tác 30/60 giây và UI 5 giây gồm cả List, đồng nhất document. R5 về môi trường tháo/cắm. | Chưa chạy |
| 241 · TCWALL_015 | WALL-LIVE-06–09, 12, 17, CAM-ADD-17/21–23, CAM-LIST-23 | `CameraWallLifecycleTest.kt:23`. Thêm. Wizard năm bước và hai kiểm tra đạt, không AI, Wall tăng T0+1 sau khi về tab, LIVE/phát hình, hai API, xóa trả về đúng tập mã. R6 về mốc 10 giây. | Chưa chạy |
| 242 · TCWALL_016 | WALL-LIVE-13/14/18, GEN-04/19 | `CameraWallTest.kt:466` → `mobileWall` sửa. Android Chromium giả lập, 390×844 rồi 844×390, lưới/bảng/cuộn/khung và mở/đóng. | Chưa chạy |
| 243 · TCWALL_017 | WALL-LIVE-13/14/18, GEN-04/19 | `CameraWallTest.kt:471` → `mobileWall` sửa. WebKit giả lập iOS, cùng tiêu chí 016. | Chưa chạy |

### Lỗi

| Mã | Mức | Loại | File:dòng | Cách tái hiện và đề xuất |
|---|---|---|---|---|
| R1 | Cao | Logic | `CameraWallAlertTest.kt:223` | Bước 6 TC010 vẫn qua nếu phiên tăng `aiCount` mà không phát event Low. Yêu cầu chứng cứ event thật khớp camera, lô, loại, mức và thời điểm từ nguồn dev xác nhận. |
| R2 | Cao | Logic | `CameraWallAlertTest.kt:66`, `:390` | Nếu High của người thật phát sau 5 giây, kiểm Alert có thể Fail và teardown bỏ sót bản ghi New. Dùng cửa sổ nhận diện quyền sở hữu riêng cho hoàn nguyên, vẫn giữ ngưỡng 5 giây khi kiểm. Nếu không có xác nhận mốc hoặc chưa xác định duy nhất, ghi bước cần dev dọn. |
| R3 | Trung bình | Luồng | `CameraWallAlertTest.kt:142`, `:403` | TC009 bắt đầu mốc High, rồi duyệt phân trang trước khi gửi Critical. Thời gian đọc kiểm tra có thể dùng hết ngân sách của sản phẩm. Dò trùng tất cả dấu trước khi bắt đầu cửa sổ publish. |
| R4 | Trung bình | Luồng | `CameraWallAlertTest.kt:447` | Sau click đổi trạng thái, chờ API trước khi bắt đầu quan sát Alert trên Wall bằng mốc cũ. Nếu API đọc lại chậm, kết quả có thể Fail khi Wall đã cập nhật kịp. Quan sát Wall trong deadline gốc và kiểm API độc lập. |
| R5 | Cao | Bảo mật | `CameraWallTest.kt:476` | ID camera riêng có thể khớp bản ghi ở `SF_URL` ngoài QA, rồi test phát yêu cầu rút dây. Chặn tại bước 2 nếu origin QA chưa được xác nhận, xác nhận fixture dành riêng và có người hoàn nguyên. |
| R6 | Trung bình | Luồng | `CameraWallLifecycleTest.kt:47`, `:58` | Đồng hồ video của bước 4 bắt đầu từ submit ở bước 2. Quản lý camera và cập nhật box có thể dùng hết thời gian quan sát video sau bước 3. Giữ mốc box từ lúc về tab, và mốc riêng cho bước quan sát video. |
| R7 | Cao | Logic | `CameraWallAlertTest.kt:431` | Nếu test dừng ngay sau broker nhận hoặc backend lưu seed muộn, một lượt đọc cleanup chưa thấy bản ghi. Chờ có bằng chứng cho dấu đã gửi trong thời gian giới hạn, dọn đúng ID và ghi rõ khi không xác nhận được. |
| R8 | Trung bình | Luồng | `CameraWallAlertTest.kt:170`, `:270` | `target()` đòi pipeline heo đang chạy trước lúc kiểm camera đếm rảnh và mở phiên mới. F236 đòi gán Pig Counting, rồi mở phiên của lượt. Xác minh đã gán dịch vụ trước Start và xác nhận phiên đúng sau Start. |
| R9 | Trung bình | Logic | `CameraWallTest.kt:572` | Modal trả đủ các chuỗi cần thiết cộng thêm tên trại vẫn qua `containsAll`. Đọc đúng khối trên trái và kiểm dữ liệu tên/khu vực tương ứng. Rà thêm kích thước box theo viewport khi xoay ngang. |

### Kiểm chứng

`git diff --check` sạch. `:tests:compileTestKotlin --offline` và `:tests:secretScan --offline` đạt trong worktree review. Scan có 0 khóa mật khẩu, bao phủ quy tắc code và file Git. Các lỗi trên thuộc luồng hoặc logic automation, chưa phân loại kết quả sản phẩm. Toàn bộ 17 ca ở trạng thái **Chưa chạy**.

## Lượt 2

Code `77c8d3f9f551b1d7f2bcfd804fa8b65ddcfccce0` · **Cần sửa**. Compile và Secret scan offline đạt, 0 khóa mật khẩu. Diff sạch. Bằng chứng sửa theo diff trước và sau như sau.

| Mã | Kết quả đối chiếu |
|---|---|
| R1 | Đã thêm GET bằng chứng đếm theo camera/mã lô. Kiểm ID mới, loại Pig Counting, mức Low và mốc heo vào vùng, đồng thời kiểm số đếm tăng. Đường dẫn tương đối và cấu trúc dữ liệu do dev xác nhận. |
| R2 | Hoàn nguyên tách khỏi 5 giây kiểm sản phẩm. Nếu có ID đã xác minh thì dùng đúng ID. Nếu cần, xác định từ mốc vào/rời ROI và giới hạn đợi bằng chứng. Nhiều ứng viên hoặc thiếu mốc thao tác cần dev xác minh. |
| R3 | Dò trùng dấu nhận diện và ghi danh sách ID có trước cho cả E1/E2/E3 trước khi publish. |
| R4 | Quan sát Wall theo mốc click trước khi chờ API xác nhận trạng thái mới. |
| R5 | Đã xác minh origin QA. Cần loại thêm ID camera dùng ở các ca khác mà cấu hình đã khai báo. |
| R6 | Bước 3 đo từ lúc chuyển lại Wall. Bước 4 có mốc riêng sau khi box tăng. |
| R7 | Chờ có bản ghi mang dấu riêng của lượt trước khi dọn. Thiếu bằng chứng nhận diện thì báo cần kiểm thủ công. |
| R8 | Camera đếm cần có dịch vụ đã gán. Xác minh phiên sở hữu của lượt sau Start, rồi lấy A0 trước tác động. |
| R9 | Khung lớn kiểm danh sách chữ góc trên trái đúng tên/khu vực. Bố cục mobile kiểm bounds ô, box và khung thực cả hai chiều. |
| R10 | TC009 và TC010 đợi xác nhận backend sau MQTT rồi mới bắt đầu quan sát 10 giây. Cần bắt đầu quan sát ngay khi broker xác nhận thành công. |

| Mã còn mở | Mức | Loại | File:dòng | Cách tái hiện và đề xuất |
|---|---|---|---|---|
| R5 | Cao | Bảo mật | `CameraWallTest.kt:477` | Cấu hình mã phục hồi bằng mã đã dùng ở ca PPE, Face Monitoring, xe, đếm hoặc camera dùng chung. Kiểm trước khi phát checkpoint và loại xung đột với các mã dùng chung đã khai báo. |
| R10 | Trung bình | Logic | `CameraWallAlertTest.kt:147`, `:246` | UI nháy Alert hoặc chuyển OFFLINE sau broker ACK, rồi tự phục hồi trước khi `awaitSeed` kết thúc. Đưa quan sát UI vào ngay cửa sổ sau gửi, giữ kiểm chính xác bản ghi backend sau đó. |

## Lượt 3 — kết luận

Code `7aa896d5b0d07e467bd64ab969ac5aa815095f91` · **Đạt**. Đọc lại `Testcases!A227:I243`. Nội dung A–I và 17 mã khớp lần đọc đầu. Điểm vào của TCWALL_009 cập nhật thành `CameraWallAlertTest.kt:118`, TCWALL_010 thành `CameraWallAlertTest.kt:170`. Các dòng vào còn lại như bảng lượt 1.

- **R5 đã đóng.** TCWALL_014 kiểm origin QA, từ chối ID trùng các fixture dùng chung đã biết, gồm cặp Wall, PPE/Face/xe/heo, Camera Management, Playback, AI Events và Installation, rồi mới đăng nhập và phát checkpoint. Cần camera riêng do dev xác nhận và người tháo/cắm có mặt. [Kiểm fixture và mốc phục hồi](../../../tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/wall/CameraWallTest.kt#L476)
- **R10 đã đóng.** TCWALL_009 bắt đầu giữ trạng thái Alert ngay sau publish E1. TCWALL_010 bắt đầu kiểm Alert và LIVE ngay sau publish Camera Offline. Cả hai xác minh bản ghi backend sau cửa sổ UI. [Luồng Alert](../../../tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/wall/CameraWallAlertTest.kt)

Scope code cuối có 4 ca thêm (`008–010`, `015`), 7 ca sửa trực tiếp hoặc qua helper (`004`, `011–014`, `016–017`), 6 ca giữ kiểm nghiệp vụ (`001–003`, `005–007`), 0 thiếu hàm và 0 bước còn thiếu code theo F–I. Các bước có checkpoint hoặc cần hợp đồng dev vẫn phụ thuộc dữ liệu thật. Android và iOS dùng giả lập trong code và cần thiết bị thật để xác nhận tương thích.

### Helper dùng chung và điều kiện QA

- `CameraWallPage.kt:90/158/167/180` đọc Alert, khối thông tin, điểm backdrop và khung thật. `tableRows` kiểm tam giác của hàng. `tiles()` của `NavigationTest` giữ luồng cũ. `CameraWizardPage.kt:325` nhận nhãn submit từ TCWALL_015, các ca Camera Management gọi mặc định cũ. `EventsPage.kt:278/289` bổ sung thao tác theo ID và giữ API sẵn có của TCEVT.
- `AppTest.kt:105/116` dùng chung kiểm origin QA và phục hồi camera. `CameraFlowSupport` gọi bộ kiểm origin chung, giữ kiểm ID/IP trước khi xóa camera sở hữu. Tham số cadence và chỉ dẫn checkpoint cũ của TCCAM giữ mặc định. `InstallationCheckpoints.kt:41` tái sử dụng xác thực mốc cho callers ở Installation, Edge, Dashboard và Vehicle.
- `EventApiClient.kt:32` và `PigCountingApiClient.kt:9/14` chỉ nhận đường dẫn tài nguyên GET tương đối trong namespace quy định. Cần dev xác nhận chứng cứ PPE Low và Pig Counting Low đúng schema danh sách, Camera ID, Event ID, loại, mức và thời điểm, thêm mã lô với Pig Counting. `PigCountingSpec.kt:15/27` yêu cầu dữ liệu phiên chạy và lịch sử có thể đối chiếu để chứng minh Reset đúng phiên và phiên hủy chưa lưu. UI cần xác nhận selector và nhãn Reset. Không xác định được chủ sở hữu thì ghi phần cần dev đối chiếu.
- TCWALL_008–010 cần origin và fixture QA cô lập, đủ Edge, camera và dịch vụ theo F–I và người thao tác theo checkpoint `.ready`/`.confirmed`. Ca 009/010 cần broker và topic farm QA riêng. TCWALL_015 cần IP và luồng RTSP QA chưa đăng ký, dữ liệu wizard, hai nhãn xác thực/luồng đạt và quyền System Admin. Với 001/013, cần xác nhận phụ đề và các nhãn EN còn mở. [Bàn giao WALL_COMPLETE23](WALL_COMPLETE23.md)

Kiểm tĩnh 17/17 tên, tag và tiền tố DisplayName khớp. `git diff --check`, `:tests:compileTestKotlin --offline` và `:tests:secretScan --offline` đều đạt. Scan có 0 khóa mật khẩu, chỉ xác nhận quy tắc code và file Git. Không có kết quả chạy để phân loại theo Pass/Fail. Các giới hạn 5/10/30/60 giây, luồng hình, DOM và các API theo hợp đồng cần được đối chứng khi chạy QA theo lịch PB-012.
