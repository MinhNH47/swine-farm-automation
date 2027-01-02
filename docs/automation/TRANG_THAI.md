# Tình trạng project automation Swine Farm

## Đợt 1 đã tích hợp ngày 02/01/2027

Nhánh `sua/wave1-eight` và `review/wave1-eight` đã gộp vào `integration/automation`. [Bàn giao](handoff/WAVE1.md) `dd8c9249` · [Review Đạt](handoff/REVIEW_WAVE1.md) `928e98ec`.

Tám ca chuyển từ `manual` sang `wave1` gồm TCCAM_035/036, TCPIG_027, TCROLE_014, TCSEC_006/008/009/010. Dry-run có 504 mã mặc định (gồm đủ 8 mã đợt 1) và 61 mã `manual`. Tổng cộng 565 mã trong 23 module, khớp Testcases, không thiếu, dư hoặc trùng. Build, secretScan và 313/313 bài offline thuộc 42 lớp đạt. Khi kiểm cấu hình QA sai, cả 8 ca dừng trước khi truy cập web.

Chưa chạy 8 ca trên web. Cần cấu hình nguồn QA và tài khoản được cấp, hai camera riêng, dữ liệu media, bốn phiên đếm mới, mẫu CP, ma trận đã ký và báo cáo đã nộp. Chờ dev cung cấp API biểu mẫu, nhật ký và cách dọn hồ sơ thử. TCPIG_027, TCSEC_008 và TCSEC_010 cần môi trường QA dùng một lần. Khi thiếu cấu hình, giữ trạng thái Blocked.

## Tích hợp ngày 01/01/2027

Nhánh `integration/automation` có **565 TC_ID thuộc 23 module**. Thêm 34 mã và bỏ TCCOMPAT_007/008 theo Testcases A29:A593. Cả hai nhóm đã qua review độc lập về code và kiểm tra offline.

- [TC01A](handoff/TC01A.md) · code `a1914d22` · [review Đạt](handoff/REVIEW_TC01A.md) `42b89836`
- [TC01B](handoff/TC01B.md) · code `d4e54b07` · [review Đạt](handoff/REVIEW_TC01B.md) `a756e553`

Build và secretScan đạt. 95/95 bài offline thuộc 15 lớp đạt, không bỏ qua bài nào. Dry-run mặc định nhận 496 mã trong 1.029 bài, nhóm `manual` nhận 69 mã trong 71 bài. Tổng cộng 565 mã khớp Testcases, không thiếu, dư hoặc trùng. Trong 34 mã mới có 2 mã mặc định (TCPIG_031 và TCLOG_030) và 32 mã `manual`.

Chưa chạy web hay nghiệm thu tại trại. TCPIG_027–029 cần thao tác UI/Postman và bằng chứng, TCACC_002 cần chốt cỡ mẫu. Các ca MFA cần tài khoản QA và cấu hình. TCSEC_004 còn Blocked ở phần tác động chuỗi gốc, TCSEC_007 đối chiếu báo cáo có sẵn, TCSEC_010 kiểm UI, GET và dấu vân tay báo cáo. Không dùng kết quả TCLOG_027–030 cũ cho MFA. TCFMON_012 và TCFMON_014 tiếp tục chờ xác nhận F425 và F427.

## Nhóm TC01A ngày 01/01/2027

Nhánh `sua/acc-pig-dash-face-0101` từ `6af71f68` có 17 mã mới theo Testcases live. TCACC_001–007, TCPIG_026–032, TCDASH_040 và TCFACE_047/048 đều có test. Chưa chạy tại trại. TCPIG_031 thu mặc định, 16 ca còn lại bật `manual`. Build, 79/79 bài offline, dry-run 17/17 mã và secretScan đạt. Đã review và tích hợp. Còn chờ các fixture và bằng chứng theo [bàn giao TC01A](handoff/TC01A.md).

## Lịch sử tích hợp tháng 12/2026

31/12/2026 · Đã gộp sáu nhánh vào `integration/automation`. Kết luận review Đạt ở mức code và offline trong phạm vi đã kiểm. Có **22 module, 533 TC_ID**. Đã đối chiếu 151 mã thuộc sáu module với Testcases. **TCFMON_012 và TCFMON_014 chờ xác nhận** tại F425 và F427 theo quyết định của Rin. Hai ca dừng trước khi kết nối máy chủ hay mở trình duyệt và không tính Đạt.

- [Nhóm A](handoff/TC30A.md) gồm TCVEH 66 ca, TCFMON 25 ca và TCFPZ 10 ca. Code `14dac996`, [review](handoff/REVIEW_TC30A.md) `b32e00bc`. Kiểm độc lập có 113 bài offline đạt, 0 lỗi và 2 ca chờ xác nhận.

- [Nhóm B](handoff/TC30B.md) gồm TCPPE 25 ca, TCPERF 9 ca và TCWALL 16 ca. Code riêng `da27da55`, gộp A ở `148c070d`, sửa sau review ở `b5600519`. [Review](handoff/REVIEW_TC30B.md) `e70251f5`. Lượt đầu có 109 bài offline đạt, lượt kiểm lại có 36 bài đạt. Cả hai lượt đều xác nhận hai ca TCFMON dừng đúng điều kiện.

Bản tích hợp đã qua build, secretScan và 78/78 bài offline thuộc 12 lớp. Dry-run mặc định phát hiện 1011 bài (496 mã), bật riêng manual có 39 bài (37 mã). Không thiếu, dư hoặc trùng mã trong phạm vi kiểm. Các lượt offline có bài trùng nhau, không cộng dồn. Chưa chạy web, tải thật hay thử trên thiết bị tại trại.

## Lịch sử đến ngày 29/12/2026

29/12/2026 · Đã tích hợp 34 ca trên `cap-nhat-tc-2812` (bản sửa `42ccfae8` sau [review TC2812](handoff/REVIEW_TC2812.md) `bf33f031`, bổ sung `faae09a1` và `f812305d`). [Review TC2912](handoff/REVIEW_TC2912.md) `e2b6e1ae` Đạt ở mức code và offline, đã đóng R1. Lượt đầu 134/134 bài đạt, lượt kiểm lại 60/60 bài đạt. [Bàn giao TC2912](handoff/TC2912.md).

Bản gộp gồm 20 module, 488 TC_ID. Build và secretScan đạt. Chạy offline 9 lớp liên quan đạt 87/87, không lỗi hoặc bỏ qua. Dry-run mặc định 849 bài (468 mã), manual 22 bài (20 mã), không thiếu hoặc trùng mã. Đã bổ sung bàn giao TCCOMPAT ở `4fd1dc6a`. Chưa chạy web.

Rà 8 ca thay đổi trên sheet ngày 29/12. Đã sửa TCINS_010, TCDASH_003, TCDASH_042, TCCPB_014, TCCAM_037 và TCFACE_010. TCINS_008, TCUSER_019 chỉ đổi cách diễn đạt điều kiện MFA. Khi chạy thật cần thông tin MFA, đầu dò khung hình ở hai trại và môi trường cách ly sự kiện. TCCPB_014 dùng t2 là lúc cắm dây theo bước 1, Data input còn ghi giờ Online.

Còn chờ sửa hoặc review trước khi gộp TCVEH, TCFMON, TCFPZ, TCWALL, TCPPE và TCPERF. TCPERF có bản `996cd074`, chưa duyệt toàn module. TCPERF_002 và TCPERF_006 bước 6 còn chờ TCPPE.

Đã gỡ FaceLogPage.hasSearch và search vì TCFACE_010 đọc cột CAMERA qua nhiều trang.
28/12/2026 · TCPERF_001–009 đã viết trên `sua/tcperf-tc2138` (`0d56d210`, `62667a70`, `d8ff77a3`). Bổ sung 28/12 cho TCPERF_003, TCPERF_006 và R4 tại `f0705883` được review Đạt ở `36b8ebf1` trên `review/tcperf-281226`. Chạy lại 10/10 bài offline đạt trên `b4f1cf55`, quét bí mật đạt. Đã sửa R1–R11 của review `38e161fa` tới `d6990590`, 356/356 offline đạt, dry-run đủ 9 mã, quét bí mật đạt. Bản 15:24 ngày 28/12 tại `7ee2c5fe` cập nhật 006, 007 và kiểm lại 003. Build đạt, 359/359 offline đạt, dry-run 9/9 mã và 497 mã toàn dự án không trùng, quét bí mật đạt. Chờ review lại toàn module. Chưa gộp, chưa chạy web. Cần file đo và cấu hình từ dev. TCPERF_002 và TCPERF_006 bước 6 chờ gộp TCPPE để kiểm giao diện. [Bàn giao](handoff/TCPERF_TC2138.md).

27/12/2026 19:45 · Tạm dừng đợt cập nhật theo Testcases 21:38. Đã gộp 12/22 module vào `integration/automation`: TCLOG, TCUXUI, TCLANG, TCNAV, TCDASH (còn 040 chờ TCVEH), TCEVT, TCUSER, TCROLE, TCEDG, TCCAM, TCCPB, TCFACE. Đã có code, chưa review Đạt nên chưa gộp: `sua/tcfmon-tc2138` `cb4f2eb1` (chờ review lượt 2), `sua/tcfpz-tc2138` `786ec6e7` (chờ review lượt 1), `fix/tcveh-tc25` `b3af3a0a` (đã commit phần sửa lượt 2, chưa kiểm đủ và chưa cập nhật bàn giao), `sua/tcwall-tc2138` `93cb5fb6` (chưa sửa theo review lượt 1). Chưa mở: TCPIG, TCPPE, TCINS, TCCOMPAT, TCSEC, TCPERF. Chưa chạy web.
27/12/2026 · TCWALL theo Testcases 21:38 trên `sua/tcwall-tc2138` từ `b8fda57`, code `cd1920f`, `97516ac`, `ab1cfb5`, `03afccc`, đủ 16 ca: gỡ 2 ca điện thoại, sửa 003, 010, 014, 015, viết mới 016. 014–016 gắn `manual`. `97516ac` sửa R14–R16 của TCCAM. Đã gộp `integration/automation` `3d1c87c` ở `c669825`. Chưa chạy web, chờ review lượt 1. [Bàn giao](handoff/TCWALL_TC2138.md)

27/12/2026 · TCVEH theo Testcases 21:38 trên `fix/tcveh-tc25` từ `14eb3e2`, đã gộp `integration/automation` `ba17d1e` ở `a6438a9`, `b8fda57` ở `28d79bb`, code `b1caa1b`, `7c91245`, `fca6ded`, `fe696bc`, `3d383cd`, `4604967`, `52efb60`, `6302145`, sửa R1–R14 của review lượt 1 (`57e334f`) ở `b7bcf55`, `ddccba6`, có 61/62 ca (054 chờ BA). Sửa 003, 013–018, 020, 028, viết mới 059–062. Bốn commit đầu cập nhật 001–058 theo sheet 25/12: thay 029, 048, 049, 051, 052, viết mới 053, 055–058. Build, 342/342 bài offline, dry-run 61 mã TCVEH (2 ca `manual`) và 817 bài toàn dự án (475 mã), secretScan đạt. Chưa chạy web, chờ review lượt 2, chưa tích hợp. 013 bước 7 chờ dev cấp tín hiệu cổng, trong lúc chờ hỏi người trực. 6 ca đăng ký xe cần `SF_TCVEH_CREATE_VEHICLES=true`, mỗi lượt để lại 12 xe. 059 còn bước 4, 6 vì chưa biết mở lượt xe ở màn nào thì đèn tắt. Ca có lượt xe cần dev phát, 059, 060 bật loa và đèn thật, 045 gửi một lệnh xóa: hỏi trước lần chạy đầu. TCDASH_040 làm tiếp sau khi nhánh này được gộp. Xem [TCVEH_TC2138](handoff/TCVEH_TC2138.md).

27/12/2026 · TCFMON theo Testcases 21:38 trên `sua/tcfmon-tc2138` từ `ba17d1e`, code `18d1822`, `e1f6eb4`, `a91ddf4`, `85e62d1`, `7d44cb8`, `3a397a8a`, đủ 25 ca. Gỡ 018, 021, 024, 025 cũ, sửa 003, 005, 007–009, 013, 016, 017, 020, 022, 023, viết mới 018, 021, 024, 025. Đã gộp `integration/automation` `3d1c87c` ở `cefd74e5`, sửa review lượt 1 (`5c7a629e`, Cần sửa) R1–R13 và viết tiếp 004, 006, 011, 012, 014, 015 ở `4344c663`, `407ea575`, `77b76232`. Build, 375/375 bài offline, dry-run 25 mã TCFMON và 843 bài toàn dự án (468 mã, không trùng), secretScan đạt. Chưa chạy web, chờ review lượt 2, chưa tích hợp. 005, 011, 012, 013, 015 đổi pipeline hoặc vùng thật nên chờ Q55. Q134 vướng phần badge của 016, 018, 021. Xem [TCFMON_TC2138](handoff/TCFMON_TC2138.md)

