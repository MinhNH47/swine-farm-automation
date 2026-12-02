# Baseline requirement TCLOG (TCLOG_001–031)

- Nguồn chuẩn: Google Sheet [Swine Farm TestCases](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit), tab `Testcases`, dòng 41–73 (dòng 45 trống), cột E–I. Đọc ngày 01/12/2026: TCLOG_001–007 trước 14:58, đọc lại cả khối lúc 15:06 (không ô nào đổi); TCLOG_031, 032 thêm lúc 15:51 (dòng 72, 73).
- Từ 02/12/2026: dòng 41–71 (dòng trống 45 đã được xóa trên sheet; TCLOG_031 cũ đã bỏ, TCLOG_032 cũ thành TCLOG_031). Đọc lại lúc 16:00.
- Đánh lại mã ngày 01/12/2026 (`'Change logs'!N21`): bỏ kịch bản TCLOG_005 cũ (mạng chậm, khóa nút Sign In, chống gửi lặp) ở dòng 45; TCLOG_006–031 cũ → TCLOG_005–030; TCLOG_001–004 giữ mã. Mã ở bảng dưới là mã mới, đã dò theo nội dung cột E.
- Bản đối chiếu: Review UI v2 (`1tvDoMs47i6tk_q1E2Z_IC0McvFoBwFLR`), Drive báo sửa lần cuối 30/11/2026 12:10 (giờ Việt Nam), tải về 01/12/2026. Ngày 01/12/2026 15:23 đã ghi thẳng 40 ô đề xuất vào bản Google Sheet `1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s` (trừ LOG-LOGIN-05 D7, F7 chờ chốt), xem `CHANGELOG.md`.
- Đề xuất sửa Review UI v2: `sync/20261201_ReviewUIv2_TCLOG.csv` (bổ sung và sửa một phần `20261201_ReviewUIv2_TCLOG_IDs.csv` của ChatGPT ở worktree `SwineFarm-review`).

