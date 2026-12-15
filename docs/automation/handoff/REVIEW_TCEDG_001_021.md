# Review TCEDG_001–021

## Lượt 1

Commit `83a3902642f825ca56611237a7d752ce045a3cfe` · Ngày 09/12/2026 · Kết luận **Cần sửa**

### Đối chiếu Testcases

Đọc độc lập cột A và A283:I303 lúc 09:31:17 GMT+7. Đọc lại A283:I303 lúc 10:00:48 GMT+7, nội dung khớp. Header ở dòng 29. TCEDG_001–021 liền dòng 283–303, giữa TCCAM_034 và TCUSER_001. CHANGELOG chỉ có ghi chú menu của TCUXUI liên quan đến Edge Devices. [Testcases A283:I303](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A283:I303)

Cả 21 mã đều xuất hiện đúng một lần. Tên hàm, tag TC_ID, tiền tố DisplayName, tag Scenario Type và tag thiết bị khớp sheet. Lớp cha có tag TCEDG. Đọc diff với mốc `c557b6f`, `git diff --check` đạt. Các chữ ký TCNAV_015 dùng vẫn gọi được. NavBarPage giữ nguyên. TraceRedactor mở quyền truy cập hàm nhận diện chuỗi đã có và giữ thuật toán cũ. Ba ca SecretCaseMatchingTest đạt.

| TC_ID | Đối chiếu bước và Expected |
|---|---|
| 001 | Bước 1–6 có route, tiêu đề, nhãn tab, bảy mục, sáu ô và trạng thái 13/13. Còn kiểm điểm đặt giờ/nút bên phải đầu trang theo I283.2. |
| 002 | Bước 1–5 có route/active sidebar, chữ VI, màu, uptime, trạng thái. Bước 3, 5–6 cần bổ sung độ dày gạch dưới, cặp dung lượng và các vùng đổi ngôn ngữ cùng Network. |
| 003 | Bước 1–5 có GET theo tab, route, giờ cập nhật, tài liệu và hai vị trí đầu trang. Cần gắn GET với thao tác Refresh, kiểm cả vị trí phụ đề và giờ. |
| 004 | Bước 1–2 kiểm bảy trường và định dạng. Bước 3–6 dùng số đối chứng từ lệnh máy Edge. Dữ liệu UI thiếu ở bước 1 trên web test, phần đối chứng chờ mẫu đầy đủ. |
| 005 | Bước 1 có sáu ô, tỷ lệ và thanh. Bước 2–5 so docker, RAM, GPU, đĩa qua mẫu. Bước 6 có hai lần làm mới cách ít nhất 10 giây. Cần phân loại đúng mẫu thiếu trường và kiểm phép làm tròn RAM theo sheet. |
| 006 | Bước 1–3 kiểm 13/13, màu RAM và các ổ theo 85%. Bước 4–8 chờ được phép dừng PPE và bật lại. Điều hướng ở bước 6–7 còn thiếu triển khai trong commit này. |
| 007 | Bước 1 kiểm màu và ghi D0. Cần xác minh nhiệt GPU ban đầu dưới 85 °C theo pre-condition. Bước 2–7 chờ cách tăng và trả tải ổ phân vùng trên Edge cô lập. |
| 008 | Bước 1 có D0 và gate hai ổ đĩa, cần kiểm màu xanh của RAM theo Expected. Bước 2–8 chờ cách giả lập và khôi phục từ dev cùng hợp đồng GET Overview. |
| 009 | Bước 1 kiểm nhãn, thông báo và 13/13. Còn kiểm danh sách dòng dịch vụ dừng trống. Bước 2–9 chờ dừng PPE có phép, giờ dừng/mã thoát và lần bật qua UI. |
| 010 | Bước 1–5 có checks quyền trên UI, cần xác minh đúng tài khoản Farm Manager trước khi phân loại thiếu menu. Bước 6–7 chờ quyền gửi request restart trên fixture cô lập và hợp đồng API. Bước 8 đã triển khai GET theo tài khoản Operator nếu đủ cấu hình. |
| 011 | Bước 1–4 kiểm đủ cột, nhóm, 13 dịch vụ, cổng FaceID, icon và font. Bước 5 HTTP 200 và đủ dữ liệu, ánh xạ enum API sai ở test. |
| 012 | Bước 1–4 có kiểm bảng, FaceID, đối chứng, đổi VI/EN và màu Running. Mẫu Docker còn thiếu. Bước 5–8 chờ dừng/bật lại PPE, thời điểm và mã thoát. |
| 013 | Bước 1 kiểm 13 dòng và trạng thái đầu. Bước 2–8 chờ dừng PPE, đo polling, bật lại qua UI và xác nhận GET sau khôi phục. |
| 014 | Bước 2–8 kiểm hộp CSDL chính, khung tác động, sai tên, backdrop, Cancel và Esc. GET danh sách cho cùng StartedAt trước/sau. Bằng chứng docker inspect ở bước 1 và 9 chưa có đường cung cấp trong test. |
| 015 | Bước 1 kiểm PPE Running, chờ StartedAt T0. Bước 2–9 chưa thực thi, cần fixture cô lập có phép, hợp đồng restart, đối chứng docker inspect và audit log. |
| 016 | Bước 1–6 có bảng, ngăn, tiêu đề, điều khiển, font, thứ tự và đóng. Cần đếm/đọc đúng theo từng dòng DOM và xác định vị trí cuối khi log ngắn. |
| 017 | Bước 1–2 mở ngăn và rà URL thô. Bước 3–6 có Refresh, tải .log tạm, GET API và kiểm mask. Lượt chạy dừng ở bước 2 do thiếu fixture camera. |
| 018 | Bước 1–7 có URL, bố cục, các thẻ, màu, trục, đĩa và kiểm nút xuất. Kiểm mount, mô tả nội dung và số liệu đĩa còn thiếu chặt. |
| 019 | Bước 1–7 có Refresh, so dữ liệu đối chứng và khoảng trục. Còn thiếu % GPU từ nvidia-smi và bằng chứng có điểm mới sau Refresh. |
| 020, 021 | Tag chọn Chromium Android/WebKit iOS. Bước 1–7 có mở 390×844, kiểm cột, cuộn nội bộ và tap vào ngăn/hộp rồi hủy. Bước 8 đổi 844×390 và kiểm document width, cần kiểm thêm các vùng bố cục khi xoay. |