27/12/2026 · TCFPZ theo Testcases 21:38 trên `sua/tcfpz-tc2138` từ `3d1c87c6`, code `8d792cae`, `5bd229c4`, `b56b915c`, đủ 10 ca (001–010). Gỡ 011, 012 (điện thoại). 001–004, 006, 010 kiểm camera đã lưu vùng đặt mặt trước khi chạy, phân biệt với khai sai tên trường. 005, 007–009 TC không đổi nhưng có sửa code: trả vùng gốc rồi đọc lại API kể cả khi ca dừng giữa chừng, thiếu cấu hình của một bước không làm dừng các bước chỉ đọc. Cùng nhánh, `97f97a26` sửa R11–R13 của TCFACE và lỗi chờ khung xanh mất. Build, 363 bài offline, dry-run 10 mã TCFPZ, 46 mã TCFACE và 829 bài toàn dự án (466 mã, không trùng), secretScan đạt. Chưa chạy web, chờ review, chưa tích hợp. 007, 008, 010 ghi dữ liệu nên hỏi trước lần chạy đầu, chờ Q55. Xem [TCFPZ_TC2138](handoff/TCFPZ_TC2138.md).

27/12/2026 · Gộp TCFACE theo Testcases 21:38 (`05ea2d8a`, review Đạt lượt 2 `5aff8933`) vào `integration/automation` tại `7bced330`. Build, 346/346 bài offline, dry-run 814 bài (468 mã, không trùng) và secretScan đạt trên bản gộp. Chưa chạy web. Còn R11–R13 mức Thấp, sửa trước lần chạy web đầu.

27/12/2026 · Gộp TCCPB theo Testcases 21:38 (`a31583f`, review Đạt lượt 3 `f232117`) vào `integration/automation` tại `7825947`. Build, 316/316 bài offline, dry-run 784 bài (468 mã, không trùng) và secretScan đạt trên bản gộp. Chưa chạy web. Còn R19–R22 mức Thấp, R19 sửa trước lần chạy TCCPB_014 trên web.

27/12/2026 · Gộp TCCAM theo Testcases 21:38 (`b9153b4`, review Đạt lượt 3 `4650eb9`) vào `integration/automation` tại `47000c4`. Build, 258/258 bài offline, dry-run 727 bài (469 mã, không trùng) và secretScan đạt trên bản gộp. Chưa chạy web. Còn R14–R16 mức Thấp, R14, R15 sửa trước lần chạy TCCAM_015 trên web.

27/12/2026 · TCFACE theo Testcases 21:38 trên `sua/tcface-tc2138` từ `e03a20d`, code `68c0054`, `7704a35`, `416fdec`, `e85ce97`, `9e7bb59`, `4d68b59`, `76a70c4`, `6f753bf`, `e1b5fb0`, `90fe412`, `c5e32f3`, đủ 46 ca. Đã gộp `integration/automation` `b08babd` ở `a5a5a6a`, sửa review lượt 1 (`3a8e6b8`, Cần sửa) R1–R10 ở `253da32`, `1a04758`, `f6b0af4`, `6dfd459`: chỉ khóa hồ sơ do ca tạo, lấy tên từ API; 041 khóa hồ sơ đã thay ảnh; 046 chắc tên trường vùng rồi mới vẽ. Gỡ 7 ca cũ (016, 017, 019, 028, 043, 045, 046), sửa 28 ca, kiểm chuẩn bị 006, 009, viết mới 7 ca cùng các mã đó. Hồ sơ test nay nhận theo Full Name vì User ID do hệ thống sinh. Build, 261/261 bài offline, dry-run 46 mã TCFACE và 731 bài toàn dự án (470 mã), secretScan đạt. Chưa chạy web, chờ review lượt 2, chưa tích hợp. Câu hỏi: Q125 (010), Q126 (046), Q127, Q131, Q132 (bước khóa hồ sơ), Q130 (038, ca còn Blocked tới khi chốt). Xem [bàn giao](handoff/TCFACE_TC2138.md).

27/12/2026 · Gộp TCEDG theo Testcases 21:38 (`b633ac1`, review Đạt lượt 2 `06291b7`) vào `integration/automation` tại `305fbfd`, sau phần sửa lỗi Thấp đợt 1 `2cb5197`. Build, 231/231 bài offline, dry-run 701 bài (470 mã, không trùng) và secretScan đạt trên bản gộp. Chưa chạy web. TCEDG còn R12–R16 mức Thấp, sửa trước lần chạy web đầu.

27/12/2026 · Sửa lỗi mức Thấp của 4 module đã gộp trên `sua/loi-thap-dot1-tc2138` từ `ba17d1e`: TCROLE R1–R4 `be20438` (R1 sửa cả TCUSER_026, 029), TCUSER R11, R12, R14 `1422135`, TCEVT R20, R22 `fff2061`, TCDASH R15–R17 `ef2a9ef`, `5f4cfce`. TCEVT R21 chờ Q119. TCROLE_008 nay cần `SF_TCFACE_PIPELINE_DEDICATED=true`, chờ Q55. Build, 196/196 bài offline, dry-run 673 bài (477 mã, không trùng) và secretScan đạt. Chưa chạy web, chờ review, chưa tích hợp.

27/12/2026 · TCEDG theo Testcases 21:38 trên `sua/tcedg-tc2138` từ `e03a20d`, code `4640eb4`, `3f7d281`, `6dbf9d3`, đủ 20 ca. Gỡ 8 ca cũ (006, 007, 008, 010, 016, 017, 020, 021), đổi mã 023 → 006, 024 → 007, 025 → 008, 022 → 016, sửa 009, 012, 015, 018, viết mới 010, 017, 020. 013 không đổi TC nhưng phải sửa theo cách đo giờ mới. Review lượt 1 `6a8cf9f` kết luận Cần sửa (R1–R11), đã sửa cả 11 mục trên nền `ba17d1e` ở `817b8c6`, `ae13878`, `a615744`. Build, 222/222 bài offline, dry-run 692 bài (470 mã, không trùng) và secretScan đạt. Chưa chạy web, chờ review lượt 2, chưa tích hợp. 8 ca cần máy Edge cô lập và khóa `SF_EDGE_ISOLATED_CASE`, hỏi trước lần chạy đầu. 7 ca so giờ thao tác cần `SF_EDGE_SSH_ALIAS` để đọc giờ máy Edge. Xem [TCEDG_TC2138](handoff/TCEDG_TC2138.md).

27/12/2026 · Gộp TCROLE theo Testcases 21:38 (`27cb3d9`, review Đạt lượt 1 `775a690`) vào `integration/automation` tại `81dcb9f`. Build, 187/187 bài offline, dry-run 664 bài (477 mã, không trùng) và secretScan đạt trên bản gộp. Chưa chạy web. Còn R1–R4 mức Thấp, sửa trước lần chạy web đầu của TCROLE_005–011, TCUSER_026–029. TCROLE_008 chờ Q55 mới chạy web.

26/12/2026 · TCCAM theo Testcases 21:38 trên `sua/tccam-tc2138` từ `6f9678d`, code `8cc8d2a`, `2550cb1`, `545e41d`, có code 35/37 ca. Đã gộp TCNAV (`09756a9`) và sửa đủ K1, K2, R1–R9 của review lượt 1 cùng R6–R9 của TCNAV ở `b059227`, `9a41e0d`, `3af60e1`, `2f3def3`. Sửa R10–R13 của review lượt 2 ở `c004b38`, `267789b`, `d33b9b1`. Đã gộp `integration/automation` `e03a20d` và `sua/tcrole-tc2138` `27cb3d9`. Gỡ 013, 035, 036 cũ, sửa 002, 011, 015, 016, 017, 018, 027, 033, viết mới 013 (không nhóm nào xóa được camera) và 037 (một camera hai dịch vụ). 035, 036 mới chờ dev. Build, 214 bài offline, dry-run 35 mã TCCAM và 690 bài toàn dự án (476 mã), secretScan đạt trên bản đã gộp. Chưa chạy web, chờ review lượt 3, chưa tích hợp. 013, 016, 017, 027, 037 ghi dữ liệu nên cần hỏi trước lần chạy đầu. Xem [TCCAM_TC2138](handoff/TCCAM_TC2138.md).

26/12/2026 · TCROLE theo Testcases 21:38 trên `sua/tcrole-tc2138` từ `cbdde69`, đã gộp `integration/automation` `e03a20d` ở `ad1a248`, code `2e37aa2`, `7dbad4a`, `da840bd`, `8ffac5e`, `f520c14`, `a2eb3e7`, `becb5d5`, `06bfb97`, đủ 13 ca. Gỡ 014, 015 cũ, sửa 002, 005–008, 010, 011, 013, đổi tiêu đề 003, viết mới 004, 009. Phần quyền nay dùng chung một bộ: `PermissionMatrix` (11 chức năng) và `PermissionEditor` ở `tests/support`, bỏ bộ 6 quyền cũ. `requireDefaultOperator` cần khóa `SF_TCUSER_API_PERMISSIONS`, nên các ca kiểm quyền Operator của TCFACE, TCFMON, TCFPZ, TCVEH, TCPPE Blocked khi chưa khai. Build, 187/187 bài offline, dry-run 13 mã TCROLE và 664 bài toàn dự án (477 mã), secretScan đạt. Chưa chạy web, chờ review, chưa tích hợp. 004, 009 tạo tài khoản, 005–011 đổi quyền cả nhóm, 002 và 004 gửi lệnh xóa: cần bật khóa cấu hình và hỏi trước lần chạy đầu. Xem [TCROLE_TC2138](handoff/TCROLE_TC2138.md).

26/12/2026 · Gộp TCEVT (`3d1f2b7`, review Đạt lượt 3 `cecda03`) tại `f9eb0d5` và TCUSER (`cbdde69`, review Đạt lượt 2 `4ccc8b7`) tại `9026ef6` vào `integration/automation`. Bản gộp TCEVT: 145/145 bài offline, dry-run 612 bài. Bản gộp TCUSER: 161/161 bài offline, dry-run 638 bài (477 mã, không trùng). Build và secretScan đạt cả hai. Chưa chạy web. Còn lỗi Thấp TCEVT R20–R22, TCUSER R11–R14, sửa trước lần chạy web đầu.

26/12/2026 · TCUSER theo Testcases 21:38 trên `sua/tcuser-tc2138` từ `6f9678d`, code `19b5f39`, `aaeeb7d`, `335fd74`, `6a7bdae`, `2dbeb23`, `556965f`, `135b4e8`, đủ 29 ca. Gỡ 019 cũ, sửa 001–005, 007, 011, 024, 025, viết mới 006, 008, 013–021, 026–029. Đã gộp `integration/automation` `4356d5c` ở `d28519b`, sửa R1–R10 của review lượt 1 (`b6345b4`) ở `dc47bf3`, `9ac065f`, `8c0e7a7`, `93901e9`. Build, bài offline, dry-run và secretScan đạt. Chưa chạy web, chờ review lượt 2, chưa tích hợp. 013 chờ Q117: cần tài khoản Operator riêng ở `SF_TCUSER_DUPLICATE_USER`. 7 ca tạo tài khoản mà web không xóa được, 026–029 đụng quyền của cả nhóm, 008 và 019 gửi lệnh xóa, khóa: đều cần bật khóa cấu hình và hỏi trước lần chạy đầu. Xem [TCUSER_TC2138](handoff/TCUSER_TC2138.md).

26/12/2026 · TCCPB theo Testcases 21:38 ngày 25/12 trên `sua/tccpb-tc2138` từ `6f9678d`, code `044410e`, `3b872c8`, `32badfc`, `6d172f9`, còn 16 ca. Gỡ 012, 013 cũ (điện thoại), sửa 006 (không còn tải clip), viết mới 012 (ghi hình liên tục, không ai bật tắt được), 013 (hạn lưu), 014 (tự ghi lại), 015 (tệp hỏng, hết hạn), 016 (giờ trên video). 013–016 gắn `manual`. Sửa R1–R10 của review lượt 1 (`e3d323f`): code `d17ef05`, `4cc9e3b`, `f70c6cc`. Ngày 27/12 gộp `integration/automation` `ba17d1e`, sửa R12–R18 của review lượt 2 (`2f82619`): code `e31b814`, `e7856ae`, `b2dfcac`, `30aa025`, `2628d98`, `4443b97`, `48d9868`. Build, 256 bài offline, dry-run 16 mã TCCPB và 732 bài toàn dự án (476 mã), secretScan đạt. Chưa chạy web, chờ review lượt 3, chưa tích hợp. 012–015 đổi dữ liệu hoặc môi trường nên cần hỏi trước lần chạy đầu. Xem [TCCPB_TC2138](handoff/TCCPB_TC2138.md).

