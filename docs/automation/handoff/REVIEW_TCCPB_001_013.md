# Review TCCPB_001–013

## Lượt 1

Commit `b69673ab12659f5695e753bcc3929fd77a89449a` · Ngày 07/12/2026 · Kết luận **Cần sửa**

### Đối chiếu Testcases

Dò độc lập `A25:A33` và `A225:A257`, xác nhận header dòng 29 và nhóm ở dòng 235–247. Đọc `A235:I247` khoảng 12:40 GMT+7 và đọc lại khi nhận commit khoảng 13:14 GMT+7, giá trị hiển thị trùng nhau. Changelog ở mốc gốc chưa có mục CPB. [Swine Farm TestCases](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A235:I247)

| TC_ID | Đối chiếu bước và Expected |
|---|---|
| 001 | Bước 1–3 kiểm mốc 10 giây, route, nền mục sidebar, tiêu đề, phụ đề và màu icon. Bước 4–7 đo hai cột, thứ tự khối, dropdown và lịch, trạng thái chưa chọn, công tắc ghi/lưu và Console. Bước 4 còn cần nhãn dev. |
| 002 | Bước 1–4 chuyển VI, giữ document, kiểm đầu trang và khung chưa chọn, Camera và lịch. Bước 5–9 có kiểm nguồn ghi liên tục và nguồn rỗng trong ngày khác, đối chiếu nhãn, ngày, timeline và thông báo. Bước 10 kiểm từng lần chuyển và request đồng thời, còn R2 về chữ EN lẫn trong dòng VI. |
| 003 | Bước 1–5 kiểm hai khu vực, thứ tự chọn, dạng mã · tên, đổi hướng dẫn và xóa camera khi chuyển khu vực. Bước 6–8 đọc tab Camera Management, gọi GET và so số lượng, mã, tên, zone. Assertion bắt thiếu literal `cameraId` riêng với đối chiếu mã qua `id`. Xác nhận lại với hai khu vực dev cấp. |
| 004 | Bước 1–4 kiểm hôm nay, trạng thái khung phát, chú thích và màu mẫu. Bước 5–8 đủ 48 khoảng, 13 mốc cách nhau hai giờ, vạch giờ ±1 phút, màu ô đã qua, nét đứt ô tương lai và số đếm. Xem R4 về nhãn số đếm. |
| 005 | Bước 1–2 dùng ô 06:30–07:00, đo khung hình có dữ liệu và vị trí media tiến trong 10 giây. Bước 3–8 kiểm ngày/giờ UTC+7, định dạng và vị trí overlay, nhịp đồng hồ, mốc 5 phút và ba màu thanh tiến độ, màu ô đang phát. |
| 006 | Bước 1–3 kiểm phát, control và màu. Bước 4–7 đo pause/resume qua vị trí, đồng hồ và bốn tốc độ thực. Bước 8–11 kiểm đúng đoạn trước/sau, toàn màn hình và Esc, Console. Bước 2 còn thiếu hình học theo R3. |
| 007 | Bước 1–4 phát, tua đến 06:40, pause chụp P0 và bắt đầu quan sát mạng. Bước 5–10 kiểm nhãn từng lần, tổng +10, +30, +60, +90, −10, −30, marker và giờ đích cuối P0 +60 giây. Cần sửa mốc đồng hồ của Media theo R5. |
| 008 | Bước 1 xác minh metadata đúng ngày và khoảng giờ, kiểm ba kiểu ô. Bước 2–4 đọc tooltip và theo dõi 10 giây kể từ phần 11:10–11:30. Bước 5–8 dừng, hover/click đúng hai ô rỗng hoặc chưa tới, giữ đoạn đang chọn và Console. |
| 009 | Bước 1–3 xác minh ngày theo Việt Nam, màu ngày chọn, tháng, cột Chủ nhật và ghi chú. Bước 4–7 đổi ba ngày, kiểm màu và trạng thái timeline, số 48 của hôm qua và vạch giờ của hôm nay. Xem R4 về nhãn số đếm. |
| 010 | Bước 1–6 kiểm ngày đang chọn, màu #D1D5DC, khả năng bấm và giới hạn ba ngày. Bước 7–9 kiểm nút điều hướng và tháng trước. Ngày 07/12/2026 thuộc F244, không gặp biên tháng. Nếu mở rộng sang ngày 1–2, Rin cần chốt bước 8 vì tháng trước chứa ngày còn hạn theo bước 2. |
| 011 | Bước 1–2 xác minh hai ngày qua metadata, chọn đúng camera và ngày. Bước 3–6 kiểm trống, 48 ô xám, số 0 và lần click 08:00 không phát, rồi đổi sang ngày có ghi. Xem R4 về nhãn số đếm. |
| 012 | Bước 1–2 chạy thật với profile Android Chromium 390×844, kiểm menu, xếp dọc và bề ngang. Bước 3–9 có thao tác camera, chọn hôm nay, phát, đo bố cục, giữ phát sau 844×390 và pause. Cần fixture để thực thi bước 3–9. |
| 013 | Cùng bước với 012, dùng iOS WebKit 390×844 rồi 844×390. Cần fixture để thực thi bước 3–9. |

