# Review TCNAV_N1

Commit `c94eeb9ac5efd9d11f503347f12665f01f3e8dbc` · Ngày 02/12/2026 · Kết luận **Cần sửa**

## Đối chiếu Testcases

Đọc độc lập lúc 20:09 (GMT+7) qua Google Sheets. `Testcases!A1:A573` xác nhận header ở dòng 29 và module `TCNAV_001–019` ở dòng 107–125. Đọc lại `Testcases!A107:I125` trên commit bàn giao, dữ liệu trùng lần đọc đầu. Review nhóm 001–008 tương ứng dòng 107–114.

| TC_ID | Bước và Expected đã đối chiếu |
|---|---|
| TCNAV_001 | Bước 1–2 mở tab trống và bật bộ ghi riêng. Bước 3–7 mở đúng năm đường dẫn, kiểm tiêu đề, menu xanh, API GET và dấu vết phiên ở AI Events. Bước 8 kiểm cả lỗi Console và exception JS của tab mới. |
| TCNAV_002 | Đúng dữ liệu Seed, thao tác icon mắt, cùng mã và ID sau tải lại, HTTP 200, không POST login, hard reload User Management và reload FaceID. Bước 6 còn thiếu bằng chứng ô Camera Wall đã tải xong và không có lỗi (R3). |
| TCNAV_003 | Link 1 và Link 2 có mã lượt chạy, Link 1 được kiểm ở dòng thứ hai. Bấm mã, sao chép URL đầy đủ, so mã, mức, trạng thái, camera, thời điểm giữa hai tab, kiểm menu và quay về. GET limit 50 dùng token của phiên, so đúng event theo id, mô tả, trạng thái và mức. |
| TCNAV_004 | Phiên mới chưa đặt ngôn ngữ, mở /camera-management và chờ /login, GET cameras limit 500 không token trả 401, đối chiếu trường đã điền, kiểm đích sau Sign In. POST login riêng trả 200 và có token trong lần chạy kiểm. |
| TCNAV_005 | Chuẩn bị đúng Seed, lấy ID bằng phiên API riêng. Browser kiểm đủ hai nhánh mở chi tiết lúc chưa đăng nhập và mở FaceID sau logout. GET events limit 50 không token kiểm 401 và body. |
| TCNAV_006 | Đọc T đã cấu hình, chờ đến T + 1 phút sau login khi đang ở User Management, reload, GET unread-count bằng token cũ, vào Dashboard và kiểm POST login có token mới. |
| TCNAV_007 | Bật bộ ghi, mở /abc, kiểm 404 tiếng Anh, lỗi kỹ thuật, viewport, HTTP /api, URL, exception JS và quay về Dashboard. Locator bước 3/6 còn có thể bắt link thường trực của sidebar (R1). |
| TCNAV_008 | Kiểm cả ba đường dẫn sai, nhánh F5, logout, khóa cpf_token, GET unread-count không token, đăng nhập và quay về Dashboard. Kiểm trang 404 và nút về Dashboard ở các bước tương ứng còn lỗ hổng nhận diện (R1, R2). |

## Kết quả chạy

Worktree `SwineFarm-tcnav-review` checkout đúng commit ở trạng thái detached. Compile Kotlin đạt. Chạy nhóm `-PincludeTags=TCNAV -PSF_HEADLESS=true`, rồi chạy lại riêng bốn ca Fail hai lần bằng bộ lọc `--tests` và `--rerun`. Lượt đầu có **0 Pass · 4 Fail · 0 Skip · 4 Blocked**. JUnit ghi các ca Blocked dưới dạng skipped do thiếu điều kiện chạy.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCNAV_001 | Fail | Fail | Fail | Bước 8 có 2, 2 và 6 lỗi Console; cả ba lượt có 0 exception JS. Bước 3–7 đạt. |
| TCNAV_002 | Blocked | — | — | Thiếu `SF_CAMERA_ID` để publish F5 Seed. |
| TCNAV_003 | Blocked | — | — | Thiếu `SF_CAMERA_ID` để publish Link 1 và Link 2. |
| TCNAV_004 | Fail | Fail | Fail | Bước 4 vào /camera-management sau Sign In. Bước 2 và 5 đạt. |
| TCNAV_005 | Blocked | — | — | Thiếu `SF_CAMERA_ID` để publish Deep Seed. |
| TCNAV_006 | Blocked | — | — | Thiếu `SF_SESSION_TTL_MINUTES` khớp cấu hình môi trường test. |
| TCNAV_007 | Fail | Fail | Fail | Bước 2 hiện nội dung lỗi kỹ thuật, bước 3 thiếu nút hoặc link 404 về Dashboard. |
| TCNAV_008 | Fail | Fail | Fail | Bước 2 không có điều khiển 404 về Dashboard cho /abc/def/123. Bước 3–12 chưa tới. |

