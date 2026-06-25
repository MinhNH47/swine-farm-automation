// MODULE: data
// Test data models + factories — depend vào core để dùng EnvConfig, LogUtils.
// Root subprojects tự thêm project(':core').

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // Gson: deserialize JSON response / serialize request payload trong data models
    implementation(libs.gson)

    // DataFaker: generate dynamic test data (tên, biển số, email...) trong Factory classes
    implementation(libs.datafaker)
}