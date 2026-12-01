// MODULE: api
// REST client (qua BaseApiClient của core) và MQTT publisher.
// Root subprojects tự thêm project(':core').

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    // data: payload event dùng cho MQTT
    implementation(project(":data"))

    // Gson: serialize payload, đọc response JSON
    implementation(libs.gson)

    // HiveMQ: publish event MQTT QoS 1
    implementation(libs.hivemq.mqtt.client)
}
