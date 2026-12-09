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