### Kết quả chạy

Compile đạt. Chạy desktop headless ở 1440×900, mobile Chromium Android và WebKit iOS ở 390×844 rồi 844×390. Worktree dùng EnvConfig với file cấu hình của checkout gốc. Các lượt dùng tài khoản nối tiếp sau lượt code kết thúc 09:59:42 GMT+7, theo PB-012.

| Lượt | GMT+7 | Lệnh và phạm vi |
|---|---|---|
| Package | 10:02:04–10:06:19 | `gradlew.bat :tests:test --tests "com.nextrobotics.swinefarm.tests.edge.*" --rerun` |
| Probe 1–2 | 10:08:42–10:09:22 và 10:10:37–10:11:08 | GET danh sách dịch vụ, quan sát vùng log và kiểm vai trò phiên. |
| Tag | 10:11:30–10:15:42 | `gradlew.bat :tests:test -PincludeTags=TCEDG --rerun` |
| Probe 3 | 10:16:02–10:16:36 | GET danh sách dịch vụ và User Management, kiểm vai trò phiên ở tài khoản Farm Manager. |
| Chạy lại 1 | 10:16:53–10:18:39 | `gradlew.bat :tests:test --rerun` với chín bộ lọc `--tests` theo class và TC_ID. |
| Chạy lại 2 | 10:19:16–10:21:05 | Chín bộ lọc như lượt chạy lại đầu, trên cùng hash. |

Cả package và tag chạy đủ 21 ca và cho cùng số **3 Pass · 9 Fail · 0 Skip · 9 Blocked**. Gradle ghi Blocked dưới dạng skipped khi test dừng bằng TestAbortedException. Hai lượt chạy lại tái hiện cùng bước ở cả chín ca Fail. Secret scan tự động đạt sau mọi lượt test, quét 4 khóa.

| TC_ID | Lần 1 (package và tag) | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001–003 | Pass | — | — | Có các mục tăng độ phủ ở R2 và R6. |
| 004 | Fail | Fail | Fail | Bước 1 có ô trống hoặc giá trị không hợp lệ. Bước 3–6 cũng cần mẫu lấy trên Edge và phiên bản/commit từ dev. |
| 005 | Blocked | — | — | Bước 2 thiếu số docker ps. Các bước sau cần lscpu, free, nvidia-smi và df trong mẫu cùng lượt đo. |
| 006 | Fail | Fail | Fail | Bước 3 màu số Deployment disk dưới 85% là #D08700. Từ bước 4 cần PPE trên fixture cô lập và quyền dừng/bật. |
| 007 | Fail | Fail | Fail | Bước 1 màu số Deployment disk dưới 85% là #D08700. Bước 2 cần quyền tăng/hoàn trả tải và GPU dưới 85 °C. |
| 008 | Blocked | — | — | Bước 1 cần hai ổ dưới 85%. Bước 2–8 cần cách giả lập RAM/GPU, API và khôi phục trên fixture cô lập. |
| 009 | Blocked | — | — | Bước 2 cần quyền dừng PPE, cùng giờ dừng và exit code. Còn bước 3–9 kiểm trạng thái và bật lại qua UI. |
| 010 | Fail | Fail | Fail | Bước 1 thiếu Edge Devices. API User Management ghi Farm Manager, phiên hiển thị Biosecurity Officer. Bước 6–7 cần quyền và hợp đồng restart trên Edge cô lập. |
| 011 | Fail | Fail | Fail | Bước 5 lệch ánh xạ hai enum nhóm ở test. |
| 012 | Blocked | — | — | Bước 2 cần docker inspect và docker stats FaceID. Bước 5–8 cần quyền dừng/bật PPE và exit code. |
| 013 | Blocked | — | — | Bước 2 cần fixture PPE cô lập và mốc dừng để đo polling. Các bước sau còn bật lại qua UI và kiểm GET. |
| 014 | Blocked | — | — | Bước 2–8 đã chạy, GET giữ StartedAt và không thấy POST thao tác dịch vụ. Bước 9 cần bằng chứng docker inspect trước và sau. |
| 015 | Blocked | — | — | Bước 1 cần StartedAt. Bước 2–9 chờ quyền thử restart trên fixture cô lập, hợp đồng API và audit log. |
| 016 | Fail | Fail | Fail | Bước 4 phát hiện chuỗi mã điều khiển màu trong vùng nhật ký. |
| 017 | Blocked | — | — | Bước 2 thiếu xác nhận dòng camera fixture hoặc biến định danh đăng nhập. Bước 3–6 cần dòng mới sau 10 giây và cùng fixture qua .log/GET. |
| 018 | Fail | Fail | Fail | Bước 3 kiểm RAM thiếu bộ giá trị tổng, đã dùng và Free theo điều kiện hiện tại. Cần xác nhận phần chữ/đơn vị sau khi rà locator. |
| 019 | Blocked | — | — | Bước 2 thiếu mẫu lscpu/loadavg/free/nvidia-smi/df và xác nhận uptime tối thiểu một giờ. |
| 020–021 | Fail | Fail | Fail | Bước 3 không cuộn được thanh tab, bước 6 hộp PPE không phủ ngang viewport theo phép đo. Còn kiểm thiết bị thật. |

