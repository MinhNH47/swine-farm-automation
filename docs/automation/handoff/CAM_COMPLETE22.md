# CAM_COMPLETE22 · Camera Management

22/12/2026 · Đọc Testcases lúc 20:42–20:43 GMT+7. Tab Testcases có header A28 và 36 mã TCCAM_001–036 tại A257:I292. A256 là TCCPB_013 và A293 là TCEDG_001. Nhánh `fix/tccam-complete22` lấy nền `c4d1143210e3ed000b5c6091b769c7cd236fa390`. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A257%3AI292)

Đọc Review UI v2 các tab 02–07 theo mục Camera Management. Dòng 188 của tab 06 chốt SRS v0.1 ngày 22/12. Dòng 189–1000 còn trống ở phạm vi kiểm. SRS mới yêu cầu chỉ System Admin xóa, phát hiện mất kết nối tối đa 30 giây, kết nối lại tối đa 60 giây và chỉ thêm khi cả hai kiểm tra đạt. Ghi chú CAM-ADD ở tab 05 còn nội dung cũ về nút xác nhận. Áp dụng Steps và Expected live ở TCCAM_024, 026 và 027. CAM-EDIT-10 và các bước lưu trong TCCAM_030/031 vẫn giữ quy tắc của luồng sửa. [Review UI v2, dòng 188](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=763434593&range=A188)

## Testcase

