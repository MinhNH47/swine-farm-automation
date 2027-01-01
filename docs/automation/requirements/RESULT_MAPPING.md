# Đối chiếu TC_ID và kết quả chạy

Tra theo kịch bản và kết quả mong đợi cùng với TC_ID. Cột A trên Testcases có thể sinh mã mới khi chèn hoặc xóa hàng. Số dòng trong bảng chỉ là vị trí tại lúc đồng bộ.

1. Lưu TC_ID tại lúc chạy, commit automation, ngày chạy, nguồn báo cáo, kết quả và phần đã kiểm. Lưu SHA-1 của B–I tại lần đọc đối chiếu bằng UTF-8. Mỗi ô được bỏ khoảng trắng ở hai đầu và gộp khoảng trắng liên tiếp thành một dấu cách. Nối tám ô bằng `|` trước khi tính.
2. Trước khi ghi kết quả, dò lại cột A rồi đối chiếu B–I. Nếu mã đổi vì chèn dòng, ghi mã lúc chạy và mã hiện tại. Nếu các bước, dữ liệu kiểm hoặc Expected đổi, giữ kết quả cũ trong lịch sử và chỉ cập nhật trạng thái sau khi có bằng chứng phù hợp với ca hiện tại.
3. Đọc lại ô đích ngay trước và sau khi ghi. Trong Round, ghi bước Fail hoặc điểm dừng Blocked vào Actual result. Ghi ngày chạy, commit automation, cặp mã và dấu vân tay B–I trong Note. Khi ca chỉ Pass một phần, ghi phần đã đạt và phần còn lại trong Note.

## Mã TCUXUI đổi ngày 25/12/2026

Kết quả lưu dưới mã TCUXUI_029, 030, 033, 034, 035 trong bảng dưới là của mã cũ. TCUXUI_033 cũ nay là 029, TCUXUI_036 cũ nay là 030. Kịch bản mobile của 029, 030, 034, 035 cũ đã bỏ khỏi sheet, không gán kết quả của chúng cho TCUXUI_029, 030 hiện tại.

## Mã TCEVT đổi ngày 25/12/2026

Kết quả lưu dưới mã TCEVT_032, 033 trong bảng dưới là của hai ca mobile đã bỏ khỏi sheet, không gán cho TCEVT_032, 033 hiện tại (loa, đèn tại phòng bảo vệ). TCEVT_001–005, 013, 016, 020–023, 027, 029 đổi Steps hoặc Expected nên kết quả cũ chỉ giữ làm lịch sử. TCEVT_034 đổi Expected của event 181 ngày. TCEVT_035–038 là mã mới.

## Mã TCLANG đổi ngày 25/12/2026

Kết quả lưu dưới mã TCLANG_021–024 trong bảng dưới là của các ca mobile đã bỏ khỏi sheet, không gán cho TCLANG_021 hiện tại. TCLANG_025 cũ nay là 021. TCLANG_003 đổi sang 10 bước với hai lượt bấm nên kết quả cũ của ca này chỉ giữ làm lịch sử.

## Mã TCCAM đổi ngày 25/12/2026

TCCAM_013, 035, 036 cũ (xóa camera có xác nhận, hai ca điện thoại) đã bỏ khỏi Testcases. Kết quả của ba ca này không gán cho mã hiện tại: 013 kiểm không nhóm quyền nào xóa được camera, 035 và 036 là camera ngừng sử dụng, chưa có code. TCCAM_037 là ca mới. TCCAM_002, 011 bỏ thao tác xóa, 015, 033 đổi thời gian Offline và kết nối lại, 027 đổi cách gỡ camera test. TCCAM_017, 018 chỉ đổi lời. Kết quả cũ của 002, 011, 015, 018, 027, 033 chỉ giữ làm lịch sử.

## Mã TCWALL đổi ngày 25/12/2026

TCWALL_016, 017 cũ (điện thoại) đã bỏ khỏi Testcases, chưa có kết quả nào. TCWALL_016 hiện tại là kịch bản khác: camera còn kết nối nhưng mất tín hiệu hình. TCWALL_003, 010, 014, 015 đổi Steps hoặc Expected, kết quả Blocked của 003 trong bảng dưới chỉ giữ làm lịch sử. Kết quả của 001, 002, 004–007 vẫn gán đúng mã.

Testcases live ngày 30/12/2026 đặt TCWALL ở dòng 224–239. Số dòng trong bảng dưới là của lần đồng bộ ngày 11/12.

## Mã TCPPE dùng lại ngày 30/12/2026

TCPPE_020 trước đây kiểm Export. TCPPE_023 và 024 trước đây kiểm Android, iOS. Ba mã hiện tại kiểm lần lượt tính độc lập của PPE và phiên đếm heo, camera chưa có vùng PPE, và bộ đồng phục riêng của từng camera. TCPPE_025 là ca mới cho trạng thái Unknown. Giữ kết quả kịch bản cũ trong lịch sử nếu có. Bản A–I ngày 30/12 nằm ở dòng 537–561, chưa chạy web cho các kịch bản mới.

## Mã TCNAV đổi ngày 25/12/2026

Kết quả lưu dưới mã TCNAV_013, 016–019 trong bảng dưới là của các ca đã bỏ khỏi Testcases, không gán cho TCNAV_013 hiện tại (không có thao tác xóa, API từ chối lệnh xóa). TCNAV_012 nay kiểm hộp khởi động lại dịch vụ AI thay cho hộp xóa camera. TCNAV_004, 006 đổi sang Farm Manager, 006 đổi trang đích sau khi đăng nhập lại, 009 đổi giờ ở khối Live. Kết quả cũ của 004, 006, 009, 012 chỉ giữ làm lịch sử. TCNAV_005, 008 chỉ thêm bước MFA ở Pre-condition. Dấu vân tay của 001, 002, 003, 007, 010, 011, 014, 015 không đổi.

## Mã TCDASH đổi ngày 25/12/2026

Kết quả lưu dưới mã TCDASH_029, 037–040 trong các bảng dưới là của ca đã bỏ khỏi sheet hoặc đã đổi mã, không gán cho TCDASH_029, 037–040 hiện tại. TCDASH_041 cũ (khối Live có đúng 1 event) nay là 037. TCDASH_041 hiện tại là ca hai ô thời gian trung bình, chưa có kết quả. TCDASH_042 là ca mới. 25 ca khác đổi Steps, Data input hoặc Expected nên kết quả cũ chỉ giữ làm lịch sử, xem [bàn giao](../handoff/TCDASH_TC2138.md).

## Mã TCCPB đổi ngày 25/12/2026

Kết quả lưu dưới mã TCCPB_012, 013 trong bảng dưới là của hai ca điện thoại đã bỏ khỏi Testcases, không gán cho mã hiện tại: 012 kiểm ghi hình liên tục và quyền bật tắt, 013 kiểm hạn lưu video. TCCPB_014–016 là ca mới. TCCPB_006 bỏ bước tải clip nên kết quả cũ chỉ giữ làm lịch sử. Năm ca 012–016 chưa có kết quả. Dấu vân tay của 001–005, 007–011 không đổi so với bản mốc của lần sửa này.

TCCPB nay ở dòng 239–254 của Testcases, số dòng trong bảng dưới là của lần đồng bộ ngày 11/12.

## Mã TCUSER đổi ngày 25/12/2026

TCUSER chưa chạy trên web nên chưa có kết quả nào để chuyển. TCUSER_019 cũ (hộp xác nhận xóa) và 020 cũ (xóa người dùng) đã bỏ khỏi Testcases. 019 hiện tại kiểm web không có chức năng khóa, xóa tài khoản, 020 hiện tại kiểm đổi mật khẩu làm hết phiên cũ. 030, 031 cũ (điện thoại) đã bỏ.