Các probe chỉ ghi giá trị enum, số dòng, cấu trúc DOM và kết quả so vai trò. Lượt review tắt trace, video và ảnh lỗi cho tất cả ca Edge. Không phát hiện file trace, video, ảnh hoặc .log tải về trong báo cáo. TC017 đã rà khả năng lộ URL thô ở UI, chưa chạy qua phần tải .log và GET nhật ký do thiếu fixture được xác nhận. Không chạy thao tác dừng, bật, restart hay đổi tải.

### Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Trung bình | Logic | `EdgeServiceTest.kt:75` | TC011 so nhóm API với Infrastructure và Application, payload trả enum infra và app. | Chạy TCEDG_011 và đối chiếu GET chỉ đọc. 13 ID, tên và cổng đều khớp. | Ánh xạ ai, infra, app theo nhóm trên UI và báo riêng lệch tên/cổng/nhóm. |
| R2 | Cao | Logic | `EdgeScenario.kt:66`, `EdgeOverviewTest.kt:234` | Refresh có thể nhận response cùng path của request đã bắt đầu trước click hoặc polling Services. So giờ modulo hiện chấp nhận giờ lùi. Bố cục chung mới đo hai phần tử. Các ca có hạn 10 giây bắt đầu chờ sau khi click hoặc navigate đã chờ sẵn. | Kiểm I285.2–5 với GET cùng endpoint trong lúc polling hoặc giờ lùi một giây. | Ghép request bắt đầu trong thao tác với response, loại polling nền, kiểm mốc giờ quanh thao tác, đủ vị trí tương ứng và hạn 10 giây cùng cửa sổ mở trang. |
| R3 | Cao | Logic | `EdgeServicesPage.kt:89`, `EdgeServicesPage.kt:100` | Tách cả drawer theo chuỗi ISO có thể biến timestamp trong message thành dòng log giả và bỏ dòng lỗi đứng trước timestamp đầu. Cuộn trả false khi log ngắn đã ở cuối. Bước 4 của 017 chỉ nhận event tải đầu tiên. | Kiểm helper bằng một message có timestamp ở giữa và một ngăn có ít dòng. DOM live có vùng monospace chứa 200 div con, mỗi div là một dòng. | Đọc đúng node mỗi dòng theo vùng log và kiểm cuộn theo vùng tương ứng. Đếm event tải từ một lần bấm. Giữ nội dung trong bộ nhớ, xóa tệp tạm và dùng thông báo dạng cố định. |
| R4 | Cao | Logic | `EdgeOverviewTest.kt:120`, `EdgeOverviewTest.kt:165`, `EdgeResourceTest.kt:80` | Một số trường đối chứng bị thiếu thành Fail vì so trực tiếp với null. 012 giới hạn docker stats CPU ở 100%, có thể loại số hợp lệ trên CPU nhiều lõi. | Cho mẫu đúng thời gian thiếu hostname, gpu, cpu, driver hoặc cores. Với 012, docker stats >100% khi dùng nhiều lõi. | Xác nhận các trường mẫu theo từng bước trước assertion, trả Blocked khi thiếu. Đọc phần trăm docker stats theo khả năng của metric. |
| R5 | Cao | Logic | `EdgeResourceTest.kt:47`, `EdgeResourceTest.kt:94`, `EdgeResourceTest.kt:111` | Dấu / cũng khớp /data. TC018 chưa xác minh riêng nội dung chứa và giá trị Used/Free. 019 chưa so GPU utilization, bước 7 chỉ kiểm mốc trục. | Cấp mount /data cho cả hai thẻ hoặc thay điểm dữ liệu cuối nhưng giữ trục. | Kiểm mount theo cột/giá trị chính xác, so nội dung và dung lượng, đối chứng % GPU và quan sát điểm mới riêng với cập nhật trục. |
| R6 | Trung bình | Logic | `EdgeOverviewTest.kt:24`, `EdgeOverviewTest.kt:62`, `EdgeOverviewTest.kt:75`, `EdgeOverviewTest.kt:202` | Thiếu vị trí header và gạch dưới thực ở 001–002, đổi ngôn ngữ chỉ đo heading thông tin. 007 thiếu điều kiện GPU ban đầu, 008 chấp nhận RAM đỏ trong Expected bước 1 yêu cầu xanh. | Đọc I283.2, I284.3/5/6 và G289/I290.1. | Kiểm đủ phần đổi EN và VI, gạch chân và dung lượng, xác minh GPU dưới 85 °C ở 007 và nhánh màu xanh ở 008. |
| R7 | Trung bình | Chạy | `EdgeServiceTest.kt:26` | Ca 010 thiếu đối chiếu vai trò của tài khoản dữ liệu trước kiểm menu nên lỗi chưa chỉ ra được chỗ lệch. | GET User Management xác nhận fixture Farm Manager. Phiên UI hiển thị Biosecurity Officer và thiếu mục Edge Devices. | Dùng User Management xác nhận đúng fixture. Giữ Fail khi fixture đúng mà quyền phiên hoặc menu sai. Báo Blocked khi thiếu tài khoản đúng vai trò. |
| R8 | Trung bình | Logic | `EdgeMobileTest.kt:75` | Sau xoay chỉ kiểm còn ở Resources và không cuộn toàn trang. Có thể bỏ sót vùng thẻ/biểu đồ bị cắt hoặc nhãn đè trong khung. | Giữ document width đúng và làm biểu đồ/trục tràn trong thẻ. | Kiểm vị trí vùng thẻ, biểu đồ và nhãn khi ngang. Kiểm đúng khung cuộn ở bước 3–4. |
| R9 | Trung bình | Logic | `EdgeServiceTest.kt:150`, `EdgeServiceTest.kt:183` | 014 luôn Blocked ở cuối dù đã có GET StartedAt. Thiếu đường nhận hai giá trị docker inspect theo sheet. | Cấp fixture Docker đã đọc nhưng test chưa nhận được hai mẫu. | Nhận bằng chứng read-only có thời điểm trước/sau hoặc ghi phần thiếu nếu dev chưa có cách cấp. |

