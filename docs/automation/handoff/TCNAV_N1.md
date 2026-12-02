# TCNAV_N1 — Điều hướng desktop, phiên đăng nhập và trang 404

Ngày 02/12/2026 · Đọc sheet lúc 19:53 (GMT+7) · Dòng sheet 107–114

## Testcase

- Testcases!A1:A573 xác nhận header `A29`, toàn module `TCNAV_001–019` (dòng 107–125). Đã đọc `Testcases!A107:I125` và kiểm tra baseline `0716a5d` chưa có test TCNAV.
- Nhóm đầu gồm `TCNAV_001–008` tương ứng từng dòng 107–114. Từ `TCNAV_009` chuyển sang kiểm định dạng thời gian. Các nhóm tiếp theo kiểm hộp xác nhận và giao diện mobile.
- Các bước DevTools được thực hiện bằng bộ ghi Network/Console và đọc Local Storage qua page object. Postman và MQTTX lần lượt dùng REST client và MQTT publisher hiện có. Chạy với Chrome headless trên web test qua cấu hình của repo.

## File đã thêm hoặc sửa

| Phạm vi | Thay đổi |
|---|---|
| `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/nav/NavigationTest.kt` | 8 test có tag `TCNAV`, TC_ID và Scenario Type, đúng thứ tự bước theo từng ca |
| `pages/.../events/EventsPage.kt`, `EventDetailPage.kt` | Tìm đúng dòng seed, xác nhận thứ tự, phân biệt bấm mã và bấm mắt, đọc thông tin, mở lại URL và quay về danh sách |
| `pages/.../common/LayoutPage.kt`, `NotFoundPage.kt`, `pages/.../camera/CameraWallPage.kt` | Kiểm heading, tab trắng, thông báo và nút 404, ô camera |
| `api/.../client/CameraApiClient.kt`, `api/.../spec/NavEventSpec.kt` | GET danh sách camera và đọc các trường event đã xác nhận từ response |
| `core/.../base/BasePage.kt`, `BaseTest.kt`, `core/.../utils/NetworkRecorder.kt` | Hard reload qua CDP, ghi điều hướng main frame dưới dạng path, ghi network và console riêng từng tab |
| `core/.../driver/DriverManager.kt`, `core/.../config/BrowserConfig.kt` | Hỗ trợ test có thao tác xác thực tắt screenshot, video và trace theo phiên |
| `docs/automation/PLAYBOOK.md`, `TRANG_THAI.md`, file này | Quy tắc đã dùng, trạng thái và kết quả bàn giao |

## Lệnh chạy

```powershell
.\gradlew.bat :tests:compileTestKotlin
.\gradlew.bat :tests:test -PincludeTags=TCNAV -PSF_HEADLESS=true
.\gradlew.bat :tests:test --tests "com.nextrobotics.swinefarm.tests.nav.*" -PSF_HEADLESS=true
.\gradlew.bat :tests:secretScan
```

## Kết quả topic code chạy

Compile đạt. Hai lệnh chọn nhóm theo tag và package cùng chạy đủ tám ca trên Chrome headless. Khảo sát chỉ đọc đã kiểm được locator tiêu đề và bốn trường Event information, thao tác quay về từ chi tiết, hard reload User Management và 16 ô Camera Wall. Các ca dùng MQTT chưa chạy trọn luồng vì thiếu camera seed. Kết quả Gradle ghi bốn ca Blocked dưới dạng skipped (JUnit assumption). Tổng **0 Pass · 4 Fail · 0 Skip · 4 Blocked**.

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| TCNAV_001 | Fail | Bước 8. Console của tab mới báo 5 lỗi ở lượt theo tag và 2 lỗi ở lượt theo package, không có exception JavaScript chưa xử lý. Các trang và GET ở bước 3–7 đạt. Điều tra nguồn các lỗi Console. |
| TCNAV_002 | Blocked | Thiếu `SF_CAMERA_ID` do dev cấp cho event Seed của lượt chạy. |
| TCNAV_003 | Blocked | Thiếu `SF_CAMERA_ID` cho Link 1 và Link 2. |
| TCNAV_004 | Fail | Lỗi sản phẩm ở bước 4. Sau đăng nhập quay lại `/camera-management` thay vì Dashboard. Bước 2 trả 401, POST ở bước 5 trả 200 và có token. |
| TCNAV_005 | Blocked | Thiếu `SF_CAMERA_ID` để chuẩn bị đường dẫn event Seed. |
| TCNAV_006 | Blocked | Thiếu `SF_SESSION_TTL_MINUTES` đã cấu hình trên môi trường test. |
| TCNAV_007 | Fail | Lỗi sản phẩm ở bước 2 và 3. `/abc` hiển thị `Unexpected Application Error!` và thiếu nút hoặc link về Dashboard. |
| TCNAV_008 | Fail | Lỗi sản phẩm ở bước 2. Trang 404 của `/abc/def/123` thiếu điều khiển về Dashboard. |

`Secret scan: đạt` với 4 khóa mật khẩu. Lượt chạy dùng cấu hình của worktree qua hardlink `.env` bị Git bỏ qua. Khi bàn giao, reviewer chạy ở worktree review riêng sau khi lượt code kết thúc (PB-012).

