# TCDASH 001–041 · Khoảng thời gian và phục hồi

21/12/2026 · Đọc A152:I192 lúc khoảng 16:45 ICT trên Testcases. Review UI 03 DASH-HOME-11/14/18/19/22, 05 dòng 4, 06 dòng 184. Nhánh fix/dash21 từ 372be2f.

## Testcase và file

- DashboardApiClient, NetworkRecorder, DashboardTestSupport, DashboardEventsTest dùng range cho API có quyền, giữ ca 401. Response chỉ lưu 7d, 30d, 6m trên path Dashboard. Kiểm request UI theo lựa chọn ở 001, 013–015. Các ca lấy dữ liệu 7 ngày truyền 7d. Tách lịch PB-012 vì bộ lọc lưu theo người dùng.
- DashboardPage, DashboardOverviewTest, DashboardTrendTest dùng chung chartTooltip với LANG. 014 kiểm tám ô, sáu biểu đồ, giữ 30 ngày sau F5. 035 dùng SF_DASH_RETRY_EN đã xác nhận và kiểm GET mới, không tải document. 006 vẫn 5 giây.
- DashboardPigTest 027–028 cộng phiên đã lưu theo chiều và ngày kết thúc tại Việt Nam. DashboardAcceptanceTest bổ sung 029–031. Ghi nhận một phần và dừng ở bước còn thiếu bằng assumption. Chưa được tính Pass.

## Lệnh chạy

gradlew.bat --offline --max-workers=2 :tests:test --test-dry-run --tests "*dashboard.*" :tests:secretScan

Compile và dry-run thu 41 ca, đều skipped theo chế độ dry-run. Quét quy tắc code và file git với 0 khóa ở worktree sạch. Không chạy QA hay thao tác thiết bị.

## Còn thiếu

- 014 thiếu contract ngày tùy chọn 106 ngày (422), nhãn Today/Custom, chuẩn SF_DASH_CRITICAL_6M_EN và SF_DASH_30_DAYS_EN. 015 thiếu schema tổng từng mức theo tháng. Chưa xác minh vùng trống trước triển khai.
- TC 026 yêu cầu đường 6 tháng mặc định, 30 ngày, khác DASH-HOME-11 vùng theo lọc toàn trang và 001. Giữ TC 026 theo sheet, cần chốt lại trước chạy. Cần SF_DASH_OFFLINE_DATE dd/MM, SF_DASH_ONLINE_SECONDS theo camera cách bằng dấu phẩy, schema uptimePct và nhãn số camera từng offline. Chưa thực hiện lấy mẫu máy chủ.
- 027 cần lọc ngày Counting History, schema theo mốc và đủ phiên trong 200 bản ghi. 028 cần SF_DASH_PIG_NEXT_ID, SF_DASH_PIG_SAVED_FIELD và xác nhận pig-save qua SF_DASH_CHECKPOINTS. Dùng baseline ô theo 6 tháng trước khi lưu và kiểm riêng 7 ngày theo DASH-HOME-18.
- 029–031 cần SF_DASH_CHECKPOINTS. Dev xác nhận lần lượt vehicle-a-f, ppe-second-result, face-monitoring-and-faceid độc lập theo thời điểm ghi nhận. SF_DASH_BIO_LABELS là nhãn khử trùng đạt, không đạt, cách ly đạt, không đạt và SF_DASH_PPE_LABELS là đạt, không đạt theo thứ tự, phân cách bằng |. Còn thiếu kiểm chi tiết lượt trên cửa sổ thứ hai, nhật ký UI và API và schema Dashboard. Khi cách ly chưa có số phải chốt nguồn trước khi kiểm delta.
- 035 cần nhãn EN của nút và thông báo thực tế. Xác minh endpoint ngoài Dashboard nếu có. Chưa xác nhận triển khai CSF-122.

## Sau review 6eae65e

- 013–015, 026–028, 034, 036 khôi phục 7 ngày qua use kể cả khi thiếu fixture. Nếu cả kiểm tra và dọn dẹp lỗi, giữ exception ban đầu. 026 chờ trục 6 tháng.
- 029 thiếu một trong hai số cách ly thì báo Blocked. 030 kiểm màu chú thích PPE theo nhãn cấu hình. 035 G186 và I186 không chỉ định range ở nút Thử lại nên kiểm GET đúng path và 200, không áp đặt 7d.