26/12/2026 · Gộp TCDASH theo Testcases 21:38 (`f9836eb`, review Đạt lượt 2 `5d2fc6d`) vào `integration/automation` tại `4045133`. Build, 117/117 bài offline, dry-run 585 bài (468 mã, không trùng) và secretScan đạt trên bản gộp. Chưa chạy web. TCDASH_040 chờ gộp TCVEH, sửa R15–R17 cùng lượt đó, trước khi chạy 032 trên web.

26/12/2026 · Gộp TCNAV theo Testcases 21:38 (`3ee0efc`, review Đạt lượt 2 `edb8dc7`) vào `integration/automation` tại `e742f41`. Tổng 20 module, 473 TC_ID. Build, 87/87 bài offline, dry-run 555 bài (468 mã, không trùng) và secretScan đạt trên bản gộp. Chưa chạy web. Còn 4 lỗi Thấp R6–R9 ở phần kiểm lệnh xóa dùng chung `RefusedDeletes`, sửa trước khi TCCAM và TCROLE dùng.

25/12/2026 · TCNAV theo Testcases 21:38 trên `sua/tcnav-tc2138` từ `6f9678d`, code `d57c9c1`, `b3ea756`, `b17f1fc`, `cee630e`, `ddb7fcf`, sửa theo review lượt 1 ở `0a82a2a`, `bc164f5`, `3b75e40`, còn 15 ca. Gỡ 013 cũ và 016–019, sửa 004, 006, 009, 012, viết mới 013 (không có thao tác xóa, API từ chối lệnh xóa). Build, 87 bài offline, dry-run 15 mã TCNAV và 555 bài toàn dự án (468 mã), secretScan đạt. Chưa chạy web, chờ review lượt 2, chưa tích hợp. 013 gửi lệnh DELETE nên cần hỏi trước lần chạy đầu. Ca kiểm API từ chối DELETE ở module khác dùng `tests/support/RefusedDeletes`. Xem [TCNAV_TC2138](handoff/TCNAV_TC2138.md).

26/12/2026 · TCDASH theo Testcases 21:38 trên `sua/tcdash-tc2138`, code `b855012`, `6420ccb`, `883351b`, `1ed7590`. Còn 41/42 ca: gỡ 5 ca cũ, đổi mã 041 → 037, sửa 25 ca, kiểm chuẩn bị 013, viết mới 029, 038, 039, 041, 042. TCDASH_040 chờ gộp `fix/tcveh-tc25`. Review lượt 1 `1cf85e6` Cần sửa, đã sửa R1–R14 ở `af24b13`, `0ddb03e`. Thêm khóa `SF_DASH_PIG_SESSIONS_EN`, `SF_DASH_BIO_SPRAY_COLUMN`. Build, 100 bài offline, dry-run 572 bài (472 ca có TC_ID) và secretScan đạt. Chưa chạy web, chờ review lượt 2, chưa tích hợp. Xem [bàn giao](handoff/TCDASH_TC2138.md).

25/12/2026 · Cập nhật code theo bản Testcases 21:38 (557 TC), tag trước khi sửa `truoc-cap-nhat-tc-2512`. Đã gộp vào `integration/automation`: TCCOMPAT 8 ca (`19e9628`, review Đạt `d827e95`), TCSEC 4 ca (`37b3bd6`, review Đạt lượt 3) và phần dùng chung [NEN_CHUNG](handoff/NEN_CHUNG_TC2138.md) (`a414db7`, review Đạt `f49fd3a`). Tổng 20 module, 477 TC_ID. Build, 70 bài offline, dry-run 542 bài (472 ca có TC_ID) và secretScan đạt, chưa chạy web. Tiếp theo: TCNAV, TCEVT.

25/12/2026 · Phần dùng chung theo Testcases 21:38 trên `fix/nen-chung-tc2138`, code `a414db7`: rửa xe 1 kết quả chung cho mỗi lượt, payload event chỉ nhận 4 mức, bỏ box "New Events" ở `EventsPage`. TCUXUI_026 đo box "False Positive Rate". Dry-run 542 bài, 472 mã, offline 70/70. Chưa chạy web, chờ review. Việc để lại cho module ở [NEN_CHUNG_TC2138](handoff/NEN_CHUNG_TC2138.md).

25/12/2026 · Gộp `fix/tclog-tc25` 4385764 (review `919a855`), `fix/tcuxui-tc25` fa64091 (review `a9669ac`), `fix/tc25-ins-dash-cpb-veh` 2214c2a (review `9e65d72`) và `fix/tclang-tc25` 7d7dbee (review `5276b55`) vào `integration/automation`, tổng 18 module, 465 TC_ID. Cả bốn review Đạt ở mức code. Compile, dry-run 515 bài (460 ca có TC_ID, 5 ca TCLOG gắn `manual`), 55 bài offline và secretScan đạt trên bản gộp, chưa chạy web. Các dòng "chưa tích hợp", "chờ review" của bốn nhánh này ở dưới là trạng thái trước khi gộp.

25/12/2026 · `fix/tclog-tc25` từ `1486aaa`, code `a1ca661`. 30/34 TC TCLOG có code theo sheet mốc 16:30 ngày 25/12: sửa 003, 004, 025, 026, 031, cập nhật DisplayName 5 ca, thêm 033, 034 (`partial`, `manual`). 027–030 nay là ca MFA, đã xóa code mobile cũ, chờ BA và dev. Đã xử lý R1–R4 của review lượt 1. Compile, 25 bài offline, dry-run 495 bài (470 TC_ID) và secretScan đạt. Chưa chạy web, chờ review lượt 2, chưa tích hợp. Xem [TCLOG_TC25](handoff/TCLOG_TC25.md).
25/12/2026 · TCUXUI đối chiếu với sheet hiện tại trên `fix/tcuxui-tc25`, code `82a3070`, `fa228cf` và `6d54107`, còn 30 ca. Đổi mã 033 → 029, 036 → 030, xóa 6 ca mobile. Đã sửa R1–R6, R8, R9 của review đầu (Cần sửa) và viết lại 018 theo mốc TC 16:30. R7 không còn áp dụng. Review lượt 2 Đạt, đã sửa thêm R10–R12 mức Thấp. Compile, dry-run 30 mã và secretScan đạt. Chưa gộp, chưa chạy web. Xem [bàn giao](handoff/TCUXUI_TC25.md).
25/12/2026 · Nhánh `fix/tc25-ins-dash-cpb-veh` từ `3df209b`, code `b5bff04`, `1a8306e`, `6b95724` (sửa R1–R7), sửa TCINS_008, 010, 011, TCDASH_026, TCCPB_010, TCVEH_017, 020 theo Testcases mốc 16:30 ngày 25/12/2026. TCINS kiểm 30/38 camera và bước loa, đèn. TCVEH đo 4 box ở AI Events thay cho box "New Events". TCVEH_015 đổi lời nhắn cho dev. TCVEH_002, 018 sửa ô "Unknown Plates". Code `TCVEH_029` còn là kịch bản Export đã bỏ, cần viết lại. Compile, 27 bài offline, dry-run và secretScan đạt. Chờ review lượt 3, chưa tích hợp, chưa chạy web. Xem [bàn giao](handoff/TC25_INS_DASH_CPB_VEH.md).
25/12/2026 · TCLANG đối chiếu với sheet hiện tại trên `fix/tclang-tc25`, code `7f71036`, `d7089fc`, `13e9d49`, `992e25d`, còn 21 ca. Xóa 4 ca mobile 021–024 cũ, đổi mã 025 → 021, sửa 002–005, 007, 008, 013, 016, 017, 019, 020. Đã gộp `fix/admin-token`. Đã theo 001, 003, 013, 016 sửa trên sheet. Review lượt 1 (`411b663`) Cần sửa, đã sửa R1–R10. Review lượt 2 (`17d109f`) Cần sửa, đã sửa R11, R12, chờ review lượt 3. Compile, 33 bài offline, dry-run 21 mã và secretScan đạt. Chưa gộp, chưa chạy web. Xem [bàn giao](handoff/TCLANG_TC25.md).

24/12/2026 · Gộp `tcfpz` 1ffaa52, `tcfmon` 990741f, `tcrole` 3eb1b51, `tcpig` 4934fd8 và `fix/tcwall-complete23` 711c061 vào `integration/automation`, tổng 18 module, 477 TC_ID. `AppTest` và `PigCountingApiClient` giữ hàm của cả hai nhánh. Compile, dry-run 498 bài (475 ca có TC_ID), 20 bài offline và secretScan đạt trên bản gộp, chưa chạy web. Các dòng "chưa tích hợp" của năm nhánh này ở dưới là trạng thái trước khi gộp.

24/12/2026 · TCFACE_001–046 có code trên nhánh `tcface` (từ `456a521`), 7 ca partial (009, 019, 025, 040, 043, 045, 046). Compile, dry-run, đối chiếu ID và secretScan đạt. Đã sửa R26, R27 ở `f8d86f2` (cách tìm ô file trong tab Batch Upload), R28 ở `518d4c6`, R31 ở `7232c08` (045, 046). Đã gộp vào `integration/automation`, tổng 14 module, 398 TC_ID, dry-run bản gộp đạt. Chưa chạy ca nào trên web. Phần dùng chung của trang xe và trang FaceID chuyển sang `pages/common` và `AccessTestSupport`. Kết luận review ở `handoff/REVIEW_TCFACE_001_046.md`: Đạt lượt 6 `fc42190`, còn R29, R33 mức Thấp. Xem [bàn giao](handoff/TCFACE_001_046.md) về 63 khóa cấu hình, người trước camera và các điểm lệch chờ Rin chốt. Chưa chạy 026–030, 035, 036 trước khi chốt Q1 (một khuôn mặt có được nhiều hồ sơ không).

23/12/2026 · Gộp `fix/tccam-complete22`, `tcveh` và `fix/tcins17` vào `integration/automation`, tổng 13 module, 352 TC_ID. `BaseApiClient.put` giữ một bản nhận cả chuỗi JSON và object, thêm `delete`. TCINS_007 giữ kiểm đủ 12 mục và mở từ URL gốc. Mã PB trùng đổi thành PB-065–067 (Camera) và PB-068 (TCINS). Compile, dry-run 350 ca mặc định và secretScan đạt, chưa chạy web.

23/12/2026 · Camera Management có code 36/36 TC_ID trên fix/tccam-complete22, gồm 15 mã mới và 21 mã đã đối chiếu. Code `e4f64ee`, review `a99629a` Đạt ở mức code sau R1–R13. Compile, kiểm diff, đối chiếu ID và secretScan offline đạt. Cả 36 ca chưa chạy theo yêu cầu Rin. Còn đối chứng preview trước lưu của 033 và cử chỉ trên thiết bị thật ở 035–036. Xem [CAM_COMPLETE22](handoff/CAM_COMPLETE22.md).

22/12/2026 · CAM22 rà 66 dòng live, 47 ca được thu trong dry-run (thêm 19), 19 chưa có auto. Chưa chạy QA. Xem [CAM22](handoff/CAM22.md).

21/12/2026 · [TCINS, TCLOG, TCUXUI, TCNAV](handoff/SHARED21.md) · Khóa số mục System Admin ở 12, giới hạn hai lần sai cho TCLOG_008 và kiểm nhóm dịch vụ TCNAV_015. Dry-run 96 ca mặc định, chưa chạy QA.

21/12/2026 · [Rà source sidebar](handoff/SIDEBAR_12_SOURCE.md) bổ sung TCINS_007/009 và TCUXUI_006 trên fix/sidebar-12-dec21. Code 31d6308, review 237af95 Đạt, chưa chạy web.

21/12/2026 · [Sidebar 12 mục](handoff/TCUXUI_12_DEC21.md) thay yêu cầu 13 mục. Đã rà 546 TC, sửa 6 TC và đồng bộ code trên fix/sidebar-12-dec21. Dry-run nhận 36 TCUXUI, chưa chạy web. Code `eabf432`, review `2d3f05c` Đạt. Đã tích hợp cùng TCUXUI_036 và bản rà source tại `e3acdd2`.