### Kết quả chạy

`git diff --check` và `gradlew.bat :tests:compileTestKotlin --rerun --no-build-cache` đạt. Dry run `gradlew.bat :tests:test -PincludeTags=TCCPB --test-dry-run` phát hiện đủ 13 TC_ID. Lượt test dùng năm nhóm `--tests "*TCCPB_00n"` trên đúng commit, lần 2 và 3 chỉ chạy lại 001–002. Dùng System Admin qua EnvConfig, Chrome headless 1440×900 và hai profile mobile theo tag, múi giờ Asia/Ho_Chi_Minh. Gradle init script cục bộ chỉ chỉ định tệp cấu hình gốc. Quét tự động sau mỗi lượt đạt với bốn khóa.

| Lượt | Bắt đầu – kết thúc GMT+7 |
|---|---|
| 001–003 | 13:14:28–13:14:53 |
| 004–005 | 13:14:53–13:15:01 |
| 006–008 | 13:15:01–13:15:08 |
| 009–011 | 13:15:08–13:15:16 |
| 012–013 | 13:15:16–13:15:27 |
| Chạy lại 001–002 lần 2 | 13:15:27–13:15:50 |
| Chạy lại 001–002 lần 3 | 13:15:50–13:16:13 |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001 | Fail | Fail | Fail | Bước 2 phụ đề hiện “Review recorded footage on a 24-hour timeline with fixed 30-minute slots”. Bước 5 khung ghi “Pick a segment to play it” và đã có điều khiển hoặc thanh tiến độ. Nhãn EN bước 4 chờ dev. |
| 002 | Fail | Fail | Fail | Bước 2 khung ghi “Bấm vào một đoạn để phát”. Bước 4 lịch ghi “December 2026” và “Su, Mo, Tu, We, Th, Fr, Sa”. Bước 5–10 chờ hai fixture theo sheet và chạy qua các bước đầu. |
| 003 | Blocked | — | — | Bước 1 thiếu `SF_CPB_ZONE_1/2` do dev xác minh. Lượt code chẩn đoán GET 200 dùng `id` thay `cameraId`; lượt review chuẩn dừng ở guard fixture. |
| 004 | Blocked | — | — | Bước 1 thiếu camera Online ghi liên tục 3 ngày, chạy sau 02:00. Nhãn EN theo dev ở bước 2–3 và 8. |
| 005 | Blocked | — | — | Bước 1 thiếu camera ghi liên tục và ba đoạn sáng, chạy sau 07:30. Nhãn EN bước 3. |
| 006 | Blocked | — | — | Bước 1 thiếu camera và ba đoạn sáng, chạy sau 07:30. Nhãn tốc độ EN bước 2. |
| 007 | Blocked | — | — | Bước 1 thiếu camera và ba đoạn sáng, chạy sau 07:30. Nhãn báo tua EN bước 5–9. |
| 008 | Blocked | — | — | Bước 1 thiếu camera có khoảng rỗng 10:00–10:30 và phần ghi 11:10–11:30 trong ô 11:00–11:30. Chạy 11:30–23:30, nhãn tooltip EN. |
| 009 | Blocked | — | — | Bước 1 thiếu camera ghi liên tục, chạy từ ngày 3. Nhãn ngày/ghi chú EN bước 2. |
| 010 | Blocked | — | — | Bước 1 thiếu camera ghi liên tục. Ngày 07/12 phù hợp F244. |
| 011 | Blocked | — | — | Bước 1 thiếu camera và hai ngày còn hạn, một có ghi, một rỗng. Nhãn EN bước 6. |
| 012 | Blocked | — | — | Qua bước 1–2, thiếu camera bước 3. Chạy lại sau 07:30 với camera ghi liên tục. |
| 013 | Blocked | — | — | Qua bước 1–2, thiếu camera bước 3. Chạy lại sau 07:30 với camera ghi liên tục. |

