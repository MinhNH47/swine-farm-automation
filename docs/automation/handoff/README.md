# Bàn giao code → review

Từ 02/12/2026 mỗi module có topic code (ChatGPT) và topic review (Claude), mỗi topic 1 worktree riêng của cùng repo git, nên 2 bên làm song song: review nhóm N trong lúc code nhóm N+1.

## Vòng làm việc

1. **ChatGPT (topic code)** đọc sheet, viết code 1 nhóm TC, chạy thử, viết `handoff/<MÃ_NHÓM>.md` theo mẫu A, commit code + file bàn giao chung 1 commit.
2. **Người dùng** nhắn Claude: `Review commit <hash> theo docs/automation/handoff/<MÃ_NHÓM>.md`.
3. **Claude (topic review)** chạy test ở worktree hoặc bản clone riêng tại `<hash>`, review theo checklist, ghi `handoff/REVIEW_<MÃ_NHÓM>.md` theo mẫu B, commit file REVIEW. Không sửa code.
4. **Người dùng** nhắn ChatGPT: `Đọc review <MÃ_NHÓM>`. ChatGPT sửa, cập nhật PLAYBOOK, commit mới; quay lại bước 2 cho tới khi review không còn lỗi mức Cao.

## Bàn giao TCDASH cho tích hợp

1. Agent code làm trên `tcdash` và gửi hash code cùng `TCDASH_001_036.md` khi chuyển cho agent review. Agent review checkout đúng hash ở worktree riêng, chạy compile, test nhóm và quét bí mật. Mỗi ca Fail chạy lại hai lần trên cùng hash.
2. Hai agent báo giờ Việt Nam lúc bắt đầu và kết thúc mỗi lượt dùng tài khoản chung, MQTT/event, camera hoặc phiên đếm. Tách lượt code, review và hai module còn lại theo PB-012. Ghi tài nguyên và phạm vi ca đã chạy để điều phối lượt tiếp theo.
3. Bảng kết quả gồm Pass, Fail, Skip, Blocked. Với Blocked ghi bước đầu chưa thể thực hiện, các bước còn thiếu, fixture cần cấp và điều kiện chạy lại. TCDASH_006 cần dev ngắt và nối camera theo hiệu lệnh, TCDASH_026 cần dev lưu phiên thứ 11, TCDASH_029/036 cần môi trường rỗng theo từng TC.
4. Agent code xử lý từng mục Cần sửa bằng commit nối tiếp. Agent review ghi lượt mới trên đúng hash và commit riêng file `REVIEW_TCDASH_001_036.md`. Giữ các hash đã bàn giao bằng lịch sử nối tiếp.
5. Gói bàn giao ghi hash code cuối, hash review cuối, kết quả compile/test/secretScan, lệnh package và tag, danh sách page object, helper, API spec và tài liệu sửa. Ghi rõ phần chạm `DashboardPage`, `LayoutPage`, `EventsPage`, `PLAYBOOK.md` và `TRANG_THAI.md` để agent tích hợp xử lý khi gộp.
6. Push `tcdash` khi Rin yêu cầu. Đối chiếu `refs/heads/tcdash` trên từng đích trả về bởi `git remote get-url --push --all origin` với hash được bàn giao. Agent tích hợp gom ba nhánh ở worktree riêng, chạy kiểm trên bản gộp và bàn giao một hash `integration/automation`.

## Mẫu A — file bàn giao `<MÃ_NHÓM>.md` (topic code viết)

```markdown
# <MÃ_NHÓM> — <tên nhóm>
Ngày: <dd/mm/yyyy> · Đọc sheet lúc: <giờ> · Dòng sheet: <đầu>–<cuối>

## Testcase
Topic review đọc được Google Sheet: chỉ ghi danh sách TC_ID, dòng sheet và giờ đọc; topic review tự đọc sheet (cách đọc ở AGENTS.md, mục Test structure) và báo nếu sheet đã đổi sau giờ đó.
Topic review chưa đọc được sheet: chép nguyên cột B–I — Pre-condition chung của nhóm (nếu có), rồi mỗi TC 1 khối:
### <TC_ID> · <Scenario Type>
**Test Scenario:** … · **Pre-condition:** … · **Data input:** … · **Steps:** … · **Expected result:** …
(nội dung nhiều dòng đặt trong khối ``` để giữ nguyên xuống dòng)

## File đã thêm hoặc sửa
- `<đường dẫn>`: <làm gì>

## Lệnh chạy
gradlew.bat :tests:test --tests "<…>"