### Phân loại TC lỗi

| TC_ID | Phân loại bàn giao | Kết luận review | Lý do |
|---|---|---|---|
| 004 | Sản phẩm | Sản phẩm ở bước 1 | Điều kiện bảy trường có giá trị không đạt qua cả bốn lần. Mẫu máy Edge cho các bước tiếp theo vẫn thiếu. |
| 006–007 | Sản phẩm | Sản phẩm về màu ở bước 3/1 | Màu số dưới ngưỡng 85% lặp lại. Các bước thay đổi dịch vụ/đĩa vẫn chờ phép. |
| 010 | Thiếu menu với Farm Manager | Sản phẩm ở quyền phiên/sidebar | User Management xác nhận đúng role danh nghĩa. Phiên hiển thị role khác và menu bị thiếu. R7 bổ sung đối chiếu trước khi phân loại. |
| 011 | Cần so lại tên, nhóm và cổng | Lỗi test ở bước 5 | API trả 5 ai, 6 infra và 2 app. Đối chiếu đủ 13 ID, tên và cổng khớp UI. |
| 016 | Sản phẩm | Sản phẩm về chuỗi màu, kèm R3 riêng về cách đọc log | Mã điều khiển màu vẫn bị phát hiện ở bước 4 mỗi lần. Đọc theo dòng DOM để xác nhận lại sau sửa. |
| 018 | RAM chưa khớp điều kiện | Chưa chốt giữa lỗi test và hiển thị | Phép kiểm bước 3 lặp lại. Probe xác nhận chưa tìm thấy selector đường biểu đồ hiện dùng, chưa đủ để lý giải phép đọc RAM. |
| 020–021 | Sản phẩm ở thanh tab và hộp xác nhận | Chênh lệch UI trong hai profile giả lập, kèm R8 | Cùng hai bước tái hiện qua bốn lần. Cần giữ phép đo đúng khung cuộn và thử trên thiết bị thật. |

### Đề xuất thêm vào PLAYBOOK

- Với nhật ký chứa timestamp trong thông điệp, đọc theo node từng dòng. Với kiểm quyền, đối chiếu vai trò trong User Management với vai trò của phiên trước khi phân loại thiếu menu.

### Việc tiếp theo cho ChatGPT

Sửa R1–R9 và chuyển hash mới để review lại. Giữ Expected của các lỗi sản phẩm. Ghi từng bước thiếu fixture hoặc hợp đồng của các ca chưa thể chạy hết, và giữ lượt code/review nối tiếp theo PB-012.

## Lượt 2

