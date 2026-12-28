# TCPERF — Hiệu năng và độ ổn định

28/12/2026 · Đọc Testcases lúc 12 giờ 00 (GMT+7), A560:I568. Bản đầu đối chiếu với [bản 21 giờ 38 ngày 25/12](tc/TCPERF.md). Nhánh `sua/tcperf-tc2138` từ `fcbfce1a`. Commit `0d56d210`, `62667a70`, `d8ff77a3`. Lượt bổ sung `f0705883` đối chiếu lại A562:I562 và A565:I565 với dòng “+” trong `doi_tc/doi_tc_281226.md` ngày 28/12/2026. Bản 15:24 ngày 28/12 trong `tc_281226.md` và `doi_tc_281226.md` thay các nội dung trước cho 003, 006 và 007.

## Testcase

Mỗi hàm có tên đúng bằng TC_ID ở cột đầu. Tất cả đã viết, chưa chạy web. Dry-run chỉ xác nhận Gradle tìm được test.

| TC_ID | Dòng | File chứa hàm | Trạng thái và điều kiện còn thiếu |
|---|---:|---|---|
| TCPERF_001 | 560 | ResponseTimeTest.kt | Chờ selector dữ liệu PPE và trang lỗi. Đo 12 × 5 lần theo thứ tự route, lấy cực đại của cả hai mốc. |
| TCPERF_002 | 561 | ResponseTimeTest.kt | Ba trang cần camera, vùng và nút. Bước 6 có API, UI Blocked chờ gộp TCPPE. |
| TCPERF_003 | 562 | ResponseTimeTest.kt | Hash mới `3980509a`. Manual. Chờ JTL, CSV và người chạy tải. Cần mở ba trang trong lúc giữ tải 30. |
| TCPERF_004 | 563 | EnduranceTest.kt | manual. Chờ máy Edge, file 96 giờ, giới hạn nhiệt và xung, kiểm vật lý và bật nguội. |
| TCPERF_005 | 564 | RecoveryTest.kt | manual. Chờ danh sách đầy đủ theo dịch vụ, dev khởi động lại và SF_EDGE_RESTART_SECONDS. |
| TCPERF_006 | 565 | EnduranceTest.kt | Hash mới `99a707e3`. Manual. Chạy riêng từng trại. Bước 6 Blocked chờ gộp TCPPE. |
| TCPERF_007 | 566 | ResponseTimeTest.kt | Hash mới `8d681dcb`. Mặc định dùng 50 lượt TCACC_001 và nhật ký hệ thống. Chạy thủ công riêng khi thiếu dữ liệu TCACC_001. |
| TCPERF_008 | 567 | RecoveryTest.kt | manual. Cần môi trường riêng, dev sao lưu và khôi phục, event có bằng chứng, vùng và bảng quyền. |
| TCPERF_009 | 568 | ListLatencyTest.kt | Chờ dữ liệu khoảng 180 ngày, nhãn camera và tên các nút phân trang. |

## File đã thêm hoặc sửa

- `tests/src/test/kotlin/com/nextrobotics/swinefarm/tests/performance/` gồm bốn lớp trong bảng, PerformanceSupport.kt cho cấu hình và xác nhận, Measurements.kt và MeasurementsTest.kt cho xử lý file, RestartEvidence.kt và RestartEvidenceTest.kt cho bằng chứng khởi động.
- `pages/.../pages/performance/PerformancePage.kt` đọc đồng hồ trình duyệt, dữ liệu và media. PipelinePage.kt ghép các thao tác trên ba page hiện có. `api/.../api/client/PerformanceApiClient.kt` bổ sung ba GET theo limit của TCPERF. Không sửa hàm hoặc page dùng chung.
- `.env.example` kê từng khóa trống. TRANG_THAI.md, TONG_HOP_AUTOMATION.md và PLAYBOOK.md ghi mốc bàn giao.

## Điều kiện chạy và tác động

