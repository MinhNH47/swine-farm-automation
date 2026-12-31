# TC30B · PPE Compliance, hiệu năng và Camera Wall

Đọc sheet live lúc 15:48 ICT ngày 30/12/2026. Cập nhật kiểm chứng và tích hợp ngày 31/12/2026. Nhánh `sua/ppe-perf-wall-3012`, nền gộp `92d25c18`. Commit riêng nhóm B `da27da55`, gộp nhóm A `14dac996`. [Testcases](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588)

## Testcase

| Module | Dòng A–I | Mã | Số |
| --- | --- | --- | --- |
| Camera Wall | 224–239 | TCWALL_001–016 | 16 |
| PPE Compliance | 537–561 | TCPPE_001–025 | 25 |
| Hiệu năng | 568–576 | TCPERF_001–009 | 9 |

Giữ mã TCPPE_020, 023 và 024, thay toàn bộ kịch bản cũ theo sheet. Thêm TCPPE_025. TCPPE_013, 015, 020, 023–025 dùng tag `manual` vì cần dev thao tác hoặc dọn fixture. TCPERF giữ 6 ca manual, TCWALL giữ 014–016 manual.

## Code thay đổi

- `tests/ppe`, `pages/ppe` và `PpeApiClient` kiểm Active Cameras theo trạng thái pipeline, thư viện màu và bộ đồng phục, nhật ký không Export và ảnh bằng chứng không có nút tải. TCPPE_013 và 015 yêu cầu dev gỡ dữ liệu của lượt rồi đọc API xác nhận. TCPPE_014 chỉ gửi yêu cầu DELETE do dev xác nhận trên fixture riêng và kiểm API giữ dữ liệu.
- TCPPE_020 phối hợp một phiên đếm heo và pipeline PPE trên camera chung, gắn đúng mã lô để dọn. TCPPE_023 kiểm vùng mặc định toàn khung và vùng đã vẽ. TCPPE_024 kiểm hai camera bằng hai tab và sáu lượt. TCPPE_025 kiểm ảnh, hai event Medium và tập event PPE mới của camera để phát hiện High phát sinh thêm.
- `tests/performance` dùng Page Object PPE để đo `002`, kiểm lựa chọn camera và đối chiếu trạng thái camera khác cùng vùng. Vòng đo đọc hiện hoặc mất khung bằng một lệnh để chịu được DOM đổi trong lúc quan sát. `006` so toàn bộ số camera PPE, khu vực và tên bộ trong hộp Uniform colours với danh sách CP. `005` dùng ServerWatch, kiểm Host uptime và hạn dùng chung trên nền đã nhập.
- `pages/camera/CameraWallPage.kt`, `pages/events/EventsPage.kt` và `tests/wall` đọc Alert, viền trong một lần. Thao tác AI Events dùng locator theo ID. Phân trang đọc lại nếu dữ liệu thay đổi, cleanup theo fixture của lượt.
- `tests/support/CameraRecovery.kt` giảm nhịp đọc API khi chờ xác nhận, ghi thời gian giao diện theo API. TCWALL_014/016 thêm số liệu video cùng hạn phục hồi. `CssColor.isGreen` dùng chung tiêu chí xanh của Edge.

## Lệnh chạy

```powershell
$env:ENV_FILE='D:/Java/Project/SwineFarm/.env'
gradlew.bat build -x test --console=plain
gradlew.bat :tests:test --tests "*PpeMarkupOfflineTest" --tests "*PpeSpecOfflineTest" --tests "*MeasurementsTest" --tests "*RestartEvidenceTest" --tests "*SharedCamerasOfflineTest" --tests "*CameraRecoveryOfflineTest" --tests "*WallRecoveryOfflineTest" --tests "*WallInteractionOfflineTest" --tests "*EdgeOperatorTest" --tests "*EdgeMarkupTest"
gradlew.bat :tests:test -I D:/Java/Project/SF_tools/scripts/dry.gradle -PincludeTags=TCPPE,TCPERF,TCWALL,manual --tests "*.tests.ppe.*" --tests "*.tests.performance.*" --tests "*.tests.wall.*"
gradlew.bat :tests:secretScan
```

## Kết quả topic code chạy

| Phạm vi | Kết quả |
| --- | --- |
| Đối chiếu mã với sheet live | 50 mã theo 3 vùng A–I |
| Build và secret scan trên commit riêng `da27da55` | Đạt, quét 4 khóa |
| Bản gộp `148c070d` | Build đạt, offline 82/82 qua 10 lớp, 0 lỗi, 0 bỏ qua. Quét 4 khóa đạt. |
| Đối chiếu bản gộp | 151 mã có tên hàm, tag và DisplayName khớp phạm vi sáu module |
| Site QA, máy Edge, tải dài, camera và người thao tác | Chưa chạy |

## Review cần đối chiếu

| Phạm vi | Xử lý |
| --- | --- |
| TCWALL R1–R2 | Đọc Alert và viền cùng một snapshot. Định vị event theo ID khi click. Hai bài offline riêng kiểm tình huống chuyển nhãn và thêm dòng trước thao tác. |
| TCWALL R3, R7–R9 | Lấy ID trước lượt trên camera riêng, chuyển cleanup qua onTeardown, bỏ biển số khỏi tên thao tác dọn và đọc lại phân trang nếu tổng hoặc danh sách ID đổi. |
| TCWALL R4, R6, R11 | Tệp ready yêu cầu đồng bộ với mốc UTC máy test. Giảm nhịp đọc API còn 500 ms, ghi độ trễ UI và kiểm playback so cùng hạn khôi phục. Khi giờ thao tác nằm trong khoảng mơ hồ vẫn báo Blocked. |
| TCWALL_016, review ngày 31/12 | API và UI bước 7 cùng hạn kết nối lại từ mốc trả luồng. Giữ 5 giây riêng ở 014 và ở 016 bước 4. |
| TCWALL R5 | So lại đúng một event Camera Offline trước và sau Resolve của 016. |
| TCWALL R10 | Ghi hai mốc từ Deploy tới Total Cameras và tới video. Dùng mốc tín hiệu do dev ghi nếu thời gian từ Deploy chưa chứng minh được hạn 10 giây. |
| TCPERF_002, review ngày 31/12 | Dùng kiểm hiện khung một lệnh ở FaceID, VEH và PPE trong phép đo 3 giây. |
| TCPERF R1–R11 | Rà các sửa đổi tới `996cd074` rồi hoàn thành kết nối 002 và 006 với PPE, giữ kết quả review giới hạn ngày 28/12 là lịch sử. |

Khi chạy web cần dev xác nhận mục trong `.env.example` cho fixture PPE/Pig, danh sách bộ theo khu vực, file đo PERF, tệp đồng bộ thao tác camera và giờ camera gửi tín hiệu ở TCWALL_015.
