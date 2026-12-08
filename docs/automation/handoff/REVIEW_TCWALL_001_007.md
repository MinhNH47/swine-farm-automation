# Review TCWALL_001_007

Commit code `8e4d34f5bebc3201b9bcefae9b04c2f8998fef78` · 08/12/2026 · **Đạt** review automation. Lượt chạy lại sau khi xác minh hai mã có **0 Pass · 0 Fail · 0 Skip · 7 Blocked** vì camera Online chưa gán Edge.

## Lượt 1 — đối chiếu Testcases

Commit code `307d7f170332ce28eaf102d6e8ed42aaf07cbc89` · Commit review `3484455bfb45f061e3ffede5bd684d2f6fdf637c` · **Cần sửa**

Đọc độc lập `A25:A32`, `A215:A228` và `A219:I225` lúc 14:36 GMT+7. Đọc lại `A219:I225` lúc 14:53, nội dung khớp. Header `TC_ID` ở dòng 29. Bảy mã từ `TCWALL_001` đến `TCWALL_007` khớp tên hàm, tag và tiền tố DisplayName. Cả bảy ca có tag `TCWALL` và `HappyCase`. Không tìm thấy mục Camera Wall trong changelog requirement ở commit gốc. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A219:I225)

| TC_ID | Đối chiếu E–I |
|---|---|
| TCWALL_001 | Có kiểm URL, màu sidebar, đầu trang, box, màu số, hình học lưới 1440×900, chân và các thành phần trên ô Online, số camera và Total từ API. Bước 2 và 7 có điều kiện chờ dev xác nhận. |
| TCWALL_002 | Có kiểm tiêu đề, phụ đề, bốn box, ba lựa chọn lọc, hai loại ô, modal, bảng và từng lần đổi ngôn ngữ. R1, R2 và R6 còn hở ở bước 5, 8 và cửa sổ quan sát request. |
| TCWALL_003 | Có kiểm hai bất biến, hai API, Camera Management và Dashboard. R3 và R4 ảnh hưởng phép đối chiếu box và phân loại contract. |
| TCWALL_004 | Đúng luồng Offline Only → List → With Alerts → All Cameras. Kiểm bốn box ở bước 2, tập mã API và trường hợp 0 dòng ở bước 4. R3 ảnh hưởng số box ban đầu. |
| TCWALL_005 | Kiểm màu nhóm nút, nền nút chọn và hai icon. Chuyển Grid → List → Grid, giữ bộ lọc, chỉ hiện camera Offline và giữ document. |
| TCWALL_006 | Có kiểm hình học, màu/alpha, thời gian phát, khung hình, tab mới, đồng hồ 5 giây và API. R5 cần xác nhận sự kiện phát bắt đầu sau Play. |
| TCWALL_007 | Có kiểm màu, nhãn, icon, dấu giờ, Play, Console, lưới, bộ lọc và API. R2 còn hở ở điều kiện không mở modal. |

## Kết quả chạy

Checkout đúng hash trên worktree review. `:tests:compileTestKotlin` đạt. Ca đầu và cuối của lượt package chạy 14:54:37–14:54:48 GMT+7, lượt tag chạy 14:54:52–14:55:01 GMT+7. Hai lượt bắt đầu sau khi code kết thúc lúc 14:52:45. Secret scan tự động đều đạt với bốn khóa mật khẩu.

| Lượt | Pass | Fail | Skip | Blocked |
|---|---:|---:|---:|---:|
| `:tests:test --tests "com.nextrobotics.swinefarm.tests.wall.*"` | 0 | 0 | 0 | 7 |
| `:tests:test -PincludeTags=TCWALL` | 0 | 0 | 0 | 7 |