Commit `345e86ff24ce46d84782a594a6e8f9508416ce56` · Ngày 09/12/2026 · Kết luận **Cần sửa**

### Đối chiếu Testcases

Dò lại độc lập cột A lúc 14:42 GMT+7. Header ở dòng 29. TCEDG_001–021 chuyển xuống dòng 288–308, giữa TCCAM_034 ở dòng 287 và TCUSER_001 ở dòng 309. Đọc A288:I308 và đối chiếu từng ô với lượt 1, không có thay đổi A–I. Tên hàm, hai tag TCEDG và TC_ID, tag Scenario Type, tag thiết bị và tiền tố DisplayName vẫn khớp đủ 21 ca. [Testcases A288:I308](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A288:I308)

### Xác nhận xử lý review

| Mã | Kết quả | Đối chiếu |
|---|---|---|
| R1 | Đạt | Enum ai, infra, app khớp request GET và ba nhóm UI. TC011 Pass trên hash này. |
| R2 | Cần sửa tiếp | Đã ghép request/response, đo cửa sổ 10 giây, vị trí đầu trang và giờ. GET poll Services kế tiếp vẫn có thể xuất phát trước khi cửa sổ đợi 10 giây đóng. |
| R3 | Cần sửa tiếp | Đọc từng dòng DOM, giữ timestamp trong message và dòng sai định dạng, kiểm được vùng cuối khi không phải cuộn. Đã đếm event tải và dọn tệp. TC017 còn có thể xác nhận nhầm URL khi marker cùng dòng nằm ngoài URL được che. |
| R4 | Đạt | Thiếu trường mẫu đối chứng dừng ở bước dùng, CPU Docker có thể vượt 100%. Chờ mẫu trên chính máy Edge để chạy các phần so giá trị. |
| R5 | Cần sửa tiếp | Đã kiểm mount, nội dung và dung lượng. Probe cho thấy RAM có đủ các giá trị nhưng parser bỏ một giá trị khi text hai node liền nhau. Selector đường Recharts cũng chưa khớp DOM. TC019 cần đọc điểm dữ liệu đầu để kiểm không có dữ liệu quá một giờ. |
| R6 | Đạt | Có phép đo vị trí giờ/nút, gạch dưới thật, các nhãn EN/VI, cặp dung lượng, làm tròn RAM và kiểm baseline nhiệt GPU/màu RAM. 007 vẫn tái hiện sai màu dưới ngưỡng. |
| R7 | Đạt | So vai trò fixture từ User Management trước khi kiểm menu. 010 vẫn Fail ở bước 1 dù nguồn quản lý xác nhận role Farm Manager. |
| R8 | Đạt | Kiểm riêng ô nhập và điều khiển ở dọc, vị trí thẻ và nhãn trục ở ngang. Hai ca vẫn tái hiện bước 3 và 6. |
| R9 | Đạt | Có đường lấy StartedAt trước/sau bằng lệnh SSH cố định, chỉ đọc docker inspect. Alias được kiểm bằng danh sách ký tự, không nhận option, bắt buộc host key đã tin cậy, có giới hạn 5 giây kết nối và 12 giây tiến trình, kiểm hostname trước khi dùng giá trị. Kết quả raw và stderr không ghi ra log. Môi trường chưa có alias nên 014 dừng bước 9. |

### Kết quả chạy

Compile và `git diff --check` đạt. Chạy với tài khoản và cấu hình từ EnvConfig, desktop headless 1440×900, Android Chromium và iOS WebKit ở 390×844 rồi 844×390. Các lượt thực hiện nối tiếp sau lượt code kết thúc 14:40:27 GMT+7, theo PB-012.

| Lượt | GMT+7 | Lệnh và phạm vi |
|---|---|---|
| Package | 14:43:06–14:47:51 | `gradlew.bat :tests:compileTestKotlin :tests:test --tests "com.nextrobotics.swinefarm.tests.edge.*" --rerun` |
| Probe Resources 1 | 14:48:03–14:48:59 | Kiểm cấu trúc thẻ RAM và ba SVG Recharts. |
| Tag | 14:49:45–14:54:31 | `gradlew.bat :tests:test -PincludeTags=TCEDG --rerun` |
| Probe Resources 2 | 14:54:51–14:55:20 | Kiểm ranh giới text giữa các node RAM và chạy đúng parser dùng ở TC018. |
| Chạy lại 1 | 14:55:46–14:57:26 | `gradlew.bat :tests:test --rerun` với tám bộ lọc `--tests` theo class và TC_ID. |
| Chạy lại 2 | 14:57:35–14:59:10 | Tám bộ lọc như lượt chạy lại đầu, trên cùng hash. |

Cả package và tag cho cùng số **4 Pass · 8 Fail · 0 Skip · 9 Blocked**. Cả tám Fail tái hiện cùng bước qua hai lượt chạy lại. Secret scan tự động đạt ở mỗi lượt, quét 4 khóa. Không thực hiện dừng, bật, restart hay đổi tải. Hai probe Resources chỉ ghi cấu trúc DOM, ký hiệu thay cho số liệu và số lượng kết quả parser. TC017 tiếp tục dừng trước tải tệp và GET nhật ký vì thiếu fixture camera.

