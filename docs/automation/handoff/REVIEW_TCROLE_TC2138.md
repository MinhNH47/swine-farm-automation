# Review TCROLE_TC2138
Commit: `27cb3d9` · Ngày: 27/12/2026 · Kết luận: **Đạt** ở mức code và kiểm offline

Phạm vi: `2e37aa2`, `7dbad4a`, `da840bd`, `8ffac5e`, `f520c14`, `a2eb3e7`, `becb5d5`, `06bfb97`, `27cb3d9`, và phần gỡ xung đột của `ad1a248`. TC lấy từ `tc/TCROLE.md`, `tc/TCUSER.md` bản 21:38 ngày 25/12, không đọc lại sheet.

Không có lỗi Cao hay Trung bình. Có 4 lỗi Thấp, **không chặn gộp**. R1 và R2 cần xong trước lần chạy web đầu của các ca liên quan. Chưa chạy ca nào trên web, chưa gửi request tới QA.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 30 lớp offline, chạy ba đợt | 187/187 Pass, 0 Skip |
| Dry-run TCROLE | 13 ca, đủ TCROLE_001–013, không trùng |
| Dry-run toàn dự án | 664 bài, 477 mã, không trùng |
| `git diff --check` từ `cbdde69` và từ `e03a20d` tới `27cb3d9` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Kiểm thêm trên bản clone tạm, chỉ dùng trang tự viết và máy chủ giả ở 127.0.0.1 với tệp cấu hình giả:

- Chạy thật thân TCROLE_002, 003, 004, 013 với API giả. Khi API đúng: 002, 013 Pass. 004 đạt bước 1–8 rồi Blocked ở bước 9 vì chưa có dev gỡ tài khoản. 003 đi hết các bước, còn phần trả service không kiểm được vì máy chủ giả không có trang đăng nhập.
- Cài lỗi vào API giả ở 002, 004, 013: ca đều báo đúng, xem mục dưới.
- Sửa hỏng 9 chỗ trong `PermissionEditor`, `PermissionMatrix`, `LockedAddButton`, `mayHaveCreated`: lượt nào cũng có bài offline đúng phần đó Fail.

Phần giao diện của 005–012 và TCUSER_026–029 chỉ kết luận từ đọc code.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Thấp, không chặn gộp | Luồng | `PermissionEditor.kt:158-167`; cùng kiểu ở `PermissionChangeTest.kt:225` | Bước trả quyền chờ lần lưu cuối tối đa `SF_TIMEOUT_MS` nhưng bỏ qua kết quả chờ. Web ghi muộn hơn thì lúc đọc quyền vẫn đúng, nên không trả lại và không báo gì. Sau đó lần ghi tới và quyền của cả nhóm nằm sai trên web. Ca vẫn Fail ở bước lưu, chỉ thiếu câu báo quyền có thể lệch. Ca đổi quyền chạy sau sẽ Blocked và nêu ô lệch. Bản `cbdde69` có cùng chỗ hở. Theo code, TCUSER_026, 029 cũng vậy khi request sửa quyền mất phản hồi | Trang giả ghi chậm 5 giây, hạn chờ 3 giây: bước trả quyền không báo lỗi, sau đó Pigpro mất quyền camera | Chờ hết giờ thì Fail kèm tên nhóm, nhờ kiểm tay. Đã thử trên clone: 8 bài offline vẫn Pass, trường hợp trên có báo. Ở `PermissionChangeTest` thì báo khi request không có phản hồi |
| R2 | Thấp, không chặn gộp | Luồng | `RoleFaceTest.kt:137`, `241`; `.env.example:676`; `TCROLE_TC2138.md:9`, `129` | TCROLE_008 nay bật, tắt pipeline FaceID thật nhưng chỉ dựa vào mã camera. TCFACE, TCFPZ còn đòi `SF_TCFACE_PIPELINE_DEDICATED=true`. Q55 chưa trả lời: camera riêng vẫn dùng pipeline chung 9 camera, và không được suy quyền dừng cả nhóm từ tên một camera. Bàn giao bỏ mất Q55 mà bản trước có ghi. Giảm nhẹ: ca chỉ chạy khi pipeline đang tắt | Khai camera FaceID riêng nhưng pipeline chung, đang tắt. Ca bật pipeline của cả nhóm. Người khác dùng cùng lúc thì bị tắt theo ở bước 3 hoặc lúc trả lại | Thêm cờ xác nhận pipeline riêng, thiếu thì Blocked. Ghi Q55 vào bàn giao và chú thích trong `.env.example` |
| R3 | Thấp, không chặn gộp | Logic | `RolePermissionTest.kt:118`, `185`; `RoleFaceTest.kt:129` | Request bị cấm ở 006 bước 6, 007 bước 11, 008 bước 9 được gửi mà chưa kiểm API đã tắt quyền. Chỉ 009, 010 và TCUSER_028 kiểm trước. Hậu quả nhỏ: 006 đổi Status của event test, 007 có trả tên camera, 008 lưu lại đúng vùng cũ | Lần lưu tắt quyền chưa ghi xong: request trả 200, ca báo thêm lỗi API không chặn quyền trong khi quyền chưa tắt | Gọi `permissions.assertApplied` trước ba request này như 010 |
| R4 | Thấp, không chặn gộp | Luồng | `RoleApiTest.kt:107` | Pre-condition của TCROLE_013 không yêu cầu quyền nhóm ở mặc định. Ca gọi `requireDefaultPermissions` nên nay cần thêm `SF_TCUSER_API_PERMISSIONS`, `SF_TCUSER_API_USER_LEVELS`. Lời gọi này có từ trước, phần mới là hai khóa | Chưa khai hai khóa, hoặc Farm Manager lệch một quyền: cả ca Blocked, kể cả bước 6 không cần tài khoản | Bỏ lời gọi, hoặc chỉ kiểm quyền của Operator và cho bước 6 chạy độc lập |

