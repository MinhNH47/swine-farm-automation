# Review TCFMON_TC2138
Commit: b011f8ea (code 3a397a8a, nền ba17d1e) · Ngày: 27/12/2026 · Kết luận: **Cần sửa** (đang bổ sung)

Đọc diff và Testcases trước, đọc bàn giao sau. TC lấy từ `tc/TCFMON.md` bản 21:38 ngày 25/12, không đọc lại sheet. Chưa chạy ca nào trên web, chưa gửi request tới QA.

## Kết quả chạy

| Lệnh | Kết quả |
| --- | --- |
| `build -x test` | Đạt |
| Mọi lớp offline (33 lớp), `--rerun` | 207/207 Pass, 0 Skip |
| Dry-run `-PincludeTags=TCFMON` | 25 bài, 25 TC_ID, không trùng, khớp `tc/TCFMON.md` |
| Dry-run toàn dự án | 684 bài, 477 TC_ID, không trùng |
| `git diff --check` trên `ba17d1e..b011f8ea` | Đạt |
| `:tests:secretScan` | "Secret scan: đạt", 4 khóa |

Số liệu khớp bàn giao. Tên hàm, tag, mã trong DisplayName và Scenario Type của 25 ca khớp TC. Bản cũ của 018, 021, 024, 025 đã gỡ hết.

## Lỗi

"Đã dựng lại" là chạy với máy chủ giả trên máy, ở bản clone tạm. "Chỉ đọc code" là chưa dựng lại.

| Mã | Mức | Loại | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| --- | --- | --- | --- | --- | --- | --- |
| R1 | Trung bình | Dọn dữ liệu | `PipelineSupport.kt:96-99`, `170-179` | `openZone` chỉ chờ ảnh và tiêu đề, `drawAndSave` đọc số đỉnh đúng một lần. Web tải xong vùng đang lưu sau ảnh thì đỉnh vừa vẽ bị ghi đè hoặc bị vẽ chồng, số đỉnh sai và ca Fail. Phần trả vùng của 013 dùng chung hàm này | Đã dựng lại: máy chủ giả trả vùng sau 50 ms, ảnh hiện ngay. Bước 5 Fail "số đỉnh vừa vẽ, cần 4, đang có 3" | Chờ số đỉnh trong hộp khớp vùng của API rồi mới bấm Clear zone hoặc vẽ |
