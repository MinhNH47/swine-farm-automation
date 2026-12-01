# Review TCLOG_N1 — Login & Session

Phạm vi: đối chiếu requirement cả module (TCLOG_001–030, thêm TCLOG_031, 032 lúc 15:51); review code nhóm 1 (TCLOG_001–007).

Ngày: 01/12/2026 · Người review: Claude · Kết luận requirement: **Đạt cả 30 TC; Review UI v2 và Testcases đã sửa trực tiếp ngày 01/12/2026 (xem `requirements/CHANGELOG.md`)** · Kết luận code: **Chưa review — chưa có diff TCLOG**

## Nguồn đã đọc

- Testcases: `Testcases!A1:B` để dò mã, rồi `Testcases!A41:I71` (đủ 30 TC; dòng 45 trống). Đọc lần 1 xong trước 14:58, đọc lại lúc 15:06 ngày 01/12/2026 (giờ Việt Nam): không ô nào đổi. Header ở dòng 29.
- `'Change logs'!A21:N21` (01/12/2026, Codex): bỏ TCLOG_005 cũ (mạng chậm, khóa Sign In, chống gửi lặp) ở dòng 45; TCLOG_006–031 cũ → TCLOG_005–030; 001–004 giữ mã.
- Review UI v2: file ID `1tvDoMs47i6tk_q1E2Z_IC0McvFoBwFLR`, Drive báo sửa lần cuối **30/11/2026 05:10 UTC (12:10 giờ Việt Nam)**, tải xlsx gốc ngày 01/12/2026. Đã đọc `03 Requirement` dòng 2–18 (LOG-LOGIN-01 → 16) và NAV-SHELL-04, 09, 10, 13, 14, 22; `02 Quy tắc chung` GEN-03, GEN-04, GEN-06, GEN-07.32; `04 Thành phần bỏ` dòng 2–3; `05 Ghi chú dev - API` B2, B3, B5, B8, B11, B15; `07 Câu hỏi` câu 655, 656, 747–754, 759, 760, 764, 765, 790, 791, 797–799, 808, 818, 824, 825; `06 Lịch sử thay đổi` các dòng LOG-LOGIN.
- Đề xuất `sync/` có sẵn: `SwineFarm-review/docs/automation/requirements/sync/20261201_ReviewUIv2_TCLOG_IDs.csv` (ChatGPT). Workbook live **chưa áp** đề xuất nào: cột J của LOG-LOGIN vẫn theo mã cũ (ví dụ J6 "TCLOG_001, 017", J10 "TCLOG_008").

## Dò mã theo nội dung

Mã TCLOG_001–007 hiện tại, dò theo cột E (Test Scenario):

| Mã hiện tại | Dòng | Nội dung (cột E, rút gọn) | Mã cũ |
|---|---|---|---|
| TCLOG_001 | 41 | Trang đăng nhập EN: bố cục, logo, tiêu đề, 2 ô, nút, chân trang, không có Forgot / đăng ký | TCLOG_001 |
| TCLOG_002 | 42 | Trang đăng nhập VI, giữ tên sản phẩm | TCLOG_002 |
| TCLOG_003 | 43 | Đăng nhập đúng bằng nút "Sign In", mật khẩu che, API trả token | TCLOG_003 |
| TCLOG_004 | 44 | Enter ở ô "Password" đăng nhập như bấm nút | TCLOG_004 |
| — | 45 | Dòng trống (kịch bản mạng chậm, khóa nút đã bỏ) | TCLOG_005 |
| TCLOG_005 | 46 | Username không phân biệt hoa thường, tự bỏ khoảng trắng đầu, cuối | TCLOG_006 |
| TCLOG_006 | 47 | Sai mật khẩu: viền đỏ 2 ô, chữ đỏ dưới Password, giữ giá trị, API không trả token | TCLOG_007 |
| TCLOG_007 | 48 | Tài khoản chưa có: cùng thông báo, cùng phản hồi API như sai mật khẩu | TCLOG_008 |

Mọi dẫn chiếu TCLOG ở cột J `03 Requirement`, cột I `07 Câu hỏi` và câu hỏi cũ dùng mã cũ. Đề xuất bên dưới dùng mã hiện tại.

