# Kết quả chạy TCUXUI – Nhóm 1 (TCUXUI_001–012)

- Web: http://192.168.88.234:3000 · Chrome, viewport 1440×900
- Code: sau commit cca0661 (dọn code thừa, che mật khẩu trong trace)
- Lệnh: `gradlew.bat :tests:test --tests "*LayoutUxUiTest*" -PincludeTags=TCUXUI`
- Tổng lần chạy đầy đủ: 7 Pass · 4 Fail · 1 Skip. Sau khi sửa TCUXUI_004: 8 Pass · 3 Fail · 1 Skip.

| TC_ID | Kết quả | Lỗi rút gọn | Loại |
|---|---|---|---|
| TCUXUI_001 | Pass | | |
| TCUXUI_002 | Fail | Bước 4: header cao 61 px, Expected 64 px (bước 5–10 chưa chạy tới) | Lỗi sản phẩm (giống 30/11) |
| TCUXUI_003 | Pass | | |
| TCUXUI_004 | Fail → Pass | Bước 5: nền nút VI đọc ra #175BF9 a=45 (đang chuyển màu). Sửa `NavBarPage.switchLanguage` chờ nền hết trong suốt (PB-009); chạy lại TCUXUI_003–005 hai lần: pass 2/2 | Lỗi chờ của test, đã sửa |
| TCUXUI_005 | Pass | | |
| TCUXUI_006 | Pass | | |
| TCUXUI_007 | Pass | | |
| TCUXUI_008 | Pass | | |
| TCUXUI_009 | Skip | Gắn tag `manual` (Pre-condition cần dev tạm dừng pipeline AI) | |
| TCUXUI_010 | Fail | Bước 3: thẻ tài khoản hiện "Admin User" / "Biosecurity Officer", Expected "Hoàng Thu Hà" / "Farm Manager" (bước 4–7 chưa chạy tới) | Lỗi dữ liệu tài khoản Farm Manager hoặc sản phẩm (giống 30/11) |
| TCUXUI_011 | Pass | | |
| TCUXUI_012 | Fail | Bước 5: sau F5 sidebar vẫn thu gọn (64 px), Expected mở rộng 256 px (bước 6–10 chưa chạy tới) | Lỗi sản phẩm (giống 30/11) |

Trace của 4 TC lỗi (`reports/traces/`) đã che mật khẩu: 5 chỗ che mỗi file, quét lại không còn giá trị `*_PASS` nào.
