// MODULE: pages
// Page Object Model — depend vào core để dùng BasePage, DriverManager, WaitUtils.
// Root subprojects tự thêm project(':core').

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // Playwright: gọi Page API trực tiếp trong từng Page Object
    implementation(libs.playwright)
}