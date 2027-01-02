# Playbook automation Swine Farm

## Nhóm TC01A ngày 01/01/2027

- [PB-250] Chốt bảng chuẩn riêng trước checkpoint phát mẫu. Ghép bằng mã lượt, kiểm riêng tập bị loại và tập hợp lệ, đối chiếu mã sản phẩm với timestamp trong lần chạy. Giữ mẫu theo trại, người, vị trí và giai đoạn. · Phạm vi TCACC_001–007 · Kiểm offline phần ghép mẫu, trùng ID, biên dung sai và mẫu xuất TCPERF_007 · Cập nhật 01/01/2027.
- [PB-251] Theo dõi Dashboard ngay trong lúc dev phát lượt. Chốt hạn từ timestamp của event và giữ nguyên document cho phép đo qua nửa đêm. · Phạm vi TCDASH_040 · Đã biên dịch; cần lịch 23:30–00:05 · Cập nhật 01/01/2027.
- [PB-252] Kiểm PDF biểu mẫu theo vùng của từng ô, kể cả vùng trống. Đối chiếu thêm hai nét chữ ký độc lập từ ảnh trên web. · Phạm vi TCPIG_029 · Kiểm offline PDF tráo số và tự điền ô trống · Cập nhật 01/01/2027.
- [PB-253] Trước Start, quan sát hình tiến hết cửa sổ 10 giây, đồng thời giữ AI Count và theo dõi request POST. Sau gián đoạn camera, tính cả UI Camera Wall và quản lý camera từ mốc phục hồi. · Phạm vi TCPIG_031–032 · Đã biên dịch; chờ camera QA · Cập nhật 01/01/2027.


Camera 22/12/2026 · Tách cửa sổ lưu 30 ngày khỏi số ngày fixture có bản ghi. Ca ngắt rồi nối lại camera (TCCAM_015, TCWALL_014, 016) dùng CameraRecovery (PB-118, PB-166). Xem handoff/CAM22.md.

Mỗi dòng 1 quy tắc: `[PB-xxx] quy tắc · Phạm vi · Bằng chứng · Có ích · Có hại · Cập nhật`.
Đọc các nhóm liên quan trước khi viết hoặc sửa test; cập nhật từng dòng sau mỗi lần chạy, triage.

## Quy ước khi chạy lại ngày 21/12/2026

- [PB-042] Dùng ADMIN_MENU_COUNT cùng danh sách tên chính xác cho System Admin. Giữ 7 mục chính và 5 ứng dụng. Không suy ra tổng kỳ vọng từ số phần tử trên DOM.
- TCLOG_008 lấy mã từ SF_INVALID_LOGIN_STATUS do dev xác nhận, không gửi thêm mật khẩu sai để đối chứng. Chạy riêng TCLOG_006–008, bảo đảm tối đa 10 lần đăng nhập mỗi phút.
- TCNAV_015 cần dịch vụ thuộc Hạ tầng hoặc Ứng dụng có mục TÁC ĐỘNG. Đối chiếu tên và container cùng dòng trước khi mở hộp. Hủy cả hai lần, không restart.

## Locator

- [PB-004] Tìm ô đăng nhập theo role, type và nút theo tên EN hoặc VI, để dùng được khi cpf_lang = vi · Phạm vi: LoginPage · Bằng chứng: snapshot 20261130-1707 (textbox "Username", input type=password, button "Sign In"); TCUXUI nhóm 1 · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-006] Không dùng `Pattern.quote` trong regex của locator; Playwright chuyển regex sang JavaScript nên `\Q…\E` không khớp; dùng `TextMatch.escape` · Phạm vi: chung · Bằng chứng: TCUXUI_001–012, run 20261130-1707 lần 1 · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-007] Web không có thẻ `aside`, `header`, `main`: sidebar là khối nhỏ nhất chứa role navigation và nút "Collapse sidebar"/"Expand sidebar"; header là phần tử cha gần nhất của nút chuông "Event Violations" rộng từ nửa viewport và cao từ 48 px; vùng nội dung là khối ngoài cùng có heading nhưng không chứa navigation và chuông · Phạm vi: NavBarPage, LayoutPage · Bằng chứng: snapshot 20261130-1707 · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-008] Tên link mục menu có thể kèm số chưa đọc ("AI Events 1039"), khi sidebar thu gọn tên lấy từ title; tìm mục bằng regex `^<tên>(\s+\d+\+?)?$` · Phạm vi: NavBarPage · Bằng chứng: snapshot 20261130-1707 · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026

## Chờ

- [PB-002] Chờ bằng waitFor, waitForURL, waitForCondition, không dùng Thread.sleep, vì Playwright Java chỉ xử lý sự kiện khi đang gọi API của nó · Phạm vi: chung · Bằng chứng: TCUXUI nhóm 1 · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-009] Sau khi bấm mục menu hoặc nút ngôn ngữ "EN" / "VI", chờ tối đa 2 giây cho nền chuyển màu xong (alpha = 255) rồi mới đọc màu; đọc giữa hiệu ứng ra màu có alpha < 255 · Phạm vi: NavBarPage · Bằng chứng: TCUXUI_008, run 20261130-1707 lần 3–5; TCUXUI_004 run 20261201-1035 (nền nút VI a=45, sửa xong pass 2/2) · Có ích: 2 · Có hại: 0 · Cập nhật: 01/12/2026
- [PB-013] URL rời /login trước khi SPA vẽ xong khung trang; sau đăng nhập chờ navigation hoặc chuông hiện, không kiểm ngay · Phạm vi: AppTest, LayoutPage · Bằng chứng: TCUXUI_010, run 20261130-1707 lần 1 · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026

## Ngôn ngữ và hồ sơ trình duyệt

- [PB-030] Kiểm giữ `cpf_lang` khi đóng Chrome bằng persistent context và thư mục hồ sơ tạm. Đóng context cũ, mở tiến trình mới dùng cùng thư mục rồi đọc storage sau khi vào web · Phạm vi: TCLANG_005 · Bằng chứng: Chrome headless giữ VI, phiên và lựa chọn EN sau F5 ngày 03/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026
- [PB-031] Khi kiểm mặc định theo locale hoặc xóa `cpf_lang`, dùng context trống và tắt script khởi tạo ngôn ngữ cho ca đó · Phạm vi: TCLANG_008–009, 011 · Bằng chứng: Chrome locale vi-VN mở EN, xóa khóa dùng thao tác removeItem, 03/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026
- [PB-032] Kiểm payload login bằng HTTP status và tập tên khóa cấp ngoài. Tắt trace, video, screenshot cho phiên; assertion token dùng giá trị boolean hoặc hiện diện · Phạm vi: TCLANG_006 · Bằng chứng: POST 200, khóa `username` và `password`, secretScan 4 khóa ngày 03/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026

## Điều hướng

- [PB-019] Khi mở URL trên tab mới nhưng tab đã đăng nhập còn mở, gắn Network/Console vào tab mới để loại request nền của tab cũ. Ghi main-frame path, không giữ query hoặc fragment · Phạm vi: TCNAV_001, 003 · Bằng chứng: TCNAV_001 bước 8 ghi lỗi trong tab kiểm thử sau khi chuyển sang bộ ghi riêng · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-021] Nhận diện 404 bằng heading hiển thị và khối nội dung lỗi. Tìm điều khiển quay về Dashboard trong khối đó, tránh link đồng tên ở sidebar, và kiểm riêng thông báo lỗi kỹ thuật · Phạm vi: TCNAV_007–008 · Bằng chứng: R1–R2, khảo sát DOM 404 và kiểm HTML cục bộ ngày 02/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026
- [PB-022] Với Camera Wall, dùng tên/vị trí và trạng thái tile quan sát được trước F5 làm mốc. Thực hiện F5 kể cả khi nguồn đang chờ hoặc lỗi. Sau F5, kiểm danh tính đã quan sát, tile phát có dữ liệu hiển thị, tile offline có tín hiệu UI và tile từng phát phục hồi · Phạm vi: TCNAV_002 · Bằng chứng: R3–R4, khảo sát thấy 17 tile gồm 16 video chưa có khung hình và một tile OFFLINE ngày 02/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-023] Khi kiểm đổi timezone mà phải giữ phiên, tạo BrowserContext với timezone chỉ định và truyền storage state trong bộ nhớ. Xác nhận UTC offset của browser và reload theo TC · Phạm vi: TCNAV_011 · Bằng chứng: khảo sát 02/12/2026 đổi +07 → +09 → +07 và giữ phiên · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026
- [PB-024] Với danh sách camera, API web test trả mã nghiệp vụ ở `items[].id`. So danh tính theo field quan sát được và kiểm riêng contract `cameraId` khi Expected nêu đúng tên trường · Phạm vi: API camera, TCNAV_013 (ca TCNAV cũ 012, 013, 018, 019 đã gỡ) · Bằng chứng: GET 200 ngày 02/12/2026, giá trị id trùng camera test · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-026] Kiểm điều kiện lọc theo nút hoặc option thực đang chọn trên UI. Locator date rỗng không đủ để khẳng định đang xem All time · Phạm vi: TCNAV_010 · Bằng chứng: R1, HTML kiểm riêng ngày 03/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026
- [PB-027] Khi Expected nêu vị trí ngày giờ ở bên phải dòng chuông, dùng box của dòng ngày, dòng giờ và mô tả trong cùng mục · Phạm vi: TCNAV_009 · Bằng chứng: R3, kiểm HTML vị trí trái/phải ngày 03/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026
- [PB-028] Chụp số Tổng camera sau khi đã thấy dữ liệu tải và có dòng fixture. Tránh dùng số 0 trong lúc trang mới vẽ heading · Phạm vi: Camera Management (ca TCNAV cũ 012, 013 đã gỡ) · Bằng chứng: lượt sửa 03/12/2026 gặp số đếm 0 → 17 trước Hủy, chờ dữ liệu khắc phục · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026

## Dữ liệu và MQTT

- [PB-005] Tìm event trong API theo giá trị (detectedObject có mã chạy, id trên URL) khi tài liệu API chưa nêu tên trường · Phạm vi: api · Bằng chứng: TCUXUI_007 (GET /api/events/<id> chứa mã trên URL) · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-012] Bấm chuông đánh dấu đã đọc toàn bộ event của tài khoản (số chuông về 0) và web test nhận event thật vài giây một lần; TC đếm số chưa đọc cần cô lập dữ liệu, không bấm chuông trong test khảo sát nếu không cần · Phạm vi: TCUXUI chuông · Bằng chứng: snapshot 20261130-1707 · Có ích: 0 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-016] TC khóa tài khoản rồi đăng nhập lại dùng tài khoản tạm do test tạo (tên kèm mã chạy, mật khẩu sinh lúc chạy) và xóa trong teardown kể cả khi test lỗi; không khóa 4 tài khoản trong `.env`, vì test lỗi giữa chừng sẽ để tài khoản bị khóa và làm hỏng các TC khác · Phạm vi: user, role, log · Bằng chứng: chưa có lần chạy (thiết kế 01/12/2026) · Có ích: 0 · Có hại: 0 · Cập nhật: 01/12/2026

- [PB-035] Khi lượt test chia sẻ tài khoản, MQTT/event, camera hoặc phiên đếm, ghi giờ bắt đầu và kết thúc theo giờ Việt Nam. Xếp lượt code và review nối tiếp với các module khác. Ca đo delta cần nguồn sự kiện được cô lập. Ca cần dev thao tác ghi bước Blocked và fixture để chạy tiếp. Phạm vi TCDASH. Bằng chứng hai lượt code 03/12/2026 dùng fixture hiện hữu, nhận diện thiếu mã camera, phiên đếm và môi trường rỗng mà không đổi dữ liệu. Có ích 1. Có hại 0. Cập nhật 03/12/2026.

- [PB-040] Chỉ publish fixture sau khi GET Camera xác nhận mã và khu vực, rồi MQTT CONNECT thành công. Gắn mã chạy vào detectedObject. Khi bảng chọn hàng loạt, so ID đã chọn với ID fixture trước khi gửi thao tác. Với ca chọn cả trang, chỉ tick ô tiêu đề khi 50 dòng đều là fixture. Phạm vi TCEVT. Bằng chứng khảo sát 03/12/2026 API nhận FaceID, broker không nhận CONNECT. Có ích 1. Có hại 0. Cập nhật 03/12/2026.

## API

- [PB-018] Gọi API qua `BaseApiClient`: lỗi mạng (không có response) đổi thành `IllegalStateException` chỉ nêu method và path, vì thông báo gốc của Playwright có thể kèm header `Authorization`; test không bọc thêm `try/catch` · Phạm vi: api, tests · Bằng chứng: chưa có lần lỗi thật (thiết kế 02/12/2026, gộp 2 chỗ bọc riêng trong LoginSessionTest) · Có ích: 0 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-029] Khi Expected yêu cầu items[0], đọc đúng key items, giữ nguyên chỉ số và kiểm kiểu của phần tử ở vị trí đó · Phạm vi: chung (ca TCNAV cũ 016, 017 đã gỡ) · Bằng chứng: R2, mẫu JSON mảng data và items[0] null ngày 03/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026

- [PB-036] Khi TC yêu cầu kiểm schema trên response F5, bắt GET và đọc body của chính response trình duyệt. Đối chiếu nguyên văn tên khóa trong sheet. Phạm vi TCDASH_001. Bằng chứng lượt nhóm ngày 03/12/2026 GET Dashboard có HTTP 200, KPI lồng trong kpi và tổng heo trong pigInOutTotal. Có ích 1. Có hại 0. Cập nhật 03/12/2026.

- [PB-041] Khi kiểm lọc, reset hoặc sắp xếp do server thực hiện, bắt GET danh sách khớp các tham số của thao tác và so thứ tự ID trong chính response với bảng. Với reset, kiểm request bỏ các tham số lọc. Phạm vi TCEVT. Bằng chứng TCEVT_009 ngày 03/12/2026 quan sát web gửi `camera` và bộ đếm về trang đầu. Có ích 1. Có hại 0. Cập nhật 03/12/2026.

## Camera Playback