21/12/2026 · fix/tcuxui-menu13 từ d7c9352 sửa 7 ca desktop. Code `ae11bf2`, review `33cf2d3` Đạt. Compile, 35 mã dry-run, 41 fixture, 12 kiểm tra DOM offline và secretScan đạt. Chưa chạy web. Xem [bàn giao](handoff/TCUXUI.md) về 6 ca lệch số mục ở mốc sidebar. Trên feat/tcuxui-036 đã thêm [TCUXUI_036](handoff/TCUXUI_036.md), compile và dry-run đủ 36 mã, code `c2363e9` review Đạt `35b84e4`. Chờ 19 trường GEN-14, thiếu thì Skip trước đăng nhập. Chưa chạy nghiệp vụ.


Cập nhật 16/12/2026 · Tổng hợp automation trên nhánh integration/automation.

Đầu mỗi topic mới: đọc file này, rồi `PLAYBOOK.md` và `handoff/README.md`. File này ghi đè các chỗ `KE_HOACH_SUA_PROJECT.md` mô tả khác.

Dùng [Tổng hợp automation](TONG_HOP_AUTOMATION.md) để báo cáo coverage và kết quả review theo module, kể cả các nhánh chưa tích hợp.

## 1. Tóm tắt

- 17/12/2026 · `fix/tcins17` từ `d7c9352`. [Rà TCINS_001–011](handoff/TCINS_001_011.md) sau tích hợp. Đã sửa kiểm ngày hết hạn, TLS sau tải lại, duyệt sidebar, Dashboard offline và lựa chọn sắp xếp. Compile, hai dry-run 11 mã và quét quy tắc đạt. Chưa chạy nghiệp vụ. Đã tích hợp ngày 23/12/2026, sidebar giữ 12 mục theo quyết định ngày 21/12.

- Giai đoạn 1 (dựng lại project) xong: Kotlin + Playwright for Java + JUnit 6, Gradle Kotlin DSL; đã dọn code thừa, dependency không dùng, thư mục rỗng.
- TCUXUI nhóm 1 (TCUXUI_001–012) đã automate: **8 Pass · 3 Fail (lỗi sản phẩm / dữ liệu) · 1 Skip (`manual`)**.
- Mỗi yêu cầu viết automation cho một module có hai agent theo AGENTS.md.
- TCLOG có 32 TC theo Testcases live ngày 18/12/2026. Sau review `f8e1808`, nhánh `fix/tclog-live` đã sửa luồng dùng lại form, kiểm nội dung khi hết phiên và dò body đăng nhập trong Console. Review `8eac9fa` của `bc05594` Đạt phần sửa vòng 2. Cả 30 ca mặc định Fail do không kết nối được máy chủ sau 3 lần. Chưa kiểm được nghiệp vụ. TCLOG_026 còn R2, TCLOG_032 còn phần Chrome Password Manager kiểm tay. [Bàn giao TCLOG](handoff/TCLOG_LIVE_18.md)
- Rà chất lượng code toàn project ngày 02/12/2026: gộp code trùng (token, danh sách user, đọc JSON, nhóm màu, hình học), xóa code chết, bỏ URL viết cứng, thêm bước quét lộ mật khẩu `:tests:secretScan` tự chạy sau mỗi lần test. Quy tắc cho mọi module sau: `AGENTS.md`, mục "Bảo mật" và "Chất lượng code".
- TCNAV còn 15 TC theo Testcases 21:38 ngày 25/12/2026, xem [TCNAV_TC2138](handoff/TCNAV_TC2138.md). Trạng thái cũ của bản 19 TC theo sheet ngày 02/12/2026: Nhóm 1 (`TCNAV_001–008`, điều hướng desktop) đã review Đạt. Nhóm 2–4 (`TCNAV_009–019`, thời gian, xác nhận thao tác, mobile) đã có test, xử lý R1–R6 của lượt review đầu và chờ xác minh độc lập. 013 và 015 bàn giao với phần tự động còn chờ fixture/API.

- TCDASH_001–036 có test trên nhánh tcdash (baseline TCNAV 56b5a14). Compile đạt. Lượt code cuối lúc 15:01–15:03 ngày 03/12/2026 có 0 Pass, 6 Fail, 0 Skip và 30 Blocked. Kiểm riêng 024 lúc 14:57–14:58 chỉ còn lệch thứ tự nhóm. Secret scan đạt. Tiến độ đối chiếu độc lập và điều kiện fixture ở handoff/TCDASH_001_036.md và báo cáo review.
- TCLANG có 24 test trên Testcases dòng 126–149, chia ba nhóm chạy độc lập. Cần fixture MQTT cho 002, 013–016 và camera tên pha Việt/Anh cho 018. Bản sửa 08/12 duyệt 12 trang và các tab ứng dụng trong 019–020. Phần kiểm bằng mắt vẫn theo sheet.
- TCCPB có 16 ca theo Testcases 21:38 ngày 25/12/2026, xem [TCCPB_TC2138](handoff/TCCPB_TC2138.md). Trạng thái cũ của bản 13 ca: TCCPB_001–013 đã tích hợp từ `tccpb`, theo Testcases dòng 236–248 ngày 08/12/2026. Các profile chạy có desktop, Android Chromium và iOS WebKit. [Bàn giao TCCPB](handoff/TCCPB_001_013.md)

- 26/12/2026 · TCEVT theo bản 21:38 ở nhánh `sua/tcevt-tc2138`, code `b0c2e4d`: 38 mã, sửa 14, viết mới 032, 033, 035–038, 5 ca `manual`. Review lượt 2 `3b2d6c6` cần sửa, đã sửa R13–R19 và phần còn lại của R6, độ lệch bấm giờ còn chờ Q109. Dry-run đủ 38 mã, 115 bài offline đạt, chưa chạy web, chờ review lượt 3. [Bàn giao](handoff/TCEVT_TC2138.md)
- TCEVT_001–033 đã tích hợp từ `tcevt`, package `tests.events` và tag `TCEVT`. Điểm dừng về broker, camera thứ hai, nguồn AI cô lập, môi trường rỗng, mẫu P95 và clip bằng chứng ghi cùng kết quả từng nhóm. [Bàn giao TCEVT](handoff/TCEVT_001_033.md)
- TCWALL có 16 ca theo Testcases 21:38 ngày 25/12/2026, xem [TCWALL_TC2138](handoff/TCWALL_TC2138.md). Trạng thái cũ của bản 17 ca: TCWALL_001–007 đã tích hợp từ `tcwall`, package `tests.wall`, tag `TCWALL`. Đã xác minh và cấu hình hai mã camera Online/Offline cùng trường `status` khớp web. Chờ gán Edge, xác nhận luồng hình của camera Online và phụ đề EN cho TCWALL_001. [Bàn giao TCWALL](handoff/TCWALL_001_007.md)
- 23/12/2026 · `fix/tcwall-complete23` bổ sung TCWALL_008–010, 015 và rà đủ 13 ca cũ theo Testcases dòng 227–243. Cả 17 ca **Chưa chạy**. Thử nghiệm QA cần fixture phần cứng có Edge, phiên cô lập, endpoint bằng chứng PPE Low/Pig Counting và nhãn EN do dev xác nhận. [Bàn giao WALL_COMPLETE23](handoff/WALL_COMPLETE23.md)

Lượt code TCEVT sau kiểm và chạy lại riêng 002, 009 có **4 Pass · 4 Fail · 0 Skip · 25 Blocked**. Compile và Secret scan đạt. Broker chưa nhận CONNECT dù API nhận camera FaceID. Xem bảng kết quả, điều kiện fixture và các lệch Expected trong file bàn giao TCEVT.

- TCCAM có code 35/37 ca theo Testcases 21:38 ngày 25/12/2026, xem [TCCAM_TC2138](handoff/TCCAM_TC2138.md). Trạng thái cũ của 8 ca đầu: TCCAM_001–008 đã tích hợp từ `tccam`, theo Testcases A249:I256 ngày 08/12/2026. Code lượt 3 đã sửa R1–R9, compile và Secret scan đạt. Package và tag đều 0 Pass, 5 Fail, 0 Skip, 3 Blocked. Thiếu fixture Edge, NVR, pipeline và một số nhãn EN do dev xác nhận. Review lượt 3 kết luận Đạt. [Bàn giao Camera Management](handoff/TCCAM_001_008.md)

- TCINS_001–011 đã tích hợp từ `tcins` ở `9f7aceb`, theo Testcases dòng 29–39 ngày 16/12/2026. Compile và Secret scan đạt. Cả package và tag chọn 11 ca. Web test có 009 Fail về nhãn nhóm quyền trên thẻ (bước 5, 9) và 007 Blocked chờ allowlist/camera. Các ca còn lại chờ hai môi trường chính thức, hợp đồng API và phối hợp trại. Review lượt 2 xác nhận R1–R5 đã sửa, kết luận Đạt trên `310b06f`. Báo cáo review ở `322cfc8`. [Bàn giao Installation & Setup](handoff/TCINS_001_011.md), [Review TCINS](handoff/REVIEW_TCINS_001_011.md)

- TCUSER có 29 ca theo Testcases 21:38 ngày 25/12/2026, xem [TCUSER_TC2138](handoff/TCUSER_TC2138.md). Bản đợt 1 theo sheet cũ có 15/31 ca, tích hợp từ `tcuser` ngày 22/12/2026, chưa chạy trên QA. [Bàn giao đợt 1](handoff/TCUSER_001_031.md)

- TCVEH có code 61/62 ca theo Testcases 21:38 ngày 25/12/2026 trên `fix/tcveh-tc25`, chờ review lượt 2, xem [TCVEH_TC2138](handoff/TCVEH_TC2138.md). Bản 52 ca theo sheet cũ đã tích hợp ngày 23/12/2026, chưa chạy ca nào trên web. [Bàn giao cũ](handoff/TCVEH_001_052.md)

### Phạm vi bản tích hợp

Ngày 16/12/2026, JUnit dry run nhận **238 TC_ID duy nhất thuộc 11 module**, gồm 227 mã đã đối chiếu ngày 15/12 và 11 mã TCINS. Gradle build và `:tests:secretScan` đạt.

| Module | TC_ID có code | Nguồn tích hợp |
|---|---:|---|
| TCLOG | 31 | tclog-n2-n5 và báo cáo review lượt 3 |
| TCUXUI | 35 | Nhóm 001–012 trên master và phần 013–035 từ worktree gốc |
| TCNAV | 19 | tcnav |
| TCLANG | 24 | tclang |
| TCDASH | 36 | tcdash |
| TCEVT | 38 | `sua/tcevt-tc2138` `b0c2e4d`, chờ review lượt 3 và gộp. Bản trước `tcevt` · merge `ae7117a` |
| TCCPB | 13 | `tccpb` · merge `036942c` |
| TCWALL | 16 | `sua/tcwall-tc2138` `03afccc`, chờ review và gộp. Bản trước `tcwall` · `e632dd0` |
| TCCAM | 8 | `tccam` · `2771083` |
| TCEDG | 21 | `tcedg` · `564f8cf` |
| TCINS | 11 | `tcins` · `9f7aceb` |

Mốc tích hợp 03/12 có 145 TC_ID. Bản 08/12 bổ sung 46 TC_ID từ TCEVT và TCCPB. Bản 15/12 bổ sung 36 TC_ID từ TCWALL, TCCAM và TCEDG. Bản 16/12 bổ sung 11 TC_ID từ TCINS. TCLOG_026 vẫn còn phạm vi `partial`. Xem phạm vi và kết quả chạy mới nhất trong [Tổng hợp automation](TONG_HOP_AUTOMATION.md).

Smoke bản gộp 22:34:47–22:35:25 GMT+7 ngày 03/12/2026 có 6 Pass và 2 Fail. Các ca Pass là TCLOG_003, 031, TCUXUI_001, 029, TCLANG_005, 012. TCNAV_001 ghi lỗi Console và TCDASH_001 ghi lỗi Console cùng tên trường API lệch Expected. Compile và secretScan đạt. Lượt smoke đại diện cho cả năm module.
## 2. Đã làm