Dùng cấu hình đăng nhập sẵn có, Chrome trên LAN, EN, 1440×900. Không gửi request, chạy tải hoặc thao tác máy Edge trong lượt bàn giao này. Các khóa viết ngắn bên dưới có tiền tố `SF_TCPERF_`, trừ các khóa đã ghi đủ tên. Thiếu cấu hình thì Blocked. Các selector do dev cung cấp cần khớp duy nhất, không chứa dữ liệu đăng nhập. Dấu `>>` tách các lần bấm liên tiếp, `&&` tách các selector cần kiểm đồng thời.

- 001 và 003 đọc khối chính qua page sẵn có. ERROR nhận diện trang lỗi, READY_12 chỉ dùng cho khối dữ liệu PPE.
- 002 đổi trạng thái pipeline. FACE, FMON, VEH dùng FIXTURE (tên khóa ID trong SharedCameras), ZONE và LABEL của cùng camera. Với VEH dùng mã trên giao diện, chuẩn bị vùng riêng chỉ có camera thử. FMON_GREEN chỉ khớp khung xanh đang chạy. Đăng ký tắt trước bấm bật, xác minh lại cả API và UI khi dọn sau lỗi. PPE_FIXTURE chỉ đọc trạng thái.
- 003–008 dùng thư mục `SF_CAMERA_CHECKPOINTS`. Đọc từng tệp `<nhãn>.ready` của lượt mới, ghi thời điểm thực hiện ISO 8601 vào `<nhãn>.confirmed` trong hạn WAIT_<NHÃN>_SECONDS. Dùng chữ hoa, đổi dấu gạch ngang thành gạch dưới, TURN cho từng lượt. Đặt số giây nguyên dương đủ cho từng việc, kể cả xuất file, chờ nguội và khôi phục. Trừ restart do ServerWatch theo dõi riêng, khi kiểm tay thấy sai, tạo thêm `<nhãn>.failed` trước khi ghi giờ để test Fail. Không xác nhận khi chưa quan sát. Lệnh thao tác hạ tầng do người thực hiện.
- 003 chuẩn bị sẵn báo cáo mức 10 và 20. Tăng tải trong 60 giây theo TC, xác nhận active30 khi đã giữ tải 30. Xác nhận export30 khi ghi xong file. Không chạy JMeter từ test.
- 004 và 006 dùng RUN mới chỉ gồm chữ Latin, số, gạch ngang và gạch dưới. Chạy cùng mã hai lần. PHASE=start ghi mốc tại `reports/performance/<TC_ID>-<RUN>.properties` cho 004 và `reports/performance/<TC_ID>-<FARM>-<RUN>.properties` cho 006 rồi Blocked chờ. PHASE=end đọc lại cùng RUN sau 96 hoặc 72 giờ. Mốc thời gian là giờ xác nhận record hoặc pipelines. Không lưu thông tin đăng nhập. 004 cần người chuyển tải sau 24 giờ, dừng tải, tắt và bật máy, kiểm riêng vỏ, tụ, linh kiện, mùi. 006 cần người bật mọi pipeline, chuẩn bị ALL_RUNNING và PPE_RUNNING theo đủ danh sách camera và trả cấu hình về như cũ sau đợt đo.
- 005 dev khởi động lại máy. WAIT_RESTART_SECONDS là hạn xác nhận, SF_EDGE_RESTART_SECONDS là hạn phục hồi tính từ lúc bắt đầu khởi động lại. Mỗi dịch vụ FACE, FMON, VEH, PPE có SERVICE để lọc API danh sách camera và LABELS theo thứ tự ID tăng dần (so chuỗi), mỗi nhãn đọc được trên trang dịch vụ. STOPPED là nhãn tắt. Không bật lại pipeline bằng tay.
- 006 chạy cả TC1 và TC2. Khai SF_TCPERF_FARM bằng TC1 hoặc TC2 và dùng RUN riêng từng trại. Kiểm log Actual result ghi đúng trại. PPE_RUNNING cần 20 selector riêng ở TC1, 28 ở TC2. Trong 72 giờ dev lấy thủ công thời gian xử lý của 100 event cho TCEVT_026 gồm người lạ, vi phạm PPE, phun khử trùng thiếu thời gian và xe rời khu cách ly sớm.
- 006 bước 4 đặt SF_TCPERF_WAIT_REPORT72_SECONDS. Chỉ xác nhận report72 khi đã kiểm báo cáo đúng trại gửi hai bên có đủ P95 CPU, GPU, RAM và kết quả 30 phiên. Thiếu mục thì tạo report72.failed trước khi xác nhận. Không nhận được báo cáo để kiểm thì để Blocked. Kiểm file tài nguyên độc lập với xác nhận này.
- 006 bước 6 đọc SF_TCPERF_UNIFORMS. Khi gộp TCPPE, nối readUniforms với PpePage và UniformColoursPage để chọn từng camera, mở Uniform colours, đọc khu vực và bộ đồng phục rồi Close. Hiện thao tác này Blocked, các lỗi bước khác vẫn Fail.
- 007 dùng FACE_ZONE, FACE_LABEL, LOG_IDS và PAIRS. LOG_IDS lấy mã của từng dòng trên mỗi trang Access Log. Đọc đến trang cuối để phát hiện cả lượt trùng ở trang sau. Mặc định khai SF_TCPERF_TCACC_001, để trống SF_TCPERF_STANDALONE. File hỏng hoặc thiếu không tự chuyển sang thu lại dữ liệu.
- Chỉ khi không có dữ liệu TCACC_001, để trống SF_TCPERF_TCACC_001 và đặt SF_TCPERF_STANDALONE=true. Khai thêm RECENT_IDS, WAIT_TURN_SECONDS, WAIT_PAIRS_SECONDS. Xác nhận từng lượt trong 50 lượt mới, cách nhau ít nhất 10 giây, sau đó xác nhận xuất PAIRS.
- 008 bắt buộc ISOLATED=true trước bước 1. Xác nhận baseline sau khi ghi lại vùng và quyền. Dev thực hiện sao lưu, làm mất dữ liệu, khôi phục trên môi trường riêng. EVENT_ID nằm trong 50 sự kiện đầu, EVIDENCE trỏ tới ảnh hoặc video, EMPTY là dấu hiệu mất dữ liệu cũ. ZONE và PERMISSIONS mở đúng vùng, bảng quyền để người kiểm so với trước. BACKUP_UI nhận diện nút hoặc liên kết sao lưu. Người kiểm rà thêm các trang con.
- 009 dùng FILTER_LABEL, HISTORY_NEXT và TABLE_2_LAST tới TABLE_6_LAST. Khai tên nút theo giao diện EN. Chọn camera có ít nhất 50 dòng và dữ liệu phân biệt được khi đổi sort.

