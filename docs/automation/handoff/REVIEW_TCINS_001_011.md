# Review TCINS_001_011

Commit: 310b06f0fd012d46187f3b62fa590af65a8a17cf · Ngày: 16/12/2026 · Kết luận: Đạt

## Lượt 1

Commit: d85d0a05ee1df3d7bbb08af11c46b1a1b12235cc · Ngày: 16/12/2026 · Kết luận: Cần sửa

Worktree review checkout đúng commit trên. Đọc độc lập cột A rồi A29:I39 lúc 09:51:23 và 10:05:15 ICT. Header `TC_ID` ở dòng 28, nhóm ở dòng 29–39 và TCLOG_001 ở dòng 40. Nội dung A–I của nhóm giữ nguyên giữa hai lượt đọc. Đối chiếu đủ 11 hàm `@Test`, tên hàm, tag TC_ID, tiền tố `@DisplayName`, Scenario Type và tag lớp `TCINS`. Thiếu, dư và trùng đều bằng 0. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A29:I39)

## Kết quả chạy

Compile đạt 10:03:38–10:03:41 ICT. `git diff --check f87735d` đạt. Lượt Chrome headless dùng tài khoản System Admin đã cấu hình cho TEST sau lượt code. Tài nguyên dùng chung gồm phiên đăng nhập trình duyệt, POST login và GET users ở web test. 007 dừng trước điều hướng vì thiếu allowlist. Các lượt này chưa dùng camera, event, Edge hoặc LAN trại. Lịch 16/12/2026 theo giờ Việt Nam.

| Lượt | Bắt đầu–kết thúc ICT | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| Package, 11 ca | 10:03:41–10:04:01 | 0 | 1 | 0 | 10 |
| Tag TCINS, 11 ca | 10:04:21–10:04:39 | 0 | 1 | 0 | 10 |
| Chạy lại 009 lần 1 | 10:04:39–10:04:52 | 0 | 1 | 0 | 0 |
| Chạy lại 009 lần 2 | 10:04:52–10:05:01 | 0 | 1 | 0 | 0 |

Chạy từ gốc worktree với `ENV_FILE` trỏ vào cấu hình gốc để EnvConfig tự nạp, `SF_HEADLESS=true` và profile TEST. Sau mỗi lượt, `:tests:secretScan` đạt với 4 khóa mật khẩu. JUnit ghi các ca dừng bằng assumption là skipped, bảng quy về Blocked.

```powershell
gradlew.bat :tests:compileTestKotlin
gradlew.bat :tests:test --tests "com.nextrobotics.swinefarm.tests.installation.*"
gradlew.bat :tests:test -PincludeTags=TCINS
gradlew.bat :tests:test --tests "*InstallationApplicationTest.TCINS_009" --rerun
gradlew.bat :tests:secretScan
```

