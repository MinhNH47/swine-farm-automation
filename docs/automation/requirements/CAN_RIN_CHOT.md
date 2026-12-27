# Các điểm cần Rin chốt · Swine Farm

**24/12/2026 · 23 module · 546 TC_ID · 78 mục để trả lời dần**

Có **62 câu về yêu cầu và cách kiểm**, **8 mục nghiệm thu** và **8 mục chuẩn bị QA**. Q59–Q77 được thêm ở lượt rà thứ hai trong ngày 24/12, Q78 thêm khi viết TCSEC, số cũ giữ nguyên. Mỗi quyết định chung chỉ hỏi một lần. Đây là danh sách đối chiếu, gồm cả câu hỏi mới phát hiện khi so các nguồn. Các lựa chọn chưa phải quyết định.

**Nên trả lời trước** Q01 về phiên bản, Q04–Q11 về lưu dữ liệu và phân quyền, Q13–Q16 về cảnh báo và pipeline, Q61 về trạng thái sự kiện, Q67 về khóa tài khoản và đổi mật khẩu. Nếu đang làm riêng một module, tra [bảng 23 module](#tra-cứu-theo-module) rồi tìm mã Q trong file.

**Cách ghi** Điền vào cột cuối hoặc nhắn mã Q kèm câu trả lời. Ví dụ `Q04 A · áp dụng cả ba module · 25/12` hoặc `Q45 chờ CP`. Có thể trả lời khác phương án gợi ý. Dấu □ là chưa trả lời. Khi chốt, ghi thêm ngày và ngoại lệ nếu có. Không điền mật khẩu, token, địa chỉ nội bộ, ảnh hoặc tên người thử.

| Nhóm | Mã | Việc cần làm |
|---|---|---|
| Quy tắc chung | Q01–Q17 | Chọn phạm vi và cách xử lý khi các nguồn khác nhau |
| Kịch bản | Q18–Q42, Q59–Q66, Q78 | Xác nhận bước, dữ liệu hoặc Expected cho từng ca |
| Nghiệm thu | Q43–Q50 | Ghi tiêu chí và mốc CP phê duyệt nếu cần |
| Chuẩn bị QA | Q51–Q58 | Điền khi xếp lịch. Trả lời phần yêu cầu không đồng nghĩa cho phép chạy |
| Chưa có TC | Q67–Q75 | Chọn thêm TC, để đợt sau hoặc bỏ khỏi phạm vi |
| UI và trạng thái còn chờ | Q76–Q77 | Cấp UI, chữ VI hoặc xác nhận đóng mục cũ |

## Quy tắc chung và phân quyền

| Mã | Phạm vi | Điểm cần chốt | Phương án hoặc nội dung cần điền | Rin trả lời · ngày |
|---|---|---|---|---|
| **Q01** | Tất cả · SRS v0.3 ngày 23/12 và lịch sử 06 dòng 188 | Khi SRS mới khác Testcases, dùng mốc nào cho đợt sửa? | **A** Giữ Testcases làm chuẩn chạy, chỉ sửa từng mục đã duyệt. **B** Chuyển cả bộ theo bản SRS chỉ định, ghi phiên bản và ngày. | □ |
| **Q02** | Các module có mobile · tra cột Mobile ở cuối file | SRS giới hạn máy tính và TV trong LAN. Có tính Android Chrome và iOS Safari vào nghiệm thu? | **A** Giữ hồi quy riêng, phân biệt giả lập và máy thật. **B** Tính vào nghiệm thu. **C** Đưa ra khỏi phạm vi sau khi duyệt danh sách. | □ |
| **Q03** | TCCOMPAT_001–003, 007–008 | Firefox, Cốc Cốc và trình duyệt di động có bắt buộc như Chrome và Edge trên máy tính không? Có phải chạy đủ cả Windows 10 và 11 không? | **A** Chrome và Edge bắt buộc, Firefox và Cốc Cốc mở rộng, mobile theo Q02. **B** Giữ cả ma trận sheet. Ghi bản Windows bắt buộc. | □ |
| **Q04** | TCEVT_034 bước 8 · TCFACE_020 và TCFMON_022 bước 3, 5 | Ngày 181, sheet yêu cầu mất cả dòng sự kiện và lượt. SRS §3.1.1 giữ sự kiện và nhật ký sau khi tệp hết hạn. Xóa phần nào? | **A** Giữ dòng và hết hạn ảnh, video. **B** Giữ Expected hiện tại. **C** Tách theo loại nhật ký. Ngày 179 còn bằng chứng. | □ |
| **Q05** | TCCAM_002, 011, 013, 016–017, 027, 035–036 · TCROLE_002 · TCUSER_024 · TCWALL_015 · TCDASH_004, 033 | FR-ADM-04 chuyển camera sang Ngừng sử dụng. TC còn nút và hộp Xóa cho System Admin. Dùng thao tác nào? | **A** Chuyển sang Ngừng sử dụng, giữ lịch sử và kiểm không ai xóa được. **B** Giữ luồng cũ. Chỉ rõ hộp thay thế ở TCNAV nếu đổi. Chốt cách trả dữ liệu camera sau kiểm thử. | □ |
| **Q06** | TCUSER_002, 004, 007–008, 016, 018–021, 024–025, 030–031 · TCROLE_004, 009 · TCSEC_004 | FR-ADM-07 bản Việt cấm khóa và xóa tài khoản. Tiếng Anh còn nói đến khóa. Hai mức chỉ thêm và thêm kèm xóa có giữ không? | **A** Chỉ thêm và sửa theo cấp. **B** Cho khóa, cấm xóa. **C** Giữ ma trận TC. Ghi cách xử lý Suspended và các TC xóa cũ. | □ |
| **Q07** | TCUSER_011, 016, 018, 021 · TCROLE_004 | System Admin được tạo, sửa System Admin khác không? TC và mô tả tiếng Anh cho phép, tiêu chí FR-ADM-07 chỉ nêu ba cấp dưới. | **A** Chỉ cấp dưới. **B** Cho phép ngang cấp với System Admin. Tách riêng quy tắc tự đổi nhóm. | □ |
| **Q08** | TCUSER_024–025 · TCROLE_009 · TCFACE_039 · TCVEH_045 | Quyền xóa hồ sơ đăng ký của Pigpro ở 024 là ⊗ nhưng 025 có công tắc bật. Giữ dòng xóa và nhãn “Thêm/Xoá” hay “Thêm & xoá” thế nào? | **A** Gỡ quyền xóa theo SRS. **B** Giữ dòng khóa cố định. **C** Cho chỉnh, ghi nhóm và nhãn chuẩn. Dev xác nhận tên trường sau khi chốt. | □ |
| **Q09** | TCUSER_027–028 · TCROLE_005–011 | Lưu quyền xong, phiên đang mở phải đổi trong 5 giây không F5 hay sau tải lại theo FR-ADM-08? | **A** Cả API và UI sau tải lại. **B** Cả hai trong 5 giây không F5. **C** Tách thời hạn từng bên. | □ |
| **Q10** | TCROLE_003, 005–008 · TCCAM_016–017 · TCFACE_013 · TCFMON_015 · TCPPE_016 | Công tắc nào chi phối Start, Stop và chỉnh vùng khi đổi riêng từng quyền? TC gắn pipeline với Xử lý sự kiện. SRS gộp pipeline và ROI với quản lý camera. | **A** Theo ma trận SRS. **B** Pipeline theo Xử lý sự kiện, ROI theo Cấu hình thuật toán AI. **C** Ghi theo từng hành động. | □ |
| **Q11** | TCROLE_010 · TCUSER_024–026 · TCFACE_030, 036, 044 · TCVEH_049 | Operator được thêm, sửa, ghi đè hoặc khóa những hồ sơ nào? SRS cho đăng ký nhưng cấm sửa và khóa. TCROLE và TCVEH có bước sửa thành công. | **A** Chỉ thêm, cấm sửa, ghi đè và khóa. **B** Cho cả thêm và sửa. **C** Tách mặt, xe và nhập hàng loạt. | □ |
| **Q12** | TCFACE_021, 044 · TCFMON_023 · TCPPE_022 · TCPIG_023 · TCVEH_049 · TCCPB_006 · TCSEC_006 | Operator bị cấm tải và xuất. Giữ ngoại lệ ẩn Export ở hồ sơ FaceID nhưng hiện mờ ở nhật ký không? Xem lại camera có nút tải clip nhưng chưa có ca cho Operator. | **A** Giữ từng TC. **B** Thống nhất hiện và khóa. **C** Thống nhất ẩn. Kiểm quyền xem và từ chối tải riêng. Ảnh đang xem và tệp tải có thể dùng chung một địa chỉ, cần dev tách để Operator vẫn xem được. | □ |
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
| **Q21** | TCCAM | API từng trả id, I119 yêu cầu cameraId. Chọn khóa nào khi xác minh camera còn tồn tại? | **A** Giữ cameraId, dev sửa hợp đồng. **B** Đổi sang id sau khi dev xác nhận hai trường cùng ý nghĩa. Xét cùng Q05. | □ |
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
| **Q59** | TCLANG_003 | Bấm xen kẽ 20 lần bắt đầu bằng "VI" thì lần cuối là "EN", trong khi TC đòi kết thúc ở "VI". | **A** Giữ 20 lần, bắt đầu bằng "EN" như code đang chạy. **B** Giữ bắt đầu bằng "VI", đổi thành 21 lần. | □ |
| **Q60** | TCUSER_015 · USER-LIST-19 · SRS §3.1.9 | TC cho mật khẩu chỉ có chữ thường "abcdefgh" và không đòi đủ 3 loại ký tự. SRS ghi 8–32 ký tự gồm chữ cái không dấu, số và ký hiệu. Có bắt buộc đủ 3 loại không? | **A** Giữ TC, câu SRS là danh sách ký tự được dùng. **B** Bắt buộc đủ 3 loại, sửa TC và USER-LIST-19. | □ |
| **Q61** | TCEVT_005, 013–016, 023, 029 · TCNAV_014 · FR-EVT-05, SRS §3.1.1 | SRS có thêm trạng thái Acknowledged và nút Reset to New. TC chỉ có New, Resolved, False Positive và kiểm không có nút trả về New. | **A** Giữ 3 trạng thái, không Reset. **B** Theo SRS, thêm Acknowledged và Reset, ghi nhóm được bấm. Nếu chọn B thì rà lại box, bộ lọc, khối Live và Alert. | □ |
| **Q62** | TCEVT_034 · EVT-DETAIL-05 · FR-EVT-06, FR-VID-05 | EVT-DETAIL-05 giữ bằng chứng của sự kiện còn New dù quá 180 ngày. SRS cho hệ thống xóa khi hết hạn, không nêu ngoại lệ. TC chỉ thử sự kiện Resolved. | **A** Giữ ngoại lệ, thêm ca New 181 ngày. **B** Bỏ ngoại lệ, xóa đúng hạn. Trả lời cùng Q04. | □ |
| **Q63** | TCDASH_010–011, 014, 027–028 · FR-DSH-01, 03 | Box heo nhập, xuất theo bộ lọc chung hay cố định 24 giờ? Biểu đồ cộng theo ngày, tháng hay vẽ 10 phiên gần nhất? SRS chọn 24 giờ và 10 phiên, TC chọn bộ lọc và mốc thời gian. | **A** Giữ TC. **B** Theo SRS, sửa các ca bên trái. **C** Tách riêng từng phần, ghi rõ. | □ |
| **Q64** | TCPERF_003–004 · LOG-LOGIN-17 | TC cho 30 người đăng nhập trong 60 giây và đòi 0% lỗi. LOG-LOGIN-17 trả 429 khi quá 10 lần đăng nhập mỗi phút, web đang giới hạn thêm 300 yêu cầu mỗi phút theo IP. Chạy từ một máy tải sẽ đụng giới hạn. | **A** Miễn giới hạn cho IP máy tải trong lúc đo. **B** Dùng nhiều IP, kéo dài thời gian tăng tải. **C** Giữ giới hạn, không tính 429 là lỗi. Ghi cách xử lý 30 tài khoản thử sau khi đo (liên quan Q06). | □ |
| **Q65** | TCSEC_003 bước 2 | Tiêu đề ca ghi Local Storage chỉ có token và ngôn ngữ, Expected cho phép thêm khóa giao diện. Web còn lưu `cpf_user` gồm họ tên và nhóm quyền. Có chấp nhận khóa này không? | **A** Chấp nhận, chỉ kiểm không chứa mật khẩu. **B** Không lưu thông tin người dùng, báo lỗi cho dev. | □ |
| **Q66** | TCSEC_007 | Quét ZAP chạy bằng lệnh riêng hay đưa vào bộ test tự động? | **A** Chạy tay có lịch, lưu báo cáo ngoài git, ghi kết quả trong biên bản. **B** Viết tác vụ Gradle riêng, chỉ chạy khi có lịch Q51. Người ký và cách xử lý tồn đọng xem Q50. | □ |
| **Q78** | TCSEC_001 bước 1 (I568) · TCROLE_013 bước 4 (I361) · GEN-02 | Operator gọi `GET /api/users` nhận 200 hay 403? TCSEC_001 ghi 200 (Operator được xem), TCROLE_013 ghi 403 cho cùng request. GEN-02 ẩn mục Quản lý người dùng với Operator và API trả 403. Hai ca không thể cùng Pass. | **A** 403 theo GEN-02 và TCROLE_013. Sửa TCSEC_001 bước 1, dùng `GET /api/cameras` trả 200 để chứng minh token gốc còn hiệu lực. **B** 200, sửa TCROLE_013 và GEN-02. Đề xuất A. | □ |

## Tiêu chí nghiệm thu cần thống nhất với CP và QA

| Mã | Phạm vi | Điểm cần chốt | Phương án hoặc nội dung cần điền | Rin trả lời · ngày |
|---|---|---|---|---|
| **Q43** | TCACC_001, 004–007 · AC-01–05 | Dùng mẫu đầy đủ hay đề nghị CP duyệt mẫu thay thế cho từng dịch vụ? | **A** Giữ FaceID 500 người, LPR 600 lượt, đếm 10 phiên × 100 con, PPE 12 phiên × 100 người, phun 100 phiên. **B** Ghi mã AC dùng mẫu thay thế, cỡ mẫu, phân bổ hai trại và mốc CP duyệt. | □ |
| **Q44** | TCACC_002 · FR-FID-09 | TC yêu cầu nhầm không quá 1% nhưng chưa điền số lượt lạ và hết hạn. FR-FID-09 có phép thử riêng 20 lượt lạ, tối đa 1 lỗi. Dùng cả hai không? | Ghi N lạ, N hết hạn, số lỗi cho phép từng nhóm và cách tính chung. Đề xuất tách phép thử chức năng 20 lượt khỏi nghiệm thu 1%. | □ |
| **Q45** | TCACC_003 · FR-FMO-02 | Cần bao nhiêu lượt quen và lạ, tỷ lệ đúng từng nhóm bao nhiêu? SRS chỉ yêu cầu có lượt đúng của cả hai nhóm trong thử 10 + 10, cho phép bỏ sót. TC yêu cầu mỗi lượt có dòng. | Ghi N quen, N lạ, ngưỡng từng nhóm và cách tính lượt bỏ sót, che mặt. Không áp ngưỡng FaceID cổng sang Monitoring. | □ |
| **Q46** | TCACC_006 · TCPPE_008–009 · AC-03 | Chấm F1 trung bình 12 phiên hay tỷ lệ đúng? Lượt không quan sát đủ có tính vào mẫu không? | Ghi công thức, tỷ lệ đủ bộ và vi phạm, cách loại lượt không đủ điều kiện. Sheet dùng F1 ≥98% và sai ≤2%. | □ |
| **Q47** | TCACC_007 · AC-05 · TCVEH_013, 016, 018, 020, 028 | Sheet dùng F1 ≥99%, nêu mức thiếu 5%. SRS nêu dung sai 10%. Phiên 65 giây trên mốc 60 xử lý thế nào? | Ghi công thức, dung sai, biên bằng ngưỡng và cách chấm hoặc loại lượt trong dải. 65 giây đủ thời lượng tối thiểu, cần chốt riêng việc tính vào mẫu. | □ |
| **Q48** | TCACC_001–007 · SRS chỉ tiêu cảnh báo sai | Sai số dự đoán và tỷ lệ cảnh báo sai có phải hai chỉ tiêu độc lập? Sheet có chỗ dùng 100% trừ F1, SRS dùng số sự kiện sai trên tổng sự kiện. | **A** Báo riêng, phân dịch vụ, không áp chỉ tiêu cảnh báo sai FaceID cho Monitoring. **B** Ghi công thức CP phê duyệt. | □ |
| **Q49** | TCPERF_001–005 · AC-06–07 · TCINS_008, 011 | Đo tải 96 giờ theo TC gồm 24 giờ ép tải rồi 72 giờ thường, hay tối thiểu 72 giờ đủ tải thiết kế theo SRS? Có bổ sung đo độ trễ cảnh báo 100 sự kiện và thử mất Internet 4 giờ không? TCPERF_003 giữ mỗi mức 10 phút, GEN-18 ghi mức 30 người giữ 30 phút và báo thêm độ trễ sự kiện, thời gian lên hình, băng thông, FPS AI. | Ghi bài bắt buộc, thời lượng, số camera và phiên, P95 cho CPU, GPU, RAM, giải mã video, thời hạn phục hồi. Tách lịch ép tải khỏi bài đo giới hạn 60%. | □ |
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

## Yêu cầu chưa có testcase

Các dòng dưới có trong SRS hoặc tab 03 nhưng chưa thấy ca kiểm tương ứng trong 546 TC. Trả lời **A** thêm TC đợt này, **B** để đợt sau, **C** bỏ khỏi phạm vi. Có thể chọn khác nhau cho từng ý trong một dòng.

| Mã | Phạm vi | Nội dung chưa có ca kiểm | Gợi ý và điểm cần ghi | Rin trả lời · ngày |
|---|---|---|---|---|
| **Q67** | TCLOG, TCUSER · LOG-LOGIN-17/18, USER-LIST-27 · DC-04, FR-ADM-07 | Khóa tạm 15 phút sau 5 lần sai và mở khóa, trả 429, đổi mật khẩu ở lần đăng nhập đầu, tự đổi mật khẩu, phiên cũ hết hiệu lực sau khi đổi mật khẩu. | Đề xuất A. LOG-LOGIN-06 từng ghi để đổi mật khẩu sau, SRS nay yêu cầu ở lần đăng nhập đầu. Phần Suspend theo Q06. | □ |
| **Q68** | TCEVT, TCEDG · FR-EVT-07/08 | Loa và đèn ở phòng bảo vệ, cấu hình theo loại sự kiện, tắt trên giao diện, báo mất kết nối thiết bị. | Đề xuất B tới khi có thiết bị. Ghi thời điểm lắp và ai cấp. | □ |
| **Q69** | TCFACE · FR-FID-06, FR-FID-09 | Hồ sơ sai cổng, sai lịch ra vào, danh sách theo dõi, bảo vệ xác nhận thủ công kèm lý do. TCFACE_014 đang kiểm không có tab Watchlist. | Ghi riêng cho từng ý. Nếu làm danh sách theo dõi thì phải sửa TCFACE_014 và FACE-LOG-01. | □ |
| **Q70** | TCPIG · FR-PIG-02, FR-PIG-08 · PIG-SESSION-33/34 | Số chứng từ, chế độ đếm qua vạch với số Vào, Ra, Thực, phiên bỏ quên tự đóng. | Nếu chọn A, ghi thời gian tự đóng mặc định. Biểu mẫu và lý do chênh lệch đã hỏi ở Q42. | □ |
| **Q71** | TCVEH · FR-VEH-13, FR-VEH-15 · VEH-VERIFY-44/45, VEH-LOG-20 | Xe thuộc Danh sách từ chối đến cổng, lượt Need Review và AI Error chờ bảo vệ quyết định, đổi kết quả AI kèm lý do, so khớp biển theo dạng chuẩn, sửa tay biển số. | Đề xuất A cho xe bị từ chối. Ghi nhóm được đổi kết quả. TCVEH_026 mới kiểm nhãn hiển thị. | □ |
| **Q72** | TCFACE, TCFMON, TCVEH, TCPPE, TCPIG · FR-ADM-06, FR-ADM-11 | Chỉnh ngưỡng tin cậy, thời gian chống lặp, lịch áp dụng. System Admin đặt thời hạn lưu riêng cho video, ảnh, clip. | Đề xuất B tới khi có màn hình. Số khung liên tiếp, thời gian khử trùng và cách ly đã có TC. | □ |
| **Q73** | TCDASH, TCEVT, TCCPB, TCCAM, TCEDG · DASH-HOME-23/24, EVT-DETAIL-19, CPB-PLAY-21, CAM-LIST-29/30, CAM-ADD-27, EDG-OVERVIEW-18/19, EDG-SERVICE-19–22, EDG-RESOURCE-11 | Các mục theo TaskHub 16/12: bấm ô Vi phạm PPE để lọc, xuất CSV Dashboard, phiên bản model, token video xem lại, trạng thái áp cấu hình camera, chặn địa chỉ nội bộ khi kiểm tra luồng, lịch sử thao tác và tình trạng pipeline ở Edge. | Đề xuất chỉ viết TC khi web có tính năng. Ghi Req ID cần làm trước. DASH-HOME-22 đã có trong TCDASH_001, 014, 034, chỉ cần sửa cột TC ở tab 03. | □ |
| **Q74** | EVAL-SYS-01–10 | Trang Đánh giá hệ thống có 10 yêu cầu, không nằm trong 12 mục sidebar đã chốt. Có kiểm trong đợt này không? | Đề xuất B. Nếu chọn A, ghi đường vào trang và mã module mới. | □ |
| **Q75** | TCSEC · GEN-23–27, GEN-31, GEN-32 | Token luồng video, xác thực MQTT, mật khẩu mặc định và cổng nội bộ, mã hóa mật khẩu camera, nhật ký thao tác, chặn công thức trong CSV, sao lưu. | **A** Thêm TC cho phần QA thử được từ ngoài. **B** Dev, IT kiểm và ký biên bản. Đề xuất A cho GEN-23, GEN-31, phần còn lại B. | □ |

## UI và trạng thái còn chờ

| Mã | Phạm vi | Điểm cần chốt | Phương án hoặc nội dung cần điền | Rin trả lời · ngày |
|---|---|---|---|---|
| **Q76** | VEH-VERIFY-20, VEH-LIST-10 (câu 696) · FACE-REG-05 (câu 672) · trang chi tiết sự kiện (câu 610) | Tab 07 còn hẹn ba phần: UI hộp chi tiết xe, tên tiếng Việt của Role Type, UI mới của chi tiết sự kiện. | Gửi link UI và ghi chữ VI cho Employee, Driver, Visitor, Supplier. Nếu bỏ hoặc giữ như web hiện tại thì ghi rõ. | □ |
| **Q77** | FACE-REG-09, FACE-BULK-01/04/08/10/11, FACE-PROFILE-06/15, FMON-LIVE-09, CAM-LIST-27, PIG-SESSION-08 | Tab 03 còn ghi Chờ chốt dù tab 07 đã có trả lời cho phần lớn (câu 654, 662, 683, 684, 685, 718). Có chuyển sang Đã chốt không? | **A** Chuyển theo câu trả lời ở tab 07. FACE-PROFILE-06/15 chờ dev, CAM-LIST-27 dùng câu đề xuất ở 630. **B** Giữ chờ, ghi mã cần xem lại. FMON-LIVE-09 chốt mỗi lúc một camera, khác pipeline chung 9 camera ở Q55. | □ |

## Tra cứu theo module

Các liên kết mở đúng dòng A–I tại thời điểm rà. Q01 áp dụng cho tất cả. Q74 chưa thuộc module nào. Cột Mobile ghi đuôi TC_ID thuộc Q02 theo hệ điều hành và kịch bản, gồm 50 ca trong 19 module. Số ca dùng để tra phạm vi, không phải số ca có lỗi.

| Module | Dòng Testcases | Số ca | Mobile | Mã cần xem |
|---|---|---:|---|---|
| TCINS | [29–39](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A29:I39) | 11 | — | Q49, Q51 |
| TCLOG | [40–71](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A40:I71) | 32 | 027, 028, 029, 030 | Q02, Q18, Q19, Q52, Q60, Q64, Q67 |
| TCUXUI | [72–107](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A72:I107) | 36 | 029, 030, 031, 032, 034, 035 | Q02, Q20, Q52 |
| TCNAV | [108–126](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A108:I126) | 19 | 016, 017, 018, 019 | Q02, Q05, Q21, Q52, Q53, Q61 |
| TCLANG | [127–151](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A127:I151) | 25 | 021, 022, 023, 024 | Q02, Q22, Q52, Q59 |
| TCDASH | [152–192](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A152:I192) | 41 | 037, 038, 039, 040 | Q02, Q05, Q13, Q14, Q22, Q58, Q63, Q73 |
| TCEVT | [193–226](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A193:I226) | 34 | 032, 033 | Q02, Q04, Q13, Q14, Q23, Q54, Q61, Q62, Q68, Q73, Q76 |
| TCWALL | [227–243](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A227:I243) | 17 | 016, 017 | Q02, Q05, Q13, Q14, Q24, Q54 |
| TCCPB | [244–256](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A244:I256) | 13 | 012, 013 | Q02, Q12, Q25, Q73 |
| TCCAM | [257–292](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A257:I292) | 36 | 035, 036 | Q02, Q05, Q10, Q21, Q54, Q57, Q73, Q77 |
| TCEDG | [293–317](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A293:I317) | 25 | 020, 021 | Q02, Q53, Q68, Q73 |
| TCUSER | [318–348](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A318:I348) | 31 | 030, 031 | Q02, Q05, Q06, Q07, Q08, Q09, Q11, Q26, Q57, Q60, Q67 |
| TCROLE | [349–363](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A349:I363) | 15 | 014, 015 | Q02, Q05, Q06, Q07, Q08, Q09, Q10, Q11, Q36, Q55, Q57, Q78 |
| TCFACE | [364–409](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A364:I409) | 46 | 045, 046 | Q02, Q04, Q10, Q11, Q12, Q13, Q15, Q16, Q27, Q28, Q29, Q30, Q31, Q32, Q33, Q34, Q55, Q56, Q57, Q69, Q72, Q76, Q77 |
| TCFPZ | [410–421](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A410:I421) | 12 | 011, 012 | Q02, Q17, Q35, Q55, Q56 |
| TCFMON | [422–446](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A422:I446) | 25 | 024, 025 | Q02, Q04, Q10, Q12, Q13, Q15, Q16, Q17, Q31, Q55, Q56, Q72, Q77 |
| TCVEH | [447–498](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A447:I498) | 52 | 051, 052 | Q02, Q11, Q12, Q14, Q15, Q16, Q30, Q36, Q37, Q38, Q39, Q47, Q57, Q58, Q71, Q72, Q76 |
| TCPIG | [499–523](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A499:I523) | 25 | 024, 025 | Q02, Q12, Q14, Q17, Q40, Q41, Q42, Q54, Q58, Q70, Q72, Q77 |
| TCPPE | [524–547](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A524:I547) | 24 | 023, 024 | Q02, Q10, Q12, Q15, Q17, Q46, Q58, Q72 |
| TCCOMPAT | [548–555](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A548:I555) | 8 | 007, 008 | Q02, Q03 |
| TCPERF | [556–560](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A556:I560) | 5 | — | Q15, Q49, Q51, Q64 |
| TCACC | [561–567](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A561:I567) | 7 | — | Q28, Q39, Q43, Q44, Q45, Q46, Q47, Q48, Q56, Q58 |
| TCSEC | [568–574](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A568:I574) | 7 | — | Q06, Q12, Q18, Q41, Q50, Q51, Q65, Q66, Q75, Q78 |

## Các mục đã có căn cứ, tránh hỏi lại

- Sidebar System Admin đã chốt 12 mục gồm 7 chính và 5 ứng dụng ngày 21/12. Không mở lại phương án 13 mục. Số 13 ở Edge là dịch vụ.
- Xe chưa đăng ký nhận Denied và điền sẵn biển số theo M06 và TCVEH_018. Không cần quyết lại kết quả này khi chốt mức cảnh báo Q14.
- TCVEH_038 đã nêu cả CSV và XLSX. Ghi chú cũ “chỉ nhận CSV” phản ánh chênh lệch sản phẩm. Tương tự, nhãn web sai chưa đủ căn cứ đổi Expected.
- TCWALL_008–010, 015 đã có bàn giao riêng ở nhánh fix/tcwall-complete23. Không dùng danh sách thiếu trên bản tích hợp cũ làm đề nghị thêm bốn ca. Q24 là hai yêu cầu khác.
- MFA không làm đợt này, đã chốt ngày 24/12. Không hỏi lại khi đối chiếu DC-04.
- TCROLE_004, 009 chờ quyết định về quản lý tài khoản. 13 ca còn lại đã gộp vào integration/automation từ `3eb1b51`, review Đạt lượt 2, chưa chạy web.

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
| TCSEC_001–002 | Dev xác nhận `GET /api/users` có trả mã tài khoản không, phiên đếm đang chạy có `sessionId` và `stopTime` null không (trùng D09 của TCPIG). Cấp request tạo, hủy phiên đếm và request đổi nhóm, tạo, xóa tài khoản. Thiếu thì 002 Blocked từ bước 1, 001 không tự hủy được phiên lỡ tạo. |

## Nguồn và mốc rà

- [Testcases live A28:I574](https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588&range=A28:I574) · [Review UI v2](https://docs.google.com/spreadsheets/d/1x6wKIhc7amTOrJJ3SVrFkrRNihgWTs6sYlvKcYGXW9s/edit) · [CPF-SRS v0.3 ngày 23/12/2026](https://drive.google.com/file/d/1yyFPxhzTY2t1l8OKBqNZjjd64BE9vgUH/view). Mâu thuẫn giữa các bản Việt, Anh và tiêu chí chấp nhận được giữ để đối chiếu. Mã TC là khóa tra cứu khi dòng dịch.
- [Tổng hợp automation](../TONG_HOP_AUTOMATION.md) và [trạng thái](../TRANG_THAI.md) tại integration/automation `cb9e26f`. Các hồ sơ có câu hỏi cụ thể gồm [TCLOG](../handoff/TCLOG_LIVE_18.md), [TCUXUI](../handoff/TCUXUI_013_035.md), [TCNAV](../handoff/TCNAV_N2_N4.md), [Dashboard](../handoff/TCDASH_RANGE_21.md), [Edge](../handoff/TCEDG_001_021.md), [Camera](../handoff/CAM_COMPLETE22.md), [User](../handoff/TCUSER_001_031.md), [Role](../handoff/PROMPT_TCROLE.md) và [Vehicle](../handoff/TCVEH_001_052.md).
- Bổ sung hồ sơ trong `docs/automation/handoff/` trên nhánh mới hơn. `4a1ba4d` EVT_ASSERTIONS22, `711c061` WALL_COMPLETE23, `84e26f6` TCFACE_001_046 và review `2360928`, `1ffaa52` TCFPZ_001_012, `990741f` TCFMON_001_025 và review `06fbf05`. Các module chưa có bàn giao được rà theo Testcases và SRS, không suy đoán tiến độ code.
- Lượt rà thứ hai ngày 24/12 tại `7041940` đối chiếu SRS v0.3, tab 03 (yêu cầu Chưa có TC và Chờ chốt), tab 07, bảng gap và bàn giao với 546 TC. Đọc nguyên văn TCPPE, TCCOMPAT, TCSEC và các ca được dẫn mã. Phần còn lại tìm theo tiêu đề và từ khóa, có thể còn sót chênh lệch trong từng bước. Bổ sung review `23c5f8c` của TCFPZ, bàn giao `913e021` và review `aada6d8` của TCPIG.
- Từ 24/12, điểm mới cần Rin chốt được ghi tiếp vào file này từ Q79, bàn giao và prompt chỉ dẫn mã Q.
- File dùng để ghi câu trả lời. Khi triển khai quyết định, đối chiếu lại ô live và ghi mã thay đổi trong [CHANGELOG.md](CHANGELOG.md). Không ghi nhận thay đổi sheet chỉ vì đã điền câu trả lời.

## Còn cần chốt sau HOI_DAP_DA_CHOT · 25/12/2026

Đối chiếu với [HOI_DAP_DA_CHOT](../handoff/HOI_DAP_DA_CHOT.md) và Testcases sửa lần cuối 13:26 ngày 25/12. Khi hai nơi khác nhau thì dùng HOI_DAP và Testcases, các câu ở trên chỉ để tra lịch sử. Bảng này chỉ gồm chỗ Testcases tự mâu thuẫn hoặc code cũ chưa có cách xử lý. Các mục chờ dev, BA xem mục 5 của HOI_DAP.

| Mã | TC_ID | Vướng | Đề xuất | Trả lời |
|---|---|---|---|---|
| **Q20** | TCUXUI_016 bước 7, 9 | Bước 7 mở chuông thì số chưa đọc về 0 (như bước 1), nhưng bước 9 đòi API trả 1. | Chuyển bước 9 lên trước bước 7, giữ Expected là 1. | 25/12: bước 7 mở chuông thì số chưa đọc về 0. TCUXUI_017 bước 5 cũng ghi API trả 0 sau khi mở chuông, nên bước 9 đổi thành 0, không đổi thứ tự bước |
| **Q59** | TCLANG_003 | Bấm 20 lần xen kẽ, bắt đầu bằng "VI" thì lần cuối là "EN", trong khi TC đòi kết thúc ở "VI". | Giữ 20 lần, bắt đầu bằng "EN" như code đang chạy. | 25/12: bắt đầu bằng "EN" như code, kết thúc "VI". Làm thêm lượt tương tự theo chiều ngược lại, bắt đầu "VI", kết thúc "EN" |
| **Q22** | TCDASH_026 bước 1, 4 · TCDASH_014 bước 3 | 026 ghi Camera Health mặc định theo tháng và có bộ lọc riêng. 014 ghi biểu đồ này theo bộ lọc chung, mặc định 7 ngày. | Theo 014, sửa 026 sang bộ lọc chung. | 25/12: theo 014, sửa 026 |
| **Q25** | TCCPB_010 bước 7–9 | Chạy ngày 30 của tháng 31 ngày thì mốc cách 29 ngày vẫn cùng tháng. Đầu tháng 3, mốc cách 31 ngày có thể lùi hai tháng. | Chuyển lịch theo đúng tháng chứa từng mốc, không cố định một lần bấm. | 25/12: chuyển lịch theo đúng tháng của từng mốc |
| **Q79** | TCPIG_013, 016 | HOI_DAP ghi không viết code, nhưng nhánh tích hợp đã có code hai ca này. Code 013 kiểm tạm dừng rồi tiếp tục, khác TC hiện tại. | Gỡ 013 tới khi có đáp án. Giữ 016 vì TC và code cùng kiểm Operator chỉ xem. | 25/12: gỡ 013, giữ 016 |
| **Q80** | TCLOG_006, 007, 008, 009 | Cột F của 006–008 còn ghi tạm khóa 15 phút sau 5 lần sai, trong khi đã chốt web không có khóa tài khoản. 009 cũng nhập sai 6 lần liên tiếp. | Bỏ phần tạm khóa khỏi cột F. | 25/12, theo SRS 1.0: đề xuất đúng. Xóa phần tạm khóa ở F47, F48, F49. 009 không cần sửa. [Chi tiết](#q80) |
| **Q81** | TCLOG_004, 031 · 027 bước 6 | 004 và 031 lấy token ngay khi System Admin đăng nhập bằng mật khẩu. 027 ghi System Admin chưa có token khi chưa nhập mã MFA. | Đổi 004, 031 sang Farm Manager như 003, 025. | 25/12, theo SRS 1.0: đề xuất đúng. Đổi 004, 031 sang Farm Manager; 027 giữ nguyên. [Chi tiết](#q81) |
| **Q82** | TCLOG_010 · 033 | Hai tài khoản mới tạo ở 010 sẽ bị yêu cầu đổi mật khẩu lần đầu theo 033, nên chưa vào thẳng Dashboard. | Thêm "đã đổi mật khẩu khởi tạo" vào cột F của 010, giống 030. | 25/12, theo SRS 1.0: đề xuất đúng nhưng chưa đủ. F51 cần ghi thêm mật khẩu sau khi đổi đúng như Data input. [Chi tiết](#q82) |
| **Q83** | TCUXUI_018 bước 4 · 019 bước 5 | 018 ghi bấm dòng trong hộp chuông thì web không chuyển trang, 019 ghi mở trang chi tiết. HOI_DAP câu 880 đã chốt theo 019. | Sửa 018: bước 4 mở `/events/<id>`, Status vẫn New; bước 5 quay lại AI Events rồi nhấn F5. | 25/12, theo SRS 1.0: đề xuất đúng. Sửa H93, I93, bỏ luôn box "New Events" ở bước 5. [Chi tiết](#q83) |
| **Q84** | TCUXUI_007 · G82 | Payload ghi severity "Warning", không thuộc 4 mức Critical, High, Medium, Low. | Đổi thành "Medium", code đang gửi mức này. | 25/12, theo SRS 1.0: đề xuất đúng. Sửa G82 thành "Medium". [Chi tiết](#q84) |
| **Q85** | TCLANG_013 bước 3, 5 · TCEVT_005 bước 3 | TCLANG_013 ghi dropdown mức độ có "Low", "Thấp". TCEVT_005 và HOI_DAP câu 918 ghi không có. | Bỏ "Low" ở bước 3 và "Thấp" ở bước 5 của I133. Code tạm theo TC hiện tại. | 25/12: đồng ý, đã sửa trên sheet |
| **Q86** | TCLANG_016 bước 4 · TCDASH_003 bước 5 | TCLANG_016 ghi chọn "Theo ngày", bộ lọc chỉ có "7 ngày", "30 ngày", "6 tháng". | Đổi "Theo ngày" thành "7 ngày" ở H136. Code đang chọn 7 ngày. | 25/12: đồng ý, đã sửa trên sheet |
| **Q87** | TCLANG_001 bước 3 · TCDASH_003 bước 9 | TCLANG_001 ghi số trong các box không đổi khi sang VI. TCDASH_003 ghi 2 box thời gian đổi "0.82 s" thành "0,82 s". | Thêm vào I121 bước 3: "riêng 2 box thời gian đổi dấu thập phân "." thành "," như TCDASH_003". | 25/12: đồng ý, đã sửa trên sheet |
| **Q88** | TCLANG_016 · E136 | Tên kịch bản ghi dấu thập phân "." không đổi khi chuyển EN/VI, trong khi 2 box thời gian đổi sang "," (Q87). Các bước của 016 chỉ kiểm tỉ lệ phần trăm. | Đổi "dấu thập phân "."" thành "dấu thập phân "." của tỉ lệ phần trăm" ở E136. Không phải sửa code. | 25/12: đồng ý, đã sửa trên sheet |
| **Q89** | TCLANG_003 bước 3, 8 | TC ghi không có lúc nào cả 2 nút EN, VI cùng nền xanh. Khi bấm nhanh, nút cũ mờ dần trong lúc nút mới đậm lên, có thể tính là "cùng xanh" trong một khoảnh khắc. | Không tính lúc đang chuyển màu, chỉ Fail khi cả 2 nút cùng xanh đậm. Code tạm theo đề xuất. | 25/12: đồng ý, đã sửa trên sheet |
| **Q90** | TCVEH_017 bước 5 · TCVEH_020 cột F | 017 đòi 4 box ở AI Events không tăng vì lượt đạt, nhưng cột F không yêu cầu dừng camera khác. 020 có yêu cầu này. Có event khác đến giữa chừng thì 017 khó kết luận. | Thêm vào cuối F450 câu như 020: "Trong lúc chạy TC không có event nào khác (dev tạm dừng pipeline AI của các camera khác)." | 25/12: đồng ý, đã sửa trên sheet |
| **Q91** | TCEDG_001 · Review UI v2 EDG-OVERVIEW-02 · TCLANG_019, 020 | TCEDG_001 ghi trang Thiết bị Edge có đúng 3 tab. Review UI v2 ghi thêm tab "Lịch sử thao tác". | Giữ 3 tab theo Testcases, sửa EDG-OVERVIEW-02 khi làm tới TCEDG. Code đang theo 3 tab. | □ |
| **Q92** | TCVEH_019, 051 | Pre-condition vừa ghi pipeline chưa chạy, vừa ghi đang chạy. | Giữ "chưa chạy", bỏ câu "đang chạy". Code đang tự bật rồi tắt pipeline. | □ |
| **Q93** | TCVEH_037 | Data input thiếu Vendor dù ô này cần nhập. | Thêm Vendor "An Phát". | □ |
| **Q94** | TCVEH_013, 014, 053–057 · 022, 023 | Nhóm đầu ghi "Vùng phun thuốc", 022 và 023 ghi "vùng khử trùng". | Dùng "vùng khử trùng" ở mọi ca. | □ |
| **Q95** | TCVEH_001, 002 | Nhãn box ghi "(in the loaded log)" nhưng 002 yêu cầu số không phụ thuộc phần nhật ký đã tải. | Bỏ cụm này khỏi nhãn. | □ |
| **Q96** | TCVEH_014, 026 | 014 ghi "45s", 026 ghi dạng "<m>m <ss>s". | 026 thêm dạng "<ss>s" cho lượt dưới 1 phút. Code nhận cả hai. | □ |
| **Q97** | TCVEH_045 | Bước 4 gửi request xóa thật. API lỡ cho xóa thì mất xe Disabled đang dùng. | Dev cấp riêng 1 xe để thử xóa. | □ |
| **Q98** | TCVEH_052 | Mỗi nhóm 10 lượt mất hơn 10 phút, badge không có dung sai. | Giữ đúng +10, chờ xác nhận tối đa 40 phút mỗi nhóm như code hiện tại. | □ |
| **Q99** | TCEVT_013 | Bước 8 ghi `newEvents` = N0 − 2, nhưng N0 nay là số event hôm nay với mọi Status. Hai số chỉ khớp khi mọi event hôm nay đang New. | Đọc `newEvents` trước bước 5 rồi so giảm 2 sau bước 6. | □ |
| **Q100** | TCNAV_012 | TC không ghi nguyên văn câu hậu quả tiếng Việt trong hộp khởi động lại dịch vụ AI. | Ghi nguyên văn vào Data input. Code đang chỉ kiểm có câu này. | □ |
| **Q101** | TCEVT_032, 033, 036, 037 | TC không nêu đèn tắt trong bao lâu sau khi mở hoặc xử lý event, và tính từ lúc nào. | Ghi 5 giây, tính từ lúc trang chi tiết hiện hoặc lúc Status đổi. Code tạm dùng hạn 10 giây tới khi TC có số. | □ |
| **Q102** | TCEVT_032 | Bước 6 không nêu camera về Online trong bao lâu. | Ghi 60 giây, giống TCWALL_014. Code đang theo mốc này. | □ |
| **Q103** | TCEVT_035 | TC không nêu event hiện trong bao lâu sau khi phát tình huống. | Ghi 60 giây. Code đang theo mốc này. | □ |
| **Q104** | TCDASH_025 | Bước 4 ghi event High chỉ có ở chuông và AI Events. TCDASH_020, 038 lại ghi event High hiện ở Bảng Sự kiện High. | Sửa câu ở bước 4 của 025 cho khớp 020, 038. Code đang chỉ kiểm event High không nằm trong khối Live. | □ |
| **Q105** | TCDASH_041 | TC gọi ô này là "thời gian phản hồi cảnh báo", TCDASH_002, 003 gọi "Thời gian hiển thị cảnh báo". | Dùng một tên. Code đang coi là cùng một ô. | □ |
| **Q106** | TCCAM_037 | Pre-condition chưa nêu ai cho heo và người đi qua camera trong 10 phút. | Thêm vào Pre-condition, hoặc dev phát video mẫu. | □ |
| **Q107** | TCCAM_037 | TC không ghi có trả vùng PPE về như cũ không. | Thêm vào bước 5. Code đang trả lại vùng cũ. | □ |
| **Q108** | TCCAM_016, 017 | TC không ghi dùng camera nào để thử lệnh xóa. | Ghi rõ là camera thử riêng, mất cũng không ảnh hưởng. Code đang dùng camera do dev cung cấp. | □ |
| **Q109** | TCEVT_033, 036, 037 | Loa phải phát 3 đến 5 giây. Người bấm giờ thì được lệch bao nhiêu? | Ghi giờ tới 0,1 giây, chấp nhận lệch 0,5 giây. | □ |
| **Q110** | TCDASH_003, 019, 035, 036 | TC chưa ghi điều kiện không có nguồn khác sinh event trong lúc chạy, trong khi TCDASH_032 có ghi. | Thêm điều kiện này vào Pre-condition. | □ |
| **Q111** | TCDASH_027 | Nhãn EN của số phiên trong tooltip biểu đồ heo là chữ gì? | Dev cung cấp, ghi vào Expected bước 4 và 6. | □ |
| **Q112** | TCCPB_014 | Camera có thể ghi hình lại trước lúc API báo Online hơn 1 phút. Khi đó bước 3, 7 Fail dù web chạy đúng. | Cho phép có bản ghi từ lúc cắm dây, hoặc từ lúc máy chạy lại, tới lúc Online. Code đang theo đúng TC, lệch tối đa 1 phút. | □ |
| **Q113** | TCCPB_012 | Bước 4: ô 30 phút chỉ ghi hình được một phần có tính là "có bản ghi" không? | Không tính, kiểm thêm khoảng ghi của từng ô qua API. Code đang xem màu ô nên vẫn tính. | □ |
| **Q114** | TCDASH_029 | Bước 8: cột nào của Access Log ghi kết quả khử trùng? Cột "DISINFECTION" chỉ ghi thời gian phun hoặc "–". | Dev cung cấp tên cột, ghi vào Expected. Code chờ tên cột này. | □ |
| **Q115** | TCDASH_031 | Bước 4: tổng lượt Denied hiện ở đâu trong khối, nhãn EN là gì? | Dev cung cấp nhãn, ghi vào Expected. Code đang đọc số cạnh chữ "Denied". | □ |
| **Q116** | TCUSER_002 | Bước 2 còn ô "Tất cả trạng thái", trong khi 001 và 004 ghi không có ô này. | Bỏ ô này khỏi 002. Hiện web không có ô thì ca Blocked. | □ |
| **Q117** | TCUSER_013 | Dùng email của tài khoản Operator dùng chung để thử trùng. Web lỡ nhận thì có 2 tài khoản cùng email đó. | Dùng một tài khoản Operator riêng làm email trùng. | □ |
| **Q118** | TCUSER_006, 016, 018, 020, 021 | Màn đổi mật khẩu khởi tạo có chữ, ô và nút nào? | Dev cung cấp. Chưa có thì các ca này Blocked khi web mở màn đó. | □ |
| **Q119** | TCEVT_014 | Bước 8 chỉ đọc API một lần ở cuối, nên không biết lần đổi sang False Positive ở bước 4 có được lưu. | Thêm vào bước 4: gửi request ở Data input, API trả status False Positive. | □ |
| **Q120** | TCCPB_013 | Đường dẫn đọc và xóa tệp video là gì? Thư mục chứa tệp có trả danh sách JSON không? | Dev cung cấp. Có danh sách thì giữ cách kiểm hiện tại, không có thì thêm cách kiểm riêng cho tệp. Chưa có thì ca Blocked trước khi dọn dữ liệu. | □ |
| **Q121** | TCEDG_020 | Giá trị bằng đúng ngưỡng có tính là vượt ngưỡng không? | Có tính. Code đang làm như vậy. | □ |
| **Q122** | TCEDG_017 | Dịch vụ AI gặp sự cố thì cảnh báo phải hiện trên chuông trong bao lâu? | Dùng `<T cảnh báo>` như TCEDG_020. Code tạm dùng thời gian tự khởi động lại cộng 10 giây. | □ |
| **Q123** | TCEDG_017, 020 | Giờ của event được lệch bao nhiêu so với giờ người thao tác ghi? | Sớm nhất 1 phút trước, muộn nhất bằng thời gian dev cấp. Code đang làm như vậy. | □ |
| **Q124** | TCEDG_013 | Bước 3 tính 10 giây từ lúc chạy `docker stop`. Lệnh này có thể mất tới 10 giây mới dừng xong dịch vụ, nên web làm đúng vẫn có thể bị tính là trễ. | Tính từ lúc dịch vụ dừng hẳn (`State.FinishedAt`), như TCEDG_009, 012. | □ |
| **Q125** | TCFACE_010 | Bước 7 gõ mã camera vào ô tìm của Access Log, nhưng bộ lọc nhật ký đã bỏ. Ô tìm này còn không? | Bỏ ô tìm khỏi bước 7, so theo cột CAMERA. Hiện web không có ô thì riêng phần gõ Blocked. | □ |
| **Q126** | TCFACE_046 | Camera chưa vẽ vùng mà API trả về một vùng nhỏ thì đó là vùng mặc định hay lỗi? | Dev xác nhận giá trị API trả khi chưa vẽ vùng. Chưa có thì bước 1 Blocked, ca kiểm bước 2–5 rồi dừng trước bước 6, không vẽ đè. | □ |
| **Q127** | TCFACE_026, 027, 029, 030 | Có thêm bước khóa hồ sơ vừa tạo vào cuối TC như 045 không? | Có. Code đang tự khóa khi đã khai chữ của nút khóa. | □ |
| **Q128** | TCVEH_059, 060 | TCVEH_009 bước 6 đòi ô "Zone" khóa khi pipeline chạy. Hai ca này lại cần hai khu vực cùng chạy và đặt thời gian riêng cho từng nơi. | Ghi trong TC: đặt thời gian của cả hai khu vực trước khi bật pipeline. Hiện không chọn được khu vực thì ca Blocked ở bước 1. | □ |
| **Q129** | TCEDG_008, 020 | Hai ca cần đọc giờ máy Edge qua SSH để đo thời gian, nhưng Pre-condition chưa ghi tài khoản này. | Bổ sung tài khoản SSH chỉ đọc vào Pre-condition, như 009, 012, 013. | □ |
| **Q130** | TCFACE_038 | Hồ sơ "Expired" nằm ở nhóm nào khi lọc "Active" hoặc "Disabled"? | Chỉ hiện ở "All Status". Trong lúc chờ, ca không kết luận điểm này. | □ |
| **Q131** | TCFACE_041 | Ca thay ảnh hồ sơ test bằng mặt người A rồi để hồ sơ Active, nên camera có thể ghi nhầm tên ở các ca sau. Có thêm bước khóa hồ sơ này vào cuối TC không? | Có, chốt cùng Q127. | □ |
| **Q132** | TCFACE_028, 035, 036 | Người trong ảnh của 13 hồ sơ này có phải khác người test A, B, C, H không? Cuối ca có khóa các hồ sơ này không? | Phải khác, ghi vào Pre-condition. Khóa ở cuối ca. | □ |
| **Q133** | TCVEH_013 | Bước 7 kiểm cổng không tự mở. Có tín hiệu nào của cổng (API, log) để test tự đọc không? | Trong lúc chờ dev, người trực ở cổng ghi có hoặc không. | □ |
| **Q134** | TCFMON_016, 018, 021 | Badge của Access Log đếm phạm vi nào? 021 bước 1 ghi số lượt trong ngày, 016 và 018 ghi tổng của nhật ký. | Giữ tổng của nhật ký, sửa câu chữ bước 1 và 3 của 021. | □ |
| **Q135** | TCFMON_005 | Tiêu đề nêu "ghi nhật ký" nhưng không bước nào kiểm. | Bỏ cụm này khỏi tiêu đề vì 008 đã kiểm. | □ |
| **Q136** | TCWALL_015, 016 | 015 bước 3 và 016 bước 7: giao diện phải đổi trong bao lâu? Testcases không ghi hạn. | Ghi "trong tối đa 5 giây" như 014, 016 bước 4. Code đang chờ 10 giây. | □ |
| **Q137** | TCWALL_016 | `<T mất tín hiệu>` là bao nhiêu giây? | Dev cung cấp, điền `SF_CAMERA_SIGNAL_LOSS_SECONDS`. | □ |
| **Q138** | TCWALL_010 | Cuối ca có xử lý event của người đeo khẩu trang và xe không? TC chỉ nêu Reset phiên đếm. | Thêm vào bước 10. Code đã xử lý các event này. | □ |
| **Q139** | TCFPZ_004 | Bước 3: nút "New frame" gửi request nào? Khảo sát 24/12 không thấy request, ảnh nằm sẵn trong trang. | Dev cung cấp đường dẫn (`SF_TCFPZ_FRAME_PATH`). Nếu web lấy ảnh từ video đang phát thì sửa Expected bước 3 thành ảnh đổi, bỏ phần request. | □ |
| **Q140** | TCFPZ_005 | Bước 2: vùng mặc định là bao nhiêu? | Dev cung cấp cùng Q126. Chưa có thì chỉ phần so số ở bước 2 Blocked. | □ |
| **Q141** | TCWALL_015 | Bước 4: 10 giây lên hình tính từ lúc nào? | Từ lúc ô camera hiện trên Camera Wall. | □ |

### Đối chiếu Q80–Q84 với SRS · 25/12/2026

- **SRS:** CPF-SRS phiên bản 1.0, ngày hiệu lực 24/12/2026, file `CPFarm_SRSv1.0_261224_VI.docx`, sửa lần cuối 23:34 ngày 24/12. Trên Drive chưa có bản nào mới hơn.
- **Testcases:** đọc lúc 16:24 ngày 25/12, gồm cả các ô đã sửa lúc 14:35 theo Q20, Q22, Q25, Q59. Số ô dưới đây theo bản này.
- **Trạng thái:** đã sửa trên sheet lúc 16:30 ngày 25/12 theo đúng nội dung dưới đây. So lại từng ô: 0 ô lệch, mã TC và kết quả test giữ nguyên.
- **Sửa thêm các TC cùng lỗi:** cách lấy token System Admin ở 28 TC (Q81), đổi mật khẩu lần đầu ở TCUXUI_025, TCUSER_006, 016, 018, 020, 021 (Q82), box "New Events" ở TCVEH_017, 020 (Q83). Danh sách đủ ở mục 7 của HOI_DAP.

#### Q80

**SRS nói gì**
- Mục 3.1.1: "Tài khoản người dùng không có trạng thái khóa (FR-ADM-07)."
- FR-ADM-07: "Hệ thống không có chức năng khóa hoặc xóa tài khoản."
- Nhập sai mật khẩu nhiều lần, giới hạn số lần đăng nhập mỗi phút: SRS không nêu.

**Đề xuất:** đúng. HOI_DAP đã chốt ở phần "Đăng nhập, tài khoản" và câu 899.

**Nội dung sửa**
- TCLOG_006 ô F47, TCLOG_007 ô F48, TCLOG_008 ô F49: thay cả dòng bắt đầu bằng "- Số lần nhập sai liên tiếp của <Username System Admin>" bằng dòng sau. Giữ mức 10 lần mỗi phút vì đây là giới hạn trong bản thiết kế (LOG-LOGIN-17), không liên quan tới khóa tài khoản.

```text
- Tổng số lần gọi đăng nhập trong 1 phút không quá 10 lần.
```

- TCLOG_009: không sửa. Cột F không nhắc tạm khóa, 6 lần nhập sai vẫn dưới 10 lần mỗi phút.

**Lưu ý:** LOG-LOGIN-17 và TaskHub CSF-20, CSF-72 (16/12) còn ghi khóa 15 phút sau 5 lần sai, khác SRS 1.0. Web chạy theo bản cũ thì ghi vào danh sách lệch, không đưa lại vào TC.

#### Q81

**SRS nói gì**
- FR-ADM-07: "System Admin đăng nhập bằng mật khẩu và mã xác thực (MFA) lấy từ ứng dụng tạo mã trên điện thoại, dùng được cả khi trại mất Internet."
- FR-ADM-07, tiêu chí chấp nhận: "System Admin nhập sai hoặc thiếu mã MFA thì không đăng nhập được."
- Token được cấp ở bước nào: SRS không nêu.

**Đề xuất:** đúng. Kết quả ở 004 bước 4, 5 và 031 bước 4–6 là đã đăng nhập, trong khi chưa nhập mã MFA. HOI_DAP đã chốt chỉ System Admin dùng MFA.

**Nội dung sửa**
- TCLOG_004 ô F45: đổi dòng "- Có tài khoản System Admin do dev cấp (Username là email)." thành dòng dưới đây, xóa dòng bắt đầu bằng "- Tài khoản System Admin cần thêm mã MFA khi đăng nhập".
- TCLOG_031 ô F72: đổi dòng "- Có tài khoản System Admin do dev cấp (Username là email)." thành cùng dòng đó.

```text
- Có tài khoản Farm Manager do dev cấp (Username là email), đã đổi mật khẩu khởi tạo.
```

- TCLOG_004 ô G45, H45 và TCLOG_031 ô G72, H72: đổi `<Username System Admin>`, `<Password System Admin>` thành `<Username Farm Manager>`, `<Password Farm Manager>`.
- TCLOG_031 ô G72: đổi email ví dụ sang một email Farm Manager, giữ 2 khoảng trắng ở mỗi đầu.
- TCLOG_031 ô I72, bước 4: đổi nhóm quyền "System Admin" thành "Farm Manager".
- TCLOG_027 bước 6: giữ nguyên.

#### Q82

**SRS nói gì**
- Mục 3.1.9: "người dùng đổi mật khẩu khởi tạo ở lần đăng nhập đầu."
- DC-04: "đổi mật khẩu khởi tạo ở lần đăng nhập đầu tiên"
- Màn đổi mật khẩu, mật khẩu mới có được trùng mật khẩu cũ không: SRS không nêu.

**Đề xuất:** đúng nhưng chưa đủ. TC kiểm mật khẩu đúng 8 và đúng 32 ký tự, nên mật khẩu sau khi đổi cũng cần đúng như Data input.

**Nội dung sửa**
- TCLOG_010 ô F51: thay dòng bắt đầu bằng "- Có 2 tài khoản Operator ở Data input" bằng dòng sau. Các ô khác giữ nguyên.

```text
- Có 2 tài khoản Operator ở Data input (A mật khẩu đúng 8 ký tự, B mật khẩu đúng 32 ký tự), đã đổi mật khẩu khởi tạo, mật khẩu hiện tại đúng như Data input; chưa có thì System Admin tạo bằng nút "Add User" ở User Management với một mật khẩu khởi tạo khác, sau đó đăng nhập lần đầu bằng từng tài khoản và đổi sang mật khẩu ở Data input; giữ lại cho lần chạy sau.
```

- TCLOG_033: không sửa.

#### Q83

**SRS nói gì**
- FR-EVT-02: "bấm vào từng dòng để mở thẳng chi tiết sự kiện"
- FR-EVT-02, tiêu chí chấp nhận: "bấm vào một dòng mở đúng trang chi tiết sự kiện."
- Mục 3.1.3: "Vòng đời trạng thái sự kiện: Mới (New) → Đã giải quyết (Resolved) hoặc Báo động giả (False Positive)."
- FR-EVT-03: "Màn Sự kiện AI (AI Events) hiển thị các ô thống kê: Sự kiện trong ngày, số sự kiện Critical/High trong ngày, số sự kiện Medium trong ngày và tỷ lệ Báo động giả trong ngày". Không có ô "New Events".
- Đường dẫn `/events/<id>`, mở chi tiết có đổi Status không: SRS không nêu. Hai điểm này lấy theo TCUXUI_019 bước 5.

**Đề xuất:** đúng. HOI_DAP đã chốt ở câu 880. Bước 5 còn nhắc box "New Events", box này không có trong SRS và TCEVT_001, nên bỏ cùng lúc.

**Nội dung sửa**
- TCUXUI_018 ô H93, bước 5:

```text
5. Bấm mục sidebar "AI Events" (/events), nhấn F5 và quan sát dòng event.
```

- TCUXUI_018 ô I93, bước 4 và bước 5:

```text
4. Web mở trang chi tiết /events/<id> của đúng event "TCUXUI giu status", Status là "New"; hộp danh sách đóng.
5. AI Events mở lại tại /events; dòng event vẫn có Status "New".
```

- TCUXUI_019: không sửa.

#### Q84

**SRS nói gì**
- FR-EVT-01: "Sinh sự kiện theo đúng 4 mức Critical, High, Medium và Low trong bảng phân mức ở mục 3.1.1"
- Mục 3.1.1, mức Medium: "mọi lượt Không xác định (Unknown) của FaceID, Face Monitoring, kiểm tra PPE và kiểm soát xe."
- Mục 3.1.1, mức Low: "Sự kiện mức Low không hiện trong danh sách Sự kiện AI"
- Định dạng payload MQTT: SRS không nêu.

**Đề xuất:** đúng. "Warning" không có trong 4 mức. Event PPE mức Medium hợp lệ với lượt Không xác định và hiện được trong AI Events, đủ cho TC này.

**Nội dung sửa**
- TCUXUI_007 ô G82, dòng "- Payload dựng dữ liệu (khi cần)": đổi `"severity":"Warning"` thành `"severity":"Medium"`. Các ô khác giữ nguyên.