- [PB-044] Với Camera Playback, xác minh fixture qua `GET /api/cameras/{id}/recordings?date=...` và ghép khoảng theo `segments[].start` và `durationSec`. Video có chạy khi phần tử media đã có khung hình, đang phát và thời gian thực của video tăng. Đo hạn bắt đầu phát bằng đồng hồ monotonic. Khi kiểm debounce Media, so thời điểm DOM click và thời điểm browser bắt đầu request theo epoch ms. Chỉ lưu path request vì URL stream có thể chứa token trong query. Phạm vi TCCPB_004–008, 012–013. Đã xác nhận schema metadata và DOM trình phát trên web test, cùng mốc debounce bằng Chromium cục bộ ngày 07/12/2026. Các lượt có fixture đúng còn chờ.
- [PB-045] Khi app lưu lựa chọn Camera Playback vào workspace của tài khoản, chụp snapshot từ GET thành công và chờ UI khớp trước khi đổi camera/ngày. Phục hồi trong teardown cả khi assertion fail. Xác nhận HTTP ghi thành công khi có thay đổi và đọc lại GET để kiểm giá trị đã lưu. Phạm vi TCCPB. Đã chạy luồng workspace trên web test ngày 07/12/2026.

## Camera Wall

- [PB-046] Xác minh mã, trạng thái và Edge của camera trước lượt chạy Camera Wall. Theo dõi Network từ trước khi đổi ngôn ngữ. Kiểm request lúc bắt đầu, kể cả khi chưa có response, cùng định danh document cho từng lần đổi. Với phát hình trong ô, chỉ tính khi video có khung hình đã giải mã và thời gian phát tăng. Phạm vi TCWALL_001–007. Ngày 08/12/2026, khảo sát đầu có 12 camera Online. Lượt 16:03 xác minh được đúng hai mã từ cấu hình nguồn đã đăng ký. Web và API có 11 camera Online, 1 Offline, tất cả chưa gán Edge. Thêm mã vào cấu hình cục bộ rồi chạy với `:tests:test --rerun` để buộc Gradle lấy kết quả mới. Bằng chứng và các điều kiện chạy tiếp ở `handoff/TCWALL_001_007.md`.

## Camera Management

- [PB-047] Xác minh fixture qua GET /api/cameras trước khi kiểm UI. Camera Online có thể chưa gán Edge và pipeline vẫn chưa chạy. Dùng trường trạng thái thực tế để xác minh fixture, rồi kiểm riêng tên trường và giá trị literal Testcases yêu cầu. Chờ hàng camera hoặc KPI tải xong trước khi ghi số để tránh đọc giá trị giữ chỗ. Lượt code TCCAM 08/12/2026 ghi nhận FaceID Online và Camera 183 Offline, cùng chưa gán Edge, API dùng `$.items[].status`.
- [PB-048] Với TCCAM_002, đánh dấu Network trước từng lần đổi EN/VI. Kiểm thời điểm tạo document và request start sau thao tác, kể cả request chưa trả response. Hộp xác nhận xóa đã bỏ khỏi TC ngày 25/12/2026.

- [PB-049] Khi Testcases yêu cầu token của phiên UI, gọi `LoginPage.storedSessionToken` sau đăng nhập và giữ token trong bộ nhớ. Đọc snapshot preflight để chọn fixture, đọc response mới tại bước đối chiếu. Với locator dựng từ Java Pattern, dùng cờ Playwright hỗ trợ. Chromium cục bộ đã kiểm nút Export và tách nhãn kênh NVR trên DOM mẫu không có vị trí lắp đặt ngày 08/12/2026.

- [PB-050] Chỉ kiểm tên trường JSON literal khi Expected nêu tên trường. Với kênh NVR ở TCCAM_005, đối chiếu giá trị đọc được với fixture và nhãn UI rồi ghi đường dẫn trường đã đọc. Kiểm cục bộ các tên trường kênh tương thích đạt ngày 08/12/2026. Web test còn chờ NVR đủ điều kiện.

- [PB-065] Các luồng thêm và phân quyền có thao tác ghi dùng camera RTSP QA chưa đăng ký, mã riêng và origin khớp cấu hình QA. Dọn theo đúng mã/IP sau ca, camera thì nhờ dev gỡ (PB-115). Với sửa camera riêng, lưu trạng thái gốc để hoàn nguyên ngay khi luồng chính lỗi. Dùng cùng phiên UI cho API, tắt capture khi xử lý thông tin xác thực. Cổng thêm mới chỉ mở khi cả hai kiểm tra đạt. Phạm vi CAM_COMPLETE22, kiểm code và compile ngày 22/12/2026.
- [PB-066] Camera Wall tính Alert theo event High/Critical còn New. Ca có thao tác vật lý ghi checkpoint theo đúng camera và giữ quan sát khi chờ xác nhận. Chứng cứ PPE Low, lượt xe và heo đến từ dịch vụ hoặc số đếm thật. Dùng MQTT cho payload được ghi trong Testcases. Chỉ xử lý event mới có bằng chứng sở hữu hoặc camera có ID/IP của lượt. Áp cho TCWALL_008–010, 014–016. Kiểm code và compile offline ngày 23/12/2026, các ca chưa chạy. Bổ sung 27/12/2026: camera mất kết nối sinh event Critical nên ô còn Alert sau khi camera Online, tới khi event được xử lý.

- [PB-066] Đăng ký hoàn nguyên trước lần ghi đầu, kể cả lưu giá trị trống để kiểm dữ liệu cũ. Chỉ xác nhận camera fixture đã mất qua danh sách API đúng schema và đủ phạm vi. So kết quả xác thực và luồng theo tên hai dòng tóm tắt riêng vì cùng trạng thái có thể dùng cùng nhãn. Xác minh restart bằng chỉ dấu vòng đời của chính service. Phạm vi review CAM_COMPLETE22 ngày 22/12/2026.

- [PB-067] Đọc các bước wizard theo thứ tự DOM của thanh bước. Đọc màu nét trên SVG tick và màu chữ trên nhãn theo từng Expected. Khi xác minh Camera Wall phục hồi, kiểm video đã giải mã với vị trí phát tăng, nhãn và chấm trạng thái của đúng camera trong cùng deadline. Phạm vi review CAM_COMPLETE22 ngày 23/12/2026.

## Điện thoại

- [PB-025] Khi đăng nhập mobile, chờ header thay cho chờ sidebar vì drawer ẩn mặc định. Khảo sát viewport thực và thao tác tap trên từng engine · Phạm vi: ca điện thoại (ca TCNAV cũ 016–019 đã gỡ) · Bằng chứng: Chromium/WebKit 390×844 và 844×390, tap mở menu và thao tác Hủy đã chạy ngày 02/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-033] Tìm khung sidebar mobile bằng navigation và nút đăng xuất trong drawer. Nút thu gọn dùng để tìm sidebar desktop · Phạm vi: ca mobile dùng drawer (TCLANG_021–024 cũ đã bỏ khỏi sheet ngày 25/12/2026) · Bằng chứng: locator desktop không thấy công tắc trong drawer; dùng locator mobile thấy đủ EN/VI trên Chromium và WebKit ngày 03/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026

## Màu và bố cục

- [PB-001] Đọc màu qua canvas 1×1 rồi so mã hex sai số ±2, vì web dùng Tailwind và getComputedStyle trả oklch / oklab · Phạm vi: chung · Bằng chứng: TCUXUI nhóm 1 (oklch 0.554 0.046 257 → #62748E) · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-010] "Màu xám" trong TC gồm xám slate của Tailwind (#62748E, #90A1B9); kiểm bằng độ bão hòa HSL ≤ 25% thay vì chênh lệch kênh RGB · Phạm vi: TCUXUI · Bằng chứng: TCUXUI_001, 004, 005, run 20261130-1707 lần 3–4 · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-011] `Locator.evaluate(js, arg)` gọi hàm JS với (phần tử, tham số); viết `(e, arg) => …`, không gom thành mảng · Phạm vi: core, pages · Bằng chứng: run 20261130-1707 lần 2 (TypeError object is not iterable) · Có ích: 1 · Có hại: 0 · Cập nhật: 30/11/2026

- [PB-034] Khi rà khóa dịch ở các trang ứng dụng, chọn từng tab trước khi kiểm vùng nội dung. Web test có dải nút cùng hàng với lớp `border-b-2`; FaceID có thể mở ở tab nhật ký, cần chọn Xác minh khuôn mặt để kiểm khối thiết lập · Phạm vi: TCLANG_012, 019–020 · Bằng chứng: DOM của năm ứng dụng ngày 03/12/2026 · Có ích: 1 · Có hại: 0 · Cập nhật: 03/12/2026

- [PB-038] Đo màu nền gradient theo nhiều pixel đã render ngoài thẻ, gồm bốn góc và giữa hai mép ngang. Kiểm hình học của thẻ và cụm nút ngôn ngữ riêng · Phạm vi: TCLOG_001 · Bằng chứng: đối chiếu review 02/12/2026, TCLOG_001 kiểm sáu vị trí · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

## Môi trường

- [PB-003] Chỉ truyền args Chromium khi chạy Chromium; WebKit (TC iOS) không nhận các args đó · Phạm vi: core · Bằng chứng: chưa có lần chạy WebKit · Có ích: 0 · Có hại: 0 · Cập nhật: 30/11/2026
- [PB-014] Không chụp aria snapshot hay đọc giá trị ô nhập sau khi đã điền form đăng nhập (phần "nhập mật khẩu trong `withoutTracing`" đã bỏ, xem PB-015) · Phạm vi: chung · Bằng chứng: SurveyTest 20261130-1707; 11 trace TCUXUI run 20261130-1707 vẫn chứa mật khẩu dù có `withoutTracing` · Có ích: 1 · Có hại: 1 · Cập nhật: 01/12/2026
- [PB-015] Tạm dừng trace (stopChunk/startChunk) quanh bước nhập không chặn được mật khẩu: DOM snapshot ở thao tác kế tiếp vẫn ghi giá trị ô password và trace lưu body `POST /api/auth/login`; che mật khẩu khi lưu bằng `TraceRedactor` trong `BrowserConfig.stopTracing` (che không hết thì xóa file) · Phạm vi: core, LoginPage · Bằng chứng: 11 trace TCUXUI run 20261130-1707 chứa `*_PASS`; trace kiểm thử 01/12/2026 đăng nhập 2 tài khoản: 0 mật khẩu, 9 chỗ che, 469 dòng JSON hợp lệ · Có ích: 1 · Có hại: 0 · Cập nhật: 01/12/2026

- [PB-017] Sau mỗi lần chạy test và trước mỗi commit, `:tests:secretScan` phải đạt: quét giá trị `*_PASS` trong file git có thể commit, `reports/` (cả zip trace), kết quả test Gradle, và quy tắc code (chèn mật khẩu vào chuỗi, log, URL/IP viết cứng, bỏ qua HTTPS); kết quả chỉ nêu vị trí, tên khóa · Phạm vi: chung · Bằng chứng: 02/12/2026 quét repo thật (4 khóa, 0 rò rỉ, gồm trace cũ trong `reports/`); repo mẫu có mật khẩu giả: bắt đủ 8/8 vi phạm, không báo nhầm chữ "Password" trong câu thông báo · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-020] Test đọc token từ Local Storage hoặc kiểm thông tin xác thực có thể tắt screenshot, video và trace theo phiên bằng `captureSessionArtifacts`. Chỉ ghi số lỗi hoặc path cần kiểm vào assertion · Phạm vi: TCNAV nhóm 1 · Bằng chứng: lượt chạy nhóm 02/12/2026 và Secret scan 4 khóa · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-037] Che và quét mọi biến thể hoa thường của mật khẩu ở dạng nguyên văn, escape JSON và mã hóa URL. Xóa trace khi còn khớp sau khi che hoặc khi xử lý lỗi · Phạm vi: core, tests · Bằng chứng: ba test hồi quy SecretCaseMatchingTest Pass, TCLOG_008 chạy với SF_TRACE=false và Pass · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-039] Test có thể hiển thị dữ liệu nhạy cảm dùng `BaseTest.captureVisualArtifacts = false` để tắt ảnh lỗi, frame ảnh trong trace và video. Trace dữ liệu vẫn lưu qua `BrowserConfig.stopTracing` và che theo PB-015 · Phạm vi: TCLOG, core · Bằng chứng: TCLOG_001 bật cả trace và video, ZIP có dữ liệu trace và 0 frame, 0 video mới; `secretScan` đạt · Có ích: 1 · Có hại: 0 · Cập nhật: 02/12/2026

- [PB-051] Khi test nhật ký Edge có thể chứa URL luồng chưa che, tắt toàn bộ artifact của phiên. Giữ nội dung nhật ký trong bộ nhớ; tệp Playwright tải xuống xóa sau khi đọc, kể cả khi assertion lỗi. Ghi HTTP status và số liệu kiểm, không đưa dòng log hoặc URL luồng vào báo cáo. Phạm vi TCEDG_010, 016–017, 020–021. Bằng chứng khảo sát 09/12/2026, GET nhật ký FaceID trả 200 và schema có ts, stream, text. SecretScan quét báo cáo của lượt chạy. Đọc từng dòng DOM vì message có thể tự chứa timestamp. Từ 26/12/2026 Testcases bỏ các ca nhật ký dịch vụ nên phần này chỉ còn để tham khảo khi có TC đọc nhật ký. Marker fixture phải nằm trong URL luồng đã che. Với Refresh, ghép response với request phát trong cửa sổ ngắn sau DOM click và trước poll kế tiếp của Services. Tách thời hạn phát request khỏi thời hạn chờ response.

## Installation & Setup

- [PB-068] Với TCINS_006–008, dùng một mốc 10 giây cho thao tác và nội dung đích. Khi bỏ chờ màu menu, bỏ hẳn lời gọi chờ vì timeout bằng 0 của Playwright có thể chờ vô hạn. Khi đổi route, kiểm H1 mới trong vùng nội dung. Tên menu có thể khác H1. Biểu đồ Camera Health được phép có mốc chưa có mẫu. Xem [kiểm HTML cục bộ ngày 17/12](handoff/TCINS_001_011.md).