## Muốn reviewer soi kỹ

- Đối chiếu nguồn lỗi Console ở TCNAV_001 bước 8 bằng bộ ghi của tab mới. Không đưa nội dung thô của console, mật khẩu, token hay JSON xác thực vào báo cáo.
- Đối chiếu thao tác hard reload, thông tin sự kiện và tham chiếu API với Expected của TCNAV_002–003. Hai ca chưa chạy trọn luồng vì thiếu camera seed.
- Xác nhận kết quả thực tế của TCNAV_004 và 404 theo từng bước. Ca 007–008 dừng tại điểm thiếu điều khiển theo Expected.
- Rin cần chốt mã camera test và thời hạn phiên test đã cấu hình. Sau khi có hai giá trị, chạy lại các ca Blocked. Web chính thức được kiểm sau bàn giao khi có môi trường HTTPS trong mạng trại.

## Đã xử lý review

| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
|---|---|---|
| R1 | Sửa | Nhận diện khối có heading 404 bên ngoài navigation. Kiểm viewport và bấm Dashboard áp dụng cùng locator phía trong khối đó. HTML cục bộ có link sidebar trùng tên đã kiểm cả trường hợp thiếu và có nút trong khối 404. |
| R2 | Sửa | TCNAV_008 bước 2–4 và 11 kiểm heading trang 404, path đang mở và trạng thái lỗi kỹ thuật. HTML cục bộ xác nhận tiêu đề sản phẩm "404 Not Found" kèm thông báo framework bị nhận diện là lỗi kỹ thuật, còn "404 cameras" trong nội dung không phải heading 404. |
| R3 | Sửa | Đọc tile Camera Wall từ grid, đối chiếu tên và vị trí cùng trạng thái media sau reload. Đọc lỗi WHEP/stream hiển thị trên tile và lỗi video. Ghi tình trạng offline có sẵn để phát hiện phát sinh mới. |
| R4 | Sửa | Bước 6 luôn F5 sau khi thử lấy trạng thái tile làm mốc. Sau F5 kiểm danh tính tile đã quan sát, trạng thái phát hoặc offline và mọi lỗi còn tồn tại. Toàn bộ tile có thể offline hợp lệ. Tile từng phát phải phát lại. |

Review lượt 1 tại `02fa72e`. Phạm vi bản sửa gồm `NavigationTest.kt`, `NotFoundPage.kt`, `CameraWallPage.kt`, PLAYBOOK, TRANG_THAI và file bàn giao này.

### Kiểm sau sửa

- Compile đạt. Chạy nhóm bằng tag lúc 23:09, kết quả **0 Pass · 4 Fail · 0 Skip · 4 Blocked**. TCNAV_001 bước 8 ghi 3 lỗi Console trong tab mới, 0 exception JavaScript. Lượt chẩn đoán riêng tái hiện cả ba với nhóm lỗi `Failed to fetch`, chưa xác định endpoint hoặc nguyên nhân gốc. TCNAV_004 vẫn quay lại Camera Management. TCNAV_007–008 xác nhận fallback kỹ thuật và thiếu điều khiển Dashboard trong khối 404. Bốn ca Blocked vẫn thiếu cấu hình như bảng trên.
- Camera Wall được khảo sát chỉ đọc trên web test và đọc lại sau reload. 17 tile giữ cùng tên/vị trí. 16 tile có video ở trạng thái chờ, một tile hiển thị Offline/No Signal. Thẻ video hiện trước khi nhận media. Trong lượt quan sát 7 giây, ba luồng có track live bị mute và chưa có khung hình. Ca đầy đủ vẫn cần `SF_CAMERA_ID`. Khi đến Camera Wall, kết quả được quyết định bởi dữ liệu và trạng thái của các tile sau F5.
- Lượt chạy tự động quét đạt với 4 khóa. Dữ liệu khảo sát chỉ gồm số lượng/trạng thái đã lọc và test khảo sát không nằm trong diff.

### Kiểm sau sửa R4

Review lượt 2 tại `7da6cb32` ghi TCNAV_001 Pass/Fail/Fail và các ca còn lại giữ nguyên kết quả. R4 sửa `NavigationTest.kt` và cập nhật PLAYBOOK, TRANG_THAI, file bàn giao này. Bước 6 dùng mốc tên/vị trí và số luồng đang phát nếu kiểm được trước F5. Số tile, trạng thái chờ hoặc lỗi trước F5 đều chỉ là quan sát. Sau F5, danh sách phải có dữ liệu thực, tất cả tile phải có trạng thái phát hoặc offline. Một tile đã phát mà sau F5 chỉ còn offline không đạt assertion.

Lượt code theo tag lúc 23:15 compile đạt. Tổng **1 Pass · 3 Fail · 0 Skip · 4 Blocked**, quét tự động đạt với 4 khóa. TCNAV_001 Pass lần này và vẫn được theo dõi do lỗi Console xuất hiện không ổn định. TCNAV_004, 007, 008 Fail ở các bước đã ghi. TCNAV_002, 003, 005 và 006 vẫn thiếu cấu hình.