| TC_ID | Lần 1 (package và tag) | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001–003, 011 | Pass | — | — | 011 đã khớp 13 dịch vụ giữa API và bảng. |
| 004 | Fail | Fail | Fail | Bước 1, ít nhất một trường thông tin trống hoặc hiện giá trị không hợp lệ. Bước 3–6 còn chờ mẫu từ máy Edge. |
| 005 | Blocked | — | — | Bước 2, thiếu mẫu đối chứng từ máy Edge. |
| 006–007 | Fail | Fail | Fail | Bước 3 và bước 1 tương ứng. Số Deployment disk dưới 85% vẫn sai màu. Các bước sau cần quyền thay đổi dịch vụ hoặc tải trên fixture cô lập. |
| 008 | Blocked | — | — | Bước 1, cần fixture hai ổ dưới 85%. Còn thiếu cách giả lập và trả tải RAM/GPU. |
| 009 | Blocked | — | — | Bước 2, chờ quyền dừng PPE, giờ dừng và mã thoát. |
| 010 | Fail | Fail | Fail | Bước 1, User Management xác nhận Farm Manager nhưng phiên không có Edge Devices. Còn thiếu hợp đồng/quyền thử restart từ bước 6. |
| 012 | Blocked | — | — | Bước 2, cần mẫu Docker FaceID. Bước 5 trở đi cần quyền dừng/bật PPE. |
| 013 | Blocked | — | — | Bước 2, cần quyền dừng PPE và mốc để đo polling. |
| 014 | Blocked | — | — | Bước 9, thiếu alias SSH lấy StartedAt từ Docker trước/sau. UI hủy và Esc cùng GET StartedAt đã qua. |
| 015 | Blocked | — | — | Bước 1, thiếu đối chứng T0, quyền thử restart và hợp đồng API/audit log. |
| 016 | Fail | Fail | Fail | Bước 4, UI vẫn có mã điều khiển màu khi đọc theo từng dòng DOM. |
| 017 | Blocked | — | — | Bước 2, cần camera fixture và dòng chứa URL trong log. |
| 018 | Fail | Fail | Fail | Bước 3, lỗi test đọc RAM. Probe cho thấy cả ba giá trị nhưng GB của số đã dùng và phần trăm kề nhau khi lấy text gộp. |
| 019 | Blocked | — | — | Bước 2, cần đủ mẫu CPU/RAM/GPU/đĩa và Edge chạy ít nhất một giờ. |
| 020–021 | Fail | Fail | Fail | Bước 3 thanh tab không cuộn, bước 6 hộp Restart chưa phủ ngang. Kiểm trên thiết bị thật còn chờ. |

### Phân loại TC lỗi

| TC_ID | Kết luận review | Lý do |
|---|---|---|
| 004, 006–007, 010, 016 | Sản phẩm | Tái hiện cùng bước sau các thay đổi test. 010 đã xác thực vai trò danh nghĩa bằng User Management. 016 dùng cách đọc theo node từng dòng. |
| 018 | Lỗi test | RAM render dạng `# GB#% · Free # GB` khi gộp text hai node. Parser nhận 2/3 dung lượng trong khi chuỗi Free vẫn có. Các chart đang dùng Recharts area curve. |
| 020–021 | Chênh lệch UI trên profile giả lập | Cả Android Chromium và iOS WebKit tái hiện cùng phép kiểm cuộn thanh tab và chiều ngang hộp. |



### Lỗi cần sửa tiếp

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R2 | Cao | Logic | `EdgeDevicesPage.kt:99`, `EdgeScenario.kt:85` | Với Services, đợi poll gần nhất rồi mở cửa sổ chờ tối đa 10 giây. GET nền tiếp theo có thể bắt đầu sau click và được ghép thành kết quả Refresh. | Cho GET poll xuất phát sau click khoảng 8–10 giây, giữ nút không gửi request. | Tách hạn bắt đầu request trước lượt poll kế tiếp khỏi thời gian chờ response. |
| R3 | Cao | Logic | `EdgeServiceTest.kt:318` | Marker được tìm ở toàn dòng, còn URL masked được tìm độc lập. Dòng chứa marker của fixture và URL masked của camera khác vẫn đạt. | Đặt marker ở phần chữ khác của message, URL masked chỉ thuộc camera khác. | Ghép marker với chính match URL masked. |
| R5 | Cao | Logic | `EdgeResourceTest.kt:125`, `EdgeResourceTest.kt:150` | Bước 6 TC019 mới kiểm tick đầu/cuối. Trục đúng phạm vi vẫn có thể đi với mẫu dữ liệu cũ hơn một giờ. | Giữ hai tick đúng mốc và thêm một mẫu cũ hơn cửa sổ. | Kiểm điểm dữ liệu đầu và cuối, giữ phép kiểm tick và điểm mới sau Refresh. |

