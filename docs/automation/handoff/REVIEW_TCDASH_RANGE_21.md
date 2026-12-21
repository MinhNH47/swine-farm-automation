# Review TCDASH_RANGE_21
Commit 6eae65e · 21/12/2026 · Cần sửa R1, R2.

## Kết quả chạy
| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCDASH_001–041 | Dry-run | — | — | Gradle offline theo bàn giao, XML 41 ca bỏ qua thực thi, build và secretScan đạt với 4 khóa. |

Đối chiếu A152:I192, đặc biệt I165, I177:I182 và I186. NetworkRecorder chỉ lưu giá trị range hợp lệ 7d, 30d, 6m của Dashboard, giữ path cho caller cũ. 014 tách các ô cố định và theo khoảng, 035 clearNetwork trước retry, kiểm GET 200 và không tải document. 027–028 tính theo ngày kết thúc tại Việt Nam. 029–031 kiểm delta bằng checkpoint và chưa đi hết bước, có tag partial và dừng bằng assumption. Không tính Pass nghiệp vụ.

## Lỗi
| Mã | Mức | Loại | File | Mô tả | Tái hiện | Đề xuất |
|---|---|---|---|---|---|---|
| R1 | Trung bình | Luồng | DashboardOverviewTest.kt:236, DashboardTrendTest.kt:95, DashboardPigTest.kt:159 | Bộ lọc có thể còn 30 ngày hoặc 6 tháng khi bị chặn | 026 chọn 30 ngày rồi thiếu fixture hoặc 014/028 thiếu cấu hình sau 6 tháng | Phục hồi 7 ngày trong finally |
| R2 | Trung bình | Luồng | DashboardOverviewTest.kt:216 | 026 đọc nhãn trục ngay sau tiêu đề | Biểu đồ tải chậm sau đăng nhập | Chờ đúng trục |

## Phân loại TC lỗi
R1 và R2 là rủi ro logic test trên code. Chưa xác nhận lỗi sản phẩm.

## Đề xuất thêm vào PLAYBOOK
Khi bộ lọc được lưu, bảo đảm hoàn tác ở cả nhánh bị chặn.

## Việc tiếp theo cho ChatGPT
Chốt cách hiển thị 026 so với DASH-HOME-11, contract 106 ngày và schema theo thời gian. Xác minh checkpoint, lịch QA và nhãn EN trước khi chạy. Không coi 014–015, 026–031 là hoàn tất nghiệp vụ.

## Review lần 2
Commit e7ca487 · 21/12/2026 · Đạt về code trong phạm vi thay đổi, giữ giới hạn partial như bàn giao.

- R1 đã sửa. restoreWeekAfter dùng AutoCloseable.use để chạy cả khi assumption dừng TC. Khi cần trả về 7 ngày, kiểm GET range=7d và bộ lọc. 027 kết thúc phạm vi phục hồi trước khi sang Counting History.
- R2 đã sửa. 026 chờ đủ trục sáu tháng trước khi đọc biểu đồ. Cần chốt yêu cầu mặc định mốc tháng hay ngày trước khi chạy.
- 029 xét cả hai ô cách ly trống, 030 bổ sung kiểm màu đạt và không đạt. Vẫn còn bước cần fixture và API.
- Chạy lại offline theo bàn giao, compile thành công, XML 41 ca dry-run, secretScan đạt với 4 khóa và git diff --check sạch. Chưa chạy QA hoặc thao tác thiết bị.
