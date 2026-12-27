# Review LOI_THAP_DOT1_TC2138
Commit: `3b4c7f6` · Ngày: 27/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline

Phạm vi: `ba17d1e..3b4c7f6`, gồm `be20438` (TCROLE R1–R4, TCUSER_026, 029), `1422135` (TCUSER R11, R12, R14), `fff2061` (TCEVT R20, R22), `ef2a9ef` và `5f4cfce` (TCDASH R15, R16), `3b4c7f6` (tài liệu). Chỉ xét phần sửa và nơi bị ảnh hưởng. TC lấy từ `tc/<MODULE>.md` bản 21:38 ngày 25/12, không đọc lại sheet.

Mười một mục đều sửa đúng lỗi gốc, không nới Expected. Có 3 lỗi mới mức Thấp, **không chặn gộp**. R1, R2 nên xong trước lần chạy web đầu của TCUSER_026, 029. Chưa chạy ca nào trên web, chưa gửi request tới QA.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 30 lớp offline, chạy ba đợt | 196/196 Pass, 0 Skip |
| Dry-run TCROLE, TCUSER, TCEVT, TCDASH | 13, 25, 33, 41 mã, không trùng |
| Dry-run toàn dự án | 673 bài, 477 mã, không trùng |
| Tag và DisplayName so với `ba17d1e` | Giống hệt |
| `git diff --check` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Kiểm thêm trên bản clone tạm, chỉ dùng trang tự viết và máy chủ giả trên máy cục bộ với tệp cấu hình giả:

- Sửa hỏng 14 chỗ vừa sửa: 13 chỗ có bài offline Fail. Chỗ lọt là dòng trừ kết nối SSE khi tải lại trang, xem mục `NetworkRecorder`.
- Chạy thật thân TCROLE_013 với API giả ở ba tình huống.
- Gộp thử TCCPB `a31583f`: `NetworkRecorder.kt` tự gộp, không xung đột, giữ đủ cả hai phần sửa. Biên dịch đạt, 145/145 bài của 15 lớp offline liên quan Pass, dry-run 741 bài, 476 mã, không trùng (TCCPB còn 12 mã theo bản đó).

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Thấp, không chặn gộp | Luồng | `PermissionEditor.kt:150` | `sendRefusedEdit` coi mọi mã trả về là đã xong. Mã 504 từ proxy hoặc 202 thì lần ghi vẫn có thể tới muộn, trong khi `mayHaveCreated` ở cùng đợt sửa coi 5xx là chưa rõ. Lúc trả quyền đọc thấy còn đúng nên không trả và không báo. Ca vẫn Fail vì mã khác 403, chỉ thiếu câu báo quyền có thể lệch | Trang giả trả 504 (hoặc 202), ghi quyền sau 1,5 giây: bước trả quyền không báo gì, Operator còn `events = true` | `answered = it in 400..499`. Đã thử: 504, 202 ghi muộn đều được trả, 504 không bao giờ ghi thì Fail kèm tên nhóm, các bài cũ vẫn Pass |
| R2 | Thấp, không chặn gộp | Luồng | `PermissionEditor.kt:141-148` | Phiên trả quyền chỉ mở khi ca kết thúc, khác với `open` (dòng 63) mở trước khi đổi. Request mất kết nối vì máy chủ dừng thì đăng nhập phiên này cũng hỏng, nên ca chỉ báo lỗi đăng nhập, không nêu nhóm nào cần kiểm | Request mất phản hồi, sau đó phiên trả quyền không đăng nhập được: ba phần trả quyền cùng báo lỗi đăng nhập, không có tên Operator | Gọi `session.restorePage()` trước khi đăng ký trả quyền. Đã thử: API không đọc được thì vẫn Fail kèm tên nhóm |
| R3 | Thấp, không chặn gộp | Cấu hình | `.env.example:541`, `677`; `RoleFaceTest.kt:228` | Một khóa `SF_TCFACE_PIPELINE_DEDICATED` xác nhận cho hai camera khai ở hai khóa khác nhau, với hai nghĩa. Dòng 541 ghi "camera này dành riêng cho test", dòng 677 ghi pipeline không dùng chung. Q55 đang đúng trường hợp camera riêng nhưng pipeline chung | Người khai theo dòng 541 đặt `true` cho TCFACE. TCROLE_008 chạy luôn và dừng pipeline của 9 camera | Sửa dòng 541 thành pipeline không dùng chung với camera khác, và nêu khóa này áp cho cả `SF_TCFACE_CAMERA_ID` lẫn `SF_TCROLE_FACE_CAMERA_ID` |

## Đối chiếu từng mục sửa

| Lỗi gốc | Kết quả | Bằng chứng |
| --- | --- | --- |
| TCROLE R1 | Hết | Chạy lại kịch bản trang ghi quyền sau 5 giây, hạn chờ 3 giây: trước đây không báo, nay Fail và nêu Pigpro. Ghi trong hạn thì quyền được trả, không báo thừa |
| TCROLE R2 | Hết ở TCROLE_008 | Thiếu khóa thì Blocked ở dòng đầu, trước mọi thao tác. Còn R3 về cách ghi khóa |
| TCROLE R3 | Hết | 006 bước 6, 007 bước 11, 008 bước 9 đều đọc API trước khi gửi. Quyền chưa tắt thì request không được gửi. Thứ tự gọi chỉ kết luận từ đọc code |
| TCROLE R4 | Hết | Xem mục TCROLE_013 |
| TCUSER R11 | Hết | Xem mục R11 |
| TCUSER R12 | Hết | Trang trắng, trang lỗi: Fail. Màn có 3 ô mật khẩu: Blocked như dự kiến |
| TCUSER R14 | Hết | Thiếu khóa thì báo "Blocked: Bước 1 cần khai" kèm tên khóa |
| TCEVT R20 | Hết | Nút "Turn off light" có mã event và giờ bị bắt. Dòng của chính event đó không bị báo nhầm |
| TCEVT R22 | Hết | Bỏ phần lọc nút đóng thì bài Fail |
| TCDASH R15 | Hết | Server ngắt rồi nối lại nhiều lần: luôn đếm 1. Hai kết nối cùng lúc: đếm 2 |
| TCDASH R16 | Hết | Bước 10 của 003 chỉ xét request của lượt được dùng để so. Lỗi gọi API ở mọi lần đổi ngôn ngữ vẫn bị bắt |

