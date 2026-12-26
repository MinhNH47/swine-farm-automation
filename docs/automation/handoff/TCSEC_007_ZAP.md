# TCSEC_007 — Hướng dẫn quét ZAP và biên bản mẫu
24/12/2026 · Dòng sheet 574 · Chưa viết automation, chờ Q66. Tài liệu này soạn theo phương án A (chạy tay có lịch). Chưa chạy lần nào, lệnh chưa được thử.

## Điều kiện
- Có lịch chạy theo Q51 và Rin đồng ý. Chỉ quét đúng origin QA, không quét máy khác.
- Chỉ dùng spider và passive scan. Không chạy active scan, fuzzer hay forced browse.
- Dùng tài khoản System Admin thử riêng để đi đủ 12 mục. Báo người đang dùng QA trước khi quét.
- File context, session và báo cáo để trong thư mục ngoài git. Các file này có thể chứa địa chỉ nội bộ và token.

## Các bước với ZAP Desktop
1. Chọn **Protected Mode**. Tạo context chỉ gồm origin QA, đưa vào scope.
2. Loại khỏi context đường dẫn đăng xuất và đường dẫn tải file lớn. Tắt AJAX Spider, vì nó tự bấm nút nên có thể gửi request ghi. Trong tùy chọn của Spider thường, tắt gửi form và gửi form bằng POST (tài liệu ZAP ghi mặc định bật, xác nhận lại trên bản sẽ dùng).
3. Mở trình duyệt từ ZAP (Manual Explore), tự đăng nhập. Không lưu mật khẩu vào file context.
4. Mở lần lượt 12 mục trên sidebar, chờ trang tải xong. Không bấm nút thêm, sửa, xóa, dừng, chạy.
5. Chạy Spider thường trên context, rồi chờ hàng đợi passive scan về 0.
6. Đối chiếu Sites tree với danh sách 12 route bên dưới. Thiếu route hoặc trang trả về /login thì lượt quét không hợp lệ.
7. Xuất báo cáo HTML. Che token, cookie, địa chỉ nội bộ trước khi gửi.
8. Đăng xuất tài khoản thử, xóa session của ZAP.

Script `zap-baseline.py` chỉ thấy phần trước đăng nhập nếu không cấu hình xác thực. Web giữ token trong Local Storage nên kết quả của script không thay được bước 3–6.

## Biên bản mẫu

| Mục | Ghi nhận |
|---|---|
| Ngày, giờ bắt đầu và kết thúc (ICT) | |
| Người chạy | |
| Phiên bản ZAP và bộ luật passive | |
| Bản web (commit hoặc ngày deploy) | |
| Nhóm quyền của tài khoản quét | |
| Chế độ (Protected), active scan đã tắt | |
| Số URL đã quét | |
| Nơi lưu báo cáo HTML (ngoài git) | |

| # | Route | Đã quét khi đăng nhập (Có / Không) | Ghi chú |
|---:|---|---|---|
| 1 | Dashboard | | |
| 2 | AI Events | | |
| 3 | Camera Wall | | |
| 4 | Camera Playback | | |
| 5 | Camera Management | | |
| 6 | Edge Devices | | |
| 7 | User Management | | |
| 8 | FaceID Access Control | | |
| 9 | Face Monitoring | | |
| 10 | Vehicle Access Control | | |
| 11 | Pig Counting | | |
| 12 | PPE Compliance | | |

| Mức | Số cảnh báo | Tên cảnh báo | Xử lý hoặc mã bug |
|---|---:|---|---|
| High | | | |
| Medium | | | |
| Low | | | |
| Informational | | | |

**Kết luận:** Pass khi đủ 12 route đã đăng nhập, không có cảnh báo High và có báo cáo HTML. Có cảnh báo High là Fail. Thiếu route là Blocked, chạy lại. Kết quả ca này chưa đủ để đóng UAT (Q50).
