// MODULE: core
// Nền tảng chung — không depend vào module nào trong project.
// Root subprojects đã cover: kotlin-stdlib, slf4j, logback, junit, allure, project(':core') guard.

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // Playwright: driver init, BrowserContext, Page abstraction dùng trong BasePage / DriverManager
    implementation(libs.playwright)
}