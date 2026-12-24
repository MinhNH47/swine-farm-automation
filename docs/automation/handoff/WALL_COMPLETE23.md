# WALL_COMPLETE23 · Camera Wall

23/12/2026 · `fix/tcwall-complete23` từ `456a521b3635c9f4a87b7c474e93b48a16179698`.

## Testcases

Đọc cột A trước. Header `A28`, phạm vi `A227:A243` gồm đúng TCWALL_001–017, từ `TCEVT_034` ở A226 đến `TCCPB_001` ở A244. Mỗi mã live trong bảng dưới cũng là mã trong tên hàm, tag TC_ID và tiền tố DisplayName. Đối chiếu A–I, Scenario Type và tag nền tảng. [Testcases A227:I243](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A227:I243)

Review UI v2 tab 03, dòng 119–138, tab 02 GEN-03/04/06/07 và tab 06 dòng 188 chốt SRS v0.1. WALL-LIVE-12 dùng event **Critical hoặc High có Status New**. Event đã xử lý bằng Resolved hoặc False Positive rời tập đếm. Người rời ROI vẫn giữ Alert nếu còn event New. Medium và Low không bật Alert. Ghi chú ở tab 05 dòng 21 và câu 826 trong tab 07 phản ánh rule ROI cũ. Dòng 189 trở đi trống trong phạm vi kiểm. WALL-LIVE-19/20 chưa có dòng Testcases trong A227–I243. [Review UI v2 – WALL-LIVE](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=175898624&range=A118:J138) [Lịch sử SRS 22/12](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=763434593&range=A188:E188)

