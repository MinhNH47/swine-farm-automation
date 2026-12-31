# Review TCPPE_001–024
Commit: 2952119a9ae3a00f7fef78799e80b2e1d7387167 · nền `990741f` · Ngày: 24/12/2026 · Kết luận: **Cần sửa** (phạm vi offline, chưa chạy ca nào trên web)

Đọc độc lập Testcases A523:I548 ngày 24/12/2026, nhóm nằm ở dòng 524–547, hai biên TCPIG_025 và TCCOMPAT_001. Không ghi sheet, không gọi API, không mở web test.

## Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCPPE_001–024 | Dry-run nhóm: đủ 24 mã | Dry-run toàn bộ: 488 bài | — | Chưa có Pass, Fail hay Blocked trên QA |
| PpeSpecOfflineTest | 9/9 đạt | — | — | Chạy thật |
| PpeMarkupOfflineTest | 9/9 đạt | — | — | Chạy thật, HTML tự viết |
| MonitoringOfflineTest | 4/4 đạt | — | — | Chạy thật |

| Lệnh | Kết quả |
|---|---|
| `git diff --check 990741f 2952119` | Đạt |
| `:tests:compileTestKotlin` | Đạt |
| `:tests:test --tests "*OfflineTest"` | 22/22 đạt |
| `:tests:test --test-dry-run --tests "*tests.ppe*"` | 42 bài, gồm 24 TC và 18 kiểm offline |
| `:tests:test --test-dry-run` | 488 bài |
| `:tests:secretScan` | Đạt |

Tên hàm, tag mã, tag loại, tag Android/iOS và tiền tố DisplayName khớp cột A, C, D ở 24/24 mã. Không thiếu, dư, trùng.

## Lỗi

