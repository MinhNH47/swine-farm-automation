# TCPERF — Hiệu năng và độ ổn định

28/12/2026 · Đọc Testcases lúc 12 giờ 00 (GMT+7), A560:I568. Bản đầu đối chiếu với [bản 21 giờ 38 ngày 25/12](tc/TCPERF.md). Nhánh `sua/tcperf-tc2138` từ `fcbfce1a`. Commit `0d56d210`, `62667a70`, `d8ff77a3`. Lượt bổ sung `f0705883` đối chiếu lại A562:I562 và A565:I565 với dòng “+” trong `doi_tc/doi_tc_281226.md` ngày 28/12/2026. Hai dòng này thay cho bản 25/12.

## Testcase

Mỗi hàm có tên đúng bằng TC_ID ở cột đầu. Tất cả đã viết, chưa chạy web. Dry-run chỉ xác nhận Gradle tìm được test.

| TC_ID | Dòng | File chứa hàm | Trạng thái và điều kiện còn thiếu |
|---|---:|---|---|
| TCPERF_001 | 560 | ResponseTimeTest.kt | Chờ selector khối dữ liệu và lỗi. Đo 12 × 5 lần theo thứ tự route, lấy cực đại của cả hai mốc. |
| TCPERF_002 | 561 | ResponseTimeTest.kt | Ba trang cần camera, vùng và nút. Bước 6 có API, UI Blocked chờ gộp TCPPE. |
| TCPERF_003 | 562 | ResponseTimeTest.kt | Hash mới `3980509a`. Manual. Chờ JTL, CSV và người chạy tải. Cần mở ba trang trong lúc giữ tải 30. |
| TCPERF_004 | 563 | EnduranceTest.kt | manual. Chờ máy Edge, file 96 giờ, giới hạn nhiệt và xung, kiểm vật lý và bật nguội. |
| TCPERF_005 | 564 | RecoveryTest.kt | manual. Chờ danh sách đầy đủ theo dịch vụ, dev khởi động lại và SF_EDGE_RESTART_SECONDS. |
| TCPERF_006 | 565 | EnduranceTest.kt | Hash mới `c78a614e`. Manual. Chờ nhãn từng pipeline, lịch sử 72 giờ và 30 phiên mô phỏng. |
| TCPERF_007 | 566 | ResponseTimeTest.kt | manual. Chờ 50 lượt, ID duy nhất trên hai danh sách và file cặp thời điểm. |
| TCPERF_008 | 567 | RecoveryTest.kt | manual. Cần môi trường riêng, dev sao lưu và khôi phục, event có bằng chứng, vùng và bảng quyền. |
| TCPERF_009 | 568 | ListLatencyTest.kt | Chờ dữ liệu 180 ngày, định dạng ngày, điều hướng và số dòng trang cuối từng bảng. |

## File đã thêm hoặc sửa

- `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/performance/` gồm bốn lớp trong bảng, PerformanceSupport.kt cho cấu hình và xác nhận, Measurements.kt và MeasurementsTest.kt cho xử lý file và kiểm offline.
- `pages/.../pages/performance/PerformancePage.kt` đọc đồng hồ trình duyệt, dữ liệu và media. `api/.../api/client/PerformanceApiClient.kt` bổ sung ba GET theo limit của TCPERF. Không sửa hàm hoặc page dùng chung.
- `.env.example` kê từng khóa trống. TRANG_THAI.md, TONG_HOP_AUTOMATION.md và PLAYBOOK.md ghi mốc bàn giao.

## Điều kiện chạy và tác động

Dùng cấu hình đăng nhập sẵn có, Chrome trên LAN, EN, 1440×900. Không gửi request, chạy tải hoặc thao tác máy Edge trong lượt bàn giao này. Các khóa viết ngắn bên dưới có tiền tố `SF_TCPERF_`, trừ các khóa đã ghi đủ tên. Thiếu cấu hình thì Blocked. Các selector do dev cung cấp cần khớp duy nhất, không chứa dữ liệu đăng nhập. Dấu `>>` tách các lần bấm liên tiếp, `&&` tách các selector cần kiểm đồng thời.