| Môi trường | Phạm vi | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| Web test | 007, 009 | 0 | 1 | 0 | 1 |
| Chính thức TC1 | 001–009 | 0 | 0 | 0 | 9 |
| Chính thức TC2 | 001–009 | 0 | 0 | 0 | 9 |
| Hai URL trại | 010, 011 | 0 | 0 | 0 | 2 |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú đối chiếu Steps và Expected |
|---|---|---|---|---|
| TCINS_001 | Blocked | — | — | Bước 1–5 chờ URL HTTPS, LAN trại và Windows có Chrome/curl. Kiểm form, document HTTPS đầu và curl 200. Kiểm tay kết nối mạng bước 1, chỉ báo Chrome và Network bước 3–4. |
| TCINS_002 | Blocked | — | — | Bước 1–4 chờ URL, LAN, trust chain và Issued By/hạn dùng do dev cấp. So trạng thái Chrome/curl, issuer, SAN và ngày hết hạn. Certificate Viewer bước 2–3 kiểm tay. |
| TCINS_003 | Blocked | — | — | Bước 1–6 chờ URL HTTPS và OpenSSL hỗ trợ gửi hai bản TLS cũ. Chrome/curl kiểm giao thức hiện hành. OpenSSL tách peer alert sau ClientHello, client thiếu hỗ trợ và lỗi chưa kết luận. DevTools Security bước 2–3 kiểm tay. |
| TCINS_004 | Blocked | — | — | Bước 1–7 chờ URL/cổng HTTP trong LAN. Hai đường dẫn Chrome, POST giả và curl GET độc lập, kiểm status, Location và body. QA quan sát thanh địa chỉ bước 1–4. |
| TCINS_005 | Blocked | — | — | Bước 1–4 chờ URL HTTPS và LAN. Đọc HSTS max-age từ document Chrome và phản hồi curl. DevTools Network/Response Headers bước 1–3 kiểm tay. |
| TCINS_006 | Blocked | — | — | Bước 1–7 chờ URL, credentials System Admin, camera Online gán Edge, event hiện hữu và SSE. Request/Console/WebSocket ghi từ trước login. Camera đối chiếu danh sách Online API và tiến video. DevTools bước 1, 5–7 kiểm tay. R3 áp dụng bước 2–3. |
| TCINS_007 | Blocked | — | — | Bước 1–8 chờ camera và allowlist từng môi trường. TEST dừng trước bước 3 vì thiếu khóa của bước 8. Kiểm tay Network, Preserve log, Domain ở bước 1–2 và 7–8. Duyệt sidebar và chốt host theo R2–R3 trước lượt đủ fixture. |
| TCINS_008 | Blocked | — | — | Bước 1–9 chờ lịch ngoài giờ, LAN, URL, probe Internet, event thật, clip và hợp đồng API. Các checkpoint cần IT xác nhận ngắt/khôi phục và QA tạo event bước 5. QA đối chiếu font/icon và nội dung clip ở bước 2, 8. R1 và R3 áp dụng bước 1, 3. |
| TCINS_009 | Fail | Fail | Fail | Bước 1–4 và 6 đi qua, bước 5 dòng nhóm quyền không đúng System Admin. API bước 7–8 đi qua status, token, email và kiểm mật khẩu/hash. Chưa chốt role contract. Bước 9 đối chiếu tên/role với thẻ Fail. Chờ dev xác nhận role rồi chạy tại TEST và từng trại. |
| TCINS_010 | Blocked | — | — | Bước 1–10 chờ hai URL/tài khoản, bảng CP 29/37 camera và hợp đồng cameras. Hai context độc lập. Kiểm tập camera, IP, Zone, Edge, AI, Online, video và items. IT xác nhận camera phần cứng hỏng trước khi chạy. R5 áp dụng bước 2, 8. |
| TCINS_011 | Blocked | — | — | Bước 1–12 chờ hai URL/tài khoản, inventory, sự kiện thật, tài khoản riêng TC2, hợp đồng API và lịch ngoài giờ. Dev/QA xác nhận thao tác 2, 6, 10. Giữ mốc 3 phút, F5 60 giây và kiểm dữ liệu tách biệt. R1 và R4 áp dụng bước 3, 12. |

## Lỗi