- [PB-054] Khởi động bộ ghi mạng trước điều hướng và đăng nhập, giữ qua các trang, ghi riêng request đã phát, WebSocket và cảnh báo mixed content. Khi test nhiều trại, dùng origin và context riêng. Gọi API cùng origin với token của từng phiên. Giữ mặc định xác thực TLS và tắt theo chuyển hướng khi kiểm phản hồi HTTP. Phân biệt OpenSSL cục bộ thiếu khả năng gửi ClientHello với alert từ máy chủ.
- [PB-058] TCUXUI_030 (mã cũ 036) dùng chuẩn GEN-14 độc lập với trang đang đo. Dùng font thực tế của Chrome để phát hiện chữ có dấu dùng font khác dù CSS giống nhau. Kiểm offline 21/12/2026 với tiêu đề trộn font và ô th khi bảng không có dữ liệu.
- [PB-055] Test sự cố hạ tầng dùng thời điểm do Dev/IT xác nhận theo từng lượt. Cặp tệp ready/confirmed báo mốc dừng, tạo event và phục hồi. Tiếp tục quan sát hạ tầng trong thời gian chờ theo sheet. Kiểm phát video bằng khung hình giải mã và thời gian tiến, ghép event với camera và thời gian trong cùng cửa sổ. Lượt TEST ngày 16/12 đã kiểm chọn nhóm; bằng chứng LAN và Edge chờ [bàn giao TCINS](handoff/TCINS_001_011.md).

## Sidebar và đường dẫn sau đăng nhập

- [PB-042] Khi đổi danh sách sidebar, rà cả chỗ cắt nhóm và chỗ chọn một màn hình theo vị trí. Dùng tên để mở đích cụ thể. Chờ User Management hiện sau khi tải quyền rồi so đủ danh sách thực tế. Phạm vi TCUXUI, TCLANG và TCINS. Chỉ tách Camera Wall sang bước riêng sau khi so đủ 12 nhãn. Lượt 08/12/2026 vẫn thấy AI Model Library ở web test, dù 12 route trong sheet mở được. 21/12/2026 · Rin chốt lại 12 mục theo ảnh, 7 chính và 5 ứng dụng. So toàn bộ danh sách, không lọc bỏ bất kỳ mục dư nào trước khi đối chiếu.
- [PB-043] Chờ đúng URL đích và dấu hiệu nội dung sau khi gửi form đăng nhập, trong cùng mốc 10 giây. TCNAV_004 và 005 quay về route đã yêu cầu, 006 hết phiên thì về trang đang mở lần cuối, 008 mở đường dẫn không tồn tại thì về Dashboard. Lượt 08/12/2026 xác nhận 004 quay về bảng camera, 005 chờ camera cho event Seed.
- [PB-056] Khi sheet giới hạn thời gian về trang đăng nhập sau khi đổi tab, bấm logout hoặc F5, lấy mốc trước thao tác và chờ URL với thời gian còn lại. Dùng bộ ghi mạng riêng cho tab cần kiểm theo PB-019. Phạm vi TCLOG_019, 024, 031. Đối chiếu sheet, compile và dry-run ngày 18/12/2026. Kiểm hành vi trên web test còn chờ.

- [PB-057] Khi thử liên tiếp nhiều biến thể đăng nhập trên cùng form, theo dõi dòng lỗi cũ và request phát từ lần submit hiện tại. Dùng thay đổi của chính dòng lỗi cho nhánh xác thực tại trình duyệt và ghép phản hồi với request của lượt hiện tại cho nhánh qua API. Phạm vi TCLOG_009, 011–014, 016. Đối chiếu Testcases ngày 18/12/2026. Hành vi lúc chạy web test còn chờ.

## Đã bỏ



GEN-07.17/18 dùng Medium và Low cho payload và giao diện. TCEVT_022 vẫn yêu cầu khóa API warningEvents.

- Dashboard 16/12/2026 · PB-036 áp dụng theo I152 mới. Kiểm HTTP 200 và lỗi API khi tải lại. Không ràng buộc tên khóa cũ khi dev chưa chốt schema theo khoảng. Kiểm mapping TC theo nghiệp vụ trước khi dùng tag.

## Edge và Navigation 16/12/2026
Dùng checkpoint mới theo lần chạy trên Edge cô lập. Không dùng xác nhận cũ hoặc chạy song song trên cùng fixture. Xem handoff/TCEDG_TCNAV_16.md.

## TCLANG 21/12/2026
Theo PB-042, chờ quyền Quản lý người dùng trước khi so 12 mục của System Admin. Với TCLANG_016, dùng cùng ngày trên trục Camera Health ở VI và EN, chỉ lấy tỷ lệ trong tooltip sau khi rê chuột.

Dashboard ngày 21/12/2026 · Chỉ giữ range hợp lệ của GET Dashboard trong NetworkRecorder, giữ nguyên path cho NAV và LOG. Dùng chartTooltip theo mốc trục để đọc cả cột 0. Tách lịch PB-012 khi đổi bộ lọc lưu theo tài khoản.

TCEVT 22/12 · EVT-DETAIL-05 giữ bằng chứng với New kể cả quá 180 ngày. Kiểm 034 bằng event đã đóng, chỉ tải file cùng origin, không chạy tác vụ dọn từ test.

### TCEVT 22/12/2026 • Review UI 06 dòng 188
Gửi cùng điều kiện lọc ở danh sách và summary, bỏ phân trang và sort. Đếm Critical gồm cả High. Low còn trong dropdown nhưng không xuất hiện trong bảng. Khi kiểm clip cần phân biệt giờ trên lớp phủ HTML với giờ ghi trong hình.

TCEDG 22/12/2026 · 13 container tách riêng 12 menu. Khi thử lỗi Overview, gỡ route trong finally, 500/403 dùng checkpoint dev và phục hồi trước kiểm 401. Xem handoff/EDGE22.md.

Edge 22/12/2026 · TCEDG_010 tách kiểm quyền theo role khỏi 12 mục System Admin. Dùng tài khoản riêng cho ba role và checkpoint PPE_PERMISSION_TEST_AUTHORIZED trước bước 6. TCEDG_018 kiểm thời hạn RAID 30 ngày. Từ bản 21:38 ngày 25/12/2026 cả 4 nhóm quyền xem được Edge Devices, checkpoint PPE_PERMISSION_TEST_AUTHORIZED không còn dùng, xem mục TCEDG 27/12/2026.

- [PB-059] Khi TC bấm nút ngôn ngữ lúc hộp thoại đang mở, kiểm lớp phủ trước. Hộp của User Management che cả sidebar nên phải đóng hộp, đổi ngôn ngữ rồi mở lại. Phạm vi TCUSER_011, 012, 025. Khảo sát DOM ngày 22/12/2026, chưa chạy trên QA.

- [PB-060] TC lỗi khi web mất kết nối giữa chừng thì báo lỗi kết nối qua `BaseTest` và `ServerCheck`. Test không tự bắt lỗi mạng. Phạm vi mọi class kế thừa `BaseTest`. TCINS dùng hai trại thì chỉ kiểm lại trại mở gần nhất, vì TCINS_011 cố ý ngắt TC1. Kiểm bằng máy chủ giả trong `ServerCheckTest` ngày 22/12/2026, chưa thử với web ngắt thật.

- [PB-061] Kiểm kết nối bằng Java `HttpClient` tới địa chỉ `http` thì đặt HTTP/1.1. Mặc định HTTP/2 gửi kèm `Upgrade: h2c`, web test không trả lời nên bị báo nhầm là mất kết nối. Phạm vi `ServerCheck`. Đo trên web test ngày 22/12/2026.

- [PB-062] TC đổi cấu hình dùng chung (thời gian, vùng, pipeline) thì đăng ký bước trả lại bằng `onTeardown` trước khi bấm Save hay Start, rồi đọc lại API để xác nhận. Pipeline đang khởi động vẫn trả "chưa chạy", nên bấm Start qua `issueStart` để teardown theo dõi hết thời gian khởi động. Khu vực đang chạy từ trước thì Blocked, không tắt hộ. Không có cách trả lại chính xác thì dừng ngay ở bước 1. Phạm vi TCVEH 006–010, 019, 023, 024, 051, 057–060, 062. Viết ngày 22/12/2026, cập nhật ngày 27/12/2026, chưa chạy trên web.

- [PB-063] Xe đã đăng ký không xóa được. Đọc whitelist trước khi chọn biển, trùng thì lấy đuôi số kế tiếp (`newPlates`), và chỉ đăng ký khi các bước trước đã đạt. Không gọi `DELETE …/whitelist/{id}` để dọn. Phạm vi TCVEH 018, 035, 037, 041, 042. Viết ngày 22/12/2026, chưa chạy trên web.

- [PB-064] Đo "trong 5 giây" từ mốc do dev xác nhận thì kiểm mọi điều kiện trong cùng một lần chờ. Tệp xác nhận đến muộn thì ghi Blocked phần đo, không kết luận Đạt. Các TC dùng chung một xe nên so cả giờ lượt trên UI. Khối không ghi giờ thì điều kiện phải còn sai trước khi phát lượt. Cách này áp cho mọi hàm đo từ mốc do người khác xác nhận: đã hết hạn trước lần nhìn trang đầu tiên thì không kết luận Fail ngay, nhìn thêm vài giây, trang đã đúng là Blocked phần đo, vẫn sai là Fail. Số hoặc tỉ lệ mong đợi trùng với số đang hiện thì Blocked trước khi gửi tín hiệu. Phạm vi TCVEH_003, 013–020, 028, TCDASH_006, 028, 029, 031, 042 (`assertConfirmedWithin`). Viết ngày 22/12/2026, mở rộng ngày 26/12/2026, chưa chạy trên web.

- [PB-069] Hồ sơ FaceID đã đăng ký không xóa được và User ID do hệ thống sinh. Ca chỉ đọc hoặc chỉ mở hộp sửa thì dùng hồ sơ test có sẵn, Full Name bắt đầu bằng "TC " và chỉ có một trên API, sai thì Blocked ngay bước 1. Ca phải tạo hồ sơ thì theo PB-144. Phạm vi TCFACE 026–030, 035, 036, 038, 040–042, 044, 045. Viết ngày 24/12/2026, sửa ngày 27/12/2026, chưa chạy trên web.

- [PB-070] Ca cần người đứng trước camera thì chờ danh sách lượt tải xong rồi mới lấy mốc, để lượt cũ hiện muộn không bị tính là lượt mới (`recentScreen`). Đo 5 giây từ mốc trong tệp confirmed (lúc người vào hình bầu dục), và mở sẵn Access Log ở tab thứ hai để thấy lượt ở hai màn hình trong cùng một lần chờ. Không dùng event MQTT giả làm bằng chứng nhận diện. Phạm vi TCFACE 009, 011, 012. Viết ngày 24/12/2026, chưa chạy trên web.

- [PB-071] Hàm đọc của page trả null ngay khi phần tử chưa có. `boundingBox` và `evaluate` của Playwright chờ hết hạn rồi báo timeout, che mất thông báo "Bước N". Dùng `PanelPage.shownBox`. Phạm vi `pages/face`. Phát hiện khi gọi page trên HTML giả ngày 24/12/2026.

- [PB-072] `innerText` trả chữ đã đổi hoa thường theo CSS. So tên cột trên trang thì bỏ qua hoa thường, so tên cột trong file tải về thì đúng từng chữ. Phạm vi TCFACE_031, 032. Phát hiện trên HTML giả ngày 24/12/2026.

- [PB-073] Ô ngày của trình duyệt trả giá trị ISO và hiện theo ngôn ngữ máy, nên không đọc được dd/mm/yyyy từ trang. Kiểm giá trị ngày bằng code, còn cách hiện thì ghi xem tay. Phạm vi TCFACE_025, 040. Viết ngày 24/12/2026, chưa chạy trên web.

- [PB-074] Kiểm "không lưu", "không ghi đè" bằng cách so toàn bộ bản ghi trên API trước và sau. Đếm bản ghi hoặc xem một trường thì có thể đạt sai. Phạm vi TCFACE_034, 035, 040, 041. Rút ra từ review ngày 24/12/2026.

- [PB-075] Hàm đọc tra theo danh sách kỳ vọng không thấy được thứ tự sai và phần tử thừa. Đọc theo DOM hoặc so vị trí trên trang. Phạm vi TCFACE_004, 022, 031. Rút ra từ review ngày 24/12/2026.

- [PB-076] Trước khi kết luận trang không có một phần tử, liệt kê các cách web có thể vẽ nó. Cách nào không đọc được từ DOM (canvas, hình có sẵn trong luồng video) thì ghi xem tay. Bảng nhiều trang thì xem hết các trang, so với tổng ở chân bảng. Phạm vi TCFACE_009, 020. Rút ra từ review ngày 24/12/2026.

- [PB-077] Trước khi tìm một chữ trong cả trang để kết luận thao tác thành công, xem trang có ghi sẵn chữ đó không (ví dụ "Accepts: users_faceid.csv"). Thu hẹp về đúng khối kết quả. Hàm dùng để khẳng định "không có" cần một bước khác trong ca chứng minh hàm đó thấy được khi có. Loại vùng ghi sẵn theo cả dòng chữ, không theo một từ như "Accepts:" vì ô khác có thể dùng lại từ đó. Sau tên file chỉ nhận dung lượng, vì câu báo lỗi cũng hay mở đầu bằng tên file. Phạm vi TCFACE_033–036, 045, 046. Rút ra từ review ngày 24/12/2026.

### TCFPZ 24/12/2026
- [PB-078] Với object-fit contain, loại viền, padding và dải trống trước khi quy đổi CSS px thành %. Đo lại sau khi đổi ảnh hoặc xoay. Kiểm số khi còn giữ chuột. ZoneGeometryTest đã kiểm ngoại tuyến hai chiều dải trống, làm tròn và đường dẫn JSON. Chưa chạy QA.
- Với TCFPZ, hộp bao không phân biệt ellipse và hình chữ nhật. Kiểm cả đường viền thực. Khi đối chiếu lượt, xét cả giờ phát sinh của API và thời điểm dòng hiện trên UI.
- QA 24/12/2026 12:15 ICT · Kiểm tra camera-state trước khi xếp lịch TCFPZ. Cả 6 camera FaceID Online đều đang chạy. 001–007, 010–012 cần pipeline dừng, 008–009 cần đang chạy. Không đổi trạng thái camera dùng chung.
- QA FaceID 24/12/2026 · Kiểm cameraActive, batchSize và danh sách cameras, đối chiếu khung xanh trước Stop. Camera riêng có thể thuộc pipeline chung. Hộp dùng object-fit cover, cursor thành grabbing khi đang kéo.