## File đo cần dev xuất

Đây là định dạng đầu vào đề xuất cho test, chưa có file thật để đối chiếu. CSV UTF-8 có header, phân cách bằng dấu phẩy, đặt trường chứa dấu phẩy trong ngoặc kép, ghi hai dấu ngoặc kép liên tiếp cho một dấu trong giá trị. Mọi file cần cột `run` khớp RUN. Mốc giờ dùng epoch ms, cờ dùng true/false. File chỉ chứa dữ liệu đo cần thiết. Thiếu mẫu, sai lượt hoặc hỏng định dạng thì Blocked. Có kết quả vượt ngưỡng thì Fail.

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
| UNIFORMS | farm,camera,area,uniform. Danh sách CP theo trại, mỗi camera đúng một dòng, đủ mã camera, khu vực và bộ đồng phục. |
| TCACC_001 | id,recentRows. Chọn 50 mã lượt riêng biệt. recentRows là số dòng thêm vào danh sách nhận dạng gần đây cho từng lượt, phải bằng 1. |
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

## Kết quả cập nhật 15:24 ngày 28/12/2026

Code `7ee2c5fe` trên nền `390f7b79`. Đã kiểm lại 003, cập nhật 006 và 007. Cả 9 mã khớp tên hàm, tag và DisplayName, đủ 58 bước theo bản mới. Build đạt. split.js chia 53 lớp, hai lượt offline đạt 171/171 và 188/188, tổng 359/359, không Skip. Dry-run TCPERF mặc định 16 bài gồm 3 mã và 13 bài offline, bật manual nhận đủ 9 mã. Dry-run toàn dự án mặc định 830 bài gồm 471 mã, manual 28 bài gồm 26 mã. Có 497 mã duy nhất, không trùng. Diff sạch, Secret scan đạt. Chưa chạy web, tạo tải hoặc đo 72 giờ. Chờ review lại toàn module, lưu ý dữ liệu CP, recentRows và phân trang Access Log.

