swine-farm-automation/
│
├── build.gradle                    ← root: dependency management
├── settings.gradle                 ← khai báo tất cả submodule
├── libs.versions.toml              ← version catalog
├── CLAUDE.md                       ← convention rules cho AI agent
│
api/                            ← MODULE mới
├── src/main/kotlin/
│   ├── client/
│   │   ├── FaceIdApiClient.kt
│   │   ├── VehicleApiClient.kt
│   │   ├── PigCountingApiClient.kt
│   │   └── AuthApiClient.kt
│   └── spec/
│       └── ResponseSpec.kt     ← Playwright assertion helpers cho API
│
├── core/                           ← MODULE 1: nền tảng, không chứa test
│   ├── src/main/kotlin/
│   │   ├── base/
│   │   │   ├── BasePage.kt         ← Selenide page abstraction
│   │   │   ├── BaseTest.kt         ← JUnit5 lifecycle hooks
│   │   │   └── BaseApiClient.kt    ← Playwright API request context
│   │   ├── config/
│   │   │   ├── EnvConfig.kt        ← URL, credentials từ .env
│   │   │   └── BrowserConfig.kt    ← browser setup (Chrome/headless)
│   │   ├── driver/
│   │   │   └── DriverManager.kt    ← Selenide/Playwright init & teardown
│   │   └── utils/
│   │       ├── WaitUtils.kt        ← custom wait helpers
│   │       ├── ScreenshotUtils.kt  ← chụp ảnh khi fail
│   │       ├── LogUtils.kt         ← SLF4J wrapper
            └── VideoUtils.kt         ← SLF4J wrapper

│
├── pages/                          ← MODULE 2: Page Object Model
│   ├── src/main/kotlin/
│   │   ├── common/
│   │   │   ├── LoginPage.kt
│   │   │   ├── NavBarPage.kt
│   │   │   └── DashboardPage.kt
│   │   ├── camera/
│   │   │   └── CameraManagementPage.kt     ← TCCAM
│   │   ├── faceid/
│   │   │   └── FaceIdPage.kt               ← TCFACE
│   │   ├── vehicle/
│   │   │   └── VehiclePage.kt              ← TCVEH
│   │   ├── pig/
│   │   │   └── PigCountingPage.kt          ← TCPIG
│   │   ├── ppe/
│   │   │   └── PpePage.kt                  ← TCPPE
│   │   ├── disinfection/
│   │   │   └── DisinfectionPage.kt         ← TCDIS
│   │   ├── session/
│   │   │   └── SessionRecordingPage.kt     ← TCSES
│   │   └── auth/
│   │       └── UserManagementPage.kt       ← TCAUTH
│
├── data/                           ← MODULE 3: Test data
│   ├── src/main/kotlin/
│   │   ├── model/
│   │   │   ├── UserData.kt         ← data class cho account/role
│   │   │   ├── VehicleData.kt      ← biển số, loại xe
│   │   │   └── EventData.kt        ← event từ AI pipeline
│   │   └── factory/
│   │       ├── UserFactory.kt      ← tạo user test bằng DataFaker
            ├── FaceImageFactory.kt
│   │       └── TestDataFactory.kt  ← generate dynamic test data
│   ├── src/main/resources/testdata/
│   │                               ├──faces/
│   │                               ├──valid/
│   │                               └──invalid/
│       │   ├── valid_plates.csv
│       │   └── invalid_cases.csv
│       └── env/
│           ├── staging.env
│           └── production.env
│
├── tests/                          ← MODULE 4: Test cases (theo 12 module)
│   ├── src/test/kotlin/
│   │   ├── TCCAM/
│   │   │   └── CameraManagementTest.kt
│   │   ├── TCUIUX/
│   │   │   └── UiUxTest.kt
│   │   ├── TCAUTH/
│   │   │   └── AuthorizationTest.kt
│   │   ├── TCDASH/
│   │   │   └── DashboardTest.kt
│   │   ├── TCFACE/
│   │   │   └── FaceIdAccessTest.kt
│   │   ├── TCVEH/
│   │   │   └── VehicleAccessTest.kt
│   │   ├── TCPIG/
│   │   │   └── PigCountingTest.kt
│   │   ├── TCPPE/
│   │   │   └── PpeDetectionTest.kt
│   │   ├── TCDIS/
│   │   │   └── DisinfectionTest.kt
│   │   ├── TCSES/
│   │   │   └── SessionRecordingTest.kt
│   │   ├── TCPERF/
│   │   │   └── PerformanceTest.kt
│   │   └── TCREC/
│   │       └── SystemRecoveryTest.kt
│   └── src/test/resources/
│       └── allure.properties
│
└── reports/                        ← MODULE 5: Output (gitignore)
├── allure-results/
└── allure-report/
