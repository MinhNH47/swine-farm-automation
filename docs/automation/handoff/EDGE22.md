# EDGE22 · TCEDG_001–025

22/12/2026 · Testcases live A293:I317 đọc lại 14 giờ 26 ICT, sau SRS CPF-SRS v0.1 dòng 188 tab 06 · fix/edge22 từ d8e39fe

## Testcase

O, S, R, M lần lượt là EdgeOverviewTest.kt, EdgeServiceTest.kt, EdgeResourceTest.kt và EdgeMobileTest.kt. Tiền tố Req O, S, R tương ứng EDG-OVERVIEW, EDG-SERVICE, EDG-RESOURCE. Nguồn phụ gồm Review UI v2 01, 02, 03, 04 dòng 49–50, 05 dòng 30–34, 06 dòng 181, 07. Bảng ghi kết luận đọc code, không phải kết quả chạy web.

| TC_ID | Dòng | File và dòng | Req | Đối chiếu |
|---|---|---|---|---|
| TCEDG_001 | 293 | O:30 | O01–03|Sửa tiêu đề EN, nhãn Refresh và link cuối, giữ mốc 10 giây và bố cục. |
| TCEDG_002 | 294 | O:60 | O01–03|Sửa tiêu đề VI, vị trí, nhãn Làm mới và link theo ngôn ngữ, giữ kiểm màu. |
| TCEDG_003 | 295 | O:107 | O03/14|Giữ kiểm GET và giờ từng tab qua refreshTab, cần quan sát chu kỳ tự làm mới. |
| TCEDG_004 | 296 | O:128 | O06/13|Giữ 7 trường, cần mẫu EdgeReference từ đúng máy. |
| TCEDG_005 | 297 | O:168 | O07/13|Giữ đối chiếu docker, CPU, RAM, GPU, df và 2 lần tải lại. |
| TCEDG_006 | 298 | O:214 | O08–09|Giữ kiểm ngưỡng và điều hướng, cần dev dừng rồi phục hồi PPE. |
| TCEDG_007 | 299 | O:243 | O04–05|Giữ kiểm biên ổ triển khai, cần fixture dung lượng 85%. |
| TCEDG_008 | 300 | O:278 | O04–05|Giữ biên RAM và GPU, cần mẫu và schema API. |
| TCEDG_009 | 301 | O:328 | O10–12|Giữ kiểm giờ dừng, nhật ký và hộp xác nhận PPE trên Edge cô lập. |
| TCEDG_010 | 302 | S:27 | O15/S17/R09 | Farm Manager, Pigpro và Operator không thấy menu, không xem dữ liệu bằng URL trực tiếp. Kiểm 403 Overview, restart và logs cho cả ba nhóm, không có dòng log. Giữ checkpoint PPE và so StartedAt. |
| TCEDG_011 | 303 | S:79 | S01–04|Giữ bảng 13 dịch vụ và 3 nhóm, đối chiếu mã và port API. |
| TCEDG_012 | 304 | S:123 | S05–07|Giữ đối chiếu FaceID qua mẫu inspect/stats, cần checkpoint PPE. |
| TCEDG_013 | 305 | S:192 | S08/12|Giữ kiểm tự tải và trạng thái API, cần trường RestartCount và trạng thái do dev xác nhận. |
| TCEDG_014 | 306 | S:234 | S09–11|Tái dùng kiểm khung đỏ. Cần SSH đối chiếu StartedAt trước và sau Cancel, Escape. |
| TCEDG_015 | 307 | S:282 | S09–12|Bổ sung khung vàng và nút mờ trước nhập. Cần xác nhận cô lập, Docker và kiểm audit qua checkpoint. |
| TCEDG_016 | 308 | S:348 | S13–16|Giữ kiểm drawer FaceID và định dạng log. Cần có dữ liệu log. |
| TCEDG_017 | 309 | S:372 | S15–16|Giữ kiểm che ở UI, download và API, thiếu mẫu camera thì Blocked. |
| TCEDG_018 | 310 | R:22 | R01–08 | Giữ bố cục, màu, vắng nút xuất. Sửa RAID từ 72 giờ thành 30 ngày, loại chữ backup. |
| TCEDG_019 | 311 | R:81 | R06/08|Giữ sai số lệnh máy và cửa sổ 1 giờ. Cần mẫu đủ và timestamp. |
| TCEDG_020 | 312 | M:23 | O17/S18|Giữ checkMobile dọc ngang Android, đóng hộp bằng Cancel. |
| TCEDG_021 | 313 | M:30 | O17/S18|Giữ checkMobile dọc ngang iOS. Chưa chạy thiết bị. |
| TCEDG_022 | 314 | S:425 | S09–11|Thêm kiểm 8 dịch vụ bằng Cancel, so runtime cả 13. Thiếu mô tả IMPACT chặn kết luận sau bước 11. |
| TCEDG_023 | 315 | O:459 | O16|Thêm chờ 8 giây cho riêng GET Overview sau F5, kiểm skeleton, chữ ẩn, phụ đề và 200. |
| TCEDG_024 | 316 | O:491 | O16|Thêm chặn GET, giữ snapshot, retry, tự phục hồi, xóa Session Storage, thử lại khi không có dữ liệu. |
| TCEDG_025 | 317 | O:526 | O16|Thêm checkpoint 500, 403, bình thường và phiên sai 401. Đăng nhập trên form vừa chuyển về. |