- 001 và 003 dùng READY_1 đến READY_12 theo thứ tự route ở 001. Trỏ tới nội dung đã nạp đủ, tránh khung rỗng hoặc chỉ tiêu đề. ERROR nhận diện trang lỗi.
- 002 đổi trạng thái pipeline. Với FACE, FMON, VEH, cấu hình FIXTURE, SELECT, SELECTED, START, STOP, GREEN. FIXTURE chứa tên khóa ID đã có trong SharedCameras, không nhập mã camera trực tiếp. SELECTED phải gắn đúng camera tương ứng với ID. GREEN chỉ khớp khung xanh đang chạy. Đăng ký tắt trước bấm bật, xác minh lại cả API và UI nếu phải dọn sau lỗi. PPE_FIXTURE chỉ đọc trạng thái.
- 003–008 dùng thư mục `SF_CAMERA_CHECKPOINTS`. Đọc từng tệp `<nhãn>.ready` của lượt mới, ghi thời điểm thực hiện ISO 8601 vào `<nhãn>.confirmed` trong 10 phút. Khi kiểm tay thấy sai, tạo thêm `<nhãn>.failed` trước khi ghi giờ để test Fail. Không xác nhận khi chưa quan sát. Lệnh thao tác hạ tầng do người thực hiện.
- 003 chuẩn bị sẵn báo cáo mức 10 và 20. Tăng tải trong 60 giây theo TC, xác nhận active30 khi đã giữ tải 30. Xác nhận export30 khi ghi xong file. Không chạy JMeter từ test.
- 004 và 006 dùng RUN mới chỉ gồm chữ Latin, số, gạch ngang và gạch dưới. Chạy cùng mã hai lần. PHASE=start ghi mốc tại `reports/performance/<TC_ID>-<RUN>.properties` rồi Blocked chờ. PHASE=end đọc lại cùng RUN sau 96 hoặc 72 giờ. Mốc thời gian là giờ xác nhận record hoặc pipelines. Không lưu thông tin đăng nhập. 004 cần người chuyển tải sau 24 giờ, dừng tải, tắt và bật máy, kiểm riêng vỏ, tụ, linh kiện, mùi. 006 cần người bật mọi pipeline, chuẩn bị ALL_RUNNING và PPE_RUNNING theo đủ danh sách camera và trả cấu hình về như cũ sau đợt đo.
- 005 dev khởi động lại máy. Mỗi dịch vụ FACE, FMON, VEH, PPE có SERVICE để lọc API danh sách camera và LABELS theo thứ tự ID tăng dần (so chuỗi), mỗi nhãn đọc được trên trang dịch vụ. STOPPED là nhãn tắt. Không bật lại pipeline bằng tay.
- 007 tạo dữ liệu nhận dạng. Cần FACE_SELECT, FACE_SELECTED, VIDEO, RECENT_IDS, ACCESS_LOG, LOG_IDS và PAIRS. RECENT_IDS và LOG_IDS trả chữ là mã lượt, bảng đã lọc đúng 50 lượt. Xác nhận từng lượt, cách nhau ít nhất 10 giây.
- 008 bắt buộc ISOLATED=true trước bước 1. Dev thực hiện sao lưu, làm mất dữ liệu, khôi phục trên môi trường riêng. EVENT_ID nằm trong 50 sự kiện đầu, EVIDENCE trỏ tới ảnh hoặc video, EMPTY là dấu hiệu mất dữ liệu cũ. ZONE và PERMISSIONS mở đúng vùng, bảng quyền để người kiểm so với trước. BACKUP_UI nhận diện nút hoặc liên kết sao lưu. Người kiểm rà thêm các trang con.
- 009 dùng LAST_DATE, DATE_FORMAT (mẫu Java), FILTER_ACTIONS và TABLE_1 đến TABLE_6 theo thứ tự request. ROWS trỏ dòng dữ liệu, OPEN mở tab, FIRST, SECOND, LAST là nút. Các khóa kết thúc bằng READY phải xác nhận đúng trang, sắp xếp hoặc lọc đã áp dụng. LAST_SIZE bằng số dòng thật trang cuối. Chọn camera có ít nhất 50 dòng và dữ liệu phân biệt được khi đổi sort.

