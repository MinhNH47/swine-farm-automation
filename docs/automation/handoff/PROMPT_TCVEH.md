# Prompt automation TCVEH – Vehicle Access Control

Soạn ngày 22/12/2026 từ Testcases `A447:I498`, SRS v0.1 mục 3.1.7, Review UI v2 (tab 03, 05, 06, 08), danh sách gap SRS–code và code tại `500185d`. Dán toàn bộ phần dưới đường kẻ vào session code.

---

Tiếp tục automation CP Swine Farm trên project SwineFarm trong IntelliJ. Module: **TCVEH – Vehicle Access Control**, TCVEH_001–052, 52 TC, chưa có code.

## 1. Đọc trước

- `AGENTS.md`, `docs/automation/TRANG_THAI.md`, `PLAYBOOK.md`, `TONG_HOP_AUTOMATION.md`, `requirements/CHANGELOG.md`, `requirements/RESULT_MAPPING.md`, `handoff/README.md`.
- `handoff/TCUSER_001_031.md` và `REVIEW_TCUSER_001_031.md` để theo cách bàn giao gần nhất.
- PLAYBOOK cần áp dụng: PB-001, 002, 003, 009, 012, 016, 018, 020, 025, 028, 033, 035, 041, 046, 047, 049, 055, 059, 060.
- [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit): dò cột A tìm TCVEH (ngày 22/12 ở dòng 447–498), đọc A–I và Z–AC (Execution Type, Manual Steps). Đây là nguồn chốt.
- [SRS v0.1](https://drive.google.com/file/d/1v4wqofQ3AW9TQfjuhJFYvrzS1tU4NMSC/view): mục 3.1.1, 3.1.7 (FR-VEH-01–15), 4.1 (AC-04, AC-05), 4.3 (OI-05, 06, 07, 22, 26).
- [Review UI v2](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit): tab 02 (GEN-01–04, 06–10, 15, 21), 03 (dòng 473–588: VEH-VERIFY, VEH-LOG, VEH-REG, VEH-BULK, VEH-LIST), 05 (các dòng VEH), 06 (từ 15/12), 08 (STT 20–26, 31, 35).
- [Gap SRS–code](https://docs.google.com/spreadsheets/d/102Hae1WjJgmwEcArBNsQpRaPFm1-gTlFUoeTb4iEvoY/edit): GAP-077–096. Đối chiếu với code web ngày 25/11/2026 nên có thể đã cũ.

Thứ tự khi các nguồn lệch nhau: Testcases, SRS v0.1, Review UI. Bỏ qua các câu hỏi và trả lời cũ (tab Q&A của Testcases, tab 07 của Review UI). Mục SRS còn ở trạng thái "Mở" thì làm theo TC và ghi vào phần "Chờ SRS" của bàn giao.

## 2. Nhánh và worktree

- Nền: `integration/automation`, mốc `500185d`. Fetch và kiểm tra commit mới nhất trước khi tách nhánh.
- Nhánh `tcveh`, worktree `D:\Java\Project\SF22veh`. Agent review dùng worktree riêng `D:\Java\Project\SF22veh-review`.
- Chạy Gradle ở worktree khác thì đặt `ENV_FILE` trỏ tới `.env` của project chính. Không mở file đó.
- Giữ nguyên mọi thay đổi chưa commit và các worktree của session khác.

## 3. Quy tắc chung

1. Dùng đúng hai agent, code và review độc lập, theo `AGENTS.md`.
2. Đối chiếu từng Pre-condition, Data input, Steps, Expected với test. Mỗi bước có Expected phải có assertion, thông báo bắt đầu bằng "Bước N:".
3. Tên hàm, `@Tag`, tiền tố `@DisplayName` đúng TC_ID ở cột A. Thêm tag theo Scenario Type.
4. Không tạo placeholder để tăng số lượng. TC làm được một phần thì kết thúc Blocked và ghi rõ bước còn thiếu.
5. Test không gọi `Page`, `Locator`. Page Object không chứa assertion. Không `Thread.sleep`, `println`, `!!`.
6. Không truy cập production. Không đọc `.env`. Không hardcode URL, IP, tài khoản, mật khẩu, mã camera, mã khu vực.
7. Chỉ thay đổi dữ liệu trên QA, có fixture riêng và hoàn nguyên kể cả khi test lỗi giữa chừng. Xe đã đăng ký là ngoại lệ, xem mục 6.
8. Viết code từ TC trước. Chỉ chạy TC trên web khi Rin yêu cầu. Locator chưa khảo sát trên DOM thật thì ghi "giả định" trong bàn giao.
9. Web mất kết nối: `BaseTest`, `BasePage`, `ServerCheck` đã ngắt TC hiện tại và sang TC kế tiếp. Không tự bắt lỗi mạng trong test.
10. Commit trên nhánh `tcveh`. Chưa merge, chưa push, chưa sửa Google Sheets.
11. Chỉ ghi Pass cho test đã thực sự chạy thành công. Compile và dry-run ghi riêng.

## 4. Phạm vi 52 TC

| Đợt | TC_ID | Nội dung | Req ID |
|---|---|---|---|
| 1a. Xác minh xe, chỉ xem | 001 | Bố cục EN, 5 box, 3 tab | VEH-VERIFY-01, 02, 04, 05 |
| | 002 | 5 box khớp nhật ký hôm nay | VEH-VERIFY-03 |
| | 004, 005 | Chưa chọn khu vực, chọn khu vực và camera | VEH-VERIFY-06, 07, 43 |
| | 007 | Thời gian khử trùng, giá trị sai | VEH-VERIFY-10 |
| | 011, 012 | Live Gate Monitoring, kết quả biển số khi chưa có xe | VEH-VERIFY-16, 17 |
| | 021 | Recent results | VEH-VERIFY-28, 29, 30 |
| | 022 | Hộp Draw zone, chỉ hủy | VEH-VERIFY-32, 33, 34 |
| | 031 | Chữ VI, đổi ngôn ngữ không gọi `/api` | VEH-VERIFY-36; VEH-LOG-18 |
| 1b. Nhật ký | 025, 026, 027 | Cột, dữ liệu, bằng chứng | VEH-LOG-01–12 |
| | 029, 030 | Export, quyền Operator | VEH-LOG-15, 17 |
| 1c. Đăng ký, chỉ xem và validation | 032, 033, 034, 036 | Form thủ công, biển số, ngày, ảnh | VEH-REG-01–10 |
| | 038, 039 | Bố cục hàng loạt, file mẫu | VEH-BULK-01–04 |
| | 043, 044, 045, 046, 048 | Danh sách, tìm lọc, không có Delete, hộp Edit, Export | VEH-LIST-01–08, 11–15 |
| | 050 | Chữ VI | VEH-REG-13; VEH-BULK-13; VEH-LIST-17 |
| 2. Tạo, sửa hồ sơ xe | 035, 037 | Đăng ký thủ công, quyền Operator | VEH-REG-11, 12 |
| | 040, 041, 042 | Kiểm tra file, đăng ký hàng loạt, quyền Operator | VEH-BULK-05–12 |
| | 047, 049 | Sửa xe, Expired về Active, quyền Operator | VEH-LIST-09, 14, 16 |
| 3. Cấu hình cổng, pipeline | 006, 008 | Thời gian khử trùng, thời gian cách ly | VEH-VERIFY-08, 09, 10, 41 |
| | 009, 010 | Bật, tắt pipeline 1 và nhiều camera | VEH-VERIFY-11–15 |
| | 023 | Lưu vùng | VEH-VERIFY-33, 34 |
| | 024 | Quyền Operator | VEH-VERIFY-35 |
| | 051, 052 | Android, iOS, màn dọc và ngang | VEH-VERIFY-37; VEH-LOG-19; VEH-REG-14; VEH-BULK-14; VEH-LIST-18 |
| 4. Lượt xe, cần dev phát | 013, 014, 015, 016 | Đạt đủ bước, thiếu khử trùng, thiếu rửa, thiếu cách ly | VEH-VERIFY-18, 19, 21–23, 31, 38–42 |
| | 017 | Xe máy | VEH-VERIFY-31, 38 |
| | 018, 019 | Biển chưa đăng ký, xe hết hạn | VEH-VERIFY-26, 27, 31; VEH-LIST-09 |
| | 020 | Mức event và chuông | VEH-VERIFY-31 |
| | 028 | Nhiều camera ghi 1 dòng, phân trang | VEH-LOG-13, 14, 16 |
| | 003 | Qua 00:00, box về 0 | VEH-VERIFY-03 |

Số ca: đợt 1 có 27, đợt 2 có 7, đợt 3 có 8, đợt 4 có 10. Sheet ghi 10 ca đợt 4 là Hybrid, 42 ca còn lại Automated.

Làm theo thứ tự đợt. Mỗi đợt compile, dry-run và `secretScan` đạt, commit rồi mới sang đợt sau.

Có requirement nhưng chưa có TC, chỉ ghi vào báo cáo: VEH-LOG-20 (sửa tay biển số), VEH-VERIFY-44, 45 (biển OCR, so khớp và chốt biển), trạng thái "Chưa xác định" khi thiếu vùng phun, luồng Need Review và AI Error, lịch sử sửa hồ sơ (FR-VEH-06), xe thuộc Danh sách từ chối đến cổng.

## 5. Thiết kế code

Dùng lại:

- `AppTest`: `loginAs`, `newSecondSession`, `tokenOf`, `assertColor`. `NavBarPage`, `ConfirmDialogPage`, `Boxes.kt`, `CssColor`, `MetricCards`, `BasePage.waitUntil`, `appears`.
- `EventsPage`, `EventApiClient`, `EventBellPage` cho bước AI Events và chuông (014–017, 019, 020).
- `CameraApiClient`, `CameraListSpec` để kiểm fixture camera Online trước khi mở UI.
- Cách bắt request khi đổi ngôn ngữ và cách gom Blocked trong `tests/user/UserTestSupport.kt` (`changeLanguageOffline`, `assertDevText`, `block`, `finishWithBlockers`). Cần dùng ở module thứ hai thì chuyển lên `tests/support`, không chép.
- `InstallationCheckpoints` (cặp tệp `ready`/`confirmed`, PB-055) cho đợt 4. Lớp này đang `internal` trong `tests/installation`. Chuyển lên `tests/support` và giữ nguyên hành vi TCINS.

Tạo mới:

- `pages/vehicle/VehicleAccessPage.kt`: đầu trang, box, tab.
- `pages/vehicle/VehicleGatePage.kt`: thiết lập cổng, pipeline, live, kết quả biển số, giám sát 3 bước, Recent results.
- `pages/vehicle/VehicleZoneDialog.kt`: hộp Draw zone.
- `pages/vehicle/VehicleLogPage.kt`: bảng nhật ký, bộ lọc, khung bằng chứng.
- `pages/vehicle/VehicleRegistrationPage.kt`, `VehicleBatchPage.kt`, `RegisteredVehiclesPage.kt`.
- `api/client/VehicleApiClient.kt`; `api/spec/VehicleLogSpec.kt`, `VehicleWhitelistSpec.kt`.
- `tests/vehicle/`: class theo đợt và `VehicleTestSupport.kt` chứa fixture.

Trước khi sửa file dùng chung:

- `BaseApiClient` chỉ có `get`, `post`, `patch`. Cần `put` thì xem nhánh `fix/tccam-complete22` đã thêm chưa để dùng cùng chữ ký.
- Tải file: `EdgeServicesPage.inspectLogDownload` và `CameraPlaybackPage.inspectDownloadedClip` đã có cách làm. Module này tải nhiều loại file nên tách một hàm chung, đọc xong thì xóa tệp kể cả khi assertion lỗi.
- Project chưa có thao tác chọn file. Viết một hàm trong page object cho cả ảnh và CSV.
- File mẫu (`plate.jpg`, `plate.png`, `plate.pdf`, `vehicles.*`) sinh lúc chạy trong thư mục tạm, không commit và không thêm thư viện chỉ để tạo `.xlsx`.

Endpoint đã biết:

| Việc | Endpoint | Nguồn |
|---|---|---|
| Nhật ký | `GET /api/vehicle-access/log` (`limit`, `areaId`, `cameraId`, `search`) | TC, gap |
| Danh sách xe | `GET /api/vehicle-access/whitelist` | TC |
| Đăng ký, sửa xe | `POST /api/vehicle-access/whitelist`, `PATCH …/whitelist/{id}` | Review 05, gap |
| Thời gian khử trùng | `GET`, `PUT /api/vehicle-access/areas/{areaId}/disinfection` | TC, gap |
| Camera, trạng thái, vùng | `GET /api/cameras?zone=…&service=vehicle`, `GET /api/ai-services/disinfection/camera-state`, `GET /api/cameras/{id}/vehicle-zones` | TC |
| Bật pipeline | `POST /api/ai-services/{name}/use-camera` | Gap |

Endpoint lấy từ gap thuộc bản web 25/11, phải xác nhận qua Network trước khi dùng. Chưa có: tắt pipeline, lưu vùng, thời gian cách ly, Xuất nhật ký, Xuất danh sách xe, tải bằng chứng. Không đoán endpoint.

## 6. Fixture

**Khóa cấu hình.** Thêm vào `.env.example`, để trống giá trị:

- Khu vực và camera. Các TC cần trạng thái khác nhau nên không dùng chung một bộ:
  - 005: 4 camera (trước, sau, khử trùng đã vẽ vùng; cách ly chưa vẽ).
  - 006, 007, 009, 011, 012, 022, 051, 052: 3 camera, camera 3 chưa vẽ vùng.
  - 010: 3 camera đều đã vẽ vùng.
  - 003, 013–018, 020, 028: đủ camera 3 bước, đã vẽ Vùng phương tiện và Vùng phun thuốc, pipeline đang chạy.
- Xe có sẵn: `51D-67890` (044, 046, 048, 049, 051, 052), xe Disabled, xe Expired.
- Chữ "theo dev cung cấp": khóa `SF_TCVEH_EN_*`, `SF_TCVEH_VI_*`. Trống thì kiểm phần còn lại của TC rồi kết thúc Blocked.
- Thời gian khởi động pipeline tối đa (009) và mặc định cách ly (008).
- Môi trường nhật ký rỗng (029 bước 3), thư mục checkpoint, cờ xác nhận dev sẵn sàng phát lượt.

Trước mỗi TC đọc API để xác nhận fixture đúng trạng thái. Sai thì báo Blocked và nêu điều kiện, không tự sửa cấu hình của khu vực.

**Biển số.** Xe đã đăng ký không xóa được:

- Mẫu biển dùng 4 số cuối của mã chạy `yyyymmddhhmmss`, tức phút và giây, nên có thể trùng xe của lượt trước. Đọc whitelist trước, trùng thì đổi mã chạy.
- Chỉ đăng ký xe khi các bước trước đã đạt. Ghi mọi biển đã tạo vào bàn giao.
- Không gọi `DELETE …/whitelist/{id}` để dọn, dù backend cũ còn endpoint này. SRS cấm xóa hồ sơ xe.
- 013–016, 020, 028 cùng cần xe `60C-5…`. Dùng một xe cho cả lượt chạy.
- 047 cần xe Expired. Lấy xe từ cấu hình. Muốn tự tạo xe có Valid to hôm qua thì kiểm web có cho phép trước.

**Lượt xe (đợt 4).** Dev phát bằng công cụ giả lập hoặc cho xe thật đi qua:

- Test ghi tệp `ready` kèm biển số và kịch bản, chờ tệp `confirmed` có mốc giờ của dev. Hết hạn chờ thì Blocked.
- Tìm lượt theo biển số và mốc giờ, không lấy "dòng đầu" làm bằng chứng duy nhất. Sau đó mới kiểm vị trí dòng đầu theo TC.
- Không tự gửi MQTT hay ghi API để giả lượt xe.
- 003 chỉ chạy trong khung 23:50–00:05 giờ Việt Nam. Ngoài khung thì Blocked ngay, không chờ.

## 7. Bảo vệ dữ liệu dùng chung

- 006, 008, 023, 024: chụp giá trị trước test, teardown trả lại và đọc lại để xác nhận. Khu vực đang chạy thật thì Blocked.
- 009, 010, 023, 051, 052 bật pipeline. Teardown tắt đúng pipeline do test bật. Pipeline đã chạy từ trước thì Blocked, không tắt hộ.
- 009 bước 1: theo GAP-087, web có thể vẫn bật được camera chưa có vùng. Khi đó báo Fail và tắt pipeline.
- 007, 022, 033, 034 kỳ vọng không lưu. Vẫn đăng ký hoàn nguyên phòng khi web lưu nhầm. Hồ sơ xe lưu nhầm thì nêu biển số trong thông báo lỗi.
- 024, 030, 049 gửi request bằng token Operator và kỳ vọng 403. Request được chấp nhận thì báo Fail và trả lại trạng thái.
- 045 chỉ kiểm UI. Không gửi request xóa.
- 049 sửa `51D-67890` rồi trả lại. "Last updated" vẫn đổi, ghi vào bàn giao.
- 020 bấm chuông, đánh dấu đã đọc toàn bộ event của tài khoản. 016 và 020 đo số chuông nên chạy riêng theo PB-012, PB-035.
- Đợt 3 và 4 không chạy cùng TCCAM, TCWALL, TCEVT, TCDASH vì đụng pipeline, event và số xe trong ngày. Ghi giờ bắt đầu, kết thúc.
- Không đổi quyền nhóm để chạy TC. Quyền Operator khác mặc định thì Blocked.

## 8. Điểm cần xử lý theo requirement hiện tại

**Testcases tự lệch, làm theo cột "Cách làm" và ghi vào bàn giao để Rin chốt:**

| TC_ID | Vấn đề | Cách làm |
|---|---|---|
| 037 | Data input thiếu Vendor, trong khi Vendor cần nhập (032, 034) | Nhập "An Phát" |
| 049 và 046 | 049 sửa ô Note ở hộp Edit, danh sách ô của 046 không có Note | Không có ô Note thì Blocked ở bước 3, không đổi sang ô khác |
| 033 | Bước 4, 5 không nêu Vendor. Để trống thì web chặn vì Vendor, che mất lỗi biển số | Nhập sẵn Vendor và ngày hợp lệ |
| 002, 025 | Request `limit=200` nhưng so với tổng số lượt | Kiểm API có trường tổng hoặc phân trang. Không đủ dữ liệu thì Blocked, không so số bị cắt |

**SRS còn mở:**

- OI-05, dung sai thời gian phun 10%: 013, 016, 018, 020, 028 phun 65 giây trên yêu cầu 60 giây (+8,3%). Nếu chốt dải dung sai, các lượt này rơi vào khoảng Cảnh báo thay vì Passed. Hiện làm theo TC: Passed.
- OI-22: xe chưa đăng ký ra Denied hay Need Review. Hiện làm theo 018: Denied.
- OI-06: cách chấm rửa sơ bộ. OI-26: nguồn lịch hẹn cho nhãn Scheduled.

**Web có thể chưa làm (gap ngày 25/11).** Viết assertion theo TC, không nới. Kiểm lại trên QA khi được chạy:

| Gap | Hiện trạng ghi trong gap | TC_ID |
|---|---|---|
| 078 | Chưa có cách ly | 008, 013, 016, 018, 020, 028 |
| 079 | Chưa có kết quả rửa sơ bộ | 013, 015, 017, 018, 020, 028 |
| 080 | Biển số giả lập. Review UI ngày 16/12 ghi đã đọc từ camera | Đợt 4 |
| 082 | Nhật ký chưa có người quyết định | 013–017, 025, 029 |
| 083 | Chưa lưu cổng, chính sách; chưa có Danh sách từ chối | 032, 035, 040–044, 050 |
| 084 | Export, bộ lọc, phân trang nhật ký chưa có; giờ chỉ `hh:mm` | 025, 026, 028, 029, 030, 051, 052 |
| 085 | Lượt xe chưa có tệp bằng chứng | 027, 030 |
| 077 | Còn nút và API xóa xe | 045, 049 |
| 089 | Chưa có trạng thái Expired | 043, 045, 047 |
| 092 | So biển chưa chuẩn hóa (cần kiểm lại) | 033 |
| 093 | Chưa điền sẵn biển vào form | 018 |
| 094 | Chỉ nhận CSV | 038, 039 |
| 095 | Xe máy chưa tạo lượt (cần kiểm lại) | 017 |

**Khi viết assertion:**

- 017, 020 kiểm "không có event": chờ lượt xuất hiện trong nhật ký, rồi quan sát hết khoảng thời gian TC nêu mới kết luận.
- 001, 004, 025, 045 kiểm phần tử vắng mặt: chờ dữ liệu tải xong trước.
- 013, 014, 016: thời gian thực tế theo xe do dev phát. So với Data input và mốc dev xác nhận, không nới tùy ý.
- 030, 049: nút phải hiện, mờ và không tạo request hay tệp tải về. Không chỉ kiểm thuộc tính `disabled`.
- 026: `Need Review` và `AI Error` là giá trị hợp lệ của DECISION. Không yêu cầu nhật ký phải có đủ mọi giá trị.
- 029, 048: đọc CSV theo cột, giữ dấu tiếng Việt và dấu phẩy trong ô. So số dòng, tên cột và nội dung.
- 051, 052 chạy giả lập (Chromium, WebKit). Ghi cần đối chứng thiết bị thật.

## 9. Kiểm tra và review

1. Compile, `git diff --check`.
2. `gradlew.bat :tests:test --test-dry-run --tests "*tests.vehicle*"`: đủ mã của các đợt đã làm, 52 mã nếu làm hết, không thiếu, dư, trùng so với cột A.
3. Dry-run toàn dự án để chắc module khác không mất ca. Mốc trước khi làm: 291 ca.
4. Khi Rin yêu cầu chạy thật: chạy theo đợt, Fail thì chạy lại 2 lần. Đợt 2 không chạy lại tự động vì mỗi lượt để lại hồ sơ xe.
5. Có sửa `BaseApiClient`, `AppTest`, `UserTestSupport` hoặc `InstallationCheckpoints` thì dry-run và rà nơi gọi ở TCINS, TCUSER, TCEVT, TCCAM.
6. `gradlew.bat :tests:secretScan` đạt trước mỗi commit và sau mỗi lượt chạy. Dựa vào exit code, không dò chữ trong log.
7. Agent review kiểm đúng hash trên worktree riêng, tự đọc sheet, soi kỹ teardown pipeline và cấu hình khu vực, assertion có thể đạt sai, chỗ kết thúc Blocked che mất lỗi thật. Cần sửa thì code sửa rồi review lại.

## 10. Bàn giao

- `handoff/TCVEH_001_052.md` theo mẫu A, `handoff/REVIEW_TCVEH_001_052.md` theo mẫu B.
- Cập nhật PLAYBOOK, TRANG_THAI, TONG_HOP_AUTOMATION trên nhánh `tcveh`. Chỉ thêm phần của TCVEH.
- Ghi các hàm dùng lại được cho TCFACE, TCFMON, TCPPE, TCPIG: chọn khu vực và camera, bật tắt pipeline, vẽ vùng, đăng ký hàng loạt, khung bằng chứng, checkpoint với dev.

Báo cáo cuối:

| Req ID | TC_ID live | TC_ID code | Thay đổi | File:dòng | Kết quả xác minh | Trạng thái |
|---|---|---|---|---|---|---|

Kèm số TC thêm và blocked; số TC chạy thật Pass, Fail; điều kiện để mở từng TC blocked; danh sách việc cần dev cung cấp; điểm lệch giữa Testcases, SRS và Review UI; hash code và hash review.

Mục tiêu 52/52 TC có automation thực chất nếu đủ requirement. Thiếu fixture hoặc endpoint thì ghi điều kiện Blocked và làm tiếp các TC độc lập.