## Đối chiếu từng TC

| TC_ID và dòng sheet | Req ID và ô Review UI v2 | Kết luận đối chiếu | Điểm lệch hoặc coverage thiếu | Đề xuất |
|---|---|---|---|---|
| TCLOG_001 · `Testcases!A41:I41` | LOG-LOGIN-01 (D3, E3, J3), 02 (D4, E4), 03 (E5), 04 (D6, E6), 05 (E7), 06 (D8, J8); `04 Thành phần bỏ` A2–E3 | Khớp: chữ EN, logo, chân trang, không "SW Command Center", không Forgot / đăng ký, type="password". Pre-condition (không có `cpf_token`, `cpf_lang` → EN), Data input `/login`, 8 bước khớp Expected. | Review UI thiếu: không có header chuông; trang mở EN khi chưa có `cpf_lang`; thẻ chỉ có 2 ô, nút, 2 nút ngôn ngữ. J4, J5 chỉ ghi TCLOG_001 (đúng nhưng thiếu 002). | CSV dòng D3, D8. |
| TCLOG_002 · `Testcases!A42:I42` | LOG-LOGIN-01 (E3), 02 (E4), 03 (E5), 04 (E6, câu 752), 05 (E7); GEN-03; `05` B8; NAV-SHELL-04 (D41) | Khớp mọi chữ VI và giá trị `cpf_lang` "vi" / "en"; tên sản phẩm không dịch theo GEN-03. | Quy tắc đổi ngôn ngữ không gọi API, lưu `cpf_lang` chỉ có ở NAV-SHELL-04, khu NAV-SHELL loại trừ trang đăng nhập (A37). J3, J4, J5 thiếu TCLOG_002. | CSV dòng D3, J3, J4, J5. |
| TCLOG_003 · `Testcases!A43:I43` | LOG-LOGIN-04 (D6), 05 (D7), 07 (D9, J9), 15 (D17); `05` B2 | Khớp: nút "Sign In" đăng nhập vào `/`, mật khẩu che, API 200 có token, không có password. | Review UI chưa ghi ngưỡng 10 giây (câu 764 đã chốt nhưng GEN-06 chưa ghi) và khóa `cpf_token`. J9 đang ghi mã cũ. Testcases I43 bước 4 lặp cụm "thanh địa chỉ là <URL web>/", "header có chuông", "không còn thẻ đăng nhập" (không đổi nghĩa; báo Rin nếu muốn gọn). | CSV dòng D9, J9, `05` B2. |
| TCLOG_004 · `Testcases!A44:I44` | LOG-LOGIN-05 (D7, F7, J7), 07 (D9) | Khớp phần Enter và đúng 1 request. | **Lệch**: D7 còn "trong lúc xử lý nút khóa, chỉ gửi 1 request", F7 "Mạng chậm (3G)"; Testcases đã bỏ kịch bản này ngày 01/12. Không TC nào còn kiểm khóa nút hay nhấn lặp. | Rin chốt 01/12/2026: không có yêu cầu khóa nút. Đã sửa D7, F7, G7, J7 lúc 15:38. |
| TCLOG_005 · `Testcases!A46:I46` | LOG-LOGIN-10 (D12), 07 (D9); NAV-SHELL-09; `05` B2 | Khớp: trim đầu, cuối, không phân biệt hoa thường, không báo lỗi; thẻ tài khoản theo NAV-SHELL-09. | Bước 6 gửi Username viết HOA thẳng tới API và chờ 200, tức máy chủ phải tự chuẩn hóa; `05` B2 chưa ghi. J12 đang mã cũ (đề xuất của ChatGPT đã đúng). Tài khoản System Admin gốc admin@cpf.co.th được miễn quy tắc Username (Rin 01/12/2026); chuẩn hóa hoa thường, khoảng trắng vẫn áp dụng. | Đã ghi `05` B2; ngoại lệ ghi vào LOG-LOGIN-10 D12. |
| TCLOG_006 · `Testcases!A47:I47` | LOG-LOGIN-08 (D10, E10, F10, J10); GEN-07.32 (dòng 56); `05` B2 | Khớp: viền đỏ 2 ô, chữ EN / VI, giữ giá trị, 4xx không token; mã màu trùng GEN-07.32. | LOG-LOGIN-08 không dẫn GEN-07.32. Bước 9 "nhập lại nếu 2 ô đã bị xóa" chấp nhận cả 2 cách khi đổi ngôn ngữ; Review UI không quy định, không lệch. J10 thiếu TCLOG_006–007. | CSV dòng F10, J10. |
| TCLOG_007 · `Testcases!A48:I48` | LOG-LOGIN-08 (D10); `05` B2 | Khớp: cùng thông báo, cùng mã và detail, không lộ email tồn tại. Email qa.chuadangky01@example.com đúng quy tắc LOG-LOGIN-10 (15 ký tự trước @), nên TC kiểm đúng ca "chưa có" chứ không phải "sai định dạng". | `05` B2 chốt detail "Invalid username or password."; TC chỉ đòi A = B và ghi lại detail. Không lệch: automation so A với B, không assert nguyên văn detail. | Không cần sửa. |

