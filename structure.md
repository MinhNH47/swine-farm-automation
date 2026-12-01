# Cấu trúc project

Gói gốc: `com.nextrobotics.swinefarm.<module>`.

```
SwineFarm/
├── settings.gradle.kts, build.gradle.kts   ← khai báo module, cấu hình chung (JDK 25, JUnit Platform, lọc tag)
├── gradle/libs.versions.toml               ← version catalog
├── .env.example                            ← mẫu biến môi trường (không có mật khẩu); .env thật không commit
├── AGENTS.md                               ← luật chung cho mọi AI agent
├── CLAUDE.md                               ← nạp AGENTS.md + việc của Claude
├── docs/automation/                        ← tình trạng (TRANG_THAI.md), kế hoạch, PLAYBOOK, lần chạy (runs/), bàn giao Claude → Codex (handoff/)
│
├── core/   src/main/kotlin/com/nextrobotics/swinefarm/core/
│   ├── config/   EnvConfig, Role, Credentials, DeviceProfile, BrowserConfig
│   ├── driver/   DriverManager                ← session Playwright theo thread, tab, context phụ, trace
│   ├── base/     BaseTest, BasePage, BaseApiClient, ApiResult, UiLanguage
│   └── utils/    NetworkRecorder, ConsoleCollector, CssColor, TextMatch, RunId, ScreenshotUtils
│
├── data/   src/main/kotlin/com/nextrobotics/swinefarm/data/
│   ├── model/    EventPayload
│   └── factory/  TestDataFactory
│
├── api/    src/main/kotlin/com/nextrobotics/swinefarm/api/
│   ├── client/   AuthApiClient, EventApiClient, UserApiClient, MqttEventPublisher
│   └── spec/     ResponseSpec
│
├── pages/  src/main/kotlin/com/nextrobotics/swinefarm/pages/
│   ├── common/   LoginPage, NavBarPage, LayoutPage, SurveyPage, DomProbe
│   └── events/   EventsPage, EventDetailPage  ← page khác tạo cùng module dùng nó
│
└── tests/  src/test/kotlin/com/nextrobotics/swinefarm/tests/
    ├── support/  AppTest (lớp cha của mọi test class), RunReport
    └── <module>/                              ← uxui (đã có); nav, lang, dash, evt, wall, cpb, cam, edg, aim,
                                                  user, role, face, fpz, fmon, veh, pig, ppe, compat, perf,
                                                  acc, sec, ins, log (tạo khi automate tới module đó)
    src/test/resources/  logback-test.xml
```

Thư mục sinh ra khi chạy (không commit): `reports/` (trace, screenshot, video, allure-results), `build/`, `*/build/`.