## Kết quả sau sửa lượt 1

Ngày 28/12/2026 · Code `d6990590`. Build đạt. split.js chia 53 lớp, hai lượt đạt 197/197 và 159/159, tổng 356/356, không Skip. Dry-run TCPERF mặc định 13 bài gồm 3 mã và 10 bài offline, bật manual đủ 9 mã. Toàn dự án mặc định 827 bài với 471 mã, manual 28 bài với 26 mã, tổng 497 mã không trùng. Đối chiếu A560:I568 live khớp 9 hàm, tag, DisplayName và 57 bước. Diff sạch và secretScan đạt. Chưa chạy web hoặc tạo tải.

## Kết quả trước review lượt 1

- Build đạt. Nửa đầu offline có 177/178 đạt ban đầu. SharedCamerasOfflineTest phát hiện bốn danh sách ID chưa đăng ký và một khóa thao tác lọc bị hiểu là camera. Đã sửa ở `d8ff77a3`. Chạy lại cả lớp cùng MeasurementsTest đạt 9/9, gồm 4 bài mới cho P95, JMeter, tài nguyên và cặp thời điểm. Không cộng trùng lượt chạy lại.
- Nửa sau offline đạt 172/172. Tổng cộng 350 bài offline đạt sau khi chạy lại lớp từng lỗi. Dry-run TCPERF mặc định có 3 mã và 4 bài offline, bật manual với TCPERF nhận 9/9 mã. Dry-run toàn dự án mặc định có 821 bài, 471 mã. Lượt manual có 28 bài, 26 mã. Tổng 497 mã, không trùng, khớp kiểm đếm tag trong source. Tất cả bài dry-run đều bị bỏ qua theo thiết kế.
- So khớp 9/9 tên hàm, tag, tiền tố và mô tả DisplayName, 57 bước. Diff sạch, Secret scan đạt. Không chạy ServerCheckTest hoặc SurveyTest lên web.

## Muốn reviewer soi kỹ

1. 002 dùng cùng mốc từ lúc bấm cho API và giao diện. Kiểm lại định nghĩa selector khung xanh và thứ tự teardown khi lỗi giữa lúc bật. Bước 6 chờ TCPPE.
2. 003, 004, 006, 007 cần dev xác nhận định dạng xuất. Cần xác nhận JTL xuất được disconnects cho từng mẫu, log và ping có xuất đầy đủ cả phút không lỗi không. Kiểm đồng hồ giữa máy đo và Edge. Cần xác nhận ID liên kết hai danh sách và file cặp, tránh dùng tên người.
3. 005 kiểm đủ danh sách dịch vụ và camera đã gán, cả trạng thái sau khi khởi động. Cần xác nhận selector nhãn trên trang khi có nhiều camera và mã lọc service.
4. 008 phần kiểm vùng, quyền và trang con dựa vào người xác nhận. 009 cần bảo đảm khi lọc và đổi sort dữ liệu thực sự thay đổi, nút cuối bị khóa đúng lúc và số dòng khớp trang đang hiện.
5. Giữ TC hiện tại trong khi Q15, Q49, Q51, Q64 chờ chốt. Không thay đổi sheet. Đề xuất dev gửi một bộ file mẫu đã bỏ dữ liệu nhạy cảm để kiểm trước khi xếp lịch.

## Đã xử lý review

Đối chiếu review lượt 1 `38e161fa` trên bản bàn giao `f9121f1f`. Đã sửa cả 11 mục. Mốc code sửa lượt 1 là `d6990590`, bao gồm thay đổi Testcases ngày 28/12 tại `f0705883`. Kết luận cho riêng 003 và 006 không thay cho review lại toàn module.