Đường dẫn rút gọn: test ở `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/ppe`, page ở `pages/src/main/kotlin/com/nextrobotics/swinefarm/pages/ppe`.

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Luồng | UniformColoursPage.kt:66–75, PpeUniformColoursTest.kt:113–118 | 013 có thể xóa màu của người khác trong thư viện dùng chung. Hàng màu là khối gần nhất có nút. Hàng nào thiếu nút thùng rác thì khối đó thành cả danh sách, `press` lấy nút đầu tiên | Đã thử trên HTML tự viết ở bản sao tạm: màu "Used" không có nút, "Shared" và "TC1" có nút. `trashColour("TC1")` bấm vào "Shared". 013 sau đó xác nhận hộp xóa. Bước dọn cũng dùng hàm này | Chỉ nhận hàng có đúng 1 khoảng màu và 1 thùng rác. Khác 1 hàng khớp thì dừng trước khi bấm. Trước khi xác nhận, kiểm không có màu nào khác bị chọn. Thêm ca offline cho hàng thiếu nút |
| R2 | Cao | Logic | PpeLogTest.kt:99–108 | 018 bước 2 yêu cầu cột CAMERA là mã camera. Code chỉ kiểm chữ đơn cách, nên hiện tên camera vẫn đạt | Ô CAMERA ghi "Cong so 1" bằng chữ đơn cách, đã thử trên HTML tự viết. Bàn giao ghi web từng hiện tên thay cho mã và 018 sẽ Fail, điều này chưa đúng | So chữ của ô với tập mã từ API camera PPE hoặc với lượt trong API nhật ký |
| R3 | Trung bình | Logic | PpeScoringTest.kt:74–100 | 009 bước 4 yêu cầu quan sát box mức High của AI Events. Code chỉ kiểm chuông | Box cộng cả lượt Compliant hoặc không tăng thì ca vẫn đạt | Ghi số box trước khi phát, kiểm tăng đúng 1 sau lượt thiếu ủng. Đọc PLAYBOOK mục EVT để chọn đúng box chứa High |
| R4 | Trung bình | Logic | PpeScoringTest.kt:86, 104–118 | 009 kiểm chặt hơn Expected. TC nói lượt Compliant có mức Low và không hiện ở AI Events. Code bắt lượt đó không có mã event và API không có thêm event nào. `ppeEvents` cũng không lọc loại PPE | Backend lưu event Low và gắn mã vào lượt: bước 3 Fail sai. Camera còn chạy dịch vụ AI khác sinh event trong lúc đo: cũng Fail sai | Kiểm lượt Compliant không hiện trên bảng AI Events. Trên API chỉ đếm event PPE mức High của camera. Đổi tên hàm hoặc lọc theo loại |
| R5 | Trung bình | Logic | PpeUniformColoursTest.kt:137–143 | 014 bước 2 không chờ khi thiếu `EN_COLOUR_IN_USE` và không phát hiện hộp xác nhận xóa | Khóa trống nên `devMissing` trả ngay. Web xóa màu sau 1 giây, hai phép so chạy trước đó. Ca kết thúc Blocked và không báo màu đã mất. Nếu hộp xóa mở, lần bấm ép ở bước 3 đi qua hộp đang che | Theo dõi thư viện trên API trong 5 giây, kiểm không có hộp xác nhận, so lại thư viện ở cuối ca |
| R6 | Trung bình | Luồng | PpeConfigSupport.kt:56–70, PpeUniformColoursTest.kt:131, PpeWorkZoneTest.kt:25 | 014 và 010 đăng ký trả lại nhưng chỉ tìm request lưu lúc dọn | Web lưu nhầm khi bấm Close, đúng lỗi mà 014 cần bắt, còn `API_SAVE_RULES` trống. Bộ đồng phục mất, bước dọn chỉ báo thiếu khóa | Đọc và kiểm dạng khóa ngay khi đăng ký, thiếu thì Blocked trước thao tác. 011 và 015 đã làm vậy |
| R7 | Trung bình | Luồng | PpeSpec.kt:113, PpeConfigSupport.kt:44–45 | Trả vùng PPE bằng toàn bộ JSON của `/roi`, gồm cả phần không thuộc PPE như vùng Pig Counting | Người khác sửa vùng heo trên cùng camera trong lúc 011 chạy. 011 luôn gửi bản gốc vì tọa độ kéo tay lệch số lẻ, nên ghi đè vùng heo mới. Bước kiểm sau dọn chỉ so vùng PPE | Chỉ giữ phần JSON theo `ZONE_FIELDS`. Nếu API nhận cả object thì đọc lại bản hiện tại và chỉ thay phần PPE. Kiểm phần còn lại không đổi |
| R8 | Trung bình | Luồng | PpeLiveSupport.kt:72–76, PpeScoringTest.kt:97–98 | `stop` bấm Stop Pipeline mà không kiểm camera đang chọn. Bước dọn có kiểm, bước trong ca thì không | 009 bước 7 quay lại trang từ AI Events rồi gọi `stop`. Trang đang hiện camera PPE khác do người khác bật thì pipeline đó bị tắt | Trước khi bấm, kiểm Zone và Camera đúng camera của test, sai thì không bấm |
| R9 | Trung bình | Logic | PpePipelineTest.kt:35–44 | 005 bước 6 tìm lượt mới bằng cách so giờ của API với đồng hồ máy test | Đồng hồ máy chủ chậm hơn. Lượt ghi sau Stop có giờ nhỏ hơn `stopped` nên bị bỏ qua. Trang đã ngừng cập nhật thì bước 7 cũng không thấy | So mã lượt với danh sách `before` như trong `pass`, giữ so giờ làm phép kiểm thêm |
| R10 | Trung bình | Logic | PpeLogTest.kt:46–49 | 017 không báo Fail khi cột thứ năm là "ACTIONS" nếu `EN_EVIDENCE_COLUMN` còn trống | Bảng có 5 cột TIME, CAMERA, PPE STATUS, MISSING ITEM, ACTIONS. Hai phép so đều đạt, ca kết thúc Blocked. Expected ghi rõ không có ACTIONS. Bàn giao ghi ca này sẽ Fail | Kiểm riêng không có ACTIONS, GATE, PERSON / OPERATOR, CONFIDENCE, không phụ thuộc chữ dev |
| R11 | Trung bình | Logic | PpeUniformColoursTest.kt:209–212, PpeWorkZoneTest.kt:34–40 | Khóa nhiều phần không được kiểm số lượng, nên có bước bị bỏ qua mà không ghi Blocked | `EN_COLOURS_HELP` chỉ có 1 câu: 015 bước 2 bỏ qua im lặng. `EN_WORK_ZONE` chỉ có nhãn khung: `last()` trùng `first()`, 010 bước 4 đạt dù thiếu câu giải thích | Thêm số phần mong đợi khi đọc khóa, sai số lượng thì Blocked. Áp cho cả `EN_RUNNING`, `UNDETERMINED_COLORS`, `ANCHOR_VALUES` |
| R12 | Thấp | Logic | PpeWorkZoneTest.kt:83–90 | 011 bước 5 chỉ so trục ngang và không so số đỉnh | Vùng mới mất đỉnh cuối hoặc lệch dọc vẫn đạt. Vùng có thêm đỉnh thì lỗi chỉ số thay vì báo đúng bước | So số đỉnh, rồi so cả hai trục với vùng mong đợi |
| R13 | Thấp | Trình bày | TCPPE_001_024.md | Bàn giao nói quá ở vài chỗ | 009 ghi đủ 1–7 (thiếu box High, R3). 017, 018 ghi sẽ Fail với lỗi đã biết (R2, R10). 011 chỉ đối chứng nét vẽ, chưa nêu phần AI dùng vùng cũ hay mới chưa có đối chứng | Sửa bảng và mục Khác biệt nguồn sau khi sửa code |

