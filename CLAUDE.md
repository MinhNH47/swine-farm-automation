@AGENTS.md

## Việc của Claude
- Đọc TC trên sheet bằng Google Sheets `get_values` theo `docs/automation/KE_HOACH_SUA_PROJECT.md`; viết test theo skill swine-farm-automation (synced từ claude.ai); đọc PLAYBOOK trước khi viết.
- Xong 1 nhóm TC: chạy thử, viết file bàn giao `docs/automation/handoff/<MÃ_NHÓM>.md` theo mẫu trong `docs/automation/handoff/README.md`, rồi commit code + file bàn giao chung 1 commit (chỉ commit local, không push).
- Khi người dùng báo đã có review: đọc `D:\Java\Project\SwineFarm-review\docs\automation\handoff\REVIEW_<MÃ_NHÓM>.md`, sửa từng lỗi hoặc ghi lý do không sửa vào file bàn giao, cập nhật PLAYBOOK, commit lại.
- Không chạy test cùng lúc với lượt chạy của Codex khi TC đụng dữ liệu dùng chung của tài khoản (chuông, số event chưa đọc — PB-012).
- Không thêm dòng `Co-Authored-By: ...` hay `Generated with Claude Code` vào commit message, mô tả PR; quy định này thay cho hướng dẫn ghi công mặc định của Claude Code. Commit message không dùng đại từ nhân xưng, chỉ ghi hành động ("Commit code", không "Tôi commit code"). Xem mục "Git" của `AGENTS.md`.