| Commit | Nội dung |
|---|---|
| `622e84a` | Automate TCUXUI nhóm 1; quy trình Claude/Codex (`AGENTS.md` là luật chung, `CLAUDE.md` nạp lại, thư mục `handoff/`) |
| `0089452` | Dọn code: xóa ~1.350 dòng (file, hàm không ai gọi), bỏ dependency không dùng (`datafaker`, `kotlin-test`, `gson` ở `data`/`tests`), JUnit/Allure chỉ khai báo ở `:tests`, xóa thư mục rỗng, `.kotlin` chuyển vào `build/kotlin` |
| `cca0661` | Che mật khẩu trong trace: `TraceRedactor` chạy trong `BrowserConfig.stopTracing`, che mọi giá trị `*_PASS`, che không hết thì xóa trace; bỏ `withoutTracing` (PB-014, PB-015) |
| `84fe50a` | Report Allure HTML (plugin `io.qameta.allure` 4.3.1, Allure 2.46.2); sửa chờ chuyển màu nút ngôn ngữ (TCUXUI_004, PB-009); file bàn giao `handoff/TCUXUI_N1.md` |
| `50ea3d2` | ChatGPT automate TCLOG_001–007 (`LoginSessionTest`, `LoginPage`, `UserApiClient`, `LoginResponseSpec`); bàn giao `handoff/TCLOG_N1.md` |
| (02/12) | Rà chất lượng code: `BasePage.waitUntil` gộp `waitUntilTrue`; `LoginPage.login` (nuốt `TimeoutError`) gộp vào `loginAndWait`; đọc JSON gom về `api/spec` (`LoginResponseSpec`, `UserListSpec`, `JsonFields`); nhóm màu vào `CssColor.Rgba` (`isRed`, `isGray`, `isDark`, `isBlue`); hình học vào `tests/support/Boxes.kt`; `AppTest.userDirectory`, `assertColor`; `BaseApiClient` che lỗi mạng (PB-018); `SF_URL` bắt buộc, `codegen` đọc qua `EnvConfig`; bỏ áp plugin Kotlin 2 lần; thêm `core/tools/SecretScan` (PB-017) |
| `1cd04e3` | Khôi phục dữ liệu biên TCLOG_013 theo sheet, sắp xếp hàm public của `LayoutPage` và tắt ảnh, video cho TCLOG. Đã push nhánh `tclog-n2-n5`, xác minh cùng hash ở repo 47 (công ty) và 8885 (cá nhân). `Secret scan: đạt`. |
| `1e1560c` | Báo cáo `handoff/REVIEW_TCLOG_N1_N5.md`, mục Lượt 3. Commit review cục bộ ở worktree `SwineFarm-claude`. |

## 3. Trạng thái code

- Cấu trúc module, file: `structure.md`. Lệnh cài đặt, chạy: `README.md`.
- Thư viện ghim (`gradle/libs.versions.toml`): Kotlin 2.3.21, Playwright 1.60.0, JUnit 6.1.0, HiveMQ 1.4.2, Gson 2.14.0, Allure Java 2.35.2, Allure report 2.46.2 (plugin 4.3.1), slf4j 2.0.18, logback 1.5.34. JDK 25.
- Lệnh hay dùng:
  - Cả module: `gradlew.bat :tests:test -PincludeTags=TCUXUI` hoặc `gradlew.bat :tests:test -PincludeTags=TCNAV`.
  - Camera Playback: `gradlew.bat :tests:test -PincludeTags=TCCPB` (không gồm 013–016 vì gắn `manual`) hoặc `gradlew.bat :tests:test --tests "com.nextrobotics.swinefarm.tests.playback.*"`.
  - 1 TC: `gradlew.bat :tests:test --tests "*LayoutUxUiTest.TCUXUI_002" -PSF_HEADLESS=false`
  - Chạy lại khi code không đổi: thêm `--rerun`
  - Report: `gradlew.bat :tests:allureReport` → `tests/build/reports/allure-report/allureReport/index.html`
  - Quét lộ mật khẩu: `gradlew.bat :tests:secretScan` (tự chạy sau `:tests:test`; chạy thêm trước mỗi commit)
- Bảo mật: mật khẩu chỉ ở `.env` (git bỏ qua); trace lưu ra đĩa đã che `*_PASS`; `secretScan` ngày 02/12: 4 khóa mật khẩu, 0 rò rỉ trong code, tài liệu, `reports/` (gồm 7 trace), kết quả test.

## 4. Kết quả test (02/12/2026 14:27, headless, code sau khi rà chất lượng)