## TCFMON · 24/12/2026

Tách GET face-monitoring khỏi faceid, kể cả preview. Danh sách gần đây có tối đa 5 dòng. So ID trước và sau, giữ cả hai lượt cùng giây. Chỉ so tổng khi đủ dữ liệu và tính ngày Việt Nam. Không thử ghi trước khi có cách khôi phục bằng Admin sau đóng tab.

## TCROLE · 24/12/2026

- [PB-079] Test đổi quyền của cả nhóm thì đọc quyền trước, khác mặc định là Blocked. Đăng ký việc trả quyền trước lần lưu đầu tiên, trả bằng phiên System Admin riêng, rồi so lại mọi quyền của 4 nhóm trên API (`PermissionEditor`). Đo "trong 5 giây" từ lúc hộp quyền đóng và đọc phiên còn lại trước khi so bảng quyền, nếu không sẽ hết giờ vì chính việc so bảng. Phạm vi TCROLE_005–008, 010, 011, dùng lại được cho TCUSER_026–029. Viết ngày 24/12/2026, chưa chạy trên web.

- [PB-089] Mã 429 của `POST /api/auth/login` nghĩa là máy chủ chưa xét tài khoản. Loại 429 trước khi kiểm "bị từ chối 4xx" hoặc "đăng nhập được", kết thúc Blocked đúng bước và đặt trong `independently` để lỗi ở phần khác vẫn Fail. Phạm vi TCLOG. Kiểm trên trang giả ngày 25/12/2026, chưa gặp trên web.
- [PB-090] Tìm câu SQL hoặc stack trace trong phản hồi JSON thì kiểm cả chuỗi đã giải mã, vì xuống dòng và dấu nháy trong body gốc đã bị escape. Mẫu phải bắt và không được bắt nằm ở `LoginResponseOfflineTest`. Phạm vi TCLOG_026. Viết ngày 25/12/2026.
- [PB-080] `assertAll` của JUnit đổi Blocked thành Fail. Một TC có phần kiểm được và phần chờ fixture thì dùng `independently` của `BlockerTest`: phần lỗi vẫn báo Fail, chỉ còn phần chờ thì TC là Blocked. Phạm vi các lớp kế thừa `BlockerTest`. Viết ngày 24/12/2026.

## TCPIG · 24/12/2026

- Ghi tab, camera, mã lô, mốc giờ và tập ID trước mỗi lần Start. Khi dọn, về đúng tab và đối chiếu ID mới duy nhất. Hủy theo thứ tự ngược. Dừng thao tác ghi và kiểm tra thủ công nếu không rõ kết quả. Không xóa lịch sử.
- Chỉ nhận stopTime là JSON null cho phiên đang chạy theo hợp đồng. Trạng thái đã lưu cần trường riêng. Box tính ngày kết thúc ở Việt Nam, lịch sử lọc theo ngày bắt đầu. So AI Count với video độc lập, không làm tròn sai số.
- Quan sát History trước khi thao tác ở tab khác. So cùng lúc ID, Stop Time, Diff, Count Status, tổng và số dòng trùng trong cùng document. API có thể chứa sự kiện Low bị ẩn trên UI. Chưa kiểm trên QA.
- Khi đổi bộ dữ liệu QA bằng checkpoint, đặt yêu cầu khôi phục trong finally trước khi yêu cầu đổi. Dù lỗi giữa chừng vẫn chờ xác nhận restore-snapshot và so lại phiên. Nếu mất xác nhận nối lại camera, giữ lỗi bước trước và báo cần can thiệp. Không cho lỗi hoàn nguyên biến thành Blocked.
- Chromium với HTML giả giúp kiểm tra cách đọc giao diện khi chưa có QA. Trong XPath, tìm SVG theo local-name() để không bỏ sót phần tử do namespace. Định dạng số phải hợp lệ trước khi bỏ dấu phân cách nghìn. Chạy riêng PigMarkupTest, PigHistorySpecTest và TableFileTest, không chạy toàn bộ tests.pig khi chỉ được kiểm offline.

## TCUXUI · 25/12/2026

- [PB-091] Phép kiểm "không có" ngay sau F5 đạt ở lần đọc đầu, vì phần tử chưa kịp hiện. Chờ dữ liệu của phần đó tải xong hoặc theo dõi đủ một khoảng cố định (`EventUxUiSupport.assertStaysWithoutBadge`). Phạm vi TCUXUI_014–017, 019, 024. Rút từ review code, chưa chạy trên web.

- [PB-092] Trước khi kết luận thiếu dữ liệu (Skip, Blocked), đối chiếu API. API có dữ liệu mà giao diện không hiện thì Fail. Phạm vi TCUXUI_009, 027, dùng được cho mọi module. Rút từ review code, chưa chạy trên web.

## AI Events khi đo box · 25/12/2026

- [PB-093] Kiểm "box không tăng vì lượt này" thì không so số trước và sau, vì event của camera khác vẫn đến. Đọc danh sách event, box và tổng Resolved, False Positive khi các số đứng yên 5 giây, trước và sau lượt. Box tăng nhiều hơn số event khác vừa đến là Fail. Khi Pre-condition bảo đảm không có event khác, event ở camera hoặc Zone của khu vực từ lúc phát là của lượt, Fail dù không ghi biển số. Event ngoài khu vực hoặc box chưa cộng đủ là Blocked. TC thiếu Pre-condition đó thì đề xuất thêm trên sheet, không suy đoán event là của lượt nào. API có thể trả event Low dù web không hiện, nên lọc Low trước khi kết luận. Phạm vi TCVEH_017, 020, dùng `EventBoard`, `PassScope`. Ca so hai lần đọc cùng một số (TCDASH_003, 019, 035, 036) thì chỉ đọc lại khi hai lần đọc khác nhau hoặc dữ liệu ở API đã đổi, không đọc lại vì lệch số mong đợi, nếu không lỗi thật thành Pass. Dùng `settled`, `comparable`. Đã kiểm offline, chưa chạy trên web.

- [PB-096] Xác nhận của người quan sát phải ghi kết quả (có, không) riêng với giờ, từng thiết bị một dòng. Chỉ nhận một mốc giờ thì lần quan sát không đạt có thể ra Đạt. Nhận từ khóa có dấu lẫn không dấu, tệp sai dạng thì cảnh báo ngay để người ghi sửa. Phạm vi TCINS_008, dùng `AlarmReport`. Đã kiểm offline ngày 25/12/2026.

## TCLANG · 25/12/2026

- [PB-094] Kiểm hai nút không cùng được chọn khi bấm nhanh thì bỏ qua màu còn trong suốt. Bộ theo dõi phải báo được là đã chạy tới lần bấm cuối và đã thấy cả hai nút được chọn, nếu không ca sẽ Pass khi chưa kiểm gì. Dùng `CssColor.PairWatch`. Đã kiểm trên trang tự dựng, chưa chạy web.

- [PB-095] `EventDetailPage.waitForDetail` trả id, không trả đường dẫn. Ghép với `EventsPage.PATH` trước khi so URL.

## Chạy Gradle · 25/12/2026

- [PB-097] Không đặt biến shell tên `TMP`, `TEMP`, `TMPDIR` khi gọi Gradle. JVM lấy biến này làm thư mục tạm nên bài dùng file tạm sẽ Fail với "Failed to create default temp directory". Xác nhận bài hết lỗi bằng `--rerun`, vì lượt lấy từ cache không chạy lại test.

## TCCOMPAT · 25/12/2026

- [PB-099] Chọn engine trước launch. Khi dùng binary riêng bỏ channel mặc định. Ghi build Windows từ máy, không suy từ UA, tách giả lập và máy thật. Không gộp tổ hợp chưa chạy vào Pass.

## TCSEC · 24/12/2026

- [PB-081] Kiểm token bị sửa thì phải có bằng chứng token gốc còn dùng được trong cùng lượt, nếu không 401 có thể chỉ do phiên hết hạn. Giá trị nhóm quyền giả lấy từ token System Admin thật để đúng cách web ghi. Token bỏ chữ ký không được `ApiResult.maskSecrets` nhận ra nên không đưa vào log hay thông báo lỗi. Phạm vi TCSEC_001. Viết ngày 24/12/2026, chưa chạy trên web.
- [PB-082] Ca kiểm "phải bị từ chối" vẫn cần dọn dữ liệu, vì web lỗi có thể nhận request. Đăng ký hoàn nguyên trước khi gửi, dọn ngay khi mã trả về khác mã từ chối, rồi đọc lại API. Kiểm dạng của request hủy, trả lại và các mã cần dùng trước khi gửi, thiếu thì Blocked. Request hết giờ ở client vẫn có thể được web ghi sau đó, nên phần dọn phải theo dõi thêm một khoảng, không đọc một lần rồi kết luận. Chỉ dọn bản ghi mang dấu riêng của lượt chạy (mã lô, email), không dọn theo mã trong response vì có thể là bản ghi thật. Phạm vi TCSEC_001, 002. Viết ngày 24/12/2026.
- [PB-083] Kiểm chuỗi chèn vào tham số thì gọi sạch ngay trước lượt thử và so tập mã bản ghi, không chỉ so tổng. Ô tìm phải có dữ liệu trước khi nhập, bảng rỗng từ đầu không chứng minh được gì. Chờ response của request tìm kiếm, mạng yên 1 giây chưa đủ, và bảng phải giữ nguyên một khoảng sau response. Phạm vi TCSEC_005. Viết ngày 24/12/2026.

## Phần dùng chung · 25/12/2026

- [PB-098] TC chỉ cần một box bất kỳ thì chọn box có nhãn chốt trong TC, không chọn nhãn còn chờ dev. Khi web bỏ một nhãn, tìm nhãn đó ở mọi module, vì ca thuộc nhóm Không đổi vẫn có thể đang dùng. Phạm vi EventsPage, TCUXUI_026. Phát hiện khi bỏ box "New Events" ngày 25/12/2026, chưa chạy trên web.

## TCCAM · 26/12/2026

- [PB-115] Web không có thao tác xóa camera, trên giao diện và API. Ca thêm camera phải có sẵn thư mục nhận xác nhận trước khi thêm, cuối ca nhờ dev gỡ rồi đọc lại API theo mã và IP. Ca chỉ cần một camera để thử quyền thì dùng camera dev cung cấp, không tự thêm. Phạm vi TCCAM_016, 017, 027, TCWALL_015. Viết ngày 26/12/2026, chưa chạy web. Bổ sung 27/12/2026: thông báo khi chưa gỡ được phải nêu mã camera để dev biết gỡ camera nào.
- [PB-116] Gửi lệnh bị cấm bằng nhiều tài khoản thì lấy đủ token trước lệnh đầu, để không dừng giữa chừng vì thiếu tài khoản. So bản ghi trước và sau bằng thông tin khai báo, bỏ trạng thái tự đổi. Camera thử không được trùng camera khai báo cho ca khác. Xem thêm PB-082. Phạm vi TCCAM_013. Viết ngày 26/12/2026, chưa chạy web. Bổ sung 26/12/2026: danh sách khóa camera nằm ở `SharedCameras`. Khóa chứa nhiều camera thì tách theo dấu `|`, khóa theo tên thì so tên. Module thêm khóa camera mới thì thêm vào đó, `SharedCamerasOfflineTest` đọc `.env.example` để báo khóa bị quên.
- [PB-117] Chứng minh dịch vụ còn xử lý thì so thời điểm mới với thời điểm đọc trước đó từ cùng máy chủ, không so với đồng hồ máy chạy test. Kéo vùng thì mở lại ở tab mới để đọc vùng đã lưu, đăng ký trả vùng cũ trước khi kéo. Phạm vi TCCAM_037. Viết ngày 26/12/2026, chưa chạy web. Bổ sung 26/12/2026: đo tọa độ đỉnh sau khi ảnh trong hộp vẽ đã tải xong và đứng yên (`settled`), so vùng theo tỉ lệ của khung. Không chắc vùng cũ thì không lưu. Một khung hình mới chưa đủ chứng minh dịch vụ còn chạy, cần tăng ít nhất hai lần cách nhau vài giây.
- [PB-118] Thời gian camera tự kết nối lại do dev cung cấp ở `SF_CAMERA_RECONNECT_SECONDS`. Đọc khóa trước khi rút dây hoặc đổi IP, vì thiếu khóa sau đó thì camera nằm ở trạng thái mất kết nối. Đã rút dây thì luôn yêu cầu cắm lại, kể cả khi phần Offline lỗi. Dùng `CameraRecovery`. Phạm vi TCCAM_015, 033, TCWALL_014, 016. Viết ngày 26/12/2026, chưa chạy web. Bổ sung 26/12/2026: giờ do người thao tác ghi chỉ làm mốc đo khi API còn ở trạng thái cũ tới đúng giờ đó. Đọc API cả trong lúc chờ xác nhận, API đổi trước giờ được ghi thì Blocked. Bổ sung 27/12/2026: camera đổi trạng thái giữa hai lần đọc API, nên chỉ đo được khi giờ thao tác không muộn hơn lần cuối API còn trạng thái cũ. Đọc thêm một lần đúng lúc hết hạn. Một lần đọc lỗi thì đọc tiếp, chỉ báo lỗi khi hết hạn vẫn chưa đọc được. Hàm đọc truyền vào `verify` phải ném lỗi khi mã khác 200 hoặc thiếu camera (`cameraReached`), trả false sẽ bị tính là camera còn trạng thái cũ. Lần đọc lúc hết hạn trễ từ 1 giây thì tính theo giờ thật.
- [PB-119] Dữ liệu mẫu của bài offline cũng không viết IP hay URL, `secretScan` sẽ báo lỗi. Bài không kiểm địa chỉ thì dùng trường khác, ví dụ nhà cung cấp. Gặp ở `CameraHelperTest` ngày 26/12/2026. Bổ sung 27/12/2026: bài offline mong kết quả đạt mà code trả Blocked thì JUnit chỉ ghi Skipped và build vẫn đạt. Bọc bằng `assertDoesNotThrow`, và xem số Skip phải bằng 0.
- [PB-131] Bước trả lại không được đọc API một lần rồi quyết định, vì lệnh đang xử lý vẫn trả trạng thái cũ. Ghi lệnh cuối bằng `sending` trước khi bấm, cuối ca dùng `putBack` hoặc `restorePipeline`: chờ lệnh cuối có kết quả, khác trạng thái ban đầu mới gửi lệnh, rồi chờ API xác nhận. Không xác nhận được thì Fail để biết dữ liệu chưa về như cũ. Xem thêm PB-062. Phạm vi TCCAM_016, 017, 037. Viết ngày 26/12/2026, chưa chạy web. Bổ sung 27/12/2026: một lần đọc lỗi không được làm dừng bước trả lại. `putBack` tự đọc lại, bước nhiều thao tác trên giao diện thì bọc thêm `retryRestore`. Áp dụng thêm cho TCCAM_010.
- [PB-132] Kết luận trang không có một nút nào đó thì phải chờ quyền tải xong: mạng yên, mọi request `/api/` đã có trả lời, rồi theo dõi thêm 2 giây. Request còn treo thì Blocked, không Pass. Dùng `assertNoDeleteControls`. Xem thêm PB-042, PB-091. Phạm vi TCCAM_013, 016, 017. Viết ngày 26/12/2026, chưa chạy web.