## File và fixture

- EdgeDevicesPage.kt đọc trạng thái màn hình, chặn GET hoặc giữ request chờ 8 giây bằng Playwright, gỡ route trong finally. 023 giả lập độ trễ cho đúng endpoint thay cho toàn bộ trình duyệt. Cần kiểm selector skeleton và hộp lỗi trên QA.
- EdgeSystemSpec.kt lấy nội dung lỗi 500 từ detail, message hoặc text. EdgeOverviewTest.kt dùng checkpoint OVERVIEW_500, OVERVIEW_403 và OVERVIEW_NORMAL trên SF_EDGE_ISOLATED_CASE đúng mã, SF_EDGE_CHECKPOINT_DIR riêng. 025 cần dev phục hồi API kể cả khi assertion lỗi.
- EdgeServiceTest.kt dùng SF_EDGE_IMPACT_<MÃ_CONTAINER_VIẾT_HOA> cho từng dịch vụ đỏ, phân cách từng dòng bằng dấu |. SF_EDGE_RESTART_COUNT_FIELD, SF_EDGE_STATUS_FIELD và SF_EDGE_RUNNING_VALUE theo schema đã xác nhận.
- EdgeScenario mở Edge Devices theo tên qua navBar. NAV-SHELL-05/11/20 giữ 12 mục System Admin gồm 7 + 5. Số 13 chỉ đếm container, không dùng làm tổng menu. Giữ tắt artifact cho Edge và tách lịch PB-012.

## Kiểm chứng

gradlew.bat --offline --max-workers=2 :tests:test --test-dry-run --tests "*tests.edge.*" :tests:secretScan

Compile và dry-run thu 25 TC, 25 skipped theo chế độ dry-run. Secret scan đạt. Chưa chạy web, SSH hay thao tác máy. Chưa xác nhận tốc độ, màu, nội dung động hoặc điều kiện fixture thật.

## Cần review

Kiểm kết quả 022 khi thiếu câu chữ, đường về khi phiên sai 025, giới hạn 5 và 10 giây của 024, gỡ route và bảo vệ dữ liệu lỗi.

## Sau SRS 22/12/2026

Đọc lại 25 ca A293:I317 và các mục EDG-OVERVIEW-05/15, EDG-SERVICE-17, EDG-RESOURCE-05/08/09. EdgeScenario.openOverview chỉ dành cho System Admin. TCEDG_010 dùng ba tài khoản tách biệt, yêu cầu phiên còn hiệu lực và sidebar hoặc phản hồi từ chối sau điều hướng. EdgeSystemSpec kiểm body lỗi không có dữ liệu logs. Không giả định chính xác nội dung thông báo 403. Cần xác minh trên QA khi dev xác nhận đủ tài khoản và checkpoint. Chưa chạy web hoặc restart. TCEDG_018 kiểm mô tả EN có thời hạn 30 ngày thay cho 72 giờ. Chưa kiểm ngưỡng P95 bằng tải thực vì TCEDG_006–008 kiểm ngưỡng UI.