| R5 bổ sung | Trung bình | Luồng | `EdgeResourceTest.kt:35`, `EdgeDevicesPage.kt:177`, `EdgeDevicesPage.kt:201` | Text của số RAM đã dùng và phần trăm từ hai node dính liền tại GB. Parser bỏ số RAM đã dùng. Màu và tooltip tìm line curve trong khi DOM có area curve. | Probe read-only thấy vùng RAM dạng `# GB#% · Free # GB`, parser nhận 2/3 giá trị. Mỗi SVG có một area curve, không có line curve. | Đọc riêng các node chứa số RAM và đo stroke/tooltip trên đường của biểu đồ thật. |

### Đề xuất thêm vào PLAYBOOK

- Khi request thủ công dùng cùng endpoint với polling nền, giới hạn cửa sổ nhận thời điểm request bắt đầu theo nhịp polling rồi chờ response riêng.

### Việc tiếp theo cho ChatGPT

Sửa phần còn lại của R2, R3 và R5 rồi chuyển hash mới. Cần mẫu máy Edge đồng thời với lần kiểm số liệu, fixture camera xuất hiện trong log và quyền chạy trên fixture cô lập cho các thao tác đổi trạng thái.

## Lượt 3

Commit `35198dfebac5f179d23ef899043f61e54bae7999` · Ngày 09/12/2026 · Kết luận **Đạt**

### Đối chiếu Testcases

Đọc lại độc lập cột A và A288:I308 lúc 15:14:59 GMT+7. Header ở dòng 29. Tập TCEDG_001–021 vẫn liền dòng 288–308, giữa TCCAM_034 và TCUSER_001. So với lượt 2, cả 189 ô A–I đều khớp. Sau đợt cập nhật sheet, dò lại cột A và đọc đúng A288:I308 lúc 19:42:25 GMT+7. Vị trí và cả 189 ô vẫn khớp lần đọc 15:14:59. 21 mã xuất hiện đúng một lần và khớp tên hàm, tag TC_ID, tiền tố DisplayName, tag Scenario Type và tag thiết bị. Các ca kế thừa tag TCEDG. [Testcases A288:I308](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A288:I308)

### Xác nhận sửa các mục còn mở

| Mã | Kết quả | Đối chiếu |
|---|---|---|
| R2 | Đạt | Chỉ ghép GET bắt đầu trong 1,5 giây sau DOM click. Riêng Services bấm ở khoảng 3–5 giây sau GET vừa ghi và dừng nhận request khi đủ 8 giây từ GET đó. Cửa sổ chờ response 20 giây chỉ áp dụng cho request được ghép. Giữ phép kiểm giờ cập nhật, mốc mở trang và document. |
| R3 | Đạt | Hàm nhận diện dùng marker trong chính match URL `rtsp://***@…`. Marker nằm ở phần chữ khác cùng dòng không làm match đạt. Rà URL thô và giá trị mật khẩu giữ thông báo cố định, artifact toàn phiên vẫn tắt và tệp tạm tải về được dọn. TC017 chờ fixture để chạy đến tệp và API. |
| R5 | Đạt | RAM đọc riêng node header/summary, giữ ranh giới giữa dung lượng và phần trăm. Dùng đường stroke Area hoặc Line thật, hover cả hai đầu dữ liệu và so mốc mẫu ở độ phân giải phút. Sau Refresh so riêng mốc cuối trục và điểm cuối dữ liệu. TC018 đi qua bước 3–4, TC019 chờ mẫu đối chứng để chạy đến biểu đồ. |

Đã kiểm các thay đổi chung với mốc review trước. Giữ API theo GET. Đường đọc Docker của 014 không đổi và chỉ đọc khi có alias SSH đã cấu hình. Các lượt dùng thao tác đọc và UI kiểm Cancel/Esc. Kết luận Đạt áp dụng cho phần automation đã review. Điểm dừng fixture và phần còn thiếu triển khai nằm trong bàn giao.

### Kết quả chạy

Compile và `git diff --check` đạt. Desktop Chrome headless ở 1440×900. Hai ca mobile dùng Chromium Android và WebKit iOS ở 390×844 rồi 844×390. Lượt code kết thúc 15:12:52 GMT+7, sau đó review dùng tài khoản nối tiếp theo PB-012.

| Lượt | GMT+7 | Lệnh và phạm vi |
|---|---|---|
| Package | 15:14:49–15:19:25 | `gradlew.bat :tests:compileTestKotlin :tests:test --tests "com.nextrobotics.swinefarm.tests.edge.*" --rerun` |
| Tag | 15:24:33–15:29:00 | `gradlew.bat :tests:test -PincludeTags=TCEDG --rerun` |
| Chạy lại 1 | 15:29:11–15:30:49 | `gradlew.bat :tests:test --rerun` với tám bộ lọc `--tests` theo class và TC_ID. |
| Chạy lại 2 | 15:30:59–15:32:34 | Tám bộ lọc như lượt chạy lại đầu, trên cùng hash. |

Package và tag chọn đúng 21 ID và cùng đạt **4 Pass · 8 Fail · 0 Skip · 9 Blocked**. Gradle ghi Blocked dưới dạng skipped khi ca dừng bằng TestAbortedException. Cả tám Fail tái hiện cùng bước qua hai lượt chạy lại. Secret scan tự động đạt ở mỗi lượt, quét 4 khóa.