## TCNAV · 25/12/2026

- [PB-100] Kiểm "trang không có nút xóa" thì chờ bảng có dòng và request tải trang chạy xong rồi mới đọc, dùng `DeleteControlsPage` cho cả icon, nút, liên kết và lựa chọn trong danh sách. Hàm đọc phải có bài offline chứng minh thấy được từng loại, và chỉ trả loại điều khiển để thông báo lỗi không in dữ liệu của dòng. Phạm vi TCNAV_013, dùng được cho mọi module. Đã kiểm offline, chưa chạy web.
- [PB-101] Ca gửi DELETE để kiểm API từ chối thì dùng `RefusedDeletes` (`tests/support`). Mã 404 cũng xuất hiện khi đường dẫn gõ sai hoặc đảo loại, nên trước lệnh đầu tiên phải GET để chứng minh đường dẫn dẫn tới đúng bản ghi thử, so cả trường chứa mã lẫn giá trị riêng vì event có nhắc mã camera và hai loại có thể trùng mã số. Kiểm mọi khóa cấu hình, kể cả khóa chứa mã mong đợi, trước khi gửi. Dừng ở mã đầu tiên ngoài 403, 404, 405, rồi vẫn đọc lại giao diện và API. Xem thêm PB-082. Phạm vi TCNAV_013, TCCAM_013, 016, 017, TCROLE_002. Bằng chứng: review 26/12/2026 cho thấy đường dẫn sai làm ca Pass, bài offline với server giả giữ lại các trường hợp này. Bổ sung 26/12/2026: `prepare` tự chặn khi máy đích khác `SF_CAM_QA_ORIGIN` hoặc `SF_URL` và khi hai loại chung đường dẫn. Dòng có trường `id` khác bản ghi thử không phải bằng chứng.
- [PB-102] Khi tiêu đề hộp nằm trong Expected thì mở `ConfirmDialogPage()` không truyền tiêu đề và so tiêu đề ở bước riêng. Truyền tiêu đề thì sai chữ bị báo thành "hộp không mở". Kiểm "bấm ngoài không đóng hộp" cần theo dõi khoảng 1 giây, vì hộp đang đóng vẫn còn hiện trong lúc chạy hiệu ứng. Phạm vi TCNAV_012. Viết ngày 25/12/2026, chưa chạy web.

## TCDASH · 26/12/2026

- [PB-110] Cột có giá trị 0 của Recharts vẫn có lớp `.recharts-bar-rectangle` nhưng không có `path.recharts-rectangle`. Đếm số cột thì đếm lớp, đo chiều cao mới đọc path. Phạm vi DashboardPage, TCDASH_027. Kiểm bằng DashboardMarkupTest trên tài liệu giả lập ngày 26/12/2026, chưa chạy trên web.
- [PB-111] Biểu đồ trống khác biểu đồ toàn số 0. Kiểm "chưa có dữ liệu" phải nhận ra 3 trạng thái: không vẽ gì, vẽ đường ở 0, hiện "NaN%". Mốc không có lượt phải trống, không nhận 0%. Phạm vi TCDASH_029, 034.
- [PB-112] Số liệu biểu đồ có tên trường do dev cung cấp thì khai một khóa dạng đường dẫn mảng|trường mốc|trường số liệu, tìm theo ngày hoặc tháng của mốc. Hai phần tử cùng khớp một mốc thì trả null, không lấy phần tử đầu. Phạm vi DashboardSpec.SeriesFields, SF_DASH_*_SERIES.
- [PB-113] TC đo thời gian cập nhật ở tab khác thì lấy mốc ngay trước khi bấm xác nhận, rồi mới chuyển tab. Lấy mốc sau khi chuyển tab làm giới hạn 5 giây dài thêm. Phạm vi TCDASH_039.
- [PB-114] Kiểm giới hạn "tối đa 50 dòng mới nhất" thì cho ts của từng event cách nhau 1 giây, nếu không thứ tự giữa các event cùng giây không xác định và ca Fail sai. Phạm vi TCDASH_038.
- [PB-130] Kiểm số kết nối SSE thì đếm kết nối đang mở, không đếm số lần mở: server ngắt rồi trình duyệt nối lại là hai lần mở nhưng chỉ có một kết nối. Kết nối mở lúc tải trang không gửi lại request, nên không đếm từ bản ghi bị `clearNetwork()` xóa. Dùng `openStreams()` của `BaseTest`. Phạm vi TCDASH_032. Đã kiểm offline ngày 27/12/2026, chưa chạy trên web.

## TCCPB · 26/12/2026

- [PB-120] Chờ lâu trong lúc máy chủ có thể đang khởi động lại thì dùng `BasePage.poll` của gói `playback`, tự dừng ở hạn. `BasePage.waitUntil` hết giờ sẽ gọi `ServerCheck` và báo mất kết nối, làm ca dừng trước khi kiểm được web có mở lại không. Phạm vi TCCPB_014, dùng được cho ca khởi động lại máy Edge. Viết ngày 26/12/2026, chưa chạy web. Bổ sung 26/12/2026: đo thời gian mở lại thì nhớ giờ của lần đầu máy chủ không trả lời (`ServerWatch`). Giờ khởi động lại được ghi muộn hơn lúc đó thì Blocked, cùng cách với PB-118. Bản ghi dừng sớm hơn giờ được ghi cũng là dấu hiệu giờ ghi muộn. Hạn bằng 0 của Playwright là không có hạn, bài offline truyền 0 sẽ treo. Bổ sung 27/12/2026: đồng hồ của người thao tác nhanh vài giây thì không cần làm lại. Giờ ghi muộn hơn dấu hiệu của thao tác không quá 30 giây thì đo từ giờ ghi trừ 30 giây bằng `ActionTime.of` trong `tests/support`, muộn hơn nữa mới Blocked. Không áp dụng khi dấu hiệu chính là kết quả đang đo, như camera Online sau khi cắm dây. Phạm vi thêm TCEDG.
- [PB-121] Gửi cặp request bật, tắt để kiểm API từ chối thì gửi chiều không gây hại trước (bật), dừng ở request đầu tiên không bị từ chối đúng mã, và chỉ gửi lệnh trả lại khi chiều gây hại có thể đã được nhận. Lấy đủ token và kiểm đủ khóa trước request đầu tiên, xem thêm PB-116. Phạm vi TCCPB_012. Viết ngày 26/12/2026, chưa chạy web. Bổ sung 26/12/2026: chỉ 403, 404, 405 chứng tỏ lệnh bị từ chối. 408, 409 và 5xx có thể trả về sau khi máy chủ đã nhận lệnh, nên vẫn gửi lệnh trả lại. Trả lại ngay trong `finally`, giữ teardown để thử lần nữa. Ca gửi lệnh loại này cần một khóa đồng ý riêng, thiếu khóa thì Blocked trước request đầu tiên. Dùng `RecordingRequests`. Bổ sung 27/12/2026: request bật được nhận cũng phải nhắc kiểm camera, vì hai request có thể bị điền ngược trong cấu hình. Ghi log trước lệnh gây hại để biết phải kiểm gì khi tiến trình bị dừng giữa chừng.
- [PB-122] Bước trả lại môi trường do người làm thì chạy trong thân ca bằng `runThenRestore`, không đặt vào `onTeardown`. Teardown gom bằng `assertAll` nên thiếu xác nhận sẽ thành Fail thay vì Blocked. Lỗi thật của các bước trước vẫn được báo trước. Phạm vi TCCPB_013, 015. Đọc từ code ngày 26/12/2026. Bổ sung 26/12/2026: dev đổi dữ liệu trước khi chạy thì cả phần đăng nhập và mở trang cũng nằm trong `runThenRestore`. Thiếu thư mục trao đổi nên không gửi được yêu cầu trả lại thì ghi việc cần trả vào thông báo Blocked. Bổ sung 27/12/2026: tệp hoặc bản ghi phải còn sau khi dọn dữ liệu thì kiểm tuổi của nó trước khi yêu cầu dọn, tính cả thời gian dọn. Dùng `RetainedFile`. Phạm vi TCCPB_013.
- [PB-123] Tìm điều khiển theo chữ trên trang (ghi hình, tải xuống) thì viết bài offline cho từng cách dựng nhãn. Bài offline ngày 26/12/2026 đã chỉ ra hàm bỏ sót nhãn nằm ở thẻ cha, nút chỉ có `title`, và nhận nhầm tên lựa chọn trong `select` là nhãn của ô. Ô của Dòng thời gian có chữ "Recorded" nên phải loại theo dạng khung giờ. Dùng `RecordingControlsPage`. Phạm vi TCCPB_012. Bổ sung 26/12/2026: kết luận không có một nút thì so đúng tập nút đang hiện của vùng đó, vì tìm theo icon hoặc chữ chỉ bắt được dạng đã biết. Nút thừa có dấu hiệu tải thì Fail, nút không rõ dùng làm gì thì Blocked kèm mô tả. Dùng `CameraPlaybackPage.downloadControls`. Phạm vi thêm TCCPB_006. Xem thêm PB-132. Bổ sung 27/12/2026: so mẫu với từng nhãn của nút trước khi ghép, vì nút có cả chữ và `aria-label` cho ra chuỗi lặp. Bài offline nên gọi cả hàm bấm, rê, đọc phần tử theo tên: regex sai kiểu PB-006 trong `slotButton` nằm từ 07/12/2026 mà không lượt chạy nào thấy, vì các lượt đó dừng trước khi tới ô.
- [PB-124] Truyền số vào `evaluate` của Playwright Java thì đổi `Long` sang `Double` hoặc `Int`. `Long` báo "Unsupported type of argument" lúc chạy, compile không thấy. Cần tệp video cho bài offline thì quay canvas bằng `MediaRecorder` ngay trong trang, không chép tệp vào repo. Gặp ở `CameraPlaybackPage.opensVideoFile` ngày 26/12/2026. Bổ sung 27/12/2026: `Response.headerValues` trả null khi response không có header đó, Kotlin không báo lúc compile. Lỗi ném trong handler `onResponse` hiện ra ở lệnh Playwright kế tiếp. Thêm `.orEmpty()`. Gặp ở `NetworkRecorder` với 401 thiếu `WWW-Authenticate`.

## TCEVT · 25/12/2026

- [PB-105] Box đếm theo ngày thì khóa ngày Việt Nam ở đầu ca, qua 00:00 là Blocked. Khi chưa biết tham số lọc ngày của API, đếm trên toàn danh sách theo giờ phát hiện rồi tính công thức, không đoán tên tham số. Tỷ lệ một chữ số thập phân có thể trùng trước và sau thao tác: vẫn so giá trị, chỉ phần "box đổi" là Blocked. Số cuối cũng có thể trùng số box đang hiện từ đầu ca, nên trước thao tác cuối phải thấy box đang đúng số của lúc đó, nếu không box đứng yên vẫn đạt. Cách này dùng cho mọi giá trị chờ cập nhật tự động, kể cả Status của dòng ở tab khác. Phạm vi TCEVT_003, 004, 013, 016, 029, dùng `closedToday`, `watchRate`, `rateMoves`. Đã kiểm offline phần so box ngày 26/12/2026, chưa chạy trên web.
- [PB-106] Loa, đèn cần kiểm cả lúc tắt và số lần bật thì người quan sát ghi từng khoảng bật và tắt của mỗi thiết bị, không chỉ giờ bật. So với mốc của test đã bỏ phần lẻ của giây, vì giờ ghi tay chỉ tới giây. Đọc xong kết quả lượt trước mới phát lượt sau, thiết bị bật từ trước lượt là Blocked. Lúc tắt phải có hạn muộn nhất sau thao tác, nếu không thiết bị tự tắt vì lý do khác vẫn đạt. Khoảng cần đo ngắn vài giây như loa thì tệp thiếu phần mười giây không được nhận. Phạm vi TCEVT_032, 033, 036, 037, dùng `AlarmLog`. Bổ sung cho PB-096. Đã kiểm offline ngày 26/12/2026.
- [PB-107] Kiểm lưu không thành công thì chặn mọi request khác GET của bản ghi và xác nhận có request bị chặn, nếu không ca vẫn đạt khi nút không làm gì. Theo dõi đủ 5 giây rồi mới đọc trạng thái, vì web có thể đổi trước rồi hoàn lại. Chữ thành công và chữ lỗi của lần lưu trước phải biến mất trước lần lưu sau thì mới tính là web báo cho lần này. Phạm vi TCEVT_038, dùng `EventDetailPage.setSavesBlocked`, `observeSave`. Đã kiểm offline ngày 26/12/2026.
- [PB-108] Tách phần chung từ hàm có sẵn của page object thì không thêm kiểm `isVisible` vào đường cũ. `evaluate` đang tự chờ phần tử, thêm kiểm này làm hàm trả null ngay và ca khác lỗi chập chờn. Đặt kiểm ở hàm mới. Phạm vi chung, gặp ở `BellPanel.dotColor`. Phát hiện khi tự rà diff ngày 25/12/2026.
- [PB-109] Kiểm "không có nút X" thì so danh sách nút trước và sau khi điều kiện xảy ra, có nút mới là Fail. Tìm theo từ khóa chỉ là lớp phụ vì nút mang tên khác sẽ lọt. Chờ API yên trước khi đọc, bỏ số và mã bản ghi khỏi tên nút, nút chỉ có icon cũng phải vào danh sách. Nút có ngày giờ là dòng dữ liệu, không xét từ khóa vì mô tả có thể trùng, trừ nút có mã của bản ghi vừa tạo: bỏ mã rồi xét chữ còn lại. Nút đóng của thông báo nổi thì bấm rồi theo dõi hậu quả, tên nút không đủ để kết luận. Phạm vi TCEVT_033, dùng `EventsPage.controls`, `alarmControls`, `closeNotices`. Đã kiểm offline ngày 26/12/2026.