### Kiểm bảo mật và luồng code

`Secret scan: đạt` với 4 khóa mật khẩu. `.env` được Git bỏ qua và nạp qua liên kết NTFS. Test không lưu ảnh, video hoặc trace trong phiên, và báo cáo lượt review chỉ có kết quả Allure JSON. Assertion kiểm trạng thái bí mật bằng boolean hoặc độ dài, bộ ghi chỉ giữ path của request, kết quả Console chỉ ghi số lượng. Không thấy nội dung thông tin xác thực được đưa vào mô tả test, log hoặc assertion mới. Hai worktree chạy web nối tiếp.

Test dùng page object thay cho gọi Playwright trực tiếp, dùng helper chờ chung, assertion JUnit 6 và tag theo TC_ID/Scenario Type. REST và MQTT đi qua client hiện có. `git diff --check` đạt.

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Cao | Logic | `NotFoundPage.kt:29` | Locator tìm toàn trang, chấp nhận mọi link có tên đúng “Dashboard”, gồm link sidebar. Có thể pass sai Expected về điều khiển của trang 404, hoặc strict mode nếu cùng có nút hợp lệ. | Với shell giữ sidebar trên một route 404, để trống nút về Dashboard trong nội dung lỗi. Link sidebar vẫn khớp selector. | Giới hạn locator vào vùng thông báo 404 hoặc loại link trong navigation. Dùng cùng phạm vi để kiểm viewport và click. |
| R2 | Cao | Logic | `NavigationTest.kt:315–319,430–438` | Bước 3/4 dùng matcher đọc cả body và chấp nhận bất kỳ chữ “404”. Một trang lỗi kỹ thuật có “404” hoặc text ngoài vùng nội dung vẫn thỏa assertion. | Trả trang lỗi kỹ thuật có chữ “404” sau F5 hoặc khi mở /events-old. Assertion xác nhận đúng path và vẫn báo trang 404 đạt. | Dùng tín hiệu thông báo không tìm thấy hiển thị trong vùng nội dung của 404 và kiểm trạng thái lỗi kỹ thuật theo bước. Giữ kiểm URL và việc không mở nhầm AI Events. |
| R3 | Cao | Logic | `CameraWallPage.kt:7–9`, `NavigationTest.kt:114–122` | Số thẻ `video` và `video.error == null` có thể thỏa ngay khi React dựng placeholder, trước lúc nguồn camera hoặc luồng có trạng thái. `video.error` cũng không đọc lỗi do chính ứng dụng hiện trên tile. | Tải lại trang khi dữ liệu/luồng chậm. Điều kiện có thể đúng ngay lúc mỗi thẻ video chưa có media và chưa báo lỗi. Đây là nhận định theo logic code vì TC002 bị Blocked nên chưa có bằng chứng DOM độc lập về trạng thái WHEP của môi trường. | Dựa vào tín hiệu dữ liệu hoặc trạng thái tải của tile thực tế từ UI và kiểm thông báo lỗi của ứng dụng. Xác minh locator với Camera Wall, ghi nếu môi trường thiếu nguồn stream cần cho Expected. |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại | Lý do |
|---|---|---|---|
| TCNAV_001 | Chờ điều tra nguồn Console | Chờ phân biệt lỗi sản phẩm và môi trường | Lặp ở bước 8 trong cả ba lượt. Số lỗi thay đổi, không có exception JS. Chưa có nguồn lỗi đã lọc để quy nguyên nhân. |
| TCNAV_004 | Lỗi sản phẩm | Lỗi sản phẩm | Browser đã đăng nhập nhưng trở về đúng URL được yêu cầu trước login. Sheet yêu cầu Dashboard. |
| TCNAV_007 | Lỗi sản phẩm | Lỗi sản phẩm | Thông báo lỗi kỹ thuật thay cho trang 404 theo Expected và thiếu nút quay về. R1 là rủi ro độc lập khi sản phẩm thay đổi layout. |
| TCNAV_008 | Lỗi sản phẩm | Lỗi sản phẩm ở điểm đã chạy | Trang 404 nhiều cấp thiếu nút quay về. R1 và R2 là rủi ro độc lập của coverage. |
| TCNAV_002, 003, 005, 006 | Blocked do môi trường | Blocked do môi trường | Chưa tới bước đầu của kịch bản vì thiếu camera do dev cấp hoặc T của môi trường. R3 phát hiện khi đọc code. |

## Đề xuất thêm vào PLAYBOOK

