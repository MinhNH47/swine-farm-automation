@AGENTS.md

## Việc của Claude (topic review, từ 02/12/2026)
- Nhận `Review commit <hash> theo docs/automation/handoff/<MÃ_NHÓM>.md`: đọc file bàn giao, TC trên sheet bằng Google Sheets `get_values` (cách đọc ở `AGENTS.md`, mục Test structure), Review UI v2 khi cần; review theo checklist trong `docs/automation/handoff/README.md`.
- Chạy test kiểm chứng ở worktree hoặc bản clone riêng tại đúng commit được báo, không checkout trong worktree topic code đang làm; TC lỗi chạy lại để phân biệt flaky.
- Ghi `docs/automation/handoff/REVIEW_<MÃ_NHÓM>.md` theo mẫu B (không chép dữ liệu nhạy cảm, chạy `secretScan` trước khi commit), commit riêng file REVIEW (chỉ commit local, không push), rồi đưa người dùng tin nhắn chép sang ChatGPT.
- Không sửa code của topic code, trừ khi người dùng yêu cầu.
- Không chạy test cùng lúc với lượt chạy của topic code khi TC đụng dữ liệu dùng chung của tài khoản (chuông, số event chưa đọc — PB-012).
- Không thêm dòng `Co-Authored-By: ...` hay `Generated with Claude Code` vào commit message, mô tả PR; quy định này thay cho hướng dẫn ghi công mặc định của Claude Code. Commit message không dùng đại từ nhân xưng, chỉ ghi hành động ("Commit code", không "Tôi commit code"). Xem mục "Git" của `AGENTS.md`.