| TC_ID | Lần 1 (package và tag) | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001–003, 011 | Pass | — | — | 003 nhận đúng Refresh ở cả ba tab. 011 khớp đủ 13 dịch vụ giữa API và bảng. |
| 004 | Fail | Fail | Fail | Bước 1 còn trường thông tin trống hoặc giá trị không hợp lệ. Cần mẫu máy Edge và phiên bản/commit để đối chiếu từ bước 3. |
| 005 | Blocked | — | — | Bước 2 cần mẫu docker ps, lscpu, free, nvidia-smi và df trên Edge cùng lượt đo. |
| 006–007 | Fail | Fail | Fail | Bước 3 và bước 1 tương ứng. Số Deployment disk dưới 85% vẫn hiện vàng. Các bước sau chờ quyền dừng/bật PPE hoặc thay đổi và hoàn trả tải đĩa. |
| 008 | Blocked | — | — | Bước 1 cần hai ổ dưới 85%. Từ bước 2 cần cách giả lập 89/90% RAM, 84/85 °C GPU rồi khôi phục trên fixture cô lập. |
| 009 | Blocked | — | — | Bước 2 chờ quyền dừng PPE, ghi giờ dừng và exit code, rồi kiểm bật qua UI. |
| 010 | Fail | Fail | Fail | Bước 1, User Management xác nhận Farm Manager nhưng phiên thiếu menu Edge Devices. Từ bước 6 còn cần hợp đồng API và quyền thử restart trên fixture cô lập. |
| 012 | Blocked | — | — | Bước 2 thiếu docker inspect/stats FaceID. Bước 5–8 cần fixture PPE cô lập và quyền dừng/bật lại. |
| 013 | Blocked | — | — | Bước 2 chờ quyền dừng PPE, mốc đo polling và lần bật lại từ UI. |
| 014 | Blocked | — | — | Bước 9 cần alias SSH để đọc StartedAt Docker trước/sau. Hộp hủy, Esc và GET StartedAt đã qua. |
| 015 | Blocked | — | — | Bước 1 thiếu StartedAt T0. Bước 2–9 chờ hợp đồng API/audit log và quyền thử restart cô lập. |
| 016 | Fail | Fail | Fail | Bước 4 còn mã điều khiển màu trong dòng log đọc từ DOM. |
| 017 | Blocked | — | — | Bước 2 cần dòng có URL camera fixture và dữ liệu nhận diện qua EnvConfig. UI đã rà URL thô. Kiểm .log và GET chờ cùng fixture cùng dòng mới sau 10 giây. |
| 018 | Fail | Fail | Fail | Qua bước 3 RAM và bước 4 GPU. Bước 5 Deployment disk thiếu loại ổ và mount /, mô tả vẫn là VI ở chế độ EN. |
| 019 | Blocked | — | — | Bước 2 cần đối chứng lscpu/loadavg/free/nvidia-smi/df và xác nhận Edge chạy ít nhất một giờ. Còn chờ phép đối chiếu chart sau Refresh với mẫu này. |
| 020–021 | Fail | Fail | Fail | Bước 3 thanh tab không cuộn trong khung, bước 6 hộp Restart chưa phủ ngang. Hai profile giả lập tái hiện cùng hành vi, còn lượt thiết bị thật. |

### Phân loại TC lỗi

| TC_ID | Phân loại | Lý do |
|---|---|---|
| 004 | Dữ liệu hiển thị trên web test | Điều kiện bảy trường có giá trị chưa đạt. Chờ nguồn máy Edge để xác định phần metadata thiếu. |
| 006–007, 010, 016 | Chênh lệch sản phẩm so với Expected | Màu dưới ngưỡng, quyền menu và mã điều khiển màu tái hiện qua bốn lượt. |
| 018 | Chênh lệch sản phẩm ở bước 5 | Đã sửa parser RAM. XML xác nhận cả phép kiểm loại ổ, mount và mô tả chưa đạt. Probe của lượt code thấy dấu — và mô tả tiếng Việt ở chế độ EN. |
| 020–021 | Chênh lệch UI trên profile giả lập | Cùng hai lỗi bố cục ở Chromium Android và iOS WebKit. |

### Đề xuất thêm vào PLAYBOOK

- Giữ cách đọc dữ liệu biểu đồ theo đường dữ liệu và tooltip đã ghi trong PLAYBOOK. Trục thời gian dùng để đối chiếu khung giờ hiển thị.

### Việc tiếp theo cho ChatGPT

Cấp mẫu lệnh máy Edge, alias SSH đọc, camera fixture, hợp đồng API/audit log và quyền thao tác trên fixture cô lập theo từng ca. Bổ sung các bước đổi trạng thái còn thiếu triển khai ở bàn giao trước khi chạy các bước đó. Sau khi web test khớp Expected, kiểm lại trên Android Chrome, iOS Safari và web HTTPS trong mạng trại theo sheet.
