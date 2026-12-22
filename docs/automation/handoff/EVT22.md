# EVT22 · AI Events

22/12/2026 · fix/evt22 từ d8e39fe · đọc lại Testcases A193:I226 sau 14 giờ 18 ICT, cập nhật từ 1f3ac11 theo Review UI 06 dòng 188, CPF-SRS v0.1. Tên hàm, tag, loại kịch bản và tiền tố DisplayName khớp 34 mã.

## Testcase và file

| TC_ID | Dòng | Req | Mã nguồn | Kết luận tĩnh và điều kiện |
|---|---:|---|---|---|
| TCEVT_001 | 193 | EVT-LIST-01/03, NAV-SHELL-05 | EventsListTest.kt:26 | Sửa kiểm 12 mục đúng thứ tự, thời gian tới /events và dấu — khi tỷ lệ null. Chờ broker. |
| TCEVT_002 | 194 | EVT-LIST-28 | EventsListTest.kt:95 | Giữ kiểm đổi VI/EN, cột, bộ lọc và request. Xác minh lại phụ đề VI trên QA. |
| TCEVT_003 | 195 | EVT-LIST-04 | EventsListTest.kt:155 | Critical cộng High, Low không hiện, summary theo giờ và camera trên toàn trang kết quả. Cần nguồn cô lập và xác nhận tên tham số lọc. |
| TCEVT_004 | 196 | EVT-LIST-05 | EventsListTest.kt:206 | Giữ đối chiếu tổng Resolved, False Positive và phần trăm. Cần đủ chênh lệch sau làm tròn. |
| TCEVT_005 | 197 | EVT-LIST-07/08 | EventsListTest.kt:235 | Low còn trong dropdown nhưng không được hiện trong danh sách New. |
| TCEVT_006 | 198 | EVT-LIST-09/10/11 | EventsListTest.kt:266 | Giữ 4 dropdown, 6 loại và danh sách camera/khu vực. |
| TCEVT_007 | 199 | EVT-LIST-14 | EventsListTest.kt:304 | Giữ lọc kết hợp, cần hai camera khác khu vực. |
| TCEVT_008 | 200 | EVT-LIST-12 | EventsListTest.kt:339 | Giữ 7 mốc hai phía biên theo giờ Việt Nam. Cần fixture hiện được trên bảng. |
| TCEVT_009 | 201 | EVT-LIST-13 | EventsListTest.kt:363 | Giữ reset, offset 0, thiếu tham số đã lọc, tối thiểu 51 event. |
| TCEVT_010 | 202 | EVT-LIST-23 | EventsListTest.kt:392 | Giữ 120 event, không trùng trang, lọc và sort trả về đầu. |
| TCEVT_011 | 203 | EVT-LIST-15/16 | EventsListTest.kt:421 | E1 Medium, không dùng Low. Kiểm 5 kiểu sắp xếp theo nhãn live và toàn bộ kết quả API. Cần hai camera. |
| TCEVT_012 | 204 | EVT-LIST-18 | EventsListTest.kt:468 | Giữ mã, giờ, icon camera, ghi chú 2 dòng và API. Chưa xác minh kiểu chữ phụ bằng QA. |
| TCEVT_013 | 205 | EVT-LIST-19 | EventsActionsTest.kt:19 | Sửa hạn 5 giây từ thao tác Resolve. Kiểm nhãn ba nút, cần xác nhận hình icon khi chạy. |
| TCEVT_014 | 206 | EVT-LIST-20 | EventsActionsTest.kt:47 | Giữ opacity, không PATCH, không reset. Sửa helper báo thiếu vị trí click. |
| TCEVT_015 | 207 | EVT-LIST-21 | EventsActionsTest.kt:69 | Giữ 50 dòng chỉ thuộc runId trước chọn cả trang, cần nguồn cô lập. |
| TCEVT_016 | 208 | EVT-LIST-22 | EventsActionsTest.kt:110 | Sửa hạn từ lúc bấm hàng loạt và kiểm không tải lại. Cần feed cô lập. |
| TCEVT_017 | 209 | EVT-LIST-23 | EventsActionsTest.kt:144 | Giữ kiểm biên trên 301 event và offset trang cuối. |
| TCEVT_018 | 210 | EVT-LIST-07 | EventsActionsTest.kt:174 | Giữ Extreme trả 422 và POST Medium trả 405, không đổi tổng. |
| TCEVT_019 | 211 | EVT-LIST-24 | EventsActionsTest.kt:202 | Giữ 2 cách mở, 2 cách về, cần 52 event Medium. |
| TCEVT_020 | 212 | EVT-LIST-25 | EventsActionsTest.kt:228 | Giữ kiểm đầu bảng, box và tổng trong 5 giây. Cần nguồn cô lập. |
| TCEVT_021 | 213 | EVT-LIST-26, EVT-DETAIL-17 | EventsActionsTest.kt:246 | Operator chỉ có mắt, có thể không có checkbox, ẩn thao tác đổi trạng thái ở bảng, bulk và chi tiết. Kiểm PATCH 403/200. Operator không dùng kiểm 12 mục. Cần thêm Farm Manager. |
| TCEVT_022 | 214 | EVT-LIST-27 | EventsActionsTest.kt:282 | Giữ yêu cầu rỗng và summary warningEvents. Chỉ chạy fixture rỗng được cấp. |
| TCEVT_023 | 215 | EVT-DETAIL-01/02/03/06/10 | EventDetailTest.kt:28 | Kiểm thêm loại vi phạm, độ tin cậy và đối tượng. Cần nhãn SF_TCEVT_AI_TYPE_LABEL, SF_TCEVT_AI_CONFIDENCE_LABEL, SF_TCEVT_AI_OBJECT_LABEL và xác nhận DOM giá trị liền kề. |
| TCEVT_024 | 216 | EVT-DETAIL-18 | EventDetailTest.kt:86 | Giữ chữ VI, thứ tự timeline và nút ghi chú. |
| TCEVT_025 | 217 | EVT-DETAIL-07/08 | EventDetailTest.kt:113 | Giữ đối chiếu dòng và chi tiết. Cần ID event thiếu trường và tên trường thời gian. |
| TCEVT_026 | 218 | EVT-DETAIL-08 | EventDetailTest.kt:146 | Sửa xác minh giờ đủ 100 ID từ CSV thật, đối chiếu 3 mẫu UI rồi tính P95. Không dùng MQTT giả. |
| TCEVT_027 | 219 | EVT-DETAIL-04 | EventDetailTest.kt:191 | Partial. Cần clip PPE hoặc Disinfection trên 0 đến 15 giây. So thời lượng và giờ lớp phủ với API, còn kiểm giờ ghi lên hình bằng mắt (±2 giây). |
| TCEVT_028 | 220 | EVT-DETAIL-09 | EventDetailTest.kt:225 | Giữ ba mốc, giờ, màu và trạng thái cuối. |
| TCEVT_029 | 221 | EVT-DETAIL-11/12/13 | EventDetailTest.kt:252 | Giữ đồng bộ hai tab, màu, box và API. |
| TCEVT_030 | 222 | EVT-DETAIL-14/15 | EventDetailTest.kt:285 | Giữ hủy, lưu, sửa ở các trạng thái và GET cuối. |
| TCEVT_031 | 223 | EVT-DETAIL-16 | EventDetailTest.kt:320 | Giữ 404, không lỗi kỹ thuật, quay lại danh sách. Cần kiểm lại thông báo. |
| TCEVT_032 | 224 | EVT-LIST-28, EVT-DETAIL-18 | EventsMobileTest.kt:18 | Giữ Android, cuộn riêng bảng, đổi trạng thái và xoay. |
| TCEVT_033 | 225 | EVT-LIST-28, EVT-DETAIL-18 | EventsMobileTest.kt:27 | Giữ iOS, cuộn riêng bảng, đổi trạng thái và xoay. |
| TCEVT_034 | 226 | EVT-DETAIL-05 | EventDetailTest.kt:346 | Thêm kiểm hạn lưu ảnh và video. Cần hai fixture đã đóng sau tác vụ dọn. |