## Các điểm được giao xem kỹ

**Trả quyền nhóm.** Phiên System Admin riêng được mở và việc trả quyền được đăng ký trước lần gạt đầu tiên. Kết quả từng đường:

| Tình huống | Kết quả | Cách kiểm |
| --- | --- | --- |
| Dừng ngay sau khi bấm lưu, hoặc dừng khi hộp còn mở | Quyền được trả | Bài offline, đọc code |
| Web lưu chậm trong hạn chờ | Quyền được trả | Bài offline |
| Web lưu chậm hơn hạn chờ | Để lại quyền sai, không báo: R1 | Trang giả |
| Phiên trả quyền hỏng, API không đọc được, số công tắc đổi | Không trả được, Fail kèm ô phải sửa tay | Trang giả, bài offline |
| Không mức quản lý tài khoản nào đang chọn | Không tự trả, Fail kèm ô lệch. 009 dừng ở bước 1, trước khi đổi | Trang giả, đọc code |
| Đổi hai nhóm trong một ca, nhóm đầu lưu chậm | Để lại quyền sai, không báo, vì chỉ nhớ lần lưu cuối | Trang giả |

Hiện không ca nào đổi hai nhóm. Ca sau này cần thì phải nhớ lần lưu cuối của từng nhóm.

So với `PermissionChangeTest` ở `cbdde69` không mất bảo đảm nào. Phiên trả quyền còn được mở sớm hơn.

**TCUSER_026–029.** Bước, dữ liệu và Expected giữ nguyên. 028 không còn in token khi so phiên. Bàn giao (dòng 33) ghi TCUSER_026 đổi quyền ở chế độ VI là chưa đúng: ca này chỉ bấm thử rồi hủy hộp, phần sửa quyền gửi qua API.

**`PermissionMatrix`.** 11 chức năng, đủ 4 nhóm, khớp TCUSER_024 và mục quyền trong hai file TC.

**`requireDefaultOperator`, `requireDefaultPermissions`.** 12 nơi gọi ở TCFACE, TCFMON, TCFPZ, TCVEH vẫn kiểm Operator ở mặc định, nay xét 10 quyền thay vì 4. TCSEC_001, 002 giữ nguyên thân ca. Thiếu khóa thì Blocked và nêu tên khóa. File test của TCLOG, TCSEC và bốn module trên không bị sửa.