## File đo cần dev xuất

Đây là định dạng đầu vào đề xuất cho test, chưa có file thật để đối chiếu. CSV UTF-8 có header, phân cách bằng dấu phẩy, mỗi trường một giá trị không chứa dấu phẩy. Mọi file cần cột `run` khớp RUN. Mốc giờ dùng epoch ms, cờ dùng true/false. File chỉ chứa dữ liệu đo cần thiết. Thiếu mẫu, sai lượt hoặc hỏng định dạng thì Blocked. Có kết quả vượt ngưỡng thì Fail.

| Khóa đường dẫn | Cột ngoài run và cách lấy |
|---|---|
| JTL_10, JTL_20, JTL_30 | timeStamp,allThreads,elapsed,success,responseCode,disconnects. Mỗi dòng ghi số lần ngắt phiên do công cụ đo xác nhận. Xuất từng request trong 600 giây giữ tải, bỏ ramp-up. START_10, START_20, START_30 là đầu từng khoảng. Mẫu đầu và cuối cách biên tối đa 5 giây, khoảng cách giữa hai mẫu tối đa 30 giây. HTTP 429 và success=false tính vào Error %. |
| CSV_10, CSV_20, CSV_30 | time,level,cpu,gpu,ram. Một dòng mỗi giây cùng khoảng JTL, tài nguyên tính %. |
| THERMAL | time,cpu,gpu,ram,disk,web,cpuTemp,gpuTemp,ssdTemp,cpuMHz,gpuMHz. 5.760 dòng theo phút. LIMITS gồm nhiệt CPU,GPU,SSD và xung tối thiểu CPU,GPU sau mức giảm cho phép, cách nhau bằng dấu phẩy. |
| SYSTEM | time,bsod,panic,reboot,ecc,ram,disk,lan,com. Số lỗi từng loại theo phút, xuất từ log hệ thống, ghi 0 cả phút không lỗi. |
| PING | time,sent,received. Tổng gói gửi và nhận mỗi phút. |
| JMETER96 | time,users,samples,errors. Tổng hợp mỗi phút, 30 người trong 1.440 phút đầu, 5 người trong 4.320 phút sau. |
| HISTORY72 | time,cpu,gpu,ram,web,manual,unrecovered. 4.320 dòng theo phút, hai cột cuối đếm lần can thiệp và lỗi không tự phục hồi. |
| SIMULATION | id,mode,start,end,firstMs,disconnects. firstMs tính từ đầu phiên đến khi có hình, giá trị âm biểu thị không có hình. Bỏ qua cột freezes nếu có. Mỗi phiên một dòng, hai wall và 28 single, giao thời gian đủ 30 phút. |
| PAIRS | id,frame,shown. ID khớp bảng, 50 cặp. P95 là phần tử 48 sau khi sắp chênh lệch tăng dần. |

## Lệnh chạy

Dùng Git Bash với ENV_FILE trỏ đến cấu hình gốc, G là thư mục script và WT là worktree TCPERF như [lệnh giao](PROMPT_CODEX_TCPERF.md). Mỗi dòng Gradle dưới đây đi qua `bash $G/gradle1.sh $WT`.

```bash
bash $G/gradle1.sh $WT build -x test
node $G/split.js $WT $WT/tests/build/test-results/test
# Mỗi nửa dùng một --tests "*TenLop" cho từng lớp do split.js liệt kê.
bash $G/gradle1.sh $WT :tests:test --rerun --tests "*SharedCamerasOfflineTest" --tests "*MeasurementsTest"
bash $G/gradle1.sh $WT --init-script $G/dry.gradle :tests:test --rerun --tests "*.performance.*"
bash $G/gradle1.sh $WT --init-script $G/dry.gradle :tests:test --rerun --tests "*.performance.*" -PincludeTags=TCPERF,manual
bash $G/gradle1.sh $WT --init-script $G/dry.gradle :tests:test --rerun
bash $G/gradle1.sh $WT --init-script $G/dry.gradle :tests:test --rerun -PincludeTags=manual
# Đếm ngay sau từng lượt trước khi ghi đè thư mục XML.
node $G/count.js $WT
git diff --check fcbfce1a
bash $G/gradle1.sh $WT :tests:secretScan
```

