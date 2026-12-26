// MODULE: tests
// Test case theo module (tests/<module>), chạy bằng JUnit 6.
// Root subprojects tự thêm project(':core').

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.allure)
}

// Report HTML: gradlew.bat :tests:allureReport (ghi ra tests/build/reports/allure-report) hoặc :tests:allureServe (mở trình duyệt).
// Adapter (allure-junit-platform, allure-playwright) đã khai báo trong bundle playwright nên tắt phần tự cấu hình.
allure {
    version.set(libs.versions.allure.report.get())
    adapter {
        autoconfigure.set(false)
        aspectjWeaver.set(false)
        resultsDir.set(rootProject.layout.projectDirectory.dir("reports/allure-results"))
    }
}

// Ghi đè report cũ mỗi lần dựng (Allure 2 từ chối ghi vào thư mục đã có report)
tasks.withType<io.qameta.allure.gradle.report.tasks.AllureReport>().configureEach {
    clean.set(true)
}

dependencies {
    implementation(project(":pages"))
    implementation(project(":data"))
    implementation(project(":api"))

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation("org.apache.pdfbox:pdfbox:3.0.6")
    testRuntimeOnly(libs.junit.launcher)

    // Playwright + Allure (allure-playwright, allure-junit5)
    testImplementation(libs.bundles.playwright)
}

val envFile = providers.environmentVariable("ENV_FILE")
    .orElse(rootProject.layout.projectDirectory.file(".env").asFile.absolutePath).get()
val utf8Console = listOf("-Dsun.stdout.encoding=UTF-8", "-Dsun.stderr.encoding=UTF-8")

// Bước kiểm tra lộ mật khẩu (SecretScan): tự chạy sau mỗi lần test, có vi phạm thì build lỗi.
// Chạy riêng: gradlew.bat :tests:secretScan
val secretScan = tasks.register<JavaExec>("secretScan") {
    group = "verification"
    description = "Quét mật khẩu (*_PASS) trong code, tài liệu, reports/ và kết quả test; kiểm quy tắc bảo mật của code"
    mainClass.set("com.nextrobotics.swinefarm.core.tools.SecretScanKt")
    classpath = sourceSets["test"].runtimeClasspath
    workingDir = rootDir
    systemProperty("ENV_FILE", envFile)
    jvmArgs(utf8Console)
    args(".", "reports", "tests/build/test-results", "tests/build/reports")
}

tasks.test {
    // Allure đọc kết quả từ thư mục này để tạo báo cáo
    systemProperty("allure.results.directory", "${rootProject.projectDir}/reports/allure-results")
    finalizedBy(secretScan)
}

tasks.check {
    dependsOn(secretScan)
}

// Cài trình duyệt cho Playwright lần đầu: gradlew.bat :tests:installBrowsers
tasks.register<JavaExec>("installBrowsers") {
    group = "playwright"
    description = "Cài Chromium và WebKit cho Playwright"
    mainClass.set("com.microsoft.playwright.CLI")
    args("install", "chromium", "webkit")
    classpath = sourceSets["test"].runtimeClasspath
}

// Ghi thao tác thành code để tra locator tại SF_URL (.env, biến môi trường hoặc -PSF_URL=...): gradlew.bat :tests:codegen
val sfUrl = providers.gradleProperty("SF_URL")
tasks.register<JavaExec>("codegen") {
    group = "playwright"
    description = "Mở Playwright codegen tại SF_URL"
    mainClass.set("com.nextrobotics.swinefarm.core.tools.CodegenKt")
    classpath = sourceSets["test"].runtimeClasspath
    workingDir = rootDir
    systemProperty("ENV_FILE", envFile)
    jvmArgs(utf8Console)
    if (sfUrl.isPresent) systemProperty("SF_URL", sfUrl.get())
}
