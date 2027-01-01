# TC01A — Nghiệm thu AI, đếm heo, Dashboard và FaceID

Ngày 01/01/2027 · Đọc Testcases live khoảng 10:08, đọc lại 16:06 khớp A–I (giờ Việt Nam) · Revision sheet gần nhất 29/12/2026 15:14:44 (giờ Việt Nam) · Nền `6af71f68` · Nhánh `sua/acc-pig-dash-face-0101`.

## Testcase

| Mã Testcases | Cột A–I | Phạm vi kiểm |
|---|---|---|
| TCACC_001 | 577 | FaceID 2 trại, 10 người/trại, 5 lượt trước và 5 lượt sau đăng ký/người, 200 lượt hợp lệ. Tối đa 2 sai. Đối chiếu đúng hồ sơ Active → Disabled. Xuất 50 mã lượt cho TCPERF_007. |
| TCACC_002 | 578 | Hai mẫu lạ và hết hạn, giữ toàn bộ lượt trong mẫu, xác minh quyết định và lý do theo từng nhóm, nhầm người hoặc cho qua nhầm ≤1%. Dev/CP chốt số mẫu. |
| TCACC_003 | 579 | Face Monitoring, 2 quen và 2 lạ, mỗi người tối đa 3 lượt và có tối thiểu 1 lượt đúng. Event Critical và ảnh cho mỗi lượt lạ đủ điều kiện có dòng nhật ký. Lượt quen Low chỉ ở nhật ký, không có AI Event cho bất kỳ lượt người đã đăng ký. |
| TCACC_004 | 580 | LPR 100 lượt, mỗi trại 20 xe nhóm A tại tiền sát trùng và 15 xe nhóm B ở cả hai vị trí, ≤1 sai; đối chiếu cả biển số. |
| TCACC_005 | 581 | Pig Counting 100 phiên hai trại, AI Count đúng từng phiên, ≤1 sai. Kiểm mã lô theo mã chạy, chiều và đúng một dòng lịch sử. |
| TCACC_006 | 582 | PPE 200 lượt hai trại ở hai cổng, 10 người/trại × 5 Compliant + 5 Violation, ≤2 sai. Đối chiếu 5 event High, ảnh, món thiếu/sai với chuẩn. |
| TCACC_007 | 583 | 100 lượt hợp lệ mỗi bước rửa/phun/cách ly, ≤1 sai/bước. Loại 54–66 giây và phun ngắt >10 giây. Hoàn nguyên từng khu vực. |
| TCPIG_026 | 530 | Ngưỡng thử 120 giây, RUNNING phút đầu, STOPPED chưa lưu, so ba box/API/History rồi trả 60 phút. |
| TCPIG_027 | 531 | Tạo cho P2 và P1, kiểm dữ liệu, ô khóa, lưu và mở lại. P3/P4 không tạo được, API từ chối P4. |
| TCPIG_028 | 532 | Hai chữ ký, chờ/khóa, ý kiến, API từ chối sửa, đính chính bản 2 và bảo toàn bản 1. |
| TCPIG_029 | 533 | Tìm theo ba dữ liệu, ngày và trạng thái; từ chối xóa. Đối chiếu PDF trực tuyến và trong LAN mất Internet bằng vùng trường và hai ảnh chữ ký. |
| TCPIG_030 | 534 | ROI trống, đếm toàn khung, AI Count tăng không F5 và huỷ đúng phiên. |
| TCPIG_031 | 535 | Preview hai camera trong 10 giây, có hình tiến đủ 10 giây, không RUNNING, không POST và không sinh phiên. |
| TCPIG_032 | 536 | Offline tối đa 60 giây, Start/API từ chối. Online và Camera Wall có hình sau 2 phút mạng hoặc 5 phút điện, Start và hủy được. |
| TCDASH_040 | 183 | Ba lỗi xe tăng V+1/2/3 từ mốc từng event; lượt xe chưa đăng ký và MQTT PPE không tăng; API khớp; cùng document tự về 0 và giữ đến 00:01 trước F5. |
| TCFACE_047 | 402 | Ba thao tác tạo ba Unknown, box +3, lý do và ba ảnh tải được theo đúng dòng, ba event Medium New. |
| TCFACE_048 | 403 | Sai cổng ra Denied và đúng một event Critical. Hồ sơ cổng trống và cổng đúng ra Approved. Trả cổng gốc. |

