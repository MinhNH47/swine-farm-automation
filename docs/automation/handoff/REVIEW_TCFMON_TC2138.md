# Review TCFMON_TC2138
Commit: b011f8ea (code 3a397a8a, nền ba17d1e) · Ngày: 27/12/2026 · Kết luận: **Cần sửa**

Đọc diff và Testcases trước, đọc bàn giao sau. TC lấy từ `tc/TCFMON.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA. Không có lỗi Cao. Có 4 lỗi Trung bình: R1–R3 ở phần bật, tắt pipeline và vẽ vùng của 005, 013, R4 ở phần đọc nhật ký. Có 9 lỗi Thấp.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Mọi lớp offline (33 lớp), `--rerun` | 207/207 Pass, 0 Skip |
| Dry-run `-PincludeTags=TCFMON` | 25 bài, 25 TC_ID, không trùng, khớp `tc/TCFMON.md` |
| Dry-run toàn dự án | 684 bài, 477 TC_ID, không trùng |
| `git diff --check` trên `ba17d1e..b011f8ea` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |
| Gộp thử với `integration/automation` `3d1c87c` và `b8fda57` | Xem mục "Khi gộp" |

Số liệu khớp bàn giao. Tên hàm, tag, mã trong DisplayName và Scenario Type của 25 ca khớp TC. Bản cũ của 018, 021, 024, 025 đã gỡ hết, `MobileTest` không còn nơi nào gọi.

005 và 013 đã chạy trọn luồng với máy chủ giả trên máy, dữ liệu tự đặt, ở bản clone tạm:

| Tình huống | Kết quả |
| --- | --- |
| 013, web giả đúng TC | Pass 1 lần đủ 7 bước: xóa vùng, bật, 4 lượt người đi qua, vẽ nửa trái, tắt, vẽ lại vùng gốc. Các lần khác Fail sai ở bước 7 vì R1 |
| 013, API đổi tên trường vùng | Blocked ở bước 1, không gửi lệnh nào |
| 005 và 013, `SF_TCFMON_PIPELINE_DEDICATED=false` | Cả hai Blocked, không gửi lệnh nào |
| 005, pipeline bật sau 13 giây, giới hạn 10 giây | Fail ở bước 3. Phần trả lại chờ tới khi pipeline chạy rồi mới tắt, trạng thái cuối đúng ban đầu |
| 013, Fail ở bước 5 hoặc bước 7 | Vùng gốc được vẽ lại, pipeline tắt |
| 013, vùng gốc phủ toàn khung hình | Vùng gốc không được trả lại (R3) |

Làm hỏng 10 chỗ cùng lúc trên bản clone tạm rồi chạy 24 bài offline của TCFMON. Cả 10 chỗ đều bị bắt, 11 bài Fail:

| Phần làm hỏng | Bài Fail |
| --- | --- |
| Tính lượt Unknown vào Strangers | `countsOnlyTheVietnamDayAndKeepsUnknownOutOfStrangers` |
| Sai số so vùng 10 % thay vì 1 % | `comparesZonesWithinOnePercentOfTheFrame` |
| Đỉnh không đọc được thì coi là (0,0) | `readsTheZoneOnlyWhenEveryCornerIsReadable` |
| Bỏ kiểm trường tên người có trong response | `acceptsAPassWithoutAPersonOnlyWhenTheFieldExists` |
| Bỏ nhận icon mắt màu nhạt | `readsAPaleEye` |
| Nhận ngày không có thật như 31/02 | `readsMoment` |
| Bỏ kiểm badge đổi trong lúc đọc nhiều trang | `incompleteReadingIsNotAbsence` |
| Không đọc được trạng thái vẫn ghi đè | `reportsWhatCouldNotBeRestored` |
| Đọc sai giờ ở khối nhận dạng gần đây | `readsRecentRows`, `readsShortLists` |
| Bỏ kiểm chú thích nằm dưới các nút | `readsTheZoneDialog` |

Chưa có bài offline nào cho `stopPipeline`, `openZone`, `drawAndSave`, là chỗ có R1–R3.

## Lỗi

"Đã dựng lại" là chạy với máy chủ giả hoặc trang HTML tự viết, ở bản clone tạm. "Chỉ đọc code" là chưa dựng lại.

| Mã | Mức | Loại | file:dòng | Mô tả | Bằng chứng | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Fail sai | `MonitoringPage.kt:60-62`, `PipelineSupport.kt:65` | `runningFrame()` thấy khung xanh rồi mới đọc chữ và màu bằng nhiều lệnh. Khung mất giữa chừng thì lệnh đọc chờ hết 10 giây rồi ném `TimeoutError`. `waitUntil` hiểu lỗi này là hết giờ và trả false, dù còn thời gian chờ. `stopPipeline` gọi hàm này liên tục đúng lúc khung sắp mất, nên 005 và 013 Fail ở bước 7 khi web làm đúng | Đã dựng lại: 4/5 lần chạy tới bước 7 đều Fail "khung xanh không còn", web giả đã tắt pipeline sau 0,7 giây. Riêng hàm: khung đã mất mà `waitUntil` trả false 18/30 lần. Đổi thử sang chỉ hỏi chữ `WATCHING` thì 3/3 lần qua được bước tắt | Khi chờ khung mất, chỉ hỏi chữ `WATCHING` có đang hiện không, bằng một lệnh. Hoặc đọc cả khung trong một lần `evaluate`. `video.outlineBox() == null` ở `WithoutZoneTest.kt:29` cùng kiểu, nên sửa luôn |
| R2 | Trung bình | Fail sai, dọn dữ liệu | `PipelineSupport.kt:101-104`, `169-178` | `openZone` chỉ chờ ảnh và tiêu đề. `drawAndSave` đọc số đỉnh đúng một lần để quyết định bấm Clear zone. Vùng đang lưu về sau ảnh thì đỉnh vừa vẽ bị ghi đè hoặc vẽ chồng, số đỉnh sai và ca Fail. Phần trả vùng gốc dùng chung hàm này nên có thể Fail theo và để camera ở vùng sai | Đã dựng lại: ảnh hiện ngay, vùng về sau 50 ms. 013 bước 5 Fail, cần 4 đỉnh mà đang có 3 | Chờ request đọc vùng do hộp gửi trả xong rồi mới đọc số đỉnh, bấm Clear zone và vẽ. Chỉ so số đỉnh với API thì chưa đủ, vì ở bước 5 cả hai bên đều là 0 ngay từ đầu |
| R3 | Trung bình | Dọn dữ liệu | `PipelineSupport.kt:110-120`, `169-178` | Đỉnh gốc nằm sát mép phải hoặc mép dưới ảnh thì điểm bấm rơi ra ngoài ảnh, web không nhận. `originalZone` không chặn trường hợp này, dù chú thích ghi "không vẽ lại được như cũ thì Blocked". 013 đã xóa vùng rồi mới biết không vẽ lại được | Đã dựng lại: vùng gốc (0,0) (1,0) (1,1) (0,1). Bước 7 và phần trả lại chỉ thêm được 1/4 đỉnh. Cả 3 lần chạy camera đều kết thúc ở vùng nửa trái. Xếp Trung bình vì chỉ xảy ra trên camera đã xác nhận dành riêng, ca báo Fail và log có tọa độ gốc | Kéo điểm bấm vào trong ảnh 1 px, vẫn trong sai số 1 % khi so. Hoặc Blocked ở `originalZone`, trước lần đổi đầu tiên |
| R4 | Trung bình | Fail sai | `AccessLogTest.kt:89`, `180`, `217`, `297`; `RecognitionTest.kt:27-52` | 017 (bước 3, 4, 5), 020, 023 đọc màu, icon theo số thứ tự dòng, ngoài `whileSteady`. 007 đọc API và trang ở hai thời điểm. Có lượt mới chen vào thì đọc nhầm dòng. Trái với PB-153 của chính nhánh này | Đã dựng lại phần đọc nhãn trên bảng 50 dòng: thêm một lượt ở đầu bảng thì chỉ còn 1/50 dòng đọc được nhãn. Đọc 50 dòng của một cột mất 3,9 giây, 017 bước 5 đọc hai cột. Phần của 007, 020, 023 chỉ đọc code | Đưa các phần này vào `whileSteady`, hoặc tìm lại dòng theo giờ, camera, Loại trước mỗi lần đọc |
| R5 | Thấp | Chờ chốt | `AccessLogTest.kt:64`, `LogPagingTest.kt:33`, `43` | Q134: nếu web đếm badge theo ngày thì 021 Blocked nêu câu hỏi, còn 016 bước 5, 018 bước 1 và 5 Fail thẳng. Đúng theo chữ của TC, nhưng Q134 nêu cả ba ca | Chỉ đọc code | Trong lúc chờ Q134, badge khác tổng mà bằng đúng số lượt trong ngày thì Blocked và nêu Q134 ở cả ba ca |
| R6 | Thấp | Pass khi chưa kiểm | `LiveTest.kt:85-107` | 003: ngày chưa có lượt nào thì mọi số là 0, ca Pass mà cách đếm 3 Loại chưa được kiểm | Chỉ đọc code | Không có lượt nào trong ngày thì Blocked. Thiếu một trong ba Loại thì ghi log |
| R7 | Thấp | Blocked, Fail sai | `PassEventSupport.kt:23`, `33`, `54`, `91` | 008, 024, 025: một event bất kỳ trong 50 event thiếu camera (event hệ thống) là Blocked. Event của dịch vụ AI khác trên cùng camera bị tính là event thừa. Event lệch lượt quá 2 giây thì Fail, TC không nêu giới hạn này | Chỉ đọc code | Chỉ yêu cầu đủ trường ở event mới của camera. Lọc theo loại event của Face Monitoring khi dev đã xác nhận chữ. Lệch quá 2 giây mà đủ số, đúng mức thì Blocked |
| R8 | Thấp | Blocked che lỗi | `PassSupport.kt:64-68`, `DeniedPassTest.kt:26` | 024 bước 3 yêu cầu danh sách gần đây khớp API cả tên. Web không ghi tên ở lượt hồ sơ hết hạn mà API có tên thì Blocked với lý do "chưa khớp API", các bước 4–7 không chạy. TC chưa nêu dòng đó có tên hay không | Chỉ đọc code | Lượt không phải Approved thì so giờ và Loại, bỏ tên |
| R9 | Thấp | Blocked che lỗi | `AccessLogTest.kt:217-218` | 020 bước 5: lượt không có ảnh mà web không vẽ icon nào thì báo thiếu dữ liệu, trong khi TC cần icon mờ | Chỉ đọc code | Có dòng không icon thì Fail |
| R10 | Thấp | Fail sai | `LogSupport.kt:47-51` | 018 bước 4, 020 bước 4: có lượt mới thì hàm đòi các dòng phải dời xuống. Web giữ nguyên trang đang xem và chỉ tăng badge thì Fail | Chỉ đọc code | Nhận cả hai trường hợp: dòng giữ nguyên hoặc dời đúng số lượt mới |
| R11 | Thấp | Fail thay cho Blocked | `PipelineSupport.kt:111`, `RecognitionTest.kt:51-52` | Camera chưa có vùng, API trả 404 thì 013 Fail, đúng ra là thiếu tiền điều kiện. 007 bước 6: lượt của camera nằm sau 40 trang thì Fail | Chỉ đọc code | Cả hai trường hợp chuyển sang Blocked |
| R12 | Thấp | Tài liệu | `LiveTest.kt:127`, `ActiveZoneTest.kt:139`, `150`; `TCFMON_TC2138.md` | Lý do Blocked của 004, 011, 012 không còn đúng, xem mục "6 ca vẫn Blocked giữa chừng" | Chỉ đọc code | Viết tiếp phần làm được, hoặc cập nhật lý do trong code và bàn giao |
| R13 | Thấp | Trùng code | `MonitoringRestore.kt:9-20` | `putBack` làm cùng việc với `restoreState` của TCCAM trên nhánh gốc | Chỉ đọc code | Sau khi gộp giữ một bản. Bản này nhận mọi kiểu trạng thái, bản kia chịu được lỗi khi đọc và có giới hạn riêng cho lệnh cuối |

## Các điểm được yêu cầu soi

| Điểm | Nhận xét |
| --- | --- |
| Đổi pipeline, vùng khi chưa có cờ | Không. Đã chạy cả 005 và 013 với cờ tắt, web giả không nhận lệnh nào |
| Trả trạng thái khi Fail, Blocked, lỗi | Có, chạy ở `@AfterEach` bằng phiên Admin riêng, tắt pipeline trước rồi mới vẽ lại vùng. Còn R2, R3 |
| Đọc vùng lỗi bị hiểu là chưa có vùng | Không mắc lỗi của TCFACE. Trường sai tên, đỉnh thiếu tọa độ, vùng hộp khác API đều Blocked trước lần đổi đầu tiên |
| Nhận nhầm lượt, event của người khác | Lượt nhận theo id mới của đúng camera, event theo id mới, camera, mức và giờ. Người khác đi qua cùng lúc thì số lượt sai và ca Fail, không Pass sai. Còn R7 |
| Tên người trong lỗi, log | Không có. Thông báo chỉ ghi giờ, Loại, kết quả, mức event. TCFMON không điền tên người vào ô nào nên lỗi Playwright cũng không mang tên |
| Lượt mới tới giữa lúc đếm, qua 0 giờ | 003, 016 bước 5, 018, 021 đọc lại nhờ `whileSteady`. 008, 025 qua 0 giờ thì phần box là Blocked. Còn R4 |
| Lật nhiều trang, bảng tải chậm | Mỗi lần chuyển trang chờ request và bảng ổn định. Quá 40 trang (2.000 lượt) thì Blocked, trừ 007 (R11) |
| Đọc trạng thái ngay sau khi bấm | 005 chờ API báo RUNNING rồi mới đọc nút. Nút mờ trong lúc gửi request không bị coi là đạt |
| Blocked che Fail, Pass khi chưa kiểm | `independently` giữ Fail khi có cả hai. Còn R6, R8, R9 |
| 014, 019 sửa một dòng | Đúng lý do. 014: hộp không còn ô số khung nên phải đọc `minFrames` từ API. 019: badge là tổng nhật ký, không bằng Sightings Today. 8 ca còn lại giữ nguyên thân hàm |
| Phần dùng chung | `FacePlacementZonePage` giữ hành vi cũ khi không truyền `heading`. `EventDetailPage` chỉ thêm hàm. `MonitoringClient.logPage` giữ giới hạn cũ khi không truyền `limit` |
| Q135, tiêu đề 005 | Không gây Pass sai. Code kiểm đủ 7 bước, DisplayName đã bỏ cụm "ghi nhật ký" |

## 6 ca vẫn Blocked giữa chừng

| TC_ID | Lý do ghi trong code | Nhận xét |
| --- | --- | --- |
| 004 | Cần xác nhận camera đối chứng cùng Zone, khác service | Không còn đúng. TC không yêu cầu dev xác nhận, và `GET /api/cameras` đủ để tự tìm camera đó |
| 006 | Chờ chữ nhãn góc trái và vị trí thẻ | Chữ nhãn còn chờ dev. Vị trí thẻ viết được |
| 011 | Thiếu cách lưu, đọc vùng PPE và phục hồi | Lưu và phục hồi đã có trong `PipelineSupport`. Chỉ còn thiếu request đọc vùng PPE do dev cấp ở bước 6 |
| 012 | Chưa có cách lưu và phục hồi khi đang chạy | Không còn đúng. `saveZone`, `observePass`, `assertNoPass`, `keepZone` đủ để viết trọn ca. Nên sửa R1–R3 trước |
| 014 | Thiếu nguồn đối chứng tâm mặt, số khung liên tiếp | TC không yêu cầu nguồn này, các bước 1–5 đã có code |
| 015 | Chưa bấm nút khóa, chưa gửi hai request 403 | Request 403 còn chờ dev. Phần bấm nút khóa viết được theo PB-137 |

## Khi gộp

Gộp thử `b011f8ea` với `integration/automation` ở bản clone tạm: trước với `b8fda57`, sau với `3d1c87c` (đã có TCFACE). Cả hai lần chỉ `TRANG_THAI.md` xung đột, giữ cả hai phần là đủ. Bàn giao ghi không xung đột vì thử ở `7d44cb8`, trước commit bàn giao.

| Kiểm trên bản gộp | Với `b8fda57` | Với `3d1c87c` |
| --- | --- | --- |
| `build -x test` | Đạt | Đạt |
| Mọi lớp offline, gồm `SharedCamerasOfflineTest` | 336/336 Pass, 0 Skip | 366/366 Pass, 0 Skip |
| Dry-run toàn dự án | 804 bài, 468 TC_ID, không trùng | 834 bài, 468 TC_ID, không trùng |
| Dry-run TCFMON | 25 TC_ID | 25 TC_ID |
| `:tests:secretScan` | Đạt, 4 khóa | Đạt, 4 khóa |

- `SharedCameras.ID_KEYS` đã có `SF_TCFMON_CAMERA_ID`. Nhánh này không thêm khóa camera mới nên không cần sửa danh sách.
- `TCDASH_031` (`DashboardAcceptanceTest.kt:201`) phải đổi số nhãn `SF_TCFMON_TYPES` từ 2 sang 3, nếu không sẽ Blocked khi khai đủ 3 nhãn.
- Mã PB-150 tới PB-155 không trùng với nhánh gốc.
- Lỗi R1 có thể có ở module khác. Trên `3d1c87c`, `FacePassSupport.kt:59`, `FacePipelineTest.kt:69`, `PlacementSaveTest.kt:91`, `VehiclePipelineTest.kt:176` cũng chờ `runningFrame() == null` với hàm đọc nhiều lệnh. Chỉ đọc code, chưa dựng lại, không do nhánh này.

## Web lệch TC

Chưa chạy trên web nên chưa có.

## Câu hỏi

Không có câu hỏi mới. Q134 (016, 018, 021) và Q135 (005) đang chờ người dùng chốt.