## Mã TCFACE đổi ngày 25/12/2026

TCFACE chưa chạy trên web nên chưa có kết quả nào để chuyển. Bảy mã sau mang nghĩa mới, kết quả ghi theo bản sheet trước không gán cho mã hiện tại:

| TC_ID | Kịch bản cũ, đã bỏ khỏi Testcases | Kịch bản hiện tại |
|---|---|---|
| TCFACE_016 | Tìm theo người, camera, cổng, lọc trạng thái | Nhãn trạng thái chỉ có Approved, Denied, Unknown |
| TCFACE_017 | Lọc ngày, lọc camera, phân trang | Phân trang 50 dòng |
| TCFACE_019 | Export nhật ký | Operator xử lý lượt Unknown ở chi tiết event |
| TCFACE_028 | Trùng User ID, hộp ghi đè | Ảnh không đạt bị chặn lưu |
| TCFACE_043 | Export hồ sơ | Khóa và kích hoạt lại hồ sơ |
| TCFACE_045 | FaceID trên Android | Đổi họ tên và ảnh, lượt cũ giữ nguyên |
| TCFACE_046 | FaceID trên iOS | Chưa vẽ vùng thì nhận diện toàn khung hình |

28 ca khác đổi Steps, Data input hoặc Expected, xem [bàn giao](../handoff/TCFACE_TC2138.md).

## Mã TCFPZ đổi ngày 25/12/2026

TCFPZ_011, 012 cũ (điện thoại) đã bỏ khỏi Testcases. 001–010 giữ mã và kịch bản. Kết quả ngày 24/12/2026 là 12 Blocked ở bước 1 của bản cũ, không chuyển sang bản hiện tại. Xem [bàn giao](../handoff/TCFPZ_TC2138.md).

## Mã TCEDG đổi ngày 25/12/2026

Kết quả lưu dưới mã TCEDG_006, 007, 008, 010, 016, 017, 020, 021 trong bảng dưới là của các ca đã bỏ khỏi Testcases, chạy ngày 09/12/2026 ở `35198df`. Không gán cho các mã này ở bản hiện tại, vì 006, 007, 008, 010, 016, 017, 020 nay là kịch bản khác, còn 021 không còn trong sheet.

| Mã hiện tại | Mã cũ | Kịch bản hiện tại | Kết quả đã có |
|---|---|---|---|
| TCEDG_006 | TCEDG_023 | Đổi mã, giữ kịch bản | Chưa chạy |
| TCEDG_007 | TCEDG_024 | Đổi mã, giữ kịch bản | Chưa chạy |
| TCEDG_008 | TCEDG_025 | Đổi mã, thêm bước MFA ở chuẩn bị | Chưa chạy |
| TCEDG_016 | TCEDG_022 | Đổi mã, giữ kịch bản | Chưa chạy |
| TCEDG_010 | — | Bốn nhóm quyền xem được Edge Devices, Operator không khởi động lại được | Ca mới |
| TCEDG_017 | — | Dịch vụ AI gặp sự cố thì cảnh báo High và tự khởi động lại | Ca mới |
| TCEDG_020 | — | GPU, ổ đĩa vượt ngưỡng thì cảnh báo High | Ca mới |

TCEDG_009, 012, 015, 018 đổi Steps hoặc Expected nên kết quả cũ chỉ giữ làm lịch sử. TCEDG_001–005, 011, 013, 014, 019 giữ kịch bản.

## Mã TCROLE đổi ngày 25/12/2026

TCROLE chưa chạy trên web nên chưa có kết quả nào để chuyển. TCROLE_014, 015 cũ (điện thoại) đã bỏ khỏi Testcases. 001–013 giữ mã, trong đó 002–011 đổi nội dung: quyền thêm, sửa camera, bật tắt pipeline và cấu hình vùng AI nay chung một quyền, không nhóm nào xóa được camera hay tài khoản. Dấu vân tay của 001, 012, 013 không đổi.


## Mã TCVEH đổi ngày 25/12/2026

TCVEH chưa chạy trên web nên chưa có kết quả nào để chuyển. Bốn mã đổi hẳn kịch bản: 029 cũ (Export nhật ký) nay là lượt xe không đọc được biển, 048 cũ (Export danh sách xe) nay là tệp quá 500 dòng, quá 500 MB và biển trùng trong tệp, 051, 052 cũ (điện thoại) nay là xe đã khóa hồ sơ và đếm đúng 10 lượt mỗi nhóm. 049 đổi ngược Expected: Operator chỉ xem được xe, không sửa. 015 đổi Expected sang 1 kết quả rửa sơ bộ chung cho cả xe. 053–062 là mã mới, 054 chưa có code. Các ca khác đổi nội dung nhưng giữ kịch bản, xem [bàn giao](../handoff/TCVEH_TC2138.md).

## Mã TCFMON đổi ngày 25/12/2026

TCFMON chưa chạy trên web nên chưa có kết quả nào để chuyển. Bốn mã 018, 021, 024, 025 nay là ca khác. 018 cũ (đổi ngày, lọc camera và Loại) và 021 cũ (xuất hơn một trăm lượt) đã bỏ khỏi Testcases, 024, 025 cũ là hai ca điện thoại. 018 hiện tại kiểm phân trang và badge, 021 kiểm đủ lượt qua mọi trang, 024 kiểm người có hồ sơ hết hạn hoặc bị khóa, 025 kiểm người lạ đứng lâu trong vùng. 003, 005, 007–009, 013, 016, 017, 020, 022, 023 giữ mã, đổi Steps, Data input hoặc Expected. 10 ca còn lại không đổi.


## REQ-RESULTS-20261211-100823

Ngày 11/12/2026, giờ Việt Nam. Round 2 đã đọc lại khớp 193 dòng có cập nhật. 33 Passed, 58 Failed, 1 Skipped, 87 Blocked và 14 dòng chỉ ghi Note. Cột Z có trạng thái, AC có ngày chạy, AF có quan sát và AG có nguồn đối chiếu. Ô đích trống trước khi ghi. Final Result trả đúng cả 179 trạng thái. [Testcases, Round 2](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=Z41:AG308)

| Ngày chạy | Commit automation | Nguồn |
|---|---|---|
| 2026-12-02 | `1cd04e3` | REVIEW_TCLOG_N1_N5.md lượt 3 |
| 2026-12-08 | `036942c` | TONG_HOP_AUTOMATION.md, smoke bản gộp |
| 2026-12-08 | `749be74` | REVIEW_SIDEBAR_12_NAV_LOGIN.md |
| 2026-12-01 | `84fe50a` | TCUXUI_N1.md, lượt 20261201-1035 |
| 2026-12-02 | `06f56cf` | TCUXUI_013_035.md |
| 2026-12-02 | `36b9f1f` | REVIEW_TCNAV_N1.md lượt 3 |
| 2026-12-03 | `affd6ca` | REVIEW_TCNAV_N2_N4.md lượt 2 |
| 2026-12-03 | `c535d55` | REVIEW_TCLANG.md lượt 2–3 |
| 2026-12-03 | `e1ed69c` | REVIEW_TCDASH_001_036.md lượt 2 |
| 2026-12-08 | `036942c` | TONG_HOP_AUTOMATION.md, bản gộp TCEVT và TCCPB |
| 2026-12-08 | `5b3b0fd` | REVIEW_TCWALL_001_007.md lượt 4 |
| 2026-12-08 | `036942c` | TONG_HOP_AUTOMATION.md và REVIEW_TCCPB_001_013.md |
| 2026-12-08 | `c121b6e` | REVIEW_TCCAM_001_008.md lượt 3 |
| 2026-12-09 | `35198df` | REVIEW_TCEDG_001_021.md lượt 3 |