| Dòng | TC_ID | Scenario tag | Req ID | Code | Phạm vi | Fixture hoặc dữ liệu |
|---:|---|---|---|---|---|---|
| 257 | TCCAM_001 | HappyCase | CAM-LIST-01–09 | Sửa | Bố cục, màu, thứ tự, tìm kiếm/xuất và đường dẫn | Admin, nhãn EN |
| 258 | TCCAM_002 | HappyCase | CAM-LIST-28 | Giữ sau đối chiếu | VI, hộp chi tiết/xóa Hủy, Network từng lần đổi | Admin, Online/Offline, No Auth, chưa Edge, không AI |
| 259 | TCCAM_003 | HappyCase | CAM-LIST-05 | Sửa | Tổng, UI phân trang, Dashboard và API | API và camera chưa Edge |
| 260 | TCCAM_004 | HappyCase | CAM-LIST-06/07 | Sửa | Khu vực, RTSP, Online và reset, đủ mã qua các trang | Hai khu vực, RTSP Online, nhãn phân trang nếu cần |
| 261 | TCCAM_005 | HappyCase | CAM-LIST-10–13 | Giữ sau đối chiếu | IP:cổng, kiểu chữ, kênh và không trả password | Online có vị trí, NVR có kênh |
| 262 | TCCAM_006 | HappyCase | CAM-LIST-14 | Giữ sau đối chiếu | Ba nhãn xác thực, màu và authStatus | Basic Auth, No Auth, chưa gán, enum dev |
| 263 | TCCAM_007 | HappyCase | CAM-LIST-15 | Giữ sau đối chiếu | Online/Offline, icon, nhãn và trạng thái API | Online đúng điều kiện, Offline ổn định |
| 264 | TCCAM_008 | HappyCase | CAM-LIST-16/17 | Giữ sau đối chiếu | Edge, tên và số mô hình, vô hiệu AI | Edge có Pig Counting, chưa Edge, không AI |
| 265 | TCCAM_009 | HappyCase | CAM-LIST-18–19 | Sửa | Nhãn và nút theo đúng từng service, trạng thái API | Năm camera với trạng thái riêng |
| 266 | TCCAM_010 | E2ECase | CAM-LIST-19 | Thêm | Bật, dừng, restart đúng ID/service, API, hồi phục | Hai camera/service QA, nhãn dừng, API restart dev |
| 267 | TCCAM_011 | HappyCase | CAM-LIST-20 | Giữ sau đối chiếu | Ba thao tác theo thứ tự, xem/sửa/xóa Hủy | Online Basic Auth gán Edge |
| 268 | TCCAM_012 | HappyCase | CAM-LIST-21/22 | Giữ sau đối chiếu | 12 nhãn/giá trị, Online/Offline và lỗi kỹ thuật | Online, Offline, 12 nhãn EN |
| 269 | TCCAM_013 | E2ECase | CAM-LIST-23 | Thêm | Xác nhận hai lần, Hủy rồi Xóa, cập nhật 5 giây | RTSP QA còn trống, nhãn xóa và hai nhãn đạt |
| 270 | TCCAM_014 | EdgeCase | CAM-LIST-24 | Giữ sau đối chiếu | 50 dòng mỗi trang, mã khác nhau, tổng API | 51+ camera, nhãn trang sau |
| 271 | TCCAM_015 | RecoveryCase | CAM-LIST-25 | Sửa | Ngắt/nối với checkpoint và đối chiếu từng service sau Refresh | Camera thật, người ngắt/nối, SF_CAMERA_CHECKPOINTS |
| 272 | TCCAM_016 | SecurityPermissionCase | CAM-LIST-26 | Thêm | Operator xem, nút cấm, API sửa/dừng/xóa 403 | Admin, Operator, RTSP QA gán Pig Counting, API dừng dev |
| 273 | TCCAM_017 | SecurityPermissionCase | CAM-LIST-26 | Thêm | Pigpro thêm/sửa/điều khiển, xóa ẩn và 403 | Admin, Pigpro, RTSP QA gán Pig Counting |
| 274 | TCCAM_018 | HappyCase | CAM-ADD-01–05 | Thêm | Hộp mới, 5 bước, màu, khu vực và Edge chỉ đọc | 8 nhãn trường, phụ đề, danh sách khu vực |
| 275 | TCCAM_019 | NegativeCase | CAM-ADD-06 | Giữ sau đối chiếu | Bước 1 chặn mã trùng, cho phép tên trùng | Camera đã có, thông báo xác thực |
| 276 | TCCAM_020 | HappyCase | CAM-ADD-07 | Sửa | Quay lại giữ dữ liệu, Hủy xóa dữ liệu nháp | IP mẫu, nhãn nút trước |
| 277 | TCCAM_021 | HappyCase | CAM-ADD-08–11 | Sửa | Ba giao thức, cổng 554, mặc định và kênh NVR | Nhãn và placeholder luồng, nhãn IP/kênh NVR |
| 278 | TCCAM_022 | NegativeCase | CAM-ADD-10/11 | Sửa | IPv4 sai, trùng IP/cổng và trùng NVR/kênh | 3 chuỗi IPv4 sai, IP trùng, NVR/kênh trùng |
| 279 | TCCAM_023 | HappyCase | CAM-ADD-14–16 | Thêm | Basic Auth/No Auth, mặt nạ, hai kết quả đạt | RTSP QA chưa thêm, tài khoản và nhãn kết quả |
| 280 | TCCAM_024 | NegativeCase | CAM-ADD-16 | Thêm | Thông tin sai, IP trống, khung lỗi và khóa thêm | RTSP QA, nhãn năm ô pipeline |
| 281 | TCCAM_025 | HappyCase | CAM-ADD-17–18 | Thêm | Năm mô hình, chọn nhiều, xem trước pipeline | RTSP QA, nhãn tóm tắt, mẫu nhãn kiểm tra |
| 282 | TCCAM_026 | HappyCase | CAM-ADD-19–21 | Thêm | Tóm tắt chỉ đọc, che mật khẩu, hai nhãn đạt | RTSP QA, user trùng đã xác nhận, Edge/Pig Counting |
| 283 | TCCAM_027 | E2ECase | CAM-ADD-22 | Thêm | Khóa sau 0/1 kiểm tra, thêm và đồng bộ, dọn camera | Camera sửa Basic Auth gán Edge, nhãn EN |
| 284 | TCCAM_028 | HappyCase | CAM-EDIT-01–05 | Thêm | Hộp sửa, mã khóa, giá trị đã lưu, ô trống | Camera sửa và user QA, nhãn thành công/lỗi |
| 285 | TCCAM_029 | HappyCase | CAM-EDIT-08/09 | Thêm | Mật khẩu trống dùng tài khoản cũ, nhập sai báo đúng loại | Camera sửa riêng, cặp thông tin xác thực đúng |
| 286 | TCCAM_030 | E2ECase | CAM-EDIT-08/12 | Thêm | Giữ/đổi thông tin xác thực, API che, hoàn nguyên | Camera sửa chưa Face Monitoring, Wall, nhãn tóm tắt |
| 287 | TCCAM_031 | E2ECase | CAM-EDIT-10/12 | Thêm | Hủy, lưu tên và AI, đồng bộ Camera Wall, hoàn nguyên | Camera sửa, camera trùng, IP sai |
| 288 | TCCAM_032 | NegativeCase | CAM-EDIT-11 | Giữ sau đối chiếu | Tên trống và IP sai/trùng, đóng không lưu | Camera sửa riêng và IPv4 trống QA, Wall/Dashboard |
| 289 | TCCAM_033 | RecoveryCase | CAM-EDIT-15 | Thêm | IP trống Offline, IP gốc Online, ba trang và API | Camera chưa Edge với một AI |
| 290 | TCCAM_034 | EdgeCase | CAM-LIST-14/16/18 | Sửa | Chưa gán Edge, không có nút pipeline, có trong tổng | Giả lập Android, fixture Online |
| 291 | TCCAM_035 | HappyCase | CAM-LIST-28 | Sửa | Màn dọc/ngang Android, cuộn bảng và hộp | Giả lập iOS, fixture Online |
| 292 | TCCAM_036 | HappyCase | CAM-LIST-28 | Sửa | Màn dọc/ngang iOS, cuộn bảng và hộp | undefined |