TCUXUI (code 009, 010, 012 vẫn theo requirement cũ, xem mục 7.10):

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| 001, 003, 004, 005, 006, 007, 008, 011 | Pass | |
| 009 | Pass | Bản code cũ (chưa kiểm #FB2C36) |
| 012 | Pass | Bản code cũ 7 bước; lần chạy 01/12 lỗi bước 5 (F5), nay sidebar về mặc định |
| 002 | Fail | Bước 4: header cao 61 px, Expected 64 px — lỗi sản phẩm (như 01/12) |
| 010 | Fail | Bước 5: thẻ tài khoản "Admin User" / "Biosecurity Officer", User Management ghi họ tên "Farm Manager" — dữ liệu hoặc lỗi sản phẩm (như 01/12) |

TCLOG N1 (code ChatGPT, lần đầu chạy được; trước đó web rớt mạng):

| TC_ID | Kết quả | Ghi chú |
|---|---|---|
| 003, 004, 007 | Pass | |
| 001 | Fail | Bước 1: nền trang đăng nhập #FFFFFF, test cần nền tối — cần đối chiếu Expected trên sheet |
| 002 | Fail | Bước 4: `formFitsCard` false ở VI |
| 005 | Fail | Bước 4: Username viết hoa có khoảng trắng 2 đầu không vào `/` trong 10 giây |
| 006 | Fail | Bước 5: nền ô lỗi #F9FAFB, Expected #FEF2F2 |

4 ca TCLOG lỗi chạy lại trên code gốc `50ea3d2`: lỗi y hệt (cùng bước, cùng giá trị), không do lượt rà code. Chưa phân loại lỗi test hay lỗi sản phẩm: làm trong lượt review TCLOG_N1 (`handoff/REVIEW_TCLOG_N1.md`).

### TCLOG sau review N1–N5 ngày 02/12/2026, 17:21 ICT

`-PincludeTags=TCLOG` chọn 29 ca · **20 Pass · 8 Fail · 1 Skip**. 2 ca `manual` không nằm trong lượt chạy. TCLOG_005 mới, TCLOG_008 khi tắt trace và bước tự động của TCLOG_031 đều Pass. WebKit kết thúc lượt chạy sau điều chỉnh teardown. `Secret scan: đạt`. Chi tiết từng ca và các mục còn mở ở `handoff/TCLOG_N2_N5.md`.

### TCNAV nhóm 1 (Chrome headless ngày 02/12/2026)

Lượt code sau sửa R4 có **1 Pass · 3 Fail · 0 Skip · 4 Blocked**, compile đạt, `Secret scan: đạt` (4 khóa). TCNAV_001 Pass ở lượt này và từng Fail do lỗi Console trong tab mới, TCNAV_004 quay lại Camera Management sau đăng nhập, TCNAV_007–008 thiếu trang 404 có điều khiển về Dashboard. TCNAV_002, 003, 005 chờ `SF_CAMERA_ID`. TCNAV_006 chờ `SF_SESSION_TTL_MINUTES`. Review lượt 1 (`02fa72e`) yêu cầu chỉnh vùng nội dung 404 và tín hiệu tải Camera Wall. Lượt 2 (`7da6cb3`) ghi TCNAV_001 Pass/Fail/Fail, xác nhận R1–R2 và nêu R4 về điều kiện trước F5. Bản sửa Camera Wall lấy trạng thái trước F5 làm mốc khi có, rồi xác nhận kết quả sau F5. Chi tiết tại `handoff/TCNAV_N1.md`.

### TCNAV nhóm 2–4 (Chrome và WebKit headless ngày 02–03/12/2026)

Hai lượt code chạy đủ 11 ca trước và sau sửa R1–R6 cùng có **0 Pass · 1 Fail · 0 Skip · 10 Blocked**, compile đạt và Secret scan đạt (4 khóa). TCNAV_012 bước 7 xác nhận camera còn ở `items[].id`. Contract `cameraId` của sheet hiện chưa có trong API. TCNAV_013 qua phần kiểm trước xóa và chờ fixture được phép xóa cùng POST phục hồi. TCNAV_015 chờ fixture dịch vụ và GET container, schema trạng thái/S0/R0. Tám ca khác chờ `SF_CAMERA_ID`. Bản sửa yêu cầu control All time thật, đọc đúng items[0], kiểm hình học trên chuông, trạng thái nút restart, thông báo 404 và trạng thái trước khi đổi. Chi tiết trong `handoff/TCNAV_N2_N4.md`.

### TCLANG (Chrome, Android Chromium, WebKit, 03/12/2026)

Chạy đủ ba nhóm nối tiếp trên worktree `SwineFarm-tclang`. Compile và secretScan đạt. Lượt code sau sửa review có **7 Pass · 11 Fail · 0 Skip · 6 Blocked**. 012 đạt sau khi chọn đúng tab Xác minh khuôn mặt. Kết quả từng ca, điểm dừng, cách chạy và phần rà tay theo sheet ở `handoff/TCLANG.md`. 024 cùng với 021–023 kiểm drawer và bố cục trên giả lập. Hồ sơ Chrome của 005 nằm trong thư mục tạm và được dọn sau test. 006 chỉ thu HTTP status và tên trường cấp ngoài của payload.

### TCCPB (Chrome, Android Chromium, WebKit iOS ngày 07/12/2026)

Lượt nhóm code trên tccpb có **0 Pass · 2 Fail · 0 Skip · 11 Blocked**. Compile và Secret scan đạt. 001 lệch phụ đề và khung phát khi chưa chọn camera. 002 lệch thông báo player và nhãn lịch khi đổi VI. 012–013 qua bước mở trang và bố cục dọc, chờ fixture bước 3. Khảo sát riêng hai khu vực xác nhận contract GET camera trả `id` ở nơi sheet đòi `cameraId`. Xem mốc giờ GMT+7, từng bước và dữ liệu chạy lại trong `handoff/TCCPB_001_013.md`.

Review lượt 2 kết luận Đạt sau khi xử lý R1–R5 về phục hồi workspace, chữ EN sót, hình học điều khiển, nhãn đếm đoạn và mốc Media. [Review TCCPB lượt 2](handoff/REVIEW_TCCPB_001_013.md#lượt-2)

### TCWALL nhóm 001–007 (Chrome headless ngày 08/12/2026)
Lượt đầu dừng trước bước 1 vì chưa có mã fixture. Lượt sau khi cấu hình hai mã đã xác minh và chạy lại cả package lẫn tag vẫn có **0 Pass · 0 Fail · 0 Skip · 7 Blocked**. Hai camera đúng trạng thái theo web và API, còn thiếu Edge. API lúc 16:03 trả 11 camera Online và 1 Offline, tất cả chưa gán Edge. Compile và Secret scan đạt. Quan sát hình 10 giây chỉ là khảo sát trước điều kiện chạy. Xem thời gian, bước dừng và trường API tại [bàn giao TCWALL](handoff/TCWALL_001_007.md).

### TCEDG (Chrome, Android Chromium và iOS WebKit ngày 09/12/2026)

TCEDG_001–021 ở nhánh `tcedg`, baseline `c557b6f4`. Testcases chuyển từ dòng 283–303 sang 288–308, đối chiếu 14:53:26 GMT+7 xác nhận A–I giữ nguyên. Nhóm chạy qua package `tests.edge` hoặc tag `TCEDG`. Lượt tag trước review 09:55:27–09:59:42 GMT+7 có 3 Pass, 9 Fail, 0 Skip và 9 Blocked. Lượt code sau sửa review 1 lúc 14:36:30–14:40:27 GMT+7 kiểm lại 15 ca, có 4 Pass, 6 Fail, 0 Skip và 5 Blocked. TCEDG_011 Pass sau sửa ánh xạ nhóm API. Lượt code sau sửa review 2 kiểm 003, 005, 017, 018, 019, kết quả cuối 1 Pass, 1 Fail, 0 Skip và 3 Blocked. 003 Pass sau khi tách cửa sổ phát GET và thời hạn nhận response. 018 qua phần RAM, Fail bước 5 vì thiếu loại ổ và điểm gắn. Compile và Secret scan đạt. TCEDG_014 nhận alias SSH read-only để đối chiếu Docker StartedAt. Bước cần đối chứng máy Edge, camera fixture, trạng thái thay đổi hoặc cần quyền trên máy cô lập ghi trong [Bàn giao TCEDG](handoff/TCEDG_001_021.md).

## 5. Quy trình Claude ↔ Codex

## 5. Quy trình code và review

- `AGENTS.md` quy định phân vai. `handoff/README.md` có mẫu bàn giao và checklist review.
- TCLOG dùng `D:\Java\Project\SwineFarm-review` cho code và `D:\Java\Project\SwineFarm-claude` cho review.
- TCNAV dùng nhánh module và hai worktree riêng. Agent code kiểm tra baseline đã commit và tình trạng worktree trước khi bắt đầu.
- Hai agent đọc Testcases độc lập. File bàn giao ghi TC_ID, dòng sheet và thời điểm đọc.

## 6. Hàm, file đã xóa vì chưa dùng — khôi phục hoặc viết lại khi TC cần

`KE_HOACH_SUA_PROJECT.md` mục 3–5, 7 còn nhắc các hàm dưới đây. Lấy bản cũ: `git show 622e84a:<đường dẫn file>`.

| Đã xóa | TC dự kiến cần | Ghi chú |
|---|---|---|
| `BasePage.hardReload` | TCNAV_002 bước 5 | Đã khôi phục trên `tcnav` |
| `EventsMobileTest`, `EventsPage.summaryLabelsFit`, `tapResolved`, `tapEventCode`, `EventDetailPage.contentFitsViewport`, `textDoesNotOverlap` (xóa 25/12/2026) | — | Ca mobile TCEVT_032, 033 cũ đã bỏ khỏi sheet. Bản cũ: `git show 6f9678d:<đường dẫn file>` |
| `DriverManager.reopenContext`, `BaseTest.reopenWithTimezone`, `BasePage.browserUtcOffsetMinutes` | TCNAV_011 | |
| `DriverManager.runInIsolatedContext` | TCNAV_005 | |
| `BaseTest.awaitApiCall`, `DriverManager.waitForNetwork` | TC chờ 1 request API cụ thể | |
| `core/utils/TimeText`, `ResponseSpec.instants` | TCNAV_009, 010 (ngày giờ) | |
| `EventApiClient.markRead`, `unreadCountValue` | TCUXUI_014, 017, 024 | |
| `pages/common/BellPanel` | TCUXUI_013–024 | Viết lại: bản cũ tìm chuông trong thẻ `header`, web không có (PB-007) |
| `pages/common/DashboardPage`, `BasePage.rowTextNear` | TC kiểm dòng mới ở Dashboard | Viết lại: bản cũ dùng thẻ `main` |
| `pages/camera/CameraManagementPage`, `api/client/CameraApiClient` | TCUXUI_027, TCNAV_012 | Viết lại page: bản cũ dùng `header`/`main` |
| `EventsPage.dataRowCount`, `firstRowEventCode`, `EventDetailPage.back` | TCNAV_003 | |
| `LoginPage.isFieldVisible`, `isSubmitVisible` | TCLOG | `isSubmitVisible` đã khôi phục cho TCLOG_033 |
| `LoginPage.isHorizontallyCentered`, `focusUsername`, `blurUsername`, `isUsernameFocused`, `visualViewportScale`, `usernameFitsVisualViewport`, `errorFitsCard`, `scrollToFooter`, `LayoutPage.openMobileMenu`, `mobileMenuVisible`, `NavBarPage.isMobileSidebarVisible` (xóa 25/12/2026) | TC đăng nhập trên điện thoại | Chỉ TCLOG_027–030 cũ dùng |
| `AppTest.assertMenuActive`, `ScreenshotUtils.captureViewport/captureElement`, `DomProbe.numberNear`, `LayoutPage.isHeaderVisible`, `CssColor.isTransparent` | — | |
| `BaseTest.visitedPaths`, ghi điều hướng trong `NetworkRecorder` (xóa 02/12/2026) | TCNAV_001 (kiểm không đi qua `/login`) | Đã khôi phục dưới dạng path, hỗ trợ bộ ghi riêng theo tab |
| `NetworkRecorder.Entry.url` (xóa 02/12/2026) | — | Chỉ giữ path để không giữ query string có token |
| `NavBarPage.menuItemHasBadge`, `ResponseSpec.containsText`, `findByValue`, `count`, `findToken` (xóa 02/12/2026) | TCUXUI chuông (`count`) | Token: `LoginResponseSpec.tokenField` |
| `BrowserConfig.contextOptions(timezoneId, storageState)`, `DriverManager.Session.primaryContext` (xóa 02/12/2026) | TCNAV_011 (múi giờ), TC giữ phiên khi mở context mới | |
| `SurveyTest.surveyFarmManagerRecord` (xóa 02/12/2026) | — | Chẩn đoán dữ liệu TCUXUI_010, in bản ghi user ra console |
| `MobileUxUiTest`, `NavBarPage.missingMobileSidebarControls`, `openMobileMenu`, `selectMobileMenu`, `scrollToMobileAccount`, `LayoutPage.metricsFit`, `addUserDisabled`, `tryAddUser`, `BellPanel.footerVisible`, `CameraManagementPage.firstCamera`, `cancelStyle` (xóa 25/12/2026) | — | Sheet bỏ 6 ca mobile của TCUXUI và hộp xóa camera ở TCUXUI_027. Bản cũ: `git show 1486aaa:<đường dẫn file>` |
| `LanguageMobileTest`, `NavBarPage.tapLanguage`, `tapLogout`, `scrollToAccountCard`, `isAccountCardInViewport`, `LayoutPage.isMobileMenuVisible`, `visibleControlTextFits`, `visibleHeadingFits`, `filterAndActionLayoutFits`, `EventBellPage.fitsHorizontally`, `DashboardPage.metricLabelsClearOfValues` (xóa 25/12/2026) | — | Sheet bỏ 4 ca mobile của TCLANG. Bản cũ: `git show 1486aaa:<đường dẫn file>` |
| Tham số `touch` của `EventBellPage.open`, `toggle`, `LayoutPage.clickBell`, `LoginPage.switchLanguage`, `allowWrapping` của `NavBarPage.menuItemsClipped` (xóa 25/12/2026) | — | Chỉ ca mobile đã xóa của TCLANG dùng. Bản cũ: `git show 1fc7de4:<đường dẫn file>` |
| `EventsPage.NEW_EVENTS`, `VehiclePassSupport.MISSED_SIDE`, `MISSED_BACK` (xóa 25/12/2026) | — | Web không còn box "New Events". Rửa xe chấm 1 kết quả chung, dùng `NOT_WASHED` |
| `CameraManagementPage.dialogFits`, `singleColumnEditor`, `actionPositions`, tham số `exercise` của `tableScrollsWithinContainer`, `CameraWizardPage.stepsFit`, `CameraManagementTest.mobileCamera`, `checkEditor` (xóa 26/12/2026) | — | Testcases bỏ 2 ca điện thoại của TCCAM. Bản cũ: `git show 6f9678d:<đường dẫn file>` |
| `CameraManagementPage.openDelete`, `DELETE_TITLE`, `tableScrollsWithinContainer` (xóa 26/12/2026) | — | Testcases bỏ hộp xóa camera và ca điện thoại của TCCAM, TCNAV. Bản cũ: `git show 09756a9:<đường dẫn file>` |
| `CameraFlowSupport.confirmedDeletePath`, `sendDelete`, `SHARED_CAMERAS`, danh sách camera riêng trong `CameraWallTest` (xóa 26/12/2026) | — | Thay bằng `RefusedDeletes`, `SharedCameras`. Bản cũ: `git show 09756a9:<đường dẫn file>` |
| `CameraManagementPage.visibleCameraRow`, `deleteVisibleInActions`, `deleteDialogMessage`, `dialogButtons`, `cancelDelete`, `CameraFlowSupport.createOwnedCamera`, khóa `SF_CAM_EN_DELETE_TITLE`, `SF_CAM_EN_DELETE_IRREVERSIBLE` (xóa 26/12/2026) | — | Web không còn thao tác xóa camera. Kiểm không có nút xóa bằng `DeleteControlsPage`, dọn camera test bằng `withOwnedCamera` |
| `PlaybackMobileTest`, `CameraPlaybackPage.tapToday`, `selectWorkspaceDay`, `todayStyle`, `todaySelected`, `horizontallyFits`, tham số `touch` của `clickSlot`, `clickControl`, tham số `mobile` của `PlaybackTestSupport.login`, `pauseAndObserve` (xóa 26/12/2026) | — | Testcases bỏ 2 ca điện thoại của TCCPB. Bản cũ: `git show 6f9678d:<đường dẫn file>` |
| `CameraPlaybackPage.downloadVisible` (xóa 26/12/2026) | — | Bỏ sót nút tải dạng khác. Thay bằng `downloadControls`, so với đúng hàng nút của khung phát |
| `CameraPlaybackPage.inspectDownloadedClip`, `Clip` (xóa 26/12/2026) | — | TCCPB_006 không còn bước tải clip, khung phát không có nút tải xuống |
| `NavigationMobileTest`, `NavBarPage.mobileSidebarOverlaysContent`, `NotFoundPage.scrollToDashboardControl`, `isDashboardControlTappable`, `tapDashboard`, `layoutFitsHorizontally`, `ConfirmDialogPage.controlsCanBePressed`, `controlsAreReachable`, `NavEventSpec.firstItem`, `EventsPage.timeTextFits` (xóa 25/12/2026) | — | Testcases bỏ 4 ca điện thoại của TCNAV. Bản cũ: `git show 6f9678d:<đường dẫn file>` |
| `CameraApiClient.restoreFixture`, `CameraListSpec.matchesRestoreFixture`, `containsCameraIdField`, `ConfirmDialogPage.actionColor`, `NavScenarioTest.requireVisibleRoute`, khóa `SF_NAV_RESTORE_*`, `SF_NAV_DISPOSABLE_CAMERA_ID` (xóa 25/12/2026) | — | Chỉ TCNAV_012, 013 cũ (hộp xóa camera, xóa rồi khôi phục) dùng |
| Tham số `live` của `TimeText.vietnamLines`, `LIVE_CLOCK` (xóa 25/12/2026) | — | Khối Live hiện giờ có giây như các chỗ khác |
| `DashboardMobileTest`, `DashboardPage.metricLayoutFits`, `panelsFit`, `panelsOutsideViewport`, `chartLabelsFit`, `pigTooltip`, `LiveRow.fits`, `MOBILE_TIME_VI`, `TEXT_FITS`, tham số `touch` của `clickLiveDetails`, `clickLiveRow`, `trendPoint`, `chartTooltip`, `mobile` của `openDashboard` (xóa 26/12/2026) | — | Sheet bỏ 4 ca mobile TCDASH_037–040 cũ. Bản cũ: `git show 6f9678d:<đường dẫn file>` |
| `DashboardPage.cardValues`, `cameraTotal`, `documentStart`, `reloadOverview`, `pigYTicks`, `trendLineCount`, `DashboardSpec.Totals`, `totals`, `cameraHealth`, `pigHistory` (xóa 26/12/2026) | — | Thay bằng `metrics` theo nhãn ô, `BasePage.documentIdentity`, `yTicks(panel)` và `DashboardSpec.valuesAt` |
| `CameraWizardPage.deleteCreatedCamera`, `DELETE`, `DELETE_CONFIRM`, `CameraListSpec.containsFixture`, khóa `SF_DASH_PPE_EN`, `SF_DASH_CRITICAL_6M_EN` (xóa 26/12/2026) | — | Web không có thao tác xóa camera. TCDASH_033 chờ dev gỡ camera qua tệp checkpoint |
| `UserManagementPage.Action.DELETE`, `pressEscape`, `UserDialogTest.assertKept`, 6 dòng quyền viết cứng trong `PermissionGroupsTest`, `PermissionRow.descriptionColor`, khóa `SF_TCUSER_EN_LOCKED`, `SF_TCUSER_VI_ADMIN_USERS` (xóa 26/12/2026) | — | Web không còn chức năng xóa, khóa tài khoản và bảng quyền đổi sang 11 chức năng. Bản cũ: `git show 6f9678d:<đường dẫn file>` |
| `FaceMobileTest`, `FaceBatchPage.uploadBox`, `templateBox`, `FaceLogPage.evidenceFitsScreen`, `FaceProfilesPage.clippedEditTexts`, `FaceRegistrationPage.formBox` (xóa 26/12/2026) | — | Sheet bỏ 2 ca điện thoại TCFACE_045, 046 cũ. Bản cũ: `git show e03a20d:<đường dẫn file>` |
| `FaceLogPage`: `hasPlaceFilter`, `choosePlace`, `placeFilter`, `searchPlaceholder`, `searchHasIcon`, `searchText`, `searchIsWidest`, `funnelColor`, `statusOptions`, `selectedStatus`, `selectStatus`, `date`, `chooseDate`, `style`, `ALL`, `PLACEHOLDER`, `EvidenceBox.iconColors`; `FaceTestSupport.unknownPerson`, `columnName`, `logKeys`; khóa `SF_TCFACE_API_LOG_DAY_CAMERA`, `API_LOG_EXPORT`, `AI_ERROR_COLORS`, `EN_AI_ERROR`, `EN_PLACE_FILTER`, `EN_REASON_SPOOF`, `EN_REASON_MASK` (xóa 26/12/2026) | — | Access Log của FaceID không còn tìm, lọc, Export. Lý do đeo khẩu trang đã chốt chữ |
| `FaceRegistrationPage`: `overwrite`, `Overwrite`, `Field.USER_ID`, `Answer`, `answer`, `press(Answer)`, `placeholder`, `clearChoice`, `USER_ID_HINT`; `FaceRegistrationTest.openOverwrite`, `Entry.userId`; khóa `SF_TCFACE_API_OVERWRITE`, `EN_OVERWRITE`, `EN_GATE_REQUIRED` (xóa 26/12/2026) | — | User ID do hệ thống sinh, cổng để trống được |
| `FaceBatchPage.downloadErrorReport`, `EXAMPLE_IDS`; `FaceRecordSupport.readyIds`, `USER_CELL`, `BatchRow.userId`, `role`; `FaceBatchTest.assertReport`, `mixedRows`; khóa `SF_TCFACE_EN_RESULT_LABELS` (xóa 26/12/2026) | — | File mẫu không có userId, lỗi từng dòng xem trên trang |
| `FaceProfilesPage.confirmExport`, `exportHasDownloadIcon`; `FaceRecordSupport.requireRecordRun`, `fixtureProfile`, `findProfile`; `FaceRoiSpec.value`; khóa `SF_TCFACE_API_PROFILE_EXPORT`, `EN_EXPORT_CONFIRM` (xóa 27/12/2026) | — | Bỏ Export hồ sơ. Khóa `SF_TCFACE_PROFILE_ID`, `EDIT_PROFILE_ID`, `EXPIRED_PROFILE_ID` đổi thành `PROFILE_NAME`, `EDIT_PROFILE_NAME`, `EXPIRED_PROFILE_NAME` |
| `PlacementDialogTest.TCFPZ_011`, `TCFPZ_012`, `mobile`, `FacePlacementZonePage.tapLauncher`, `scrollFits`, `layoutFits`, `touchDrag`, tham số `touch` của `click`, `drag` và của `open`, `close`, `drag`, `move`, `grow` trong `PlacementSupport` (xóa 27/12/2026) | — | Testcases bỏ 2 ca điện thoại của TCFPZ. Bản cũ: `git show 3d1c87c6:<đường dẫn file>` |
| `EdgeMobileTest`, `EdgeDevicesPage.edgeDataVisible`, `infoFits`, `chartFits`, `resourceCardsFitViewport`, `scrollTabsHorizontally`, `EdgeServicesPage.serviceRowsVisible`, `drawerBox`, `confirmationInputBox`, `confirmationBox`, `scrollTableToActions`, `actionsInViewport`, tham số `touch` của `select`, `selectTab`, `openRestartConfirmation` (xóa 26/12/2026) | — | Sheet bỏ 2 ca mobile TCEDG_020, 021 cũ. Bản cũ: `git show e03a20d:<đường dẫn file>` |
| `EdgeDevicesPage.metricColor`, `clickMetric`, `gaugeColors`, `diskColors`, `warningLines`, `warningsVisible`, `warningColors`, `warningCount`, `warningHasLink`, `resourceLink`, `viewResources`, `exportVisible`, `EdgeSystemSpec.overviewField`, `overviewWarnings`, `overviewRam`, `overviewGpuTemperature`, `EdgeScenario.verifyGaugeColor` (xóa 26/12/2026) | — | Ca cảnh báo ngưỡng trên Overview đã bỏ, TCEDG_018 không còn kiểm màu theo 85%. `exportVisible` thay bằng `exportControls` |
| Ngăn nhật ký ở `EdgeServicesPage` (`openLogs`, `waitForLogContent`, `logLines`, `logsTitle`, `refreshLogs`, `closeLogs`, `inspectLogDownload` và các hàm đọc bố cục ngăn), `EdgeSystemApiClient.logs`, `EdgeSystemSpec.logLines`, `noLogData`, khóa `SF_EDGE_LOG_CAMERA_USER`, `SF_EDGE_LOG_CAMERA_PASS`, `SF_EDGE_LOG_CAMERA_MARKER` (xóa 26/12/2026) | — | Testcases bỏ chức năng xem nhật ký dịch vụ. Khóa `SF_EDGE_VIEW_LOGS_EN`, `SF_EDGE_DISK_WARNING_EN`, `SF_EDGE_RAM_WARNING_EN`, `SF_EDGE_GPU_WARNING_EN`, `SF_EDGE_WARNINGS_PATH`, `SF_EDGE_RAM_PERCENT_PATH` chưa từng khai, nay code không còn đọc |
| `EdgeScenario.assertEdgeSettled` (xóa 27/12/2026) | — | Dùng `BlockerTest.assertPageSettled` |
| `EdgeScenario.checkpoint`, `EdgeServiceTest.awaitStopped` (xóa 26/12/2026) | — | Thay bằng `EdgeScenario.operate` và `assertShown`, đọc API trong lúc chờ người thao tác |
| `RoleScreenTest.TCROLE_014`, `TCROLE_015` (xóa 26/12/2026) | — | Testcases bỏ 2 ca điện thoại của TCROLE. Bản cũ: `git show cbdde69:<đường dẫn file>` |
| `DefaultPermissions`, `PermissionGroupSpec.groups`, `KEYS`, `USER_MANAGEMENT_*`, `BlockerTest.permissionGroups`, `AccessTestSupport.OPERATOR_DEFAULTS`, `Permission`, `Change.savedAt`, `APPLY_LIMIT` của `RolePermissionSupport` (xóa 26/12/2026) | — | Bộ 6 quyền cũ. Dùng `PermissionMatrix`, `PermissionEditor`, `BlockerTest.permissionMatrices` |
| `RoleTestSupport.assertAddLocked` (xóa 26/12/2026) | — | Nút tải chậm cũng tính là khóa. Dùng `assertAddCameraLocked`, `assertAddCameraOpensNothing` |
| `VehicleMobileTest`, `VehicleLogPage.exportIsRightOfTitle`, phần Export và tải bằng chứng của `VehicleLogTest`, `RegisteredVehiclesPage.Filter`, `filterOptions`, `selectFilter`, cột `POLICY`, `EditField.NOTE`, `VehicleRegistrationPage.Field.POLICY`, `VehicleWhitelistSpec.accessPolicy`, `VehicleZoneDialog.Type.ALGORITHM` (xóa 27/12/2026) | — | Testcases bỏ ca điện thoại, Export, chính sách ra vào của TCVEH, vùng thuật toán tách thành 3 loại vùng. Bản cũ: `git show ba17d1e:<đường dẫn file>` |
| Khóa `SF_TCVEH_EMPTY_ENV`, `SF_TCVEH_CSV_POLICIES`, `SF_TCVEH_API_EVIDENCE`, `SF_TCVEH_API_LIST_EXPORT`, `SF_TCVEH_API_LOG_EXPORT`, `SF_TCVEH_EN_NO_VEHICLE_ZONE`, `SF_TCVEH_EN_GATE_POLICY`, `SF_TCVEH_EN_LOG_FILTERS`, `SF_TCVEH_EN_MANUAL_PLATE`, `SF_TCVEH_EN_POLICIES`, `SF_TCVEH_EN_ZONE_DIALOG`, `SF_TCVEH_EN_ZONE_LEGEND` (xóa 27/12/2026) | — | Không ca TCVEH nào còn đọc |
| `EventResponseSpec.Summary`, `summary` (xóa 26/12/2026) | — | Tên trường box đã đổi theo ngày. Dùng `integers` với `SF_TCEVT_SUMMARY_FIELDS` và `falsePositiveRate` |
| `CameraWallTest.mobileWall`, `mobilePanelsFit`, tham số `mobile` của `prepare`, `CameraWallPage.tableScrollable` (xóa 27/12/2026) | — | Testcases bỏ 2 ca điện thoại của TCWALL. Bản cũ: `git show b8fda57:<đường dẫn file>` |
| `AppTest.verifyCameraRecovery`, `CameraApiClient.remove` (xóa 27/12/2026) | — | Dùng `CameraRecovery`, `RefusedDeletes`. Bản cũ: `git show b8fda57:<đường dẫn file>` |
| `CameraManagementPage.openDeleteById`, `deleteStyle`, `confirmDelete`, `CameraWallAlertTest.savedPigBatch`, `PigCountingSpec.hasBatchInHistory` (xóa 27/12/2026) | — | Web không có thao tác xóa camera. Phiên bị Reset nay nằm trong lịch sử với Status "Cancelled". Bản cũ: `git show b8fda57:<đường dẫn file>` |

| `fmon/MobileTest`, `MonitoringLogPage.fits`, `scrollOffset`, `MonitoringVideoPage.recentBelow` (xóa 27/12/2026) | — | Testcases bỏ 2 ca điện thoại của TCFMON. Bản cũ: `git show ba17d1e:<đường dẫn file>` |
| `MonitoringLogPage`: `date`, `day`, `changeDate`, `select`, `choose`, `selected`, `exportOnRight`, `outlined`, `style`, `lockedEye`, `tryEye`; hàm riêng `change`, `dayEntries`, `logView`, `compareVisible`, `exported` của `AccessLogTest`; `MonitoringSupport.assertRefreshGet`, `filterCamera`; khóa `SF_TCFMON_FILTERS`, `SF_TCFMON_CAMERA_PARAM` (xóa 27/12/2026) | — | Access Log không còn bộ lọc, Export. Dùng `MonitoringLogWalk` để tìm lượt, `MonitoringSupport.entries` để đọc API |
| `ActiveZonePage.frames`, `anchor`, `MonitoringSpec.vertices`, khóa `SF_TCFMON_ANCHOR`, `SF_TCFMON_ZONE_HELP` (xóa 27/12/2026) | — | Hộp vùng không còn ô điểm neo, số khung. Dùng `MonitoringSpec.anchor`, `minFrames`, `zone` |
| `fmon/MonitoringRestore` (`putBack`), `MonitoringLogPage.hasEye`, `eyeIsDim`, `MonitoringVideoPage.dashed`, `outlineBox` (xóa 27/12/2026) | — | Thay bằng `restoreState` ở `tests/support`, `eyes`, `outline` đọc trong một lệnh |
| `observedOnTime` (xóa 27/12/2026) | — | Dùng `timingOf`, `newRows` trong `PassSupport.kt` |
| `core/utils/WaitUtils`, `VideoUtils` | — | Không khôi phục: `WaitUtils.hardWait` dùng `Thread.sleep` (trái PB-002); `BaseTest` đã xử lý video |
| `EnvConfig`: đọc `env/<ENV>.env` trên classpath | — | Muốn dùng file cấu hình khác: biến `ENV_FILE` |
| `docs/automation/TCUXUI_tu_sheet_3011.md`, `TCNAV_tu_sheet_3011.md` | — | Đọc sheet online |

## 7. Việc còn mở

1. Báo dev 2 lỗi TCUXUI ở mục 4 (002, 010); với TCUXUI_010, kiểm tài khoản Farm Manager trong `.env` có đúng là tài khoản họ tên "Hoàng Thu Hà" không.
2. TCUXUI_009 (`manual`): cần dev tạm dừng pipeline AI và cấp `SF_CAMERA_ID`.
3. Đề nghị dev đặt mật khẩu mạnh cho các tài khoản test, rồi cập nhật `.env` (cả ở worktree).
4. Trace vẫn chứa token phiên đăng nhập (chỉ che `*_PASS`): không gửi trace ra ngoài.
5. `reports/allure-results` cộng dồn qua các lần chạy; xóa trước khi chạy nếu chỉ muốn report của 1 lần.
6. TC khóa tài khoản rồi đăng nhập lại: dùng tài khoản tạm (PB-016); `UserApiClient` mới có `list()`, cần thêm tạo / khóa / xóa user khi automate module đó.
7. Skill swine-farm-automation (đồng bộ từ claude.ai) còn ghi `tests/src/test/resources/{junit-platform.properties,allure.properties}` (đã không còn), chưa có lệnh `allureReport` và việc che mật khẩu trong trace: cập nhật skill trên claude.ai.
8. R2 của TCLOG_026: `8520022` đã nhập và gửi nguyên văn hai chuỗi của sheet, bỏ tag `partial`. Chờ review và lượt chạy web.
9. `git push` đẩy tới 2 repo cùng lúc (`origin` có 2 push URL).
10. Requirement TCUXUI_009, 010, 012 đã đổi trên Testcases ngày 01/12/2026 (xem `requirements/CHANGELOG.md`): code `LayoutUxUiTest` của 3 TC này và kết quả ở mục 4 theo bản cũ; cần viết lại 3 hàm theo `requirements/TCUXUI_N1.md` rồi chạy lại (TCUXUI_012 bản mới 8 bước, có bước bấm nút Reload của trình duyệt; TCUXUI_009 thêm kiểm 2 ô số nền #FB2C36, chữ #FFFFFF). Testcases và Review UI v2 (Google Sheet) sửa trực tiếp theo `AGENTS.md`; lịch sử ở `requirements/CHANGELOG.md`.

## 8. Bắt đầu topic viết TC

1. Đọc file này, `PLAYBOOK.md`, `handoff/README.md`.
2. Giao một agent code và một agent review. Đọc bàn giao và review của nhóm trước trong cùng module nếu có.
3. Agent code đọc nhóm tiếp theo trên sheet theo `AGENTS.md`. Khôi phục hoặc viết lại hàm ở mục 6 khi TC cần.
4. Xong nhóm, agent code chạy kiểm, viết bàn giao, cập nhật file này và chuyển hash commit cho agent review.
5. Agent review kiểm đúng hash trong worktree riêng, ghi kết quả và các mục cần xử lý.

## 9. Sidebar và đường dẫn sau đăng nhập (08/12/2026)

Nhánh `fix/sidebar-login-expectations` cập nhật TCUXUI và TCLANG theo sidebar 12 mục, cùng đích đăng nhập của TCNAV_004–005. Đối chiếu đủ 78 TC_ID ba module với cột A. Lượt code có 7 Pass, 22 Fail, 0 Skip và 4 Blocked trên 33 ca. Web test còn AI Model Library. TCNAV_004 đạt và TCNAV_005 chờ camera để tạo event Seed. Kết quả từng nhóm và phạm vi rà tay TCLANG_019–020 ở [bàn giao sidebar](handoff/SIDEBAR_12_NAV_LOGIN.md).

Review độc lập đạt về automation trên `749be74`. Cả 22 ca Fail tái hiện qua hai lượt chạy lại. Code và báo cáo review đã vào `integration/automation` cục bộ tại `fc2aa50`. [Review sidebar và đường dẫn đăng nhập](handoff/REVIEW_SIDEBAR_12_NAV_LOGIN.md)



16/12/2026 · AUDIT16 đổi TCLOG_031 cũ thành 032 partial và thêm 031 trim. Hai ca 018–019 vẫn manual. Xem handoff/AUDIT16.md.

## TCDASH · 16/12/2026 · fix/dash16

38 hàm theo Testcases 152–192. Chưa có 029–031, 014–015 chỉ một phần. Chưa chạy nghiệp vụ. Xem handoff/TCDASH_1612.md. Đã bỏ DashboardSpec.missingKeys do I152 không còn yêu cầu danh sách khóa.

## Bổ sung 16/12/2026 — Edge và Navigation
Nhánh fix/edge16 bổ sung bước cho 8 TCEDG và 2 TCNAV. Chưa chạy nghiệp vụ. Xem handoff/TCEDG_TCNAV_16.md.

## TCLANG 21/12/2026
Nhánh fix/lang21 bổ sung TCLANG_025 và kiểm tooltip TCLANG_016. Dry-run thu đủ 25 ca, chưa chạy web. Giữ partial 019–020. Đã bỏ chartDates(title), chartPercentages(title) và chart(title) vì đã có Panel và chartTooltip. Xem [bàn giao](handoff/TCLANG_21.md).

21/12/2026 · [TCDASH range](handoff/TCDASH_RANGE_21.md) thu 41 ca khi dry-run. 014–015, 026–031 còn phần thiếu. Chưa chạy QA. Đã bỏ helper màu cung tròn và chiều cao cột từng phiên theo giao diện cũ.

22/12/2026 · [TCEVT](handoff/EVT22.md) thêm 034, dry-run 34 mã. Cần dev cung cấp fixture 179/181 ngày đã đóng. Chưa chạy QA.

### TCEVT 22/12/2026 sau 14 giờ 18
Theo 06 dòng 188, cập nhật box, Low, nhãn lọc, quyền Operator, phân tích AI và clip tối đa 15 giây. Đọc lại 34 ca, dry-run thu 34, chưa chạy QA. EVT22.md ghi fixture và giới hạn đối chiếu giờ trong hình 027.

22/12/2026 · [TCEDG](handoff/EDGE22.md) thêm 022–025, sửa nhãn và màu cảnh báo. Dry-run 25 mã, chờ QA cô lập và mô tả IMPACT.

22/12/2026 · [Edge sau SRS](handoff/EDGE22.md) sửa TCEDG_010/018 theo tab 06 dòng 188. Đã bỏ EdgeServicesPage.downloadEnabled do ba nhóm ngoài System Admin không còn được vào Edge. Chưa chạy web.

### TCFPZ 24/12/2026
Nhánh tcfpz trên tcface 84e26f6. [12 ca](handoff/TCFPZ_001_012.md), 008, 009, 012 partial. Compile, 3 kiểm thử offline, dry-run 12 và 417 toàn dự án, secretScan đạt. Chưa chạy QA. Chờ dev xác nhận fixture, người đứng tại camera và thiết bị thật.
Code 3b1523d, review độc lập 477fccc Đạt offline. Đã xử lý R1–R4 của lượt 1. Chưa có bằng chứng hoàn nguyên trên QA.
QA 24/12/2026 12:15 ICT · 964312a, code 3b1523d · 0 Pass, 0 Fail, 12 Blocked ở bước 1. 001–006, 011–012 cần pipeline dừng. 007, 008, 010 chưa xác nhận camera QA riêng. 009 thiếu người thử. Chưa mở hộp, không ghi vùng hay đổi pipeline. Secret scan đạt.
12:24 ICT · Camera FaceID được xác nhận riêng, pipeline chung 9 camera. Khảo sát kéo, vẽ, đóng khi đang chạy, GET giữ nguyên. Chưa chạy được nhóm cần pipeline dừng. Xem bàn giao TCFPZ.

24/12/2026 12:25 ICT · TCFPZ code 76d1262, review 23c5f8c Đạt offline. Chạy lại 12 ca QA, 12 Blocked ở bước 1. Giữ nguyên pipeline chung 9 camera. 001–006 và 011–012 cần pipeline dừng. 007, 008, 010 dừng ở điều kiện pipeline riêng, chưa có hợp đồng ghi. 009 thiếu người thử, vùng hiện tại trải từ 30% đến 70% chiều ngang. Secret scan đạt.

## TCFMON · 24/12/2026

Bản theo Testcases 21:38 ngày 25/12/2026 có đủ 25 ca, xem [TCFMON_TC2138](handoff/TCFMON_TC2138.md). Phần dưới là bản trước.

Nhánh tcfmon nền 1ffaa52. [Bàn giao](handoff/TCFMON_001_025.md) 25 mã, 16 partial, 4 kiểm thử giả đạt, chưa QA. Chờ hợp đồng API, người thử và thiết bị thật. Không thay đổi pipeline hay vùng.
Code 6d5f3f1, review vòng 2 06fbf05 Đạt offline. Dry-run nhóm 29 gồm 25 TC và 4 bài giả, toàn bộ 446. Chờ chốt cột F của 008, 012, 014, 019 và hạn lưu dòng log 022 theo §3.1.1.

## TCROLE · 24/12/2026
Bản theo Testcases 21:38 ngày 25/12/2026 có đủ 13 ca 001–013, xem [TCROLE_TC2138](handoff/TCROLE_TC2138.md). Phần dưới là bản trước.

Nhánh `tcrole` trên `tcfpz` 1ffaa52. [13/15 ca](handoff/TCROLE_001_015.md), chưa viết 004 và 009 vì chờ Rin chốt, 014 và 015 partial vì cần thiết bị thật. Compile, dry-run 13 và 430 toàn dự án, secretScan đạt. Review Đạt lượt 2 `429431f`. Chưa chạy web. 005–008, 010, 011 đổi quyền cả nhóm nên báo Rin trước khi chạy và chạy riêng.

## TCPIG · Pig Counting

24/12/2026 · `tcpig` từ `7041940`, code `88b9af7`, sửa `913e021` sau review `95670c5`. [Review vòng 2](handoff/REVIEW_TCPIG_001_025.md#vòng-2--24122026--đạt-trong-phạm-vi-offline) `aada6d8` **Đạt trong phạm vi offline**. [Bàn giao](handoff/TCPIG_001_025.md) có 25/25 mã, 20 partial, 0 chưa viết. 006, 011, 012, 019, 022 đủ luồng chờ fixture. Kiểm offline 7/7, dry-run 29 nhóm pig (25 TCPIG), 5 DashboardPigTest, 385 toàn nhánh, compile và secretScan đạt. Chưa chạy QA, chưa tích hợp. Cần chốt Q02, Q12, Q14, Q17, Q40–42, Q54, Q58 và hợp đồng API.

24/12/2026 · `tcpig` · Rà 20 ca partial từ `b732900`, code `ea89f8f` và `ed27e65`, review `420799a` rồi `6e3ed24` **Đạt trong phạm vi offline** sau R8–R10. Đã bổ sung 13 ca, tổng 18/25 có đủ luồng chờ fixture. 7 partial gồm 009, 010, 015, 016, 023, 024 và 025. Không thiếu mã. Compile, diff, 13/13 bài offline và secretScan đạt. Dry-run nhóm pig 35 bài gồm 25 TCPIG, DashboardPigTest 5, toàn nhánh 391. Chưa chạy QA, chưa tích hợp. [Phiếu trả lời](handoff/TCPIG_CAN_TRA_LOI.md) · [Bàn giao](handoff/TCPIG_001_025.md) · [Review](handoff/REVIEW_TCPIG_001_025.md).
25/12/2026 · TCCOMPAT trên tccompat từ 7041940 có 8/8 mã, 7 kiểm offline đạt, dry-run thu 8, QA 0/14. Xem handoff/TCCOMPAT_001_008.md, review lượt 2 `d827e95` Đạt ở `a6f65e5`, đã tích hợp 25/12, chờ Q02/Q03.

## TCSEC · 24/12/2026
Nhánh `tcsec` từ 1486aaa. [4/7 ca](handoff/TCSEC_001_007.md) có code (001, 002, 003, 005), không có partial. 004 và 006 chờ `tcppe` gộp vào integration, 007 chờ Q66 và đã có [hướng dẫn ZAP](handoff/TCSEC_007_ZAP.md). Review Đạt lượt 3 `79a534b` tại `656bfc6`, R15 và R16 mức Thấp sửa sau đó. Compile, 9 bài offline, dry-run 4 và 479 mã toàn dự án, secretScan đạt. Chưa chạy web. 001 và 002 chờ dev cấp request, Q78 chờ Rin chốt. `independently`, `readForRestore`, `confirmedCall`, `requireDefaultPermissions`, `settle` đã chuyển lên `BlockerTest`.


## Nhánh TC01B · 01/01/2027

Nhánh `sua/ins-log-cam-role-sec-0101` thêm 17 mã TCINS, TCLOG, TCCAM, TCROLE và TCSEC. Bỏ TCCOMPAT_007/008 theo cột A live, giữ lịch sử. Build qua, kiểm offline đạt 44/44, dry-run phát hiện 17 mã mới và 6 mã Tương thích còn hiệu lực. Secret scan đạt. Chưa chạy web, chưa có kết quả hiện trường. TCFMON_012/014 vẫn chờ quyết định theo F425/F427. [Bàn giao TC01B](handoff/TC01B.md)

Hàm mobile đã gỡ từ TC Tương thích gồm `CompatibilityTest.phone`, `CameraWallPage.tapPlay`, `NavBarPage.tapMenu` và điều khiển drawer chỉ dùng ở hai ca đã bỏ. Các ca đếm heo còn dùng hồ sơ thiết bị giả lập theo tag Android/iOS. Khi có yêu cầu khôi phục hai kịch bản Tương thích, lấy lại từ lịch sử `6af71f68` và đối chiếu mã live trước.