| TC_ID | Lần 1 · Package | Lần 2 · Tag | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCWALL_001 | Blocked | Blocked | — | Trước bước 1 thiếu mã camera Online. Bước 2 còn chờ phụ đề EN và bước 7 chờ trường trạng thái theo dev. |
| TCWALL_002 | Blocked | Blocked | — | Trước bước 1 thiếu mã camera Online. Cần cả hai camera để kiểm ô, modal và bảng. |
| TCWALL_003 | Blocked | Blocked | — | Trước bước 1 thiếu mã camera Online. Cần đủ fixture để đọc và so dữ liệu qua các màn hình. |
| TCWALL_004 | Blocked | Blocked | — | Trước bước 1 thiếu mã camera Online. Cần fixture Offline ổn định để kiểm lưới và List. |
| TCWALL_005 | Blocked | Blocked | — | Trước bước 1 thiếu mã camera Online. Cần fixture Offline để đổi chế độ khi đang lọc. |
| TCWALL_006 | Blocked | Blocked | — | Trước bước 1 thiếu mã camera Online có hình để kiểm Play và đồng hồ. |
| TCWALL_007 | Blocked | Blocked | — | Trước bước 1 thiếu mã camera Online. Cần fixture Offline ổn định để bấm vào ô và kiểm Console. |

Allure xác nhận cả bảy dừng do thiếu `SF_TCWALL_ONLINE_CAMERA_ID`. Cả hai lượt dùng cấu hình chung qua `ENV_FILE`. Kết quả `SKIPPED` của Gradle tương ứng với Blocked do JUnit abort ở pre-condition. Không có ca Fail để lặp lại hai lần.

## Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Logic | `CameraWallTest.kt:135`, `:155`, `:613` | TCWALL_002 bước 5 chỉ kiểm chữ, thiếu chấm của badge `● TRỰC TIẾP`. Bước 8 bỏ lọt nhãn EN chưa liệt kê khi chỉ có một từ hoặc chứa số/dấu câu. | Giữ nguyên ba dòng modal, bỏ chấm badge hoặc thêm nút VI có nhãn `Retry` hay `Open camera 12`. Các assertion hiện tại vẫn đạt. | Kiểm chấm trong modal. Rà cả nhãn nút và nội dung UI có thể dịch, dùng danh sách ngoại lệ của sheet cho tên, mã camera và thuật ngữ. |
| R2 | Cao | Logic | `CameraWallPage.kt:196`, `CameraWallTest.kt:361` | Locator modal yêu cầu thẻ `video`. TCWALL_007 bước 3 có thể đạt dù bấm ô mở khung lớn Offline rỗng video. TCWALL_002 cũng dùng locator này để kiểm văn bản modal. | Mở một khung phóng to có trạng thái mất tín hiệu hoặc chờ tải trước khi gắn video. `modalVisible()` trả false trong lúc khung hiện. | Nhận diện vùng modal bằng cấu trúc hoặc ngữ nghĩa của khung, độc lập với video. |
| R3 | Trung bình | Luồng | `CameraWallTest.kt:168`, `:216`, `:418`, `:424` | TCWALL_003 và 004 có thể chụp bốn box ngay lúc còn số 0 tạm. `openWall` chờ heading, `metrics` chờ số phần tử và đọc số, nên cả hai đều có thể xong trước GET cameras. | Cho API tải chậm khi heading và box đã hiện. Khi GET thành công, phép so ở bước 2 lệch dù UI đã cập nhật đúng. | Chờ Camera Wall tải xong dữ liệu camera bằng tín hiệu API/UI rồi mới chụp box. |
| R4 | Trung bình | Logic | `CameraWallTest.kt:381`, `:392`, `:410` | Nếu tên trường trạng thái đổi và cấu hình chưa có trường mới, preflight có thể abort lỗi fixture ở bước 1. Bước 2 của TCWALL_003 sẽ không báo tên trường thực tế theo yêu cầu. | Với fixture ID và Edge hợp lệ, đổi khóa `status` trong response thành một trường trạng thái khác. `verifyFixture` nhận null và abort trước khi đọc `statusFields`. | Kiểm nhận diện schema trước khi phân loại tình trạng fixture. Nêu trường thực tế và bước lệch contract trong kết quả. |
| R5 | Cao | Logic | `CameraWallTest.kt:302` | Nếu video đang phát trước thao tác và nút Play vẫn hiện, thời gian phát tiếp tục tăng đủ để TCWALL_006 bước 3 đạt dù nút không hoạt động. | Giữ Play hiện, cho video đang phát và bỏ handler click. `playbackPosition()` vẫn lớn hơn mốc `beforePlay`. | Kiểm trạng thái trước khi bấm, rồi yêu cầu có khung hình và thời gian phát tăng sau bấm trong cùng ngân sách 10 giây. Giữ theo dõi mở tab qua cửa sổ kiểm phát. |
| R6 | Trung bình | Luồng | `CameraWallTest.kt:499` | TCWALL_002 có thể quy request nền cho thao tác đổi ngôn ngữ. Bộ ghi hiện lấy mọi request `/api` trong 1,5 giây sau bấm. PB-012 ghi nhận hoạt động nền vài giây một lần. | Một request polling theo chu kỳ chạy đúng lúc đổi EN/VI. Assertion lỗi dù thao tác không gọi API. | Chờ tải bước trước ổn định và có căn cứ phân biệt request nền với request sinh do đổi ngôn ngữ. Giữ kiểm theo request start để bao cả request chậm hoặc lỗi. |