## Rà requirement chưa có TC (cả nhóm LOG-LOGIN)

| Req ID | Ô | TC bao phủ (mã hiện tại) | Phần chưa có TC |
|---|---|---|---|
| LOG-LOGIN-01 → 04, 06 | D3–D6, D8 | TCLOG_001, 002 (điện thoại: 027–030) | — |
| LOG-LOGIN-05 | D7 | TCLOG_003, 004 | — (Rin 01/12/2026: bỏ yêu cầu khóa nút; D7 còn "mỗi lần bấm hoặc nhấn Enter gửi 1 request", TCLOG_004 kiểm) |
| LOG-LOGIN-07 | D9 | TCLOG_003–005, 019 (sau hết phiên), 023 (sau đăng xuất), 031 (mở đường dẫn khi chưa đăng nhập) | — (TCLOG_031 thêm 01/12/2026) |
| LOG-LOGIN-08 | D10 | TCLOG_006–008 (và mọi TC từ chối 009–016, 026, 029, 030) | — |
| LOG-LOGIN-09 | D11 | TCLOG_009–011, 016 | — |
| LOG-LOGIN-10 | D12 | TCLOG_005, 012–014, 016 | — |
| LOG-LOGIN-11 | D13 | TCLOG_015 | — |
| LOG-LOGIN-12 | D14 | TCLOG_017–019 | — |
| LOG-LOGIN-13 | D15 | TCLOG_020, 021 | — |
| LOG-LOGIN-14 | D16 | TCLOG_022–024, 032 (trình duyệt lưu mật khẩu) | — (TCLOG_032 thêm 01/12/2026; ngưỡng tab khác về /login đã sửa D16 theo TCLOG_024) |
| LOG-LOGIN-15 | D17 | TCLOG_025, 026 | — |
| LOG-LOGIN-16 | D18 | TCLOG_027–030 | J18 còn ghi "TC điện thoại mới". |

## So với đề xuất của ChatGPT (`20261201_ReviewUIv2_TCLOG_IDs.csv`)

- Đồng ý: J7, J11–J17 và các dòng cột I của `07 Câu hỏi`.
- Sửa lại: J6 thêm TCLOG_001, 002 (kiểm nhãn, placeholder, type="password"); J9 thêm TCLOG_005; J10 thêm TCLOG_008 (F10 có ca đổi hoa thường mật khẩu).
- Bổ sung: J3, J4, J5 (thêm TCLOG_002), J18; nội dung D3, D7, F7, D8, D9, F10 và `05` B2.
- Không đưa vào: dòng K7 (cột "Ghi chú Rin" để Rin tự ghi); điểm coverage thiếu ghi ở bảng trên và trong `requirements/TCLOG.md`.
- File đề xuất: `D:\Java\Project\SwineFarm\docs\automation\requirements\sync\20261201_ReviewUIv2_TCLOG.csv` (cột: sheet, Req ID, ô, cột, TC_ID, ô nguồn Testcases, đang ghi, sửa thành, căn cứ, trạng thái). Baseline: `docs/automation/requirements/TCLOG.md`.

## Đối chiếu TCLOG_008–030