## File đã thêm hoặc sửa

- `CameraManagementTest.kt` giữ 21 mã từ CAM22. Bổ sung đối chiếu camera chưa gán qua phân trang, đọc hết tập lọc, kiểm pipeline theo tên service, phân biệt nhãn trường kênh NVR với mẫu kênh trong bảng, rà dữ liệu nháp và thao tác cuộn trong khung.
- `CameraWizardTest.kt` gồm 018, 023–026, 028–030. Kiểm bước wizard, màu và nhãn, dữ liệu xác thực chỉ trong bộ nhớ, xác nhận chỉnh sửa và hoàn nguyên.
- `CameraLifecycleTest.kt` gồm 010, 013, 016–017, 027, 031, 033. Dùng Page Object quản lý, wizard, Wall và Dashboard. TCCAM_015 giữ `AppTest.verifyCameraRecovery` với checkpoint vật lý. TCCAM_033 dùng IP QA trống đã xác nhận và đồng hồ monotonic từ thao tác Lưu.
- `CameraFlowSupport.kt` là interface dùng lại cho TCWALL_015. `addFixture()` xác nhận origin QA, IP RTSP chưa đăng ký, sinh mã riêng. `withOwnedCamera(fixture) { createOwnedCamera(fixture, models) }` giữ quyền sở hữu đến hết kiểm và dọn theo ID/IP. `openAdd`, `enterBasic`, `checkSuccess` hỗ trợ ca cần đo từ lúc submit. TCCPB có thể lấy mã camera và khu vực từ fixture này, rồi phải xác nhận fixture ghi hình riêng theo `CameraRecordingSpec`. Không dùng ngày có bản ghi để suy ra cửa sổ lưu.
- `CameraManagementPage.kt` khóa thao tác trên hàng theo mã riêng, thêm selector service và đọc dialog/scroll. `CameraWizardPage.kt` hỗ trợ thêm và sửa, vẫn giữ các điểm vào wizard đã được nhóm khác dùng. `CameraListSpec.kt` chỉ đọc dữ liệu, `CameraApiClient.kt` gọi API. Các lệnh REST có chỉnh sửa dùng origin QA đã xác nhận với chuyển hướng bị tắt. `.env.example` liệt kê khóa cấu hình, để trống thông tin nhạy cảm.

## Lệnh kiểm và kết quả

```powershell
gradlew.bat :tests:compileTestKotlin --offline
gradlew.bat :tests:secretScan --offline
git diff --cached --check
```

Xác minh tĩnh từng hàm @Test, tag ID, scenario tag và tiền tố DisplayName. Có đủ 36/36 TC_ID, gồm 15 mã mới và 21 mã từ CAM22. Không thiếu, dư hoặc trùng mã. Cả 36 ca có trạng thái chưa chạy theo yêu cầu Rin. Cần đối chứng UI thật, API, Edge, tài khoản, phần cứng và điều kiện từng dòng khi có lịch chạy.

## Muốn reviewer soi kỹ

- Xác nhận thao tác hủy/hoàn nguyên chỉ đụng camera QA riêng. 013/016/017/027 dùng mã camera sở hữu riêng. 010 dùng hai service QA đã xác nhận. 030/031/033 yêu cầu camera chuyên dùng cho sửa. 030 lưu mật khẩu thử trên ứng dụng QA có chủ đích rồi khôi phục thông tin đúng, và tắt capture như các ca có dữ liệu xác thực.
- Đối chiếu điều kiện hai kiểm tra ở 027 gồm cả trạng thái chỉ một kiểm tra đạt. Rà các nhãn EN do dev cung cấp và đường dẫn request dừng/restart trong `.env.example`, không suy ra giá trị từ ghi chú cũ.
- Endpoint PUT camera theo tab 05 và đường dẫn tài nguyên camera. Dừng pipeline dùng mẫu endpoint dev xác nhận. Các mốc trên Wall, Dashboard và khi thay đổi IP cần dữ liệu live mới xác nhận được runtime.