### Góp ý, không chặn

- G1. PpePipelineTest.kt:133 và PpeMobileTest: `refresh` nhận request đầu tiên tới đường dẫn nhật ký trong 1 giây. Trang tự cập nhật cùng đường dẫn nên có thể nhận nhầm request định kỳ.
- G2. PpeSupport.kt:58–61: `numbers` trả ngay khi có 3 số. Nếu trang vẽ số 0 trước khi có dữ liệu thì 002, 003, 021 lấy mốc sai. Cần đối chiếu DOM thật.
- G3. PpeLiveLogTest.kt: camera khác sinh lượt trong lúc đo thì 021 Fail. Nên nhận ra và ghi Blocked như 002, 017.
- G4. PpeLogTest.kt:186–217: 020 chỉ đọc 100 event mới nhất. Event False Positive cũ hơn bị báo sai lý do, lượt có event cũ không được so mà không nêu số lượng. Có thể đọc theo mã event.
- G5. PpeScoringTest.kt:109: mã event lấy từ lần đọc đầu của lượt. Event gắn chậm thì 009 Blocked dù chỉ cần đọc lại.
- G6. PpeLogTest.kt:40 chỉ kiểm màu icon đầu bảng, chưa kiểm đó là icon khiên.
- G7. PpeUniformColoursTest.kt:192: thông báo ghi "màu đã chọn" nhưng chỉ kiểm áo và quần giống nhau, khác null.

## Đối chiếu từng TC với E–I