Đọc đủ cột A–I (Pre-condition, Data input, Steps, Expected). Không TC nào trái requirement; Review UI còn thiếu chi tiết hoặc ghi cũ ở các ô trong cột Đề xuất.

| TC_ID và dòng sheet | Req ID và ô Review UI v2 | Kết luận đối chiếu | Điểm lệch hoặc coverage thiếu | Đề xuất |
|---|---|---|---|---|
| TCLOG_008 · `A49:I49` | LOG-LOGIN-08 (F10); `05` B2 | Khớp: đổi hoa thường 1 chữ cái bị từ chối, API cùng mã với sai mật khẩu, nhập lại đúng thì vào `/`. | J10 thiếu TCLOG_008 (đã đề xuất ở nhóm 1). | — |
| TCLOG_009 · `A50:I50` | LOG-LOGIN-09 (D11, F11); câu 748 | Khớp: đúng 3 giá trị ở F11; thông báo như LOG-LOGIN-08; API 4xx. | `05` B2 ghi sai quy tắc trả **cùng mã** với sai mật khẩu; TC chỉ đòi 4xx. Không lệch. J11 mã cũ. | CSV J11. |
| TCLOG_010 · `A51:I51` | LOG-LOGIN-09 (D11); NAV-SHELL-09 (E: "Operator"); câu 790 | Khớp biên 8 và 32 ký tự; email qa.matkhau08 / qa.matkhau32 đúng quy tắc LOG-LOGIN-10. | Cần 2 tài khoản Operator; chưa có API thêm user (câu 790), phải tạo bằng UI. | Không sửa Review UI. Điều kiện dữ liệu ở prompt ChatGPT. |
| TCLOG_011 · `A52:I52` | LOG-LOGIN-09 (D11: "không tự cắt khoảng trắng") | Khớp cả UI và API. | — | — |
| TCLOG_012 · `A53:I53` | LOG-LOGIN-10 (D12, F12); câu 751 | Khớp: đúng 4 giá trị ở F12; chỉ 1 thông báo chung, không có thông báo tại ô. | Rin chốt kiểm viền: đã thêm "cả 2 ô "Username", "Password" có viền đỏ #FF6467" vào Testcases (mục dưới). | Đã ghi J12. |
| TCLOG_013 · `A54:I54` | LOG-LOGIN-10 (6–30 ký tự) | Khớp: 5, 31 sai định dạng; 6, 30 hợp lệ nhưng chưa có tài khoản (1 POST, 4xx). | TC không nói ca 5, 31 có gửi request hay không: automation không kiểm số request ở 2 ca này. | — |
| TCLOG_014 · `A55:I55` | LOG-LOGIN-10 (a–z, 0–9, dấu chấm) | Khớp 4 ca sai, 1 ca đúng. | — | — |
| TCLOG_015 · `A56:I56` | LOG-LOGIN-11 (D13, E13); câu 798 | Khớp: thông báo có sẵn của trình duyệt, không gửi POST, không kiểm nguyên văn. | J13 mã cũ. | CSV J13. |
| TCLOG_016 · `A57:I57` | LOG-LOGIN-09, 10, 11 (F13); câu 749, 818 | Khớp: chỉ khoảng trắng → "Invalid username or password.", không thông báo trình duyệt. | J13 nên có TCLOG_016. | CSV J13. |
| TCLOG_017 · `A58:I58` | LOG-LOGIN-12 (D14), 14; `05` B11 (items, total, limit, offset) | Khớp: F5, tab mới, đóng mở trình duyệt giữ phiên; đăng xuất mất `cpf_token`. | — | CSV J14. |
| TCLOG_018 · `A59:I59` | LOG-LOGIN-12; câu 753; `05` B5 ({"count": N}) | Khớp; mốc 60 phút do QA chọn. | F14 trống. | CSV F14. |
| TCLOG_019 · `A60:I60` | LOG-LOGIN-12, 07; câu 753; `05` B3 | Khớp: phiên tính từ lúc đăng nhập, thao tác không gia hạn, hết hạn 401, đăng nhập lại vào `/`. | D14 chưa ghi "không gia hạn" và kết quả khi hết hạn. | CSV D14, F14. |
| TCLOG_020 · `A61:I61` | LOG-LOGIN-13 (D15) | Khớp. | D15 chưa ghi token giả, dữ liệu thoáng qua. Nhánh đăng nhập xong vào `/` của LOG-LOGIN-07 chưa có TC (đã ghi ở nhóm 1). | CSV D15, J15. |
| TCLOG_021 · `A62:I62` | LOG-LOGIN-13 (D15) | Khớp. | D15 chưa ghi giữ nguyên `cpf_token`. | CSV D15. |
| TCLOG_022 · `A63:I63` | LOG-LOGIN-14 (D16); NAV-SHELL-10 (J47); câu 797 | Khớp: token cũ vẫn gọi được API. | NAV-SHELL-10 J47 trống. Lưu mật khẩu theo trình duyệt (câu 747) chưa có TC. | CSV J16, J47. |
| TCLOG_023 · `A64:I64` | LOG-LOGIN-07; câu 754 | Khớp. | — | — |
| TCLOG_024 · `A65:I65` | LOG-LOGIN-14 (D16); câu 747, 764 | **Lệch**: D16 ghi tab khác về `/login` ≤5 giây (hiểu là tự chuyển); TC cho tự chuyển hoặc khi bấm ≤5 giây, F5 ≤10 giây. TC theo đề xuất câu 747 và ngưỡng câu 764. | Cột I câu 747, 764 (đề xuất ChatGPT) thiếu TCLOG_024. | CSV D16, I144, I161. |
| TCLOG_025 · `A66:I66` | LOG-LOGIN-15 (D17) | Khớp; HTTPS chỉ kiểm được trên web chính thức. | D17 chưa ghi request khác, storage. | CSV D17, J17. |
| TCLOG_026 · `A67:I67` | LOG-LOGIN-15 (D17, F17) | Khớp: đúng 3 chuỗi ở F17. | D17 chỉ ghi "chịu được"; chưa ghi kết quả mong đợi (4xx, không 5xx, không lộ SQL). | CSV D17. |
| TCLOG_027, 028 · `A68:I69` | LOG-LOGIN-16; GEN-04; NAV-SHELL-22; câu 760, 825 | Khớp: không cuộn ngang ở cả 2 màn (câu 825 chọn A: cuộn ngang ở màn ngang là lỗi). | F18 chưa có viewport; J18 "TC điện thoại mới". | CSV F18, J18. |
| TCLOG_029, 030 · `A70:I71` | LOG-LOGIN-08, 12, 13, 14, 16; NAV-SHELL-22; câu 759 | Khớp: sidebar ẩn, nút ≡, đăng xuất từ sidebar phủ. | — | — |

