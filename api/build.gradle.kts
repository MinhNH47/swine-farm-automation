// MODULE: api
// API clients dùng Playwright APIRequestContext — depend vào core, data.
// Root subprojects tự thêm project(':core').

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // data: dùng data models (UserData, VehicleData...) làm request/response payload
    implementation(project(":data"))

    // Playwright: APIRequestContext, APIResponse — core của HTTP client layer
    implementation(libs.playwright)

    // Gson: serialize request body, deserialize response JSON
    implementation(libs.gson)
}