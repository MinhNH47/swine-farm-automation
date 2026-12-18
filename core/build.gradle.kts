// MODULE: core
// Nền tảng chung: cấu hình, Playwright session, BaseTest, BasePage, BaseApiClient, tiện ích.
// Không phụ thuộc module nào khác trong project.

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // Playwright: browser, context, page, APIRequestContext
    implementation(libs.playwright)

    // JUnit 6: BaseTest dùng lifecycle, extension, Assumptions ở main source set
    implementation(platform(libs.junit.bom))
    implementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)

    // Allure: đính kèm screenshot, video vào báo cáo
    implementation(libs.allure.junit5)

    // Gson: đọc JSON response
    implementation(libs.gson)
}

tasks.test {
    systemProperty("allure.results.directory", layout.buildDirectory.dir("allure-results").get().asFile)
}
