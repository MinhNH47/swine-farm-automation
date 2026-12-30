# TCFPZ_TC2138 — Face Placement Zone theo Testcases 21:38 ngày 25/12/2026

Ngày: 27/12/2026 · Mốc TC: 21:38 · Dòng sheet: 400–409 (TCFPZ_NNN ở dòng NNN + 399)

Nhánh `sua/tcfpz-tc2138` từ `integration/automation` `3d1c87c6`. Code `8d792cae`, `5bd229c4`, `b56b915c`. Sửa R11–R13 của review TCFACE ở commit riêng `97f97a26`. Chưa chạy trên web, chờ review.

## Testcase

10 ca, TCFPZ_001–010. Đọc từ `tc/TCFPZ.md` và `doi_tc/TCFPZ.md`, không đọc lại sheet.

| TC_ID | Việc | File, hàm | Trạng thái | Lý do, phần đổi |
| --- | --- | --- | --- | --- |
| 011, 012 cũ | Gỡ | `PlacementDialogTest` | Xong | TC điện thoại đã bỏ. Hàm đã xóa ghi ở `TRANG_THAI.md` mục 6. Không có khóa cấu hình nào chỉ hai ca này dùng |
| 001, 002, 003, 004 | Kiểm chuẩn bị | `PlacementDialogTest`, `PlacementSupport.savedZone` | Xong | Code cũ chưa kiểm vùng đã lưu. Nay đọc API trước khi mở hộp, chưa có vùng thì Blocked ở bước 1, không tự vẽ |
| 006, 010 | Kiểm chuẩn bị | `PlacementDialogTest`, `PlacementSaveTest`, `savedZone` | Xong | Code cũ có đọc vùng nhưng chưa có vùng và khai sai tên trường ra cùng một lý do, vùng phủ cả khung hình vẫn được nhận |
| 005 | TC không đổi, có sửa code | `TCFPZ_005`, `defaultZone` | Xong, bước 2 chờ dev | Thiếu vùng mặc định thì trước đây dừng cả ca. Nay chỉ phần so số liệu mặc định bị chặn, các bước 1, 3, 4 vẫn chạy |
| 007, 008 | TC không đổi, có sửa code | `PlacementSaveTest.keepZone`, `ZoneReturn` | Xong | Viết lại phần trả vùng gốc, xem mục "Trả vùng gốc" |
| 009 | TC không đổi, có sửa code | `PlacementRecognitionTest` | Xong | Hồ sơ người A dùng `requireActiveProfile` nên có xét cả Access Valid To, bỏ đoạn chép lại. Giữ hạn 5 giây vì bước 5 của TC có ghi |

Tên hàm, tag và DisplayName giữ nguyên. Không có ca đổi mã, viết mới hay chưa làm.

**Cách kiểm "đã lưu vùng đặt mặt"** (`FaceZones.requireSaved`, dùng cho cả 10 ca):

| API trả | Kết quả ở bước 1 |
| --- | --- |
| Đủ bốn trường | Chạy tiếp |
| Không có trường nào, cùng tên trường đọc được vùng của camera khác đã khai | Blocked "camera chưa lưu vùng đặt mặt" |
| Không có trường nào, không đọc được vùng của camera nào | Blocked, nêu `SF_TCFACE_ROI_FIELDS`, vì có thể khai sai tên trường |
| Thiếu một phần trường hoặc sai đơn vị | Blocked "vùng thiếu trường hoặc sai đơn vị" |
| Vùng phủ cả khung hình | Blocked "chưa có vùng đặt mặt riêng" |

Từ bước sau, vùng đọc lại mà mất hoặc hỏng thì ca Fail (`zoneNow`), vì đầu ca đã đọc được.

## Trả vùng gốc (007, 008, 010)