- Locator của trang 404 cần nhận diện nội dung và điều khiển quay về bên trong vùng lỗi. Tránh bắt link trùng nhãn của layout dùng chung.
- Kiểm Camera Wall đã tải bằng tín hiệu nội dung hoặc trạng thái sau khi nguồn được gắn vào tile. Số thẻ `video` không đủ để suy ra trạng thái tải.

## Việc tiếp theo cho ChatGPT

Sửa R1 và R2 rồi xác minh tín hiệu Camera Wall cho R3. Chạy lại nhóm và bàn giao commit mới. Rin cần chốt mã camera test cho 002, 003, 005 và thời hạn phiên T đã cấu hình cho 006. Truy nguồn bước 8 của 001 bằng thông tin lỗi đã lọc, sau đó chuyển kết quả 004, 007, 008 cho dev theo Expected trên sheet.

## Lượt 2

Commit `fe8fc934a174da778dd3d4a7e46481ca442741f2` · Ngày 02/12/2026 · Kết luận **Cần sửa** (R4)

Đọc lại `Testcases!A1:A573` và `Testcases!A107:I125` lúc 23:12 (GMT+7). Header dòng 29 và các ô A–I của module trùng lần review trước. Worktree review checkout detached đúng commit. `:tests:compileTestKotlin --rerun --no-build-cache` đạt. Chạy tám ca theo tag `TCNAV`, rồi chạy lại 004, 007, 008 hai lần bằng `--tests` và `--rerun`. Chạy kèm 001 vì ca này đã Fail ở worktree code trên cùng commit.

### Kết quả chạy

Lượt nhóm có **1 Pass · 3 Fail · 0 Skip · 4 Blocked**. TCNAV_001 Fail ở cả hai lượt chạy lại. Các lỗi Console của 001 xuất hiện không ổn định qua các lượt, cùng một commit.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCNAV_001 | Pass | Fail | Fail | Bước 8 ghi 2 và 3 lỗi Console, 0 exception JS ở hai lượt chạy lại. Lượt code thấy `Failed to fetch`, nguồn và nguyên nhân chưa xác định. |
| TCNAV_002 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_003 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_004 | Fail | Fail | Fail | Bước 4 quay lại Camera Management thay vì Dashboard. Lỗi sản phẩm. |
| TCNAV_005 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. |
| TCNAV_006 | Blocked | — | — | Thiếu `SF_SESSION_TTL_MINUTES`. |
| TCNAV_007 | Fail | Fail | Fail | Bước 2 có lỗi kỹ thuật, bước 3 thiếu nút hoặc link về Dashboard. Lỗi sản phẩm. |
| TCNAV_008 | Fail | Fail | Fail | Bước 2 có lỗi kỹ thuật và thiếu điều khiển về Dashboard. Lỗi sản phẩm tại điểm đã chạy. |

`Secret scan: đạt` với 4 khóa trước commit review và sau các lượt test. Phần sửa chỉ bổ sung dữ liệu DOM về tile và 404 ở bộ nhớ. Kiểm không thấy thay đổi đường lưu trace, screenshot, video hoặc thông tin xác thực. Artifacts của phiên TCNAV vẫn được tắt như lượt 1.

### Kiểm lại R1–R3

| Mã | Kết quả | Bằng chứng |
|---|---|---|
| R1 | Đã xử lý | Locator thoát khỏi navigation, tìm link hoặc nút trong khối chứa heading 404 và dùng cùng locator để đo viewport và click. Trong môi trường test, 007 và 008 báo thiếu điều khiển ở đúng khối 404. |
| R2 | Đã xử lý | 008 yêu cầu heading 404 hiển thị, giữ đúng path và kiểm lỗi kỹ thuật. Bước 2 trên môi trường test bắt được lỗi kỹ thuật, các bước 3/4 chưa chạy qua bước 2. |
| R3 | Đã bổ sung tín hiệu sau F5 | Camera Wall đọc từng tile có tên/vị trí, lỗi trực quan, trạng thái offline và video đã có khung hình. Điều kiện sau F5 phân biệt placeholder với luồng sẵn sàng và phát hiện mất luồng đang phát. Chưa chạy trọn 002 vì thiếu camera seed. Giữ R4 để bước F5 vẫn thực hiện khi thành phần Camera Wall ban đầu gặp lỗi. |

### Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R4 | Cao | Logic | `NavigationTest.kt:117–124` | `assumeTrue` trước F5 đòi ít nhất một tile Streaming và tất cả đã Streaming/Offline. Sheet chỉ quy định có event seed và camera được cấp. Tile lỗi hoặc đang chờ có thể khiến bước 6 kết thúc Blocked trước khi kiểm F5, và một màn hình có toàn tile Offline ổn định cũng bị loại. | Khi 002 qua các bước seed, mở Camera Wall có placeholder, luồng chờ hoặc lỗi rồi để hết timeout. Bộ lọc không thực hiện F5 hay kiểm kết quả tải lại. Khảo sát của worktree code ghi 16 tile chờ và 1 tile Offline/No Signal. | Chụp định danh và trạng thái tile đã quan sát được trước reload, thực hiện F5 và giữ assertion về tải lại, lỗi hiển thị và các luồng đang phát. Dùng kết quả runtime để phân loại lỗi sản phẩm hoặc phụ thuộc môi trường. |