## File đã thêm hoặc sửa

- `tests/.../acceptance/AccuracyAcceptanceTest.kt`, `AccuracyEvidence.kt`: nghiệm thu vật lý theo bảng chuẩn, chứng cứ sản phẩm và kiểm toán cỡ mẫu.
- `tests/.../pig/PigFieldSessionTest.kt`, `PigSessionSupport.kt`: bốn luồng Pig Counting dùng page/API và checkpoint cho tác động bên ngoài.
- `tests/.../pig/PigConfirmationFieldTest.kt`, `FormPdfFields.kt`: kiểm luồng biểu mẫu theo chứng cứ mỗi bước, đọc các vùng PDF tương ứng trường trên web.
- `tests/.../dashboard/DashboardBiosecurityTest.kt`, `tests/.../face/FaceEdgePassTest.kt`: các ca Dashboard và FaceID dùng cùng helper phát lượt, ghi nhận và hoàn nguyên.
- `tests/.../support/FieldEvidence.kt`, `CameraRecovery.kt`: checkpoint chứng cứ tươi và hạn khôi phục riêng của camera đếm heo.
- `api/.../PigCountingApiClient.kt`, `ResponseSpec.kt`, `pages/.../PigCountingPage.kt`, `FaceProfilesPage.kt`: POST phiên, đọc trường chuỗi, preview và dropdown cổng.
- `AccuracyEvidenceTest.kt`, `PigFieldEvidenceTest.kt`: kiểm âm offline, mẫu thiếu/sai/trùng, mốc dung sai, tên giờ ký, PDF đảo ô hoặc điền nhầm ô trống.

## Lệnh chạy

```powershell
gradlew.bat build -x test
gradlew.bat :tests:test --tests "*AccuracyEvidenceTest" --tests "*PigFieldEvidenceTest" --tests "*PigHistorySpecTest" --tests "*DashboardSpecTest" --tests "*FacePassOfflineTest" --tests "*FaceRecordOfflineTest" --tests "*CameraRecoveryOfflineTest" --tests "*ConfirmationPdfTest" --tests "*MeasurementsTest"
gradlew.bat :tests:test --tests "*AccuracyAcceptanceTest" --tests "*PigFieldSessionTest" --tests "*PigConfirmationFieldTest" --tests "*DashboardBiosecurityTest" --tests "*FaceEdgePassTest" -PincludeTags=manual,HappyCase --test-dry-run
gradlew.bat :tests:secretScan
```

Ở worktree Windows, các lượt code dùng `SF_tools/scripts/gradle1.sh` và trỏ `ENV_FILE` tới cấu hình gốc cho Gradle/EnvConfig. Dry-run thu 16 ca `manual` và TCPIG_031 `HappyCase`. Lịch chạy tại trại dùng riêng theo PB-012. TCDASH_040 bắt đầu 23:30–23:59, quan sát qua 00:01.

## Kết quả topic code chạy

| Phạm vi | Kết quả | Ghi chú |
|---|---|---|
| Build | Đạt | Build không chạy test web |
| Offline | Lượt đầu 79/79 bài thuộc 9 lớp. Lượt sửa 43/43 bài thuộc 5 lớp. Kiểm lại R2 đạt 6/6 bài AccuracyEvidenceTest. Các lượt có 0 lỗi và 0 bỏ qua. | Các lớp theo lệnh trên |
| Dry-run | 17/17 mã, không thiếu, dư hoặc trùng | Đối chiếu 17 mã với tên hàm, tag, DisplayName và Scenario Type |
| Quét bí mật | Đạt sau offline, dry-run và trước commit | Không đưa tệp môi trường hay bằng chứng trại vào Git |
| 17 mã Testcases | Chưa chạy tại trại | Cần dữ liệu và lịch chạy; không có kết quả Pass của sản phẩm |