| Mã | Mức | Loại | File:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Logic | InstallationPage.kt:26–32, 86–92 · InstallationFarmTest.kt:54–57, 135–139 | Probe mất mạng và Edge đánh đồng timeout chờ LOAD với chưa nhận main document. | Web hoặc Google trả document 200, một tài nguyên phụ treo đến hết timeout. Probe trả status rỗng dù web còn kết nối. | Dùng mốc commit của main document cho probe, hoặc giữ status đã quan sát. Chỉ chấp nhận timeout mất kết nối khi chưa nhận document. |
| R2 | Cao | Logic | InstallationApplicationTest.kt:76–102 | 007 yêu cầu đúng 12 mục trước khi duyệt. Sheet yêu cầu duyệt mọi mục sidebar hiện có. Số thứ tự 12 mục thuộc 009. | Có thêm một mục hợp lệ ở sidebar. Ca dừng trước khi phát sinh toàn bộ request cần đối chiếu. | Duyệt từng mục đang có trừ Camera Wall, xác minh đường dẫn/tiêu đề và đối chiếu toàn bộ host đã ghi. |
| R3 | Trung bình | Logic | InstallationApplicationTest.kt:36–45, 79–90 · InstallationTest.kt:159–168 · InstallationFarmTest.kt:66–69 | 006 bước 2–3 dùng nhiều lượt chờ 10 giây. 008 bước 3 khởi động thêm 10 giây cho dữ liệu Dashboard sau đăng nhập. 007 thiếu kiểm hạn cuối khi predicate đã đúng. | Chuyển route sau 8 giây, dữ liệu hiện sau thêm 5 giây. Các assertion hiện có thể đạt. | Dùng một deadline tính từ thao tác, dùng thời gian còn lại cho mọi điều kiện mở trang và xác nhận deadline tại cuối. |
| R4 | Cao | Logic | InstallationFarmTest.kt:167–170, 294–298 | Kiểm vắng event ở TC1 có thể đạt khi thiếu cột đối chiếu hoặc khi giờ của ứng viên đúng camera/Zone/type không đọc được. | Dòng TC2 xuất hiện tại TC1 với nhãn Time đổi hoặc timestamp chưa hỗ trợ. Matcher trả false như không có event. | Xác nhận đủ header trước khi duyệt và xác minh đọc được giờ của ứng viên cùng camera/Zone/type. |
| R5 | Trung bình | Logic | InstallationFarmTest.kt:221–231 | 010 bỏ badge No AI trước khi so danh sách UI. Một camera có đủ model nhưng xuất hiện đồng thời No AI vẫn đạt. | Thêm badge No AI bên cạnh các model đã gán. | Chỉ dùng No AI cho danh sách model rỗng. Với camera có model, so đầy đủ badge và kiểm ô AI không hiển thị No AI. |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| TCINS_009 | Nhãn UI, đang chờ contract role | Lệch sản phẩm hoặc dữ liệu tài khoản, chờ dev phân biệt | Lượt tag và hai lần chạy lại xác nhận bước 5 và 9. Dữ liệu đã kiểm không đủ để quy lỗi vào mapping UI hay role thực của fixture. |
| TCINS_007 | Blocked fixture | Môi trường thiếu allowlist và camera đã xác nhận, có lỗi test tại R2–R3 | Cả hai nhóm chọn đúng TC, dừng trước điều hướng. |
| TCINS_001–006, 008, 010–011 | Blocked môi trường chính thức | Môi trường/fixture, có lỗi test tĩnh tại R1, R3–R5 theo từng ca | Lượt TEST không có dữ liệu hoặc thao tác tại mạng trại. |

## Đề xuất thêm vào PLAYBOOK

- Probe mất mạng cần ghi riêng trạng thái main document và tiến độ tải tài nguyên. Dùng cùng một thời hạn cho navigate và tín hiệu UI khi Expected quy định giới hạn cho cả bước.

## Việc tiếp theo

Sửa R1–R5 trên `tcins`, giữ assertion đang phát hiện lệch System Admin ở 009. Chuyển hash mới để kiểm lại. Dev cấp allowlist TEST, xác nhận contract role và chuẩn bị fixture từng trại theo bàn giao.

## Lượt 2

Commit: 310b06f0fd012d46187f3b62fa590af65a8a17cf · Ngày: 16/12/2026 · Kết luận: Đạt

Checkout đúng hash sửa. Đọc lại cột A và A29:I39 lúc 10:09:50 ICT. Nội dung 11 dòng giữ nguyên. Tập tên hàm, tag TC_ID, Scenario Type, tiền tố DisplayName và tag TCINS khớp 11/11, không có mã thiếu, dư hoặc trùng. `git diff --check f87735d` và compile đạt. Compile chạy 10:09:07–10:09:08. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A29:I39)

### Kết quả chạy

| Lượt | Bắt đầu–kết thúc ICT | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| Package, 11 ca | 10:09:08–10:09:25 | 0 | 1 | 0 | 10 |
| Tag TCINS, 11 ca | 10:09:25–10:09:44 | 0 | 1 | 0 | 10 |
| Chạy lại 009 lần 1 | 10:09:44–10:09:53 | 0 | 1 | 0 | 0 |
| Chạy lại 009 lần 2 | 10:09:53–10:10:02 | 0 | 1 | 0 | 0 |