## Fixture và helper

EventsTestSupport dùng runId, kiểm camera và broker trước publish, không dùng nguồn thật cho ca cần cô lập. EventsPage dùng chung locator bulk. EventsPage và EventDetailPage báo thiếu tọa độ thay vì bỏ qua bấm nút. EventEvidenceClient chỉ GET cùng origin QA, tắt redirect và bỏ byte tải sau đếm. Không ghi URL hoặc token. Dùng HTTPS có chứng chỉ hợp lệ. Không gửi liên kết qua origin khác.

034 chỉ đọc. Dev xác nhận đã chạy dọn qua SF_TCEVT_RETENTION_DATE dạng yyyy-MM-dd theo ngày VN. Đặt SF_TCEVT_179_ID, SF_TCEVT_181_ID của event Resolved hoặc False Positive, bốn đường dẫn SF_TCEVT_179_IMAGE, SF_TCEVT_179_VIDEO, SF_TCEVT_181_IMAGE, SF_TCEVT_181_VIDEO và tên trường SF_TCEVT_IMAGE_FIELD, SF_TCEVT_EVIDENCE_FIELD. Cần bản ghi chi tiết E181 còn sau dọn để xác nhận thời điểm và trạng thái. EVT-DETAIL-05 miễn xóa cho New. EVT-DETAIL-19 chưa có TC riêng về phiên bản model và cấu hình, chờ nhãn và quy ước null.

## Kiểm chứng

gradlew.bat --offline --max-workers=2 :tests:test --test-dry-run --tests "*tests.events.*" :tests:secretScan

Compile thành công. XML 12 list, 10 action, 10 detail, 2 mobile, tất cả skipped do dry-run. Quét 4 khóa đạt. Chưa chạy QA. Cần reviewer kiểm lại hạn thời gian, quyền Operator và fixture lưu bằng chứng.