| Mã | Xử lý | Bằng chứng và commit |
|---|---|---|
| R1 | Sửa | `f4a2e4d0` · 005 đọc uptime trước, theo dõi API khi chờ giờ xác nhận, chỉ tính phục hồi sau hai lần mất phản hồi liên tiếp. Không thấy gián đoạn thì Blocked. Đối chiếu uptime sau với thời gian đã trôi qua. RestartEvidenceTest kiểm cả trường hợp chỉ hụt một lần. |
| R2 | Sửa | `e30109f2`, `d6990590` · 003–008 kiểm trước hạn chờ từng nhãn xác nhận, kể cả mốc ghi nhận trước sao lưu. Thiếu hoặc sai cấu hình thì Blocked. |
| R3 | Sửa | `bb0c9d5a` · 003 kiểm hai biên trong 5 giây và khoảng trống tối đa 30 giây theo đề xuất review. Chỉ CSV tài nguyên yêu cầu từng giây. Offline kiểm chuỗi cách 5 giây và chuỗi bị đứt. |
| R4 | Sửa | `bb0c9d5a`, `f0705883` · Dùng SampleFiles.parseCsv, đọc tiếp sau dòng hỏng. Kiểm ngắt phiên trước khi báo thiếu mẫu theo Expected mới. Với CPU, GPU, RAM, nếu ngay cả khi gán 0 cho ô thiếu mà P95 vẫn vượt 60% thì Fail. Nếu chưa kết luận được thì Blocked. |
| R5 | Sửa | `f4a2e4d0` · 005 lấy thời gian còn lại từ cùng hạn khởi động, đọc lại bảng tới khi đủ 13 dịch vụ Running. |
| R6 | Sửa | `ebe6a981`, `b4f1cf55` · Bỏ sáu khóa số dòng cuối. Kiểm 1–50 dòng và dấu hiệu hết trang, các trang đầy vẫn cần 50 dòng. |
| R7 | Sửa | `b4f1cf55` · Dùng page có sẵn cho 11 route, trạng thái pipeline, luồng FaceID và sáu bảng. Còn 80 khóa TCPERF gồm cả các hạn chờ mới. Cần kiểm lại giao diện PPE khi gộp TCPPE. |
| R8 | Sửa | `d6990590` · 004 thiếu hoặc sai năm số hữu hạn thì Blocked và nêu SF_TCPERF_LIMITS. |
| R9 | Sửa | `d6990590` · 001 dùng independently cho từng route, ghi số đo và cực đại trước khi kết luận thời gian. |
| R10 | Sửa | `d6990590` · 009 ghi số ngày thực tế, chấp nhận chênh 179 ngày vì tính cả ngày đầu và ngày chạy là 180 ngày lịch. Không nới thêm khi chưa có sai số được chốt. |
| R11 | Sửa | `d6990590` · 008 yêu cầu xác nhận baseline của vùng và quyền trước khi sao lưu. Bước 3 nhận cả chuyển về /login khi biểu mẫu đăng nhập hiện. |

### Bổ sung theo Testcases ngày 28/12

- R4 và TCPERF_003 bước 1, 3, 5 tại f0705883. Giữ CSV có ngoặc kép. Ghi Error % và P95 phản hồi vào log Actual result theo mức tải. Request lỗi hoặc P95 trên 2000 ms không làm Fail. Có bằng chứng ngắt phiên thì Fail kể cả khi dòng khác hỏng. Thiếu cột disconnects hoặc giá trị không xác định thì Blocked nếu chưa thấy ngắt phiên. Giữ giới hạn tài nguyên 60% và mở trang 5 giây.
- TCPERF_006 bước 3 kiểm 30 phiên đều có hình và không ngắt trong 30 phút đồng thời. Đã bỏ giới hạn 10 giây và kiểm đứng hình.
- Kiểm offline ngày 28/12 bằng `gradlew.bat :tests:test --tests "*MeasurementsTest" --tests "*RestartEvidenceTest" :tests:secretScan`. Đạt 10/10 và quét bí mật đạt. Chưa chạy tải hoặc đo 72 giờ.
- Bổ sung 28/12 cho TCPERF_003, TCPERF_006 và R4 tại `f0705883` được review Đạt ở `36b8ebf1` trên `review/tcperf-281226`. Chạy lại 10/10 bài offline đạt trên `b4f1cf55`, quét bí mật đạt. Chờ review lại toàn module.