Cả bốn lượt chạy đúng hash, lần lượt dùng cùng tài khoản System Admin đã cấu hình trên web test. Lượt review bắt đầu sau khi code kết thúc lúc 10:08:15 ICT. Tài nguyên dùng chung gồm phiên Chrome, POST login và GET users. Không có lượt thao tác camera, event, LAN hay Edge trại. Secret scan đạt sau từng lệnh và khi chạy riêng trước commit review.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCINS_001–006 | Blocked | — | — | Môi trường chính thức, theo từng bước và điều kiện ở bảng lượt 1. |
| TCINS_007 | Blocked | — | — | TEST dừng trước điều hướng vì thiếu allowlist bước 8. Cần thêm camera Online gán Edge. Chạy tiếp trên TEST và từng trại. |
| TCINS_008 | Blocked | — | — | LAN trại, camera AI, clip, event thật và xác nhận Dev/IT. |
| TCINS_009 | Fail | Fail | Fail | Package, tag và cả hai lần chạy lại đều Fail bước 5 ở thẻ tài khoản và bước 9 khi đối chiếu thẻ với API. Hai API trả 200, qua phần kiểm token, email và mật khẩu/hash. Chờ dev xác nhận giá trị role ở bước 7–9. |
| TCINS_010 | Blocked | — | — | Hai URL/tài khoản, inventory và hợp đồng API theo bước 1–10. |
| TCINS_011 | Blocked | — | — | Hai URL/tài khoản, fixture camera/event/user, hợp đồng API và lịch dừng/khôi phục tại bước 1–12. |

Tổng theo môi trường trên hash này giữ nguyên. TEST có 0 Pass, 1 Fail, 0 Skip, 1 Blocked. TC1 và TC2 mỗi trại còn 9 ca cần URL, mạng và fixture chính thức. Hai ca đối chiếu hai trại còn Blocked.

### Xác minh R1–R5

| Mã | Kết quả đối chiếu trên hash mới |
|---|---|
| R1 | Đã sửa. Probe Google và F5 khi TC1 dừng chờ main document commit. Tài nguyên phụ tải chậm không còn biến main document đã trả về thành kết quả mất mạng. |
| R2 | Đã sửa. 007 duyệt các mục hiện có trừ Camera Wall, ghi kết quả theo từng mục và áp cùng bản ghi request cho kiểm allowlist. 009 giữ yêu cầu đúng 12 mục. |
| R3 | Đã sửa. 006 bước 2–3, 007 bước 5 và 008 bước 3 dùng thời gian còn lại từ đầu thao tác và xác nhận còn hạn khi đã quan sát đủ UI. |
| R4 | Đã sửa. Mỗi trang event có dữ liệu kiểm đủ và duy nhất các cột nhận diện. Dòng cùng camera, Zone và loại event phải có thời gian đọc được trước phép kiểm vắng event TC2 trên TC1. |
| R5 | Đã sửa. Dòng không AI kiểm nhãn No AI. Dòng có AI kiểm đủ badge theo tập model và kiểm sự vắng mặt của No AI. API chỉ chuẩn hóa danh sách một phần tử No AI. |

Diff trên hash sửa còn kiểm chuỗi phản hồi document HTTP ở 004, body POST giả và tín hiệu Mixed Content qua Chrome DevTools Protocol ở 006. 006 kiểm đúng response SSE 200 với media type `text/event-stream`. Client của từng trại dùng origin tường minh, giới hạn redirect và giữ xác thực chứng chỉ. Session TCINS tắt screenshot, trace và video của runner. Các nhánh cần web chính thức hoặc fixture vẫn chờ lần chạy đã ghi.

### Phân loại và phần cần chốt

TCINS_009 giữ phân loại lệch sản phẩm hoặc dữ liệu quyền. Dev xác nhận fixture, vai trò API ở bước 7–9 và nhãn thẻ trước khi chạy lại trên TEST và từng trại. TCINS_007 cần dev cấp allowlist đúng môi trường và camera Online đã xác nhận. Các ca chính thức cần lịch, URL, LAN và fixture đúng trong bàn giao. Các bước DevTools/Certificate Viewer và thao tác Dev/IT giữ theo bảng lượt 1.
