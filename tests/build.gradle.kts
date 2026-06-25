// MODULE: tests
// Test cases — entry point duy nhất chạy Allure report.
// Root subprojects đã cover: junit, allure-junit5, allure-playwright, project(':core').

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // Wiring toàn bộ module lại
    implementation(project(":pages"))
    implementation(project(":data"))
    implementation(project(":api"))

    // Allure + Playwright bundle (allure-playwright + allure-junit5 + playwright)
    testImplementation(libs.bundles.playwright)
}

tasks.test {
    // Allure đọc kết quả từ thư mục này để generate report
    systemProperty("allure.results.directory", "${rootProject.projectDir}/reports/allure-results")
}