## Kết quả topic code chạy

- Build đạt. Nửa đầu offline có 177/178 đạt ban đầu. SharedCamerasOfflineTest phát hiện bốn danh sách ID chưa đăng ký và một khóa thao tác lọc bị hiểu là camera. Đã sửa ở `d8ff77a3`. Chạy lại cả lớp cùng MeasurementsTest đạt 9/9, gồm 4 bài mới cho P95, JMeter, tài nguyên và cặp thời điểm. Không cộng trùng lượt chạy lại.
- Nửa sau offline đạt 172/172. Tổng cộng 350 bài offline đạt sau khi chạy lại lớp từng lỗi. Dry-run TCPERF mặc định có 3 mã và 4 bài offline, bật manual với TCPERF nhận 9/9 mã. Dry-run toàn dự án mặc định có 821 bài, 471 mã. Lượt manual có 28 bài, 26 mã. Tổng 497 mã, không trùng, khớp kiểm đếm tag trong source. Tất cả bài dry-run đều bị bỏ qua theo thiết kế.
- So khớp 9/9 tên hàm, tag, tiền tố và mô tả DisplayName, 57 bước. Diff sạch, Secret scan đạt. Không chạy ServerCheckTest hoặc SurveyTest lên web.

## Muốn reviewer soi kỹ

1. 002 dùng cùng mốc từ lúc bấm cho API và giao diện. Kiểm lại định nghĩa selector khung xanh và thứ tự teardown khi lỗi giữa lúc bật. Bước 6 chờ TCPPE.
2. 003, 004, 006, 007 cần dev xác nhận định dạng xuất. Cần xác nhận JTL xuất được disconnects cho từng mẫu, log và ping có xuất đầy đủ cả phút không lỗi không. Kiểm đồng hồ giữa máy đo và Edge. Cần xác nhận ID liên kết hai danh sách và file cặp, tránh dùng tên người.
3. 005 kiểm đủ danh sách dịch vụ và camera đã gán, cả trạng thái sau khi khởi động. Cần xác nhận selector nhãn trên trang khi có nhiều camera và mã lọc service.
4. 008 phần kiểm vùng, quyền và trang con dựa vào người xác nhận. 009 cần bảo đảm khi lọc và đổi sort dữ liệu thực sự thay đổi, các selector READY không bắt nhầm trang cũ.
5. Giữ TC hiện tại trong khi Q15, Q49, Q51, Q64 chờ chốt. Không thay đổi sheet. Đề xuất dev gửi một bộ file mẫu đã bỏ dữ liệu nhạy cảm để kiểm trước khi xếp lịch.

## Đã xử lý review

- R4 và TCPERF_003 bước 1, 3, 5 tại f0705883. Giữ CSV có ngoặc kép. Ghi Error % và P95 phản hồi vào log Actual result theo mức tải. Request lỗi hoặc P95 trên 2000 ms không làm Fail. Có bằng chứng ngắt phiên thì Fail kể cả khi dòng khác hỏng. Thiếu cột disconnects hoặc giá trị không xác định thì Blocked nếu chưa thấy ngắt phiên. Giữ giới hạn tài nguyên 60% và mở trang 5 giây.
- TCPERF_006 bước 3 kiểm 30 phiên đều có hình và không ngắt trong 30 phút đồng thời. Đã bỏ giới hạn 10 giây và kiểm đứng hình.
- Kiểm offline ngày 28/12 bằng `gradlew.bat :tests:test --tests "*MeasurementsTest" --tests "*RestartEvidenceTest" :tests:secretScan`. Đạt 10/10 và quét bí mật đạt. Chưa chạy tải hoặc đo 72 giờ.
- Bổ sung 28/12 cho TCPERF_003, TCPERF_006 và R4 tại `f0705883` được review Đạt ở `36b8ebf1` trên `review/tcperf-281226`. Chạy lại 10/10 bài offline đạt trên `b4f1cf55`, quét bí mật đạt. Chờ review lại toàn module.