| Dòng | TC_ID hiện tại | TC_ID lúc chạy | Kết quả tại nguồn | Ô đã ghi | Ngày và commit | SHA-1 B–I lúc ghi |
|---:|---|---|---|---|---|---|
| 41 | TCLOG_001 | TCLOG_001 | Failed | Z41, AC41, AF41:AG41 | 2026-12-02 · `1cd04e3` | `61986542ae3813e506006bb57deedaf7e53885b1` |
| 42 | TCLOG_002 | TCLOG_002 | Passed | Z42, AC42, AF42:AG42 | 2026-12-02 · `1cd04e3` | `02359ff2e3e257c085b69f52c78cee01ed10533f` |
| 43 | TCLOG_003 | TCLOG_003 | Passed | Z43, AC43, AF43:AG43 | 2026-12-08 · `036942c` | `68c3d4c00bef8a91299334bceaf57121afe43707` |
| 44 | TCLOG_004 | TCLOG_004 | Passed | Z44, AC44, AF44:AG44 | 2026-12-02 · `1cd04e3` | `656719d3dce5bce555a049510d488cf5b5832ece` |
| 45 | TCLOG_005 | TCLOG_005 | Passed | Z45, AC45, AF45:AG45 | 2026-12-02 · `1cd04e3` | `5e9470ce96510a63d33c51abf266f38eb708cfc5` |
| 46 | TCLOG_006 | TCLOG_006 | Failed | Z46, AC46, AF46:AG46 | 2026-12-02 · `1cd04e3` | `4b93e1e72d68316679c46f287077bda7767cd4d7` |
| 47 | TCLOG_007 | TCLOG_007 | Passed | Z47, AC47, AF47:AG47 | 2026-12-02 · `1cd04e3` | `07a22fb8c53c618d7ed74c1b48a65c7c1efa9514` |
| 48 | TCLOG_008 | TCLOG_008 | Passed | Z48, AC48, AF48:AG48 | 2026-12-02 · `1cd04e3` | `d47d38434d38860b4d4e6795a0b12a07f05f2e82` |
| 49 | TCLOG_009 | TCLOG_009 | Passed | Z49, AC49, AF49:AG49 | 2026-12-02 · `1cd04e3` | `0b12df134adedfb953183fb79a9ca8549618f6ea` |
| 50 | TCLOG_010 | TCLOG_010 | Skipped | Z50, AC50, AF50:AG50 | 2026-12-02 · `1cd04e3` | `8ecc845d99a85c74300dd9af745c6b19091b5bba` |
| 51 | TCLOG_011 | TCLOG_011 | Passed | Z51, AC51, AF51:AG51 | 2026-12-02 · `1cd04e3` | `77b4920e0f8a5bb17c38a3aa510a1f82d1517ef1` |
| 52 | TCLOG_012 | TCLOG_012 | Passed | Z52, AC52, AF52:AG52 | 2026-12-02 · `1cd04e3` | `8ca899ba7ee83b8718b0f933fe3624873430f3a2` |
| 53 | TCLOG_013 | TCLOG_013 | Passed | Z53, AC53, AF53:AG53 | 2026-12-02 · `1cd04e3` | `8148e83b94ef8f45250deea19bc600a76682eb40` |
| 54 | TCLOG_014 | TCLOG_014 | Passed | Z54, AC54, AF54:AG54 | 2026-12-02 · `1cd04e3` | `163a2d5874a527b6b4db29534e1284588146c7e8` |
| 55 | TCLOG_015 | TCLOG_015 | Passed | Z55, AC55, AF55:AG55 | 2026-12-02 · `1cd04e3` | `3150453c00bd5166caf7daf79a0082a463af05f1` |
| 56 | TCLOG_016 | TCLOG_016 | Failed | Z56, AC56, AF56:AG56 | 2026-12-02 · `1cd04e3` | `525e6f2d45b696f17248c3e3290557592895f3ea` |
| 57 | TCLOG_017 | TCLOG_017 | Failed | Z57, AC57, AF57:AG57 | 2026-12-02 · `1cd04e3` | `3841669aca5a75c43338107411e84fc933b5dc8e` |
| 60 | TCLOG_020 | TCLOG_020 | Passed | Z60, AC60, AF60:AG60 | 2026-12-02 · `1cd04e3` | `461193769562f6821c41c3974eb823df7e70794c` |
| 61 | TCLOG_021 | TCLOG_021 | Failed | Z61, AC61, AF61:AG61 | 2026-12-02 · `1cd04e3` | `4a71752a12708019ae0b9a8f709635e412601937` |
| 62 | TCLOG_022 | TCLOG_022 | Passed | Z62, AC62, AF62:AG62 | 2026-12-02 · `1cd04e3` | `8bb27492430a2fccb58f3c3f394c7751f69e8d37` |
| 63 | TCLOG_023 | TCLOG_023 | Passed | Z63, AC63, AF63:AG63 | 2026-12-02 · `1cd04e3` | `cc5d77d85a12d5b9fd1cdef46db667d61c0951a2` |
| 64 | TCLOG_024 | TCLOG_024 | Passed | Z64, AC64, AF64:AG64 | 2026-12-02 · `1cd04e3` | `86259aaef9e870680da512d0e1091c3a0e1c6046` |
| 65 | TCLOG_025 | TCLOG_025 | Pass một phần | AG65 | 2026-12-02 · `1cd04e3` | `3812d777efc31c1fd6d08937e43ed797900e0b9e` |
| 66 | TCLOG_026 | TCLOG_026 | Failed | Z66, AC66, AF66:AG66 | 2026-12-02 · `1cd04e3` | `a261630993e9a26f92ced911c3a6e3491973f08d` |
| 67 | TCLOG_027 | TCLOG_027 | Pass một phần | AG67 | 2026-12-02 · `1cd04e3` | `3a5838d3204285e1531b1245fff9c738ace3e6e8` |
| 68 | TCLOG_028 | TCLOG_028 | Pass một phần | AG68 | 2026-12-02 · `1cd04e3` | `e2e8f54aef07c498ab888e8d0e4eaeabda9d467c` |
| 69 | TCLOG_029 | TCLOG_029 | Failed | Z69, AC69, AF69:AG69 | 2026-12-02 · `1cd04e3` | `fbc8669352331e81c4657108d6b77f90e5211edf` |
| 70 | TCLOG_030 | TCLOG_030 | Failed | Z70, AC70, AF70:AG70 | 2026-12-02 · `1cd04e3` | `64b1fcedfd78ba0ae3fb8b12739a28b94c869aa7` |
| 71 | TCLOG_031 | TCLOG_031 | Pass một phần | AG71 | 2026-12-02 · `1cd04e3` | `8a50d207d896e96b0d85fe5f9638b7febb67aceb` |
| 72 | TCUXUI_001 | TCUXUI_001 | Failed | Z72, AC72, AF72:AG72 | 2026-12-08 · `749be74` | `8b734a9e28925dc513f8f25bb5d6288f282a8809` |
| 73 | TCUXUI_002 | TCUXUI_002 | Failed | Z73, AC73, AF73:AG73 | 2026-12-01 · `84fe50a` | `b4cb97c4499a6da9af2be8cc6e33dd989bbb1f1e` |
| 74 | TCUXUI_003 | TCUXUI_003 | Failed | Z74, AC74, AF74:AG74 | 2026-12-08 · `749be74` | `81a58d8177b332c74037d09157c6809c8cddab98` |
| 75 | TCUXUI_004 | TCUXUI_004 | Passed | Z75, AC75, AF75:AG75 | 2026-12-08 · `749be74` | `9be0031ddbf4bdedd1dd64866bcf1e5f13782aa5` |
| 76 | TCUXUI_005 | TCUXUI_005 | Failed | Z76, AC76, AF76:AG76 | 2026-12-08 · `749be74` | `b34273369ff3de8d583eaa594e86a4421073f1ab` |
| 77 | TCUXUI_006 | TCUXUI_006 | Failed | Z77, AC77, AF77:AG77 | 2026-12-08 · `749be74` | `2bef11963e7580722c01ed4bafba0432d40a03c7` |
| 78 | TCUXUI_007 | TCUXUI_007 | Passed | Z78, AC78, AF78:AG78 | 2026-12-01 · `84fe50a` | `f52ebdcb8ddc479e9f820edd921ec4d11c12e25d` |
| 79 | TCUXUI_008 | TCUXUI_008 | Failed | Z79, AC79, AF79:AG79 | 2026-12-08 · `749be74` | `dee9d619cba945dd80a83b60c39f8f0eb3828eb4` |
| 80 | TCUXUI_009 | TCUXUI_009 | Passed | Z80, AC80, AF80:AG80 | 2026-12-02 · `06f56cf` | `14042ffebccd494b581fc31523f66c666858b341` |
| 81 | TCUXUI_010 | TCUXUI_010 | Failed | AG81 | 2026-12-01 · `84fe50a` | `b283aa96e646473efe768dceb9771818aa282cb1` |
| 82 | TCUXUI_011 | TCUXUI_011 | Failed | Z82, AC82, AF82:AG82 | 2026-12-08 · `749be74` | `6c0adcc541693c2d3ebb9925be0b7283b5ec0e12` |
| 83 | TCUXUI_012 | TCUXUI_012 | Failed | Z83, AC83, AF83:AG83 | 2026-12-08 · `749be74` | `338d09c8c929fa91a63aedbb23cbd79eee6356a3` |
| 96 | TCUXUI_025 | TCUXUI_025 | Failed | Z96, AC96, AF96:AG96 | 2026-12-08 · `749be74` | `25ee5f9ab3b838dbce61d0e880b275f5c70d0825` |
| 97 | TCUXUI_026 | TCUXUI_026 | Failed | Z97, AC97, AF97:AG97 | 2026-12-02 · `06f56cf` | `2e6485467647288d6996341c961290fcef75c367` |
| 98 | TCUXUI_027 | TCUXUI_027 | Failed | Z98, AC98, AF98:AG98 | 2026-12-02 · `06f56cf` | `e80aafe2e2600823545a0712c20801c12c660f96` |
| 100 | TCUXUI_029 | TCUXUI_029 | Failed | Z100, AC100, AF100:AG100 | 2026-12-08 · `749be74` | `9f7080a23cf998c326bbe61e8daa134812c7111b` |
| 101 | TCUXUI_030 | TCUXUI_030 | Failed | Z101, AC101, AF101:AG101 | 2026-12-08 · `749be74` | `dea6380cb1a9d0c82cd4448b823b9903d17f514d` |
| 104 | TCUXUI_033 | TCUXUI_033 | Failed | Z104, AC104, AF104:AG104 | 2026-12-08 · `749be74` | `862ab5f5fab115a4435b1902ab62812f6bbe4f88` |
| 105 | TCUXUI_034 | TCUXUI_034 | Failed | Z105, AC105, AF105:AG105 | 2026-12-08 · `749be74` | `9c2d07b4b2297279fad01eaccdd2002a5ce86023` |
| 106 | TCUXUI_035 | TCUXUI_035 | Failed | Z106, AC106, AF106:AG106 | 2026-12-08 · `749be74` | `edbd03725400adfa43d85d534faf94a9be9b85f5` |
| 107 | TCNAV_001 | TCNAV_001 | Failed | Z107, AC107, AF107:AG107 | 2026-12-02 · `36b9f1f` | `016d847395096a46e714d6e32b5075b5b570c14e` |
| 108 | TCNAV_002 | TCNAV_002 | Blocked | Z108, AC108, AF108:AG108 | 2026-12-02 · `36b9f1f` | `11f373f1cbf0f1fabfb8fb886820f89da50b1b4c` |
| 109 | TCNAV_003 | TCNAV_003 | Blocked | Z109, AC109, AF109:AG109 | 2026-12-02 · `36b9f1f` | `188556648a98b02708aeaaa4c3868cd6348160a3` |
| 110 | TCNAV_004 | TCNAV_004 | Passed | Z110, AC110, AF110:AG110 | 2026-12-08 · `749be74` | `173af33dfa4cd200aca77fdbed21bd6b4386f870` |
| 111 | TCNAV_005 | TCNAV_005 | Blocked | Z111, AC111, AF111:AG111 | 2026-12-08 · `749be74` | `efb5ab534c5a1eca240ccd188b941e6f5bac82cf` |
| 112 | TCNAV_006 | TCNAV_006 | Blocked | Z112, AC112, AF112:AG112 | 2026-12-08 · `749be74` | `d41a4528b56b81b8026deab780465b1094343d75` |
| 113 | TCNAV_007 | TCNAV_007 | Failed | Z113, AC113, AF113:AG113 | 2026-12-02 · `36b9f1f` | `9529245fb3ddec28bc3dcd3df0a3e5df1f21f0b6` |
| 114 | TCNAV_008 | TCNAV_008 | Failed | Z114, AC114, AF114:AG114 | 2026-12-08 · `749be74` | `5f4ee1275851285a039e8ef0a385c3462d168289` |
| 115 | TCNAV_009 | TCNAV_009 | Blocked | Z115, AC115, AF115:AG115 | 2026-12-03 · `affd6ca` | `cbe9a2f381d292e319f78cdfb387587ab48b5357` |
| 116 | TCNAV_010 | TCNAV_010 | Blocked | Z116, AC116, AF116:AG116 | 2026-12-03 · `affd6ca` | `7c2e28ce837cdd7c243909718fdd27fcdf84c71f` |
| 117 | TCNAV_011 | TCNAV_011 | Blocked | Z117, AC117, AF117:AG117 | 2026-12-03 · `affd6ca` | `cdb277245d6510584d1c33e3d33a6f399f8f710f` |
| 118 | TCNAV_012 | TCNAV_012 | Failed | Z118, AC118, AF118:AG118 | 2026-12-03 · `affd6ca` | `b31ce1abad6d1b0bf0c63329d4e8d6bab7d12e8f` |
| 119 | TCNAV_013 | TCNAV_013 | Blocked | Z119, AC119, AF119:AG119 | 2026-12-03 · `affd6ca` | `24ff836d894fbbcc5d8b786206b0d01850f93df8` |
| 120 | TCNAV_014 | TCNAV_014 | Blocked | Z120, AC120, AF120:AG120 | 2026-12-03 · `affd6ca` | `d75e6b05ca6b1bc4e495d9140e7303320173f210` |
| 121 | TCNAV_015 | TCNAV_015 | Blocked | Z121, AC121, AF121:AG121 | 2026-12-03 · `affd6ca` | `9f2446bea28944fe6ec07f9c485212fe11b9f83b` |
| 122 | TCNAV_016 | TCNAV_016 | Blocked | Z122, AC122, AF122:AG122 | 2026-12-03 · `affd6ca` | `7b8ff49a3a8d57d42ff798f2b0c705a6b43fe7e5` |
| 123 | TCNAV_017 | TCNAV_017 | Blocked | Z123, AC123, AF123:AG123 | 2026-12-03 · `affd6ca` | `9bac11bdbd84f01f250751fdbf8d84550a7be554` |
| 124 | TCNAV_018 | TCNAV_018 | Blocked | Z124, AC124, AF124:AG124 | 2026-12-03 · `affd6ca` | `4d7285c236ff8a374ad1a45ba5ce028a0106d110` |
| 125 | TCNAV_019 | TCNAV_019 | Blocked | Z125, AC125, AF125:AG125 | 2026-12-03 · `affd6ca` | `e90cbc6d70a180a8d189650d7974c4ce97906b5e` |
| 126 | TCLANG_001 | TCLANG_001 | Passed | Z126, AC126, AF126:AG126 | 2026-12-08 · `749be74` | `3befc63fdc43e051c3917ff30da60dbff7aa5d0c` |
| 127 | TCLANG_002 | TCLANG_002 | Blocked | Z127, AC127, AF127:AG127 | 2026-12-08 · `749be74` | `386a33d6dc4c712faf54985859f9962c50299807` |
| 128 | TCLANG_003 | TCLANG_003 | Failed | Z128, AC128, AF128:AG128 | 2026-12-08 · `749be74` | `40debd570f788c65b0f50668054181251ae042e8` |
| 129 | TCLANG_004 | TCLANG_004 | Failed | Z129, AC129, AF129:AG129 | 2026-12-03 · `c535d55` | `35eb6aef13327563e051f76f4439fd5149bd0145` |
| 130 | TCLANG_005 | TCLANG_005 | Passed | Z130, AC130, AF130:AG130 | 2026-12-08 · `749be74` | `9cab48951bb299a03b9648138b9686ec38c49b5b` |
| 131 | TCLANG_006 | TCLANG_006 | Passed | Z131, AC131, AF131:AG131 | 2026-12-08 · `749be74` | `32330cc2967f84cd21bc9275c7cc8e1b4675e2e9` |
| 132 | TCLANG_007 | TCLANG_007 | Failed | Z132, AC132, AF132:AG132 | 2026-12-08 · `749be74` | `de187bf1094c8d6d6bcc2d1088a60208f2748cbe` |
| 133 | TCLANG_008 | TCLANG_008 | Passed | Z133, AC133, AF133:AG133 | 2026-12-08 · `749be74` | `51962f362b08481e7fbf0eb13118b15c34cc97e9` |
| 134 | TCLANG_009 | TCLANG_009 | Passed | Z134, AC134, AF134:AG134 | 2026-12-03 · `c535d55` | `ed6d0e1f0402371c7b5c8e296bc7d1eb42e4dde8` |
| 135 | TCLANG_010 | TCLANG_010 | Failed | Z135, AC135, AF135:AG135 | 2026-12-03 · `c535d55` | `fee0011decbc162bb5925fc836cb087996450761` |
| 136 | TCLANG_011 | TCLANG_011 | Passed | Z136, AC136, AF136:AG136 | 2026-12-03 · `c535d55` | `658e1f9a09947ff9a19676b1024aab9984a4f619` |
| 137 | TCLANG_012 | TCLANG_012 | Passed | Z137, AC137, AF137:AG137 | 2026-12-08 · `749be74` | `8156a6f4953e5ec0d4345d3247f9e7c1c5c93f4a` |
| 138 | TCLANG_013 | TCLANG_013 | Blocked trên yêu cầu cũ | AG138 | 2026-12-03 · `c535d55` | `a7c1dc7dcbd7ac12d8d77105845a952e883dd9b4` |
| 139 | TCLANG_014 | TCLANG_014 | Blocked | Z139, AC139, AF139:AG139 | 2026-12-03 · `c535d55` | `1e866007c87c42af46dd1bb07a1d2dd48a4072fc` |
| 140 | TCLANG_015 | TCLANG_015 | Blocked | Z140, AC140, AF140:AG140 | 2026-12-08 · `749be74` | `186c0bae7eb9851484338f620a2b67f0d11f0b14` |
| 141 | TCLANG_016 | TCLANG_016 | Blocked | Z141, AC141, AF141:AG141 | 2026-12-03 · `c535d55` | `1599650967347bf28bfe866033ada5c180e88526` |
| 142 | TCLANG_017 | TCLANG_017 | Failed | Z142, AC142, AF142:AG142 | 2026-12-03 · `c535d55` | `b87e30a764c1634c30fde1cce145ed7dc6c4e55b` |
| 143 | TCLANG_018 | TCLANG_018 | Blocked | Z143, AC143, AF143:AG143 | 2026-12-08 · `749be74` | `42ed795dce2a8a8fe18815688a48fb0e744a86fc` |
| 144 | TCLANG_019 | TCLANG_019 | Failed | Z144, AC144, AF144:AG144 | 2026-12-08 · `749be74` | `9d26f3edcb9199ede705f8db2cee4388feee5af2` |
| 145 | TCLANG_020 | TCLANG_020 | Failed | Z145, AC145, AF145:AG145 | 2026-12-08 · `749be74` | `4309dfeaa20fddab7aac3d6a1a8e94a3855290ab` |
| 146 | TCLANG_021 | TCLANG_021 | Failed | Z146, AC146, AF146:AG146 | 2026-12-08 · `749be74` | `5a229d5e313dcf9a45291a538a7e3710e98b5d48` |
| 147 | TCLANG_022 | TCLANG_022 | Failed | Z147, AC147, AF147:AG147 | 2026-12-08 · `749be74` | `e76985a1a3c4a1113da858d4927cc4b8de2accf5` |
| 148 | TCLANG_023 | TCLANG_023 | Failed | Z148, AC148, AF148:AG148 | 2026-12-08 · `749be74` | `1fbdadbc8b8dc1d9dd8cd6da8d14f7513ca0c475` |
| 149 | TCLANG_024 | TCLANG_024 | Failed | Z149, AC149, AF149:AG149 | 2026-12-08 · `749be74` | `eab5cb6b2be12f1486adada913e04b110e421e47` |
| 150 | TCDASH_001 | TCDASH_001 | Failed trên yêu cầu cũ | AG150 | 2026-12-08 · `036942c` | `a5fb317fa5e1cc7aef43b3384519a3223c307ff2` |
| 153 | TCDASH_004 | TCDASH_004 | Failed | Z153, AC153, AF153:AG153 | 2026-12-03 · `e1ed69c` | `efb575f8d19ded7ca24db45752d50ee94b67be1f` |
| 154 | TCDASH_005 | TCDASH_005 | Failed | Z154, AC154, AF154:AG154 | 2026-12-03 · `e1ed69c` | `3df813ec33c47aa754d0fce90fa3c76d518911ee` |
| 155 | TCDASH_006 | TCDASH_006 | Blocked | Z155, AC155, AF155:AG155 | 2026-12-03 · `e1ed69c` | `9cc8a5f4d5ce8a6dc01b7c6bd05931d6e568cc75` |
| 157 | TCDASH_008 | TCDASH_008 | Blocked | Z157, AC157, AF157:AG157 | 2026-12-03 · `e1ed69c` | `2ac1e99a87976b7a50b14816add0e28b3dd7a8d8` |
| 158 | TCDASH_009 | TCDASH_009 | Blocked | Z158, AC158, AF158:AG158 | 2026-12-03 · `e1ed69c` | `41dc971fb58646d5b3c2506e57bf032e0923bfe5` |
| 159 | TCDASH_010 | TCDASH_010 | Blocked | Z159, AC159, AF159:AG159 | 2026-12-03 · `e1ed69c` | `820562aa9e63c339e4e799afbc858c4afb0997df` |
| 160 | TCDASH_011 | TCDASH_011 | Blocked | Z160, AC160, AF160:AG160 | 2026-12-03 · `e1ed69c` | `3fdb759c1728fcf03dc6e6c683e2b23bc0154994` |
| 161 | TCDASH_012 | TCDASH_012 | Blocked | Z161, AC161, AF161:AG161 | 2026-12-03 · `e1ed69c` | `e682d6007fbc19bc687a1df8029190b730a253f8` |
| 168 | TCDASH_019 | TCDASH_017 | Blocked | Z168, AC168, AF168:AG168 | 2026-12-03 · `e1ed69c` | `0d9d1b4d666c62c06ec4c0aa54d46446cf8def84` |
| 170 | TCDASH_021 | TCDASH_019 | Blocked | Z170, AC170, AF170:AG170 | 2026-12-03 · `e1ed69c` | `ffcc16b84440b2c10ad25b9db61b026e34d0dfcf` |
| 171 | TCDASH_022 | TCDASH_020 | Blocked | Z171, AC171, AF171:AG171 | 2026-12-03 · `e1ed69c` | `10e6eeb84565c24dc56f16307b7ce00f4ee451f5` |
| 172 | TCDASH_023 | TCDASH_021 | Blocked | Z172, AC172, AF172:AG172 | 2026-12-03 · `e1ed69c` | `ba6d3b0c1afccecae7dc27cd75ffe4b07ef88e2b` |
| 173 | TCDASH_024 | TCDASH_022 | Blocked | Z173, AC173, AF173:AG173 | 2026-12-03 · `e1ed69c` | `158669c9cfbcf3a92c837a065ad087705aeac32c` |
| 174 | TCDASH_025 | TCDASH_023 | Blocked | Z174, AC174, AF174:AG174 | 2026-12-03 · `e1ed69c` | `73222abd2b0697ad04b174cdfe56b3c16d5a49ef` |
| 175 | TCDASH_026 | TCDASH_024 | Failed trên yêu cầu cũ | AG175 | 2026-12-03 · `e1ed69c` | `b2411e6d49ee8ba11b81d27c1b755da8872e1b3d` |
| 186 | TCDASH_037 | TCDASH_032 | Failed trên yêu cầu cũ | AG186 | 2026-12-03 · `e1ed69c` | `a193b034cb42fe479c599248b1c1efa692e608db` |
| 187 | TCDASH_038 | TCDASH_033 | Failed trên yêu cầu cũ | AG187 | 2026-12-03 · `e1ed69c` | `7751941f1628f945bc0e656164b5b263af537435` |
| 190 | TCDASH_041 | TCDASH_036 | Blocked | Z190, AC190, AF190:AG190 | 2026-12-03 · `e1ed69c` | `93ae9819d0be8895ab84f6c9e7624f6dbf10cf8a` |
| 191 | TCEVT_001 | TCEVT_001 | Blocked | Z191, AC191, AF191:AG191 | 2026-12-08 · `036942c` | `d230e1daa123b422647400d3d9eb4273a24fb6c5` |
| 192 | TCEVT_002 | TCEVT_002 | Failed | Z192, AC192, AF192:AG192 | 2026-12-08 · `036942c` | `0a6d826fbcb7b20f76ec424e7e9e5090eb61ccc0` |
| 193 | TCEVT_003 | TCEVT_003 | Blocked | Z193, AC193, AF193:AG193 | 2026-12-08 · `036942c` | `f04bac8241ec0d8cb3043c4bdc2ff70816941cbf` |
| 194 | TCEVT_004 | TCEVT_004 | Blocked | Z194, AC194, AF194:AG194 | 2026-12-08 · `036942c` | `29e646679e2cf9fb23d300f6998dc2417bbf7a86` |
| 195 | TCEVT_005 | TCEVT_005 | Blocked | Z195, AC195, AF195:AG195 | 2026-12-08 · `036942c` | `1d1bea9ce33dcf497fb357f0b41d4d4f9219d7a5` |
| 196 | TCEVT_006 | TCEVT_006 | Passed | Z196, AC196, AF196:AG196 | 2026-12-08 · `036942c` | `df03ce9eaecd247f869d8e212896579436645e10` |
| 197 | TCEVT_007 | TCEVT_007 | Blocked | Z197, AC197, AF197:AG197 | 2026-12-08 · `036942c` | `55c42e645230cc1c13202cee4cae5966e99d4cd0` |
| 198 | TCEVT_008 | TCEVT_008 | Blocked | Z198, AC198, AF198:AG198 | 2026-12-08 · `036942c` | `d8dc9014e231d31ace80ab6e804cd5f4584afa4c` |
| 199 | TCEVT_009 | TCEVT_009 | Passed trên yêu cầu cũ | AG199 | 2026-12-08 · `036942c` | `37f078794acd6586b39a5484f77d773091d3d10f` |
| 200 | TCEVT_010 | TCEVT_010 | Passed trên yêu cầu cũ | AG200 | 2026-12-08 · `036942c` | `879eb160585076cb076ef1016feb984e9fbbd339` |
| 201 | TCEVT_011 | TCEVT_011 | Blocked | Z201, AC201, AF201:AG201 | 2026-12-08 · `036942c` | `76574f9d858fb0ef16b7d328ae452969ddc9085c` |
| 202 | TCEVT_012 | TCEVT_012 | Blocked | Z202, AC202, AF202:AG202 | 2026-12-08 · `036942c` | `5ece7415b5af92d69937e1a940f4d79aafeb87e5` |
| 203 | TCEVT_013 | TCEVT_013 | Blocked | Z203, AC203, AF203:AG203 | 2026-12-08 · `036942c` | `65579d0d1f99e4c77116b79a1a2fc345028c1f52` |
| 204 | TCEVT_014 | TCEVT_014 | Blocked | Z204, AC204, AF204:AG204 | 2026-12-08 · `036942c` | `21226a6fd1d6b80cef5ec2516ca756088f3dcbe0` |
| 205 | TCEVT_015 | TCEVT_015 | Blocked | Z205, AC205, AF205:AG205 | 2026-12-08 · `036942c` | `5cfcea46b5597866338aa79abc50b0cb7851fd9e` |
| 206 | TCEVT_016 | TCEVT_016 | Blocked | Z206, AC206, AF206:AG206 | 2026-12-08 · `036942c` | `f581e1e7fed4c1fd24416aefb1bebd81183c7b53` |
| 207 | TCEVT_017 | TCEVT_017 | Passed | Z207, AC207, AF207:AG207 | 2026-12-08 · `036942c` | `be8864f334edd8955632c7cae5e18d3eec38a130` |
| 208 | TCEVT_018 | TCEVT_018 | Failed trên yêu cầu cũ | AG208 | 2026-12-08 · `036942c` | `ebea14f4a68ba0ed5673ab2f5f41e15428f60dfd` |
| 209 | TCEVT_019 | TCEVT_019 | Failed trên yêu cầu cũ | AG209 | 2026-12-08 · `036942c` | `173852ff764e2bc5175fc2716f4cb1c895759161` |
| 210 | TCEVT_020 | TCEVT_020 | Blocked | Z210, AC210, AF210:AG210 | 2026-12-08 · `036942c` | `89cc318794480d376217a049feb6792040f03a01` |
| 211 | TCEVT_021 | TCEVT_021 | Blocked | Z211, AC211, AF211:AG211 | 2026-12-08 · `036942c` | `d374ce248132b535bc1181089174ec70874e7e1b` |
| 212 | TCEVT_022 | TCEVT_022 | Blocked | Z212, AC212, AF212:AG212 | 2026-12-08 · `036942c` | `8f47e42bfe1e3fdc0bc5f6d716961017112c8f47` |
| 213 | TCEVT_023 | TCEVT_023 | Blocked | Z213, AC213, AF213:AG213 | 2026-12-08 · `036942c` | `29f8ab5316cdbb000b99e77de871ff967bbd4e80` |
| 214 | TCEVT_024 | TCEVT_024 | Blocked | Z214, AC214, AF214:AG214 | 2026-12-08 · `036942c` | `716262e23db8e11f6e08163a75e3b53949cbfe81` |
| 215 | TCEVT_025 | TCEVT_025 | Blocked | Z215, AC215, AF215:AG215 | 2026-12-08 · `036942c` | `702d82b57230919037f5a050beebecd9c1acf6eb` |
| 216 | TCEVT_026 | TCEVT_026 | Blocked | Z216, AC216, AF216:AG216 | 2026-12-08 · `036942c` | `c36fb4ba10790e46d2b11d858fbd0ad6da575882` |
| 217 | TCEVT_027 | TCEVT_027 | Blocked | Z217, AC217, AF217:AG217 | 2026-12-08 · `036942c` | `7996a9b3d2aadb78e3e6f1e14cff53eb119679ca` |
| 218 | TCEVT_028 | TCEVT_028 | Blocked | Z218, AC218, AF218:AG218 | 2026-12-08 · `036942c` | `fb2cd11c01e6bf5f3cd3968176da94435c6dfe6c` |
| 219 | TCEVT_029 | TCEVT_029 | Blocked | Z219, AC219, AF219:AG219 | 2026-12-08 · `036942c` | `c4ff0a42675a0da9529bba058281f363865c8076` |
| 220 | TCEVT_030 | TCEVT_030 | Blocked | Z220, AC220, AF220:AG220 | 2026-12-08 · `036942c` | `370760f0599c81bb6b6c91420180a708ae867fbb` |
| 221 | TCEVT_031 | TCEVT_031 | Failed | Z221, AC221, AF221:AG221 | 2026-12-08 · `036942c` | `973f2fe386174059680e5e010e2aa920053ebf2e` |
| 222 | TCEVT_032 | TCEVT_032 | Blocked | Z222, AC222, AF222:AG222 | 2026-12-08 · `036942c` | `41841192245c8c1ab6e87dc213b7adbe3e30f638` |
| 223 | TCEVT_033 | TCEVT_033 | Blocked | Z223, AC223, AF223:AG223 | 2026-12-08 · `036942c` | `5751a8906defcbf14cab7ad1784de9f6a3147c03` |
| 224 | TCWALL_001 | TCWALL_001 | Blocked | Z224, AC224, AF224:AG224 | 2026-12-08 · `5b3b0fd` | `e50f13e6c7949698763db685207214f92453bef5` |
| 225 | TCWALL_002 | TCWALL_002 | Blocked | Z225, AC225, AF225:AG225 | 2026-12-08 · `5b3b0fd` | `ceb570037abf7b0678a4768a343754519d0c2ac3` |
| 226 | TCWALL_003 | TCWALL_003 | Blocked | Z226, AC226, AF226:AG226 | 2026-12-08 · `5b3b0fd` | `e4add7f1f416a3c254e54554ddb62d41846a9c2d` |
| 227 | TCWALL_004 | TCWALL_004 | Blocked | Z227, AC227, AF227:AG227 | 2026-12-08 · `5b3b0fd` | `30632b232807978a7195194d546ee94ce30d9882` |
| 228 | TCWALL_005 | TCWALL_005 | Blocked | Z228, AC228, AF228:AG228 | 2026-12-08 · `5b3b0fd` | `0cdd54933079463df4ae892e304dbe207f2a84d6` |
| 229 | TCWALL_006 | TCWALL_006 | Blocked | Z229, AC229, AF229:AG229 | 2026-12-08 · `5b3b0fd` | `a58404a364f9fc9fc76c8c024060aa77d14e4ca0` |
| 230 | TCWALL_007 | TCWALL_007 | Blocked | Z230, AC230, AF230:AG230 | 2026-12-08 · `5b3b0fd` | `7e42a2db066534807d123db11f51cbaa1a205f59` |
| 241 | TCCPB_001 | TCCPB_001 | Failed | Z241, AC241, AF241:AG241 | 2026-12-08 · `036942c` | `6626c64a2c7776634fccd3013e34014f9229e61a` |
| 242 | TCCPB_002 | TCCPB_002 | Failed | Z242, AC242, AF242:AG242 | 2026-12-08 · `036942c` | `c4b09544b76041f150d784fc6aa9f794d62d59fe` |
| 243 | TCCPB_003 | TCCPB_003 | Blocked | Z243, AC243, AF243:AG243 | 2026-12-08 · `036942c` | `3914d31065f8071e258eaf9e327e63f7c092d7cf` |
| 244 | TCCPB_004 | TCCPB_004 | Blocked | Z244, AC244, AF244:AG244 | 2026-12-08 · `036942c` | `dc64f16ec0441da95006a311352f884e39171af8` |
| 245 | TCCPB_005 | TCCPB_005 | Blocked | Z245, AC245, AF245:AG245 | 2026-12-08 · `036942c` | `2e9382cc39780c72c9ed2578e9359d8c7a00512d` |
| 246 | TCCPB_006 | TCCPB_006 | Blocked | Z246, AC246, AF246:AG246 | 2026-12-08 · `036942c` | `bddf0064c88038ca43c7710d58cdb7bfafff858d` |
| 247 | TCCPB_007 | TCCPB_007 | Blocked | Z247, AC247, AF247:AG247 | 2026-12-08 · `036942c` | `3f7058dc6ff67ed83f6cf49b325b2c14a1677e99` |
| 248 | TCCPB_008 | TCCPB_008 | Blocked | Z248, AC248, AF248:AG248 | 2026-12-08 · `036942c` | `aa3df9dcc4cf9af8bcd8efbe9976953bbb93d4f7` |
| 249 | TCCPB_009 | TCCPB_009 | Blocked | Z249, AC249, AF249:AG249 | 2026-12-08 · `036942c` | `478dbfa28f756eb8329dbd7d3e83efcd823cb846` |
| 250 | TCCPB_010 | TCCPB_010 | Blocked | Z250, AC250, AF250:AG250 | 2026-12-08 · `036942c` | `7981d2396f2a0efbe479ef5ab3f8bc3fc80506f9` |
| 251 | TCCPB_011 | TCCPB_011 | Blocked | Z251, AC251, AF251:AG251 | 2026-12-08 · `036942c` | `b24d40a2ee4c2df87fc892b8cd3f0881195cdf9c` |
| 252 | TCCPB_012 | TCCPB_012 | Blocked | Z252, AC252, AF252:AG252 | 2026-12-08 · `036942c` | `076e50aef29f0529ff9b2a0d820ddc834c01d8f3` |
| 253 | TCCPB_013 | TCCPB_013 | Blocked | Z253, AC253, AF253:AG253 | 2026-12-08 · `036942c` | `9ee0cc67b0031ae85258ccd00c29c0e63cbf2bb8` |
| 254 | TCCAM_001 | TCCAM_001 | Failed | Z254, AC254, AF254:AG254 | 2026-12-08 · `c121b6e` | `3f3da5e2216659d1f979ce5dc64bc450dfbe4897` |
| 255 | TCCAM_002 | TCCAM_002 | Failed | Z255, AC255, AF255:AG255 | 2026-12-08 · `c121b6e` | `436f405920c065966b791284bc884644d57ea304` |
| 256 | TCCAM_003 | TCCAM_003 | Failed | Z256, AC256, AF256:AG256 | 2026-12-08 · `c121b6e` | `94ba50f03772fb1a9dcac7769f6e8e8db78eb9d8` |
| 257 | TCCAM_004 | TCCAM_004 | Failed | Z257, AC257, AF257:AG257 | 2026-12-08 · `c121b6e` | `3dcc4486521b55cfde8e87db57777a305ffd6c5a` |
| 258 | TCCAM_005 | TCCAM_005 | Blocked | Z258, AC258, AF258:AG258 | 2026-12-08 · `c121b6e` | `a7486c792ad6a9598492217dffe0d7c5906be684` |
| 259 | TCCAM_006 | TCCAM_006 | Blocked | Z259, AC259, AF259:AG259 | 2026-12-08 · `c121b6e` | `a242eb5e6067a7a92b593ec1b3da5c566f0baa64` |
| 260 | TCCAM_007 | TCCAM_007 | Failed | Z260, AC260, AF260:AG260 | 2026-12-08 · `c121b6e` | `7f035394d1db3978951a8b760c5a5f6fc5748e5c` |
| 261 | TCCAM_008 | TCCAM_008 | Blocked | Z261, AC261, AF261:AG261 | 2026-12-08 · `c121b6e` | `9bd6a34100fe7154c17f9240560aed08008733b2` |
| 288 | TCEDG_001 | TCEDG_001 | Passed | Z288, AC288, AF288:AG288 | 2026-12-09 · `35198df` | `a8501b8a529ba75161abbeabea342516022433e6` |
| 289 | TCEDG_002 | TCEDG_002 | Passed | Z289, AC289, AF289:AG289 | 2026-12-09 · `35198df` | `435921302f696680915e34bbb457e0438feb756d` |
| 290 | TCEDG_003 | TCEDG_003 | Passed | Z290, AC290, AF290:AG290 | 2026-12-09 · `35198df` | `1b48a47bc277ecf11322608c3c65fad4413d8fa2` |
| 291 | TCEDG_004 | TCEDG_004 | Failed | Z291, AC291, AF291:AG291 | 2026-12-09 · `35198df` | `696195e849a06902bbc322c4547d1c06f61d9aa2` |
| 292 | TCEDG_005 | TCEDG_005 | Blocked | Z292, AC292, AF292:AG292 | 2026-12-09 · `35198df` | `361ad4330c0550ccb5bd0757a9390116a03a4ebc` |
| 293 | TCEDG_006 | TCEDG_006 | Failed | Z293, AC293, AF293:AG293 | 2026-12-09 · `35198df` | `ed2d66a721d4b17c8868146843ef60802b50d329` |
| 294 | TCEDG_007 | TCEDG_007 | Failed | Z294, AC294, AF294:AG294 | 2026-12-09 · `35198df` | `6adcc161e375de6c02eaf859d5894444c56d77b5` |
| 295 | TCEDG_008 | TCEDG_008 | Blocked | Z295, AC295, AF295:AG295 | 2026-12-09 · `35198df` | `412c80648eb2da8b8cf4e7ea73e73ff63b9dfebd` |
| 296 | TCEDG_009 | TCEDG_009 | Blocked | Z296, AC296, AF296:AG296 | 2026-12-09 · `35198df` | `d44dd7e50cd9d0cfd82b858617b11efd1d9d1c27` |
| 297 | TCEDG_010 | TCEDG_010 | Failed | Z297, AC297, AF297:AG297 | 2026-12-09 · `35198df` | `5439d49d8738afe93f65ebbe4b03acb34be27f03` |
| 298 | TCEDG_011 | TCEDG_011 | Passed | Z298, AC298, AF298:AG298 | 2026-12-09 · `35198df` | `3e07f70dd9224735bcc885d82719c6fdf6b2e960` |
| 299 | TCEDG_012 | TCEDG_012 | Blocked | Z299, AC299, AF299:AG299 | 2026-12-09 · `35198df` | `f2c41f009bd43203e4f4deea3f0dae7ec06d7c77` |
| 300 | TCEDG_013 | TCEDG_013 | Blocked | Z300, AC300, AF300:AG300 | 2026-12-09 · `35198df` | `7691fdcf863ed4e13a8cb3d934aa8f01a9523c28` |
| 301 | TCEDG_014 | TCEDG_014 | Blocked | Z301, AC301, AF301:AG301 | 2026-12-09 · `35198df` | `a8d0316cc326b22f155f96544fff11fef520321f` |
| 302 | TCEDG_015 | TCEDG_015 | Blocked | Z302, AC302, AF302:AG302 | 2026-12-09 · `35198df` | `1377ea4eeb7818e332f457838131bce0457a8b99` |
| 303 | TCEDG_016 | TCEDG_016 | Failed | Z303, AC303, AF303:AG303 | 2026-12-09 · `35198df` | `07debc6a3b9037673b23088c999b2cc28ee9e5b8` |
| 304 | TCEDG_017 | TCEDG_017 | Blocked | Z304, AC304, AF304:AG304 | 2026-12-09 · `35198df` | `849e37c9c29aec1c0600c76594198b378fe2e89f` |
| 305 | TCEDG_018 | TCEDG_018 | Failed | Z305, AC305, AF305:AG305 | 2026-12-09 · `35198df` | `2a4f47332c524a395e702a111b587c5c0b8887fb` |
| 306 | TCEDG_019 | TCEDG_019 | Blocked | Z306, AC306, AF306:AG306 | 2026-12-09 · `35198df` | `ecbe579fb40c74bea8db45364ac3c7f1f5775a24` |
| 307 | TCEDG_020 | TCEDG_020 | Failed | Z307, AC307, AF307:AG307 | 2026-12-09 · `35198df` | `fc1fe34af45e8a3a1131148390479334fc4c5fd7` |
| 308 | TCEDG_021 | TCEDG_021 | Failed | Z308, AC308, AF308:AG308 | 2026-12-09 · `35198df` | `b36cf8e6ccc2cb3a11b20959b394cd4d780571b7` |

