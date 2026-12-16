# TCEDG và TCNAV — bổ sung các bước sau điểm dừng
Ngày 16/12/2026 · Sheet live lúc 16:36 giờ Việt Nam · nhánh fix/edge16 từ 92abcf9.

## Testcase
- Testcases!A120:I122 gồm TCNAV_013, 015. TCNAV_014 dùng mức sự kiện mặc định ở nhánh tích hợp.
- Testcases!A298:I307 gồm TCEDG_006–010, 012, 013, 015. Không đổi TCEDG_011, 014.

## File đã thêm hoặc sửa
- NavigationConfirmationTest, CameraManagementPage, CameraApiClient, CameraListSpec xử lý so số dòng và tạo lại camera khi đã xác nhận fixture dùng một lần. Phải có SF_NAV_DISPOSABLE_CAMERA_ID đúng mã camera, SF_NAV_RESTORE_PATH trong nhánh /api/cameras, SF_NAV_RESTORE_BODY là JSON không chứa mật khẩu với cameraId và name đúng fixture, SF_NAV_RESTORE_STATUS là 2xx được chốt. Chỉ dùng camera có thể xóa hẳn. Nếu API hỏng khi phục hồi phải phối hợp dev khôi phục.
- TCNAV_015, TCEDG_013 đọc trạng thái từ EdgeSystemSpec với SF_EDGE_RESTART_COUNT_FIELD, SF_EDGE_STATUS_FIELD, SF_EDGE_RUNNING_VALUE theo schema dev. Cần tên container trùng id trong services.
- EdgeOverviewTest, EdgeServiceTest, EdgeScenario, EdgeDevicesPage, EdgeServicesPage và ConfirmDialogPage bổ sung hành động và assertion trên UI. EdgeSystemApiClient và EdgeSystemSpec tách lời gọi và đọc dữ liệu.
- Chỉ bật trên môi trường test cô lập. SF_EDGE_ISOLATED_CASE phải đúng mã TC chạy riêng. SF_EDGE_CHECKPOINT_DIR là thư mục có sẵn. InstallationCheckpoints tạo thư mục riêng, ghi <nhãn>.ready. Người vận hành chỉ xác nhận sau khi đã thực hiện đúng yêu cầu bằng <nhãn>.confirmed chứa thời điểm ISO UTC mới. Khi lỗi giữa chừng, người vận hành cần trả fixture về trạng thái ban đầu.
- TCEDG_006 dùng PPE_STOPPED rồi PPE_RUNNING. 007 dùng DF_ROOT_85 sau khi dev đối chiếu df và RESTORED. 008 dùng RAM_89, RAM_90, GPU_84, GPU_85, RESTORED. Khai báo nhãn chính xác qua SF_EDGE_DISK_WARNING_EN, SF_EDGE_RAM_WARNING_EN, SF_EDGE_GPU_WARNING_EN. SF_EDGE_WARNINGS_PATH là đường dẫn trường mảng chuỗi cảnh báo, SF_EDGE_RAM_PERCENT_PATH là trường số, phân tách bằng dấu chấm.
- 009, 012, 013 dùng PPE_STOPPED với giờ dừng thực tế. 012 dùng thêm PPE_STARTED. Dev cấp SF_EDGE_START_EN, SF_EDGE_STOPPED_EN, SF_EDGE_RESTARTING_EN, SF_EDGE_ONE_STOPPED_EN, SF_EDGE_VIEW_LOGS_EN và SF_EDGE_PPE_EXIT_CODE. Cần kiểm DOM của trạng thái chưa quan sát được.
- 010, 015 chỉ gửi yêu cầu sau khi người vận hành xác nhận PPE_PERMISSION_TEST_AUTHORIZED hoặc PPE_RESTART_AUTHORIZED trên Edge cô lập. Cần SF_EDGE_PPE_RESTART_PATH, SF_EDGE_CONFIRM_FIELD, SF_EDGE_WRONG_NAME_STATUS đã được dev xác nhận. Chỉ hỗ trợ POST dưới services của ai_camera_ppe với trường xác nhận dạng chuỗi. Không bật nếu hợp đồng khác. 015 dùng StartedAt từ API, cần bổ sung đối chứng Docker và người vận hành xác nhận AUDIT_PPE_VERIFIED sau khi kiểm đúng tài khoản, thời điểm, container, hành động, kết quả và không có log thành công cho tên sai.

## Lệnh chạy
gradlew.bat :tests:test --test-dry-run --max-workers=2 --offline -PincludeTags=TCEDG,TCNAV
gradlew.bat :tests:secretScan --max-workers=2 --offline

## Kết quả topic code chạy
Không chạy ứng dụng. Không có kết quả Pass nghiệp vụ.

## Muốn reviewer soi kỹ
Cần kiểm lại hợp đồng dev, checkpoint và độ trễ. 012 còn thiếu chấm màu, viền, spinner. 015 còn phần kiểm audit thủ công. Không dùng các nhãn giả định để thay kết quả thực tế.

Dry-run biên dịch thành công, secretScan đạt với 4 khóa. Chưa kiểm hành vi trên máy chủ.

## Sau khi gộp
TCEDG_012 bổ sung chấm đỏ, icon xoay, viền, trạng thái nút Restart và View logs. TCEDG_015 yêu cầu đối chứng docker inspect PPE qua cùng alias SSH và đối chiếu hostname trước khi restart. Bước 9 vẫn cần người vận hành kiểm audit log. Chỉ dry-run.