### Ghi chú về Testcases (Testcases là nguồn chốt; chỉ báo Rin, không tự sửa)

- `I53`, `I54`, `I55`, `I57`, `I67`: Rin chốt 01/12/2026 kiểm cả 2 ô có viền màu đỏ, không cần đúng mã màu. Đã thêm "cả 2 ô "Username", "Password" có viền đỏ" vào 18 bước từ chối (TCLOG_012 bước 4, 6, 8, 10; 013 bước 4, 6, 8, 10; 014 bước 4, 6, 8, 10, 12; 016 bước 4, 7; 026 bước 3, 5, 7), ghi `'Change logs'!A22:N22`.
- `F66` (TCLOG_025): Pre-condition bật Preserve log của Console, bước 1 bật Preserve log của tab Network. Không lệch: bước 9 tìm mật khẩu trong Console sau khi đã chuyển trang nên cần cả 2.
- `I43` (TCLOG_003) bước 4 lặp cụm từ: đã sửa 17:11 01/12/2026, không đổi nghĩa.

### So với đề xuất của ChatGPT (bổ sung)

- Sửa lại: J11 bỏ TCLOG_008; J13 thêm TCLOG_016; I144 thêm TCLOG_024; I161 thêm TCLOG_024 và các TC có ngưỡng 10 giây.
- Bổ sung: D14, F14, D15, D16, D17, F18, J47.
- Từ giờ `sync/20261201_ReviewUIv2_TCLOG.csv` có đủ cột J của LOG-LOGIN (gồm cả các ô trùng đề xuất ChatGPT), nên người dùng áp file này là đủ cho `03 Requirement`. Ở `07 Câu hỏi`, các ô khác I144, I161 lấy theo file của ChatGPT.

