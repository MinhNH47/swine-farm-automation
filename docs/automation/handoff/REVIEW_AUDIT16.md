# Review AUDIT16

Kết luận mới nhất: **Đạt** trong phạm vi sửa R1–R4 trên `20d4933`. Chi tiết ở cuối.

## Lượt 1

Commit: 869cda4668766014408f575d64fb8e1b6c83d835 · 16/12/2026 · Kết luận: Cần sửa

## Kết quả chạy

Đọc độc lập Testcases A40:I107, A127:I151, A193:I226 và Review UI 02, 03, 06. Kiểm diff trên worktree detached. Chạy `:tests:test --test-dry-run --offline --max-workers=2 -PincludeTags=TCLOG,TCEVT,TCLANG,TCUXUI,manual`. Biên dịch và secretScan đạt, diff --check sạch. Không gọi ứng dụng hoặc API. SKIPPED là trạng thái mô phỏng.

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
|---|---|---|---|---|
| TCLOG_001–032 | 32 mã | — | — | Gồm 018, 019 manual và 032 partial |
| TCEVT_001–033 | 33 mã | — | — | 018 dùng Extreme, POST Medium. 022 đối chiếu nhãn Medium, vẫn đọc warningEvents đúng I214. |
| TCUXUI_001–035 | 35 mã | — | — | Palette và chuông dùng Medium, Low theo GEN-07.17/18 |
| TCLANG_001–024 | 24 mã | — | — | 023, 024 kiểm sáu nhãn, tiêu đề Live |

## Lỗi

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện qua mã | Đề xuất sửa |
|---|---|---|---|---|---|---|
| R1 | Trung bình | Luồng | LoginSessionTest.kt:618 | Nếu TTL lẻ, lần đầu bấm lại Dashboard | T=5 phút theo F58, minute=1 cho false | Chuyển Events ở phút lẻ, về Dashboard ở phút chẵn rồi bảo đảm kết thúc ở Events trước T−30 giây |
| R2 | Cao | Logic | LoginSessionTest.kt:607,611,629 | Chỉ gắn recorder cho A trong khi I58 bước 7 yêu cầu cả hai tab không có hộp Basic | B có challenge khi được đưa lên trước, A không có | Ghi nhận riêng cờ Basic ở B trước khi điều hướng rồi kiểm cả hai |
| R3 | Trung bình | Logic | LoginSessionTest.kt:781–784 | Trong 30 phút hoạt động chỉ kiểm đường dẫn giữa các lần bấm | Thông báo hết phiên xuất hiện rồi mất giữa hai phút, URL không đổi | Quan sát cả thông báo khi chờ mốc chưa hết hạn |
| R4 | Trung bình | Logic | LoginSessionTest.kt:712, SessionResponseSpec.kt:18–20 | Kiểm âm tính bằng parser số có thể bỏ lọt count là chuỗi | 401 kèm count dạng chuỗi số | Kiểm riêng sự hiện diện giá trị count khi phiên bị thu hồi |

## Phân loại TC lỗi

| TC_ID | Topic code phân loại | Review | Lý do |
|---|---|---|---|
| TCLOG_018, 019, 022 | Chưa chạy | Lỗi test | R1–R4, chưa có bằng chứng lỗi sản phẩm |
| TCLOG_031, 032 | 031 tự động, 032 partial | Xác nhận phạm vi | 031 nhập khoảng trắng rồi kiểm POST, token và logout. 032 chỉ kiểm autocomplete, Chrome Password Manager vẫn cần kiểm tay. |

## Đề xuất thêm vào PLAYBOOK

Phân biệt kiểm kiểu dữ liệu thành công với kiểm không lộ dữ liệu khi thất bại. Theo dõi từng tab trong kịch bản đa tab.

## Việc tiếp theo cho ChatGPT

Xử lý R1–R4 rồi review hash mới. Giữ công việc thủ công ở TCLOG_019 bước 12 và TCLOG_032. Chưa kết luận Pass nghiệp vụ.

## Lượt 2 · Đạt

Commit: 20d4933dfcbecd8cd49d35f9f68750723d4467c5 · 16/12/2026 · Phạm vi R1–R4

| Mã | Kết quả đối chiếu lại |
|---|---|
| R1 | LoginSessionTest.kt:616–620 chuyển sang Events ở phút lẻ, Dashboard ở phút chẵn. TTL lẻ có thêm lượt về Events trước mốc T−30 giây. |
| R2 | LoginSessionTest.kt:630–631 kiểm cờ Basic toàn phiên và riêng tab A. DriverManager.kt:192–199 gắn bộ ghi chung vào từng tab của context, bao gồm tab B. |
| R3 | LoginSessionTest.kt:783–788 kiểm cả đường dẫn và thông báo hết phiên khi chờ mốc chưa hết hạn. |
| R4 | LoginSessionTest.kt:714 và SessionResponseSpec.kt:22–23 loại mọi count khác null, gồm cả chuỗi số, khi kiểm token đã thu hồi. |

Chạy lại trên worktree detached đúng 20d4933 với bộ lọc và lệnh lượt 1. Gradle build thành công, dry-run thu đủ 124 mã, quét tự động và `:tests:secretScan` riêng đều đạt với 4 khóa. Không chạy app. Kết luận này chỉ áp dụng cho bốn lỗi code, chưa xác nhận nghiệp vụ trên môi trường QA. Vẫn cần dev trả TTL và kiểm tay Chrome Password Manager.