| Dòng | TC_ID | Scenario tag | Req ID | Phạm vi code sau rà | Trạng thái |
|---:|---|---|---|---|---|
| 227 | TCWALL_001 | HappyCase | WALL-LIVE-01–05, 07–08, NAV-SHELL-05/11/20 | Kiểm sidebar System Admin 12 mục, mở Wall trong 10 giây, 4 cột, số và màu box, bố cục ô, footer, API. Phụ đề EN và trường trạng thái cần cấu hình theo xác nhận. | Chưa chạy |
| 228 | TCWALL_002 | HappyCase | WALL-LIVE-01, 03, 05, 08, 10, 13, 15–16, 18 | Giữ kiểm từng lần EN/VI, document, request-start và toàn bộ mặt chữ VI. Khung modal và icon dùng selector dùng chung đã rà lại. | Chưa chạy |
| 229 | TCWALL_003 | HappyCase | WALL-LIVE-05–06 | Giữ ba màn hình và hai API, Alert là tập con Online, chỉ Online/Offline. | Chưa chạy |
| 230 | TCWALL_004 | HappyCase | WALL-LIVE-03, 06, 16 | Giữ bộ lọc khi đổi chế độ, tập ID API và 0 dòng hợp lệ. Với từng dòng có cảnh báo, kiểm đúng nhãn Active và icon tam giác. | Chưa chạy |
| 231 | TCWALL_005 | HappyCase | WALL-LIVE-04 | Giữ màu, lọc Offline và document qua List rồi Grid. | Chưa chạy |
| 232 | TCWALL_006 | HappyCase | WALL-LIVE-07–08, GEN-01 | Giữ giới hạn 10 giây, khung hình giải mã có thời gian phát tăng, theo dõi tab mới, đồng hồ 5 giây và sai số 2 giây theo VN. | Chưa chạy |
| 233 | TCWALL_007 | HappyCase | WALL-LIVE-10–11 | Giữ nhãn, hình học, No Signal, màu và dấu en dash. Kiểm click không mở cả khung thiếu video, không lỗi Console. | Chưa chạy |
| 234 | TCWALL_008 | E2ECase | WALL-LIVE-09, 12, 16–17, EVT-LIST-19, EVT-DETAIL-13 | `CameraWallAlertTest.kt` kiểm A0/K0, người thật thiếu ủng vào/rời ROI. High New bật/giữ Alert, viền và màu, List Active. Resolve đúng event mới ở tab khác, UI giảm trong 5 giây, tổng PPE tăng đúng 1. | Chưa chạy |
| 235 | TCWALL_009 | EdgeCase | WALL-LIVE-09, 12, 16–17, EVT-LIST-04, 19, EVT-DETAIL-13 | `CameraWallAlertTest.kt` dùng PPE đủ thật có chứng cứ Low, ba payload MQTT của sheet và đối chứng backend. Medium không bật Alert. Hai event High/Critical tính một camera. False Positive một event vẫn giữ, Resolve nốt thì tắt. | Chưa chạy |
| 236 | TCWALL_010 | E2ECase | WALL-LIVE-08–09, 12, 17, EVT-LIST-04/10, PIG-SESSION | `CameraWallAlertTest.kt` dùng người chưa đăng ký thật, lượt xe từ công cụ dịch vụ, heo thật qua vùng đếm. Kiểm event Medium/Low, số đếm và mã lô, E1 Camera Offline qua MQTT và Reset phiên của lượt. | Chưa chạy |
| 237 | TCWALL_011 | HappyCase | WALL-LIVE-13 | Giữ hai điểm mở, vị trí tên/khu vực/LIVE, màu, X, chuỗi mã và hướng dẫn. Chờ video thật mỗi lần mở. | Chưa chạy |
| 238 | TCWALL_012 | EdgeCase | WALL-LIVE-14 | Giữ X, backdrop thực và Esc, kiểm đúng mode/bộ lọc sau mỗi lần đóng, Console sạch. | Chưa chạy |
| 239 | TCWALL_013 | HappyCase | WALL-LIVE-15–16 | Sửa nguồn ba nhãn EN theo dev, kiểm đúng text ID đơn cách, khu vực là dòng phụ. Đối chiếu toàn bộ ID/status và Active/tam giác. | Chưa chạy |
| 240 | TCWALL_014 | RecoveryCase | WALL-LIVE-17, GEN-06 | Camera riêng khác cặp chung. GET mỗi 5 giây. API mất mạng ≤30 giây và phục hồi ≤60 giây từ mốc thao tác. Lưới, box và dòng List trong cùng cửa sổ ≤5 giây sau khi API đổi, giữ document. | Chưa chạy |
| 241 | TCWALL_015 | EdgeCase | WALL-LIVE-07–09, 12, 17, CAM-ADD-01–22, CAM-LIST-23 | `CameraWallLifecycleTest.kt` chạy wizard năm bước, hai kiểm tra đạt, bỏ AI. T0+1 trong 5 giây từ khi chuyển lại tab, LIVE và hình trong 10 giây khi quan sát ô, hai API. Xóa đúng fixture, API và UI trở lại T0. | Chưa chạy |
| 242 | TCWALL_016 | HappyCase, Android | WALL-LIVE-13–14, 18, GEN-04 | Sửa kiểm khung thực và vùng tối, giữ hai chiều, kiểm cuộn bảng và hình chạy khi mở từ List. Android Chromium giả lập, cần Chrome trên thiết bị thật để đối chứng. | Chưa chạy |
| 243 | TCWALL_017 | HappyCase, iOS | WALL-LIVE-13–14, 18, GEN-04 | Cùng luồng như 016. WebKit giả lập, cần Safari trên thiết bị iOS thật để đối chứng. | Chưa chạy |

## Thay đổi và điều kiện QA