**0 Pass · 2 Fail · 0 Skip · 11 Blocked.** JUnit biểu diễn Blocked bằng skipped có lý do. Cả hai Fail tái hiện trong hai lần chạy lại.

### Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả và cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|
| R1 | Trung bình | Luồng | `PlaybackLayoutTest.kt:29`, `PlaybackTestSupport.kt:123` | App tự lưu camera/ngày theo tài khoản. Cleanup chỉ có ở nhóm Layout. Khi 009–011 chọn ngày rồi lỗi, hoặc 004–008/012–013 chọn camera, lựa chọn đã lưu tồn tại cho lượt sau. Cleanup của Layout chưa bắt buộc xác nhận HTTP thành công. | Lưu và phục hồi lựa chọn workspace ở các ca điều chỉnh. Xác nhận phục hồi khi có thay đổi và cô lập các lượt dùng tài khoản chung. |
| R2 | Cao | Logic | `PlaybackLayoutTest.kt:126` | Bước 10 chỉ phát hiện dòng VI trùng toàn bộ một dòng EN. Dòng có tiền tố dịch nhưng nội dung EN còn lại có thể Pass. | Kiểm lại chữ VI của các khối sau lần chuyển cuối và nhận diện chữ EN sót trong dòng trộn, sau khi loại tên/mã camera. |
| R3 | Trung bình | Logic | `PlaybackVideoTest.kt:65`, `CameraPlaybackPage.kt:170` | Bước 2 dùng `leftOf` cho 5 nút, không đo cùng hàng, và chỉ kiểm tồn tại clock, tốc độ, fullscreen. Chuyển các điều khiển này sang vị trí khác vẫn có thể Pass. | Đo cùng hàng và thứ tự tương đối từ cụm tua/phát đến đồng hồ, nhãn/nút tốc độ và fullscreen. |
| R4 | Trung bình | Logic | `PlaybackTestSupport.kt:163`, `PlaybackCalendarTest.kt:56` | 004/009/011 lấy số bằng regex cố định `recorded slots` hoặc `slots recorded`. Nhãn dev hợp lệ như “48 segments with recordings” có thể Fail dù khớp `SF_CPB_EN_RECORDING_COUNT`. | Dùng mẫu `{count}` của nhãn EN để tách số đếm và so với số ô quan sát. |
| R5 | Trung bình | Logic | `PlaybackVideoTest.kt:249`, `PlaybackVideoTest.kt:266` | 007 lấy mốc khi `clickControl` trả về và thời điểm Java nhận callback Media. Request phát đúng 3 giây sau click ở trình duyệt có khả năng bị xếp là sớm nếu lệnh trả muộn. | Đo click và thời điểm bắt đầu request trong cùng miền thời gian, dùng tín hiệu từ trình duyệt và giữ thứ tự từng thao tác/request trong log. |

### Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| 001 | Lỗi sản phẩm | Lỗi sản phẩm theo sheet | Cùng ba chênh lệch ở cả ba lần, ngay trong trạng thái chưa chọn camera. |
| 002 | Lỗi sản phẩm | Lỗi sản phẩm theo sheet | Đổi sang VI, vẫn còn tháng và hàng thứ EN, thông báo khung phát khác nguyên văn. |
| 003 | Thiếu fixture | Thiếu dữ liệu đầu vào | Guard dừng trước bước 1. Chẩn đoán contract của lượt code cần lặp trên fixture được xác nhận. |
| 004–011 | Thiếu fixture | Thiếu dữ liệu đầu vào | Dừng trước phát/đổi ngày. Giờ chạy đã đáp ứng điều kiện giờ liên quan trên ngày 07/12. |
| 012–013 | Thiếu fixture | Thiếu dữ liệu đầu vào | Hai browser mobile đã chạy được qua bước 2, thiếu camera ở bước 3. |

### Đề xuất thêm vào PLAYBOOK

- Với workspace Playback lưu theo tài khoản, chụp lựa chọn trước thao tác và kiểm tín hiệu lưu khi phục hồi.
- Dùng mốc browser cho so sánh click và thời điểm bắt đầu tải Media ở ranh giới debounce 3 giây.

### Việc tiếp theo cho agent code

Xử lý R1–R5, giữ nguyên các Expected đã tái hiện và báo hash mới. Xác nhận lại nhóm chạy cùng các guard dữ liệu. Đối chiếu và kiểm chứng độc lập trên hash sửa tiếp theo.

## Lượt 2

Commit `061f97bca226ebb4b3ce64a7e835b7b591d2f08e` · Ngày 07/12/2026 · Kết luận **Đạt về automation**

### Đối chiếu Testcases và xử lý R1–R5

Đọc lại `Testcases!A235:I247` lúc 14:34 GMT+7. Giá trị hiển thị khớp lượt 1. Không còn mục yêu cầu sửa code trong phạm vi review. [Swine Farm TestCases](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A235:I247)

| Mã | Kết quả | Kiểm chứng |
|---|---|---|
| R1 | Đã sửa | Các ca chọn camera/ngày chụp GET workspace thật và đợi UI khớp trước khi đổi. Teardown qua UI, xác nhận phản hồi ghi 2xx khi có thay đổi, rồi reload và đọc lại GET. Log độc lập của 001 và 002 ghi xác minh workspace sau khi Fail. Mẫu A ghi thêm probe code đổi và phục hồi cả camera lẫn ngày đã qua. Khi GET trả ngày rỗng, phép so dùng ngày hiệu lực của lượt chạy tại Việt Nam. |
| R2 | Đã sửa | 002 kiểm lại các nhãn ở từng khối sau lần trở về VI và dò các từ đã hiện ở EN, kể cả trong dòng VI/EN. Đọc văn bản nhìn thấy và option đang chọn, loại dữ liệu được phép là tên và mã camera cùng thuật ngữ dùng chung. Bước 10 chưa tới trong lượt live. |
| R3 | Đã sửa | `leftOf` đã kiểm giao nhau theo chiều dọc cho từng cặp ở lượt 1. Lượt 2 bổ sung kiểm mọi phần tử cùng hàng với nút đầu, nằm dưới tiến độ, đứng theo thứ tự qua đồng hồ, nhãn và nhóm tốc độ rồi tới fullscreen. Chờ fixture để đo khi phát. |
| R4 | Đã sửa | 004, 009 và 011 đọc số đếm dựa trên vị trí `{count}` trong chuỗi EN do dev cấp. Mẫu nhận đúng một chỗ giữ số; thiếu mẫu được ghi Blocked ở bước cần số đếm. |
| R5 | Đã sửa | 007 lấy timestamp của DOM click và start time Media trong cùng đơn vị epoch mili giây, kiểm khoảng cách lần bấm, thứ tự và ngưỡng 3 giây. Request bị hủy hoặc chờ vẫn nằm trong tập quan sát. Thiếu timestamp thì ca không thể đạt. Mẫu A ghi phép đo Chromium cục bộ ở hai biên 2,7 và 3 giây và trường hợp cancel. Ca live còn chờ fixture. |