## Review code (chờ diff)

Lúc 14:58 ngày 01/12/2026, worktree `D:\Java\Project\SwineFarm-review` (HEAD `b412ae7`) chỉ có diff TCUXUI và file `handoff/PROMPT_TCLOG.md`, chưa có code hay `handoff/TCLOG_N1.md`. Khi ChatGPT bàn giao, Claude kiểm theo từng TC các điểm sau (ChatGPT nên tự soát trước):

| TC_ID | Kiểm luồng và assertion |
|---|---|
| Chung | Context trình duyệt mới, không `cpf_token`, `cpf_lang` trước bước 1. Mật khẩu thật, token không vào log, message assertion, `@DisplayName`, Allure, trace (chạy kiểm với `-PSF_TRACE=false -PSF_RECORD_VIDEO=false`). Test không gọi `Page`, `Locator`; Page Object không assert. Chờ theo điều kiện, không `Thread.sleep`. |
| TCLOG_001 | Assert `type="password"` qua thuộc tính, không qua ảnh. Kiểm không có link, nút nào ngoài 2 ô, "Sign In", 2 nút ngôn ngữ (đếm phần tử bấm được trong thẻ, không chỉ tìm chữ "Forgot"). EN đang chọn xác định bằng trạng thái hoặc màu, không chỉ có chữ "EN". Thu lỗi Console từ trước khi mở trang. |
| TCLOG_002 | Bộ ghi request `/api/` gắn trước khi bấm, tính request bắt đầu (không chỉ response) trong khung thời gian của thao tác. Đọc `cpf_lang`, `cpf_token` trực tiếp từ Local Storage. |
| TCLOG_003 | URL đúng `/` trong 10 giây và thẻ đăng nhập biến mất, chuông hiện (không chỉ chờ URL). Gọi API qua `AuthApiClient`: 200, token khác rỗng, body không có khóa `password` hoặc chuỗi giống hash. |
| TCLOG_004 | Nhấn Enter khi focus ở ô Password, không bấm nút. Đếm đúng 1 POST `/api/auth/login` sau khi chờ ổn định (không dừng đếm ngay khi URL đổi). |
| TCLOG_005 | Chuỗi nhập có 2 khoảng trắng đầu, cuối và viết HOA. Họ tên, nhóm trên thẻ đối chiếu bản ghi GET `/api/users` của đúng tài khoản, không viết cứng. API gửi Username viết HOA. |
| TCLOG_006 | Màu đọc bằng computed style, so đúng #FF6467, #FEF2F2, #E7000B trên cả 2 ô. Giá trị 2 ô giữ sau lỗi. API 4xx: assert 400–499, không chỉ "khác 200". Bước VI: chữ "Sai tên đăng nhập hoặc mật khẩu.", về EN đúng nhãn. |
| TCLOG_007 | Xác nhận qa.chuadangky01@example.com không có trong GET `/api/users` trước khi chạy, nếu không thì TC pass sai. So nguyên văn, vị trí, màu thông báo A với B; so mã HTTP và detail Request A với B. |
| Dữ liệu dùng chung | TCLOG_006, 007 đăng nhập sai bằng tài khoản System Admin thật: Rin xác nhận sai nhiều lần không khóa tài khoản (01/12/2026). |

## Việc tiếp theo

- **Rin:** không còn điểm chờ chốt về requirement TCLOG. TCLOG_006 bước 5 giữ mã màu ô lỗi; #FB2C36 chỉ áp cho ô số đỏ ở chuông và cạnh "AI Events".
- **ChatGPT:** làm theo `handoff/PROMPT_CHATGPT_TCLOG.md`: viết code TCLOG_001–007, ghi `handoff/TCLOG_N1.md`, soát trước các điểm ở mục Review code; báo Claude đường dẫn diff hoặc commit.
- **Claude:** khi có diff, review code flow, logic, assertion từng TC, chạy lại TC lỗi 2 lần, cập nhật mục Review code và kết luận Đạt / Cần sửa.
