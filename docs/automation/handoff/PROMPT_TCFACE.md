# Prompt automation TCFACE – FaceID Access Control

Soạn ngày 24/12/2026 theo Testcases A364:I409, nền `integration/automation` tại `456a521`. Dán phần dưới đường kẻ vào phiên viết code.

---

Viết automation Kotlin cho **TCFACE_001–046** của CP Swine Farm. Làm cả phần code, kiểm tra offline, review độc lập và bàn giao. Chỉ chạy trên QA khi Rin yêu cầu. Không sửa Google Sheets, merge hay push trong lượt này.

## 1. Đọc trước

- Đọc `AGENTS.md`, sau đó đọc `docs/automation/TRANG_THAI.md`, `PLAYBOOK.md`, `TONG_HOP_AUTOMATION.md`, `requirements/CHANGELOG.md`, `requirements/RESULT_MAPPING.md` và `handoff/README.md`.
- Xem `handoff/CAM_COMPLETE22.md`, `REVIEW_CAM_COMPLETE22.md` và mục “Dùng lại cho TCFACE” trong `handoff/TCVEH_001_052.md`. Đọc TCCAM_016/017 để học cách kiểm quyền và đọc lại trạng thái sau thao tác.
- [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A364:I409) là nguồn chốt kịch bản. Dò header và biên nhóm bằng cột A. Mốc hiện tại là dòng 364–409. Đọc A–I đúng nhóm. Nếu mã dịch, đối chiếu nội dung E–I và lập bảng mã cũ → mới.
- [Review UI v2](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit) dùng tab 01, 02, 03 dòng 327–436, 05 các dòng FACE, 06 từ dòng 188 và thay đổi sau mốc bàn giao. Dò theo Req ID và nội dung, không dựa riêng vào cột TC. Bỏ qua Q&A cũ.
- Đối chiếu [SRS v0.3](https://drive.google.com/file/d/1yyFPxhzTY2t1l8OKBqNZjjd64BE9vgUH/view) hoặc bản mới hơn đã chốt, mục 3.1.1, M03, FR-FID, ma trận quyền M08 và yêu cầu lưu trữ. Ghi rõ phiên bản, điều khoản và bước có khác biệt. Chỉ dùng [bảng gap](https://docs.google.com/spreadsheets/d/102Hae1WjJgmwEcArBNsQpRaPFm1-gTlFUoeTb4iEvoY/edit) để nhận diện lỗi có thể gặp.

## 2. Phân công và nhánh

Dùng đúng hai agent theo AGENTS.md. Agent code làm trên nhánh `tcface`, worktree đề xuất `D:\Java\Project\SF24face`. Agent review tự đọc sheet và kiểm đúng hash code đã bàn giao trong `D:\Java\Project\SF24face-review`. Kiểm tra nhánh và đường dẫn trước khi tạo. Giữ nguyên thay đổi của các phiên khác.

Kiểm tra nền integration mới nhất, ghi hash thực tế. Rà nhánh `tcrole` đang làm song song, nhất là TCROLE_008 và các hàm chung cho FaceID. Kiểm cả `fix/tcwall-complete23` nếu chưa gộp. Tránh tạo hai Page Object cho cùng một trang. Không sửa worktree của nhóm khác.

## 3. Quy tắc viết test

- Mỗi ID có một hàm JUnit 6, tên hàm, tag và tiền tố DisplayName trùng cột A. Thêm tag TCFACE, tag theo cột C và mô tả tiếng Việt. Mốc hiện tại có 24 HappyCase, 3 AccuracyAcceptanceCase, 4 E2ECase, 5 SecurityPermissionCase, 2 EdgeCase, 7 NegativeCase, 1 RecoveryCase.
- Lập bảng đối chiếu từng bước H với Expected I, kèm điều kiện F và dữ liệu G. Thông báo assertion bắt đầu bằng “Bước N:”. Không gộp nhiều bước thành một kiểm tra cuối. Không lấy giá trị đang kiểm làm kỳ vọng.
- Test gọi Page Object, không thao tác trực tiếp Page hoặc Locator. Page không chứa assertion. Client chỉ gọi API, spec đọc JSON. Dùng JUnit, BasePage.waitUntil và TextMatch.escape. Không Thread.sleep, println hoặc !!.
- Thiếu fixture hay hợp đồng API thì ghi đúng bước và điều kiện cần bổ sung. Làm tiếp các bước độc lập nếu an toàn. Phần chưa xác minh phải thể hiện partial/Blocked theo quy ước repo. Không tạo hàm rỗng để đủ mã. Sai Expected là Fail, kể cả khi đã có bug tương ứng.

## 4. Phạm vi theo đợt

Các số dưới đây mang tiền tố TCFACE_. Đọc lại đầy đủ các bước live trước khi viết. Ghi Req ID cụ thể cho từng ca trong bàn giao.

| Đợt | Mã | Nội dung phải kiểm | Nhóm Req ID |
|---|---|---|---|
| 1 | 001–003 | Bố cục EN, 6 box trên cả 3 tab, màu số, icon và nền. Đối chiếu tổng lượt hôm nay với Approved + Denied + Unknown, hồ sơ mọi trạng thái và số cổng có camera FaceID Online | FACE-VERIFY |
| 1 | 004–007 | 4 chip hướng dẫn, Zone và Camera đúng khu vực, dịch vụ và trạng thái. Kiểm lựa chọn qua chuyển trang, F5, đăng nhập lại và các nút trước khi chạy | FACE-VERIFY |
| 2 | 008–010 | Bật, F5, dừng pipeline, kiểm trạng thái khóa trong lúc chuyển. Luồng trực tiếp đúng camera, tối đa 5 lượt gần nhất đúng thứ tự | FACE-VERIFY |
| 2 | 011–012 | Người có hồ sơ Active, người chưa đăng ký, khẩu trang, ảnh in, màn hình điện thoại và hồ sơ hết hạn. Kiểm kết quả, lý do, chống ghi lặp, thời gian cập nhật và sự kiện Medium | FACE-VERIFY, EVT-LIST |
| 2 | 013 | Operator xem và làm mới được. Kiểm riêng Start, Stop và Face placement zone hiện nhưng không thao tác được | FACE-VERIFY, GEN-02 |
| 3 | 014–017 | Cột, giờ, độ tin cậy, nhận dạng, tìm kiếm kết hợp trạng thái, ngày, camera, cổng và phân trang 50 dòng | FACE-LOG |
| 3 | 018–021 | Mở và tải bằng chứng đúng lượt, Export đúng bộ lọc, lưu trữ 179/181 ngày và quyền xem, tải của Operator | FACE-LOG |
| 4 | 022–025 | Manual Registration, thứ tự ô, Gate, 4 Role Type, mặc định Employee, ảnh không đạt, chụp lại và lỗi từng trường | FACE-REG |
| 4 | 026–028 | Tạo hồ sơ Active, mã tự sinh, ngày trống, trùng User ID chọn No và Yes, cùng mặt khác mã, Last updated và box | FACE-REG, FACE-PROFILE |
| 4 | 029–030 | Dịch vụ gián đoạn rồi phục hồi, banner và dữ liệu form. Operator thêm được nhưng không ghi đè | FACE-REG |
| 5 | 031–033 | 6 bước Batch Upload, mẫu CSV và Excel 10 cột, 3 dòng mẫu, định dạng ngày, chọn file, ZIP quá 20 MB và Clear Upload | FACE-BULK |
| 5 | 034–036 | Phân loại Ready và từng lỗi, 6 box, xem trước chưa lưu, Upload, tải báo cáo, nộp lại riêng dòng lỗi và thao tác của Operator | FACE-BULK, FACE-PROFILE |
| 6 | 037–039 | Registered Profiles, 11 cột, tìm theo tên, mã, mô tả, lọc trạng thái và không có Delete | FACE-PROFILE |
| 6 | 040–042 | Form sửa, User ID khóa, giá trị sẵn có, trường bắt buộc, ngày sai, hồ sơ Expired trở lại Active và Last updated | FACE-PROFILE |
| 6 | 043–044 | Số hồ sơ trước khi xuất, file đúng toàn bộ kết quả. Operator xem và lọc, Export ẩn, API xuất 403, bút hiện nhưng khóa | FACE-PROFILE, GEN-02 |
| 7 | 045–046 | Android Chrome và iOS Safari dọc/ngang, video, danh sách gần đây, cuộn trong bảng, tải ảnh, form, upload và hộp sửa vừa màn hình | Các nhóm FACE, GEN-04 |

## 5. Thiết kế và dùng lại code

- Đặt test trong `tests/face`, page trong `pages/face`. Tách theo xác minh, nhật ký, đăng ký, nhập hàng loạt, hồ sơ và mobile. Tạo `FaceTestSupport` dựa trên AppTest hoặc BlockerTest. Dùng một page chung cho điều hướng, box và tab nếu có nhiều nơi gọi.
- Tham khảo `VehicleGatePage.chooseZone`, `VehicleTestSupport.gateOf`, `waitRunning`, `keepStopped`, `VehicleLogPage.openEvidence`, `VehicleBatchPage`, `SampleFiles`, `BasePage.collectDownloads`. Kiểm lại điều kiện FaceID trước khi dùng lại. Chỉ tách helper chung khi có caller thực tế. Không kéo tag TCVEH vào TCFACE.
- Theo `CameraFlowSupport` để xác nhận origin QA, chọn duy nhất camera và service, đo thời gian bằng đồng hồ monotonic. Theo `VehicleTestSupport.onTeardown` và `restoreEnvironment` để đăng ký hoàn nguyên trước khi ghi, chạy ngược thứ tự và báo mọi lỗi dọn dữ liệu.
- Dùng client/spec sẵn có cho camera, event, quyền. Thêm client và spec FaceID cho các hợp đồng đã xác nhận. Không suy đoán URL, field hay status. API phân trang phải đọc đủ trước khi so tổng, xác nhận vắng mặt hoặc so file. Thiếu schema không được coi là danh sách rỗng.

## 6. Dữ liệu và quyền riêng tư

1. Không đọc, in hay sao chép nội dung `.env`. Đặt ENV_FILE trỏ tới file của project chính nếu cần. Dùng EnvConfig, Role, tokenOf và khóa sẵn có. Chỉ thêm khóa còn thiếu vào `.env.example` với giá trị trống. Không hardcode URL, tài khoản hay mã camera.
2. Ghi bảng fixture theo từng TC. Cần khu vực, cổng, camera đúng và sai điều kiện, pipeline riêng, nhật ký đủ trang, lượt có và không có ảnh, hồ sơ Active/Expired, ảnh QA được phép dùng và các file mẫu. Đề xuất tiền tố `SF_TCFACE_` cho cấu hình mới. Chỉ thêm khóa có nơi dùng.
3. Dùng mã chạy và kiểm trùng trước khi tạo. Với hồ sơ sửa hoặc ghi đè, xác minh đúng ID thuộc bộ dữ liệu QA dành riêng. Không ghi đè hồ sơ chung. Hồ sơ FaceID đã đăng ký không xóa được. Ghi số hồ sơ tồn sau mỗi lượt, không tự retry các ca tạo dữ liệu. Không dùng DELETE để dọn.
4. Không lưu ảnh mặt, ảnh bằng chứng, token, số điện thoại, tên thật hoặc nội dung file xuất trong git, log, Allure hay thông báo lỗi. Tắt captureSessionArtifacts cho phiên chứa dữ liệu nhạy cảm. Đọc tệp trong thư mục tạm riêng, dọn đúng file do lượt chạy tạo kể cả khi lỗi. Không nhập ảnh cá nhân ngoài bộ QA.

## 7. Các bước cần bằng chứng riêng

- **008–013** ghi trạng thái ban đầu của đúng camera và service. Chỉ điều khiển pipeline QA dành riêng. Kiểm cả UI và trạng thái sau thao tác, hoàn nguyên dù assertion lỗi. Video phải có khung hình và tiến triển phát, chỉ thấy thẻ video chưa đủ.
- **011–012** dùng InstallationCheckpoints.request và mẫu VehiclePassSupport.confirm cho thao tác tại camera. Mở Access Log trước khi phát sinh lượt. Ghi mốc đếm, ID gần nhất và thời điểm bắt đầu. Với 011 kiểm người A đứng 20 giây chỉ có một lượt, ghép đúng camera và lượt ở cả hai màn hình trong 5 giây theo sheet. Không tính từ lúc người hỗ trợ bấm xác nhận xong. Không dùng event MQTT giả làm bằng chứng nhận diện. Thiếu người hoặc thiết bị thì nêu rõ phần chưa kiểm.
- **020** cần L179, L181, P179, P181 có bằng chứng đã tồn tại với mốc giờ QA. Kiểm bảng, API nhật ký và tải ảnh riêng. Không đổi đồng hồ hệ thống. **042** dùng hồ sơ đã qua ngày hết hạn theo giờ Việt Nam. Phân biệt quan sát trạng thái hiện tại với chứng minh chuyển trạng thái qua ngày.
- **024, 026–030** phân biệt ảnh hợp lệ và kết quả nhận diện thực. Với 028 kiểm dữ liệu trước và sau cả hai lựa chọn. Với 029 phối hợp dev mô phỏng sự cố trên QA riêng, kiểm giữ ảnh và form, chờ phục hồi rồi xác nhận hồ sơ chỉ tạo một lần. Không tự dừng dịch vụ dùng chung.
- **032–036** kiểm nội dung file sau khi tải. Tạo bộ dữ liệu có kết quả mong đợi cho từng dòng, kiểm mã trùng, thiếu ảnh, ảnh nghi giả mạo và các lỗi khác theo sheet. Sau Validate đối chiếu chưa tạo hồ sơ. Sau Upload đối chiếu từng mã được tạo, từng mã bị loại và báo cáo lỗi. Khi nộp lại kiểm cả hồ sơ cũ không bị nhân đôi.
- **013, 021, 030, 036, 044** kiểm đúng phiên Operator và quyền mặc định trước khi chạy. Phân biệt nút ẩn với nút hiện nhưng khóa. Chờ trang tải xong trước khi kết luận phần tử vắng mặt. Kiểm mã HTTP và trạng thái sau thao tác theo từng bước. Không áp quy tắc Export của Profiles cho Access Log.
- **045–046** dùng DeviceProfile đúng engine và kích thước cột G, kiểm cả hai hướng. Đo độ rộng trang riêng với vùng cuộn của bảng. Bàn giao ghi rõ phần giả lập và phần cần đối chứng thiết bị thật.

## 8. Xử lý chênh lệch

Đối chiếu kỹ Expired và Disabled, quyền Operator thêm và sửa, quy tắc ghi đè, hạn lưu nhật ký và ảnh, điều kiện sinh event. Không tự thay Expected theo web hay ghi đè Testcases. Nếu nguồn lệch, ghi TC_ID, bước, Req ID, nội dung hai bên và ảnh hưởng. Tách riêng phần chờ chốt, tiếp tục ca độc lập. Locator chưa xác minh bằng DOM phải ghi là giả định. Không mở rộng sang TCFPZ hay TCFMON.

## 9. Kiểm tra và review

Sau mỗi đợt kiểm diff, compile, dry-run và quét bí mật. Dùng lệnh tại worktree tương ứng.

```bat
git diff --check
gradlew.bat :tests:compileTestKotlin
gradlew.bat :tests:test --test-dry-run --tests "*tests.face*"
gradlew.bat :tests:test --test-dry-run
gradlew.bat :tests:secretScan
```

Đối chiếu từng ID giữa cột A, tên hàm, tag, DisplayName và danh sách Gradle thu được. Giải thích mọi mã thiếu, dư, trùng hoặc bị lọc. So với mốc nền thực tế để phát hiện mất test module khác. Kiểm offline parser và bộ tạo file với dữ liệu giả không chứa ảnh thật. Secret scan phải đạt trước mỗi commit.

Agent review tự đối chiếu E–I, kiểm luồng lỗi, thời gian, dữ liệu dùng chung, rò rỉ ảnh, kiểm tra âm tính và logic hoàn nguyên trên worktree riêng. Chỉ sửa và commit file REVIEW. Nếu Cần sửa, agent code sửa và bàn giao hash mới cho review lại. Xếp lịch riêng theo PB-012. Không ghi Pass nghiệp vụ dựa vào compile hoặc dry-run.

## 10. Bàn giao

Theo mẫu A và B tại `docs/automation/handoff/README.md`, tạo `TCFACE_001_046.md` và `REVIEW_TCFACE_001_046.md` trong cùng thư mục. Cập nhật PLAYBOOK, TRANG_THAI và TONG_HOP_AUTOMATION theo đúng bằng chứng. Ghi helper có thể dùng lại cho TCFPZ và TCFMON.

| Req ID | TC_ID live và dòng | Hàm và file:dòng | Bước đã kiểm | Fixture và dữ liệu còn lại | Kết quả | Bước còn thiếu |
|---|---|---|---|---|---|---|

Báo hash code, hash review, kết luận, số mã có code và partial, số mã chưa viết, compile, dry-run, secretScan và kết quả chạy thật nếu có. Liệt kê riêng các việc cần dev, người tại camera và thiết bị thật.