## Fixture và mốc phải ghi

- **TCACC** dùng `SF_TCACC_CHECKPOINTS`. Mỗi thư mục chạy mới có `<label>.ready` ghi hướng dẫn, `<label>.json` ghi chứng cứ, `<label>.confirmed` ghi thời điểm ISO 8601 xác nhận sau khi lưu chứng cứ. Bảng chuẩn `*-standard.json` khóa trước khi phát mẫu, do dev/CP xác nhận. `*-evidence.json` lấy từ Access Log/Counting History và thao tác UI/API của chính lần phát, giữ nguyên mã record và thời điểm. Cả hai có mảng `turns`.
  - Hàng chuẩn gồm `key,farm,point,subject,eligible,expected,seconds,gap,finding,reference`. `key` định danh lượt trong bảng chuẩn; `subject` là tên hồ sơ, mã người thử hoặc nhóm A/B tùy ca. Với PPE, `finding` ghi đúng món thiếu/sai màu. Với xe 007, `reference` ghi mã lượt/video của bộ TCACC_004 đã cắt. Trường không áp dụng dùng chuỗi rỗng hoặc 0.
  - Hàng quan sát gồm `key,id,time,recentRows,result,person,reason,eventId,severity,image,finding,count,historyRows`. `id` là ID Access Log/Counting History, `time` là ISO 8601 của record. Với lượt bỏ sót, dùng `id,result` rỗng, `recentRows=0`, `time` là giờ mẫu đi qua. `image` ghi tham chiếu ảnh event đã mở, không nhúng ảnh vào JSON. Phiên Pig dùng `person` để ghi Batch ID, `result` ghi Direction và `historyRows` đếm dòng từ Counting History. Bước thực địa do dev/CP thao tác theo checkpoint, hiện chưa có schema API được xác nhận cho phép tự trích tất cả dữ liệu hai trại.
  - `SF_TCACC_FARM_1/2` là hai mã trại. `SF_TCACC_RUN` là mã lần chạy 14 chữ số dùng cho lô ACC và cột `run` của file xuất. Với TCACC_001, `tcp-perf-007.csv` chứa `run,id,recentRows` của 50 lượt hợp lệ trước đăng ký ở trại 1; dùng đúng RUN đó cho TCPERF_007. TCACC_002 cần `SF_TCACC_002_STRANGERS`, `SF_TCACC_002_EXPIRED` và `SF_TCACC_002_REASON`. TCACC_007 cần `SF_TCACC_007_AREAS_1/2` chứa mã khu vực phân cách bằng `|`.
