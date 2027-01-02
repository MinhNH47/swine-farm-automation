# Tổng hợp automation Swine Farm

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

Nhánh `sua/acc-pig-dash-face-0101` từ `6af71f68` · [Bàn giao TC01A](handoff/TC01A.md) · Build, 79/79 bài offline, dry-run 17/17 mã và secretScan đạt · Đã review và tích hợp.

|Module|Ca mới|Kết quả sản phẩm|
|---|---|---|
|TCACC|7, 001–007|Chưa chạy, cần mẫu nghiệm thu hai trại và chứng cứ dev/CP|
|TCPIG|7, 026–032|Chưa chạy, cần hợp đồng biểu mẫu, camera và fixture riêng|
|TCDASH|1, 040|Chưa chạy, cần khu vực test cô lập và lịch qua nửa đêm|
|TCFACE|2, 047–048|Chưa chạy, cần người, camera và hồ sơ QA|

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

Cập nhật 27/12/2026 · `integration/automation` có **20 module, 488 TC_ID**, dry-run mặc định 814 bài, thu 468 ca có TC_ID, 20 ca cần bật manual (TCLOG 5, TCEVT 5, TCUSER 4, TCEDG 2, TCCPB 4). Đã gộp theo Testcases 21:38 ngày 25/12: TCNAV (15 ca, review Đạt `edb8dc7`), TCDASH (41 ca, review Đạt `5d2fc6d`, còn 040 chờ TCVEH), TCEVT (38 ca, `3d1f2b7`, review Đạt `cecda03`), TCUSER (29 ca, `cbdde69`, review Đạt `4ccc8b7`), TCROLE (13 ca, `27cb3d9`, review Đạt `775a690`), TCEDG (20 ca, `b633ac1`, review Đạt `06291b7`), TCCAM (35 ca, `b9153b4`, review Đạt `4650eb9`), TCCPB (16 ca, `a31583f`, review Đạt `f232117`), TCFACE (46 ca, `05ea2d8a`, review Đạt `5aff8933`). Lỗi Thấp đợt 1 của TCROLE, TCUSER, TCEVT, TCDASH đã sửa (`3b4c7f6`, review Đạt `d11a040`). Chưa chạy web.

Cập nhật 25/12/2026 · `integration/automation` có **20 module, 477 TC_ID**, dry-run mặc định thu 472 ca có TC_ID, TCLOG_018, 019, 032–034 cần bật manual. Đã gộp bản cập nhật theo Testcases ngày 25/12 của TCLOG (30 ca), TCUXUI (30 ca), TCLANG (21 ca) và 7 ca TCINS, TCDASH, TCCPB, TCVEH. Bỏ các ca mobile không còn trên sheet.

Cập nhật 24/12/2026 · `integration/automation` có **18 module, 477 TC_ID**, dry-run mặc định thu 475 ca có TC_ID, TCLOG_018/019 cần bật manual. Đã tích hợp `tcface` (`c7db0a6`), `tcfpz` (`1ffaa52`), `tcfmon` (`990741f`), `tcrole` (`3eb1b51`), `tcpig` (`4934fd8`) và `fix/tcwall-complete23` (`711c061`). Đã tích hợp `fix/tccam-complete22` (`9e35beb`), `tcveh` (`c128880`) và `fix/tcins17` (`1f747c0`). Compile và secretScan đạt trên bản gộp, chưa chạy web. Đã tích hợp `fix/sidebar-12-dec21` tại `e3acdd2`, gồm typography và sidebar 12 mục. Đã tích hợp `fix/audit16` tại mốc `01ba19d`. Mỗi TC_ID được đếm một lần, kể cả ca gắn tag `manual` hoặc `partial`.

## Sửa 7 ca theo Testcases ngày 25/12/2026

Nhánh `fix/tc25-ins-dash-cpb-veh` · code `b5bff04`, `1a8306e`, `6b95724` · review lượt 3 `9e65d72` Đạt ở mức code · đã tích hợp 25/12/2026, chưa chạy web. [Bàn giao](handoff/TC25_INS_DASH_CPB_VEH.md)

|Module|TC_ID|Thay đổi chính|
|---|---|---|
|TCINS|008, 010, 011|Thêm bước loa và đèn, 30/38 camera, bảng gán AI đủ mọi mã|
|TCDASH|026|Chọn "6 months" ở bước 1, tooltip có số camera ngoại tuyến|
|TCCPB|010|Ngày còn hạn cùng tháng hiện tại là hợp lệ|
|TCVEH|017, 020|4 box ở AI Events không tăng vì lượt đạt|
|TCVEH|002, 018|"Unknown Plates" đếm biển không đọc được, không đếm biển chưa đăng ký|
|TCVEH|029|Đã viết lại theo kịch bản lượt xe biển mờ trên `fix/tcveh-tc25`, chờ review|

## Camera Wall trên `fix/tcwall-complete23` · 23/12/2026

Đối chiếu Testcases live A227:I243 và Review UI v2 dòng 188. Có **17/17 mã**, gồm 4 ca thêm, 7 ca sửa trực tiếp hoặc qua helper và 6 ca giữ phép kiểm sau rà. Code `7aa896d`, review `5dad464` kết luận **Đạt ở mức code** sau R1–R10. Biên dịch Kotlin offline, kiểm diff, đối chiếu tĩnh tên hàm, tag và DisplayName, cùng secretScan đều đạt. Scan bao phủ quy tắc code và file Git với 0 giá trị mật khẩu cấu hình. Cả 17 ca **Chưa chạy**.

