# Các điểm cần Rin chốt · Swine Farm

**24/12/2026 · 23 module · 546 TC_ID · 58 mục để trả lời dần**

Có **42 câu về yêu cầu và cách kiểm**, **8 mục nghiệm thu** và **8 mục chuẩn bị QA**. Mỗi quyết định chung chỉ hỏi một lần. Đây là danh sách đối chiếu, gồm cả câu hỏi mới phát hiện khi so các nguồn. Các lựa chọn chưa phải quyết định.

**Nên trả lời trước** Q01 về phiên bản, Q04–Q11 về lưu dữ liệu và phân quyền, Q13–Q16 về cảnh báo và pipeline. Nếu đang làm riêng một module, tra [bảng 23 module](#tra-cứu-theo-module) rồi tìm mã Q trong file.

**Cách ghi** Điền vào cột cuối hoặc nhắn mã Q kèm câu trả lời. Ví dụ `Q04 A · áp dụng cả ba module · 25/12` hoặc `Q45 chờ CP`. Có thể trả lời khác phương án gợi ý. Dấu □ là chưa trả lời. Khi chốt, ghi thêm ngày và ngoại lệ nếu có. Không điền mật khẩu, token, địa chỉ nội bộ, ảnh hoặc tên người thử.

| Nhóm | Mã | Việc cần làm |
|---|---|---|
| Quy tắc chung | Q01–Q17 | Chọn phạm vi và cách xử lý khi các nguồn khác nhau |
| Kịch bản | Q18–Q42 | Xác nhận bước, dữ liệu hoặc Expected cho từng ca |
| Nghiệm thu | Q43–Q50 | Ghi tiêu chí và mốc CP phê duyệt nếu cần |
| Chuẩn bị QA | Q51–Q58 | Điền khi xếp lịch. Trả lời phần yêu cầu không đồng nghĩa cho phép chạy |

## Quy tắc chung và phân quyền

| Mã | Phạm vi | Điểm cần chốt | Phương án hoặc nội dung cần điền | Rin trả lời · ngày |
|---|---|---|---|---|
| **Q01** | Tất cả · SRS v0.3 ngày 23/12 và lịch sử 06 dòng 188 | Khi SRS mới khác Testcases, dùng mốc nào cho đợt sửa? | **A** Giữ Testcases làm chuẩn chạy, chỉ sửa từng mục đã duyệt. **B** Chuyển cả bộ theo bản SRS chỉ định, ghi phiên bản và ngày. | □ |
| **Q02** | Các module có mobile · tra cột Mobile ở cuối file | SRS giới hạn máy tính và TV trong LAN. Có tính Android Chrome và iOS Safari vào nghiệm thu? | **A** Giữ hồi quy riêng, phân biệt giả lập và máy thật. **B** Tính vào nghiệm thu. **C** Đưa ra khỏi phạm vi sau khi duyệt danh sách. | □ |
| **Q03** | TCCOMPAT_001–003, 007–008 | Firefox và trình duyệt di động có bắt buộc như Chrome và Edge trên máy tính không? | **A** Chrome và Edge bắt buộc, Firefox mở rộng, mobile theo Q02. **B** Giữ cả ma trận sheet. | □ |
| **Q04** | TCEVT_034 bước 8 · TCFACE_020 và TCFMON_022 bước 3, 5 | Ngày 181, sheet yêu cầu mất cả dòng sự kiện và lượt. SRS §3.1.1 giữ sự kiện và nhật ký sau khi tệp hết hạn. Xóa phần nào? | **A** Giữ dòng và hết hạn ảnh, video. **B** Giữ Expected hiện tại. **C** Tách theo loại nhật ký. Ngày 179 còn bằng chứng. | □ |
| **Q05** | TCCAM_002, 011, 013, 016–017, 027, 035–036 · TCNAV_012–013, 018–019 · TCROLE_002 · TCUSER_024 · TCWALL_015 · TCDASH_004, 033 | FR-ADM-04 chuyển camera sang Ngừng sử dụng. TC còn nút và hộp Xóa cho System Admin. Dùng thao tác nào? | **A** Chuyển sang Ngừng sử dụng, giữ lịch sử và kiểm không ai xóa được. **B** Giữ luồng cũ. Chỉ rõ hộp thay thế ở TCNAV nếu đổi. Chốt cách trả dữ liệu camera sau kiểm thử. | □ |
| **Q06** | TCUSER_002, 004, 007–008, 016, 018–021, 024–025, 030–031 · TCROLE_004, 009 · TCSEC_004 | FR-ADM-07 bản Việt cấm khóa và xóa tài khoản. Tiếng Anh còn nói đến khóa. Hai mức chỉ thêm và thêm kèm xóa có giữ không? | **A** Chỉ thêm và sửa theo cấp. **B** Cho khóa, cấm xóa. **C** Giữ ma trận TC. Ghi cách xử lý Suspended và các TC xóa cũ. | □ |
| **Q07** | TCUSER_011, 016, 018, 021 · TCROLE_004 | System Admin được tạo, sửa System Admin khác không? TC và mô tả tiếng Anh cho phép, tiêu chí FR-ADM-07 chỉ nêu ba cấp dưới. | **A** Chỉ cấp dưới. **B** Cho phép ngang cấp với System Admin. Tách riêng quy tắc tự đổi nhóm. | □ |
| **Q08** | TCUSER_024–025 · TCROLE_009 · TCFACE_039 · TCVEH_045 | Quyền xóa hồ sơ đăng ký của Pigpro ở 024 là ⊗ nhưng 025 có công tắc bật. Giữ dòng xóa và nhãn “Thêm/Xoá” hay “Thêm & xoá” thế nào? | **A** Gỡ quyền xóa theo SRS. **B** Giữ dòng khóa cố định. **C** Cho chỉnh, ghi nhóm và nhãn chuẩn. Dev xác nhận tên trường sau khi chốt. | □ |
| **Q09** | TCUSER_027–028 · TCROLE_005–011 | Lưu quyền xong, phiên đang mở phải đổi trong 5 giây không F5 hay sau tải lại theo FR-ADM-08? | **A** Cả API và UI sau tải lại. **B** Cả hai trong 5 giây không F5. **C** Tách thời hạn từng bên. | □ |
| **Q10** | TCROLE_003, 005–008 · TCCAM_016–017 · TCFACE_013 · TCFMON_015 · TCPPE_016 | Công tắc nào chi phối Start, Stop và chỉnh vùng khi đổi riêng từng quyền? TC gắn pipeline với Xử lý sự kiện. SRS gộp pipeline và ROI với quản lý camera. | **A** Theo ma trận SRS. **B** Pipeline theo Xử lý sự kiện, ROI theo Cấu hình thuật toán AI. **C** Ghi theo từng hành động. | □ |
| **Q11** | TCROLE_010 · TCUSER_024–026 · TCFACE_030, 036, 044 · TCVEH_049 | Operator được thêm, sửa, ghi đè hoặc khóa những hồ sơ nào? SRS cho đăng ký nhưng cấm sửa và khóa. TCROLE và TCVEH có bước sửa thành công. | **A** Chỉ thêm, cấm sửa, ghi đè và khóa. **B** Cho cả thêm và sửa. **C** Tách mặt, xe và nhập hàng loạt. | □ |
| **Q12** | TCFACE_021, 044 · TCFMON_023 · TCPPE_022 · TCPIG_023 · TCVEH_049 | Operator bị cấm tải và xuất. Giữ ngoại lệ ẩn Export ở hồ sơ FaceID nhưng hiện mờ ở nhật ký không? | **A** Giữ từng TC. **B** Thống nhất hiện và khóa. **C** Thống nhất ẩn. Kiểm quyền xem và từ chối tải riêng. | □ |
| **Q13** | TCFACE_012 bước 7–8 · TCWALL_010 bước 2 · TCFMON_008 · TCEVT · TCDASH | Người lạ, hồ sơ hết hạn và Denied dùng mức nào? FR-FID-09, FR-FMO-02 bản Việt và §3.1.1 ghi Critical, bản Anh và một số TC ghi Medium. Mức này quyết định Alert. | **A** Critical khi thấy rõ vi phạm. **B** Medium theo TC. **C** Tách theo dịch vụ và lý do. Mặt bị che ở Monitoring chỉ ghi log. | □ |
| **Q14** | TCPIG_009 bước 9, 013 bước 3 · TCWALL_010 · TCVEH_018 · TCEVT | Lệch đếm, mất camera và xe chưa đăng ký đang có TC dùng Medium. SRS ghi High cho lệch đếm, Critical cho mất camera. | Ghi ba mức. Đề xuất High, Critical và tách xe chưa đăng ký khỏi xe bị từ chối vẫn đi vào. Rà lại chuông, Dashboard, Alert. | □ |
| **Q15** | TCPERF_002 · TCFACE_008 · TCFMON_005 · TCVEH · TCPPE_005 | Mốc 3 giây áp cho nút phản hồi hay pipeline thực sự chạy và dừng? Các TC nghiệp vụ còn chờ giới hạn từ dev. | **A** Hiệu lực trong 3 giây như TCPERF. **B** Tách UI và chạy thực tế, ghi số giây bật và tắt theo dịch vụ. P95 xử lý sự kiện là phép đo khác. | □ |
| **Q16** | TCFACE_011–012 · TCFMON_008, 012, 014, 019 · TCVEH_019 | Điều kiện đầu vừa ghi dừng vừa ghi đang chạy. Ai chuẩn bị pipeline? | **A** FaceID và xe bắt đầu dừng, test bật rồi trả lại. Monitoring chỉ camera thử chạy sẵn. **B** Dev chuẩn bị chạy sẵn cả ba. Ghi ngoại lệ theo mã. | □ |
| **Q17** | TCFPZ_008 · TCFMON_012 · TCPPE_011 · TCPIG_015 | Giữ cách áp dụng vùng khác nhau theo dịch vụ không? | **A** FaceID và PPE cần khởi động lại, Monitoring áp ngay, Pig chỉ sửa ngoài phiên. **B** Ghi quy tắc mới theo dịch vụ. | □ |

## Kịch bản theo module

| Mã | Phạm vi | Điểm cần chốt | Phương án hoặc nội dung cần điền | Rin trả lời · ngày |
|---|---|---|---|---|
| **Q18** | TCLOG_026 · R2 · TCSEC | Bước 2–5 và hai request đầu chưa tự động hóa. Bằng chứng nào đủ để kết luận cả ca? | **A** Giữ partial đến khi có biên bản kiểm riêng cho phần thiếu. **B** Tách phần cần đánh giá chuyên trách thành ca riêng. | □ |
| **Q19** | TCLOG_032 | Automation chỉ kiểm thuộc tính ở bước 7. Có cần kiểm lưu và điền lại bằng Chrome thật ở bước 1–6 không? | **A** Bắt buộc kiểm tay bằng tài khoản thử. **B** Tách khỏi nghiệm thu automation, giữ biên bản thủ công. | □ |
| **Q20** | TCUXUI_016 bước 7–9 · 014, 017, 018, 024 | Mở chuông làm số chưa đọc về 0 nhưng I87 vẫn đòi API trả 1 sau khi mở. Đọc khi nào? | **A** Đọc 1 trước khi mở và 0 sau khi mở. **B** Giữ thứ tự và đổi bước 9 thành 0. **C** Giữ 1, nêu ngoại lệ. | □ |
| **Q21** | TCNAV_012 bước 7 · TCCAM | API từng trả id, I119 yêu cầu cameraId. Chọn khóa nào khi xác minh camera còn tồn tại? | **A** Giữ cameraId, dev sửa hợp đồng. **B** Đổi sang id sau khi dev xác nhận hai trường cùng ý nghĩa. Xét cùng Q05. | □ |
| **Q22** | TCDASH_001, 026 · TCLANG_016 · DASH-HOME-11 | Camera Health theo bộ lọc chung 7 ngày hay mặc định 6 tháng, chuyển sang 30 ngày bằng lọc riêng như 026? | **A** Theo bộ lọc chung. **B** Giữ lọc riêng. Ghi nhãn trục ngày dd/mm hay tháng mm/yyyy cho mỗi chế độ và tooltip VI/EN. | □ |
| **Q23** | TCEVT_003, 022 · I195, I214 | Hợp đồng summary ghi criticalEvents, warningEvents nhưng QA ghi nhận critical, medium. Giữ khóa nào và High cộng vào đâu? | **A** Giữ TC, Critical gồm High và Critical. **B** Duyệt đổi khóa sau khi dev xác nhận ý nghĩa từng tổng. | □ |
| **Q24** | TCWALL · WALL-LIVE-19/20 | Hai yêu cầu về token luồng và luồng phụ trong lưới chưa có TC riêng ở 227–243. Có mở rộng không? | **A** Thêm hai ca sau khi chốt Expected. **B** Gắn vào ca hiện hữu. **C** Để ngoài đợt này. | □ |
| **Q25** | TCCPB_010 · F253, bước 7–9 | Ngày 30 của tháng 31 ngày, D−29 vẫn cùng tháng. Có ngày D−31 lùi hai tháng. Bước chuyển lịch giả định chỉ lùi và tiến một tháng. | **A** Điều hướng theo đúng tháng chứa từng mốc và trở về tháng hiện tại. **B** Giới hạn ngày chạy sao cho các mốc khớp thao tác cố định. | □ |
| **Q26** | TCUSER_011–012, 025 | Hộp đang mở che nút đổi VI. Đóng rồi đổi ngôn ngữ và mở lại có đủ kiểm tra không? | **A** Chấp nhận nếu chỉ kiểm bản dịch. **B** Phải đổi ngay trong hộp, giữ trạng thái nhập. | □ |
| **Q27** | TCFACE_001, 022, 037 | Nhãn giữa TC và Review khác nhau ở tên trang, tab đăng ký và danh sách hồ sơ. Dùng bộ nào? | **A** FaceID Access Control, FaceID Registration, Registered Profiles theo TC. **B** Face Access Control, Face Registration, Register Profiles theo Review. | □ |
| **Q28** | TCFACE_011 bước 4 · 012 bước 4 · TCACC_002 | Khẩu trang hiển thị Unknown hay cần người rà soát? Lý do hết hạn có tách khỏi vô hiệu hóa không? | Ghi kết quả và lý do EN theo tình huống. Đề xuất Unknown cho mặt che, Denied và FaceID expired cho hết hạn. Tách trạng thái rà soát khỏi kết quả nhận diện. | □ |
| **Q29** | TCFACE_014 bước 3 · FACE-LOG-05, GEN-11 | Giữ cột Confidence trong nhật ký FaceID dù mô tả riêng đang lệch không? | **A** Giữ riêng FaceID theo TC và GEN-11. **B** Bỏ, cập nhật thứ tự cột và file xuất. | □ |
| **Q30** | TCFACE_014 bước 7, 017 · TCVEH_002, 025 | API không truyền ngày hoặc chỉ trả 200 lượt. Tổng chân bảng tính theo ngày, bộ lọc hay toàn bộ lịch sử? | **A** Đếm toàn bộ lượt khớp bộ lọc, mặc định hôm nay nếu UI chọn hôm nay. **B** Tổng toàn lịch sử. Dev cấp total hoặc phân trang, không lấy số dòng đang hiện. | □ |
| **Q31** | TCFACE_018 bước 7 · TCFMON_020 bước 3, 6 | Lượt thiếu ảnh hiện mắt mờ, dấu “—” hay cả hai? Ngày trong tên tệp Monitoring theo G441 là yyyymmdd, ví dụ GEN-10 dùng yyyy-mm-dd. | Ghi cách hiện từng module và mẫu ngày. Đề xuất giữ TC, dùng yyyymmdd cho Monitoring. | □ |
| **Q32** | TCFACE_026 | SRS cho chụp camera hoặc tải ảnh đăng ký. TC hiện kiểm chụp. Có bổ sung đường tải ảnh? | **A** Bổ sung TC riêng cho tải ảnh. **B** Chỉ kiểm chụp trong đợt này. | □ |
| **Q33** | TCFACE_028 bước 6–7 · FACE-REG-16 · ảnh hưởng 026–030, 035–036 | Cùng khuôn mặt khác User ID tạo hồ sơ thứ hai hay từ chối 409? Lần ba chỉ nêu ID. | **A** Từ chối theo FACE-REG-16. **B** Tạo theo TC. Xác nhận có dùng lại dữ liệu lần đầu ngoài ID không. | □ |
| **Q34** | TCFACE_038–039, 042–043 | Hết hạn tự thành Expired hay gộp với Disabled như ghi chú cũ? | **A** Giữ hai trạng thái theo TC. **B** Gộp, ghi nhãn và cách lọc. | □ |
| **Q35** | TCFPZ_001 bước 3, 6 và 003 bước 4–5 · FR-ADM-05 | Quy tắc nhiều vùng đa giác có áp cho vùng đặt mặt không? | **A** Giữ một khung chữ nhật và oval riêng cho FaceID. **B** Áp nhiều vùng, nêu cách chọn vùng hiệu lực. | □ |
| **Q36** | TCVEH_033–034, 037 · TCROLE_010 | Vendor bắt buộc nhưng thiếu ở một số dữ liệu. Trình duyệt chỉ báo một ô mỗi lần. Có chấp nhận trình tự đang dùng? | **A** Điền Vendor mẫu An Phát và ngày hợp lệ cho ca kiểm trường khác, 034 điền dần và bấm lại. **B** Chỉ định dữ liệu và thứ tự khác. | □ |
| **Q37** | TCVEH_046, 049 bước 3 | 049 sửa Note nhưng 046 không liệt kê Note. Nếu Q11 còn cho sửa thì dùng ô nào? | **A** Bổ sung Note vào 046. **B** Đổi 049 sang trường có thật, ghi tên. **C** Chuyển thành kiểm từ chối sửa. | □ |
| **Q38** | TCVEH_022 | Có kiểm màu viền và nhãn vùng thuật toán dù H không khép vùng này? | **A** Thêm lại đỉnh, khép để kiểm màu, xóa tại bước 7 như code. **B** Bỏ phần màu khỏi G. | □ |
| **Q39** | TCVEH_013, 015–018, 020, 028 · TCACC_007 | Quy tắc đạt rửa sơ bộ và lịch hẹn Scheduled dựa trên dữ liệu nào? | Ghi các mặt xe phải quan sát, cách xử lý góc khuất, ai xác nhận và nguồn lịch hẹn. Tách rửa sơ bộ khỏi thời lượng phun. | □ |
| **Q40** | TCPIG_006 bước 4 · TCACC_005 | Sai số 2% của phiên thử đúng chiều đang là tạm thời. CP duyệt ngưỡng nào và làm tròn thế nào khi mẫu nhỏ? | Ghi % hoặc số con được lệch. Giữ tiêu chí không cộng chiều ngược. Tách ngưỡng phiên chức năng khỏi trung bình nghiệm thu. | □ |
| **Q41** | TCPIG_010 bước 6–8 · M04 | Reset phiên đang chạy thì sheet muốn mất dòng hoặc API trả hủy. SRS giữ phiên Cancelled trong lịch sử. Có cho dùng lại mã lô không? | **A** Lưu Cancelled, loại khỏi tổng đã lưu, cho tái dùng mã nếu phân biệt bằng ID phiên. **B** Giữ sheet. Ghi quy tắc mã lô. | □ |
| **Q42** | TCPIG_009, 017–022 · M04 | SRS có xác nhận phiên, lý do chênh lệch, đính chính và PDF. Có bổ sung nhóm TC cho biểu mẫu không? | **A** Tách nhóm sau khi CP cấp mẫu và người ký. **B** Chỉ giữ luồng đếm và lịch sử trong đợt này. | □ |

## Tiêu chí nghiệm thu cần thống nhất với CP và QA

| Mã | Phạm vi | Điểm cần chốt | Phương án hoặc nội dung cần điền | Rin trả lời · ngày |
|---|---|---|---|---|
| **Q43** | TCACC_001, 004–007 · AC-01–05 | Dùng mẫu đầy đủ hay đề nghị CP duyệt mẫu thay thế cho từng dịch vụ? | **A** Giữ FaceID 500 người, LPR 600 lượt, đếm 10 phiên × 100 con, PPE 12 phiên × 100 người, phun 100 phiên. **B** Ghi mã AC dùng mẫu thay thế, cỡ mẫu, phân bổ hai trại và mốc CP duyệt. | □ |
| **Q44** | TCACC_002 · FR-FID-09 | TC yêu cầu nhầm không quá 1% nhưng chưa điền số lượt lạ và hết hạn. FR-FID-09 có phép thử riêng 20 lượt lạ, tối đa 1 lỗi. Dùng cả hai không? | Ghi N lạ, N hết hạn, số lỗi cho phép từng nhóm và cách tính chung. Đề xuất tách phép thử chức năng 20 lượt khỏi nghiệm thu 1%. | □ |
| **Q45** | TCACC_003 · FR-FMO-02 | Cần bao nhiêu lượt quen và lạ, tỷ lệ đúng từng nhóm bao nhiêu? SRS chỉ yêu cầu có lượt đúng của cả hai nhóm trong thử 10 + 10, cho phép bỏ sót. TC yêu cầu mỗi lượt có dòng. | Ghi N quen, N lạ, ngưỡng từng nhóm và cách tính lượt bỏ sót, che mặt. Không áp ngưỡng FaceID cổng sang Monitoring. | □ |
| **Q46** | TCACC_006 · TCPPE_008–009 · AC-03 | Chấm F1 trung bình 12 phiên hay tỷ lệ đúng? Lượt không quan sát đủ có tính vào mẫu không? | Ghi công thức, tỷ lệ đủ bộ và vi phạm, cách loại lượt không đủ điều kiện. Sheet dùng F1 ≥98% và sai ≤2%. | □ |
| **Q47** | TCACC_007 · AC-05 · TCVEH_013, 016, 018, 020, 028 | Sheet dùng F1 ≥99%, nêu mức thiếu 5%. SRS nêu dung sai 10%. Phiên 65 giây trên mốc 60 xử lý thế nào? | Ghi công thức, dung sai, biên bằng ngưỡng và cách chấm hoặc loại lượt trong dải. 65 giây đủ thời lượng tối thiểu, cần chốt riêng việc tính vào mẫu. | □ |
| **Q48** | TCACC_001–007 · SRS chỉ tiêu cảnh báo sai | Sai số dự đoán và tỷ lệ cảnh báo sai có phải hai chỉ tiêu độc lập? Sheet có chỗ dùng 100% trừ F1, SRS dùng số sự kiện sai trên tổng sự kiện. | **A** Báo riêng, phân dịch vụ, không áp chỉ tiêu cảnh báo sai FaceID cho Monitoring. **B** Ghi công thức CP phê duyệt. | □ |
| **Q49** | TCPERF_001–005 · AC-06–07 · TCINS_008, 011 | Đo tải 96 giờ theo TC gồm 24 giờ ép tải rồi 72 giờ thường, hay tối thiểu 72 giờ đủ tải thiết kế theo SRS? Có bổ sung đo độ trễ cảnh báo 100 sự kiện và thử mất Internet 4 giờ không? | Ghi bài bắt buộc, thời lượng, số camera và phiên, P95 cho CPU, GPU, RAM, giải mã video, thời hạn phục hồi. Tách lịch ép tải khỏi bài đo giới hạn 60%. | □ |
| **Q50** | TCSEC_007 · nghiệm thu bảo mật | TC ghi không có cảnh báo High và gửi báo cáo Medium, Low. Điều kiện đóng UAT của SRS còn xét lỗi Critical và High chưa xử lý. Dùng bằng chứng nào để ký? | Ghi người duyệt, phạm vi báo cáo và quy tắc xử lý tồn đọng. Đề xuất phân biệt kết quả một ca với điều kiện đóng UAT. | □ |

## Lịch và phạm vi thử nghiệm

| Mã | Phạm vi | Điểm cần chốt | Phương án hoặc nội dung cần điền | Rin trả lời · ngày |
|---|---|---|---|---|
| **Q51** | TCINS_001–011 · TCPERF · TCSEC | Môi trường nào được dùng cho từng đợt, khi nào IT và QA cùng trực? | Ghi bí danh môi trường, trại, khung giờ, đầu mối, giới hạn tác động và cách xác nhận phục hồi. Tách TEST khỏi hai trại. | □ |
| **Q52** | TCLOG_006–008, 018–019 · TCNAV · TCUXUI · TCLANG | Khi nào có tài khoản thử riêng, bộ đếm sai về 0 và lượt kiểm phiên 60 phút hoặc thay TTL? | Ghi lịch độc quyền theo PB-012, vai trò và người trả TTL. Dev xác nhận mã sai mật khẩu, thời hạn và camera tạo sự kiện. | □ |
| **Q53** | TCEDG_006–010, 012–015, 022 · TCNAV_015 | Máy cô lập nào được dùng để dừng và bật PPE, thử quyền restart, thay tải ổ đĩa, RAM, GPU? | Ghi riêng thao tác cho phép, cửa sổ và người khôi phục. 014 chỉ cần đối chứng đọc. TCNAV_015 chỉ mở hộp, không restart. | □ |
| **Q54** | TCCAM · TCWALL_008–010, 014–015 · TCPIG_013 · TCEVT | Camera nào được rút và cắm lại, camera nào dành riêng cho tạo dữ liệu, người thật và thử sự kiện? | Ghi bí danh, dịch vụ, người tại hiện trường, lịch cô lập và cách trả kết nối. Tách quyền ngắt camera khỏi quyền sửa cấu hình. | □ |
| **Q55** | TCFACE · TCFPZ · TCFMON · TCROLE_008 | Camera FaceID đã xác nhận riêng nhưng pipeline thực tế dùng chung 9 camera. Có môi trường tách riêng để Stop và thử ghi vùng chưa? | Ưu tiên pipeline riêng. Nếu dùng nhóm, cần ghi rõ phạm vi ảnh hưởng, thời gian, người phụ trách và phương án khôi phục. Không suy quyền Stop cả nhóm từ tên một camera. | □ |
| **Q56** | TCFACE · TCFPZ_008–009 · TCFMON_008, 012–014, 019 · TCACC | Ai bố trí người thử, dữ liệu được phép dùng và nguồn đối chứng số khung? | Ghi đầu mối và lịch. TCFMON_014 cần bằng chứng số khung xử lý liên tiếp có tâm mặt trong vùng. Đứng 3 giây không chứng minh đủ 3 khung. | □ |
| **Q57** | TCUSER · TCROLE · TCCAM · TCFACE · TCVEH | Có môi trường riêng cho thay quyền nhóm, tạo tài khoản, hồ sơ và xe có thể phải giữ lại không? | Ghi nhóm được phép thay, thời gian, phạm vi dữ liệu giữ lại, người kiểm quyền sau hoàn nguyên. TCROLE_010 mỗi lượt có thể để lại một xe. Không dùng tài khoản quản trị dùng chung làm đối tượng xóa. | □ |
| **Q58** | TCDASH_029–031 · TCVEH · TCPPE · TCPIG · TCACC | Khi nào có lượt đối chứng tại hai trại cho xe, người mặc PPE, heo và camera đếm? | Ghi video đã duyệt hay thử trực tiếp, số mẫu ngày và đêm, đầu mối lập bảng kết quả chuẩn. Tách lịch các ca dùng chung camera và số đếm. | □ |

## Tra cứu theo module

Các liên kết mở đúng dòng A–I tại thời điểm rà. Q01 áp dụng cho tất cả. Cột Mobile ghi đuôi TC_ID thuộc Q02 theo hệ điều hành và kịch bản, gồm 50 ca trong 19 module. Số ca dùng để tra phạm vi, không phải số ca có lỗi.

| Module | Dòng Testcases | Số ca | Mobile | Mã cần xem |
|---|---|---:|---|---|
| TCINS | [29–39](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A29:I39) | 11 | — | Q49, Q51 |
| TCLOG | [40–71](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A40:I71) | 32 | 027, 028, 029, 030 | Q02, Q18, Q19, Q52 |
| TCUXUI | [72–107](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A72:I107) | 36 | 029, 030, 031, 032, 034, 035 | Q02, Q20, Q52 |
| TCNAV | [108–126](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A108:I126) | 19 | 016, 017, 018, 019 | Q02, Q05, Q21, Q52, Q53 |
| TCLANG | [127–151](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A127:I151) | 25 | 021, 022, 023, 024 | Q02, Q22, Q52 |
| TCDASH | [152–192](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A152:I192) | 41 | 037, 038, 039, 040 | Q02, Q05, Q13, Q14, Q22, Q58 |
| TCEVT | [193–226](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A193:I226) | 34 | 032, 033 | Q02, Q04, Q13, Q14, Q23, Q54 |
| TCWALL | [227–243](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A227:I243) | 17 | 016, 017 | Q02, Q05, Q13, Q14, Q24, Q54 |
| TCCPB | [244–256](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A244:I256) | 13 | 012, 013 | Q02, Q25 |
| TCCAM | [257–292](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A257:I292) | 36 | 035, 036 | Q02, Q05, Q10, Q21, Q54, Q57 |
| TCEDG | [293–317](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A293:I317) | 25 | 020, 021 | Q02, Q53 |
| TCUSER | [318–348](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A318:I348) | 31 | 030, 031 | Q02, Q05, Q06, Q07, Q08, Q09, Q11, Q26, Q57 |
| TCROLE | [349–363](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A349:I363) | 15 | 014, 015 | Q02, Q05, Q06, Q07, Q08, Q09, Q10, Q11, Q36, Q55, Q57 |
| TCFACE | [364–409](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A364:I409) | 46 | 045, 046 | Q02, Q04, Q10, Q11, Q12, Q13, Q15, Q16, Q27, Q28, Q29, Q30, Q31, Q32, Q33, Q34, Q55, Q56, Q57 |
| TCFPZ | [410–421](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A410:I421) | 12 | 011, 012 | Q02, Q17, Q35, Q55, Q56 |
| TCFMON | [422–446](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A422:I446) | 25 | 024, 025 | Q02, Q04, Q10, Q12, Q13, Q15, Q16, Q17, Q31, Q55, Q56 |
| TCVEH | [447–498](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A447:I498) | 52 | 051, 052 | Q02, Q11, Q12, Q14, Q15, Q16, Q30, Q36, Q37, Q38, Q39, Q47, Q57, Q58 |
| TCPIG | [499–523](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A499:I523) | 25 | 024, 025 | Q02, Q12, Q14, Q17, Q40, Q41, Q42, Q54, Q58 |
| TCPPE | [524–547](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A524:I547) | 24 | 023, 024 | Q02, Q10, Q12, Q15, Q17, Q46, Q58 |
| TCCOMPAT | [548–555](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A548:I555) | 8 | 007, 008 | Q02, Q03 |
| TCPERF | [556–560](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A556:I560) | 5 | — | Q15, Q49, Q51 |
| TCACC | [561–567](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A561:I567) | 7 | — | Q28, Q39, Q43, Q44, Q45, Q46, Q47, Q48, Q56, Q58 |
| TCSEC | [568–574](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A568:I574) | 7 | — | Q06, Q18, Q50, Q51 |

## Các mục đã có căn cứ, tránh hỏi lại

- Sidebar System Admin đã chốt 12 mục gồm 7 chính và 5 ứng dụng ngày 21/12. Không mở lại phương án 13 mục. Số 13 ở Edge là dịch vụ.
- Xe chưa đăng ký nhận Denied và điền sẵn biển số theo M06 và TCVEH_018. Không cần quyết lại kết quả này khi chốt mức cảnh báo Q14.
- TCVEH_038 đã nêu cả CSV và XLSX. Ghi chú cũ “chỉ nhận CSV” phản ánh chênh lệch sản phẩm. Tương tự, nhãn web sai chưa đủ căn cứ đổi Expected.
- TCWALL_008–010, 015 đã có bàn giao riêng ở nhánh fix/tcwall-complete23. Không dùng danh sách thiếu trên bản tích hợp cũ làm đề nghị thêm bốn ca. Q24 là hai yêu cầu khác.
- TCROLE_004, 009 chờ quyết định về quản lý tài khoản. Các thay đổi đang làm ở worktree tcrole chưa được tính là bàn giao.

## Phần dev, QA và IT cần cung cấp

Chỉ chuyển lại cho Rin nếu câu trả lời làm đổi nghĩa yêu cầu. Khi đã có người phụ trách, có thể ghi tên nhóm và mốc dự kiến ở dòng liên quan.

| Phạm vi | Đầu việc còn lại |
|---|---|
| TCINS, TCLOG, TCNAV | IT xác nhận mạng từng trại, chứng chỉ, danh sách đích được phép, thời hạn phiên và tài khoản đúng vai trò. Dev xác nhận mã lỗi đăng nhập và thời gian API thiếu múi giờ. |
| TCUXUI, TCLANG, TCDASH | Thiết kế cung cấp GEN-14 cho 036 gồm 5 họ font, 7 cỡ và 7 độ đậm. Dev xác nhận đơn vị EN ở TCLANG_017, chú thích Camera Health, dữ liệu trục, nhãn và các mốc 029–031. |
| TCEVT, TCWALL, TCCPB | Dev xác nhận vùng hiển thị phân tích AI và đơn vị ở 023, thời gian trong video ở EVT_027 và CPB_006, camera có đoạn ghi bị khuyết, nguồn đối chứng Low và luồng phát thật. |
| TCCAM, TCEDG | Dev cấp camera QA độc lập, chỉ dấu restart, trạng thái kết nối, dữ liệu tài nguyên, nhật ký và phương án phục hồi. Cần phân biệt thao tác chỉ xem hộp với thao tác thực sự dừng dịch vụ. |
| TCUSER, TCROLE | Dev xác nhận trường quyền, nhãn VI/EN, định dạng add_delete hay addDelete nếu còn dùng, quy tắc email và giới hạn mật khẩu. QA đối chiếu ma trận đã ký sau Q06–Q11. |
| TCFACE, TCFPZ, TCFMON | Dev cấp hợp đồng đọc, ghi, phục hồi đúng dịch vụ, vùng rỗng và có vùng, neo, số khung, ảnh mới, tải, xuất, lọc, phân trang, trạng thái và 403. Cần dữ liệu có lịch sử 179/181 ngày, không đổi đồng hồ. |
| TCVEH, TCPIG, TCPPE | Xác nhận sơ đồ trường, thời điểm dịch vụ áp vùng, nguồn đối chứng phiên, trạng thái hủy, lịch hẹn và cách cấp dữ liệu thử. Kiểm riêng vùng PPE khi dùng chung camera. |
| TCCOMPAT, TCPERF, TCACC, TCSEC | QA, IT và CP chuẩn bị ma trận thiết bị, tải thiết kế, mẫu ngày đêm, bảng kết quả chuẩn, người ký và báo cáo chuyên trách. |

## Nguồn và mốc rà

- [Testcases live A28:I574](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A28:I574) · [Review UI v2](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit) · [CPF-SRS v0.3 ngày 23/12/2026](https://drive.google.com/file/d/1yyFPxhzTY2t1l8OKBqNZjjd64BE9vgUH/view). Mâu thuẫn giữa các bản Việt, Anh và tiêu chí chấp nhận được giữ để đối chiếu. Mã TC là khóa tra cứu khi dòng dịch.
- [Tổng hợp automation](../TONG_HOP_AUTOMATION.md) và [trạng thái](../TRANG_THAI.md) tại integration/automation `cb9e26f`. Các hồ sơ có câu hỏi cụ thể gồm [TCLOG](../handoff/TCLOG_LIVE_18.md), [TCUXUI](../handoff/TCUXUI_013_035.md), [TCNAV](../handoff/TCNAV_N2_N4.md), [Dashboard](../handoff/TCDASH_RANGE_21.md), [Edge](../handoff/TCEDG_001_021.md), [Camera](../handoff/CAM_COMPLETE22.md), [User](../handoff/TCUSER_001_031.md), [Role](../handoff/PROMPT_TCROLE.md) và [Vehicle](../handoff/TCVEH_001_052.md).
- Bổ sung hồ sơ trong `docs/automation/handoff/` trên nhánh mới hơn. `4a1ba4d` EVT_ASSERTIONS22, `711c061` WALL_COMPLETE23, `84e26f6` TCFACE_001_046 và review `2360928`, `1ffaa52` TCFPZ_001_012, `990741f` TCFMON_001_025 và review `06fbf05`. Các module chưa có bàn giao được rà theo Testcases và SRS, không suy đoán tiến độ code.
- File dùng để ghi câu trả lời. Khi triển khai quyết định, đối chiếu lại ô live và ghi mã thay đổi trong [CHANGELOG.md](CHANGELOG.md). Không ghi nhận thay đổi sheet chỉ vì đã điền câu trả lời.