## Phân loại TC lỗi và phần còn chờ

| TC_ID | Topic code phân loại | Review xác nhận | Lý do |
|---|---|---|---|
| TCWALL_001–007 | Blocked | Blocked · dữ liệu | Cần `SF_TCWALL_ONLINE_CAMERA_ID` có hình và `SF_TCWALL_OFFLINE_CAMERA_ID` ổn định, cả hai đã gán Edge. Cấu hình theo mã do dev xác nhận rồi chạy lại theo lượt PB-012. |
| TCWALL_001 bước 2, 7 | Chờ dev xác nhận | Chờ requirement | Bàn giao code quan sát phụ đề `Live view of all cameras` và hai khóa phản hồi `items[].status`, `items[].streamStatus`. Cần chốt `SF_TCWALL_EN_SUBTITLE` và `SF_TCWALL_STATUS_FIELD`. |
| TCWALL_003 bước 3 | Ghi nhận structure API | Đối chiếu tĩnh | Bàn giao code quan sát `kpi.activeCameras` và `kpi.offlineCameras`. Hai tên trường khớp sheet và nằm trong `kpi`. Chưa chạy đến bước này trên fixture thật. |
| R1–R6 | — | Lỗi hoặc rủi ro test khi chạy đủ fixture | Các nhận định dựa trên nhánh điều kiện và selector tại hash review. Nhóm chạy dừng trước UI vì fixture. |

Rà tệp thay đổi không thấy dữ liệu mật khẩu, cấu hình thật, trace hay report. API camera và Dashboard chỉ đọc, qua client và `EnvConfig`. Test đi qua Page Object, dùng NetworkRecorder và ConsoleCollector theo phiên. Không thấy Playwright `Page` hoặc `Locator` được gọi trực tiếp trong test class. `:tests:secretScan` chạy riêng trước commit review.

## Đề xuất thêm vào PLAYBOOK

- Đọc tín hiệu Camera Wall đã nạp dữ liệu trước khi chụp số box. Dùng locator khung xem lớn không phụ thuộc video khi kiểm thao tác trên camera Offline.

## Việc tiếp theo

Sửa R1–R6 và chuyển hash code mới để review độc lập chạy lại. Khi dev đã cấp fixture và xác nhận hai giá trị EN/contract, chạy theo package, tag, rồi chạy riêng mỗi ca Fail thêm hai lần trên cùng hash.

## Lượt 2 — kiểm các mục sửa

Commit code `dc47ba09275642bd734b1b2ab90271d8b9bb163e` · Commit review `443967f49c60da236c80de24e191bb3dd0d12da6` · **Cần sửa** R1 và R6. Đọc lại `Testcases!A219:I225` lúc 15:00 GMT+7, các mã và nội dung khớp lượt 1. Compile đạt. Xác nhận lượt code kết thúc lúc 14:59:46 GMT+7 trước khi bắt đầu lượt review.

| Lượt | Giờ ca đầu đến ca cuối GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| Package | 15:00:40–15:00:50 | 0 | 0 | 0 | 7 |
| Tag `TCWALL` | 15:00:53–15:01:03 | 0 | 0 | 0 | 7 |

Cả bảy TC dừng trước bước 1 vì `SF_TCWALL_ONLINE_CAMERA_ID`. Không có ca Fail cần chạy lại. Cả hai secret scan tự động đạt với bốn khóa mật khẩu.