008–010 cần fixture QA cô lập, các hợp đồng API bằng chứng và checkpoint theo ca. 014 dùng camera riêng với mốc 30/60/5 giây. 015 cần nguồn RTSP QA chưa đăng ký. 016–017 chạy qua cấu hình giả lập khi có lịch QA và cần đối chứng trên thiết bị thật. 001/013 chờ nhãn EN và xác nhận contract theo bàn giao. [Bàn giao WALL_COMPLETE23](handoff/WALL_COMPLETE23.md) · [Review WALL_COMPLETE23](handoff/REVIEW_WALL_COMPLETE23.md)

## Camera Management trên `fix/tccam-complete22` · 23/12/2026

Đối chiếu Testcases `A257:I292` và Review UI v2, nhật ký dòng 188. Nhánh từ `c4d1143` có đủ **36/36 mã**, gồm 15 ca thêm, 11 ca sửa và 10 ca giữ sau đối chiếu. Code `e4f64ee`, review `a99629a` **Đạt ở mức code** sau R1–R13. Compile offline, kiểm diff, kiểm tĩnh tên hàm/tag/DisplayName và secretScan đạt. Cả 36 ca chưa chạy, chưa có phân loại Pass/Fail/Blocked từ QA.

033 cần đối chứng hình của luồng thử trong wizard trước khi lưu IP gốc. 035–036 cần đối chứng vuốt/xoay trên thiết bị thật. 010 cần hai service QA riêng và chỉ dấu restart. 015 giữ checkpoint ngắt/nối. Bảng Req ID và fixture từng ca nằm trong hồ sơ bàn giao. [Bàn giao CAM_COMPLETE22](handoff/CAM_COMPLETE22.md) · [Review lượt 3](handoff/REVIEW_CAM_COMPLETE22.md#lượt-3)

## Tích hợp sáu module ngày 22/12/2026

Mốc kiểm code gộp `dda7299`. Cột A29:A192 của Testcases live khớp 164/164 mã, tên hàm, tag và tiền tố DisplayName. Trong sáu module, dry-run thu 162 ca mặc định và TCLOG_018/019 khi bật manual. Toàn dự án có 244 TC mặc định và 2 TC manual. Ba kiểm thử bảo mật và hai bài khảo sát thủ công không có TC_ID nên không cộng vào 246.

## Tích hợp năm module ngày 22/12/2026

Nền d8e39fe. Đối chiếu [Testcases A193:I317](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588) và Review UI v2, nhật ký 06 dòng 188. Có code 106/125 mã, tăng 24 từ 82. Tên hàm, tag, loại kịch bản và tiền tố DisplayName khớp 106 mã, không trùng. Còn 19 mã chưa có auto, xem từng dòng trong [CAM22](handoff/CAM22.md).

|Module|Có code / live|Thêm|Code và review|Điểm cần kiểm trên QA|
|---|---:|---:|---|---|
|TCEVT|34/34|1|[82930b5](handoff/EVT22.md) · [c39f1d1](handoff/REVIEW_EVT22.md)|023 nhãn AI và DOM, 027 mới so giờ lớp phủ, 034 cần fixture lưu bằng chứng|
|TCWALL|13/17|6|[3990df2](handoff/CAM22.md) · [38fd92a](handoff/REVIEW_CAM22.md)|014 cần ngắt và nối lại camera. Chưa có 008–010, 015. Bản 16 ca theo sheet 21:38 xem [TCWALL_TC2138](handoff/TCWALL_TC2138.md)|
|TCCPB|13/13|0|3990df2 · 38fd92a|006 đối chứng dấu giờ trong clip. 010 đã theo TC mới trên `fix/tc25-ins-dash-cpb-veh`, ngày còn hạn cùng tháng hiện tại là hợp lệ|
|TCCAM|21/36|13|3990df2 · 38fd92a|015 cần camera thật. Thiếu 010, 013, 016–018, 023–031, 033 gồm kiểm 403 khi xóa và điều kiện thêm camera|
|TCEDG|25/25|4|[a6f4743](handoff/EDGE22.md) · [846233e](handoff/REVIEW_EDGE22.md)|Kiểm 403, checkpoint và restart trên QA cô lập. 13 là số dịch vụ. Bản 20 ca theo sheet 21:38 xem [TCEDG_TC2138](handoff/TCEDG_TC2138.md)|

Bản gộp c538d4f dùng AppTest.assertAdminMenu cho 001 desktop EN ở cả năm module theo NAV-SHELL-05/11/20. System Admin có 7 mục chính và 5 ứng dụng. TCUXUI kiểm ranh giới nhóm. Các role khác theo phân quyền. Review tích hợp [a993bb3](handoff/REVIEW_INTEGRATION22.md).

Compile và secretScan đạt. Dry-run mặc định thu 268 TC_ID và 3 test bảo mật. TCLOG_018/019 cần bật manual. Chạy riêng SecretCaseMatchingTest đạt 3/3. Chưa chạy nghiệp vụ QA, chưa có kết quả Pass/Fail của 106 TC.

| Module | Code | Review độc lập | Phần cần theo dõi |
|---|---|---|---|
| TCINS | bdd54f0 | [Đạt b7525c0](handoff/REVIEW_SHARED21.md) | 007/009 so cả số lượng và thứ tự 12 mục |
| TCUXUI | bdd54f0 | [Đạt b7525c0](handoff/REVIEW_SHARED21.md) | 001 giữ 7 + 5, các role khác theo phân quyền. 036 chờ chuẩn GEN-14 |
| TCLOG | bdd54f0 | [Đạt b7525c0](handoff/REVIEW_SHARED21.md) | 008 cần mã sai mật khẩu do dev xác nhận. Đặt lại bộ đếm theo F47 |
| TCNAV | bdd54f0 | [Đạt b7525c0](handoff/REVIEW_SHARED21.md) | 015 cần dịch vụ có TÁC ĐỘNG, không restart |
| TCLANG | aa65b29 | [Đạt c78bf4d](handoff/REVIEW_TCLANG_21.md) | Thêm 025. 016 dùng mốc ngày trong 7 ngày, cần xác nhận nhãn. 019–020 còn partial |
| TCDASH | 6eae65e → e7ca487 | [ecf9064 cần sửa, 8e2b227 đạt sau sửa](handoff/REVIEW_TCDASH_RANGE_21.md) | 014–015, 026–031 còn partial. Thêm 029–031. Chốt mặc định 026 theo tháng hoặc theo bộ lọc toàn trang |

Compile, kiểm diff và secretScan đạt. Ba kiểm thử SecretCaseMatchingTest đã chạy thành công. Kiểm offline bằng dữ liệu giả cho NetworkRecorder đạt 8 trường hợp gồm ba giá trị range hợp lệ, tham số thừa, thiếu, trùng, sai và sai endpoint. Chưa chạy nghiệp vụ QA. Kết luận review chỉ áp dụng cho phần code đã bàn giao.

Xem [bốn module dùng chung](handoff/SHARED21.md), [ngôn ngữ](handoff/TCLANG_21.md) và [Dashboard](handoff/TCDASH_RANGE_21.md) để chuẩn bị fixture.

## Nhánh fix/audit16 · 16/12/2026

Bản code d32545a có 241 TC_ID duy nhất, 239 thu thập mặc định, thêm TCLOG_018 và 019 khi gồm manual. Dry-run và secretScan đạt. Chưa chạy nghiệp vụ.

| Module | Phạm vi trên nhánh | Mốc kiểm tra |
|---|---|---|
| TCLOG | 001–032, 031 cũ chuyển thành 032 partial | 869cda4, 20d4933, review 0ade1c1 đạt R1–R4 |
| TCEVT, TCUXUI, TCLANG, TCNAV | Medium/Low, chuông, nhãn và fixture | 869cda4, 20d4933 |
| TCDASH, TCINS | 38 mã Dashboard 001–028 và 032–041. TCINS đổi kiểm biểu đồ | 56ebb01, 20d4933, d32545a, cần sửa tiếp |
| TCEDG, TCNAV | 006–010, 012, 013, 015 Edge và 013, 015 Nav | c7916e0, d32545a, chờ môi trường cô lập |

[Bàn giao](handoff/AUDIT16.md) · [Review phiên](handoff/REVIEW_AUDIT16.md) · [Review Dashboard, Edge và Navigation](handoff/REVIEW_DASH_EDGE_NAV_16.md)

## Module đã có code

| Module | TC_ID có code | Số ca | Nhánh và mốc đối chiếu | Tích hợp |
|---|---|---:|---|---|
| TCPERF · Hiệu năng và độ ổn định | `TCPERF_001–009` | 9 | [TC30B](handoff/TC30B.md) `b5600519` · [Review](handoff/REVIEW_TC30B.md) `e70251f5` | Đã gộp 31/12, chưa chạy web. |
| TCLOG · Đăng nhập và phiên | `TCLOG_001–034` | 34 | 01/01/2027 · [TC01B](handoff/TC01B.md) 027–030 · code `d4e54b07` · [review Đạt](handoff/REVIEW_TC01B.md) `a756e553` | Có |
| TCUXUI · Giao diện, chuông và sidebar | `TCUXUI_001–030` | 30 | [Đối chiếu sheet 25/12](handoff/TCUXUI_TC25.md) trên fix/tcuxui-tc25, code `6d54107`, dry-run 30 mã, review lượt 3 `a9669ac` Đạt, tích hợp 25/12/2026 · [Typography](handoff/TCUXUI_036.md) trên feat/tcuxui-036, code `c2363e9` review Đạt `35b84e4`, dry-run 36, kiểm offline đạt, thiếu 19 trường GEN-14 · `integration/automation` · `749be74` · `fix/audit16` (`01ba19d`) · [sidebar 12](handoff/TCUXUI_12_DEC21.md) trên fix/sidebar-12-dec21 từ cc74f8f, code `eabf432` review Đạt `2d3f05c`, dry-run 36 mã TCUXUI và kiểm offline đạt, chưa chạy QA. [006](handoff/SIDEBAR_12_SOURCE.md) code 31d6308 review 237af95 Đạt trên fix/sidebar-12-dec21, đã tích hợp | Có |
| TCNAV · Điều hướng | `TCNAV_001–015` | 15 | [Theo Testcases 21:38 ngày 25/12](handoff/TCNAV_TC2138.md) đã gộp vào `integration/automation`, code `d57c9c1`, `b3ea756`, `b17f1fc`, `cee630e`, `ddb7fcf`, sửa sau review lượt 1 ở `0a82a2a`, `bc164f5`, `3b75e40`, dry-run 15 mã, [review Đạt lượt 2](handoff/REVIEW_TCNAV_TC2138.md) `edb8dc7`, chưa chạy web. Bản 19 ca trước đó: `integration/automation` · `749be74` · `fix/audit16` (`01ba19d`) | Bản 19 ca: có. Bản 15 ca: chưa |
| TCLANG · Ngôn ngữ | `TCLANG_001–021` | 21 | [Đối chiếu sheet 25/12](handoff/TCLANG_TC25.md) trên fix/tclang-tc25, code `7f71036`, `d7089fc`, `13e9d49`, `992e25d`, dry-run 21 mã, review lượt 3 `5276b55` Đạt, tích hợp 25/12/2026 · `aa65b29` · review `c78bf4d` · `integration/automation` · `749be74` · `fix/audit16` (`01ba19d`) | Có |
| TCDASH · Dashboard | `TCDASH_001–042` | 42 | 01/01/2027 · [TC01A](handoff/TC01A.md) 040 · code `a1914d22` · [review Đạt](handoff/REVIEW_TC01A.md) `42b89836` | Có |
| TCEVT · AI Events | `TCEVT_001–038` | 38 | đã gộp vào `integration/automation` · [Bàn giao](handoff/TCEVT_TC2138.md) · code `b0c2e4d`, 5 ca manual, [review Đạt lượt 3](handoff/REVIEW_TCEVT_TC2138.md) `cecda03`, chưa chạy trên web. Bản 001–034 cũ `82930b5` đã tích hợp ở `c538d4f` | Chưa |
| TCCPB · Camera Playback | `TCCPB_001–016` | 16 | [Theo Testcases 21:38 ngày 25/12](handoff/TCCPB_TC2138.md) đã gộp vào `integration/automation`, code `044410e`, `3b872c8`, `32badfc`, `6d172f9`, sửa theo review lượt 1 `e3d323f` ở `d17ef05`, `4cc9e3b`, `f70c6cc`, theo review lượt 2 `2f82619` ở `e31b814`, `e7856ae`, `b2dfcac`, `30aa025`, `2628d98`, `4443b97`, `48d9868`, dry-run 16 mã, 013–016 cần bật manual, [review Đạt lượt 3](handoff/REVIEW_TCCPB_TC2138.md) `f232117`, chưa chạy web. Bản 13 ca trước đó: `3990df2` · review `38fd92a` · tích hợp `c538d4f` | Bản 13 ca: có. Bản 16 ca: chưa |
| TCWALL · Camera Wall | `TCWALL_001–016` | 16 | [TC30B](handoff/TC30B.md) `b5600519` · [Review](handoff/REVIEW_TC30B.md) `e70251f5` | Đã gộp 31/12, chưa chạy web. |
| TCCAM · Camera Management | `TCCAM_001–037` | 37 | 01/01/2027 · [TC01B](handoff/TC01B.md) 035–036 · code `d4e54b07` · [review Đạt](handoff/REVIEW_TC01B.md) `a756e553` · Đợt 1 (035–036) [Bàn giao](handoff/WAVE1.md) `dd8c9249` · [Review Đạt](handoff/REVIEW_WAVE1.md) `928e98ec` | Có |
| TCEDG · Edge Devices | `TCEDG_001–020` | 20 | [Theo Testcases 21:38 ngày 25/12](handoff/TCEDG_TC2138.md) đã gộp vào `integration/automation`, code `a615744` (sửa theo review lượt 1 `6a8cf9f`), dry-run 20 mã (2 ca `manual`), [review Đạt lượt 2](handoff/REVIEW_TCEDG_TC2138.md) `06291b7`, chưa chạy web. Bản 25 ca trước đó: `a6f4743` · review `846233e` · tích hợp `c538d4f` | Bản 25 ca: có. Bản 20 ca: chưa |
| TCINS · Installation & Setup | `TCINS_001–015` | 15 | 01/01/2027 · [TC01B](handoff/TC01B.md) 012–015 · code `d4e54b07` · [review Đạt](handoff/REVIEW_TC01B.md) `a756e553` | Có |
| TCUSER · User Management | `TCUSER_001–029` | 29 | [Theo Testcases 21:38 ngày 25/12](handoff/TCUSER_TC2138.md) đã gộp vào `integration/automation`, code `19b5f39`, `aaeeb7d`, `335fd74`, `6a7bdae`, `2dbeb23`, `556965f`, `135b4e8`, dry-run 29 mã (4 ca `manual`). Review lượt 1 `b6345b4` Cần sửa, đã sửa ở `dc47bf3`, `9ac065f`, `8c0e7a7`, `93901e9`, [review Đạt lượt 2](handoff/REVIEW_TCUSER_TC2138.md) `4ccc8b7`, chưa chạy web. Bản 15 ca trước đó: [bàn giao](handoff/TCUSER_001_031.md) · review [Đạt lượt 2](handoff/REVIEW_TCUSER_001_031.md) tại `25db68a`, chưa chạy QA | Bản 15 ca: có. Bản 29 ca: chưa |
| TCVEH · Vehicle Access Control | `TCVEH_001–066` | 66 | [TC30A](handoff/TC30A.md) `14dac996` · [Review](handoff/REVIEW_TC30A.md) `b32e00bc` | Đã gộp 31/12, chưa chạy web. |
| TCFACE · FaceID Access Control | `TCFACE_001–048` | 48 | 01/01/2027 · [TC01A](handoff/TC01A.md) 047–048 · code `a1914d22` · [review Đạt](handoff/REVIEW_TC01A.md) `42b89836` | Có |
| TCFPZ · Face placement zone | `TCFPZ_001–010` | 10 | [TC30A](handoff/TC30A.md) `14dac996` · [Review](handoff/REVIEW_TC30A.md) `b32e00bc` | Đã gộp 31/12, chưa chạy web. |
| TCFMON · Face Monitoring | `TCFMON_001–025` | 25 | [TC30A](handoff/TC30A.md) `14dac996` · [Review](handoff/REVIEW_TC30A.md) `b32e00bc` | Đã gộp 31/12, chưa chạy web. 012 và 014 chờ xác nhận. |
| TCROLE · Role-based Access Control | `TCROLE_001–014` | 14 | 01/01/2027 · [TC01B](handoff/TC01B.md) 014 · code `d4e54b07` · [review Đạt](handoff/REVIEW_TC01B.md) `a756e553` · Đợt 1 (014) [Bàn giao](handoff/WAVE1.md) `dd8c9249` · [Review Đạt](handoff/REVIEW_WAVE1.md) `928e98ec` | Có |
| TCPIG · Pig Counting | `TCPIG_001–032` | 32 | 01/01/2027 · [TC01A](handoff/TC01A.md) 026–032 · code `a1914d22` · [review Đạt](handoff/REVIEW_TC01A.md) `42b89836` · Đợt 1 (027) [Bàn giao](handoff/WAVE1.md) `dd8c9249` · [Review Đạt](handoff/REVIEW_WAVE1.md) `928e98ec` | Có |
| TCACC · Nghiệm thu độ chính xác | `TCACC_001–007` | 7 | 01/01/2027 · [TC01A](handoff/TC01A.md) 001–007 · code `a1914d22` · [review Đạt](handoff/REVIEW_TC01A.md) `42b89836` | Có |
| TCSEC · Security & Data Protection | `TCSEC_001–010` | 10 | 01/01/2027 · [TC01B](handoff/TC01B.md) 004 và 006–010 · code `d4e54b07` · [review Đạt](handoff/REVIEW_TC01B.md) `a756e553` · Đợt 1 (006, 008–010) [Bàn giao](handoff/WAVE1.md) `dd8c9249` · [Review Đạt](handoff/REVIEW_WAVE1.md) `928e98ec` | Có |
| TCPPE · PPE Compliance | `TCPPE_001–025` | 25 | [TC30B](handoff/TC30B.md) `b5600519` · [Review](handoff/REVIEW_TC30B.md) `e70251f5` | Đã gộp 31/12, chưa chạy web. |
| TCCOMPAT · Tương thích | `TCCOMPAT_001–006` | 6 | 01/01/2027 · [TC01B](handoff/TC01B.md) bỏ 007–008 theo Testcases · code `d4e54b07` · [review Đạt](handoff/REVIEW_TC01B.md) `a756e553` | Có |

## Đối chiếu TC_ID với Testcases live

28/12/2026 · Nhánh `sua/tcperf-tc2138` có 497 TC_ID duy nhất, gồm 488 mã từ nhánh gốc và 9 mã TCPERF mới, chưa gộp. Testcases A560:I568 khớp mã và kịch bản TCPERF_001–009. Theo bản 15:24, chín hàm khớp tag, tên hiển thị và đủ 58 bước.

Ngày 08/12/2026, đối chiếu header `TC_ID` ở dòng 29 và các dải module trên Testcases live. Trên bản gộp `036942c`, **191/191** mã khớp cột A, tên hàm `@Test`, tag TC_ID và tiền tố `@DisplayName`. Dry run nhận cùng tập mã. Số mã thiếu, dư và trùng đều bằng 0. [Testcases live](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588)

Sau bản sửa `749be74`, review độc lập đối chiếu lại đủ **78/78** mã TCUXUI, TCNAV và TCLANG với sheet. Dry run nhận đủ 78 ca. [Review sidebar và đường dẫn đăng nhập](handoff/REVIEW_SIDEBAR_12_NAV_LOGIN.md)

| Module | Dòng Testcases ngày 08/12 | TC_ID khớp |
|---|---|---:|
| TCLOG | 41–71 | 31/31 |
| TCUXUI | 72–106 | 35/35 |
| TCNAV | 107–125 | 19/19 |
| TCLANG | 126–149 | 24/24 |
| TCDASH | 150–185 | 36/36 |
| TCEVT | 186–218 | 33/33 |
| TCCPB | 236–248 | 13/13 |
| TCWALL | 219–225 | 7/7 |
| TCCAM | 249–256 | 8/8 |

Trên nhánh `tcwall`, code và review đối chiếu độc lập đủ bảy mã và tag `HappyCase`. Sau khi thêm hai mã camera vào cấu hình cục bộ, lượt code chạy package và tag lần lượt 16:04:41–16:05:11 và 16:05:11–16:05:40 GMT+7. Lượt review chạy 16:08:03–16:08:27 và 16:08:31–16:08:55 GMT+7. Cả bốn lượt chọn đúng bảy ca. Compile và secret scan đạt. [Review TCWALL](handoff/REVIEW_TCWALL_001_007.md)

Ngày 09/12/2026, hai lượt đọc độc lập xác nhận header TC_ID ở dòng 29. TCEDG_001–021 dịch từ dòng 283–303 sang 288–308, giữ nguyên nội dung A–I. Tên hàm, tag TC_ID, Scenario Type và tiền tố `@DisplayName` khớp **21/21**, thiếu 0, dư 0, trùng 0. Cả hai bộ lọc package và tag chọn đủ 21 ca. [Testcases live · Edge Devices](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A288:I308)

Ngày 15/12/2026, cả **227 TC_ID** trong bản gộp khớp cột A của Testcases live và được JUnit dry run nhận diện một lần. Compile và `:tests:secretScan` đạt. Các kết quả chạy live dưới đây lấy từ những lượt code và review đã ghi.

Ngày 16/12/2026, [bàn giao TCINS](handoff/TCINS_001_011.md) ghi nhận 11 mã TCINS_001–011 tại A29:I39 trên Testcases. Sau khi gộp `tcins` ở `9f7aceb`, JUnit dry run nhận đủ **238 TC_ID duy nhất**, mỗi mã xuất hiện một lần, kể cả các ca `manual`. Gradle build và `:tests:secretScan` đạt. Lượt tích hợp không chạy lại trên web hoặc tại trại.

### Thay đổi Expected và việc còn chờ

- **TCUXUI và TCLANG** kiểm sidebar 12 mục, gồm 7 mục chính và 5 ứng dụng. TCLANG_019–020 duyệt đủ 12 đích và các tab ứng dụng. Phần rà chữ và bố cục bằng mắt theo F144–F145. Web test ngày 08/12 vẫn hiển thị mục AI Model Library. [Bàn giao bản sửa](handoff/SIDEBAR_12_NAV_LOGIN.md)
- **TCNAV_004–005** kiểm quay lại đúng đích sau đăng nhập. 004 Pass ở Camera Management. 005 Blocked do thiếu `SF_CAMERA_ID` để tạo event Seed. Kiểm riêng 005 bước 5–6 đã mở đúng FaceID Access Control. [Review sidebar và đường dẫn đăng nhập](handoff/REVIEW_SIDEBAR_12_NAV_LOGIN.md)
- **TCLOG_026** khớp mã và kịch bản. Các bước chưa có automation vẫn theo mục R2. [Review TCLOG lượt 3](handoff/REVIEW_TCLOG_N1_N5.md)

## Kiểm chứng bản gộp TCEVT và TCCPB

Compile, dry run và `:tests:secretScan` đạt ngày 08/12/2026. Bản gộp giữ sidebar 12 mục và các đích đăng nhập từ `749be74`. AI Events dùng mã nghiệp vụ từ `cameraId` hoặc `id` để tìm fixture. Playback vẫn kiểm trường `cameraId` riêng ở TCCPB_003. Phép kiểm cục bộ trên JSON mẫu xác nhận cả hai cách đọc mã.

| Nhóm chạy live | GMT+7 | Pass | Fail | Skip | Blocked |
|---|---|---:|---:|---:|---:|
| TCEVT_001–033 | 12:11:27–12:13:43 | 4 | 4 | 0 | 25 |
| TCCPB_001–013 | 12:13:43–12:14:25 | 0 | 2 | 0 | 11 |
| Smoke năm module đã tích hợp trước | 12:14:25–12:14:49 | 3 | 2 | 0 | 0 |
| **Tổng** | **12:11:27–12:14:49** | **7** | **8** | **0** | **36** |

- **TCEVT** Pass 006, 009–010 và 017. Fail 002 bước 3, 6, 8, 018 bước 3, 019 bước 3 và 031 bước 2, cùng các lỗi đã ghi lúc review. Ca Blocked chờ broker, camera thứ hai, nguồn event cô lập hoặc fixture riêng. [Review TCEVT](handoff/REVIEW_TCEVT_001_033.md)
- **TCCPB** Fail 001 bước 2 và 5, 002 bước 2 và 4. Ngày đang chọn ở bước 4 của 002 còn hiển thị 07/12 khi ngày chạy là 08/12. Chạy 002 trên nhánh gốc `7a3494d` lúc 12:15:33–12:15:58 tái hiện cùng sai lệch. 003–013 chờ khu vực, camera và bản ghi. [Review TCCPB](handoff/REVIEW_TCCPB_001_013.md)
- **Smoke** TCLOG_003, TCNAV_004 và TCLANG_012 Pass. TCUXUI_029 Fail bước 5 do sidebar dư mục. TCDASH_001 Fail bước 7 và 9 do Console và tên trường API.

## Kết quả đã ghi nhận

TCINS ngày 17/12/2026 chỉ kiểm cục bộ. Hai lượt code và review đều chọn 11/11 mã theo package và tag, secretScan đạt với 0 khóa mật khẩu. Kết quả nghiệp vụ ngày 16/12 bên dưới chỉ áp dụng cho bản cũ. G37/I37 giữ 12 mục theo quyết định ngày 21/12, không có Đánh giá hệ thống.

Số liệu theo thứ tự **Pass / Fail / Skip / Blocked**. Kết luận review áp dụng cho code ở hash trong báo cáo. Khi phạm vi trùng nhau, dùng kết quả của ngày chạy mới nhất.

| Module và phạm vi | Ngày | Review automation | Kết quả và phần còn chờ | Hồ sơ |
|---|---|---|---|---|
| TCUXUI · 14 ca sidebar | 08/12/2026 | Đạt | **1 / 13 / 0 / 0**. Web test còn mục AIM. 025 cần đúng Farm Manager và 033 còn lỗi reset sidebar sau F5. | [Review bản sửa](handoff/REVIEW_SIDEBAR_12_NAV_LOGIN.md) |
| TCLANG · 16 ca liên quan | 08/12/2026 | Đạt | **5 / 8 / 0 / 3**. Web test còn mục AIM và các lỗi Console, đổi ngôn ngữ giữa tab, drawer. Chờ fixture MQTT và camera. | [Review bản sửa](handoff/REVIEW_SIDEBAR_12_NAV_LOGIN.md) |
| TCNAV · 004–005 và hồi quy 008 | 08/12/2026 | Đạt | **1 / 1 / 0 / 1**. 004 Pass, 005 chờ event Seed, 008 Fail bước 2 trang 404. 006 chạy riêng Blocked do thiếu TTL test. | [Review bản sửa](handoff/REVIEW_SIDEBAR_12_NAV_LOGIN.md) |
| TCINS · 001–011 | 16/12/2026 | Đạt qua review lượt 2 | **0 / 1 / 0 / 10** ở hai bộ lọc trên profile TEST. 009 Fail ở bước 5, 9 qua hai lần chạy lại. 007 Blocked chờ allowlist/camera. Chín ca chờ môi trường chính thức. | [Bàn giao TCINS](handoff/TCINS_001_011.md), [Review TCINS](handoff/REVIEW_TCINS_001_011.md) |
| TCLOG · 001–032 | 18/12/2026 | Đạt phần sửa vòng 2 | **0 / 30 / 0 / 0** trên `bc05594`. Sau ba lần không kết nối được, từng TC Fail trước khi vào nghiệp vụ. 018, 019 thuộc nhóm manual. 026, 032 còn partial. | [Review lượt 2](handoff/REVIEW_TCLOG_LIVE_18.md) |
| TCLOG · 001–031 | 02/12/2026 | Cần sửa | **20 / 8 / 1 / 0** trên 29 ca chạy thường. 018 và 019 gắn `manual`. 026 còn `partial`, điểm R2. | [Review TCLOG lượt 3](handoff/REVIEW_TCLOG_N1_N5.md#lượt-3--commit-1cd04e3-02122026-1751-ict) |
| TCUXUI · 001–012 | 02/12/2026 | Kết quả lượt code | **8 / 3 / 1 / 0** theo bản chạy nhóm 1. Ba ca 009, 010, 012 có cập nhật sau đó trong hồ sơ 013–035. | [Bàn giao nhóm 1](handoff/TCUXUI_N1.md), [Bàn giao 013–035](handoff/TCUXUI_013_035.md) |
| TCUXUI · 013–035 | 02/12/2026 | Kết quả lượt code | 4 Pass, 4 Fail, 15 ca chưa chạy end-to-end. Nhóm chuông chờ fixture event và lịch cô lập pipeline. | [Bàn giao 013–035](handoff/TCUXUI_013_035.md) |
| TCNAV · 001–008 | 02/12/2026 | Đạt | **0 / 4 / 0 / 4**. Ca Blocked chờ camera seed hoặc thời hạn phiên. | [Review nhóm 1](handoff/REVIEW_TCNAV_N1.md#lượt-3) |
| TCNAV · 009–019 | 03/12/2026 | Đạt với các phụ thuộc đã ghi | **0 / 1 / 0 / 10**. 012 lệch contract `cameraId`. Các ca còn lại chờ fixture hoặc API. | [Review nhóm 2–4](handoff/REVIEW_TCNAV_N2_N4.md#lượt-2) |
| TCLANG · 001–024 | 03/12/2026 | Đạt | **7 / 11 / 0 / 6**. Lượt cuối kiểm lại 001 và dùng kết quả lượt trước cho 23 ca giữ nguyên. | [Review TCLANG](handoff/REVIEW_TCLANG.md#lượt-3) |
| TCDASH · 001–036 | 03/12/2026 | Đạt trong phạm vi đã kiểm chứng | **0 / 6 / 0 / 30**. Chờ fixture camera, event, phiên đếm và môi trường rỗng. | [Review TCDASH](handoff/REVIEW_TCDASH_001_036.md#lượt-2) |
| TCEVT · 001–033 | 03/12/2026 | Đạt | **4 / 4 / 0 / 25**. Chờ broker, camera, môi trường rỗng và dữ liệu event/video. | [Review TCEVT lượt 2](handoff/REVIEW_TCEVT_001_033.md#lượt-2) |
| TCCPB · 001–013 | 07/12/2026 | Đạt | **0 / 2 / 0 / 11**. 001–002 Fail. 003–013 chờ khu vực, camera, bản ghi và nhãn EN. | [Review TCCPB lượt 2](handoff/REVIEW_TCCPB_001_013.md#lượt-2) |
| TCWALL · 001–007 | 08/12/2026 | Đạt | **0 / 0 / 0 / 7**. Đã cấu hình hai mã và xác minh trạng thái qua API và UI. Cả bảy dừng trước bước 1 tại kiểm tra Edge của camera Online. Hai camera chưa gán Edge và khảo sát 10 giây chưa thấy camera Online phát hình. TCWALL_001 còn chờ phụ đề EN ở bước 2. | [Bàn giao TCWALL](handoff/TCWALL_001_007.md), [Review TCWALL lượt 4](handoff/REVIEW_TCWALL_001_007.md) |
| TCCAM · 001–008 | 08/12/2026 | Đạt | **0 / 5 / 0 / 3** ở cả package và tag. 001–004, 007 tái hiện sai lệch web hoặc contract qua hai lần chạy lại. 005–006, 008 chờ fixture và nhãn hoặc giá trị contract do dev xác nhận. | [Bàn giao TCCAM](handoff/TCCAM_001_008.md), [Review TCCAM lượt 3](handoff/REVIEW_TCCAM_001_008.md#lượt-3) |
| TCEDG · 001–021 | 09/12/2026 | Đạt | **4 / 8 / 0 / 9**. Hai bộ lọc cùng kết quả. Tám Fail lặp đúng bước qua hai lượt chạy lại. | [Bàn giao TCEDG](handoff/TCEDG_001_021.md), [Review TCEDG lượt 3](handoff/REVIEW_TCEDG_001_021.md#lượt-3) |

Requirement ngày 07/12/2026 đổi sidebar sang 12 mục. Với các ca kiểm sidebar, dùng mốc này khi đánh giá độ mới của kết quả cũ. [Review UI v2 · Lịch sử thay đổi, dòng 133](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit#gid=763434593&range=A133:E133)

## Kiểm chứng Edge Devices ngày 09/12/2026

- Review trên `35198df` chạy package 15:14:49–15:19:25, tag 15:24:33–15:29:00 và hai lượt chạy lại 15:29:11–15:30:49, 15:30:59–15:32:34 GMT+7. Compile và `:tests:secretScan` đạt.
- Pass 001–003 và 011. Fail 004 bước 1, 006 bước 3, 007 bước 1, 010 bước 1, 016 bước 4, 018 bước 5 và 020–021 bước 3, 6. Hai ca mobile chạy trên Android Chromium và iOS WebKit giả lập.
- Chờ dữ liệu đối chứng máy Edge, SSH alias chỉ đọc cho 014 và camera fixture cho 017. Các bước dừng, restart, thử API restart hoặc đổi tải chờ fixture cô lập được Rin cho phép. [Điểm dừng và điều kiện chạy tiếp](handoff/TCEDG_001_021.md#fixture-và-điểm-dừng)

## Dùng khi báo cáo và cập nhật

- Lấy module, phạm vi TC_ID, nhánh, hash và trạng thái từ các bảng trên. Giữ ngày chạy và các phần `manual`, `partial` hoặc chưa chạy end-to-end khi báo kết quả.
- Khi hash hoặc requirement đổi, mở hồ sơ đã dẫn và kiểm đúng module bị ảnh hưởng. Review code mới dùng quy trình ở [Bàn giao code và review](handoff/README.md).
- Sau khi bàn giao code, review hoặc tích hợp, cập nhật dòng tương ứng, mốc đối chiếu TC_ID và tổng số ca duy nhất. Dùng hồ sơ bàn giao để ghi chi tiết từng bước, lỗi và fixture.
## TCCOMPAT · tccompat · 25/12/2026
[Bàn giao](handoff/TCCOMPAT_001_008.md) từ 7041940, 8/8 mã, compile và 7 kiểm offline đạt, dry-run thu 8. QA 0/14, review lượt 2 `d827e95` Đạt ở `a6f65e5`, tích hợp 25/12/2026.


## Nhóm B · 01/01/2027

Nhánh `sua/ins-log-cam-role-sec-0101` đối chiếu A–I live ngày 01/01. Tăng 17 mã và bỏ hai mã Tương thích. Kết quả trong nhánh là build, 44/44 bài offline, dry-run đúng 23 mã và secretScan đạt. Đã review và tích hợp. Chờ chạy hiện trường theo [bàn giao TC01B](handoff/TC01B.md).

| Module | Phạm vi nhánh | Số mã của module sau thay đổi | Trạng thái |
| --- | --- | ---: | --- |
| TCINS | 012–015 | 15 | Đã biên dịch, cần kiểm ở hai trại |
| TCLOG | 027–030 | 34 | Đã biên dịch, cần môi trường có MFA và ba tài khoản QA |
| TCCAM | 035–036 | 37 | Đã biên dịch, cần hai camera QA được cấp |
| TCROLE | 014 | 14 | Đã biên dịch, cần hồ sơ ma trận và bốn tài khoản |
| TCSEC | 004, 006–010 | 10 | Đã biên dịch, cần chứng cứ đã lọc và hợp đồng nhật ký |
| TCCOMPAT | Còn 001–006, rút hai ca mobile | 6 | Dry-run còn đúng sáu mã |