- Đọc được vùng cũ, đủ cờ, đủ khóa cấu hình rồi mới ghi. Thiếu `SF_TCFACE_PIPELINE_DEDICATED` thì 007, 008 Blocked ở đầu ca, 010 Blocked ở bước 6 sau khi đã kiểm bước 1–5.
- Đăng ký trả vùng ngay trước lệnh lưu đầu tiên, nên ca Fail hoặc Blocked giữa chừng vẫn trả.
- Lệnh lưu chưa có kết quả thì chờ thấy vùng mới rồi mới trả, tối đa 10 giây.
- Có `SF_TCFPZ_API_SAVE` thì gửi đúng vùng gốc qua API. Không có, hoặc API trả lỗi, thì kéo trả trên trang bằng System Admin. Mỗi lần kéo tính lại từ số đang hiện nên sai số không cộng dồn, lệch tối đa 1 px của ảnh.
- API đọc lại đúng vùng gốc mới coi là xong. Thử hai lần không được thì ca Fail, nêu mã camera và vùng cần dev đặt lại.
- 008 đã khởi động lại pipeline với vùng mới thì trả vùng xong khởi động lại lần nữa.
- 010: chỉ mã 4xx mới coi là server đã từ chối. Mã khác hoặc mất kết nối thì xử lý như vùng đã bị ghi.
- 007 chỉ đọc camera B. B đổi thì ca Fail và nêu vùng gốc của B, không tự ghi lên B vì B không có cờ dành riêng.

## Ba lỗi Thấp của TCFACE (`97f97a26`)

| Mã | Cách sửa | Bài offline |
| --- | --- | --- |
| R11 | `arrival`, `deniedPass` ghi log thời gian từ lúc người bước vào tới lúc từng màn hình, event hiện ra. Thông báo Fail cũng có số này. Không kèm tên | `slowPassIsVisibleInTheReport` |
| R12 | `readProfiles` đọc tới trang trống khi API không có trường tổng, nên trang trả thiếu không làm sót hồ sơ. Tên chưa thấy thì chờ thêm 5 giây vì có thể lưu muộn. Vẫn không thấy: API chứng minh được đã trả đủ thì chỉ ghi log, không thì ca Fail và nêu tên cần kiểm tay. 045 khai tên cũ là đã đổi tên (`renamedFrom`) nên không bị báo thiếu, web còn giữ hồ sơ tên cũ thì vẫn khóa | `shortPagesAreReadToTheEnd`, `absentNameNeedsAProof`, `renamedProfileIsNotMissing`, `lateProfileIsLocked` |
| R13 | 045 so tên, tiêu đề hộp ảnh bằng `assertSame`, thông báo không có giá trị | `mismatchHidesPersonalData` |

R12 chọn Fail thay vì chỉ ghi log như đề xuất của review: hồ sơ mang mặt người test có thể còn Active mà không ai biết. Trường hợp 045 đổi tên đã được tách riêng.

**Chờ khung xanh mất** (lỗi tìm ra ở review TCFMON, sửa cùng commit): `runningFrame()` đọc khung bằng nhiều lệnh, khung mất giữa chừng thì hết giờ và `waitUntil` trả false. Thêm `FaceVerificationPage.showsRunning()` chỉ hỏi một lệnh, dùng ở `FacePassSupport.stopPipeline` (TCFACE_046), `FacePipelineTest` (TCFACE_008) và `PlacementSaveTest.restart` (TCFPZ_008). `RunningFrameOfflineTest` dựng trang gỡ khung giữa lúc đọc: cách cũ báo sai, cách mới đúng. `runningFrameBox`, `runningTextColor` chỉ được gọi khi pipeline đang chạy ổn định ở TCFACE_008 bước 3, không nằm trong vòng chờ nên giữ nguyên.

## File đã thêm hoặc sửa

