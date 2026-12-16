# Review Dashboard, Edge và Navigation ngày 16/12/2026

## Phạm vi
Testcases live A120:I122, A152:I192 và A298:I307. Đối chiếu mã theo nghiệp vụ. Worktree riêng SwineFarm-verify16 kiểm 56ebb01 rồi c7916e0. Bản gộp d32545a gồm phần sửa sau review.

## Kết quả chạy
Cả hai commit biên dịch và chạy Gradle :tests:test --test-dry-run --offline --max-workers=2, secretScan đạt 4 khóa. Bản gộp thu 239 mã mặc định, 241 khi gồm manual, không trùng. Không chạy app, không có số Pass hoặc Fail nghiệp vụ.

## Lỗi và phân loại TC
| Mức | Mã | Căn cứ | Kết quả rà |
|---|---|---|---|
| Cao | TCDASH_006 | DashboardOverviewTest.kt, hàm TCDASH_006 | 56ebb01 dừng cố định. 20d4933 thêm trao đổi thời điểm với người thao tác, so 2 ô, chú thích, API, hạn 5 giây và 2 phút. Cần camera cô lập. |
| Cao | TCDASH_014–015 | DashboardTrendTest.kt | Chưa có contract cho khoảng tùy chọn và số liệu theo tháng. Còn điểm dừng, không ghi Pass. |
| Cao | TCDASH_026–028 | DashboardOverviewTest.kt, DashboardPigTest.kt | Đã sửa mã, chưa thay toàn bộ kiểm tra biểu đồ tròn và 10 phiên cũ. Cần đồng bộ theo DASH-HOME-11/12 trước khi dùng kết quả. |
| Trung bình | TCDASH_034–036 | DashboardOverviewTest.kt | Bản gộp bổ sung ô thời gian, biểu đồ ngày/tháng, trạng thái lỗi và đổi lọc Operator. Chưa xác nhận được các trường null theo mốc trong API. |
| Cao | TCNAV_013, 015 | NavigationConfirmationTest.kt | Kiểm điều kiện trước xóa, phục hồi trong finally, kiểm trạng thái container trước/sau. Không chạy khi chưa có camera dùng một lần, body phục hồi và schema đã xác nhận. |
| Cao | TCEDG_006–010, 012–013, 015 | EdgeScenario.kt, EdgeOverviewTest.kt, EdgeServiceTest.kt | Dùng checkpoint mới cho từng lần, xác nhận môi trường riêng. Bản gộp thêm hiển thị trạng thái và đối chứng Docker. Chưa xác minh DOM, quyền và audit log thật. |

## Kết luận và việc tiếp theo
Cần sửa tiếp Dashboard theo các dòng trên. TCDASH_029–031 chưa có hàm riêng. Các ca có thao tác thiết bị chỉ được đánh giá qua code. Không coi dry-run hoặc tín hiệu người vận hành là bằng chứng assertion nghiệp vụ đã chạy.