| Mã | Kết quả đối chiếu |
|---|---|
| R1 | Cần sửa tiếp. Kiểm badge mới lấy `span.rounded-full` rồi kiểm phần tử cha, nên dot bị ẩn bằng CSS vẫn qua. Bộ lọc chữ thấy được `Retry` và `Open camera 12`, nhưng hiện quy cả cụm VI không dấu như `Khu A` hoặc `Kho` thành EN. |
| R2 | Đã sửa. Locator nhận diện khung có role hoặc backdrop cụ thể, kể cả trước khi gắn video. |
| R3 | Đã sửa. Chờ có ô camera trong lưới trước khi đọc số box của các ca đối chiếu. |
| R4 | Đã sửa. Preflight có thể dùng trạng thái đã nhận diện để xác minh fixture, tách phần kiểm trường theo contract với số bước và các khóa thực tế trong thông báo. |
| R5 | Đã sửa. Kiểm video chưa phát trước bấm, sau đó lấy mốc khung hình và thời gian tiến, giữ bộ đếm tab qua bước đồng hồ. |
| R6 | Cần sửa tiếp. Hai cửa sổ nền mỗi cửa sổ 1,5 giây, trong khi thuật toán cần hai request cùng cửa sổ để tính chu kỳ. Poll ổn định mỗi 2 giây vẫn bị báo là request do đổi ngôn ngữ. |

| Mã lỗi còn mở | Mức | Loại | File:dòng | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|
| R1 | Cao | Logic | `CameraWallPage.kt:144`, `CameraWallTest.kt:561` | Ẩn chấm modal bằng CSS, giữ phần tử cha hiện. Dùng khu vực tên `Khu A` để kiểm phần rà chữ VI. | Kiểm hiển thị của chính dấu chấm. Phân biệt chữ giao diện cần dịch với dữ liệu khu vực và nhận diện từ VI không dấu hợp lệ. |
| R6 | Trung bình | Luồng | `CameraWallTest.kt:529`, `:547` | Poll cùng API đều mỗi 2 giây với một lần rơi vào cửa sổ bấm đổi ngôn ngữ. Không có hai poll trong một cửa sổ nền 1,5 giây. | Thu đủ mẫu nền theo nhịp thực tế hoặc dùng bằng chứng trigger, rồi vẫn báo request thừa. |

Chuyển hai phát hiện còn mở cho agent code. `:tests:secretScan` chạy riêng trước commit review lượt 2.

## Lượt 3 — kết luận

Checkout `8e4d34f5bebc3201b9bcefae9b04c2f8998fef78` trên worktree review. Đọc lại độc lập `Testcases!A219:I225` lúc 15:05 GMT+7. Nội dung khớp lượt 1. Rà diff từ commit gốc và hai lượt sửa. Xác nhận R2–R5 giữ nguyên và R1, R6 đã sửa.

| Mã | Bằng chứng trên code cuối |
|---|---|
| R1 | Locator kiểm chính dấu chấm cạnh nhãn LIVE VI, gồm visibility và opacity. Phần rà chữ thu text node của giao diện và title/aria-label của nút. Node dữ liệu ở tên, mã và vị trí camera được nhận diện theo cấu trúc nên `Khu A` không bị quy thành nhãn EN. Chuỗi `Retry` và `Open camera 12` trong nút hoặc nội dung giao diện vẫn bị phát hiện. Modal và dropdown được kiểm theo nội dung riêng. |
| R6 | Quan sát request bắt đầu trước và sau mỗi lần đổi ngôn ngữ. Cửa sổ nền 12 giây hai phía của nhịp cần xác minh. Phép đối chiếu độc lập trên chuỗi thời điểm cho thấy poll đều 2, 5 và 6 giây khớp nhịp, còn request dư cùng method/path/loại tài nguyên bị phát hiện. `documentIdentity` và request document được kiểm riêng cho từng thao tác. |

Compile `:tests:compileTestKotlin` đạt. Lượt code kết thúc lúc 15:04:11 GMT+7 trước lượt review. Secret scan tự động sau hai bộ lọc và lượt riêng trước commit review đều đạt với bốn khóa mật khẩu.