- `tests/fpz/PlacementDialogTest.kt`, `PlacementSaveTest.kt`, `PlacementRecognitionTest.kt`, `PlacementSupport.kt`: 10 ca.
- `tests/fpz/ZoneReturn.kt` (mới): trả vùng gốc, thứ tự kéo trả.
- `tests/fpz/PlacementOfflineTest.kt` (mới): 10 bài offline.
- `tests/support/FaceZones.kt`: thêm `requireSaved`. Hàm có sẵn giữ nguyên.
- `tests/face/FaceTestSupport.kt`: `requireDedicatedPipeline` nhận thêm số bước, mặc định như cũ. Thêm `assertSameUnprinted`.
- `tests/face/FacePassSupport.kt`, `LiveChecks.kt`, `LeftoverProfiles.kt`, `FaceRecordSupport.kt`, `FaceProfilePassTest.kt`, `FacePipelineTest.kt` và hai lớp offline: R11–R13, chờ khung mất. `RunningFrameOfflineTest.kt` (mới).
- `pages/face/FacePlacementZonePage.kt`: bỏ phần chạm, `drag` không còn tham số `touch`. Thêm `labelled`, `isFrameRequest`, `preview` nhận mẫu request. Tham số `heading` giữ nguyên.
- `pages/face/FaceVerificationPage.kt`: thêm `showsRunning`.
- Bỏ đối số `touch` ở nơi gọi `drag`, mỗi chỗ một từ, không đổi hành vi: TCCAM_037 (`CameraTwoServicesTest`), TCFACE_046 (`FaceWithoutZoneTest`), TCFMON (`ActiveZoneTest`), TCROLE_008 (`RoleFaceTest`).
- `.env.example`: thêm `SF_TCFPZ_FRAME_PATH`, ghi rõ cách dùng `DEFAULT`, `API_SAVE`.

`SharedCameras.ID_KEYS` đã có `SF_TCFACE_CAMERA_ID` và `SF_TCFPZ_CAMERA_B`, TCFPZ không có khóa camera nào khác.

## Lệnh chạy

```text
gradlew.bat :tests:test -PincludeTags=TCFPZ
gradlew.bat :tests:test --tests "*PlacementOfflineTest" --tests "*RunningFrameOfflineTest" --tests "*LeftoverProfilesOfflineTest" --tests "*FacePassOfflineTest"
```

## Còn thiếu để chạy

| Khóa, điều kiện | Ca cần | Ghi chú |
| --- | --- | --- |
| `SF_TCFACE_CAMERA_ID`, camera Online, đã lưu vùng riêng | Cả 10 ca | 008, 009 cần pipeline đang chạy, các ca khác cần pipeline dừng. Lần khảo sát 24/12 mọi camera FaceID đều đang chạy chung một pipeline |
| `SF_TCFACE_ROI_FIELDS`, `SF_TCFPZ_SCALE` | Cả 10 ca | 001–004 nay cũng cần vì phải đọc vùng qua API |
| `SF_TCFACE_PIPELINE_DEDICATED=true`, `SF_TCFACE_START_SECONDS` | 007, 008, 010 bước 6–7 | Q55 đang chờ |
| `SF_TCFPZ_CAMERA_B` đã lưu vùng | 007 | Các ca khác dùng để đối chứng tên trường, không khai vẫn chạy được |
| `SF_TCFPZ_API_SAVE` | 010 bước 6–7 | 007, 008 không cần nhưng nên khai để trả đúng vùng gốc |
| `SF_TCFPZ_WARNING`, người test, `SF_TCFACE_CHECKPOINT_DIR` | 008 | Thiếu thì Blocked trước khi ghi |
| `SF_TCFPZ_DEFAULT` | 005 bước 2 | Để trống tới khi dev xác nhận, ca kết thúc Blocked sau khi kiểm xong bước 1, 3, 4 |
| `SF_TCFPZ_FRAME_PATH` | 004 bước 3 | Chỉ cần khi nút New frame không gửi request preview |
| `SF_TCFACE_PERSON_A`, `SF_TCFACE_PROFILE_FIELDS`, `SF_TCFACE_LOG_FIELDS`, `SF_TCFPZ_LOG_ID`, vùng nằm trong nửa trái | 009 | |
| Tài khoản Operator, `SF_TCUSER_API_PERMISSIONS` đủ 11 chức năng | 010 | `requireDefaultOperator`, cùng bảng quyền với TCROLE |

## TC có ghi dữ liệu lên web

Hỏi trước lần chạy đầu:

| TC_ID | Ghi gì | Trả lại |
| --- | --- | --- |
| 007 | Lưu vùng dời 5 % sang phải trên camera A | Kéo về vùng gốc ở bước 9, API đọc lại |
| 008 | Như 007, tắt rồi bật pipeline hai lần | Kéo về vùng gốc, khởi động lại pipeline với vùng gốc ở bước 6 |
| 010 | Gửi request lưu vùng bằng tài khoản Operator, đúng thì bị từ chối | Web lỡ nhận thì gửi lại vùng gốc bằng System Admin |

