# Kế hoạch tái cấu trúc SwineFarm (Kotlin + Playwright for Java + JUnit 6), automate TCUXUI rồi TCNAV

Ngày lập: 30/11/2026. Đây là bản thay thế bản Java cùng ngày.

> **Tình trạng 01/12/2026:** giai đoạn 1 xong, TCUXUI_001–012 đã automate. Sau đợt dọn code, một số hàm, page, client ở mục 3–5 đã xóa vì chưa dùng; Allure dựng report bằng plugin Gradle; cơ chế `env/<ENV>.env` và `withoutTracing` đã bỏ. Tiến độ, kết quả và danh sách cần khôi phục: `TRANG_THAI.md` (ghi đè các chỗ file này mô tả khác).

Đã chốt:

- Code viết bằng Kotlin. Playwright for Java là thư viện JVM nên gọi được từ Kotlin.
- Dùng JUnit 6.
- Viết test từng module, chỉ khi người dùng ra lệnh, mỗi lần 1 module (dự kiến TCUXUI trước, TCNAV sau).
- **Nguồn TC:** Google Sheet "Swine Farm TestCases", tab Testcases (https://docs.google.com/spreadsheets/d/1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k/edit#gid=737996588). Sheet online luôn là bản mới nhất.
  - Đầu mỗi module và đầu mỗi nhóm TC, đọc lại sheet bằng tool Google Sheets `get_values` (spreadsheetId `1iah6ya5nToD48TcxOgA8FqoHY7iWFxnQrD5yHuMEJ5k`): đọc `Testcases!A1:A` để tìm header và dòng đầu, dòng cuối của module, rồi chỉ đọc `Testcases!A<đầu>:Y<cuối>`.
  - Lấy dòng có ô A = `TC_ID` làm header. Cột A là TC_ID, B–I là nội dung TC, R–Y là kết quả ROUND 1.
  - Lọc dòng theo tiền tố TC_ID của module.

Chia 2 giai đoạn:

1. **Dựng lại project:**
   - Làm mục 1 đến mục 4, phần dùng chung của mục 5 (`LoginPage`, `NavBarPage`) và `tests/support/AppTest` ở mục 6.
   - Không viết test của module nào.
   - Sau mỗi mục chạy `gradlew.bat build -x test`, sửa hết lỗi compile rồi mới sang mục sau.
2. **Viết test:**
   - Chỉ làm khi người dùng ra lệnh, mỗi lệnh 1 module (mục 6, mục 7 hoặc module sau).
   - Page object riêng của module (EventsPage, BellPanel, CameraManagementPage…) tạo cùng lúc với module đó.
   - Xong module thì dừng, báo kết quả, chờ lệnh tiếp.

## 0. Hiện trạng (scan 30/11/2026)

- **Cấu trúc:** Gradle multi-module gồm `core`, `pages`, `data`, `api`, `tests`. Build script viết bằng Kotlin DSL, toolchain JDK 25.
- **Bản thư viện đang ghim:** Kotlin 2.3.21, Playwright 1.60.0, `junit-bom` 6.1.0 (biến tên `junit5`), Gson, DataFaker, Allure 2.35.2, slf4j, logback.
- **Code:** chỉ `core` có code Kotlin thật (BasePage, BaseTest, BaseApiClient, DriverManager, BrowserConfig, EnvConfig, utils). Mọi file trong `pages`, `api`, `data`, `tests` là file rỗng 2 dòng.
- **Selenide:** không có dependency nào trong file Gradle.
- **Lỗi đang có:**
  - `core` không compile được vì thiếu JUnit, Allure, Gson ở `implementation`.
  - EnvConfig có `\$env`, `\$key`, nên không bao giờ nạp được file env.
  - VideoUtils có `\${safeName}`, WaitUtils có `\${timeoutMs}`.
  - Nhóm quyền vẫn là admin, operator, guard.
  - Mật khẩu bị đọc ngay khi khởi tạo `EnvConfig`.
  - BaseTest tự mở baseUrl trước mỗi test.
  - Viewport cố định 1920×1080, locale vi-VN.
  - `data/src/main/resources/env/*.env` đang bị git theo dõi.

## 1. Dọn Selenide và cấu trúc cũ (giữ Kotlin)

1. Tìm `selenide|codeborne` trong mọi file Gradle, `gradle/libs.versions.toml`, `.idea/libraries`. Xóa dependency, plugin tìm thấy.
2. Xóa các stub không còn trong phạm vi:
   - Test: TCAUTH, TCDIS, TCSES, TCREC, TCUIUX, TCCAM, TCDASH, TCFACE, TCPERF, TCPIG, TCPPE, TCVEH.
   - Page: DisinfectionPage, SessionRecordingPage và các stub page 2 dòng.
   - Data, API: `UserData`, `VehicleData`, `FaceImageFactory`, `UserFactory`, `FaceIdApiClient`, `VehicleApiClient`, `PigCountingApiClient`.
   - Tạo lại khi automate tới module đó.
3. Chạy `git rm --cached data/src/main/resources/env/*.env`. Thêm `.env` và `reports/` vào `.gitignore`.
4. Viết lại `README.md`: cài trình duyệt, tạo file `.env`, lệnh chạy (mục 8).
5. Cập nhật `structure.md` theo cây thư mục mới.
6. Sửa `CLAUDE.md`, `AGENTS.md`: thay "JUnit 5" bằng "JUnit 6"; giữ các quy tắc còn lại.

## 2. Gradle

1. `gradle/libs.versions.toml`:
   - Đổi tên biến `junit5` thành `junit`, giữ `6.1.0`. Muốn nâng lên bản 6.1.x mới hơn thì kiểm trên Maven Central trước khi ghim.
   - Thêm `hivemq = "1.4.2"` và `hivemq-mqtt-client = { module = "com.hivemq:hivemq-mqtt-client", version.ref = "hivemq" }`.
2. Root `build.gradle.kts`:
   - Giữ plugin Kotlin JVM, `jvmToolchain(25)`, `-Xjsr305=strict`.
   - Trong `tasks.withType<Test>`:
     - Thay `useJUnitPlatform()` bằng khối lọc tag. Đọc `providers.gradleProperty("includeTags")` (cách nhau bằng dấu phẩy) cho `includeTags`. Thêm `excludeTags("manual")` khi danh sách include không có `manual`.
     - Đặt `workingDir = rootProject.projectDir` và `systemProperty("ENV_FILE", <root>/.env)`.
     - Thêm `systemProperties(providers.gradlePropertiesPrefixedBy("SF_").get())`.
     - Giữ jvmArgs UTF-8 và testLogging. Giữ tương thích configuration cache.
3. `core/build.gradle.kts`: `implementation(libs.playwright)`, `implementation(platform(libs.junit.bom))`, `implementation(libs.junit.jupiter)`, `implementation(libs.allure.junit5)`, `implementation(libs.gson)`.
4. `api/build.gradle.kts`: thêm `implementation(libs.hivemq.mqtt.client)`.
5. `tests/build.gradle.kts`: thêm task `installBrowsers` (JavaExec):
   - `mainClass = "com.microsoft.playwright.CLI"`
   - `args("install", "chromium", "webkit")`
   - `classpath = sourceSets["test"].runtimeClasspath`
6. Gói gốc: `com.nextrobotics.swinefarm.<module>` (`core`, `pages`, `data`, `api`, `tests`). Source nằm trong `src/main/kotlin`, `src/test/kotlin`.
7. Gói test theo 24 module: ins, log, uxui, nav, lang, dash, evt, wall, cpb, cam, edg, aim, user, role, face, fpz, fmon, veh, pig, ppe, compat, perf, acc, sec.

## 3. core (sửa code Kotlin có sẵn)

| File | Nội dung |
|---|---|
| `config/EnvConfig` | Bỏ dấu `\` trước `$`. Thứ tự đọc: System property → biến môi trường → file `.env` (`ENV_FILE`, `./.env`, `../.env`) → classpath `env/<ENV>.env` → mặc định. Thêm hàm `optional(key)`, `required(key)`; báo lỗi nêu tên biến thiếu, không in giá trị. Biến `SF_*` theo bảng cuối mục này. |
| `config/Role`, `config/Credentials` | Enum `SYSTEM_ADMIN`, `FARM_MANAGER`, `PIGPRO`, `OPERATOR`. Data class `Credentials` có `toString` che mật khẩu. `EnvConfig.credentials(role)` chỉ đọc khi được gọi. |
| `config/DeviceProfile` | `DESKTOP`: Chromium, viewport `SF_VIEWPORT`. `ANDROID`: Chromium 390×844, isMobile, hasTouch, DPR 3, UA Android Chrome. `IOS`: WebKit 390×844, isMobile, hasTouch, UA iPhone Safari. Chọn theo tag `Android` / `iOS` của test; còn lại là `DESKTOP`. |
| `config/BrowserConfig` | Chỉ truyền args Chromium khi chạy Chromium. Channel theo `SF_BROWSER_CHANNEL`; locale, timezone, viewport lấy từ EnvConfig. Hàm `contextOptions(profile, timezoneId, storageState)`. Test lỗi thì lưu trace `reports/traces/<TC_ID>.zip`. |
| `driver/DriverManager` | ThreadLocal session: playwright, browser, primaryContext, context hiện tại, page hiện tại, ConsoleCollector, NetworkRecorder. `context.onPage` gắn timeout và collector cho mọi tab. Init script đặt `cpf_lang` khi khóa này chưa có. Hàm: `openNewTab()`; `reopenContext(timezoneId)` (chép storageState và URL hiện tại); `runInIsolatedContext {}`; `newSecondSession(role)` cho TC cần 2 tài khoản; `waitUntil(timeoutMs) {}` dùng `page.waitForCondition`, không dùng `Thread.sleep`; `waitForNetwork(predicate, timeout)`. |
| `base/UiLanguage` | Annotation `@UiLanguage("en" \| "vi" \| "")`. Mặc định `"en"`; `""` thì không đặt `cpf_lang`. |
| `base/BaseTest` | Bỏ `page.navigate(baseUrl)`. Chọn profile theo tag; đọc `@UiLanguage`. Đặt tên file screenshot, trace, video theo tag TC_ID (`^TC[A-Z]+_\d{3}$`). Hàm protected: `consoleErrors()`, `pageErrors()`, `apiCalls()`, `clearNetwork()`, `visitedPaths()`, `awaitApiCall(method, pathRegex, timeout)`, `openNewTab()`, `reopenWithTimezone(tz)`, `requireConfig(key, value)` (`Assumptions` → bỏ qua test, nêu biến thiếu). |
| `base/BasePage` | Thêm: `currentPath()`, `waitForPath(path, timeout)` (`page.waitForURL` với Predicate), `reload()`, `hardReload()` (Chromium: CDP `Network.clearBrowserCache` rồi reload), `localStorageItem(key)`, `setViewport(w, h)`, `hasHorizontalScroll()`, `colorOf(locator, prop)`, `effectiveBackground(locator)`, `boxOf(locator)`, `rowTextNear(locator)`, `browserUtcOffsetMinutes()`. |
| `base/BaseApiClient`, `base/ApiResult` | Constructor nhận token (có thể null). `get`, `post` trả `ApiResult(status, body)`, JSON đọc lười; không ném lỗi theo mã HTTP vì TC cần kiểm 401. Nếu client chưa dùng thì `close()` không tạo Playwright mới. Xóa các helper inline reified chưa dùng. |
| `utils/NetworkRecorder` | Ghi method, url, path, status của mọi response (request lỗi ghi status -1). Ghi URL main frame qua `onFrameNavigated`. |
| `utils/ConsoleCollector` | Tách 2 danh sách: console `error` và `pageerror`. |
| `utils/CssColor` | Đọc `getComputedStyle`, đổi qua canvas 1×1 (web dùng Tailwind, Chrome có thể trả `oklch(...)`). So mã hex với sai số ±2 mỗi kênh. |
| `utils/TimeText` | `findStacked(text)`: ngày `dd/mm/yyyy` ở cuối 1 dòng, giờ ở đầu dòng kế tiếp. Thêm `vnDate`, `vnTime`, `parseInstant`; múi giờ `Asia/Ho_Chi_Minh`. |
| `utils/RunId` | Chuỗi `yyyyMMddHHmmss`, sinh 1 lần mỗi lần chạy. |
| VideoUtils, WaitUtils | Bỏ dấu `\` thừa trước `$`. |

Biến môi trường (ghi vào `.env.example`, không ghi giá trị mật khẩu):

| Biến | Mặc định / ví dụ |
|---|---|
| `SF_URL` | http://192.168.88.234:3000 |
| `SF_ADMIN_USER/PASS`, `SF_FM_USER/PASS`, `SF_PIGPRO_USER/PASS`, `SF_OP_USER/PASS` | (để trống trong file mẫu) |
| `SF_MQTT_HOST`, `SF_MQTT_PORT`, `SF_FARM_ID` | 192.168.88.234, 1883, farm-01 |
| `SF_CAMERA_ID`, `SF_TEST_CAMERA_ID`, `SF_TEST_CAMERA_NAME` | do dev cung cấp |
| `SF_SESSION_TTL_MINUTES` | thời hạn phiên rút ngắn trên web test (do dev cung cấp) |
| `SF_TIMEOUT_MS`, `SF_HEADLESS`, `SF_SLOW_MO_MS`, `SF_BROWSER_CHANNEL` | 10000, false, 0, chrome |
| `SF_VIEWPORT`, `SF_LOCALE`, `SF_TIMEZONE` | 1440x900, en-US, Asia/Ho_Chi_Minh |
| `SF_TRACE`, `SF_RECORD_VIDEO` | true, false |

## 4. data, api

- `data/model/EventPayload`: data class `(eventType, severity, cameraId, zone, detectedObject, ts)`.
- `data/factory/TestDataFactory`:
  - `eventPayload(detectedObject, severity, ts)`. Mặc định: `PPE`, `Warning`, zone `Văn phòng`, camera `SF_CAMERA_ID`.
  - `nowVnIso()`: `OffsetDateTime` múi +07:00, cắt tới giây.
- `api/client/AuthApiClient`: `login(credentials)` gọi `POST /api/auth/login`.
- `api/client/EventApiClient(token)`:
  - `list(limit)`: `GET /api/events`.
  - `byId(id)`: `GET /api/events/{id}`.
  - `unreadCount()`: `GET /api/events/unread-count`, trả `{"count": N}`.
  - `markRead()`: `POST /api/events/mark-read`.
  - `recent()`: `GET /api/events/recent`.
- `api/client/CameraApiClient(token)`: `list(500)` gọi `GET /api/cameras` (có `cameraId`, `name`).
- `api/client/UserApiClient(token)`: `list()` gọi `GET /api/users`.
- `api/client/MqttEventPublisher`:
  - HiveMQ `Mqtt5BlockingClient`, topic `sfcc/farm/<farmId>/ai/events`, QoS `AT_LEAST_ONCE`, `retain(false)`, payload JSON tạo bằng Gson.
  - `publish()` trả `true` khi không lỗi. Implement `AutoCloseable`.
- `api/spec/ResponseSpec`: `items(json)`, `findByValue(items, value)`, `hasValue(obj, value, ignoreCase)`, `instants(obj)`, `findToken(json)`.
  - Trường đã biết: `status` (New, Resolved, False Positive), `count`, `cameraId`, `name`.
  - Tên trường id, mô tả, thời gian của event chưa có trong tài liệu API. So theo giá trị, không đoán tên trường.

## 5. pages

Locator dùng `getByRole`, `getByText`, `getByPlaceholder` với chữ trong ngoặc kép của TC. Không dùng XPath, không dùng CSS bám bố cục. Locator còn giả định thì gom vào 1 hàm private, KDoc ghi "kiểm lại khi chạy lần đầu". Page object không chứa assertion.

| Page | Hàm, locator |
|---|---|
| `common/LoginPage` | Ô Username: `getByRole(TEXTBOX).first()`. Ô Password: `input[type=password]`. Nút: BUTTON tên `/^(sign in\|đăng nhập)$/i`, không có thì nhấn Enter. Hàm: `open`, `login`, `isDisplayed(timeout)`. |
| `common/NavBarPage` (sidebar, header) | Hàm `menuItems()`: tên, thứ tự, có icon. `menuItem(name)`: LINK hoặc BUTTON đúng tên; mục đang chọn nền `#155DFC`, chữ trắng. Hàm `collapse()` và `isCollapsed()`: chỉ còn icon, kiểm bề rộng sidebar. `accountCard()`: avatar, họ tên, nhóm quyền, icon đăng xuất. Logout: BUTTON `/log ?out\|sign ?out\|đăng xuất/i`, không có thì nút cuối trong `aside`. Nút ≡: BUTTON `/menu/i`, không có thì nút đầu trong `header`. Nút đổi ngôn ngữ: BUTTON có tên kết thúc bằng `EN` hoặc `VI`. `isSidebarShown()`. |
| `common/BellPanel` | Chuông: nút cuối trong `header`. `badgeText()`: ô tròn đỏ (`#FB2C36`); không có ô thì trả null. `open()`, `isOpen()`, `rows()`: chấm màu, tiêu đề, dòng phụ, ngày giờ. `title()`, `totalCount()`, `viewAll()`, `clickRow(text)`, `closeByOutside()`. |
| `common/DashboardPage` | `isAt()`, `liveRowText(text)`. |
| `common/NotFoundPage`, `common/ConfirmDialogPage(title)` | Dùng cho TCNAV, xem mục 7. |
| `events/EventsPage`, `events/EventDetailPage` | `row(text)`, `waitForRow(text)` (15 s, reload mỗi 5 s), `eventCode`, 3 icon theo thứ tự mắt, tick, X tròn, `status`, `timeCell`, nhãn mức, nhãn trạng thái (màu); trang chi tiết: `heading`, `info(label)`. |
| `camera/CameraManagementPage` | `boxNumber`, `hasRow`, `clickDelete`, các nút để kiểm màu (TCUXUI_027). |

Tên mục menu:

- EN: "Dashboard", "AI Events", "Camera Wall", "Camera Playback", "Camera Management", "Edge Devices", "AI Model Library", "User Management", nhóm "APPLICATIONS": "FaceID Access Control", "Face Monitoring", "Vehicle Access Control", "Pig Counting", "PPE Compliance".
- VI: "Bảng điều khiển", "Sự kiện AI", "Màn hình camera", "Xem lại camera", "Quản lý camera", "Thiết bị Edge", "Thư viện mô hình AI", "Quản lý người dùng", nhóm "ỨNG DỤNG": "Kiểm soát FaceID", "Giám sát khuôn mặt", "Kiểm soát xe", "Đếm heo", "Tuân thủ PPE".

Chữ trên trang lấy theo TC.

## 6. TCUXUI (làm trước)

- `tests/support/AppTest : BaseTest()`: page object, `runId`, `loginAs(role)`, `publishEvent(payload)` (`requireConfig` cho `SF_MQTT_HOST`, `SF_CAMERA_ID`), `tokenOf(role)`, `assertMenuActive(name)`.
- `tests/uxui/LayoutUxUiTest`, class gắn `@Tag("TCUXUI")`. Mỗi TC 1 hàm:
  - Tên hàm là TC_ID, ví dụ `fun TCUXUI_001()`.
  - Tag: `@Tag(TC_ID)`, `@Tag(<Scenario Type bỏ dấu cách>)`, `@Tag(<OS>)`.
  - `@DisplayName` = TC_ID + Test Scenario.
  - Mỗi bước `// Bước N` rồi `assertAll("Bước N", {…})` theo Expected N.
- Đọc TC TCUXUI từ sheet online (xem Nguồn TC ở đầu file) để lấy đủ Pre-condition, Steps, Expected.

| TC | Loại / OS | Kiểm chính | Cần thêm |
|---|---|---|---|
| 001 | Happy / Win | 13 mục đúng thứ tự, mỗi mục có icon | Đã Passed tay; automate để chạy hồi quy |
| 002 | Happy / Win | Sidebar 256 px, header trắng 64 px chỉ có chuông, nền nội dung `#F9FAFB`; Console không lỗi | `boxOf`, màu |
| 003 | Happy / Win | Logo, "CP Swine Farm System" 2 dòng chữ trắng đậm, nút thu gọn sát mép phải; giữ nguyên ở EN và VI | Network: đổi ngôn ngữ không gọi API |
| 004 | Happy / Win | Công tắc EN/VI dưới đầu sidebar, trên đường kẻ; nút đang chọn nền `#155DFC` chữ trắng | Network |
| 005 | Happy / Win | Chế độ VI: 13 tên tiếng Việt đúng thứ tự | `@UiLanguage("vi")` |
| 006 | Happy / Win | Bấm mục mở đúng trang; chỉ mục đang mở nền xanh, chữ và icon trắng, bo góc | màu, px |
| 007 | Edge / Win | `/events/<id>`: mục "AI Events" vẫn nền xanh | MQTT seed, `GET /api/events/<id>` |
| 008 | E2E / Win | 13 mục đều mở được trang, mục vừa bấm nền xanh | Network, Console |
| 009 | Happy / Win | Mục "AI Events" không có ô số đỏ khi chuông có số | MQTT, unread-count |
| 010 | Happy / Win | Thẻ tài khoản: avatar, họ tên, nhóm quyền, icon đăng xuất | `GET /api/users` |
| 011 | Happy / Win | Thu gọn còn icon, nội dung và header giãn theo; mở lại như cũ | px |
| 012 | Edge / Win | Trạng thái thu gọn giữ khi chuyển trang; F5 hoặc đăng nhập lại về mở rộng | px |
| 013 | Happy / Win | Chuông xám, ô tròn đỏ chữ trắng, số bằng API | MQTT, unread-count, màu |
| 014 | Happy / Win | Chỉ đếm Critical, High, Warning, không đếm Info; về 0 khi bấm chuông | MQTT, mark-read, unread-count |
| 015 | Edge / Win | Chuyển False Positive thì số giảm 1 tức thì; dòng trong hộp chuông theo TC | MQTT, recent |
| 016 | Edge / Win | Chỉ tính 7 ngày gần nhất (giờ VN): ngày thứ 7 có, cũ hơn 1 ngày không | MQTT ts quá khứ |
| 017 | Security / Win | Số chưa đọc tính riêng từng tài khoản | 2 tài khoản: `newSecondSession` |
| 018 | Edge / Win | Bấm chuông không đổi Status event | `GET /api/events` |
| 019 | Happy / Win | Hộp ngay dưới chuông, mới nhất ở trên, giữ event đã đọc và Resolved, bấm dòng không chuyển trang, bấm lại đóng | recent |
| 020 | Happy / Win | Dòng: chấm màu theo mức, tiêu đề cắt "…", dòng phụ "<loại> · <khu vực> · <trạng thái>", ngày giờ | recent |
| 021 | Happy / Win | EN: tiêu đề "Event Violations", số tổng, nút xem tất cả theo TC | recent |
| 022 | Happy / Win | VI: "Sự kiện vi phạm", "Xem tất cả sự kiện" | `@UiLanguage("vi")` |
| 023 | Performance / Win | Event mới: số và danh sách chuông tự cập nhật ≤ 5 s, không F5 | SSE `/api/stream/notifications`; đo thời gian từ lúc publish |
| 024 | Edge / Win | Số chưa đọc bằng 0 thì ẩn ô đỏ, không hiện "0" | mark-read trước |
| 025 | Security / Win | Farm Manager, Pigpro, Operator thấy đủ 13 mục, chuông, thẻ tài khoản, mở được mọi trang | `SF_FM_*`, `SF_PIGPRO_*`, `SF_OP_*` |
| 026 | Happy / Win | Màu nền trang, thẻ, bảng, chữ chính, chữ phụ, chữ mục sidebar đúng hex | CssColor |
| 027 | Happy / Win | Nút chính, nút viền, nút đỏ, thành phần mờ 0.4 | `GET /api/cameras` |
| 028 | Happy / Win | Nhãn mức và nhãn trạng thái ở AI Events đúng màu | MQTT, `GET /api/events` |
| 029 / 030 | Happy / Android, iOS | Sidebar mặc định ẩn, ≡ mở phủ trang, đủ 13 mục, chọn mục thì tự đóng | 1 hàm dùng chung |
| 031 / 032 | Edge / Android, iOS | Xoay ngang (844×390): sidebar vẫn ẩn, bố cục và hộp chuông không vỡ, không cuộn ngang | MQTT, 1 hàm dùng chung |

## 7. TCNAV (làm sau TCUXUI)

`tests/nav/NavigationTest`, quy ước như mục 6.

| TC | Cách làm cho máy |
|---|---|
| 001 | `openNewTab` (about:blank), `clearNetwork`. Mở 5 path; mỗi bước kiểm path, menu nền xanh, `visitedPaths` không có `/login` hay `/`. Bước 3: `GET /api/events` trả 200, không có `POST /api/auth/login`. Bước 8: Console không lỗi. |
| 002 | Seed "TCNAV F5 seed <runId>". Bấm icon mắt → `/events/<id>`. Bước 4: reload, `GET /api/events/<id>` trả 200. Bước 5: `hardReload` ở `/users`. Bước 6: `/camera-wall`. Bước 7: FaceID. |
| 003 | Link 1 rồi Link 2; Link 1 là dòng thứ 2. Bấm mã, mở tab mới, so 4 mục info. Nút ← về `/events`. API có item chứa id, mô tả, mức, trạng thái khớp. |
| 004 | `@UiLanguage("")`. Mở `/camera-management` → `/login`. API cameras không token trả 401. Đăng nhập → `/`, không quay lại. API login trả 200 kèm token. |
| 005 | `@UiLanguage("")`. Lấy id seed bằng `runInIsolatedContext`. Làm 6 bước theo TC. |
| 006 | `requireConfig("SF_SESSION_TTL_MINUTES")`, `@Tag("slow")`. API với token cũ trả 401; token mới khác token cũ. |
| 007 | `/abc` hiện trang 404: không trắng, không stack trace, path giữ `/abc`. Nút về Dashboard trong viewport. Không có `/api` trả 404 hay 5xx; không có `pageerror`. |
| 008 | 12 bước theo TC. `cpf_token` null hoặc rỗng. unread-count không token trả 401. |
| 009 | 24h: (D−1)T15:07:09+07:00. Live: hh:mm. Bảng: "15:07:09". Trang chi tiết: "15:07:09" ít nhất 2 lần. Kiểm tiếp ở chuông, VI, EN. API thời điểm khớp. |
| 010 | "05/03/2026" "01:30:15" và "02:04:06". Chọn "All time", rồi "Most recent": dòng B nằm trên dòng A. |
| 011 | `reopenWithTimezone("Asia/Tokyo")`: offset -540, giá trị không đổi. Về `Asia/Ho_Chi_Minh`: offset -420. |
| 012 | `@UiLanguage("vi")`; `SF_TEST_CAMERA_ID`, `SF_TEST_CAMERA_NAME`. Hộp "Xoá camera này?". Nút Xóa `#E7000B`/`#FFFFFF`. Bấm ngoài hộp, hộp không đóng. Hủy giữ nguyên dữ liệu. |
| 013 | `@Disabled("Chờ endpoint tạo lại camera test")`. |
| 014 | Tick → "Resolved", X → "False Positive" trong 3 s, không có dialog. API `status` khớp. |
| 015 | `@Disabled("Chờ trang Thiết bị Edge, tên dịch vụ, tên container, endpoint danh sách container")`. |
| 016 / 017 | Mobile, 1 hàm dùng chung: mở thẳng `/events`, reload, `/abc`, xoay 844×390, về Dashboard. |
| 018 / 019 | Mobile VI, 1 hàm dùng chung: ≡ → "Quản lý camera" → hộp xóa vừa bề ngang → xoay → "Hủy" → "Sự kiện AI", ngày giờ đúng dạng. |

## 8. Chạy và kiểm

1. Chạy `gradlew.bat :tests:installBrowsers` (lần đầu).
2. Tạo `.env` từ `.env.example`, điền tài khoản 4 nhóm quyền.
3. Chạy từng TC, có hiện trình duyệt:
   ```
   gradlew.bat :tests:test --tests "*LayoutUxUiTest.TCUXUI_002" -PSF_HEADLESS=false -PSF_SLOW_MO_MS=300
   ```
4. Chạy cả module: `gradlew.bat :tests:test -PincludeTags=TCUXUI`.
5. Xem kết quả:
   - Báo cáo HTML: `tests/build/reports/tests/test/index.html`.
   - Trace: `reports/traces/<TC_ID>.zip`, mở bằng `npx playwright show-trace`.
   - Allure: `reports/allure-results`.

## 9. Điểm kiểm khi chạy lần đầu

- **DOM chưa xem được:** web test chạy Vite dev server; trình duyệt tích hợp của Claude không render được trang. Các locator icon (chuông, ô số, ≡, nút thu gọn, đăng xuất, mắt, tick, X, thùng rác) đều là giả định theo TC. Đề nghị dev gắn `data-testid` rồi đổi sang `getByTestId`.
- **Tên trường event trong API** chưa có; hiện so theo giá trị.
- **TC cần tài khoản ngoài System Admin:** TCUXUI_017 (2 tài khoản), TCUXUI_025 (Farm Manager, Pigpro, Operator).
- **TC tạo dữ liệu trên web test (publish event MQTT):** TCUXUI_007, 009, 013–024, 028, 031, 032 và nhiều TC TCNAV. TCUXUI_015, 018, TCNAV_014 đổi status của event test. TCUXUI_014, 017, 024 gọi mark-read, làm đổi số chưa đọc của tài khoản dùng để test.
- **Không sửa assertion để test qua.** Lệch Expected thì phân loại theo skill swine-farm-auto-triage rồi báo lại.
