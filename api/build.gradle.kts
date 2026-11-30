// MODULE: api
// REST client (Playwright APIRequestContext) và MQTT publisher.
// Root subprojects tự thêm project(':core').

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // data: payload event dùng cho MQTT
    implementation(project(":data"))

    // Playwright: APIRequestContext, APIResponse
    implementation(libs.playwright)

    // Gson: serialize payload, đọc response JSON
    implementation(libs.gson)

    // HiveMQ: publish event MQTT QoS 1
    implementation(libs.hivemq.mqtt.client)
}
