# Review TCUXUI · sidebar 12 mục

Commit eabf43238818ce6c77b21c38944b010d017c3d43 từ cc74f8f · 21/12/2026 · **Đạt** về code và kiểm offline.

Đối chiếu độc lập Testcases A72:I107, tập trung dòng 72, 74, 76, 79, 82, 83, 104 lúc 10:25 ICT. Review UI v2 NAV-SHELL-05/06/07/11/12/20/22 và lịch sử dòng 187 xác nhận REQ-TCUXUI-20261221-101934 thay yêu cầu 13 mục. Cả 7 mã khớp hàm, tag, loại ca và đầu DisplayName.

## Kết quả chạy

| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |
| --- | --- | --- | --- | --- |
| TCUXUI_001, 003, 005 | Dry-run | — | — | So nguyên danh sách EN/VI đúng thứ tự G72 và G76, kiểm icon, nhãn giữa User Management và FaceID, trạng thái bấm và đổi ngôn ngữ. |
| TCUXUI_008 | Dry-run | — | — | Đúng 6 bước, mở 7 + 5 mục, kiểm active, bố cục, document và console. Không bấm Đánh giá hệ thống. |
| TCUXUI_011, 012, 033 | Dry-run | — | — | 12 icon và nhãn, kiểm 256 px khi mở rộng. Giữ cách dùng reload() mô phỏng cả F5 và Reload. |

Gradle --offline :tests:compileTestKotlin :tests:test --test-dry-run :tests:secretScan đạt, 240 mã theo bộ lọc mặc định gồm 36 TCUXUI. Git diff --check đạt. Task menuOffline từ init script tạm sidebar12-dec21-offline.gradle đạt với DOM giả, Chrome ngắt mạng, so EN/VI, badge, nhóm, trạng thái bấm, thiếu, trùng, sai thứ tự và mục dư.

## Lỗi

Không phát hiện lỗi chặn. Không còn lọc ngoại lệ cho mục thứ 13. So danh sách đầy đủ loại được cả Đánh giá hệ thống, Restricted Zone và AI Model Library. Giữ 11 mục không active ở 006, danh sách 12 mục ở 025 và mobile. Không thay API typography, không thêm credential hay URL vào test.

## Phân loại TC lỗi

Không chạy nghiệp vụ. Không kết luận web hiện tại đạt hoặc lỗi. Phạm vi review là thay đổi code sidebar, không kiểm lại toàn bộ 546 TC của phiên đồng bộ sheet.

## Đề xuất thêm vào PLAYBOOK

PB-042 đã cập nhật. Không bổ sung.

## Việc tiếp theo cho ChatGPT

Bàn giao riêng hash code và review này thay mốc 13 mục. Chỉ kiểm hồi quy web khi được phép.