| TC_ID | Nội dung chốt | Ô nguồn (Testcases) | Req ID Review UI v2 |
|---|---|---|---|
| TCLOG_001 | Chế độ EN, chưa có `cpf_token`, `cpf_lang`: nền tối, thẻ ở giữa, không sidebar, không header chuông, Console không lỗi đỏ. Logo CP (tròn vàng, chữ CP đỏ), "CP Swine Farm System", "Biosecurity & Risk Monitoring Platform"; không có "SW Command Center". Nút "GB EN" / "VN VI" góc trên phải thẻ, EN đang chọn. "Username" / "Enter your username" (không có Email); "Password" / "Enter your password", input `type="password"`; nút "Sign In". Thẻ chỉ có 2 ô, nút Sign In, 2 nút ngôn ngữ; không Forgot / Sign up / Register. Chân trang "© 2026 CP Swine Farm System", "Enterprise Biosecurity Monitoring System". | `Testcases!A41:I41` | LOG-LOGIN-01, 02, 03, 04, 05 (chữ nút), 06; 04 Thành phần bỏ A2, A3 |
| TCLOG_002 | Bấm "VN VI": chữ đổi tức thì, không trang trắng, không request `/api/`; tiêu đề giữ "CP Swine Farm System"; phụ đề "Nền tảng giám sát an toàn sinh học & rủi ro"; chân trang VI "Hệ thống giám sát an toàn sinh học doanh nghiệp"; "Tên đăng nhập" / "Nhập tên đăng nhập", "Mật khẩu" / "Nhập mật khẩu", nút "Đăng nhập". `cpf_lang` = "vi", không có `cpf_token`. Bấm "GB EN": về EN, `cpf_lang` = "en", không request `/api/`. | `Testcases!A42:I42` | LOG-LOGIN-01, 02, 03, 04, 05; GEN-03; 05 Ghi chú dev B8 (`cpf_lang`); NAV-SHELL-04 (cùng quy tắc nhưng chỉ áp trang sau đăng nhập) |
| TCLOG_003 | System Admin đăng nhập bằng nút "Sign In": mật khẩu dạng che; vào `/` trong tối đa 10 giây, sidebar, header chuông, không thẻ đăng nhập, không lỗi; `cpf_token` khác rỗng. POST `/api/auth/login` trả 200, token khác rỗng, không có password hay hash. | `Testcases!A43:I43` | LOG-LOGIN-04, 05, 07, 15; 05 Ghi chú dev B2 |
| TCLOG_004 | Nhấn Enter ở ô "Password": vào `/` trong tối đa 10 giây mà không bấm nút; đúng 1 request POST `/api/auth/login`, Status 200, có token. | `Testcases!A44:I44` | LOG-LOGIN-05, 07 |
| TCLOG_005 | (Viết lại 02/12/2026) Username viết HOA của tài khoản có thật bị từ chối như sai mật khẩu: URL `/login`, cả 2 ô viền đỏ, "Invalid username or password.", không có cpf_token; API với Username viết HOA trả 4xx (cùng mã với sai mật khẩu), không token; sửa về chữ thường thì vào `/` trong 10 giây. | `Testcases!A45:I45` | LOG-LOGIN-10 (phân biệt hoa thường), LOG-LOGIN-07 |
| TCLOG_006 | Sai mật khẩu (Sai@12345): ở `/login`, viền đỏ 2 ô, chữ đỏ "Invalid username or password." dưới ô Password, giữ giá trị 2 ô; ô lỗi viền #FF6467, nền #FEF2F2, chữ lỗi #E7000B; không `cpf_token`; API 4xx (không 2xx, 5xx), không token. Ở VI: "Sai tên đăng nhập hoặc mật khẩu.", nút "Đăng nhập"; về EN đúng nhãn. | `Testcases!A47:I47` | LOG-LOGIN-08; GEN-07.32; 05 Ghi chú dev B2 |
| TCLOG_007 | Tài khoản chưa có (qa.chuadangky01@example.com / Test@12345) và sai mật khẩu System Admin: cùng nguyên văn, vị trí, màu thông báo; không nói tài khoản chưa có. Request A, B cùng mã 4xx, cùng detail, không token. | `Testcases!A48:I48` | LOG-LOGIN-08; 05 Ghi chú dev B2 |
| TCLOG_008 | Đổi hoa thường đúng 1 chữ cái của mật khẩu đúng: từ chối như sai mật khẩu (viền đỏ 2 ô, "Invalid username or password."); API 4xx cùng mã với sai mật khẩu, không token; nhập lại mật khẩu đúng thì vào `/` trong 10 giây. | `Testcases!A49:I49` | LOG-LOGIN-08 (F10) |
| TCLOG_009 | Mật khẩu 7 ký tự, 33 ký tự, có chữ có dấu: từ chối, cùng thông báo, giữ Username; API 4xx (không 2xx, 5xx), không token. | `Testcases!A50:I50` | LOG-LOGIN-09 (D11, F11 đúng 3 giá trị) |
| TCLOG_010 | 2 tài khoản Operator mật khẩu đúng 8 và 32 ký tự đăng nhập được, thẻ tài khoản hiện "Operator"; ô Password nhận đủ 32 ký tự; API 200 có token. Tài khoản tạo bằng "Add User", giữ cho lần sau. | `Testcases!A51:I51` | LOG-LOGIN-09; NAV-SHELL-09; câu 790 (chưa có API thêm user) |
| TCLOG_011 | Mật khẩu đúng thêm 1 khoảng trắng đầu hoặc cuối: từ chối, không `cpf_token`; API 4xx (máy chủ không cắt khoảng trắng). | `Testcases!A52:I52` | LOG-LOGIN-09 |
| TCLOG_012 | Username admin, admin@, @example.com, abcde@cpf.co.th (đổi từ admin@cpf.co.th lúc 17:11 01/12/2026, vì admin@cpf.co.th là tài khoản System Admin gốc được miễn quy tắc): từ chối, "Invalid username or password." dưới Password như khi sai mật khẩu, không thông báo riêng ở ô Username; không `cpf_token`; API 4xx. | `Testcases!A53:I53` | LOG-LOGIN-10 (F12 đúng 4 giá trị), câu 751 |
| TCLOG_013 | Phần trước @ dài 5, 6, 30, 31 ký tự: ô nhận đủ chuỗi; cả 4 bị từ chối cùng thông báo; 6 và 30 ký tự có 1 POST mới, 4xx, không token (định dạng hợp lệ, tài khoản chưa có). | `Testcases!A54:I54` | LOG-LOGIN-10 |
| TCLOG_014 | abc..def, .abcdef, abcdef., abc_def bị từ chối; abc.def1 hợp lệ nhưng chưa có tài khoản: 1 POST 4xx, không token, không `cpf_token`. | `Testcases!A55:I55` | LOG-LOGIN-10 |
| TCLOG_015 | Bỏ trống cả 2 ô, trống Password, trống Username (Enter): không gửi POST, thông báo có sẵn của trình duyệt tại ô trống (không kiểm nguyên văn), giữ giá trị ô còn lại, không `cpf_token`. | `Testcases!A56:I56` | LOG-LOGIN-11, câu 798 |
| TCLOG_016 | Password 8 khoảng trắng, Username 3 khoảng trắng: báo "Invalid username or password.", không hiện thông báo trình duyệt, không `cpf_token`. | `Testcases!A57:I57` | LOG-LOGIN-09, 10, 11 (F13); câu 749, 818 |
| TCLOG_017 | Phiên giữ khi F5, mở tab mới, đóng rồi mở lại trình duyệt (persistent context); GET `/api/events?limit=50` bằng token 200 có items, total, limit, offset; đăng xuất về `/login`, mất `cpf_token`. | `Testcases!A58:I58` | LOG-LOGIN-12, 14; 05 B11 |
| TCLOG_018 | Để yên 60 phút: không tự đăng xuất, mở /events được trong 10 giây; unread-count 200, {"count": N}. Endurance, không chạy lúc TCLOG_019 rút ngắn phiên. | `Testcases!A59:I59` | LOG-LOGIN-12; câu 753; 05 B5 |
| TCLOG_019 | Thời hạn rút ngắn T (dev cấu hình): trước hạn thao tác được, API 200 ở T − 30 giây; T + 1 phút F5 về `/login`, API 401; đăng nhập lại vào `/`; dev trả 14 ngày. Chạy riêng. | `Testcases!A60:I60` | LOG-LOGIN-12, 07; câu 753; 05 B3 |
| TCLOG_020 | Chưa đăng nhập mở `/`, /events, /camera-wall, /camera-management, /users: về `/login`, không lộ dữ liệu kể cả thoáng qua; API không token hoặc token giả trả 401. | `Testcases!A61:I61` | LOG-LOGIN-13 |
| TCLOG_021 | Đã đăng nhập mở `/login` (cùng tab và tab mới): về Dashboard, giữ tài khoản, `cpf_token` không đổi. | `Testcases!A62:I62` | LOG-LOGIN-13 |
| TCLOG_022 | Đăng xuất ở thẻ tài khoản: về `/login`, không sidebar, header; không còn `cpf_token`; mở /events về `/login`; token cũ vẫn gọi được unread-count (200). | `Testcases!A63:I63` | LOG-LOGIN-14; NAV-SHELL-10; câu 797 |
| TCLOG_023 | Đăng xuất ở /camera-management rồi đăng nhập lại: vào `/` trong 10 giây, mục Dashboard nền xanh, không quay lại trang cũ. | `Testcases!A64:I64` | LOG-LOGIN-07; câu 754 |
| TCLOG_024 | 3 tab cùng context, đăng xuất ở tab 1: tab 1 về `/login` ≤10 giây; tab 2 bấm Dashboard về `/login` ≤5 giây (tự chuyển hoặc khi bấm); tab 3 F5 về `/login` ≤10 giây; không `cpf_token`; tab mới /users về `/login`. | `Testcases!A65:I65` | LOG-LOGIN-14 (**lệch** ngưỡng, đã đề xuất D16); NAV-SHELL-10; câu 747, 764 |
| TCLOG_025 | Mật khẩu chỉ ở body POST `/api/auth/login`; không trong URL, request khác, Console, phản hồi, Local Storage, Session Storage; HTTPS trên web chính thức; API 200 có token, không password. | `Testcases!A66:I66` | LOG-LOGIN-15 |
| TCLOG_026 | Chuỗi SQL injection, `<script>`, 300 ký tự a ở 2 ô: không đăng nhập, cùng thông báo, không alert, không trang trắng, không lỗi JS; API 4xx, không 5xx, không lộ SQL hay stack trace. | `Testcases!A67:I67` | LOG-LOGIN-15 (F17 đúng 3 chuỗi) |
| TCLOG_027, 028 | Android Chrome, iOS Safari (automation 390×844, 844×390): thẻ gọn, không cuộn ngang ở cả 2 màn, chân trang không đè thẻ; VI đủ chữ; `cpf_lang` = "vi". Bàn phím ảo chỉ kiểm máy thật. | `Testcases!A68:I69` | LOG-LOGIN-16; GEN-04; NAV-SHELL-22; câu 760, 825 |
| TCLOG_029, 030 | Android, iOS: sai mật khẩu báo đủ chữ trong thẻ; đăng nhập đúng vào `/`, sidebar ẩn, header có ≡ và chuông; tải lại, tab mới giữ phiên; /login về `/`; ≡ rồi đăng xuất về `/login`. | `Testcases!A70:I71` | LOG-LOGIN-08, 12, 13, 14, 16; NAV-SHELL-22; câu 759 |
| TCLOG_031 | (TCLOG_032 cũ) Chrome đề nghị lưu mật khẩu sau khi đăng nhập; lưu xong, đăng xuất, trang đăng nhập điền sẵn tài khoản đã lưu và đăng nhập được; 2 ô không có autocomplete="off". Bước 1–6 kiểm tay (giao diện Chrome), automation chỉ kiểm bước 7. | `Testcases!A71:I71` | LOG-LOGIN-14; câu 747 |

