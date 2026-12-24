# Review TCROLE_001–015
Commit: 853c513 (lượt 2) · Ngày: 24/12/2026 · Kết luận: Đạt, còn 3 lỗi mức Thấp (R12–R14)

Lượt 1: 44a995d (so với 1ffaa52), Cần sửa. Các mục dưới đây tới hết "Việc tiếp theo cho ChatGPT" là nội dung lượt 1; kết quả mới ở mục [Lượt 2](#lượt-2).

Phạm vi: 13 ca 001–003, 005–008, 010–015. TCROLE_004 và 009 chưa viết theo bàn giao. Đã đọc `Testcases!A349:I363` trên sheet live: mã, loại, bước và Expected của 13 ca khớp với code.

Cần sửa R1–R4 trước khi chạy thật nhóm ca đổi quyền. R5–R11 có thể sửa cùng lượt.

## Kết quả chạy
Chưa chạy ca nào trên web. Chạy thật sẽ đổi quyền của tài khoản dùng chung nên cần người dùng duyệt; các kết luận dưới đây rút ra từ code, testcase và dry-run.

| Lệnh | Kết quả |
|---|---|
| `:tests:compileTestKotlin` | Đạt, không có cảnh báo (Kotlin compile lấy từ build cache) |
| `:tests:test --test-dry-run --tests "*tests.role*"` | Đạt, đúng 13 ca |
| `:tests:test --test-dry-run` | Đạt, 430 ca; so với 1ffaa52 chỉ thêm 13 tag TCROLE, không mất và không trùng mã |
| `git diff --check 1ffaa52..44a995d` | Đạt |
| `:tests:secretScan` | Đạt |

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| 001–003, 005–008, 010–015 | Chưa chạy | Chưa chạy | Chưa chạy | Chỉ dry-run |

## Lỗi
Đường dẫn tính từ `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/`.

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Luồng | `role/RolePermissionSupport.kt:109-119` (dòng 112) | Bước trả quyền chờ lần lưu cuối trên `loginPage`, tức trang test đang dừng, và đặt ngoài `assertAll`. Mọi exception ở đây kết thúc hàm trước `resetOnScreen`. Trái yêu cầu bước trả lại phải độc lập với trang test đang dừng. | 005 đang bật quyền cho Operator thì trang chính đóng hoặc crash, hoặc một lượt đọc nhóm quyền trong lúc chờ trả 5xx. Quyền cả nhóm giữ giá trị đã đổi, báo cáo không nêu nhóm và quyền nào cần sửa tay. | Chờ trên `restoreWindow`; lượt đọc lỗi trong lúc chờ xem là chưa xong. Luôn đi tiếp tới `resetOnScreen` và phần liệt kê ô còn lệch. Đổi cả `loginPage.waitUntil` trong `assertState` (`role/RoleTestSupport.kt:195`) mà `restoreService` đang dùng. |
| R2 | Trung bình | Luồng | `role/RoleTestSupport.kt:198-209` | `stopByApi`, `startByApi` chỉ ghi `expectedState` sau khi có response. Request hết giờ phía client thì biến vẫn trống hoặc giữ giá trị cũ. `pressUnlockedStop` (`role/RoleScreenTest.kt:58`) không ghi biến này. | 003 bước 1 hoặc 006 bước 7: lệnh dừng hết giờ nhưng server vẫn xử lý. `restoreService` đọc thấy `running`, kết thúc đạt, sau đó service mới dừng và camera dùng chung bị bỏ ở trạng thái dừng. | Ghi trạng thái mong đợi trước khi gửi như `pressService`, nhận 403 thì trả lại giá trị cũ. Làm tương tự trước khi bấm ở `pressUnlockedStop`. |
| R3 | Trung bình | Logic | `role/RoleFaceTest.kt:80-84, 103`; `role/RoleTestSupport.kt:230` | Kiểm nút bị khóa đúng một lần, ngay sau khi chọn camera hoặc mở trang. Code TCFACE phải chờ Start bấm được, cho thấy nút có thể mờ lúc trang chưa nạp xong. Chưa khảo sát DOM nên chưa chắc khoảng mờ này xảy ra ở mọi màn. | 008 bước 3: web cho Operator bật pipeline nhưng nút mở khóa sau khi nạp xong trạng thái. Test đọc lúc nút còn mờ và đạt sai. Tương tự với nút dừng ở 005 bước 11, 006 bước 8, 007 bước 6, 012 bước 6. | Chờ trạng thái camera nạp xong, rồi theo dõi hết `SETTLE` và yêu cầu nút không chuyển sang bấm được. |
| R4 | Trung bình | Luồng | `role/RolePermissionSupport.kt:35`; `role/RolePermissionTest.kt:203, 284` | 010 và 011 không gọi `qaOrigin()`, dù đổi quyền nhóm và 010 tạo xe không xóa được. Prompt mục 6 yêu cầu so `SF_CAM_QA_ORIGIN` với `SF_URL` trước mỗi ca. 005–008 có kiểm qua fixture camera, nhưng cũng không đặt ở điểm vào chung. | `SF_URL` trỏ sang web khác web QA: 010, 011 vẫn đổi quyền và tạo xe ở đó. | Gọi `qaOrigin()` đầu `openPermissionGroups()`. Thêm `SF_CAM_QA_ORIGIN` vào dòng 010, 011 của bảng fixture trong bàn giao. |
| R5 | Thấp | Logic | `role/RoleScreenTest.kt:48, 53` | Bước 9 của 012 vẫn assert service đang chạy khi bước 6 đã Blocked vì service không chạy. | Pipeline tự tắt do không có người xem (BUG-037) sau `serviceCamera()`. Ca ra Fail trong khi đây là điều kiện môi trường. | Chỉ assert bước 9 khi bước 6 đã xác nhận service chạy, ngược lại Blocked. |
| R6 | Thấp | Logic | `role/RoleScreenTest.kt:67-70` | Trong 10 giây sau khi bấm, mọi request khác GET tới `/api/` đều phải trả 403, gồm cả request nền của trang. Chưa xác định trang có request nền loại này hay không. | Trang gửi request giữ phiên trả 200 trong khoảng chờ: 012 bước 7 Fail sai. | Chỉ xét request dừng service, hoặc loại các path nền đã thấy trước khi bấm. |
| R7 | Thấp | Logic | `role/RoleTestSupport.kt:227, 235`; `role/RolePermissionTest.kt:228-237` | Nút khóa chỉ được đọc thuộc tính, không bấm thử. `tryAdd` cũng chỉ bấm khi nút đang bật. TC yêu cầu bấm và không có gì xảy ra. | Nút chỉ có `aria-disabled` nhưng vẫn xử lý click: 005 bước 8, 11, 006 bước 8, 007 bước 6, 010 bước 3, 4 vẫn đạt. | Bấm force rồi kiểm không mở hộp, không có request ghi, như 008 bước 8. Riêng nút đăng ký xe của 010 cần cân nhắc, vì bấm lọt sẽ tạo xe không xóa được. |
| R8 | Thấp | Logic | `role/RoleFaceTest.kt:133` | Không có khung vùng hoặc có nhiều khung đều thành Blocked. TCFPZ assert đúng một khung và chỉ Blocked khi không đo được ảnh. | Web vẽ thiếu hoặc vẽ hai khung: 008 bước 4 ra Blocked thay vì Fail. | Assert đúng một khung khi đã đọc được hình vẽ; chỉ Blocked khi `drawing` là null. |
| R9 | Thấp | Luồng | `role/RoleTestSupport.kt:62-74` | `independently` chỉ ném lại lý do Blocked đầu tiên. Khi có phần Fail, mọi lý do Blocked bị bỏ mà không ghi lại. | 006 bước 7 thiếu request của dev, bước khác Fail: báo cáo không cho biết bước 7 chưa được kiểm. | Ghi log từng lý do Blocked và gộp các lý do khi ném lại. |
| R10 | Thấp | Chạy | `role/RolePermissionTest.kt:80` | 005 bước 11 cần đúng hai dòng E1, E2 còn trên trang đầu sau hơn một phút thao tác pipeline. TC chỉ yêu cầu quan sát cột Actions. | Có nhiều sự kiện thật mới trong lúc chạy, E1 và E2 bị đẩy sang trang sau, ca Fail. | Chỉ chờ danh sách có dòng, hoặc phát một sự kiện mới ngay trước bước 11. |
| R11 | Thấp | Luồng | `role/RoleTestSupport.kt:205-209` | Không kiểm mẫu request bật service có `{cameraId}` và `{service}`. Các mẫu khác như `{plate}` ở 010 đã được kiểm. | Cấu hình ghi cứng mã một camera khác: lệnh bật nhầm camera đó. | Thiếu placeholder thì Blocked trước khi gửi. |

## Đã kiểm, không có lỗi
- Bước trả lại được đăng ký trước lần ghi đầu ở 002, 003, 005–008, 010, 011; chạy ngược thứ tự và khi phiên còn mở. Một bước trả lại lỗi không chặn bước khác.
- "Các ô khác không đổi" so toàn bộ ma trận quyền của 4 nhóm. Mốc 5 giây tính từ lúc hộp quyền đóng.
- 010 chỉ tạo xe thứ hai khi các bước 2–5 đã đạt, và không gọi xóa xe.
- Không thấy token, mật khẩu trong log, assertion hay file đính kèm; không có URL, IP, mã camera viết cứng.
- Các hàm chuyển sang `support/` giữ hành vi của TCCAM, TCEVT, TCVEH, TCFPZ, TCUSER. Không có hàm mới bị bỏ không.
- Bảng fixture khớp các khóa code đọc, trừ điểm nêu ở R4.

## Phân loại TC lỗi
| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| — | — | — | Chưa chạy trên web nên chưa có ca lỗi |

## Đề xuất thêm vào PLAYBOOK
- Bước trả lại không dùng trang của test để chờ, và lỗi đọc trong lúc chờ không được chặn thao tác trả lại.
- Ghi trạng thái mong đợi trước khi gửi lệnh đổi trạng thái, vì request hết giờ vẫn có thể được server xử lý.
- Kiểm nút bị khóa bằng cách theo dõi một khoảng sau khi trang nạp xong, không đọc một lần.

## Việc tiếp theo cho ChatGPT
Sửa theo thứ tự R1, R2, R4, R3, rồi R5–R11. Cập nhật bảng fixture trong `TCROLE_001_015.md` theo R4. Chạy lại compile, dry-run và `secretScan`, sau đó báo commit mới để review lại. Chưa chạy thật các ca đổi quyền trước khi R1, R2, R4 được sửa và người dùng duyệt lịch chạy.

## Lượt 2
Commit: 853c513 · Ngày: 24/12/2026 · Kết luận: **Đạt**, còn 3 lỗi mức Thấp

Đọc `git diff e0964b9..853c513`, đối chiếu từng lỗi trên code và đọc lại Steps, Expected ở `Testcases!H349:I363`. Chưa chạy ca nào trên web, nên kết luận chỉ áp cho code; locator và thời gian phản hồi thật chưa được xác nhận.

### Kết quả kiểm tra
| Kiểm tra | Kết quả |
|---|---|
| `:tests:compileTestKotlin` | Đạt. Biên dịch lại `pages` và `tests` bằng `--rerun` cũng không có cảnh báo |
| Dry-run `*tests.role*` | Đạt, đúng 13 ca |
| Dry-run toàn project | Đạt, 430 ca, 13 ca TCROLE, không trùng mã |
| `git diff --check 1ffaa52..853c513` | Đạt |
| `:tests:secretScan` | Đạt |

### Lỗi lượt 1
| Mã | Trạng thái | Nhận xét |
|---|---|---|
| R1 | Đã sửa | Chờ, đọc và sửa quyền đều qua `restoreWindow`; phần chờ lỗi không còn chặn `resetOnScreen`. API trả khác 200 thì vẫn thử trả và nêu mốc cần trả. Riêng lỗi mạng còn R13 |
| R2 | Đã sửa | `expectedState` được ghi trước khi gửi hoặc bấm, 403 mới trả về giá trị cũ. Áp cho cả lần bấm ở 012 |
| R3 | Đã sửa | Nút được theo dõi 1,5 giây và phải còn hiện sau đó, nên nút vắng mặt không làm ca đạt. Lần chạy đầu cần xem 1,5 giây có đủ để trang FaceID nạp xong trạng thái pipeline không |
| R4 | Đã sửa | `openPermissionGroups` gọi `qaOrigin()` trước mọi thao tác. Bảng fixture khớp khóa đang đọc, gồm `SF_CAM_EN_STOPPED` mới cần ở 007 |
| R5 | Đã sửa | Bước 9 chỉ assert khi bước 6 đã thấy service chạy |
| R6 | Chấp nhận mức sửa một phần | Operator chưa bấm dừng trước đó nên request dừng thật không nằm trong tập bị loại. Nếu có trùng path, nhãn ở bước 7 và API ở bước 9 vẫn kiểm được service. Request nền xuất hiện lần đầu sau khi bấm vẫn có thể gây Fail sai; xử lý khi có path thật từ lần chạy đầu |
| R7 | Đã sửa | Bấm force sau khi xác nhận nút khóa. Việc trả service được đăng ký trước khi bấm. Ở 010, web nhận lệnh thì ca Fail, không tạo xe thứ hai và để lại một xe; bàn giao đã ghi. Thời gian quan sát sau khi bấm nút dừng còn R12 |
| R8 | Đã sửa | Sai số khung thì Fail. Trường hợp vẽ bằng canvas còn R14 |
| R9 | Đã sửa | Ghi log từng lý do Blocked và gộp khi kết thúc |
| R10 | Đã sửa | Chỉ cần bảng có dòng, không đòi E1, E2 |
| R11 | Đã sửa | `confirmedCall` Blocked khi thiếu placeholder, trước khi gửi |

### Lỗi mới
| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R12 | Thấp | Logic | `role/RoleTestSupport.kt:252` | Sau khi bấm force nút dừng, test chỉ quan sát 1,5 giây, trong khi service có tới 10 giây (`STOP_LIMIT`) để dừng. 012 đã chờ đủ 10 giây. | Nút chỉ khóa về hình thức và server vẫn nhận lệnh, service dừng sau 4 giây: 005 bước 11, 006 bước 8, 007 bước 6 đạt sai. Teardown bật lại service nên lỗi không lộ ra. | Chờ `STOP_LIMIT` thay cho `SETTLE` ở dòng này. |
| R13 | Thấp | Luồng | `role/RolePermissionSupport.kt:112`; `role/RoleTestSupport.kt:319` | `readGroups` và `readState` chỉ trả null khi status khác 200. Lỗi mạng ném `IllegalStateException` từ `BaseApiClient`, làm vòng chờ dừng ngay. KDoc và bàn giao mô tả là đọc lỗi thì vẫn thử tiếp. | Một lượt đọc hết giờ trong lúc trả lại: teardown vẫn thử trả và vẫn báo Fail, nhưng thông báo có thể thiếu quyền hoặc service cần trả bằng tay. Nếu lệnh dừng còn đang xử lý, service có thể dừng sau khi teardown kết thúc. | Đổi `IllegalStateException` của lượt đọc thành null trong hai hàm này. |
| R14 | Thấp | Logic | `role/RoleFaceTest.kt:133` | Không có khung trong DOM thì Fail, kể cả khi web vẽ bằng canvas. TCFPZ xem trường hợp canvas là Blocked (`fpz/PlacementSupport.kt:80`). Đề xuất R8 ở lượt 1 chưa nêu trường hợp này. | Hộp vẽ vùng bằng canvas: 008 bước 4 Fail sai. | Thêm điều kiện như TCFPZ: `frames` rỗng và `hasCanvas()` thì Blocked. |

### Việc tiếp theo
R12–R14 là sửa nhỏ, nên làm trước đợt chạy đổi quyền; không cần thêm lượt review đầy đủ. Khi chạy thật, bắt đầu bằng 013 (chỉ đọc). Các ca đổi quyền, đổi tên camera, dừng service và 010 (để lại xe không xóa được) chờ người dùng duyệt lịch và fixture.