- **TCPIG phiên** dùng cấu hình QA, `SF_TCPIG_CAMERA`, `SF_TCPIG_FIELDS`, đường dẫn active-session và thư mục checkpoint Pig hiện có. `SF_TCPIG_026_SAMPLE` là số heo thực tế, `SF_TCPIG_026_FINALIZE` là nút chốt sau tự dừng. Dev ghi giờ con cuối đi qua trong xác nhận phát mẫu. TCPIG_030 cần `SF_TCPIG_030_CAMERA`, `SF_TCPIG_030_REGION_PATH`, `SF_TCPIG_030_REGION_FIELD`, `SF_TCPIG_030_FULL_REGION_VALUE` từ endpoint thể hiện vùng đang xét. TCPIG_031 cần `SF_TCPIG_031_CAMERA_2`. TCPIG_032 dùng `SF_CAMERA_CHECKPOINTS`, `SF_TCPIG_032_OUTAGE` (network/power), `SF_TCPIG_032_START_FIELDS` theo thứ tự camera,batch,count,direction, `SF_TCPIG_032_START_DIRECTION`, `SF_TCPIG_032_ERROR_STATUS`, `SF_TCPIG_032_ERROR_FIELD`, `SF_TCPIG_032_ERROR`. Ca 030/032 cần `SF_TCPIG_CANCEL_STATUS_FIELD` cho trạng thái sau hủy.
- **TCPIG biểu mẫu** dùng checkpoint theo bước trong `SF_TCPIG_CHECKPOINTS`. Cần `SF_TCPIG_FORM_RUN` (14 chữ số), `SF_TCPIG_FORM_PENDING/CONFIRMED/OPINION`, `SF_TCPIG_027_CP_LAYOUT`, các mã HTTP do dev chốt `SF_TCPIG_027_CREATE_ERROR`, `SF_TCPIG_028_EDIT_ERROR`, `SF_TCPIG_029_DELETE_ERROR`. Chưa có DOM và schema API được dev chốt; người thao tác thực hiện UI/Postman trên các lô cô lập và cung cấp snapshot trường cụ thể theo từng checkpoint. 029 dùng `SF_TCPIG_029_PDF_FIELDS` dạng `key,page,x,y,width,height|…`, vùng giá trị riêng từng trường, tọa độ PDF từ góc trên trái. `SF_TCPIG_029_PDF_SIGNATURE_ZONES` có hai vùng `page,x,y,width,height|page,x,y,width,height`. Lưu ảnh cắt chữ ký và hai file PDF đúng tên yêu cầu trong thư mục checkpoint riêng. Dev ngắt WAN giữ LAN rồi nối lại.
- **TCDASH_040** dùng fixture bốn camera khu vực THREESTEPS và checkpoint DEV của TCVEH. Cần ba biển Active `SF_DASH_040_PLATE_A/B/C`, tên box `SF_DASH_BIOSECURITY_EN`, đường dẫn trường API `SF_DASH_040_FIELD`, ba dấu hiệu event phân cách `|` ở `SF_DASH_040_EVENT_MARKERS`, và broker/camera/farm MQTT theo cấu hình hiện có. Mốc xác nhận của ba lượt đầu là lúc phát sinh event, phải cùng đồng hồ với máy test và để đối chiếu với timestamp API.
- **TCFACE** giữ fixture pipeline, profiles và checkpoint FaceID đã có. 047 bổ sung `SF_TCFACE_047_DISTANCE` và `SF_TCFACE_047_REASONS` (ba lý do phân cách `|`). 048 cần `SF_TCFACE_048_PERSON_B`, `SF_TCFACE_048_GATE_1`, `SF_TCFACE_048_GATE_2`, `SF_TCFACE_048_REASON`. Dùng riêng hai hồ sơ được phép thay đổi trong QA cô lập.

## Muốn reviewer soi kỹ

- Tập mẫu hợp lệ và nguồn quan sát độc lập từ product UI/API. Việc chưa có file nguồn từ hai trại và schema biểu mẫu cần được xác nhận tại lượt vận hành.
- Thời gian đo của Dashboard, camera và mốc cuối của video Pig, trạng thái khôi phục thiết bị và cổng hồ sơ khi hỏng nửa chừng.
- Hợp đồng API cho trạng thái Cancelled, chuỗi lỗi offline, trường vùng toàn khung, nhãn và endpoint biểu mẫu thật.
- Hai guard TCFMON_012/014 giữ nguyên theo kết luận trước.

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| Rà sơ bộ | Sửa | Hoàn nguyên trước thao tác ghi, đối chiếu mẫu/người/trại/biển, chọn event PPE trước khi kiểm ảnh, 10 giây hình tiến thực, đối chiếu PDF từng trường và giới hạn Dashboard theo mốc event. |
| Lượt 1 trên 4a942f6a | Sửa | TCACC_002 giữ toàn bộ mẫu lạ và hết hạn. TCACC_003 kiểm AI Events trên mọi lượt của người đã đăng ký. TCDASH_040 chờ tới 00:01 trên cùng document. FaceID xác minh ảnh tải được. TCPIG_032 giữ quyền hoàn nguyên nếu Start hoặc POST sai khi Offline. |
| R2 trên b05f9c0 | Sửa | Kiểm event Critical và ảnh của mọi lượt lạ đủ điều kiện đã nhận, kể cả lượt nhận dạng sai. Giữ phép mỗi người có ít nhất một lượt đúng riêng. |