## Kết quả topic code chạy
| TC_ID | Kết quả | Ghi chú |

## Muốn reviewer soi kỹ
- <chỗ chưa chắc>

## Đã xử lý review (điền ở các vòng sau)
| Mã lỗi | Sửa / Không sửa | Lý do hoặc commit |
```

## Checklist review (topic review)

### Bảo mật
- Không có URL, IP, tài khoản, mật khẩu, token, RTSP URL viết cứng trong code; mọi giá trị lấy qua `EnvConfig`.
- Mật khẩu không lọt vào log, `println`, message assertion, `@DisplayName`, Allure attachment, screenshot, trace, video. Trace lưu qua `BrowserConfig.stopTracing` để `TraceRedactor` che mật khẩu (PB-015); không thêm đường lưu trace khác.
- `.env`, `reports/`, trace, video không có trong commit; `.env.example` không chứa giá trị thật.
- Không bật cứng `SF_IGNORE_HTTPS_ERRORS` hay tắt kiểm tra chứng chỉ trong code.
- Test không làm đổi dữ liệu thật ngoài phạm vi TC (xóa camera, đổi cấu hình farm…) mà không dọn lại.
- `gradlew.bat :tests:secretScan` ra "Secret scan: đạt" trên commit được review và sau lượt chạy test (AGENTS.md, mục Bảo mật).

### Luồng code
- Test class không gọi `Page`, `Locator` trực tiếp; page object không chứa assertion.
- Không `Thread.sleep`; chờ bằng `waitFor`, `waitForURL`, `waitForCondition` (PB-002).
- Mỗi test độc lập, không phụ thuộc thứ tự chạy; setup và teardown dọn đúng, kể cả khi test lỗi giữa chừng.
- Đặt tên: method = TC_ID, `@DisplayName` = TC_ID + mô tả, `@Tag` TC_ID và Scenario Type.
- Theo mục "Chất lượng code" của `AGENTS.md`: không viết lại hàm đã có (chờ, màu, vị trí, đọc JSON, token), không code chết, không `println`, không `!!` hay cặp `assertNotNull` + `requireNotNull`, không `assertAll` 1 phần tử.

### Logic
- Các bước trong test khớp cột bước thực hiện của TC; assertion kiểm đúng và đủ kết quả mong đợi, không kiểm thứ khác.
- Không có assertion luôn đúng: so sánh với chính nó, bắt exception rồi bỏ qua, `if` làm bỏ qua assertion, `assumeTrue` che lỗi thật.
- Locator không bắt nhầm phần tử (nhiều phần tử cùng khớp, khớp cả bản EN lẫn VI không chủ ý).
- Code không làm ngược mục nào đang có trong `docs/automation/PLAYBOOK.md`.

### Chạy thử
- Chạy lệnh trong file bàn giao. TC lỗi thì chạy lại thêm 2 lần để phân biệt lỗi thật với flaky.
- Lỗi do môi trường (mạng, web test sập, thiếu biến cấu hình) ghi riêng, không tính là lỗi code.
- Không chạy cùng lúc với lượt chạy của topic code khi TC đụng dữ liệu dùng chung của tài khoản (chuông, số event chưa đọc — PB-012).

## Mẫu B — `REVIEW_<MÃ_NHÓM>.md` (topic review viết)

```markdown
# Review <MÃ_NHÓM>
Commit: <hash> · Ngày: <dd/mm/yyyy> · Kết luận: Đạt | Cần sửa

## Kết quả chạy
| TC_ID | Lần 1 | Lần 2 | Lần 3 | Ghi chú |

## Lỗi
| Mã | Mức (Cao/Trung bình/Thấp) | Loại (Bảo mật/Luồng/Logic/Chạy) | file:dòng | Mô tả | Cách tái hiện | Đề xuất sửa |
| R1 | … |

## Phân loại TC lỗi
| TC_ID | Topic code phân loại | Review xác nhận / phân loại lại (lỗi test / lỗi sản phẩm / lỗi dữ liệu / lỗi môi trường) | Lý do |

## Đề xuất thêm vào PLAYBOOK
- <bài học, nếu có>

## Việc tiếp theo cho ChatGPT
<Tin nhắn ngắn người dùng chép sang ChatGPT: sửa gì trước, theo thứ tự; Đạt thì nhóm TC nào làm tiếp.>
```

Mức Cao: lộ thông tin bí mật, test pass sai (không kiểm được lỗi thật), test làm hỏng dữ liệu. Mức Trung bình: sai luồng, sai quy ước, flaky. Mức Thấp: đặt tên, trình bày.
