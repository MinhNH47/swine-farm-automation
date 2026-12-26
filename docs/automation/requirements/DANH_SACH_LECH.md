# Danh sách lệch giữa web và Testcases

Expected giữ theo Testcases, không sửa theo mã nguồn. Mã nguồn tra tại develop `4eeedc1` (25/12/2026 10:47), chưa xác minh web test đang chạy đúng bản này.

| Mã | TC_ID | Testcases, SRS 1.0 | Web hoặc mã nguồn | Trạng thái |
|---|---|---|---|---|
| L01 | TCLOG_006–009 | Không có khóa tài khoản, kể cả tạm khóa khi nhập sai nhiều lần | Thiết kế cũ (LOG-LOGIN-17, TaskHub CSF-20, CSF-72) ghi khóa 15 phút sau 5 lần sai. Lần tra `4eeedc1` thấy đăng nhập sai trả 401 và tài khoản không Active trả 403, không ghi nhận về bộ đếm số lần sai | Chưa xác nhận. Cần tra riêng phần đếm số lần sai trong `backend/app/api/v1/auth.py` |
| L02 | TCLOG_027–030 và các TC lấy token System Admin | System Admin đăng nhập bằng mật khẩu và mã MFA | Chưa có MFA ở backend và frontend, `POST /api/auth/login` trả token ngay | Lệch theo mã nguồn. Token tạm lấy qua `AuthApiClient.loginSystemAdmin` |
| L03 | TCLOG_010, 033; TCUXUI_025; TCUSER_006, 016, 018, 020, 021 | Đăng nhập lần đầu phải đổi mật khẩu khởi tạo | Chưa có cột, cờ, màn hình hay endpoint | Lệch theo mã nguồn |
| L04 | TCLOG_034 | Người dùng tự đổi mật khẩu ở thẻ tài khoản, phiên cũ hết hiệu lực | Có `POST /api/auth/change-password`, chưa có giao diện. Token cũ vẫn dùng được tới khi hết hạn | Lệch theo mã nguồn |
| L05 | TCUSER_020 | Cấp trên đổi mật khẩu thì phiên đang mở nhận 401 | Kiểm phiên không xét việc đổi mật khẩu, token cũ vẫn dùng được | Lệch theo mã nguồn |