## TCUSER · 26/12/2026

- [PB-125] Bản ghi test tạo ra mà web không xóa được thì đăng ký dấu nhận biết trước khi bấm tạo, chỉ tạo đúng số TC yêu cầu, và cuối ca nhờ dev gỡ. Dấu nhận biết gồm cả giá trị mà web lỡ nhận nhầm, ví dụ họ tên khi email là dữ liệu sai. Ca dừng giữa chừng vẫn phải báo danh sách cần gỡ. `RunId` chung cho cả lượt chạy nên nhiều ca cùng mẫu email sẽ trùng nhau, dùng mã riêng từng ca. Phạm vi TCUSER_006, 013–016, 018, 020, 021, dùng `AccountTestSupport`. Viết ngày 26/12/2026, chưa chạy web.
- [PB-126] Thử lần lượt dữ liệu sai trên form tạo thì kiểm ô có giữ đủ ký tự trước khi bấm. Ô có `maxlength=32` cắt mật khẩu 33 ký tự thành mật khẩu đúng quy tắc và web tạo bản ghi thật. Web lỡ nhận một giá trị thì dừng, không thử các giá trị sau, kể cả ở phần kiểm chữ VI phía sau (`WrongDataAttempts`). Điền mật khẩu thì thay lỗi của Playwright, vì log của `fill` có nguyên giá trị. Thông báo lỗi nêu lý do sai, không nêu mật khẩu. Phạm vi TCUSER_013–015. Đã kiểm việc cắt ký tự bằng bài offline, chưa chạy web.
- [PB-127] Kiểm "phải đổi mật khẩu khởi tạo" thì chờ hết giờ mở trang rồi mới kết luận chưa vào web, vì sidebar tải chậm trông giống màn đổi mật khẩu. Vào thẳng web là Fail, màn lạ là Blocked. Các bước sau không cần màn này thì vẫn chạy tiếp. Phạm vi TCUSER_006, 016, 018, cùng cách với TCLOG_033. Viết ngày 26/12/2026, chưa chạy web.
- [PB-128] Request ngoài DELETE mà API phải từ chối (khóa tài khoản) cũng có thể ra 404 vì gõ sai đường dẫn. Chỉ gửi khi đường dẫn trùng hoặc nằm dưới đường dẫn đã chứng minh bằng `RefusedDeletes.prepare`, và gửi sau khi lệnh xóa đã bị từ chối. Dừng ở mã đầu tiên ngoài 403, 404, 405. Tài khoản đích phải khác mọi khóa `SF_*_USER` đã khai (`dedicatedOperator`), không chỉ 4 nhóm chính. Xem thêm PB-101. Phạm vi TCUSER_008, 013, 019. Viết ngày 26/12/2026, chưa chạy web.
- [PB-129] Bảng quyền có thể gộp nhiều chức năng vào một dòng, nên khai tên dòng và khóa API theo thứ tự 11 chức năng của TC, dùng chung dòng thì lặp tên. Trước lần lưu quyền đầu tiên, đọc toàn bộ ma trận làm mốc, đăng ký trả quyền và mở sẵn phiên trả quyền. Request tạo dữ liệu bằng tài khoản vừa bị tắt quyền chỉ gửi sau khi API báo quyền đã tắt. Kiểm nút bị khóa sau F5 thì chờ trang tải xong và theo dõi nút giữ khóa rồi mới bấm (`assertAddCameraLocked`), vì nút cũng khóa tạm khi trang còn chờ quyền. Bổ sung cho PB-079. Phạm vi TCUSER_024–029, dùng `PermissionMatrix`. Viết ngày 26/12/2026, chưa chạy web.

## TCFACE · 27/12/2026

- [PB-143] Bảng nhật ký không còn ô lọc thì tìm lượt bằng cách đọc từng trang. Chỉ kết luận không có lượt khi đã đọc đủ tổng ở chân bảng hoặc đã qua khoảng giờ cần tìm, đọc dở là Blocked. Phạm vi TCFACE_010, 015, 018, 020, 021, 045, dùng `FaceLogWalk`. Kiểm bằng HTML giả ngày 26/12/2026, chưa chạy web.
- [PB-144] Bản ghi không xóa được mà mã do hệ thống sinh thì nhận theo tên có mã chạy. Ghi tên vào danh sách cần gỡ trước khi bấm lưu, và chỉ bỏ tên ra khi số bản ghi trên API không đổi trong 5 giây. Hộp sửa có thể đổi tên nên phần trả lại phải tìm theo mã đã đọc lúc đầu. Phạm vi TCFACE_025–030, 035, 036, 041, 042, 044, 045. Xem thêm PB-125. Viết ngày 26/12/2026, chưa chạy web.
- [PB-145] Thử lần lượt nhiều ảnh bị từ chối thì chờ lý do khác lý do của ảnh trước, nếu không chữ cũ còn trên màn hình được tính cho ảnh mới. Phạm vi TCFACE_028. Kiểm phần đọc lý do bằng HTML giả ngày 26/12/2026, chưa chạy web.
- [PB-146] Tên trường khai sai trong cấu hình đọc ra cũng là trống, nên bước "trường phải để trống" có thể đạt sai. Chỉ kết luận trống khi có ít nhất một bản ghi trong API mang trường đó, không thì Blocked. Trước khi ghi lên chỗ được coi là trống, đọc thử một bản ghi chắc chắn có dữ liệu bằng cùng tên trường (vùng đặt mặt ở TCFACE_046, `FaceZones.requireReadable`). Phạm vi TCFACE_027, 041, 046, dùng `SavedProfiles.absentFields`. Phát hiện khi tự rà ngày 27/12/2026.
- [PB-147] Hồ sơ test tạo từ mặt người thật mà còn Active thì ca qua cổng sau nhận người đó theo hồ sơ thừa. Khóa hồ sơ ở phần dọn cuối ca, chưa khóa được thì nhờ dev gỡ trước lượt sau. Danh sách cần khóa lấy từ API theo tên có mã chạy, không lấy từ các dòng đang hiện sau khi tìm: lượt tìm lỗi hoặc chậm thì bảng còn dòng của người thật và ca khóa nhầm họ mà vẫn Pass. Trước khi bấm, bảng phải còn đúng một dòng tên đó, nút lấy theo dòng còn ghi đúng mã và tên. Khóa xong đọc lại API, còn sót thì ca Fail và nêu tên. Phạm vi TCFACE_025–030, 035, 036, 041, 045 và mọi thao tác ghi hàng loạt, dùng `LeftoverProfiles`. Kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-148] File thử vượt giới hạn dung lượng thì ghi dần ra thư mục tạm và chọn bằng `setInputFiles`, không đọc cả file vào bộ nhớ và không kéo thả. Phạm vi TCFACE_033, dùng `SampleFiles.largeZip`. Kiểm offline ngày 26/12/2026.
- [PB-149] Kiểm nhãn trạng thái theo ngày thì tìm bản ghi bằng ngày rồi mới so nhãn. Tìm bằng chính nhãn cần kiểm thì web không đổi nhãn lại ra Blocked thay vì Fail. Phạm vi TCFACE_038. Viết ngày 27/12/2026, chưa chạy web.

## TCFPZ · 27/12/2026

- [PB-174] TC ghi "camera đã lưu vùng" (hoặc bản ghi đã có dữ liệu) thì đọc API ở bước 1, trống thì Blocked, không tạo thay. Trống cũng có thể do khai sai tên trường: đọc thử bản ghi khác bằng cùng tên trường để nêu đúng lý do. Đã đọc được ở đầu ca mà bước sau mất thì là Fail. Phạm vi TCFPZ_001–010, dùng `FaceZones.requireSaved`, bổ sung cho PB-146. Kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-175] Ca lưu đè cấu hình của camera thật: đọc giá trị cũ, đủ cờ, đủ khóa rồi mới ghi, đánh dấu "đã gửi" ngay trước lệnh lưu. Cuối ca chờ lệnh đó có kết quả, trả giá trị cũ, đọc lại API, không được thì Fail nêu camera và giá trị cần đặt lại. Ưu tiên trả qua API vì kéo chuột lệch tới 1 px. Kéo nhiều lần thì tính lại từ số đang hiện sau mỗi lần. Phạm vi TCFPZ_007, 008, 010, dùng `ZoneReturn`, `restoreState`. Kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-176] Chờ một phần tử mất đi thì chỉ hỏi `isVisible` bằng một lệnh. Hàm đọc chữ rồi đọc màu mà phần tử mất giữa chừng thì lệnh sau chờ hết giờ, `waitUntil` hiểu là hết giờ và trả false dù trang đúng. Phạm vi TCFACE_008, 046, TCFPZ_008, dùng `FaceVerificationPage.showsRunning`. `RunningFrameOfflineTest` dựng lại được cả hai cách ngày 27/12/2026.
- [PB-177] Đọc danh sách nhiều trang mà API không có trường tổng thì đọc tới khi gặp trang trống: trang ngắn hơn giới hạn có thể là API trả thiếu. Dùng danh sách để dọn dữ liệu thì tên không thấy mà chưa chứng minh được là đã đọc đủ phải báo Fail, không bỏ qua. Phạm vi phần khóa hồ sơ cuối ca của TCFACE, dùng `readProfiles`. Kiểm offline ngày 27/12/2026.
- [PB-178] Hộp vừa mở có thể hiện ảnh trước, giá trị đang lưu về sau. Chờ request đọc xong và số trong hộp đứng yên rồi mới đọc hoặc kéo, nếu không thao tác bị giá trị tải muộn ghi đè. Phạm vi TCFPZ_001–008, dùng `settled`. Rút ra từ review TCFMON ngày 27/12/2026, chưa chạy web.

## TCEDG · 27/12/2026

- [PB-138] Đo thời gian từ một thao tác do người làm thì đọc API mỗi giây và nhìn web trong lúc chờ tệp xác nhận. Trạng thái đổi trước giờ đã ghi thì lấy lúc đổi làm mốc. Quá hạn là Fail, trong hạn mà giờ ghi muộn thì phần đo là Blocked, các bước khác vẫn kiểm. Chờ có tệp rồi mới nhìn web thì ca Fail oan khi tệp tới sau hạn, hoặc đạt oan khi giờ ghi muộn. Giờ ghi theo máy Edge còn API và web theo máy test, nên đo độ lệch hai đồng hồ trước lần nhờ đầu tiên rồi mới so (`ClockOffset`). Thông báo lỗi nêu đủ giờ ghi, giờ API đổi, giờ web đổi. `BasePage.waitUntil` dừng sớm khi một lượt đọc bên trong chờ phần tử tới hết giờ, nên vòng chờ dài dùng `waitThrough` và đọc dòng bằng hàm không chờ (`rowOrNull`), nếu không web mất dòng lại thành Blocked. Phạm vi EdgeOperator, TCEDG_008, 009, 012, 013, 015, 017, 020. Kiểm bằng EdgeOperatorTest, EdgeClockTest, chưa chạy web.
- [PB-139] Ca nhờ người thao tác đổi máy thật thì đăng ký việc trả lại trước lần đổi đầu tiên. Đọc API một lần trước khi đăng ký, vì việc đăng ký sau chạy trước và có thể đóng kết nối trước lúc cần đọc. Dịch vụ đang tự lên thì chờ hết hạn rồi mới nhờ. Yêu cầu hết giờ chờ thì ghi thêm tệp báo hủy, nếu không người thao tác có thể dừng dịch vụ sau khi ca đã xong. Không đọc được trạng thái lúc kết thúc thì coi như chưa trả lại. Không dựa vào mỗi trạng thái trong API đang được kiểm: máy đã bị đổi thì chỉ bỏ qua việc nhờ khi API báo đang chạy và `startedAt` khác lần chạy trước (`ServiceKeeper`). Đánh dấu yêu cầu đang treo trước khi chờ, vì vòng chờ có thể dừng do mất kết nối. Phạm vi EdgeScenario.restoreByOperator, keepPpeRunning.
- [PB-140] Event do hệ thống tự sinh không gắn được mã lượt chạy. Ghi lại các mã event có sẵn trước sự cố, sau đó nhận event mới theo tên và giờ. Kết luận "không sinh thêm" chỉ khi danh sách trả về còn lùi tới một event có sẵn hoặc chưa đầy giới hạn. Đếm mọi mức, không chỉ mức TC mong đợi. Phạm vi TCEDG_017, 020, EdgeAlerts, TCWALL_014, 016. TCWALL nhận event chỉ theo mã, không lọc giờ, vì camera chỉ dùng cho ca đó.
- [PB-141] Kiểm tài khoản chỉ xem không mở được hộp xác nhận thì bấm chuột theo tọa độ vào mọi nút và icon của dòng. Icon có thể ẩn, có `disabled`, chỉ có `aria-disabled` hoặc chỉ mờ đi mà vẫn bấm được. `click()` của Playwright chờ nút bật nên hết giờ không chứng minh được gì. Chờ trang tải xong trước, và kiểm dòng có hiện. Cuộn nút vào giữa màn hình rồi mới lấy tọa độ, vì dòng nằm ngoài vùng nhìn thấy thì cú bấm rơi ra ngoài. Phạm vi EdgeServicesPage.rowActionOpensConfirmation, TCEDG_010.
- [PB-142] API từ chối lệnh khởi động lại thì ngoài mã 403 còn theo dõi thời điểm bắt đầu của dịch vụ ít nhất 20 giây, vì docker chờ tiến trình cũ dừng tối đa 10 giây. Lượt đọc hỏng trong lúc theo dõi không tính là đã đổi, lượt đọc cuối phải đọc được và trùng giá trị đầu. Chưa đọc được trạng thái trước thì không gửi request. Request không bị từ chối bằng 4xx thì coi như dịch vụ đã bị đổi và phải chờ lần chạy mới. Phạm vi ServiceKeeper.sendRefused, TCEDG_010 bước 7, TCEDG_015 bước 2, 3.

