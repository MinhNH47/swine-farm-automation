// MODULE: tests
// Test case theo module (tests/<module>), chạy bằng JUnit 6.
// Root subprojects tự thêm project(':core').

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(project(":pages"))
    implementation(project(":data"))
    implementation(project(":api"))

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)

    // Playwright + Allure (allure-playwright, allure-junit5)
    testImplementation(libs.bundles.playwright)
}

tasks.test {
    // Allure đọc kết quả từ thư mục này để tạo báo cáo
    systemProperty("allure.results.directory", "${rootProject.projectDir}/reports/allure-results")
}

// Cài trình duyệt cho Playwright lần đầu: gradlew.bat :tests:installBrowsers
tasks.register<JavaExec>("installBrowsers") {
    group = "playwright"
    description = "Cài Chromium và WebKit cho Playwright"
    mainClass.set("com.microsoft.playwright.CLI")
    args("install", "chromium", "webkit")
    classpath = sourceSets["test"].runtimeClasspath
}

// Ghi thao tác thành code để tra locator: gradlew.bat :tests:codegen [-PSF_URL=http://...]
val codegenUrl = providers.gradleProperty("SF_URL").orElse("http://192.168.88.234:3000")
tasks.register<JavaExec>("codegen") {
    group = "playwright"
    description = "Mở Playwright codegen tại SF_URL"
    mainClass.set("com.microsoft.playwright.CLI")
    argumentProviders.add(CommandLineArgumentProvider { listOf("codegen", codegenUrl.get()) })
    classpath = sourceSets["test"].runtimeClasspath
}