## Đã chốt 01/12/2026

- LOG-LOGIN-05: không có yêu cầu khóa nút trong lúc xử lý (Rin). Review UI D7, F7, G7 đã sửa; vẫn giữ "mỗi lần bấm hoặc nhấn Enter gửi 1 request" (TCLOG_004).
- Viền đỏ: mọi bước từ chối kiểm cả 2 ô có viền màu đỏ; không cần đúng mã màu (Rin). Đã thêm "cả 2 ô "Username", "Password" có viền đỏ" vào Expected TCLOG_012 (I53), 013 (I54), 014 (I55), 016 (I57), 026 (I67).
- Thêm TC cho 2 phần requirement chưa có TC: TCLOG_031 (LOG-LOGIN-07), TCLOG_032 (LOG-LOGIN-14).

- Tài khoản System Admin gốc admin@cpf.co.th là ngoại lệ của quy tắc Username (LOG-LOGIN-10); mọi tài khoản khác phải đúng quy tắc. Sai mật khẩu nhiều lần không khóa tài khoản (Rin 01/12/2026).
- TCLOG_003 Expected bước 4 (I43) đã bỏ cụm lặp, không đổi nghĩa.

## Đã chốt 02/12/2026 (Rin)

- Tên đăng nhập phân biệt hoa thường: khi Thêm người dùng mới web nhận email chữ HOA nhưng lưu chữ thường (MINHNH@cpf.co.th → minhnh@cpf.co.th), nên đăng nhập bằng chữ HOA bị từ chối. Dev thêm thông báo "chữ thường toàn bộ" ở ô Email (Review UI sheet 08 STT 33, USER-LIST-18). TCLOG_005 viết lại; LOG-LOGIN-10 sửa.
- Mở đường dẫn trong web lúc chưa đăng nhập (hoặc sửa thanh địa chỉ sang đường dẫn khác) rồi đăng nhập thì vào lại đường dẫn đó: hợp lệ. Bỏ TCLOG_031 cũ; xóa dòng 71, TCLOG_032 cũ thành TCLOG_031. LOG-LOGIN-07 sửa.
- TCLOG_017 (thẻ tài khoản ghi "Biosecurity Officer"), TCLOG_021, 029, 030 (mở `/login` khi còn phiên không về Dashboard): Rin đã log ticket cho dev.
- Tài khoản Farm Manager, Pigpro, Operator đã đổi mật khẩu mạnh (chữ hoa, chữ thường, số, ký tự đặc biệt) trong `.env`; System Admin giữ nguyên. Dữ liệu 30/31 ký tự của TCLOG_013 trên sheet không còn trùng mật khẩu (secretScan đạt), dùng lại đúng sheet.