## TCROLE · 26/12/2026

- [PB-133] Đổi quyền nhóm trên giao diện thì dùng `BlockerTest.permissionEditor`, không viết lại phần trả quyền. Công tắc và mức quản lý người dùng được trả theo vị trí, vì ca đổi quyền ở chế độ VI để đọc chữ của TC còn phiên trả quyền ở EN. Chờ lần lưu cuối ghi xong rồi mới so: hộp đóng trước khi máy chủ ghi xong thì đọc ngay vẫn thấy quyền đúng. Nhóm mà ca không mở bị lệch thì chỉ báo từng ô, không tự sửa. Bổ sung cho PB-079, PB-129. Phạm vi TCROLE_005–011, TCUSER_026–029. Đã kiểm offline ngày 26/12/2026, chưa chạy web.
- [PB-134] Trước khi kết luận "không có nút" hoặc "nút khóa" sau F5, gọi `assertPageSettled`: trang còn chờ quyền cũng chưa hiện hoặc đang khóa nút. TC chỉ ghi "bấm không mở hộp" thì không đòi thêm dấu hiệu khóa (`assertAddCameraOpensNothing`), và hộp nào mở ra cũng là lỗi, không chỉ hộp có tiêu đề đã biết. Phạm vi TCROLE_005–008, 010–012, TCUSER_028. Đã kiểm offline ngày 26/12/2026.
- [PB-135] Request tạo bản ghi phải bị từ chối: chỉ mã 4xx mới chắc là chưa tạo, 5xx, 3xx hoặc mất kết nối thì coi như đã tạo và không gửi request tạo nào sau đó (`mayHaveCreated`, `WrongDataAttempts`). Dựng đủ request, token, khóa của mọi bước rồi mới gửi request đầu tiên. Request giống nhau gửi lại ở bước sau thì chỉ gửi khi lần trước đã chắc bị từ chối. Bổ sung cho PB-125, PB-126. Phạm vi TCROLE_004, 009. Viết ngày 26/12/2026, chưa chạy web.
- [PB-136] Ca vừa đổi tên vừa thử lệnh xóa trên cùng một bản ghi thì gọi `RefusedDeletes.prepare` trước lần đổi tên đầu tiên, vì tên là dấu nhận biết để chứng minh đường dẫn, rồi mới `sendAll` ở đúng bước của TC. Phạm vi TCROLE_002. Viết ngày 26/12/2026, chưa chạy web.
- [PB-137] Kiểm nút bật pipeline đang khóa thì bấm rồi theo dõi hết thời gian khởi động tối đa: pipeline đang khởi động vẫn trả "chưa chạy" nên theo dõi ngắn hơn sẽ đạt sai. Đăng ký tắt pipeline trước lần bấm. Phạm vi TCROLE_008, cùng cách với TCFACE. Viết ngày 26/12/2026, chưa chạy web.

### PB-187 · Bằng chứng ảnh và clip

Kiểm ảnh bằng complete và naturalWidth. Với clip, kiểm thời gian phát tiến lên. Không suy ra clip chạy được từ nút phát. Đọc loại bằng chứng từ đúng ID trước và chờ đủ từng loại, vì ảnh và clip có thể xuất hiện ở hai thời điểm khác nhau.

### PB-188 · Thời hạn từng camera

Đo từ lúc mở từng ô. Một ô chậm phải bị phát hiện ngay cả khi các ô khác nhanh.

### PB-189 · Hai bộ thời gian

Giữ riêng ID và loại thời gian của từng đợt. P95 của 100 số là số thứ 95 sau sắp tăng. Kiểm cả 5 và 6 mẫu chậm. Đối chiếu toàn bộ ID xử lý với cửa sổ 72 giờ, loại event và đợt pipeline. Đo từng tệp độc lập để thiếu một tệp không che P95 vượt ngưỡng ở tệp khác.

### PB-190 · Nghiệm thu theo cặp

Dùng SF_ACCEPTANCE_PAIR chọn 1 hoặc 2, kiểm ID khác nhau và giữ cùng quy ước cho Dashboard và Playback.

### PB-191 · Chọn đúng tài khoản

Kiểm chưa có email trước khi tạo, sau đó ghép ID và email. Ngay lúc bấm phải có đúng một dòng khớp email phân biệt hoa thường.

### PB-192 · Hộp xác nhận

So toàn bộ chữ đã thay {email} và đúng nút. Sai đối tượng thì hủy và giữ lỗi gốc.

### PB-193 · Dọn khi lỗi

Dùng lại luồng xóa thông thường. Dọn thành công không thay đổi kết quả bước xóa đã lỗi. Trước mỗi lệnh xóa tài khoản qua API, đọc chi tiết ngay tại đường dẫn đích và đối chiếu ID, email, nhóm. Khi bước xác minh trước bị chặn, không gửi lệnh tiếp theo dù các khối chạy độc lập. Chỉ báo dev bản ghi còn lại hoặc chưa xác minh được.

### PB-194 · Quyền xóa tài khoản

Quyền thứ 12 tách khỏi mức thêm và sửa. So đủ bốn nhóm bằng khóa API và nhãn ở cả hai ngôn ngữ.

### PB-195 · Tài khoản quản trị thử

Chỉ dùng cặp riêng đã xác nhận. Đối chiếu mọi định danh với tài khoản cấu hình, kiểm nhóm, ID duy nhất và chủ phiên trước khi thử.

### PB-196 · Đăng nhập lần đầu

Thiếu sidebar chưa đủ để kết luận web yêu cầu đổi mật khẩu. Kiểm tiêu đề và ô mật khẩu, loại màn trắng và trang lỗi. Sau khi lưu phải thấy sidebar. Khi kiểm đặt lại mật khẩu, dùng mật khẩu có hiệu lực ngay trước lúc đặt lại.

### PB-197 · Cắm dây và Online

t2 là lúc cắm dây. Camera có thể ghi lại trước lần API báo Online. Kiểm khoảng mất ghi và hạn có lại bản ghi bằng hai mốc riêng.

### PB-198 · Sai số giờ rút dây

Khi nhãn chỉ hiện phút và đồng hồ người thao tác có thể nhanh, trừ cả hai sai số ở đầu khoảng trước khi mất ghi.

### PB-199 · Không có mẫu API

Không đồng nhất mất phản hồi với camera Offline. Lấy thêm mẫu kiểm chứng khi cần và giữ nguyên hạn kết nối ban đầu.

### PB-200 · Phân biệt xác thực và luồng

Giữ mật khẩu đúng khi làm sai URL. Kiểm riêng kết quả xác thực, lỗi luồng và thuộc tính disabled, không bấm thử nút tạo.

### PB-201 · Nhãn Unknown

So chữ ở nhận dạng gần đây, thêm nền và viền ở Access Log. Giữ chuẩn màu riêng cho Approved và Denied. Lý do Unknown lấy theo từng kịch bản đã xác nhận.

### PB-202 · Thử lại khi đếm

Chỉ so số đếm sau khi các kiểm tra độc lập đã qua. Dùng mã lô riêng, ghi số lần và lấy lại ba tổng trước từng lượt. Không bắt lỗi giao diện hoặc API để chạy lại. So Difference, trạng thái và tổng theo số thực tế ngay cả khi khác mẫu.

### PB-203 · Đo hình theo mốc đã chốt ngày 29/12

TCINS_010 lấy khung đầu khi mở Camera Wall. Ghép mã CP, webId và mã khung gửi với mã khung hiển thị tại từng trại. TCDASH_042, TCCPB_014 dùng một hạn hai phút cho cả API và hình từ lúc có mạng. Dashboard tính riêng năm giây sau khi API Online. TCCAM_037 phải đọc lại vùng đã khôi phục trước GET bước 5, vẫn giữ thao tác dự phòng cuối ca. Offline 69/69 đạt trên nhánh cap-nhat-tc-2812.

PB-203, bổ sung sau R1. Ghi lại mẫu theo giờ đọc suốt lúc chờ xác nhận, rồi bỏ mẫu trước mốc khôi phục. Hai vị trí phát giống nhau sau hạn chưa đủ kết luận video mất hình. Phân biệt trường hợp này với tile vẫn Offline ở hạn.
- [PB-179] TCPERF_002, 005 và 009. SharedCamerasOfflineTest kiểm cả tên khóa mới trong `.env.example`. Khi camera dùng chung đã có khóa được bảo vệ, tham chiếu tên khóa trong SharedCameras và lấy đúng một ID. Với danh sách camera sau khởi động lại, truy vấn theo service và ghép trạng thái bằng cặp service, ID. Tách khóa thao tác lọc khỏi khóa dữ liệu camera. Đã kiểm offline 28/12/2026.
- [PB-180] TCPERF_003, 004, 006, 007. Trước khi tính P95, kiểm mã lượt, mức tải và mốc từng mẫu để phát hiện giây bị lặp bù giây thiếu. Lấy phần tử thứ ceil(0,95 × n) sau khi sắp tăng dần. Với 50 lượt nhận dạng, kiểm đủ 50 ID duy nhất khớp bảng rồi lấy phần tử thứ 48. Ca nhiều ngày ghi mốc đầu vào reports và mở phiên mới ở mốc cuối. Đã kiểm P95 và file mẫu offline 28/12/2026. Với TCPERF_003 đọc CSV có ngoặc kép và kiểm disconnects độc lập với success, mã HTTP và P95. Chỉ file tài nguyên cần mẫu từng giây. Với TCPERF_006 dùng firstMs để xác nhận có hình trong phiên, bỏ qua freezes.
- [PB-181] TCPERF_005. Xác nhận của người khởi động cho biết giờ bắt đầu. Dùng ServerWatch theo dõi cả lúc đang chờ xác nhận để tránh nhận nhầm trang đăng nhập còn sống là máy đã phục hồi. Đọc Host uptime trước và sau. Hạn 13 dịch vụ dùng chung mốc giờ khởi động với web. Đã kiểm offline 28/12/2026.
- [PB-182] TCPERF_003, 004, 006. Duyệt tiếp các dòng đúng lượt sau dòng CSV hỏng. Xét vi phạm có bằng chứng trước khi báo thiếu mẫu. Không áp nhịp lấy mẫu tài nguyên cho request JMeter. Đã kiểm offline 28/12/2026.
- [PB-183] TCPERF_006 và 007 · 28/12/2026. Tách mốc 72 giờ theo trại và RUN. Kiểm số lượng và mã camera duy nhất trước khi so từng bộ đồng phục. Với TCACC_001, đếm mỗi mã lượt trên tất cả các trang Access Log, kể cả trang sau khi đã thấy đủ 50 mã. Chỉ áp khoảng cách 10 giây khi chạy riêng. Đã kiểm offline cả hai trại, dòng thiếu, thừa, trùng và sai bộ.
## TCWALL · 27/12/2026

- [PB-166] Ca ngắt camera còn phải kiểm event, Alert giữa lúc ngắt và lúc nối lại thì đặt phần kiểm đó vào `onChange` của `CameraRecovery.verify`. Phần này chạy sau khi đo giao diện nên không làm sai mốc 5 giây, và lỗi của nó không chặn yêu cầu nối lại camera. Đánh dấu "đã mất camera" ngay đầu `onChange(false)`, vì chỉ khi API đã báo Offline mới được đòi có event mới. Phạm vi TCWALL_014, 016. Đã kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-167] Mất tín hiệu hình khác mất mạng: kết nối RTSP vẫn giữ nên thời hạn báo Offline là khóa riêng `SF_CAMERA_SIGNAL_LOSS_SECONDS`. Test không tự biết RTSP còn giữ hay không, người đổi luồng phải kiểm trước khi xác nhận. Dùng `CameraOutage.blackPicture`, đọc đủ hai thời hạn trước yêu cầu đầu tiên. Phạm vi TCWALL_016. Đã kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-168] Không dọn dữ liệu bằng `AutoCloseable { ... }.use` khi thân ca có thể Blocked: `use` giữ lỗi của thân, lỗi khi dọn chỉ nằm trong suppressed nên ca báo Blocked dù dữ liệu còn sót. Dùng `onTeardown`, đăng ký trước thao tác ghi. Phạm vi TCWALL_010. TCWALL_008, 009 còn dùng cách cũ. Viết ngày 27/12/2026.
- [PB-169] `EventsPage.chooseAllTime` đọc bộ lọc một lần, gọi ngay sau `navigate` thì trang chưa vẽ xong và trả false. Bọc bằng `waitUntil` hoặc chờ dòng dữ liệu trước. Phạm vi WallAlertSupport.openEventTab. Viết ngày 27/12/2026, chưa chạy web.


## Nhóm TC30B · 30/12/2026