## Các điểm được giao xem kỹ

**`sendRefusedEdit`.** Nơi gọi duy nhất là `PermissionChangeTest.assertEditRefused`, dùng cho TCUSER_026 và 029. Việc trả quyền được đăng ký trước khi gửi.

| Tình huống | Kết quả |
| --- | --- |
| API từ chối 403 | Không gửi thêm gì |
| API nhận, trả 200 | Ca Fail ở bước 4, quyền được trả khi ca kết thúc |
| API nhận nhưng lệnh trả lại không có tác dụng | Fail, nêu từng ô phải sửa tay |
| API nhận và đổi nhầm nhóm khác | Fail, nêu ô của nhóm đó, không tự sửa |
| Mất phản hồi, ghi muộn trong hạn chờ | Quyền được trả |
| Mất phản hồi, hết hạn chờ | Fail, nêu tên nhóm |
| Trả 5xx hoặc 202 rồi ghi muộn | Không trả, không báo: R1 |

**TCROLE_013 không đòi quyền mặc định.** Đúng với Pre-condition. Với API giả: quyền mặc định thì Pass. Thiếu tài khoản Operator thì ca Skip kèm tên khóa, bước 6 vẫn được gửi và kiểm.

- Không có đường Pass sai: bước 4, 5 mong đợi 403, mà quyền tài khoản của Operator bị khóa ở "Không" và quyền sửa bảng phân quyền không thuộc nhóm này.
- Có thể đọc nhầm một trường hợp: ai đó đã tắt dòng "xem" của Operator thì bước 1–3 Fail với "expected 200 but was 403", nhìn như lỗi API. Khi triage gặp 403 ở cả ba bước thì xem quyền Operator trước. Nên ghi câu này vào bàn giao. Các dòng quyền còn lại không ảnh hưởng 6 request của ca.

**TCUSER R11.** Mã 5xx, mất kết nối, chưa có phản hồi đều tính là đã nhận. Cách này không làm ca dừng sai: các trường hợp đó đã là Fail, vì TC đòi web báo lỗi ở ô và không tạo. Dừng sớm chỉ bỏ các giá trị thử còn lại, đổi lại không sinh thêm tài khoản. Mã 4xx, kể cả 429, vẫn thử tiếp.

Request ghi khác tới `/api` là chỗ có thể dừng sai: web chặn ngay trên form nhưng cùng lúc gửi một request ghi khác thành công thì ca Fail oan. Tài liệu hiện có không nêu request ghi nền nào ở trang User Management, và chỉ xét khoảng 1 đến 3 giây sau lần bấm, nên không tính là lỗi. Nên thêm method, path, mã của request vào thông báo để nhận ra ngay khi chạy web.

**`NetworkRecorder`.** Danh sách kết nối SSE là phần riêng, chỉ TCDASH_032 đọc. Các hàm mà module khác dùng (`startedRequests`, `pendingRequests`, `apiCalls`, `documentRequests`, `visitedPaths`, `isApiQuietSince`, `clear`) giữ nguyên, SSE đang mở vẫn không bị tính là request chờ. Đã thử với trình duyệt thật: iframe, cửa sổ bật lên tự chuyển trang, đổi địa chỉ trong SPA, tải file, SSE sai kiểu. Không trường hợp nào làm hỏng số đếm hay gây lỗi khi đọc frame. Tab trống mở ở bước 8 của 032 không thêm kết nối. `StreamCounter` đã bỏ hết, không còn nơi gọi.

Bỏ dòng 58 (trừ kết nối khi tải lại trang) thì mọi bài vẫn Pass, vì Chromium tự báo kết nối cũ bị hủy. Giữ dòng này để phòng hờ được, không cần sửa.

## Giới hạn

- TCEVT_033: nút có mã event, có giờ, chữ trung tính và chỉ icon nói về loa thì không bị bắt. Bàn giao đã ghi.
- TCUSER R12: màn đòi đổi mật khẩu mà trang đầu chưa có ô nhập nào sẽ ra Fail với câu "trang trắng hoặc trang lỗi". Xem lại khi dev có màn này.
- Phần giao diện của TCROLE_006–008, TCUSER_013–021, 026, 029, TCDASH_003, 032, TCEVT_033 chỉ kết luận từ đọc code và trang giả.
- TCEVT R21 chưa sửa, chờ Q119.

## Phân loại TC lỗi

Chưa có ca nào chạy trên web.

## Đề xuất thêm vào PLAYBOOK

- Request phải bị từ chối: chỉ mã 4xx mới chắc là chưa ghi. 2xx, 5xx và mất kết nối đều phải chờ rồi đọc lại dữ liệu trước khi kết luận.

## Việc tiếp theo

Gộp được `sua/loi-thap-dot1-tc2138`. Sửa R1, R2 trước khi chạy web TCUSER_026, 029, và R3 trước khi điền `SF_TCFACE_PIPELINE_DEDICATED`. Không có câu hỏi mới. Q55 và Q119 vẫn chờ trả lời.