### Việc tiếp theo

Sửa R4, chạy kiểm trên commit mới và giữ nguyên Expected. Rin cần cấp `SF_CAMERA_ID` cho 002, 003, 005 và giá trị `SF_SESSION_TTL_MINUTES` đã cấu hình cho 006. Dev cần kiểm lỗi sản phẩm 004, 007, 008 và xác định nguồn `Failed to fetch` của 001.

## Lượt 3

Commit `36b9f1faf1750c4a50c3ed91d60db5b74d1da0dd` · Ngày 02/12/2026 · Kết luận **Đạt**

Đọc riêng `Testcases!A1:A573` và `Testcases!A107:I125` lúc 23:17 (GMT+7). Header ở dòng 29, phạm vi TCNAV 107–125 và nội dung A–I trùng lượt 2. Worktree review checkout detached đúng commit. `:tests:compileTestKotlin --rerun --no-build-cache` đạt và `git diff --check` đạt.

### Kết quả chạy

Chạy nhóm theo tag `TCNAV` với Chrome headless, rồi chạy lại các ca Fail hai lần bằng `--tests` và `--rerun`. Lượt nhóm có **0 Pass · 4 Fail · 0 Skip · 4 Blocked**.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCNAV_001 | Fail | Fail | Fail | Bước 8 có 3, 4 và 3 lỗi Console, 0 exception JS. Worktree code Pass trên cùng commit. Nguồn cụ thể của `Failed to fetch` chưa xác định. |
| TCNAV_002 | Blocked | — | — | Thiếu `SF_CAMERA_ID`. Chưa tới bước reload Camera Wall. |
| TCNAV_003 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho hai event seed. |
| TCNAV_004 | Fail | Fail | Fail | Bước 4 trở lại /camera-management. Bước 2 và 5 đạt. |
| TCNAV_005 | Blocked | — | — | Thiếu `SF_CAMERA_ID` cho event seed. |
| TCNAV_006 | Blocked | — | — | Thiếu `SF_SESSION_TTL_MINUTES` đã cấu hình trên web test. |
| TCNAV_007 | Fail | Fail | Fail | Bước 2 hiển thị lỗi kỹ thuật, bước 3 thiếu điều khiển quay về Dashboard. |
| TCNAV_008 | Fail | Fail | Fail | Bước 2 hiển thị lỗi kỹ thuật và thiếu điều khiển quay về Dashboard. Chưa tới bước 3–12. |

### Kết luận đối chiếu

- R4 đã sửa. Bước 6 quan sát danh sách tile theo tên/vị trí và trạng thái trong cửa sổ hữu hạn rồi thực hiện F5, kể cả khi ban đầu chưa có luồng đang phát. Sau F5, assertion yêu cầu danh sách có dữ liệu, các tile đã thấy được tải lại, các luồng đã phát được khôi phục và trạng thái cuối là phát hoặc offline. Placeholder, lỗi và thiếu tile đã quan sát sẽ làm bước 6 Fail. Việc đối chiếu R3/R4 dựa trên code vì TC002 chưa có camera seed để chạy hết kịch bản.
- R1/R2 giữ nguyên bản sửa đã xác nhận ở lượt 2. Phần thay đổi mới dùng lại helper chờ và page object, giữ tên test, tag và trình tự các bước.
- Phân loại giữ nguyên với bằng chứng lượt này. 004, 007 và 008 gặp lỗi sản phẩm. 001 có lỗi Console biến động giữa các lần chạy và chưa xác định nguồn. 002, 003, 005 và 006 thiếu điều kiện môi trường.
- Diff mới chỉ đưa số lượng và trạng thái tile vào thông báo, không ghi tên camera, URL video hay dữ liệu xác thực. Không thấy ảnh, video hoặc trace được tạo. `Secret scan: đạt` với 4 khóa sau các lượt test và trước commit review.

### Việc tiếp theo

Rin cần cấp `SF_CAMERA_ID` và thời hạn phiên đã cấu hình để chạy hết 002, 003, 005, 006. Dev cần đối chiếu lỗi sản phẩm 004, 007, 008 và truy nguồn Console của 001. Nhóm tiếp theo của TCNAV là 009–011 về định dạng thời gian và múi giờ.
