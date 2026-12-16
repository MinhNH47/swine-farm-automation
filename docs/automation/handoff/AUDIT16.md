# AUDIT16 — đăng nhập, sự kiện, ngôn ngữ và chuông
16/12/2026 · Testcases live A29:I328, đối chiếu lại trước sửa. Mốc 92abcf9.
## Testcase
TCLOG_018–019, 022, 031–032. 031 cũ chuyển thành 032, thêm 031 trim theo sheet. Giữ manual 018–019. 032 partial chỉ kiểm autocomplete. Không ghi kết quả tự động cho 032 nếu chưa kiểm trình quản lý mật khẩu Chrome.
TCEVT_001–005, 007–014, 016, 018–022, 030, 032–033 và các ca dùng fixture. TCUXUI chuông và palette, TCNAV fixture, TCLANG_002, 013, 015–016, 023–024. GEN-07.17/18 đổi Medium và Low. Giữ khóa JSON warningEvents theo TCEVT_022.
## File đã thêm hoặc sửa
NetworkRecorder chỉ giữ số 401 và cờ Basic, LoginPage chuyển tab, LayoutPage cuộn tới tiêu đề, TestDataFactory và test trong login, events, uxui, lang.
## Lệnh chạy
Gradle :tests:test --test-dry-run --offline. Không chạy app, không kết luận Pass.
## Kết quả topic code chạy
Biên dịch đạt, dry-run thu 237 TC, loại hai ca manual. Cần dev xác nhận TTL và trả cấu hình (019 bước 12). Chưa kiểm hộp thoại Chrome native. TCNAV_006 yêu cầu / sau F5, TCLOG_019 yêu cầu /events khi chuyển tab. Không tự sửa Testcases.
## Muốn reviewer soi kỹ
Kiểm việc đổi token, thu hồi phiên, mốc thời gian, nhãn và dữ liệu dùng chung. Chưa thực thi trên môi trường QA. Các ca có số mục sidebar khác quyết định mới vẫn cần đồng bộ sheet.
## Đã xử lý review
R1–R4 của 8be79fd. Đổi trang lần đầu sang Events và kết thúc tại Events trước T trừ 30 giây. Kiểm Basic toàn phiên qua DriverManager và riêng tab A qua observeCurrentTab. Kiểm thông báo hết phiên giữa các lần chuyển. Loại count khác null kể cả dạng chữ khi nhận 401.