# Review TCFACE_TC2138
Lượt 1: code `c5e32f3`, bàn giao `671acc5` (nền `e03a20d`) · Ngày: 27/12/2026 · Kết luận: **Cần sửa**

TC lấy từ `tc/TCFACE.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA.

Có 1 lỗi mức Cao (R1), 6 lỗi Trung bình (R2–R6, R10), 3 lỗi Thấp (R7–R9). **R1 đến R6 và R10 chặn gộp**; R10 sửa một dòng ngay trong lượt gộp. R7, R8, R9 không chặn, sửa cùng lượt nếu tiện.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 28 lớp offline | 178/178 Pass, 0 Skip |
| Dry-run TCFACE | 46 ca, 46 mã, không trùng |
| Dry-run toàn dự án | 655 bài, 477 TC_ID, không trùng mã |
| `git diff --check` trên `e03a20d..671acc5` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

R1, R4, R5 được thử trên bản clone tạm với web giả ở `127.0.0.1` và tệp cấu hình giả. R10 thấy khi chạy bài offline trên bản gộp thử. Các lỗi còn lại kết luận từ việc đọc code.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Cao | Luồng | `FaceRecordSupport.kt:343-349` | `lockCreated` tìm theo mã chạy rồi khóa mọi hồ sơ Active đang hiện, không kiểm lại hồ sơ có phải do ca tạo không. Lượt tìm đó lỗi hoặc chậm quá hạn chờ thì bảng còn dòng cũ và ca khóa hồ sơ của người thật ở trang đầu, người đó bị chặn ở cổng. Ngược lại, lượt tìm trả bảng trống thì ca không khóa gì và cũng không báo. Dùng ở 025–027, 029, 030, 045. Xếp Cao vì làm hỏng dữ liệu thật mà ca vẫn Pass | Web giả có 3 hồ sơ khác và 1 hồ sơ của ca. Lượt tìm theo mã chạy trả 500, hoặc mất 25 giây: cả 3 hồ sơ kia bị khóa, bài vẫn Pass. Lượt tìm trả 0 dòng: hồ sơ của ca còn Active, bài vẫn Pass | Lấy danh sách cần khóa từ API theo `runProfiles`, chỉ khóa tên có mã chạy của ca. Khóa xong đọc lại API, còn hồ sơ Active thì báo rõ tên |
| R2 | Trung bình | Luồng | `FaceProfilesTest.kt:281-336`, `.env.example` (EDIT_PROFILE_NAME) | 041 thay ảnh của hồ sơ sửa bằng mặt người A đúng theo TC, nhưng sau ca hồ sơ này vẫn Active và không nằm trong phần khóa cuối ca. Bàn giao chỉ nhắc 026, 027, 029, 030. Code cũng không kiểm `EDIT_PROFILE_NAME` khác `EXPIRED_PROFILE_NAME` | Chạy 041 rồi chạy 011: người A có 2 hồ sơ Active, cổng có thể ghi tên hồ sơ sửa, ca Fail dù web đúng. Khai trùng hai khóa: ảnh của người H mất hẳn, 042 không chạy lại được | Cuối 041 khóa hồ sơ sửa, đầu ca kích hoạt lại, đều cần `EN_LOCK`; chưa có khóa thì ghi vào log và bàn giao như bốn ca kia. Hai khóa trùng nhau thì Blocked ở bước 1 |
| R3 | Trung bình | Luồng | `FaceRegistrationTest.kt:305`, `FaceBatchTest.kt:272, 336`, `FaceRecordSupport.kt:64` | 028, 035, 036 tạo 13 hồ sơ Active từ ảnh người thật (`people = false`) nên không bao giờ được khóa, kể cả khi đã có `EN_LOCK`. `.env.example` và bàn giao chỉ yêu cầu 12 người khác nhau, không yêu cầu khác người test A, B, C, H | Ảnh `person*` hoặc `anh_dat` là của người B: sau 035 người B không còn là "chưa đăng ký", 011, 012 Fail ở lượt của B. Là của người A thì các ca qua cổng ghi nhầm tên | Khóa cả hồ sơ của ba ca này khi có `EN_LOCK`; ghi ở `.env.example` và bàn giao rằng người trong ảnh phải khác A, B, C, H |
| R4 | Trung bình | Luồng | `FaceZones.kt:35`, `FaceWithoutZoneTest.kt:32-48, 69-73` | TCFACE_046 coi mọi response thiếu cả 4 trường là "chưa có vùng", nên khai sai `SF_TCFACE_ROI_FIELDS` cũng ra "chưa có vùng" và ca vẽ đè lên vùng có thật. Lúc trả lại, ca so "không đọc được" với "không đọc được", thấy bằng nhau nên không nhờ dev xóa. Vùng ô nhỏ ở bước 1 cũng chỉ ghi Blocked rồi vẽ đè | Đã thử phần đọc: camera có vùng 10%, 10%, 30%, 40%, khai sai tên trường thì `readIfSaved` trả null. Theo code, bước 6 Fail sau khi đã lưu vùng test, phần trả lại không báo gì | Đọc vùng của `SF_TCFACE_CAMERA_ID` trước để chứng minh tên trường đúng; hai camera phải khác nhau; API trả vùng ô nhỏ thì vẫn kiểm bước 2–5 rồi dừng trước khi vẽ |
| R5 | Trung bình | Bảo mật | `RegisteredListPage.kt` (`search`), gọi từ `FaceProfilePassTest.kt:90, 98, 118` | 043, 045 điền họ tên người A vào ô tìm bằng `fill`. Lỗi Playwright có kèm giá trị đang điền, rồi vào JUnit XML và Allure | Ô tìm có trên trang nhưng đang bị khóa: thông báo lỗi của `findNamed` chứa nguyên tên đang tìm | Thay lỗi Playwright bằng câu không kèm giá trị, như `LoginPage.fillPassword`. Thêm bài offline |
| R6 | Trung bình | Logic | `FaceProfilesTest.kt:127-132, 158-162` | Bước 6 của 038 lọc "Active" rồi đòi mọi dòng có nhãn "Active". TC chỉ yêu cầu xem nhãn khi chọn "All Status", và chưa ai chốt hồ sơ quá hạn nằm ở nhóm lọc nào. Pre-condition của ca lại luôn có một hồ sơ quá hạn. Phần lọc "Disabled" thì chỉ so nhãn các dòng đang hiện, không so số lượng với API | Web xếp hồ sơ "Expired" vào nhóm lọc "Active": ca Fail sai. Web lọc sót một hồ sơ Disabled: ca vẫn đạt | Lấy màu nhãn "Active", "Disabled" ở danh sách "All Status". Số hồ sơ khi lọc "Disabled" so với API theo trường trạng thái |
| R7 | Thấp, không chặn gộp | Luồng | `FaceRegistrationTest.kt:410` | 030 gửi request đổi tên mà không đăng ký trả lại và không ghi tên mới vào danh sách cần gỡ. Bàn giao ghi "044, 030: web lỡ nhận thì trả lại tên cũ" nhưng chỉ 044 làm vậy | Web nhận request của Operator: ca Fail đúng, nhưng danh sách nhờ dev gỡ ghi "TC Goc", tên này không còn trên web | Gọi `keepProfile` trước khi gửi như `FaceProfilesTest.kt:360`, hoặc `mayCreate` tên mới |
| R8 | Thấp, không chặn gộp | Logic | `FacePassSupport.kt` (`arrival`) | 012, 019, 042, 043, 045 cũng đòi lượt mới hiện trong 5 giây, trong khi TC của các ca này không ghi thời hạn cho lượt. 012 còn đòi Access Log ở tab thứ hai tự làm mới, việc đó thuộc 011 | Lượt hiện sau 6 giây: năm ca Fail thay vì chỉ 011 | Truyền thời hạn theo ca, 5 giây chỉ dùng cho 011, 046 và event của 042, 043 |
| R9 | Thấp, không chặn gộp | Luồng | Nhiều chỗ | Các điểm nhỏ: 044 không kiểm hồ sơ mẫu đang Active nên Fail thay vì Blocked (`FaceProfilesTest.kt:344`). 015 so 3 dòng đọc đầu ca với API đọc sau khi lật nhiều trang (`FaceLogTest.kt:101, 120`). 046 lấy mốc bước 8 ngay sau khi bật lại pipeline, không chờ danh sách tải lại như `recentScreen`. 019 chỉ kiểm mức Medium trên API, chưa kiểm trên bảng AI Events. `keepActive` đọc trạng thái một lần nên bỏ sót lệnh khóa được lưu muộn | Có người qua cổng giữa bước 2 và bước 6 của 015: ca Fail sai | Kiểm trạng thái hồ sơ ở bước 1 của 044. Đọc lại 3 dòng ngay trước khi gọi API. Dùng `recentScreen` cho mốc bước 8. Thêm phép so ở 019. Theo dõi trạng thái hồ sơ người A thêm vài giây khi trả lại |
| R10 | Trung bình | Luồng | `.env.example:544` ở bản gộp, `tests/support/SharedCameras.kt` trên nhánh tích hợp | Nhánh TCFACE thêm khóa `SF_TCFACE_NO_ZONE_CAMERA_ID`, còn nhánh tích hợp có danh sách camera dùng chung mà nhánh TCFACE chưa có. Gộp vào thì danh sách này thiếu khóa mới, nên các ca thử lệnh xóa camera không nhận ra camera của 046 đang được dùng | Chạy `SharedCamerasOfflineTest` trên bản gộp: `coversEveryCameraKeyOfTheExampleConfiguration` Fail, báo thiếu đúng khóa này | Thêm khóa vào `ID_KEYS` của `SharedCameras` trong commit gộp. Đã thử trên clone tạm, 5/5 bài của lớp Pass |

## Các điểm được giao xem kỹ

**Dữ liệu cá nhân.** Không thấy tên người, mã nhân viên hay ảnh thật trong code, tài liệu, commit; repo không có tệp ảnh nào. Lớp TCFACE tắt ảnh, video, trace. Tên người test và thư mục ảnh lấy từ cấu hình, ảnh của 033 do test sinh, ZIP ảnh của 034–036 nằm ở thư mục tạm của JUnit. Thông báo so sánh không in tên người test. Chỗ còn hở là R5.

**20 hồ sơ.** Đúng số TC yêu cầu: 026 1, 027 2, 028 1, 029 1, 030 2, 035 10, 036 2, 045 1. TC gắn mã chạy vào tên từng hồ sơ nên không dùng chung được giữa các ca. Cờ `CREATE_PROFILES` được kiểm ở dòng đầu của mọi ca tạo hồ sơ, tên ghi vào danh sách cần gỡ trước khi bấm lưu. Web lỡ nhận dữ liệu sai thì 025 và 035 dừng ở phép so đầu tiên, không gửi lại. Phần khóa cuối ca là R1, R3.

**`setLocked`.** Chỉ bấm khi trạng thái đang khác trạng thái cần, đúng một dòng và đúng một nút, bấm xong tìm lại từ đầu rồi đọc API. Thiếu `EN_LOCK` thì 043, 045 Blocked trước khi đổi dữ liệu. 026, 027, 029, 030 vẫn Pass, log chỉ nhờ dev gỡ theo tên, không nói hồ sơ còn Active và trùng mặt người A; nên thêm ý đó khi sửa R1.

**012, 019, 020, 038, 042 với `HOI_DAP_DA_CHOT.md`.** Khớp: đeo khẩu trang ghi "Wearing a face mask", Operator nhập lý do rồi chọn ở chi tiết event, Access Log giữ kết quả của AI, bằng chứng giữ 180 ngày và dòng nhật ký còn lại, nhãn "Expired", bộ lọc chỉ có Active và Disabled. Riêng cách lọc hồ sơ quá hạn chưa có trong hỏi đáp, xem R6 và mục Cần chốt.

**010, 013, 046: pipeline và vùng.** 010 không bật, tắt pipeline. 013, 046 và các ca qua cổng đăng ký trả pipeline trước khi bấm Start, nên ca Fail giữa chừng vẫn trả; phần trả lại đọc API để xác nhận và theo dõi tới hết thời gian khởi động. Các ca này chỉ chạy khi có cờ `PIPELINE_DEDICATED` và đúng máy QA (Q55). Phần vùng của 046 còn R4.

**041 thay ảnh.** Đúng TC, TC không có bước trả ảnh cũ. Không cần cờ riêng vì ca chỉ sửa hồ sơ khai ở `EDIT_PROFILE_NAME` có tên bắt đầu bằng "TC ". Hậu quả sau ca là R2.

**Các kiểu lỗi hay gặp.** Lượt mới chỉ tính khi khác danh sách đã tải xong trước đó, và ca Blocked nếu trang đã đúng từ trước. "Không có lượt" chỉ kết luận sau khi đọc đủ tổng ở chân bảng. "Không lưu" được theo dõi thêm sau khi web báo lỗi. Phần Blocked được gom lại, phép so sai vẫn ra Fail. 014, 017, 037 so tổng với API; 038 chưa so, xem R6.

**Ca Không đổi.** Thân 001, 002, 004, 005, 007, 008, 013, 023, 024 giữ nguyên so với `e03a20d`. Tên hàm, tag, DisplayName và loại của 46 ca khớp TC, không thiếu, dư hay trùng mã.

**031–036.** Đủ bước, dữ liệu và Expected. 033, 034 không bấm Upload và đọc API theo mã chạy để chắc không có hồ sơ nào được lưu. 035 so số box với mốc đọc trước và so từng trường của 10 hồ sơ trên API.

## Gộp thử

Gộp `671acc5` vào `integration/automation` `2cb5197` trên bản clone tạm, chạy với tệp cấu hình giả.

- Xung đột chỉ ở `PLAYBOOK.md`, `TRANG_THAI.md`, `RESULT_MAPPING.md`, không có xung đột code. Cần giữ phần thêm của cả hai nhánh.
- Compile đạt. Dry-run TCFACE đủ 46 ca, 46 mã.
- 32 lớp offline: 212/213 Pass, 1 Fail là R10. Sau khi thêm khóa còn thiếu, chỉ chạy lại lớp `SharedCamerasOfflineTest`, 5/5 Pass; chưa chạy lại cả 32 lớp.
- Nhánh tích hợp sau đó lên `b08babd` (gộp TCEDG). Chỉ kiểm xung đột với mốc này: vẫn ba file tài liệu trên, R10 vẫn còn. Chưa compile, chưa chạy bài offline ở mốc này.

## Web lệch TC

Chưa chạy web nên chưa có lệch nào được xác nhận.

## Cần chốt

| TC_ID | Câu hỏi | Đề xuất |
| --- | --- | --- |
| TCFACE_038 | Hồ sơ quá hạn (nhãn "Expired") nằm ở nhóm lọc "Active", "Disabled" hay chỉ thấy khi chọn "All Status"? | Chỉ hiện ở "All Status". Trong lúc chờ, ca không kết luận về việc này (R6) |
| TCFACE_041 | Hồ sơ đã thay bằng ảnh người A còn Active sau ca. Có thêm bước khóa vào cuối TC như 045 không? | Có, chốt cùng Q127 |
| TCFACE_028, 035, 036 | Người trong ảnh tải lên có phải khác người A, B, C, H không, và có khóa 13 hồ sơ này ở cuối TC không? | Phải khác, ghi vào Pre-condition. Khóa ở cuối ca |

TCFACE_010 và 046 đã có ở Q125, Q126.

# Lượt 2

Code `253da32`, `1a04758`, `f6b0af4`, `6dfd459`, bàn giao `05ea2d8` (nền `671acc5`, đã gộp `integration/automation` `b08babd` ở `a5a5a6a`) · Ngày: 27/12/2026 · Kết luận: đang review

Chỉ xem phần sửa sau `a5a5a6a` và ảnh hưởng của nó. Chưa chạy ca nào trên web, chưa gửi request tới QA.

## Kết quả chạy lượt 2

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| 39 lớp offline | 261/261 Pass, 0 Skip |
| Dry-run TCFACE | 46 ca, 46 mã, không trùng |
| Dry-run toàn dự án | 731 bài, 470 TC_ID, không trùng mã |
| `git diff --check` trên `671acc5..05ea2d8` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