- `CameraWallAlertTest.kt` dùng origin, broker và farm QA đã xác nhận riêng. Phải có camera PPE, Face Monitoring, khử trùng và đếm được dev cấp theo từng ca, đã gán Edge và chạy đúng pipeline, ROI/đồng phục/vùng xe/vùng đếm đã lưu. Dev tạm dừng nguồn AI ngoài phạm vi trước lượt và xác nhận cô lập. Nếu thấy High/Critical New có trước, dừng ở bước 1 để giữ dữ liệu sẵn có. Ca 008/009 cũng cần cặp Online/Offline của sheet.
- `InstallationCheckpoints` sinh thư mục mới theo lượt bên trong thư mục `SF_TCWALL_CHECKPOINTS` hoặc `SF_CAMERA_CHECKPOINTS` của ca 014. Tệp `<hành động>.ready` ghi mã camera, thời điểm và chỉ dẫn. Người thao tác ghi giờ thực hiện ISO-8601 có offset vào tệp `.confirmed` cùng basename. Trình duyệt quan sát cả khi chờ xác nhận ở các bước không được bật Alert. Không có xác nhận thì dừng ở bước checkpoint tương ứng. QA giữ camera phục hồi riêng, có người rút/cắm lại dây và phục hồi cả khi ca lỗi giữa chừng.
- 008 chỉ dùng người thật và API. 009 dùng MQTT cho E1/E2/E3 và 010 dùng MQTT cho Camera Offline đúng phạm vi Testcases. Low ở 009 cần bằng chứng từ API dịch vụ PPE do dev xác nhận qua `SF_TCWALL_PPE_EVIDENCE_PATH`, có `items/total/limit/offset` và event chứa ID, camera, loại, mức, thời điểm. Không dùng sự vắng mặt của Low trong bảng AI Events làm bằng chứng. Với 010, cần tên loại event Medium thực tế của Face Monitoring và khử trùng, API khử trùng nhận diện đúng biển sinh từ mã chạy, API phiên đếm trả `activeSession` null hoặc gồm `cameraId`, `batchCode`, `aiCount`, và lịch sử trả danh sách đầy đủ có camera/mã lô. Dev cung cấp đường dẫn GET phiên đang chạy và nhãn xác nhận Reset theo `.env.example`.
- Event MQTT mang đúng tiền tố của sheet và mã thời điểm của lượt. Trước publish xác minh dấu đã vắng mặt. Thao tác UI và dọn dùng đúng ID, loại, mức, camera, dấu nhận diện và thời gian. Riêng High do người thật ở 008 cần event mới duy nhất trong cửa sổ của checkpoint trên camera dành riêng. Nếu danh tính không duy nhất thì cần dev xử lý dữ liệu tồn sau lượt. Các event đã tạo vẫn lưu lịch sử xử lý.
- Ca 010 dùng mã lô `TCW<mã chạy>`, chỉ Reset phiên đang hoạt động khớp mã lô và camera. Kiểm API không còn phiên và lịch sử không có mã lô. Trường hợp dev chưa cấp các hợp đồng GET nói trên thì QA còn phụ thuộc xác nhận ở bước 1, 2, 4 hoặc 10 tương ứng.
- Bước 6 ca 010 cần `SF_TCWALL_PIG_EVIDENCE_PATH` theo hợp đồng kết quả dịch vụ thật. Response có `items/total/limit/offset` và từng kết quả có ID, camera, `batchCode`, loại Pig Counting, mức Low và thời điểm. So với tập ID trước khi heo qua vùng và đồng thời yêu cầu bộ đếm phiên tăng. Pipeline camera đếm có thể chưa chạy trước khi mở phiên.
- Ca 015 dùng `CameraFlowSupport` và `withOwnedCamera` của TCCAM. `SF_CAM_QA_ORIGIN` phải khớp môi trường QA và IP RTSP chưa có trong inventory đầy đủ. Wizard dùng mã ngẫu nhiên riêng theo TC, cấu hình tên/khu vực/RTSP/user từ `EnvConfig`, xác thực và luồng đều đạt. Trước xóa UI so đúng ID, tên, IP. Teardown chung rà danh sách đầy đủ, chỉ xóa theo ID/IP của lượt nếu luồng dừng trước bước 6.
- `CameraWallPage` bổ sung vị trí/cấu trúc nhãn và viền Alert, kiểm khung con thực trong viewport, đóng ở điểm thuộc backdrop, đọc kiểu chữ ID và dòng khu vực. Callers của `CameraWizardPage.submit` và `AppTest.verifyCameraRecovery` giữ mặc định cũ. Mỗi cửa sổ timeout của WALL_014 đo từ mốc riêng, còn TCCAM giữ nhịp chờ API đang dùng.
- Nhãn và selector modal/table, cờ `alert`, cấu trúc event/phiên đếm và đồng bộ tab/Edge cần kiểm lại trong lượt QA. Phiên này không có bằng chứng từ web hoặc API.

