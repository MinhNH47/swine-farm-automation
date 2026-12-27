# Review TCEDG_TC2138
Lượt 2: `b633ac1` · Ngày: 27/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline, xem [Lượt 2](#lượt-2)

Lượt 1: code `4640eb4`, `3f7d281`, `6dbf9d3`, bàn giao `0353904` (nền `e03a20d`) · Ngày: 27/12/2026 · Kết luận: **Cần sửa**

TC lấy từ `tc/TCEDG.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA, chưa thao tác trên máy Edge. Có 3 lỗi Trung bình (R1–R3) cần sửa trước khi gộp, 8 lỗi Thấp (R4–R11) không chặn gộp. Không có lỗi Cao.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 29 lớp offline | 181/181 Pass, 0 Skip |
| Dry-run TCEDG, gồm `manual` | 20 ca, 20 mã, không thiếu, dư hay trùng |
| Dry-run toàn dự án | 651 bài, 470 TC_ID, không trùng mã. 017, 020 là `manual` nên không được thu |
| `git diff --check` trên `e03a20d..0353904` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với `27cb3d9` (TCROLE) rồi `7c93407` (TCCPB), `build -x test` | Đạt, xem mục Gộp nhánh |

R1, R2, R3, R4, R6, R10 được thử trên bản clone tạm (đã xóa) bằng máy chủ giả ở 127.0.0.1, HTML tự viết và gọi thẳng hàm trong code. Các lỗi còn lại kết luận từ việc đọc code.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Luồng | `EdgeScenario.kt:235-238`, `EdgeOperator.kt:119-120` | Lúc trả lại, test quyết định có nhờ `docker start` hay không chỉ bằng trạng thái trong API danh sách dịch vụ. API đó cũng là thứ ca đang kiểm. API còn ghi `running` thì `restore` trả true, không tạo `PPE_RESTORED.ready`, log vẫn ghi "Trả lại: PPE_RESTORED", còn PPE nằm im ở trạng thái dừng. Ảnh hưởng 009, 012, 013, 017. Ca 010, 015 cũng hở nếu request lỡ được nhận: dịch vụ còn `running` trong lúc docker chờ tiến trình cũ dừng, test kết thúc ngay lúc đó, rồi dịch vụ không lên lại. Xếp Trung bình vì máy Edge đã cô lập và bật lại được bằng một lệnh | Đã thử: người thao tác xác nhận `PPE_STOPPED`, API giả đổi trạng thái chậm 25 giây. Ca Fail đúng ở mốc 10 giây, bước trả lại đạt, docker giả vẫn dừng, thư mục chỉ có `PPE_STOPPED.ready` và `.confirmed`. Trường hợp thứ hai: API chuyển sang `exited` sau 4 giây, cũng không có tệp nhờ | Ghi nhớ là PPE đã bị đổi khi nhận xác nhận `PPE_STOPPED`, `PPE_CRASHED`, khi bấm Restart, và khi request khởi động lại không bị từ chối bằng 4xx. Đã bị đổi thì chỉ bỏ qua việc nhờ khi API báo đang chạy **và** `startedAt` khác giá trị trước lúc đổi. `restored` cũng so như vậy. Thêm bài offline cho API chậm. Ca 020 đã làm kiểu này bằng cờ `simulating` |
| R2 | Trung bình | Logic | `EdgeOperator.kt:104-109`, `EdgeScenario.kt:197-200`, gọi ở `EdgeServiceTest.kt:127-130`, `:363`, `EdgeAlertTest.kt:56-58` | Trong lúc chờ tệp xác nhận, `services.rowData(PPE)` chờ tới 10 giây khi dòng PPE không có trên bảng rồi ném `TimeoutError`. `BasePage.waitUntil` bắt lỗi đó và coi như hết giờ chờ, nên `ask` bỏ luôn 10 phút còn lại và trả null. Web làm mất dòng của container đã dừng là lỗi thật so với Expected 5 của 012 và 3 của 013, nhưng ca kết thúc Blocked "chưa nhận xác nhận" | Đã thử: dòng PPE biến mất sau 1,5 giây, người thao tác ghi tệp ở giây thứ 6. Ca Blocked sau 11 giây dù tệp `.confirmed` hợp lệ đã có. Ghi tệp trước lúc dòng biến mất thì ca Fail đúng | Trong lúc chờ, dấu hiệu web chỉ đọc khi dòng đang hiện, không có dòng thì tính là chưa thấy. Hoặc `EdgeOperator.ask` tự bắt `TimeoutError` của `watch` rồi chờ tiếp. Thêm bài offline với `watch` ném `TimeoutError` |
| R3 | Trung bình | Luồng | `EdgeOperator.kt:67-76`, `:82` | Giờ người thao tác ghi theo đồng hồ máy Edge, giờ API và web đổi theo đồng hồ máy test, chỉ chừa 1 giây chênh lệch. Edge nhanh hơn từ 2 giây thì giờ ghi đúng vẫn bị coi là ghi muộn, phần đo luôn Blocked. Edge chậm hơn thì hạn 10 giây bị rút ngắn, có thể Fail sai. Web tự gọi lại mỗi 10 giây nên kết quả thường sát hạn. Bàn giao và `.env.example` không nhắc đồng bộ giờ, thông báo Fail không ghi các mốc giờ để người đọc nhận ra. Không thấy đường Pass sai đáng kể: Edge nhanh từ 2 giây là Blocked, dưới mức đó hạn chỉ nới tối đa 1 giây | Đã thử, web đổi thật sau 8 hoặc 9 giây, hạn 10 giây: Edge chậm 2 giây thì mốc 9 giây thành quá hạn, chậm 3 giây thì cả mốc 8 giây cũng quá hạn. Edge nhanh 2 giây thì mọi mốc là chưa đo được | Đo độ lệch trước lần nhờ đầu tiên (đọc giờ máy Edge qua SSH đang có, hoặc nhờ người thao tác ghi) rồi quy giờ ghi về đồng hồ máy test. Tối thiểu: ghi điều kiện hai máy lệch dưới 1 giây vào `.env.example` và bàn giao, thông báo Fail kèm giờ ghi, giờ API đổi, giờ web đổi |
| R4 | Thấp | Luồng | `EdgeOperator.kt:104-109` | `unanswered` chỉ được bật khi vòng chờ kết thúc bình thường. Vòng chờ ném lỗi (mất kết nối máy chủ, trang đóng) thì yêu cầu đang treo không được báo hủy | Đã thử: vòng chờ ném lỗi ở `OVERVIEW_500`, API đang trả 200. Không có tệp báo hủy, dev vẫn có thể cho API trả 500 sau khi ca đã dừng | Bật `unanswered` trước khi chờ, tắt khi nhận được xác nhận |
| R5 | Thấp | Logic | `EdgeServiceTest.kt:290-295` | TCEDG_010 bước 7 không kiểm `before` khác null. API danh sách dịch vụ không đọc được ở cả lượt đầu và lượt cuối thì so null với null, phần "không khởi động lại" vẫn đạt. Trái với PB-142 | GET services lỗi suốt 20 giây, request vẫn trả 403 | Kiểm `before` đọc được trước khi gửi request, không đọc được thì Blocked |
| R6 | Thấp | Logic | `EdgeServicesPage.kt:81-85` | Bấm theo tọa độ mà không cuộn tới dòng. Dòng PPE nằm ngoài vùng nhìn thấy thì cú bấm rơi ra ngoài, hàm trả false và 010 bước 5 đạt. Ở 1440×900 dòng PPE là dòng thứ 4 nên khó xảy ra | Đã thử: nút bấm được, bảng ở vị trí 1500 px: hàm trả false. Cùng nút đó ở đầu trang trả true | Cuộn dòng vào vùng nhìn thấy trước, thêm trường hợp này vào `EdgeMarkupTest` |
| R7 | Thấp | Logic | `EdgeAlertTest.kt:85-86` | TCEDG_017 bước 6 không xét `complete` như 020. Có hơn 50 event mới sau sự cố thì ca Fail sai | Máy test đang nhận nhiều event, event của sự cố bị đẩy khỏi 50 dòng | Danh sách không đủ thì Blocked như dòng 148 |
| R8 | Thấp | Luồng | `EdgeAlertTest.kt:105-106`, `:119` | `simulating` bật trước khi có yêu cầu nào, nên ca Blocked sớm trong `operate` vẫn chờ 10 phút và thành Fail ở "Trả lại môi trường". Hai tên cảnh báo trùng nhau cũng không bị chặn, khi đó event GPU sinh lần hai có thể bị nhận là cảnh báo ổ đĩa | Ô GPU chưa đọc được ngay trước lần nhờ đầu. Hoặc dev cấp cùng một tên cho hai khóa | Bật cờ ngay trước lúc ghi tệp nhờ. Hai tên trùng thì Blocked ở bước 1 |
| R9 | Thấp | Logic | `EdgeOverviewTest.kt:230`, `EdgeServiceTest.kt:118` | Giờ dừng trên web được so với mốc nhỏ hơn giữa giờ ghi và lúc API đổi, không phải giờ `FinishedAt` đã ghi. Hai mốc lệch dưới 1 giây mà nằm hai bên ranh giới phút thì 009, 012 Fail sai | `FinishedAt` là 14:05:00,3, test thấy API đổi lúc 14:04:59,9 | So với giờ đã ghi |
| R10 | Thấp | Logic | `EdgeScenario.kt:314` | `isGreen` nhận cả vàng chanh (200, 201, 0), xanh ngọc #14B8A6 và nền rất nhạt #F0FDF4. Vàng, đỏ, xanh dương, xanh lơ, xám không bị nhận nhầm, đủ để phân biệt với màu của trạng thái khác | Đã thử với từng màu | Khi đưa vào `CssColor`, thêm điều kiện kênh lục trội rõ so với hai kênh kia |
| R11 | Thấp | Trình bày | `EdgeOverviewTest.kt:359` | DisplayName ghi "phục hồi Tổng quan qua Thử lại", trong khi ý chính của TC là tự cập nhật trong 10 giây không cần bấm nút. Thân ca kiểm đủ cả hai. Chữ này có từ bản cũ | Đọc báo cáo | Đổi thành "tự phục hồi trong 10 giây khi có mạng lại" |

## Các điểm được giao xem kỹ

**Điều kiện chạy trên máy Edge.** `SF_EDGE_ISOLATED_CASE` đúng mã ca và `SF_CAM_QA_ORIGIN` trùng `SF_URL` được kiểm trước mọi lần nhờ thao tác, trước cú bấm xác nhận Restart hay khởi động ở 009, 010, 013, 015, và trước request gửi thẳng ở 010, 015. Riêng 010 bước 5 bấm icon của Operator khi chưa qua điều kiện này. Cú bấm chỉ mở hộp, không bấm nút trong hộp, giống 014 và 016.

**Trả lại.** Đăng ký trước lần đổi đầu tiên ở cả 8 ca. Chạy cả khi ca Fail, Blocked, mất đăng nhập. API không đọc được hoặc trang đã đóng thì vẫn nhờ. Đường còn hở là R1 và R4.

**TCEDG_010.** Đủ 7 bước, bước 6 đủ 3 token. Farm Manager và Pigpro phải làm `startedAt` đổi thật. Request của Operator bị nhận nhầm thì ca Fail và PPE được chờ 60 giây tự lên rồi mới nhờ bật. Còn R5, R6.

**TCEDG_017, 020.** Đúng `HOI_DAP_DA_CHOT.md` dòng 70, 71. Event cũ không bị nhận nhầm: mã event có sẵn được ghi trước sự cố, event mới phải đúng tên, đúng giờ và có dòng trên web. Mức khác High là Fail. Còn R7, R8.

**TCEDG_013.** Sửa là cần thiết vì hai hàm cũ `checkpoint`, `awaitStopped` đã bỏ. Ba chỗ đổi: cách đo 10 giây ở bước 3, số bước trong thông báo của hộp xác nhận, `finishWithBlockers` ở cuối. Các bước và Expected giữ nguyên. Riêng cách cũ có thể Fail sai khi tệp xác nhận tới sau 10 giây, cách mới đã hết.

**Đổi mã.** Thân 006, 007, 008, 016 đúng TC của mã mới. `RESULT_MAPPING.md` ghi đúng nghĩa mới của 006, 007, 008, 010, 016, 017, 020 và không chuyển kết quả của ca cũ.

**Số liệu đọc cách nhau vài giây.** Đợt này không đổi cách so. CPU của 012 cho lệch 0,5 điểm phần trăm và GPU của 019 so số nguyên với mẫu lấy trong vòng 2 phút, nên có thể Fail sai khi tải dao động. Không che lỗi thật. Xem lại sau lượt chạy đầu.

**Bước 19 của `PROMPT_CAP_NHAT_CODE.md`.** 20 mã khớp cột A. 001–005, 011, 014, 019 giữ thân cũ. 009, 012, 015, 018 đã sửa đủ bước. 8 ca cũ đã gỡ, không còn hàm, khóa hay mã cũ nào được gọi. Tên hàm, tag, loại của 20 ca khớp TC.

**Tắt ảnh, video, trace.** Lý do cũ không còn vì đã bỏ ngăn nhật ký. Đồng ý bật lại sau lượt chạy web đầu.

## Gộp nhánh

- Với `27cb3d9`: chỉ xung đột ở `PLAYBOOK.md`, `TRANG_THAI.md`, `RESULT_MAPPING.md`. Mã PB-138 tới PB-142 không trùng.
- Thêm `7c93407`: `SharedCameras.kt` xung đột giữa TCROLE và TCCPB, không liên quan TCEDG. Giữ bản có `SF_TCROLE_DELETE_CAMERA_ID`.
- Sau khi gộp, thêm `SF_EDGE_PPE_CAMERA_ID` vào `SharedCameras.ID_KEYS`. File này yêu cầu khai mọi khóa camera mới để ca thử xóa hoặc rút dây không dùng trùng camera của TCEDG_017.
- Không tính là lỗi vì đã có người nhận: `TokenPermissionTest.ADMIN_ONLY` của TCSEC_002, gộp `EdgeOperator` với `OperatorWatch`, log của `readForRestore`.

## Web lệch TC

Chưa chạy web nên không có điểm mới. Ba điểm trong bàn giao (010 bước 1, 018 bước 5, màn MFA) vẫn giữ Expected theo TC.

## Cần người dùng chốt

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCEDG_013 | Bước 3 tính 10 giây từ lúc chạy `docker stop`. Lệnh này có thể chờ tới 10 giây để tiến trình cũ dừng, cộng thêm chu kỳ gọi lại 10 giây của web thì web làm đúng vẫn có thể trễ | Tính từ lúc dịch vụ dừng hẳn (`State.FinishedAt`) như 009, 012 |
| TCEDG_017, 020 | Ba câu trong bàn giao: bằng ngưỡng có tính là vượt, hạn để cảnh báo hiện ở 017, độ lệch giờ cho phép của event | Đồng ý đề xuất trong bàn giao |

## Lượt 2

Code `817b8c6`, `ae13878`, `a615744`, bàn giao `b633ac1`, nền đã gộp `integration/automation` `ba17d1e` ở `99e3ff3`. Kết luận: **Đạt**. R1–R11 đã hết, riêng R8 còn một nhánh ở R14. Có 5 lỗi mới, đều mức Thấp và **không chặn gộp**. Vẫn chưa chạy ca nào trên web, chưa gửi request tới QA, chưa mở SSH tới máy nào.

### Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 35 lớp offline | 222/222 Pass, 0 Skip |
| Dry-run TCEDG, gồm `manual` | 20 ca, 20 mã, không trùng |
| Dry-run toàn dự án | 692 bài, 470 TC_ID, không trùng mã. 017, 020 là `manual` nên không được thu |
| `git diff --check` trên `ba17d1e..b633ac1` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với `sua/tccpb-tc2138` `a31583f` | Không xung đột. Build đạt, 40/40 bài offline của TCEDG và `SharedCameras` đạt |

Các phép thử dưới đây chạy trên bản clone tạm (đã xóa), với máy chủ giả ở 127.0.0.1 và một script thay cho `ssh`: R1, R2, đóng trang giữa lúc chờ, hỏi giờ, R12, R13 và phần kết quả của R14. Các mục còn lại kết luận từ đọc code và bài offline của phiên viết.

### R1–R11

| Mã | Kết quả | Bằng chứng |
| --- | --- | --- |
| R1 | Đã hết | Chạy lại API chậm 25 giây: ca Fail ở mốc 10 giây, bước trả lại chờ thêm 60 giây, tạo `PPE_RESTORED.ready` và chỉ đạt khi API báo lần chạy mới. Chạy lại request lỡ được nhận rồi dịch vụ dừng sau 4 giây: cũng có tệp nhờ |
| R2 | Đã hết | Chạy lại dòng PPE biến mất sau 1,5 giây, tệp ghi ở giây thứ 6: ca Fail ở bước 5 sau 16 giây, không còn Blocked. Kết quả vẫn đúng khi cố ý dùng hàm đọc có chờ (31 giây) |
| R3 | Đã hết | Edge nhanh 2 giây hay chậm 3 giây cho cùng kết quả. Thông báo Fail có giờ ghi, giờ API đổi, giờ web đổi và độ lệch |
| R4 | Đã hết | Vòng chờ ném lỗi thì yêu cầu vẫn được tính là đang treo và có tệp báo hủy |
| R5 | Đã hết | Không đọc được trạng thái trước request thì không gửi. Không đọc được sau request thì Blocked |
| R6 | Đã hết | Có bài offline với dòng ở vị trí 1500 px |
| R7 | Đã hết | Danh sách thiếu mà chưa thấy cảnh báo thì Blocked |
| R8 | Đã hết phần đã nêu | Blocked trước khi nhờ thì không còn chờ và không thành Fail. Hai tên trùng thì Blocked ở bước 1. Còn R14 |
| R9 | Đã hết | 009, 012 so với đúng giờ `FinishedAt` đã ghi |
| R10 | Đã hết | Vàng chanh, xanh ngọc, nền rất nhạt, đen đều bị loại |
| R11 | Đã hết | DisplayName của 007 nêu tự phục hồi trong 10 giây |

### Các điểm được giao xem kỹ

**`docker restart` thay cho `docker start`.** Lệnh này chỉ có trong yêu cầu trả lại ở cuối ca. Bước 7 của 012 vẫn dùng `docker start` như TC. Không đổi bước, thời hạn hay Expected của ca nào. Ca đạt bình thường thì PPE đã ở lần chạy mới nên không ai được nhờ thêm. Có nhờ thừa khi cú bấm Restart hoặc request không có tác dụng và PPE vẫn chạy lần cũ, xem R12. Lúc đó ca đã Fail, và test không phân biệt được với API chậm nên nhờ là đúng hướng an toàn.

**Vòng chờ.** `waitThrough` có mốc kết thúc cố định, mỗi lượt chờ lại chỉ dùng phần còn lại và tối thiểu 1 mili giây. Đã thử đóng trang giữa lúc chờ: lỗi được ném ra sau 1 giây, không chờ hết 10 phút, có tệp báo hủy. Theo code, mất kết nối máy chủ cũng dừng ngay vì lỗi không bị bắt.

**Hỏi giờ qua SSH.**
- Đúng một lệnh cố định: `hostname && read -r _ && date +%s%3N`, chỉ đọc. Có `BatchMode=yes`, `StrictHostKeyChecking=yes`, `ConnectTimeout=5`.
- Alias phải khớp toàn bộ mẫu chữ, số, dấu chấm, gạch. Đã thử `-oProxyCommand=…`, có khoảng trắng, `;`, `$(…)`, xuống dòng, `user@host`: không tiến trình nào được mở.
- Treo trước hoặc sau dòng tên máy thì bị ngắt ở giây thứ 12. Tiến trình đã đóng trong mọi trường hợp: đúng, sai máy, trả lời chậm, thoát lỗi, treo.
- Đo một lần là đủ. Ca dài nhất khoảng 45 phút, đồng hồ máy trôi chưa tới 0,3 giây, cộng sai số đo tối đa 0,5 giây vẫn dưới mức chừa 1 giây.

**Blocked khi thiếu alias.** Hợp lý với 009, 012, 013 vì TC đã yêu cầu tài khoản SSH. Với 008, 020 thì quá điều kiện của TC, xem R16. Ca dừng trước khi nhờ thao tác nên máy Edge không bị đổi.

**Ba thay đổi ngoài review.** 015 bước 3 theo dõi 20 giây chặt hơn cũ, vẫn đối chiếu API và docker như TC. 009 bước 8 chờ lần chạy mới, vẫn trong 60 giây. `assertPageSettled` giống hệt `assertEdgeSettled` cũ.

**`InstallationCheckpoints.confirmation`.** Tham số mới mặc định giữ nguyên giờ. TCINS gọi qua `await`, TCWALL gọi không tham số, nên hành vi không đổi. Kết luận này từ đọc code các nơi gọi.

### Lỗi mới, không chặn gộp

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R12 | Thấp | Luồng | `EdgeOperator.kt:177`, `EdgeScenario.kt:269` | Tệp nhờ trả lại có hai câu ngược nhau. Dòng đầu cho phép chỉ ghi giờ kiểm lại khi máy đã ở trạng thái đầu, dòng sau yêu cầu `docker restart`. Người thao tác thấy PPE đang chạy sẽ làm theo dòng đầu, nhưng test chỉ chấp nhận lần chạy mới | Đã thử: PPE vẫn chạy lần cũ, chỉ ghi giờ. Sau 2 phút báo "máy Edge chưa về trạng thái đầu" dù dịch vụ đang chạy | Với PPE, ghi rõ phải chạy `docker restart` kể cả khi dịch vụ đang chạy, bỏ câu cho phép chỉ kiểm lại. Tệp chỉ để báo hủy thì ngược lại, không nêu lệnh khởi động lại |
| R13 | Thấp | Logic | `EdgeOperator.kt:131`, `:170` | Độ lệch giờ chỉ được đưa vào `EdgeOperator` khi gọi `ask`. Ca 010 và 015 không gọi `ask`, nên giờ trong `PPE_RESTORED.confirmed` không được đổi. Đồng hồ Edge chậm hơn khoảng thời gian thao tác thì giờ đúng vẫn bị loại | Đã thử: Edge chậm 60 giây, tệp ghi ngay: không được nhận. Khi chạy thật là chờ hết 10 phút rồi báo chưa trả lại | 015 truyền độ lệch đã đo. 010 không cần đo thời gian, nên lúc trả lại chỉ cần có tệp với giờ hợp lệ rồi kiểm trạng thái |
| R14 | Thấp | Luồng | `EdgeAlertTest.kt:115` | Ở 020, yêu cầu giả lập hết 10 phút không ai trả lời thì test nhờ bỏ giả lập và chờ thêm 10 phút, rồi ca Blocked thành Fail ở "Trả lại môi trường". 008 và các ca PPE trong cùng tình huống chỉ để tệp báo hủy và giữ Blocked. Bàn giao có nêu là chủ ý | Không có người trực khi chạy 020. Đã thử riêng phần kết quả: ca Blocked mà bước trả lại lỗi thì JUnit báo Fail | Ba ô đang dưới ngưỡng thì chỉ để tệp báo hủy như 008 |
| R15 | Thấp | Luồng | `ServiceKeeper.kt:29`, `EdgeServiceTest.kt:345-347` | Farm Manager hoặc Pigpro bấm Restart mà không có tác dụng thì PPE vẫn là lần chạy cũ. Bước 7 của 010 chờ 60 giây rồi Blocked với lý do "cần đọc được ai_camera_ppe đang chạy qua API", dù API đọc được và dịch vụ đang chạy. Ca vẫn Fail nhờ bước 2 hoặc 3, nhưng quyền của Operator không được kiểm | Web nhận cú bấm của Pigpro nhưng không khởi động lại | Tách lý do: đang chờ lần chạy mới sau lần bấm trước. Hoặc cho gửi khi trạng thái đứng yên đủ 20 giây |
| R16 | Thấp | Luồng | `EdgeScenario.kt:194-199`, `:209` | 008 và 020 bắt buộc có `SF_EDGE_SSH_ALIAS`, trong khi điều kiện của hai TC này không có tài khoản SSH. Hiện không có cách chạy khác | Khai đủ mọi khóa trừ alias: hai ca dừng ở bước 2 | 008 lấy mốc là lúc API Tổng quan đổi mã, vì đó chính là thứ dev giả lập. 020 dùng `ActionTime` của TCCPB sau khi gộp. Hoặc bổ sung SSH vào điều kiện của TC, xem mục Cần chốt |

### Gộp nhánh

- `SharedCameras.ID_KEYS` đã có `SF_EDGE_PPE_CAMERA_ID`.
- Sau khi gộp TCCPB nên gộp `EdgeOperator` với `OperatorWatch`, `ClockOffset` với `ActionTime` theo cách bàn giao nêu. Không cần làm trước khi gộp.

### Cần người dùng chốt

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCEDG_008, 020 | TC không có tài khoản SSH vào máy Edge, nhưng giờ dev ghi theo đồng hồ máy đó. Có bổ sung SSH vào điều kiện không | Bổ sung một dòng "tài khoản SSH đọc giờ máy Edge" như các ca 009, 012, 013. Alias này cũng đã cần cho 014, 015, 017 |

Bốn câu còn lại (013 theo Q124, 017, 020) giữ như bàn giao.
