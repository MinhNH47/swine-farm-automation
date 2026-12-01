# Kết quả chạy TCUXUI – Nhóm 1 (TCUXUI_001–012)

- Web: http://192.168.88.234:3000 · Chrome, viewport 1440×900, `SF_HEADLESS=false`
- Lệnh: `gradlew.bat :tests:test --tests "*LayoutUxUiTest*" -PincludeTags=TCUXUI_001,…,TCUXUI_012 -PSF_HEADLESS=false`
- Lần chạy giữ lại: lần 5 (30/11/2026 17:28). Tổng: 8 Pass · 3 Fail · 1 Skip

| TC_ID | Kết quả | Lỗi rút gọn |
|---|---|---|
| TCUXUI_001 | Pass | |
| TCUXUI_002 | Fail | Bước 4: header cao 61 px, Expected 64 px (bước 5–10 chưa chạy tới) |
| TCUXUI_003 | Pass | |
| TCUXUI_004 | Pass | |
| TCUXUI_005 | Pass | |
| TCUXUI_006 | Pass | |
| TCUXUI_007 | Pass | |
| TCUXUI_008 | Pass | Đường dẫn "Edge Devices": /edge-devices |
| TCUXUI_009 | Skip | Gắn tag `manual` (Pre-condition cần dev tạm dừng pipeline AI); thiếu `SF_CAMERA_ID` |
| TCUXUI_010 | Fail | Bước 3: thẻ tài khoản hiện "Admin User" / "Biosecurity Officer", Expected "Hoàng Thu Hà" / "Farm Manager" (bước 4–7 chưa chạy tới) |
| TCUXUI_011 | Pass | |
| TCUXUI_012 | Fail | Bước 5: sau F5 sidebar vẫn thu gọn (64 px), Expected mở rộng 256 px (bước 6–10 chưa chạy tới) |

## Các lần chạy trước

| Lần | Pass | Fail | Nguyên nhân chính |
|---|---|---|---|
| 1 | 0 | 11 | L-LOC: regex locator dùng `Pattern.quote` (`\Q…\E`) không khớp ở JavaScript; L-WAIT: kiểm chuông ngay khi URL đổi |
| 2 | 0 | 11 | L-HARNESS: `CssColor.of` nhận sai tham số trong `evaluate` |
| 3 | 4 | 7 | L-HARNESS: hàm `isGray` của test quá chặt với màu slate; L-WAIT: đọc màu mục menu khi đang chuyển màu |
| 4 | 7 | 4 | L-WAIT (TCUXUI_008) |
| 5 | 8 | 3 | Còn lại lỗi sản phẩm / dữ liệu |