### Dashboard cần đối chiếu tiếp

Đợt 09/12 chèn 013–014 và 029–031. Bảng dưới giữ kết quả lịch sử từ lượt review ngày 03/12 trên `e1ed69c` cho các kịch bản chưa đưa trạng thái vào Round 2. Các ca mới chờ lượt chạy theo requirement hiện tại.

| TC_ID lúc chạy | TC_ID hiện tại | Kết quả lịch sử | Việc tiếp theo |
|---|---|---|---|
| TCDASH_002 | TCDASH_002 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_003 | TCDASH_003 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_007 | TCDASH_007 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_013 | TCDASH_015 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_014 | TCDASH_016 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_015 | TCDASH_017 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_016 | TCDASH_018 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_018 | TCDASH_020 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_025 | TCDASH_027 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_026 | TCDASH_028 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_027 | TCDASH_032 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_028 | TCDASH_033 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_029 | TCDASH_034 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_030 | TCDASH_035 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_031 | TCDASH_036 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_034 | TCDASH_039 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |
| TCDASH_035 | TCDASH_040 | Blocked | Rà lại theo requirement Dashboard ngày 09/12. |


## Đối chiếu thay đổi ngày 01/01/2027 · TC01B

| Mã lúc chạy hoặc bàn giao | Mã live | Kết quả cũ | Căn cứ |
| --- | --- | --- | --- |
| TCCOMPAT_007 Android giả lập | — | Giữ lịch sử bàn giao 25/12, chưa chạy QA | A562–567 là TCCOMPAT_001–006, A568 là TCPERF_001. |
| TCCOMPAT_008 iOS giả lập | — | Giữ lịch sử bàn giao 25/12, chưa chạy QA | Không có hàng live để chuyển kết quả. |
| TCROLE_014 điện thoại | TCROLE_014 nghiệm thu ma trận | Chưa có kết quả để chuyển | A355 là kịch bản ma trận bốn nhóm, khác kịch bản đã bỏ. |
| TCLOG_027–030 mã lịch sử | TCLOG_027–030 MFA | Giữ các dòng cũ trong lịch sử | A70–73 là kịch bản MFA hiện tại, không gán kết quả theo mã trùng. |

Bản nhóm B chỉ chạy kiểm build, offline và dry-run. Giữ kết quả trên sheet ở trạng thái hiện tại. [Bàn giao](../handoff/TC01B.md)
