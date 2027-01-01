# WAVE1 — Tám ca đợt 1

Đọc Testcases live ngày 02/01/2027 giờ Việt Nam, theo các dòng bên dưới. Nhánh sua/wave1-eight từ 4586e73e.

| TC_ID | Dòng A–I | Luồng và điều kiện còn thiếu |
|---|---:|---|
| TCCAM_035 | 290 | Camera Wall, cấu hình AI, GET camera và phục hồi tập trạng thái |
| TCCAM_036 | 291 | Event thật, bằng chứng và video hôm qua trước/sau khi tắt AI, sau đó phục hồi |
| TCROLE_014 | 355 | Hai tài liệu nghiệm thu nguồn, đăng nhập bốn nhóm, UI chỉ đọc và GET ma trận |
| TCPIG_027 | 531 | Tạo P1/P2 trên UI, đọc lại biểu mẫu, POST bị từ chối với P4. Chờ hợp đồng biểu mẫu và bốn phiên QA |
| TCSEC_006 | 589 | Ba hộp bằng chứng và URL thực từ Network, kiểm UI/GET với phiên sạch |
| TCSEC_008 | 591 | 20 thao tác và đối chiếu nhật ký live. Bản này chạy thao tác các bước 2–5 và 8 qua API sản phẩm, còn cần khớp thao tác UI trong cột H |
| TCSEC_009 | 592 | Đăng nhập độc lập, mở URL trực tiếp, kiểm GET 200, 403 và 401 |
| TCSEC_010 | 593 | Kiểm điều khiển UI, gửi sửa/xóa tới bản ghi QA đã xác nhận và đọc lại |

## Điều kiện thực thi