| Lượt | Giờ ca đầu đến ca cuối GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| `gradlew.bat :tests:test --tests "com.nextrobotics.swinefarm.tests.wall.*"` | 15:05:14–15:05:23 | 0 | 0 | 0 | 7 |
| `gradlew.bat :tests:test -PincludeTags=TCWALL` | 15:05:27–15:05:36 | 0 | 0 | 0 | 7 |

Allure xác nhận đủ bảy mã trong cả hai lượt. Cả bảy dừng trước bước 1 do thiếu `SF_TCWALL_ONLINE_CAMERA_ID`. Bảng bước dừng và các điều kiện tiếp theo của lượt 1 còn áp dụng. Không có ca Fail để lặp lại hai lần. Các bước UI/API nằm sau pre-condition còn chờ chạy trên fixture thật.

**Kết luận Đạt.** R1–R6 đã xử lý. Dev cấp hai mã camera khác nhau, cả hai có Edge, một Online có hình và một Offline ổn định. Nếu cần thao tác vật lý để giữ trạng thái Offline, phối hợp dev trước lượt chạy. Riêng TCWALL_001 còn chờ xác nhận nguyên văn phụ đề EN ở bước 2 và tên trường trạng thái API ở bước 7. Chạy lại theo package và tag khi đủ dữ liệu. Với một ca Fail, chạy lại riêng ca đó thêm hai lần trên cùng hash và ghi đúng bước sai Expected.

## Lượt 4 — xác minh fixture và chạy lại

Commit kiểm `5b3b0fd03851e5f7b0545a4ad6bb64c0dc73d016` · **Đạt** review automation. Diff so với `f850ebd` chỉ cập nhật playbook, trạng thái và bàn giao. Đọc độc lập cột A và `Testcases!A219:I225` lúc 16:02 GMT+7, nội dung bảy ca khớp lượt 1. Lượt code kết thúc 16:05:40 GMT+7 trước khi review dùng tài khoản chung. Compile đạt. Dùng `--rerun` để thực thi test với cấu hình fixture hiện tại.

| Lượt | Giờ ca đầu đến ca cuối GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| Package `com.nextrobotics.swinefarm.tests.wall.*` | 16:08:03–16:08:27 | 0 | 0 | 0 | 7 |
| Tag `TCWALL` | 16:08:31–16:08:55 | 0 | 0 | 0 | 7 |

Allure xác nhận cả bảy ca tìm đến bước xác minh camera Online và dừng trước bước 1 tại điều kiện Edge. Hai secret scan tự động và lần quét riêng trước commit review đạt với bốn khóa mật khẩu. Không có ca Fail để chạy lại hai lần.

Khảo sát độc lập chỉ đọc lúc 16:09:07–16:09:25 GMT+7. `GET /api/cameras` trả 200 và có đúng một bản ghi cho mỗi mã fixture đã cấu hình. Tổng 12 camera gồm 11 Online và 1 Offline. Số camera gán Edge là 0. `items[].status` và `items[].streamStatus` bằng nhau trên 12 bản ghi. Giá trị từ trường `status` khớp nhãn `Trực tuyến` và `Ngoại tuyến` trong bảng của `Màn hình camera` như Rin xác nhận. Dữ liệu quan sát chưa phân biệt được trường frontend dùng để render. Trong 10 giây quan sát camera Online, không thấy nút Play hoặc video phát với khung hình đã giải mã. Điều kiện fixture của TCWALL_006 còn thiếu nên chưa kết luận lỗi sản phẩm. Phụ đề EN quan sát thấy `Live view of all cameras` và còn chờ xác nhận ở TCWALL_001 bước 2. Diff bàn giao và báo cáo không chứa chuỗi RTSP hoặc giá trị bí mật.

Đã cấu hình hai mã và dùng trường trạng thái `status` theo kết quả đối chiếu web. Dev cần gán Edge và xác nhận luồng Online có hình, duy trì camera Offline ổn định theo Testcases. Khi fixture đủ điều kiện, chạy lại package/tag và chạy thêm hai lần cho từng ca Fail.
