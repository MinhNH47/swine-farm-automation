# Cấu trúc project

Gói gốc: `com.nextrobotics.swinefarm.<module>`.

```
SwineFarm/
├── settings.gradle.kts, build.gradle.kts   ← khai báo module, cấu hình chung (JDK 25, JUnit Platform, lọc tag)
├── gradle/libs.versions.toml               ← version catalog
├── .env.example                            ← mẫu biến môi trường (không có mật khẩu); .env thật không commit
├── CLAUDE.md, AGENTS.md                    ← quy ước cho AI agent
├── docs/automation/                        ← kế hoạch, TC xuất từ sheet
│
├── core/   src/main/kotlin/com/nextrobotics/swinefarm/core/
│   ├── config/   EnvConfig, Role, Credentials, DeviceProfile, BrowserConfig
│   ├── driver/   DriverManager                ← session Playwright theo thread, tab, context phụ
│   ├── base/     BaseTest, BasePage, BaseApiClient, ApiResult, UiLanguage
│   └── utils/    NetworkRecorder, ConsoleCollector, CssColor, TimeText, RunId,
│                 ScreenshotUtils, VideoUtils, WaitUtils
│
├── data/   src/main/kotlin/com/nextrobotics/swinefarm/data/
│   ├── model/    EventPayload
│   └── factory/  TestDataFactory
│
├── api/    src/main/kotlin/com/nextrobotics/swinefarm/api/
│   ├── client/   AuthApiClient, EventApiClient, CameraApiClient, UserApiClient, MqttEventPublisher
│   └── spec/     ResponseSpec
│
├── pages/  src/main/kotlin/com/nextrobotics/swinefarm/pages/
│   └── common/   LoginPage, NavBarPage       ← page khác tạo cùng module dùng nó
│
└── tests/  src/test/kotlin/com/nextrobotics/swinefarm/tests/
    ├── support/  AppTest                      ← lớp cha của mọi test class
    └── <module>/                              ← ins, log, uxui, nav, lang, dash, evt, wall, cpb, cam, edg,
                                                  aim, user, role, face, fpz, fmon, veh, pig, ppe, compat,
                                                  perf, acc, sec (tạo khi automate tới module đó)
    src/test/resources/  junit-platform.properties, allure.properties
```

Thư mục sinh ra khi chạy (không commit): `reports/` (trace, screenshot, video, allure-results), `*/build/`.