## Kiểm chứng và lệnh tương lai

Chỉ biên dịch Kotlin offline, kiểm cấu trúc mã và quét quy tắc. Cả 17 ca có trạng thái **Chưa chạy**. Quét trong worktree riêng với `ENV_FILE` trỏ tới tên không tồn tại, có 0 giá trị mật khẩu cấu hình. Không có lượt dùng tài khoản/môi trường chung để ghi thời gian QA.

```bat
gradlew.bat :tests:compileTestKotlin --offline
gradlew.bat :tests:secretScan --offline
```

Hai lệnh chạy QA sau khi sắp lịch:

```bat
gradlew.bat :tests:test --tests "com.nextrobotics.swinefarm.tests.wall.*"
gradlew.bat :tests:test -PincludeTags=TCWALL
```

## Checklist review

- So đủ 17 mã hàm, tag TC_ID, Scenario Type và DisplayName trên A227–I243, kiểm chỉ thao tác ghi với fixture sở hữu của lượt.
- So các giới hạn Alert 5 giây, giữ 10 giây, mất/kết nối lại 30/60 giây và UI 5 giây. Kiểm khung thật cả hai chiều, ngưỡng xuất hiện camera và hợp đồng PPE Low, camera khử trùng, Pig Counting.

## Đã xử lý review

| Mã | Sửa | Chi tiết |
|---|---|---|
| R1 | Có | 010 cần kết quả Low mới của dịch vụ đếm khớp camera, mã lô, ID và thời điểm thao tác, cùng số đếm tăng. |
| R2 | Có | 008 thử dọn High mới duy nhất trong khoảng vào ROI tới 10 giây sau xác nhận rời ROI. Assertion bật Alert giữ hạn 5 giây. Nếu thiếu xác nhận hoặc có nhiều event, ghi cần dev xác minh thủ công. |
| R3 | Có | Dò dấu riêng của High/Critical trước khi bắt đầu đo thời gian publish. |
| R4 | Có | Quan sát Alert theo thời gian từ click và kiểm API trạng thái sau cửa sổ UI. |
| R5 | Có | 014 kiểm origin QA và camera dành riêng trước khi phát checkpoint tháo/cắm dây. |
| R6 | Có | 015 bắt đầu đo 10 giây khi quan sát ô sau bước tăng Total Cameras. |
| R7 | Có | Chờ ingest giới hạn cho từng payload đã gửi, xác nhận danh tính rồi mới dọn. Ghi cần dev xác minh nếu thiếu bằng chứng sau thời hạn. |
| R8 | Có | 010 chấp nhận pipeline đếm đã gán trước Start. Phiên thực và bộ đếm được xác minh sau thao tác. |
| R9 | Có | 011 kiểm riêng đúng tên và khu vực ở góc trái. 016/017 kiểm bề ngang mọi ô và box ở hai chiều. |
| R5 bổ sung | Có | 014 từ chối mã thuộc cấu hình camera chung, camera chỉnh sửa TCCAM và camera PPE/Face/xe/đếm trước khi gửi yêu cầu thao tác vật lý. |
| R10 | Có | 009 và 010 bắt đầu quan sát không Alert ngay sau khi publish, rồi đọc lại backend để xác nhận đã có event đúng fixture. |