Đã rà lại metadata cho camera Online ghi liên tục đến hết ô hoàn tất hôm nay, ngày có ghi và ngày rỗng của cùng camera, và các khoảng 10:00–10:30, 11:00–11:10 và 11:10–11:30 của fixture ghi thiếu. Các guard cần dữ liệu dev thật mới chạy đến bước video và đổi ngày. Với 010, ngày 07/12/2026 đáp ứng cửa sổ F244; tình huống ngày 1–2 ở lượt 1 vẫn là điểm cần Rin chốt nếu mở rộng phạm vi.

### Kết quả chạy

Compile và `git diff --check` đạt. Dry run theo package `com.nextrobotics.swinefarm.tests.playback.*` và tag `TCCPB` mỗi cách nhận đủ 13 TC_ID. Chạy năm nhóm với cùng cấu hình lượt 1, sau khi slot code đóng lúc 14:33:25 GMT+7. Quét tự động sau mỗi test và quét độc lập trước commit đều đạt, bốn khóa mật khẩu.

| Lượt | Bắt đầu – kết thúc GMT+7 |
|---|---|
| 001–003 | 14:35:18–14:35:48 |
| 004–005 | 14:35:48–14:35:56 |
| 006–008 | 14:35:56–14:36:03 |
| 009–011 | 14:36:03–14:36:11 |
| 012–013 | 14:36:11–14:36:21 |
| Chạy lại 001–002 lần 2 | 14:36:21–14:36:46 |
| Chạy lại 001–002 lần 3 | 14:36:46–14:37:10 |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001 | Fail | Fail | Fail | Lỗi sản phẩm bước 2 và 5 giữ nguyên như lượt 1. Chờ nhãn EN ở bước 4. |
| 002 | Fail | Fail | Fail | Lỗi sản phẩm bước 2 và 4 giữ nguyên như lượt 1. Bước 5–10 chờ fixture và vượt qua lỗi đầu ca. |
| 003 | Blocked | — | — | Bước 1, thiếu hai khu vực được dev xác nhận. Chẩn đoán lượt code ghi GET 200 dùng `id` thay `cameraId`; đối chiếu lại khi có hai khu vực. |
| 004–007 | Blocked | — | — | Bước 1, thiếu camera Online ghi ba ngày. 004 chạy sau 02:00. 005–007 chạy sau 07:30 khi đủ ba đoạn sáng. Cần các nhãn EN tương ứng. |
| 008 | Blocked | — | — | Bước 1, thiếu camera có bản ghi thiếu 11:10–11:30 và ô rỗng 10:00–10:30. Chạy sau 11:30, trước 23:30, kèm nhãn tooltip EN. |
| 009–010 | Blocked | — | — | Bước 1, thiếu camera Online ghi ba ngày. 009 chạy từ ngày 3 và cần nhãn EN. 010 chạy từ ngày 4 đến áp chót. |
| 011 | Blocked | — | — | Bước 1, thiếu camera với ngày rỗng và ngày có bản ghi trong hạn, kèm nhãn EN cho các bước 4 và 6. |
| 012–013 | Blocked | — | — | Android Chromium và iOS WebKit qua bước 1–2. Bước 3 chờ camera ghi liên tục và lượt chạy sau 07:30. |

**0 Pass · 2 Fail · 0 Skip · 11 Blocked.** Các lỗi sản phẩm 001–002 tái hiện giống nhau qua hai lượt chạy lại. Video, tua, toàn màn hình và xoay khi đang phát còn chờ fixture của dev.

### Việc tiếp theo

Cấp hai khu vực, camera và ngày đối chứng cùng nhãn EN theo mẫu A. Chạy lại test có fixture trong các cửa sổ GMT+7, rồi đối chiếu contract `cameraId` và kiểm lại 001–002 khi sản phẩm sửa.