007, 008 kéo trả bằng chuột nên vùng cuối có thể lệch vùng gốc tối đa 1 px (khoảng 0,1–0,2 %). Có `SF_TCFPZ_API_SAVE` thì cuối ca được ghi lại đúng từng số. 001–006 kéo rồi đóng, không lưu; web lỡ lưu thì ca Fail và nêu vùng gốc. 009 cần người thật đứng trước camera, không ghi gì.

## Web lệch TC

Từ khảo sát ngày 24/12/2026, chưa chạy lại. Expected giữ nguyên theo TC:

| TC_ID | TC | Web lúc khảo sát |
| --- | --- | --- |
| 001 bước 3 | Nền khung hình `#F3F4F6` | `#0F172B` |
| 001 bước 3, 004 bước 3 | Request GET preview của camera | Không thấy request preview, ảnh nằm sẵn trong trang (data URI) |

## Kết quả kiểm

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | BUILD SUCCESSFUL |
| 51 lớp offline | 363 bài, 0 Fail, 0 Skip. `PlacementOfflineTest` 10, `LeftoverProfilesOfflineTest` 11, `FacePassOfflineTest` 6, `RunningFrameOfflineTest` 1 |
| Dry-run `-PincludeTags=TCFPZ` | 10 mã, 001–010, không trùng |
| Dry-run `-PincludeTags=TCFACE` | 46 mã, không trùng |
| Dry-run toàn dự án | 829 bài, 466 mã, không trùng |
| `:tests:secretScan` | Secret scan: đạt (4 khóa mật khẩu) |
| `git diff --check` | Đạt |

QA 24/12/2026: 12 ca của bản cũ đều Blocked ở bước 1, xem [bàn giao cũ](TCFPZ_001_012.md).

## Muốn reviewer soi kỹ

- `ZoneReturn.putBack` và `keepZone`: có đường nào ghi lên camera mà không trả, hoặc trả mà không báo lỗi.
- `sendOriginal` kéo trả trên trang khi API lỗi: chỉ kiểm được bằng hộp tự viết, chưa thử với hộp thật (PB-078, object-fit cover).
- `opened` chờ request đọc vùng xong và số đứng yên 0,5 giây rồi mới đo, để không kéo trên vùng tạm. Trang đọc vùng bằng đường dẫn khác `/api/cameras/` thì chỉ còn điều kiện đứng yên. Hết giờ chờ mà chưa đứng yên thì vẫn đo tiếp, không báo riêng.
- `assertFrameRequest` ở 004: không thấy request preview mà web có gửi request khác thì Blocked, không gửi request nào thì Fail.
- R12: `readProfiles` gửi thêm một request sau trang cuối khi API không có trường tổng. Trang đó báo lỗi thì coi là chưa chứng minh được, không làm ca Fail khi mọi tên đều đã thấy.

## Câu hỏi

- TCFPZ_004 bước 3: nút "New frame" gửi request nào? Đề xuất: dev cung cấp đường dẫn, khai vào `SF_TCFPZ_FRAME_PATH`. Nếu web lấy ảnh từ luồng video đang phát, không gửi request, thì cần chốt lại Expected.
- TCFPZ_005 bước 2: giá trị vùng mặc định, liên quan Q126. Chưa có thì phần này Blocked, không kết luận lỗi.
- Q55 (pipeline riêng) quyết định 007, 008 và bước 6–7 của 010 có chạy được không.

## Khi gộp

- Gộp thử bằng `git merge-tree` với `sua/tcfmon-tc2138` (`cefd74e5`) và `fix/tcveh-tc25` (`25a1f5f7`): code không xung đột. Hai file `TRANG_THAI.md`, `TONG_HOP_AUTOMATION.md` xung đột, cần giữ cả hai phần. Chưa build bản gộp.
- `tcppe`: `PpeWorkZoneTest.kt:93` còn `touch = false`, gộp xong phải bỏ đối số này mới compile được.
- Cùng lỗi chờ khung mất, chưa sửa vì thuộc module khác: `VehiclePipelineTest.kt:176`, và `PipelineSupport.kt:65` trên nhánh TCFMON.