**TCROLE_002.** Chỉ gửi lệnh xóa khi đúng máy QA, có cờ đồng ý, camera không trùng ca khác và GET chứng minh đúng loại bản ghi. Với API giả, đủ 4 lệnh theo thứ tự nhóm. Farm Manager xóa được thì ca dừng sau lệnh thứ hai và nhắc dev tạo lại camera. `RefusedDeletes` chỉ khác `fbd106b` ở `isRefusal`.

**TCROLE_004, 009.** Để lại đúng 2 và 1 tài khoản. Với API giả ở 004:
- Farm Manager thêm được người cùng cấp: dừng ngay, không gửi thêm request tạo, log ghi email cần gỡ.
- API trả 500 nhưng đã tạo: Fail và có danh sách email cần gỡ.
- System Admin xóa được: dừng ở lệnh đầu, bước 8 báo thiếu tài khoản.
- 3 lệnh xóa chỉ vào tài khoản `tcrpp` do ca tạo.

**TCROLE_005–008, 010, 011.** Mọi kết luận "không có nút", "nút khóa" đều đứng sau `assertPageSettled`. Về request bị cấm xem R3. 010 để lại một xe đúng theo TC, và chỉ đăng ký khi các bước khóa đạt đủ.

**TCROLE_007, 008.** Service, pipeline, vùng đặt mặt, quyền và tên camera đều được trả bằng phiên System Admin riêng, kể cả khi ca Fail. Lúc trả lại, 008 theo dõi hết thời gian khởi động để bắt pipeline bật muộn. Về Q55 xem R2.

**TCROLE_013.** Tỷ lệ null thì Blocked là hợp lý: TC đòi đủ 4 số, còn TCEVT quy định null khi chưa có event nào được đóng. Thiếu trường vẫn Fail. Với API giả, các bước còn lại vẫn chạy khi tỷ lệ null.

**Lộ dữ liệu.** Log của các lượt chạy API giả không có token hay mật khẩu. Lỗi Playwright khi điền mật khẩu đã được che từ lượt TCUSER.

**`ad1a248`.** Không có chỗ nào phải gỡ xung đột bằng tay.

## Phân loại TC lỗi

Không có TC lỗi vì chưa chạy trên web.

## Khi gộp

Gộp thử lần lượt `sua/tccam-tc2138` (`fbd106b`) và `sua/tccpb-tc2138` (`7c93407`) vào `27cb3d9`: biên dịch được, 126/126 bài của 16 lớp offline liên quan Pass, dry-run 721 bài, 475 mã, không trùng.

| File | Cách xử lý |
| --- | --- |
| `SharedCameras.kt` (xung đột với cả hai nhánh) | Lấy bản của TCROLE, có `SF_TCROLE_DELETE_CAMERA_ID` |
| `TRANG_THAI.md` (xung đột với cả hai nhánh khi gộp lần lượt) | Giữ mọi dòng |
| `.env.example` (tự gộp nhưng có hai bộ `SF_CAM_API_DELETE`, `SF_CAM_DELETE_STATUS`) | Giữ bộ ở mục TCCAM, sửa chú thích thành "TCCAM_013, TCROLE_002". Xóa 4 dòng ở mục TCROLE gồm 2 khóa và 2 chú thích |

Phải bỏ một bộ vì khi trùng khóa, dòng sau được dùng. Điền bộ đầu mà bỏ trống bộ sau thì cả hai ca Blocked.

## Đề xuất thêm vào PLAYBOOK

- Khi trả dữ liệu, chờ lần ghi cuối mà hết giờ thì phải Fail và nêu tên bản ghi. Đọc thấy đúng lúc đó chưa chứng tỏ dữ liệu đã yên. Bổ sung cho PB-133.

## Việc tiếp theo

1. Gộp được ngay. Sửa R1 trước lần chạy đầu của TCUSER_026–029, TCROLE_005–011.
2. TCROLE_008 chờ Q55 và R2, chưa chạy trên web.
3. R3, R4 sửa cùng lượt với R1.

Không có câu hỏi mới.