- Cấp tài khoản QA System Admin, Farm Manager, Pigpro và Operator tương ứng với ca. Mỗi phiên dùng đăng nhập chuẩn. Cần phương thức xác thực tương thích với lượt tự động, không tiếp tục nếu app yêu cầu bước MFA tương tác. Kiểm các lượt dùng chung theo PB-012.
- SF_WAVE1_QA_ORIGIN trùng origin SF_URL được cấp. TCPIG_027, TCSEC_008 và TCSEC_010 cần SF_WAVE1_DISPOSABLE=true trên môi trường QA đã cấp riêng. Không chạy các ca ghi vào triển khai đang phục vụ trại.
- Camera giữ các khóa từ TC01B, gồm SF_CAM_QA_ORIGIN, SF_CAM_ALL_AI_QA, SF_CAM_ALL_AI_35_ID, SF_CAM_ALL_AI_36_ID, SF_CAM_EN_STOPPED và schema media event. TCCAM_036 cần ngày trên đồng hồ của nguồn video. Camera hai ca phải tách riêng.
- TCROLE_014 giữ khóa fixture và ma trận API của TC01B. Bổ sung SF_WAVE1_ROLE_EVENT_TYPE_LABEL và SF_WAVE1_ROLE_EVENT_TYPE để nhận diện event thông thường. SF_WAVE1_ROLE_SIGNED_MATRIX và SF_WAVE1_ROLE_SUBMITTED_REPORT là hai tệp nguồn JSON. Ma trận có id, version, approvals với mã phê duyệt developer và client, permissionGroups theo object của API và rows theo nhóm rồi theo mã 1–12. Báo cáo có matrixId, matrixVersion và results theo nhóm rồi theo web/api, mỗi mục 1–12 có expected, observed và result. Các tài liệu trên là điều kiện nghiệm thu trong F355.
- TCPIG_027 khai bốn mã SF_WAVE1_PIG_P1 đến P4 và SF_TCPIG_FORM_RUN. Tất cả thuộc lô dùng một lần vì biểu mẫu lưu xong không xóa được. SF_WAVE1_PIG_HISTORY_COLUMNS ánh xạ tên cột của mười hai trường phiên và status. SF_WAVE1_PIG_FORM_FIELDS ánh xạ CSS trong hộp cho cùng trường cùng status, driver, plate. Tên trường phiên theo thứ tự session, batch, document, farm, gate, direction, start, end, expected, aiCount, difference, reason. SF_WAVE1_PIG_FORM_LABELS là JSON gồm create, open, save, close, pending, stopped. Khai SF_WAVE1_PIG_LAYOUT_SELECTOR và thứ tự nhãn do CP duyệt trong SF_TCPIG_027_CP_LAYOUT, ngăn bằng dấu |. SF_WAVE1_PIG_FORM_LOOKUP chứa path GET theo phiên với đoạn {id}. SF_WAVE1_PIG_FORM_ARRAY là khóa mảng tại gốc hoặc @ cho mảng gốc. Khai SF_WAVE1_PIG_FORM_ID_FIELD, SF_WAVE1_PIG_FORM_SESSION_FIELD, SF_WAVE1_PIG_CREATE_FORM dạng POST path và body JSON chứa {id}, cùng SF_TCPIG_027_CREATE_ERROR.
- TCSEC_006 cấp SF_WAVE1_MEDIA_FACE_CAMERA, SF_WAVE1_MEDIA_FACE_TIME, SF_WAVE1_MEDIA_PPE_CAMERA, SF_WAVE1_MEDIA_PPE_TIME, SF_WAVE1_MEDIA_PIG_SESSION. Thời gian nhập đúng chuỗi hiển thị ở Access Log. Khai SF_WAVE1_MEDIA_FACE_PREFIX, SF_WAVE1_MEDIA_PPE_PREFIX, SF_WAVE1_MEDIA_PIG_PREFIX là tiền tố tài nguyên cùng origin, bắt đầu và kết thúc bằng /. Dùng dữ liệu ảnh/video QA.
- TCSEC_008–010 dùng SF_TC01B_AUDIT_PATH, SF_TC01B_AUDIT_TITLE, SF_TC01B_AUDIT_API và SF_TC01B_AUDIT_ID_FIELD. TCSEC_009 cần SF_WAVE1_AUDIT_DENIED_PATH hoặc SF_WAVE1_AUDIT_DENIED_LABEL. TCSEC_010 cần SF_WAVE1_AUDIT_TARGET_ID, SF_WAVE1_AUDIT_MARKER_FIELD, SF_WAVE1_AUDIT_MARKER bắt đầu QA-WAVE1-, SF_WAVE1_AUDIT_EDIT dạng PUT/PATCH path body JSON và SF_WAVE1_AUDIT_DELETE_PATH. Các path ghi phải chứa đoạn {id}. Nếu có hộp chi tiết thì khai SF_WAVE1_AUDIT_DETAIL_LABEL.
- TCSEC_008 cần SF_WAVE1_AUDIT_COLUMNS và SF_WAVE1_AUDIT_FIELDS theo thứ tự id, người, giờ, thao tác, đối tượng, lý do. SF_WAVE1_AUDIT_WORKFLOW chứa fixture, labels, operations và cleanup theo các khóa của AuditLogTest. Dọn dùng API fixture do dev cấp và giữ snapshot trước thao tác. Hợp đồng này chưa được xác nhận trên triển khai QA.

## Kiểm tra và bàn giao

- Lệnh offline theo nhóm hỗ trợ bằng Gradle. Lệnh nhận cả đợt là :tests:test -PincludeTags=wave1 --test-dry-run.
- Dry-run chỉ kiểm phát hiện mã. Không chạy web hoặc ghi dữ liệu QA trong lượt code.
- Reviewer cần đối chiếu riêng TXT/JSON của tài liệu ký với nguồn đã nộp, fixture API có schema thật, report UI mode và các thao tác cần hoàn nguyên. TCSEC_008 còn cần đối chiếu sự khác biệt nêu trong bảng trước khi kết luận.

Build đạt. 52/52 bài offline thuộc chín lớp đạt. Dry-run phát hiện đủ 8/8 TC_ID. Secret scan đạt. Chưa có kết quả sản phẩm.