| TC_ID | Kết quả đọc code |
|---|---|
| 001, 002, 003, 004 | Đủ bước. 003 giữ event ở False Positive, đã nêu trong bàn giao |
| 005 | Đủ bước, bước 6 cần sửa theo R9 |
| 006, 007, 008 | Đủ bước. 008 còn kiểm lại tổng 3 lượt ở bước 7 nên bắt được lượt ghi lặp đến muộn |
| 009 | Thiếu box High (R3), kiểm chặt hơn Expected (R4), Stop không kiểm camera (R8) |
| 010, 011 | Đủ bước, cần sửa R6, R7, R11, R12 |
| 012 | Đủ bước |
| 013, 014, 015 | Đủ bước, cần sửa R1, R5, R6, R11 |
| 016 | Đủ bước. Nội dung lưu bộ hợp lệ, có đăng ký trả lại trước khi thử |
| 017, 018 | Cần sửa R10, R2 |
| 019 | Đủ bước |
| 020 | Partial đúng như bàn giao, mỗi lần chạy kết thúc Blocked |
| 021, 022 | Đủ bước |
| 023, 024 | Đủ bước trên trình duyệt giả lập, máy thật chờ Q02 |

Q02, Q10, Q12, Q15, Q17, Q46, Q58, Q72 chưa có trả lời. Code giữ Expected của Testcases ở các điểm này.

## Hoàn nguyên và mốc 5 giây

- Đăng ký trả lại đứng trước thao tác ghi ở 008, 011, 013, 015, 016. Thứ tự dọn ngược với đăng ký là hợp lý. Các điểm hở nằm ở R1, R6, R7, R8.
- `pass` tính hạn từ giờ người rời vùng và ghi Blocked khi xác nhận đến muộn. Ca `count = 0` vẫn quan sát hết 5 giây. Hai lượt sát nhau được so theo mã, thừa hoặc thiếu lượt đều Fail.
- Response thiếu trường trả null rồi Blocked, tách khỏi danh sách rỗng. Trạng thái pipeline dựa trên `running`, `state`, `status`, còn chờ dev xác nhận như bàn giao đã ghi.

## Phần dùng chung

| Module | Nhận xét từ diff |
|---|---|
| TCFMON | Phép đọc trang, bảng, phân trang giữ nguyên. `ActiveZonePage` nay tìm đúng hộp "Active zone", ảnh hưởng 009–014 theo hướng đúng. Tên trường được bỏ khoảng trắng thừa |
| TCFACE | Icon tiêu đề chuyển lên lớp cha, locator không đổi |
| TCFPZ | Tiêu đề mặc định vẫn là "Face placement zone", không đổi |
| TCVEH | Mở lại trang, tắt pipeline và đọc vùng giữ cùng thứ tự, thời hạn |

Kết luận này dựa trên đọc diff, compile và dry-run. Chưa chạy lại các module đó trên web.

## Chất lượng và bảo mật

Không thấy URL, tài khoản, mật khẩu viết cứng, `println`, `Thread.sleep`, `!!`. Mọi khóa `SF_TCPPE_*` có nơi gọi. Phiên TCPPE tắt lưu ảnh, video, trace.

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| 005, 009, 010, 011, 013, 014, 015, 017, 018 | Đủ bước | Lỗi test | R1–R12, tìm bằng đọc code |
| 020 | Partial | Đồng ý | Cần hai môi trường |
| Các ca còn lại | Đủ bước khi có fixture | Chưa phân loại | Chưa chạy QA |

## Đề xuất thêm vào PLAYBOOK

- Trước thao tác xóa trên dữ liệu dùng chung, xác nhận locator khớp đúng một hàng và một nút. Không dùng phần tử đầu tiên khi có nhiều kết quả.
- Khóa chứa nhiều phần phải kiểm số lượng. Thiếu phần thì ghi Blocked, không bỏ qua.
- Expected ghi "không có X" thì kiểm riêng X, không để phụ thuộc chữ chờ dev.

## Việc tiếp theo cho ChatGPT

Sửa R1, R2 trước, tiếp theo R6, R7, R8 vì liên quan dữ liệu và pipeline dùng chung, rồi R3–R5, R9–R12. Cập nhật bàn giao theo R13 và gửi hash mới để review vòng 2. Chưa chạy 009–011, 013–016 trên QA trước khi sửa xong.