- [PB-204] TCPPE_013–015. Sau khi Save, đóng và mở lại hộp để kiểm API và dữ liệu UI. Màu và bộ được tạo với mã riêng của lượt. Khi UI không có thao tác xóa, người quản lý fixture gỡ đúng mục qua checkpoint và automation đọc lại. Với ca kiểm từ chối DELETE, chỉ gửi request đã xác nhận trên fixture cách ly, kiểm cả mã từ chối lẫn dữ liệu còn tồn tại.
- [PB-205] TCPPE_020, 023–025 và TCPERF_002, 006. Với nhiều camera, kiểm đúng ID, Zone và lựa chọn trên giao diện trước thao tác. Dùng hai tab khi PPE khóa lựa chọn trong lúc chạy. Đối chiếu bộ theo từng ID và khu vực. Khi thao tác pipeline ở vùng dùng chung, ghi trạng thái camera khác trước khi bấm và kiểm lại trước khi dọn.
- [PB-206] TCWALL_008–010, 014–016. Đọc nhãn Alert và viền cùng một lần đánh giá DOM. Bấm theo href của mã event. Lấy ID có trước trên camera fixture riêng để không so hai đồng hồ khi nhận diện event mới. Đọc lại tập phân trang khi tổng đổi. Tách dọn dữ liệu qua onTeardown và ghi thời gian UI đổi sau API.

## TCVEH · 27/12/2026

- [PB-158] Bước trả dữ liệu đọc API đúng một lần có thể gặp lúc lệnh trước còn đang xử lý, API vẫn trả giá trị cũ và ca bỏ qua việc trả. Theo dõi vài giây bằng `stays` rồi mới kết luận không phải trả, trả xong thì xác nhận bằng `returned`. Chưa đọc được API là "chưa biết", vẫn làm bước trả. Bổ sung cho PB-062. Phạm vi `VehicleTestSupport`, dùng được cho mọi module. Viết ngày 27/12/2026, chưa chạy web.
- [PB-159] Nút lưu của ô số mờ khi giá trị chưa đổi. Kiểm "vai này không lưu được" thì gõ một giá trị khác trước khi kết luận nút bị khóa, giá trị đó phải khác cả giá trị đang áp dụng, trùng thì Blocked. Đặt giá trị chuẩn bị cho ca thì đọc API trước, đã đúng thì không bấm lưu. Ô nhập bằng phút, API trả giây: đổi về giây theo tên trường ở một chỗ (`VehicleGateSpec`). Phạm vi TCVEH_006–008, 024, 057, 059, 060, 062. Viết ngày 27/12/2026, chưa chạy web.
- [PB-160] Trang có biển số, tên người thật thì đọc các giá trị đó từ khóa cấu hình, thông báo chỉ nêu tên khóa. So bằng `assertTrue(a == b)` vì `assertEquals` in cả hai giá trị. Lỗi Playwright khi điền ô cũng in giá trị vừa điền, nên bọc bằng `PanelPage.withoutValue`. Tắt trace, ảnh, video bằng `captureSessionArtifacts` (PB-020). Biển do test sinh ra thì ghi vào log trước khi đăng ký để còn tìm được xe khi ca lỗi giữa chừng. Phạm vi TCVEH, TCROLE_010. Viết ngày 27/12/2026.
- [PB-161] Đo "chưa bật trước giây thứ N" bằng giờ của hai người thì chừa khoảng lệch đồng hồ theo chính TC: TC quan sát tới giây 55 cho mốc 60 thì bật trước giây 55 là Fail, giây 55–60 không kết luận Fail. Kiểm thiết bị đang tắt từ trước lượt trước mọi phép đo, vì thiết bị bật sẵn làm phép đo giờ bật báo Fail sai. Nơi không được báo vẫn cần người quan sát ghi "không bật", thiếu ghi chép là Blocked ở riêng nơi đó. Bổ sung cho PB-096, PB-106. Phạm vi TCVEH_059, 060, dùng `AlarmLog.switchedOn`, `litThrough`. Đã kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-162] API đã trả mã của event thì tìm dòng trên bảng theo mã ở link của dòng, không theo tên. Hai event cùng tên làm `waitFor` báo strict mode, ca Fail sai, và câu lỗi mang theo tên có biển số. Phạm vi `EventsPage.labelsById`, `eventLabels`. Đã kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-163] Kiểm "nút bị chặn hoặc web báo lý do" thì đọc trạng thái nút trước khi bấm. Đọc sau khi bấm sẽ gặp lúc web tự làm mờ nút để gửi request, ca đạt sai. Nút mờ lúc trang đang tải cũng không phải bị chặn, nên theo dõi vài giây trước khi bấm. Phạm vi TCVEH_058, `assertStartStopped`. Đã kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-164] Ca làm bật thiết bị thật thì `onTeardown` phải nhờ người tại chỗ tắt, chạy cả khi ca Fail hoặc Blocked, và lượt sau chỉ bắt đầu khi đã xác nhận tắt. Lượt dừng trước khi có ghi chép thì coi như thiết bị còn bật. Câu hỏi có hoặc không thì tệp xác nhận ghi rõ có hay không, không dùng "không xác nhận" thay cho một câu trả lời. Bổ sung cho PB-096. Phạm vi TCVEH_013, 059, 060, dùng `AlarmSwitchOff`, `GateReport`. Đã kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-165] Tìm nút theo kiểu "nút còn lại trong ô" thì loại nút xóa theo cả chữ, `title`, `aria-label` và icon, vì bấm nhầm là mất dữ liệu. Có bài offline cho từng kiểu nút xóa. Phạm vi `RegisteredVehiclesPage.lockButton`. Đã kiểm offline ngày 27/12/2026, chưa chạy web.

## TCFMON · 27/12/2026

- [PB-150] Kiểm "trong 5 giây" khi mốc bắt đầu do người ghi thì tính cả sai số đồng hồ (2 giây): tới 3 giây là đạt, quá 7 giây là Fail, ở giữa thì Blocked. Đo lúc dòng hiện trên trang ngay trong lúc chờ tệp confirmed, vì đọc sau khi người thao tác xác nhận thì đã trễ. Dùng `observePass`, `timingOf`. Phạm vi TCFMON_008, 013, 014, 019, 024, 025. Đã kiểm offline ngày 27/12/2026, chưa chạy web.
- [PB-151] Danh sách chỉ giữ số dòng cố định thì số dòng không tăng khi có lượt mới. Đếm các dòng đứng trên phần còn lại của danh sách cũ (`newRows`), giữ số lớn nhất từng thấy để không sót lượt ghi lặp. Trước khi cho người vào vùng, chờ danh sách khớp API, nếu không lượt cũ hiện muộn bị tính là lượt mới. Phạm vi Recent recognitions của TCFMON. Đã kiểm offline ngày 27/12/2026.
- [PB-152] Vùng rỗng và tên trường khai sai đều đọc ra "không có vùng". Ca xóa hoặc vẽ đè vùng thì trước lần đổi đầu tiên phải đọc được đủ đỉnh bằng chính tên trường đó và khớp vùng trong hộp, không thì Blocked. Ghi tọa độ ban đầu vào log. Bổ sung cho PB-062. Phạm vi TCFMON_013. Viết ngày 27/12/2026, chưa chạy web.
- [PB-153] Số trên trang tự cập nhật nên so web với API có thể lệch vì có lượt mới xen vào. Chỉ đọc lại khi số trên trang thật sự đổi hoặc vừa qua 0 giờ (`whileSteady`), số đứng yên mà vẫn lệch là Fail. Phạm vi TCFMON_003, 016–018, 021. Viết ngày 27/12/2026, chưa chạy web.
- [PB-154] Kiểm phân trang không lặp: hai người cùng qua một giây có thể cho hai dòng giống hệt nhau. Chỉ kết luận lặp khi số lần xuất hiện nhiều hơn trên API (`tally`, `assertNoRepeats`). So từng trang với API theo tập lượt, không theo thứ tự các lượt cùng giây. Phạm vi TCFMON_018, 021. Viết ngày 27/12/2026, chưa chạy web.
- [PB-155] Ảnh giả trong bài offline dùng `data:image/png;base64`. Ảnh SVG có `xmlns` bị `secretScan` báo là URL viết cứng. Phạm vi mọi bài offline dùng `withMarkup`. Gặp ngày 27/12/2026 · Có ích: 1 · Có hại: 0.
- [PB-156] Chờ một phần tử hiện hay mất thì chỉ hỏi có đang hiện không, bằng một lệnh. Hàm đọc chữ rồi màu qua nhiều lệnh mà phần tử mất giữa chừng thì lệnh sau chờ hết 10 giây rồi ném `TimeoutError`, `waitUntil` hiểu là hết giờ và ca Fail khi web làm đúng. Cần nhiều giá trị của cùng một phần tử hay cả bảng thì đọc trong một `evaluate`. Dùng `isWatching`, `outline`, `labels`, `eyes`. Phạm vi TCFMON_005, 012, 013, 017, 020. Đã dựng lại offline ngày 27/12/2026.
- [PB-157] Hộp vẽ vùng: ảnh có thể hiện trước vùng đang lưu, vùng về sau ghi đè đỉnh vừa vẽ. Chờ request đọc vùng trả xong và đỉnh đứng yên rồi mới đếm, bấm Clear zone, vẽ (`MonitoringControls.openZone`). Trước khi xóa vùng thật thì vẽ thử lại vùng gốc mà chưa lưu, không đủ đỉnh hoặc sai chỗ thì Blocked. Đỉnh ở mép ảnh bấm lùi vào trong 1 px. Bổ sung cho PB-152. Phạm vi TCFMON_009–013. Đã dựng lại offline ngày 27/12/2026, chưa chạy web.

## TC30A · 30/12/2026

- Các lượt dùng chung biển số đối chiếu bằng khu vực, biển và giờ giữa hai lần phát. Chốt dòng nhật ký cho lượt trước khi phát lượt kế tiếp. Event đối chiếu thêm mã riêng, không suy từ mỗi tên hiển thị. Áp dụng TCVEH_054, 063–065, bổ sung PB-162.
- TCVEH_058 dùng cùng mốc cắm lại dây cho Camera Management và Camera Wall. Giữ mẫu trong lúc chờ xác nhận, sau đó chỉ xét mẫu thuộc cửa sổ hai phút. Thiếu mốc phân biệt được thì Blocked, theo PB-203.
- Đối chứng AI ngoài trang gửi kết quả thực tế cùng với mốc, kể cả khi sai kỳ vọng. TCFPZ_008 dùng số lượt tại hai điểm để phân biệt lỗi áp dụng vùng, thiếu bằng chứng và lỗi hoàn nguyên. TCFMON_014 lưu số frame liên tiếp có tâm mặt trong vùng để xác thực bước 3. Khi ca được mở lại, dùng mốc box mới cho bước 4 để đánh giá riêng nếu tiền điều kiện của bước 3 thiếu.
- Ca có tiền điều kiện mâu thuẫn và Rin đã chọn chờ xác nhận thì giữ TC_ID và luồng test. Chặn qua `checkPreconditions` trước cả bước kiểm máy chủ và tạo trình duyệt. TCFMON_012/014 đang chờ F425/F427.
- Với TCVEH_065, đặc tả dữ liệu phân biệt lượt dừng trước cách ly với trường thời lượng ngoài phạm vi kiểm. Đối chiếu giá trị UI/API biểu diễn chưa cách ly theo cấu hình của dev.


## TC01B · 01/01/2027

- [PB-260] Chứng cứ đã lưu phải có mã TC, mã lượt và bản cài khớp nguồn độc lập. Biên nhận MFA chỉ dùng bí danh tài khoản, mốc thời gian, trạng thái và có hay không có token phiên. Chương trình không đọc mã hoặc mật khẩu từ biên nhận. Ca cần nhập MFA tắt toàn bộ ảnh, trace và video của phiên kiểm. Phạm vi TCLOG_027–029, TCINS và TCROLE. Kiểm đọc hợp đồng bằng `HandoverEvidenceOfflineTest`.
- [PB-261] Khi tắt tất cả AI của một camera, lưu toàn bộ cặp dịch vụ và trạng thái, đăng ký khôi phục trước lần tắt đầu tiên. Lúc thông báo đã phục hồi, đọc lại đúng tập trước đó, kể cả dịch vụ vốn dừng. Phát lại camera phải có khung hình tiến, cùng camera, ô giờ và ngày nguồn. Với ô 23:30, dùng số giây tính từ đầu ô để xử lý qua nửa đêm. Phạm vi TCCAM_035–036.
- [PB-262] Nhật ký thao tác đối chiếu từng mã, tác nhân, thời điểm và đối tượng với bằng chứng thao tác gốc. Quyền chỉ đọc kiểm GET, UI và bản ghi hiện tại. Khi đối chiếu báo cáo chống sửa/xóa đã cấp, so dấu vân tay dòng với dữ liệu thực và cả hai ảnh chụp trạng thái của báo cáo. Phạm vi TCSEC_008–010. Bằng chứng trắng hoặc thiếu lượt được xếp Blocked.
- [PB-263] Kiểm loa và đèn ở trại theo điểm kích hoạt xác định, thời điểm còi bật/tắt và đèn bật riêng. Đối chiếu đúng ID event Critical/High với lần báo đầu tiên, sau đó xác minh độ phủ bản ghi ở cả hai camera tới hết khoảng mất Internet. Phạm vi TCINS_012/014.


## Đợt 1 · 02/01/2027

- Khi kiểm quyền xem bằng chứng, ghi URL từ phản hồi tải ảnh hoặc video của hộp đang mở. Giữ URL đầy đủ trong bộ nhớ. Kiểm mỗi URL trong context ẩn danh mới và request không cookie, không Authorization. Phạm vi TCSEC_006.
- Khi kiểm nhật ký, dùng mã bản ghi QA đã đánh dấu và deployment dùng một lần cho thao tác ghi. Đối chiếu HTTP từ chối với GET thật trước và sau. Giữ luồng của TCSEC_009 chỉ đọc.
- Biểu mẫu đã lưu không xóa được. Kiểm bốn phiên và điều kiện chưa có biểu mẫu trước lần tạo đầu tiên, dùng mã phiên riêng cho từng lượt TCPIG_027.
- Giữ tham chiếu tab hoặc lấy token trước khi mở tab mới. Camera Wall đối chiếu tổng số với danh sách API đầy đủ. Ở trang nhật ký phân trang, chờ theo mã và mốc thao tác mới thay vì số dòng chung. Khi UI rút gọn thời điểm, so cùng bản ghi theo độ chính xác UI hiển thị.