## Điểm còn mở

- TCLOG_005 cũ còn kiểm "tự bỏ khoảng trắng đầu, cuối" của Username (LOG-LOGIN-10 vẫn ghi); TCLOG_005 mới không kiểm ý này: Rin chốt giữ requirement và thêm TC, hay bỏ.
- LOG-LOGIN-12 và TCLOG_019 bước 7 ghi "đăng nhập lại sau hết phiên thì vào `/`"; theo quy tắc mới (vào lại đường dẫn đã mở), nếu phiên hết hạn lúc đang ở `/events` thì web có thể vào lại `/events`: Rin chốt Expected.

- Dữ liệu: TCLOG_010 cần 2 tài khoản Operator mật khẩu đúng 8 và 32 ký tự, khai báo bằng `SF_OP8_USER`/`SF_OP8_PASS` và `SF_OP32_USER`/`SF_OP32_PASS`. Rin đã thêm operator2@cpf.co.th vào `.env` (02/12/2026) nhưng lượt chạy 02/12 16:00 vẫn báo thiếu `SF_OP8_USER`.
- TCLOG_006 bước 5 giữ nguyên mã màu ô lỗi (#FF6467, #FEF2F2, #E7000B); các TC đăng nhập khác chỉ cần viền màu đỏ. Mã #FB2C36 Rin đưa ngày 01/12/2026 chỉ áp cho ô số đỏ ở chuông và cạnh "AI Events" (TCUXUI), không áp cho ô lỗi đăng nhập.
